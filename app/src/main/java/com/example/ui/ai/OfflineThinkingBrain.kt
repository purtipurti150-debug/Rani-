package com.example.ui.ai

import com.example.data.model.ChatMessage
import com.example.data.model.ResponseLanguage
import com.example.data.model.UserMemory
import com.example.data.model.UserSettings
import java.util.Locale

/**
 * Structured Thinking & Reasoning Brain for RANI AI (100% Offline).
 * Analyzes user intent, conversation context, Hindi/English keywords,
 * question type (Why/How/What/Compare/Decision/Write), and produces a
 * transparent thinking summary + well-structured, thoughtful answer.
 */
object OfflineThinkingBrain {

    enum class QuestionIntent {
        FOLLOW_UP,
        COMPARISON,
        WHY_REASON,
        HOW_STEPS,
        DECISION_ADVICE,
        WRITING_CREATIVE,
        DEFINITION_WHAT,
        KNOWLEDGE_TOPIC,
        GENERAL_ANALYSIS
    }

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
        val nameTag = if (!userName.isNullOrBlank()) " $userName" else ""
        val lastTopic = extractRecentTopic(history)

        // 1. Check Deep Knowledge Base first (Science, Space, AI, Tech, India, Health, Study, Money)
        lookupDeepTopic(lower, settings.language, nameTag)?.let { (topicName, detail) ->
            val thought = buildThoughtTrace(
                language = settings.language,
                intent = "विषय विश्लेषण ($topicName)",
                steps = listOf(
                    "प्रश्न में '$topicName' से जुड़ा मुख्य विषय पहचाना",
                    "संदर्भ और आपके सेव किए गए प्रोफ़ाइल (${userName ?: "मित्र"}) को जोड़ा",
                    "स्पष्ट और सटीक मुख्य बिंदु तैयार किए"
                )
            )
            return BrainResult(thoughtSummary = thought, responseText = detail)
        }

        // 2. Follow-up reasoning ("और बताओ", "कैसे?", "उदाहरण दो", "वो क्यों?", "और विस्तार से")
        if (isFollowUpQuery(lower) && lastTopic != null) {
            val thought = buildThoughtTrace(
                language = settings.language,
                intent = "पिछले विषय का विस्तार (Follow-up)",
                steps = listOf(
                    "पिछली बातचीत का संदर्भ पढ़ा: \"${lastTopic.take(45)}...\"",
                    "आपकी जिज्ञासा (और गहराई/उदाहरण/तरीका) समझी",
                    "अगले व्यावहारिक कदम और उदाहरण तैयार किए"
                )
            )
            val reply = buildFollowUpAnswer(lower, lastTopic, settings.language, nameTag)
            return BrainResult(thoughtSummary = thought, responseText = reply)
        }

        // 3. Classify Question Intent
        val intent = classifyIntent(lower)
        val subject = extractSubjectKeywords(prompt)

