package com.dilzx.hyrify.data.api

import com.dilzx.hyrify.BuildConfig
import com.dilzx.hyrify.Config
import com.dilzx.hyrify.data.model.ArtistResponse
import com.dilzx.hyrify.data.model.AuthResponse
import com.dilzx.hyrify.data.model.ForYouResponse
import com.dilzx.hyrify.data.model.ListeningEventRequest
import com.dilzx.hyrify.data.model.LyricsResponse
import com.dilzx.hyrify.data.model.PlayResponse
import com.dilzx.hyrify.data.model.PlaylistsResponse
import com.dilzx.hyrify.data.model.RecapResponse
import com.dilzx.hyrify.data.model.SearchResponse
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface HyrifyApi {
    @GET("play")
    suspend fun resolvePlay(
        @Query("query") query: String? = null,
        @Query("videoId") videoId: String? = null,
        @Query("title") title: String? = null,
        @Query("artist") artist: String? = null,
        @Query("thumbnail") thumbnail: String? = null
    ): PlayResponse

    @GET("music/search")
    suspend fun searchTracks(
        @Query("q") query: String,
        @Query("limit") limit: Int = 15
    ): SearchResponse

    @GET("music/trending")
    suspend fun getTrending(): SearchResponse

    @GET("music/autoplay")
    suspend fun getAutoplay(
        @Query("q") seed: String
    ): SearchResponse

    @GET("foryou")
    suspend fun getForYou(): ForYouResponse

    @GET("music/artist/{name}")
    suspend fun getArtist(@Path("name") name: String): ArtistResponse

    @GET("music/lyrics")
    suspend fun getLyrics(
        @Query("title") title: String,
        @Query("artist") artist: String,
        @Query("duration") durationSec: Int? = null
    ): LyricsResponse

    @POST("listening-events")
    suspend fun recordEvent(
        @Body body: ListeningEventRequest,
        @Header("Authorization") bearer: String? = null
    ): Map<String, Any>

    @GET("recap")
    suspend fun getRecap(@Header("Authorization") bearer: String? = null): RecapResponse

    @GET("playlists")
    suspend fun getPlaylists(@Header("Authorization") bearer: String? = null): PlaylistsResponse

    @POST("playlists")
    suspend fun createPlaylist(
        @Body body: Map<String, String>,
        @Header("Authorization") bearer: String? = null
    ): Map<String, Any>

    @POST("auth/login")
    suspend fun login(@Body body: Map<String, String>): AuthResponse

    @POST("auth/register")
    suspend fun register(@Body body: Map<String, String>): AuthResponse
}

object ApiClient {
    private val logging = HttpLoggingInterceptor().apply {
        // Jangan log URL/request pada build release agar endpoint tetap tidak terlihat di logcat.
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
    }

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("X-App-Client", "Hyrify-Android/${Config.APP_VERSION}")
                .build()
            chain.proceed(req)
        }
        .addInterceptor(logging)
        .build()

    val api: HyrifyApi by lazy {
        Retrofit.Builder()
            .baseUrl(Config.BASE_URL)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(HyrifyApi::class.java)
    }
}
