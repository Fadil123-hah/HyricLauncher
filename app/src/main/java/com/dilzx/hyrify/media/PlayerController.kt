package com.dilzx.hyrify.media

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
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

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val error: String? = null
)

class PlayerController(context: Context, private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var tickerJob: Job? = null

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
                    _state.value = _state.value.copy(
                        isBuffering = playbackState == Player.STATE_BUFFERING,
                        durationMs = mc.duration.coerceAtLeast(0L)
                    )
                }
            })
        }, MoreExecutors.directExecutor())
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (true) {
                val mc = controller ?: break
                _state.value = _state.value.copy(
                    positionMs = mc.currentPosition.coerceAtLeast(0L),
                    durationMs = mc.duration.coerceAtLeast(0L)
                )
                delay(250L)
            }
        }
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
        mc.setMediaItem(item)
        mc.prepare()
        mc.play()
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

    fun release() {
        tickerJob?.cancel()
        controller?.release()
        controller = null
    }
}
