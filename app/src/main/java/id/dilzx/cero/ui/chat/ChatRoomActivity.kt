package id.dilzx.cero.ui.chat

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.dilzx.cero.R
import id.dilzx.cero.core.BlurHelper
import id.dilzx.cero.core.SecurityGuard
import id.dilzx.cero.core.ThemeManager
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.data.ChatMessage
import id.dilzx.cero.data.SocketManager
import id.dilzx.cero.databinding.ActivityChatRoomBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChatRoomActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatRoomBinding
    private var convId: Int = 0
    private var baseStatusText: String = "Offline"
    private val messages = mutableListOf<ChatMessage>()
    private lateinit var adapter: MsgAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatRoomBinding.inflate(layoutInflater)
        setContentView(binding.root)

        convId = intent.getIntExtra("conversation_id", 0)
        val title = intent.getStringExtra("title") ?: "Chat"
        val isOnline = intent.getBooleanExtra("is_online", false)
        val type = intent.getStringExtra("type") ?: "dm"
        baseStatusText = if (type == "group") "Grup Chat Real-Time" else if (isOnline) "Online" else "Offline"

        ThemeManager.applyWallpaper(this, binding.ivChatRoomBg)
        BlurHelper.applySurfaceStyle(this, binding.chatHeaderBlur, binding.chatRoomBlurRoot, 18f)

        binding.tvChatRoomTitle.text = title
        binding.tvChatRoomStatus.text = baseStatusText
        binding.btnBackChat.setOnClickListener { finish() }

        adapter = MsgAdapter(messages)
        binding.rvMessages.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        binding.rvMessages.adapter = adapter

        SocketManager.joinConversation(convId)
        SocketManager.onChatMessage = { obj ->
            if (obj.optInt("conversation_id") == convId) {
                runOnUiThread {
                    messages.add(
                        ChatMessage(
                            id = obj.optInt("id"),
                            conversationId = convId,
                            senderId = obj.optInt("sender_id"),
                            senderUsername = obj.optString("sender_username"),
                            senderName = obj.optString("sender_name"),
                            text = obj.optString("text"),
                            createdAt = obj.optLong("created_at")
                        )
                    )
                    adapter.notifyItemInserted(messages.size - 1)
                    binding.rvMessages.scrollToPosition(messages.size - 1)
                }
            }
        }

        SocketManager.onTypingUpdate = { obj ->
            if (obj.optInt("conversation_id") == convId) {
                val typing = obj.optBoolean("is_typing")
                val who = obj.optString("display_name", "User")
                runOnUiThread {
                    binding.tvChatRoomStatus.text = if (typing) "$who sedang mengetik..." else baseStatusText
                }
            }
        }

        binding.etMessageInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                SocketManager.sendTyping(convId, !s.isNullOrBlank())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnSendMessage.setOnClickListener { sendMsg() }
        loadMessages()
    }

    private fun loadMessages() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val resp = ApiClient.cero.getMessages(convId)
                withContext(Dispatchers.Main) {
                    messages.clear(); messages.addAll(resp.data)
                    adapter.notifyDataSetChanged()
                    if (messages.isNotEmpty()) binding.rvMessages.scrollToPosition(messages.size - 1)
                }
            } catch (_: Exception) {}
        }
    }

    private fun sendMsg() {
        val txt = binding.etMessageInput.text.toString().trim()
        if (txt.isEmpty()) return
        binding.etMessageInput.setText("")
        SocketManager.sendTyping(convId, false)
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                ApiClient.cero.sendMessage(convId, mapOf("text" to txt))
            } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        SocketManager.leaveConversation(convId)
        super.onDestroy()
    }

    class MsgAdapter(private val items: List<ChatMessage>) : RecyclerView.Adapter<MsgAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val container: LinearLayout = v.findViewById(R.id.msgContainer)
            val bubble: LinearLayout = v.findViewById(R.id.msgBubble)
            val sender: TextView = v.findViewById(R.id.tvMsgSender)
            val body: TextView = v.findViewById(R.id.tvMsgBody)
        }
        override fun onCreateViewHolder(p: ViewGroup, vt: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_message, p, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, pos: Int) {
            val m = items[pos]
            val isMe = m.senderId == SecurityGuard.currentUserId
            h.container.gravity = if (isMe) Gravity.END else Gravity.START
            h.bubble.setBackgroundResource(if (isMe) R.drawable.bg_bubble_me else R.drawable.bg_bubble_other)
            h.sender.visibility = if (isMe) View.GONE else View.VISIBLE
            h.sender.text = m.senderName
            h.body.text = m.text
        }
    }
}
