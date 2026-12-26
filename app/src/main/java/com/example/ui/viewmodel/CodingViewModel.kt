package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.CodeSnippet
import com.example.data.model.UserSettings
import com.example.ui.ai.AiRepository
import com.example.ui.ai.AiRepositoryImpl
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

    val userSettings: StateFlow<UserSettings> = preferencesManager.userSettingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val savedSnippets: StateFlow<List<CodeSnippet>> = snippetDao.getAllSnippets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _generatedCode = MutableStateFlow<String?>(null)
    val generatedCode: StateFlow<String?> = _generatedCode.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun generateCode(prompt: String, language: String) {
        if (prompt.isBlank()) return

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = aiRepository.generateCodeAssistant(
                prompt = prompt,
                language = language,
                settings = userSettings.value
            )

            _isLoading.value = false
            result.onSuccess { code ->
                _generatedCode.value = code
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Code generate karne mein error aayi."
            }
        }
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
    }
}
