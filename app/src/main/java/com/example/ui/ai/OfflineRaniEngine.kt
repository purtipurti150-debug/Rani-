package com.example.ui.ai

import com.example.data.ai.RaniPersonality
import com.example.data.model.ChatMessage
import com.example.data.model.UserMemory
import com.example.data.model.UserSettings

/**
 * Legacy wrapper delegating strictly to [LocalToolRouter].
 * Fake if-else conversational replies have been completely removed.
 * Returns null/notice when called without a real LLM engine.
 */
object OfflineRaniEngine {
    fun generateReply(
        prompt: String,
        history: List<ChatMessage>,
        settings: UserSettings,
        memories: List<UserMemory>
    ): RaniPersonality.ParsedResponse {
        LocalToolRouter.tryHandleDeterministicTool(prompt)?.let { return it }
        return RaniPersonality.ParsedResponse(
            cleanText = "अभी कोई लोकल LLM मॉडल (.litertlm / .task / .gguf) लोड नहीं है और ऑनलाइन Gemini भी उपलब्ध नहीं है। असली जवाब पाने के लिए बाएँ ड्रॉअर से 'मॉडल व अपडेट सेंटर' खोलकर मॉडल लोड करें या ऑनलाइन मोड चुनें।",
            needsModelSetup = true,
            engineLabel = "मॉडल आवश्यक"
        )
    }
}
