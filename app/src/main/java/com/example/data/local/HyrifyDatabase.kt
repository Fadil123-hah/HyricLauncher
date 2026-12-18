package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.domain.model.Artist
import com.example.domain.model.DownloadItem
import com.example.domain.model.DownloadStatus
import com.example.domain.model.ListeningEvent
import com.example.domain.model.LyricLine
import com.example.domain.model.LyricsDocument
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import com.example.domain.model.TrackSource
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val roomJson = Json { ignoreUnknownKeys = true }

@Entity(tableName = "liked_tracks")
data class LikedTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val albumId: String?,
    val albumTitle: String?,
    val durationMs: Long,
    val artworkUrl: String?,
    val streamUrl: String?,
    val source: String,
    val genre: String?,
    val releaseYear: Int?,
    val localUri: String?,
    val likedAtEpochMs: Long
) {
    fun toDomain() = Track(
        id = id,
        title = title,
        artistId = artistId,
        artistName = artistName,
        albumId = albumId,
        albumTitle = albumTitle,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        source = runCatching { TrackSource.valueOf(source) }.getOrDefault(TrackSource.STREAM),
        genre = genre,
        releaseYear = releaseYear,
        isPlayable = !streamUrl.isNullOrBlank() || !localUri.isNullOrBlank(),
        localUri = localUri
    )

    companion object {
        fun fromDomain(track: Track) = LikedTrackEntity(
            id = track.id,
            title = track.title,
            artistId = track.artistId,
            artistName = track.artistName,
            albumId = track.albumId,
            albumTitle = track.albumTitle,
            durationMs = track.durationMs,
            artworkUrl = track.artworkUrl,
            streamUrl = track.streamUrl,
            source = track.source.name,
            genre = track.genre,
            releaseYear = track.releaseYear,
            localUri = track.localUri,
            likedAtEpochMs = System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val coverUrl: String?,
    val ownerName: String,
    val isOffline: Boolean,
    val isPublic: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackEntity(
    val playlistId: String,
    val trackId: String,
    val position: Int,
    val trackJson: String
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artistName: String,
    val artworkUrl: String?,
    val localFilePath: String?,
    val bytesTotal: Long,
    val bytesDownloaded: Long,
    val status: String,
    val durationMs: Long,
    val albumTitle: String?,
    val genre: String?,
    val updatedAtEpochMs: Long
) {
    fun toDomain() = DownloadItem(
        trackId = trackId,
        title = title,
        artistName = artistName,
        artworkUrl = artworkUrl,
        localFilePath = localFilePath,
        bytesTotal = bytesTotal,
        bytesDownloaded = bytesDownloaded,
        status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED)
    )

    fun toTrack() = Track(
        id = trackId,
        title = title,
        artistName = artistName,
        albumTitle = albumTitle,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        streamUrl = localFilePath,
        source = TrackSource.DOWNLOADED,
        genre = genre,
        isPlayable = !localFilePath.isNullOrBlank(),
        localUri = localFilePath
    )
}

@Entity(tableName = "lyrics_cache")
data class LyricsCacheEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val isSynced: Boolean,
    val plainLyrics: String,
    val linesJson: String,
    val source: String,
    val cachedAtEpochMs: Long
) {
    fun toDomain(): LyricsDocument {
        val lines = runCatching {
            roomJson.decodeFromString<List<LyricLine>>(linesJson)
        }.getOrDefault(emptyList())
        return LyricsDocument(
            trackId = trackId,
            title = title,
            artist = artist,
            isSynced = isSynced,
            plainLyrics = plainLyrics,
            lines = lines,
            source = source
        )
    }

    companion object {
        fun fromDomain(doc: LyricsDocument) = LyricsCacheEntity(
            trackId = doc.trackId,
            title = doc.title,
            artist = doc.artist,
            isSynced = doc.isSynced,
            plainLyrics = doc.plainLyrics,
            linesJson = roomJson.encodeToString(doc.lines),
            source = doc.source,
            cachedAtEpochMs = System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "listening_events")
data class ListeningEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val trackId: String,
    val trackTitle: String,
    val artistId: String,
    val artistName: String,
    val genre: String,
    val durationListenedMs: Long,
    val completed: Boolean,
    val playedAtEpochMs: Long
) {
    fun toDomain() = ListeningEvent(
        id = id,
        trackId = trackId,
        trackTitle = trackTitle,
        artistId = artistId,
        artistName = artistName,
        genre = genre,
        durationListenedMs = durationListenedMs,
        completed = completed,
        playedAtEpochMs = playedAtEpochMs
    )
}

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAtEpochMs: Long
)

@Entity(tableName = "followed_artists")
data class FollowedArtistEntity(
    @PrimaryKey val artistId: String,
    val artistName: String,
    val avatarUrl: String?,
    val isFollowing: Boolean,
    val notificationsEnabled: Boolean
) {
    fun toDomain() = Artist(
        id = artistId,
        name = artistName,
        avatarUrl = avatarUrl,
        isFollowing = isFollowing,
        notificationsEnabled = notificationsEnabled
    )
}

@Entity(tableName = "cached_feed")
data class CachedFeedEntity(
    @PrimaryKey val key: String,
    val payloadJson: String,
    val updatedAtEpochMs: Long
)

@Dao
interface HyrifyDao {
    // Liked Tracks
    @Query("SELECT * FROM liked_tracks ORDER BY likedAtEpochMs DESC")
    fun observeLikedTracks(): Flow<List<LikedTrackEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM liked_tracks WHERE id = :trackId)")
    fun observeIsLiked(trackId: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLikedTrack(entity: LikedTrackEntity)

    @Query("DELETE FROM liked_tracks WHERE id = :trackId")
    suspend fun deleteLikedTrack(trackId: String)

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY updatedAtEpochMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observePlaylistTracks(playlistId: String): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistTracksOnce(playlistId: String): List<PlaylistTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrack(entry: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun deleteTrackFromPlaylist(playlistId: String, trackId: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deleteAllPlaylistTracks(playlistId: String)

    // Downloads
    @Query("SELECT * FROM downloads ORDER BY updatedAtEpochMs DESC")
    fun observeDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE trackId = :trackId LIMIT 1")
    suspend fun getDownload(trackId: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(download: DownloadEntity)

    @Query("DELETE FROM downloads WHERE trackId = :trackId")
    suspend fun deleteDownload(trackId: String)

    // Lyrics Cache
    @Query("SELECT * FROM lyrics_cache WHERE trackId = :trackId LIMIT 1")
    suspend fun getCachedLyrics(trackId: String): LyricsCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyrics(entity: LyricsCacheEntity)

    // Listening Events
    @Query("SELECT * FROM listening_events ORDER BY playedAtEpochMs DESC")
    fun observeListeningEvents(): Flow<List<ListeningEventEntity>>

    @Query("SELECT * FROM listening_events ORDER BY playedAtEpochMs DESC LIMIT :limit")
    suspend fun getRecentListeningEvents(limit: Int = 50): List<ListeningEventEntity>

    @Insert
    suspend fun insertListeningEvent(event: ListeningEventEntity)

    @Query("DELETE FROM listening_events")
    suspend fun clearListeningHistory()

    // Search History
    @Query("SELECT * FROM search_history ORDER BY searchedAtEpochMs DESC LIMIT 15")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteSearchHistory(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    // Followed Artists
    @Query("SELECT * FROM followed_artists WHERE artistId = :artistId LIMIT 1")
    fun observeArtistFollow(artistId: String): Flow<FollowedArtistEntity?>

    @Query("SELECT * FROM followed_artists WHERE isFollowing = 1")
    fun observeFollowedArtists(): Flow<List<FollowedArtistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFollowedArtist(entity: FollowedArtistEntity)

    // Feed Cache
    @Query("SELECT * FROM cached_feed WHERE `key` = :key LIMIT 1")
    suspend fun getCachedFeed(key: String): CachedFeedEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedFeed(entity: CachedFeedEntity)
}

@Database(
    entities = [
        LikedTrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        DownloadEntity::class,
        LyricsCacheEntity::class,
        ListeningEventEntity::class,
        SearchHistoryEntity::class,
        FollowedArtistEntity::class,
        CachedFeedEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HyrifyDatabase : RoomDatabase() {
    abstract fun dao(): HyrifyDao

    companion object {
        @Volatile
        private var INSTANCE: HyrifyDatabase? = null

        fun getInstance(context: Context): HyrifyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HyrifyDatabase::class.java,
                    "hyrify_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

fun PlaylistEntity.toDomain(tracks: List<Track>) = Playlist(
    id = id,
    name = name,
    description = description,
    coverUrl = coverUrl ?: tracks.firstOrNull()?.artworkUrl,
    ownerName = ownerName,
    isOffline = isOffline,
    isPublic = isPublic,
    tracks = tracks,
    updatedAtEpochMs = updatedAtEpochMs
)

fun decodeTrackJson(json: String): Track? = runCatching {
    roomJson.decodeFromString<Track>(json)
}.getOrNull()

fun encodeTrackJson(track: Track): String = roomJson.encodeToString(track)
