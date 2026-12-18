package com.dilzx.hyrify.media

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.dilzx.hyrify.Config
import com.dilzx.hyrify.data.model.Track
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class RepeatMode { OFF, ALL, ONE }

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val sleepTimerRemainingSec: Int = 0,
    val error: String? = null
)

class PlayerController(
    context: Context,
    private val scope: CoroutineScope,
    private val onRequestTrackPlay: (Track) -> Unit = {},
    private val onPreloadNext: (Track) -> Unit = {}
) {
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    val equalizer = HyrifyEqualizer()
    private val _eqState = MutableStateFlow(EqualizerState())
    val eqState: StateFlow<EqualizerState> = _eqState.asStateFlow()

    private var controller: MediaController? = null
    private var tickerJob: Job? = null
    private var sleepJob: Job? = null
    private var preloadedTrackId: String? = null

    init {
        val token = SessionToken(context, ComponentName(context, HyrifyPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            val mc = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = mc
            mc.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _state.value = _state.value.copy(isPlaying = isPlaying)
                    if (isPlaying) startTicker() else tickerJob?.cancel()
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    val cur = _state.value
                    _state.value = cur.copy(
                        isBuffering = playbackState == Player.STATE_BUFFERING,
                        durationMs = mc.duration.coerceAtLeast(0L)
                    )
                    if (playbackState == Player.STATE_ENDED) {
                        handleTrackEnded()
                    }
                }
            })
        }, MoreExecutors.directExecutor())
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (true) {
                val mc = controller ?: break
                val pos = mc.currentPosition.coerceAtLeast(0L)
                val dur = mc.duration.coerceAtLeast(0L)
                _state.value = _state.value.copy(positionMs = pos, durationMs = dur)

                // Preload lagu berikutnya saat sisa durasi 40–60 detik (PRD §8.5)
                if (dur > Config.PRELOAD_THRESHOLD_MAX_MS) {
                    val remaining = dur - pos
                    if (remaining in Config.PRELOAD_THRESHOLD_MIN_MS..Config.PRELOAD_THRESHOLD_MAX_MS) {
                        val next = peekNextTrack()
                        val key = next?.id?.ifBlank { next.title }
                        if (next != null && key != null && key != preloadedTrackId && next.source != "local") {
                            preloadedTrackId = key
                            onPreloadNext(next)
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun handleTrackEnded() {
        val s = _state.value
        when (s.repeatMode) {
            RepeatMode.ONE -> {
                controller?.seekTo(0L)
                controller?.play()
            }
            RepeatMode.ALL, RepeatMode.OFF -> {
                val next = peekNextTrack()
                if (next != null) skipToNext()
            }
        }
    }

    fun setQueueAndSelect(tracks: List<Track>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        preloadedTrackId = null
        _state.value = _state.value.copy(
            queue = tracks,
            currentIndex = safeIdx,
            currentTrack = tracks[safeIdx]
        )
    }

    fun addToQueue(track: Track) {
        val s = _state.value
        if (s.queue.none { it.title == track.title && it.artist == track.artist }) {
            _state.value = s.copy(queue = s.queue + track)
        }
    }

    fun removeFromQueue(index: Int) {
        val s = _state.value
        if (index !in s.queue.indices) return
        val nextQueue = s.queue.toMutableList().apply { removeAt(index) }
        val nextIdx = when {
            nextQueue.isEmpty() -> -1
            index < s.currentIndex -> s.currentIndex - 1
            index == s.currentIndex -> s.currentIndex.coerceAtMost(nextQueue.lastIndex)
            else -> s.currentIndex
        }
        _state.value = s.copy(queue = nextQueue, currentIndex = nextIdx)
    }

    private fun peekNextTrack(): Track? {
        val s = _state.value
        if (s.queue.isEmpty()) return null
        if (s.isShuffle && s.queue.size > 1) {
            val candidates = s.queue.filterIndexed { i, _ -> i != s.currentIndex }
            return candidates.firstOrNull()
        }
        val nextIdx = s.currentIndex + 1
        return when {
            nextIdx in s.queue.indices -> s.queue[nextIdx]
            s.repeatMode == RepeatMode.ALL -> s.queue.firstOrNull()
            else -> null
        }
    }

    fun skipToNext() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val nextIdx = when {
            s.isShuffle && s.queue.size > 1 -> s.queue.indices.filter { it != s.currentIndex }.random()
            s.currentIndex + 1 in s.queue.indices -> s.currentIndex + 1
            s.repeatMode == RepeatMode.ALL -> 0
            else -> return
        }
        val next = s.queue[nextIdx]
        preloadedTrackId = null
        _state.value = s.copy(currentIndex = nextIdx, currentTrack = next)
        onRequestTrackPlay(next)
    }

    fun skipToPrevious() {
        val s = _state.value
        if (s.positionMs > 4000L) {
            seekTo(0L)
            return
        }
        if (s.queue.isEmpty()) return
        val prevIdx = when {
            s.currentIndex - 1 in s.queue.indices -> s.currentIndex - 1
            s.repeatMode == RepeatMode.ALL -> s.queue.lastIndex
            else -> 0
        }
        val prev = s.queue[prevIdx]
        preloadedTrackId = null
        _state.value = s.copy(currentIndex = prevIdx, currentTrack = prev)
        onRequestTrackPlay(prev)
    }

    fun toggleShuffle() {
        _state.value = _state.value.copy(isShuffle = !_state.value.isShuffle)
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.value = _state.value.copy(repeatMode = next)
    }

    fun playUrl(track: Track, audioUrl: String) {
        _state.value = _state.value.copy(currentTrack = track, isBuffering = true, error = null)
        val mc = controller ?: run {
            _state.value = _state.value.copy(isBuffering = false, error = "Layanan pemutar belum siap.")
            return
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setArtworkUri(track.thumbnail.takeIf { it.isNotBlank() }?.let(Uri::parse))
            .build()
        val item = MediaItem.Builder()
            .setUri(audioUrl)
            .setMediaMetadata(metadata)
            .build()
        mc.volume = 1f
        mc.setMediaItem(item)
        mc.prepare()
        mc.play()
        // Update equalizer state honestly (audioSessionId from MediaSession isn't exposed directly via MediaController)
        _eqState.value = equalizer.attachToSession(0)
    }

    fun setBuffering(track: Track) {
        _state.value = _state.value.copy(currentTrack = track, isBuffering = true, error = null)
    }

    fun setError(message: String) {
        _state.value = _state.value.copy(isBuffering = false, isPlaying = false, error = message)
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) mc.pause() else mc.play()
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms.coerceAtLeast(0L))
        _state.value = _state.value.copy(positionMs = ms.coerceAtLeast(0L))
    }

    fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.value = _state.value.copy(sleepTimerRemainingSec = 0)
            return
        }
        sleepJob = scope.launch(Dispatchers.Main) {
            var remaining = minutes * 60
            while (remaining > 0) {
                _state.value = _state.value.copy(sleepTimerRemainingSec = remaining)
                // Smooth fade-out 3 detik terakhir
                if (remaining <= 3) {
                    controller?.volume = (remaining / 3f).coerceIn(0f, 1f)
                }
                delay(1000L)
                remaining--
            }
            controller?.pause()
            controller?.volume = 1f
            _state.value = _state.value.copy(sleepTimerRemainingSec = 0)
        }
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        controller?.volume = 1f
        _state.value = _state.value.copy(sleepTimerRemainingSec = 0)
    }

    fun toggleEqEnabled(enabled: Boolean) {
        equalizer.setEnabled(enabled)
        _eqState.value = _eqState.value.copy(enabled = enabled)
    }

    fun applyEqPreset(preset: String) {
        _eqState.value = equalizer.applyPreset(preset, _eqState.value)
    }

    fun setEqBand(index: Short, levelMb: Short) {
        equalizer.setBandLevel(index, levelMb)
        _eqState.value = _eqState.value.copy(
            bands = _eqState.value.bands.map { if (it.index == index) it.copy(levelMb = levelMb) else it },
            activePreset = "Custom"
        )
    }

    fun release() {
        tickerJob?.cancel()
        sleepJob?.cancel()
        equalizer.release()
        controller?.release()
        controller = null
    }
}
