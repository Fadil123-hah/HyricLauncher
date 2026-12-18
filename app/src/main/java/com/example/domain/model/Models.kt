package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class TrackSource {
    STREAM,
    LOCAL,
    DOWNLOADED,
    PREVIEW
}

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artistId: String = "",
    val artistName: String,
    val albumId: String? = null,
    val albumTitle: String? = null,
    val durationMs: Long = 0L,
    val artworkUrl: String? = null,
    val streamUrl: String? = null,
    val source: TrackSource = TrackSource.STREAM,
    val genre: String? = null,
    val releaseYear: Int? = null,
    val explicit: Boolean = false,
    val isPlayable: Boolean = true,
    val unavailableReason: String? = null,
    val localUri: String? = null,
    val bitrateKbps: Int? = null,
    val externalId: String? = null
)

@Serializable
data class Artist(
    val id: String,
    val name: String,
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val monthlyListeners: Long? = null,
    val bio: String? = null,
    val country: String? = null,
    val genres: List<String> = emptyList(),
    val isFollowing: Boolean = false,
    val notificationsEnabled: Boolean = false
)

@Serializable
data class Album(
    val id: String,
    val title: String,
    val artistId: String = "",
    val artistName: String,
    val coverUrl: String? = null,
    val releaseYear: Int? = null,
    val totalTracks: Int = 0,
    val tracks: List<Track> = emptyList()
)

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val description: String = "",
    val coverUrl: String? = null,
    val ownerName: String = "Local Library",
    val isOffline: Boolean = true,
    val isPublic: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class User(
    val id: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val isVerified: Boolean = false,
    val provider: String = "email",
    val apiKey: String? = null
)

sealed interface AccountState {
    data object Guest : AccountState
    data class Authenticated(val user: User, val token: String) : AccountState
}

@Serializable
enum class RepeatMode {
    OFF,
    ONE,
    ALL
}

@Serializable
data class PlaybackQueue(
    val items: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val contextLabel: String = "Hyrify Radio"
) {
    val currentTrack: Track?
        get() = items.getOrNull(currentIndex)
    val nextTrack: Track?
        get() = when {
            items.isEmpty() -> null
            currentIndex + 1 < items.size -> items[currentIndex + 1]
            repeatMode == RepeatMode.ALL -> items.firstOrNull()
            else -> null
        }
}

enum class PlayerStatus {
    IDLE,
    LOADING,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR
}

enum class AudioStylePreset(
    val label: String,
    val speed: Float,
    val pitch: Float,
    val bassBoostStrength: Short = 0,
    val reverbPreset: Short? = null
) {
    NORMAL("Normal", 1.0f, 1.0f),
    SLOWED_REVERB("Slowed + Reverb", 0.84f, 0.88f, bassBoostStrength = 350, reverbPreset = 4),
    SPED_UP("Sped Up", 1.22f, 1.15f),
    NIGHTCORE("Nightcore", 1.28f, 1.26f),
    LOFI("Lo-Fi Warm", 0.94f, 0.96f, bassBoostStrength = 420),
    EIGHT_D("8D Surround", 1.0f, 1.0f, reverbPreset = 5),
    CONCERT("Concert Hall", 1.0f, 1.0f, bassBoostStrength = 250, reverbPreset = 6)
}

data class PlaybackState(
    val currentTrack: Track? = null,
    val status: PlayerStatus = PlayerStatus.IDLE,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val audioSessionId: Int = 0,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val activeStyle: AudioStylePreset = AudioStylePreset.NORMAL,
    val preloadedTrackId: String? = null,
    val errorMessage: String? = null
)

@Serializable
data class WordTiming(
    val word: String,
    val startMs: Long,
    val endMs: Long
)

@Serializable
data class LyricLine(
    val startTimeMs: Long,
    val endTimeMs: Long? = null,
    val text: String,
    val wordTimings: List<WordTiming> = emptyList()
)

