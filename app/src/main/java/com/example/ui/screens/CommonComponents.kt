package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import com.example.domain.model.TrackSource
import com.example.ui.theme.ClayButton
import com.example.ui.theme.ClayCard
import com.example.ui.theme.LocalHyrifyClayPalette

@Composable
fun TrackArtwork(
    artworkUrl: String?,
    contentDescription: String,
    size: Dp = 56.dp,
    cornerRadius: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val clay = LocalHyrifyClayPalette.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(clay.surfaceSecondary),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = clay.primary,
            modifier = Modifier.size(size * 0.44f)
        )
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    isPlayingNow: Boolean,
    isLiked: Boolean,
    isDownloaded: Boolean,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDownload: () -> Unit,
    onOpenArtist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = LocalHyrifyClayPalette.current
    var menuExpanded by remember { mutableStateOf(false) }

    ClayCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("track_row_${track.id}"),
        cornerRadius = 20.dp,
        containerColor = if (isPlayingNow) clay.primary.copy(alpha = 0.14f) else clay.surface,
        onClick = onPlay,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(
                artworkUrl = track.artworkUrl,
                contentDescription = "Sampul ${track.title}",
                size = 54.dp,
                cornerRadius = 14.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isPlayingNow) clay.primary else clay.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(track.artistName)
                        if (track.source == TrackSource.LOCAL) append(" • Lokal")
                        else if (track.source == TrackSource.DOWNLOADED || isDownloaded) append(" • Offline")
                        else if (track.source == TrackSource.PREVIEW) append(" • Preview")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.testTag("like_button_${track.id}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) "Hapus suka" else "Sukai lagu",
                    tint = if (isLiked) clay.primary else clay.textSecondary
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("track_more_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Opsi lagu",
                        tint = clay.textSecondary
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = clay.surface
                ) {
                    DropdownMenuItem(
                        text = { Text("Putar berikutnya") },
                        leadingIcon = { Icon(Icons.Rounded.QueueMusic, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onAddToQueue()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Tambah ke Playlist") },
                        leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        }
                    )
                    if (track.source != TrackSource.LOCAL && !isDownloaded && track.streamUrl != null) {
                        DropdownMenuItem(
                            text = { Text("Unduh untuk Offline") },
                            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDownload()
                            }
                        )
                    } else if (isDownloaded) {
                        DropdownMenuItem(
                            text = { Text("Tersimpan Offline") },
                            leadingIcon = { Icon(Icons.Rounded.DownloadDone, contentDescription = null) },
                            enabled = false,
                            onClick = {}
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Lihat Artis: ${track.artistName}") },
                        leadingIcon = { Icon(Icons.Rounded.Album, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpenArtist()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AlbumCard(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = LocalHyrifyClayPalette.current
    ClayCard(
        modifier = modifier
            .width(156.dp)
            .testTag("album_card_${album.id}"),
        cornerRadius = 22.dp,
        onClick = onClick,
        contentPadding = PaddingValues(10.dp)
    ) {
        Column {
            TrackArtwork(
                artworkUrl = album.coverUrl,
                contentDescription = "Sampul album ${album.title}",
                size = 136.dp,
                cornerRadius = 16.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleSmall,
                color = clay.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = album.artistName,
                style = MaterialTheme.typography.bodySmall,
                color = clay.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ArtistAvatarCard(
    artist: Artist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = LocalHyrifyClayPalette.current
    Column(
        modifier = modifier
            .width(104.dp)
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
            .testTag("artist_card_${artist.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(clay.surfaceSecondary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = clay.primary,
                modifier = Modifier.size(30.dp)
            )
            if (!artist.avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = artist.avatarUrl,
                    contentDescription = "Foto artis ${artist.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.labelLarge,
            color = clay.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AddToPlaylistDialog(
    track: Track,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNewPlaylist: (String) -> Unit
) {
    val clay = LocalHyrifyClayPalette.current
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        titleContentColor = clay.textPrimary,
        textContentColor = clay.textSecondary,
        title = { Text("Simpan ke Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${track.title} • ${track.artistName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
                if (playlists.isEmpty()) {
                    Text(
                        text = "Belum ada playlist. Buat playlist pertama di bawah:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    playlists.take(6).forEach { pl ->
                        ClayCard(
                            onClick = { onSelectPlaylist(pl) },
                            contentPadding = PaddingValues(12.dp),
                            cornerRadius = 14.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall)
                                Text("${pl.tracks.size} lagu", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                androidx.compose.material3.OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nama playlist baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            ClayButton(
                text = "Buat & Tambah",
                enabled = newName.isNotBlank(),
                onClick = {
                    onCreateNewPlaylist(newName)
                    onDismiss()
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
fun GuestPromptDialog(
    onLoginClick: () -> Unit,
    onStayGuestClick: () -> Unit
) {
    val clay = LocalHyrifyClayPalette.current
    AlertDialog(
        onDismissRequest = onStayGuestClick,
        containerColor = clay.surface,
        titleContentColor = clay.textPrimary,
        textContentColor = clay.textSecondary,
        title = { Text("Sinkronkan Pustaka Anda?") },
        text = {
            Text(
                "Anda dapat langsung menikmati Hyrify tanpa akun. Namun data lagu disukai, playlist, " +
                    "dan statistik dalam Mode Tamu disimpan secara lokal dan dapat hilang jika aplikasi " +
                    "dihapus atau perangkat berganti."
            )
        },
        confirmButton = {
            ClayButton(
                text = "Login",
                onClick = onLoginClick,
                modifier = Modifier.testTag("guest_prompt_login_button")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onStayGuestClick,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("guest_prompt_skip_button")
            ) {
                Text("Jangan Login")
            }
        }
    )
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format("%d:%02d", min, sec)
}
