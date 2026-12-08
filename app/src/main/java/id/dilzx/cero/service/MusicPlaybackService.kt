package id.dilzx.cero.service

import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.data.MusicTrack
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class PlayerUiState(
    val currentTrack: MusicTrack? = null,
    val nextPreloadedTitle: String? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val statusText: String = "Siap memutar"
)

/**
 * Service Pemutar Musik Latar Belakang dengan Media3 ExoPlayer + MediaSession:
 * - Notifikasi Media Android real otomatis (Play/Pause/Next/Prev + Artwork di Lockscreen & Statusbar)
 * - 100% sumber audio dari API https://am.dilzx.web.id (/api/play & /api/music/autoplay)
 * - LOGIKA PRELOAD 40–60 DETIK SEBELUM HABIS:
 *   Saat sisa durasi lagu berada di rentang 40–60 detik sebelum habis, engine langsung memuat
 *   URL stream lagu berikutnya ke ExoPlayer queue agar perpindahan lagu nyaris tanpa jeda.
 */
class MusicPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var monitorJob: Job? = null

    private var preloadedForTrackId: String? = null
    private var isPreloadingNext = false

    companion object {
        private val _uiState = MutableStateFlow(PlayerUiState())
        val uiState: StateFlow<PlayerUiState> = _uiState

        private val queue = mutableListOf<MusicTrack>()
        private var currentIndex = -1

        var activeInstance: MusicPlaybackService? = null
            private set

        fun playTrackList(tracks: List<MusicTrack>, startIndex: Int) {
            queue.clear()
            queue.addAll(tracks)
            currentIndex = startIndex.coerceIn(0, (tracks.size - 1).coerceAtLeast(0))
            activeInstance?.startCurrentTrack()
        }

        fun togglePlayPause() {
            activeInstance?.player?.let { p ->
                if (p.isPlaying) p.pause() else p.play()
            }
        }

        fun skipNext() {
            activeInstance?.playNextNow()
        }

        fun skipPrev() {
            activeInstance?.playPrevNow()
        }

        fun seekTo(posMs: Long) {
            activeInstance?.player?.seekTo(posMs)
        }
    }

    override fun onCreate() {
        super.onCreate()
        activeInstance = this

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && currentIndex + 1 < queue.size) {
                    currentIndex++
                    val nowTrack = queue.getOrNull(currentIndex)
                    preloadedForTrackId = null
                    isPreloadingNext = false
                    _uiState.value = _uiState.value.copy(
                        currentTrack = nowTrack,
                        nextPreloadedTitle = null,
                        statusText = "Memutar • Transisi mulus"
                    )
                }
            }
        })

        mediaSession = MediaSession.Builder(this, player).build()
        startPositionAndPreloadMonitor()
    }

    private fun startPositionAndPreloadMonitor() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            while (isActive) {
                if (player.duration > 0L) {
                    val pos = player.currentPosition
                    val dur = player.duration
                    _uiState.value = _uiState.value.copy(positionMs = pos, durationMs = dur)

                    // LOGIKA PRELOAD 40 - 60 DETIK SEBELUM LAGU HABIS
                    val remainingSec = (dur - pos) / 1000L
                    val currentTrack = queue.getOrNull(currentIndex)
                    val trackId = currentTrack?.effectiveId()

                    if (player.isPlaying && trackId != null && remainingSec in 40L..60L && preloadedForTrackId != trackId && !isPreloadingNext) {
                        isPreloadingNext = true
                        preloadedForTrackId = trackId
                        preloadNextTrackAhead(currentTrack)
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun preloadNextTrackAhead(currentTrack: MusicTrack) {
        serviceScope.launch(Dispatchers.IO) {
            try {
                // Jika belum ada lagu berikutnya di antrean, ambil dari /api/music/autoplay am.dilzx.web.id
                if (currentIndex + 1 >= queue.size) {
                    val autoResp = ApiClient.amDilzx.getMusicAutoplay(
                        videoId = currentTrack.effectiveId(),
                        title = currentTrack.title,
                        artist = currentTrack.artist
                    )
                    if (autoResp.success && autoResp.data.isNotEmpty()) {
                        queue.addAll(autoResp.data)
                    }
                }

                val nextTrack = queue.getOrNull(currentIndex + 1) ?: return@launch
                val playResp = ApiClient.amDilzx.resolvePlayStream(
                    videoId = nextTrack.effectiveId(),
                    title = nextTrack.title,
                    artist = nextTrack.artist
                )
                val streamUrl = playResp.resolveAudioUrl() ?: return@launch
                val mediaItem = buildMediaItem(nextTrack, streamUrl)

                withContext(Dispatchers.Main) {
                    // Hapus sisa item setelah current lalu tambahkan item berikutnya agar langsung di-buffer ExoPlayer
                    val nextIdx = player.currentMediaItemIndex + 1
                    if (player.mediaItemCount > nextIdx) {
                        player.removeMediaItems(nextIdx, player.mediaItemCount)
                    }
                    player.addMediaItem(mediaItem)
                    _uiState.value = _uiState.value.copy(
                        nextPreloadedTitle = nextTrack.title,
                        statusText = "Preload siap: ${nextTrack.title}"
                    )
                }
            } catch (_: Exception) {
                isPreloadingNext = false
            }
        }
    }

    fun startCurrentTrack() {
        val track = queue.getOrNull(currentIndex) ?: return
        preloadedForTrackId = null
        isPreloadingNext = false

        _uiState.value = _uiState.value.copy(
            currentTrack = track,
            nextPreloadedTitle = null,
            isLoading = true,
            statusText = "Memuat audio dari am.dilzx.web.id..."
        )

        serviceScope.launch(Dispatchers.IO) {
            try {
                val resp = ApiClient.amDilzx.resolvePlayStream(
                    videoId = track.effectiveId(),
                    title = track.title,
                    artist = track.artist
                )
                val audioUrl = resp.resolveAudioUrl()
                if (audioUrl.isNullOrBlank()) {
                    withContext(Dispatchers.Main) {
                        _uiState.value = _uiState.value.copy(isLoading = false, statusText = "Audio tidak tersedia, coba lagu lain")
                    }
                    return@launch
                }

                val mediaItem = buildMediaItem(track, audioUrl)
                withContext(Dispatchers.Main) {
                    player.setMediaItem(mediaItem)
                    player.prepare()
                    player.play()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isPlaying = true,
                        statusText = "Memutar • am.dilzx.web.id"
                    )
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(isLoading = false, statusText = "Gagal memuat: ${e.message}")
                }
            }
        }
    }

    private fun playNextNow() {
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
            if (currentIndex + 1 < queue.size) currentIndex++
            _uiState.value = _uiState.value.copy(
                currentTrack = queue.getOrNull(currentIndex),
                nextPreloadedTitle = null
            )
            return
        }
        if (currentIndex + 1 < queue.size) {
            currentIndex++
            startCurrentTrack()
        }
    }

    private fun playPrevNow() {
        if (currentIndex > 0) {
            currentIndex--
            startCurrentTrack()
        } else {
            player.seekTo(0)
        }
    }

    private fun buildMediaItem(track: MusicTrack, url: String): MediaItem {
        val meta = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setArtworkUri(if (track.thumbnail.isNotBlank()) Uri.parse(track.thumbnail) else null)
            .build()
        return MediaItem.Builder()
            .setUri(url)
            .setMediaId(track.effectiveId())
            .setMediaMetadata(meta)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        activeInstance = null
        super.onDestroy()
    }
}
