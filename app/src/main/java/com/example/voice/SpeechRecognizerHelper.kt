package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

sealed class SpeechState {
    data object Idle : SpeechState()
    data class Listening(val rmsDb: Float = 0f) : SpeechState()
    data object Processing : SpeechState()
    data class Success(val recognizedText: String) : SpeechState()
    data class Error(val errorMessage: String) : SpeechState()
}

/**
 * Helper class that encapsulates Android [SpeechRecognizer] API for real-time speech-to-text.
 * Emits live RMS audio levels for visualizer animations and live partial transcription.
 */
class SpeechRecognizerHelper(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private val _speechState = MutableStateFlow<SpeechState>(SpeechState.Idle)
    val speechState: StateFlow<SpeechState> = _speechState.asStateFlow()

    private val _liveSpokenText = MutableStateFlow("")
    val liveSpokenText: StateFlow<String> = _liveSpokenText.asStateFlow()

    private var isListening = false

    fun isAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun startListening(preferredLocale: Locale = Locale.forLanguageTag("hi-IN")) {
        if (!isAvailable()) {
            _speechState.value = SpeechState.Error("Aapke phone mein Speech Recognition service available nahi hai.")
            return
        }

        stopListening()
        _liveSpokenText.value = ""

        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListening = true
                        _speechState.value = SpeechState.Listening(0f)
                    }

                    override fun onBeginningOfSpeech() {
                        _speechState.value = SpeechState.Listening(2f)
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        if (isListening) {
                            _speechState.value = SpeechState.Listening(rmsdB.coerceAtLeast(0f))
                        }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        isListening = false
                        _speechState.value = SpeechState.Processing
                    }

                    override fun onError(error: Int) {
                        isListening = false
                        val errorDescription = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording mein problem aayi."
                            SpeechRecognizer.ERROR_CLIENT -> "Client error aayi."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission zaroori hai."
                            SpeechRecognizer.ERROR_NETWORK -> "Offline speech pack install nahi hai. Phone Settings > Google > Voice > Offline speech recognition download karein, ya niche type karein."
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Offline voice recognizer unavailable hai; kripya niche type karein."
                            SpeechRecognizer.ERROR_NO_MATCH -> "Kuch sunai nahi diya. Kripya dobara bolein."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice recognizer busy hai. Ek second rukiye."
                            SpeechRecognizer.ERROR_SERVER -> "Google Speech server temporary busy hai."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout. Kripya dobara bolein."
                            else -> "Voice recognition error ($error)"
                        }
                        _speechState.value = SpeechState.Error(errorDescription)
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull().orEmpty().trim()
                        if (text.isNotBlank()) {
                            _liveSpokenText.value = text
                            _speechState.value = SpeechState.Success(text)
                        } else {
                            _speechState.value = SpeechState.Error("Aawaz samajh nahi aayi, please dobara bolein.")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()
                        if (!text.isNullOrBlank()) {
                            _liveSpokenText.value = text
                            _speechState.value = SpeechState.Listening(3.5f)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, preferredLocale.toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, preferredLocale.toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_SUPPORTED_LANGUAGES, arrayListOf("hi-IN", "en-IN", "en-US"))
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _speechState.value = SpeechState.Error("Voice start nahi ho paya: ${e.localizedMessage}")
        }
    }

    fun stopListening() {
        isListening = false
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {}
        speechRecognizer = null
    }

    fun resetState() {
        stopListening()
        _liveSpokenText.value = ""
        _speechState.value = SpeechState.Idle
    }
}
