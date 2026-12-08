package id.dilzx.cero.data

import com.google.gson.JsonElement
import retrofit2.http.*

/**
 * API Server Utama CERO (diambil dari assets/config -> baseurl=https://nama.domain.my.id:7338)
 */
interface CeroApiService {
    @POST("api/auth/login")
    suspend fun login(@Body body: Map<String, String>): AuthResponse

    @POST("api/auth/logout")
    suspend fun logout(): SimpleResponse

    @GET("api/auth/me")
    suspend fun me(): AuthResponse

    @PATCH("api/profile")
    suspend fun updateProfile(@Body body: Map<String, String>): AuthResponse

    @POST("api/profile/password")
    suspend fun changePassword(@Body body: Map<String, String>): SimpleResponse

    @GET("api/system/metrics")
    suspend fun getMetrics(): SystemMetricsResponse

    @GET("api/info/news")
    suspend fun getNews(): NewsListResponse

    @POST("api/info/news")
    suspend fun postNews(@Body body: Map<String, String>): SimpleResponse

    @GET("api/chat/global")
    suspend fun getGlobalChat(): GlobalChatResponse

    @POST("api/chat/global")
    suspend fun sendGlobalChat(@Body body: Map<String, String>): SimpleResponse

    @GET("api/users/search")
    suspend fun searchUsers(@Query("q") q: String): UserSearchResponse

    @GET("api/chat/conversations")
    suspend fun getConversations(): ConversationListResponse

    @POST("api/chat/dm")
    suspend fun startDm(@Body body: Map<String, Int>): StartConversationResponse

    @POST("api/chat/group")
    suspend fun createGroup(@Body body: Map<String, Any>): StartConversationResponse

    @GET("api/chat/conversations/{id}/messages")
    suspend fun getMessages(@Path("id") id: Int): MessageListResponse

    @POST("api/chat/conversations/{id}/messages")
    suspend fun sendMessage(@Path("id") id: Int, @Body body: Map<String, String>): SimpleResponse

    @GET("api/stories")
    suspend fun getStories(): StoryListResponse

    @POST("api/stories")
    suspend fun postStory(@Body body: Map<String, String>): SimpleResponse

    @GET("api/tools/domain")
    suspend fun lookupDomain(@Query("domain") domain: String): JsonElement

    // ── ADMIN & ROLE PANEL ─────────────────────────────────────────
    @GET("api/admin/users")
    suspend fun adminListUsers(): UserSearchResponse

    @POST("api/admin/users")
    suspend fun adminCreateUser(@Body body: Map<String, String>): AuthResponse

    @PATCH("api/admin/users/{id}")
    suspend fun adminEditUser(@Path("id") id: Int, @Body body: Map<String, String>): AuthResponse

    @DELETE("api/admin/users/{id}")
    suspend fun adminDeleteUser(@Path("id") id: Int): SimpleResponse

    // ── WHATSAPP MANAGER ───────────────────────────────────────────
    @GET("api/wa/stats")
    suspend fun getWaStats(): WaStatsResponse

    @GET("api/wa/senders")
    suspend fun getWaSenders(): WaSendersResponse

    @POST("api/wa/pairing")
    suspend fun requestWaPairing(@Body body: Map<String, String>): WaPairingResponse

    @DELETE("api/wa/senders/{id}")
    suspend fun deleteWaSender(@Path("id") id: Int): SimpleResponse

    @POST("api/wa/send")
    suspend fun sendWaMessage(@Body body: Map<String, String>): SimpleResponse

    @GET("api/wa/info")
    suspend fun getWaInfo(@Query("number") number: String): WaInfoResponse

    // ── MYDEVICE CONTROL PANEL ─────────────────────────────────────
    @GET("api/devices")
    suspend fun getDevices(): DeviceListResponse

    @POST("api/devices/register")
    suspend fun registerDevice(@Body body: Map<String, Any>): SimpleResponse

    @DELETE("api/devices/{deviceId}")
    suspend fun deleteDevice(@Path("deviceId") deviceId: String): SimpleResponse

    @POST("api/devices/{deviceId}/command")
    suspend fun sendDeviceCommand(@Path("deviceId") deviceId: String, @Body body: Map<String, String>): DeviceCommandResponse

    @GET("api/devices/{deviceId}/response")
    suspend fun getDeviceResponse(@Path("deviceId") deviceId: String): DeviceCommandResponse

    // ── VPS SERVER MANAGER ─────────────────────────────────────────
    @GET("api/vps")
    suspend fun getVpsNodes(): VpsListResponse

    @POST("api/vps")
    suspend fun addVpsNode(@Body body: Map<String, String>): SimpleResponse

    @POST("api/vps/delete")
    suspend fun deleteVpsNode(@Body body: Map<String, Any>): SimpleResponse

    @POST("api/vps/command")
    suspend fun sendVpsCommand(@Body body: Map<String, String>): SimpleResponse

    // ── KRAKENX AI, QR, ANIME, ACTIVITY, NETWORK & SUPPORT ─────────
    @POST("api/ai/chat")
    suspend fun sendAiChat(@Body body: Map<String, Any>): AiChatResponse

    @GET("api/tools/qr")
    suspend fun generateQr(@Query("text") text: String): QrResponse

    @GET("api/anime/home")
    suspend fun getAnimeHome(): AnimeHomeResponse

    @GET("api/anime/search")
    suspend fun searchAnime(@Query("q") query: String): AnimeSearchResponse

    @GET("api/activity")
    suspend fun getMyActivity(): ActivityLogResponse

    @GET("api/tools/network-info")
    suspend fun getNetworkInfo(): NetworkInfoResponse

    @GET("api/support/contacts")
    suspend fun getSupportContacts(): SupportContactsResponse
}

/**
 * API Eksternal 100% dari https://am.dilzx.web.id untuk Music Player & Multi-Downloader
 */
interface AmDilzxApiService {
    @GET("api/music/trending")
    suspend fun getMusicTrending(): MusicTrendingResponse

    @GET("api/music/search")
    suspend fun searchMusic(@Query("q") q: String): MusicSearchResponse

    @GET("api/play")
    suspend fun resolvePlayStream(
        @Query("videoId") videoId: String,
        @Query("title") title: String,
        @Query("artist") artist: String
    ): PlayStreamResponse

    @GET("api/music/autoplay")
    suspend fun getMusicAutoplay(
        @Query("videoId") videoId: String,
        @Query("title") title: String,
        @Query("artist") artist: String
    ): MusicAutoplayResponse

    @GET("api/tiktokkv2")
    suspend fun downloadTikTok(@Query("url") url: String): JsonElement

    @GET("api/instagram/download")
    suspend fun downloadInstagram(@Query("url") url: String): JsonElement

    @GET("api/ytmp4")
    suspend fun downloadYouTube(@Query("q") url: String): JsonElement

    @GET("api/facebook/download")
    suspend fun downloadFacebook(@Query("url") url: String): JsonElement

    @GET("api/twitter/download")
    suspend fun downloadTwitter(@Query("url") url: String): JsonElement

    @GET("api/pinterest/download")
    suspend fun downloadPinterest(@Query("url") url: String): JsonElement

    @POST("api/capcut/download")
    suspend fun downloadCapCut(@Body body: Map<String, String>): JsonElement

    @GET("api/lyrics")
    suspend fun searchLyrics(@Query("q") q: String): JsonElement
}
