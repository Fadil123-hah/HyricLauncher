package id.web.dilzx.am

import android.Manifest
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import id.web.dilzx.am.databinding.ActivityMainBinding
import id.web.dilzx.am.service.BackgroundAudioService
import id.web.dilzx.am.service.MediaControlBus
import id.web.dilzx.am.ui.PermissionSheetDialog

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private var isInitialLoadComplete = false
    private var hasMainFrameError = false
    private var currentDisplayedProgress = 0
    private var progressAnimator: ValueAnimator? = null
    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null
    private var pendingBatteryPromptAfterNotif = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startBackgroundAudioServiceSafely()
        }
        if (pendingBatteryPromptAfterNotif) {
            pendingBatteryPromptAfterNotif = false
            requestBatteryOptimizationExemptionIfNeeded()
        }
    }

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = fileUploadCallback
        fileUploadCallback = null
        if (callback == null) return@registerForActivityResult

        val results = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        callback.onReceiveValue(results)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupSystemBars()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyEdgeInsets()
        setupWebView()
        setupMediaPanelControlListener()
        setupBackNavigation()

        binding.btnRetry.setOnClickListener {
            reloadPageWithOverlay()
        }

        // Start loading the target URL immediately behind the Unity-style real loading overlay
        binding.webView.loadUrl(TARGET_URL)

        // Request background & notification permissions on entry for stable music playback
        binding.root.postDelayed({
            checkAndRequestAudioPermissions()
        }, 350L)
    }

    private fun setupSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.parseColor("#010101")
        window.navigationBarColor = Color.parseColor("#010101")
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }

    private fun applyEdgeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootContainer) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private fun setupMediaPanelControlListener() {
        MediaControlBus.commandListener = { command ->
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                when (command) {
                    MediaControlBus.Command.PLAY -> {
                        binding.webView.evaluateJavascript(JS_PLAY_MEDIA, null)
                    }
                    MediaControlBus.Command.PAUSE,
                    MediaControlBus.Command.STOP -> {
                        binding.webView.evaluateJavascript(JS_PAUSE_MEDIA, null)
                    }
                    MediaControlBus.Command.TOGGLE_PLAY_PAUSE -> {
                        binding.webView.evaluateJavascript(JS_TOGGLE_MEDIA, null)
                    }
                    MediaControlBus.Command.NEXT -> {
                        binding.webView.evaluateJavascript(JS_NEXT_TRACK, null)
                    }
                    MediaControlBus.Command.PREVIOUS -> {
                        binding.webView.evaluateJavascript(JS_PREV_TRACK, null)
                    }
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val webView = binding.webView
        webView.setBackgroundColor(Color.parseColor("#010101"))
        webView.keepAliveInBackground = true

        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = true
            allowContentAccess = true
            loadWithOverviewMode = true
            useWideViewPort = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            javaScriptCanOpenWindowsAutomatically = true
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.addJavascriptInterface(AudioJsBridge(), "DilzxAudio")

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            try {
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    setMimeType(mimeType)
                    val cookies = CookieManager.getInstance().getCookie(url)
                    if (!cookies.isNullOrEmpty()) addRequestHeader("cookie", cookies)
                    addRequestHeader("User-Agent", userAgent)
                    val filename = URLUtil.guessFileName(url, contentDisposition, mimeType)
                    setTitle(filename)
                    setNotificationVisibility(
                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                    )
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
                }
                val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
                Toast.makeText(this, "Mengunduh file...", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                openExternalUri(Uri.parse(url))
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (!isInitialLoadComplete && !hasMainFrameError) {
                    animateProgressTo(newProgress)
                    if (newProgress >= 100) {
                        revealWebViewWhenReady()
                    }
                }
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                fileUploadCallback?.onReceiveValue(null)
                fileUploadCallback = filePathCallback
                return try {
                    val intent = fileChooserParams?.createIntent() ?: return false
                    fileChooserLauncher.launch(intent)
                    true
                } catch (_: ActivityNotFoundException) {
                    fileUploadCallback = null
                    false
                }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                hasMainFrameError = false
                if (!isInitialLoadComplete) {
                    binding.errorOverlay.visibility = View.GONE
                    binding.loadingOverlay.visibility = View.VISIBLE
                }
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false

                if (scheme == "http" || scheme == "https") {
                    val host = uri.host?.lowercase().orEmpty()
                    if (host == TARGET_HOST || host.endsWith(".$TARGET_HOST")) {
                        return false
                    }
                    openExternalUri(uri)
                    return true
                }

                openExternalUri(uri)
                return true
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                // Inject lightweight audio observer so the notification media panel
                // syncs real play/pause state & track title from the web page.
                view?.evaluateJavascript(JS_INSTALL_AUDIO_OBSERVER, null)

                if (!hasMainFrameError && !isInitialLoadComplete) {
                    animateProgressTo(100)
                    revealWebViewWhenReady()
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    hasMainFrameError = true
                    showErrorOverlay()
                }
            }
        }
    }

    private fun animateProgressTo(target: Int) {
        val clamped = target.coerceIn(currentDisplayedProgress, 100)
        if (clamped == currentDisplayedProgress && target < 100) return

        progressAnimator?.cancel()
        progressAnimator = ValueAnimator.ofInt(currentDisplayedProgress, clamped).apply {
            duration = 220L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val value = anim.animatedValue as Int
                currentDisplayedProgress = value
                binding.tvLoadingPercent.text = "$value%"
                val trackParent = binding.viewProgressFill.parent as View
                val targetWidth = (trackParent.width * (value / 100f)).toInt()
                val lp = binding.viewProgressFill.layoutParams
                if (lp.width != targetWidth) {
                    lp.width = targetWidth
                    binding.viewProgressFill.layoutParams = lp
                }
            }
            start()
        }
    }

    private fun revealWebViewWhenReady() {
        if (isInitialLoadComplete || hasMainFrameError) return
        isInitialLoadComplete = true

        binding.loadingOverlay.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            binding.loadingOverlay.animate()
                .alpha(0f)
                .scaleX(1.03f)
                .scaleY(1.03f)
                .setDuration(360L)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction {
                    binding.unityLogoView.stopGleam()
                    binding.loadingOverlay.visibility = View.GONE
                    binding.loadingOverlay.alpha = 1f
                    binding.loadingOverlay.scaleX = 1f
                    binding.loadingOverlay.scaleY = 1f
                }
                .start()
        }, 240L)
    }

    private fun showErrorOverlay() {
        binding.unityLogoView.stopGleam()
        binding.loadingOverlay.visibility = View.GONE
        binding.errorOverlay.visibility = View.VISIBLE
    }

    private fun reloadPageWithOverlay() {
        isInitialLoadComplete = false
        hasMainFrameError = false
        currentDisplayedProgress = 0
        binding.tvLoadingPercent.text = "0%"
        binding.errorOverlay.visibility = View.GONE
        binding.loadingOverlay.alpha = 1f
        binding.loadingOverlay.visibility = View.VISIBLE
        binding.unityLogoView.startGleam()
        binding.webView.loadUrl(TARGET_URL)
    }

    // -------------------------------------------------------------------------
    // Background Audio & Permission Flow
    // -------------------------------------------------------------------------
    private fun checkAndRequestAudioPermissions() {
        val needsNotif = needsNotificationPermission()
        val needsBattery = needsBatteryOptimizationExemption()

        if (!needsNotif) {
            startBackgroundAudioServiceSafely()
        }

        if (!needsNotif && !needsBattery) return

        PermissionSheetDialog.show(
            context = this,
            needsNotification = needsNotif,
            needsBatteryExemption = needsBattery,
            onAllow = {
                if (needsNotif) {
                    pendingBatteryPromptAfterNotif = needsBattery
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else if (needsBattery) {
                    requestBatteryOptimizationExemptionIfNeeded()
                }
            },
            onLater = {
                if (!needsNotif) startBackgroundAudioServiceSafely()
            }
        )
    }

    private fun needsNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED
    }

    private fun needsBatteryOptimizationExemption(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return !pm.isIgnoringBatteryOptimizations(packageName)
    }

    @SuppressLint("BatteryLife")
    private fun requestBatteryOptimizationExemptionIfNeeded() {
        if (!needsBatteryOptimizationExemption()) return
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
                // Device OEM does not expose battery optimization intent
            }
        }
    }

    private fun startBackgroundAudioServiceSafely() {
        if (needsNotificationPermission()) return
        try {
            BackgroundAudioService.start(this)
        } catch (_: Exception) {
            // Foreground service restriction fallback
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.webView.canGoBack()) {
                    binding.webView.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun openExternalUri(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak ada aplikasi untuk membuka tautan ini", Toast.LENGTH_SHORT)
                .show()
        }
    }

    // Intentionally NOT calling webView.onPause() or pauseTimers()
    // so HTML5 music continues uninterrupted in background & lock screen.
    override fun onResume() {
        super.onResume()
        binding.webView.onResume()
        if (!needsNotificationPermission() && !BackgroundAudioService.isRunning) {
            startBackgroundAudioServiceSafely()
        }
    }

    override fun onDestroy() {
        progressAnimator?.cancel()
        MediaControlBus.commandListener = null
        if (isFinishing) {
            BackgroundAudioService.stop(this)
        }
        binding.webView.destroy()
        super.onDestroy()
    }

    inner class AudioJsBridge {
        @JavascriptInterface
        fun ensureBackgroundAudio() {
            runOnUiThread { startBackgroundAudioServiceSafely() }
        }

        @JavascriptInterface
        fun onMediaStateChanged(title: String?, artist: String?, playing: Boolean) {
            runOnUiThread {
                if (!needsNotificationPermission()) {
                    BackgroundAudioService.updateState(
                        this@MainActivity,
                        title,
                        artist,
                        playing
                    )
                }
            }
        }
    }

    companion object {
        private const val TARGET_URL = "https://am.dilzx.web.id"
        private const val TARGET_HOST = "am.dilzx.web.id"

        private val JS_INSTALL_AUDIO_OBSERVER = """
            (function() {
                if (window.__dilzxAudioHooked) return;
                window.__dilzxAudioHooked = true;
                function syncState(playing) {
                    try {
                        var meta = (navigator.mediaSession && navigator.mediaSession.metadata) || null;
                        var title = (meta && meta.title) || document.title || 'Dilzx AM';
                        var artist = (meta && meta.artist) || 'am.dilzx.web.id';
                        if (window.DilzxAudio) {
                            window.DilzxAudio.onMediaStateChanged(title, artist, !!playing);
                        }
                    } catch (e) {}
                }
                document.addEventListener('play', function(e) {
                    if (e.target && (e.target.tagName === 'AUDIO' || e.target.tagName === 'VIDEO')) {
                        syncState(true);
                    }
                }, true);
                document.addEventListener('pause', function(e) {
                    if (e.target && (e.target.tagName === 'AUDIO' || e.target.tagName === 'VIDEO')) {
                        syncState(false);
                    }
                }, true);
            })();
        """.trimIndent()

        private val JS_PLAY_MEDIA = """
            (function() {
                var list = document.querySelectorAll('audio, video');
                for (var i = 0; i < list.length; i++) {
                    if (list[i].paused) { list[i].play().catch(function(){}); return; }
                }
            })();
        """.trimIndent()

        private val JS_PAUSE_MEDIA = """
            (function() {
                var list = document.querySelectorAll('audio, video');
                for (var i = 0; i < list.length; i++) {
                    if (!list[i].paused) { list[i].pause(); }
                }
            })();
        """.trimIndent()

        private val JS_TOGGLE_MEDIA = """
            (function() {
                var list = document.querySelectorAll('audio, video');
                for (var i = 0; i < list.length; i++) {
                    if (list[i].paused) { list[i].play().catch(function(){}); }
                    else { list[i].pause(); }
                    return;
                }
            })();
        """.trimIndent()

        private val JS_NEXT_TRACK = """
            (function() {
                var btn = document.querySelector('[aria-label*="next" i], [title*="next" i], .next, #next, button[data-action="next"]');
                if (btn) { btn.click(); return; }
                var a = document.querySelector('audio, video');
                if (a && isFinite(a.duration)) { a.currentTime = Math.min(a.duration, a.currentTime + 15); }
            })();
        """.trimIndent()

        private val JS_PREV_TRACK = """
            (function() {
                var btn = document.querySelector('[aria-label*="prev" i], [title*="prev" i], .prev, #prev, button[data-action="prev"]');
                if (btn) { btn.click(); return; }
                var a = document.querySelector('audio, video');
                if (a) { a.currentTime = Math.max(0, a.currentTime - 15); }
            })();
        """.trimIndent()
    }
}
