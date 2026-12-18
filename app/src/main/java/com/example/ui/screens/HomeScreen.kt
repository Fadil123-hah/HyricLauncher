package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.HomeFeedData
import com.example.domain.model.AccountState
import com.example.domain.model.Album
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

private val HomeGenres = listOf("Semua", "Pop", "Jawa", "Indie", "Lo-Fi", "Elektronik", "Rock")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    homeState: UiLoadState<HomeFeedData>,
    selectedGenre: String,
    isRefreshing: Boolean,
    isOnline: Boolean,
    accountState: AccountState,
    currentPlayingTrackId: String?,
    likedTrackIds: Set<String>,
    downloadedTrackIds: Set<String>,
    recentlyPlayedTracks: List<Track>,
    playlists: List<Playlist>,
    reduceMotion: Boolean,
    onSelectGenre: (String) -> Unit,
    onRefresh: () -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddTrackToPlaylist: (String, Track) -> Unit,
    onCreatePlaylistWithTrack: (String, Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenBeatStudio: () -> Unit,
    onOpenPosterStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = LocalHyrifyClayPalette.current
    var playlistTargetTrack by remember { mutableStateOf<Track?>(null) }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .testTag("home_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 156.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Minimal Editorial Header: Icon-only logo on top-left, Auth/Settings on top-right
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hyrify_icon),
                            contentDescription = "Ikon Hyrify",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .testTag("home_brand_icon")
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Hyrify ",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = clay.textPrimary
                            )
                            Text(
                                text = "Music",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = clay.primary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (accountState is AccountState.Guest) {
                            ClayChip(
                                label = "Masuk",
                                selected = false,
                                onClick = onOpenAuth,
                                modifier = Modifier.testTag("home_login_chip")
                            )
                        }
                        ClayIconButton(
                            onClick = onOpenSettings,
                            icon = Icons.Rounded.Settings,
                            contentDescription = "Pengaturan",
                            modifier = Modifier.testTag("home_settings_button")
                        )
                    }
                }
            }

            // Offline Banner
            if (!isOnline) {
                item {
                    ClayCard(
                        containerColor = clay.surfaceSecondary,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = clay.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Mode Offline • Menampilkan cache, unduhan, dan audio lokal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textPrimary
                            )
                        }
                    }
                }
            }

            // Genre Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HomeGenres) { genre ->
                        ClayChip(
                            label = genre,
                            selected = selectedGenre == genre,
                            onClick = { onSelectGenre(genre) },
                            modifier = Modifier.testTag("genre_chip_${genre.lowercase()}")
                        )
                    }
                }
            }

            when (homeState) {
                is UiLoadState.Loading -> {
                    item {
                        ClaySkeleton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(204.dp),
                            cornerRadius = 26.dp,
                            reduceMotion = reduceMotion
                        )
                    }
                    item { SectionHeader(title = "Trending Sekarang") }
                    items(4) {
                        ClaySkeleton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp),
                            reduceMotion = reduceMotion
                        )
                    }
                }

                is UiLoadState.Error -> {
                    item {
                        HyrifyErrorState(
                            message = homeState.message,
                            onRetry = onRefresh
                        )
                    }
                }

                is UiLoadState.Success -> {
                    val feed = homeState.data
                    if (feed.trending.isEmpty() && feed.forYou.isEmpty()) {
                        item {
                            HyrifyEmptyState(
                                title = "Katalog Kosong",
                                subtitle = "Belum ada lagu tersedia untuk filter $selectedGenre.",
                                actionLabel = "Muat Ulang",
                                onAction = onRefresh
                            )
                        }
                    } else {
                        // Editorial Hero Spotlight Card with Cover Art Backdrop
                        if (feed.trending.isNotEmpty()) {
                            item {
                                val lead = feed.trending.first()
                                HomeHeroSpotlightCard(
                                    track = lead,
                                    fromCache = feed.fromCache,
                                    onPlay = { onPlayTrack(lead, feed.trending, "Trending Hyrify") }
                                )
                            }
                        }

                        // Compact Creative Studio Shortcuts (Poster & Auto Beat)
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ClayCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_poster_studio_card"),
                                    cornerRadius = 22.dp,
                                    onClick = onOpenPosterStudio,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(clay.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Poster & Lyric",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = clay.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Kartu & Video MP4",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = clay.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                ClayCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_beat_studio_card"),
                                    cornerRadius = 22.dp,
                                    onClick = onOpenBeatStudio,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(clay.primaryDark),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Auto Beat",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = clay.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Lacak & XML AM",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = clay.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Recently Played (real history if any)
                        if (recentlyPlayedTracks.isNotEmpty()) {
                            item { SectionHeader(title = "Terakhir Diputar") }
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(recentlyPlayedTracks.take(8), key = { "recent_${it.id}" }) { track ->
                                        ClayCard(
                                            modifier = Modifier
                                                .width(144.dp)
                                                .testTag("recent_card_${track.id}"),
                                            cornerRadius = 20.dp,
                                            onClick = { onPlayTrack(track, recentlyPlayedTracks, "Terakhir Diputar") },
                                            contentPadding = PaddingValues(10.dp)
                                        ) {
                                            Column {
                                                TrackArtwork(
                                                    artworkUrl = track.artworkUrl,
                                                    contentDescription = track.title,
                                                    size = 124.dp,
                                                    cornerRadius = 14.dp
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    track.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    track.artistName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = clay.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (feed.featuredAlbums.isNotEmpty()) {
                            item { SectionHeader(title = "Album & Playlist Pilihan") }
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(feed.featuredAlbums, key = { it.id }) { album ->
                                        AlbumCard(
                                            album = album,
                                            onClick = { onOpenAlbum(album) }
                                        )
                                    }
                                }
                            }
                        }

                        if (feed.trending.isNotEmpty()) {
                            item { SectionHeader(title = "Trending Sekarang") }
                            itemsIndexed(feed.trending.take(8), key = { _, it -> "tr_${it.id}" }) { index, track ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = String.format("%02d", index + 1),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (index < 3) clay.primary else clay.textSecondary,
                                        modifier = Modifier.width(28.dp)
                                    )
                                    TrackRow(
                                        track = track,
                                        isPlayingNow = currentPlayingTrackId == track.id,
                                        isLiked = likedTrackIds.contains(track.id),
                                        isDownloaded = downloadedTrackIds.contains(track.id),
                                        onPlay = { onPlayTrack(track, feed.trending, "Trending") },
                                        onToggleLike = { onToggleLike(track) },
                                        onAddToQueue = { onAddToQueue(track) },
                                        onAddToPlaylist = { playlistTargetTrack = track },
                                        onDownload = { onDownloadTrack(track) },
                                        onOpenArtist = { onOpenArtist(track.artistId, track.artistName) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (feed.forYou.isNotEmpty()) {
                            item { SectionHeader(title = "Untuk Kamu") }
                            items(feed.forYou.take(8), key = { "fy_${it.id}" }) { track ->
                                TrackRow(
                                    track = track,
                                    isPlayingNow = currentPlayingTrackId == track.id,
                                    isLiked = likedTrackIds.contains(track.id),
                                    isDownloaded = downloadedTrackIds.contains(track.id),
                                    onPlay = { onPlayTrack(track, feed.forYou, "Untuk Kamu") },
                                    onToggleLike = { onToggleLike(track) },
                                    onAddToQueue = { onAddToQueue(track) },
                                    onAddToPlaylist = { playlistTargetTrack = track },
                                    onDownload = { onDownloadTrack(track) },
                                    onOpenArtist = { onOpenArtist(track.artistId, track.artistName) }
                                )
                            }
                        }
                    }
                }
            }
        }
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
                onCreatePlaylistWithTrack(name, target)
                playlistTargetTrack = null
            }
        )
    }
}

@Composable
private fun HomeHeroSpotlightCard(
    track: Track,
    fromCache: Boolean,
    onPlay: () -> Unit
) {
    val clay = LocalHyrifyClayPalette.current
    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(204.dp),
        cornerRadius = 26.dp,
        containerColor = clay.primaryDark,
        onClick = onPlay,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle atmospheric gradient fallback if artwork hasn't loaded
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(clay.primaryDark, Color(0xFF0A2A2E), Color(0xFF091316))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.size(64.dp)
                )
            }

            if (!track.artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    model = track.artworkUrl,
                    contentDescription = "Sampul sorotan ${track.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Editorial scrim for sharp contrast over any album artwork
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.18f),
                                Color.Black.copy(alpha = 0.42f),
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
            )

            // Top-left Trending Badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(clay.primary.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.TrendingUp,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (fromCache) "TRENDING #1 • OFFLINE CACHE" else "TRENDING #1",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            // Bottom Content Row
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = listOfNotNull(
                            track.artistName,
                            track.albumTitle?.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                ClayButton(
                    text = "Putar",
                    onClick = onPlay,
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.testTag("hero_play_button")
                )
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = LocalHyrifyClayPalette.current.textPrimary,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}
