package id.dilzx.cero.ui.chat

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.dilzx.cero.R
import id.dilzx.cero.data.*
import id.dilzx.cero.databinding.FragmentChatListBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Chat User ala Telegram:
 * - Story 24 jam (lihat & buat story)
 * - Pencarian user real-time untuk memulai DM 1-on-1
 * - Pembuatan Grup Chat
 * - Daftar percakapan dengan status Online (titik hijau)
 */
class ChatListFragment : Fragment() {

    private var _binding: FragmentChatListBinding? = null
    private val binding get() = _binding!!

    private val stories = mutableListOf<StoryItem>()
    private val conversations = mutableListOf<ConversationItem>()
    private val searchedUsers = mutableListOf<UserProfile>()

    private lateinit var storyAdapter: StoryAdapter
    private lateinit var convAdapter: ConvAdapter
    private lateinit var userSearchAdapter: UserSearchAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentChatListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        storyAdapter = StoryAdapter(stories) { story ->
            AlertDialog.Builder(requireContext())
                .setTitle("${story.displayName} (@${story.username})")
                .setMessage(story.caption)
                .setPositiveButton("Tutup", null)
                .show()
        }
        binding.rvStories.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvStories.adapter = storyAdapter

        convAdapter = ConvAdapter(conversations) { conv ->
            val i = Intent(requireContext(), ChatRoomActivity::class.java).apply {
                putExtra("conversation_id", conv.id)
                putExtra("title", conv.title)
                putExtra("is_online", conv.peerOnline)
                putExtra("type", conv.type)
            }
            startActivity(i)
        }
        binding.rvConversations.layoutManager = LinearLayoutManager(requireContext())
        binding.rvConversations.adapter = convAdapter

        userSearchAdapter = UserSearchAdapter(searchedUsers) { user ->
            startDmWith(user)
        }
        binding.rvUserSearch.layoutManager = LinearLayoutManager(requireContext())
        binding.rvUserSearch.adapter = userSearchAdapter

