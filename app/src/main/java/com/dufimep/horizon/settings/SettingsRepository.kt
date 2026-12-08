package com.dufimep.horizon.settings

import android.content.Context
import androidx.datastore.core.DataStore
import com.dufimep.horizon.data.DownloadQuality
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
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

enum class AppLanguage(
    val label: String,
    val tag: String?,
) {
    SYSTEM("Sistem", null),
    INDONESIAN("Indonesia", "id"),
    ENGLISH("English", "en"),
}

enum class SmartDownloadMode {
    OFF,
    FAVORITES,
    HISTORY,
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
    private val smartDownloadModeKey = stringPreferencesKey("smart_download_mode")
    private val downloadWifiOnlyKey = booleanPreferencesKey("download_wifi_only")
    private val downloadLimitMbKey = longPreferencesKey("download_limit_mb")
    private val downloadQualityKey = stringPreferencesKey("download_quality")
    private val crossfadeSecondsKey = intPreferencesKey("crossfade_seconds")
    private val appFontKey = stringPreferencesKey("app_font")
    private val appTextSizeKey = stringPreferencesKey("app_text_size")
    private val appAccentKey = stringPreferencesKey("app_accent")
    private val appLanguageKey = stringPreferencesKey("app_language")
    private val lyricsLanguageKey = stringPreferencesKey("lyrics_language")
    private val lyricsShowOriginalKey = booleanPreferencesKey("lyrics_show_original")
    private val lyricsRomanizeKey = booleanPreferencesKey("lyrics_romanize")
    private val lyricsAutoFetchKey = booleanPreferencesKey("lyrics_auto_fetch")

    val themeMode: Flow<ThemeMode> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            ThemeMode.entries.firstOrNull { it.name == preferences[themeKey] } ?: ThemeMode.SYSTEM
        }

    val appFont: Flow<AppFont> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            AppFont.entries.firstOrNull { it.name == preferences[appFontKey] }
                ?: AppFont.JAKARTA
        }

    val appTextSize: Flow<AppTextSize> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            AppTextSize.entries.firstOrNull { it.name == preferences[appTextSizeKey] }
                ?: AppTextSize.NORMAL
        }

    val appAccent: Flow<AppAccent> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            AppAccent.entries.firstOrNull { it.name == preferences[appAccentKey] }
                ?: AppAccent.VIOLET
        }

    val appLanguage: Flow<AppLanguage> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            AppLanguage.entries.firstOrNull { it.name == preferences[appLanguageKey] }
                ?: AppLanguage.SYSTEM
        }

    val autoRadio: Flow<Boolean> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[autoRadioKey] ?: true }

    val lyricsLanguage: Flow<LyricsLanguage> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            LyricsLanguage.entries.firstOrNull {
                it.name == preferences[lyricsLanguageKey]
            } ?: LyricsLanguage.ORIGINAL
        }

    val lyricsShowOriginal: Flow<Boolean> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[lyricsShowOriginalKey] ?: true }

    val lyricsRomanize: Flow<Boolean> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[lyricsRomanizeKey] ?: false }

    val lyricsAutoFetch: Flow<Boolean> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[lyricsAutoFetchKey] ?: true }

    val lyricsSettings: Flow<LyricsSettings> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            LyricsSettings(
                language = LyricsLanguage.entries.firstOrNull {
                    it.name == preferences[lyricsLanguageKey]
                } ?: LyricsLanguage.ORIGINAL,
                showOriginal = preferences[lyricsShowOriginalKey] ?: true,
                romanize = preferences[lyricsRomanizeKey] ?: false,
                autoFetch = preferences[lyricsAutoFetchKey] ?: true,
            )
        }

    val autoUpdateCheck: Flow<Boolean> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[autoUpdateKey] ?: true }

    val lastUpdateCheckAt: Flow<Long> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[lastUpdateKey] ?: 0L }

    val skippedVersion: Flow<String> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[skippedVersionKey].orEmpty() }

    val smartDownloadMode: Flow<SmartDownloadMode> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            SmartDownloadMode.entries.firstOrNull {
                it.name == preferences[smartDownloadModeKey]
            } ?: SmartDownloadMode.OFF
        }

    val downloadWifiOnly: Flow<Boolean> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[downloadWifiOnlyKey] ?: true }

    val downloadLimitMb: Flow<Long> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[downloadLimitMbKey] ?: DEFAULT_DOWNLOAD_LIMIT_MB }

    val downloadQuality: Flow<DownloadQuality> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            DownloadQuality.entries.firstOrNull {
                it.name == preferences[downloadQualityKey]
            } ?: DownloadQuality.SEIMBANG
        }

    val crossfadeSeconds: Flow<Int> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences[crossfadeSecondsKey] ?: 0 }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { preferences ->
            preferences[themeKey] = mode.name
        }
    }

    suspend fun setAppFont(font: AppFont) {
        context.dataStore.edit { preferences ->
            preferences[appFontKey] = font.name
        }
    }

    suspend fun setAppTextSize(size: AppTextSize) {
        context.dataStore.edit { preferences ->
            preferences[appTextSizeKey] = size.name
        }
    }

    suspend fun setAppAccent(accent: AppAccent) {
        context.dataStore.edit { preferences ->
            preferences[appAccentKey] = accent.name
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { preferences ->
            preferences[appLanguageKey] = language.name
        }
    }

    suspend fun setAutoRadio(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[autoRadioKey] = enabled
        }
    }

    suspend fun setLyricsLanguage(language: LyricsLanguage) {
        context.dataStore.edit { preferences ->
            preferences[lyricsLanguageKey] = language.name
        }
    }

    suspend fun setLyricsShowOriginal(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[lyricsShowOriginalKey] = enabled
        }
    }

    suspend fun setLyricsRomanize(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[lyricsRomanizeKey] = enabled
        }
    }

    suspend fun setLyricsAutoFetch(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[lyricsAutoFetchKey] = enabled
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

    suspend fun setSmartDownloadMode(mode: SmartDownloadMode) {
        context.dataStore.edit { preferences ->
            preferences[smartDownloadModeKey] = mode.name
        }
    }

    suspend fun setDownloadWifiOnly(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[downloadWifiOnlyKey] = enabled
        }
    }

    suspend fun setDownloadLimitMb(limitMb: Long) {
        context.dataStore.edit { preferences ->
            preferences[downloadLimitMbKey] = limitMb.coerceAtLeast(0L)
        }
    }

    suspend fun setDownloadQuality(quality: DownloadQuality) {
        context.dataStore.edit { preferences ->
            preferences[downloadQualityKey] = quality.name
        }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.dataStore.edit { preferences ->
            preferences[crossfadeSecondsKey] = seconds.coerceIn(0, 12)
        }
    }

    companion object {
        const val DEFAULT_DOWNLOAD_LIMIT_MB = 2_048L
    }
}
