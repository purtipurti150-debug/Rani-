package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ai.GeminiModelCatalog
import com.example.data.model.AiRoutingMode
import com.example.data.model.PersonaStyle
import com.example.data.model.ResponseLanguage
import com.example.data.model.ResponseLengthMode
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "rani_settings")

class PreferencesManager(private val context: Context) {

    private val KEY_OFFLINE_MODE = booleanPreferencesKey("offline_mode")
    private val KEY_AI_ROUTING_MODE = stringPreferencesKey("ai_routing_mode")
    private val KEY_RESPONSE_LENGTH_MODE = stringPreferencesKey("response_length_mode")
    private val KEY_MAX_CONTEXT_TOKENS = intPreferencesKey("max_context_tokens")
    private val KEY_CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
    private val KEY_MODEL_NAME = stringPreferencesKey("model_name")
    private val KEY_PERSONA = stringPreferencesKey("persona_id")
    private val KEY_LANGUAGE = stringPreferencesKey("language_id")
    private val KEY_SPEECH_RATE = floatPreferencesKey("speech_rate")
    private val KEY_SPEECH_PITCH = floatPreferencesKey("speech_pitch")
    private val KEY_AUTO_SPEAK = booleanPreferencesKey("auto_speak")
    private val KEY_MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
    private val KEY_CUSTOM_SYSTEM_PROMPT = stringPreferencesKey("custom_system_prompt")
    private val KEY_OTA_MANIFEST_URL = stringPreferencesKey("ota_manifest_url")
    private val KEY_OTA_VERSION = intPreferencesKey("ota_version")
    private val KEY_WIFI_ONLY = booleanPreferencesKey("wifi_only_download")
    private val KEY_LAST_OTA_SYNC = longPreferencesKey("last_ota_sync_at")

    val userSettingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val personaId = prefs[KEY_PERSONA] ?: PersonaStyle.SWEET_GIRLFRIEND.id
        val languageId = prefs[KEY_LANGUAGE] ?: ResponseLanguage.HINDI.id
        val routingId = prefs[KEY_AI_ROUTING_MODE]
        val lengthId = prefs[KEY_RESPONSE_LENGTH_MODE] ?: ResponseLengthMode.DETAILED_FRIENDLY.id

        val legacyOffline = prefs[KEY_OFFLINE_MODE] ?: false
        val routingMode = if (routingId != null) {
            AiRoutingMode.entries.find { it.id == routingId } ?: AiRoutingMode.AUTO_HYBRID
        } else if (legacyOffline) {
            AiRoutingMode.LOCAL_ONLY
        } else {
            AiRoutingMode.AUTO_HYBRID
        }

        val persona = PersonaStyle.entries.find { it.id == personaId } ?: PersonaStyle.SWEET_GIRLFRIEND
        val language = ResponseLanguage.entries.find { it.id == languageId } ?: ResponseLanguage.HINDI
        val lengthMode = ResponseLengthMode.entries.find { it.id == lengthId } ?: ResponseLengthMode.DETAILED_FRIENDLY

