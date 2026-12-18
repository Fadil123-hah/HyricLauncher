package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.config.Config
import com.example.data.network.LrcParser
import com.example.domain.model.AccountState
import com.example.domain.model.Track
import com.example.domain.model.UiSurfaceStyle
import com.example.ui.navigation.AlbumRoute
import com.example.ui.navigation.ArtistRoute
import com.example.ui.navigation.AuthRoute
import com.example.ui.navigation.BeatStudioRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.PlaylistRoute
import com.example.ui.navigation.PosterStudioRoute
import com.example.ui.navigation.ProfileRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.StudiosRoute
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BeatStudioScreen
import com.example.ui.screens.ExpandedPlayerOverlay
import com.example.ui.screens.FloatingPlayerBubble
import com.example.ui.screens.GuestPromptDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MiniPlayerBar
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PosterStudioScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashAndLoadingScreen
import com.example.ui.screens.StudiosHubScreen
import com.example.ui.theme.ClayFloatingBottomNav
import com.example.ui.theme.HyrifyEmptyState
import com.example.ui.theme.HyrifyNavItem
import com.example.ui.theme.HyrifyTheme
import com.example.ui.viewmodel.BootstrapStage
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.StudioAndProfileViewModel
import com.example.ui.viewmodel.UiLoadState
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HyrifyApp
        app.container.playbackController.ensureConnected()
        setContent {
            val mainVm: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app.container.repository, app.container.playbackController)
            )
            val studioVm: StudioAndProfileViewModel = viewModel(
                factory = StudioAndProfileViewModel.Factory(this, app.container.repository)
            )
            HyrifyRootApp(mainVm = mainVm, studioVm = studioVm)
        }
    }
}

@Composable
fun HyrifyRootApp(
    mainVm: MainViewModel,
    studioVm: StudioAndProfileViewModel
) {
    val context = LocalContext.current
    val preferences by mainVm.preferences.collectAsStateWithLifecycle()
    val bootstrapStage by mainVm.bootstrapStage.collectAsStateWithLifecycle()

    val systemReduceMotion = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = preferences.reduceMotionOverride || systemReduceMotion

    HyrifyTheme(
        themeMode = preferences.themeMode,
        surfaceStyle = preferences.surfaceStyle
    ) {
        if (bootstrapStage != BootstrapStage.READY) {
            SplashAndLoadingScreen(
                stage = bootstrapStage,
                reduceMotion = reduceMotion,
                onSplashVideoCompleted = mainVm::onSplashVideoCompleted,
                onSkipSplash = mainVm::skipSplash
            )
        } else {
            HyrifyMainShell(
                mainVm = mainVm,
                studioVm = studioVm,
                reduceMotion = reduceMotion
            )
        }
    }
}

