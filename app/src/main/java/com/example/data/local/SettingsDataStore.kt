package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BrowserSettings
import com.example.model.SearchEngine
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bloodPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "blood_browser_settings",
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TRACKER_SHIELD = booleanPreferencesKey("tracker_shield")
        val JAVASCRIPT = booleanPreferencesKey("javascript_enabled")
        val FORCE_DARK_WEB = booleanPreferencesKey("force_dark_web")
        val DEFAULT_DESKTOP = booleanPreferencesKey("default_desktop")
        val BLOCK_THIRD_PARTY_COOKIES = booleanPreferencesKey("block_third_party_cookies")
    }

    val settingsFlow: Flow<BrowserSettings> = context.bloodPrefsDataStore.data.map { prefs ->
        BrowserSettings(
            searchEngine = prefs[Keys.SEARCH_ENGINE]
                ?.let { name -> SearchEngine.entries.find { it.name == name } }
                ?: SearchEngine.DUCKDUCKGO,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { name -> ThemeMode.entries.find { it.name == name } }
                ?: ThemeMode.DARK,
            trackerShieldEnabled = prefs[Keys.TRACKER_SHIELD] ?: true,
            javaScriptEnabled = prefs[Keys.JAVASCRIPT] ?: true,
            forceDarkWebPages = prefs[Keys.FORCE_DARK_WEB] ?: false,
            defaultDesktopMode = prefs[Keys.DEFAULT_DESKTOP] ?: false,
            blockThirdPartyCookies = prefs[Keys.BLOCK_THIRD_PARTY_COOKIES] ?: true,
        )
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.bloodPrefsDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.bloodPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setTrackerShield(enabled: Boolean) {
        context.bloodPrefsDataStore.edit { it[Keys.TRACKER_SHIELD] = enabled }
    }

    suspend fun setJavaScript(enabled: Boolean) {
        context.bloodPrefsDataStore.edit { it[Keys.JAVASCRIPT] = enabled }
    }

    suspend fun setForceDarkWebPages(enabled: Boolean) {
        context.bloodPrefsDataStore.edit { it[Keys.FORCE_DARK_WEB] = enabled }
    }

    suspend fun setDefaultDesktopMode(enabled: Boolean) {
        context.bloodPrefsDataStore.edit { it[Keys.DEFAULT_DESKTOP] = enabled }
    }

    suspend fun setBlockThirdPartyCookies(enabled: Boolean) {
        context.bloodPrefsDataStore.edit { it[Keys.BLOCK_THIRD_PARTY_COOKIES] = enabled }
    }
}
