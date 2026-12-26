package com.example.voice

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * VoiceManager centralizes Android SpeechRecognizer (input) and TextToSpeech (output)
 * to facilitate seamless conversational interaction with RANI AI.
 */
class VoiceManager(context: Context) {

    private val speechHelper = SpeechRecognizerHelper(context)
    private val ttsHelper = TextToSpeechHelper(context)

    val speechState: StateFlow<SpeechState> = speechHelper.speechState
    val liveSpokenText: StateFlow<String> = speechHelper.liveSpokenText
    val isSpeaking: StateFlow<Boolean> = ttsHelper.isSpeaking

    private val _isVoiceActive = MutableStateFlow(false)
    val isVoiceActive: StateFlow<Boolean> = _isVoiceActive.asStateFlow()

    fun startListening(locale: Locale = Locale.forLanguageTag("hi-IN")) {
        stopSpeaking()
        _isVoiceActive.value = true
        speechHelper.startListening(locale)
    }

    fun stopListening() {
        _isVoiceActive.value = false
        speechHelper.stopListening()
    }

    fun speak(text: String, pitch: Float = 1.15f, rate: Float = 1.0f) {
        ttsHelper.speak(text, pitch, rate)
    }

    fun stopSpeaking() {
        ttsHelper.stop()
    }

    fun release() {
        stopListening()
        stopSpeaking()
        ttsHelper.shutdown()
    }
}
