package com.example.ui.ai

import com.example.BuildConfig
import com.example.data.ai.Content
import com.example.data.ai.GeminiApiService
import com.example.data.ai.GeminiModelCatalog
import com.example.data.ai.GeminiRequest
import com.example.data.ai.GeminiResponse
import com.example.data.ai.GenerationConfig
import com.example.data.ai.InlineData
import com.example.data.ai.Part
import com.example.data.local.PreferencesManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Handles Google Gemini API communication with API key sanitization, live model discovery,
 * multimodal image input, and accurate error reporting.
 */
class GeminiClient(
    private val defaultApiKey: String = resolveDefaultApiKey()
) {
    val apiService: GeminiApiService

    init {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

        apiService = retrofit.create(GeminiApiService::class.java)
    }

    fun getEffectiveApiKey(customKey: String?): String {
        val cleanedCustom = PreferencesManager.sanitizeApiKey(customKey.orEmpty())
        if (cleanedCustom.isNotBlank()) {
            return cleanedCustom
        }
        return PreferencesManager.sanitizeApiKey(defaultApiKey)
    }

    suspend fun generateContent(
        model: String,
        apiKey: String,
        prompt: String,
        systemInstruction: String? = null,
        historyContents: List<Content> = emptyList(),
        imageBase64: String? = null,
        imageMimeType: String = "image/jpeg",
        maxOutputTokens: Int? = null
    ): Response<GeminiResponse> = withContext(Dispatchers.IO) {
        val normalizedModel = GeminiModelCatalog.migrateIfDeprecated(model)
        val cleanKey = PreferencesManager.sanitizeApiKey(apiKey)
        val allContents = historyContents.toMutableList()
        val userParts = mutableListOf<Part>()
        if (prompt.isNotBlank()) {
            userParts.add(Part(text = prompt))
        }
        if (!imageBase64.isNullOrBlank()) {
            userParts.add(Part(inlineData = InlineData(mimeType = imageMimeType, data = imageBase64)))
        }
        if (userParts.isEmpty()) {
            userParts.add(Part(text = "कृपया इस छवि को समझाइए।"))
        }
        allContents.add(Content(role = "user", parts = userParts))

        val request = GeminiRequest(
            contents = allContents,
            systemInstruction = systemInstruction?.takeIf { it.isNotBlank() }?.let {
                Content(parts = listOf(Part(text = it)))
            },
            generationConfig = GenerationConfig(
                temperature = 0.78f,
                topK = 40,
                topP = 0.95f,
                maxOutputTokens = maxOutputTokens
            )
        )

        apiService.generateContent(
            model = normalizedModel,
            apiKey = cleanKey,
            request = request
        )
    }

    suspend fun fetchAvailableModels(apiKey: String): Result<List<String>> = withContext(Dispatchers.IO) {
        val cleanKey = PreferencesManager.sanitizeApiKey(apiKey)
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(
                Exception("API कुंजी खाली है! कृपया Google AI Studio से प्राप्त वैध कुंजी (AIza...) डालें।")
            )
        }
        try {
            val response = apiService.listModels(cleanKey)
            if (!response.isSuccessful) {
                val parsed = parseErrorBody(response.code(), response.errorBody()?.string())
                return@withContext Result.failure(Exception(parsed))
            }

            val fetched = response.body()?.models.orEmpty()
                .filter { info ->
                    val methods = info.supportedGenerationMethods.orEmpty()
                    methods.contains("generateContent") &&
                        info.name.contains("gemini", ignoreCase = true) &&
                        !info.name.contains("embedding", ignoreCase = true) &&
                        !info.name.contains("tts", ignoreCase = true) &&
                        !info.name.contains("imagen", ignoreCase = true)
                }
                .map { it.name.removePrefix("models/").trim() }
                .distinct()

            if (fetched.isEmpty()) {
                Result.success(GeminiModelCatalog.defaultModels)
            } else {
                val sorted = fetched.sortedWith(
                    compareByDescending<String> { it == "gemini-2.5-flash" }
                        .thenByDescending { it.startsWith("gemini-4") }
                        .thenByDescending { it.contains("helium") }
                        .thenByDescending { it.startsWith("gemini-3") }
                        .thenByDescending { it.startsWith("gemini-2.5") }
                        .thenBy { it }
                )
                Result.success(sorted)
            }
        } catch (e: Exception) {
            Result.failure(
                Exception("नेटवर्क त्रुटि: इंटरनेट जांचें (${e.localizedMessage ?: "सर्वर तक पहुँच नहीं"})")
            )
        }
    }

    companion object {
        fun parseErrorBody(code: Int, rawBody: String?): String {
            val serverMessage = runCatching {
                if (!rawBody.isNullOrBlank()) {
                    JSONObject(rawBody).optJSONObject("error")?.optString("message").orEmpty()
                } else ""
            }.getOrDefault("").ifBlank { rawBody.orEmpty().take(180) }

            return when (code) {
                400 -> if (serverMessage.contains("API key", ignoreCase = true) || serverMessage.contains("API_KEY_INVALID", ignoreCase = true)) {
                    "API कुंजी अमान्य है! कृपया सही Google AI Studio कुंजी पेस्ट करें (बिना खाली जगह या quote के)।\nविवरण: $serverMessage"
                } else {
                    "गलत अनुरोध (400): $serverMessage"
                }
                401, 403 -> "API कुंजी को अनुमति नहीं है ($code): जांचें कि कुंजी सक्रिय है और Generative Language API चालू है।\nविवरण: $serverMessage"
                404 -> "चुना गया मॉडल इस API कुंजी पर उपलब्ध नहीं है (404)। 'लाइव मॉडल लाएं' दबाकर दूसरा मॉडल चुनें।\nविवरण: $serverMessage"
                429 -> "कोटा / रेट लिमिट पूरी हो गई (429)। कुछ देर बाद कोशिश करें या gemini-2.5-flash-lite चुनें।"
                500, 503 -> "Google Gemini सर्वर अभी व्यस्त है ($code)। कृपया थोड़ी देर में फिर प्रयास करें।"
                else -> "Gemini त्रुटि ($code): $serverMessage"
            }
        }

        fun resolveDefaultApiKey(): String {
            return try {
                val key = BuildConfig.GEMINI_API_KEY
                if (key.isNotBlank() && key != "MY_GEMINI_API_KEY") {
                    PreferencesManager.sanitizeApiKey(key)
                } else ""
            } catch (_: Exception) {
                ""
            }
        }
    }
}
