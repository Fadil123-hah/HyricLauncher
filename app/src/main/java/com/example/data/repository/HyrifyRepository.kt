package com.example.data.repository

import android.content.Context
import com.example.data.local.CachedFeedEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.FollowedArtistEntity
import com.example.data.local.HyrifyDao
import com.example.data.local.LikedTrackEntity
import com.example.data.local.ListeningEventEntity
import com.example.data.local.LocalMusicScanner
import com.example.data.local.LyricsCacheEntity
import com.example.data.local.PlaylistCodec
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.PreferencesDataStore
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.decodeTrackJson
import com.example.data.local.encodeTrackJson
import com.example.data.local.toDomain
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.network.AuthLoginRequest
import com.example.data.network.AuthRegisterRequest
import com.example.data.network.BackendAlbumDto
import com.example.data.network.BackendArtistDto
import com.example.data.network.BackendAuthResponseDto
import com.example.data.network.BackendPlaylistSummaryDto
import com.example.data.network.BackendTrackDto
import com.example.data.network.BackendTrackEventDto
import com.example.data.network.BackendUploadDto
import com.example.data.network.ConnectivityObserver
import com.example.data.network.GoogleAuthDto
import com.example.data.network.ITunesItemDto
import com.example.data.network.LrcParser
import com.example.data.network.NetworkModule
import com.example.data.network.OtpRequestDto
import com.example.data.network.OtpVerifyDto
import com.example.data.network.RemoveBgRequestDto
import com.example.domain.model.AccountState
import com.example.domain.model.Album
import com.example.domain.model.AnalyticsPeriod
import com.example.domain.model.AnalyticsSummary
import com.example.domain.model.ApiErrorType
import com.example.domain.model.ApiResult
import com.example.domain.model.Artist
import com.example.domain.model.DailyListeningStat
import com.example.domain.model.DownloadItem
import com.example.domain.model.DownloadStatus
import com.example.domain.model.ListeningEvent
import com.example.domain.model.LyricsDocument
import com.example.domain.model.Playlist
import com.example.domain.model.RankedStat
import com.example.domain.model.StreakSummary
import com.example.domain.model.Track
import com.example.domain.model.TrackSource
import com.example.domain.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Response
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class HomeFeedData(
    val trending: List<Track> = emptyList(),
    val forYou: List<Track> = emptyList(),
    val featuredAlbums: List<Album> = emptyList(),
    val fromCache: Boolean = false
)

data class SearchResultsBundle(
    val tracks: List<Track> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val albums: List<Album> = emptyList()
)

sealed interface AuthOutcome {
    data class LoggedIn(val session: AccountState.Authenticated) : AuthOutcome
    data class OtpRequired(val email: String, val message: String) : AuthOutcome
}

