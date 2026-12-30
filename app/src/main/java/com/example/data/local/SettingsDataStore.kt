package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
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
        val TEXT_ZOOM_PERCENT = intPreferencesKey("text_zoom_percent")
        val COSMETIC_AD_BLOCK = booleanPreferencesKey("cosmetic_ad_block")
        val CUSTOM_BLOCKED_DOMAINS = stringSetPreferencesKey("custom_blocked_domains")
        val AD_BLOCK_ALLOWLIST = stringSetPreferencesKey("ad_block_allowlist")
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
            textZoomPercent = (prefs[Keys.TEXT_ZOOM_PERCENT] ?: 100).coerceIn(75, 200),
            cosmeticAdBlockEnabled = prefs[Keys.COSMETIC_AD_BLOCK] ?: true,
            customBlockedDomains = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet(),
            adBlockAllowlist = prefs[Keys.AD_BLOCK_ALLOWLIST] ?: emptySet(),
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

    suspend fun setTextZoomPercent(percent: Int) {
        context.bloodPrefsDataStore.edit { it[Keys.TEXT_ZOOM_PERCENT] = percent.coerceIn(75, 200) }
    }

    suspend fun setCosmeticAdBlock(enabled: Boolean) {
        context.bloodPrefsDataStore.edit { it[Keys.COSMETIC_AD_BLOCK] = enabled }
    }

    suspend fun addCustomBlockedDomain(domain: String) {
        context.bloodPrefsDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
            prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = current + domain
        }
    }

    suspend fun removeCustomBlockedDomain(domain: String) {
        context.bloodPrefsDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
            prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = current - domain
        }
    }

    suspend fun toggleAllowlistHost(host: String): Boolean {
        var isNowAllowed = false
        context.bloodPrefsDataStore.edit { prefs ->
            val current = prefs[Keys.AD_BLOCK_ALLOWLIST] ?: emptySet()
            if (host in current) {
                prefs[Keys.AD_BLOCK_ALLOWLIST] = current - host
                isNowAllowed = false
            } else {
                prefs[Keys.AD_BLOCK_ALLOWLIST] = current + host
                isNowAllowed = true
            }
        }
        return isNowAllowed
    }
}
