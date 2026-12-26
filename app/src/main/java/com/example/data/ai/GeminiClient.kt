package com.example.data.ai

import com.example.data.model.ChatMessage
import com.example.data.model.UserSettings
import com.example.ui.ai.AiRepository
import com.example.ui.ai.AiRepositoryImpl

/**
 * Data layer delegate referencing [AiRepositoryImpl] in ui/ai.
 */
class GeminiClient(
    private val repository: AiRepository = AiRepositoryImpl()
) : AiRepository by repository
