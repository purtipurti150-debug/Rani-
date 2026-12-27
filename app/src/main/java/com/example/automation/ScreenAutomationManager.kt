package com.example.automation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import kotlinx.coroutines.delay

sealed class ScreenAction {
    data class OpenAppAndType(
        val appName: String?,
        val textToType: String,
        val autoSend: Boolean = false
    ) : ScreenAction()

    data class ClickByText(
        val appName: String?,
        val targetText: String
    ) : ScreenAction()

    data class TapCoordinates(
        val x: Float,
        val y: Float
    ) : ScreenAction()

    data object TapCenter : ScreenAction()
    data class Swipe(val direction: String) : ScreenAction()
    data class GlobalNav(val action: String) : ScreenAction()
}

data class ScreenExecutionResult(
    val handled: Boolean,
    val success: Boolean,
    val message: String,
    val thoughtSummary: String,
    val needsAccessibilitySetup: Boolean = false
)

/**
 * Parses Hindi/Hinglish/English voice & chat commands for screen touching, scrolling,
 * button clicking, and opening another app to type messages on screen, then executes them
 * via [RaniAccessibilityService] and [AppLauncherHelper].
 */
class ScreenAutomationManager(
    private val context: Context,
    private val appLauncherHelper: AppLauncherHelper
) {

    fun isServiceActive(): Boolean = RaniAccessibilityService.isAccessibilityEnabled(context)

    fun parseCommand(rawPrompt: String): ScreenAction? {
        val trimmed = rawPrompt.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()

        // 1. Scroll / Swipe commands
        if (lower.contains("स्क्रॉल") || lower.contains("स्वाइप") || lower.contains("scroll") || lower.contains("swipe")) {
            val dir = when {
                lower.contains("नीचे") || lower.contains("down") -> "DOWN"
                lower.contains("ऊपर") || lower.contains("up") -> "UP"
                lower.contains("बाएँ") || lower.contains("बाएं") || lower.contains("left") -> "LEFT"
                lower.contains("दाएँ") || lower.contains("दाएं") || lower.contains("right") -> "RIGHT"
                else -> "DOWN"
            }
            return ScreenAction.Swipe(dir)
        }

        // 2. Global Back / Home screen automation
        if (lower.matches(Regex("^(बैक करो|पीछे जाओ|वापस आओ|go back|press back|होम स्क्रीन|go home)$"))) {
            val act = if (lower.contains("होम") || lower.contains("home")) "HOME" else "BACK"
            return ScreenAction.GlobalNav(act)
        }

        // 3. Coordinate Touch ("500 800 पर टच करो" or "tap 450 900")
        val coordRegex = Regex("""(?:tap|touch|click|टच|क्लिक)[^\d]{0,12}(\d{2,4})[\s,x]+(\d{2,4})|(\d{2,4})[\s,x]+(\d{2,4})\s*(?:पर|pe|par)?\s*(?:टच|क्लिक|tap|touch|click)""", RegexOption.IGNORE_CASE)
        coordRegex.find(trimmed)?.let { m ->
            val x = (m.groupValues[1].ifEmpty { m.groupValues[3] }).toFloatOrNull()
            val y = (m.groupValues[2].ifEmpty { m.groupValues[4] }).toFloatOrNull()
            if (x != null && y != null) {
                return ScreenAction.TapCoordinates(x, y)
            }
        }

        // 4. Center Screen Touch
        if (lower.contains("स्क्रीन के बीच") || lower.contains("स्क्रीन टच") ||
            lower == "टच करो" || lower == "tap screen" || lower == "touch screen"
        ) {
            return ScreenAction.TapCenter
        }

        // 5. Open App and Type Message ("WhatsApp खोलकर हेलो लिखो", "Chrome पर जाकर रानी AI लिखो", "Notes में ... लिखो")
        val appAndTypeRegex = Regex(
            pattern = """^(.+?)\s+(?:ऐप\s+)?(?:खोलकर|खोलो\s*और|खोल\s*कर|पर\s+जाकर|में\s+जाकर|पे\s+जाकर|में|पर|me\s+jakar|par\s+jakar|kholkar)\s+(.+?)\s*(?:मैसेज\s+)?(?:लिखो|लिखें|टाइप\s*करो|type\s*karo|likho|write|type)(?:\s+और\s+(?:भेजो|सेंड\s*करो|send\s*karo))?[.!।]*$""",
            options = setOf(RegexOption.IGNORE_CASE)
        )
        appAndTypeRegex.find(trimmed)?.let { m ->
            val rawApp = cleanAppToken(m.groupValues[1])
            val rawText = cleanQuotedText(m.groupValues[2])
            val autoSend = lower.contains("भेजो") || lower.contains("send") || lower.contains("सेंड")
            if (rawText.isNotBlank()) {
                val targetApp = if (rawApp.contains("स्क्रीन") || rawApp.equals("screen", true)) null else rawApp
                return ScreenAction.OpenAppAndType(appName = targetApp, textToType = rawText, autoSend = autoSend)
            }
        }

        // English: "open WhatsApp and type hello", "go to Chrome and write rani ai"
        val engAppAndTypeRegex = Regex(
            pattern = """^(?:open|go to|launch)\s+(.+?)\s+and\s+(?:type|write|message|enter)\s+(.+?)(?:\s+and\s+send)?[.!]*$""",
            options = setOf(RegexOption.IGNORE_CASE)
        )
        engAppAndTypeRegex.find(trimmed)?.let { m ->
            val app = cleanAppToken(m.groupValues[1])
            val msg = cleanQuotedText(m.groupValues[2])
            val autoSend = lower.contains("and send")
            if (app.isNotBlank() && msg.isNotBlank()) {
                return ScreenAction.OpenAppAndType(appName = app, textToType = msg, autoSend = autoSend)
            }
        }

        // 6. Direct Type on Current Screen ("स्क्रीन पर हेलो लिखो", "लिखो नमस्ते", "type hello")
        val directTypePrefix = Regex("""^(?:स्क्रीन\s+पर\s+)?(?:मैसेज\s+)?(?:लिखो|लिखें|टाइप\s+करो|write|type|likho)\s+(.+?)$""", RegexOption.IGNORE_CASE)
        directTypePrefix.find(trimmed)?.let { m ->
            val text = cleanQuotedText(m.groupValues[1])
            if (text.isNotBlank()) {
                val autoSend = lower.contains("और भेजो") || lower.contains("and send")
                return ScreenAction.OpenAppAndType(appName = null, textToType = text, autoSend = autoSend)
            }
        }
        val directTypeSuffix = Regex("""^(?:स्क्रीन\s+पर\s+)?(.+?)\s+(?:लिखो|लिखें|टाइप\s+करो|likho|type\s+karo)(?:\s+और\s+भेजो)?[.!।]*$""", RegexOption.IGNORE_CASE)
        directTypeSuffix.find(trimmed)?.let { m ->
            val text = cleanQuotedText(m.groupValues[1])
            if (text.isNotBlank() && !lower.contains("कविता") && !lower.contains("शायरी") && !lower.contains("कोड") && !lower.contains("code")) {
                val autoSend = lower.contains("भेजो") || lower.contains("send")
                return ScreenAction.OpenAppAndType(appName = null, textToType = text, autoSend = autoSend)
            }
        }

        // 7. Tap/Click Element by Visible Text ("Send पर टच करो", "Search पर क्लिक करो", "Click Settings")
        val clickTextSuffix = Regex("""^(?:(.+?)\s+(?:पर|पे|par|pe)\s+)?(?:['"“](.+?)['"”]|(.+?))\s+(?:पर|पे|par|pe)\s+(?:टच|क्लिक|दबाओ|दबाएं|tap|click|touch)(?:\s+करो|करें)?[.!।]*$""", RegexOption.IGNORE_CASE)
        clickTextSuffix.find(trimmed)?.let { m ->
            val target = cleanQuotedText(m.groupValues[2].ifBlank { m.groupValues[3] })
            val optionalApp = cleanAppToken(m.groupValues[1]).takeIf { it.isNotBlank() && !it.contains("स्क्रीन") }
            if (target.isNotBlank()) {
                return ScreenAction.ClickByText(appName = optionalApp, targetText = target)
            }
        }
        val clickTextPrefix = Regex("""^(?:टच|क्लिक|दबाओ|tap|click|touch)\s+(?:करो\s+|करें\s+)?(?:on\s+)?(.+?)[.!।]*$""", RegexOption.IGNORE_CASE)
        clickTextPrefix.find(trimmed)?.let { m ->
            val target = cleanQuotedText(m.groupValues[1])
            if (target.isNotBlank()) {
                return ScreenAction.ClickByText(appName = null, targetText = target)
            }
        }

        return null
    }

    suspend fun executeAction(action: ScreenAction): ScreenExecutionResult {
        val service = RaniAccessibilityService.instance

        // Always copy text to clipboard when typing is requested
        if (action is ScreenAction.OpenAppAndType) {
            copyToClipboard(action.textToType)
        }

        // If an app was specified, launch it first even if Accessibility Service isn't enabled yet
        var launchedAppFeedback: String? = null
        val targetAppName = when (action) {
            is ScreenAction.OpenAppAndType -> action.appName
            is ScreenAction.ClickByText -> action.appName
            else -> null
        }

        if (!targetAppName.isNullOrBlank()) {
            val (ok, msg) = appLauncherHelper.findAndLaunchApp(targetAppName)
            launchedAppFeedback = msg
            if (!ok) {
                return ScreenExecutionResult(
                    handled = true,
                    success = false,
                    message = "माफ़ कीजिए, '$targetAppName' ऐप फ़ोन में नहीं मिला।",
                    thoughtSummary = "1. ऐप खोज: '$targetAppName' पैकेज फ़ोन में खोजा गया\n2. परिणाम: ऐप इंस्टॉल नहीं मिला।"
                )
            }
            // Wait for target app window to become active
            delay(1450)
        }

        if (service == null) {
            val clipNote = if (action is ScreenAction.OpenAppAndType) {
                "\nमैंने आपका टेक्स्ट \"${action.textToType}\" क्लिपबोर्ड पर कॉपी कर लिया है और ${targetAppName ?: "स्क्रीन"} के लिए तैयार हूँ।"
            } else ""
            val thought = "1. स्क्रीन ऑटोमेशन कमांड पहचाना गया।\n2. जांच: रानी एक्सेसिबिलिटी सेवा (Accessibility Service) अभी बंद है।\n3. उपयोगकर्ता को 1-टैप में चालू करने का निर्देश दिया गया।"
            return ScreenExecutionResult(
                handled = true,
                success = false,
                message = "⚠️ स्क्रीन टच और अपने आप टाइप करने के लिए 'रानी AI' की एक्सेसिबिलिटी सेवा चालू करना ज़रूरी है।$clipNote\nकृपया 'फ़ोन टूल्स ⚡ -> एक्सेसिबिलिटी सेटिंग्स' में जाकर 'रानी AI' को ON करें।",
                thoughtSummary = thought,
                needsAccessibilitySetup = true
            )
        }

        return when (action) {
            is ScreenAction.TapCenter -> {
                val ok = service.tapScreenCenter()
                ScreenExecutionResult(
                    handled = true,
                    success = ok,
                    message = if (ok) "👆 स्क्रीन के बीच में टच कर दिया गया है!" else "स्क्रीन पर टच नहीं हो पाया।",
                    thoughtSummary = "1. कमांड: स्क्रीन सेंटर टच\n2. डिस्प्ले के मध्य निर्देशांकों पर GestureDescription टच भेजा गया।"
                )
            }
            is ScreenAction.TapCoordinates -> {
                val ok = service.tapAt(action.x, action.y)
                ScreenExecutionResult(
                    handled = true,
                    success = ok,
                    message = if (ok) "👆 (${action.x.toInt()}, ${action.y.toInt()}) पर स्क्रीन टच कर दिया गया है!" else "निर्धारित स्थान पर टच विफल रहा।",
                    thoughtSummary = "1. कमांड: पिक्सेल टच (${action.x.toInt()}, ${action.y.toInt()})\n2. GestureDescription से टैप निष्पादित किया गया।"
                )
            }
            is ScreenAction.Swipe -> {
                val ok = service.swipeDirection(action.direction)
                val dirHindi = when (action.direction.uppercase()) {
                    "UP" -> "ऊपर"
                    "DOWN" -> "नीचे"
                    "LEFT" -> "बाएँ"
                    "RIGHT" -> "दाएँ"
                    else -> action.direction
                }
                ScreenExecutionResult(
                    handled = true,
                    success = ok,
                    message = if (ok) "↕️ स्क्रीन को $dirHindi की ओर स्क्रॉल कर दिया गया है!" else "स्क्रीन स्क्रॉल नहीं हो सकी।",
                    thoughtSummary = "1. कमांड: दिशा '$dirHindi' में स्क्रॉल/स्वाइप\n2. Accessibility GestureDescription स्वाइप चलाया गया।"
                )
            }
            is ScreenAction.GlobalNav -> {
                val ok = if (action.action == "HOME") service.goHome() else service.goBack()
                ScreenExecutionResult(
                    handled = true,
                    success = ok,
                    message = if (ok) {
                        if (action.action == "HOME") "🏠 होम स्क्रीन पर आ गए हैं!" else "↩️ पिछली स्क्रीन पर वापस आ गए हैं!"
                    } else "नेविगेशन क्रिया पूरी नहीं हो पाई।",
                    thoughtSummary = "1. सिस्टम नेविगेशन एक्शन: ${action.action}\n2. Global Accessibility Action निष्पादित।"
                )
            }
            is ScreenAction.ClickByText -> {
                val ok = service.clickElementByText(action.targetText)
                ScreenExecutionResult(
                    handled = true,
                    success = ok,
                    message = if (ok) {
                        "👆 '${action.targetText}' पर सफलतापूर्वक टच/क्लिक कर दिया गया है!"
                    } else {
                        "स्क्रीन पर '${action.targetText}' नाम का बटन या टेक्स्ट नहीं दिखा।"
                    },
                    thoughtSummary = "1. लक्ष्य तत्व: '${action.targetText}'${targetAppName?.let { " ($it ऐप में)" } ?: ""}\n2. विंडो ट्री स्कैन करके क्लिक/टच किया गया।"
                )
            }
            is ScreenAction.OpenAppAndType -> {
                val (ok, msg) = service.typeTextOnScreen(action.textToType, action.autoSend)
                val appPrefix = if (!targetAppName.isNullOrBlank()) "$targetAppName में (${launchedAppFeedback ?: ""}) — " else ""
                ScreenExecutionResult(
                    handled = true,
                    success = ok,
                    message = "$appPrefix$msg",
                    thoughtSummary = "1. लक्ष्य ऐप: ${targetAppName ?: "मौजूदा स्क्रीन"}\n2. लिखा गया टेक्स्ट: \"${action.textToType}\"\n3. सक्रिय इनपुट बॉक्स ढूंढकर टेक्स्ट सेट${if (action.autoSend) " व भेजने" else ""} की प्रक्रिया पूरी की।"
                )
            }
        }
    }

    private fun copyToClipboard(text: String) {
        try {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText("RaniAutomation", text))
        } catch (_: Exception) {}
    }

    private fun cleanAppToken(raw: String): String {
        return raw.trim()
            .replace(Regex("""^(रानी|rani|please|कृपया|open|खोलो)\s+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+(ऐप|app)$""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun cleanQuotedText(raw: String): String {
        return raw.trim()
            .trim('"', '\'', '“', '”', '‘', '’')
            .trim()
    }
}
