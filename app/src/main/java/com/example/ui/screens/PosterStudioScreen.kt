package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.AspectRatioPreset
import com.example.domain.model.LyricsDocument
import com.example.domain.model.PosterBackgroundMode
import com.example.domain.model.PosterCompositionPreset
import com.example.domain.model.PosterFontChoice
import com.example.domain.model.PosterLayer
import com.example.domain.model.PosterLayerType
import com.example.domain.model.PosterProject
import com.example.domain.model.PosterTextAlignment
import com.example.domain.model.Track
import com.example.ui.theme.ClayButton
import com.example.ui.theme.ClayCard
import com.example.ui.theme.ClayChip
import com.example.ui.theme.ClayIconButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalHyrifyClayPalette
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.hyrifyAtmosphericBackdrop
import kotlin.math.roundToInt

// Visual theme palettes inspired by Auvalys (Turquoise, Ocean, Aurora, Night, Clay)
private val PosterPalettes = listOf(
    "Tosca" to (0xFF16B8B0L to 0xFF000000L),
    "Ocean" to (0xFF0EA5E9L to 0xFF082F49L),
    "Aurora" to (0xFF28D6CDL to 0xFF134E4AL),
    "Night" to (0xFF1E293BL to 0xFF000000L),
    "Sunset" to (0xFFF59E0BL to 0xFF451A03L)
)

