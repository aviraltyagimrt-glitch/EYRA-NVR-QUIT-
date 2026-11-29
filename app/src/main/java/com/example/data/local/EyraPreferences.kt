package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.eyraDataStore by preferencesDataStore(name = "eyra_preferences")

data class LocalPrefsState(
    val monitoringPaused: Boolean = false,
    val enabledSources: Set<String> = setOf("whatsapp", "gmail", "sms", "instagram"),
    val demoModeEnabled: Boolean = false,
    val language: String = "en",
    val themeMode: String = "dark",
    val aiAutoAnalyze: Boolean = true
)

class EyraPreferences(private val context: Context) {

    private object Keys {
        val MONITORING_PAUSED = booleanPreferencesKey("monitoring_paused")
        val ENABLED_SOURCES = stringSetPreferencesKey("enabled_sources")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AI_AUTO_ANALYZE = booleanPreferencesKey("ai_auto_analyze")
    }

    val prefsFlow: Flow<LocalPrefsState> = context.eyraDataStore.data.map { prefs ->
        LocalPrefsState(
            monitoringPaused = prefs[Keys.MONITORING_PAUSED] ?: false,
            enabledSources = prefs[Keys.ENABLED_SOURCES] ?: setOf("whatsapp", "gmail", "sms", "instagram"),
            demoModeEnabled = prefs[Keys.DEMO_MODE] ?: false,
            language = prefs[Keys.LANGUAGE] ?: "en",
            themeMode = prefs[Keys.THEME_MODE] ?: "dark",
            aiAutoAnalyze = prefs[Keys.AI_AUTO_ANALYZE] ?: true
        )
    }

    suspend fun getSnapshot(): LocalPrefsState = prefsFlow.first()

    suspend fun setMonitoringPaused(paused: Boolean) {
        context.eyraDataStore.edit { it[Keys.MONITORING_PAUSED] = paused }
    }

    suspend fun setSourceEnabled(source: String, enabled: Boolean) {
        context.eyraDataStore.edit { prefs ->
            val current = prefs[Keys.ENABLED_SOURCES] ?: setOf("whatsapp", "gmail", "sms", "instagram")
            prefs[Keys.ENABLED_SOURCES] = if (enabled) current + source else current - source
        }
    }

    suspend fun setDemoMode(enabled: Boolean) {
        context.eyraDataStore.edit { it[Keys.DEMO_MODE] = enabled }
    }

    suspend fun setLanguage(lang: String) {
        context.eyraDataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun setThemeMode(mode: String) {
        context.eyraDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setAiAutoAnalyze(enabled: Boolean) {
        context.eyraDataStore.edit { it[Keys.AI_AUTO_ANALYZE] = enabled }
    }
}
