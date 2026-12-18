package com.dilzx.hyrify.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dilzx.hyrify.data.model.ArtistProfile
import com.dilzx.hyrify.data.model.Track
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.clayPill
import com.dilzx.hyrify.ui.theme.claySurface

/**
 * Artist detail screen adapted from the approved mpf-app HTML layout.
 */
@Composable
fun ArtistDetailScreen(
    artist: ArtistProfile?,
    isLoading: Boolean,
    onBack: () -> Unit,
    onPlayTrack: (Track) -> Unit
) {
    val p = LocalClayPalette.current
    var activeTab by remember { mutableStateOf("Tracks") }
    var isFollowing by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
    ) {
        if (isLoading || artist == null) {
            Column(Modifier.fillMaxSize()) {
                IconButton(onClick = onBack, modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = p.text)
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (isLoading) CircularProgressIndicator(color = HyrifyPrimary)
                    else Text("Data artis belum tersedia.", color = p.textSecondary)
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 180.dp)
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                    AsyncImage(
                        model = artist.banner,
                        contentDescription = artist.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.25f), p.bg)
                                )
                            )
                    )
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .padding(12.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-38).dp)
                        .padding(horizontal = 16.dp)
                ) {
                    AsyncImage(
                        model = artist.avatar,
                        contentDescription = artist.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .border(3.dp, p.bg, CircleShape)
                            .background(p.surfaceSecondary)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(artist.name, style = MaterialTheme.typography.displaySmall, color = p.text)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = HyrifyPrimary, modifier = Modifier.size(20.dp))
                    }
                    Text("${artist.genre} • ${artist.trackCount} lagu tersedia", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    Spacer(Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { isFollowing = !isFollowing },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowing) p.surfaceSecondary else HyrifyPrimary,
                                contentColor = if (isFollowing) p.text else Color.White
                            ),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(if (isFollowing) "Mengikuti" else "Ikuti")
                        }
                        Button(
                            onClick = { artist.tracks.shuffled().firstOrNull()?.let(onPlayTrack) },
                            colors = ButtonDefaults.buttonColors(containerColor = p.surfaceSecondary, contentColor = p.text),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Acak")
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Tracks", "Albums", "About").forEach { tab ->
                            Box(
                                modifier = Modifier
                                    .clayPill(isSelected = tab == activeTab)
                                    .clickable { activeTab = tab }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(tab, style = MaterialTheme.typography.labelMedium, color = if (tab == activeTab) Color.White else p.text)
                            }
                        }
                    }
                }
            }

            if (activeTab == "Tracks") {
                itemsIndexed(artist.tracks) { index, track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                            .claySurface(cornerRadius = 14.dp, elevation = 3.dp)
                            .clickable { onPlayTrack(track) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.textSecondary,
                            modifier = Modifier.width(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleSmall, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.album, style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(track.duration, style = MaterialTheme.typography.labelSmall, color = p.textSecondary)
                        Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            } else if (activeTab == "Albums") {
                itemsIndexed(artist.albums) { _, album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                            .claySurface(cornerRadius = 14.dp, elevation = 3.dp)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = album.thumbnail,
                            contentDescription = album.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column {
                            Text(album.title, style = MaterialTheme.typography.titleSmall, color = p.text)
                            Text(album.year ?: "Album", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                        }
                    }
                }
            } else {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .claySurface(cornerRadius = 18.dp)
                            .padding(16.dp)
                    ) {
                        Text("Tentang ${artist.name}", style = MaterialTheme.typography.titleMedium, color = p.text)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Artis genre ${artist.genre} dengan ${artist.trackCount} lagu aktif di katalog Hyrify.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textSecondary
                        )
                    }
                }
            }
        }
    }
}
