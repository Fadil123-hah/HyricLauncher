package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlaylistCodec
import com.example.data.repository.AuthOutcome
import com.example.data.repository.HomeFeedData
import com.example.data.repository.HyrifyRepository
import com.example.data.repository.SearchResultsBundle
import com.example.domain.model.AccountState
import com.example.domain.model.Album
import com.example.domain.model.ApiResult
import com.example.domain.model.AppPreferences
import com.example.domain.model.Artist
import com.example.domain.model.DownloadItem
import com.example.domain.model.LyricsDocument
import com.example.domain.model.Playlist
import com.example.domain.model.ThemeMode
import com.example.domain.model.Track
import com.example.domain.model.UiSurfaceStyle
import com.example.media.PlaybackController
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class BootstrapStage {
    LOGO_FADE,
    ASYNC_LOADING,
    READY
}

enum class SearchSuggestionSource {
    HISTORY,
    LIVE_TRACK,
    LIVE_ARTIST,
    CURATED
}

data class SearchSuggestion(
    val text: String,
    val subtitle: String,
    val source: SearchSuggestionSource
)

private val CuratedSearchSuggestions = listOf(
    "Pop Indonesia" to "Genre Populer",
    "Lagu Jawa" to "Kategori Daerah",
    "Denny Caknan" to "Artis Jawa Populer",
    "Ndarboy Genk" to "Artis Koplo & Jawa",
    "Guyon Waton" to "Akustik Jawa",
    "Happy Asmara" to "Dangdut & Jawa",
    "Tulus" to "Artis Pop Indonesia",
    "Nadin Amizah" to "Indie Folk Indonesia",
    "Hindia" to "Indie Alternatif",
    "Bernadya" to "Pop Akustik",
    "Mahalini" to "Pop Balada",
    "Tiara Andini" to "Pop Indonesia",
    "Sheila On 7" to "Pop Rock Indonesia",
    "Dewa 19" to "Rock Legendaris",
    "Fiersa Besari" to "Indie Akustik",
    "Juicy Luicy" to "Pop Indonesia",
    "For Revenge" to "Rock Alternatif",
    "Lofi Chill Beats" to "Fokus & Santai",
    "Indie Senja" to "Suasana Sore",
    "Galau Akustik" to "Suasana Hati",
    "K-Pop Hits" to "Pop Global",
    "Alan Walker" to "Elektronik & EDM",
    "Coldplay" to "Pop Rock Global",
    "Taylor Swift" to "Pop Global"
)

sealed interface UiLoadState<out T> {
    data object Loading : UiLoadState<Nothing>
    data class Success<T>(val data: T) : UiLoadState<T>
    data class Error(val message: String) : UiLoadState<Nothing>
}

data class AuthUiState(
    val isLoading: Boolean = false,
    val otpSentTo: String? = null,
    val pendingOtpEmail: String? = null,
    val otpCountdownSec: Int = 0,
    val message: String? = null,
    val error: String? = null
)

