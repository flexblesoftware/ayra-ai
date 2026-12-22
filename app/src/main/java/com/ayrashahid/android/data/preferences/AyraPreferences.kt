package com.ayrashahid.android.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ayraDataStore by preferencesDataStore(name = "ayra_settings")

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val selectedPersonaId: String = "friendly",
    val selectedModelId: String = "gemini-3.8-live",
    val selectedVoice: String = "Aoede",
    val autoExtractMemory: Boolean = true,
    val language: String = "en-IN",
    val darkTheme: Boolean = true,
    val bargeInEnabled: Boolean = true,
    val encryptedApiKey: String = "",
    val lastResumptionHandle: String = ""
)

class AyraPreferences(private val context: Context) {

    val settingsFlow: Flow<UserSettings> = context.ayraDataStore.data.map { prefs ->
        UserSettings(
            onboardingCompleted = prefs[KEY_ONBOARDING] ?: false,
            selectedPersonaId = prefs[KEY_PERSONA_ID] ?: "friendly",
            selectedModelId = prefs[KEY_MODEL_ID] ?: "gemini-3.8-live",
            selectedVoice = prefs[KEY_VOICE] ?: "Aoede",
            autoExtractMemory = prefs[KEY_AUTO_MEMORY] ?: true,
            language = prefs[KEY_LANGUAGE] ?: "en-IN",
            darkTheme = prefs[KEY_DARK_THEME] ?: true,
            bargeInEnabled = prefs[KEY_BARGE_IN] ?: true,
            encryptedApiKey = prefs[KEY_ENC_API_KEY] ?: "",
            lastResumptionHandle = prefs[KEY_RESUMPTION] ?: ""
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.ayraDataStore.edit { it[KEY_ONBOARDING] = completed }
    }

    suspend fun setSelectedPersona(id: String) {
        context.ayraDataStore.edit { it[KEY_PERSONA_ID] = id }
    }

    suspend fun setSelectedModel(modelId: String) {
        context.ayraDataStore.edit { it[KEY_MODEL_ID] = modelId }
    }

    suspend fun setSelectedVoice(voice: String) {
        context.ayraDataStore.edit { it[KEY_VOICE] = voice }
    }

    suspend fun setAutoExtractMemory(enabled: Boolean) {
        context.ayraDataStore.edit { it[KEY_AUTO_MEMORY] = enabled }
    }

    suspend fun setLanguage(lang: String) {
        context.ayraDataStore.edit { it[KEY_LANGUAGE] = lang }
    }

    suspend fun setBargeInEnabled(enabled: Boolean) {
        context.ayraDataStore.edit { it[KEY_BARGE_IN] = enabled }
    }

    suspend fun saveEncryptedApiKey(ciphertext: String) {
        context.ayraDataStore.edit { it[KEY_ENC_API_KEY] = ciphertext }
    }

    suspend fun clearApiKey() {
        context.ayraDataStore.edit { it.remove(KEY_ENC_API_KEY) }
    }

    suspend fun saveResumptionHandle(handle: String) {
        context.ayraDataStore.edit { it[KEY_RESUMPTION] = handle }
    }

    companion object {
        private val KEY_ONBOARDING = booleanPreferencesKey("onboarding_completed")
        private val KEY_PERSONA_ID = stringPreferencesKey("selected_persona_id")
        private val KEY_MODEL_ID = stringPreferencesKey("selected_model_id")
        private val KEY_VOICE = stringPreferencesKey("selected_voice")
        private val KEY_AUTO_MEMORY = booleanPreferencesKey("auto_extract_memory")
        private val KEY_LANGUAGE = stringPreferencesKey("language")
        private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
        private val KEY_BARGE_IN = booleanPreferencesKey("barge_in_enabled")
        private val KEY_ENC_API_KEY = stringPreferencesKey("enc_gemini_api_key")
        private val KEY_RESUMPTION = stringPreferencesKey("session_resumption_handle")
    }
}
