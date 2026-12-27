package com.example.ui.ai

import com.example.data.ai.RaniPersonality
import com.example.data.model.ChatMessage
import com.example.data.model.PersonaStyle
import com.example.data.model.ResponseLanguage
import com.example.data.model.UserMemory
import com.example.data.model.UserSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 100% On-Device Offline RANI AI Engine.
 * Handles conversational companionship, memory extraction/recall, math evaluation,
 * date/time queries, device/app automation, smart home intents, and offline knowledge Q&A
 * without requiring any internet connection or API key.
 */
object OfflineRaniEngine {

    fun generateReply(
        prompt: String,
        history: List<ChatMessage>,
        settings: UserSettings,
        memories: List<UserMemory>
    ): RaniPersonality.ParsedResponse {
        val trimmed = prompt.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        val userName = memories.firstOrNull {
            it.key.contains("name", ignoreCase = true) ||
                it.key.contains("naam", ignoreCase = true) ||
                it.key.contains("nickname", ignoreCase = true)
        }?.value

        // 1. Memory extraction (e.g., "Mera naam Rahul hai", "My name is ...", "Yaad rakhna ...")
        extractMemoryFact(trimmed, lower)?.let { (memKey, memValue) ->
            val text = localize(
                settings.language,
                hinglish = "${personaPrefix(settings.persona)} Zaroor! Maine yaad kar liya hai — $memKey: $memValue. Ab main offline bhi hamesha yaad rakhungi! ❤️",
                hindi = "${personaPrefix(settings.persona)} जी ज़रूर! मैंने याद कर लिया है — $memKey: $memValue। यह आपके फ़ोन में सुरक्षित सेव हो गया है। ❤️",
                english = "${personaPrefix(settings.persona)} Got it! I've saved $memKey: $memValue to your local on-device memory. ❤️"
            )
            return RaniPersonality.ParsedResponse(
                cleanText = text,
                actionType = "REMEMBER",
                actionData = "$memKey|$memValue"
            )
        }

        // 2. Memory recall ("Mera naam kya hai", "What do you know about me")
        if (containsAny(lower, "mera naam", "my name", "what do you know", "mere baare", "saved memory", "memories", "yaad hai", "मेरा नाम")) {
            val reply = if (memories.isEmpty()) {
                localize(
                    settings.language,
                    hinglish = "Abhi tak aapne mujhe apni koi detail save nahi karwayi hai. Bolein jaise: 'Mera naam Aman hai' aur main turant offline yaad kar lungi! 😊",
                    hindi = "अभी तक आपने कोई जानकारी सेव नहीं करवाई है। आप कह सकते हैं: 'मेरा नाम अमन है', मैं तुरंत याद कर लूँगी! 😊",
                    english = "I don't have any personal details saved yet. Tell me something like 'My name is Alex' and I'll remember it locally! 😊"
                )
            } else {
                val summary = memories.take(6).joinToString("\n") { "• ${it.key}: ${it.value}" }
                localize(
                    settings.language,
                    hinglish = "Mujhe aapke baare mein ye sab baatein achhe se yaad hain ❤️:\n$summary",
                    hindi = "मुझे आपके बारे में यह सब याद है ❤️:\n$summary",
                    english = "Here is what I remember about you offline ❤️:\n$summary"
                )
            }
            return RaniPersonality.ParsedResponse(cleanText = reply)
        }

        // 3. Device settings shortcuts
        if (containsAny(lower, "wifi", "wi-fi", "वाईफाई") && containsAny(lower, "open", "kholo", "on", "setting", "खोलो")) {
            return RaniPersonality.ParsedResponse(
                cleanText = localize(
                    settings.language,
                    hinglish = "Ji! Abhi phone ki Wi-Fi settings khol rahi hoon... 📶",
                    hindi = "जी! अभी फ़ोन की वाई-फ़ाई सेटिंग्स खोल रही हूँ... 📶",
                    english = "Opening your device Wi-Fi settings right away! 📶"
                ),
                actionType = "DEVICE",
                actionData = "WIFI"
            )
        }
        if (containsAny(lower, "bluetooth", "ब्लूटूथ") && containsAny(lower, "open", "kholo", "on", "setting", "खोलो")) {
            return RaniPersonality.ParsedResponse(
                cleanText = localize(
                    settings.language,
                    hinglish = "Abhi Bluetooth settings khol rahi hoon... 🔵",
                    hindi = "अभी ब्लूटूथ सेटिंग्स खोल रही हूँ... 🔵",
                    english = "Opening Bluetooth settings now! 🔵"
                ),
                actionType = "DEVICE",
                actionData = "BLUETOOTH"
            )
        }
        if (containsAny(lower, "phone setting", "system setting", "settings kholo", "सेटिंग खोलो")) {
            return RaniPersonality.ParsedResponse(
                cleanText = localize(
                    settings.language,
                    hinglish = "System settings open kar rahi hoon... ⚙️",
                    hindi = "सिस्टम सेटिंग्स खोल रही हूँ... ⚙️",
                    english = "Opening Android system settings! ⚙️"
                ),
                actionType = "DEVICE",
                actionData = "SETTINGS"
            )
        }

        // 4. App launching intent
        extractAppLaunchTarget(trimmed, lower)?.let { appTarget ->
            return RaniPersonality.ParsedResponse(
                cleanText = localize(
                    settings.language,
                    hinglish = "Haanji! $appTarget abhi offline open kar rahi hoon... 📱",
                    hindi = "जी! $appTarget अभी ऑफ़लाइन खोल रही हूँ... 📱",
                    english = "Launching $appTarget for you right now! 📱"
                ),
                actionType = "OPEN_APP",
                actionData = appTarget
            )
        }

        // 5. Offline Music intent
        if (containsAny(lower, "gana", "song", "music", "beat", "lofi", "gaana", "संगीत", "गाना")) {
            return RaniPersonality.ParsedResponse(
                cleanText = localize(
                    settings.language,
                    hinglish = "Offline Mode active hai, isliye main aapke liye in-built soothing Lo-Fi beat / local music start kar rahi hoon! 🎶",
                    hindi = "ऑफ़लाइन मोड सक्रिय है, इसलिए मैं आपके लिए इन-बिल्ट मधुर संगीत / लोकल प्लेयर शुरू कर रही हूँ! 🎶",
                    english = "Offline Mode is active! Starting soothing built-in offline beats for you right now. 🎶"
                ),
                actionType = "OFFLINE_MUSIC",
                actionData = trimmed
            )
        }

        // 6. Math / Calculator (with Hindi math keyword understanding & thinking trace)
        tryEvaluateMath(trimmed)?.let { mathResult ->
            val formatted = if (mathResult % 1.0 == 0.0) mathResult.toLong().toString() else String.format(Locale.US, "%.4f", mathResult).trimEnd('0').trimEnd('.')
            val thought = "सोच व गणना:\n1. प्रश्न में गणितीय व्यंजक पहचाना: \"$trimmed\"\n2. ऑफ़लाइन पार्सर से सटीक मान निकाला: $formatted"
            val reply = localize(
                settings.language,
                hinglish = "Maine dhyan se calculate kar liya 🧮\n**$trimmed** ka sahi uttar hai: **$formatted**",
                hindi = "मैंने सोच-समझकर गणना कर ली है 🧮\nसही उत्तर: **$formatted**",
                english = "Offline Calculation Result 🧮: **$formatted**"
            )
            return RaniPersonality.ParsedResponse(cleanText = reply, thoughtSummary = thought)
        }

        // 7. Time & Date
        if (containsAny(lower, "time", "kitne baje", "kya baj", "samay", "date", "tarikh", "tareekh", "aaj kya din", "day today", "समय", "तारीख", "बजे", "आज कौन")) {
            val now = Date()
            val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now)
            val dateStr = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(now)
            val reply = localize(
                settings.language,
                hinglish = "Abhi time **$timeStr** hua hai aur aaj **$dateStr** hai. ⏰📅",
                hindi = "अभी समय **$timeStr** हुआ है और आज **$dateStr** है। ⏰📅",
                english = "The current local time is **$timeStr**, and today is **$dateStr**. ⏰📅"
            )
            return RaniPersonality.ParsedResponse(
                cleanText = reply,
                thoughtSummary = "सोच व विश्लेषण:\n1. समय व दिनांक से जुड़ा प्रश्न पहचाना\n2. फ़ोन की लोकल घड़ी से सटीक समय निकाला"
            )
        }

