package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.theme.BuiltInThemes
import com.example.domain.theme.SonicThemeConfig
import com.example.notification.FastNotificationPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sonicDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonic_sms_prefs")

class SettingsRepository(private val context: Context) {
    private val settingsKey = stringPreferencesKey("sonic_settings_json")
    private val customThemeKey = stringPreferencesKey("sonic_active_theme_json")

    val settingsFlow: Flow<SonicSettings> = context.sonicDataStore.data.map { prefs ->
        SonicSettings.fromJson(prefs[settingsKey])
    }

    val activeThemeConfigFlow: Flow<SonicThemeConfig> = context.sonicDataStore.data.map { prefs ->
        val raw = prefs[customThemeKey]
        if (raw.isNullOrBlank()) {
            BuiltInThemes.liquidGlassAurora
        } else {
            SonicThemeConfig.fromJson(raw) ?: BuiltInThemes.liquidGlassAurora
        }
    }

    suspend fun getSettingsSnapshot(): SonicSettings {
        return settingsFlow.first()
    }

    suspend fun getThemeSnapshot(): SonicThemeConfig {
        return activeThemeConfigFlow.first()
    }

    suspend fun updateSettings(transform: (SonicSettings) -> SonicSettings) {
        var updatedSnapshot: SonicSettings? = null
        context.sonicDataStore.edit { prefs ->
            val current = SonicSettings.fromJson(prefs[settingsKey])
            val updated = transform(current)
            updatedSnapshot = updated
            prefs[settingsKey] = updated.toJson()
        }
        updatedSnapshot?.let { FastNotificationPrefs.syncFromSettings(context, it) }
    }

    suspend fun updateActiveThemeConfig(transform: (SonicThemeConfig) -> SonicThemeConfig) {
        context.sonicDataStore.edit { prefs ->
            val current = prefs[customThemeKey]?.let { SonicThemeConfig.fromJson(it) }
                ?: BuiltInThemes.liquidGlassAurora
            val updated = transform(current)
            prefs[customThemeKey] = updated.toJson()
        }
    }

    suspend fun setActiveThemeConfig(config: SonicThemeConfig) {
        var updatedSnapshot: SonicSettings? = null
        context.sonicDataStore.edit { prefs ->
            prefs[customThemeKey] = config.toJson()
            val currentSettings = SonicSettings.fromJson(prefs[settingsKey])
            val updated = currentSettings.copy(
                activeThemeId = config.id,
                themeMode = config.baseMode
            )
            updatedSnapshot = updated
            prefs[settingsKey] = updated.toJson()
        }
        updatedSnapshot?.let { FastNotificationPrefs.syncFromSettings(context, it) }
    }

    suspend fun resetAllSettings() {
        val defaults = SonicSettings()
        context.sonicDataStore.edit { prefs ->
            prefs[settingsKey] = defaults.toJson()
            prefs[customThemeKey] = BuiltInThemes.liquidGlassAurora.toJson()
        }
        FastNotificationPrefs.syncFromSettings(context, defaults)
    }
}
