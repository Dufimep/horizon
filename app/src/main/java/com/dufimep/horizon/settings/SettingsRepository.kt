package com.dufimep.horizon.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "horizon_settings")

class SettingsRepository(
    private val context: Context,
) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val autoRadioKey = booleanPreferencesKey("auto_radio")
    private val autoUpdateKey = booleanPreferencesKey("auto_update_check")
    private val lastUpdateKey = longPreferencesKey("last_update_check")
    private val skippedVersionKey = stringPreferencesKey("skipped_version")

    val themeMode: Flow<ThemeMode> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            ThemeMode.entries.firstOrNull { it.name == preferences[themeKey] } ?: ThemeMode.SYSTEM
        }

    val autoRadio: Flow<Boolean> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[autoRadioKey] ?: true }

    val autoUpdateCheck: Flow<Boolean> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[autoUpdateKey] ?: true }

    val lastUpdateCheckAt: Flow<Long> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[lastUpdateKey] ?: 0L }

    val skippedVersion: Flow<String> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[skippedVersionKey].orEmpty() }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { preferences ->
            preferences[themeKey] = mode.name
        }
    }

    suspend fun setAutoRadio(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[autoRadioKey] = enabled
        }
    }

    suspend fun setAutoUpdateCheck(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[autoUpdateKey] = enabled
        }
    }

    suspend fun markUpdateChecked(at: Long) {
        context.dataStore.edit { preferences ->
            preferences[lastUpdateKey] = at
        }
    }

    suspend fun skipVersion(version: String) {
        context.dataStore.edit { preferences ->
            preferences[skippedVersionKey] = version
        }
    }

    suspend fun clearSkippedVersion() {
        context.dataStore.edit { preferences ->
            preferences.remove(skippedVersionKey)
        }
    }
}
