package com.example.ui.ai

import com.example.data.ai.RaniPersonality
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Genuine Local Tool Router — handles ONLY deterministic device actions
 * (memory save command, device settings, pure arithmetic, live clock/date, music toggle).
 * NEVER emits fake if-else conversational replies; returns null for all chat/AI queries
 * so they always flow through a real LLM (Gemini API or on-device .litertlm/.task/.gguf).
 */
object LocalToolRouter {

    fun tryHandleDeterministicTool(prompt: String): RaniPersonality.ParsedResponse? {
        val trimmed = prompt.trim()
        val lower = trimmed.lowercase(Locale.ROOT)

        // 1. Explicit personal memory save ("मेरा नाम X है", "याद रखना ...")
        extractExplicitMemory(trimmed, lower)?.let { (key, value) ->
            return RaniPersonality.ParsedResponse(
                cleanText = "जी, मैंने लोकल मेमोरी में सेव कर लिया है — **$key**: $value। अब मैं इसे हर बातचीत में याद रखूँगी।",
                actionType = "REMEMBER",
                actionData = "$key|$value",
                engineLabel = "लोकल मेमोरी टूल"
            )
        }

        // 2. Device settings shortcuts
        if (containsAny(lower, "wifi", "wi-fi", "वाईफाई", "वाई-फाई") &&
            containsAny(lower, "open", "kholo", "setting", "खोलो", "सेटिंग")
        ) {
            return RaniPersonality.ParsedResponse(
                cleanText = "वाई-फ़ाई सेटिंग्स खोल रही हूँ।",
                actionType = "DEVICE",
                actionData = "WIFI",
                engineLabel = "डिवाइस टूल"
            )
        }

        if (containsAny(lower, "bluetooth", "ब्लूटूथ") &&
            containsAny(lower, "open", "kholo", "setting", "खोलो", "सेटिंग")
        ) {
            return RaniPersonality.ParsedResponse(
                cleanText = "ब्लूटूथ सेटिंग्स खोल रही हूँ।",
                actionType = "DEVICE",
                actionData = "BLUETOOTH",
                engineLabel = "डिवाइस टूल"
            )
        }

        // 3. Deterministic math calculation
        tryEvaluateMath(trimmed)?.let { mathResult ->
            val formatted = if (mathResult % 1.0 == 0.0) {
                mathResult.toLong().toString()
            } else {
                String.format(Locale.US, "%.4f", mathResult).trimEnd('0').trimEnd('.')
            }
            return RaniPersonality.ParsedResponse(
                cleanText = "सटीक गणना परिणाम: **$formatted**",
                thoughtSummary = "लोकल गणित पार्सर से सीधे हल किया गया: $trimmed = $formatted",
                engineLabel = "लोकल कैलकुलेटर टूल"
            )
        }

        // 4. Live device clock/date query
        if (trimmed.length < 40 && containsAny(lower, "कितने बजे", "समय क्या", "आज की तारीख", "आज कौन सा दिन", "current time", "today's date", "kitne baje")) {
            val now = Date()
            val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now)
            val dateStr = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(now)
            return RaniPersonality.ParsedResponse(
                cleanText = "अभी समय **$timeStr** है और आज **$dateStr** है।",
                engineLabel = "लोकल घड़ी टूल"
            )
        }

        // Everything else MUST go to a real LLM (Gemini or on-device .litertlm / .task / .gguf)
        return null
    }

    private fun extractExplicitMemory(original: String, lower: String): Pair<String, String>? {
        Regex("""(?:mera naam|my name is|मेरा नाम)\s+([a-zA-Z\u0900-\u097F ]{2,25}?)(?:\s+hai|\s+हैं|\s+है|$|[.!,])""", RegexOption.IGNORE_CASE)
            .find(original)?.let { m ->
                val name = m.groupValues[1].trim()
                if (name.isNotBlank() &&
                    !name.equals("kya", ignoreCase = true) &&
                    !name.equals("क्या", ignoreCase = true) &&
                    !lower.contains("?")
                ) {
                    return "नाम" to name
                }
            }
        Regex("""(?:याद रखना|याद रखो|yaad rakhna|remember that)\s+(.{3,80})""", RegexOption.IGNORE_CASE)
            .find(original)?.let { m ->
                val fact = m.groupValues[1].trim()
                if (fact.isNotBlank()) return "नियम/तथ्य" to fact
            }
        return null
    }

    internal fun tryEvaluateMath(input: String): Double? {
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

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}
