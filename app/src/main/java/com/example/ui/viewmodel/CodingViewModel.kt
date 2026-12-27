package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.CodeSnippet
import com.example.data.model.UserSettings
import com.example.ui.ai.AiRepository
import com.example.ui.ai.AiRepositoryImpl
import com.example.ui.ai.CodingBrainStatus
import com.example.ui.ai.ComputeBackendOption
import com.example.ui.ai.OtaUpdateManager
import com.example.ui.ai.SharedLocalLlmHolder
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CodingViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val snippetDao = db.snippetDao()
    private val preferencesManager = PreferencesManager(application)
    private val aiRepository: AiRepository = AiRepositoryImpl()
    private val localBrainEngine = SharedLocalLlmHolder.get(application)

    val userSettings: StateFlow<UserSettings> = preferencesManager.userSettingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val savedSnippets: StateFlow<List<CodeSnippet>> = snippetDao.getAllSnippets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val brainStatus: StateFlow<CodingBrainStatus> = localBrainEngine.status

    private val _generatedCode = MutableStateFlow<String?>(null)
    val generatedCode: StateFlow<String?> = _generatedCode.asStateFlow()

    private val _activeSourceLabel = MutableStateFlow<String?>(null)
    val activeSourceLabel: StateFlow<String?> = _activeSourceLabel.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var activeGenerationJob: Job? = null

    fun selectBrain(brainId: String) {
        localBrainEngine.selectBrain(brainId)
    }

    fun setPreferredBackend(backend: ComputeBackendOption) {
        localBrainEngine.setPreferredBackend(backend)
    }

    fun downloadSelectedBrain() {
        val spec = brainStatus.value.selectedBrain
        val wifiOnly = userSettings.value.wifiOnlyDownload
        val wifiOk = !wifiOnly || OtaUpdateManager.isWifiConnected(getApplication())
        localBrainEngine.downloadBrain(spec, wifiCheckPassed = wifiOk)
    }

    fun cancelDownload() {
        localBrainEngine.cancelDownload()
    }

    fun importBrainUri(uri: Uri) {
        localBrainEngine.importBrainFromUri(uri)
    }

    fun loadSelectedBrain() {
        val spec = brainStatus.value.selectedBrain
        val maxCtx = userSettings.value.maxContextTokens.coerceIn(512, 2048)
        localBrainEngine.loadBrain(spec, brainStatus.value.preferredBackend, maxContextTokens = maxCtx)
    }

    fun unloadBrain() {
        localBrainEngine.unloadBrain()
    }

    fun deleteSelectedBrain() {
        localBrainEngine.deleteBrain(brainStatus.value.selectedBrain)
    }

    fun generateCode(prompt: String, language: String) {
        if (prompt.isBlank()) return
        activeGenerationJob?.cancel()

        activeGenerationJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            localBrainEngine.clearError()

            val currentBrain = brainStatus.value
            if (currentBrain.hasAnyLoadedBrain) {
                val activeSpec = currentBrain.brains.firstOrNull { it.id == currentBrain.loadedBrainId }
                _activeSourceLabel.value =
                    "${activeSpec?.displayName ?: "लोकल कोडिंग ब्रेन"} (${activeSpec?.format?.runtimeLabelHindi ?: "Local"})"
                _generatedCode.value = ""

                val result = localBrainEngine.generateCodeStreaming(
                    prompt = prompt,
                    language = language,
                    onChunk = { accumulated ->
                        _generatedCode.value = accumulated
                    }
                )
                _isLoading.value = false
                result.onSuccess { fullText ->
                    if (fullText.isNotBlank()) {
                        _generatedCode.value = fullText
                    }
                }.onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "लोकल कोडिंग ब्रेन में त्रुटि आई।"
                }
            } else {
                val settings = userSettings.value
                _activeSourceLabel.value = if (settings.offlineMode) {
                    "ऑफ़लाइन कोड टेम्पलेट (मॉडल लोड करें)"
                } else {
                    "ऑनलाइन ${settings.modelName}"
                }

                val result = aiRepository.generateCodeAssistant(
                    prompt = prompt,
                    language = language,
                    settings = settings
                )

                _isLoading.value = false
                result.onSuccess { code ->
                    _generatedCode.value = code
                }.onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "कोड बनाने में त्रुटि आई।"
                }
            }
        }
    }

    fun stopGeneration() {
        localBrainEngine.stopGeneration()
        activeGenerationJob?.cancel()
        _isLoading.value = false
    }

    fun saveSnippet(title: String, language: String, code: String, explanation: String = "") {
        viewModelScope.launch {
            snippetDao.insertSnippet(
                CodeSnippet(
                    title = title,
                    language = language,
                    code = code,
                    explanation = explanation
                )
            )
        }
    }

    fun deleteSnippet(snippet: CodeSnippet) {
        viewModelScope.launch {
            snippetDao.deleteSnippet(snippet)
        }
    }

    fun clearError() {
        _errorMessage.value = null
        localBrainEngine.clearError()
    }
}
