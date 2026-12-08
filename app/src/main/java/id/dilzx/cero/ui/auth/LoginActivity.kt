package id.dilzx.cero.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import id.dilzx.cero.core.*
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.databinding.ActivityLoginBinding
import id.dilzx.cero.ui.main.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (SecurityGuard.isEnvironmentTampered(this)) {
            Toast.makeText(this, "Keamanan perangkat tidak valid.", Toast.LENGTH_LONG).show()
            finishAffinity()
            return
        }

        if (SecurityGuard.authToken.isNotBlank()) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ThemeManager.applyWallpaper(this, binding.ivLoginBg)
        BlurHelper.applySurfaceStyle(this, binding.cardLoginBlur, binding.rootBlurContainer, 20f)
        binding.tvServerHint.text = "Server: ${ConfigManager.baseUrl}"

        binding.btnSubmitAuth.setOnClickListener { submitLogin() }
    }

    private fun submitLogin() {
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (username.isEmpty() || password.isEmpty()) {
            showError("Username dan password wajib diisi.")
            return
        }

        binding.btnSubmitAuth.isEnabled = false
        binding.tvAuthError.visibility = View.GONE

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val resp = ApiClient.cero.login(mapOf(
                    "username" to username,
                    "password" to password,
                    "device_id" to SecurityGuard.deviceId
                ))

                withContext(Dispatchers.Main) {
                    binding.btnSubmitAuth.isEnabled = true
                    if (resp.ok && resp.token.isNotBlank() && resp.user != null) {
                        SecurityGuard.authToken = resp.token
                        SecurityGuard.currentUserId = resp.user.id
                        SecurityGuard.currentUsername = resp.user.username
                        SecurityGuard.currentDisplayName = resp.user.displayName
                        SecurityGuard.currentRole = resp.user.role
                        startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                        finish()
                    } else {
                        showError(resp.error ?: "Username atau password salah.")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.btnSubmitAuth.isEnabled = true
                    showError("Gagal terhubung ke server (${ConfigManager.baseUrl}): ${e.message}")
                }
            }
        }
    }

    private fun showError(msg: String) {
        binding.tvAuthError.text = msg
        binding.tvAuthError.visibility = View.VISIBLE
    }
}
