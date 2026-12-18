package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.BeatProject
import com.example.domain.model.BeatSensitivity
import com.example.domain.model.Track
import com.example.ui.theme.ClayButton
import com.example.ui.theme.ClayCard
import com.example.ui.theme.ClayChip
import com.example.ui.theme.ClayIconButton
import com.example.ui.theme.HyrifyEmptyState
import com.example.ui.theme.LocalHyrifyClayPalette
import com.example.ui.theme.hyrifyAtmosphericBackdrop

@Composable
fun BeatStudioScreen(
    project: BeatProject,
    isAnalyzing: Boolean,
    zoom: Float,
    downloadedTracks: List<Track>,
    localTracks: List<Track>,
    onBack: () -> Unit,
    onAnalyzeAudio: (uri: String, title: String, durationMs: Long) -> Unit,
    onSelectSensitivity: (BeatSensitivity) -> Unit,
    onSetCropRange: (Long, Long) -> Unit,
    onToggleSnap: () -> Unit,
    onZoomChange: (Float) -> Unit,
    onAddManualMarker: (Long) -> Unit,
    onShiftMarker: (String, Long) -> Unit,
    onDeleteMarker: (String) -> Unit,
    onBuildXml: () -> String,
    onBuildCsv: () -> String,
    onBuildJson: () -> String,
    onExportToast: (String) -> Unit,
    activeTrack: Track? = null,
    suggestedTracks: List<Track> = emptyList(),
    onAnalyzeTrack: (Track) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val clay = LocalHyrifyClayPalette.current
    val context = LocalContext.current
    var pendingExportText by remember { mutableStateOf("") }
    var autoTriggeredForId by remember { mutableStateOf<String?>(null) }

    val quickTracks = remember(activeTrack, suggestedTracks, downloadedTracks, localTracks) {
        (listOfNotNull(activeTrack) + suggestedTracks + downloadedTracks + localTracks)
            .distinctBy { it.id }
            .take(10)
    }

    LaunchedEffect(activeTrack?.id, quickTracks.firstOrNull()?.id) {
        val target = activeTrack ?: quickTracks.firstOrNull()
        if (target != null &&
            project.markers.isEmpty() &&
            !isAnalyzing &&
            project.sourceUri.isNullOrBlank() &&
            autoTriggeredForId != target.id
        ) {
            autoTriggeredForId = target.id
            onAnalyzeTrack(target)
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onAnalyzeAudio(uri.toString(), uri.lastPathSegment ?: "Audio Terpilih", 60_000L)
        }
    }

    val saveFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        if (uri != null && pendingExportText.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pendingExportText.toByteArray())
                }
            }
            onExportToast("File proyek / marker berhasil diekspor")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .testTag("beat_studio_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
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
                        Text("Beat Studio", style = MaterialTheme.typography.titleLarge)
                        Text("Deteksi Beat & Ekspor XML Alight Motion", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                    }
                }
            }
        }

        item {
            ClayCard(cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val retrackTarget = activeTrack ?: quickTracks.firstOrNull()
                        ClayButton(
                            text = if (isAnalyzing) "Melacak Beat..." else "Auto-Track Beat",
                            icon = Icons.Rounded.AutoFixHigh,
                            enabled = !isAnalyzing && (retrackTarget != null || !project.sourceUri.isNullOrBlank()),
                            onClick = {
                                if (!project.sourceUri.isNullOrBlank()) {
                                    onAnalyzeAudio(project.sourceUri, project.trackTitle, project.totalDurationMs)
                                } else if (retrackTarget != null) {
                                    onAnalyzeTrack(retrackTarget)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("beat_auto_track_button")
                        )
                        ClayButton(
                            text = "File Audio",
                            icon = Icons.Rounded.AudioFile,
                            isSecondary = true,
                            onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("beat_pick_audio_button")
                        )
                    }

                    if (quickTracks.isNotEmpty()) {
                        Text("Lacak Otomatis dari Lagu Aktif / Online / Offline:", style = MaterialTheme.typography.labelMedium, color = clay.textSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickTracks, key = { "bt_${it.id}" }) { track ->
                                val selected = project.trackTitle == track.title
                                ClayChip(
                                    label = track.title.take(18),
                                    selected = selected,
                                    onClick = { onAnalyzeTrack(track) }
                                )
                            }
                        }
                    }

                    if (isAnalyzing) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = clay.primary)
                        Text("Mendekode audio PCM & melacak ketukan beat otomatis...", style = MaterialTheme.typography.bodySmall, color = clay.primary)
                    }
                }
            }
        }

        item {
            ClayCard(cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = project.trackTitle.ifBlank { "Belum ada audio" },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (project.estimatedBpm > 0) "${project.estimatedBpm} BPM • ${project.markers.size} beat" else "${project.markers.size} marker",
                            style = MaterialTheme.typography.labelLarge,
                            color = clay.primary
                        )
                    }

                    // Interactive Waveform & Marker Timeline
                    val startMs = project.cropStartMs
                    val spanMs = (project.cropEndMs - project.cropStartMs).coerceAtLeast(2000L)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(clay.surfaceSecondary)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Canvas(
                            modifier = Modifier
                                .width((320 * zoom).dp)
                                .height(148.dp)
                                .pointerInput(startMs, spanMs) {
                                    detectTapGestures { offset ->
                                        val ratio = (offset.x / size.width).coerceIn(0f, 1f)
                                        val tapMs = startMs + (ratio * spanMs).toLong()
                                        onAddManualMarker(tapMs)
                                    }
                                }
                        ) {
                            val samples = if (project.waveformSamples.isEmpty()) {
                                List(60) { 0.25f }
                            } else project.waveformSamples

                            val barStep = size.width / samples.size.coerceAtLeast(1)
                            val midY = size.height / 2f
                            samples.forEachIndexed { idx, amp ->
                                val x = idx * barStep + barStep / 2f
                                val halfH = (amp * size.height * 0.42f).coerceAtLeast(4f)
                                drawLine(
                                    color = Color(0xFF20B8B0).copy(alpha = 0.55f),
                                    start = Offset(x, midY - halfH),
                                    end = Offset(x, midY + halfH),
                                    strokeWidth = (barStep * 0.55f).coerceIn(2f, 8f),
                                    cap = StrokeCap.Round
                                )
                            }

                            // Draw beat markers
                            project.markers.forEach { marker ->
                                val ratio = ((marker.timestampMs - startMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)
                                val mx = ratio * size.width
                                val markerColor = if (marker.isManual) Color(0xFFF59E0B) else Color(0xFF138F8A)
                                drawLine(
                                    color = markerColor,
                                    start = Offset(mx, 0f),
                                    end = Offset(mx, size.height),
                                    strokeWidth = 3.dp.toPx()
                                )
                                drawCircle(
                                    color = markerColor,
                                    radius = 5.dp.toPx(),
                                    center = Offset(mx, 14.dp.toPx())
                                )
                            }
                        }
                    }

                    Text(
                        text = "Ketuk area waveform untuk menambah marker manual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BeatSensitivity.entries.forEach { sens ->
                            ClayChip(
                                label = sens.label,
                                selected = project.sensitivity == sens,
                                onClick = { onSelectSensitivity(sens) }
                            )
                        }
                    }

                    Text("Zoom Timeline (${String.format("%.1fx", zoom)})", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = zoom,
                        valueRange = 1f..4f,
                        onValueChange = onZoomChange
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Snap ke Grid BPM", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = project.snapToGrid, onCheckedChange = { onToggleSnap() })
                    }

                    val totalMax = project.totalDurationMs.coerceAtLeast(30_000L).toFloat()
                    Text(
                        text = "Segmen Analisis: ${formatDurationMs(project.cropStartMs)} - ${formatDurationMs(project.cropEndMs)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = project.cropEndMs.toFloat().coerceAtMost(totalMax),
                        valueRange = 4000f..totalMax,
                        onValueChange = { endVal -> onSetCropRange(project.cropStartMs, endVal.toLong()) }
                    )
                }
            }
        }

        // Export Buttons
        item {
            ClayCard(cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ekspor Marker", style = MaterialTheme.typography.titleMedium)
                    ClayButton(
                        text = "Ekspor XML Alight Motion (.xml)",
                        icon = Icons.Rounded.Download,
                        onClick = {
                            pendingExportText = onBuildXml()
                            saveFileLauncher.launch("hyrify_beats_${System.currentTimeMillis()}.xml")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_am_xml_button")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ClayButton(
                            text = "Ekspor CSV",
                            isSecondary = true,
                            onClick = {
                                pendingExportText = onBuildCsv()
                                saveFileLauncher.launch("hyrify_beats_${System.currentTimeMillis()}.csv")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ClayButton(
                            text = "Ekspor JSON",
                            isSecondary = true,
                            onClick = {
                                pendingExportText = onBuildJson()
                                saveFileLauncher.launch("hyrify_beats_${System.currentTimeMillis()}.json")
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Marker List Editor
        if (project.markers.isEmpty()) {
            item {
                HyrifyEmptyState(
                    title = "Belum Ada Marker Beat",
                    subtitle = "Pilih file audio atau ketuk waveform di atas untuk mulai membuat marker.",
                    icon = Icons.Rounded.GraphicEq,
                    actionLabel = "Tambah Marker 0:01",
                    onAction = { onAddManualMarker(1000L) }
                )
            }
        } else {
            item { SectionHeader(title = "Daftar Marker (${project.markers.size})") }
            items(project.markers, key = { it.id }) { marker ->
                ClayCard(cornerRadius = 18.dp, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${marker.label} • ${marker.timestampMs} ms", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (marker.isManual) "Manual" else "Otomatis (kekuatan ${(marker.strength * 100).toInt()}%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textSecondary
                            )
                        }
                        ClayChip(
                            label = "-50ms",
                            selected = false,
                            onClick = { onShiftMarker(marker.id, -50L) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        ClayChip(
                            label = "+50ms",
                            selected = false,
                            onClick = { onShiftMarker(marker.id, 50L) }
                        )
                        IconButton(onClick = { onDeleteMarker(marker.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus marker")
                        }
                    }
                }
            }
        }
    }
}
