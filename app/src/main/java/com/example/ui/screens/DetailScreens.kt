package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import com.example.ui.theme.ClayButton
import com.example.ui.theme.ClayCard
import com.example.ui.theme.ClayChip
import com.example.ui.theme.ClayIconButton
import com.example.ui.theme.ClaySkeleton
import com.example.ui.theme.HyrifyEmptyState
import com.example.ui.theme.HyrifyErrorState
import com.example.ui.theme.LocalHyrifyClayPalette
import com.example.ui.theme.hyrifyAtmosphericBackdrop
import com.example.ui.viewmodel.UiLoadState

@Composable
fun ArtistDetailScreen(
    artistState: UiLoadState<Pair<Artist, Pair<List<Track>, List<Album>>>>,
    currentPlayingTrackId: String?,
    likedTrackIds: Set<String>,
    downloadedTrackIds: Set<String>,
    playlists: List<Playlist>,
    reduceMotion: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleFollow: (Artist) -> Unit,
    onToggleNotify: (Artist) -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddTrackToPlaylist: (String, Track) -> Unit,
    onCreatePlaylistWithTrack: (String, Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onOpenAlbum: (Album) -> Unit
) {
    BackHandler(onBack = onBack)
    val clay = LocalHyrifyClayPalette.current
    var selectedTab by remember { mutableStateOf("Lagu") }
    var playlistTarget by remember { mutableStateOf<Track?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .testTag("artist_detail_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayIconButton(
                onClick = onBack,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali",
                modifier = Modifier.testTag("artist_back_button")
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text("Profil Artis", style = MaterialTheme.typography.titleLarge, color = clay.textPrimary)
        }

        when (artistState) {
            is UiLoadState.Loading -> {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ClaySkeleton(modifier = Modifier.fillMaxWidth().height(170.dp), reduceMotion = reduceMotion)
                    ClaySkeleton(modifier = Modifier.fillMaxWidth().height(70.dp), reduceMotion = reduceMotion)
                }
            }

            is UiLoadState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    HyrifyErrorState(message = artistState.message, onRetry = onRetry)
                }
            }

            is UiLoadState.Success -> {
                val (artist, catalogs) = artistState.data
                val (tracks, albums) = catalogs

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 156.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        ClayCard(cornerRadius = 26.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .size(108.dp)
                                        .clip(CircleShape)
                                        .background(clay.surfaceSecondary)
                                ) {
                                    if (!artist.avatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = artist.avatarUrl,
                                            contentDescription = artist.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(artist.name, style = MaterialTheme.typography.headlineMedium, color = clay.textPrimary)
                                if (artist.genres.isNotEmpty() || !artist.country.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = listOfNotNull(
                                            artist.country,
                                            artist.genres.take(3).joinToString(" • ").takeIf { it.isNotBlank() }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clay.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ClayButton(
                                        text = if (artist.isFollowing) "Mengikuti" else "Ikuti",
                                        onClick = { onToggleFollow(artist) },
                                        isSecondary = artist.isFollowing,
                                        modifier = Modifier.testTag("artist_follow_button")
                                    )
                                    ClayIconButton(
                                        onClick = { onToggleNotify(artist) },
                                        icon = if (artist.notificationsEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                                        contentDescription = "Notifikasi rilis baru",
                                        tint = if (artist.notificationsEnabled) clay.primary else clay.textPrimary,
                                        modifier = Modifier.testTag("artist_notify_button")
                                    )
                                    if (tracks.isNotEmpty()) {
                                        ClayIconButton(
                                            onClick = { onPlayTrack(tracks.shuffled().first(), tracks.shuffled(), artist.name) },
                                            icon = Icons.Rounded.Shuffle,
                                            contentDescription = "Putar acak",
                                            modifier = Modifier.testTag("artist_shuffle_button")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Lagu", "Album", "Tentang").forEach { tab ->
                                ClayChip(
                                    label = tab,
                                    selected = selectedTab == tab,
                                    onClick = { selectedTab = tab }
                                )
                            }
                        }
                    }

                    when (selectedTab) {
                        "Lagu" -> {
                            if (tracks.isEmpty()) {
                                item { HyrifyEmptyState("Belum ada lagu", "Katalog lagu untuk artis ini kosong.") }
                            } else {
                                items(tracks, key = { it.id }) { track ->
                                    TrackRow(
                                        track = track,
                                        isPlayingNow = currentPlayingTrackId == track.id,
                                        isLiked = likedTrackIds.contains(track.id),
                                        isDownloaded = downloadedTrackIds.contains(track.id),
                                        onPlay = { onPlayTrack(track, tracks, artist.name) },
                                        onToggleLike = { onToggleLike(track) },
                                        onAddToQueue = { onAddToQueue(track) },
                                        onAddToPlaylist = { playlistTarget = track },
                                        onDownload = { onDownloadTrack(track) },
                                        onOpenArtist = {}
                                    )
                                }
                            }
                        }

                        "Album" -> {
                            if (albums.isEmpty()) {
                                item { HyrifyEmptyState("Belum ada album", "Diskografi album tidak tersedia.") }
                            } else {
                                item {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(albums, key = { it.id }) { album ->
                                            AlbumCard(album = album, onClick = { onOpenAlbum(album) })
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            item {
                                ClayCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Tentang ${artist.name}", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = artist.bio ?: "Informasi biografi tidak tersedia dari penyedia katalog.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = clay.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    playlistTarget?.let { target ->
        AddToPlaylistDialog(
            track = target,
            playlists = playlists,
            onDismiss = { playlistTarget = null },
            onSelectPlaylist = { pl ->
                onAddTrackToPlaylist(pl.id, target)
                playlistTarget = null
            },
            onCreateNewPlaylist = { name ->
                onCreatePlaylistWithTrack(name, target)
                playlistTarget = null
            }
        )
    }
}

@Composable
fun AlbumDetailScreen(
    albumState: UiLoadState<Album>,
    currentPlayingTrackId: String?,
    likedTrackIds: Set<String>,
    downloadedTrackIds: Set<String>,
    playlists: List<Playlist>,
    reduceMotion: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddTrackToPlaylist: (String, Track) -> Unit,
    onCreatePlaylistWithTrack: (String, Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onOpenArtist: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val clay = LocalHyrifyClayPalette.current
    var playlistTarget by remember { mutableStateOf<Track?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .testTag("album_detail_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayIconButton(
                onClick = onBack,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali"
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text("Detail Album", style = MaterialTheme.typography.titleLarge, color = clay.textPrimary)
        }

        when (albumState) {
            is UiLoadState.Loading -> {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ClaySkeleton(modifier = Modifier.fillMaxWidth().height(180.dp), reduceMotion = reduceMotion)
                    ClaySkeleton(modifier = Modifier.fillMaxWidth().height(70.dp), reduceMotion = reduceMotion)
                }
            }

            is UiLoadState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    HyrifyErrorState(message = albumState.message, onRetry = onRetry)
                }
            }

            is UiLoadState.Success -> {
                val album = albumState.data
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 156.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ClayCard(cornerRadius = 26.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TrackArtwork(
                                    artworkUrl = album.coverUrl,
                                    contentDescription = album.title,
                                    size = 108.dp,
                                    cornerRadius = 20.dp
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(album.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(album.artistName, style = MaterialTheme.typography.bodyMedium, color = clay.primary)
                                    Text(
                                        text = "${album.releaseYear ?: "-"} • ${album.tracks.size} lagu",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clay.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    if (album.tracks.isNotEmpty()) {
                                        ClayButton(
                                            text = "Putar Album",
                                            icon = Icons.Rounded.PlayArrow,
                                            onClick = { onPlayTrack(album.tracks.first(), album.tracks, album.title) },
                                            modifier = Modifier.testTag("album_play_all_button")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(album.tracks, key = { it.id }) { track ->
                        TrackRow(
                            track = track,
                            isPlayingNow = currentPlayingTrackId == track.id,
                            isLiked = likedTrackIds.contains(track.id),
                            isDownloaded = downloadedTrackIds.contains(track.id),
                            onPlay = { onPlayTrack(track, album.tracks, album.title) },
                            onToggleLike = { onToggleLike(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { playlistTarget = track },
                            onDownload = { onDownloadTrack(track) },
                            onOpenArtist = { onOpenArtist(track.artistId, track.artistName) }
                        )
                    }
                }
            }
        }
    }

    playlistTarget?.let { target ->
        AddToPlaylistDialog(
            track = target,
            playlists = playlists,
            onDismiss = { playlistTarget = null },
            onSelectPlaylist = { pl ->
                onAddTrackToPlaylist(pl.id, target)
                playlistTarget = null
            },
            onCreateNewPlaylist = { name ->
                onCreatePlaylistWithTrack(name, target)
                playlistTarget = null
            }
        )
    }
}

@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    currentPlayingTrackId: String?,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onMoveTrack: (Int, Int) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onExportCsv: () -> String,
    onExportM3u: () -> String,
    onExportSuccessToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val clay = LocalHyrifyClayPalette.current
    val context = LocalContext.current
    var pendingContent by remember { mutableStateOf("") }

    val saveDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        if (uri != null && pendingContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pendingContent.toByteArray())
                }
            }
            onExportSuccessToast("Playlist berhasil diekspor")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .testTag("playlist_detail_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClayIconButton(
                    onClick = onBack,
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali"
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(playlist.name, style = MaterialTheme.typography.titleLarge, color = clay.textPrimary)
                    Text("${playlist.tracks.size} lagu • ${playlist.ownerName}", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayChip(
                    label = "CSV",
                    selected = false,
                    leadingIcon = Icons.Rounded.Download,
                    onClick = {
                        pendingContent = onExportCsv()
                        saveDocLauncher.launch("${playlist.name.replace(" ", "_")}.csv")
                    }
                )
                ClayChip(
                    label = "M3U",
                    selected = false,
                    leadingIcon = Icons.Rounded.Download,
                    onClick = {
                        pendingContent = onExportM3u()
                        saveDocLauncher.launch("${playlist.name.replace(" ", "_")}.m3u")
                    }
                )
            }
        }

        if (playlist.tracks.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                HyrifyEmptyState(
                    title = "Playlist Masih Kosong",
                    subtitle = "Tambahkan lagu dari menu titik tiga pada lagu mana saja."
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 156.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    ClayButton(
                        text = "Putar Semua",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = { onPlayTrack(playlist.tracks.first(), playlist.tracks, playlist.name) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                itemsIndexed(playlist.tracks, key = { idx, t -> "${t.id}_$idx" }) { index, track ->
                    ClayCard(
                        cornerRadius = 18.dp,
                        containerColor = if (currentPlayingTrackId == track.id) clay.primary.copy(alpha = 0.14f) else clay.surface,
                        onClick = { onPlayTrack(track, playlist.tracks, playlist.name) },
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TrackArtwork(artworkUrl = track.artworkUrl, contentDescription = track.title, size = 48.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(track.artistName, style = MaterialTheme.typography.bodySmall, color = clay.textSecondary, maxLines = 1)
                            }
                            if (index > 0) {
                                IconButton(onClick = { onMoveTrack(index, index - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Naikkan urutan")
                                }
                            }
                            if (index < playlist.tracks.lastIndex) {
                                IconButton(onClick = { onMoveTrack(index, index + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Turunkan urutan")
                                }
                            }
                            IconButton(onClick = { onRemoveTrack(track.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus dari playlist")
                            }
                        }
                    }
                }
            }
        }
    }
}
