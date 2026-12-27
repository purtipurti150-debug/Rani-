package com.example.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Emotional Sweet Feminine Voice Engine for RANI AI.
 * Selects natural hi-IN female voice (pitch = 1.18f, rate = 0.95f by default),
 * strips all Markdown, emojis, URLs, and code syntax before speaking, and
 * emits completion callbacks for full-duplex live voice calls with barge-in support.
 */
class TextToSpeechHelper(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingSpeech: Triple<String, Float, Float>? = null
    private var onSpeechCompleteListener: (() -> Unit)? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _currentUtteranceId = MutableStateFlow<String?>(null)
    val currentUtteranceId: StateFlow<String?> = _currentUtteranceId.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    fun setOnSpeechCompleteListener(listener: (() -> Unit)?) {
        onSpeechCompleteListener = listener
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true

            val hiLocale = Locale.forLanguageTag("hi-IN")
            val langResult = tts?.setLanguage(hiLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.forLanguageTag("en-IN"))
            }

            try {
                val availableVoices = tts?.voices.orEmpty()
                val sweetFemaleVoice: Voice? = availableVoices.firstOrNull { voice ->
                    val name = voice.name.lowercase(Locale.ROOT)
                    voice.locale.language == "hi" &&
                        !voice.isNetworkConnectionRequired &&
                        (name.contains("female") || name.contains("fem") || name.contains("hia") ||
                            name.contains("hid") || name.contains("f00") || name.contains("sfg"))
                } ?: availableVoices.firstOrNull { voice ->
                    val name = voice.name.lowercase(Locale.ROOT)
                    voice.locale.language == "hi" &&
                        (name.contains("female") || name.contains("fem") || name.contains("hia") ||
                            name.contains("hid") || name.contains("f00") || name.contains("neural"))
                } ?: availableVoices.firstOrNull { voice ->
                    voice.locale.language == "hi" && !voice.isNetworkConnectionRequired
                } ?: availableVoices.firstOrNull { voice ->
                    voice.locale.language == "hi"
                }

                if (sweetFemaleVoice != null) {
                    tts?.voice = sweetFemaleVoice
                }
            } catch (_: Exception) {}

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                    _currentUtteranceId.value = utteranceId
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    _currentUtteranceId.value = null
                    onSpeechCompleteListener?.invoke()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    _currentUtteranceId.value = null
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                    _currentUtteranceId.value = null
                }
            })

            pendingSpeech?.let { (text, pitch, rate) ->
                pendingSpeech = null
                speak(text, pitch, rate)
            }
        }
    }

    /**
     * Speaks text with warm emotional tone (default pitch 1.18f, rate 0.95f).
     */
    fun speak(text: String, pitch: Float = 1.18f, rate: Float = 0.95f) {
        if (!isInitialized || tts == null) {
            pendingSpeech = Triple(text, pitch, rate)
            return
        }

        stop()

        tts?.setPitch(pitch.coerceIn(0.75f, 1.55f))
        tts?.setSpeechRate(rate.coerceIn(0.65f, 1.4f))

        val cleaned = sanitizeForNaturalSpeech(text)

        if (cleaned.isNotBlank()) {
            val utteranceId = "rani_speech_${System.currentTimeMillis()}"
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        } else {
            onSpeechCompleteListener?.invoke()
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {}
        _isSpeaking.value = false
        _currentUtteranceId.value = null
    }

    fun shutdown() {
        onSpeechCompleteListener = null
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
        isInitialized = false
    }

    companion object {
        /**
         * Strips Markdown tokens (**, ##, `, _), ACTION tags, code blocks, URLs, and emojis
         * so TTS reads only pure, natural, human-sounding Hindi/English sentences.
         */
        fun sanitizeForNaturalSpeech(rawText: String): String {
            return rawText
                .replace(Regex("""\[ACTION:[^]]+\]"""), "")
                .replace(Regex("""```[a-zA-Z0-9_+-]*[\s\S]*?```"""), " मैंने कोड स्क्रीन पर दिखा दिया है। ")
                .replace(Regex("""`([^`]+)`"""), "$1")
                .replace(Regex("""\[([^]]+)]\((https?://[^)]+)\)"""), "$1")
                .replace(Regex("""https?://\S+"""), "")
                .replace(Regex("""[*#_~>|\\]"""), " ")
                .replace(Regex("""[\p{So}\p{Cn}\uFE0F\u200D]"""), "")
                .replace(Regex("""^\s*[-•]\s+""", RegexOption.MULTILINE), "")
                .replace(Regex("""\s+"""), " ")
                .trim()
        }
    }
}
