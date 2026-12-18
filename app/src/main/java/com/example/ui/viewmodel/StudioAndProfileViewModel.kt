package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.creative.AlightMotionXmlExporter
import com.example.creative.BeatAnalyzer
import com.example.creative.PosterRenderer
import com.example.data.repository.HyrifyRepository
import com.example.domain.model.AnalyticsPeriod
import com.example.domain.model.AnalyticsSummary
import com.example.domain.model.ApiResult
import com.example.domain.model.AspectRatioPreset
import com.example.domain.model.BeatMarker
import com.example.domain.model.BeatProject
import com.example.domain.model.BeatSensitivity
import com.example.domain.model.PosterBackgroundMode
import com.example.domain.model.PosterCompositionPreset
import com.example.domain.model.PosterFontChoice
import com.example.domain.model.PosterLayer
import com.example.domain.model.PosterLayerType
import com.example.domain.model.PosterProject
import com.example.domain.model.PosterTextAlignment
import com.example.domain.model.Track
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class StudioAndProfileViewModel(
    private val context: Context,
    private val repository: HyrifyRepository
) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(AnalyticsPeriod.SEVEN_DAYS)
    val selectedPeriod: StateFlow<AnalyticsPeriod> = _selectedPeriod.asStateFlow()

    val analyticsSummary: StateFlow<AnalyticsSummary> = combine(
        repository.listeningEventsFlow,
        _selectedPeriod
    ) { events, period ->
        repository.computeAnalyticsSummary(events, period)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary())

    // ---------- Poster Studio State (Auvalys-inspired PRD §11 & §29.3) ----------

    private val _posterProject = MutableStateFlow(createInitialPosterProject())
    val posterProject: StateFlow<PosterProject> = _posterProject.asStateFlow()

    private val _selectedLayerId = MutableStateFlow<String?>("layer_title")
    val selectedLayerId: StateFlow<String?> = _selectedLayerId.asStateFlow()

    private val _isExportingPoster = MutableStateFlow(false)
    val isExportingPoster: StateFlow<Boolean> = _isExportingPoster.asStateFlow()

    private val _isRemovingBg = MutableStateFlow(false)
    val isRemovingBg: StateFlow<Boolean> = _isRemovingBg.asStateFlow()

    // ---------- Beat Studio State ----------

    private val _beatProject = MutableStateFlow(BeatProject())
    val beatProject: StateFlow<BeatProject> = _beatProject.asStateFlow()

    private val _isAnalyzingBeats = MutableStateFlow(false)
    val isAnalyzingBeats: StateFlow<Boolean> = _isAnalyzingBeats.asStateFlow()

    private val _beatZoom = MutableStateFlow(1f)
    val beatZoom: StateFlow<Float> = _beatZoom.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    fun selectPeriod(period: AnalyticsPeriod) {
        _selectedPeriod.value = period
    }

    // ---------- Poster Studio Operations ----------

    fun seedPosterFromTrack(track: Track, lyricQuote: String? = null) {
        val preset = if (!lyricQuote.isNullOrBlank()) {
            PosterCompositionPreset.LYRICS
        } else {
            _posterProject.value.compositionPreset
        }
        val layers = buildLayersForPreset(
            preset = preset,
            title = track.title,
            artist = track.artistName,
            artworkUrl = track.artworkUrl,
            quote = lyricQuote
        )
        _posterProject.update {
            it.copy(
                compositionPreset = preset,
                artworkUrl = track.artworkUrl,
                trackTitle = track.title,
                artistName = track.artistName,
                backgroundMode = if (track.artworkUrl != null) PosterBackgroundMode.GLASS else PosterBackgroundMode.GRADIENT,
                layers = layers
            )
        }
        _selectedLayerId.value = if (!lyricQuote.isNullOrBlank()) "layer_quote" else "layer_title"
    }

    fun applyCompositionPreset(preset: PosterCompositionPreset) {
        val current = _posterProject.value
        val existingQuote = current.layers.firstOrNull { it.type == PosterLayerType.LYRIC_QUOTE }?.content
        val layers = buildLayersForPreset(
            preset = preset,
            title = current.trackTitle,
            artist = current.artistName,
            artworkUrl = current.artworkUrl,
            quote = existingQuote
        )
        _posterProject.update {
            it.copy(compositionPreset = preset, layers = layers)
        }
        _selectedLayerId.value = layers.firstOrNull { it.type != PosterLayerType.BRAND_WATERMARK }?.id
    }

    fun toggleSecondaryTrack(track: Track) {
        _posterProject.update { project ->
            val exists = project.secondaryTracks.any { it.id == track.id }
            val next = if (exists) {
                project.secondaryTracks.filterNot { it.id == track.id }
            } else {
                (project.secondaryTracks + track).take(5)
            }
            project.copy(secondaryTracks = next)
        }
    }

    fun insertLyricQuote(quote: String) {
        val clean = quote.trim()
        if (clean.isBlank()) return
        val formatted = if (clean.startsWith("\"")) clean else "\"$clean\""
        val current = _posterProject.value
        val existingQuote = current.layers.firstOrNull { it.type == PosterLayerType.LYRIC_QUOTE }
        if (existingQuote != null) {
            updateLayer(existingQuote.id) { it.copy(content = formatted) }
            _selectedLayerId.value = existingQuote.id
        } else {
            val layers = buildLayersForPreset(
                preset = PosterCompositionPreset.LYRICS,
                title = current.trackTitle,
                artist = current.artistName,
                artworkUrl = current.artworkUrl,
                quote = formatted
            )
            _posterProject.update {
                it.copy(compositionPreset = PosterCompositionPreset.LYRICS, layers = layers)
            }
            _selectedLayerId.value = "layer_quote"
        }
    }

    fun removePosterBackground() {
        val current = _posterProject.value
        val targetSource = current.photoUri?.takeIf { it.isNotBlank() }
            ?: current.artworkUrl?.takeIf { it.isNotBlank() }
        if (targetSource == null) {
            _events.tryEmit("Pilih lagu atau foto galeri terlebih dahulu")
            return
        }
        viewModelScope.launch {
            _isRemovingBg.value = true
            when (val res = repository.removePosterBackground(targetSource)) {
                is ApiResult.Success -> {
                    _posterProject.update {
                        it.copy(cutoutPhotoUri = res.data, removeBgActive = true)
                    }
                    _events.tryEmit("Latar belakang subjek berhasil dihapus!")
                }
                is ApiResult.Error -> _events.tryEmit(res.message)
            }
            _isRemovingBg.value = false
        }
    }

    fun clearPosterCutout() {
        _posterProject.update { it.copy(removeBgActive = false) }
    }

    fun setPosterAspectRatio(preset: AspectRatioPreset) {
        _posterProject.update { it.copy(aspectRatio = preset) }
    }

    fun setPosterBackgroundMode(mode: PosterBackgroundMode) {
        _posterProject.update { it.copy(backgroundMode = mode) }
    }

    fun setPosterColors(primaryArgb: Long, secondaryArgb: Long) {
        _posterProject.update { it.copy(primaryColorArgb = primaryArgb, secondaryColorArgb = secondaryArgb) }
    }

    fun setPosterPhotoUri(uri: String?) {
        _posterProject.update {
            it.copy(photoUri = uri, backgroundMode = if (uri != null) PosterBackgroundMode.PHOTO else it.backgroundMode)
        }
    }

    fun setCardCornerRadius(dp: Float) {
        _posterProject.update { it.copy(cardCornerRadiusDp = dp.coerceIn(8f, 44f)) }
    }

    fun setCardShadowIntensity(intensity: Float) {
        _posterProject.update { it.copy(cardShadowIntensity = intensity.coerceIn(0f, 1f)) }
    }

    fun setTextAlignment(alignment: PosterTextAlignment) {
        _posterProject.update { it.copy(textAlignment = alignment) }
    }

    fun setFontChoice(font: PosterFontChoice) {
        _posterProject.update { it.copy(fontChoice = font) }
    }

    fun toggleSafeAreaGuide() {
        _posterProject.update { it.copy(showSafeAreaGuide = !it.showSafeAreaGuide) }
    }

    fun selectPosterLayer(id: String) {
        _selectedLayerId.value = id
    }

    fun addTextLayer(text: String) {
        val clean = text.trim().ifBlank { "Teks Baru" }
        val newLayer = PosterLayer(
            id = "layer_${UUID.randomUUID().toString().take(6)}",
            type = PosterLayerType.TEXT,
            content = clean,
            xFraction = 0.5f,
            yFraction = 0.5f,
            fontSizeSp = 22f,
            zIndex = (_posterProject.value.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
        )
        _posterProject.update { it.copy(layers = it.layers + newLayer) }
        _selectedLayerId.value = newLayer.id
    }

    fun updateLayer(layerId: String, transform: (PosterLayer) -> PosterLayer) {
        _posterProject.update { project ->
            project.copy(
                layers = project.layers.map { if (it.id == layerId) transform(it) else it }
            )
        }
    }

    fun bringSelectedLayerForward() {
        val id = _selectedLayerId.value ?: return
        val maxZ = (_posterProject.value.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
        updateLayer(id) { it.copy(zIndex = maxZ) }
    }

    fun sendSelectedLayerBackward() {
        val id = _selectedLayerId.value ?: return
        val minZ = (_posterProject.value.layers.minOfOrNull { it.zIndex } ?: 1) - 1
        updateLayer(id) { it.copy(zIndex = minZ) }
    }

    fun deleteSelectedLayer() {
        val id = _selectedLayerId.value ?: return
        _posterProject.update { p -> p.copy(layers = p.layers.filterNot { it.id == id }) }
        _selectedLayerId.value = _posterProject.value.layers.lastOrNull()?.id
    }

    fun exportPosterToGallery(asPng: Boolean) {
        viewModelScope.launch {
            _isExportingPoster.value = true
            val result = PosterRenderer.exportToGallery(context, _posterProject.value, asPng)
            _isExportingPoster.value = false
            result.fold(
                onSuccess = { msg -> _events.tryEmit(msg) },
                onFailure = { err -> _events.tryEmit("Gagal menyimpan poster: ${err.localizedMessage}") }
            )
        }
    }

    fun exportPosterVideoClip() {
        viewModelScope.launch {
            _isExportingPoster.value = true
            _events.tryEmit("Merender video animasi 4 detik (MP4)...")
            val result = PosterRenderer.exportAnimatedClipToGallery(context, _posterProject.value)
            _isExportingPoster.value = false
            result.fold(
                onSuccess = { msg -> _events.tryEmit(msg) },
                onFailure = { err -> _events.tryEmit("Gagal mengekspor video MP4: ${err.localizedMessage}") }
            )
        }
    }

    // ---------- Beat Studio Operations ----------

    fun analyzeTrackForBeats(track: Track) {
        viewModelScope.launch {
            _isAnalyzingBeats.value = true
            val resolved = if (!track.localUri.isNullOrBlank() || !track.streamUrl.isNullOrBlank()) {
                track
            } else {
                repository.resolvePlayableTrack(track)
            }
            val uriString = resolved.localUri?.takeIf { it.isNotBlank() }
                ?: resolved.streamUrl?.takeIf { it.isNotBlank() }
            if (uriString == null) {
                _isAnalyzingBeats.value = false
                _events.tryEmit(resolved.unavailableReason ?: "Sumber audio tidak tersedia untuk ${track.title}")
                return@launch
            }
            analyzeAudioSourceInternal(
                uriString = uriString,
                title = resolved.title,
                totalDurationMs = resolved.durationMs.takeIf { it > 0L } ?: 30_000L
            )
        }
    }

    fun analyzeAudioSource(uriString: String, title: String, totalDurationMs: Long) {
        viewModelScope.launch {
            analyzeAudioSourceInternal(uriString, title, totalDurationMs)
        }
    }

    private suspend fun analyzeAudioSourceInternal(uriString: String, title: String, totalDurationMs: Long) {
        _isAnalyzingBeats.value = true
        val startMs = _beatProject.value.cropStartMs.coerceIn(0L, (totalDurationMs - 2000L).coerceAtLeast(0L))
        val endMs = if (totalDurationMs > 0L) {
            (_beatProject.value.cropEndMs.coerceAtLeast(startMs + 4000L)).coerceAtMost(totalDurationMs)
        } else {
            30_000L
        }
        val sensitivity = _beatProject.value.sensitivity
        val result = BeatAnalyzer.analyze(
            context = context,
            uri = Uri.parse(uriString),
            startMs = startMs,
            endMs = endMs,
            sensitivity = sensitivity
        )
        _isAnalyzingBeats.value = false
        result.fold(
            onSuccess = { analysis ->
                _beatProject.value = BeatProject(
                    trackTitle = title,
                    sourceUri = uriString,
                    totalDurationMs = analysis.durationMs.coerceAtLeast(totalDurationMs),
                    cropStartMs = startMs,
                    cropEndMs = endMs.coerceAtMost(analysis.durationMs.coerceAtLeast(endMs)),
                    sensitivity = sensitivity,
                    estimatedBpm = analysis.estimatedBpm,
                    snapToGrid = _beatProject.value.snapToGrid,
                    waveformSamples = analysis.waveform,
                    markers = analysis.markers
                )
                _events.tryEmit("Auto-Track selesai: ${analysis.markers.size} beat (~${analysis.estimatedBpm} BPM)")
            },
            onFailure = { err ->
                _events.tryEmit("Gagal menganalisis audio: ${err.localizedMessage ?: "format tidak didukung"}")
            }
        )
    }

    fun setBeatSensitivity(sensitivity: BeatSensitivity) {
        _beatProject.update { it.copy(sensitivity = sensitivity) }
        val p = _beatProject.value
        if (!p.sourceUri.isNullOrBlank()) {
            analyzeAudioSource(p.sourceUri, p.trackTitle, p.totalDurationMs)
        }
    }

    fun setBeatCropRange(startMs: Long, endMs: Long) {
        val safeStart = startMs.coerceAtLeast(0L)
        val safeEnd = endMs.coerceAtLeast(safeStart + 2000L)
        _beatProject.update { it.copy(cropStartMs = safeStart, cropEndMs = safeEnd) }
    }

    fun toggleSnapToGrid() {
        _beatProject.update { it.copy(snapToGrid = !it.snapToGrid) }
    }

    fun setBeatZoom(zoom: Float) {
        _beatZoom.value = zoom.coerceIn(1f, 4f)
    }

    fun addManualMarker(timestampMs: Long) {
        val p = _beatProject.value
        val snapped = if (p.snapToGrid && p.estimatedBpm > 0) {
            val beatInterval = (60_000f / p.estimatedBpm).toLong().coerceAtLeast(150L)
            ((timestampMs + beatInterval / 2) / beatInterval) * beatInterval
        } else {
            timestampMs
        }
        val marker = BeatMarker(
            id = "m_${UUID.randomUUID().toString().take(6)}",
            timestampMs = snapped.coerceIn(p.cropStartMs, p.cropEndMs.coerceAtLeast(snapped)),
            label = "Manual",
            strength = 1.0f,
            isManual = true
        )
        _beatProject.update {
            it.copy(markers = (it.markers + marker).sortedBy { m -> m.timestampMs })
        }
    }

    fun shiftMarker(markerId: String, deltaMs: Long) {
        _beatProject.update { project ->
            project.copy(
                markers = project.markers.map { m ->
                    if (m.id == markerId) {
                        m.copy(timestampMs = (m.timestampMs + deltaMs).coerceAtLeast(0L), isManual = true)
                    } else m
                }.sortedBy { it.timestampMs }
            )
        }
    }

    fun deleteMarker(markerId: String) {
        _beatProject.update { project ->
            project.copy(markers = project.markers.filterNot { it.id == markerId })
        }
    }

    fun buildAlightMotionXml(): String = AlightMotionXmlExporter.toAlightMotionXml(_beatProject.value)
    fun buildBeatCsv(): String = AlightMotionXmlExporter.toCsv(_beatProject.value)
    fun buildBeatJson(): String = AlightMotionXmlExporter.toJson(_beatProject.value)

    private fun buildLayersForPreset(
        preset: PosterCompositionPreset,
        title: String,
        artist: String,
        artworkUrl: String?,
        quote: String?
    ): List<PosterLayer> {
        return when (preset) {
            PosterCompositionPreset.PLAYBACK_CARD -> listOf(
                PosterLayer("layer_art", PosterLayerType.ARTWORK, artworkUrl.orEmpty(), xFraction = 0.5f, yFraction = 0.34f, scale = 1.0f, zIndex = 1),
                PosterLayer("layer_title", PosterLayerType.TEXT, title, xFraction = 0.5f, yFraction = 0.62f, fontSizeSp = 24f, zIndex = 2),
                PosterLayer("layer_artist", PosterLayerType.TEXT, artist, xFraction = 0.5f, yFraction = 0.68f, fontSizeSp = 16f, alpha = 0.84f, zIndex = 3),
                PosterLayer("layer_bar", PosterLayerType.PLAYBACK_BAR, "01:18 / 03:24", xFraction = 0.5f, yFraction = 0.78f, zIndex = 4),
                PosterLayer("layer_brand", PosterLayerType.BRAND_WATERMARK, "HYRIFY", xFraction = 0.5f, yFraction = 0.90f, fontSizeSp = 12f, alpha = 0.75f, zIndex = 5)
            )

            PosterCompositionPreset.FOCUS -> listOf(
                PosterLayer("layer_art", PosterLayerType.ARTWORK, artworkUrl.orEmpty(), xFraction = 0.5f, yFraction = 0.40f, scale = 1.18f, zIndex = 1),
                PosterLayer("layer_title", PosterLayerType.TEXT, title, xFraction = 0.5f, yFraction = 0.72f, fontSizeSp = 28f, zIndex = 2),
                PosterLayer("layer_artist", PosterLayerType.TEXT, artist, xFraction = 0.5f, yFraction = 0.79f, fontSizeSp = 17f, alpha = 0.86f, zIndex = 3),
                PosterLayer("layer_brand", PosterLayerType.BRAND_WATERMARK, "Hyrify • Stream Music", xFraction = 0.5f, yFraction = 0.91f, fontSizeSp = 12f, alpha = 0.78f, zIndex = 4)
            )

            PosterCompositionPreset.LYRICS -> listOf(
                PosterLayer("layer_art", PosterLayerType.ARTWORK, artworkUrl.orEmpty(), xFraction = 0.25f, yFraction = 0.22f, scale = 0.55f, zIndex = 1),
                PosterLayer("layer_title", PosterLayerType.TEXT, "$title — $artist", xFraction = 0.60f, yFraction = 0.22f, fontSizeSp = 15f, zIndex = 2),
                PosterLayer(
                    "layer_quote",
                    PosterLayerType.LYRIC_QUOTE,
                    quote?.takeIf { it.isNotBlank() } ?: "\"Rasakan setiap nada dalam warna toska.\"",
                    xFraction = 0.5f,
                    yFraction = 0.54f,
                    fontSizeSp = 23f,
                    zIndex = 3
                ),
                PosterLayer("layer_brand", PosterLayerType.BRAND_WATERMARK, "Hyrify • Lyric Card", xFraction = 0.5f, yFraction = 0.89f, fontSizeSp = 13f, alpha = 0.78f, zIndex = 4)
            )
        }
    }

    private fun createInitialPosterProject(): PosterProject = PosterProject(
        layers = buildLayersForPreset(
            preset = PosterCompositionPreset.PLAYBACK_CARD,
            title = "Midnight Turquoise",
            artist = "Hyrify Session",
            artworkUrl = null,
            quote = null
        )
    )

    class Factory(
        private val context: Context,
        private val repository: HyrifyRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudioAndProfileViewModel(context.applicationContext, repository) as T
        }
    }
}
