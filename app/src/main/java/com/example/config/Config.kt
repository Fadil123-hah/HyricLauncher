package com.example.config

import android.os.Build

enum class AppEnvironment(val label: String, val defaultUrl: String) {
    DEV("Development", "http://ragnamok.duckdns.top:2100/"),
    STAGING("Staging", "http://ragnamok.duckdns.top:2100/"),
    PROD("Production", "http://ragnamok.duckdns.top:2100/")
}

object Config {
    val ENVIRONMENT: AppEnvironment = AppEnvironment.PROD
    const val API_VERSION = "v1"
    val DEFAULT_BASE_URL: String = ENVIRONMENT.defaultUrl

    // Public metadata providers
    const val ITUNES_BASE_URL = "https://itunes.apple.com/"
    const val MUSICBRAINZ_BASE_URL = "https://musicbrainz.org/ws/2/"
    const val COVER_ART_ARCHIVE_BASE_URL = "https://coverartarchive.org/"
    const val LRCLIB_BASE_URL = "https://lrclib.net/api/"

    const val USER_AGENT = "HyrifyAndroid/1.0 (contact@hyrify.app)"
    const val BACKEND_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    const val CONNECT_TIMEOUT_SEC = 15L
    const val READ_TIMEOUT_SEC = 35L
    const val WRITE_TIMEOUT_SEC = 35L

    // Preload threshold: 40-60 seconds remaining on active track
    const val DEFAULT_PRELOAD_THRESHOLD_SEC = 45
    const val AUTO_MINIMIZE_DELAY_MS = 5000L

    // Google Sign-In Web Client ID placeholder (configured in OAuth console / Secrets if needed)
    const val GOOGLE_WEB_CLIENT_ID = ""

    fun deviceSummary(): String {
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN } ?: Build.HARDWARE
        } else {
            Build.HARDWARE
        }
        return "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • $soc"
    }
}
