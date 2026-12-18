package com.dilzx.hyrify

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.dilzx.hyrify.data.local.PreferencesManager
import com.dilzx.hyrify.data.model.ArtistProfile
import com.dilzx.hyrify.data.model.ForYouSection
import com.dilzx.hyrify.data.model.LyricsResponse
import com.dilzx.hyrify.data.model.PlaylistItem
import com.dilzx.hyrify.data.model.RecapData
import com.dilzx.hyrify.data.model.Track
import com.dilzx.hyrify.data.repository.MusicRepository
import com.dilzx.hyrify.media.PlayerController
import com.dilzx.hyrify.ui.components.BubbleBottomNav
import com.dilzx.hyrify.ui.components.MainTab
import com.dilzx.hyrify.ui.components.MiniPlayerBar
import com.dilzx.hyrify.ui.screens.ArtistDetailScreen
import com.dilzx.hyrify.ui.screens.AuthSheet
import com.dilzx.hyrify.ui.screens.BeatStudioScreen
import com.dilzx.hyrify.ui.screens.HomeScreen
import com.dilzx.hyrify.ui.screens.LibraryScreen
import com.dilzx.hyrify.ui.screens.PlayerSheet
import com.dilzx.hyrify.ui.screens.PosterStudioScreen
import com.dilzx.hyrify.ui.screens.ProfileScreen
import com.dilzx.hyrify.ui.screens.SearchScreen
import com.dilzx.hyrify.ui.screens.SettingsScreen
import com.dilzx.hyrify.ui.screens.SplashScreen
import com.dilzx.hyrify.ui.theme.HyrifyTheme
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.ThemeMode
import kotlinx.coroutines.launch

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data object Player : OverlayRoute
    data object Settings : OverlayRoute
    data object Auth : OverlayRoute
    data object BeatStudio : OverlayRoute
    data object PosterStudio : OverlayRoute
    data class Artist(val name: String) : OverlayRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HyrifyRoot()
        }
    }
}