class HyrifyRepository(
    private val context: Context,
    private val dao: HyrifyDao,
    val preferences: PreferencesDataStore,
    val connectivity: ConnectivityObserver,
    private val localScanner: LocalMusicScanner
) {
    private val json = Json { ignoreUnknownKeys = true }

    val likedTracksFlow: Flow<List<Track>> = dao.observeLikedTracks().map { list ->
        list.map { it.toDomain() }
    }

    val downloadsFlow: Flow<List<DownloadItem>> = dao.observeDownloads().map { list ->
        list.map { it.toDomain() }
    }

    val downloadedTracksFlow: Flow<List<Track>> = dao.observeDownloads().map { list ->
        list.filter { it.status == DownloadStatus.COMPLETED.name && !it.localFilePath.isNullOrBlank() }
            .map { it.toTrack() }
    }

    val playlistsFlow: Flow<List<Playlist>> = dao.observePlaylists().flatMapLatest { playlists ->
        if (playlists.isEmpty()) {
            flowOf(emptyList())
        } else {
            val flows = playlists.map { pl ->
                dao.observePlaylistTracks(pl.id).map { entries ->
                    pl.toDomain(entries.mapNotNull { decodeTrackJson(it.trackJson) })
                }
            }
            combine(flows) { it.toList() }
        }
    }

    val searchHistoryFlow: Flow<List<String>> = dao.observeSearchHistory().map { list ->
        list.map { it.query }
    }

    val listeningEventsFlow: Flow<List<ListeningEvent>> = dao.observeListeningEvents().map { list ->
        list.map { it.toDomain() }
    }

    val followedArtistsFlow: Flow<List<Artist>> = dao.observeFollowedArtists().map { list ->
        list.map { it.toDomain() }
    }

    fun observeIsLiked(trackId: String): Flow<Boolean> = dao.observeIsLiked(trackId)

    fun observeArtistFollow(artistId: String): Flow<Artist?> =
        dao.observeArtistFollow(artistId).map { it?.toDomain() }

    suspend fun toggleLike(track: Track): Boolean {
        val currentlyLiked = dao.observeIsLiked(track.id).first()
        if (currentlyLiked) {
            dao.deleteLikedTrack(track.id)
            return false
        } else {
            dao.insertLikedTrack(LikedTrackEntity.fromDomain(track))
            return true
        }
    }

    suspend fun createPlaylist(name: String, description: String = ""): Playlist {
        val trimmed = name.trim().ifBlank { "Playlist Baru" }
        val id = "pl_${UUID.randomUUID().toString().take(8)}"
        val entity = PlaylistEntity(
            id = id,
            name = trimmed,
            description = description.trim(),
            coverUrl = null,
            ownerName = "Lokal",
            isOffline = true,
            isPublic = false,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        dao.upsertPlaylist(entity)
        return entity.toDomain(emptyList())
    }

    suspend fun addTrackToPlaylist(playlistId: String, track: Track) {
        val existing = dao.getPlaylistTracksOnce(playlistId)
        if (existing.any { it.trackId == track.id }) return
        val nextPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
        dao.insertPlaylistTrack(
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = track.id,
                position = nextPos,
                trackJson = encodeTrackJson(track)
            )
        )
        // Update playlist timestamp
        val playlists = dao.observePlaylists().first()
        playlists.find { it.id == playlistId }?.let { pl ->
            dao.upsertPlaylist(
                pl.copy(
                    coverUrl = pl.coverUrl ?: track.artworkUrl,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        dao.deleteTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun deletePlaylist(playlistId: String) {
        dao.deleteAllPlaylistTracks(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun savePlaylistTracksOrder(playlistId: String, orderedTracks: List<Track>) {
        dao.deleteAllPlaylistTracks(playlistId)
        orderedTracks.forEachIndexed { idx, track ->
            dao.insertPlaylistTrack(
                PlaylistTrackEntity(
                    playlistId = playlistId,
                    trackId = track.id,
                    position = idx,
                    trackJson = encodeTrackJson(track)
                )
            )
        }
    }

    suspend fun importPlaylistFromText(playlistName: String, rawContent: String): ApiResult<Playlist> {
        val trimmed = rawContent.trim()
        // Support direct Spotify playlist URL / URI via backend entity scraper
        val spotifyRegex = Regex("(?:open\\.spotify\\.com/playlist/|spotify:playlist:)([a-zA-Z0-9]+)")
        val spotifyMatch = spotifyRegex.find(trimmed)
        if (spotifyMatch != null && connectivity.checkCurrentlyOnline()) {
            val spId = spotifyMatch.groupValues[1]
            val (bearer, apiKey) = authHeaders()
            val entityRes = runCatching {
                NetworkModule.hyrifyApi.getMusicEntity(
                    type = "playlist",
                    id = spId,
                    bearer = bearer,
                    apiKey = apiKey
                )
            }.getOrNull()
            val entity = entityRes?.body()?.entity
            if (entity != null && entity.tracks.isNotEmpty()) {
                val resolvedTitle = entity.title?.takeIf { it.isNotBlank() } ?: playlistName
                val playlist = createPlaylist(resolvedTitle, "Diimpor (${entity.tracks.size} lagu)")
                entity.tracks.take(40).forEach { dto ->
                    addTrackToPlaylist(playlist.id, dto.toDomainTrack())
                }
                val tracks = dao.getPlaylistTracksOnce(playlist.id).mapNotNull { decodeTrackJson(it.trackJson) }
                return ApiResult.Success(playlist.copy(tracks = tracks))
            }
        }

        val parsed = PlaylistCodec.parseImportQueries(trimmed)
        if (parsed.isEmpty()) {
            return ApiResult.Error(ApiErrorType.NOT_FOUND, "Tidak ada daftar lagu atau tautan playlist yang dikenali.")
        }
        val playlist = createPlaylist(playlistName, "Diimpor (${parsed.size} item)")
        var matched = 0
        val (bearer, apiKey) = authHeaders()
        for ((title, artist) in parsed.take(30)) {
            val query = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
            val backendMatch = runCatching {
                NetworkModule.hyrifyApi.searchMusic(query = query, type = "songs", bearer = bearer, apiKey = apiKey)
                    .body()?.tracks?.firstOrNull()?.toDomainTrack()
            }.getOrNull()
            val trackToAdd = backendMatch ?: runCatching {
                NetworkModule.itunesApi.searchTracks(term = query, limit = 1).results.firstOrNull()?.toTrack()
            }.getOrNull()
            if (trackToAdd != null) {
                addTrackToPlaylist(playlist.id, trackToAdd)
                matched++
            }
        }
        val tracks = dao.getPlaylistTracksOnce(playlist.id).mapNotNull { decodeTrackJson(it.trackJson) }
        return if (matched == 0) {
            ApiResult.Error(ApiErrorType.NOT_FOUND, "Gagal mencocokkan lagu dengan katalog online.")
        } else {
            ApiResult.Success(playlist.copy(tracks = tracks))
        }
    }

    suspend fun scanLocalAudio(): List<Track> = localScanner.scanDeviceAudio()

    // ---------- Home, Search, Artist, Album, Play Resolver (Private Backend + Public Fallbacks) ----------

    private suspend fun authHeaders(): Pair<String?, String?> {
        val (token, apiKey) = preferences.authCredentialsFlow.first()
        val bearer = token?.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
        return bearer to apiKey?.takeIf { it.isNotBlank() }
    }

    suspend fun resolvePlayableTrack(track: Track): Track {
        if (!track.localUri.isNullOrBlank()) return track
        val existingDl = dao.getDownload(track.id)
        if (existingDl != null && existingDl.status == DownloadStatus.COMPLETED.name && !existingDl.localFilePath.isNullOrBlank()) {
            if (File(existingDl.localFilePath).exists()) {
                return track.copy(
                    localUri = existingDl.localFilePath,
                    streamUrl = existingDl.localFilePath,
                    source = TrackSource.DOWNLOADED,
                    isPlayable = true
                )
            }
        }
        if (!track.streamUrl.isNullOrBlank() && track.source != TrackSource.PREVIEW) {
            return track
        }

        if (connectivity.checkCurrentlyOnline()) {
            val (bearer, apiKey) = authHeaders()
            val videoId = track.externalId ?: track.id.removePrefix("hy_")
            val playRes = runCatching {
                NetworkModule.hyrifyApi.resolvePlay(
                    videoId = videoId,
                    title = track.title,
                    artist = track.artistName,
                    thumbnail = track.artworkUrl.orEmpty(),
                    bearer = bearer,
                    apiKey = apiKey
                )
            }.getOrNull()
            val body = playRes?.body()
            val resolvedUrl = NetworkModule.resolveBackendUrl(body?.url)
            if (playRes?.isSuccessful == true && body?.success == true && !resolvedUrl.isNullOrBlank()) {
                val durMs = parseDurationMs(body.duration).takeIf { it > 0L } ?: track.durationMs
                return track.copy(
                    streamUrl = resolvedUrl,
                    artworkUrl = track.artworkUrl ?: body.thumbnail,
                    durationMs = durMs,
                    source = TrackSource.STREAM,
                    isPlayable = true,
                    unavailableReason = null
                )
            }
        }

        // Return existing preview URL if present, otherwise resolve preview fallback via iTunes
        if (!track.streamUrl.isNullOrBlank()) return track
        if (connectivity.checkCurrentlyOnline()) {
            val preview = runCatching {
                NetworkModule.itunesApi.searchTracks("${track.title} ${track.artistName}", limit = 1)
                    .results.firstOrNull { !it.previewUrl.isNullOrBlank() }
            }.getOrNull()
            if (preview != null) {
                return track.copy(
                    streamUrl = preview.previewUrl,
                    artworkUrl = track.artworkUrl ?: preview.highResArtwork(),
                    durationMs = track.durationMs.takeIf { it > 0L } ?: (preview.trackTimeMillis ?: 30_000L),
                    source = TrackSource.PREVIEW,
                    isPlayable = true,
                    unavailableReason = null
                )
            }
        }
        return track
    }

    suspend fun loadHomeFeed(genreFilter: String? = null, forceRefresh: Boolean = false): ApiResult<HomeFeedData> {
        val cacheKey = "home_${genreFilter ?: "all"}"
        if (!connectivity.checkCurrentlyOnline()) {
            val cached = readCachedHome(cacheKey)
            return if (cached != null) {
                ApiResult.Success(cached.copy(fromCache = true), fromCache = true)
            } else {
                ApiResult.Error(ApiErrorType.NETWORK_ERROR, "Tidak ada koneksi internet dan cache belum tersedia.")
            }
        }

        if (!forceRefresh) {
            readCachedHome(cacheKey)?.let { cached ->
                return ApiResult.Success(cached.copy(fromCache = true), fromCache = true)
            }
        }

        return try {
            coroutineScope {
                val (bearer, apiKey) = authHeaders()
                if (genreFilter == null) {
                    val trendingDef = async {
                        runCatching { NetworkModule.hyrifyApi.getTrending(bearer, apiKey) }.getOrNull()
                    }
                    val forYouDef = async {
                        runCatching { NetworkModule.hyrifyApi.getForYou(bearer = bearer, apiKey = apiKey) }.getOrNull()
                    }
                    val trBody = trendingDef.await()?.takeIf { it.isSuccessful }?.body()
                    val fyBody = forYouDef.await()?.takeIf { it.isSuccessful }?.body()

                    if (trBody != null && trBody.success && (trBody.data.isNotEmpty() || trBody.heroTracks.isNotEmpty())) {
                        val trendingTracks = (trBody.data + trBody.heroTracks)
                            .map { it.toDomainTrack() }
                            .distinctBy { it.id }
                        val forYouTracks = fyBody?.data
                            ?.map { it.toDomainTrack() }
                            ?.filter { fy -> trendingTracks.none { it.id == fy.id } }
                            .orEmpty()
                            .ifEmpty { trendingTracks.reversed() }
                        val featuredAlbums = trBody.featuredPlaylists.map { pl ->
                            Album(
                                id = pl.id ?: UUID.randomUUID().toString(),
                                title = pl.title ?: "Playlist Pilihan",
                                artistId = pl.owner ?: "Hyrify",
                                artistName = pl.owner ?: "Hyrify",
                                coverUrl = pl.thumbnail,
                                totalTracks = pl.tracks.size.coerceAtLeast(pl.totalTracks ?: 12),
                                tracks = pl.tracks.map { it.toDomainTrack() }
                            )
                        }
                        val bundle = HomeFeedData(
                            trending = trendingTracks,
                            forYou = forYouTracks,
                            featuredAlbums = featuredAlbums,
                            fromCache = false
                        )
                        saveCachedHome(cacheKey, bundle)
                        return@coroutineScope ApiResult.Success(bundle, fromCache = false)
                    }
                } else {
                    val genreQuery = when (genreFilter) {
                        "Pop" -> "Pop Indonesia Hits"
                        "Jawa" -> "Lagu Jawa Populer Denny Caknan"
                        "Indie" -> "Indie Indonesia Acoustic"
                        "Elektronik" -> "Electronic Dance Alan Walker"
                        "Lo-Fi" -> "Lofi Chill Beats"
                        "Rock" -> "Indonesian Rock Alternative"
                        else -> genreFilter
                    }
                    val searchRes = runCatching {
                        NetworkModule.hyrifyApi.searchMusic(genreQuery, type = "all", bearer = bearer, apiKey = apiKey)
                    }.getOrNull()?.takeIf { it.isSuccessful }?.body()

                    if (searchRes != null && searchRes.success && searchRes.tracks.isNotEmpty()) {
                        val tracks = searchRes.tracks.map { it.toDomainTrack(genre = genreFilter) }
                        val albums = searchRes.albums.map { it.toDomainAlbum() }
                        val bundle = HomeFeedData(
                            trending = tracks,
                            forYou = tracks.reversed(),
                            featuredAlbums = albums,
                            fromCache = false
                        )
                        saveCachedHome(cacheKey, bundle)
                        return@coroutineScope ApiResult.Success(bundle, fromCache = false)
                    }
                }

                // Resilient public fallback if backend is temporarily unreachable
                val trendingQuery = when (genreFilter) {
                    "Pop" -> "pop hits indonesia"
                    "Jawa" -> "lagu jawa populer"
                    "Indie" -> "indie folk acoustic"
                    "Elektronik" -> "electronic synthwave dance"
                    "Lo-Fi" -> "lofi chill beats"
                    "Rock" -> "alternative rock"
                    else -> "top hits"
                }
                val forYouQuery = when (genreFilter) {
                    "Pop" -> "synth pop"
                    "Jawa" -> "campursari koplo jawa"
                    "Indie" -> "indie pop"
                    "Elektronik" -> "chill electronic"
                    "Lo-Fi" -> "chillhop"
                    "Rock" -> "indie rock"
                    else -> "indonesian indie pop"
                }
                val trendingDef = async { NetworkModule.itunesApi.searchTracks(term = trendingQuery, limit = 16) }
                val forYouDef = async { NetworkModule.itunesApi.searchTracks(term = forYouQuery, limit = 16) }
                val albumsDef = async { NetworkModule.itunesApi.searchAlbums(term = trendingQuery, limit = 10) }

                val trending = trendingDef.await().results.mapNotNull { it.toTrackOrNull() }
                val forYou = forYouDef.await().results.mapNotNull { it.toTrackOrNull() }
                    .filter { fy -> trending.none { it.id == fy.id } }
                    .ifEmpty { trending.reversed() }
                val albums = albumsDef.await().results.mapNotNull { it.toAlbumOrNull() }

                val bundle = HomeFeedData(
                    trending = trending,
                    forYou = forYou,
                    featuredAlbums = albums,
                    fromCache = false
                )
                saveCachedHome(cacheKey, bundle)
                ApiResult.Success(bundle, fromCache = false)
            }
        } catch (t: Throwable) {
            val cached = readCachedHome(cacheKey)
            if (cached != null) {
                ApiResult.Success(cached.copy(fromCache = true), fromCache = true)
            } else {
                mapError(t)
            }
        }
    }

    suspend fun searchCatalog(query: String): ApiResult<SearchResultsBundle> {
        val clean = query.trim()
        if (clean.isBlank()) return ApiResult.Success(SearchResultsBundle())
        if (!connectivity.checkCurrentlyOnline()) {
            return ApiResult.Error(ApiErrorType.NETWORK_ERROR, "Pencarian online membutuhkan koneksi internet.")
        }

        return try {
            coroutineScope {
                val (bearer, apiKey) = authHeaders()
                // Record search activity for personalized backend For You
                async {
                    runCatching {
                        NetworkModule.hyrifyApi.recordMusicActivity(
                            bearer = bearer,
                            apiKey = apiKey,
                            body = BackendTrackEventDto(action = "search", query = clean)
                        )
                    }
                }
                val backendRes = runCatching {
                    NetworkModule.hyrifyApi.searchMusic(query = clean, type = "all", bearer = bearer, apiKey = apiKey)
                }.getOrNull()?.takeIf { it.isSuccessful }?.body()

                if (backendRes != null && backendRes.success &&
                    (backendRes.tracks.isNotEmpty() || backendRes.albums.isNotEmpty() || backendRes.artists.isNotEmpty())
                ) {
                    return@coroutineScope ApiResult.Success(
                        SearchResultsBundle(
                            tracks = backendRes.tracks.map { it.toDomainTrack() },
                            artists = backendRes.artists.map { it.toDomainArtist() },
                            albums = backendRes.albums.map { it.toDomainAlbum() }
                        )
                    )
                }

                // Fallback to iTunes + MusicBrainz if backend rate-limited or offline
                val tracksDef = async { NetworkModule.itunesApi.searchTracks(term = clean, limit = 25) }
                val albumsDef = async { NetworkModule.itunesApi.searchAlbums(term = clean, limit = 12) }
                val mbArtistsDef = async {
                    runCatching {
                        NetworkModule.rateLimitedMusicBrainz { it.searchArtists(clean, limit = 6) }
                    }.getOrNull()
                }

                val tracks = tracksDef.await().results.mapNotNull { it.toTrackOrNull() }
                val albums = albumsDef.await().results.mapNotNull { it.toAlbumOrNull() }
                val trackArtists = tracks
                    .groupBy { it.artistId.ifBlank { it.artistName } }
                    .values
                    .map { group ->
                        val first = group.first()
                        Artist(
                            id = first.artistId.ifBlank { first.artistName },
                            name = first.artistName,
                            avatarUrl = first.artworkUrl,
                            genres = listOfNotNull(first.genre).distinct()
                        )
                    }
                val mbArtists = mbArtistsDef.await()?.artists?.map { mb ->
                    val matchingTrack = tracks.firstOrNull {
                        it.artistName.equals(mb.name, ignoreCase = true)
                    }
                    Artist(
                        id = matchingTrack?.artistId ?: "mb_${mb.id}",
                        name = mb.name,
                        avatarUrl = matchingTrack?.artworkUrl,
                        country = mb.country,
                        bio = mb.disambiguation,
                        genres = (mb.genres + mb.tags).take(4).map { it.name }.filter { it.isNotBlank() }
                    )
                }.orEmpty()

                val mergedArtists = (trackArtists + mbArtists)
                    .distinctBy { it.name.lowercase() }
                    .take(12)

                ApiResult.Success(
                    SearchResultsBundle(
                        tracks = tracks,
                        artists = mergedArtists,
                        albums = albums
                    )
                )
            }
        } catch (t: Throwable) {
            mapError(t)
        }
    }

    suspend fun saveSearchHistory(query: String) {
        val clean = query.trim()
        if (clean.isNotBlank()) {
            dao.insertSearchHistory(SearchHistoryEntity(clean, System.currentTimeMillis()))
        }
    }

    suspend fun clearSearchHistory() = dao.clearSearchHistory()
    suspend fun deleteSearchHistoryItem(query: String) = dao.deleteSearchHistory(query)

    suspend fun loadArtistDetail(artistId: String, artistNameHint: String): ApiResult<Pair<Artist, Pair<List<Track>, List<Album>>>> {
        if (!connectivity.checkCurrentlyOnline()) {
            return ApiResult.Error(ApiErrorType.NETWORK_ERROR, "Tidak dapat memuat profil artis saat offline.")
        }
        return try {
            coroutineScope {
                val (bearer, apiKey) = authHeaders()
                val backendEntity = runCatching {
                    NetworkModule.hyrifyApi.getMusicEntity(
                        type = "artist",
                        id = artistId,
                        title = artistNameHint,
                        artist = artistNameHint,
                        bearer = bearer,
                        apiKey = apiKey
                    )
                }.getOrNull()?.takeIf { it.isSuccessful }?.body()?.entity

                val followState = dao.observeArtistFollow(artistId).first()
                if (backendEntity != null && backendEntity.tracks.isNotEmpty()) {
                    val tracks = backendEntity.tracks.map { it.toDomainTrack() }
                    val albums = backendEntity.albums.map { it.toDomainAlbum() }
                    val artist = Artist(
                        id = artistId,
                        name = backendEntity.name ?: artistNameHint.ifBlank { "Artis" },
                        avatarUrl = backendEntity.thumbnail ?: tracks.firstOrNull()?.artworkUrl,
                        coverUrl = backendEntity.thumbnail ?: tracks.firstOrNull()?.artworkUrl,
                        bio = backendEntity.listeners ?: "Katalog lengkap artis tersedia di Hyrify.",
                        isFollowing = followState?.isFollowing ?: false,
                        notificationsEnabled = followState?.notificationsEnabled ?: false
                    )
                    return@coroutineScope ApiResult.Success(artist to (tracks to albums))
                }

                val tracksDef = async {
                    if (artistId.all { it.isDigit() }) {
                        NetworkModule.itunesApi.lookupById(artistId, entity = "song", limit = 25)
                    } else {
                        NetworkModule.itunesApi.searchTracks(term = artistNameHint, limit = 20)
                    }
                }
                val albumsDef = async {
                    if (artistId.all { it.isDigit() }) {
                        NetworkModule.itunesApi.lookupById(artistId, entity = "album", limit = 12)
                    } else {
                        NetworkModule.itunesApi.searchAlbums(term = artistNameHint, limit = 10)
                    }
                }
                val mbDef = async {
                    runCatching {
                        NetworkModule.rateLimitedMusicBrainz { it.searchArtists(artistNameHint, limit = 3) }
                    }.getOrNull()
                }

                val tracks = tracksDef.await().results.mapNotNull { it.toTrackOrNull() }
                val albums = albumsDef.await().results.mapNotNull { it.toAlbumOrNull() }
                val mbMatch = mbDef.await()?.artists?.firstOrNull()

                val artist = Artist(
                    id = artistId,
                    name = artistNameHint.ifBlank { tracks.firstOrNull()?.artistName ?: "Artis" },
                    avatarUrl = tracks.firstOrNull()?.artworkUrl ?: albums.firstOrNull()?.coverUrl,
                    coverUrl = albums.firstOrNull()?.coverUrl ?: tracks.firstOrNull()?.artworkUrl,
                    country = mbMatch?.country,
                    bio = mbMatch?.disambiguation?.takeIf { it.isNotBlank() }
                        ?: "Katalog musik & rilisan terindeks untuk pemutaran instan.",
                    genres = (mbMatch?.genres.orEmpty() + mbMatch?.tags.orEmpty())
                        .map { it.name }
                        .filter { it.isNotBlank() }
                        .ifEmpty { tracks.mapNotNull { it.genre }.distinct() }
                        .take(5),
                    isFollowing = followState?.isFollowing ?: false,
                    notificationsEnabled = followState?.notificationsEnabled ?: false
                )
                ApiResult.Success(artist to (tracks to albums))
            }
        } catch (t: Throwable) {
            mapError(t)
        }
    }

    suspend fun toggleArtistFollow(artist: Artist): Artist {
        val current = dao.observeArtistFollow(artist.id).first()
        val nextFollowing = !(current?.isFollowing ?: artist.isFollowing)
        val updated = FollowedArtistEntity(
            artistId = artist.id,
            artistName = artist.name,
            avatarUrl = artist.avatarUrl,
            isFollowing = nextFollowing,
            notificationsEnabled = if (nextFollowing) (current?.notificationsEnabled ?: false) else false
        )
        dao.upsertFollowedArtist(updated)
        return artist.copy(
            isFollowing = updated.isFollowing,
            notificationsEnabled = updated.notificationsEnabled
        )
    }

    suspend fun toggleArtistNotification(artist: Artist): Artist {
        val current = dao.observeArtistFollow(artist.id).first()
        val nextNotify = !(current?.notificationsEnabled ?: artist.notificationsEnabled)
        val updated = FollowedArtistEntity(
            artistId = artist.id,
            artistName = artist.name,
            avatarUrl = artist.avatarUrl,
            isFollowing = current?.isFollowing ?: artist.isFollowing || nextNotify,
            notificationsEnabled = nextNotify
        )
        dao.upsertFollowedArtist(updated)
        return artist.copy(
            isFollowing = updated.isFollowing,
            notificationsEnabled = updated.notificationsEnabled
        )
    }

    suspend fun loadAlbumDetail(albumId: String, titleHint: String, artistHint: String): ApiResult<Album> {
        if (!connectivity.checkCurrentlyOnline()) {
            return ApiResult.Error(ApiErrorType.NETWORK_ERROR, "Detail album membutuhkan koneksi internet.")
        }
        return try {
            val (bearer, apiKey) = authHeaders()
            val entityType = if (albumId.startsWith("pl_")) "playlist" else "album"
            val backendEntity = runCatching {
                NetworkModule.hyrifyApi.getMusicEntity(
                    type = entityType,
                    id = albumId,
                    title = titleHint,
                    artist = artistHint,
                    bearer = bearer,
                    apiKey = apiKey
                )
            }.getOrNull()?.takeIf { it.isSuccessful }?.body()?.entity

            if (backendEntity != null && backendEntity.tracks.isNotEmpty()) {
                val tracks = backendEntity.tracks.map { it.toDomainTrack() }
                return ApiResult.Success(
                    Album(
                        id = albumId,
                        title = backendEntity.title ?: titleHint,
                        artistId = backendEntity.owner ?: backendEntity.artist ?: artistHint,
                        artistName = backendEntity.owner ?: backendEntity.artist ?: artistHint,
                        coverUrl = backendEntity.thumbnail ?: tracks.firstOrNull()?.artworkUrl,
                        releaseYear = backendEntity.year?.take(4)?.toIntOrNull(),
                        totalTracks = tracks.size,
                        tracks = tracks
                    )
                )
            }

            val response = if (albumId.all { it.isDigit() }) {
                NetworkModule.itunesApi.lookupById(albumId, entity = "song", limit = 40)
            } else {
                NetworkModule.itunesApi.searchTracks(term = "$titleHint $artistHint", limit = 25)
            }
            val collectionItem = response.results.firstOrNull { it.wrapperType == "collection" }
            val tracks = response.results.mapNotNull { it.toTrackOrNull() }
            val album = Album(
                id = albumId,
                title = collectionItem?.collectionName ?: titleHint,
                artistId = collectionItem?.artistId?.toString() ?: tracks.firstOrNull()?.artistId.orEmpty(),
                artistName = collectionItem?.artistName ?: artistHint.ifBlank { tracks.firstOrNull()?.artistName.orEmpty() },
                coverUrl = collectionItem?.highResArtwork() ?: tracks.firstOrNull()?.artworkUrl,
                releaseYear = collectionItem?.releaseDate?.take(4)?.toIntOrNull(),
                totalTracks = collectionItem?.trackCount ?: tracks.size,
                tracks = tracks
            )
            ApiResult.Success(album)
        } catch (t: Throwable) {
            mapError(t)
        }
    }

    suspend fun getNextRecommendedTrack(currentTrack: Track): Track? {
        if (!connectivity.checkCurrentlyOnline()) {
            val localPool = (dao.observeDownloads().first().filter { it.status == DownloadStatus.COMPLETED.name }.map { it.toTrack() } +
                dao.observeLikedTracks().first().map { it.toDomain() }).distinctBy { it.id }
            return localPool.firstOrNull { it.id != currentTrack.id }
        }
        val (bearer, apiKey) = authHeaders()
        val backendNext = runCatching {
            NetworkModule.hyrifyApi.getAutoplay(
                videoId = currentTrack.externalId ?: currentTrack.id.removePrefix("hy_"),
                title = currentTrack.title,
                artist = currentTrack.artistName,
                bearer = bearer,
                apiKey = apiKey
            ).body()?.data?.firstOrNull { it.title != currentTrack.title }?.toDomainTrack()
        }.getOrNull()
        if (backendNext != null) {
            return resolvePlayableTrack(backendNext)
        }
        val query = currentTrack.genre?.takeIf { it.isNotBlank() } ?: currentTrack.artistName
        val results = runCatching {
            NetworkModule.itunesApi.searchTracks(term = query, limit = 12).results.mapNotNull { it.toTrackOrNull() }
        }.getOrDefault(emptyList())
        return results.firstOrNull { it.id != currentTrack.id && it.isPlayable }
    }

    // ---------- Lyrics (Room cache + LRCLIB) ----------

    suspend fun loadLyrics(track: Track): ApiResult<LyricsDocument> {
        dao.getCachedLyrics(track.id)?.let { cached ->
            return ApiResult.Success(cached.toDomain(), fromCache = true)
        }
        if (!connectivity.checkCurrentlyOnline()) {
            return ApiResult.Error(ApiErrorType.NETWORK_ERROR, "Lirik belum tersimpan untuk pemutaran offline.")
        }

        return try {
            val durationSec = (track.durationMs / 1000L).toInt().takeIf { it > 15 }
            val dto = runCatching {
                NetworkModule.lrcLibApi.getLyrics(
                    trackName = track.title,
                    artistName = track.artistName,
                    durationSeconds = durationSec
                )
            }.getOrNull() ?: NetworkModule.lrcLibApi
                .searchLyrics("${track.title} ${track.artistName}")
                .firstOrNull()

            if (dto == null || (dto.syncedLyrics.isNullOrBlank() && dto.plainLyrics.isNullOrBlank())) {
                ApiResult.Error(ApiErrorType.NOT_FOUND, "Lirik belum tersedia untuk lagu ini.", retryable = false)
            } else {
                val parsed = LrcParser.parse(
                    trackId = track.id,
                    title = track.title,
                    artist = track.artistName,
                    syncedLyrics = dto.syncedLyrics,
                    plainLyrics = dto.plainLyrics,
                    source = "LRCLIB"
                )
                dao.upsertLyrics(LyricsCacheEntity.fromDomain(parsed))
                ApiResult.Success(parsed, fromCache = false)
            }
        } catch (t: Throwable) {
            mapError(t)
        }
    }

    // ---------- Offline Downloads ----------

    suspend fun downloadTrack(track: Track): ApiResult<DownloadItem> = withContext(Dispatchers.IO) {
        if (track.source == TrackSource.LOCAL) {
            return@withContext ApiResult.Error(ApiErrorType.UNSUPPORTED, "Lagu lokal sudah tersimpan di perangkat.")
        }
        val resolvedTrack = resolvePlayableTrack(track)
        val url = resolvedTrack.streamUrl ?: return@withContext ApiResult.Error(
            ApiErrorType.UNSUPPORTED,
            "Sumber audio lagu ini tidak dapat diunduh."
        )

        val dir = File(context.filesDir, "downloads").apply { mkdirs() }
        val safeName = resolvedTrack.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val ext = if (url.contains(".mp3", ignoreCase = true)) "mp3" else "m4a"
        val destFile = File(dir, "$safeName.$ext")

        dao.upsertDownload(
            DownloadEntity(
                trackId = track.id,
                title = track.title,
                artistName = track.artistName,
                artworkUrl = track.artworkUrl,
                localFilePath = null,
                bytesTotal = 0L,
                bytesDownloaded = 0L,
                status = DownloadStatus.DOWNLOADING.name,
                durationMs = track.durationMs,
                albumTitle = track.albumTitle,
                genre = track.genre,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )

        return@withContext try {
            val request = Request.Builder().url(url).build()
            NetworkModule.backendOkHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code}")
                }
                val body = response.body ?: throw IOException("Empty response body")
                val totalBytes = body.contentLength().coerceAtLeast(0L)
                var downloaded = 0L
                val buffer = ByteArray(8 * 1024)
                body.byteStream().use { input ->
                    destFile.outputStream().use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                        }
                    }
                }
                val entity = DownloadEntity(
                    trackId = track.id,
                    title = track.title,
                    artistName = track.artistName,
                    artworkUrl = track.artworkUrl,
                    localFilePath = destFile.absolutePath,
                    bytesTotal = if (totalBytes > 0L) totalBytes else downloaded,
                    bytesDownloaded = downloaded,
                    status = DownloadStatus.COMPLETED.name,
                    durationMs = track.durationMs,
                    albumTitle = track.albumTitle,
                    genre = track.genre,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
                dao.upsertDownload(entity)
                ApiResult.Success(entity.toDomain())
            }
        } catch (t: Throwable) {
            runCatching { destFile.delete() }
            dao.upsertDownload(
                DownloadEntity(
                    trackId = track.id,
                    title = track.title,
                    artistName = track.artistName,
                    artworkUrl = track.artworkUrl,
                    localFilePath = null,
                    bytesTotal = 0L,
                    bytesDownloaded = 0L,
                    status = DownloadStatus.FAILED.name,
                    durationMs = track.durationMs,
                    albumTitle = track.albumTitle,
                    genre = track.genre,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
            mapError(t)
        }
    }

    suspend fun removeDownload(trackId: String) = withContext(Dispatchers.IO) {
        val existing = dao.getDownload(trackId)
        existing?.localFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.deleteDownload(trackId)
    }

    suspend fun clearAllDownloadsAndCache(): Long = withContext(Dispatchers.IO) {
        var freedBytes = 0L
        val dir = File(context.filesDir, "downloads")
        dir.listFiles()?.forEach { file ->
            freedBytes += file.length()
            file.delete()
        }
        val list = dao.observeDownloads().first()
        list.forEach { dao.deleteDownload(it.trackId) }
        context.cacheDir.walkBottomUp().forEach {
            if (it.isFile) {
                freedBytes += it.length()
                it.delete()
            }
        }
        freedBytes
    }

    fun calculateLocalStorageBytes(): Long {
        val downloadsSize = File(context.filesDir, "downloads")
            .walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length() }
        val cacheSize = context.cacheDir
            .walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length() }
        return downloadsSize + cacheSize
    }

    // ---------- Listening Events & Real Analytics / Streak Engine ----------

    suspend fun recordListeningEvent(track: Track, listenedMs: Long, completed: Boolean) {
        val prefs = preferences.preferencesFlow.first()
        if (prefs.historyPaused) return
        if (listenedMs < 8_000L && !completed) return

        dao.insertListeningEvent(
            ListeningEventEntity(
                trackId = track.id,
                trackTitle = track.title,
                artistId = track.artistId,
                artistName = track.artistName,
                genre = track.genre?.takeIf { it.isNotBlank() } ?: "Musik",
                durationListenedMs = listenedMs,
                completed = completed,
                playedAtEpochMs = System.currentTimeMillis()
            )
        )
        runCatching {
            val (bearer, apiKey) = authHeaders()
            NetworkModule.hyrifyApi.recordMusicActivity(
                bearer = bearer,
                apiKey = apiKey,
                body = BackendTrackEventDto(
                    action = "play",
                    videoId = track.externalId ?: track.id.removePrefix("hy_"),
                    title = track.title,
                    artist = track.artistName,
                    thumbnail = track.artworkUrl
                )
            )
        }
    }

    suspend fun clearListeningHistory() = dao.clearListeningHistory()

    fun computeAnalyticsSummary(
        events: List<ListeningEvent>,
        period: AnalyticsPeriod
    ): AnalyticsSummary = AnalyticsCalculator.summarize(events, period)

    // ---------- Creative Tools (RemoveBG & Lyrics Translation) ----------

    suspend fun removePosterBackground(sourceUriOrUrl: String): ApiResult<String> = withContext(Dispatchers.IO) {
        if (!connectivity.checkCurrentlyOnline()) {
            return@withContext ApiResult.Error(ApiErrorType.NETWORK_ERROR, "Hapus background membutuhkan koneksi internet.")
        }
        return@withContext try {
            val (bearer, apiKey) = authHeaders()
            val remoteImageUrl = if (sourceUriOrUrl.startsWith("http://") || sourceUriOrUrl.startsWith("https://")) {
                sourceUriOrUrl
            } else {
                // Upload local content URI as compressed dataUrl if user is logged in
                val authToken = bearer ?: return@withContext ApiResult.Error(
                    ApiErrorType.UNAUTHORIZED,
                    "Masuk ke akun Hyrify atau gunakan mode latar sampul lagu untuk hapus background otomatis."
                )
                val dataUrl = encodeUriToPngDataUrl(Uri.parse(sourceUriOrUrl))
                    ?: return@withContext ApiResult.Error(ApiErrorType.UNKNOWN, "Gagal membaca gambar yang dipilih.")
                val upRes = NetworkModule.hyrifyApi.uploadDataUrl(
                    bearer = authToken,
                    body = BackendUploadDto(dataUrl = dataUrl, category = "poster_removebg")
                )
                val uploadedUrl = NetworkModule.resolveBackendUrl(upRes.body()?.url)
                if (!upRes.isSuccessful || uploadedUrl.isNullOrBlank()) {
                    return@withContext ApiResult.Error(ApiErrorType.UNAVAILABLE, upRes.body()?.error ?: "Gagal mengunggah foto untuk pemrosesan.")
                }
                uploadedUrl
            }

            val rmRes = NetworkModule.hyrifyApi.removeBackground(
                bearer = bearer,
                apiKey = apiKey,
                body = RemoveBgRequestDto(imageUrl = remoteImageUrl)
            )
            val cutoutUrl = rmRes.body()?.directUrl
            if (rmRes.isSuccessful && rmRes.body()?.success == true && !cutoutUrl.isNullOrBlank()) {
                ApiResult.Success(cutoutUrl)
            } else {
                ApiResult.Error(
                    ApiErrorType.UNAVAILABLE,
                    extractBackendError(rmRes) ?: rmRes.body()?.error ?: "Layanan hapus background sedang sibuk."
                )
            }
        } catch (t: Throwable) {
            mapError(t)
        }
    }

    suspend fun translateLyricsLines(lines: List<String>): ApiResult<List<String>> = withContext(Dispatchers.IO) {
        if (lines.isEmpty()) return@withContext ApiResult.Success(emptyList())
        if (!connectivity.checkCurrentlyOnline()) {
            return@withContext ApiResult.Error(ApiErrorType.NETWORK_ERROR, "Terjemahan lirik membutuhkan koneksi internet.")
        }
        return@withContext try {
            val joined = lines.take(40).joinToString("\n")
            val encoded = URLEncoder.encode(joined, "UTF-8")
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=id&dt=t&q=$encoded"
            val req = Request.Builder().url(url).build()
            NetworkModule.backendOkHttpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    return@withContext ApiResult.Error(ApiErrorType.UNAVAILABLE, "Terjemahan belum tersedia saat ini.")
                }
                val raw = res.body?.string().orEmpty()
                val arr = JSONArray(raw).getJSONArray(0)
                val sb = StringBuilder()
                for (i in 0 until arr.length()) {
                    val seg = arr.getJSONArray(i).optString(0)
                    sb.append(seg)
                }
                val translated = sb.toString().split("\n")
                ApiResult.Success(translated)
            }
        } catch (t: Throwable) {
            mapError(t)
        }
    }

    private fun encodeUriToPngDataUrl(uri: Uri): String? {
        return runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
            val maxDim = 960
            val scale = if (raw.width > maxDim || raw.height > maxDim) {
                minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height)
            } else 1f
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
            } else raw
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            if (scaled !== raw) scaled.recycle()
            raw.recycle()
            "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

    // ---------- Optional Account Authentication (Private Backend API) ----------

    suspend fun loginWithEmail(emailOrUsername: String, password: String): ApiResult<AuthOutcome> {
        return try {
            val input = emailOrUsername.trim()
            val req = if (input.contains("@")) {
                AuthLoginRequest(username = input, email = input, password = password)
            } else {
                AuthLoginRequest(username = input, email = "", password = password)
            }
            val res = NetworkModule.hyrifyApi.login(req)
            val body = res.body()
            if (res.isSuccessful && body != null && !body.token.isNullOrBlank()) {
                val u = body.user
                val user = User(
                    id = u?.id?.ifBlank { input } ?: input,
                    email = u?.email?.ifBlank { input } ?: input,
                    displayName = u?.displayName?.takeIf { it.isNotBlank() } ?: u?.username?.ifBlank { input.substringBefore("@") } ?: input.substringBefore("@"),
                    avatarUrl = NetworkModule.resolveBackendUrl(u?.avatar),
                    isVerified = true,
                    provider = "email",
                    apiKey = u?.apiKey
                )
                preferences.saveAuthenticatedUser(user, body.token)
                ApiResult.Success(AuthOutcome.LoggedIn(AccountState.Authenticated(user, body.token)))
            } else {
                val errBody = parseAuthErrorBody(res)
                if (res.code() == 403 && errBody?.requireOtp == true) {
                    val otpEmail = errBody.email ?: input
                    ApiResult.Success(AuthOutcome.OtpRequired(otpEmail, errBody.error ?: "Akun belum diverifikasi. Masukkan kode OTP dari email."))
                } else {
                    ApiResult.Error(
                        if (res.code() == 401) ApiErrorType.UNAUTHORIZED else ApiErrorType.UNAVAILABLE,
                        errBody?.error ?: "Login gagal. Periksa kembali email dan kata sandi Anda."
                    )
                }
            }
        } catch (t: Throwable) {
            mapError(t)
        }
    }

    suspend fun registerWithEmail(name: String, email: String, password: String): ApiResult<AuthOutcome> {
        return try {
            val cleanName = name.trim()
            val derivedUsername = cleanName
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9_]"), "_")
                .trim('_')
                .ifBlank { email.substringBefore("@").lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "_") }
                .take(20)
                .let { if (it.length < 3) "${it}_hyr".take(20) else it }

            val res = NetworkModule.hyrifyApi.register(
                AuthRegisterRequest(username = derivedUsername, email = email.trim(), password = password)
            )
            val body = res.body()
            if (res.isSuccessful && body != null) {
                if (!body.token.isNullOrBlank()) {
                    val u = body.user
                    val user = User(
                        id = u?.id?.ifBlank { email.trim() } ?: email.trim(),
                        email = u?.email?.ifBlank { email.trim() } ?: email.trim(),
                        displayName = u?.displayName?.takeIf { it.isNotBlank() } ?: cleanName,
                        avatarUrl = NetworkModule.resolveBackendUrl(u?.avatar),
                        isVerified = true,
                        provider = "email",
                        apiKey = u?.apiKey
                    )
                    preferences.saveAuthenticatedUser(user, body.token)
                    ApiResult.Success(AuthOutcome.LoggedIn(AccountState.Authenticated(user, body.token)))
                } else {
                    val targetEmail = body.email ?: email.trim()
                    ApiResult.Success(
                        AuthOutcome.OtpRequired(
                            email = targetEmail,
                            message = body.message ?: "Kode OTP telah dikirim ke $targetEmail. Masukkan kode untuk mengaktifkan akun."
                        )
                    )
                }
            } else {
                val errBody = parseAuthErrorBody(res)
                ApiResult.Error(
                    ApiErrorType.UNAVAILABLE,
                    errBody?.error ?: "Registrasi belum berhasil (${res.code()})."
                )
            }
        } catch (t: Throwable) {
            mapError(t)
        }
    }

    suspend fun requestOtp(email: String): ApiResult<String> {
        return try {
            val res = NetworkModule.hyrifyApi.requestOtp(OtpRequestDto(email.trim()))
            if (res.isSuccessful) {
                ApiResult.Success(res.body()?.message ?: "Kode OTP telah dikirim ke $email.")
            } else {
                val err = extractBackendError(res)
                ApiResult.Error(ApiErrorType.UNAVAILABLE, err ?: "Layanan OTP sedang sibuk (${res.code()}).")
            }
        } catch (t: Throwable) {
            mapError(t)
        }
    }

    suspend fun verifyOtp(email: String, code: String): ApiResult<AccountState.Authenticated> {
        return try {
            val res = NetworkModule.hyrifyApi.verifyOtp(OtpVerifyDto(email.trim(), code.trim()))
            val body = res.body()
            if (res.isSuccessful && body != null && !body.token.isNullOrBlank()) {
                val u = body.user
                val user = User(
                    id = u?.id?.ifBlank { email.trim() } ?: email.trim(),
                    email = u?.email?.ifBlank { email.trim() } ?: email.trim(),
                    displayName = u?.displayName?.takeIf { it.isNotBlank() } ?: u?.username?.ifBlank { email.substringBefore("@") } ?: email.substringBefore("@"),
                    avatarUrl = NetworkModule.resolveBackendUrl(u?.avatar),
                    isVerified = true,
                    provider = "otp",
                    apiKey = u?.apiKey
                )
                preferences.saveAuthenticatedUser(user, body.token)
                ApiResult.Success(AccountState.Authenticated(user, body.token))
            } else {
                val errBody = parseAuthErrorBody(res)
                ApiResult.Error(ApiErrorType.UNAUTHORIZED, errBody?.error ?: "Kode OTP tidak valid atau kedaluwarsa.")
            }
        } catch (t: Throwable) {
            mapError(t)
        }
    }

    suspend fun completeGoogleSignIn(idToken: String, displayName: String, email: String, avatarUrl: String?): ApiResult<AccountState.Authenticated> {
        return try {
            val res = NetworkModule.hyrifyApi.googleSignIn(GoogleAuthDto(credential = idToken))
            val body = res.body()
            if (res.isSuccessful && body != null && !body.token.isNullOrBlank()) {
                val u = body.user
                val user = User(
                    id = u?.id?.ifBlank { email } ?: email,
                    email = u?.email?.ifBlank { email } ?: email,
                    displayName = u?.displayName?.takeIf { it.isNotBlank() } ?: displayName,
                    avatarUrl = NetworkModule.resolveBackendUrl(u?.avatar) ?: avatarUrl,
                    isVerified = true,
                    provider = "google",
                    apiKey = u?.apiKey
                )
                preferences.saveAuthenticatedUser(user, body.token)
                ApiResult.Success(AccountState.Authenticated(user, body.token))
            } else {
                val errBody = parseAuthErrorBody(res)
                ApiResult.Error(ApiErrorType.UNAVAILABLE, errBody?.error ?: "Gagal masuk dengan Google (${res.code()}).")
            }
        } catch (t: Throwable) {
            mapError(t)
        }
    }

    suspend fun logout() {
        val (bearer, _) = authHeaders()
        runCatching { NetworkModule.hyrifyApi.logout(bearer) }
        preferences.clearAuth()
    }

    private fun parseAuthErrorBody(res: Response<BackendAuthResponseDto>): BackendAuthResponseDto? {
        return runCatching {
            val raw = res.errorBody()?.string() ?: return null
            val jsonObj = JSONObject(raw)
            BackendAuthResponseDto(
                success = jsonObj.optBoolean("success", false),
                requireOtp = jsonObj.optBoolean("requireOtp", false),
                email = jsonObj.optString("email").takeIf { it.isNotBlank() },
                error = jsonObj.optString("error").takeIf { it.isNotBlank() }
                    ?: jsonObj.optString("message").takeIf { it.isNotBlank() }
            )
        }.getOrNull()
    }

    private fun extractBackendError(res: Response<*>): String? {
        return runCatching {
            val raw = res.errorBody()?.string() ?: return null
            val obj = JSONObject(raw)
            obj.optString("error").takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    // ---------- Helpers ----------

    private suspend fun readCachedHome(key: String): HomeFeedData? {
        val entity = dao.getCachedFeed(key) ?: return null
        return runCatching {
            val cachedTracks = json.decodeFromString<CachedHomePayload>(entity.payloadJson)
            HomeFeedData(
                trending = cachedTracks.trending,
                forYou = cachedTracks.forYou,
                featuredAlbums = cachedTracks.albums,
                fromCache = true
            )
        }.getOrNull()
    }

    private suspend fun saveCachedHome(key: String, bundle: HomeFeedData) {
        val payload = CachedHomePayload(
            trending = bundle.trending,
            forYou = bundle.forYou,
            albums = bundle.featuredAlbums
        )
        dao.upsertCachedFeed(
            CachedFeedEntity(
                key = key,
                payloadJson = json.encodeToString(payload),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    private fun <T> mapError(t: Throwable): ApiResult<T> {
        return when (t) {
            is SocketTimeoutException -> ApiResult.Error(
                ApiErrorType.TIMEOUT,
                "Koneksi timeout. Periksa jaringan lalu coba lagi."
            )
            is HttpException -> when (t.code()) {
                401, 403 -> ApiResult.Error(ApiErrorType.UNAUTHORIZED, "Akses ditolak (${t.code()}).", retryable = false)
                404 -> ApiResult.Error(ApiErrorType.NOT_FOUND, "Data tidak ditemukan.", retryable = false)
                429 -> ApiResult.Error(ApiErrorType.RATE_LIMITED, "Terlalu banyak permintaan. Tunggu sejenak sebelum mencoba lagi.")
                in 500..599 -> ApiResult.Error(ApiErrorType.UNAVAILABLE, "Server sedang sibuk (${t.code()}).")
                else -> ApiResult.Error(ApiErrorType.UNKNOWN, "Kesalahan HTTP ${t.code()}.")
            }
            is IOException -> ApiResult.Error(
                ApiErrorType.NETWORK_ERROR,
                "Tidak dapat menjangkau server. Periksa koneksi internet Anda."
            )
            else -> ApiResult.Error(
                ApiErrorType.UNKNOWN,
                t.localizedMessage ?: "Terjadi kesalahan tidak terduga."
            )
        }
    }
}

@kotlinx.serialization.Serializable
private data class CachedHomePayload(
    val trending: List<Track>,
    val forYou: List<Track>,
    val albums: List<Album>
)

private fun BackendTrackDto.toDomainTrack(genre: String? = null): Track {
    val rawId = videoId?.takeIf { it.isNotBlank() }
        ?: trackId?.takeIf { it.isNotBlank() }
        ?: id?.takeIf { it.isNotBlank() }
        ?: "${title}_${artist}".hashCode().toString()
    val artistDisplay = artist?.takeIf { it.isNotBlank() } ?: artistName?.takeIf { it.isNotBlank() } ?: "Artis Hyrify"
    return Track(
        id = "hy_$rawId",
        externalId = videoId?.takeIf { it.isNotBlank() } ?: trackId?.takeIf { it.isNotBlank() } ?: id,
        title = title?.takeIf { it.isNotBlank() } ?: "Judul Lagu",
        artistId = "art_$artistDisplay",
        artistName = artistDisplay,
        albumTitle = album ?: "Single",
        durationMs = parseDurationMs(duration),
        artworkUrl = NetworkModule.resolveBackendUrl(thumbnail),
        streamUrl = NetworkModule.resolveBackendUrl(url),
        source = TrackSource.STREAM,
        genre = genre,
        releaseYear = year?.take(4)?.toIntOrNull(),
        isPlayable = true
    )
}

private fun BackendAlbumDto.toDomainAlbum(): Album {
    val rawId = id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
    val artistDisplay = artist?.takeIf { it.isNotBlank() } ?: "Artis Hyrify"
    return Album(
        id = rawId,
        title = title?.takeIf { it.isNotBlank() } ?: "Album",
        artistId = "art_$artistDisplay",
        artistName = artistDisplay,
        coverUrl = NetworkModule.resolveBackendUrl(thumbnail),
        releaseYear = year?.take(4)?.toIntOrNull(),
        totalTracks = totalTracks ?: 1
    )
}

private fun BackendArtistDto.toDomainArtist(): Artist {
    val cleanName = name?.takeIf { it.isNotBlank() } ?: "Artis"
    return Artist(
        id = id?.takeIf { it.isNotBlank() } ?: "art_$cleanName",
        name = cleanName,
        avatarUrl = NetworkModule.resolveBackendUrl(thumbnail)
    )
}

fun parseDurationMs(raw: String?): Long {
    if (raw.isNullOrBlank()) return 0L
    val trimmed = raw.trim()
    if (trimmed.contains(":")) {
        val parts = trimmed.split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60L + parts[1]) * 1000L
            3 -> (parts[0] * 3600L + parts[1] * 60L + parts[2]) * 1000L
            else -> 0L
        }
    }
    val numeric = trimmed.toLongOrNull() ?: return 0L
    return if (numeric > 10_000L) numeric else numeric * 1000L
}

private fun ITunesItemDto.highResArtwork(): String? =
    artworkUrl100?.replace("100x100bb", "600x600bb")

private fun ITunesItemDto.toTrackOrNull(): Track? {
    val name = trackName ?: return null
    val artist = artistName ?: return null
    val tid = trackId ?: return null
    return Track(
        id = "itunes_$tid",
        title = name,
        artistId = artistId?.toString() ?: artist.lowercase(),
        artistName = artist,
        albumId = collectionId?.toString(),
        albumTitle = collectionName,
        durationMs = trackTimeMillis ?: 30_000L,
        artworkUrl = highResArtwork(),
        streamUrl = previewUrl,
        source = TrackSource.PREVIEW,
        genre = primaryGenreName,
        releaseYear = releaseDate?.take(4)?.toIntOrNull(),
        explicit = trackExplicitness == "explicit",
        isPlayable = !previewUrl.isNullOrBlank(),
        unavailableReason = if (previewUrl.isNullOrBlank()) "Stream audio belum tersedia" else null
    )
}

private fun ITunesItemDto.toTrack(): Track = toTrackOrNull() ?: Track(
    id = "itunes_${trackId ?: UUID.randomUUID()}",
    title = trackName ?: "Unknown",
    artistName = artistName ?: "Unknown",
    artworkUrl = highResArtwork(),
    streamUrl = previewUrl,
    isPlayable = !previewUrl.isNullOrBlank()
)

private fun ITunesItemDto.toAlbumOrNull(): Album? {
    val cid = collectionId ?: return null
    val title = collectionName ?: return null
    val artist = artistName ?: return null
    return Album(
        id = cid.toString(),
        title = title,
        artistId = artistId?.toString() ?: artist.lowercase(),
        artistName = artist,
        coverUrl = highResArtwork(),
        releaseYear = releaseDate?.take(4)?.toIntOrNull(),
        totalTracks = trackCount ?: 0
    )
}

object AnalyticsCalculator {
    fun summarize(
        allEvents: List<ListeningEvent>,
        period: AnalyticsPeriod,
        nowMs: Long = System.currentTimeMillis()
    ): AnalyticsSummary {
        val cutoffMs = period.days?.let { days ->
            nowMs - days.toLong() * 24L * 60L * 60L * 1000L
        } ?: Long.MIN_VALUE

        val filtered = allEvents.filter { it.playedAtEpochMs >= cutoffMs }
        val totalMs = filtered.sumOf { it.durationListenedMs }
        val totalMinutes = (totalMs / 60_000L).toInt()

        val topGenres = filtered
            .groupBy { it.genre.ifBlank { "Musik" } }
            .map { (genre, list) ->
                RankedStat(
                    name = genre,
                    count = list.size,
                    minutes = (list.sumOf { it.durationListenedMs } / 60_000L).toInt()
                )
            }
            .sortedByDescending { it.minutes * 10 + it.count }
            .take(5)

        val topArtists = filtered
            .groupBy { it.artistName }
            .map { (artist, list) ->
                RankedStat(
                    name = artist,
                    subtitle = "${list.size}x diputar",
                    count = list.size,
                    minutes = (list.sumOf { it.durationListenedMs } / 60_000L).toInt()
                )
            }
            .sortedByDescending { it.count }
            .take(5)

        val topTracks = filtered
            .groupBy { it.trackId }
            .map { (_, list) ->
                val sample = list.first()
                RankedStat(
                    name = sample.trackTitle,
                    subtitle = sample.artistName,
                    count = list.size,
                    minutes = (list.sumOf { it.durationListenedMs } / 60_000L).toInt()
                )
            }
            .sortedByDescending { it.count }
            .take(5)

        // Daily bar chart for the last 7 days inside selected period
        val dayFmt = SimpleDateFormat("EEE", Locale("id", "ID"))
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val eventsByDay = filtered.groupBy { keyFmt.format(Date(it.playedAtEpochMs)) }
        val dailyMinutes = (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val key = keyFmt.format(cal.time)
            val label = dayFmt.format(cal.time).take(3)
            val mins = ((eventsByDay[key]?.sumOf { it.durationListenedMs } ?: 0L) / 60_000L).toInt()
            DailyListeningStat(dayLabel = label, minutes = mins)
        }

        val streak = computeStreak(allEvents, nowMs)

        return AnalyticsSummary(
            period = period,
            totalMinutes = totalMinutes,
            totalPlays = filtered.size,
            uniqueTracks = filtered.map { it.trackId }.distinct().size,
            topGenres = topGenres,
            topArtists = topArtists,
            topTracks = topTracks,
            dailyMinutes = dailyMinutes,
            streak = streak
        )
    }

    fun computeStreak(events: List<ListeningEvent>, nowMs: Long = System.currentTimeMillis()): StreakSummary {
        if (events.isEmpty()) return StreakSummary()
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val distinctDays = events
            .map { ev ->
                val cal = Calendar.getInstance().apply {
                    timeInMillis = ev.playedAtEpochMs
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                cal.timeInMillis
            }
            .distinct()
            .sortedDescending()

        val todayCal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val oneDayMs = 24L * 60L * 60L * 1000L
        val todayStart = todayCal.timeInMillis
        val yesterdayStart = todayStart - oneDayMs

        var currentStreak = 0
        if (distinctDays.first() == todayStart || distinctDays.first() == yesterdayStart) {
            var expected = distinctDays.first()
            for (day in distinctDays) {
                if (day == expected) {
                    currentStreak++
                    expected -= oneDayMs
                } else {
                    break
                }
            }
        }

        // Longest streak across history
        var longest = 0
        var run = 0
        var prev: Long? = null
        for (day in distinctDays.sorted()) {
            if (prev == null || day - prev == oneDayMs) {
                run++
            } else {
                run = 1
            }
            if (run > longest) longest = run
            prev = day
        }

        return StreakSummary(
            currentDays = currentStreak,
            longestDays = longest,
            milestone100Reached = currentStreak >= 100 || longest >= 100,
            lastListenedDayKey = keyFmt.format(Date(distinctDays.first()))
        )
    }
}
