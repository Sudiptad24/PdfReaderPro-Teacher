package com.rejowan.pdfreaderpro.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aiDataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_study_prefs")

enum class AiProvider { BUILTIN, GEMINI, CUSTOM }

data class AiStudyConfig(
    val provider: AiProvider = AiProvider.BUILTIN,
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-2.0-flash",
    val customBaseUrl: String = "",
    val customApiKey: String = "",
    val customModel: String = "gpt-4o-mini"
)

data class StudyDayStats(
    val dayKey: String = "",
    val focusedSeconds: Long = 0L
)

class AiPreferencesStore(private val context: Context) {
    private object Keys {
        val PROVIDER = stringPreferencesKey("ai_provider")
        val GEMINI_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val CUSTOM_BASE = stringPreferencesKey("custom_base_url")
        val CUSTOM_KEY = stringPreferencesKey("custom_api_key")
        val CUSTOM_MODEL = stringPreferencesKey("custom_model")
        val FOCUS_DAY = stringPreferencesKey("focus_day")
        val FOCUS_SECONDS = longPreferencesKey("focus_seconds")
    }

    val config: Flow<AiStudyConfig> = context.aiDataStore.data.map { p ->
        val geminiKey = p[Keys.GEMINI_KEY].orEmpty()
        val storedProvider = p[Keys.PROVIDER]?.let {
            runCatching { AiProvider.valueOf(it) }.getOrNull()
        }
        val resolvedProvider = storedProvider
            ?: if (geminiKey.isNotBlank()) AiProvider.GEMINI else AiProvider.BUILTIN

        AiStudyConfig(
            provider = resolvedProvider,
            geminiApiKey = geminiKey,
            geminiModel = p[Keys.GEMINI_MODEL]?.takeIf { it.isNotBlank() } ?: "gemini-2.0-flash",
            customBaseUrl = p[Keys.CUSTOM_BASE].orEmpty(),
            customApiKey = p[Keys.CUSTOM_KEY].orEmpty(),
            customModel = p[Keys.CUSTOM_MODEL]?.takeIf { it.isNotBlank() } ?: "gpt-4o-mini"
        )
    }

    val studyDayStats: Flow<StudyDayStats> = context.aiDataStore.data.map { p ->
        StudyDayStats(
            dayKey = p[Keys.FOCUS_DAY].orEmpty(),
            focusedSeconds = p[Keys.FOCUS_SECONDS] ?: 0L
        )
    }

    suspend fun setProvider(provider: AiProvider) {
        context.aiDataStore.edit { it[Keys.PROVIDER] = provider.name }
    }

    suspend fun setGeminiApiKey(key: String) {
        context.aiDataStore.edit { it[Keys.GEMINI_KEY] = key.trim() }
    }

    suspend fun setGeminiModel(model: String) {
        context.aiDataStore.edit { it[Keys.GEMINI_MODEL] = model.trim().ifEmpty { "gemini-2.0-flash" } }
    }

    suspend fun setCustomBaseUrl(url: String) {
        context.aiDataStore.edit { it[Keys.CUSTOM_BASE] = url.trim() }
    }

    suspend fun setCustomApiKey(key: String) {
        context.aiDataStore.edit { it[Keys.CUSTOM_KEY] = key.trim() }
    }

    suspend fun setCustomModel(model: String) {
        context.aiDataStore.edit { it[Keys.CUSTOM_MODEL] = model.trim().ifEmpty { "gpt-4o-mini" } }
    }

    suspend fun saveFullConfig(
        provider: AiProvider,
        geminiApiKey: String,
        geminiModel: String,
        customBaseUrl: String,
        customApiKey: String,
        customModel: String
    ) {
        context.aiDataStore.edit { prefs ->
            prefs[Keys.PROVIDER] = provider.name
            prefs[Keys.GEMINI_KEY] = geminiApiKey.trim()
            prefs[Keys.GEMINI_MODEL] = geminiModel.trim().ifEmpty { "gemini-2.0-flash" }
            prefs[Keys.CUSTOM_BASE] = customBaseUrl.trim()
            prefs[Keys.CUSTOM_KEY] = customApiKey.trim()
            prefs[Keys.CUSTOM_MODEL] = customModel.trim().ifEmpty { "gpt-4o-mini" }
        }
    }

    suspend fun addFocusedSeconds(seconds: Long, dayKey: String) {
        if (seconds <= 0) return
        context.aiDataStore.edit { prefs ->
            val currentDay = prefs[Keys.FOCUS_DAY].orEmpty()
            val current = if (currentDay == dayKey) prefs[Keys.FOCUS_SECONDS] ?: 0L else 0L
            prefs[Keys.FOCUS_DAY] = dayKey
            prefs[Keys.FOCUS_SECONDS] = current + seconds
        }
    }
}
