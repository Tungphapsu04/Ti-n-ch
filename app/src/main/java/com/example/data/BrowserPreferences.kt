package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.browserDataStore by preferencesDataStore(name = "questchrome_prefs")

enum class SearchEngine(val id: String, val label: String, val searchUrlPrefix: String) {
    GOOGLE("google", "Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("ddg", "DuckDuckGo", "https://duckduckgo.com/?q="),
    BING("bing", "Bing", "https://www.bing.com/search?q="),
    BRAVE("brave", "Brave Search", "https://search.brave.com/search?q=");

    companion object {
        fun fromId(id: String): SearchEngine = entries.firstOrNull { it.id == id } ?: GOOGLE
    }
}

enum class UserAgentProfile(val id: String, val label: String, val userAgent: String) {
    DESKTOP_WIN(
        "desktop_win",
        "Chrome PC (Windows)",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
    ),
    DESKTOP_MAC(
        "desktop_mac",
        "Chrome PC (macOS)",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
    ),
    META_QUEST(
        "meta_quest",
        "Meta Quest 3S VR",
        "Mozilla/5.0 (X11; Linux x86_64; Quest 3S) AppleWebKit/537.36 (KHTML, like Gecko) OculusBrowser/35.0.0.0 Chrome/131.0.0.0 VR Safari/537.36",
    ),
    MOBILE_ANDROID(
        "mobile_android",
        "Android Di động",
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
    );

    companion object {
        fun fromId(id: String): UserAgentProfile =
            entries.firstOrNull { it.id == id } ?: DESKTOP_WIN
    }
}

data class BrowserSettings(
    val themeId: String = "horizon_void",
    val searchEngineId: String = SearchEngine.GOOGLE.id,
    val userAgentId: String = UserAgentProfile.DESKTOP_WIN.id,
    val homeUrl: String = "chrome://newtab",
    val showBookmarksBar: Boolean = true,
    val vrTheaterMode: Boolean = true,
    val vrHandScrollControls: Boolean = false,
    val vrCurvedGlow: Boolean = true,
    val uiScale: Float = 1.0f,
    val defaultZoomPercent: Int = 100,
    val javaScriptEnabled: Boolean = true,
    val blockPopups: Boolean = true,
    val blockTrackersGlobal: Boolean = true,
    val thirdPartyCookies: Boolean = true,
    val hardwareAccelerationHint: Boolean = true,
    val forceWebDarkMode: Boolean = false,
) {
    val searchEngine: SearchEngine get() = SearchEngine.fromId(searchEngineId)
    val userAgentProfile: UserAgentProfile get() = UserAgentProfile.fromId(userAgentId)
}

class BrowserPreferences(private val context: Context) {
    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val USER_AGENT = stringPreferencesKey("user_agent")
        val HOME_URL = stringPreferencesKey("home_url")
        val SHOW_BOOKMARKS_BAR = booleanPreferencesKey("show_bookmarks_bar")
        val VR_THEATER_MODE = booleanPreferencesKey("vr_theater_mode")
        val VR_HAND_SCROLL = booleanPreferencesKey("vr_hand_scroll")
        val VR_CURVED_GLOW = booleanPreferencesKey("vr_curved_glow")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val DEFAULT_ZOOM = intPreferencesKey("default_zoom")
        val JS_ENABLED = booleanPreferencesKey("js_enabled")
        val BLOCK_POPUPS = booleanPreferencesKey("block_popups")
        val BLOCK_TRACKERS = booleanPreferencesKey("block_trackers")
        val THIRD_PARTY_COOKIES = booleanPreferencesKey("third_party_cookies")
        val FORCE_WEB_DARK = booleanPreferencesKey("force_web_dark")
    }

    val settingsFlow: Flow<BrowserSettings> = context.browserDataStore.data.map { prefs ->
        BrowserSettings(
            themeId = prefs[Keys.THEME_ID] ?: "horizon_void",
            searchEngineId = prefs[Keys.SEARCH_ENGINE] ?: SearchEngine.GOOGLE.id,
            userAgentId = prefs[Keys.USER_AGENT] ?: UserAgentProfile.DESKTOP_WIN.id,
            homeUrl = prefs[Keys.HOME_URL] ?: "chrome://newtab",
            showBookmarksBar = prefs[Keys.SHOW_BOOKMARKS_BAR] ?: true,
            vrTheaterMode = prefs[Keys.VR_THEATER_MODE] ?: true,
            vrHandScrollControls = prefs[Keys.VR_HAND_SCROLL] ?: false,
            vrCurvedGlow = prefs[Keys.VR_CURVED_GLOW] ?: true,
            uiScale = prefs[Keys.UI_SCALE] ?: 1.0f,
            defaultZoomPercent = prefs[Keys.DEFAULT_ZOOM] ?: 100,
            javaScriptEnabled = prefs[Keys.JS_ENABLED] ?: true,
            blockPopups = prefs[Keys.BLOCK_POPUPS] ?: true,
            blockTrackersGlobal = prefs[Keys.BLOCK_TRACKERS] ?: true,
            thirdPartyCookies = prefs[Keys.THIRD_PARTY_COOKIES] ?: true,
            forceWebDarkMode = prefs[Keys.FORCE_WEB_DARK] ?: false,
        )
    }

    suspend fun updateTheme(themeId: String) {
        context.browserDataStore.edit { it[Keys.THEME_ID] = themeId }
    }

    suspend fun updateSearchEngine(engineId: String) {
        context.browserDataStore.edit { it[Keys.SEARCH_ENGINE] = engineId }
    }

    suspend fun updateUserAgent(uaId: String) {
        context.browserDataStore.edit { it[Keys.USER_AGENT] = uaId }
    }

    suspend fun updateHomeUrl(url: String) {
        context.browserDataStore.edit { it[Keys.HOME_URL] = url }
    }

    suspend fun setShowBookmarksBar(show: Boolean) {
        context.browserDataStore.edit { it[Keys.SHOW_BOOKMARKS_BAR] = show }
    }

    suspend fun setVrTheaterMode(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.VR_THEATER_MODE] = enabled }
    }

    suspend fun setVrHandScrollControls(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.VR_HAND_SCROLL] = enabled }
    }

    suspend fun setVrCurvedGlow(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.VR_CURVED_GLOW] = enabled }
    }

    suspend fun setUiScale(scale: Float) {
        context.browserDataStore.edit { it[Keys.UI_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setDefaultZoom(zoom: Int) {
        context.browserDataStore.edit { it[Keys.DEFAULT_ZOOM] = zoom.coerceIn(50, 250) }
    }

    suspend fun setJavaScriptEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.JS_ENABLED] = enabled }
    }

    suspend fun setBlockPopups(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.BLOCK_POPUPS] = enabled }
    }

    suspend fun setBlockTrackers(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.BLOCK_TRACKERS] = enabled }
    }

    suspend fun setThirdPartyCookies(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.THIRD_PARTY_COOKIES] = enabled }
    }

    suspend fun setForceWebDarkMode(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.FORCE_WEB_DARK] = enabled }
    }
}
