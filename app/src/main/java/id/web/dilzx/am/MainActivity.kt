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
                    is MediaControlBus.Command.Play -> {
                        binding.webView.evaluateJavascript("window.__dilzxCtrl && window.__dilzxCtrl.play();", null)
                    }
                    is MediaControlBus.Command.Pause,
                    is MediaControlBus.Command.Stop -> {
                        binding.webView.evaluateJavascript("window.__dilzxCtrl && window.__dilzxCtrl.pause();", null)
                    }
                    is MediaControlBus.Command.TogglePlayPause -> {
                        binding.webView.evaluateJavascript("window.__dilzxCtrl && window.__dilzxCtrl.toggle();", null)
                    }
                    is MediaControlBus.Command.Next -> {
                        binding.webView.evaluateJavascript("window.__dilzxCtrl && window.__dilzxCtrl.next();", null)
                    }
                    is MediaControlBus.Command.Previous -> {
                        binding.webView.evaluateJavascript("window.__dilzxCtrl && window.__dilzxCtrl.prev();", null)
                    }
                    is MediaControlBus.Command.SeekTo -> {
                        binding.webView.evaluateJavascript(
                            "window.__dilzxCtrl && window.__dilzxCtrl.seekTo(${command.positionMs});",
                            null
                        )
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
                // Inject early so HTMLMediaElement.prototype.play & navigator.mediaSession are hooked before app scripts run
                view?.evaluateJavascript(JS_INSTALL_AUDIO_ENGINE, null)
                if (!isInitialLoadComplete) {
                    binding.errorOverlay.visibility = View.GONE
                    binding.loadingOverlay.visibility = View.VISIBLE
                }
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                view?.evaluateJavascript(JS_INSTALL_AUDIO_ENGINE, null)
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
                view?.evaluateJavascript(JS_INSTALL_AUDIO_ENGINE, null)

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
        fun onMediaStateChanged(
            title: String?,
            artist: String?,
            artworkUrl: String?,
            playing: Boolean,
            positionMs: Double,
            durationMs: Double
        ) {
            runOnUiThread {
                if (!needsNotificationPermission()) {
                    val safePos = if (positionMs.isFinite() && positionMs >= 0) positionMs.toLong() else 0L
                    val safeDur = if (durationMs.isFinite() && durationMs > 0) durationMs.toLong() else 0L
                    BackgroundAudioService.updateState(
                        context = this@MainActivity,
                        title = title,
                        artist = artist,
                        artworkUrl = artworkUrl,
                        isPlaying = playing,
                        positionMs = safePos,
                        durationMs = safeDur
                    )
                }
            }
        }
    }

    companion object {
        private const val TARGET_URL = "https://am.dilzx.web.id"
        private const val TARGET_HOST = "am.dilzx.web.id"

        /**
         * Hooks BOTH detached `new Audio()` instances (via HTMLMediaElement.prototype.play)
         * AND DOM <audio>/<video> elements, plus navigator.mediaSession metadata & handlers,
         * so Play/Pause/Prev/Next/SeekTo, real duration/timeline, and real song cover art
         * sync 100% accurately with the Android Media Control Panel.
         */
        private val JS_INSTALL_AUDIO_ENGINE = """
            (function() {
                if (window.__dilzxEngineInstalled) return;
                window.__dilzxEngineInstalled = true;

                var trackedSet = new Set();
                var activeMedia = null;
                var mediaHandlers = {};
                var lastSyncTime = 0;

                function resolveUrl(u) {
                    if (!u) return '';
                    try { return new URL(u, window.location.href).href; } catch (e) { return u; }
                }

                function pickLargestArtwork(artworkList) {
                    if (!artworkList || !artworkList.length) return '';
                    var best = artworkList[0].src || '';
                    var bestSize = 0;
                    for (var i = 0; i < artworkList.length; i++) {
                        var item = artworkList[i];
                        if (!item || !item.src) continue;
                        var sz = 0;
                        if (item.sizes) {
                            var m = String(item.sizes).match(/(\d+)/);
                            if (m) sz = parseInt(m[1], 10) || 0;
                        }
                        if (sz >= bestSize) {
                            bestSize = sz;
                            best = item.src;
                        }
                    }
                    return resolveUrl(best);
                }

                function findCoverFromDom() {
                    var selectors = [
                        '[class*="player" i] img[src]',
                        '[id*="player" i] img[src]',
                        'img[class*="cover" i][src]',
                        'img[class*="art" i][src]',
                        'img[class*="thumb" i][src]',
                        'img[id*="cover" i][src]',
                        'img[id*="art" i][src]',
                        'img[id*="thumb" i][src]',
                        '[class*="cover" i] img[src]',
                        '[class*="music" i] img[src]',
                        '[class*="track" i] img[src]',
                        '[class*="song" i] img[src]'
                    ];
                    for (var s = 0; s < selectors.length; s++) {
                        var imgs = document.querySelectorAll(selectors[s]);
                        for (var i = 0; i < imgs.length; i++) {
                            var img = imgs[i];
                            if (!img.src || img.src.indexOf('data:image/svg') === 0) continue;
                            var rect = img.getBoundingClientRect();
                            if (rect.width >= 32 && rect.height >= 32) {
                                return resolveUrl(img.currentSrc || img.src);
                            }
                        }
                    }
                    // Also check background-image on cover/art containers
                    var bgEls = document.querySelectorAll('[class*="cover" i], [class*="art" i], [id*="cover" i]');
                    for (var j = 0; j < bgEls.length; j++) {
                        var bg = window.getComputedStyle(bgEls[j]).backgroundImage;
                        if (bg && bg.indexOf('url(') === 0) {
                            var cleaned = bg.slice(4, -1).replace(/^["']|["']$/g, '');
                            if (cleaned && cleaned.indexOf('data:image/svg') !== 0) {
                                return resolveUrl(cleaned);
                            }
                        }
                    }
                    return '';
                }

                function findTextFromDom(selectors) {
                    for (var s = 0; s < selectors.length; s++) {
                        var el = document.querySelector(selectors[s]);
                        if (el) {
                            var txt = (el.textContent || '').trim();
                            if (txt && txt.length <= 120) return txt;
                        }
                    }
                    return '';
                }

                function getActiveMedia() {
                    if (activeMedia) return activeMedia;
                    var domList = document.querySelectorAll('audio, video');
                    for (var i = 0; i < domList.length; i++) {
                        attachMedia(domList[i]);
                        if (!domList[i].paused) return domList[i];
                    }
                    if (domList.length > 0) return domList[0];
                    var iter = trackedSet.values().next();
                    return iter.done ? null : iter.value;
                }

                function pushSync(force) {
                    var now = Date.now();
                    if (!force && (now - lastSyncTime) < 900) return;
                    lastSyncTime = now;

                    try {
                        var m = getActiveMedia();
                        var playing = m ? (!m.paused && !m.ended) : false;
                        var posMs = (m && isFinite(m.currentTime)) ? (m.currentTime * 1000) : 0;
                        var durMs = (m && isFinite(m.duration) && m.duration > 0) ? (m.duration * 1000) : 0;

                        var meta = (navigator.mediaSession && navigator.mediaSession.metadata) || null;
                        var title = (meta && meta.title) || findTextFromDom([
                            '[class*="player" i] [class*="title" i]',
                            '[id*="player" i] [class*="title" i]',
                            '[class*="song-title" i]',
                            '[class*="track-title" i]',
                            '[id*="title" i]'
                        ]) || document.title || 'Dilzx AM';

                        var artist = (meta && meta.artist) || findTextFromDom([
                            '[class*="player" i] [class*="artist" i]',
                            '[id*="player" i] [class*="artist" i]',
                            '[class*="song-artist" i]',
                            '[class*="track-artist" i]',
                            '[id*="artist" i]'
                        ]) || 'am.dilzx.web.id';

                        var artwork = (meta && meta.artwork && meta.artwork.length)
                            ? pickLargestArtwork(meta.artwork)
                            : findCoverFromDom();

                        if (window.DilzxAudio && window.DilzxAudio.onMediaStateChanged) {
                            window.DilzxAudio.onMediaStateChanged(title, artist, artwork, playing, posMs, durMs);
                        }
                    } catch (e) {}
                }

                function attachMedia(el) {
                    if (!el || trackedSet.has(el)) return;
                    trackedSet.add(el);
                    el.addEventListener('play', function() { activeMedia = el; pushSync(true); });
                    el.addEventListener('playing', function() { activeMedia = el; pushSync(true); });
                    el.addEventListener('pause', function() { activeMedia = el; pushSync(true); });
                    el.addEventListener('ended', function() { pushSync(true); });
                    el.addEventListener('loadedmetadata', function() { activeMedia = el; pushSync(true); });
                    el.addEventListener('durationchange', function() { activeMedia = el; pushSync(true); });
                    el.addEventListener('seeked', function() { pushSync(true); });
                    el.addEventListener('timeupdate', function() {
                        if (el === activeMedia || !activeMedia) {
                            activeMedia = el;
                            pushSync(false);
                        }
                    });
                }

                // 1. Hook HTMLMediaElement.prototype.play() so detached `new Audio()` is ALWAYS captured
                var origPlay = HTMLMediaElement.prototype.play;
                HTMLMediaElement.prototype.play = function() {
                    activeMedia = this;
                    attachMedia(this);
                    var res = origPlay.apply(this, arguments);
                    setTimeout(function() { pushSync(true); }, 120);
                    return res;
                };

                // 2. Hook navigator.mediaSession.setActionHandler & metadata updates
                if (navigator.mediaSession) {
                    try {
                        var origSetHandler = navigator.mediaSession.setActionHandler.bind(navigator.mediaSession);
                        navigator.mediaSession.setActionHandler = function(action, handler) {
                            mediaHandlers[action] = handler;
                            return origSetHandler(action, handler);
                        };
                    } catch (e) {}
                }

                // 3. Attach any existing DOM media elements
                var existing = document.querySelectorAll('audio, video');
                for (var i = 0; i < existing.length; i++) attachMedia(existing[i]);

                // 4. Click helper for Next / Prev buttons if site doesn't register MediaSession handlers
                function clickMatchingButton(keywords) {
                    var candidates = document.querySelectorAll('button, [role="button"], a');
                    for (var i = 0; i < candidates.length; i++) {
                        var el = candidates[i];
                        var hay = (
                            (el.getAttribute('aria-label') || '') + ' ' +
                            (el.getAttribute('title') || '') + ' ' +
                            (el.id || '') + ' ' +
                            (typeof el.className === 'string' ? el.className : '') + ' ' +
                            (el.getAttribute('data-action') || '')
                        ).toLowerCase();
                        for (var k = 0; k < keywords.length; k++) {
                            if (hay.indexOf(keywords[k]) !== -1) {
                                el.click();
                                return true;
                            }
                        }
                    }
                    return false;
                }

                // 5. Public control interface called by MainActivity from the Android Media Panel
                window.__dilzxCtrl = {
                    play: function() {
                        if (typeof mediaHandlers['play'] === 'function') {
                            try { mediaHandlers['play'](); setTimeout(function(){ pushSync(true); }, 150); return; } catch (e) {}
                        }
                        var m = getActiveMedia();
                        if (m) {
                            m.play().catch(function(){});
                            setTimeout(function(){ pushSync(true); }, 150);
                        } else {
                            clickMatchingButton(['play']);
                        }
                    },
                    pause: function() {
                        if (typeof mediaHandlers['pause'] === 'function') {
                            try { mediaHandlers['pause'](); setTimeout(function(){ pushSync(true); }, 150); return; } catch (e) {}
                        }
                        var pausedAny = false;
                        trackedSet.forEach(function(m) {
                            if (!m.paused) { m.pause(); pausedAny = true; }
                        });
                        var domList = document.querySelectorAll('audio, video');
                        for (var i = 0; i < domList.length; i++) {
                            if (!domList[i].paused) { domList[i].pause(); pausedAny = true; }
                        }
                        if (!pausedAny) clickMatchingButton(['pause']);
                        setTimeout(function(){ pushSync(true); }, 150);
                    },
                    toggle: function() {
                        var m = getActiveMedia();
                        if (m && !m.paused) this.pause(); else this.play();
                    },
                    next: function() {
                        if (typeof mediaHandlers['nexttrack'] === 'function') {
                            try { mediaHandlers['nexttrack'](); setTimeout(function(){ pushSync(true); }, 250); return; } catch (e) {}
                        }
                        if (!clickMatchingButton(['next', 'forward', 'skip-next', 'skip_next'])) {
                            var m = getActiveMedia();
                            if (m && isFinite(m.duration)) {
                                m.currentTime = Math.min(m.duration, m.currentTime + 15);
                            }
                        }
                        setTimeout(function(){ pushSync(true); }, 250);
                    },
                    prev: function() {
                        if (typeof mediaHandlers['previoustrack'] === 'function') {
                            try { mediaHandlers['previoustrack'](); setTimeout(function(){ pushSync(true); }, 250); return; } catch (e) {}
                        }
                        if (!clickMatchingButton(['prev', 'previous', 'backward', 'skip-prev', 'skip_prev'])) {
                            var m = getActiveMedia();
                            if (m) {
                                m.currentTime = Math.max(0, m.currentTime - 15);
                            }
                        }
                        setTimeout(function(){ pushSync(true); }, 250);
                    },
                    seekTo: function(posMs) {
                        var sec = Math.max(0, (Number(posMs) || 0) / 1000);
                        if (typeof mediaHandlers['seekto'] === 'function') {
                            try { mediaHandlers['seekto']({ seekTime: sec }); setTimeout(function(){ pushSync(true); }, 120); return; } catch (e) {}
                        }
                        var m = getActiveMedia();
                        if (m && isFinite(m.duration) && m.duration > 0) {
                            m.currentTime = Math.min(m.duration, sec);
                            setTimeout(function(){ pushSync(true); }, 120);
                        }
                    }
                };
            })();
        """.trimIndent()
    }
}