@Serializable
data class LyricsDocument(
    val trackId: String,
    val title: String,
    val artist: String,
    val isSynced: Boolean,
    val plainLyrics: String = "",
    val lines: List<LyricLine> = emptyList(),
    val source: String = "LRCLIB"
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED
}

@Serializable
data class DownloadItem(
    val trackId: String,
    val title: String,
    val artistName: String,
    val artworkUrl: String? = null,
    val localFilePath: String? = null,
    val bytesTotal: Long = 0L,
    val bytesDownloaded: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED
)

@Serializable
data class ListeningEvent(
    val id: Long = 0L,
    val trackId: String,
    val trackTitle: String,
    val artistId: String,
    val artistName: String,
    val genre: String,
    val durationListenedMs: Long,
    val completed: Boolean,
    val playedAtEpochMs: Long
)

enum class AnalyticsPeriod(val label: String, val days: Int?) {
    SEVEN_DAYS("7 Hari", 7),
    ONE_MONTH("1 Bulan", 30),
    THREE_MONTHS("3 Bulan", 90),
    SIX_MONTHS("6 Bulan", 180),
    ALL("Semua", null)
}

data class DailyListeningStat(
    val dayLabel: String,
    val minutes: Int
)

data class RankedStat(
    val name: String,
    val subtitle: String = "",
    val count: Int,
    val minutes: Int
)

data class StreakSummary(
    val currentDays: Int = 0,
    val longestDays: Int = 0,
    val milestone100Reached: Boolean = false,
    val lastListenedDayKey: String? = null
)

data class AnalyticsSummary(
    val period: AnalyticsPeriod = AnalyticsPeriod.SEVEN_DAYS,
    val totalMinutes: Int = 0,
    val totalPlays: Int = 0,
    val uniqueTracks: Int = 0,
    val topGenres: List<RankedStat> = emptyList(),
    val topArtists: List<RankedStat> = emptyList(),
    val topTracks: List<RankedStat> = emptyList(),
    val dailyMinutes: List<DailyListeningStat> = emptyList(),
    val streak: StreakSummary = StreakSummary()
)

enum class AspectRatioPreset(val label: String, val width: Int, val height: Int) {
    SQUARE_1_1("1:1 Feed", 1080, 1080),
    PORTRAIT_4_5("4:5 Portrait", 1080, 1350),
    STORY_9_16("9:16 Story", 1080, 1920),
    WIDE_16_9("16:9 Wide", 1920, 1080)
}

enum class PosterBackgroundMode(val label: String) {
    GLASS("Glass"),
    GRADIENT("Gradient"),
    SOLID("Solid"),
    BLUR_ART("Blur / Matte"),
    PHOTO("Foto Galeri")
}

enum class PosterCompositionPreset(val label: String) {
    PLAYBACK_CARD("Playback Card"),
    FOCUS("Focus"),
    LYRICS("Lyrics")
}

enum class PosterTextAlignment(val label: String) {
    START("Kiri"),
    CENTER("Tengah"),
    END("Kanan")
}

enum class PosterFontChoice(val label: String) {
    OUTFIT("Outfit"),
    JAKARTA("Jakarta"),
    MONO("Mono")
}

enum class PosterLayerType {
    TEXT,
    ARTWORK,
    LYRIC_QUOTE,
    PLAYBACK_BAR,
    BRAND_WATERMARK
}

data class PosterLayer(
    val id: String,
    val type: PosterLayerType,
    val content: String,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val alpha: Float = 1f,
    val colorArgb: Long = 0xFFFFFFFF,
    val fontSizeSp: Float = 24f,
    val zIndex: Int = 0,
    val visible: Boolean = true
)

