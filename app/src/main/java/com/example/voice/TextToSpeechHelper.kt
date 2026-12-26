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
 * Text-to-Speech engine integration for RANI AI.
 * Enables RANI to vocally respond to user inputs with a warm female companion voice.
 */
class TextToSpeechHelper(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingSpeech: Triple<String, Float, Float>? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _currentUtteranceId = MutableStateFlow<String?>(null)
    val currentUtteranceId: StateFlow<String?> = _currentUtteranceId.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true

            // Set language to Hindi / India if available, fallback to English
            val hiLocale = Locale.forLanguageTag("hi-IN")
            val langResult = tts?.setLanguage(hiLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.ENGLISH)
            }

            // Search for and configure a natural local/offline female voice first
            try {
                val availableVoices = tts?.voices
                val femaleVoice: Voice? = availableVoices?.firstOrNull { voice ->
                    val name = voice.name.lowercase()
                    !voice.isNetworkConnectionRequired &&
                        (name.contains("female") || name.contains("fem") || name.contains("#female") || name.contains("f00")) &&
                        (voice.locale.language == "hi" || voice.locale.language == "en")
                } ?: availableVoices?.firstOrNull { voice ->
                    val name = voice.name.lowercase()
                    (name.contains("female") || name.contains("fem") || name.contains("#female") || name.contains("f00")) &&
                        (voice.locale.language == "hi" || voice.locale.language == "en")
                } ?: availableVoices?.firstOrNull { voice ->
                    !voice.isNetworkConnectionRequired && (voice.locale.language == "hi" || voice.locale.language == "en")
                }

                if (femaleVoice != null) {
                    tts?.voice = femaleVoice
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

            // Execute any pending speech requested during initialization
            pendingSpeech?.let { (text, pitch, rate) ->
                pendingSpeech = null
                speak(text, pitch, rate)
            }
        }
    }

    /**
     * Vocally speaks the given text aloud using TextToSpeech.
     * Cleans up markdown, emojis, code blocks, and action tags for natural voice synthesis.
     */
    fun speak(text: String, pitch: Float = 1.15f, rate: Float = 1.0f) {
        if (!isInitialized || tts == null) {
            pendingSpeech = Triple(text, pitch, rate)
            return
        }

        stop()

        tts?.setPitch(pitch)
        tts?.setSpeechRate(rate)

        // Clean out action tags, code blocks, URLs, and markdown formatting
        val cleaned = text
            .replace(Regex("""\[ACTION:[^]]+\]"""), "")
            .replace(Regex("""```[a-zA-Z]*[\s\S]*?```"""), "Maine code snippet generate kar diya hai.")
            .replace(Regex("""https?://\S+"""), "")
            .replace(Regex("""[`*#_~]"""), "")
            .trim()

        if (cleaned.isNotBlank()) {
            val utteranceId = "rani_speech_${System.currentTimeMillis()}"
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }
    }

    /**
     * Immediately stops any ongoing vocal speech playback.
     */
    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {}
        _isSpeaking.value = false
        _currentUtteranceId.value = null
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
        isInitialized = false
    }
}
