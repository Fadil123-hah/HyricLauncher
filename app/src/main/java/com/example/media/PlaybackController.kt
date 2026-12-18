package com.example.media

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.repository.HyrifyRepository
import com.example.domain.model.ApiResult
import com.example.domain.model.AudioEffectsState
import com.example.domain.model.AudioStylePreset
import com.example.domain.model.EqualizerBandState
import com.example.domain.model.PlaybackQueue
import com.example.domain.model.PlaybackState
import com.example.domain.model.PlayerStatus
import com.example.domain.model.RepeatMode
import com.example.domain.model.SleepTimerState
import com.example.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Request
import com.example.data.network.NetworkModule
import java.util.UUID

class PlaybackController(
    private val context: Context,
    private val repository: HyrifyRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaController: MediaController? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var presetReverb: PresetReverb? = null
    private var resolveJob: Job? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _queue = MutableStateFlow(PlaybackQueue())
    val queue: StateFlow<PlaybackQueue> = _queue.asStateFlow()

    private val _audioEffects = MutableStateFlow(detectDeviceCapabilities())
    val audioEffects: StateFlow<AudioEffectsState> = _audioEffects.asStateFlow()

    private val _sleepTimer = MutableStateFlow(SleepTimerState())
    val sleepTimer: StateFlow<SleepTimerState> = _sleepTimer.asStateFlow()

    private var positionTickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var preloadTriggeredTrackId: String? = null
    private var currentTrackStartRecordedMs: Long = 0L
    private var accumulatedPlayMs: Long = 0L
    private var lastTickWallMs: Long = 0L
    private var receiverRegistered = false

    private val sessionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val sessionId = intent?.getIntExtra(HyrifyPlaybackService.EXTRA_AUDIO_SESSION_ID, 0) ?: 0
            if (sessionId > 0) {
                attachEqualizer(sessionId)
            }
        }
    }

    init {
        registerSessionReceiver()
    }

    fun ensureConnected() {
        if (mediaController != null) return
        connectController()
    }

    private fun registerSessionReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter(HyrifyPlaybackService.ACTION_AUDIO_SESSION_ID)
        ContextCompat.registerReceiver(
            context,
            sessionReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
    }

    private fun connectController() {
        runCatching {
            val token = SessionToken(context, ComponentName(context, HyrifyPlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            future.addListener(
                {
                    runCatching {
                        val controller = future.get()
                        mediaController = controller
                        controller.addListener(playerListener)
                        syncRepeatShuffleToController()
                    }
                },
                ContextCompat.getMainExecutor(context)
            )
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            val controller = mediaController ?: return
            val status = when (state) {
                Player.STATE_IDLE -> if (_playbackState.value.errorMessage != null) PlayerStatus.ERROR else PlayerStatus.IDLE
                Player.STATE_BUFFERING -> PlayerStatus.BUFFERING
                Player.STATE_READY -> if (controller.isPlaying) PlayerStatus.PLAYING else PlayerStatus.PAUSED
                Player.STATE_ENDED -> {
                    onTrackCompleted()
                    PlayerStatus.PAUSED
                }
                else -> PlayerStatus.IDLE
            }
            _playbackState.update {
                it.copy(
                    status = status,
                    isPlaying = controller.isPlaying,
                    durationMs = controller.duration.coerceAtLeast(it.currentTrack?.durationMs ?: 0L),
                    positionMs = controller.currentPosition.coerceAtLeast(0L)
                )
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val controller = mediaController ?: return
            if (isPlaying) {
                lastTickWallMs = System.currentTimeMillis()
                startPositionTicker()
            } else {
                stopPositionTicker()
            }
            _playbackState.update {
                it.copy(
                    isPlaying = isPlaying,
                    status = when {
                        isPlaying -> PlayerStatus.PLAYING
                        controller.playbackState == Player.STATE_BUFFERING -> PlayerStatus.BUFFERING
                        it.currentTrack != null -> PlayerStatus.PAUSED
                        else -> PlayerStatus.IDLE
                    }
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val controller = mediaController ?: return
            val idx = controller.currentMediaItemIndex
            val items = _queue.value.items
            if (idx in items.indices) {
                flushListeningProgress(completed = false)
                val newTrack = items[idx]
                _queue.update { it.copy(currentIndex = idx) }
                _playbackState.update {
                    it.copy(
                        currentTrack = newTrack,
                        positionMs = 0L,
                        durationMs = newTrack.durationMs,
                        errorMessage = null
                    )
                }
                preloadTriggeredTrackId = null
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.update {
                it.copy(
                    status = PlayerStatus.ERROR,
                    isPlaying = false,
                    errorMessage = "Gagal memutar audio: ${error.errorCodeName}"
                )
            }
        }
    }

    fun playTrack(track: Track, queueList: List<Track> = listOf(track), contextLabel: String = "Antrean") {
        val playableUri = track.localUri?.takeIf { it.isNotBlank() }
            ?: track.streamUrl?.takeIf { it.isNotBlank() }

        if (playableUri == null) {
            if (!track.isPlayable && !track.unavailableReason.isNullOrBlank()) {
                _playbackState.update {
                    it.copy(
                        currentTrack = track,
                        status = PlayerStatus.ERROR,
                        isPlaying = false,
                        errorMessage = track.unavailableReason
                    )
                }
                return
            }
            resolveJob?.cancel()
            _playbackState.update {
                it.copy(
                    currentTrack = track,
                    status = PlayerStatus.LOADING,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = track.durationMs,
                    errorMessage = null
                )
            }
            resolveJob = scope.launch {
                val resolved = repository.resolvePlayableTrack(track)
                val resolvedUri = resolved.localUri?.takeIf { it.isNotBlank() }
                    ?: resolved.streamUrl?.takeIf { it.isNotBlank() }
                if (resolvedUri != null) {
                    val updatedQueue = queueList.map { if (it.id == resolved.id) resolved else it }
                    playTrack(resolved, updatedQueue, contextLabel)
                } else {
                    _playbackState.update {
                        it.copy(
                            currentTrack = track,
                            status = PlayerStatus.ERROR,
                            isPlaying = false,
                            errorMessage = resolved.unavailableReason ?: "Sumber audio belum tersedia untuk ${track.title}."
                        )
                    }
                }
            }
            return
        }

        resolveJob?.cancel()
        flushListeningProgress(completed = false)

        val validQueue = queueList.filter { !it.localUri.isNullOrBlank() || !it.streamUrl.isNullOrBlank() || it.id == track.id }
            .ifEmpty { listOf(track) }
        val startIndex = validQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

        _queue.value = PlaybackQueue(
            items = validQueue,
            currentIndex = startIndex,
            shuffleEnabled = _queue.value.shuffleEnabled,
            repeatMode = _queue.value.repeatMode,
            contextLabel = contextLabel
        )
        _playbackState.update {
            it.copy(
                currentTrack = track,
                status = PlayerStatus.LOADING,
                isPlaying = false,
                positionMs = 0L,
                durationMs = track.durationMs,
                errorMessage = null
            )
        }
        preloadTriggeredTrackId = null

        val controller = mediaController
        if (controller == null) {
            connectController()
            scope.launch {
                delay(350)
                mediaController?.let { playOnController(it, validQueue, startIndex) }
            }
        } else {
            playOnController(controller, validQueue, startIndex)
        }
    }

    private fun playOnController(controller: MediaController, tracks: List<Track>, startIndex: Int) {
        val playable = tracks.filter { !it.localUri.isNullOrBlank() || !it.streamUrl.isNullOrBlank() }
        val target = tracks.getOrNull(startIndex) ?: return
        val adjustedIdx = playable.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
        val mediaItems = playable.map { it.toMediaItem() }
        if (mediaItems.isEmpty()) return
        controller.setMediaItems(mediaItems, adjustedIdx, 0L)
        val s = _playbackState.value.speed
        val p = _playbackState.value.pitch
        if (s != 1.0f || p != 1.0f) {
            controller.playbackParameters = PlaybackParameters(s, p)
        }
        controller.prepare()
        controller.play()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else if (controller.mediaItemCount > 0) {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0L)
            }
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        controller.seekTo(clamped)
        _playbackState.update { it.copy(positionMs = clamped) }
    }

    fun skipNext() {
        val controller = mediaController ?: return
        val q = _queue.value
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (q.items.isNotEmpty() && q.repeatMode == RepeatMode.ALL) {
            controller.seekTo(0, 0L)
        } else {
            scope.launch { triggerContextualAutoplayIfEnabled() }
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun addToQueueNext(track: Track) {
        val current = _queue.value
        if (current.items.isEmpty()) {
            playTrack(track)
            return
        }
        val insertIndex = (current.currentIndex + 1).coerceIn(0, current.items.size)
        val mutable = current.items.toMutableList()
        mutable.add(insertIndex, track)
        _queue.value = current.copy(items = mutable)
        mediaController?.addMediaItem(insertIndex, track.toMediaItem())
    }

    fun removeFromQueue(index: Int) {
        val current = _queue.value
        if (index !in current.items.indices || index == current.currentIndex) return
        val mutable = current.items.toMutableList().apply { removeAt(index) }
        val newCurrent = if (index < current.currentIndex) current.currentIndex - 1 else current.currentIndex
        _queue.value = current.copy(items = mutable, currentIndex = newCurrent)
        mediaController?.removeMediaItem(index)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val current = _queue.value
        if (fromIndex !in current.items.indices || toIndex !in current.items.indices || fromIndex == toIndex) return
        val mutable = current.items.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        val newCurrent = when (current.currentIndex) {
            fromIndex -> toIndex
            in (minOf(fromIndex, toIndex)..maxOf(fromIndex, toIndex)) -> {
                if (fromIndex < toIndex) current.currentIndex - 1 else current.currentIndex + 1
            }
            else -> current.currentIndex
        }
        _queue.value = current.copy(items = mutable, currentIndex = newCurrent)
        mediaController?.moveMediaItem(fromIndex, toIndex)
    }

    fun clearUpcomingQueue() {
        val current = _queue.value
        val active = current.currentTrack ?: return
        _queue.value = current.copy(items = listOf(active), currentIndex = 0)
        val controller = mediaController ?: return
        val activeIdx = controller.currentMediaItemIndex
        for (i in controller.mediaItemCount - 1 downTo 0) {
            if (i != activeIdx) controller.removeMediaItem(i)
        }
    }

    fun toggleShuffle() {
        val next = !_queue.value.shuffleEnabled
        _queue.update { it.copy(shuffleEnabled = next) }
        mediaController?.shuffleModeEnabled = next
    }

    fun cycleRepeatMode() {
        val next = when (_queue.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _queue.update { it.copy(repeatMode = next) }
        syncRepeatShuffleToController()
    }

    private fun syncRepeatShuffleToController() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = _queue.value.shuffleEnabled
        controller.repeatMode = when (_queue.value.repeatMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        }
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        val s = speed.coerceIn(0.5f, 2.0f)
        val p = pitch.coerceIn(0.5f, 2.0f)
        mediaController?.playbackParameters = PlaybackParameters(s, p)
        _playbackState.update { it.copy(speed = s, pitch = p) }
    }

    fun applyAudioStyle(style: AudioStylePreset) {
        setSpeedAndPitch(style.speed, style.pitch)
        runCatching {
            bassBoost?.let { bb ->
                if (style.bassBoostStrength > 0) {
                    bb.setStrength(style.bassBoostStrength.coerceIn(0, 1000))
                    bb.enabled = true
                } else {
                    bb.enabled = false
                }
            }
            presetReverb?.let { pr ->
                if (style.reverbPreset != null) {
                    pr.preset = style.reverbPreset
                    pr.enabled = true
                } else {
                    pr.enabled = false
                }
            }
        }
        _playbackState.update { it.copy(activeStyle = style) }
        _audioEffects.update { it.copy(activeStyle = style) }
    }

    // ---------- Equalizer & Capability Detection ----------

    private fun attachEqualizer(audioSessionId: Int) {
        _playbackState.update { it.copy(audioSessionId = audioSessionId) }
        runCatching {
            equalizer?.release()
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            val bandRange = eq.bandLevelRange
            val minMb = bandRange[0].toInt()
            val maxMb = bandRange[1].toInt()
            val bands = (0 until eq.numberOfBands.toInt()).map { idx ->
                EqualizerBandState(
                    index = idx,
                    centerFreqHz = eq.getCenterFreq(idx.toShort()) / 1000,
                    levelMb = eq.getBandLevel(idx.toShort()).toInt(),
                    minMb = minMb,
                    maxMb = maxMb
                )
            }
            val presets = (0 until eq.numberOfPresets.toInt()).map { eq.getPresetName(it.toShort()) }
                .ifEmpty { listOf("Flat", "Pop", "Bass Boost", "Vocal", "Acoustic") }
            _audioEffects.update {
                it.copy(
                    eqSupported = true,
                    bands = bands,
                    availablePresets = presets
                )
            }
        }
        runCatching {
            bassBoost?.release()
            bassBoost = BassBoost(0, audioSessionId)
        }
        runCatching {
            presetReverb?.release()
            presetReverb = PresetReverb(0, audioSessionId)
        }
        val active = _audioEffects.value.activeStyle
        if (active != AudioStylePreset.NORMAL) {
            applyAudioStyle(active)
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        _audioEffects.update { it.copy(eqEnabled = enabled) }
        scope.launch {
            repository.preferences.setEqSettings(enabled, _audioEffects.value.selectedPreset)
        }
    }

    fun selectEqualizerPreset(presetName: String) {
        val eq = equalizer
        if (eq != null) {
            val presetIdx = (0 until eq.numberOfPresets.toInt())
                .firstOrNull { eq.getPresetName(it.toShort()).equals(presetName, ignoreCase = true) }
            if (presetIdx != null) {
                runCatching {
                    eq.usePreset(presetIdx.toShort())
                    eq.enabled = true
                }
            }
            val updatedBands = (0 until eq.numberOfBands.toInt()).map { idx ->
                EqualizerBandState(
                    index = idx,
                    centerFreqHz = eq.getCenterFreq(idx.toShort()) / 1000,
                    levelMb = eq.getBandLevel(idx.toShort()).toInt(),
                    minMb = eq.bandLevelRange[0].toInt(),
                    maxMb = eq.bandLevelRange[1].toInt()
                )
            }
            _audioEffects.update {
                it.copy(eqEnabled = true, selectedPreset = presetName, bands = updatedBands)
            }
        } else {
            _audioEffects.update { it.copy(selectedPreset = presetName) }
        }
        scope.launch {
            repository.preferences.setEqSettings(_audioEffects.value.eqEnabled, presetName)
        }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = true
            eq.setBandLevel(bandIndex.toShort(), levelMb.toShort())
        }
        _audioEffects.update { state ->
            state.copy(
                eqEnabled = true,
                selectedPreset = "Custom",
                bands = state.bands.map {
                    if (it.index == bandIndex) it.copy(levelMb = levelMb) else it
                }
            )
        }
    }

    private fun detectDeviceCapabilities(): AudioEffectsState {
        val effects = runCatching { AudioEffect.queryEffects() }.getOrNull() ?: emptyArray()
        val hasEq = effects.any {
            it.type == AudioEffect.EFFECT_TYPE_EQUALIZER || it.name.contains("Equalizer", ignoreCase = true)
        }
        val dolbyDescriptor = effects.firstOrNull {
            it.name.contains("Dolby", ignoreCase = true) ||
                it.implementor.contains("Dolby", ignoreCase = true) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    it.type == AudioEffect.EFFECT_TYPE_DYNAMICS_PROCESSING &&
                    it.name.contains("Atmos", ignoreCase = true))
        }
        val dolbyMsg = if (dolbyDescriptor != null) {
            "Terdeteksi efek sistem: ${dolbyDescriptor.name} (${dolbyDescriptor.implementor})."
        } else {
            "Perangkat/ROM ini tidak mengekspos modul Dolby Atmos native ke aplikasi pihak ketiga."
        }
        return AudioEffectsState(
            eqSupported = hasEq,
            dolbyAtmosSupported = dolbyDescriptor != null,
            dolbyAtmosStatusMessage = dolbyMsg
        )
    }

    // ---------- Sleep Timer with Gradual Fade-Out ----------

    fun startSleepTimer(minutes: Int, fadeOutEnabled: Boolean = true) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        val totalMs = minutes * 60_000L
        _sleepTimer.value = SleepTimerState(
            active = true,
            remainingMs = totalMs,
            totalMs = totalMs,
            fadeOutEnabled = fadeOutEnabled
        )
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0L && isActive) {
                delay(1000L)
                remaining = (remaining - 1000L).coerceAtLeast(0L)
                if (fadeOutEnabled && remaining in 1L..8000L) {
                    mediaController?.volume = (remaining / 8000f).coerceIn(0.05f, 1f)
                }
                _sleepTimer.update { it.copy(remainingMs = remaining) }
            }
            if (isActive) {
                mediaController?.pause()
                mediaController?.volume = 1f
                _sleepTimer.value = SleepTimerState(active = false)
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        mediaController?.volume = 1f
        _sleepTimer.value = SleepTimerState(active = false)
    }

    // ---------- Real Position Ticker, Preloading (40-60s) & Listening History ----------

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.coerceAtLeast(_playbackState.value.currentTrack?.durationMs ?: 0L)
                    val buffered = controller.bufferedPosition.coerceAtLeast(0L)
                    val nowWall = System.currentTimeMillis()
                    if (lastTickWallMs > 0L) {
                        accumulatedPlayMs += (nowWall - lastTickWallMs).coerceIn(0L, 1000L)
                    }
                    lastTickWallMs = nowWall

                    _playbackState.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            bufferedPositionMs = buffered
                        )
                    }

                    // Check preload window (40-60s remaining, or 65% on short 30s previews)
                    checkAndPreloadNextTrack(pos, dur)
                }
                delay(250L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        lastTickWallMs = 0L
    }

    private suspend fun checkAndPreloadNextTrack(positionMs: Long, durationMs: Long) {
        val next = _queue.value.nextTrack ?: return
        if (next.id == preloadTriggeredTrackId || durationMs <= 0L) return

        val prefs = repository.preferences.preferencesFlow.first()
        val thresholdMs = prefs.preloadThresholdSec.coerceIn(40, 60) * 1000L
        val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)
        val shouldPreload = if (durationMs > thresholdMs + 5000L) {
            remainingMs <= thresholdMs
        } else {
            positionMs >= (durationMs * 0.6f).toLong()
        }
        if (shouldPreload) {
            preloadTriggeredTrackId = next.id
            _playbackState.update { it.copy(preloadedTrackId = next.id) }
            // Warm HTTP connection / head bytes on IO dispatcher
            val url = next.streamUrl
            if (!url.isNullOrBlank() && url.startsWith("http")) {
                scope.launch(Dispatchers.IO) {
                    runCatching {
                        val req = Request.Builder().url(url).header("Range", "bytes=0-65535").build()
                        NetworkModule.okHttpClient.newCall(req).execute().close()
                    }
                }
            }
        }
    }

    private fun onTrackCompleted() {
        flushListeningProgress(completed = true)
        val q = _queue.value
        if (q.currentIndex >= q.items.lastIndex && q.repeatMode == RepeatMode.OFF) {
            scope.launch { triggerContextualAutoplayIfEnabled() }
        }
    }

    private suspend fun triggerContextualAutoplayIfEnabled() {
        val prefs = repository.preferences.preferencesFlow.first()
        if (!prefs.autoplayEnabled) return
        val currentTrack = _playbackState.value.currentTrack ?: return
        val next = repository.getNextRecommendedTrack(currentTrack) ?: return
        val updatedItems = _queue.value.items + next
        playTrack(next, updatedItems, contextLabel = "Autoplay • ${currentTrack.genre ?: currentTrack.artistName}")
    }

    private fun flushListeningProgress(completed: Boolean) {
        val track = _playbackState.value.currentTrack
        val listened = accumulatedPlayMs
        accumulatedPlayMs = 0L
        if (track != null && (listened >= 8_000L || completed)) {
            scope.launch(Dispatchers.IO) {
                repository.recordListeningEvent(track, listened, completed)
            }
        }
    }

    private fun Track.toMediaItem(): MediaItem {
        val uriString = localUri?.takeIf { it.isNotBlank() } ?: streamUrl.orEmpty()
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artistName)
            .setAlbumTitle(albumTitle)
            .setArtworkUri(artworkUrl?.let { Uri.parse(it) })
            .build()
        return MediaItem.Builder()
            .setMediaId(id.ifBlank { UUID.randomUUID().toString() })
            .setUri(Uri.parse(uriString))
            .setMediaMetadata(metadata)
            .build()
    }

    fun release() {
        flushListeningProgress(completed = false)
        resolveJob?.cancel()
        positionTickerJob?.cancel()
        sleepTimerJob?.cancel()
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { presetReverb?.release() }
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(sessionReceiver) }
            receiverRegistered = false
        }
        mediaController?.release()
        mediaController = null
    }
}
