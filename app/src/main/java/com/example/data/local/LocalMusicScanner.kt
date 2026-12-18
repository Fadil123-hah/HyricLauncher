package com.example.data.local

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.example.domain.model.Track
import com.example.domain.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalMusicScanner(private val context: Context) {

    suspend fun scanDeviceAudio(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.IS_MUSIC
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 5000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Audio Lokal"
                    val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" && it.isNotBlank() }
                        ?: "Artis Tidak Diketahui"
                    val album = cursor.getString(albumCol)
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durationCol)

                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val albumArtUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    )

                    tracks.add(
                        Track(
                            id = "local_$id",
                            title = title,
                            artistId = "local_artist_${artist.lowercase().hashCode()}",
                            artistName = artist,
                            albumId = "local_album_$albumId",
                            albumTitle = album,
                            durationMs = durationMs,
                            artworkUrl = albumArtUri.toString(),
                            streamUrl = contentUri.toString(),
                            source = TrackSource.LOCAL,
                            genre = "Lokal",
                            isPlayable = true,
                            localUri = contentUri.toString()
                        )
                    )
                }
            }
        }
        tracks
    }
}

object PlaylistCodec {
    fun exportToCsv(playlistName: String, tracks: List<Track>): String {
        val sb = StringBuilder()
        sb.appendLine("playlist,title,artist,album,duration_ms,source")
        tracks.forEach { t ->
            sb.appendLine(
                listOf(
                    csvEscape(playlistName),
                    csvEscape(t.title),
                    csvEscape(t.artistName),
                    csvEscape(t.albumTitle.orEmpty()),
                    t.durationMs.toString(),
                    t.source.name
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun exportToM3u(playlistName: String, tracks: List<Track>): String {
        val sb = StringBuilder()
        sb.appendLine("#EXTM3U")
        sb.appendLine("#PLAYLIST:$playlistName")
        tracks.forEach { t ->
            val sec = (t.durationMs / 1000L).coerceAtLeast(0L)
            sb.appendLine("#EXTINF:$sec,${t.artistName} - ${t.title}")
            sb.appendLine(t.localUri ?: t.streamUrl ?: "${t.artistName} - ${t.title}")
        }
        return sb.toString()
    }

    /**
     * Parses CSV, M3U, or plain "Artist - Title" / external share text into search queries.
     */
    fun parseImportQueries(rawContent: String): List<Pair<String, String>> {
        val results = mutableListOf<Pair<String, String>>()
        val lines = rawContent.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val firstLower = lines.first().lowercase()
        when {
            firstLower.startsWith("#extm3u") || lines.any { it.startsWith("#EXTINF:") } -> {
                lines.filter { it.startsWith("#EXTINF:") }.forEach { line ->
                    val meta = line.substringAfter(",", "").trim()
                    if (meta.contains(" - ")) {
                        val artist = meta.substringBefore(" - ").trim()
                        val title = meta.substringAfter(" - ").trim()
                        if (title.isNotBlank()) results.add(title to artist)
                    } else if (meta.isNotBlank()) {
                        results.add(meta to "")
                    }
                }
            }
            firstLower.contains("title") && firstLower.contains("artist") -> {
                lines.drop(1).forEach { line ->
                    val cols = splitCsvLine(line)
                    if (cols.size >= 3) {
                        val title = cols[1].trim()
                        val artist = cols[2].trim()
                        if (title.isNotBlank()) results.add(title to artist)
                    } else if (cols.size >= 2) {
                        val title = cols[0].trim()
                        val artist = cols[1].trim()
                        if (title.isNotBlank()) results.add(title to artist)
                    }
                }
            }
            else -> {
                lines.forEach { line ->
                    if (!line.startsWith("#")) {
                        if (line.contains(" - ")) {
                            results.add(line.substringAfter(" - ").trim() to line.substringBefore(" - ").trim())
                        } else {
                            results.add(line to "")
                        }
                    }
                }
            }
        }
        return results
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun splitCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (ch == ',' && !inQuotes) {
                out.add(current.toString())
                current.clear()
            } else {
                current.append(ch)
            }
            i++
        }
        out.add(current.toString())
        return out
    }
}
