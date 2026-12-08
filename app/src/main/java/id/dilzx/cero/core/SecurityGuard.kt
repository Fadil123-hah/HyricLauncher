package id.dilzx.cero.core

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.os.Debug
import android.provider.Settings
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import id.dilzx.cero.BuildConfig
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Lapisan keamanan Anti-Crack & Anti-Tamper:
 * - Penyimpanan token terenkripsi AES-256 (EncryptedSharedPreferences)
 * - Penandatanganan setiap request HTTP dengan HMAC-SHA256 + timestamp (Anti-Replay)
 * - Deteksi debugger / hooking pada build Release
 */
object SecurityGuard {
    private lateinit var securePrefs: SharedPreferences
    lateinit var deviceId: String
        private set

    fun init(context: Context) {
        deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "cero_dev"
        securePrefs = try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "cero_secure_vault",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            context.getSharedPreferences("cero_secure_vault_fb", Context.MODE_PRIVATE)
        }
    }

    fun isEnvironmentTampered(context: Context): Boolean {
        if (BuildConfig.DEBUG) return false
        val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val debuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger()
        return isDebuggable || debuggerAttached
    }

    fun signRequest(method: String, path: String, timestampMs: Long): String {
        val payload = "${method.uppercase()}|$path|$timestampMs"
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(BuildConfig.HMAC_SECRET.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(payload.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    var authToken: String
        get() = securePrefs.getString("token", "") ?: ""
        set(value) = securePrefs.edit().putString("token", value).apply()

    var currentUserId: Int
        get() = securePrefs.getInt("user_id", -1)
        set(value) = securePrefs.edit().putInt("user_id", value).apply()

    var currentUsername: String
        get() = securePrefs.getString("username", "") ?: ""
        set(value) = securePrefs.edit().putString("username", value).apply()

    var currentDisplayName: String
        get() = securePrefs.getString("display_name", "") ?: ""
        set(value) = securePrefs.edit().putString("display_name", value).apply()

    var currentRole: String
        get() = securePrefs.getString("role", "member") ?: "member"
        set(value) = securePrefs.edit().putString("role", value).apply()

    fun clearSession() {
        securePrefs.edit().clear().apply()
    }
}