        UserSettings(
            offlineMode = routingMode == AiRoutingMode.LOCAL_ONLY,
            aiRoutingMode = routingMode,
            responseLengthMode = lengthMode,
            maxContextTokens = (prefs[KEY_MAX_CONTEXT_TOKENS] ?: 2048).coerceIn(512, 4096),
            customApiKey = sanitizeApiKey(prefs[KEY_CUSTOM_API_KEY].orEmpty()),
            modelName = GeminiModelCatalog.migrateIfDeprecated(prefs[KEY_MODEL_NAME]),
            persona = persona,
            language = language,
            speechRate = prefs[KEY_SPEECH_RATE] ?: 0.95f,
            speechPitch = prefs[KEY_SPEECH_PITCH] ?: 1.18f,
            autoSpeakReplies = prefs[KEY_AUTO_SPEAK] ?: true,
            memoryEnabled = prefs[KEY_MEMORY_ENABLED] ?: true,
            customSystemPrompt = prefs[KEY_CUSTOM_SYSTEM_PROMPT] ?: "",
            otaManifestUrl = prefs[KEY_OTA_MANIFEST_URL] ?: "",
            otaVersion = prefs[KEY_OTA_VERSION] ?: 0,
            wifiOnlyDownload = prefs[KEY_WIFI_ONLY] ?: true,
            lastOtaSyncAt = prefs[KEY_LAST_OTA_SYNC] ?: 0L
        )
    }

    suspend fun updateApiKey(apiKey: String) {
        context.dataStore.edit { it[KEY_CUSTOM_API_KEY] = sanitizeApiKey(apiKey) }
    }

    suspend fun updateModel(modelName: String) {
        context.dataStore.edit { it[KEY_MODEL_NAME] = GeminiModelCatalog.migrateIfDeprecated(modelName) }
    }

    suspend fun updatePersona(persona: PersonaStyle) {
        context.dataStore.edit { it[KEY_PERSONA] = persona.id }
    }

    suspend fun updateLanguage(language: ResponseLanguage) {
        context.dataStore.edit { it[KEY_LANGUAGE] = language.id }
    }

    suspend fun updateAiRoutingMode(mode: AiRoutingMode) {
        context.dataStore.edit {
            it[KEY_AI_ROUTING_MODE] = mode.id
            it[KEY_OFFLINE_MODE] = (mode == AiRoutingMode.LOCAL_ONLY)
        }
    }

    suspend fun updateResponseLengthMode(mode: ResponseLengthMode) {
        context.dataStore.edit { it[KEY_RESPONSE_LENGTH_MODE] = mode.id }
    }

    suspend fun updateMaxContextTokens(tokens: Int) {
        context.dataStore.edit { it[KEY_MAX_CONTEXT_TOKENS] = tokens.coerceIn(512, 4096) }
    }

    suspend fun updateVoiceSettings(rate: Float, pitch: Float) {
        context.dataStore.edit {
            it[KEY_SPEECH_RATE] = rate.coerceIn(0.6f, 1.5f)
            it[KEY_SPEECH_PITCH] = pitch.coerceIn(0.7f, 1.6f)
        }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_SPEAK] = enabled }
    }

    suspend fun setOfflineMode(enabled: Boolean) {
        context.dataStore.edit {
            it[KEY_OFFLINE_MODE] = enabled
            it[KEY_AI_ROUTING_MODE] = if (enabled) AiRoutingMode.LOCAL_ONLY.id else AiRoutingMode.AUTO_HYBRID.id
        }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_MEMORY_ENABLED] = enabled }
    }

    suspend fun updateCustomSystemPrompt(prompt: String) {
        context.dataStore.edit { it[KEY_CUSTOM_SYSTEM_PROMPT] = prompt.trim() }
    }

    suspend fun updateOtaConfig(manifestUrl: String, wifiOnly: Boolean) {
        context.dataStore.edit {
            it[KEY_OTA_MANIFEST_URL] = manifestUrl.trim()
            it[KEY_WIFI_ONLY] = wifiOnly
        }
    }

    suspend fun markOtaSynced(version: Int, newSystemPrompt: String? = null) {
        context.dataStore.edit {
            it[KEY_OTA_VERSION] = version
            it[KEY_LAST_OTA_SYNC] = System.currentTimeMillis()
            if (!newSystemPrompt.isNullOrBlank()) {
                it[KEY_CUSTOM_SYSTEM_PROMPT] = newSystemPrompt.trim()
            }
        }
    }

    companion object {
        fun sanitizeApiKey(raw: String): String {
            return raw
                .replace(Regex("[\\u200B-\\u200D\\uFEFF]"), "")
                .replace("\n", "")
                .replace("\r", "")
                .replace("\t", "")
                .trim()
                .removePrefix("GEMINI_API_KEY=")
                .removePrefix("API_KEY=")
                .removePrefix("Bearer ")
                .trim('"', '\'', ' ')
                .replace(" ", "")
        }
    }
}
