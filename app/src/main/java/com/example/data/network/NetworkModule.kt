package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.config.Config
import com.squareup.moshi.FromJson
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonQualifier
import com.squareup.moshi.JsonReader
import com.squareup.moshi.Moshi
import com.squareup.moshi.ToJson
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@Retention(AnnotationRetention.RUNTIME)
@JsonQualifier
annotation class FlexibleText

class FlexibleTextAdapter {
    @FromJson
    @FlexibleText
    fun fromJson(reader: JsonReader): String? {
        return when (reader.peek()) {
            JsonReader.Token.NULL -> {
                reader.nextNull<Unit>()
                null
            }
            JsonReader.Token.STRING -> reader.nextString()
            JsonReader.Token.NUMBER -> reader.nextString()
            JsonReader.Token.BOOLEAN -> reader.nextBoolean().toString()
            else -> {
                reader.skipValue()
                null
            }
        }
    }

    @ToJson
    fun toJson(@FlexibleText value: String?): String? = value
}

// ---------- Private Hyrify Backend API Contract ----------

interface HyrifyApiService {
    @POST("api/login")
    suspend fun login(@Body body: AuthLoginRequest): Response<BackendAuthResponseDto>

    @POST("api/register")
    suspend fun register(@Body body: AuthRegisterRequest): Response<BackendAuthResponseDto>

    @POST("api/auth/send-code")
    suspend fun requestOtp(@Body body: OtpRequestDto): Response<GenericStatusDto>

    @POST("api/auth/verify-code")
    suspend fun verifyOtp(@Body body: OtpVerifyDto): Response<BackendAuthResponseDto>

    @POST("api/auth/google")
    suspend fun googleSignIn(@Body body: GoogleAuthDto): Response<BackendAuthResponseDto>

    @GET("api/me")
    suspend fun getMe(@Header("Authorization") bearer: String): Response<BackendAuthResponseDto>

    @POST("api/logout")
    suspend fun logout(@Header("Authorization") bearer: String? = null): Response<GenericStatusDto>

    @GET("api/music/trending")
    suspend fun getTrending(
        @Header("Authorization") bearer: String? = null,
        @Header("x-api-key") apiKey: String? = null
    ): Response<BackendTrendingResponseDto>

    @GET("api/foryou")
    suspend fun getForYou(
        @Query("seed") seedJson: String? = null,
        @Header("Authorization") bearer: String? = null,
        @Header("x-api-key") apiKey: String? = null
    ): Response<BackendForYouResponseDto>

    @GET("api/music/search")
    suspend fun searchMusic(
        @Query("q") query: String,
        @Query("type") type: String = "all",
        @Header("Authorization") bearer: String? = null,
        @Header("x-api-key") apiKey: String? = null
    ): Response<BackendSearchResponseDto>

    @GET("api/play")
    suspend fun resolvePlay(
        @Query("videoId") videoId: String,
        @Query("title") title: String = "",
        @Query("artist") artist: String = "",
        @Query("thumbnail") thumbnail: String = "",
        @Header("Authorization") bearer: String? = null,
        @Header("x-api-key") apiKey: String? = null
    ): Response<BackendPlayResponseDto>

    @GET("api/music/autoplay")
    suspend fun getAutoplay(
        @Query("videoId") videoId: String,
        @Query("title") title: String = "",
        @Query("artist") artist: String = "",
        @Header("Authorization") bearer: String? = null,
        @Header("x-api-key") apiKey: String? = null
    ): Response<BackendForYouResponseDto>

    @GET("api/music/entity")
    suspend fun getMusicEntity(
        @Query("type") type: String,
        @Query("id") id: String,
        @Query("title") title: String = "",
        @Query("artist") artist: String = "",
        @Query("query") query: String = "",
        @Header("Authorization") bearer: String? = null,
        @Header("x-api-key") apiKey: String? = null
    ): Response<BackendEntityResponseDto>

    @POST("api/music/track")
    suspend fun recordMusicActivity(
        @Header("Authorization") bearer: String? = null,
        @Header("x-api-key") apiKey: String? = null,
        @Body body: BackendTrackEventDto
    ): Response<GenericStatusDto>

