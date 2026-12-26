package com.example.ui.ai

import com.example.data.ai.Content
import com.example.data.ai.GeminiModelCatalog
import com.example.data.ai.GeminiResponse
import com.example.data.ai.Part
import com.example.data.ai.RaniPersonality
import com.example.data.model.ChatMessage
import com.example.data.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

/**
 * Base AI Repository interface for communicating with Google Gemini AI models.
 */
interface AiRepository {
    fun resolveApiKey(settings: UserSettings): String

    suspend fun fetchAvailableModels(apiKey: String): Result<List<String>>

    suspend fun testConnection(
        apiKey: String,
        model: String = GeminiModelCatalog.DEFAULT_MODEL
    ): Result<String>

    suspend fun generateRaniReply(
        prompt: String,
        history: List<ChatMessage>,
        settings: UserSettings,
        memories: List<com.example.data.model.UserMemory> = emptyList()
    ): Result<RaniPersonality.ParsedResponse>

    suspend fun generateCodeAssistant(
        prompt: String,
        language: String,
        settings: UserSettings
    ): Result<String>
}

/**
 * Default implementation of [AiRepository] utilizing [GeminiClient]
 * with live model discovery and automatic 404 model fallback.
 */
class AiRepositoryImpl(
    private val client: GeminiClient = GeminiClient()
) : AiRepository {

    override fun resolveApiKey(settings: UserSettings): String {
        return client.getEffectiveApiKey(settings.customApiKey)
    }

    override suspend fun fetchAvailableModels(apiKey: String): Result<List<String>> {
        val resolvedKey = if (apiKey.isNotBlank()) apiKey else client.getEffectiveApiKey(null)
        return client.fetchAvailableModels(resolvedKey)
    }

    private suspend fun executeWithModelFallback(
        requestedModel: String,
        apiKey: String,
        prompt: String,
        systemInstruction: String? = null,
        historyContents: List<Content> = emptyList()
    ): Pair<String, Response<GeminiResponse>> {
        val primaryModel = GeminiModelCatalog.migrateIfDeprecated(requestedModel)
        var response = client.generateContent(
            model = primaryModel,
            apiKey = apiKey,
            prompt = prompt,
            systemInstruction = systemInstruction,
            historyContents = historyContents
        )

        if (response.isSuccessful || response.code() != 404) {
            return primaryModel to response
        }

        // Model returned 404 -> discover live models from API and retry with active candidates
        val liveModels = client.fetchAvailableModels(apiKey).getOrNull().orEmpty()
        val fallbackPool = (liveModels + listOf(
            "gemini-3.8-flash",
            "gemini-4-hydrogen",
            "gemini-helium",
            "gemini-3.5-flash-lite",
            "gemini-2.5-flash-lite"
        )).distinct().filter { it != primaryModel }

        for (candidate in fallbackPool.take(3)) {
            val retryResp = client.generateContent(
                model = candidate,
                apiKey = apiKey,
                prompt = prompt,
                systemInstruction = systemInstruction,
                historyContents = historyContents
            )
            if (retryResp.isSuccessful) {
                return candidate to retryResp
            }
            response = retryResp
            if (retryResp.code() != 404) break
        }

        return primaryModel to response
    }

    override suspend fun testConnection(apiKey: String, model: String): Result<String> = withContext(Dispatchers.IO) {
        val resolvedKey = if (apiKey.isNotBlank()) apiKey else client.getEffectiveApiKey(null)
        if (resolvedKey.isBlank()) {
            return@withContext Result.failure(Exception("API Key khali hai! Kripya valid Google Gemini API key dalein."))
        }

        try {
            val (usedModel, response) = executeWithModelFallback(
                requestedModel = model,
                apiKey = resolvedKey,
                prompt = "Say hello to RANI AI in one word."
            )

            if (response.isSuccessful) {
                val candidateText = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                Result.success("${candidateText ?: "Connected!"} (via $usedModel)")
            } else {
                val errorMsg = response.errorBody()?.string() ?: "HTTP ${response.code()}"
                Result.failure(Exception("API Connection Failed (${response.code()}): $errorMsg"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Network error: ${e.localizedMessage ?: "Unable to connect"}"))
        }
    }

    override suspend fun generateRaniReply(
        prompt: String,
        history: List<ChatMessage>,
        settings: UserSettings,
        memories: List<com.example.data.model.UserMemory>
    ): Result<RaniPersonality.ParsedResponse> = withContext(Dispatchers.Default) {
        if (settings.offlineMode) {
            return@withContext Result.success(
                OfflineRaniEngine.generateReply(
                    prompt = prompt,
                    history = history,
                    settings = settings,
                    memories = if (settings.memoryEnabled) memories else emptyList()
                )
            )
        }

        val apiKey = resolveApiKey(settings)
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                Exception("API_KEY_MISSING: Gemini API key set nahi hai. Kripya Settings mein jakar apni Gemini API key save karein.")
            )
        }

        try {
            val systemPrompt = RaniPersonality.buildSystemInstruction(
                persona = settings.persona,
                language = settings.language,
                memories = if (settings.memoryEnabled) memories else emptyList()
            )

            val historyContents = mutableListOf<Content>()
            if (settings.memoryEnabled) {
                history.takeLast(10).forEach { msg ->
                    val role = if (msg.sender == "USER") "user" else "model"
                    historyContents.add(Content(role = role, parts = listOf(Part(msg.text))))
                }
            }

            val (_, response) = executeWithModelFallback(
                requestedModel = settings.modelName,
                apiKey = apiKey,
                prompt = prompt,
                systemInstruction = systemPrompt,
                historyContents = historyContents
            )

            if (response.isSuccessful) {
                val text = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!text.isNullOrBlank()) {
                    Result.success(RaniPersonality.parseResponse(text))
                } else {
                    Result.failure(Exception("RANI ko response generate karne mein issue aaya. Please dobara try karein."))
                }
            } else {
                val code = response.code()
                val errBody = response.errorBody()?.string() ?: ""
                val friendlyMessage = when (code) {
                    400 -> "API Request invalid hai. Kripya check karein model name sahi hai ya nahi."
                    401, 403 -> "API Key galat ya unauthorized hai. Settings mein jakar key verify karein."
                    404 -> "Selected Gemini model ab available nahi hai (404). Settings mein 'Fetch Live Models' dabakar naya model chunein."
                    429 -> "Gemini API Quota exceed ho gaya hai. Thodi der baad try karein."
                    500, 503 -> "Google Gemini server temporary busy hai. Kripya punah prayas karein."
                    else -> "API Error ($code): $errBody"
                }
                Result.failure(Exception(friendlyMessage))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Network error: ${e.localizedMessage ?: "Internet connection check karein."}"))
        }
    }

    override suspend fun generateCodeAssistant(
        prompt: String,
        language: String,
        settings: UserSettings
    ): Result<String> = withContext(Dispatchers.Default) {
        if (settings.offlineMode) {
            return@withContext Result.success(
                OfflineCodeEngine.generateCode(
                    prompt = prompt,
                    language = language,
                    settings = settings
                )
            )
        }

        val apiKey = resolveApiKey(settings)
        if (apiKey.isBlank()) {
            return@withContext Result.failure(Exception("Gemini API Key missing. Please configure it in Settings."))
        }

        try {
            val systemPrompt = """
                You are RANI Coding Assistant — an expert developer in Kotlin, Android Jetpack Compose, Termux, Python, JavaScript, and systems programming.
                Respond with clean, production-grade, well-formatted code snippets.
                Explain the logic simply in Hinglish or English.
                If relevant to Android or Termux, provide exact command instructions to test or build.
            """.trimIndent()

            val (_, response) = executeWithModelFallback(
                requestedModel = settings.modelName,
                apiKey = apiKey,
                prompt = "Target Language: $language\nRequest: $prompt",
                systemInstruction = systemPrompt
            )

            if (response.isSuccessful) {
                val text = response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                Result.success(text ?: "// No code generated")
            } else {
                Result.failure(Exception("Code generation failed: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Code assistant error: ${e.localizedMessage}"))
        }
    }
}
