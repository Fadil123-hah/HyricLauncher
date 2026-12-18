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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dilzx.hyrify.data.model.ForYouSection
import com.dilzx.hyrify.data.model.Track
import com.dilzx.hyrify.ui.components.MiniEqualizerBars
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.HyrifyPrimaryDark
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.clayPill
import com.dilzx.hyrify.ui.theme.clayShimmer
import com.dilzx.hyrify.ui.theme.claySurface
import java.util.Calendar

private val MixBadgeColors = listOf(
    Color(0xFF20B8B0), // turquoise
    Color(0xFFF2A93B), // amber
    Color(0xFF4C8BF5), // blue
    Color(0xFFE05D7B)  // rose
)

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
            in 4..10 -> "Good morning"
            in 11..14 -> "Good afternoon"
            in 15..18 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        HyrifyPrimary.copy(alpha = if (p.isDark) 0.14f else 0.08f),
                        p.bg,
                        p.bg
                    )
                )
            ),
        contentPadding = PaddingValues(top = 16.dp, bottom = 190.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header matching approved msh-top
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clayPill(isSelected = true),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (userName?.take(2) ?: "HY").uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!userName.isNullOrBlank()) {
                        Text(userName, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    }
                }
                ClayHeaderIcon(Icons.Rounded.Notifications, "Notifikasi", onRefresh)
                Spacer(Modifier.width(8.dp))
                ClayHeaderIcon(Icons.Rounded.History, "Riwayat", onRefresh)
                Spacer(Modifier.width(8.dp))
                ClayHeaderIcon(Icons.Rounded.Settings, "Pengaturan", onOpenSettings)
            }
        }

        // Tactile Clay filter chips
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
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) Color.White else p.text
                        )
                    }
                }
            }
        }

        if (isLoading && trending.isEmpty() && sections.isEmpty()) {
            // Shimmer Clay Skeletons (PRD §18)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    repeat(3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f).height(62.dp).clayShimmer(16.dp))
                            Box(Modifier.weight(1f).height(62.dp).clayShimmer(16.dp))
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    repeat(2) {
                        Box(Modifier.width(160.dp).height(200.dp).clayShimmer(22.dp))
                    }
                }
            }
        } else if (errorMessage != null && trending.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .claySurface(cornerRadius = 24.dp)
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = HyrifyPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("Coba lagi", color = HyrifyPrimary)
                    }
                }
            }
        } else {
            // 2x3 puffy pillow Recently Played grid (msh-recent)
            item {
                val quickTiles = trending.take(5)
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val pairs = buildList<Track?> {
                        add(null) // Liked Songs clay tile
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
                                            .height(62.dp)
                                            .claySurface(cornerRadius = 18.dp, elevation = 8.dp)
                                            .clickable { trending.firstOrNull()?.let(onPlayTrack) },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(62.dp)
                                                .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(0xFF4CE0D8), HyrifyPrimary, HyrifyPrimaryDark)
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Favorite, contentDescription = "Liked Songs", tint = Color.White, modifier = Modifier.size(24.dp))
                                        }
                                        Text(
                                            text = "Liked Songs",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                                            .height(62.dp)
                                            .claySurface(cornerRadius = 18.dp, elevation = if (isCurrent) 12.dp else 7.dp)
                                            .clickable { onPlayTrack(item) },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = item.thumbnail,
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(62.dp)
                                                .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                                                .background(p.surfaceSecondary)
                                        )
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isCurrent) HyrifyPrimary else p.text,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 10.dp)
                                        )
                                        if (isCurrent) {
                                            MiniEqualizerBars(isPlaying = true, modifier = Modifier.padding(end = 10.dp))
                                        }
                                    }
                                }
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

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
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = p.text
                        )
                        Text(
                            text = "Show all",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = HyrifyPrimary
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(sec.tracks) { idx, track ->
                            val badgeColor = MixBadgeColors[idx % MixBadgeColors.size]
                            Column(
                                modifier = Modifier
                                    .width(164.dp)
                                    .claySurface(cornerRadius = 22.dp, elevation = 10.dp)
                                    .clickable { onPlayTrack(track) }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(144.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(p.surfaceSecondary)
                                ) {
                                    AsyncImage(
                                        model = track.thumbnail,
                                        contentDescription = track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    // Colored corner label matching approved v2 mockup (msh-cover-label)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(badgeColor.copy(alpha = 0.90f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = if (sec.id == "made_for_you") "Mix ${idx + 1}" else track.duration,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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

@Composable
private fun ClayHeaderIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val p = LocalClayPalette.current
    Box(
        modifier = Modifier
            .size(38.dp)
            .claySurface(cornerRadius = 14.dp, elevation = 5.dp)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = p.text, modifier = Modifier.size(19.dp))
    }
}