        binding.etSearchUser.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim() ?: ""
                if (q.isEmpty()) {
                    binding.rvUserSearch.visibility = View.GONE
                } else {
                    searchUsers(q)
                }
            }
        })

        binding.btnAddStory.setOnClickListener { showAddStoryDialog() }
        binding.btnNewGroup.setOnClickListener { showCreateGroupDialog() }

        SocketManager.onPresenceUpdate = { activity?.runOnUiThread { loadData() } }
        SocketManager.onStoryAdded = { activity?.runOnUiThread { loadData() } }

        loadData()
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val st = ApiClient.cero.getStories()
                val cv = ApiClient.cero.getConversations()
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    stories.clear(); stories.addAll(st.data); storyAdapter.notifyDataSetChanged()
                    conversations.clear(); conversations.addAll(cv.data); convAdapter.notifyDataSetChanged()
                }
            } catch (_: Exception) {}
        }
    }

    private fun searchUsers(q: String) {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val resp = ApiClient.cero.searchUsers(q)
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    searchedUsers.clear(); searchedUsers.addAll(resp.data)
                    userSearchAdapter.notifyDataSetChanged()
                    binding.rvUserSearch.visibility = if (searchedUsers.isNotEmpty()) View.VISIBLE else View.GONE
                }
            } catch (_: Exception) {}
        }
    }

    private fun startDmWith(user: UserProfile) {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val resp = ApiClient.cero.startDm(mapOf("target_user_id" to user.id))
                withContext(Dispatchers.Main) {
                    if (resp.ok && resp.conversationId > 0) {
                        binding.etSearchUser.setText("")
                        val i = Intent(requireContext(), ChatRoomActivity::class.java).apply {
                            putExtra("conversation_id", resp.conversationId)
                            putExtra("title", user.displayName)
                            putExtra("is_online", user.isOnline)
                            putExtra("type", "dm")
                        }
                        startActivity(i)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private fun showAddStoryDialog() {
        val et = EditText(requireContext()).apply { hint = "Tulis pembaruan story (aktif 24 jam)..." }
        AlertDialog.Builder(requireContext())
            .setTitle("Buat Story")
            .setView(et)
            .setPositiveButton("Bagikan") { _, _ ->
                val cap = et.text.toString().trim()
                if (cap.isNotEmpty()) {
                    viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                        try {
                            ApiClient.cero.postStory(mapOf("caption" to cap, "bg_hex" to "#1E2228"))
                            withContext(Dispatchers.Main) { loadData() }
                        } catch (_: Exception) {}
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showCreateGroupDialog() {
        val et = EditText(requireContext()).apply { hint = "Nama Grup Baru" }
        AlertDialog.Builder(requireContext())
            .setTitle("Buat Grup Chat")
            .setView(et)
            .setPositiveButton("Buat") { _, _ ->
                val title = et.text.toString().trim()
                if (title.isNotEmpty()) {
                    viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                        try {
                            val resp = ApiClient.cero.createGroup(mapOf("title" to title, "member_ids" to emptyList<Int>()))
                            withContext(Dispatchers.Main) {
                                if (resp.ok) {
                                    Toast.makeText(requireContext(), "Grup '$title' dibuat.", Toast.LENGTH_SHORT).show()
                                    loadData()
                                }
                            }
                        } catch (_: Exception) {}
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    class StoryAdapter(private val items: List<StoryItem>, private val onClick: (StoryItem) -> Unit) : RecyclerView.Adapter<StoryAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val init: TextView = v.findViewById(R.id.tvStoryInitial)
            val name: TextView = v.findViewById(R.id.tvStoryName)
        }
        override fun onCreateViewHolder(p: ViewGroup, vt: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_story, p, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, pos: Int) {
            val it = items[pos]
            h.init.text = it.displayName.take(1).uppercase()
            h.name.text = it.displayName
            h.itemView.setOnClickListener { _ -> onClick(it) }
        }
    }

    class ConvAdapter(private val items: List<ConversationItem>, private val onClick: (ConversationItem) -> Unit) : RecyclerView.Adapter<ConvAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val init: TextView = v.findViewById(R.id.tvConvInitial)
            val dot: View = v.findViewById(R.id.vOnlineDot)
            val title: TextView = v.findViewById(R.id.tvConvTitle)
            val last: TextView = v.findViewById(R.id.tvConvLastMsg)
        }
        override fun onCreateViewHolder(p: ViewGroup, vt: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_conversation, p, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, pos: Int) {
            val it = items[pos]
            h.init.text = it.title.take(1).uppercase()
            h.dot.visibility = if (it.peerOnline) View.VISIBLE else View.GONE
            h.title.text = if (it.type == "group") "${it.title} (${it.memberCount})" else it.title
            h.last.text = it.lastMessage
            h.itemView.setOnClickListener { _ -> onClick(it) }
        }
    }

    class UserSearchAdapter(private val items: List<UserProfile>, private val onClick: (UserProfile) -> Unit) : RecyclerView.Adapter<UserSearchAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val init: TextView = v.findViewById(R.id.tvConvInitial)
            val dot: View = v.findViewById(R.id.vOnlineDot)
            val title: TextView = v.findViewById(R.id.tvConvTitle)
            val last: TextView = v.findViewById(R.id.tvConvLastMsg)
        }
        override fun onCreateViewHolder(p: ViewGroup, vt: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_conversation, p, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, pos: Int) {
            val u = items[pos]
            h.init.text = u.displayName.take(1).uppercase()
            h.dot.visibility = if (u.isOnline) View.VISIBLE else View.GONE
            h.title.text = u.displayName
            h.last.text = "@${u.username} • Tap untuk mulai DM"
            h.itemView.setOnClickListener { _ -> onClick(u) }
        }
    }
}