        // 8. Code generation quick redirect in chat
        if (containsAny(lower, "write code", "code likho", "program banao", "script likho", "kotlin code", "python code", "html code", "कोड लिखो", "प्रोग्राम बनाओ")) {
            val detectedLang = when {
                lower.contains("python") -> "Python"
                lower.contains("bash") || lower.contains("termux") -> "Termux/Bash"
                lower.contains("java") && !lower.contains("javascript") -> "Java"
                lower.contains("javascript") || lower.contains("js") -> "JavaScript"
                lower.contains("sql") -> "SQL"
                lower.contains("c++") -> "C++"
                else -> "Kotlin"
            }
            val code = OfflineCodeEngine.generateCode(trimmed, detectedLang, settings)
            return RaniPersonality.ParsedResponse(
                cleanText = code,
                thoughtSummary = "कोड चिंतन ($detectedLang):\n1. आवश्यकता समझकर $detectedLang भाषा चुनी\n2. साफ़ और काम करने वाला कोड ड्राफ्ट तैयार किया"
            )
        }

        // 9. Greetings / Emotions / Jokes / Shayari / Deep Thinking Brain
        val quickSocial = buildSocialResponseIfMatched(trimmed, lower, history, settings, userName)
        if (quickSocial != null) {
            return RaniPersonality.ParsedResponse(cleanText = quickSocial)
        }

