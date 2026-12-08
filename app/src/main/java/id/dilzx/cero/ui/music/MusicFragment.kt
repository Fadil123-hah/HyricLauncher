package id.dilzx.cero.ui.music

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import id.dilzx.cero.R
import id.dilzx.cero.core.BlurHelper
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.data.MusicTrack
import id.dilzx.cero.databinding.FragmentMusicBinding
import id.dilzx.cero.service.MusicPlaybackService
import id.dilzx.cero.ui.main.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MusicFragment : Fragment() {

    private var _binding: FragmentMusicBinding? = null
    private val binding get() = _binding!!

    private val tracks = mutableListOf<MusicTrack>()
    private lateinit var adapter: TrackAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMusicBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val mainAct = requireActivity() as MainActivity
        BlurHelper.applySurfaceStyle(mainAct, binding.cardPlayerBlur, mainAct.getBlurRoot(), 18f)

        adapter = TrackAdapter(tracks) { index ->
            MusicPlaybackService.playTrackList(tracks.toList(), index)
        }
        binding.rvMusicTracks.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMusicTracks.adapter = adapter

        binding.btnMusicSearch.setOnClickListener {
            val q = binding.etMusicSearch.text.toString().trim()
            if (q.isNotEmpty()) searchTracks(q) else loadTrending()
        }

        binding.btnPlayPause.setOnClickListener { MusicPlaybackService.togglePlayPause() }
        binding.btnNextTrack.setOnClickListener { MusicPlaybackService.skipNext() }
        binding.btnPrevTrack.setOnClickListener { MusicPlaybackService.skipPrev() }

        binding.seekMusic.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) MusicPlaybackService.seekTo(progress.toLong())
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        viewLifecycleOwner.lifecycleScope.launch {
            MusicPlaybackService.uiState.collectLatest { st ->
                if (_binding == null) return@collectLatest
                binding.tvNowTitle.text = st.currentTrack?.title ?: "Belum ada lagu diputar"
                binding.tvNowArtist.text = st.currentTrack?.artist ?: "Pilih lagu di bawah"
                binding.tvPreloadStatus.text = st.statusText
                binding.btnPlayPause.setImageResource(if (st.isPlaying) R.drawable.ic_pause else R.drawable.ic_play)
                if (st.currentTrack?.thumbnail?.isNotBlank() == true) {
                    binding.ivNowArt.load(st.currentTrack.thumbnail)
                }
                if (st.durationMs > 0) {
                    binding.seekMusic.max = st.durationMs.toInt()
                    binding.seekMusic.progress = st.positionMs.toInt()
                }
            }
        }

        loadTrending()
    }

    private fun loadTrending() {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val resp = ApiClient.amDilzx.getMusicTrending()
                val combined = (resp.data + resp.heroTracks).distinctBy { it.effectiveId() }
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    tracks.clear(); tracks.addAll(combined); adapter.notifyDataSetChanged()
                }
            } catch (_: Exception) {}
        }
    }

    private fun searchTracks(q: String) {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val resp = ApiClient.amDilzx.searchMusic(q)
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    tracks.clear(); tracks.addAll(resp.tracks); adapter.notifyDataSetChanged()
                }
            } catch (_: Exception) {}
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    class TrackAdapter(private val items: List<MusicTrack>, private val onClick: (Int) -> Unit) : RecyclerView.Adapter<TrackAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val thumb: ImageView = v.findViewById(R.id.ivTrackThumb)
            val title: TextView = v.findViewById(R.id.tvTrackTitle)
            val artist: TextView = v.findViewById(R.id.tvTrackArtist)
        }
        override fun onCreateViewHolder(p: ViewGroup, vt: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_track, p, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, pos: Int) {
            val t = items[pos]
            h.title.text = t.title
            h.artist.text = t.artist
            if (t.thumbnail.isNotBlank()) h.thumb.load(t.thumbnail)
            h.itemView.setOnClickListener { onClick(pos) }
        }
    }
}
