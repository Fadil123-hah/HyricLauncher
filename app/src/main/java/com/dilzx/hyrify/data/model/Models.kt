package com.dilzx.hyrify.data.model

data class Track(
    val id: String = "",
    val videoId: String? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "Single",
    val duration: String = "3:30",
    val durationSec: Int = 0,
    val thumbnail: String = "",
    val previewUrl: String? = null,
    val source: String = "youtube"
)

data class PlayResponse(
    val success: Boolean = false,
    val videoId: String? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "Single",
    val duration: String = "3:30",
    val durationSec: Int = 0,
    val thumbnail: String = "",
    val url: String = "",
    val cached: Boolean = false,
    val provider: String = "",
    val error: String? = null
)

data class SearchResponse(
    val success: Boolean = false,
    val query: String = "",
    val tracks: List<Track> = emptyList()
)

data class ForYouSection(
    val id: String = "",
    val title: String = "",
    val tracks: List<Track> = emptyList()
)

data class ForYouResponse(
    val success: Boolean = false,
    val sections: List<ForYouSection> = emptyList()
)

data class LyricLine(
    val timeMs: Long = 0L,
    val text: String = ""
)

data class LyricsResponse(
    val success: Boolean = false,
    val found: Boolean = false,
    val synced: Boolean = false,
    val lines: List<LyricLine> = emptyList(),
    val plainLyrics: String? = null,
    val source: String = "none"
)

data class ArtistAlbum(
    val id: String = "",
    val title: String = "",
    val thumbnail: String = "",
    val year: String? = null
)

data class ArtistProfile(
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
    val banner: String = "",
    val genre: String = "",
    val trackCount: Int = 0,
    val tracks: List<Track> = emptyList(),
    val albums: List<ArtistAlbum> = emptyList()
)

data class ArtistResponse(
    val success: Boolean = false,
    val artist: ArtistProfile? = null
)

data class RecapTrackStat(
    val title: String = "",
    val artist: String = "",
    val plays: Int = 0,
    val totalSec: Int = 0
)

data class RecapArtistStat(
    val artist: String = "",
    val plays: Int = 0,
    val totalSec: Int = 0
)

data class RecapData(
    val totalListeningMinutes: Int = 0,
    val totalPlays: Int = 0,
    val streakDays: Int = 0,
    val topTracks: List<RecapTrackStat> = emptyList(),
    val topArtists: List<RecapArtistStat> = emptyList()
)

data class RecapResponse(
    val success: Boolean = false,
    val recap: RecapData = RecapData()
)

data class ListeningEventRequest(
    val trackId: String? = null,
    val title: String,
    val artist: String,
    val durationSec: Int,
    val listenedSec: Int,
    val completed: Boolean
)

data class PlaylistItem(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val tracks: List<Track> = emptyList()
)

data class PlaylistsResponse(
    val success: Boolean = false,
    val playlists: List<PlaylistItem> = emptyList()
)

data class AuthUser(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val avatarUrl: String? = null
)

data class AuthResponse(
    val success: Boolean = false,
    val token: String? = null,
    val user: AuthUser? = null,
    val error: String? = null
)