@Composable
private fun HyrifyRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { PreferencesManager(context) }
    val repo = remember { MusicRepository() }
    val playerController = remember { PlayerController(context, scope) }

    DisposableEffect(Unit) {
        onDispose { playerController.release() }
    }

    val themeMode by prefs.themeMode.collectAsState(initial = ThemeMode.DARK)
    val authToken by prefs.authToken.collectAsState(initial = null)
    val userName by prefs.userName.collectAsState(initial = null)
    val userEmail by prefs.userEmail.collectAsState(initial = null)
    val playback by playerController.state.collectAsState()

    val isDarkResolved = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var showSplash by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }

    // Home data
    var homeSections by remember { mutableStateOf<List<ForYouSection>>(emptyList()) }
    var trendingTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var homeLoading by remember { mutableStateOf(false) }
    var homeError by remember { mutableStateOf<String?>(null) }

    // Search data
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Track>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    // Auth state
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Artist, Lyrics, Library, Recap
    var artistProfile by remember { mutableStateOf<ArtistProfile?>(null) }
    var artistLoading by remember { mutableStateOf(false) }
    var currentLyrics by remember { mutableStateOf<LyricsResponse?>(null) }
    var playlists by remember { mutableStateOf<List<PlaylistItem>>(emptyList()) }
    var recap by remember { mutableStateOf(RecapData()) }

    fun refreshHome() {
        scope.launch {
            homeLoading = true
            homeError = null
            val tr = repo.loadTrending()
            val fy = repo.loadForYou()
            tr.onSuccess { trendingTracks = it }
            fy.onSuccess { homeSections = it }
            if (tr.isFailure && fy.isFailure) {
                homeError = "Tidak bisa terhubung ke Hyrify API (${Config.BASE_URL}). Pastikan server berjalan."
            }
            homeLoading = false
        }
    }

    fun refreshLibraryAndRecap() {
        scope.launch {
            repo.loadPlaylists(authToken).onSuccess { playlists = it }
            repo.loadRecap(authToken).onSuccess { recap = it }
        }
    }

    fun playTrack(track: Track) {
        scope.launch {
            currentLyrics = null
            playerController.setBuffering(track)
            val resolved = repo.resolvePlay(track)
            resolved.onSuccess { playRes ->
                playerController.playUrl(track, playRes.url)
                repo.recordListening(track, listenedSec = 15, completed = false, token = authToken)
                repo.loadLyrics(track).onSuccess { currentLyrics = it }
                refreshLibraryAndRecap()
            }.onFailure { err ->
                playerController.setError(err.message ?: "Gagal memutar lagu.")
            }
        }
    }

    fun openArtist(name: String) {
        overlay = OverlayRoute.Artist(name)
        scope.launch {
            artistLoading = true
            artistProfile = null
            repo.loadArtist(name).onSuccess { artistProfile = it }
            artistLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshHome()
        refreshLibraryAndRecap()
    }

    HyrifyTheme(themeMode = themeMode) {
        val p = LocalClayPalette.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bg)
        ) {
            if (showSplash) {
                SplashScreen(
                    isDarkTheme = isDarkResolved,
                    onFinished = { showSplash = false }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    when (activeTab) {
                        MainTab.HOME -> HomeScreen(
                            userName = userName,
                            sections = homeSections,
                            trending = trendingTracks,
                            isLoading = homeLoading,
                            errorMessage = homeError,
                            currentTrackId = playback.currentTrack?.id,
                            onPlayTrack = ::playTrack,
                            onOpenArtist = ::openArtist,
                            onOpenSettings = { overlay = OverlayRoute.Settings },
                            onRefresh = ::refreshHome
                        )

                        MainTab.SEARCH -> SearchScreen(
                            query = searchQuery,
                            results = searchResults,
                            isSearching = isSearching,
                            onQueryChange = { searchQuery = it },
                            onSearchSubmit = {
                                if (searchQuery.isNotBlank()) {
                                    scope.launch {
                                        isSearching = true
                                        repo.search(searchQuery).onSuccess { searchResults = it }
                                        isSearching = false
                                    }
                                }
                            },
                            onPlayTrack = ::playTrack,
                            onOpenArtist = ::openArtist
                        )

                        MainTab.LIBRARY -> LibraryScreen(
                            playlists = playlists,
                            onCreatePlaylist = { name ->
                                scope.launch {
                                    repo.createPlaylist(name, "", authToken)
                                    refreshLibraryAndRecap()
                                }
                            },
                            onOpenBeatStudio = { overlay = OverlayRoute.BeatStudio },
                            onOpenPosterStudio = { overlay = OverlayRoute.PosterStudio }
                        )

                        MainTab.PROFILE -> ProfileScreen(
                            userName = userName,
                            userEmail = userEmail,
                            isSignedIn = !authToken.isNullOrBlank(),
                            recap = recap,
                            onOpenAuth = {
                                authError = null
                                overlay = OverlayRoute.Auth
                            },
                            onLogout = {
                                scope.launch {
                                    prefs.clearSession()
                                    refreshLibraryAndRecap()
                                }
                            },
                            onOpenSettings = { overlay = OverlayRoute.Settings }
                        )
                    }

                    // Docked MiniPlayer + Floating Bubble Bottom Nav
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                    ) {
                        MiniPlayerBar(
                            playback = playback,
                            onTogglePlay = { playerController.togglePlayPause() },
                            onOpenPlayer = { overlay = OverlayRoute.Player }
                        )
                        BubbleBottomNav(
                            activeTab = activeTab,
                            onSelect = { activeTab = it }
                        )
                    }

                    // Full-screen Overlay Routes
                    AnimatedVisibility(
                        visible = overlay != OverlayRoute.None,
                        enter = slideInVertically { it / 4 } + fadeIn(),
                        exit = slideOutVertically { it / 4 } + fadeOut()
                    ) {
                        when (overlay) {
                            OverlayRoute.Player -> PlayerSheet(
                                playback = playback,
                                lyrics = currentLyrics,
                                onClose = { overlay = OverlayRoute.None },
                                onTogglePlay = { playerController.togglePlayPause() },
                                onSeek = { playerController.seekTo(it) },
                                onOpenArtist = { name -> openArtist(name) },
                                onOpenBeatStudio = { overlay = OverlayRoute.BeatStudio },
                                onOpenPosterStudio = { overlay = OverlayRoute.PosterStudio }
                            )
                            OverlayRoute.Settings -> SettingsScreen(
                                themeMode = themeMode,
                                onSelectTheme = { mode -> scope.launch { prefs.setThemeMode(mode) } },
                                onBack = { overlay = OverlayRoute.None }
                            )
                            OverlayRoute.Auth -> AuthSheet(
                                isLoading = authLoading,
                                errorMessage = authError,
                                onLogin = { email, pass ->
                                    scope.launch {
                                        authLoading = true
                                        authError = null
                                        val res = repo.login(email, pass)
                                        res.onSuccess { resp ->
                                            val tok = resp.token
                                            val usr = resp.user
                                            if (resp.success && tok != null && usr != null) {
                                                prefs.saveSession(tok, usr.name, usr.email)
                                                overlay = OverlayRoute.None
                                                refreshLibraryAndRecap()
                                            } else {
                                                authError = resp.error ?: "Login gagal."
                                            }
                                        }.onFailure { authError = it.message ?: "Gagal menghubungi server." }
                                        authLoading = false
                                    }
                                },
                                onRegister = { name, email, pass ->
                                    scope.launch {
                                        authLoading = true
                                        authError = null
                                        val res = repo.register(name, email, pass)
                                        res.onSuccess { resp ->
                                            val tok = resp.token
                                            val usr = resp.user
                                            if (resp.success && tok != null && usr != null) {
                                                prefs.saveSession(tok, usr.name, usr.email)
                                                overlay = OverlayRoute.None
                                                refreshLibraryAndRecap()
                                            } else {
                                                authError = resp.error ?: "Registrasi gagal."
                                            }
                                        }.onFailure { authError = it.message ?: "Gagal menghubungi server." }
                                        authLoading = false
                                    }
                                },
                                onClose = { overlay = OverlayRoute.None }
                            )
                            OverlayRoute.BeatStudio -> BeatStudioScreen(
                                playback = playback,
                                onBack = { overlay = OverlayRoute.None }
                            )
                            OverlayRoute.PosterStudio -> PosterStudioScreen(
                                track = playback.currentTrack,
                                onBack = { overlay = OverlayRoute.None }
                            )
                            is OverlayRoute.Artist -> ArtistDetailScreen(
                                artist = artistProfile,
                                isLoading = artistLoading,
                                onBack = { overlay = OverlayRoute.None },
                                onPlayTrack = ::playTrack
                            )
                            OverlayRoute.None -> Unit
                        }
                    }
                }
            }
        }
    }
}
