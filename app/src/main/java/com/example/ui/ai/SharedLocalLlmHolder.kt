package com.example.ui.ai

import android.content.Context

/**
 * Application-scoped holder ensuring Chat and Coding Assistant share ONE single
 * on-device LLM engine instance (.litertlm / .task / .gguf), preventing double RAM usage on 5 GB devices.
 */
object SharedLocalLlmHolder {
    @Volatile
    private var instance: LocalLlmCodingEngine? = null

    fun get(context: Context): LocalLlmCodingEngine {
        return instance ?: synchronized(this) {
            instance ?: LocalLlmCodingEngine(context.applicationContext).also { instance = it }
        }
    }
}