class MainViewModel(
    val repository: HyrifyRepository,
    val playbackController: PlaybackController
) : ViewModel() {

    private val _bootstrapStage = MutableStateFlow(BootstrapStage.LOGO_FADE)
    val bootstrapStage: StateFlow<BootstrapStage> = _bootstrapStage.asStateFlow()

    private val _splashVideoCompleted = MutableStateFlow(false)

    val preferences: StateFlow<AppPreferences> = repository.preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val accountState: StateFlow<AccountState> = repository.preferences.accountStateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AccountState.Guest)

    val isOnline: StateFlow<Boolean> = repository.connectivity.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val likedTracks: StateFlow<List<Track>> = repository.likedTracksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadItem>> = repository.downloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedTracks: StateFlow<List<Track>> = repository.downloadedTracksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<String>> = repository.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val followedArtists: StateFlow<List<Artist>> = repository.followedArtistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listeningEvents = repository.listeningEventsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _localTracks = MutableStateFlow<List<Track>>(emptyList())
    val localTracks: StateFlow<List<Track>> = _localTracks.asStateFlow()

    private val _homeState = MutableStateFlow<UiLoadState<HomeFeedData>>(UiLoadState.Loading)
    val homeState: StateFlow<UiLoadState<HomeFeedData>> = _homeState.asStateFlow()

    private val _selectedGenre = MutableStateFlow("Semua")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _isRefreshingHome = MutableStateFlow(false)
    val isRefreshingHome: StateFlow<Boolean> = _isRefreshingHome.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchState = MutableStateFlow<UiLoadState<SearchResultsBundle>>(
        UiLoadState.Success(SearchResultsBundle())
    )
    val searchState: StateFlow<UiLoadState<SearchResultsBundle>> = _searchState.asStateFlow()

    val searchSuggestions: StateFlow<List<SearchSuggestion>> = combine(
        _searchQuery,
        searchHistory,
        _searchState
    ) { rawQuery, history, state ->
        val q = rawQuery.trim()
        if (q.isBlank()) {
            emptyList()
        } else {
            val lowerQ = q.lowercase()
            val results = mutableListOf<SearchSuggestion>()
            val seen = HashSet<String>()

            fun addUnique(text: String, subtitle: String, source: SearchSuggestionSource) {
                val key = text.trim().lowercase()
                if (key.isNotBlank() && seen.add(key)) {
                    results.add(SearchSuggestion(text.trim(), subtitle, source))
                }
            }

            // 1. Matching saved history first
            history
                .filter { it.lowercase().contains(lowerQ) }
                .take(3)
                .forEach { addUnique(it, "Riwayat pencarian", SearchSuggestionSource.HISTORY) }

            // 2. Live matches from backend / catalog search while typing
            if (state is UiLoadState.Success) {
                state.data.artists.take(3).forEach { artist ->
                    addUnique(artist.name, "Artis", SearchSuggestionSource.LIVE_ARTIST)
                }
                state.data.tracks.take(4).forEach { track ->
                    addUnique(
                        "${track.title} ${track.artistName}".trim(),
                        "Lagu • ${track.artistName}",
                        SearchSuggestionSource.LIVE_TRACK
                    )
                }
            }

            // 3. Curated instant suggestions (prefix match first, then substring)
            val prefixMatches = CuratedSearchSuggestions.filter { (title, _) ->
                title.lowercase().startsWith(lowerQ)
            }
            val containsMatches = CuratedSearchSuggestions.filter { (title, _) ->
                !title.lowercase().startsWith(lowerQ) && title.lowercase().contains(lowerQ)
            }
            (prefixMatches + containsMatches).take(5).forEach { (title, subtitle) ->
                addUnique(title, subtitle, SearchSuggestionSource.CURATED)
            }

            results.take(7)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _artistDetailState = MutableStateFlow<UiLoadState<Pair<Artist, Pair<List<Track>, List<Album>>>>>(
        UiLoadState.Loading
    )
    val artistDetailState: StateFlow<UiLoadState<Pair<Artist, Pair<List<Track>, List<Album>>>>> =
        _artistDetailState.asStateFlow()

    private val _albumDetailState = MutableStateFlow<UiLoadState<Album>>(UiLoadState.Loading)
    val albumDetailState: StateFlow<UiLoadState<Album>> = _albumDetailState.asStateFlow()

    private val _lyricsState = MutableStateFlow<UiLoadState<LyricsDocument>>(UiLoadState.Loading)
    val lyricsState: StateFlow<UiLoadState<LyricsDocument>> = _lyricsState.asStateFlow()

    private val _translatedLyrics = MutableStateFlow<List<String>>(emptyList())
    val translatedLyrics: StateFlow<List<String>> = _translatedLyrics.asStateFlow()

    private val _isTranslatingLyrics = MutableStateFlow(false)
    val isTranslatingLyrics: StateFlow<Boolean> = _isTranslatingLyrics.asStateFlow()

    private val _showLyricsTranslation = MutableStateFlow(false)
    val showLyricsTranslation: StateFlow<Boolean> = _showLyricsTranslation.asStateFlow()

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    private var searchJob: Job? = null
    private var otpJob: Job? = null
    private var lastLoadedLyricsTrackId: String? = null

    init {
        runBootstrapSequence()
        observeActiveTrackForLyrics()
    }

    private fun runBootstrapSequence() {
        viewModelScope.launch {
            val bootstrapWork = launch {
                coroutineScope {
                    val prefsDeferred = async { repository.preferences.preferencesFlow.first() }
                    val accountDeferred = async { repository.preferences.accountStateFlow.first() }
                    val likedDeferred = async { repository.likedTracksFlow.first() }
                    val homeDeferred = async { repository.loadHomeFeed(genreFilter = null, forceRefresh = false) }

                    prefsDeferred.await()
                    accountDeferred.await()
                    likedDeferred.await()
                    when (val res = homeDeferred.await()) {
                        is ApiResult.Success -> _homeState.value = UiLoadState.Success(res.data)
                        is ApiResult.Error -> _homeState.value = UiLoadState.Error(res.message)
                    }
                }
            }
            // Wait for the bundled Hyric Studio MP4 video (~5s) or fallback timeout
            withTimeoutOrNull(6200L) {
                _splashVideoCompleted.first { it }
            }
            if (!bootstrapWork.isCompleted) {
                _bootstrapStage.value = BootstrapStage.ASYNC_LOADING
                bootstrapWork.join()
            }
            _bootstrapStage.value = BootstrapStage.READY
        }
    }

    fun onSplashVideoCompleted() {
        _splashVideoCompleted.value = true
    }

    fun skipSplash() {
        _splashVideoCompleted.value = true
    }

    private fun observeActiveTrackForLyrics() {
        viewModelScope.launch {
            playbackController.playbackState.collect { state ->
                val track = state.currentTrack
                if (track != null && track.id != lastLoadedLyricsTrackId) {
                    lastLoadedLyricsTrackId = track.id
                    loadLyricsForTrack(track)
                }
            }
        }
    }

    fun selectGenre(genre: String) {
        _selectedGenre.value = genre
        loadHome(genreFilter = if (genre == "Semua") null else genre, forceRefresh = true)
    }

    fun refreshHome() {
        val filter = _selectedGenre.value.takeIf { it != "Semua" }
        loadHome(genreFilter = filter, forceRefresh = true)
    }

    private fun loadHome(genreFilter: String?, forceRefresh: Boolean) {
        viewModelScope.launch {
            if (forceRefresh) _isRefreshingHome.value = true else _homeState.value = UiLoadState.Loading
            when (val res = repository.loadHomeFeed(genreFilter, forceRefresh)) {
                is ApiResult.Success -> _homeState.value = UiLoadState.Success(res.data)
                is ApiResult.Error -> _homeState.value = UiLoadState.Error(res.message)
            }
            _isRefreshingHome.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchState.value = UiLoadState.Success(SearchResultsBundle())
            return
        }
        searchJob = viewModelScope.launch {
            delay(320L)
            executeSearch(query)
        }
    }

    fun submitSearch(query: String) {
        val clean = query.trim()
        _searchQuery.value = clean
        searchJob?.cancel()
        if (clean.isBlank()) {
            _searchState.value = UiLoadState.Success(SearchResultsBundle())
            return
        }
        viewModelScope.launch {
            repository.saveSearchHistory(clean)
            executeSearch(clean)
        }
    }

    fun recordSearchSelection(label: String) {
        val clean = label.trim()
        if (clean.isNotBlank()) {
            viewModelScope.launch { repository.saveSearchHistory(clean) }
        }
    }

    private suspend fun executeSearch(query: String) {
        _searchState.value = UiLoadState.Loading
        when (val res = repository.searchCatalog(query)) {
            is ApiResult.Success -> _searchState.value = UiLoadState.Success(res.data)
            is ApiResult.Error -> _searchState.value = UiLoadState.Error(res.message)
        }
    }

    fun deleteSearchHistory(query: String) {
        viewModelScope.launch { repository.deleteSearchHistoryItem(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    fun loadArtistDetail(artistId: String, artistName: String) {
        viewModelScope.launch {
            _artistDetailState.value = UiLoadState.Loading
            when (val res = repository.loadArtistDetail(artistId, artistName)) {
                is ApiResult.Success -> _artistDetailState.value = UiLoadState.Success(res.data)
                is ApiResult.Error -> _artistDetailState.value = UiLoadState.Error(res.message)
            }
        }
    }

    fun toggleFollowArtist(artist: Artist) {
        viewModelScope.launch {
            val updated = repository.toggleArtistFollow(artist)
            val current = _artistDetailState.value
            if (current is UiLoadState.Success) {
                _artistDetailState.value = UiLoadState.Success(updated to current.data.second)
            }
            emitToast(if (updated.isFollowing) "Mengikuti ${updated.name}" else "Berhenti mengikuti ${updated.name}")
        }
    }

    fun toggleNotifyArtist(artist: Artist) {
        viewModelScope.launch {
            val updated = repository.toggleArtistNotification(artist)
            val current = _artistDetailState.value
            if (current is UiLoadState.Success) {
                _artistDetailState.value = UiLoadState.Success(updated to current.data.second)
            }
            emitToast(if (updated.notificationsEnabled) "Notifikasi rilis aktif untuk ${updated.name}" else "Notifikasi rilis dimatikan")
        }
    }

    fun loadAlbumDetail(albumId: String, titleHint: String, artistHint: String) {
        viewModelScope.launch {
            _albumDetailState.value = UiLoadState.Loading
            when (val res = repository.loadAlbumDetail(albumId, titleHint, artistHint)) {
                is ApiResult.Success -> _albumDetailState.value = UiLoadState.Success(res.data)
                is ApiResult.Error -> _albumDetailState.value = UiLoadState.Error(res.message)
            }
        }
    }

    fun loadLyricsForTrack(track: Track) {
        viewModelScope.launch {
            _lyricsState.value = UiLoadState.Loading
            _translatedLyrics.value = emptyList()
            _showLyricsTranslation.value = false
            when (val res = repository.loadLyrics(track)) {
                is ApiResult.Success -> _lyricsState.value = UiLoadState.Success(res.data)
                is ApiResult.Error -> _lyricsState.value = UiLoadState.Error(res.message)
            }
        }
    }

    fun toggleLyricsTranslation() {
        if (_translatedLyrics.value.isNotEmpty()) {
            _showLyricsTranslation.value = !_showLyricsTranslation.value
            return
        }
        val doc = (_lyricsState.value as? UiLoadState.Success)?.data ?: return
        val lines = if (doc.isSynced && doc.lines.isNotEmpty()) {
            doc.lines.map { it.text }
        } else {
            doc.plainLyrics.lines().filter { it.isNotBlank() }
        }
        if (lines.isEmpty()) {
            emitToast("Tidak ada teks lirik untuk diterjemahkan")
            return
        }
        viewModelScope.launch {
            _isTranslatingLyrics.value = true
            when (val res = repository.translateLyricsLines(lines)) {
                is ApiResult.Success -> {
                    _translatedLyrics.value = res.data
                    _showLyricsTranslation.value = true
                }
                is ApiResult.Error -> emitToast(res.message)
            }
            _isTranslatingLyrics.value = false
        }
    }

    fun playTrack(track: Track, contextTracks: List<Track> = listOf(track), label: String = "Hyrify") {
        val dl = downloads.value.firstOrNull {
            it.trackId == track.id && !it.localFilePath.isNullOrBlank()
        }
        val playableTrack = if (dl != null) {
            track.copy(localUri = dl.localFilePath, streamUrl = dl.localFilePath)
        } else {
            track
        }
        playbackController.playTrack(playableTrack, contextTracks, label)
    }

    fun toggleLike(track: Track) {
        viewModelScope.launch {
            val liked = repository.toggleLike(track)
            emitToast(if (liked) "Ditambahkan ke Lagu Disukai" else "Dihapus dari Lagu Disukai")
        }
    }

    fun createPlaylist(name: String, description: String = "") {
        viewModelScope.launch {
            val pl = repository.createPlaylist(name, description)
            emitToast("Playlist \"${pl.name}\" dibuat secara lokal")
        }
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track)
            emitToast("Lagu ditambahkan ke playlist")
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun movePlaylistTrack(playlist: Playlist, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in playlist.tracks.indices || toIndex !in playlist.tracks.indices) return
        val mutable = playlist.tracks.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        viewModelScope.launch {
            repository.savePlaylistTracksOrder(playlist.id, mutable)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            emitToast("Playlist dihapus")
        }
    }

    fun exportPlaylistCsv(playlist: Playlist): String =
        PlaylistCodec.exportToCsv(playlist.name, playlist.tracks)

    fun exportPlaylistM3u(playlist: Playlist): String =
        PlaylistCodec.exportToM3u(playlist.name, playlist.tracks)

    fun importPlaylistFromText(name: String, rawText: String) {
        viewModelScope.launch {
            emitToast("Mencocokkan lagu dengan katalog...")
            when (val res = repository.importPlaylistFromText(name, rawText)) {
                is ApiResult.Success -> emitToast("Berhasil mengimpor ${res.data.tracks.size} lagu ke ${res.data.name}")
                is ApiResult.Error -> emitToast(res.message)
            }
        }
    }

    fun downloadTrack(track: Track) {
        viewModelScope.launch {
            emitToast("Mengunduh ${track.title}...")
            when (val res = repository.downloadTrack(track)) {
                is ApiResult.Success -> emitToast("${track.title} tersimpan untuk offline")
                is ApiResult.Error -> emitToast(res.message)
            }
        }
    }

    fun removeDownload(trackId: String) {
        viewModelScope.launch {
            repository.removeDownload(trackId)
            emitToast("Unduhan dihapus")
        }
    }

    fun scanLocalMusic() {
        viewModelScope.launch {
            val found = repository.scanLocalAudio()
            _localTracks.value = found
            emitToast("Ditemukan ${found.size} file audio lokal")
        }
    }

    // ---------- Settings Actions ----------

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.preferences.setThemeMode(mode) }
    }

    fun setSurfaceStyle(style: UiSurfaceStyle) {
        viewModelScope.launch { repository.preferences.setSurfaceStyle(style) }
    }

    fun setAutoMinimizeBubble(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setAutoMinimizeBubble(enabled) }
    }

    fun setAutoplayEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setAutoplayEnabled(enabled) }
    }

    fun setPreloadThresholdSec(sec: Int) {
        viewModelScope.launch { repository.preferences.setPreloadThresholdSec(sec) }
    }

    fun setLyricsFontSize(sizeSp: Float) {
        viewModelScope.launch { repository.preferences.setLyricsFontSize(sizeSp) }
    }

    fun setLyricsOffsetMs(offsetMs: Long) {
        viewModelScope.launch { repository.preferences.setLyricsOffsetMs(offsetMs) }
    }

    fun setHistoryPaused(paused: Boolean) {
        viewModelScope.launch { repository.preferences.setHistoryPaused(paused) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setReduceMotion(enabled) }
    }

    fun dismissGuestWarning() {
        viewModelScope.launch { repository.preferences.setGuestWarningDismissed(true) }
    }

    fun clearListeningHistory() {
        viewModelScope.launch {
            repository.clearListeningHistory()
            emitToast("Riwayat mendengarkan dibersihkan")
        }
    }

    fun clearDownloadsAndCache() {
        viewModelScope.launch {
            val freed = repository.clearAllDownloadsAndCache()
            val mb = String.format("%.1f MB", freed / (1024f * 1024f))
            emitToast("Cache & unduhan dibersihkan ($mb)")
        }
    }

    // ---------- Auth Actions ----------

    fun loginWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null, message = null) }
            when (val res = repository.loginWithEmail(email, password)) {
                is ApiResult.Success -> when (val outcome = res.data) {
                    is AuthOutcome.LoggedIn -> _authState.update {
                        it.copy(
                            isLoading = false,
                            pendingOtpEmail = null,
                            message = "Selamat datang kembali, ${outcome.session.user.displayName}!"
                        )
                    }
                    is AuthOutcome.OtpRequired -> {
                        _authState.update {
                            it.copy(
                                isLoading = false,
                                otpSentTo = outcome.email,
                                pendingOtpEmail = outcome.email,
                                message = outcome.message
                            )
                        }
                        startOtpCountdown()
                    }
                }
                is ApiResult.Error -> _authState.update {
                    it.copy(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun registerWithEmail(name: String, email: String, password: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null, message = null) }
            when (val res = repository.registerWithEmail(name, email, password)) {
                is ApiResult.Success -> when (val outcome = res.data) {
                    is AuthOutcome.LoggedIn -> _authState.update {
                        it.copy(
                            isLoading = false,
                            pendingOtpEmail = null,
                            message = "Akun berhasil dibuat untuk ${outcome.session.user.displayName}!"
                        )
                    }
                    is AuthOutcome.OtpRequired -> {
                        _authState.update {
                            it.copy(
                                isLoading = false,
                                otpSentTo = outcome.email,
                                pendingOtpEmail = outcome.email,
                                message = outcome.message
                            )
                        }
                        startOtpCountdown()
                    }
                }
                is ApiResult.Error -> _authState.update {
                    it.copy(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun requestOtp(email: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null, message = null) }
            when (val res = repository.requestOtp(email)) {
                is ApiResult.Success -> {
                    _authState.update {
                        it.copy(isLoading = false, otpSentTo = email, message = res.data)
                    }
                    startOtpCountdown()
                }
                is ApiResult.Error -> _authState.update {
                    it.copy(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun verifyOtp(email: String, code: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null, message = null) }
            when (val res = repository.verifyOtp(email, code)) {
                is ApiResult.Success -> _authState.update {
                    it.copy(isLoading = false, pendingOtpEmail = null, message = "Verifikasi OTP berhasil!")
                }
                is ApiResult.Error -> _authState.update {
                    it.copy(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun completeGoogleSignIn(idToken: String, displayName: String, email: String, avatarUrl: String?) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null, message = null) }
            when (val res = repository.completeGoogleSignIn(idToken, displayName, email, avatarUrl)) {
                is ApiResult.Success -> _authState.update {
                    it.copy(isLoading = false, pendingOtpEmail = null, message = "Masuk sebagai ${res.data.user.displayName}")
                }
                is ApiResult.Error -> _authState.update {
                    it.copy(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun clearAuthFeedback() {
        _authState.update { it.copy(error = null, message = null, pendingOtpEmail = null) }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            emitToast("Keluar ke Mode Tamu (data lokal tetap aman)")
        }
    }

    private fun startOtpCountdown() {
        otpJob?.cancel()
        otpJob = viewModelScope.launch {
            for (sec in 60 downTo 0) {
                _authState.update { it.copy(otpCountdownSec = sec) }
                delay(1000L)
            }
        }
    }

    fun emitToast(msg: String) {
        _snackbarMessages.tryEmit(msg)
    }

    class Factory(
        private val repository: HyrifyRepository,
        private val playbackController: PlaybackController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, playbackController) as T
        }
    }
}