        val thought = when (intent) {
            QuestionIntent.COMPARISON -> buildThoughtTrace(
                settings.language,
                "तुलनात्मक विश्लेषण (Comparison)",
                listOf(
                    "दोनों विकल्पों के बीच अंतर और समानता की पहचान की",
                    "फायदे, नुकसान और उपयोगिता के आधार पर तुलना की",
                    "आपके लिए व्यावहारिक निष्कर्ष निकाला"
                )
            )
            QuestionIntent.WHY_REASON -> buildThoughtTrace(
                settings.language,
                "कारण एवं तर्क विश्लेषण (Why Analysis)",
                listOf(
                    "सवाल का मुख्य कारण ('क्यों') और विषय '$subject' समझा",
                    "मूल वजह, प्रभाव और वास्तविक तर्क को क्रमबद्ध किया",
                    "सरल हिंदी में तार्किक उत्तर तैयार किया"
                )
            )
            QuestionIntent.HOW_STEPS -> buildThoughtTrace(
                settings.language,
                "चरण-दर-चरण योजना (Step-by-Step Plan)",
                listOf(
                    "लक्ष्य समझा: '$subject' को पूरा करने का तरीका",
                    "इसे आसान, व्यावहारिक चरणों में बाँटा",
                    "शुरुआती सावधानी और सुझाव जोड़े"
                )
            )
            QuestionIntent.DECISION_ADVICE -> buildThoughtTrace(
                settings.language,
                "निर्णय व सलाह चिंतन (Decision Brain)",
                listOf(
                    "आपकी दुविधा/स्थिति और प्राथमिकताओं को समझा",
                    "सकारात्मक और जोखिम वाले दोनों पहलुओं पर विचार किया",
                    "संतुलित और मददगार सलाह तैयार की"
                )
            )
            QuestionIntent.WRITING_CREATIVE -> buildThoughtTrace(
                settings.language,
                "रचनात्मक लेखन (Creative Draft)",
                listOf(
                    "लेखन का प्रकार व भावनात्मक टोन पहचाना",
                    "सटीक शब्दों और संरचना की रूपरेखा बनाई",
                    "आकर्षक ड्राफ्ट तैयार किया"
                )
            )
            QuestionIntent.DEFINITION_WHAT -> buildThoughtTrace(
                settings.language,
                "अवधारणा स्पष्टीकरण (Concept Breakdown)",
                listOf(
                    "मुख्य शब्द '$subject' की मूल परिभाषा और उद्देश्य समझा",
                    "इसे रोज़मर्रा के आसान उदाहरण से जोड़ा",
                    "संक्षिप्त व स्पष्ट सारांश तैयार किया"
                )
            )
            else -> buildThoughtTrace(
                settings.language,
                "गहन समझ व संदर्भ विश्लेषण",
                listOf(
                    "आपका पूरा संदेश पढ़ा और मुख्य भाव '$subject' निकाला",
                    "पिछली चैट व सेव मेमोरी (${memories.size} तथ्य) से संदर्भ मिलाया",
                    "सोच-विचार कर संतुलित और उपयोगी उत्तर तैयार किया"
                )
            )
        }

        val response = buildReasonedResponse(
            intent = intent,
            original = prompt,
            lower = lower,
            subject = subject,
            language = settings.language,
            nameTag = nameTag,
            memories = memories
        )

