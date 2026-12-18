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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import com.dilzx.hyrify.media.PlaybackUiState
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.HyrifyPrimaryDark
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.claySurface

private fun formatMs(ms: Long): String {
    val sec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(sec / 60, sec % 60)
}

@Composable
fun PlayerSheet(
    playback: PlaybackUiState,
    lyrics: LyricsResponse?,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenBeatStudio: () -> Unit,
    onOpenPosterStudio: () -> Unit
) {
    val p = LocalClayPalette.current
    val track = playback.currentTrack ?: return
    var showLyrics by remember { mutableStateOf(false) }

    val activeLyricIndex = remember(playback.positionMs, lyrics) {
        val lines = lyrics?.lines ?: return@remember -1
        lines.indexOfLast { it.timeMs <= playback.positionMs }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(p.surfaceSecondary, p.bg))
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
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
            Text("Sedang Diputar", style = MaterialTheme.typography.titleSmall, color = p.textSecondary)
            IconButton(onClick = { showLyrics = !showLyrics }) {
                Icon(
                    Icons.Rounded.Lyrics,
                    contentDescription = "Lirik",
                    tint = if (showLyrics) HyrifyPrimary else p.text
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        if (showLyrics) {
            Box(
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
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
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

        Spacer(Modifier.height(22.dp))

        // Track title & artist
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineSmall,
                color = p.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.titleSmall,
                color = HyrifyPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { onOpenArtist(track.artist) }
            )
        }

        Spacer(Modifier.height(14.dp))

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

        Spacer(Modifier.height(10.dp))

        // Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            IconButton(onClick = { onSeek((playback.positionMs - 10_000L).coerceAtLeast(0L)) }) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Mundur 10d", tint = p.text, modifier = Modifier.size(34.dp))
            }

            Box(
                modifier = Modifier
                    .size(72.dp)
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

            IconButton(onClick = { onSeek((playback.positionMs + 10_000L).coerceAtMost(duration)) }) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Maju 10d", tint = p.text, modifier = Modifier.size(34.dp))
            }
        }

        Spacer(Modifier.height(18.dp))

        // Studio Quick Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .claySurface(cornerRadius = 16.dp, elevation = 4.dp)
                    .clickable { onOpenBeatStudio() }
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = HyrifyPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Beat Studio", style = MaterialTheme.typography.labelMedium, color = p.text)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .claySurface(cornerRadius = 16.dp, elevation = 4.dp)
                    .clickable { onOpenPosterStudio() }
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = HyrifyPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Poster Studio", style = MaterialTheme.typography.labelMedium, color = p.text)
            }
        }
    }
}
