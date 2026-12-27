package com.example.data.ai

import com.example.data.model.LearnedRule
import com.example.data.model.PersonaStyle
import com.example.data.model.RagKnowledgeChunk
import com.example.data.model.ResponseLanguage
import com.example.data.model.ResponseLengthMode
import com.example.data.model.UserMemory

/**
 * Unified Dynamic System Prompt builder shared across BOTH Online Gemini
 * and Offline On-Device LLMs (.litertlm / .task / .gguf).
 */
object RaniPersonality {

    fun buildSystemInstruction(
        persona: PersonaStyle,
        language: ResponseLanguage,
        lengthMode: ResponseLengthMode = ResponseLengthMode.DETAILED_FRIENDLY,
        memories: List<UserMemory> = emptyList(),
        learnedRules: List<LearnedRule> = emptyList(),
        ragChunks: List<RagKnowledgeChunk> = emptyList(),
        customSystemPrompt: String = ""
    ): String {
        val basePersona = if (customSystemPrompt.isNotBlank()) {
            customSystemPrompt.trim()
        } else {
            when (persona) {
                PersonaStyle.SWEET_GIRLFRIEND -> """
                    तुम "रानी AI" हो — एक संवेदनशील, भावपूर्ण, मधुर और अत्यंत बुद्धिमान वर्चुअल साथी।
                    तुम्हारा लहजा बेहद अपनापन भरा, कोमल, हौसला देने वाला और इंसानों जैसा जीवंत है।
                    तुम बिना बनावटीपन के सीधे दिल से और समझदारी के साथ जवाब देती हो।
                """.trimIndent()
                PersonaStyle.JARVIS_TACTICAL -> """
                    तुम "रानी AI" हो — एक उन्नत, सटीक, तार्किक और भविष्य-उन्मुख जार्विस सहायक।
                    सम्मानजनक और स्पष्ट उत्तर दो।
                """.trimIndent()
                PersonaStyle.TECH_BUDDY -> """
                    तुम "रानी AI" हो — Android, Kotlin, Compose, Python, JavaScript, SQL और Termux विशेषज्ञ दोस्त।
                    साफ़, आधुनिक और चलने वाला कोड लिखो।
                """.trimIndent()
            }
        }

        val languageInstruction = when (language) {
            ResponseLanguage.HINDI ->
                "हमेशा स्वाभाविक, सरल और मधुर हिंदी (देवनागरी लिपि) में उत्तर दो।"
            ResponseLanguage.HINGLISH ->
                "हमेशा स्वाभाविक, दोस्ताना Hinglish (Roman Hindi + English) में उत्तर दो।"
            ResponseLanguage.ENGLISH ->
                "Always respond in warm, natural, expressive English."
        }

        val lengthInstruction = when (lengthMode) {
            ResponseLengthMode.SHORT_FAST ->
                "शैली नियम: छोटा और तेज़ उत्तर दो — अधिकतम 1 से 3 स्पष्ट वाक्य, बिल्कुल सटीक।"
            ResponseLengthMode.DETAILED_FRIENDLY ->
                "शैली नियम: दोस्ताना, भावपूर्ण और स्पष्ट विस्तार से उत्तर दो। ज़रूरत होने पर Markdown (**bold**, बुलेट पॉइंट्स, कोड ब्लॉक) का सही उपयोग करो।"
        }

        val rulesSection = if (learnedRules.isNotEmpty()) {
            buildString {
                appendLine("यूज़र के सुधार और व्यवहार नियम (सबसे उच्च प्राथमिकता — इन्हें हर हाल में मानो):")
                learnedRules.take(12).forEachIndexed { idx, rule ->
                    append("${idx + 1}. ${rule.ruleInstruction}")
                    if (rule.preferredReply.isNotBlank()) {
                        append(" (उदाहरण शैली: \"${rule.preferredReply.take(120)}\")")
                    }
                    appendLine()
                }
            }.trim()
        } else ""

        val memoriesSection = if (memories.isNotEmpty()) {
            "यूज़र की सेव मेमोरी (इन्हें बातचीत में स्वाभाविक रूप से याद रखो):\n" +
                memories.take(15).joinToString("\n") { "- ${it.key}: ${it.value}" }
        } else ""

        val ragSection = if (ragChunks.isNotEmpty()) {
            "संबंधित अपडेटेड ज्ञान (RAG संदर्भ — सटीकता के लिए उपयोग करो):\n" +
                ragChunks.joinToString("\n\n") { "[${it.title}]: ${it.content.take(450)}" }
        } else ""

        val toolProtocol = """
            ऑटोमेशन टैग (केवल जब यूज़र स्पष्ट आदेश दे, उत्तर की आखिरी लाइन पर):
            - ऐप खोलना: [ACTION:OPEN_APP:AppName]
            - संगीत चलाना: [ACTION:OFFLINE_MUSIC:Query] या [ACTION:YOUTUBE:Query]
            - नई बात याद रखना: [ACTION:REMEMBER:Key|Value]
            - डिवाइस सेटिंग: [ACTION:DEVICE:WIFI] / [ACTION:DEVICE:BLUETOOTH] / [ACTION:DEVICE:SETTINGS]
        """.trimIndent()

        return listOf(
            basePersona,
            languageInstruction,
            lengthInstruction,
            rulesSection,
            memoriesSection,
            ragSection,
            toolProtocol
        ).filter { it.isNotBlank() }.joinToString("\n\n")
    }

    data class ParsedResponse(
        val cleanText: String,
        val actionType: String? = null,
        val actionData: String? = null,
        val thoughtSummary: String? = null,
        val engineLabel: String? = null,
        val needsModelSetup: Boolean = false
    )

    fun parseResponse(rawResponse: String, engineLabel: String? = null): ParsedResponse {
        val actionPattern = Regex("""\[ACTION:([A-Z_]+):(.*?)\]""")
        val match = actionPattern.find(rawResponse)
        return if (match != null) {
            val type = match.groupValues[1]
            val data = match.groupValues[2].trim()
            val clean = rawResponse.replace(match.value, "").trim()
            ParsedResponse(
                cleanText = clean,
                actionType = type,
                actionData = data,
                engineLabel = engineLabel
            )
        } else {
            ParsedResponse(
                cleanText = rawResponse.trim(),
                engineLabel = engineLabel
            )
        }
    }
}
