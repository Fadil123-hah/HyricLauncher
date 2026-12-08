package id.dilzx.cero.ui.info

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.dilzx.cero.R
import id.dilzx.cero.core.BlurHelper
import id.dilzx.cero.core.SecurityGuard
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.data.GlobalChatItem
import id.dilzx.cero.data.NewsItem
import id.dilzx.cero.data.SocketManager
import id.dilzx.cero.databinding.FragmentInfoBinding
import id.dilzx.cero.ui.main.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class InfoFragment : Fragment() {

    private var _binding: FragmentInfoBinding? = null
    private val binding get() = _binding!!

    private val newsList = mutableListOf<NewsItem>()
    private val globalList = mutableListOf<GlobalChatItem>()
    private lateinit var newsAdapter: NewsAdapter
    private lateinit var globalAdapter: GlobalChatAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentInfoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val mainAct = requireActivity() as MainActivity
        BlurHelper.applySurfaceStyle(mainAct, binding.cardMetricsBlur, mainAct.getBlurRoot(), 18f)

        newsAdapter = NewsAdapter(newsList)
        globalAdapter = GlobalChatAdapter(globalList)

        binding.rvNews.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNews.adapter = newsAdapter

        binding.rvGlobalChat.layoutManager = LinearLayoutManager(requireContext()).apply { stackFromEnd = true }
        binding.rvGlobalChat.adapter = globalAdapter

        if (SecurityGuard.currentRole in listOf("owner", "admin", "moderator")) {
            binding.btnPostNews.visibility = View.VISIBLE
            binding.btnPostNews.setOnClickListener { showPostNewsDialog() }
        }

        binding.tabNews.setOnClickListener { switchTab(showNews = true) }
        binding.tabGlobalChat.setOnClickListener { switchTab(showNews = false) }
        binding.btnSendGlobal.setOnClickListener { sendGlobalMessage() }

        SocketManager.onGlobalMessage = { obj ->
            activity?.runOnUiThread {
                globalList.add(
                    GlobalChatItem(
                        id = obj.optInt("id"),
                        userId = obj.optInt("user_id"),
                        username = obj.optString("username"),
                        displayName = obj.optString("display_name"),
                        role = obj.optString("role"),
                        message = obj.optString("message"),
                        createdAt = obj.optLong("created_at")
                    )
                )
                globalAdapter.notifyItemInserted(globalList.size - 1)
                binding.rvGlobalChat.scrollToPosition(globalList.size - 1)
            }
        }

        SocketManager.onNewsAdded = {
            activity?.runOnUiThread { loadNewsAndMetrics() }
        }

        loadNewsAndMetrics()
        loadGlobalChat()
    }

    private fun switchTab(showNews: Boolean) {
        binding.rvNews.visibility = if (showNews) View.VISIBLE else View.GONE
        binding.layoutGlobalChat.visibility = if (showNews) View.GONE else View.VISIBLE
        binding.tabNews.setBackgroundResource(if (showNews) R.drawable.bg_btn_primary else 0)
        binding.tabGlobalChat.setBackgroundResource(if (!showNews) R.drawable.bg_btn_primary else 0)
        binding.tabNews.setTextColor(requireContext().getColor(if (showNews) R.color.cero_accent_contrast else R.color.cero_text_secondary))
        binding.tabGlobalChat.setTextColor(requireContext().getColor(if (!showNews) R.color.cero_accent_contrast else R.color.cero_text_secondary))
    }

    private fun loadNewsAndMetrics() {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val metrics = ApiClient.cero.getMetrics()
                val newsResp = ApiClient.cero.getNews()
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    binding.tvMetricsDetail.text = "CPU ${metrics.cpuPercent}%  •  RAM ${metrics.ramPercent}%  •  Online ${metrics.onlineUsers}/${metrics.totalUsers}"
                    newsList.clear()
                    newsList.addAll(newsResp.data)
                    newsAdapter.notifyDataSetChanged()
                }
            } catch (_: Exception) {}
        }
    }

    private fun loadGlobalChat() {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val resp = ApiClient.cero.getGlobalChat()
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    globalList.clear()
                    globalList.addAll(resp.data)
                    globalAdapter.notifyDataSetChanged()
                    if (globalList.isNotEmpty()) binding.rvGlobalChat.scrollToPosition(globalList.size - 1)
                }
            } catch (_: Exception) {}
        }
    }

    private fun sendGlobalMessage() {
        val text = binding.etGlobalInput.text.toString().trim()
        if (text.isEmpty()) return
        binding.etGlobalInput.setText("")
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                ApiClient.cero.sendGlobalChat(mapOf("message" to text))
            } catch (_: Exception) {}
        }
    }

    private fun showPostNewsDialog() {
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 24, 40, 12)
        }
        val etTag = EditText(requireContext()).apply { hint = "Tag (INFO / UPDATE / ALERT)" }
        val etTitle = EditText(requireContext()).apply { hint = "Judul Berita" }
        val etContent = EditText(requireContext()).apply { hint = "Isi Berita" }
        box.addView(etTag); box.addView(etTitle); box.addView(etContent)

        AlertDialog.Builder(requireContext())
            .setTitle("Publikasikan Berita Real-Time")
            .setView(box)
            .setPositiveButton("Terbitkan") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        ApiClient.cero.postNews(mapOf(
                            "tag" to etTag.text.toString().ifBlank { "INFO" },
                            "title" to etTitle.text.toString(),
                            "content" to etContent.text.toString()
                        ))
                        withContext(Dispatchers.Main) { Toast.makeText(requireContext(), "Berita diterbitkan.", Toast.LENGTH_SHORT).show() }
                    } catch (_: Exception) {}
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    class NewsAdapter(private val items: List<NewsItem>) : RecyclerView.Adapter<NewsAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tag: TextView = v.findViewById(R.id.tvNewsTag)
            val author: TextView = v.findViewById(R.id.tvNewsAuthor)
            val title: TextView = v.findViewById(R.id.tvNewsTitle)
            val content: TextView = v.findViewById(R.id.tvNewsContent)
        }
        override fun onCreateViewHolder(p: ViewGroup, vt: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_news, p, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, pos: Int) {
            val item = items[pos]
            h.tag.text = item.tag
            h.author.text = "${item.authorDisplayName} (@${item.authorUsername})"
            h.title.text = item.title
            h.content.text = item.content
        }
    }

    class GlobalChatAdapter(private val items: List<GlobalChatItem>) : RecyclerView.Adapter<GlobalChatAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val sender: TextView = v.findViewById(R.id.tvGlobalSender)
            val msg: TextView = v.findViewById(R.id.tvGlobalMsg)
        }
        override fun onCreateViewHolder(p: ViewGroup, vt: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_global_chat, p, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, pos: Int) {
            val item = items[pos]
            h.sender.text = "${item.displayName} • ${item.role.uppercase()}"
            h.msg.text = item.message
        }
    }
}
