package com.dilzx.hyrify.data.repository

import com.dilzx.hyrify.data.api.ApiClient
import com.dilzx.hyrify.data.model.ArtistProfile
import com.dilzx.hyrify.data.model.AuthResponse
import com.dilzx.hyrify.data.model.ForYouSection
import com.dilzx.hyrify.data.model.ListeningEventRequest
import com.dilzx.hyrify.data.model.LyricsResponse
import com.dilzx.hyrify.data.model.PlayResponse
import com.dilzx.hyrify.data.model.PlaylistItem
import com.dilzx.hyrify.data.model.RecapData
import com.dilzx.hyrify.data.model.Track

class MusicRepository {
    private val api = ApiClient.api

    suspend fun loadForYou(): Result<List<ForYouSection>> = runCatching {
        api.getForYou().sections
    }

    suspend fun loadTrending(): Result<List<Track>> = runCatching {
        api.getTrending().tracks
    }

    suspend fun search(query: String): Result<List<Track>> = runCatching {
        api.searchTracks(query).tracks
    }

    suspend fun resolvePlay(track: Track): Result<PlayResponse> = runCatching {
        val resp = api.resolvePlay(
            query = "${track.title} ${track.artist}",
            videoId = track.videoId,
            title = track.title,
            artist = track.artist,
            thumbnail = track.thumbnail
        )
        if (!resp.success || resp.url.isBlank()) {
            throw IllegalStateException(resp.error ?: "Audio stream tidak tersedia.")
        }
        resp
    }

    suspend fun loadArtist(name: String): Result<ArtistProfile> = runCatching {
        api.getArtist(name).artist ?: throw IllegalStateException("Artis tidak ditemukan.")
    }

    suspend fun loadLyrics(track: Track): Result<LyricsResponse> = runCatching {
        api.getLyrics(track.title, track.artist, track.durationSec.takeIf { it > 0 })
    }

    suspend fun loadRecap(token: String?): Result<RecapData> = runCatching {
        api.getRecap(token?.let { "Bearer $it" }).recap
    }

    suspend fun recordListening(track: Track, listenedSec: Int, completed: Boolean, token: String?) {
        runCatching {
            api.recordEvent(
                ListeningEventRequest(
                    trackId = track.id.ifBlank { track.videoId },
                    title = track.title,
                    artist = track.artist,
                    durationSec = track.durationSec,
                    listenedSec = listenedSec,
                    completed = completed
                ),
                token?.let { "Bearer $it" }
            )
        }
    }

    suspend fun loadPlaylists(token: String?): Result<List<PlaylistItem>> = runCatching {
        api.getPlaylists(token?.let { "Bearer $it" }).playlists
    }

    suspend fun createPlaylist(name: String, description: String, token: String?) = runCatching {
        api.createPlaylist(
            mapOf("name" to name, "description" to description),
            token?.let { "Bearer $it" }
        )
    }

    suspend fun login(email: String, password: String): Result<AuthResponse> = runCatching {
        api.login(mapOf("email" to email, "password" to password))
    }

    suspend fun register(name: String, email: String, password: String): Result<AuthResponse> = runCatching {
        api.register(mapOf("name" to name, "email" to email, "password" to password))
    }
}
