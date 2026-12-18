package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.AccountState
import com.example.domain.model.DownloadItem
import com.example.domain.model.DownloadStatus
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import com.example.ui.theme.ClayButton
import com.example.ui.theme.ClayCard
import com.example.ui.theme.ClayChip
import com.example.ui.theme.HyrifyEmptyState
import com.example.ui.theme.LocalHyrifyClayPalette
import com.example.ui.theme.hyrifyAtmosphericBackdrop

private val LibraryTabs = listOf("Disukai", "Playlist", "Unduhan", "Lokal")

@Composable
fun LibraryScreen(
    accountState: AccountState,
    likedTracks: List<Track>,
    playlists: List<Playlist>,
    downloads: List<DownloadItem>,
    downloadedTracks: List<Track>,
    localTracks: List<Track>,
    currentPlayingTrackId: String?,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onImportPlaylistText: (String, String) -> Unit,
    onAddTrackToPlaylist: (String, Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onRemoveDownload: (String) -> Unit,
    onScanLocalMusic: () -> Unit,
    onOpenArtist: (String, String) -> Unit,
    onOpenAuth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = LocalHyrifyClayPalette.current
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf("Disukai") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var playlistTargetTrack by remember { mutableStateOf<Track?>(null) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onScanLocalMusic()
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                onImportPlaylistText("Playlist Impor", content)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .testTag("library_screen")
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Pustaka Musik", style = MaterialTheme.typography.headlineMedium, color = clay.textPrimary)
                Text(
                    text = if (accountState is AccountState.Guest) {
                        "Mode Tamu • Tersimpan lokal di perangkat"
                    } else {
                        "Tersinkronisasi"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }
            if (accountState is AccountState.Guest) {
                ClayChip(
                    label = "Login",
                    selected = false,
                    onClick = onOpenAuth,
                    modifier = Modifier.testTag("library_login_chip")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LibraryTabs) { tab ->
                ClayChip(
                    label = tab,
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    modifier = Modifier.testTag("library_tab_${tab.lowercase()}")
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 156.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                "Disukai" -> {
                    if (likedTracks.isEmpty()) {
                        item {
                            HyrifyEmptyState(
                                title = "Belum Ada Lagu Disukai",
                                subtitle = "Ketuk ikon hati pada lagu favorit Anda agar muncul di sini dan siap diputar cepat.",
                                icon = Icons.Rounded.Favorite
                            )
                        }
                    } else {
                        items(likedTracks, key = { it.id }) { track ->
                            TrackRow(
                                track = track,
                                isPlayingNow = currentPlayingTrackId == track.id,
                                isLiked = true,
                                isDownloaded = downloadedTracks.any { it.id == track.id },
                                onPlay = { onPlayTrack(track, likedTracks, "Lagu Disukai") },
                                onToggleLike = { onToggleLike(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onAddToPlaylist = { playlistTargetTrack = track },
                                onDownload = { onDownloadTrack(track) },
                                onOpenArtist = { onOpenArtist(track.artistId, track.artistName) }
                            )
                        }
                    }
                }

                "Playlist" -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClayButton(
                                text = "Buat Playlist",
                                icon = Icons.Rounded.Add,
                                onClick = { showCreateDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("create_playlist_button")
                            )
                            ClayButton(
                                text = "Impor",
                                icon = Icons.Rounded.UploadFile,
                                isSecondary = true,
                                onClick = { showImportDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_playlist_button")
                            )
                        }
                    }
                    if (playlists.isEmpty()) {
                        item {
                            HyrifyEmptyState(
                                title = "Belum Ada Playlist",
                                subtitle = "Buat playlist baru atau impor daftar lagu dari CSV / M3U / teks.",
                                icon = Icons.Rounded.LibraryMusic
                            )
                        }
                    } else {
                        items(playlists, key = { it.id }) { pl ->
                            ClayCard(
                                onClick = { onOpenPlaylist(pl) },
                                cornerRadius = 20.dp,
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.testTag("playlist_card_${pl.id}")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TrackArtwork(
                                        artworkUrl = pl.coverUrl,
                                        contentDescription = pl.name,
                                        size = 56.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${pl.tracks.size} lagu • ${pl.ownerName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = clay.textSecondary
                                        )
                                    }
                                    IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus playlist")
                                    }
                                }
                            }
                        }
                    }
                }

                "Unduhan" -> {
                    if (downloads.isEmpty()) {
                        item {
                            HyrifyEmptyState(
                                title = "Belum Ada Unduhan Offline",
                                subtitle = "Unduh lagu dari menu titik tiga agar tetap bisa diputar saat tanpa internet.",
                                icon = Icons.Rounded.DownloadDone
                            )
                        }
                    } else {
                        items(downloads, key = { it.trackId }) { item ->
                            val track = downloadedTracks.find { it.id == item.trackId }
                            ClayCard(
                                cornerRadius = 20.dp,
                                onClick = {
                                    if (track != null) {
                                        onPlayTrack(track, downloadedTracks, "Unduhan Offline")
                                    }
                                },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TrackArtwork(artworkUrl = item.artworkUrl, contentDescription = item.title, size = 52.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                                        val sizeKb = (item.bytesDownloaded / 1024L).coerceAtLeast(0L)
                                        val statusLabel = when (item.status) {
                                            DownloadStatus.COMPLETED -> "Offline • ${sizeKb} KB"
                                            DownloadStatus.DOWNLOADING -> "Mengunduh..."
                                            DownloadStatus.QUEUED -> "Menunggu..."
                                            DownloadStatus.FAILED -> "Gagal mengunduh"
                                        }
                                        Text(
                                            "${item.artistName} • $statusLabel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = clay.textSecondary
                                        )
                                    }
                                    IconButton(onClick = { onRemoveDownload(item.trackId) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus unduhan")
                                    }
                                }
                            }
                        }
                    }
                }

                "Lokal" -> {
                    item {
                        ClayButton(
                            text = if (localTracks.isEmpty()) "Pindai Musik Perangkat" else "Pindai Ulang (${localTracks.size} lagu)",
                            icon = Icons.Rounded.FolderOpen,
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(context, audioPermission) ==
                                    PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    onScanLocalMusic()
                                } else {
                                    permissionLauncher.launch(audioPermission)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scan_local_music_button")
                        )
                    }
                    if (localTracks.isEmpty()) {
                        item {
                            HyrifyEmptyState(
                                title = "Musik Lokal Belum Dipindai",
                                subtitle = "Ketuk tombol di atas untuk memindai file MP3/AAC/FLAC di perangkat Anda (izin hanya diminta saat dipicu).",
                                icon = Icons.Rounded.FolderOpen
                            )
                        }
                    } else {
                        items(localTracks, key = { it.id }) { track ->
                            TrackRow(
                                track = track,
                                isPlayingNow = currentPlayingTrackId == track.id,
                                isLiked = likedTracks.any { it.id == track.id },
                                isDownloaded = false,
                                onPlay = { onPlayTrack(track, localTracks, "Musik Lokal") },
                                onToggleLike = { onToggleLike(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onAddToPlaylist = { playlistTargetTrack = track },
                                onDownload = {},
                                onOpenArtist = { onOpenArtist(track.artistId, track.artistName) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Playlist Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Playlist") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Deskripsi (opsional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                ClayButton(
                    text = "Buat",
                    enabled = name.isNotBlank(),
                    onClick = {
                        onCreatePlaylist(name, desc)
                        showCreateDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showImportDialog) {
        var plName by remember { mutableStateOf("Impor Playlist") }
        var pasteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Impor Playlist (CSV / M3U / Teks)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = plName,
                        onValueChange = { plName = it },
                        label = { Text("Nama Playlist Tujuan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it },
                        label = { Text("Tempel daftar 'Artis - Judul' atau CSV") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ClayButton(
                        text = "Pilih File CSV / M3U",
                        isSecondary = true,
                        onClick = {
                            showImportDialog = false
                            importFileLauncher.launch(arrayOf("text/*", "audio/x-mpegurl", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                ClayButton(
                    text = "Impor Teks",
                    enabled = pasteText.isNotBlank(),
                    onClick = {
                        onImportPlaylistText(plName, pasteText)
                        showImportDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Batal") }
            }
        )
    }

    playlistTargetTrack?.let { target ->
        AddToPlaylistDialog(
            track = target,
            playlists = playlists,
            onDismiss = { playlistTargetTrack = null },
            onSelectPlaylist = { pl ->
                onAddTrackToPlaylist(pl.id, target)
                playlistTargetTrack = null
            },
            onCreateNewPlaylist = { name ->
                onCreatePlaylist(name, "")
                playlistTargetTrack = null
            }
        )
    }
}
