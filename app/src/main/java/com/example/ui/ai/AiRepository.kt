package com.example.ui.ai

import com.example.data.ai.Content
import com.example.data.ai.GeminiModelCatalog
import com.example.data.ai.GeminiResponse
import com.example.data.ai.Part
import com.example.data.ai.RaniPersonality
import com.example.data.model.ChatMessage
import com.example.data.model.LearnedRule
import com.example.data.model.RagKnowledgeChunk
import com.example.data.model.ResponseLengthMode
import com.example.data.model.UserMemory
import com.example.data.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

/**
 * Unified AI Repository Interface for Online Gemini + Offline Local LLM Orchestration.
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
        memories: List<UserMemory> = emptyList(),
        learnedRules: List<LearnedRule> = emptyList(),
        ragChunks: List<RagKnowledgeChunk> = emptyList(),
        imageBase64: String? = null,
        imageMimeType: String = "image/jpeg"
    ): Result<RaniPersonality.ParsedResponse>

    suspend fun generateCodeAssistant(
        prompt: String,
        language: String,
        settings: UserSettings
    ): Result<String>
}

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
        historyContents: List<Content> = emptyList(),
        imageBase64: String? = null,
        imageMimeType: String = "image/jpeg",
        maxOutputTokens: Int? = null
    ): Pair<String, Response<GeminiResponse>> {
        val primaryModel = GeminiModelCatalog.migrateIfDeprecated(requestedModel)
        var response = client.generateContent(
            model = primaryModel,
            apiKey = apiKey,
            prompt = prompt,
            systemInstruction = systemInstruction,
            historyContents = historyContents,
            imageBase64 = imageBase64,
            imageMimeType = imageMimeType,
            maxOutputTokens = maxOutputTokens
        )

        if (response.isSuccessful || response.code() != 404) {
            return primaryModel to response
        }

        // Model returned 404 -> discover active models from Google API and try safe fallback candidates
        val liveModels = client.fetchAvailableModels(apiKey).getOrNull().orEmpty()
        val fallbackPool = (listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-4-hydrogen") + liveModels)
            .distinct()
            .filter { it != primaryModel }

        for (candidate in fallbackPool.take(3)) {
            val retryResp = client.generateContent(
                model = candidate,
                apiKey = apiKey,
                prompt = prompt,
                systemInstruction = systemInstruction,
                historyContents = historyContents,
                imageBase64 = imageBase64,
                imageMimeType = imageMimeType,
                maxOutputTokens = maxOutputTokens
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
        val resolvedKey = if (apiKey.isNotBlank()) client.getEffectiveApiKey(apiKey) else client.getEffectiveApiKey(null)
        if (resolvedKey.isBlank()) {
            return@withContext Result.failure(
                Exception("API कुंजी खाली है! कृपया Google AI Studio से प्राप्त वैध कुंजी (AIza...) डालें।")
            )
        }

        // Step 1: Validate key directly via v1beta/models endpoint (instant, accurate)
        val liveModelsResult = client.fetchAvailableModels(resolvedKey)
        if (liveModelsResult.isFailure) {
            return@withContext Result.failure(
                liveModelsResult.exceptionOrNull() ?: Exception("API कुंजी मान्य नहीं है।")
            )
        }

        val liveModels = liveModelsResult.getOrNull().orEmpty()
        val targetModel = GeminiModelCatalog.migrateIfDeprecated(model)
        val effectiveModel = if (liveModels.isNotEmpty() && targetModel !in liveModels) {
            liveModels.first()
        } else {
            targetModel
        }

        // Step 2: Run one quick test generation
        try {
            val (usedModel, response) = executeWithModelFallback(
                requestedModel = effectiveModel,
                apiKey = resolvedKey,
                prompt = "नमस्ते, सिर्फ़ एक छोटे वाक्य में उत्तर दो।",
                maxOutputTokens = 48
            )

            if (response.isSuccessful) {
                val candidateText = response.body()?.candidates?.firstOrNull()?.content?.parts
                    ?.firstOrNull { !it.text.isNullOrBlank() }?.text
                Result.success("${candidateText ?: "कनेक्शन सफल!"} (मॉडल: $usedModel, कुल ${liveModels.size} मॉडल उपलब्ध)")
            } else {
                val errMsg = GeminiClient.parseErrorBody(response.code(), response.errorBody()?.string())
                Result.failure(Exception(errMsg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("नेटवर्क त्रुटि: ${e.localizedMessage ?: "इंटरनेट जांचें"}"))
        }
    }

    override suspend fun generateRaniReply(
        prompt: String,
        history: List<ChatMessage>,
        settings: UserSettings,
        memories: List<UserMemory>,
        learnedRules: List<LearnedRule>,
        ragChunks: List<RagKnowledgeChunk>,
        imageBase64: String?,
        imageMimeType: String
    ): Result<RaniPersonality.ParsedResponse> = withContext(Dispatchers.Default) {
        val apiKey = resolveApiKey(settings)
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                Exception("API कुंजी सेट नहीं है। सेटिंग्स में वैध Gemini API कुंजी जोड़ें या ऑफ़लाइन लोकल LLM (.litertlm / .task / .gguf) लोड करें।")
            )
        }

        try {
            val systemPrompt = RaniPersonality.buildSystemInstruction(
                persona = settings.persona,
                language = settings.language,
                lengthMode = settings.responseLengthMode,
                memories = if (settings.memoryEnabled) memories else emptyList(),
                learnedRules = learnedRules,
                ragChunks = ragChunks,
                customSystemPrompt = settings.customSystemPrompt
            )

            val historyContents = mutableListOf<Content>()
            if (settings.memoryEnabled) {
                history.takeLast(10).forEach { msg ->
                    val role = if (msg.sender == "USER") "user" else "model"
                    if (msg.text.isNotBlank()) {
                        historyContents.add(Content(role = role, parts = listOf(Part(text = msg.text))))
                    }
                }
            }

            val maxTokens = when (settings.responseLengthMode) {
                ResponseLengthMode.SHORT_FAST -> 240
                ResponseLengthMode.DETAILED_FRIENDLY -> 1024
            }

            val (usedModel, response) = executeWithModelFallback(
                requestedModel = settings.modelName,
                apiKey = apiKey,
                prompt = prompt,
                systemInstruction = systemPrompt,
                historyContents = historyContents,
                imageBase64 = imageBase64,
                imageMimeType = imageMimeType,
                maxOutputTokens = maxTokens
            )

            if (response.isSuccessful) {
                val text = response.body()?.candidates?.firstOrNull()?.content?.parts
                    ?.firstOrNull { !it.text.isNullOrBlank() }?.text
                if (!text.isNullOrBlank()) {
                    Result.success(RaniPersonality.parseResponse(text, engineLabel = usedModel))
                } else {
                    Result.failure(Exception("Gemini से खाली उत्तर मिला। कृपया दोबारा प्रयास करें।"))
                }
            } else {
                val friendlyMessage = GeminiClient.parseErrorBody(
                    response.code(),
                    response.errorBody()?.string()
                )
                Result.failure(Exception(friendlyMessage))
            }
        } catch (e: Exception) {
            Result.failure(Exception("नेटवर्क त्रुटि: ${e.localizedMessage ?: "इंटरनेट कनेक्शन जांचें।"}"))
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
            return@withContext Result.failure(
                Exception("Gemini API कुंजी सेट नहीं है। सेटिंग्स में कुंजी डालें या ऊपर से 1.5B लोकल कोडिंग ब्रेन लोड करें।")
            )
        }

        try {
            val systemPrompt = LocalCodingBrainCatalog.CODING_SYSTEM_INSTRUCTION
            val (_, response) = executeWithModelFallback(
                requestedModel = settings.modelName,
                apiKey = apiKey,
                prompt = "Target Language: $language\nRequest: $prompt",
                systemInstruction = systemPrompt
            )

            if (response.isSuccessful) {
                val text = response.body()?.candidates?.firstOrNull()?.content?.parts
                    ?.firstOrNull { !it.text.isNullOrBlank() }?.text
                Result.success(text ?: "// कोई कोड प्राप्त नहीं हुआ")
            } else {
                Result.failure(
                    Exception(GeminiClient.parseErrorBody(response.code(), response.errorBody()?.string()))
                )
            }
        } catch (e: Exception) {
            Result.failure(Exception("कोड असिस्टेंट त्रुटि: ${e.localizedMessage}"))
        }
    }
}
