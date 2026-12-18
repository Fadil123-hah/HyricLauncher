package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccountState
import com.example.domain.model.AppPreferences
import com.example.domain.model.ThemeMode
import com.example.domain.model.UiSurfaceStyle
import com.example.domain.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.hyrifyDataStore: DataStore<Preferences> by preferencesDataStore(name = "hyrify_prefs")

class PreferencesDataStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SURFACE_STYLE = stringPreferencesKey("surface_style")
        val AUTO_MINIMIZE_BUBBLE = booleanPreferencesKey("auto_minimize_bubble")
        val AUTOPLAY_ENABLED = booleanPreferencesKey("autoplay_enabled")
        val PRELOAD_THRESHOLD_SEC = intPreferencesKey("preload_threshold_sec")
        val LYRICS_FONT_SIZE_SP = floatPreferencesKey("lyrics_font_size_sp")
        val LYRICS_OFFSET_MS = longPreferencesKey("lyrics_offset_ms")
        val HISTORY_PAUSED = booleanPreferencesKey("history_paused")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val GUEST_WARNING_DISMISSED = booleanPreferencesKey("guest_warning_dismissed")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val AUTH_USER_JSON = stringPreferencesKey("auth_user_json")
        val AUTH_API_KEY = stringPreferencesKey("auth_api_key")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
    }

    val preferencesFlow: Flow<AppPreferences> = context.hyrifyDataStore.data.map { prefs ->
        AppPreferences(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            surfaceStyle = runCatching {
                UiSurfaceStyle.valueOf(prefs[Keys.SURFACE_STYLE] ?: UiSurfaceStyle.CLAY_3D.name)
            }.getOrDefault(UiSurfaceStyle.CLAY_3D),
            autoMinimizeBubble = prefs[Keys.AUTO_MINIMIZE_BUBBLE] ?: true,
            autoplayEnabled = prefs[Keys.AUTOPLAY_ENABLED] ?: true,
            preloadThresholdSec = (prefs[Keys.PRELOAD_THRESHOLD_SEC] ?: 45).coerceIn(40, 60),
            lyricsFontSizeSp = (prefs[Keys.LYRICS_FONT_SIZE_SP] ?: 20f).coerceIn(14f, 32f),
            lyricsOffsetMs = prefs[Keys.LYRICS_OFFSET_MS] ?: 0L,
            historyPaused = prefs[Keys.HISTORY_PAUSED] ?: false,
            reduceMotionOverride = prefs[Keys.REDUCE_MOTION] ?: false,
            guestWarningDismissed = prefs[Keys.GUEST_WARNING_DISMISSED] ?: false
        )
    }

    val accountStateFlow: Flow<AccountState> = context.hyrifyDataStore.data.map { prefs ->
        val token = prefs[Keys.AUTH_TOKEN]
        val userJson = prefs[Keys.AUTH_USER_JSON]
        if (!token.isNullOrBlank() && !userJson.isNullOrBlank()) {
            val user = runCatching { json.decodeFromString<User>(userJson) }.getOrNull()
            if (user != null) {
                AccountState.Authenticated(user = user, token = token)
            } else {
                AccountState.Guest
            }
        } else {
            AccountState.Guest
        }
    }

    val authCredentialsFlow: Flow<Pair<String?, String?>> = context.hyrifyDataStore.data.map { prefs ->
        prefs[Keys.AUTH_TOKEN] to prefs[Keys.AUTH_API_KEY]
    }

    val eqSettingsFlow: Flow<Pair<Boolean, String>> = context.hyrifyDataStore.data.map { prefs ->
        (prefs[Keys.EQ_ENABLED] ?: false) to (prefs[Keys.EQ_PRESET] ?: "Flat")
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.hyrifyDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSurfaceStyle(style: UiSurfaceStyle) {
        context.hyrifyDataStore.edit { it[Keys.SURFACE_STYLE] = style.name }
    }

    suspend fun setAutoMinimizeBubble(enabled: Boolean) {
        context.hyrifyDataStore.edit { it[Keys.AUTO_MINIMIZE_BUBBLE] = enabled }
    }

    suspend fun setAutoplayEnabled(enabled: Boolean) {
        context.hyrifyDataStore.edit { it[Keys.AUTOPLAY_ENABLED] = enabled }
    }

    suspend fun setPreloadThresholdSec(seconds: Int) {
        context.hyrifyDataStore.edit { it[Keys.PRELOAD_THRESHOLD_SEC] = seconds.coerceIn(40, 60) }
    }

    suspend fun setLyricsFontSize(sizeSp: Float) {
        context.hyrifyDataStore.edit { it[Keys.LYRICS_FONT_SIZE_SP] = sizeSp.coerceIn(14f, 32f) }
    }

    suspend fun setLyricsOffsetMs(offsetMs: Long) {
        context.hyrifyDataStore.edit { it[Keys.LYRICS_OFFSET_MS] = offsetMs.coerceIn(-5000L, 5000L) }
    }

    suspend fun setHistoryPaused(paused: Boolean) {
        context.hyrifyDataStore.edit { it[Keys.HISTORY_PAUSED] = paused }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.hyrifyDataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun setGuestWarningDismissed(dismissed: Boolean) {
        context.hyrifyDataStore.edit { it[Keys.GUEST_WARNING_DISMISSED] = dismissed }
    }

    suspend fun saveAuthenticatedUser(user: User, token: String) {
        context.hyrifyDataStore.edit {
            it[Keys.AUTH_TOKEN] = token
            it[Keys.AUTH_USER_JSON] = json.encodeToString(user)
            if (!user.apiKey.isNullOrBlank()) {
                it[Keys.AUTH_API_KEY] = user.apiKey
            } else {
                it.remove(Keys.AUTH_API_KEY)
            }
        }
    }

    suspend fun clearAuth() {
        context.hyrifyDataStore.edit {
            it.remove(Keys.AUTH_TOKEN)
            it.remove(Keys.AUTH_USER_JSON)
            it.remove(Keys.AUTH_API_KEY)
        }
    }

    suspend fun setEqSettings(enabled: Boolean, preset: String) {
        context.hyrifyDataStore.edit {
            it[Keys.EQ_ENABLED] = enabled
            it[Keys.EQ_PRESET] = preset
        }
    }
}
