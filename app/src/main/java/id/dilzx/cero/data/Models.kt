package id.dilzx.cero.data

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class UserProfile(
    val id: Int = 0,
    val uid: String = "",
    val username: String = "",
    @SerializedName("display_name") val displayName: String = "",
    val role: String = "member",
    val bio: String = "",
    @SerializedName("avatar_url") val avatarUrl: String = "",
    @SerializedName("expired_date") val expiredDate: String = "",
    @SerializedName("is_online") val isOnline: Boolean = false,
    @SerializedName("last_seen") val lastSeen: Long = 0L
)

data class AuthResponse(
    val ok: Boolean = false,
    val token: String = "",
    val error: String? = null,
    val user: UserProfile? = null
)

data class SimpleResponse(
    val ok: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

data class NewsItem(
    val id: Int = 0,
    val tag: String = "INFO",
    val title: String = "",
    val content: String = "",
    @SerializedName("image_url") val imageUrl: String = "",
    @SerializedName("author_username") val authorUsername: String = "",
    @SerializedName("author_display_name") val authorDisplayName: String = "",
    @SerializedName("author_role") val authorRole: String = "owner",
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class NewsListResponse(val ok: Boolean = false, val data: List<NewsItem> = emptyList())

data class SystemMetricsResponse(
    val ok: Boolean = false,
    @SerializedName("cpu_percent") val cpuPercent: Int = 0,
    @SerializedName("ram_percent") val ramPercent: Int = 0,
    @SerializedName("ram_used_mb") val ramUsedMb: Int = 0,
    @SerializedName("ram_total_mb") val ramTotalMb: Int = 0,
    @SerializedName("uptime_seconds") val uptimeSeconds: Int = 0,
    @SerializedName("online_users") val onlineUsers: Int = 0,
    @SerializedName("total_users") val totalUsers: Int = 0,
    @SerializedName("vps_nodes") val vpsNodes: Int = 0
)

data class GlobalChatItem(
    val id: Int = 0,
    @SerializedName("user_id") val userId: Int = 0,
    val username: String = "",
    @SerializedName("display_name") val displayName: String = "",
    val role: String = "member",
    val message: String = "",
    @SerializedName("is_online") val isOnline: Boolean = false,
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class GlobalChatResponse(val ok: Boolean = false, val data: List<GlobalChatItem> = emptyList())

data class ConversationItem(
    val id: Int = 0,
    val type: String = "dm",
    val title: String = "",
    @SerializedName("avatar_url") val avatarUrl: String = "",
    @SerializedName("peer_online") val peerOnline: Boolean = false,
    @SerializedName("peer_username") val peerUsername: String = "",
    @SerializedName("member_count") val memberCount: Int = 2,
    @SerializedName("last_message") val lastMessage: String = "",
    @SerializedName("last_message_time") val lastMessageTime: Long = 0L
)

data class ConversationListResponse(val ok: Boolean = false, val data: List<ConversationItem> = emptyList())
data class StartConversationResponse(val ok: Boolean = false, @SerializedName("conversation_id") val conversationId: Int = 0, val error: String? = null)

data class ChatMessage(
    val id: Int = 0,
    @SerializedName("conversation_id") val conversationId: Int = 0,
    @SerializedName("sender_id") val senderId: Int = 0,
    @SerializedName("sender_username") val senderUsername: String = "",
    @SerializedName("sender_name") val senderName: String = "",
    val text: String = "",
    @SerializedName("media_url") val mediaUrl: String = "",
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class MessageListResponse(val ok: Boolean = false, val data: List<ChatMessage> = emptyList())
data class UserSearchResponse(val ok: Boolean = false, val data: List<UserProfile> = emptyList())

data class StoryItem(
    val id: Int = 0,
    @SerializedName("user_id") val userId: Int = 0,
    val username: String = "",
    @SerializedName("display_name") val displayName: String = "",
    @SerializedName("media_url") val mediaUrl: String = "",
    val caption: String = "",
    @SerializedName("bg_hex") val bgHex: String = "#1E2228",
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class StoryListResponse(val ok: Boolean = false, val data: List<StoryItem> = emptyList())

// ── EXTENDED MODULES (WHATSAPP, MYDEVICE, VPS, AI, QR, ANIME, ACTIVITY, SUPPORT) ──
data class WaStatsResponse(
    val ok: Boolean = false,
    @SerializedName("private_count") val privateCount: Int = 0,
    @SerializedName("global_count") val globalCount: Int = 0,
    val total: Int = 0
)

data class WaSenderItem(
    val id: Int = 0,
    @SerializedName("session_name") val sessionName: String = "",
    val number: String = "",
    @SerializedName("owner_username") val ownerUsername: String = "",
    val source: String = "private",
    val status: String = "connected",
    @SerializedName("pairing_code") val pairingCode: String = ""
)

data class WaSendersResponse(
    val ok: Boolean = false,
    val connections: List<WaSenderItem> = emptyList()
)

data class WaPairingResponse(
    val ok: Boolean = false,
    val number: String = "",
    @SerializedName("session_name") val sessionName: String = "",
    @SerializedName("pairing_code") val pairingCode: String = "",
    val error: String? = null
)

data class WaInfoResponse(
    val ok: Boolean = false,
    val number: String = "",
    val linked: Boolean = false,
    @SerializedName("session_name") val sessionName: String = "",
    val status: String = "",
    val bio: String = "",
    val error: String? = null
)

data class ManagedDeviceItem(
    val id: Int = 0,
    @SerializedName("device_id") val deviceId: String = "",
    val name: String = "",
    val model: String = "",
    @SerializedName("android_version") val androidVersion: String = "",
    val ip: String = "",
    val battery: Int = 100,
    val status: String = "Online",
    @SerializedName("last_seen") val lastSeen: Long = 0L
)

data class DeviceListResponse(
    val ok: Boolean = false,
    val data: List<ManagedDeviceItem> = emptyList()
)

data class DeviceCommandHistory(
    val command: String = "",
    val value: String = "",
    @SerializedName("response_text") val responseText: String = "",
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class DeviceCommandResponse(
    val ok: Boolean = false,
    val result: String? = null,
    val error: String? = null,
    val history: List<DeviceCommandHistory> = emptyList()
)

data class VpsNodeItem(
    val id: Int = 0,
    val host: String = "",
    @SerializedName("ssh_user") val sshUser: String = "root",
    @SerializedName("owner_username") val ownerUsername: String = "",
    val online: Int = 1,
    @SerializedName("last_ping_ms") val lastPingMs: Int = 12
)

data class VpsListResponse(
    val ok: Boolean = false,
    val servers: List<VpsNodeItem> = emptyList()
)

data class ActivityLogItem(
    val id: Int = 0,
    val action: String = "",
    val detail: String = "",
    val ip: String = "",
    val username: String? = null,
    @SerializedName("created_at") val createdAt: Long = 0L
)

data class ActivityLogResponse(
    val ok: Boolean = false,
    val data: List<ActivityLogItem> = emptyList()
)

data class NetworkInfoResponse(
    val ok: Boolean = false,
    val hostname: String = "",
    @SerializedName("interface") val iface: String = "",
    val ip: String = "",
    val mac: String = "",
    val netmask: String = "",
    val gateway: String = "",
    val os: String = ""
)

data class AiChatResponse(
    val ok: Boolean = false,
    val reply: String? = null,
    val error: String? = null
)

data class QrResponse(
    val ok: Boolean = false,
    @SerializedName("data_url") val dataUrl: String = "",
    val text: String = "",
    val error: String? = null
)

data class AnimeItem(
    val slug: String = "",
    val title: String = "",
    val episode: String = "",
    val rating: String = "-",
    val status: String = "",
    val poster: String = "",
    val synopsis: String = "",
    @SerializedName("stream_url") val streamUrl: String = ""
)

data class AnimeHomeResponse(
    val ok: Boolean = false,
    val ongoing: List<AnimeItem> = emptyList(),
    val completed: List<AnimeItem> = emptyList(),
    val error: String? = null
)

data class AnimeSearchResponse(
    val ok: Boolean = false,
    val results: List<AnimeItem> = emptyList(),
    val error: String? = null
)

data class SupportContacts(
    val dev1: String = "https://t.me/dilzxxyv",
    val dev2: String = "https://t.me/paveaIdurov",
    val channel: String = "https://t.me/dilzxxyt",
    val whatsapp: String = "https://wa.me/dilzxxyz"
)

data class SupportContactsResponse(
    val ok: Boolean = false,
    val contacts: SupportContacts = SupportContacts()
)

// ── AM.DILZX.WEB.ID MUSIC & DOWNLOADER MODELS ──────────────────────────
data class MusicTrack(
    val videoId: String = "",
    val id: String = "",
    val title: String = "",
    val artist: String = "Unknown Artist",
    val thumbnail: String = "",
    val duration: String = ""
) {
    fun effectiveId(): String = videoId.ifBlank { id }
}

data class MusicTrendingResponse(
    val success: Boolean = false,
    val heroTracks: List<MusicTrack> = emptyList(),
    val data: List<MusicTrack> = emptyList()
)

data class MusicSearchResponse(
    val success: Boolean = false,
    val tracks: List<MusicTrack> = emptyList()
)

data class MusicAutoplayResponse(
    val success: Boolean = false,
    val data: List<MusicTrack> = emptyList()
)

data class PlayStreamResponse(
    val success: Boolean = false,
    val url: String? = null,
    val audioUrl: String? = null,
    val downloadUrl: String? = null,
    val streamUrl: String? = null,
    val data: JsonElement? = null,
    val error: String? = null
) {
    fun resolveAudioUrl(): String? {
        listOf(url, audioUrl, streamUrl, downloadUrl).firstOrNull { !it.isNullOrBlank() }?.let { return it }
        if (data != null && data.isJsonObject) {
            val obj = data.asJsonObject
            for (k in listOf("url", "audioUrl", "streamUrl", "downloadUrl", "mp3", "audio")) {
                if (obj.has(k) && !obj.get(k).isJsonNull) {
                    val v = obj.get(k).asString
                    if (v.startsWith("http")) return v
                }
            }
        }
        return null
    }
}
