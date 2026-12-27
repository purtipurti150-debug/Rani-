package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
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
import com.example.data.ai.GeminiModelCatalog
import com.example.data.ai.RaniPersonality
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.TrainingDataExporter
import com.example.data.model.AiRoutingMode
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.LearnedRule
import com.example.data.model.PersonaStyle
import com.example.data.model.RagKnowledgeChunk
import com.example.data.model.ResponseLanguage
import com.example.data.model.ResponseLengthMode
import com.example.data.model.UserMemory
import com.example.data.model.UserSettings
import com.example.ui.ai.AiRepository
import com.example.ui.ai.AiRepositoryImpl
import com.example.ui.ai.CodingBrainStatus
import com.example.ui.ai.LocalRagRetriever
import com.example.ui.ai.LocalToolRouter
import com.example.ui.ai.OtaUpdateManager
import com.example.ui.ai.SharedLocalLlmHolder
import com.example.ui.components.OrbState
import com.example.voice.SpeechRecognizerHelper
import com.example.voice.SpeechState
import com.example.voice.TextToSpeechHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class RaniViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val sessionDao = db.sessionDao()
    private val chatDao = db.chatDao()
    private val memoryDao = db.memoryDao()
    private val learnedRuleDao = db.learnedRuleDao()
    private val ragDao = db.ragDao()
    private val preferencesManager = PreferencesManager(application)

    private val aiRepository: AiRepository = AiRepositoryImpl()
    val localLlmEngine = SharedLocalLlmHolder.get(application)
    val localBrainStatus: StateFlow<CodingBrainStatus> = localLlmEngine.status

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

    val sessions: StateFlow<List<ChatSession>> = sessionDao.getAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentSessionId = MutableStateFlow(ChatMessage.DEFAULT_SESSION_ID)
    val currentSessionId: StateFlow<String> = _currentSessionId.asStateFlow()

    val chatMessages: StateFlow<List<ChatMessage>> = _currentSessionId
        .flatMapLatest { sid -> chatDao.observeMessagesBySession(sid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userMemories: StateFlow<List<UserMemory>> = memoryDao.getAllMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val learnedRules: StateFlow<List<LearnedRule>> = learnedRuleDao.getAllRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ragChunks: StateFlow<List<RagKnowledgeChunk>> = ragDao.getAllChunks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingDraft = MutableStateFlow("")
    val streamingDraft: StateFlow<String> = _streamingDraft.asStateFlow()

    private val _statusNotice = MutableStateFlow<String?>(null)
    val statusNotice: StateFlow<String?> = _statusNotice.asStateFlow()

    private val _availableModels = MutableStateFlow(GeminiModelCatalog.defaultModels)
    val availableModels: StateFlow<List<String>> = _availableModels.asStateFlow()

    private val _isFetchingModels = MutableStateFlow(false)
    val isFetchingModels: StateFlow<Boolean> = _isFetchingModels.asStateFlow()

    private val _isLiveCallActive = MutableStateFlow(false)
    val isLiveCallActive: StateFlow<Boolean> = _isLiveCallActive.asStateFlow()

    private val _isCallMicMuted = MutableStateFlow(false)
    val isCallMicMuted: StateFlow<Boolean> = _isCallMicMuted.asStateFlow()

    private val _lastRaniCallLine = MutableStateFlow("")
    val lastRaniCallLine: StateFlow<String> = _lastRaniCallLine.asStateFlow()

    private val _isOtaSyncing = MutableStateFlow(false)
    val isOtaSyncing: StateFlow<Boolean> = _isOtaSyncing.asStateFlow()

    private val _otaStatusText = MutableStateFlow<String?>(null)
    val otaStatusText: StateFlow<String?> = _otaStatusText.asStateFlow()

    private var activeGenJob: Job? = null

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
        viewModelScope.launch {
            if (sessionDao.getSessionById(ChatMessage.DEFAULT_SESSION_ID) == null) {
                sessionDao.upsertSession(
                    ChatSession(id = ChatMessage.DEFAULT_SESSION_ID, title = "मुख्य बातचीत")
                )
            }
        }

        // Auto-rearm microphone in Full-Duplex Live Voice Call mode when Rani finishes speaking
        textToSpeechHelper.setOnSpeechCompleteListener {
            if (_isLiveCallActive.value && !_isCallMicMuted.value && !_isGenerating.value) {
                viewModelScope.launch {
                    delay(260)
                    if (_isLiveCallActive.value && !_isCallMicMuted.value && !textToSpeechHelper.isSpeaking.value) {
                        speechRecognizerHelper.startListening()
                    }
                }
            }
        }

        viewModelScope.launch {
            speechRecognizerHelper.speechState.collect { state ->
                when (state) {
                    is SpeechState.Success -> {
                        val spoken = state.recognizedText
                        speechRecognizerHelper.resetState()
                        sendUserMessage(spoken)
                    }
                    is SpeechState.Error -> {
                        _statusNotice.value = state.errorMessage
                        if (_isLiveCallActive.value && !_isCallMicMuted.value) {
                            delay(900)
                            if (_isLiveCallActive.value && !_isCallMicMuted.value && !textToSpeechHelper.isSpeaking.value) {
                                speechRecognizerHelper.startListening()
                            }
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    // ---- Session Management ----
    fun startNewSession() {
        viewModelScope.launch {
            val newId = UUID.randomUUID().toString()
            sessionDao.upsertSession(ChatSession(id = newId, title = "नई बातचीत"))
            _currentSessionId.value = newId
            _streamingDraft.value = ""
        }
    }

    fun selectSession(sessionId: String) {
        _currentSessionId.value = sessionId
        _streamingDraft.value = ""
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            chatDao.deleteMessagesBySession(sessionId)
            sessionDao.deleteSession(sessionId)
            if (_currentSessionId.value == sessionId) {
                val remaining = sessions.value.firstOrNull { it.id != sessionId }
                if (remaining != null) {
                    _currentSessionId.value = remaining.id
                } else {
                    startNewSession()
                }
            }
        }
    }

    // ---- Voice & Live Emotional Call ----
    fun startLiveCall() {
        _isLiveCallActive.value = true
        _isCallMicMuted.value = false
        textToSpeechHelper.stop()
        speechRecognizerHelper.startListening()
    }

    fun endLiveCall() {
        _isLiveCallActive.value = false
        _isCallMicMuted.value = false
        speechRecognizerHelper.stopListening()
        textToSpeechHelper.stop()
    }

    fun interruptAndListen() {
        // Instant barge-in: silence Rani and listen immediately
        textToSpeechHelper.stop()
        localLlmEngine.stopGeneration()
        activeGenJob?.cancel()
        _isGenerating.value = false
        _isCallMicMuted.value = false
        speechRecognizerHelper.startListening()
    }

    fun toggleCallMute() {
        val next = !_isCallMicMuted.value
        _isCallMicMuted.value = next
        if (next) speechRecognizerHelper.stopListening() else speechRecognizerHelper.startListening()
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

    fun activeEngineBadge(): String {
        val settings = userSettings.value
        val hasNet = OtaUpdateManager.isNetworkConnected(getApplication())
        val brain = localBrainStatus.value
        return when (settings.aiRoutingMode) {
            AiRoutingMode.ONLINE_ONLY -> "Gemini • ${settings.modelName}"
            AiRoutingMode.LOCAL_ONLY -> brain.loadedBrainDisplayName?.let { "लोकल • $it" } ?: "लोकल LLM (लोड करें)"
            AiRoutingMode.AUTO_HYBRID -> when {
                hasNet && aiRepository.resolveApiKey(settings).isNotBlank() -> "ऑटो • ${settings.modelName}"
                brain.hasAnyLoadedBrain -> "ऑटो • ${brain.loadedBrainDisplayName}"
                else -> "ऑटो • सेटअप आवश्यक"
            }
        }
    }

    // ---- Main Hybrid Send Flow (NO Fake if-else Replies) ----
    fun sendUserMessage(text: String, imageUri: Uri? = null) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && imageUri == null) return

        val effectivePrompt = trimmed.ifBlank { "कृपया इस छवि को समझाइए।" }
        val sessionId = _currentSessionId.value

        activeGenJob?.cancel()
        activeGenJob = viewModelScope.launch {
            val existingSession = sessionDao.getSessionById(sessionId)
            if (existingSession == null) {
                sessionDao.upsertSession(ChatSession(id = sessionId, title = effectivePrompt.take(36)))
            } else if (existingSession.title == "मुख्य बातचीत" || existingSession.title == "नई बातचीत") {
                sessionDao.updateTitle(sessionId, effectivePrompt.take(36))
            } else {
                sessionDao.touchSession(sessionId)
            }

            // 1. Insert user message
            chatDao.insertMessage(
                ChatMessage(
                    sessionId = sessionId,
                    sender = "USER",
                    text = effectivePrompt,
                    imageUri = imageUri?.toString()
                )
            )

            val lower = effectivePrompt.lowercase()

            // 2. Deterministic Smart Home IoT command
            if (imageUri == null && (lower.contains("light") || lower.contains("batti") || lower.contains("bulb") ||
                    lower.contains("thermostat") || lower.contains(" ac ") || lower.startsWith("ac ") ||
                    lower.contains("ceiling fan") || lower.contains("door lock") || lower.contains("smart plug"))
            ) {
                val (handled, iotReply) = smartHomeBridge.handleSmartHomeCommand(effectivePrompt)
                if (handled) {
                    insertAndMaybeSpeak(sessionId, iotReply, effectivePrompt, engineLabel = "स्मार्ट होम टूल")
                    return@launch
                }
            }

            // 3. Screen Automation (Touch / Scroll / Open App & Type)
            if (imageUri == null) {
                screenAutomationManager.parseCommand(effectivePrompt)?.let { screenAction ->
                    _isGenerating.value = true
                    val execResult = screenAutomationManager.executeAction(screenAction)
                    _isGenerating.value = false
                    insertAndMaybeSpeak(
                        sessionId = sessionId,
                        reply = execResult.message,
                        userPrompt = effectivePrompt,
                        actionType = if (execResult.needsAccessibilitySetup) "DEVICE" else null,
                        actionData = if (execResult.needsAccessibilitySetup) "ACCESSIBILITY" else null,
                        thoughtSummary = execResult.thoughtSummary,
                        engineLabel = "स्क्रीन ऑटोमेशन"
                    )
                    return@launch
                }
            }

            // 4. Deterministic Music command
            if (imageUri == null &&
                (lower.contains("gana") || lower.contains("song") || lower.contains("music") || lower.contains("गाना") || lower.contains("संगीत")) &&
                (lower.contains("chalao") || lower.contains("bajao") || lower.contains("play") || lower.contains("चलाओ") || lower.contains("बजाओ"))
            ) {
                val hasNet = OtaUpdateManager.isNetworkConnected(getApplication())
                if (!hasNet || userSettings.value.aiRoutingMode == AiRoutingMode.LOCAL_ONLY) {
                    offlineAudioPlayer.playByQuery(effectivePrompt)
                    val trackTitle = offlineAudioPlayer.currentTrackTitle.value ?: "ऑफ़लाइन लो-फाई धुन"
                    insertAndMaybeSpeak(
                        sessionId = sessionId,
                        reply = "ऑफ़लाइन प्लेयर से '$trackTitle' चला रही हूँ।",
                        userPrompt = effectivePrompt,
                        actionType = "OFFLINE_MUSIC",
                        actionData = effectivePrompt,
                        engineLabel = "ऑफ़लाइन म्यूज़िक टूल"
                    )
                } else {
                    youTubeHelper.searchAndPlay(effectivePrompt)
                    insertAndMaybeSpeak(
                        sessionId = sessionId,
                        reply = "यूट्यूब पर आपका गाना खोल रही हूँ।",
                        userPrompt = effectivePrompt,
                        actionType = "YOUTUBE",
                        actionData = effectivePrompt,
                        engineLabel = "यूट्यूब टूल"
                    )
                }
                return@launch
            }

            // 5. Explicit App Launch
            if (imageUri == null &&
                (lower.startsWith("open ") || lower.endsWith(" kholo") || lower.endsWith("खोलो"))
            ) {
                val (launched, feedback) = appLauncherHelper.findAndLaunchApp(effectivePrompt)
                if (launched) {
                    insertAndMaybeSpeak(
                        sessionId = sessionId,
                        reply = feedback,
                        userPrompt = effectivePrompt,
                        actionType = "OPEN_APP",
                        engineLabel = "ऐप लॉन्चर टूल"
                    )
                    return@launch
                }
            }

            // 6. Deterministic Local Tool (Math / Clock / Explicit Memory Save / WiFi-BT shortcuts)
            if (imageUri == null) {
                LocalToolRouter.tryHandleDeterministicTool(effectivePrompt)?.let { toolReply ->
                    insertAndMaybeSpeak(
                        sessionId = sessionId,
                        reply = toolReply.cleanText,
                        userPrompt = effectivePrompt,
                        actionType = toolReply.actionType,
                        actionData = toolReply.actionData,
                        thoughtSummary = toolReply.thoughtSummary,
                        engineLabel = toolReply.engineLabel
                    )
                    if (toolReply.actionType == "REMEMBER") {
                        toolReply.actionData?.let { data ->
                            val parts = data.split("|", limit = 2)
                            saveMemory(parts.getOrNull(0).orEmpty(), parts.getOrNull(1) ?: data)
                        }
                    } else if (toolReply.actionType == "DEVICE") {
                        executeAction("DEVICE", toolReply.actionData)
                    }
                    return@launch
                }
            }

            // 7. REAL HYBRID LLM GENERATION (Online Gemini <-> On-Device .litertlm / .task / .gguf)
            _isGenerating.value = true
            _streamingDraft.value = ""

            val settings = userSettings.value
            val activeRules = learnedRuleDao.getActiveRulesList()
            val allRag = ragDao.getAllChunksList()
            val topRag = LocalRagRetriever.retrieveTopChunks(effectivePrompt, allRag, maxResults = 3)
            val memories = if (settings.memoryEnabled) userMemories.value else emptyList()
            val history = chatDao.getRecentMessagesBySession(sessionId, 10).reversed()

            val unifiedSystemPrompt = RaniPersonality.buildSystemInstruction(
                persona = settings.persona,
                language = settings.language,
                lengthMode = settings.responseLengthMode,
                memories = memories,
                learnedRules = activeRules,
                ragChunks = topRag,
                customSystemPrompt = settings.customSystemPrompt
            )

            val hasNet = OtaUpdateManager.isNetworkConnected(getApplication())
            val hasApiKey = aiRepository.resolveApiKey(settings).isNotBlank()
            val hasLocalModel = localBrainStatus.value.hasAnyLoadedBrain

            val useOnline = when (settings.aiRoutingMode) {
                AiRoutingMode.ONLINE_ONLY -> true
                AiRoutingMode.LOCAL_ONLY -> false
                AiRoutingMode.AUTO_HYBRID -> hasNet && hasApiKey
            }

            if (useOnline) {
                val imagePayload = imageUri?.let { encodeImageUriToBase64(it) }
                val result = aiRepository.generateRaniReply(
                    prompt = effectivePrompt,
                    history = history,
                    settings = settings,
                    memories = memories,
                    learnedRules = activeRules,
                    ragChunks = topRag,
                    imageBase64 = imagePayload?.first,
                    imageMimeType = imagePayload?.second ?: "image/jpeg"
                )
                _isGenerating.value = false

                result.onSuccess { parsed ->
                    handleParsedLlmSuccess(sessionId, effectivePrompt, parsed)
                }.onFailure { err ->
                    // In AUTO_HYBRID, if online fails and a local LLM is loaded, gracefully fall back to real local LLM
                    if (settings.aiRoutingMode == AiRoutingMode.AUTO_HYBRID && hasLocalModel) {
                        runLocalLlmTurn(sessionId, effectivePrompt, unifiedSystemPrompt, settings)
                    } else {
                        insertAndMaybeSpeak(
                            sessionId = sessionId,
                            reply = "⚠️ ${err.localizedMessage ?: "Gemini से उत्तर नहीं मिला।"}",
                            userPrompt = effectivePrompt,
                            actionType = "OPEN_SETTINGS",
                            actionData = "API",
                            engineLabel = "त्रुटि"
                        )
                    }
                }
            } else if (hasLocalModel) {
                runLocalLlmTurn(sessionId, effectivePrompt, unifiedSystemPrompt, settings)
            } else {
                _isGenerating.value = false
                insertAndMaybeSpeak(
                    sessionId = sessionId,
                    reply = "अभी **ऑनलाइन Gemini** उपलब्ध नहीं है और कोई **लोकल LLM मॉडल** (`.litertlm`, `.task`, या `.gguf`) RAM में लोड नहीं है।\n\nमैं कोई नकली `if-else` जवाब नहीं दे रही हूँ। असली बातचीत के लिए:\n- **मॉडल चुनें:** नीचे बटन से `Qwen 2.5 1.5B (GGUF)` या `Qwen3 0.6B` लोड करें\n- **या ऑनलाइन मोड:** Settings में अपनी वैध Gemini API कुंजी डालकर **ऑनलाइन / ऑटो हाइब्रिड** चुनें।",
                    userPrompt = effectivePrompt,
                    actionType = "OPEN_MODELS",
                    actionData = "MODELS",
                    engineLabel = "मॉडल आवश्यक"
                )
            }
        }
    }

    private suspend fun runLocalLlmTurn(
        sessionId: String,
        userPrompt: String,
        systemPrompt: String,
        settings: UserSettings
    ) {
        val brain = localBrainStatus.value
        val activeName = brain.loadedBrainDisplayName ?: "लोकल LLM"
        val maxNewTokens = when (settings.responseLengthMode) {
            ResponseLengthMode.SHORT_FAST -> 180
            ResponseLengthMode.DETAILED_FRIENDLY -> 512
        }
        val result = localLlmEngine.generateWithSystemPrompt(
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            maxNewTokens = maxNewTokens,
            onChunk = { draft -> _streamingDraft.value = draft }
        )
        _isGenerating.value = false
        _streamingDraft.value = ""

        result.onSuccess { raw ->
            val parsed = RaniPersonality.parseResponse(
                rawResponse = raw.ifBlank { "मॉडल से खाली उत्तर मिला।" },
                engineLabel = "$activeName (${brain.loadedFormat?.runtimeLabelHindi ?: "Local"})"
            )
            handleParsedLlmSuccess(sessionId, userPrompt, parsed)
        }.onFailure { err ->
            insertAndMaybeSpeak(
                sessionId = sessionId,
                reply = "⚠️ ${err.localizedMessage ?: "लोकल LLM त्रुटि"}",
                userPrompt = userPrompt,
                actionType = "OPEN_MODELS",
                actionData = "MODELS",
                engineLabel = "लोकल त्रुटि"
            )
        }
    }

    private suspend fun handleParsedLlmSuccess(
        sessionId: String,
        userPrompt: String,
        parsed: RaniPersonality.ParsedResponse
    ) {
        insertAndMaybeSpeak(
            sessionId = sessionId,
            reply = parsed.cleanText,
            userPrompt = userPrompt,
            actionType = parsed.actionType,
            actionData = parsed.actionData,
            thoughtSummary = parsed.thoughtSummary,
            engineLabel = parsed.engineLabel
        )
        when (parsed.actionType) {
            "OPEN_APP" -> parsed.actionData?.let { appLauncherHelper.findAndLaunchApp(it) }
            "YOUTUBE" -> parsed.actionData?.let { youTubeHelper.searchAndPlay(it) }
            "OFFLINE_MUSIC" -> offlineAudioPlayer.playByQuery(parsed.actionData.orEmpty())
            "REMEMBER" -> parsed.actionData?.let { data ->
                val parts = data.split("|", ":", limit = 2)
                saveMemory(parts.getOrNull(0)?.trim() ?: "जानकारी", parts.getOrNull(1)?.trim() ?: data.trim())
            }
            "DEVICE" -> executeAction("DEVICE", parsed.actionData)
        }
    }

    private suspend fun insertAndMaybeSpeak(
        sessionId: String,
        reply: String,
        userPrompt: String,
        actionType: String? = null,
        actionData: String? = null,
        thoughtSummary: String? = null,
        engineLabel: String? = null
    ) {
        chatDao.insertMessage(
            ChatMessage(
                sessionId = sessionId,
                sender = "RANI",
                text = reply,
                actionType = actionType,
                actionData = actionData,
                thoughtSummary = thoughtSummary,
                promptContext = userPrompt,
                engineLabel = engineLabel
            )
        )
        _lastRaniCallLine.value = TextToSpeechHelper.sanitizeForNaturalSpeech(reply)
        if (userSettings.value.autoSpeakReplies || _isLiveCallActive.value) {
            textToSpeechHelper.speak(
                text = reply,
                pitch = userSettings.value.speechPitch,
                rate = userSettings.value.speechRate
            )
        }
    }

    // ---- Feedback, Learned Rules & .jsonl Self-Training ----
    fun markMessageLiked(message: ChatMessage) {
        viewModelScope.launch {
            chatDao.updateFeedback(message.id, ChatMessage.FEEDBACK_LIKED, null)
            val prompt = message.promptContext.orEmpty()
            if (prompt.isNotBlank()) {
                val sysPrompt = RaniPersonality.buildSystemInstruction(
                    persona = userSettings.value.persona,
                    language = userSettings.value.language,
                    lengthMode = userSettings.value.responseLengthMode,
                    memories = userMemories.value,
                    learnedRules = learnedRules.value
                )
                TrainingDataExporter.appendTrainingExample(
                    context = getApplication(),
                    systemPrompt = sysPrompt,
                    userPrompt = prompt,
                    assistantReply = message.text,
                    qualityTag = "LIKED"
                )
            }
        }
    }

    fun markMessageDisliked(message: ChatMessage) {
        viewModelScope.launch {
            chatDao.updateFeedback(message.id, ChatMessage.FEEDBACK_DISLIKED, null)
        }
    }

    fun submitCorrectionRule(message: ChatMessage, ruleInstruction: String, preferredReply: String) {
        viewModelScope.launch {
            val cleanRule = ruleInstruction.trim()
            val cleanReply = preferredReply.trim()
            if (cleanRule.isBlank()) return@launch

            chatDao.updateFeedback(
                messageId = message.id,
                feedbackState = ChatMessage.FEEDBACK_CORRECTED,
                correctionNote = cleanReply.ifBlank { cleanRule }
            )

            learnedRuleDao.insertRule(
                LearnedRule(
                    triggerContext = message.promptContext.orEmpty().ifBlank { message.text.take(60) },
                    ruleInstruction = cleanRule,
                    preferredReply = cleanReply
                )
            )

            val allRules = learnedRuleDao.getActiveRulesList()
            TrainingDataExporter.saveRulesJsonBackup(getApplication(), allRules)

            val targetAssistant = cleanReply.ifBlank { message.text }
            val sysPrompt = RaniPersonality.buildSystemInstruction(
                persona = userSettings.value.persona,
                language = userSettings.value.language,
                lengthMode = userSettings.value.responseLengthMode,
                learnedRules = allRules
            )
            TrainingDataExporter.appendTrainingExample(
                context = getApplication(),
                systemPrompt = sysPrompt,
                userPrompt = message.promptContext.orEmpty().ifBlank { "सामान्य सवाल" },
                assistantReply = targetAssistant,
                qualityTag = "CORRECTED"
            )
        }
    }

    fun addManualRule(ruleInstruction: String, exampleReply: String = "") {
        if (ruleInstruction.isBlank()) return
        viewModelScope.launch {
            learnedRuleDao.insertRule(
                LearnedRule(
                    triggerContext = "मैनुअल नियम",
                    ruleInstruction = ruleInstruction.trim(),
                    preferredReply = exampleReply.trim()
                )
            )
            TrainingDataExporter.saveRulesJsonBackup(getApplication(), learnedRuleDao.getActiveRulesList())
        }
    }

    fun toggleRuleActive(rule: LearnedRule) {
        viewModelScope.launch {
            learnedRuleDao.setRuleActive(rule.id, !rule.isActive)
        }
    }

    fun deleteRule(rule: LearnedRule) {
        viewModelScope.launch {
            learnedRuleDao.deleteRule(rule)
        }
    }

    suspend fun exportTrainingJsonl(): Pair<String, Int> {
        val allMsgs = chatDao.getAllMessagesList()
        val allRules = learnedRuleDao.getActiveRulesList()
        val sysPrompt = RaniPersonality.buildSystemInstruction(
            persona = userSettings.value.persona,
            language = userSettings.value.language,
            lengthMode = userSettings.value.responseLengthMode,
            learnedRules = allRules,
            customSystemPrompt = userSettings.value.customSystemPrompt
        )
        val (file, count) = TrainingDataExporter.rebuildJsonlFromDatabase(
            context = getApplication(),
            messages = allMsgs,
            rules = allRules,
            defaultSystemPrompt = sysPrompt
        )
        return file.absolutePath to count
    }

    suspend fun buildJsonlShareIntent(): Pair<Intent?, Int> {
        val (path, count) = exportTrainingJsonl()
        val file = java.io.File(path)
        if (!file.exists() || count == 0) return null to 0
        val text = withContext(Dispatchers.IO) { file.readText(Charsets.UTF_8) }
        return TrainingDataExporter.buildShareTextIntent("Rani AI LoRA डेटासेट (.jsonl)", text) to count
    }

    // ---- OTA Prompt / RAG / Model Manifest Sync ----
    fun syncOtaManifest(url: String) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) {
            _otaStatusText.value = "कृपया GitHub Raw JSON या Google Drive लिंक डालें।"
            return
        }
        viewModelScope.launch {
            _isOtaSyncing.value = true
            _otaStatusText.value = "अपडेट जाँच रही हूँ..."
            val settings = userSettings.value
            preferencesManager.updateOtaConfig(trimmed, settings.wifiOnlyDownload)

            val result = OtaUpdateManager.fetchManifest(
                context = getApplication(),
                rawUrl = trimmed,
                wifiOnly = settings.wifiOnlyDownload
            )
            _isOtaSyncing.value = false

            result.onSuccess { manifest ->
                if (manifest.ragChunks.isNotEmpty()) {
                    ragDao.deleteBySource("OTA")
                    ragDao.deleteBySource("DRIVE")
                    ragDao.insertChunks(manifest.ragChunks)
                }
                preferencesManager.markOtaSynced(manifest.version, manifest.systemPrompt)
                val modelNote = manifest.modelName?.let { " | नया मॉडल उपलब्ध: $it (${manifest.modelSizeMb} MB)" }.orEmpty()
                _otaStatusText.value = "सफल! वर्जन v${manifest.version} सिंक हुआ (${manifest.ragChunks.size} RAG जानकारी)$modelNote"
            }.onFailure { err ->
                _otaStatusText.value = "⚠️ ${err.localizedMessage ?: "अपडेट असफल (पुराना डेटा सुरक्षित है)"}"
            }
        }
    }

    fun addLocalRagChunk(title: String, content: String, keywords: String) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            ragDao.insertChunk(
                RagKnowledgeChunk(
                    title = title.trim(),
                    content = content.trim(),
                    keywords = keywords.trim(),
                    source = "LOCAL"
                )
            )
        }
    }

    fun deleteRagChunk(chunk: RagKnowledgeChunk) {
        viewModelScope.launch {
            ragDao.deleteChunk(chunk)
        }
    }

    // ---- Image Attachment Helper (5GB RAM Safe Downscale) ----
    private suspend fun encodeImageUriToBase64(uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val cr = getApplication<Application>().contentResolver
            val mime = cr.getType(uri) ?: "image/jpeg"
            val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
            val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            val maxDim = 960
            val scale = minOf(maxDim.toFloat() / rawBitmap.width, maxDim.toFloat() / rawBitmap.height, 1f)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (rawBitmap.width * scale).toInt().coerceAtLeast(1),
                    (rawBitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                rawBitmap
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
            if (scaled != rawBitmap) scaled.recycle()
            rawBitmap.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) to mime
        } catch (_: Exception) {
            null
        }
    }

    // ---- Utility & Existing Actions ----
    fun speakMessage(text: String) {
        textToSpeechHelper.speak(text, userSettings.value.speechPitch, userSettings.value.speechRate)
    }

    fun executeAction(type: String, data: String?) {
        viewModelScope.launch {
            when (type) {
                "OPEN_APP" -> data?.let { appLauncherHelper.findAndLaunchApp(it) }
                "YOUTUBE" -> data?.let { youTubeHelper.searchAndPlay(it) }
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
            chatDao.deleteMessagesBySession(_currentSessionId.value)
        }
    }

    fun saveMemory(key: String, value: String, category: String = "PREFERENCE") {
        if (key.isBlank() || value.isBlank()) return
        viewModelScope.launch {
            memoryDao.insertMemory(UserMemory(key = key.trim(), value = value.trim(), category = category))
        }
    }

    fun deleteMemory(memory: UserMemory) {
        viewModelScope.launch { memoryDao.deleteMemory(memory) }
    }

    fun clearAllMemories() {
        viewModelScope.launch { memoryDao.clearAllMemories() }
    }

    // ---- Settings Mutators ----
    fun setOfflineMode(enabled: Boolean) = viewModelScope.launch { preferencesManager.setOfflineMode(enabled) }
    fun setAiRoutingMode(mode: AiRoutingMode) = viewModelScope.launch { preferencesManager.updateAiRoutingMode(mode) }
    fun setResponseLengthMode(mode: ResponseLengthMode) = viewModelScope.launch { preferencesManager.updateResponseLengthMode(mode) }
    fun setMaxContextTokens(tokens: Int) = viewModelScope.launch { preferencesManager.updateMaxContextTokens(tokens) }
    fun updateApiKey(key: String) = viewModelScope.launch { preferencesManager.updateApiKey(key) }
    fun updateModel(model: String) = viewModelScope.launch { preferencesManager.updateModel(model) }
    fun updatePersona(persona: PersonaStyle) = viewModelScope.launch { preferencesManager.updatePersona(persona) }
    fun updateLanguage(lang: ResponseLanguage) = viewModelScope.launch { preferencesManager.updateLanguage(lang) }
    fun updateVoice(rate: Float, pitch: Float) = viewModelScope.launch { preferencesManager.updateVoiceSettings(rate, pitch) }
    fun setAutoSpeak(enabled: Boolean) = viewModelScope.launch { preferencesManager.setAutoSpeak(enabled) }
    fun setMemoryEnabled(enabled: Boolean) = viewModelScope.launch { preferencesManager.setMemoryEnabled(enabled) }
    fun updateCustomSystemPrompt(prompt: String) = viewModelScope.launch { preferencesManager.updateCustomSystemPrompt(prompt) }
    fun updateOtaConfig(url: String, wifiOnly: Boolean) = viewModelScope.launch { preferencesManager.updateOtaConfig(url, wifiOnly) }

    // Always test REAL API connection even when Offline/Local mode is active!
    suspend fun testApiKeyConnection(key: String, model: String): Result<String> {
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
