package com.example.data.model

enum class PersonaStyle(val id: String, val title: String, val description: String) {
    SWEET_GIRLFRIEND(
        id = "sweet_girlfriend",
        title = "प्यारी AI साथी (रानी) ❤️",
        description = "स्नेही, देखभाल करने वाली, समझदार और हमेशा साथ देने वाली स्मार्ट AI साथी।"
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

data class UserSettings(
    val offlineMode: Boolean = true,
    val customApiKey: String = "",
    val modelName: String = com.example.data.ai.GeminiModelCatalog.DEFAULT_MODEL,
    val persona: PersonaStyle = PersonaStyle.SWEET_GIRLFRIEND,
    val language: ResponseLanguage = ResponseLanguage.HINDI,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.15f, // slightly higher pitch for friendly female voice
    val autoSpeakReplies: Boolean = true,
    val memoryEnabled: Boolean = true
)
