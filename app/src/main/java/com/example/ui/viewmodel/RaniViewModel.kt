package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.AppLauncherHelper
import com.example.automation.DeviceAutomationHelper
import com.example.automation.OfflineAudioPlayer
import com.example.automation.RaniAccessibilityService
import com.example.automation.ScreenAction
import com.example.automation.ScreenAutomationManager
import com.example.automation.ScreenExecutionResult
import com.example.automation.SmartHomeBridge
import com.example.automation.YouTubeHelper
import com.example.data.ai.GeminiClient
import com.example.data.ai.GeminiModelCatalog
import com.example.data.ai.RaniPersonality
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.ChatMessage
import com.example.data.model.PersonaStyle
import com.example.data.model.ResponseLanguage
import com.example.data.model.UserSettings
import com.example.ui.ai.AiRepository
import com.example.ui.ai.AiRepositoryImpl
import com.example.ui.components.OrbState
import com.example.voice.SpeechRecognizerHelper
import com.example.voice.SpeechState
import com.example.voice.TextToSpeechHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RaniViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val chatDao = db.chatDao()
    private val memoryDao = db.memoryDao()
    private val preferencesManager = PreferencesManager(application)

    private val aiRepository: AiRepository = AiRepositoryImpl()
    val speechRecognizerHelper = SpeechRecognizerHelper(application)
    val textToSpeechHelper = TextToSpeechHelper(application)
    val appLauncherHelper = AppLauncherHelper(application)
    val youTubeHelper = YouTubeHelper(application)
    val offlineAudioPlayer = OfflineAudioPlayer()
    val deviceAutomationHelper = DeviceAutomationHelper(application)
    val smartHomeBridge = SmartHomeBridge(application)
    val screenAutomationManager = ScreenAutomationManager(application, appLauncherHelper)
    val isAccessibilityConnected: StateFlow<Boolean> = RaniAccessibilityService.isConnected

    val userSettings: StateFlow<UserSettings> = preferencesManager.userSettingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val chatMessages: StateFlow<List<ChatMessage>> = chatDao.getAllMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userMemories: StateFlow<List<com.example.data.model.UserMemory>> = memoryDao.getAllMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _statusNotice = MutableStateFlow<String?>(null)
    val statusNotice: StateFlow<String?> = _statusNotice.asStateFlow()

    private val _availableModels = MutableStateFlow(GeminiModelCatalog.defaultModels)
    val availableModels: StateFlow<List<String>> = _availableModels.asStateFlow()

    private val _isFetchingModels = MutableStateFlow(false)
    val isFetchingModels: StateFlow<Boolean> = _isFetchingModels.asStateFlow()

    // Determine current Orb state dynamically
    val orbState: StateFlow<OrbState> = combine(
        speechRecognizerHelper.speechState,
        textToSpeechHelper.isSpeaking,
        _isGenerating
    ) { speechState, isSpeaking, isGenerating ->
        when {
            isSpeaking -> OrbState.SPEAKING
            isGenerating -> OrbState.THINKING
            speechState is SpeechState.Listening -> OrbState.LISTENING
            else -> OrbState.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OrbState.IDLE)

    init {
        // Collect speech results and automatically forward to RANI
        viewModelScope.launch {
            speechRecognizerHelper.speechState.collect { state ->
                when (state) {
                    is SpeechState.Success -> {
                        sendUserMessage(state.recognizedText)
                        speechRecognizerHelper.resetState()
                    }
                    is SpeechState.Error -> {
                        _statusNotice.value = state.errorMessage
                    }
                    else -> {}
                }
            }
        }
    }

    fun startListening() {
        textToSpeechHelper.stop()
        speechRecognizerHelper.startListening()
    }

    fun stopListening() {
        speechRecognizerHelper.stopListening()
    }

    fun stopSpeaking() {
        textToSpeechHelper.stop()
    }

    fun clearStatusNotice() {
        _statusNotice.value = null
    }

    fun sendUserMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            // Check direct local commands first for instant response
            val lower = trimmed.lowercase()

            // 0. Direct Smart Home IoT command (100% offline local bridge)
            if (lower.contains("light") || lower.contains("batti") || lower.contains("bulb") ||
                lower.contains("thermostat") || lower.contains(" ac ") || lower.startsWith("ac ") ||
                lower.contains("degrees") || lower.contains("degree") ||
                lower.contains("ceiling fan") || lower.contains("door lock") || lower.contains("smart plug")
            ) {
                val (handled, iotReply) = smartHomeBridge.handleSmartHomeCommand(trimmed)
                if (handled) {
                    chatDao.insertMessage(ChatMessage(sender = "USER", text = trimmed))
                    chatDao.insertMessage(ChatMessage(sender = "RANI", text = iotReply))
                    if (userSettings.value.autoSpeakReplies) {
                        textToSpeechHelper.speak(iotReply, userSettings.value.speechPitch, userSettings.value.speechRate)
                    }
                    return@launch
                }
            }

            // 1. Music / Song direct voice command (Offline built-in beats when Offline Mode is active)
            if ((lower.contains("gana") || lower.contains("song") || lower.contains("music") || lower.contains("youtube")) &&
                (lower.contains("chalao") || lower.contains("bajao") || lower.contains("play") || lower.contains("kholo"))
            ) {
                chatDao.insertMessage(ChatMessage(sender = "USER", text = trimmed))
                val songQuery = trimmed
                if (userSettings.value.offlineMode) {
                    offlineAudioPlayer.playByQuery(songQuery)
                    val trackTitle = offlineAudioPlayer.currentTrackTitle.value ?: "Offline Lo-Fi Beat"
                    val raniReply = "ऑफ़लाइन मोड सक्रिय है! आपके लिए '$trackTitle' चला रही हूँ... 🎶"
                    chatDao.insertMessage(
                        ChatMessage(
                            sender = "RANI",
                            text = raniReply,
                            actionType = "OFFLINE_MUSIC",
                            actionData = songQuery
                        )
                    )
                    if (userSettings.value.autoSpeakReplies) {
                        textToSpeechHelper.speak(raniReply, userSettings.value.speechPitch, userSettings.value.speechRate)
                    }
                } else {
                    val raniReply = "जी हाँ! अभी आपका गाना शुरू करती हूँ... ❤️"
                    chatDao.insertMessage(
                        ChatMessage(
                            sender = "RANI",
                            text = raniReply,
                            actionType = "YOUTUBE",
                            actionData = songQuery
                        )
                    )
                    if (userSettings.value.autoSpeakReplies) {
                        textToSpeechHelper.speak(raniReply, userSettings.value.speechPitch, userSettings.value.speechRate)
                    }
                    youTubeHelper.searchAndPlay(songQuery)
                }
                return@launch
            }

            // 1.5 Screen Touch, Scroll, Click by Text, & Open App + Type Message Commands
            screenAutomationManager.parseCommand(trimmed)?.let { screenAction ->
                chatDao.insertMessage(ChatMessage(sender = "USER", text = trimmed))
                _isGenerating.value = true
                val execResult = screenAutomationManager.executeAction(screenAction)
                _isGenerating.value = false
                chatDao.insertMessage(
                    ChatMessage(
                        sender = "RANI",
                        text = execResult.message,
                        actionType = if (execResult.needsAccessibilitySetup) "DEVICE" else null,
                        actionData = if (execResult.needsAccessibilitySetup) "ACCESSIBILITY" else null,
                        thoughtSummary = execResult.thoughtSummary
                    )
                )
                if (userSettings.value.autoSpeakReplies) {
                    textToSpeechHelper.speak(execResult.message, userSettings.value.speechPitch, userSettings.value.speechRate)
                }
                return@launch
            }

            // 2. Direct App Launch voice command (e.g., "WhatsApp kholo", "Settings kholo")
            if (lower.contains("kholo") || lower.contains("open") || lower.contains("chalao") || lower.contains("खोलो") || lower.contains("चलाओ")) {
                val isExplicitOpen = lower.startsWith("open ") || lower.endsWith(" kholo") || lower.contains(" app kholo") || lower.endsWith("खोलो")
                if (isExplicitOpen) {
                    val (launched, feedback) = appLauncherHelper.findAndLaunchApp(trimmed)
                    if (launched) {
                        chatDao.insertMessage(ChatMessage(sender = "USER", text = trimmed))
                        chatDao.insertMessage(ChatMessage(sender = "RANI", text = feedback, actionType = "OPEN_APP"))
                        if (userSettings.value.autoSpeakReplies) {
                            textToSpeechHelper.speak(feedback, userSettings.value.speechPitch, userSettings.value.speechRate)
                        }
                        return@launch
                    }
                }
            }

            // 3. AI Conversation (Offline Thinking Brain by default, optional Gemini when offlineMode == false)
            chatDao.insertMessage(ChatMessage(sender = "USER", text = trimmed))
            _isGenerating.value = true

            if (userSettings.value.offlineMode) {
                kotlinx.coroutines.delay(480)
            }

            val currentHistory = chatMessages.value
            val result = aiRepository.generateRaniReply(
                prompt = trimmed,
                history = currentHistory,
                settings = userSettings.value,
                memories = userMemories.value
            )

            _isGenerating.value = false

            result.onSuccess { parsed ->
                chatDao.insertMessage(
                    ChatMessage(
                        sender = "RANI",
                        text = parsed.cleanText,
                        actionType = parsed.actionType,
                        actionData = parsed.actionData,
                        thoughtSummary = parsed.thoughtSummary
                    )
                )

                // Execute action if requested
                when (parsed.actionType) {
                    "OPEN_APP" -> {
                        parsed.actionData?.let { appLauncherHelper.findAndLaunchApp(it) }
                    }
                    "YOUTUBE" -> {
                        if (userSettings.value.offlineMode) {
                            offlineAudioPlayer.playByQuery(parsed.actionData.orEmpty())
                        } else {
                            parsed.actionData?.let { youTubeHelper.searchAndPlay(it) }
                        }
                    }
                    "OFFLINE_MUSIC" -> {
                        offlineAudioPlayer.playByQuery(parsed.actionData.orEmpty())
                    }
                    "REMEMBER" -> {
                        parsed.actionData?.let { data ->
                            val parts = data.split("|", ":", limit = 2)
                            val key = parts.getOrNull(0)?.trim() ?: "User Detail"
                            val value = parts.getOrNull(1)?.trim() ?: data.trim()
                            saveMemory(key, value)
                        }
                    }
                    "DEVICE" -> {
                        when (parsed.actionData?.uppercase()) {
                            "WIFI" -> deviceAutomationHelper.openWifiSettings()
                            "BLUETOOTH" -> deviceAutomationHelper.openBluetoothSettings()
                            "ACCESSIBILITY" -> deviceAutomationHelper.openAccessibilitySettings()
                            "SETTINGS" -> deviceAutomationHelper.openSystemSettings()
                        }
                    }
                }

                // Spoken output
                if (userSettings.value.autoSpeakReplies) {
                    textToSpeechHelper.speak(
                        parsed.cleanText,
                        userSettings.value.speechPitch,
                        userSettings.value.speechRate
                    )
                }
            }.onFailure { error ->
                val errorMsg = error.localizedMessage ?: "Kuch gadbad ho gayi. Kripya thodi der mein try karein."
                chatDao.insertMessage(ChatMessage(sender = "RANI", text = "❤️ $errorMsg"))
                if (userSettings.value.autoSpeakReplies) {
                    textToSpeechHelper.speak(
                        "Kuch problem aayi hai. $errorMsg",
                        userSettings.value.speechPitch,
                        userSettings.value.speechRate
                    )
                }
            }
        }
    }

    fun speakMessage(text: String) {
        textToSpeechHelper.speak(text, userSettings.value.speechPitch, userSettings.value.speechRate)
    }

    fun executeAction(type: String, data: String?) {
        viewModelScope.launch {
            when (type) {
                "OPEN_APP" -> data?.let { appLauncherHelper.findAndLaunchApp(it) }
                "YOUTUBE" -> {
                    if (userSettings.value.offlineMode) {
                        if (offlineAudioPlayer.isPlaying.value) offlineAudioPlayer.stop()
                        else offlineAudioPlayer.playByQuery(data.orEmpty())
                    } else {
                        data?.let { youTubeHelper.searchAndPlay(it) }
                    }
                }
                "OFFLINE_MUSIC" -> {
                    if (offlineAudioPlayer.isPlaying.value) offlineAudioPlayer.stop()
                    else offlineAudioPlayer.playByQuery(data.orEmpty())
                }
                "DEVICE" -> {
                    when (data?.uppercase()) {
                        "WIFI" -> deviceAutomationHelper.openWifiSettings()
                        "BLUETOOTH" -> deviceAutomationHelper.openBluetoothSettings()
                        "ACCESSIBILITY" -> deviceAutomationHelper.openAccessibilitySettings()
                        else -> deviceAutomationHelper.openSystemSettings()
                    }
                }
            }
        }
    }

    suspend fun runScreenAction(action: ScreenAction): ScreenExecutionResult {
        return screenAutomationManager.executeAction(action)
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            chatDao.clearHistory()
        }
    }

    fun saveMemory(key: String, value: String, category: String = "PREFERENCE") {
        viewModelScope.launch {
            memoryDao.insertMemory(
                com.example.data.model.UserMemory(
                    key = key.trim(),
                    value = value.trim(),
                    category = category
                )
            )
        }
    }

    fun deleteMemory(memory: com.example.data.model.UserMemory) {
        viewModelScope.launch {
            memoryDao.deleteMemory(memory)
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            memoryDao.clearAllMemories()
        }
    }

    // Settings mutators
    fun setOfflineMode(enabled: Boolean) = viewModelScope.launch { preferencesManager.setOfflineMode(enabled) }
    fun updateApiKey(key: String) = viewModelScope.launch { preferencesManager.updateApiKey(key) }
    fun updateModel(model: String) = viewModelScope.launch { preferencesManager.updateModel(model) }
    fun updatePersona(persona: PersonaStyle) = viewModelScope.launch { preferencesManager.updatePersona(persona) }
    fun updateLanguage(lang: ResponseLanguage) = viewModelScope.launch { preferencesManager.updateLanguage(lang) }
    fun updateVoice(rate: Float, pitch: Float) = viewModelScope.launch { preferencesManager.updateVoiceSettings(rate, pitch) }
    fun setAutoSpeak(enabled: Boolean) = viewModelScope.launch { preferencesManager.setAutoSpeak(enabled) }
    fun setMemoryEnabled(enabled: Boolean) = viewModelScope.launch { preferencesManager.setMemoryEnabled(enabled) }

    suspend fun testApiKeyConnection(key: String, model: String): Result<String> {
        if (userSettings.value.offlineMode) {
            return Result.success("100% Offline Mode Active ⚡ (No Internet Needed)")
        }
        return aiRepository.testConnection(key, model)
    }

    suspend fun fetchLiveModels(customKey: String = ""): Result<List<String>> {
        _isFetchingModels.value = true
        val keyToUse = if (customKey.isNotBlank()) customKey else userSettings.value.customApiKey
        val result = aiRepository.fetchAvailableModels(keyToUse)
        _isFetchingModels.value = false
        result.onSuccess { liveList ->
            if (liveList.isNotEmpty()) {
                _availableModels.value = liveList
                val current = GeminiModelCatalog.migrateIfDeprecated(userSettings.value.modelName)
                if (current !in liveList) {
                    updateModel(liveList.first())
                }
            }
        }
        return result
    }

    override fun onCleared() {
        super.onCleared()
        offlineAudioPlayer.stop()
        speechRecognizerHelper.stopListening()
        textToSpeechHelper.shutdown()
    }
}
