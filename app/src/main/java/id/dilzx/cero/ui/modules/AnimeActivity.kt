package id.dilzx.cero.ui.modules

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import id.dilzx.cero.core.BlurHelper
import id.dilzx.cero.core.ThemeManager
import id.dilzx.cero.data.AnimeItem
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.databinding.ActivityAnimeBinding
import id.dilzx.cero.databinding.ItemAnimeBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AnimeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAnimeBinding
    private var ongoingList: List<AnimeItem> = emptyList()
    private var completedList: List<AnimeItem> = emptyList()
    private val adapter = AnimeAdapter { showDetail(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAnimeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ThemeManager.applyWallpaper(this, binding.ivAnimeBg)
        BlurHelper.applySurfaceStyle(this, binding.animeHeaderBlur, binding.animeBlurRoot, 20f)

        binding.btnBackAnime.setOnClickListener { finish() }
        binding.rvAnimeList.layoutManager = LinearLayoutManager(this)
        binding.rvAnimeList.adapter = adapter

        binding.btnAnimeOngoing.setOnClickListener {
            adapter.submit(ongoingList)
            binding.tvAnimeStatus.text = "Menampilkan ${ongoingList.size} anime ongoing"
        }
        binding.btnAnimeCompleted.setOnClickListener {
            adapter.submit(completedList)
            binding.tvAnimeStatus.text = "Menampilkan ${completedList.size} anime populer"
        }
        binding.btnAnimeSearch.setOnClickListener { doSearch() }

        loadHome()
    }

    private fun loadHome() {
        binding.tvAnimeStatus.text = "Memuat katalog anime..."
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.getAnimeHome()
                withContext(Dispatchers.Main) {
                    if (res.ok) {
                        ongoingList = res.ongoing
                        completedList = res.completed
                        adapter.submit(ongoingList)
                        binding.tvAnimeStatus.text = "Menampilkan ${ongoingList.size} anime ongoing"
                    } else {
                        binding.tvAnimeStatus.text = res.error ?: "Gagal memuat katalog."
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { binding.tvAnimeStatus.text = "Error: ${e.message}" }
            }
        }
    }

    private fun doSearch() {
        val q = binding.etAnimeSearch.text.toString().trim()
        if (q.isEmpty()) return
        binding.tvAnimeStatus.text = "Mencari '$q'..."
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.searchAnime(q)
                withContext(Dispatchers.Main) {
                    if (res.ok) {
                        adapter.submit(res.results)
                        binding.tvAnimeStatus.text = "Ditemukan ${res.results.size} hasil untuk '$q'"
                    } else {
                        binding.tvAnimeStatus.text = res.error ?: "Tidak ditemukan."
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { binding.tvAnimeStatus.text = "Error: ${e.message}" }
            }
        }
    }

    private fun showDetail(item: AnimeItem) {
        val builder = AlertDialog.Builder(this)
            .setTitle(item.title)
            .setMessage("Episode: ${item.episode}\nRating: ${item.rating}\nStatus: ${item.status}\n\n${item.synopsis.ifBlank { "Tidak ada sinopsis." }}")
            .setPositiveButton("Tutup", null)
        if (item.streamUrl.startsWith("http")) {
            builder.setNeutralButton("Buka Tautan") { _, _ ->
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.streamUrl)))
            }
        }
        builder.show()
    }

    private class AnimeAdapter(private val onClick: (AnimeItem) -> Unit) : RecyclerView.Adapter<AnimeAdapter.VH>() {
        private var items: List<AnimeItem> = emptyList()
        fun submit(list: List<AnimeItem>) { items = list; notifyDataSetChanged() }

        class VH(val b: ItemAnimeBinding) : RecyclerView.ViewHolder(b.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(ItemAnimeBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.b.tvAnimeTitle.text = item.title
            holder.b.tvAnimeMeta.text = "${item.episode} • ★ ${item.rating} • ${item.status}"
            holder.b.tvAnimeDesc.text = item.synopsis.ifBlank { "Ketuk untuk melihat detail" }
            if (item.poster.startsWith("http")) holder.b.ivAnimePoster.load(item.poster)
            holder.b.root.setOnClickListener { onClick(item) }
        }
    }
}
