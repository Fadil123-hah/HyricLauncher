package com.dilzx.hyrify.data.local

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.dilzx.hyrify.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Scans audio files stored on the user's device via MediaStore.
 * Never uploads local files anywhere.
 */
object LocalMusicScanner {
    suspend fun scanDeviceAudio(context: Context): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 15000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        runCatching {
            context.contentResolver.query(uri, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol) ?: "Audio Lokal"
                    val artist = cursor.getString(artistCol)?.takeUnless { it == "<unknown>" } ?: "Artis Lokal"
                    val album = cursor.getString(albumCol) ?: "Perangkat"
                    val durationMs = cursor.getLong(durCol)
                    val durSec = (durationMs / 1000L).toInt()
                    val albumId = cursor.getLong(albumIdCol)

                    val contentUri = ContentUris.withAppendedId(uri, id).toString()
                    val artUri = ContentUris.withAppendedId(
                        android.net.Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    ).toString()

                    tracks.add(
                        Track(
                            id = "device_$id",
                            videoId = null,
                            title = title,
                            artist = artist,
                            album = album,
                            duration = "%d:%02d".format(durSec / 60, durSec % 60),
                            durationSec = durSec,
                            thumbnail = artUri,
                            previewUrl = contentUri,
                            source = "local"
                        )
                    )
                }
            }
        }
        tracks
    }
}
