package com.example.ui.ai

import com.example.data.model.ChatMessage
import com.example.data.model.ResponseLanguage
import com.example.data.model.UserMemory
import com.example.data.model.UserSettings

/**
 * Kept only for API compatibility. All real reasoning now runs via
 * HybridAiOrchestrator (Gemini API or On-Device LiteRT-LM / MediaPipe / llama.cpp LLM).
 */
object OfflineThinkingBrain {
    data class BrainResult(
        val thoughtSummary: String,
        val responseText: String
    )

    fun thinkAndReason(
        prompt: String,
        lower: String,
        history: List<ChatMessage>,
        settings: UserSettings,
        memories: List<UserMemory>,
        userName: String?
    ): BrainResult {
        val tool = LocalToolRouter.tryHandleDeterministicTool(prompt)
        if (tool != null) {
            return BrainResult(
                thoughtSummary = tool.thoughtSummary ?: "लोकल टूल द्वारा हल किया गया।",
                responseText = tool.cleanText
            )
        }
        return BrainResult(
            thoughtSummary = "नकली if-else जवाब हटाए गए हैं — असली LLM इंजन की प्रतीक्षा है।",
            responseText = "असली AI सोच और जवाब के लिए कृपया ऑनलाइन Gemini चालू करें या ऑफ़लाइन .litertlm / .task / .gguf मॉडल लोड करें।"
        )
    }
}