data class PosterProject(
    val id: String = "poster_default",
    val compositionPreset: PosterCompositionPreset = PosterCompositionPreset.PLAYBACK_CARD,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.PORTRAIT_4_5,
    val backgroundMode: PosterBackgroundMode = PosterBackgroundMode.GLASS,
    val primaryColorArgb: Long = 0xFF14B8B0,
    val secondaryColorArgb: Long = 0xFF000000,
    val photoUri: String? = null,
    val cutoutPhotoUri: String? = null,
    val removeBgActive: Boolean = false,
    val artworkUrl: String? = null,
    val trackTitle: String = "Hyrify",
    val artistName: String = "Stream Music",
    val secondaryTracks: List<Track> = emptyList(),
    val cardCornerRadiusDp: Float = 28f,
    val cardShadowIntensity: Float = 0.75f,
    val textAlignment: PosterTextAlignment = PosterTextAlignment.START,
    val fontChoice: PosterFontChoice = PosterFontChoice.OUTFIT,
    val showSafeAreaGuide: Boolean = false,
    val layers: List<PosterLayer> = emptyList()
)

enum class BeatSensitivity(val label: String, val thresholdMultiplier: Float) {
    LOW("Rendah", 1.75f),
    MEDIUM("Normal", 1.42f),
    HIGH("Tinggi", 1.18f)
}

data class BeatMarker(
    val id: String,
    val timestampMs: Long,
    val label: String = "Beat",
    val strength: Float = 1.0f,
    val isManual: Boolean = false
)

data class BeatProject(
    val id: String = "beat_default",
    val trackTitle: String = "",
    val sourceUri: String? = null,
    val totalDurationMs: Long = 0L,
    val cropStartMs: Long = 0L,
    val cropEndMs: Long = 30_000L,
    val sensitivity: BeatSensitivity = BeatSensitivity.MEDIUM,
    val estimatedBpm: Int = 0,
    val snapToGrid: Boolean = true,
    val waveformSamples: List<Float> = emptyList(),
    val markers: List<BeatMarker> = emptyList()
)

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Perangkat"),
    LIGHT("Mode Terang"),
    DARK("Mode Gelap")
}

enum class UiSurfaceStyle(val label: String) {
    CLAY_3D("Claymorphism 3D"),
    IPHONE_GLASS("Liquid Glass (iOS)")
}

data class SleepTimerState(
    val active: Boolean = false,
    val remainingMs: Long = 0L,
    val totalMs: Long = 0L,
    val fadeOutEnabled: Boolean = true
)

data class EqualizerBandState(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int,
    val minMb: Int,
    val maxMb: Int
)

data class AudioEffectsState(
    val eqSupported: Boolean = false,
    val eqEnabled: Boolean = false,
    val selectedPreset: String = "Flat",
    val activeStyle: AudioStylePreset = AudioStylePreset.NORMAL,
    val availablePresets: List<String> = listOf("Flat", "Pop", "Bass Boost", "Vocal", "Acoustic"),
    val bands: List<EqualizerBandState> = emptyList(),
    val dolbyAtmosSupported: Boolean = false,
    val dolbyAtmosStatusMessage: String = "Memeriksa kapabilitas efek audio perangkat..."
)

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val surfaceStyle: UiSurfaceStyle = UiSurfaceStyle.CLAY_3D,
    val autoMinimizeBubble: Boolean = true,
    val autoplayEnabled: Boolean = true,
    val preloadThresholdSec: Int = 45,
    val lyricsFontSizeSp: Float = 20f,
    val lyricsOffsetMs: Long = 0L,
    val historyPaused: Boolean = false,
    val reduceMotionOverride: Boolean = false,
    val guestWarningDismissed: Boolean = false
)

enum class ApiErrorType {
    NETWORK_ERROR,
    TIMEOUT,
    UNAUTHORIZED,
    NOT_FOUND,
    RATE_LIMITED,
    UNAVAILABLE,
    UNSUPPORTED,
    UNKNOWN
}

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T, val fromCache: Boolean = false) : ApiResult<T>
    data class Error(
        val type: ApiErrorType,
        val message: String,
        val retryable: Boolean = true
    ) : ApiResult<Nothing>
}
