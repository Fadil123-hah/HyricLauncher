package id.dilzx.cero.data

import android.content.Context
import id.dilzx.cero.core.ConfigManager
import id.dilzx.cero.core.NotificationHelper
import id.dilzx.cero.core.SecurityGuard
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONObject

object SocketManager {
    private var socket: Socket? = null

    var onGlobalMessage: ((JSONObject) -> Unit)? = null
    var onNewsAdded: ((JSONObject) -> Unit)? = null
    var onStoryAdded: ((JSONObject) -> Unit)? = null
    var onChatMessage: ((JSONObject) -> Unit)? = null
    var onTypingUpdate: ((JSONObject) -> Unit)? = null
    var onPresenceUpdate: ((JSONObject) -> Unit)? = null

    fun connect(appContext: Context) {
        val token = SecurityGuard.authToken
        if (token.isBlank()) return
        if (socket?.connected() == true) return

        try {
            val opts = IO.Options().apply {
                auth = mapOf("token" to token)
                reconnection = true
                reconnectionDelay = 2000
            }
            socket = IO.socket(ConfigManager.baseUrl, opts).apply {
                on("global:message") { args ->
                    (args.firstOrNull() as? JSONObject)?.let { onGlobalMessage?.invoke(it) }
                }
                on("news:new") { args ->
                    (args.firstOrNull() as? JSONObject)?.let {
                        onNewsAdded?.invoke(it)
                        NotificationHelper.showSystemNotification(
                            appContext,
                            "Berita Baru • ${it.optString("tag", "INFO")}",
                            it.optString("title", "Pembaruan server CERO")
                        )
                    }
                }
                on("story:new") { args ->
                    (args.firstOrNull() as? JSONObject)?.let { onStoryAdded?.invoke(it) }
                }
                on("chat:message") { args ->
                    (args.firstOrNull() as? JSONObject)?.let { onChatMessage?.invoke(it) }
                }
                on("chat:notify") { args ->
                    (args.firstOrNull() as? JSONObject)?.let { msg ->
                        NotificationHelper.showChatNotification(
                            appContext,
                            msg.optString("sender_name", "Pesan Baru"),
                            msg.optString("text", "[Media]")
                        )
                    }
                }
                on("chat:typing") { args ->
                    (args.firstOrNull() as? JSONObject)?.let { onTypingUpdate?.invoke(it) }
                }
                on("presence:update") { args ->
                    (args.firstOrNull() as? JSONObject)?.let { onPresenceUpdate?.invoke(it) }
                }
                connect()
            }
        } catch (_: Exception) {}
    }

    fun joinConversation(convId: Int) {
        socket?.emit("chat:join", JSONObject().put("conversation_id", convId))
    }

    fun leaveConversation(convId: Int) {
        socket?.emit("chat:leave", JSONObject().put("conversation_id", convId))
    }

    fun sendTyping(convId: Int, isTyping: Boolean) {
        socket?.emit("chat:typing", JSONObject().put("conversation_id", convId).put("is_typing", isTyping))
    }

    fun disconnect() {
        socket?.disconnect()
        socket?.off()
        socket = null
    }
}
