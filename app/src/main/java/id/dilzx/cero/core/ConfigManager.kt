package id.dilzx.cero.core

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Membaca file tunggal `app/src/main/assets/config`
 * Format:
 *   baseurl=https://nama.domain.my.id:7338
 *   amdilzx_baseurl=https://am.dilzx.web.id
 */
object ConfigManager {
    var baseUrl: String = "https://nama.domain.my.id:7338"
        private set

    var amDilzxBaseUrl: String = "https://am.dilzx.web.id"
        private set

    fun init(context: Context) {
        try {
            context.assets.open("config").use { input ->
                BufferedReader(InputStreamReader(input)).forEachLine { rawLine ->
                    val line = rawLine.trim()
                    if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                    val idx = line.indexOf('=')
                    if (idx > 0) {
                        val key = line.substring(0, idx).trim().lowercase()
                        val value = line.substring(idx + 1).trim().trimEnd('/')
                        when (key) {
                            "baseurl" -> if (value.isNotEmpty()) baseUrl = value
                            "amdilzx_baseurl" -> if (value.isNotEmpty()) amDilzxBaseUrl = value
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Gunakan default jika file assets/config belum diedit
        }
    }
}
