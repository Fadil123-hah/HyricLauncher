package com.dilzx.hyrify.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dilzx.hyrify.data.model.LyricsResponse
import com.dilzx.hyrify.data.model.Track
import com.dilzx.hyrify.media.EqualizerState
import com.dilzx.hyrify.media.PlaybackUiState
import com.dilzx.hyrify.media.RepeatMode
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.HyrifyPrimaryDark
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.clayPill
import com.dilzx.hyrify.ui.theme.claySurface

private fun formatMs(ms: Long): String {
    val sec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(sec / 60, sec % 60)
}

@Composable
fun PlayerSheet(
    playback: PlaybackUiState,
    eqState: EqualizerState,
    lyrics: LyricsResponse?,
    isLiked: Boolean,
    onClose: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectQueueItem: (Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onApplyEqPreset: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenBeatStudio: () -> Unit,
    onOpenPosterStudio: () -> Unit
) {
    val p = LocalClayPalette.current
    val track = playback.currentTrack ?: return
    var panelMode by remember { mutableStateOf("cover") } // cover | lyrics | queue
    var showSleepDialog by remember { mutableStateOf(false) }
    var showEqDialog by remember { mutableStateOf(false) }

    val activeLyricIndex = remember(playback.positionMs, lyrics) {
        val lines = lyrics?.lines ?: return@remember -1
        lines.indexOfLast { it.timeMs <= playback.positionMs }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(p.surfaceSecondary, p.bg)))
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Tutup", tint = p.text, modifier = Modifier.size(30.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Sedang Diputar", style = MaterialTheme.typography.titleSmall, color = p.textSecondary)
                if (playback.sleepTimerRemainingSec > 0) {
                    val m = playback.sleepTimerRemainingSec / 60
                    val s = playback.sleepTimerRemainingSec % 60
                    Text("Sleep %d:%02d".format(m, s), style = MaterialTheme.typography.labelSmall, color = HyrifyPrimary)
                }
            }
            Row {
                IconButton(onClick = { panelMode = if (panelMode == "queue") "cover" else "queue" }) {
                    Icon(
                        Icons.Rounded.QueueMusic,
                        contentDescription = "Antrean",
                        tint = if (panelMode == "queue") HyrifyPrimary else p.text
                    )
                }
                IconButton(onClick = { panelMode = if (panelMode == "lyrics") "cover" else "lyrics" }) {
                    Icon(
                        Icons.Rounded.Lyrics,
                        contentDescription = "Lirik",
                        tint = if (panelMode == "lyrics") HyrifyPrimary else p.text
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Main Area: Cover / Synced Lyrics / Queue
        when (panelMode) {
            "lyrics" -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .claySurface(cornerRadius = 24.dp)
                    .padding(18.dp)
            ) {
                when {
                    lyrics == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = HyrifyPrimary)
                    }
                    lyrics.synced && lyrics.lines.isNotEmpty() -> LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(lyrics.lines) { idx, line ->
                            val isActive = idx == activeLyricIndex
                            Text(
                                text = line.text,
                                style = if (isActive) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                else MaterialTheme.typography.bodyMedium,
                                color = if (isActive) HyrifyPrimary else p.textSecondary,
                                textAlign = TextAlign.Start,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSeek(line.timeMs) }
                            )
                        }
                    }
                    !lyrics.plainLyrics.isNullOrBlank() -> LazyColumn {
                        item {
                            Text(lyrics.plainLyrics, style = MaterialTheme.typography.bodyMedium, color = p.text)
                        }
                    }
                    else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Lirik belum tersedia untuk lagu ini.", color = p.textSecondary)
                    }
                }
            }

            "queue" -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .claySurface(cornerRadius = 24.dp)
                    .padding(14.dp)
            ) {
                if (playback.queue.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Antrean masih kosong.", color = p.textSecondary)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(playback.queue) { idx, qTrack ->
                            val isCurrent = idx == playback.currentIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isCurrent) HyrifyPrimary.copy(alpha = 0.14f) else Color.Transparent)
                                    .clickable { onSelectQueueItem(idx) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        qTrack.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isCurrent) HyrifyPrimary else p.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        qTrack.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!isCurrent) {
                                    IconButton(onClick = { onRemoveQueueItem(idx) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Hapus", tint = p.textSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(1f)
                        .claySurface(cornerRadius = 28.dp, elevation = 16.dp)
                        .padding(10.dp)
                ) {
                    AsyncImage(
                        model = track.thumbnail,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(22.dp))
                    )
                }
                Spacer(Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(16.dp))

        // Track title & Like
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (track.source == "local") "${track.artist} • Offline" else track.artist,
                    style = MaterialTheme.typography.titleSmall,
                    color = HyrifyPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onOpenArtist(track.artist) }
                )
            }
            IconButton(onClick = onToggleLike) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Suka",
                    tint = if (isLiked) HyrifyPrimary else p.textSecondary
                )
            }
        }

        // Seek bar
        val duration = playback.durationMs.coerceAtLeast(1L)
        Slider(
            value = (playback.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
            onValueChange = { frac -> onSeek((frac * duration).toLong()) },
            colors = SliderDefaults.colors(
                thumbColor = HyrifyPrimary,
                activeTrackColor = HyrifyPrimary,
                inactiveTrackColor = p.divider
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(playback.positionMs), style = MaterialTheme.typography.labelSmall, color = p.textSecondary)
            Text(formatMs(playback.durationMs), style = MaterialTheme.typography.labelSmall, color = p.textSecondary)
        }

        // Main transport controls (Shuffle, Prev, Play/Pause, Next, Repeat)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = "Acak",
                    tint = if (playback.isShuffle) HyrifyPrimary else p.textSecondary
                )
            }
            IconButton(onClick = onSkipPrev) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Sebelumnya", tint = p.text, modifier = Modifier.size(34.dp))
            }
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(HyrifyPrimary, HyrifyPrimaryDark)))
                    .clickable { onTogglePlay() },
                contentAlignment = Alignment.Center
            ) {
                if (playback.isBuffering) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                } else {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
            IconButton(onClick = onSkipNext) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Berikutnya", tint = p.text, modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = onCycleRepeat) {
                Icon(
                    imageVector = if (playback.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Ulang",
                    tint = if (playback.repeatMode != RepeatMode.OFF) HyrifyPrimary else p.textSecondary
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Quick Tools: Sleep Timer, Equalizer, Beat Studio, Poster Studio
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolChip(icon = Icons.Rounded.Timer, label = "Timer", active = playback.sleepTimerRemainingSec > 0, modifier = Modifier.weight(1f)) {
                showSleepDialog = true
            }
            ToolChip(icon = Icons.Rounded.Tune, label = "EQ", active = eqState.enabled, modifier = Modifier.weight(1f)) {
                showEqDialog = true
            }
            ToolChip(icon = Icons.Rounded.GraphicEq, label = "Beat", active = false, modifier = Modifier.weight(1f)) {
                onOpenBeatStudio()
            }
            ToolChip(icon = Icons.Rounded.Image, label = "Poster", active = false, modifier = Modifier.weight(1f)) {
                onOpenPosterStudio()
            }
        }
    }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = p.surface,
            title = { Text("Sleep Timer", color = p.text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Hentikan musik otomatis dengan fade-out halus:", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 45, 60).forEach { min ->
                            Box(
                                modifier = Modifier
                                    .clayPill(isSelected = false)
                                    .clickable {
                                        onStartSleepTimer(min)
                                        showSleepDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("${min}m", style = MaterialTheme.typography.labelMedium, color = p.text)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (playback.sleepTimerRemainingSec > 0) {
                    TextButton(onClick = { onCancelSleepTimer(); showSleepDialog = false }) {
                        Text("Batalkan Timer", color = HyrifyPrimary)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text("Tutup", color = p.textSecondary) }
            }
        )
    }

    if (showEqDialog) {
        AlertDialog(
            onDismissRequest = { showEqDialog = false },
            containerColor = p.surface,
            title = { Text("Equalizer Audio", color = p.text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = eqState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textSecondary
                    )
                    if (eqState.supported) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Flat", "Bass Boost", "Vocal Clear", "Treble Boost").forEach { preset ->
                                Box(
                                    modifier = Modifier
                                        .clayPill(isSelected = eqState.activePreset == preset)
                                        .clickable { onApplyEqPreset(preset) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(preset, style = MaterialTheme.typography.labelSmall, color = if (eqState.activePreset == preset) Color.White else p.text)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEqDialog = false }) { Text("Tutup", color = HyrifyPrimary) }
            }
        )
    }
}

@Composable
private fun ToolChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = LocalClayPalette.current
    Row(
        modifier = modifier
            .claySurface(cornerRadius = 14.dp, elevation = 3.dp)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = if (active) HyrifyPrimary else p.textSecondary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) HyrifyPrimary else p.text)
    }
}
