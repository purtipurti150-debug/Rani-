package com.example.data.model

import com.example.data.ai.GeminiModelCatalog

enum class PersonaStyle(val id: String, val title: String, val description: String) {
    SWEET_GIRLFRIEND(
        id = "sweet_girlfriend",
        title = "प्यारी AI साथी (रानी) ❤️",
        description = "स्नेही, भावपूर्ण, मधुर और हमेशा साथ देने वाली स्मार्ट AI साथी।"
    ),
    JARVIS_TACTICAL(
        id = "jarvis_tactical",
        title = "जार्विस स्मार्ट असिस्टेंट ⚡",
        description = "तेज़, तार्किक, सटीक और भविष्य की तकनीक जैसा स्मार्ट सहायक।"
    ),
    TECH_BUDDY(
        id = "tech_buddy",
        title = "कोड व टर्मक्स गुरु 💻",
        description = "कोडिंग, एंड्रॉयड, पायथन और टर्मक्स कमांड्स में माहिर तकनीकी दोस्त।"
    )
}

enum class ResponseLanguage(val id: String, val title: String) {
    HINDI(id = "hindi", title = "हिन्दी (शुद्ध व सरल)"),
    HINGLISH(id = "hinglish", title = "हिंग्लिश (Hindi + English)"),
    ENGLISH(id = "english", title = "English")
}

enum class AiRoutingMode(val id: String, val titleHindi: String, val shortBadge: String) {
    AUTO_HYBRID(
        id = "auto_hybrid",
        titleHindi = "ऑटो हाइब्रिड (इंटरनेट हो तो Gemini, नहीं तो लोकल LLM)",
        shortBadge = "ऑटो हाइब्रिड"
    ),
    ONLINE_ONLY(
        id = "online_only",
        titleHindi = "ऑनलाइन Gemini (क्लाउड API)",
        shortBadge = "ऑनलाइन Gemini"
    ),
    LOCAL_ONLY(
        id = "local_only",
        titleHindi = "100% ऑफ़लाइन लोकल LLM (.litertlm / .task / .gguf)",
        shortBadge = "लोकल LLM"
    )
}

enum class ResponseLengthMode(val id: String, val titleHindi: String, val shortLabel: String) {
    SHORT_FAST(
        id = "short_fast",
        titleHindi = "छोटा और तेज़ जवाब",
        shortLabel = "छोटा/तेज़"
    ),
    DETAILED_FRIENDLY(
        id = "detailed_friendly",
        titleHindi = "विस्तार व दोस्ताना जवाब",
        shortLabel = "डिटेल/दोस्ताना"
    )
}

data class UserSettings(
    val offlineMode: Boolean = false,
    val aiRoutingMode: AiRoutingMode = AiRoutingMode.AUTO_HYBRID,
    val responseLengthMode: ResponseLengthMode = ResponseLengthMode.DETAILED_FRIENDLY,
    val maxContextTokens: Int = 2048,
    val customApiKey: String = "",
    val modelName: String = GeminiModelCatalog.DEFAULT_MODEL,
    val persona: PersonaStyle = PersonaStyle.SWEET_GIRLFRIEND,
    val language: ResponseLanguage = ResponseLanguage.HINDI,
    val speechRate: Float = 0.95f,
    val speechPitch: Float = 1.18f,
    val autoSpeakReplies: Boolean = true,
    val memoryEnabled: Boolean = true,
    val customSystemPrompt: String = "",
    val otaManifestUrl: String = "",
    val otaVersion: Int = 0,
    val wifiOnlyDownload: Boolean = true,
    val lastOtaSyncAt: Long = 0L
)
