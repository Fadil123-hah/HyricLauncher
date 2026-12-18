package com.example.data.network

import com.example.domain.model.LyricLine
import com.example.domain.model.LyricsDocument
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

// ---------- iTunes Search API (keyless public music catalog + 30s AAC previews + artwork) ----------

interface ITunesApiService {
    @GET("search")
    suspend fun searchTracks(
        @Query("term") term: String,
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 25,
        @Query("country") country: String = "id"
    ): ITunesSearchResponse

    @GET("search")
    suspend fun searchAlbums(
        @Query("term") term: String,
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "album",
        @Query("limit") limit: Int = 15,
        @Query("country") country: String = "id"
    ): ITunesSearchResponse

    @GET("lookup")
    suspend fun lookupById(
        @Query("id") id: String,
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 25
    ): ITunesSearchResponse
}

@JsonClass(generateAdapter = true)
data class ITunesSearchResponse(
    @Json(name = "resultCount") val resultCount: Int = 0,
    @Json(name = "results") val results: List<ITunesItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ITunesItemDto(
    @Json(name = "wrapperType") val wrapperType: String? = null,
    @Json(name = "kind") val kind: String? = null,
    @Json(name = "artistId") val artistId: Long? = null,
    @Json(name = "collectionId") val collectionId: Long? = null,
    @Json(name = "trackId") val trackId: Long? = null,
    @Json(name = "artistName") val artistName: String? = null,
    @Json(name = "collectionName") val collectionName: String? = null,
    @Json(name = "trackName") val trackName: String? = null,
    @Json(name = "previewUrl") val previewUrl: String? = null,
    @Json(name = "artworkUrl100") val artworkUrl100: String? = null,
    @Json(name = "releaseDate") val releaseDate: String? = null,
    @Json(name = "trackTimeMillis") val trackTimeMillis: Long? = null,
    @Json(name = "primaryGenreName") val primaryGenreName: String? = null,
    @Json(name = "trackCount") val trackCount: Int? = null,
    @Json(name = "trackExplicitness") val trackExplicitness: String? = null
)

// ---------- MusicBrainz API (keyless metadata, RateLimit ~1 req/sec + User-Agent) ----------

interface MusicBrainzApiService {
    @GET("artist")
    suspend fun searchArtists(
        @Query("query") query: String,
        @Query("fmt") fmt: String = "json",
        @Query("limit") limit: Int = 10
    ): MbArtistSearchResponse

    @GET("artist/{mbid}")
    suspend fun getArtist(
        @retrofit2.http.Path("mbid") mbid: String,
        @Query("inc") inc: String = "tags+genres+url-rels",
        @Query("fmt") fmt: String = "json"
    ): MbArtistDto
}

@JsonClass(generateAdapter = true)
data class MbArtistSearchResponse(
    @Json(name = "artists") val artists: List<MbArtistDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MbArtistDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "country") val country: String? = null,
    @Json(name = "disambiguation") val disambiguation: String? = null,
    @Json(name = "tags") val tags: List<MbTagDto> = emptyList(),
    @Json(name = "genres") val genres: List<MbTagDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MbTagDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "count") val count: Int = 0
)

// ---------- LRCLIB API (keyless synced & plain lyrics) ----------

interface LrcLibApiService {
    @GET("get")
    suspend fun getLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("duration") durationSeconds: Int? = null
    ): LrcLibDto

    @GET("search")
    suspend fun searchLyrics(
        @Query("q") query: String
    ): List<LrcLibDto>
}

@JsonClass(generateAdapter = true)
data class LrcLibDto(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "trackName") val trackName: String? = null,
    @Json(name = "artistName") val artistName: String? = null,
    @Json(name = "plainLyrics") val plainLyrics: String? = null,
    @Json(name = "syncedLyrics") val syncedLyrics: String? = null
)

object LrcParser {
    private val lineRegex = Regex("""\[(\d{1,3}):(\d{2})(?:\.(\d{1,3}))?](.*)""")

    fun parse(
        trackId: String,
        title: String,
        artist: String,
        syncedLyrics: String?,
        plainLyrics: String?,
        source: String = "LRCLIB"
    ): LyricsDocument {
        val parsedLines = mutableListOf<LyricLine>()
        if (!syncedLyrics.isNullOrBlank()) {
            syncedLyrics.lines().forEach { raw ->
                val trimmed = raw.trim()
                val matches = lineRegex.findAll(trimmed).toList()
                if (matches.isNotEmpty()) {
                    val lyricText = matches.last().groupValues[4].trim()
                    matches.forEach { m ->
                        val min = m.groupValues[1].toLongOrNull() ?: 0L
                        val sec = m.groupValues[2].toLongOrNull() ?: 0L
                        val fracStr = m.groupValues[3]
                        val msFrac = when (fracStr.length) {
                            0 -> 0L
                            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                            else -> (fracStr.take(3).toLongOrNull() ?: 0L)
                        }
                        val totalMs = min * 60_000L + sec * 1_000L + msFrac
                        if (lyricText.isNotEmpty()) {
                            parsedLines.add(LyricLine(startTimeMs = totalMs, text = lyricText))
                        }
                    }
                }
            }
        }
        val sorted = parsedLines.sortedBy { it.startTimeMs }.mapIndexed { index, line ->
            val nextStart = parsedLines.getOrNull(index + 1)?.startTimeMs
            line.copy(endTimeMs = nextStart)
        }
        val plain = plainLyrics?.takeIf { it.isNotBlank() }
            ?: sorted.joinToString("\n") { it.text }
        return LyricsDocument(
            trackId = trackId,
            title = title,
            artist = artist,
            isSynced = sorted.isNotEmpty(),
            plainLyrics = plain,
            lines = sorted,
            source = source
        )
    }

    fun activeLineIndex(lines: List<LyricLine>, positionMs: Long, offsetMs: Long = 0L): Int {
        if (lines.isEmpty()) return -1
        val adjusted = positionMs + offsetMs
        var active = -1
        for (i in lines.indices) {
            if (lines[i].startTimeMs <= adjusted) {
                active = i
            } else {
                break
            }
        }
        return active
    }
}
