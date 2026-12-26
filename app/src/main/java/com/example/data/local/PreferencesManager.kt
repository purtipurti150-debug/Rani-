package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.PersonaStyle
import com.example.data.model.ResponseLanguage
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "rani_settings")

class PreferencesManager(private val context: Context) {

    private val KEY_OFFLINE_MODE = booleanPreferencesKey("offline_mode")
    private val KEY_CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
    private val KEY_MODEL_NAME = stringPreferencesKey("model_name")
    private val KEY_PERSONA = stringPreferencesKey("persona_id")
    private val KEY_LANGUAGE = stringPreferencesKey("language_id")
    private val KEY_SPEECH_RATE = floatPreferencesKey("speech_rate")
    private val KEY_SPEECH_PITCH = floatPreferencesKey("speech_pitch")
    private val KEY_AUTO_SPEAK = booleanPreferencesKey("auto_speak")
    private val KEY_MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")

    val userSettingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val personaId = prefs[KEY_PERSONA] ?: PersonaStyle.SWEET_GIRLFRIEND.id
        val languageId = prefs[KEY_LANGUAGE] ?: ResponseLanguage.HINGLISH.id

        val persona = PersonaStyle.entries.find { it.id == personaId } ?: PersonaStyle.SWEET_GIRLFRIEND
        val language = ResponseLanguage.entries.find { it.id == languageId } ?: ResponseLanguage.HINGLISH

        UserSettings(
            offlineMode = prefs[KEY_OFFLINE_MODE] ?: true,
            customApiKey = prefs[KEY_CUSTOM_API_KEY] ?: "",
            modelName = com.example.data.ai.GeminiModelCatalog.migrateIfDeprecated(prefs[KEY_MODEL_NAME]),
            persona = persona,
            language = language,
            speechRate = prefs[KEY_SPEECH_RATE] ?: 1.0f,
            speechPitch = prefs[KEY_SPEECH_PITCH] ?: 1.15f,
            autoSpeakReplies = prefs[KEY_AUTO_SPEAK] ?: true,
            memoryEnabled = prefs[KEY_MEMORY_ENABLED] ?: true
        )
    }

    suspend fun updateApiKey(apiKey: String) {
        context.dataStore.edit { it[KEY_CUSTOM_API_KEY] = apiKey.trim() }
    }

    suspend fun updateModel(modelName: String) {
        context.dataStore.edit { it[KEY_MODEL_NAME] = modelName }
    }

    suspend fun updatePersona(persona: PersonaStyle) {
        context.dataStore.edit { it[KEY_PERSONA] = persona.id }
    }

    suspend fun updateLanguage(language: ResponseLanguage) {
        context.dataStore.edit { it[KEY_LANGUAGE] = language.id }
    }

    suspend fun updateVoiceSettings(rate: Float, pitch: Float) {
        context.dataStore.edit {
            it[KEY_SPEECH_RATE] = rate
            it[KEY_SPEECH_PITCH] = pitch
        }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_SPEAK] = enabled }
    }

    suspend fun setOfflineMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_OFFLINE_MODE] = enabled }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_MEMORY_ENABLED] = enabled }
    }
}
