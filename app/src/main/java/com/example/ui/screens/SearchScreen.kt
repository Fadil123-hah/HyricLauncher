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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nightlife
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.SearchResultsBundle
import com.example.domain.model.Album
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import com.example.ui.theme.ClayCard
import com.example.ui.theme.ClayChip
import com.example.ui.theme.ClaySkeleton
import com.example.ui.theme.HyrifyEmptyState
import com.example.ui.theme.HyrifyErrorState
import com.example.ui.theme.LocalHyrifyClayPalette
import com.example.ui.theme.hyrifyAtmosphericBackdrop
import com.example.ui.viewmodel.SearchSuggestion
import com.example.ui.viewmodel.SearchSuggestionSource
import com.example.ui.viewmodel.UiLoadState

private val SearchTabs = listOf("Semua", "Lagu", "Artis", "Album")

data class BrowseCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val query: String,
    val startColor: Color,
    val endColor: Color,
    val icon: ImageVector
)

private val BrowseCategories = listOf(
    BrowseCategory(
        id = "pop_indonesia",
        title = "Pop Indonesia",
        subtitle = "Hits Terkini",
        query = "Pop Indonesia Hits",
        startColor = Color(0xFF0D9488),
        endColor = Color(0xFF115E59),
        icon = Icons.Rounded.MusicNote
    ),
    BrowseCategory(
        id = "lagu_jawa",
        title = "Lagu Jawa",
        subtitle = "Koplo & Campursari",
        query = "Lagu Jawa Populer",
        startColor = Color(0xFFD97706),
        endColor = Color(0xFF92400E),
        icon = Icons.Rounded.LibraryMusic
    ),
    BrowseCategory(
        id = "indie_senja",
        title = "Indie Senja",
        subtitle = "Folk & Alternatif",
        query = "Indie Indonesia Senja",
        startColor = Color(0xFF4F46E5),
        endColor = Color(0xFF312E81),
        icon = Icons.Rounded.WbTwilight
    ),
    BrowseCategory(
        id = "lofi_fokus",
        title = "Lo-Fi & Fokus",
        subtitle = "Beat Santai",
        query = "Lofi Chill Beats",
        startColor = Color(0xFF2563EB),
        endColor = Color(0xFF1E3A8A),
        icon = Icons.Rounded.Headphones
    ),
    BrowseCategory(
        id = "dangdut_koplo",
        title = "Dangdut Koplo",
        subtitle = "Remix & Pantura",
        query = "Dangdut Koplo Hits",
        startColor = Color(0xFFE11D48),
        endColor = Color(0xFF881337),
        icon = Icons.Rounded.GraphicEq
    ),
    BrowseCategory(
        id = "galau_akustik",
        title = "Galau Akustik",
        subtitle = "Balada Malam",
        query = "Lagu Galau Akustik",
        startColor = Color(0xFF7C3AED),
        endColor = Color(0xFF4C1D95),
        icon = Icons.Rounded.Favorite
    ),
    BrowseCategory(
        id = "rock_alternatif",
        title = "Rock & Band",
        subtitle = "Klasik & Modern",
        query = "Indonesian Rock Alternative",
        startColor = Color(0xFFDC2626),
        endColor = Color(0xFF7F1D1D),
        icon = Icons.Rounded.ElectricBolt
    ),
    BrowseCategory(
        id = "elektronik_edm",
        title = "Elektronik",
        subtitle = "EDM & Synthwave",
        query = "Electronic Dance Hits",
        startColor = Color(0xFF0284C7),
        endColor = Color(0xFF0C4A6E),
        icon = Icons.Rounded.AutoAwesome
    ),
    BrowseCategory(
        id = "rnb_soul",
        title = "R&B & Soul",
        subtitle = "Groove Malam",
        query = "R&B Soul Chill",
        startColor = Color(0xFF9333EA),
        endColor = Color(0xFF581C87),
        icon = Icons.Rounded.Nightlife
    ),
    BrowseCategory(
        id = "kpop_global",
        title = "K-Pop & Global",
        subtitle = "Chart Dunia",
        query = "K-Pop Global Hits",
        startColor = Color(0xFF0F766E),
        endColor = Color(0xFF134E4A),
        icon = Icons.Rounded.Public
    )
)

