package com.example.data.ai

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @param:Json(name = "contents") val contents: List<Content>,
    @param:Json(name = "systemInstruction") val systemInstruction: Content? = null,
    @param:Json(name = "generationConfig") val generationConfig: GenerationConfig? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    @param:Json(name = "role") val role: String? = null,
    @param:Json(name = "parts") val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    @param:Json(name = "text") val text: String
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    @param:Json(name = "temperature") val temperature: Float? = 0.8f,
    @param:Json(name = "topK") val topK: Int? = 40,
    @param:Json(name = "topP") val topP: Float? = 0.95f
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @param:Json(name = "candidates") val candidates: List<Candidate>? = null,
    @param:Json(name = "error") val error: GeminiError? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    @param:Json(name = "content") val content: Content? = null,
    @param:Json(name = "finishReason") val finishReason: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiError(
    @param:Json(name = "code") val code: Int? = null,
    @param:Json(name = "message") val message: String? = null,
    @param:Json(name = "status") val status: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiModelListResponse(
    @param:Json(name = "models") val models: List<GeminiModelInfo>? = null
)

@JsonClass(generateAdapter = true)
data class GeminiModelInfo(
    @param:Json(name = "name") val name: String,
    @param:Json(name = "displayName") val displayName: String? = null,
    @param:Json(name = "description") val description: String? = null,
    @param:Json(name = "supportedGenerationMethods") val supportedGenerationMethods: List<String>? = null
)

/**
 * Current official Google Gemini API models (Gemini 4, Helium, 3.x, and 2.5 active tiers).
 */
object GeminiModelCatalog {
    const val DEFAULT_MODEL = "gemini-3.8-flash"

    val defaultModels: List<String> = listOf(
        "gemini-3.8-flash",
        "gemini-4-hydrogen",
        "gemini-helium",
        "gemini-4-neon",
        "gemini-4-carbon",
        "gemini-3.7-flash",
        "gemini-3.6-flash",
        "gemini-3.5-flash-lite",
        "gemini-3.1-pro-preview",
        "gemini-3-flash-preview",
        "gemini-2.5-flash-lite"
    )

    private val deprecatedModels = setOf(
        "gemini-1.5-flash",
        "gemini-1.5-pro",
        "gemini-1.5-flash-8b",
        "gemini-1.0-pro",
        "gemini-pro",
        "gemini-2.5-pro",
        "gemini-2.5-flash"
    )

    fun migrateIfDeprecated(modelId: String?): String {
        val cleaned = modelId?.removePrefix("models/")?.trim().orEmpty()
        if (cleaned.isEmpty() || cleaned in deprecatedModels) {
            return DEFAULT_MODEL
        }
        return cleaned
    }
}
