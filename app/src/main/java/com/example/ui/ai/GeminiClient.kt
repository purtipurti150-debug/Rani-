package com.example.ui.ai

import com.example.BuildConfig
import com.example.data.ai.Content
import com.example.data.ai.GeminiApiService
import com.example.data.ai.GeminiModelCatalog
import com.example.data.ai.GeminiRequest
import com.example.data.ai.GeminiResponse
import com.example.data.ai.GenerationConfig
import com.example.data.ai.Part
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Handles configuration, live model discovery, and communication for the Google Gemini API
 * using [BuildConfig.GEMINI_API_KEY] and customizable user credentials.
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
            .readTimeout(45, TimeUnit.SECONDS)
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

    /**
     * Determines the active API key, falling back to BuildConfig.GEMINI_API_KEY.
     */
    fun getEffectiveApiKey(customKey: String?): String {
        val trimmedCustom = customKey?.trim().orEmpty()
        if (trimmedCustom.isNotBlank()) {
            return trimmedCustom
        }
        return defaultApiKey
    }

    suspend fun generateContent(
        model: String,
        apiKey: String,
        prompt: String,
        systemInstruction: String? = null,
        historyContents: List<Content> = emptyList()
    ): Response<GeminiResponse> = withContext(Dispatchers.IO) {
        val normalizedModel = GeminiModelCatalog.migrateIfDeprecated(model)
        val allContents = historyContents.toMutableList()
        allContents.add(Content(role = "user", parts = listOf(Part(text = prompt))))

        val request = GeminiRequest(
            contents = allContents,
            systemInstruction = systemInstruction?.let { Content(parts = listOf(Part(it))) },
            generationConfig = GenerationConfig(temperature = 0.85f, topK = 40, topP = 0.95f)
        )

        apiService.generateContent(
            model = normalizedModel,
            apiKey = apiKey,
            request = request
        )
    }

    /**
     * Queries Google Gemini API `v1beta/models` to fetch all active `generateContent`-capable models.
     */
    suspend fun fetchAvailableModels(apiKey: String): Result<List<String>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(Exception("API Key khali hai! Pehle valid Gemini API key dalein."))
        }
        try {
            val response = apiService.listModels(apiKey)
            if (!response.isSuccessful) {
                val err = response.errorBody()?.string() ?: "HTTP ${response.code()}"
                return@withContext Result.failure(Exception("Models fetch failed (${response.code()}): $err"))
            }

            val fetched = response.body()?.models.orEmpty()
                .filter { info ->
                    val methods = info.supportedGenerationMethods.orEmpty()
                    methods.contains("generateContent") &&
                        info.name.contains("gemini", ignoreCase = true) &&
                        !info.name.contains("embedding", ignoreCase = true) &&
                        !info.name.contains("tts", ignoreCase = true)
                }
                .map { it.name.removePrefix("models/").trim() }
                .distinct()

            if (fetched.isEmpty()) {
                Result.success(GeminiModelCatalog.defaultModels)
            } else {
                // Prioritize newest models (4 -> helium -> 3.x -> 2.5 -> others)
                val sorted = fetched.sortedWith(
                    compareByDescending<String> { it.startsWith("gemini-4") }
                        .thenByDescending { it.contains("helium") }
                        .thenByDescending { it.startsWith("gemini-3") }
                        .thenByDescending { it.startsWith("gemini-2.5") }
                        .thenBy { it }
                )
                Result.success(sorted)
            }
        } catch (e: Exception) {
            Result.failure(Exception("Network error while fetching models: ${e.localizedMessage ?: "Check internet"}"))
        }
    }

    companion object {
        fun resolveDefaultApiKey(): String {
            return try {
                val key = BuildConfig.GEMINI_API_KEY
                if (key.isNotBlank() && key != "MY_GEMINI_API_KEY") key else ""
            } catch (_: Exception) {
                ""
            }
        }
    }
}