@Composable
fun SearchScreen(
    query: String,
    searchState: UiLoadState<SearchResultsBundle>,
    searchHistory: List<String>,
    searchSuggestions: List<SearchSuggestion> = emptyList(),
    currentPlayingTrackId: String?,
    likedTrackIds: Set<String>,
    downloadedTrackIds: Set<String>,
    playlists: List<Playlist>,
    reduceMotion: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onDeleteHistoryItem: (String) -> Unit = {},
    onClearHistory: () -> Unit,
    onRecordSearchSelection: (String) -> Unit = {},
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddTrackToPlaylist: (String, Track) -> Unit,
    onCreatePlaylistWithTrack: (String, Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = LocalHyrifyClayPalette.current
    val keyboard = LocalSoftwareKeyboardController.current
    var selectedTab by remember { mutableStateOf("Semua") }
    var playlistTargetTrack by remember { mutableStateOf<Track?>(null) }
    var dismissedSuggestionsFor by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .testTag("search_screen")
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Cari",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = clay.textPrimary
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { next ->
                dismissedSuggestionsFor = null
                onQueryChange(next)
            },
            placeholder = { Text("Judul lagu, artis, album, atau genre...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            dismissedSuggestionsFor = null
                            onQueryChange("")
                        },
                        modifier = Modifier.testTag("search_clear_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    keyboard?.hide()
                    dismissedSuggestionsFor = query.trim()
                    onSubmitSearch(query)
                }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = clay.surface,
                unfocusedContainerColor = clay.surface,
                focusedBorderColor = clay.primary,
                unfocusedBorderColor = clay.border
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (query.isBlank()) {
            val categoryRows = remember { BrowseCategories.chunked(2) }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 156.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (searchHistory.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(title = "Pencarian Terakhir")
                            TextButton(
                                onClick = onClearHistory,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("clear_search_history_button")
                            ) {
                                Text("Hapus Semua")
                            }
                        }
                    }
                    items(searchHistory.take(8), key = { "hist_$it" }) { item ->
                        ClayCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_chip_$item"),
                            cornerRadius = 18.dp,
                            onClick = {
                                keyboard?.hide()
                                dismissedSuggestionsFor = item
                                onSubmitSearch(item)
                            },
                            contentPadding = PaddingValues(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = clay.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = clay.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteHistoryItem(item) },
                                    modifier = Modifier.testTag("delete_history_$item")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Hapus riwayat $item",
                                        tint = clay.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(6.dp)) }
                }

                item {
                    SectionHeader(title = "Jelajahi Genre & Suasana")
                }

                items(categoryRows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { cat ->
                            SpotifyStyleCategoryCard(
                                category = cat,
                                onClick = {
                                    keyboard?.hide()
                                    dismissedSuggestionsFor = cat.query
                                    onSubmitSearch(cat.query)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            val showSuggestions = searchSuggestions.isNotEmpty() &&
                dismissedSuggestionsFor != query.trim()

            if (showSuggestions) {
                ClayCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_suggestions_box"),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Column {
                        searchSuggestions.take(5).forEachIndexed { index, suggestion ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable(role = Role.Button) {
                                        keyboard?.hide()
                                        dismissedSuggestionsFor = suggestion.text
                                        onSubmitSearch(suggestion.text)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("search_suggestion_${index}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = when (suggestion.source) {
                                        SearchSuggestionSource.HISTORY -> Icons.Rounded.History
                                        SearchSuggestionSource.LIVE_ARTIST -> Icons.Rounded.Person
                                        SearchSuggestionSource.LIVE_TRACK -> Icons.Rounded.MusicNote
                                        SearchSuggestionSource.CURATED -> Icons.Rounded.Search
                                    },
                                    contentDescription = null,
                                    tint = clay.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = suggestion.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = clay.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = suggestion.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = clay.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.NorthWest,
                                    contentDescription = null,
                                    tint = clay.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (index < searchSuggestions.take(5).lastIndex) {
                                HorizontalDivider(
                                    color = clay.border.copy(alpha = 0.35f),
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SearchTabs) { tab ->
                    ClayChip(
                        label = tab,
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        modifier = Modifier.testTag("search_tab_${tab.lowercase()}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            when (searchState) {
                is UiLoadState.Loading -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(5) {
                            ClaySkeleton(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp),
                                reduceMotion = reduceMotion
                            )
                        }
                    }
                }

                is UiLoadState.Error -> {
                    HyrifyErrorState(
                        message = searchState.message,
                        onRetry = { onSubmitSearch(query) }
                    )
                }

                is UiLoadState.Success -> {
                    val bundle = searchState.data
                    val noResults = bundle.tracks.isEmpty() && bundle.artists.isEmpty() && bundle.albums.isEmpty()
                    if (noResults) {
                        HyrifyEmptyState(
                            title = "Tidak ditemukan",
                            subtitle = "Tidak ada hasil untuk \"$query\". Coba kata kunci lain."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 156.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if ((selectedTab == "Semua" || selectedTab == "Artis") && bundle.artists.isNotEmpty()) {
                                item { SectionHeader(title = "Artis") }
                                item {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(bundle.artists, key = { it.id + it.name }) { artist ->
                                            ArtistAvatarCard(
                                                artist = artist,
                                                onClick = {
                                                    onRecordSearchSelection(artist.name)
                                                    onOpenArtist(artist.id, artist.name)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if ((selectedTab == "Semua" || selectedTab == "Album") && bundle.albums.isNotEmpty()) {
                                item { SectionHeader(title = "Album") }
                                item {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(bundle.albums, key = { it.id }) { album ->
                                            AlbumCard(
                                                album = album,
                                                onClick = {
                                                    onRecordSearchSelection(album.title)
                                                    onOpenAlbum(album)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if ((selectedTab == "Semua" || selectedTab == "Lagu") && bundle.tracks.isNotEmpty()) {
                                item { SectionHeader(title = "Lagu") }
                                items(bundle.tracks, key = { it.id }) { track ->
                                    TrackRow(
                                        track = track,
                                        isPlayingNow = currentPlayingTrackId == track.id,
                                        isLiked = likedTrackIds.contains(track.id),
                                        isDownloaded = downloadedTrackIds.contains(track.id),
                                        onPlay = {
                                            onRecordSearchSelection(query)
                                            onPlayTrack(track, bundle.tracks, "Hasil: $query")
                                        },
                                        onToggleLike = { onToggleLike(track) },
                                        onAddToQueue = { onAddToQueue(track) },
                                        onAddToPlaylist = { playlistTargetTrack = track },
                                        onDownload = { onDownloadTrack(track) },
                                        onOpenArtist = {
                                            onRecordSearchSelection(track.artistName)
                                            onOpenArtist(track.artistId, track.artistName)
                                        }
                                    )
                                }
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
private fun SpotifyStyleCategoryCard(
    category: BrowseCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(94.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(category.startColor, category.endColor)
                )
            )
            .clipToBounds()
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("category_card_${category.id}")
    ) {
        // Spotify-inspired tilted corner artwork/icon tile
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 8.dp, y = 10.dp)
                .size(56.dp)
                .graphicsLayer { rotationZ = 22f }
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(28.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = category.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 28.dp)
            )
            Text(
                text = category.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