@Composable
private fun HyrifyMainShell(
    mainVm: MainViewModel,
    studioVm: StudioAndProfileViewModel,
    reduceMotion: Boolean
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by mainVm.preferences.collectAsStateWithLifecycle()
    val accountState by mainVm.accountState.collectAsStateWithLifecycle()
    val isOnline by mainVm.isOnline.collectAsStateWithLifecycle()
    val homeState by mainVm.homeState.collectAsStateWithLifecycle()
    val selectedGenre by mainVm.selectedGenre.collectAsStateWithLifecycle()
    val isRefreshingHome by mainVm.isRefreshingHome.collectAsStateWithLifecycle()
    val searchQuery by mainVm.searchQuery.collectAsStateWithLifecycle()
    val searchState by mainVm.searchState.collectAsStateWithLifecycle()
    val searchHistory by mainVm.searchHistory.collectAsStateWithLifecycle()
    val searchSuggestions by mainVm.searchSuggestions.collectAsStateWithLifecycle()
    val likedTracks by mainVm.likedTracks.collectAsStateWithLifecycle()
    val playlists by mainVm.playlists.collectAsStateWithLifecycle()
    val downloads by mainVm.downloads.collectAsStateWithLifecycle()
    val downloadedTracks by mainVm.downloadedTracks.collectAsStateWithLifecycle()
    val localTracks by mainVm.localTracks.collectAsStateWithLifecycle()
    val followedArtists by mainVm.followedArtists.collectAsStateWithLifecycle()
    val listeningEvents by mainVm.listeningEvents.collectAsStateWithLifecycle()
    val artistDetailState by mainVm.artistDetailState.collectAsStateWithLifecycle()
    val albumDetailState by mainVm.albumDetailState.collectAsStateWithLifecycle()
    val lyricsState by mainVm.lyricsState.collectAsStateWithLifecycle()
    val translatedLyrics by mainVm.translatedLyrics.collectAsStateWithLifecycle()
    val isTranslatingLyrics by mainVm.isTranslatingLyrics.collectAsStateWithLifecycle()
    val showLyricsTranslation by mainVm.showLyricsTranslation.collectAsStateWithLifecycle()
    val authState by mainVm.authState.collectAsStateWithLifecycle()

    val playbackState by mainVm.playbackController.playbackState.collectAsStateWithLifecycle()
    val queue by mainVm.playbackController.queue.collectAsStateWithLifecycle()
    val audioEffects by mainVm.playbackController.audioEffects.collectAsStateWithLifecycle()
    val sleepTimer by mainVm.playbackController.sleepTimer.collectAsStateWithLifecycle()

    val analyticsSummary by studioVm.analyticsSummary.collectAsStateWithLifecycle()
    val selectedPeriod by studioVm.selectedPeriod.collectAsStateWithLifecycle()
    val posterProject by studioVm.posterProject.collectAsStateWithLifecycle()
    val selectedLayerId by studioVm.selectedLayerId.collectAsStateWithLifecycle()
    val isExportingPoster by studioVm.isExportingPoster.collectAsStateWithLifecycle()
    val isRemovingBg by studioVm.isRemovingBg.collectAsStateWithLifecycle()
    val beatProject by studioVm.beatProject.collectAsStateWithLifecycle()
    val isAnalyzingBeats by studioVm.isAnalyzingBeats.collectAsStateWithLifecycle()
    val beatZoom by studioVm.beatZoom.collectAsStateWithLifecycle()

    val activeLyricsDoc = (lyricsState as? UiLoadState.Success)?.data
    val activeLyricLine = remember(activeLyricsDoc, playbackState.positionMs, preferences.lyricsOffsetMs) {
        if (activeLyricsDoc != null && activeLyricsDoc.isSynced && activeLyricsDoc.lines.isNotEmpty()) {
            val idx = LrcParser.activeLineIndex(activeLyricsDoc.lines, playbackState.positionMs, preferences.lyricsOffsetMs)
            activeLyricsDoc.lines.getOrNull(idx)?.text
        } else null
    }

    var isPlayerExpanded by rememberSaveable { mutableStateOf(false) }
    var isBubbleMinimized by rememberSaveable { mutableStateOf(false) }
    var showGuestPrompt by rememberSaveable { mutableStateOf(false) }

    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }
    val downloadedIds = remember(downloadedTracks) { downloadedTracks.map { it.id }.toSet() }
    val recentlyPlayedTracks = remember(listeningEvents, likedTracks, downloadedTracks) {
        val pool = (likedTracks + downloadedTracks).associateBy { it.id }
        listeningEvents.mapNotNull { ev ->
            pool[ev.trackId] ?: Track(
                id = ev.trackId,
                title = ev.trackTitle,
                artistId = ev.artistId,
                artistName = ev.artistName,
                genre = ev.genre,
                isPlayable = false
            )
        }.distinctBy { it.id }.filter { it.isPlayable }
    }

    val availablePosterTracks = remember(
        homeState,
        likedTracks,
        downloadedTracks,
        localTracks,
        playbackState.currentTrack
    ) {
        val homeTracks = (homeState as? UiLoadState.Success)?.data?.let {
            it.trending + it.forYou
        }.orEmpty()
        (listOfNotNull(playbackState.currentTrack) + homeTracks + likedTracks + downloadedTracks + localTracks)
            .distinctBy { it.id }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val playTrackWithNotifCheck: (Track, List<Track>, String) -> Unit = { track, list, label ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        isBubbleMinimized = false
        mainVm.playTrack(track, list, label)
    }

    // Snackbars from both ViewModels
    LaunchedEffect(Unit) {
        mainVm.snackbarMessages.collect { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(Unit) {
        studioVm.events.collect { snackbarHostState.showSnackbar(it) }
    }

    // 5-second auto-minimize floating player bubble when enabled
    LaunchedEffect(
        playbackState.currentTrack?.id,
        playbackState.isPlaying,
        isPlayerExpanded,
        preferences.autoMinimizeBubble
    ) {
        if (playbackState.currentTrack != null &&
            preferences.autoMinimizeBubble &&
            !isPlayerExpanded
        ) {
            isBubbleMinimized = false
            delay(Config.AUTO_MINIMIZE_DELAY_MS)
            if (!isPlayerExpanded && preferences.autoMinimizeBubble) {
                isBubbleMinimized = true
            }
        } else {
            isBubbleMinimized = false
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val topLevelRoutes = remember {
        listOf(
            HyrifyNavItem("home", "Beranda", Icons.Rounded.Home, "nav_home"),
            HyrifyNavItem("search", "Cari", Icons.Rounded.Search, "nav_search"),
            HyrifyNavItem("library", "Pustaka", Icons.Rounded.LibraryMusic, "nav_library"),
            HyrifyNavItem("studios", "Studio", Icons.Rounded.AutoAwesome, "nav_studios"),
            HyrifyNavItem("profile", "Profil", Icons.Rounded.Person, "nav_profile")
        )
    }

    val selectedTopId = when {
        currentDest?.hasRoute<HomeRoute>() == true -> "home"
        currentDest?.hasRoute<SearchRoute>() == true -> "search"
        currentDest?.hasRoute<LibraryRoute>() == true -> "library"
        currentDest?.hasRoute<StudiosRoute>() == true -> "studios"
        currentDest?.hasRoute<ProfileRoute>() == true -> "profile"
        else -> ""
    }

    val showBottomBar = selectedTopId.isNotEmpty() && !isPlayerExpanded

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                if (reduceMotion) EnterTransition.None
                else slideInHorizontally(
                    initialOffsetX = { fullWidth -> fullWidth / 4 },
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                ) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(animationSpec = tween(220))
            },
            exitTransition = {
                if (reduceMotion) ExitTransition.None
                else slideOutHorizontally(
                    targetOffsetX = { fullWidth -> -fullWidth / 6 },
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
                ) + scaleOut(
                    targetScale = 0.96f,
                    animationSpec = tween(200)
                ) + fadeOut(animationSpec = tween(180))
            },
            popEnterTransition = {
                if (reduceMotion) EnterTransition.None
                else slideInHorizontally(
                    initialOffsetX = { fullWidth -> -fullWidth / 6 },
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                ) + scaleIn(
                    initialScale = 0.96f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(animationSpec = tween(220))
            },
            popExitTransition = {
                if (reduceMotion) ExitTransition.None
                else slideOutHorizontally(
                    targetOffsetX = { fullWidth -> fullWidth / 4 },
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
                ) + scaleOut(
                    targetScale = 0.94f,
                    animationSpec = tween(200)
                ) + fadeOut(animationSpec = tween(180))
            }
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    homeState = homeState,
                    selectedGenre = selectedGenre,
                    isRefreshing = isRefreshingHome,
                    isOnline = isOnline,
                    accountState = accountState,
                    currentPlayingTrackId = playbackState.currentTrack?.id,
                    likedTrackIds = likedIds,
                    downloadedTrackIds = downloadedIds,
                    recentlyPlayedTracks = recentlyPlayedTracks,
                    playlists = playlists,
                    reduceMotion = reduceMotion,
                    onSelectGenre = mainVm::selectGenre,
                    onRefresh = mainVm::refreshHome,
                    onPlayTrack = playTrackWithNotifCheck,
                    onToggleLike = mainVm::toggleLike,
                    onAddToQueue = {
                        mainVm.playbackController.addToQueueNext(it)
                        mainVm.emitToast("Ditambahkan ke antrean berikutnya")
                    },
                    onAddTrackToPlaylist = mainVm::addTrackToPlaylist,
                    onCreatePlaylistWithTrack = { name, t ->
                        mainVm.createPlaylist(name)
                        mainVm.emitToast("Playlist \"$name\" dibuat; ketuk lagi untuk menyimpan lagu")
                    },
                    onDownloadTrack = mainVm::downloadTrack,
                    onOpenArtist = { id, name ->
                        mainVm.loadArtistDetail(id, name)
                        navController.navigate(ArtistRoute(id, name))
                    },
                    onOpenAlbum = { album ->
                        mainVm.loadAlbumDetail(album.id, album.title, album.artistName)
                        navController.navigate(AlbumRoute(album.id, album.title, album.artistName))
                    },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenAuth = {
                        if (accountState is AccountState.Guest && !preferences.guestWarningDismissed) {
                            showGuestPrompt = true
                        } else {
                            navController.navigate(AuthRoute)
                        }
                    },
                    onOpenBeatStudio = { navController.navigate(BeatStudioRoute) },
                    onOpenPosterStudio = {
                        playbackState.currentTrack?.let { studioVm.seedPosterFromTrack(it) }
                        navController.navigate(PosterStudioRoute)
                    }
                )
            }

            composable<SearchRoute> {
                SearchScreen(
                    query = searchQuery,
                    searchState = searchState,
                    searchHistory = searchHistory,
                    searchSuggestions = searchSuggestions,
                    currentPlayingTrackId = playbackState.currentTrack?.id,
                    likedTrackIds = likedIds,
                    downloadedTrackIds = downloadedIds,
                    playlists = playlists,
                    reduceMotion = reduceMotion,
                    onQueryChange = mainVm::updateSearchQuery,
                    onSubmitSearch = mainVm::submitSearch,
                    onDeleteHistoryItem = mainVm::deleteSearchHistory,
                    onClearHistory = mainVm::clearSearchHistory,
                    onRecordSearchSelection = mainVm::recordSearchSelection,
                    onPlayTrack = playTrackWithNotifCheck,
                    onToggleLike = mainVm::toggleLike,
                    onAddToQueue = {
                        mainVm.playbackController.addToQueueNext(it)
                        mainVm.emitToast("Ditambahkan ke antrean berikutnya")
                    },
                    onAddTrackToPlaylist = mainVm::addTrackToPlaylist,
                    onCreatePlaylistWithTrack = { name, _ -> mainVm.createPlaylist(name) },
                    onDownloadTrack = mainVm::downloadTrack,
                    onOpenArtist = { id, name ->
                        mainVm.loadArtistDetail(id, name)
                        navController.navigate(ArtistRoute(id, name))
                    },
                    onOpenAlbum = { album ->
                        mainVm.loadAlbumDetail(album.id, album.title, album.artistName)
                        navController.navigate(AlbumRoute(album.id, album.title, album.artistName))
                    }
                )
            }

            composable<LibraryRoute> {
                LibraryScreen(
                    accountState = accountState,
                    likedTracks = likedTracks,
                    playlists = playlists,
                    downloads = downloads,
                    downloadedTracks = downloadedTracks,
                    localTracks = localTracks,
                    currentPlayingTrackId = playbackState.currentTrack?.id,
                    onPlayTrack = playTrackWithNotifCheck,
                    onToggleLike = mainVm::toggleLike,
                    onAddToQueue = { mainVm.playbackController.addToQueueNext(it) },
                    onCreatePlaylist = mainVm::createPlaylist,
                    onOpenPlaylist = { pl -> navController.navigate(PlaylistRoute(pl.id)) },
                    onDeletePlaylist = mainVm::deletePlaylist,
                    onImportPlaylistText = mainVm::importPlaylistFromText,
                    onAddTrackToPlaylist = mainVm::addTrackToPlaylist,
                    onDownloadTrack = mainVm::downloadTrack,
                    onRemoveDownload = mainVm::removeDownload,
                    onScanLocalMusic = mainVm::scanLocalMusic,
                    onOpenArtist = { id, name ->
                        mainVm.loadArtistDetail(id, name)
                        navController.navigate(ArtistRoute(id, name))
                    },
                    onOpenAuth = {
                        if (accountState is AccountState.Guest && !preferences.guestWarningDismissed) {
                            showGuestPrompt = true
                        } else {
                            navController.navigate(AuthRoute)
                        }
                    }
                )
            }

            composable<StudiosRoute> {
                StudiosHubScreen(
                    currentTrack = playbackState.currentTrack,
                    onOpenPosterStudio = { navController.navigate(PosterStudioRoute) },
                    onOpenPosterFromCurrentTrack = { track ->
                        studioVm.seedPosterFromTrack(track)
                        navController.navigate(PosterStudioRoute)
                    },
                    onOpenBeatStudio = { navController.navigate(BeatStudioRoute) }
                )
            }

            composable<ProfileRoute> {
                ProfileScreen(
                    accountState = accountState,
                    summary = analyticsSummary,
                    selectedPeriod = selectedPeriod,
                    likedCount = likedTracks.size,
                    playlistCount = playlists.size,
                    followedArtistsCount = followedArtists.size,
                    surfaceStyle = preferences.surfaceStyle,
                    onSelectSurfaceStyle = mainVm::setSurfaceStyle,
                    onSelectPeriod = studioVm::selectPeriod,
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenAuth = { navController.navigate(AuthRoute) },
                    onLogout = mainVm::logout,
                    onToast = mainVm::emitToast
                )
            }

            composable<ArtistRoute> { backEntry ->
                val route = backEntry.toRoute<ArtistRoute>()
                ArtistDetailScreen(
                    artistState = artistDetailState,
                    currentPlayingTrackId = playbackState.currentTrack?.id,
                    likedTrackIds = likedIds,
                    downloadedTrackIds = downloadedIds,
                    playlists = playlists,
                    reduceMotion = reduceMotion,
                    onBack = { navController.popBackStack() },
                    onRetry = { mainVm.loadArtistDetail(route.artistId, route.artistName) },
                    onToggleFollow = mainVm::toggleFollowArtist,
                    onToggleNotify = mainVm::toggleNotifyArtist,
                    onPlayTrack = playTrackWithNotifCheck,
                    onToggleLike = mainVm::toggleLike,
                    onAddToQueue = { mainVm.playbackController.addToQueueNext(it) },
                    onAddTrackToPlaylist = mainVm::addTrackToPlaylist,
                    onCreatePlaylistWithTrack = { name, _ -> mainVm.createPlaylist(name) },
                    onDownloadTrack = mainVm::downloadTrack,
                    onOpenAlbum = { album ->
                        mainVm.loadAlbumDetail(album.id, album.title, album.artistName)
                        navController.navigate(AlbumRoute(album.id, album.title, album.artistName))
                    }
                )
            }

            composable<AlbumRoute> { backEntry ->
                val route = backEntry.toRoute<AlbumRoute>()
                AlbumDetailScreen(
                    albumState = albumDetailState,
                    currentPlayingTrackId = playbackState.currentTrack?.id,
                    likedTrackIds = likedIds,
                    downloadedTrackIds = downloadedIds,
                    playlists = playlists,
                    reduceMotion = reduceMotion,
                    onBack = { navController.popBackStack() },
                    onRetry = { mainVm.loadAlbumDetail(route.albumId, route.titleHint, route.artistHint) },
                    onPlayTrack = playTrackWithNotifCheck,
                    onToggleLike = mainVm::toggleLike,
                    onAddToQueue = { mainVm.playbackController.addToQueueNext(it) },
                    onAddTrackToPlaylist = mainVm::addTrackToPlaylist,
                    onCreatePlaylistWithTrack = { name, _ -> mainVm.createPlaylist(name) },
                    onDownloadTrack = mainVm::downloadTrack,
                    onOpenArtist = { id, name ->
                        mainVm.loadArtistDetail(id, name)
                        navController.navigate(ArtistRoute(id, name))
                    }
                )
            }

            composable<PlaylistRoute> { backEntry ->
                val route = backEntry.toRoute<PlaylistRoute>()
                val playlist = playlists.firstOrNull { it.id == route.playlistId }
                if (playlist == null) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        HyrifyEmptyState(
                            title = "Playlist Tidak Ditemukan",
                            subtitle = "Playlist mungkin telah dihapus.",
                            actionLabel = "Kembali",
                            onAction = { navController.popBackStack() }
                        )
                    }
                } else {
                    PlaylistDetailScreen(
                        playlist = playlist,
                        currentPlayingTrackId = playbackState.currentTrack?.id,
                        onBack = { navController.popBackStack() },
                        onPlayTrack = playTrackWithNotifCheck,
                        onMoveTrack = { from, to -> mainVm.movePlaylistTrack(playlist, from, to) },
                        onRemoveTrack = { trackId -> mainVm.removeTrackFromPlaylist(playlist.id, trackId) },
                        onExportCsv = { mainVm.exportPlaylistCsv(playlist) },
                        onExportM3u = { mainVm.exportPlaylistM3u(playlist) },
                        onExportSuccessToast = mainVm::emitToast
                    )
                }
            }

            composable<PosterStudioRoute> {
                PosterStudioScreen(
                    project = posterProject,
                    selectedLayerId = selectedLayerId,
                    isExporting = isExportingPoster,
                    availableTracks = availablePosterTracks,
                    onBack = { navController.popBackStack() },
                    onSelectPreset = studioVm::applyCompositionPreset,
                    onSelectTrackForPoster = { track -> studioVm.seedPosterFromTrack(track) },
                    onToggleSecondaryTrack = studioVm::toggleSecondaryTrack,
                    onSelectAspectRatio = studioVm::setPosterAspectRatio,
                    onSelectBackgroundMode = studioVm::setPosterBackgroundMode,
                    onSelectPalette = studioVm::setPosterColors,
                    onPhotoPicked = studioVm::setPosterPhotoUri,
                    onChangeCardCornerRadius = studioVm::setCardCornerRadius,
                    onChangeCardShadow = studioVm::setCardShadowIntensity,
                    onSelectTextAlignment = studioVm::setTextAlignment,
                    onSelectFontChoice = studioVm::setFontChoice,
                    onToggleSafeArea = studioVm::toggleSafeAreaGuide,
                    onSelectLayer = studioVm::selectPosterLayer,
                    onAddTextLayer = studioVm::addTextLayer,
                    onUpdateLayer = studioVm::updateLayer,
                    onBringForward = studioVm::bringSelectedLayerForward,
                    onSendBackward = studioVm::sendSelectedLayerBackward,
                    onDeleteLayer = studioVm::deleteSelectedLayer,
                    onExportPng = { studioVm.exportPosterToGallery(asPng = true) },
                    onExportJpg = { studioVm.exportPosterToGallery(asPng = false) },
                    activeLyrics = activeLyricsDoc,
                    isRemovingBg = isRemovingBg,
                    onRemoveBackground = studioVm::removePosterBackground,
                    onClearCutout = studioVm::clearPosterCutout,
                    onPickLyricQuote = studioVm::insertLyricQuote,
                    onExportVideoMp4 = studioVm::exportPosterVideoClip
                )
            }

            composable<BeatStudioRoute> {
                BeatStudioScreen(
                    project = beatProject,
                    isAnalyzing = isAnalyzingBeats,
                    zoom = beatZoom,
                    downloadedTracks = downloadedTracks,
                    localTracks = localTracks,
                    onBack = { navController.popBackStack() },
                    onAnalyzeAudio = studioVm::analyzeAudioSource,
                    onSelectSensitivity = studioVm::setBeatSensitivity,
                    onSetCropRange = studioVm::setBeatCropRange,
                    onToggleSnap = studioVm::toggleSnapToGrid,
                    onZoomChange = studioVm::setBeatZoom,
                    onAddManualMarker = studioVm::addManualMarker,
                    onShiftMarker = studioVm::shiftMarker,
                    onDeleteMarker = studioVm::deleteMarker,
                    onBuildXml = studioVm::buildAlightMotionXml,
                    onBuildCsv = studioVm::buildBeatCsv,
                    onBuildJson = studioVm::buildBeatJson,
                    onExportToast = mainVm::emitToast,
                    activeTrack = playbackState.currentTrack,
                    suggestedTracks = availablePosterTracks,
                    onAnalyzeTrack = studioVm::analyzeTrackForBeats
                )
            }

            composable<SettingsRoute> {
                val storageBytes = remember(downloads) { mainVm.repository.calculateLocalStorageBytes() }
                SettingsScreen(
                    preferences = preferences,
                    audioEffects = audioEffects,
                    storageUsageBytes = storageBytes,
                    onBack = { navController.popBackStack() },
                    onSelectTheme = mainVm::setThemeMode,
                    onSelectSurfaceStyle = mainVm::setSurfaceStyle,
                    onToggleAutoMinimize = mainVm::setAutoMinimizeBubble,
                    onToggleAutoplay = mainVm::setAutoplayEnabled,
                    onChangePreloadSec = mainVm::setPreloadThresholdSec,
                    onToggleReduceMotion = mainVm::setReduceMotion,
                    onToggleHistoryPaused = mainVm::setHistoryPaused,
                    onClearHistory = mainVm::clearListeningHistory,
                    onClearCache = mainVm::clearDownloadsAndCache
                )
            }

            composable<AuthRoute> {
                AuthScreen(
                    authState = authState,
                    onBack = {
                        mainVm.clearAuthFeedback()
                        navController.popBackStack()
                    },
                    onLoginEmail = mainVm::loginWithEmail,
                    onRegisterEmail = mainVm::registerWithEmail,
                    onRequestOtp = mainVm::requestOtp,
                    onVerifyOtp = mainVm::verifyOtp,
                    onGoogleToken = mainVm::completeGoogleSignIn,
                    onGoogleError = { msg -> mainVm.emitToast(msg) }
                )
            }
        }

        // Floating Bottom Stack: Mini Player + Floating Clay Bottom Nav
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 600.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            AnimatedVisibility(
                visible = playbackState.currentTrack != null && !isPlayerExpanded && !isBubbleMinimized,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                MiniPlayerBar(
                    playbackState = playbackState,
                    onExpand = { isPlayerExpanded = true },
                    onTogglePlayPause = { mainVm.playbackController.togglePlayPause() },
                    onNext = { mainVm.playbackController.skipNext() },
                    modifier = Modifier
                        .padding(bottom = if (showBottomBar) 4.dp else 16.dp)
                        .then(if (!showBottomBar) Modifier.navigationBarsPadding() else Modifier)
                )
            }

            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                ClayFloatingBottomNav(
                    items = topLevelRoutes,
                    selectedRouteId = selectedTopId,
                    onSelect = { item ->
                        val dest: Any = when (item.routeId) {
                            "home" -> HomeRoute
                            "search" -> SearchRoute
                            "library" -> LibraryRoute
                            "studios" -> StudiosRoute
                            else -> ProfileRoute
                        }
                        navController.navigate(dest) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }

        // Auto-minimized Dynamic Island Bubble
        AnimatedVisibility(
            visible = playbackState.currentTrack != null && !isPlayerExpanded && isBubbleMinimized,
            enter = if (reduceMotion) EnterTransition.None else scaleIn(
                initialScale = 0.7f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium)
            ) + slideInVertically { it / 2 } + fadeIn(tween(180)),
            exit = if (reduceMotion) ExitTransition.None else scaleOut(
                targetScale = 0.75f,
                animationSpec = tween(160)
            ) + fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = if (showBottomBar) 96.dp else 24.dp)
        ) {
            FloatingPlayerBubble(
                playbackState = playbackState,
                onRestore = {
                    isBubbleMinimized = false
                    isPlayerExpanded = true
                },
                activeLyricLine = activeLyricLine,
                onTogglePlayPause = { mainVm.playbackController.togglePlayPause() },
                onNext = { mainVm.playbackController.skipNext() }
            )
        }

        // Fullscreen Expanded Player + Lyrics + Queue + Audio FX
        AnimatedVisibility(
            visible = isPlayerExpanded && playbackState.currentTrack != null,
            enter = if (reduceMotion) EnterTransition.None else slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(tween(200)),
            exit = if (reduceMotion) ExitTransition.None else slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
            ) + fadeOut(tween(180))
        ) {
            ExpandedPlayerOverlay(
                playbackState = playbackState,
                queue = queue,
                isLiked = playbackState.currentTrack?.id?.let { likedIds.contains(it) } ?: false,
                lyricsState = lyricsState,
                preferences = preferences,
                audioEffects = audioEffects,
                sleepTimer = sleepTimer,
                onDismiss = { isPlayerExpanded = false },
                onTogglePlayPause = { mainVm.playbackController.togglePlayPause() },
                onSeek = { mainVm.playbackController.seekTo(it) },
                onPrevious = { mainVm.playbackController.skipPrevious() },
                onNext = { mainVm.playbackController.skipNext() },
                onToggleShuffle = { mainVm.playbackController.toggleShuffle() },
                onCycleRepeat = { mainVm.playbackController.cycleRepeatMode() },
                onToggleLike = mainVm::toggleLike,
                onMoveQueueItem = { from, to -> mainVm.playbackController.moveQueueItem(from, to) },
                onRemoveQueueItem = { idx -> mainVm.playbackController.removeFromQueue(idx) },
                onClearUpcomingQueue = { mainVm.playbackController.clearUpcomingQueue() },
                onSelectEqEnabled = { mainVm.playbackController.setEqualizerEnabled(it) },
                onSelectEqPreset = { mainVm.playbackController.selectEqualizerPreset(it) },
                onChangeBandLevel = { idx, level -> mainVm.playbackController.setBandLevel(idx, level) },
                onChangeSpeedPitch = { s, p -> mainVm.playbackController.setSpeedAndPitch(s, p) },
                onStartSleepTimer = { mins, fade -> mainVm.playbackController.startSleepTimer(mins, fade) },
                onCancelSleepTimer = { mainVm.playbackController.cancelSleepTimer() },
                onLyricsFontChange = mainVm::setLyricsFontSize,
                onLyricsOffsetChange = mainVm::setLyricsOffsetMs,
                onOpenArtist = { id, name ->
                    mainVm.loadArtistDetail(id, name)
                    navController.navigate(ArtistRoute(id, name))
                },
                onCreatePosterFromTrack = { track, quote ->
                    studioVm.seedPosterFromTrack(track, quote)
                    navController.navigate(PosterStudioRoute)
                },
                onSelectAudioStyle = { style -> mainVm.playbackController.applyAudioStyle(style) },
                translatedLyrics = translatedLyrics,
                isTranslatingLyrics = isTranslatingLyrics,
                showLyricsTranslation = showLyricsTranslation,
                onToggleLyricsTranslation = mainVm::toggleLyricsTranslation
            )
        }
    }

    if (showGuestPrompt) {
        GuestPromptDialog(
            onLoginClick = {
                showGuestPrompt = false
                navController.navigate(AuthRoute)
            },
            onStayGuestClick = {
                showGuestPrompt = false
                mainVm.dismissGuestWarning()
                mainVm.emitToast("Melanjutkan di Mode Tamu. Data lokal Anda tetap tersimpan.")
            }
        )
    }
}