@Composable
fun PosterStudioScreen(
    project: PosterProject,
    selectedLayerId: String?,
    isExporting: Boolean,
    availableTracks: List<Track>,
    onBack: () -> Unit,
    onSelectPreset: (PosterCompositionPreset) -> Unit,
    onSelectTrackForPoster: (Track) -> Unit,
    onToggleSecondaryTrack: (Track) -> Unit,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onSelectBackgroundMode: (PosterBackgroundMode) -> Unit,
    onSelectPalette: (Long, Long) -> Unit,
    onPhotoPicked: (String?) -> Unit,
    onChangeCardCornerRadius: (Float) -> Unit,
    onChangeCardShadow: (Float) -> Unit,
    onSelectTextAlignment: (PosterTextAlignment) -> Unit,
    onSelectFontChoice: (PosterFontChoice) -> Unit,
    onToggleSafeArea: () -> Unit,
    onSelectLayer: (String) -> Unit,
    onAddTextLayer: (String) -> Unit,
    onUpdateLayer: (String, (PosterLayer) -> PosterLayer) -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDeleteLayer: () -> Unit,
    onExportPng: () -> Unit,
    onExportJpg: () -> Unit,
    activeLyrics: LyricsDocument? = null,
    isRemovingBg: Boolean = false,
    onRemoveBackground: () -> Unit = {},
    onClearCutout: () -> Unit = {},
    onPickLyricQuote: (String) -> Unit = {},
    onExportVideoMp4: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val clay = LocalHyrifyClayPalette.current
    var newTextInput by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPhotoPicked(uri.toString())
        }
    }

    val selectedLayer = project.layers.firstOrNull { it.id == selectedLayerId }
    val activeFontFamily = when (project.fontChoice) {
        PosterFontChoice.OUTFIT -> OutfitFontFamily
        PosterFontChoice.JAKARTA -> PlusJakartaSansFontFamily
        PosterFontChoice.MONO -> JetBrainsMonoFontFamily
    }
    val activeTextAlign = when (project.textAlignment) {
        PosterTextAlignment.START -> TextAlign.Start
        PosterTextAlignment.CENTER -> TextAlign.Center
        PosterTextAlignment.END -> TextAlign.End
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("poster_studio_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClayIconButton(
                    onClick = onBack,
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali"
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Poster & Lyric Canvas", style = MaterialTheme.typography.titleLarge, color = clay.textPrimary)
                    Text("Komposisi kartu musik siap bagikan", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                }
            }
            ClayIconButton(
                onClick = onToggleSafeArea,
                icon = Icons.Rounded.GridOn,
                contentDescription = "Garis batas aman Story",
                tint = if (project.showSafeAreaGuide) clay.primary else clay.textPrimary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live Interactive Auvalys-style Music Card Poster Canvas
        val ratio = project.aspectRatio.width.toFloat() / project.aspectRatio.height.toFloat()
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .border(BorderStroke(1.dp, clay.border), RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center
        ) {
            val canvasWidth = maxWidth
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio.coerceIn(0.55f, 1.8f))
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        when (project.backgroundMode) {
                            PosterBackgroundMode.SOLID -> Brush.linearGradient(
                                listOf(Color(project.primaryColorArgb), Color(project.primaryColorArgb))
                            )
                            else -> Brush.linearGradient(
                                listOf(Color(project.primaryColorArgb), Color(project.secondaryColorArgb))
                            )
                        }
                    )
                    .testTag("poster_canvas_preview")
            ) {
                // Backdrop art / photo
                if ((project.backgroundMode == PosterBackgroundMode.BLUR_ART || project.backgroundMode == PosterBackgroundMode.GLASS) &&
                    !project.artworkUrl.isNullOrBlank()
                ) {
                    AsyncImage(
                        model = project.artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(24.dp)
                            .alpha(0.70f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f))
                    )
                } else if (project.backgroundMode == PosterBackgroundMode.PHOTO && !project.photoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = project.photoUri,
                        contentDescription = "Foto latar poster",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.85f)
                    )
                }

                // Floating Auvalys-style Music Card Shell inside canvas
                val cardShape = RoundedCornerShape(project.cardCornerRadiusDp.dp)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                        .shadow(
                            elevation = (project.cardShadowIntensity * 22).dp,
                            shape = cardShape,
                            clip = false
                        )
                        .clip(cardShape)
                        .background(
                            when (project.backgroundMode) {
                                PosterBackgroundMode.GLASS -> Color.White.copy(alpha = 0.22f)
                                PosterBackgroundMode.BLUR_ART -> Color(0xFF101C1E).copy(alpha = 0.34f)
                                else -> Color.White.copy(alpha = 0.16f)
                            }
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.18f))
                            ),
                            shape = cardShape
                        )
                )

                // Story safe area guide overlay (preview only)
                if (project.showSafeAreaGuide) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 42.dp)
                            .border(1.5.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    )
                }

                // Interactive Layers
                project.layers.filter { it.visible }.sortedBy { it.zIndex }.forEach { layer ->
                    val isSelected = layer.id == selectedLayerId
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                        val xPx = (layer.xFraction * wPx).roundToInt()
                        val yPx = (layer.yFraction * hPx).roundToInt()

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(xPx - (wPx * 0.36f).roundToInt(), yPx - 44) }
                                .width(canvasWidth * 0.72f)
                                .graphicsLayer {
                                    scaleX = layer.scale
                                    scaleY = layer.scale
                                    rotationZ = layer.rotationDeg
                                    alpha = layer.alpha
                                }
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.dp,
                                    color = if (isSelected) Color.White else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .pointerInput(layer.id, wPx, hPx) {
                                    detectDragGestures(
                                        onDragStart = { onSelectLayer(layer.id) }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        onUpdateLayer(layer.id) { current ->
                                            current.copy(
                                                xFraction = (current.xFraction + dragAmount.x / wPx).coerceIn(0.08f, 0.92f),
                                                yFraction = (current.yFraction + dragAmount.y / hPx).coerceIn(0.08f, 0.92f)
                                            )
                                        }
                                    }
                                }
                                .clickable { onSelectLayer(layer.id) }
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when (layer.type) {
                                PosterLayerType.ARTWORK -> {
                                    if (project.removeBgActive && !project.cutoutPhotoUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = project.cutoutPhotoUri,
                                            contentDescription = "Subjek tanpa latar",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(118.dp)
                                        )
                                    } else {
                                        TrackArtwork(
                                            artworkUrl = layer.content.ifBlank { project.artworkUrl },
                                            contentDescription = "Cover poster",
                                            size = 112.dp,
                                            cornerRadius = (project.cardCornerRadiusDp * 0.65f).dp
                                        )
                                    }
                                }

                                PosterLayerType.PLAYBACK_BAR -> {
                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.35f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.45f)
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF28D6CD))
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("01:18", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, fontFamily = activeFontFamily)
                                            Text("03:24", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, fontFamily = activeFontFamily)
                                        }
                                    }
                                }

                                PosterLayerType.TEXT, PosterLayerType.LYRIC_QUOTE, PosterLayerType.BRAND_WATERMARK -> {
                                    Text(
                                        text = layer.content,
                                        color = Color(layer.colorArgb),
                                        fontSize = layer.fontSizeSp.sp,
                                        fontFamily = activeFontFamily,
                                        fontWeight = if (layer.type == PosterLayerType.TEXT || layer.type == PosterLayerType.LYRIC_QUOTE) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = if (layer.type == PosterLayerType.BRAND_WATERMARK) TextAlign.Center else activeTextAlign,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Auvalys Multi-Song Card Stack (up to 5 song cards inside poster)
                if (project.secondaryTracks.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 36.dp, start = 34.dp, end = 34.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        project.secondaryTracks.take(5).forEach { sec ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.28f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                TrackArtwork(
                                    artworkUrl = sec.artworkUrl,
                                    contentDescription = sec.title,
                                    size = 24.dp,
                                    cornerRadius = 6.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sec.title,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = activeFontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = sec.artistName,
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontSize = 9.sp,
                                        fontFamily = activeFontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Composition Presets (Playback Card, Focus, Lyrics)
        SectionHeader(title = "Preset Komposisi Kartu")
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PosterCompositionPreset.entries) { preset ->
                ClayChip(
                    label = preset.label,
                    selected = project.compositionPreset == preset,
                    onClick = { onSelectPreset(preset) },
                    modifier = Modifier.testTag("poster_preset_${preset.name.lowercase()}")
                )
            }
        }

        // Track Picker (1 primary + multi-track pills)
        if (availableTracks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            SectionHeader(title = "Pilih Lagu (${availableTracks.size})")
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableTracks.take(10), key = { "pt_${it.id}" }) { track ->
                    val isPrimary = project.trackTitle == track.title
                    val isSecondary = project.secondaryTracks.any { it.id == track.id }
                    ClayChip(
                        label = track.title.take(18),
                        selected = isPrimary || isSecondary,
                        leadingIcon = Icons.Rounded.MusicNote,
                        onClick = {
                            if (isPrimary) {
                                // already active
                            } else if (project.trackTitle == "Midnight Turquoise") {
                                onSelectTrackForPoster(track)
                            } else {
                                onSelectTrackForPoster(track)
                            }
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tambah kartu lagu pendukung (${project.secondaryTracks.size}/5):",
                style = MaterialTheme.typography.bodySmall,
                color = clay.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableTracks.take(10), key = { "sec_${it.id}" }) { track ->
                    val added = project.secondaryTracks.any { it.id == track.id }
                    ClayChip(
                        label = (if (added) "✓ " else "+ ") + track.title.take(15),
                        selected = added,
                        onClick = { onToggleSecondaryTrack(track) }
                    )
                }
            }
        }

        val lyricLines = remember(activeLyrics) {
            if (activeLyrics == null) emptyList()
            else if (activeLyrics.isSynced && activeLyrics.lines.isNotEmpty()) activeLyrics.lines.map { it.text }
            else activeLyrics.plainLyrics.lines().filter { it.isNotBlank() }
        }
        if (lyricLines.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            SectionHeader(title = "Ambil Baris Lirik")
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(lyricLines.take(25)) { line ->
                    ClayChip(
                        label = line.take(32),
                        selected = project.layers.any { it.type == PosterLayerType.LYRIC_QUOTE && it.content.contains(line) },
                        leadingIcon = Icons.Rounded.Lyrics,
                        onClick = { onPickLyricQuote(line) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Aspect Ratio & Background Modes (Glass, Solid, Blur/Matte, Gradient, Photo)
        SectionHeader(title = "Rasio & Latar")
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AspectRatioPreset.entries) { preset ->
                ClayChip(
                    label = preset.label,
                    selected = project.aspectRatio == preset,
                    onClick = { onSelectAspectRatio(preset) },
                    modifier = Modifier.testTag("poster_ratio_${preset.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PosterBackgroundMode.entries) { mode ->
                ClayChip(
                    label = mode.label,
                    selected = project.backgroundMode == mode,
                    onClick = {
                        if (mode == PosterBackgroundMode.PHOTO) {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } else {
                            onSelectBackgroundMode(mode)
                        }
                    }
                )
            }
            item {
                ClayChip(
                    label = "Foto Galeri",
                    selected = false,
                    leadingIcon = Icons.Rounded.PhotoLibrary,
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }
            item {
                ClayChip(
                    label = if (isRemovingBg) "Memproses..." else "Hapus Background",
                    selected = project.removeBgActive,
                    leadingIcon = Icons.Rounded.AutoFixHigh,
                    onClick = {
                        if (project.removeBgActive) onClearCutout() else onRemoveBackground()
                    },
                    modifier = Modifier.testTag("poster_remove_bg_chip")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(PosterPalettes) { (label, pair) ->
                val (p, s) = pair
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(Color(p), Color(s))))
                            .border(
                                width = if (project.primaryColorArgb == p) 2.5.dp else 1.dp,
                                color = if (project.primaryColorArgb == p) clay.textPrimary else clay.border,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectPalette(p, s) }
                    )
                    Text(label, style = MaterialTheme.typography.labelSmall, color = clay.textSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Card Style & Typography Controls (Corner Radius, Shadow, Font, Alignment)
        ClayCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gaya Kartu & Tipografi", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PosterFontChoice.entries.forEach { font ->
                        ClayChip(
                            label = font.label,
                            selected = project.fontChoice == font,
                            onClick = { onSelectFontChoice(font) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PosterTextAlignment.entries.forEach { align ->
                        ClayChip(
                            label = align.label,
                            selected = project.textAlignment == align,
                            onClick = { onSelectTextAlignment(align) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text("Kelengkungan Kartu (${project.cardCornerRadiusDp.roundToInt()} dp)", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                Slider(
                    value = project.cardCornerRadiusDp,
                    valueRange = 8f..42f,
                    onValueChange = onChangeCardCornerRadius
                )
                Text("Kedalaman Bayangan (${(project.cardShadowIntensity * 100).roundToInt()}%)", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                Slider(
                    value = project.cardShadowIntensity,
                    valueRange = 0f..1f,
                    onValueChange = onChangeCardShadow
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Add Text Layer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newTextInput,
                onValueChange = { newTextInput = it },
                label = { Text("Tambah teks / kutipan") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            ClayButton(
                text = "Tambah",
                icon = Icons.Rounded.Add,
                enabled = newTextInput.isNotBlank(),
                onClick = {
                    onAddTextLayer(newTextInput)
                    newTextInput = ""
                }
            )
        }

        // Layer Inspector
        if (selectedLayer != null) {
            Spacer(modifier = Modifier.height(12.dp))
            ClayCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Layer: ${selectedLayer.type.name}", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                        Row {
                            IconButton(onClick = onBringForward) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Majukan layer")
                            }
                            IconButton(onClick = onSendBackward) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Mundurkan layer")
                            }
                            IconButton(onClick = onDeleteLayer) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus layer")
                            }
                        }
                    }

                    if (selectedLayer.type != PosterLayerType.ARTWORK && selectedLayer.type != PosterLayerType.PLAYBACK_BAR) {
                        OutlinedTextField(
                            value = selectedLayer.content,
                            onValueChange = { updated ->
                                onUpdateLayer(selectedLayer.id) { it.copy(content = updated) }
                            },
                            label = { Text("Isi Teks") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text("Ukuran (${String.format("%.1fx", selectedLayer.scale)})", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                    Slider(
                        value = selectedLayer.scale,
                        valueRange = 0.5f..2.2f,
                        onValueChange = { s -> onUpdateLayer(selectedLayer.id) { it.copy(scale = s) } }
                    )

                    Text("Rotasi (${selectedLayer.rotationDeg.roundToInt()}°)", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                    Slider(
                        value = selectedLayer.rotationDeg,
                        valueRange = -45f..45f,
                        onValueChange = { r -> onUpdateLayer(selectedLayer.id) { it.copy(rotationDeg = r) } }
                    )

                    Text("Opasitas (${(selectedLayer.alpha * 100).roundToInt()}%)", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                    Slider(
                        value = selectedLayer.alpha,
                        valueRange = 0.2f..1f,
                        onValueChange = { a -> onUpdateLayer(selectedLayer.id) { it.copy(alpha = a) } }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayButton(
                    text = if (isExporting) "Menyimpan..." else "Simpan PNG",
                    icon = Icons.Rounded.Save,
                    enabled = !isExporting,
                    onClick = onExportPng,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_poster_png_button")
                )
                ClayButton(
                    text = "Simpan JPG",
                    isSecondary = true,
                    enabled = !isExporting,
                    onClick = onExportJpg,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_poster_jpg_button")
                )
            }
            ClayButton(
                text = if (isExporting) "Merender Video..." else "Ekspor Video Animasi (MP4)",
                icon = Icons.Rounded.VideoFile,
                isSecondary = true,
                enabled = !isExporting,
                onClick = onExportVideoMp4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_poster_mp4_button")
            )
            if (isExporting) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.CenterHorizontally),
                    color = clay.primary
                )
            }
        }
    }
}
