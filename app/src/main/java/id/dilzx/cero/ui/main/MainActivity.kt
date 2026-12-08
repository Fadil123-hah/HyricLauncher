package id.dilzx.cero.ui.main

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import id.dilzx.cero.R
import id.dilzx.cero.core.*
import id.dilzx.cero.data.SocketManager
import id.dilzx.cero.databinding.ActivityMainBinding
import id.dilzx.cero.service.MusicPlaybackService
import id.dilzx.cero.ui.chat.ChatListFragment
import id.dilzx.cero.ui.info.InfoFragment
import id.dilzx.cero.ui.music.MusicFragment
import id.dilzx.cero.ui.profile.ProfileFragment
import id.dilzx.cero.ui.tools.ToolsFragment

class MainActivity : AppCompatActivity() {

    lateinit var binding: ActivityMainBinding
    private var fpsTracker: FpsPingTracker? = null
    private var warnedLowFps = false

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* izin notifikasi Android 13+ diproses */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requestRuntimePermissions()
        applyVisualTheme()

        // Start Music Service & Socket.IO Realtime
        startService(Intent(this, MusicPlaybackService::class.java))
        SocketManager.connect(applicationContext)

        // Setup Bottom Navigation
        binding.bottomNav.setOnItemSelectedListener { item ->
            val frag: Fragment = when (item.itemId) {
                R.id.nav_info -> InfoFragment()
                R.id.nav_chat -> ChatListFragment()
                R.id.nav_music -> MusicFragment()
                R.id.nav_tools -> ToolsFragment()
                R.id.nav_profile -> ProfileFragment()
                else -> InfoFragment()
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, frag)
                .commit()
            true
        }

        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = R.id.nav_info
        }

        setupFpsTracker()
    }

    fun getBlurRoot(): ViewGroup = binding.mainBlurRoot

    fun applyVisualTheme() {
        ThemeManager.applyWallpaper(this, binding.ivAppWallpaper)
        BlurHelper.applySurfaceStyle(this, binding.bottomNavBlur, binding.mainBlurRoot, 20f)
        binding.tvFpsHud.visibility = if (ThemeManager.isFpsHudEnabled(this)) View.VISIBLE else View.GONE
    }

    private fun requestRuntimePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(this)) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun setupFpsTracker() {
        fpsTracker = FpsPingTracker { fps, pingMs, lowPerf ->
            val pingTxt = if (pingMs >= 0) "${pingMs}ms" else "OFF"
            binding.tvFpsHud.text = "$fps FPS • $pingTxt"
            binding.tvFpsHud.setTextColor(
                getColor(if (lowPerf) R.color.cero_warn_amber else R.color.cero_text_secondary)
            )
            if (lowPerf && !warnedLowFps && ThemeManager.isGlassMode(this)) {
                warnedLowFps = true
                NotificationHelper.showSystemNotification(
                    this,
                    "Performa FPS Menurun ($fps FPS)",
                    "Beralih ke Mode Neo (Solid) di menu Profil untuk pengalaman lebih ringan."
                )
            }
        }
        fpsTracker?.start(lifecycleScope)
    }

    override fun onDestroy() {
        fpsTracker?.stop()
        super.onDestroy()
    }
}
