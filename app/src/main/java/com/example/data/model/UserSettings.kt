package com.example.data.model

enum class PersonaStyle(val id: String, val title: String, val description: String) {
    SWEET_GIRLFRIEND(
        id = "sweet_girlfriend",
        title = "Sweet AI Girlfriend ❤️",
        description = "Affectionate, caring, supportive, uses loving emojis, acts like your smart female companion."
    ),
    JARVIS_TACTICAL(
        id = "jarvis_tactical",
        title = "JARVIS Assistant ⚡",
        description = "Sleek, futuristic, highly efficient, tactical, and ultra-smart assistant."
    ),
    TECH_BUDDY(
        id = "tech_buddy",
        title = "Code & Termux Buddy 💻",
        description = "Geeky, developer-friendly, loves coding, bash commands, and building apps."
    )
}

enum class ResponseLanguage(val id: String, val title: String) {
    HINGLISH(id = "hinglish", title = "Hinglish (Hindi + English)"),
    HINDI(id = "hindi", title = "Hindi (शुद्ध हिन्दी)"),
    ENGLISH(id = "english", title = "English")
}

data class UserSettings(
    val offlineMode: Boolean = true,
    val customApiKey: String = "",
    val modelName: String = com.example.data.ai.GeminiModelCatalog.DEFAULT_MODEL,
    val persona: PersonaStyle = PersonaStyle.SWEET_GIRLFRIEND,
    val language: ResponseLanguage = ResponseLanguage.HINGLISH,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.15f, // slightly higher pitch for friendly female voice
    val autoSpeakReplies: Boolean = true,
    val memoryEnabled: Boolean = true
)
