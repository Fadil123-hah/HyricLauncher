package com.dilzx.hyrify.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dilzx.hyrify.data.model.PlaylistItem
import com.dilzx.hyrify.data.model.Track
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.clayPill
import com.dilzx.hyrify.ui.theme.claySurface

@Composable
fun LibraryScreen(
    likedTracks: List<Track>,
    localDeviceTracks: List<Track>,
    playlists: List<PlaylistItem>,
    onScanLocalMusic: () -> Unit,
    onPlayTrackFromList: (Track, List<Track>) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onOpenBeatStudio: () -> Unit,
    onOpenPosterStudio: () -> Unit
) {
    val p = LocalClayPalette.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var sectionTab by remember { mutableStateOf("Playlists") }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onScanLocalMusic()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library", style = MaterialTheme.typography.headlineSmall, color = p.text)
                IconButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Buat playlist", tint = HyrifyPrimary)
                }
            }
        }

        // Studio shortcuts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .claySurface(cornerRadius = 18.dp)
                        .clickable { onOpenBeatStudio() }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = HyrifyPrimary, modifier = Modifier.size(26.dp))
                    Text("Beat Studio", style = MaterialTheme.typography.titleSmall, color = p.text)
                    Text("Export XML AM", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .claySurface(cornerRadius = 18.dp)
                        .clickable { onOpenPosterStudio() }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, tint = HyrifyPrimary, modifier = Modifier.size(26.dp))
                    Text("Poster Studio", style = MaterialTheme.typography.titleSmall, color = p.text)
                    Text("Simpan PNG", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                }
            }
        }

        // Filter pills
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Playlists", "Liked (${likedTracks.size})", "Lokal (${localDeviceTracks.size})").forEach { tab ->
                    val key = tab.substringBefore(" ")
                    val selected = sectionTab == key
                    Box(
                        modifier = Modifier
                            .clayPill(isSelected = selected)
                            .clickable { sectionTab = key }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(tab, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else p.text)
                    }
                }
            }
        }

        when (sectionTab) {
            "Liked" -> {
                if (likedTracks.isEmpty()) {
                    item {
                        EmptyLibraryCard("Belum ada lagu disukai. Ketuk ikon hati pada lagu favoritmu.")
                    }
                } else {
                    items(likedTracks) { track ->
                        LibraryTrackRow(track = track, badge = "Disukai") {
                            onPlayTrackFromList(track, likedTracks)
                        }
                    }
                }
            }

            "Lokal" -> {
                item {
                    OutlinedButton(
                        onClick = { permissionLauncher.launch(audioPermission) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = HyrifyPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Scan Musik di Perangkat", color = p.text)
                    }
                }
                if (localDeviceTracks.isEmpty()) {
                    item {
                        EmptyLibraryCard("Belum ada file lokal terpindai. Tekan tombol di atas untuk memindai audio perangkat.")
                    }
                } else {
                    items(localDeviceTracks) { track ->
                        LibraryTrackRow(track = track, badge = "Offline") {
                            onPlayTrackFromList(track, localDeviceTracks)
                        }
                    }
                }
            }

            else -> {
                if (playlists.isEmpty()) {
                    item {
                        EmptyLibraryCard("Belum ada playlist. Ketuk + untuk membuat playlist pertamamu.")
                    }
                } else {
                    items(playlists) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .claySurface(cornerRadius = 16.dp, elevation = 4.dp)
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .background(p.surfaceSecondary, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = HyrifyPrimary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall, color = p.text)
                                Text(
                                    text = "${pl.tracks.size} lagu • ${if (pl.id.startsWith("local_")) "Lokal" else "Akun"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = p.surface,
            title = { Text("Playlist Baru", color = p.text) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("Contoh: Late Night Drive") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreatePlaylist(newName.trim())
                            newName = ""
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HyrifyPrimary, contentColor = Color.White)
                ) { Text("Buat") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Batal", color = p.textSecondary) }
            }
        )
    }
}

@Composable
private fun EmptyLibraryCard(message: String) {
    val p = LocalClayPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .claySurface(cornerRadius = 18.dp)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
    }
}

@Composable
private fun LibraryTrackRow(track: Track, badge: String, onClick: () -> Unit) {
    val p = LocalClayPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .claySurface(cornerRadius = 14.dp, elevation = 4.dp)
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(p.surfaceSecondary),
            contentAlignment = Alignment.Center
        ) {
            if (track.thumbnail.isNotBlank()) {
                AsyncImage(
                    model = track.thumbnail,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = HyrifyPrimary)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleSmall, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.artist} • $badge", style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(track.duration, style = MaterialTheme.typography.labelSmall, color = p.textSecondary)
    }
}