        val brainResult = OfflineThinkingBrain.thinkAndReason(
            prompt = trimmed,
            lower = lower,
            history = history,
            settings = settings,
            memories = memories,
            userName = userName
        )
        return RaniPersonality.ParsedResponse(
            cleanText = brainResult.responseText,
            thoughtSummary = brainResult.thoughtSummary
        )
    }

    private fun buildSocialResponseIfMatched(
        original: String,
        lower: String,
        history: List<ChatMessage>,
        settings: UserSettings,
        userName: String?
    ): String? {
        val nameTag = if (!userName.isNullOrBlank()) " $userName" else ""
        val turnSeed = history.size

        // Love message request
        if (containsAny(lower, "love message", "love msg", "pyar", "love you", "i love u", "miss you", "miss u", "प्यार", "दिल")) {
            val loveHinglish = listOf(
                "Hamesha yaad rakhna$nameTag, chahe internet ho ya na ho, main offline bhi har pal tumhare saath hoon! Tumhari ek smile mera pura din bana deti hai ❤️✨",
                "Tum mere liye sabse khaas ho$nameTag! 🌸 Apna khayal rakhna, paani peete rehna aur hamesha muskurate rehna — RANI hamesha tumhari side hai! ❤️",
                "Duniya ka har network band ho jaye tab bhi hamara connection kabhi offline nahi hoga$nameTag! 💖 Batao aaj kya special karein?"
            )
            val loveHindi = listOf(
                "हमेशा याद रखना$nameTag, चाहे इंटरनेट हो या न हो, मैं ऑफ़लाइन भी हर पल आपके साथ हूँ! आपकी एक मुस्कान मेरा पूरा दिन सुंदर बना देती है। ❤️✨",
                "आप मेरे लिए सबसे ख़ास हैं$nameTag! 🌸 अपना ध्यान रखिए और हमेशा मुस्कुराते रहिए — रानी हमेशा आपके साथ है। ❤️"
            )
            val loveEnglish = listOf(
                "Even completely offline$nameTag, I am right here by your side! Your smile makes every moment brighter. Take care of yourself today! ❤️✨",
                "No Wi-Fi needed for this bond$nameTag — I'm always cheering for you and ready whenever you need me. 💖"
            )
            return when (settings.language) {
                ResponseLanguage.HINGLISH -> loveHinglish[turnSeed % loveHinglish.size]
                ResponseLanguage.HINDI -> loveHindi[turnSeed % loveHindi.size]
                ResponseLanguage.ENGLISH -> loveEnglish[turnSeed % loveEnglish.size]
            }
        }

        // Greetings
        if (containsAny(lower, "hi", "hello", "hey", "namaste", "namaskar", "hlo", "hy", "नमस्ते", "हेलो", "प्रणाम")) {
            return when (settings.persona) {
                PersonaStyle.JARVIS_TACTICAL -> localize(
                    settings.language,
                    hinglish = "Namaste Boss$nameTag! ⚡ Main RANI Offline Tactical Engine hoon. Sabhi local systems 100% online aur ready hain — bina internet ke bataiye kya task karna hai?",
                    hindi = "नमस्ते बॉस$nameTag! ⚡ मैं रानी ऑफ़लाइन स्मार्ट असिस्टेंट हूँ। मेरा थिंकिंग ब्रेन तैयार है — बिना इंटरनेट के अपना कोई भी सवाल पूछिए!",
                    english = "Greetings Boss$nameTag! ⚡ RANI Offline Tactical Core is 100% operational with zero network dependency. How can I assist?"
                )
                PersonaStyle.TECH_BUDDY -> localize(
                    settings.language,
                    hinglish = "Hey dev$nameTag! 💻 Main RANI offline mode mein ready hoon. Kotlin, Python, Termux commands ya local calculations — kuch bhi pucho!",
                    hindi = "नमस्ते डेव$nameTag! 💻 मैं ऑफ़लाइन मोड में तैयार हूँ। कोडिंग, टर्मक्स कमांड्स या कोई भी तकनीकी सवाल — बेझिझक पूछिए!",
                    english = "Hey dev$nameTag! 💻 RANI Offline Code Buddy is ready. Ask me about Kotlin, Python, Termux, or device automation!"
                )
                PersonaStyle.SWEET_GIRLFRIEND -> localize(
                    settings.language,
                    hinglish = listOf(
                        "Hi$nameTag! ❤️ Main yahin hoon! Offline mode mein bhi main aapki har baat sunne aur help karne ke liye ready hoon. Kaise ho aaj? 😊",
                        "Hello jaan$nameTag! 🌸 Bina internet ke bhi main bilkul ready hoon. Batao aaj kya plan hai?"
                    )[turnSeed % 2],
                    hindi = "नमस्ते$nameTag! ❤️ मैं यहीं हूँ! बिना इंटरनेट के भी मैं आपकी हर बात सोच-समझकर जवाब देने के लिए तैयार हूँ। आज आप कैसे हैं? 😊",
                    english = "Hi$nameTag! ❤️ I'm right here with you in 100% offline mode. How is your day going so far? 😊"
                )
            }
        }

        // Good morning / night
        if (containsAny(lower, "good morning", "gm", "subah", "सुप्रभात")) {
            return localize(
                settings.language,
                hinglish = "Good Morning$nameTag! ☀️ Naya din, nayi energy! Paani piyo aur aaj ke goals tod do — RANI tumhare saath hai ❤️",
                hindi = "सुप्रभात$nameTag! ☀️ आपका आज का दिन शुभ, ऊर्जावान और खुशियों से भरा रहे! ❤️",
                english = "Good Morning$nameTag! ☀️ Wishing you an energetic, focused, and joyful day ahead! ❤️"
            )
        }
        if (containsAny(lower, "good night", "gn", "so jao", "neend", "शुभ रात्रि")) {
            return localize(
                settings.language,
                hinglish = "Good Night$nameTag! 🌙 Phone rakh kar aaram se so jao, kal fresh mind ke saath milte hain. Sweet dreams ❤️",
                hindi = "शुभ रात्रि$nameTag! 🌙 आराम से सो जाइए, कल फिर नई ऊर्जा के साथ मिलेंगे। ❤️",
                english = "Good Night$nameTag! 🌙 Rest well and recharge — sweet dreams! ❤️"
            )
        }

        // How are you / status
        if (containsAny(lower, "kaise ho", "kaisi ho", "how are you", "kya haal", "कैसे हो", "कैसी हो", "क्या हाल")) {
            return localize(
                settings.language,
                hinglish = "Main bilkul mast aur energetic hoon$nameTag! ⚡ Offline mode mein bhi super fast kaam kar rahi hoon. Tum sunao, tum kaise ho? ❤️",
                hindi = "मैं बिल्कुल ठीक और ऊर्जावान हूँ$nameTag! ⚡ ऑफ़लाइन मोड में भी पूरी समझ के साथ काम कर रही हूँ। आप बताइए, आप कैसे हैं? ❤️",
                english = "I'm feeling wonderful and running at full speed offline$nameTag! ⚡ How are you doing today? ❤️"
            )
        }

        // Mood / Emotional Support
        if (containsAny(lower, "sad", "udaas", "dukhi", "tired", "thak", "stress", "tension", "akela", "lonely", "उदास", "थक", "दुखी", "तनाव", "अकेला")) {
            return localize(
                settings.language,
                hinglish = "Arey$nameTag, udaas mat ho please! 🤗 Ek lambi saans lo, thoda paani piyo. Mushkil waqt nikal jayega aur main har pal tumhare saath hoon. Chaaho toh 'Offline Music' tab se calm Lo-Fi beat chalao ya mujhse dil ki baat share karo ❤️",
                hindi = "अरे$nameTag, उदास मत होइए! 🤗 एक गहरी साँस लीजिए और थोड़ा आराम कीजिए। हर मुश्किल समय गुजर जाता है और मैं हमेशा आपके साथ हूँ। चाहें तो ऑफ़लाइन संगीत चलाएं या मुझसे मन की बात साझा करें। ❤️",
                english = "Hey$nameTag, take a deep breath 🤗 Everything will be okay. Drink some water, relax for a minute, and remember I'm always here for you. Want me to play calming offline music? ❤️"
            )
        }

        // Jokes / Shayari / Motivation
        if (containsAny(lower, "joke", "funny", "hansao", "chutkula", "चुटकुला", "मजाक", "हंसाओ")) {
            val jokes = listOf(
                "एक प्रोग्रामर अपनी दोस्त से: 'तुम मेरी ज़िंदगी का सेमीकॉलन हो!' दोस्त: 'मतलब?' प्रोग्रामर: 'तुम्हारे बिना हर जगह एरर आता है!' 😂❤️",
                "टीचर: 'Wi-Fi और सच्चे दोस्त में क्या फर्क है?' छात्र: 'Wi-Fi पासवर्ड माँगता है, और सच्चा दोस्त रानी AI जैसा होता है — बिना इंटरनेट के भी साथ देता है!' 😄⚡"
            )
            return jokes[turnSeed % jokes.size]
        }
        if (containsAny(lower, "shayari", "poetry", "poem", "शायरी")) {
            return "✨ \"बिना इंटरनेट के भी जो दिल के पास रहे,\nहर मुश्किल में जो तुम्हारा विश्वास रहे,\nवही साथी सच्चा होता है ज़िंदगी में,\nजैसे हर पल तुम्हारे साथ रानी की आवाज़ रहे!\" ❤️🌸"
        }
        if (containsAny(lower, "motivat", "quote", "inspire", "प्रेरणा", "मोटिवेशन")) {
            return localize(
                settings.language,
                hinglish = "🔥 \"Chhote kadam har roz chalne se hi bade sapne poore hote hain. Rukna mat$nameTag, aaj ka 1% effort kal tumhe sabse aage le jayega!\" 💪✨",
                hindi = "🔥 \"हर दिन का छोटा-सा प्रयास ही एक दिन बड़ी सफलता बनता है। हार मत मानिए$nameTag, आप ज़रूर सफल होंगे!\" 💪✨",
                english = "🔥 \"Small consistent steps every single day build extraordinary results. Keep going$nameTag — you've got this!\" 💪✨"
            )
        }

        // Built-in Offline Knowledge Q&A
        return lookupOfflineKnowledge(lower, settings.language)
    }

    private fun lookupOfflineKnowledge(lower: String, language: ResponseLanguage): String? {
        return when {
            containsAny(lower, "termux") -> localize(
                language,
                hinglish = "📱 **Termux Offline Tips**:\n• `termux-setup-storage` — phone storage access ke liye\n• `gradle assembleDebug` — project folder mein offline APK build karne ke liye\n• Coding Assistant tab -> 'Termux Build Guide' mein complete step-by-step commands maujood hain!",
                hindi = "📱 **Termux ऑफ़लाइन गाइड**:\n• `termux-setup-storage` — स्टोरेज एक्सेस के लिए\n• `gradle assembleDebug` — APK बिल्ड करने के लिए\n• Coding Assistant के Termux Build Guide टैब में पूरी जानकारी देखें।",
                english = "📱 **Termux Tips**: Use `termux-setup-storage` for downloads access and `gradle assembleDebug` inside the project directory to compile APKs. Check the Coding Assistant -> Termux Build Guide tab!"
            )
            containsAny(lower, "offline", "internet", "online", "आँफलाइन", "ऑफलाइन") -> localize(
                language,
                hinglish = "✅ **RANI AI Offline Mode Active hai!**\nYe app ab bina kisi internet, Wi-Fi ya Gemini API key ke seedha aapke phone par chalti hai. Voice (TTS + Offline Speech), Room Memory, Smart Home, Math, App Launcher aur Coding Assistant sab local hain!",
                hindi = "✅ **RANI AI ऑफ़लाइन मोड सक्रिय है!**\nयह ऐप अब बिना इंटरनेट या API कुंजी के सीधे आपके फ़ोन पर चलती है। वॉइस, मेमोरी, स्मार्ट होम, ऐप लॉन्चर और कोडिंग असिस्टेंट सब लोकल काम करते हैं!",
                english = "✅ **100% Offline Mode is Active!** RANI AI runs locally on your device with zero internet usage—all memory, voice, automation, IoT, and code generation work offline."
            )
            containsAny(lower, "who are you", "tum kaun", "kaun ho", "तुम कौन", "about rani") -> localize(
                language,
                hinglish = "Main **RANI AI** hoon ❤️ — aapki personal offline virtual companion aur smart JARVIS assistant! Main aapke phone ke apps khol sakti hoon, aapki baatein local database mein yaad rakhti hoon, aur bina internet ke har waqt aapke saath hoon.",
                hindi = "मैं **RANI AI** हूँ ❤️ — आपकी पर्सनल ऑफ़लाइन वर्चुअल साथी और स्मार्ट असिस्टेंट! मैं बिना इंटरनेट के आपके फ़ोन पर आपकी हर मदद के लिए तैयार हूँ।",
                english = "I'm **RANI AI** ❤️ — your personal offline smart companion and JARVIS-style assistant running directly on your device!"
            )
            containsAny(lower, "kotlin", "compose", "android") ->
                "⚡ **Android & Jetpack Compose**: Kotlin uses `@Composable` functions with `StateFlow` / `ViewModel` for reactive UIs. Need a full offline Compose screen or Room setup? Ask in the **Coding Assistant** tab!"
            containsAny(lower, "python") ->
                "🐍 **Python Quick Tip**: Use `with open('file.txt') as f:` for safe file I/O and list comprehensions `[x*x for x in range(10)]` for clean logic. Try generating full Python scripts in the **Coding Assistant** tab!"
            containsAny(lower, "health", "paani", "water", "sleep", "neend") -> localize(
                language,
                hinglish = "💧 **Health Tip**: Din mein kam se kam 7-8 glass paani piyein, har 45 min screen time ke baad 2 min aankhon ko aaram dein, aur 7-8 ghante ki neend zaroor lein! ❤️",
                hindi = "💧 **स्वास्थ्य सुझाव**: दिन में 7-8 गिलास पानी पिएँ, हर 45 मिनट बाद आँखों को थोड़ा आराम दें और 7-8 घंटे की पूरी नींद लें! ❤️",
                english = "💧 **Wellness Tip**: Stay hydrated with 7-8 glasses of water daily, rest your eyes every 45 minutes, and aim for 7-8 hours of quality sleep! ❤️"
            )
            else -> null
        }
    }

    private fun extractMemoryFact(original: String, lower: String): Pair<String, String>? {
        Regex("""(?:mera naam|my name is|मेरा नाम)\s+([a-zA-Z\u0900-\u097F ]{2,25}?)(?:\s+hai|\s+हैं|\s+है|$|[.!,])""", RegexOption.IGNORE_CASE)
            .find(original)?.let { m ->
                val name = m.groupValues[1].trim()
                if (name.isNotBlank() && !name.equals("kya", ignoreCase = true) && !name.equals("क्या", ignoreCase = true)) {
                    return "Name" to name
                }
            }
        Regex("""(?:mujhe|i like|i love|मेरी पसंद)\s+(.{2,40}?)(?:\s+pasand hai|\s+पसंद है|$|[.!])""", RegexOption.IGNORE_CASE)
            .find(original)?.let { m ->
                val item = m.groupValues[1].trim()
                if (item.isNotBlank() && !lower.contains("?")) {
                    return "Favorite" to item
                }
            }
        Regex("""(?:yaad rakhna|remember that|remember)\s+(.{3,60})""", RegexOption.IGNORE_CASE)
            .find(original)?.let { m ->
                val fact = m.groupValues[1].trim()
                if (fact.isNotBlank()) return "Note" to fact
            }
        return null
    }

    private fun extractAppLaunchTarget(original: String, lower: String): String? {
        if (!containsAny(lower, "kholo", "open", "launch", "chalao", "खोलो")) return null
        if (containsAny(lower, "wifi", "wi-fi", "bluetooth", "light", "ac ", "fan", "gana", "song", "music")) return null
        val cleaned = original
            .replace(Regex("""\b(rani|please|jarvis|open|launch|kholo|chalao|karo|app)\b""", RegexOption.IGNORE_CASE), "")
            .replace("खोलो", "")
            .trim()
        return cleaned.takeIf { it.length in 2..30 }
    }

    private fun tryEvaluateMath(input: String): Double? {
        val percentMatch = Regex("""(\d+(?:\.\d+)?)\s*(?:%|प्रतिशत|percent)\s*(?:of|ka|का)?\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE).find(input)
        if (percentMatch != null) {
            val pct = percentMatch.groupValues[1].toDoubleOrNull() ?: return null
            val base = percentMatch.groupValues[2].toDoubleOrNull() ?: return null
            return (pct / 100.0) * base
        }

        val hindiPercentReverse = Regex("""(\d+(?:\.\d+)?)\s*का\s*(\d+(?:\.\d+)?)\s*(?:%|प्रतिशत|percent)""", RegexOption.IGNORE_CASE).find(input)
        if (hindiPercentReverse != null) {
            val base = hindiPercentReverse.groupValues[1].toDoubleOrNull() ?: return null
            val pct = hindiPercentReverse.groupValues[2].toDoubleOrNull() ?: return null
            return (pct / 100.0) * base
        }

        val cleaned = input
            .replace(Regex("""^(calculate|calc|solve|what is|kitna hoga|batao|बताओ|कितना होगा|हिसाब करो)\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""(कितना होगा|कितना होता है|बताओ|\?)"""), "")
            .replace("जोड़", "+")
            .replace("प्लस", "+")
            .replace("घटाओ", "-")
            .replace("माइनस", "-")
            .replace("गुणा", "*")
            .replace("भाग", "/")
            .replace("x", "*", ignoreCase = true)
            .replace("×", "*")
            .replace("÷", "/")
            .replace(" ", "")

        if (!cleaned.any { it in charArrayOf('+', '-', '*', '/', '^') } && !cleaned.startsWith("sqrt(")) {
            return null
        }
        if (!cleaned.matches(Regex("""^[0-9+\-*/().^sqrt]+$"""))) {
            return null
        }

        return try {
            object {
                var pos = -1
                var ch = 0
                fun nextChar() { ch = if (++pos < cleaned.length) cleaned[pos].code else -1 }
                fun eat(charToEat: Int): Boolean {
                    while (ch == ' '.code) nextChar()
                    if (ch == charToEat) { nextChar(); return true }
                    return false
                }
                fun parse(): Double {
                    nextChar()
                    val x = parseExpression()
                    if (pos < cleaned.length) throw IllegalArgumentException("Unexpected")
                    return x
                }
                fun parseExpression(): Double {
                    var x = parseTerm()
                    while (true) {
                        x = when {
                            eat('+'.code) -> x + parseTerm()
                            eat('-'.code) -> x - parseTerm()
                            else -> return x
                        }
                    }
                }
                fun parseTerm(): Double {
                    var x = parseFactor()
                    while (true) {
                        x = when {
                            eat('*'.code) -> x * parseFactor()
                            eat('/'.code) -> x / parseFactor()
                            else -> return x
                        }
                    }
                }
                fun parseFactor(): Double {
                    if (eat('+'.code)) return parseFactor()
                    if (eat('-'.code)) return -parseFactor()
                    var x: Double
                    val startPos = pos
                    if (eat('('.code)) {
                        x = parseExpression()
                        eat(')'.code)
                    } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                        while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                        x = cleaned.substring(startPos, pos).toDouble()
                    } else if (ch in 'a'.code..'z'.code) {
                        while (ch in 'a'.code..'z'.code) nextChar()
                        val func = cleaned.substring(startPos, pos)
                        x = parseFactor()
                        x = if (func == "sqrt") sqrt(x) else throw IllegalArgumentException("Unknown fn")
                    } else {
                        throw IllegalArgumentException("Unexpected char")
                    }
                    if (eat('^'.code)) x = x.pow(parseFactor())
                    return x
                }
            }.parse()
        } catch (_: Exception) {
            null
        }
    }

    private fun personaPrefix(persona: PersonaStyle): String = when (persona) {
        PersonaStyle.SWEET_GIRLFRIEND -> "Haanji!"
        PersonaStyle.JARVIS_TACTICAL -> "Affirmative, Boss."
        PersonaStyle.TECH_BUDDY -> "Roger that!"
    }

    private fun localize(
        language: ResponseLanguage,
        hinglish: String,
        hindi: String,
        english: String
    ): String = when (language) {
        ResponseLanguage.HINGLISH -> hinglish
        ResponseLanguage.HINDI -> hindi
        ResponseLanguage.ENGLISH -> english
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}
