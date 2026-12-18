package com.dilzx.hyrify.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dilzx.hyrify.data.model.ForYouSection
import com.dilzx.hyrify.data.model.Track
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.HyrifyPrimaryDark
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.clayPill
import com.dilzx.hyrify.ui.theme.claySurface
import java.util.Calendar

@Composable
fun HomeScreen(
    userName: String?,
    sections: List<ForYouSection>,
    trending: List<Track>,
    isLoading: Boolean,
    errorMessage: String?,
    currentTrackId: String?,
    onPlayTrack: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    val p = LocalClayPalette.current
    val chips = listOf("All", "Music", "Chill", "Live")
    var selectedChip by remember { mutableStateOf("All") }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..18 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg),
        contentPadding = PaddingValues(top = 18.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header (msh-top)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(HyrifyPrimary, HyrifyPrimaryDark))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (userName?.take(2) ?: "HY").uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineSmall,
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!userName.isNullOrBlank()) {
                        Text(
                            text = userName,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary
                        )
                    }
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.History, contentDescription = "Riwayat", tint = p.text)
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Notifications, contentDescription = "Terbaru", tint = p.text)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan", tint = p.text)
                }
            }
        }

        // Filter chips (msh-chips)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(chips) { chip ->
                    val isSelected = chip == selectedChip
                    Box(
                        modifier = Modifier
                            .clayPill(isSelected)
                            .clickable { selectedChip = chip }
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) Color.White else p.text
                        )
                    }
                }
            }
        }

        if (isLoading && trending.isEmpty() && sections.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = HyrifyPrimary)
                }
            }
        } else if (errorMessage != null && trending.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .claySurface(cornerRadius = 20.dp)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = HyrifyPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("Coba lagi", color = HyrifyPrimary)
                    }
                }
            }
        } else {
            // 2x3 quick recent tiles (msh-recent)
            item {
                val quickTiles = trending.take(5)
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pair into rows of 2, including Liked Songs clay tile
                    val pairs = buildList<Track?> {
                        add(null) // Liked Songs placeholder tile
                        addAll(quickTiles)
                    }.chunked(2)

                    pairs.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { item ->
                                if (item == null) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(58.dp)
                                            .claySurface(cornerRadius = 14.dp, elevation = 5.dp)
                                            .clickable { trending.firstOrNull()?.let(onPlayTrack) },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(HyrifyPrimary, HyrifyPrimaryDark)
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Favorite,
                                                contentDescription = "Liked Songs",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Text(
                                            text = "Liked Songs",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = p.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        )
                                    }
                                } else {
                                    val isCurrent = item.id == currentTrackId
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(58.dp)
                                            .claySurface(
                                                cornerRadius = 14.dp,
                                                elevation = if (isCurrent) 8.dp else 5.dp
                                            )
                                            .clickable { onPlayTrack(item) },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = item.thumbnail,
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(58.dp)
                                                .background(p.surfaceSecondary)
                                        )
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isCurrent) HyrifyPrimary else p.text,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        )
                                    }
                                }
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Dynamic sections ("Made for you", "Chill Mix", "Live and loud")
            val visibleSections = sections.filter {
                selectedChip == "All" ||
                    it.title.contains(selectedChip, ignoreCase = true) ||
                    selectedChip == "Music"
            }

            items(visibleSections) { sec ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sec.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = p.text
                        )
                        Text(
                            text = "Lihat semua",
                            style = MaterialTheme.typography.labelMedium,
                            color = HyrifyPrimary
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(sec.tracks) { track ->
                            Column(
                                modifier = Modifier
                                    .width(152.dp)
                                    .claySurface(cornerRadius = 18.dp, elevation = 6.dp)
                                    .clickable { onPlayTrack(track) }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AsyncImage(
                                    model = track.thumbnail,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(132.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(p.surfaceSecondary)
                                )
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { onOpenArtist(track.artist) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