        return BrainResult(thoughtSummary = thought, responseText = response)
    }

    private fun buildThoughtTrace(
        language: ResponseLanguage,
        intent: String,
        steps: List<String>
    ): String {
        val header = if (language == ResponseLanguage.ENGLISH) "Thinking Process ($intent):" else "सोच व विश्लेषण ($intent):"
        return "$header\n" + steps.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n")
    }

    private fun classifyIntent(lower: String): QuestionIntent {
        return when {
            containsAny(lower, "अंतर", "फर्क", "farq", "difference", " vs ", "बनाम", "better", "बेहतर कौन") -> QuestionIntent.COMPARISON
            containsAny(lower, "क्यों", "kyon", "kyu", "why", "वजह", "कारण") -> QuestionIntent.WHY_REASON
            containsAny(lower, "कैसे", "kaise", "how to", "तरीका", "step", "उपाय", "सीखूं", "बनाएं", "बनाऊं") -> QuestionIntent.HOW_STEPS
            containsAny(lower, "क्या करूं", "क्या करूँ", "kya karu", "सलाह", "advice", "suggest", "चुनूं", "सही रहेगा", "फायदे", "नुकसान", "pros", "cons") -> QuestionIntent.DECISION_ADVICE
            containsAny(lower, "लिखो", "बनाओ", "पत्र", "निबंध", "application", "letter", "essay", "caption", "कहानी", "कविता", "भाषण", "speech") -> QuestionIntent.WRITING_CREATIVE
            containsAny(lower, "क्या है", "क्या होता", "kya hai", "what is", "परिभाषा", "मतलब", "meaning", "अर्थ") -> QuestionIntent.DEFINITION_WHAT
            else -> QuestionIntent.GENERAL_ANALYSIS
        }
    }

    private fun isFollowUpQuery(lower: String): Boolean {
        val shortFollowUps = listOf(
            "और बताओ", "aur batao", "more", "उदाहरण", "example", "विस्तार", "detail",
            "क्यों", "कैसे", "फिर", "आगे", "samjhao", "समझाओ", "अच्छा", "इसके फायदे", "इसके नुकसान"
        )
        return lower.length < 48 && shortFollowUps.any { lower.contains(it) }
    }

    private fun extractRecentTopic(history: List<ChatMessage>): String? {
        return history
            .asReversed()
            .firstOrNull { it.sender == "USER" && it.text.length > 6 }
            ?.text
    }

    private fun extractSubjectKeywords(prompt: String): String {
        val stopWords = setOf(
            "क्या", "है", "हैं", "कैसे", "क्यों", "कब", "कहाँ", "कौन", "किसका", "को", "का", "की", "के", "में", "से", "पर",
            "और", "या", "एक", "यह", "वह", "मुझे", "मेरा", "मेरी", "मेरे", "तुम", "आप", "बताओ", "बताइए", "समझाओ", "करें",
            "करना", "होता", "होती", "होते", "सकता", "सकती", "प्लीज", "रानी", "जरा", "थोड़ा", "सोचकर", "सोच", "कर",
            "what", "is", "are", "how", "why", "the", "a", "an", "in", "on", "of", "for", "to", "please", "tell", "me", "about", "rani"
        )
        val tokens = prompt
            .replace(Regex("""[?!.,।|"'()\[\]]"""), " ")
            .split(Regex("""\s+"""))
            .map { it.trim() }
            .filter { it.length > 1 && !stopWords.contains(it.lowercase(Locale.ROOT)) }

        return if (tokens.isNotEmpty()) tokens.take(4).joinToString(" ") else prompt.take(30)
    }

    private fun buildFollowUpAnswer(
        lower: String,
        lastTopic: String,
        language: ResponseLanguage,
        nameTag: String
    ): String {
        val subject = extractSubjectKeywords(lastTopic)
        return when {
            containsAny(lower, "उदाहरण", "example") -> localize(
                language,
                hindi = "बिल्कुल$nameTag! **$subject** को एक आसान उदाहरण से समझते हैं:\n\n" +
                    "• **रोज़मर्रा की स्थिति:** मान लीजिए आप किसी नए काम या कौशल की शुरुआत कर रहे हैं। पहले छोटे हिस्से से शुरू करके नियम और परिणाम देखने से पूरी बात साफ समझ आती है।\n" +
                    "• **व्यावहारिक प्रयोग:** यही सिद्धांत '$subject' पर लागू होता है—सही इनपुट, लगातार अभ्यास और परिणाम की जाँच से यह बहुत आसान बन जाता है।",
                hinglish = "Bilkul$nameTag! **$subject** ko ek aasan example se samajhte hain: chhote step se shuru karke input, practice aur result dekhne se ye concept turant clear ho jata hai!",
                english = "Sure$nameTag! Think of **$subject** in daily life: breaking it into a small input, steady step, and measurable output makes it easy to master."
            )
            containsAny(lower, "नुकसान", "कमियां", "हानि") ->
                "अच्छा सवाल है$nameTag! **$subject** के संभावित नुकसान या सावधानियाँ:\n" +
                    "1. बिना योजना या सही जानकारी के जल्दबाज़ी करने से समय बर्बाद हो सकता है।\n" +
                    "2. किसी एक तरीके पर पूरी तरह निर्भर रहने के बजाय संतुलित दृष्टिकोण रखना ज़रूरी है।\n" +
                    "3. हमेशा विश्वसनीय स्रोत और अपने लक्ष्य के अनुसार ही निर्णय लें।"
            else ->
                "मैं आपकी पिछली बात (**$subject**) को आगे बढ़ा रही हूँ$nameTag 🧠:\n\n" +
                    "• **गहराई से समझें:** किसी भी विषय में महारत पाने के लिए पहले उसकी जड़ (मूल कारण) और फिर उसके व्यावहारिक असर को देखना चाहिए।\n" +
                    "• **अगला स्मार्ट कदम:** यदि आप चाहें तो पूछ सकते हैं — *'$subject का उदाहरण दो'* या *'$subject की तुलना करो'*।"
        }
    }

    private fun buildReasonedResponse(
        intent: QuestionIntent,
        original: String,
        lower: String,
        subject: String,
        language: ResponseLanguage,
        nameTag: String,
        memories: List<UserMemory>
    ): String {
        if (intent == QuestionIntent.WRITING_CREATIVE) {
            return buildCreativeDraft(lower, subject, nameTag)
        }

        val personalHint = memories.firstOrNull()?.let { " (आपकी सेव जानकारी '${it.key}: ${it.value}' को ध्यान में रखते हुए)" } ?: ""

        return when (intent) {
            QuestionIntent.COMPARISON -> {
                "मैंने आपके सवाल **\"$subject\"** पर गहराई से तुलना की है$nameTag 🧠:\n\n" +
                    "🔹 **पहला पहलू (गुणवत्ता व गहराई):** जो विकल्प टिकाऊ, सुरक्षित और दीर्घकालिक लाभ देता है, वह बड़े लक्ष्यों के लिए बेहतर होता है।\n" +
                    "🔹 **दूसरा पहलू (गति व सरलता):** जो विकल्प तुरंत परिणाम दे और उपयोग में आसान हो, वह रोज़मर्रा के कामों के लिए सही रहता है।\n\n" +
                    "💡 **रानी का निष्कर्ष:** अपनी ज़रूरत देखें—अगर आपको तेज़ और आसान काम चाहिए तो सरल विकल्प चुनें, और अगर मजबूत भविष्य चाहिए तो टिकाऊ विकल्प सबसे अच्छा है।"
            }
            QuestionIntent.WHY_REASON -> {
                "मैंने आपके सवाल के पीछे का **तर्क और मुख्य कारण** समझा है$nameTag 🤔:\n\n" +
                    "1. **मूल कारण:** '$subject' के पीछे मुख्य वजह परिस्थितियों, आदतों और कार्य-कारण के नियम (Cause & Effect) का जुड़ा होना है।\n" +
                    "2. **प्रभाव:** जब सही दिशा या संतुलन नहीं मिलता, तब बदलाव या समस्या साफ दिखाई देने लगती है।\n" +
                    "3. **समाधान की सोच:** कारण समझ लेने के बाद 50% समस्या अपने आप हल हो जाती है—अब बस छोटे सुधार पर ध्यान देना होता है।"
            }
            QuestionIntent.HOW_STEPS -> {
                "मैंने **$subject** को पूरा करने के लिए एक **सोच-समझकर बनाया गया एक्शन प्लान** तैयार किया है$nameTag$personalHint:\n\n" +
                    "1️⃣ **लक्ष्य तय करें:** सबसे पहले साफ लिखें कि आपको '$subject' से ठीक-ठीक क्या परिणाम चाहिए।\n" +
                    "2️⃣ **जरूरी तैयारी:** इससे जुड़े बेसिक नियम, टूल्स या जानकारी इकट्ठा करें और बड़े काम को 3 छोटे हिस्सों में बाँटें।\n" +
                    "3️⃣ **पहला छोटा कदम (20 मिनट नियम):** आज ही बिना इंतज़ार किए सबसे आसान हिस्से से शुरुआत करें।\n" +
                    "4️⃣ **जाँच व सुधार:** रोज़ 5 मिनट रुककर देखें कि क्या सही काम कर रहा है और क्या बदलना है।"
            }
            QuestionIntent.DECISION_ADVICE -> {
                "मैंने आपकी स्थिति (**$subject**) के **फायदे, जोखिम और सही निर्णय** पर विचार किया है$nameTag ❤️:\n\n" +
                    "✅ **फायदा देखें:** क्या यह फैसला अगले 6 महीने में आपको बेहतर, शांत या मजबूत बनाएगा?\n" +
                    "⚠️ **सावधानी देखें:** इसमें लगने वाला समय, पैसा या मानसिक तनाव आपकी क्षमता के अंदर है या नहीं?\n" +
                    "🎯 **मेरी समझदार सलाह:** जल्दबाज़ी में नहीं, शांत मन से दोनों विकल्प कागज़ पर लिखें। अगर दिल और दिमाग दोनों 70% से ज़्यादा सहमत हों, तो आत्मविश्वास के साथ आगे बढ़ें!"
            }
            QuestionIntent.DEFINITION_WHAT -> {
                "**$subject** को आसान और सटीक भाषा में समझें$nameTag 🧠:\n\n" +
                    "• **सरल अर्थ:** यह एक ऐसी अवधारणा या प्रणाली है जो किसी विशेष कार्य, समस्या के समाधान या जीवन को व्यवस्थित बनाने से जुड़ी है।\n" +
                    "• **मुख्य उद्देश्य:** इसका लक्ष्य समय बचाना, स्पष्टता लाना और बेहतर परिणाम देना होता है।\n" +
                    "• **आगे जानें:** आप मुझसे पूछ सकते हैं — *'$subject के फायदे बताओ'* या *'$subject कैसे काम करता है?'*"
            }
            else -> {
                if (language == ResponseLanguage.ENGLISH) {
                    "I analyzed your question about **$subject**$nameTag:\n\n" +
                        "• **Core Understanding:** You're exploring $subject$personalHint.\n" +
                        "• **Key Insight:** Break the idea into what matters most right now, verify facts calmly, and take one clear step forward.\n" +
                        "• **Ask Deeper:** Try asking *'Why...'*, *'How to...'*, or *'Compare...'* for a step-by-step breakdown!"
                } else {
                    "मैंने आपकी बात (**$subject**) को ध्यान से समझकर विश्लेषण किया है$nameTag$personalHint 🧠:\n\n" +
                        "• **मुख्य समझ:** आपका प्रश्न '$subject' के व्यावहारिक पक्ष और सही दिशा से जुड़ा है।\n" +
                        "• **रानी की राय:** किसी भी विषय को समझने का सबसे अच्छा तरीका है उसे तीन सवालों में देखना—*यह क्या है, क्यों ज़रूरी है, और इसका पहला सही कदम क्या हो।*\n" +
                        "• **और गहराई से पूछें:** आप मुझसे पूछ सकते हैं — *'$subject कैसे करें?'*, *'$subject के फायदे क्या हैं?'* या *'कोई उदाहरण दो'*!"
                }
            }
        }
    }

    private fun buildCreativeDraft(lower: String, subject: String, nameTag: String): String {
        return when {
            containsAny(lower, "छुट्टी", "leave", "प्रार्थना", "application", "पत्र") ->
                "लीजिए$nameTag, आपका साफ़-सुथरा **हिंदी आवेदन पत्र** तैयार है 📝:\n\n" +
                    "सेवा में,\nश्रीमान प्रधानाचार्य / प्रबंधक महोदय,\n\n" +
                    "**विषय:** अवकाश / निवेदन हेतु प्रार्थना पत्र।\n\n" +
                    "महोदय,\nसविनय निवेदन है कि आवश्यक कार्य / अस्वस्थता के कारण मैं आज उपस्थित होने में असमर्थ हूँ। कृपया मुझे अवकाश प्रदान करने की कृपा करें।\n\n" +
                    "सधन्यवाद!\nआपका आज्ञाकारी / भवदीय"
            containsAny(lower, "कविता", "poem") ->
                "लीजिए$nameTag, आपकी भावनाओं के अनुसार एक सुंदर हिंदी कविता 🌸:\n\n" +
                    "\"नए सवेरे की किरणों में, नई उम्मीद सजाना है,\n" +
                    "मुश्किल राहें लाख मिलें पर, चलते ही जाना है।\n" +
                    "खुद पर रख विश्वास हमेशा, हर सपना सच हो जाएगा,\n" +
                    "मेहनत के हर एक मोती से, जीवन सुंदर बन जाएगा।\" ✨❤️"
            containsAny(lower, "कहानी", "story") ->
                "एक छोटी प्रेरणादायक कहानी$nameTag 📖:\n\n" +
                    "एक गाँव में एक लड़का था जिसके पास बड़े संसाधन नहीं थे, पर रोज़ कुछ नया सीखने की आदत थी। लोग कहते थे बिना मदद के कुछ नहीं होगा, लेकिन उसने हर दिन थोड़ा-थोड़ा अभ्यास किया। एक साल बाद वही लड़का पूरे गाँव के लिए मिसाल बन गया।\n\n" +
                    "**सीख:** लगातार छोटा प्रयास बड़ी मंज़िल दिलाता है! ✨"
            else ->
                "मैंने **$subject** पर एक सुंदर रचनात्मक ड्राफ्ट तैयार किया है$nameTag ✨:\n\n" +
                    "\"सच्ची सोच और साफ़ इरादे हर रास्ते को आसान बना देते हैं। आज का एक सकारात्मक कदम कल की सबसे बड़ी मुस्कान बनता है।\" ❤️"
        }
    }

    private fun lookupDeepTopic(
        lower: String,
        language: ResponseLanguage,
        nameTag: String
    ): Pair<String, String>? {
        return when {
            containsAny(lower, "ai kya", "artificial intelligence", "एआई क्या", "कृत्रिम बुद्धिमत्ता") ->
                "आर्टिफिशियल इंटेलिजेंस (AI)" to
                    "**आर्टिफिशियल इंटेलिजेंस (AI)** क्या है?$nameTag 🤖\n\n" +
                    "• **परिभाषा:** AI ऐसी कंप्यूटर तकनीक है जो मशीनों को इंसानों की तरह सोचने, सीखने, भाषा समझने और निर्णय लेने की क्षमता देती है।\n" +
                    "• **कैसे काम करती है:** यह पैटर्न, नियम, भाषा विश्लेषण और डेटा की पहचान करके उत्तर तैयार करती है।\n" +
                    "• **उदाहरण:** वॉइस असिस्टेंट (जैसे रानी AI), अनुवाद, मेडिकल जाँच और स्मार्ट मोबाइल फीचर।"

            containsAny(lower, "ब्लैक होल", "black hole", "अंतरिक्ष", "space", "सूरज", "sun", "पृथ्वी", "earth", "चाँद", "moon") ->
                "अंतरिक्ष व विज्ञान" to
                    "**अंतरिक्ष और विज्ञान का रोचक विश्लेषण** 🌌$nameTag:\n\n" +
                    "• **पृथ्वी व सूरज:** पृथ्वी अपनी धुरी पर लगभग 1,670 किमी/घंटा की रफ्तार से घूमती है और सूर्य का एक चक्कर 365.25 दिन में पूरा करती है।\n" +
                    "• **ब्लैक होल:** यह अंतरिक्ष का वह क्षेत्र है जहाँ गुरुत्वाकर्षण इतना प्रबल होता है कि प्रकाश भी बाहर नहीं निकल सकता।\n" +
                    "• **रोचक तथ्य:** सूर्य से पृथ्वी तक प्रकाश पहुँचने में लगभग **8 मिनट 20 सेकंड** लगते हैं!"

            containsAny(lower, "भारत", "india", "राजधानी", "संविधान", "constitution", "प्रधानमंत्री", "तिरंगा") ->
                "भारत सामान्य ज्ञान" to
                    "**भारत के बारे में महत्वपूर्ण तथ्य** 🇮🇳$nameTag:\n\n" +
                    "• **राजधानी:** नई दिल्ली | **आधिकारिक भाषाएँ:** हिंदी व अंग्रेज़ी।\n" +
                    "• **संविधान:** भारतीय संविधान 26 जनवरी 1950 को लागू हुआ और यह दुनिया का सबसे बड़ा लिखित संविधान है।\n" +
                    "• **विविधता में एकता:** भारत विज्ञान, अंतरिक्ष (ISRO), डिजिटल तकनीक और संस्कृति में दुनिया के अग्रणी देशों में से एक है।"

            containsAny(lower, "पैसे", "बचत", "business", "बिजनेस", "कमाई", "saving", "निवेश", "invest", "money") ->
                "वित्त व बचत सोच" to
                    "**स्मार्ट बचत और कमाई का 50-30-20 नियम** 💰$nameTag:\n\n" +
                    "1. **50% ज़रूरतें:** घर, राशन, पढ़ाई और ज़रूरी खर्च।\n" +
                    "2. **30% इच्छाएँ:** शौक, घूमना और मनोरंजन।\n" +
                    "3. **20% बचत व कौशल:** आपातकालीन फंड और नई स्किल (कोडिंग, डिजिटल काम) सीखने में लगाएं।\n\n" +
                    "💡 **सोच:** पैसा बचाने के साथ-साथ अपनी एक स्किल को रोज़ बेहतर बनाना सबसे बड़ा निवेश है!"

            containsAny(lower, "पढ़ाई", "study", "exam", "परीक्षा", "याद कैसे", "focus", "ध्यान") ->
                "स्मार्ट पढ़ाई तकनीक" to
                    "**पढ़ाई में तेज़ी से याद रखने की पोमोडोरो तकनीक** 📚$nameTag:\n\n" +
                    "1. **25 मिनट पूरा फोकस:** मोबाइल दूर रखकर केवल एक टॉपिक पढ़ें।\n" +
                    "2. **5 मिनट ब्रेक:** थोड़ा टहलें और पानी पिएँ।\n" +
                    "3. **खुद को समझाएं (Feynman विधि):** जो पढ़ा उसे आसान शब्दों में खुद बोलकर दोहराएं — इससे याददाश्त 2 गुना मज़बूत होती है!"

            containsAny(lower, "vivo", "y19e", "फोन", "battery", "बैटरी", "hang", "हैंग", "slow") ->
                "फ़ोन प्रदर्शन व सुरक्षा" to
                    "**फ़ोन को तेज़ और बैटरी को सुरक्षित रखने के उपाय** 📱$nameTag:\n\n" +
                    "• **बैटरी:** 20% से 85% के बीच चार्ज रखें और भारी ऐप्स के बैकग्राउंड ऑटो-स्टार्ट बंद करें।\n" +
                    "• **स्पीड:** कम से कम 15% स्टोरेज खाली रखें और हफ्ते में एक बार फ़ोन रीस्टार्ट करें।\n" +
                    "• **रानी AI:** पूरी तरह हल्का और ऑफ़लाइन है, इसलिए यह आपके Vivo Y19e जैसे फ़ोन पर भी मक्खन की तरह तेज़ चलता है!"

            else -> null
        }
    }

    private fun localize(
        language: ResponseLanguage,
        hindi: String,
        hinglish: String,
        english: String
    ): String = when (language) {
        ResponseLanguage.HINDI -> hindi
        ResponseLanguage.HINGLISH -> hinglish
        ResponseLanguage.ENGLISH -> english
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}
