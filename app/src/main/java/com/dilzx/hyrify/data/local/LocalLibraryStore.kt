package com.dilzx.hyrify.data.local

import android.content.Context
import com.dilzx.hyrify.data.model.PlaylistItem
import com.dilzx.hyrify.data.model.Track
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class LocalLibrarySnapshot(
    val likedTracks: List<Track> = emptyList(),
    val localPlaylists: List<PlaylistItem> = emptyList(),
    val recentTracks: List<Track> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val guestWarningAcknowledged: Boolean = false
)

/**
 * Atomic JSON local store for Guest & Offline persistence.
 * Survives app restarts and never clears guest data when login dialog is dismissed.
 */
class LocalLibraryStore(context: Context) {
    private val gson = Gson()
    private val storeFile = File(context.filesDir, "hyrify_local_library.json")

    private val _snapshot = MutableStateFlow(readFromDisk())
    val snapshot: StateFlow<LocalLibrarySnapshot> = _snapshot.asStateFlow()

    private fun readFromDisk(): LocalLibrarySnapshot {
        if (!storeFile.exists()) return LocalLibrarySnapshot()
        return runCatching {
            gson.fromJson(storeFile.readText(), LocalLibrarySnapshot::class.java)
                ?: LocalLibrarySnapshot()
        }.getOrDefault(LocalLibrarySnapshot())
    }

    private suspend fun writeToDisk(data: LocalLibrarySnapshot) = withContext(Dispatchers.IO) {
        val tmp = File(storeFile.parentFile, "${storeFile.name}.tmp")
        tmp.writeText(gson.toJson(data))
        tmp.renameTo(storeFile)
    }

    private suspend fun update(transform: (LocalLibrarySnapshot) -> LocalLibrarySnapshot) {
        val next = transform(_snapshot.value)
        _snapshot.value = next
        writeToDisk(next)
    }

    suspend fun toggleLike(track: Track): Boolean {
        var isNowLiked = false
        update { cur ->
            val exists = cur.likedTracks.any { it.id == track.id && track.id.isNotBlank() || (it.title == track.title && it.artist == track.artist) }
            val updated = if (exists) {
                isNowLiked = false
                cur.likedTracks.filterNot { it.id == track.id && track.id.isNotBlank() || (it.title == track.title && it.artist == track.artist) }
            } else {
                isNowLiked = true
                listOf(track) + cur.likedTracks
            }
            cur.copy(likedTracks = updated)
        }
        return isNowLiked
    }

    suspend fun acknowledgeGuestWarning() {
        update { it.copy(guestWarningAcknowledged = true) }
    }

    suspend fun createLocalPlaylist(name: String, description: String = ""): PlaylistItem {
        val item = PlaylistItem(
            id = "local_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            description = description.trim(),
            tracks = emptyList()
        )
        update { it.copy(localPlaylists = listOf(item) + it.localPlaylists) }
        return item
    }

    suspend fun addTrackToLocalPlaylist(playlistId: String, track: Track) {
        update { cur ->
            cur.copy(
                localPlaylists = cur.localPlaylists.map { pl ->
                    if (pl.id == playlistId && pl.tracks.none { it.title == track.title && it.artist == track.artist }) {
                        pl.copy(tracks = pl.tracks + track)
                    } else pl
                }
            )
        }
    }

    suspend fun recordRecent(track: Track) {
        update { cur ->
            val deduped = cur.recentTracks.filterNot { it.title == track.title && it.artist == track.artist }
            cur.copy(recentTracks = (listOf(track) + deduped).take(20))
        }
    }

    suspend fun addSearchQuery(q: String) {
        val clean = q.trim()
        if (clean.isBlank()) return
        update { cur ->
            val deduped = cur.searchHistory.filterNot { it.equals(clean, ignoreCase = true) }
            cur.copy(searchHistory = (listOf(clean) + deduped).take(12))
        }
    }

    suspend fun clearSearchHistory() {
        update { it.copy(searchHistory = emptyList()) }
    }

    fun isLiked(track: Track?): Boolean {
        if (track == null) return false
        return _snapshot.value.likedTracks.any {
            (it.id.isNotBlank() && it.id == track.id) || (it.title == track.title && it.artist == track.artist)
        }
    }
}
