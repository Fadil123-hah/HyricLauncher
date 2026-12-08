package id.dilzx.cero.core

import android.view.Choreographer
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Pelacak FPS real-time (Choreographer) + Latensi Ping Server Config.
 * Otomatis memberi sinyal jika FPS < 30 agar user bisa beralih cepat ke Mode Neo ringan.
 */
class FpsPingTracker(
    private val onUpdate: (fps: Int, pingMs: Long, lowPerfWarning: Boolean) -> Unit
) {
    private var frameCount = 0
    private var lastSampleNs = 0L
    private var currentFps = 60
    private var currentPingMs = 0L
    private var running = false
    private var pingJob: Job? = null

    private val pingClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (lastSampleNs == 0L) lastSampleNs = frameTimeNanos
            frameCount++
            val elapsedNs = frameTimeNanos - lastSampleNs
            if (elapsedNs >= 1_000_000_000L) {
                currentFps = ((frameCount * 1_000_000_000L) / elapsedNs).toInt().coerceIn(1, 120)
                frameCount = 0
                lastSampleNs = frameTimeNanos
                onUpdate(currentFps, currentPingMs, currentFps < 30 || currentPingMs > 600)
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun start(scope: CoroutineScope) {
        if (running) return
        running = true
        frameCount = 0
        lastSampleNs = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)

        pingJob = scope.launch(Dispatchers.IO) {
            while (isActive && running) {
                val start = System.currentTimeMillis()
                try {
                    val req = Request.Builder().url("${ConfigManager.baseUrl}/ping").get().build()
                    pingClient.newCall(req).execute().use { resp ->
                        currentPingMs = if (resp.isSuccessful) (System.currentTimeMillis() - start) else 999L
                    }
                } catch (_: Exception) {
                    currentPingMs = -1L
                }
                withContext(Dispatchers.Main) {
                    onUpdate(currentFps, currentPingMs, currentFps < 30 || currentPingMs > 600)
                }
                delay(5000)
            }
        }
    }

    fun stop() {
        running = false
        pingJob?.cancel()
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }
}
