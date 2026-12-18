package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.repository.HomeFeedData
import com.example.data.repository.SearchResultsBundle
import com.example.domain.model.AccountState
import com.example.domain.model.AppPreferences
import com.example.domain.model.AudioEffectsState
import com.example.domain.model.BeatProject
import com.example.domain.model.PosterCompositionPreset
import com.example.domain.model.PosterProject
import com.example.domain.model.ThemeMode
import com.example.domain.model.Track
import com.example.domain.model.UiSurfaceStyle
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BeatStudioScreen
import com.example.ui.screens.GuestPromptDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PosterStudioScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashAndLoadingScreen
import com.example.ui.theme.HyrifyTheme
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.BootstrapStage
import com.example.ui.viewmodel.SearchSuggestion
import com.example.ui.viewmodel.SearchSuggestionSource
import com.example.ui.viewmodel.UiLoadState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HyrifyRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `splash screen shows logo fade and loading stage`() {
        composeRule.setContent {
            HyrifyTheme(themeMode = ThemeMode.LIGHT) {
                SplashAndLoadingScreen(stage = BootstrapStage.ASYNC_LOADING, reduceMotion = true)
            }
        }
        composeRule.onNodeWithTag("splash_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hyric_loading_stage").assertIsDisplayed()
    }

    @Test
    fun `guest prompt shows login and dont login buttons`() {
        var stayedGuest = false
        composeRule.setContent {
            HyrifyTheme(themeMode = ThemeMode.DARK) {
                GuestPromptDialog(
                    onLoginClick = {},
                    onStayGuestClick = { stayedGuest = true }
                )
            }
        }
        composeRule.onNodeWithTag("guest_prompt_login_button").assertIsDisplayed()
        composeRule.onNodeWithTag("guest_prompt_skip_button").assertIsDisplayed().performClick()
        assertTrue(stayedGuest)
    }

    @Test
    fun `auth register has unchecked terms checkbox and enforces 8 char password`() {
        composeRule.setContent {
            HyrifyTheme(themeMode = ThemeMode.LIGHT) {
                AuthScreen(
                    authState = AuthUiState(),
                    onBack = {},
                    onLoginEmail = { _, _ -> },
                    onRegisterEmail = { _, _, _ -> },
                    onRequestOtp = {},
                    onVerifyOtp = { _, _ -> },
                    onGoogleToken = { _, _, _, _ -> },
                    onGoogleError = {}
                )
            }
        }
        composeRule.onNodeWithTag("auth_mode_daftar").performClick()
        composeRule.onNodeWithTag("auth_terms_checkbox").assertIsOff()
        composeRule.onNodeWithTag("auth_submit_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("auth_name_input").performTextInput("Rizky")
        composeRule.onNodeWithTag("auth_email_input").performTextInput("rizky@example.com")
        composeRule.onNodeWithTag("auth_password_input").performTextInput("1234567")
        composeRule.onNodeWithText("Minimal 8 karakter (7/8)").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_submit_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("auth_password_input").performTextInput("8")
        composeRule.onNodeWithText("Minimal 8 karakter terpenuhi (8 karakter)").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_terms_checkbox").performScrollTo().performClick()
        composeRule.onNodeWithTag("auth_terms_checkbox").assertIsOn()
        composeRule.onNodeWithTag("auth_submit_button").performScrollTo().assertIsEnabled()
    }

    @Test
    fun `settings supports clay 3d and iphone glass modes without exposing private backend api`() {
        var selectedStyle = UiSurfaceStyle.CLAY_3D
        composeRule.setContent {
            HyrifyTheme(themeMode = ThemeMode.DARK, surfaceStyle = UiSurfaceStyle.IPHONE_GLASS) {
                SettingsScreen(
                    preferences = AppPreferences(themeMode = ThemeMode.DARK, surfaceStyle = UiSurfaceStyle.IPHONE_GLASS),
                    audioEffects = AudioEffectsState(),
                    storageUsageBytes = 1024L,
                    onBack = {},
                    onSelectTheme = {},
                    onSelectSurfaceStyle = { selectedStyle = it },
                    onToggleAutoMinimize = {},
                    onToggleAutoplay = {},
                    onChangePreloadSec = {},
                    onToggleReduceMotion = {},
                    onToggleHistoryPaused = {},
                    onClearHistory = {},
                    onClearCache = {}
                )
            }
        }
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("surface_style_clay_3d").assertIsDisplayed().performClick()
        assertTrue(selectedStyle == UiSurfaceStyle.CLAY_3D)
        assertTrue(composeRule.onAllNodesWithText("Endpoint API Backend Hyrify").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `poster studio renders auvalys presets and controls`() {
        var selectedPreset: PosterCompositionPreset? = null
        composeRule.setContent {
            HyrifyTheme(themeMode = ThemeMode.LIGHT, surfaceStyle = UiSurfaceStyle.CLAY_3D) {
                PosterStudioScreen(
                    project = PosterProject(),
                    selectedLayerId = null,
                    isExporting = false,
                    availableTracks = listOf(
                        Track(id = "t1", title = "Tosca Horizon", artistId = "a1", artistName = "Hyrify Artist")
                    ),
                    onBack = {},
                    onSelectPreset = { selectedPreset = it },
                    onSelectTrackForPoster = {},
                    onToggleSecondaryTrack = {},
                    onSelectAspectRatio = {},
                    onSelectBackgroundMode = {},
                    onSelectPalette = { _, _ -> },
                    onPhotoPicked = {},
                    onChangeCardCornerRadius = {},
                    onChangeCardShadow = {},
                    onSelectTextAlignment = {},
                    onSelectFontChoice = {},
                    onToggleSafeArea = {},
                    onSelectLayer = {},
                    onAddTextLayer = {},
                    onUpdateLayer = { _, _ -> },
                    onBringForward = {},
                    onSendBackward = {},
                    onDeleteLayer = {},
                    onExportPng = {},
                    onExportJpg = {}
                )
            }
        }
        composeRule.onNodeWithTag("poster_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("poster_canvas_preview").assertIsDisplayed()
        composeRule.onNodeWithText("Rasio & Latar").performScrollTo()
        composeRule.onNodeWithTag("poster_preset_lyrics").performClick()
        assertTrue(selectedPreset == PosterCompositionPreset.LYRICS)
        composeRule.onNodeWithTag("export_poster_mp4_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `beat studio automatically triggers beat tracking for active track`() {
        var analyzedTrackId: String? = null
        val sampleTrack = Track(id = "hy_auto_1", title = "Tosca Pulse", artistName = "Hyrify")
        composeRule.setContent {
            HyrifyTheme(themeMode = ThemeMode.DARK, surfaceStyle = UiSurfaceStyle.CLAY_3D) {
                BeatStudioScreen(
                    project = BeatProject(),
                    isAnalyzing = false,
                    zoom = 1f,
                    downloadedTracks = emptyList(),
                    localTracks = emptyList(),
                    onBack = {},
                    onAnalyzeAudio = { _, _, _ -> },
                    onSelectSensitivity = {},
                    onSetCropRange = { _, _ -> },
                    onToggleSnap = {},
                    onZoomChange = {},
                    onAddManualMarker = {},
                    onShiftMarker = { _, _ -> },
                    onDeleteMarker = {},
                    onBuildXml = { "" },
                    onBuildCsv = { "" },
                    onBuildJson = { "" },
                    onExportToast = {},
                    activeTrack = sampleTrack,
                    onAnalyzeTrack = { analyzedTrackId = it.id }
                )
            }
        }
        composeRule.onNodeWithTag("beat_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("beat_auto_track_button").assertIsDisplayed()
        assertTrue(analyzedTrackId == "hy_auto_1")
    }

    @Test
    fun `home screen omits greeting slop and surface toggle while showing icon logo`() {
        val sampleTrack = Track(id = "tr1", title = "Samudra Tosca", artistId = "a1", artistName = "Hyrify")
        composeRule.setContent {
            HyrifyTheme(themeMode = ThemeMode.DARK, surfaceStyle = UiSurfaceStyle.CLAY_3D) {
                HomeScreen(
                    homeState = UiLoadState.Success(HomeFeedData(trending = listOf(sampleTrack))),
                    selectedGenre = "Semua",
                    isRefreshing = false,
                    isOnline = true,
                    accountState = AccountState.Guest,
                    currentPlayingTrackId = null,
                    likedTrackIds = emptySet(),
                    downloadedTrackIds = emptySet(),
                    recentlyPlayedTracks = emptyList(),
                    playlists = emptyList(),
                    reduceMotion = true,
                    onSelectGenre = {},
                    onRefresh = {},
                    onPlayTrack = { _, _, _ -> },
                    onToggleLike = {},
                    onAddToQueue = {},
                    onAddTrackToPlaylist = { _, _ -> },
                    onCreatePlaylistWithTrack = { _, _ -> },
                    onDownloadTrack = {},
                    onOpenArtist = { _, _ -> },
                    onOpenAlbum = {},
                    onOpenSettings = {},
                    onOpenAuth = {},
                    onOpenBeatStudio = {},
                    onOpenPosterStudio = {}
                )
            }
        }
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_brand_icon").assertIsDisplayed()
        composeRule.onNodeWithTag("genre_chip_jawa").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("home_surface_toggle").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Pendengar").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `search screen shows browse category cards, history delete, and live suggestions`() {
        var submitted = ""
        var deleted = ""
        composeRule.setContent {
            HyrifyTheme(themeMode = ThemeMode.LIGHT, surfaceStyle = UiSurfaceStyle.CLAY_3D) {
                SearchScreen(
                    query = "",
                    searchState = UiLoadState.Success(SearchResultsBundle()),
                    searchHistory = listOf("Denny Caknan"),
                    searchSuggestions = emptyList(),
                    currentPlayingTrackId = null,
                    likedTrackIds = emptySet(),
                    downloadedTrackIds = emptySet(),
                    playlists = emptyList(),
                    reduceMotion = true,
                    onQueryChange = {},
                    onSubmitSearch = { submitted = it },
                    onDeleteHistoryItem = { deleted = it },
                    onClearHistory = {},
                    onPlayTrack = { _, _, _ -> },
                    onToggleLike = {},
                    onAddToQueue = {},
                    onAddTrackToPlaylist = { _, _ -> },
                    onCreatePlaylistWithTrack = { _, _ -> },
                    onDownloadTrack = {},
                    onOpenArtist = { _, _ -> },
                    onOpenAlbum = {}
                )
            }
        }
        composeRule.onNodeWithTag("history_chip_Denny Caknan").assertIsDisplayed()
        composeRule.onNodeWithTag("delete_history_Denny Caknan").performClick()
        assertTrue(deleted == "Denny Caknan")
        composeRule.onNodeWithTag("category_card_lagu_jawa").performScrollTo().performClick()
        assertTrue(submitted == "Lagu Jawa Populer")
    }

    @Test
    fun `search screen shows auto recommendations while typing`() {
        var pickedSuggestion = ""
        composeRule.setContent {
            HyrifyTheme(themeMode = ThemeMode.DARK, surfaceStyle = UiSurfaceStyle.CLAY_3D) {
                SearchScreen(
                    query = "denny",
                    searchState = UiLoadState.Success(SearchResultsBundle()),
                    searchHistory = listOf("Denny Caknan"),
                    searchSuggestions = listOf(
                        SearchSuggestion("Denny Caknan", "Riwayat pencarian", SearchSuggestionSource.HISTORY),
                        SearchSuggestion("Lagu Jawa", "Kategori Daerah", SearchSuggestionSource.CURATED)
                    ),
                    currentPlayingTrackId = null,
                    likedTrackIds = emptySet(),
                    downloadedTrackIds = emptySet(),
                    playlists = emptyList(),
                    reduceMotion = true,
                    onQueryChange = {},
                    onSubmitSearch = { pickedSuggestion = it },
                    onClearHistory = {},
                    onPlayTrack = { _, _, _ -> },
                    onToggleLike = {},
                    onAddToQueue = {},
                    onAddTrackToPlaylist = { _, _ -> },
                    onCreatePlaylistWithTrack = { _, _ -> },
                    onDownloadTrack = {},
                    onOpenArtist = { _, _ -> },
                    onOpenAlbum = {}
                )
            }
        }
        composeRule.onNodeWithTag("search_suggestions_box").assertIsDisplayed()
        composeRule.onNodeWithTag("search_suggestion_0").performClick()
        assertTrue(pickedSuggestion == "Denny Caknan")
    }
}