    @POST("api/upload")
    suspend fun uploadDataUrl(
        @Header("Authorization") bearer: String,
        @Body body: BackendUploadDto
    ): Response<BackendUploadResponseDto>

    @POST("api/removebg")
    suspend fun removeBackground(
        @Header("Authorization") bearer: String? = null,
        @Header("x-api-key") apiKey: String? = null,
        @Body body: RemoveBgRequestDto
    ): Response<RemoveBgResponseDto>
}

@JsonClass(generateAdapter = true)
data class AuthLoginRequest(
    val username: String = "",
    val email: String = "",
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthRegisterRequest(
    val username: String,
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class OtpRequestDto(val email: String)

@JsonClass(generateAdapter = true)
data class OtpVerifyDto(val email: String, val code: String)

@JsonClass(generateAdapter = true)
data class GoogleAuthDto(@Json(name = "credential") val credential: String)

@JsonClass(generateAdapter = true)
data class BackendUserDto(
    val id: String = "",
    val username: String = "",
    val displayName: String? = null,
    val email: String = "",
    val avatar: String? = null,
    val bio: String? = null,
    val apiKey: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendAuthResponseDto(
    val success: Boolean = false,
    val token: String? = null,
    val requireOtp: Boolean = false,
    val email: String? = null,
    val message: String? = null,
    val error: String? = null,
    val user: BackendUserDto? = null
)

@JsonClass(generateAdapter = true)
data class GenericStatusDto(
    val success: Boolean = false,
    val ok: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val email: String? = null
)

data class BackendTrackDto(
    val videoId: String? = null,
    @Json(name = "track_id") val trackId: String? = null,
    val id: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val artistName: String? = null,
    val album: String? = null,
    val thumbnail: String? = null,
    @FlexibleText val duration: String? = null,
    @FlexibleText val year: String? = null,
    val aiReason: String? = null,
    val url: String? = null
)

data class BackendAlbumDto(
    val id: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val thumbnail: String? = null,
    @FlexibleText val year: String? = null,
    @Json(name = "total_tracks") val totalTracks: Int? = null,
    val type: String? = null
)

data class BackendArtistDto(
    val id: String? = null,
    val name: String? = null,
    val thumbnail: String? = null,
    @FlexibleText val followers: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendPlaylistSummaryDto(
    val id: String? = null,
    val title: String? = null,
    val owner: String? = null,
    val saves: String? = null,
    val thumbnail: String? = null,
    @Json(name = "total_tracks") val totalTracks: Int? = null,
    val tracks: List<BackendTrackDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackendTrendingResponseDto(
    val success: Boolean = false,
    val heroTracks: List<BackendTrackDto> = emptyList(),
    val data: List<BackendTrackDto> = emptyList(),
    val featuredPlaylists: List<BackendPlaylistSummaryDto> = emptyList(),
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendForYouResponseDto(
    val success: Boolean = false,
    val data: List<BackendTrackDto> = emptyList(),
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendSearchResponseDto(
    val success: Boolean = false,
    val query: String? = null,
    val tracks: List<BackendTrackDto> = emptyList(),
    val albums: List<BackendAlbumDto> = emptyList(),
    val playlists: List<BackendPlaylistSummaryDto> = emptyList(),
    val artists: List<BackendArtistDto> = emptyList(),
    val error: String? = null
)

data class BackendPlayResponseDto(
    val success: Boolean = false,
    val videoId: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    @FlexibleText val duration: String? = null,
    val thumbnail: String? = null,
    val url: String? = null,
    val error: String? = null
)

data class BackendEntityDto(
    val type: String? = null,
    val id: String? = null,
    val videoId: String? = null,
    val title: String? = null,
    val name: String? = null,
    val artist: String? = null,
    val owner: String? = null,
    val album: String? = null,
    val listeners: String? = null,
    @FlexibleText val year: String? = null,
    val thumbnail: String? = null,
    val tracks: List<BackendTrackDto> = emptyList(),
    val albums: List<BackendAlbumDto> = emptyList(),
    val moreByArtist: List<BackendTrackDto> = emptyList(),
    val recommended: List<BackendTrackDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackendEntityResponseDto(
    val success: Boolean = false,
    val entity: BackendEntityDto? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendTrackEventDto(
    val action: String,
    val query: String? = null,
    val videoId: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val thumbnail: String? = null,
    val playlistName: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendUploadDto(
    val dataUrl: String,
    val category: String = "poster"
)

@JsonClass(generateAdapter = true)
data class BackendUploadResponseDto(
    val success: Boolean = false,
    val url: String? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class RemoveBgRequestDto(
    val imageUrl: String
)

@JsonClass(generateAdapter = true)
data class RemoveBgResponseDto(
    val success: Boolean = false,
    val directUrl: String? = null,
    val error: String? = null
)

class ConnectivityObserver(context: Context) {
    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val _isOnline = MutableStateFlow(checkCurrentlyOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = checkCurrentlyOnline()
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentlyOnline()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _isOnline.value = checkCurrentlyOnline()
        }
    }

    init {
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm?.registerNetworkCallback(request, callback)
        }
    }

    fun checkCurrentlyOnline(): Boolean {
        val manager = cm ?: return true
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

object NetworkModule {
    private val mbMutex = Mutex()
    private var lastMbCallMs = 0L

    val moshi: Moshi = Moshi.Builder()
        .add(FlexibleTextAdapter())
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val userAgentInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", Config.USER_AGENT)
                .header("Accept", "application/json")
                .build()
            chain.proceed(request)
        }
        OkHttpClient.Builder()
            .connectTimeout(Config.CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
            .readTimeout(Config.READ_TIMEOUT_SEC, TimeUnit.SECONDS)
            .writeTimeout(Config.WRITE_TIMEOUT_SEC, TimeUnit.SECONDS)
            .addInterceptor(userAgentInterceptor)
            .addInterceptor(logging)
            .build()
    }

    val backendOkHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val backendHeaderInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", Config.BACKEND_USER_AGENT)
                .header("Accept", "application/json")
                .build()
            chain.proceed(request)
        }
        OkHttpClient.Builder()
            .connectTimeout(Config.CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
            .readTimeout(Config.READ_TIMEOUT_SEC, TimeUnit.SECONDS)
            .writeTimeout(Config.WRITE_TIMEOUT_SEC, TimeUnit.SECONDS)
            .addInterceptor(backendHeaderInterceptor)
            .addInterceptor(logging)
            .build()
    }

    val itunesApi: ITunesApiService by lazy {
        Retrofit.Builder()
            .baseUrl(Config.ITUNES_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ITunesApiService::class.java)
    }

    val musicBrainzApi: MusicBrainzApiService by lazy {
        Retrofit.Builder()
            .baseUrl(Config.MUSICBRAINZ_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MusicBrainzApiService::class.java)
    }

    val lrcLibApi: LrcLibApiService by lazy {
        Retrofit.Builder()
            .baseUrl(Config.LRCLIB_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(LrcLibApiService::class.java)
    }

    val hyrifyApi: HyrifyApiService by lazy {
        createHyrifyApi(Config.DEFAULT_BASE_URL)
    }

    fun createHyrifyApi(baseUrl: String): HyrifyApiService {
        val normalized = baseUrl.trim().ifBlank { Config.DEFAULT_BASE_URL }.let {
            if (it.endsWith("/")) it else "$it/"
        }
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(backendOkHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(HyrifyApiService::class.java)
    }

    fun resolveBackendUrl(pathOrUrl: String?): String? {
        val clean = pathOrUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return if (clean.startsWith("http://") || clean.startsWith("https://")) {
            clean
        } else {
            Config.DEFAULT_BASE_URL.trimEnd('/') + (if (clean.startsWith("/")) clean else "/$clean")
        }
    }

    suspend fun <T> rateLimitedMusicBrainz(block: suspend (MusicBrainzApiService) -> T): T {
        return mbMutex.withLock {
            val now = System.currentTimeMillis()
            val elapsed = now - lastMbCallMs
            if (elapsed < 1100L) {
                delay(1100L - elapsed)
            }
            lastMbCallMs = System.currentTimeMillis()
            block(musicBrainzApi)
        }
    }
}
