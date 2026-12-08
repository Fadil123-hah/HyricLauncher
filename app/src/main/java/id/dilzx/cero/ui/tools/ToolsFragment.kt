package id.dilzx.cero.ui.tools

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.gson.JsonElement
import id.dilzx.cero.core.BlurHelper
import id.dilzx.cero.core.SecurityGuard
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.databinding.FragmentToolsBinding
import id.dilzx.cero.ui.main.MainActivity
import id.dilzx.cero.ui.modules.ActivitySupportActivity
import id.dilzx.cero.ui.modules.AiChatActivity
import id.dilzx.cero.ui.modules.AnimeActivity
import id.dilzx.cero.ui.modules.ControlPanelActivity
import id.dilzx.cero.ui.modules.QrGeneratorActivity
import id.dilzx.cero.ui.modules.RolePanelActivity
import id.dilzx.cero.ui.modules.VpsManagerActivity
import id.dilzx.cero.ui.modules.WhatsAppActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ToolsFragment : Fragment() {

    private var _binding: FragmentToolsBinding? = null
    private val binding get() = _binding!!
    private var lastExtractedUrl: String? = null

    private val platforms = listOf("TikTok", "Instagram", "YouTube MP4", "Facebook", "Twitter / X", "CapCut", "Pinterest")

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentToolsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val mainAct = requireActivity() as MainActivity
        BlurHelper.applySurfaceStyle(mainAct, binding.cardModulesBlur, mainAct.getBlurRoot(), 18f)
        BlurHelper.applySurfaceStyle(mainAct, binding.cardDownloaderBlur, mainAct.getBlurRoot(), 18f)
        BlurHelper.applySurfaceStyle(mainAct, binding.cardLyricsBlur, mainAct.getBlurRoot(), 18f)
        BlurHelper.applySurfaceStyle(mainAct, binding.cardDomainBlur, mainAct.getBlurRoot(), 18f)
        BlurHelper.applySurfaceStyle(mainAct, binding.cardAdminUserBlur, mainAct.getBlurRoot(), 18f)

        // Peluncur Modul & Panel Tambahan (Gaya CERO v1)
        binding.btnOpenWhatsApp.setOnClickListener { startActivity(Intent(requireContext(), WhatsAppActivity::class.java)) }
        binding.btnOpenControlPanel.setOnClickListener { startActivity(Intent(requireContext(), ControlPanelActivity::class.java)) }
        binding.btnOpenVps.setOnClickListener { startActivity(Intent(requireContext(), VpsManagerActivity::class.java)) }
        binding.btnOpenAiChat.setOnClickListener { startActivity(Intent(requireContext(), AiChatActivity::class.java)) }
        binding.btnOpenQrGen.setOnClickListener { startActivity(Intent(requireContext(), QrGeneratorActivity::class.java)) }
        binding.btnOpenAnime.setOnClickListener { startActivity(Intent(requireContext(), AnimeActivity::class.java)) }
        binding.btnOpenSupport.setOnClickListener { startActivity(Intent(requireContext(), ActivitySupportActivity::class.java)) }

        val role = SecurityGuard.currentRole.lowercase()
        if (role in listOf("owner", "moderator", "partner", "admin", "reseller")) {
            binding.btnOpenRolePanel.visibility = View.VISIBLE
            binding.btnOpenRolePanel.setOnClickListener { startActivity(Intent(requireContext(), RolePanelActivity::class.java)) }
        }
        if (role in listOf("owner", "admin")) {
            binding.cardAdminUserBlur.visibility = View.VISIBLE
            binding.btnCreateAccount.setOnClickListener { createMemberAccount() }
        }

        binding.btnCheckDomain.setOnClickListener { checkDomain() }
        binding.spPlatform.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, platforms)
        binding.btnFetchDownload.setOnClickListener { fetchDownload() }
        binding.btnSaveMedia.setOnClickListener { lastExtractedUrl?.let { enqueueSystemDownload(it) } }
        binding.btnSearchLyrics.setOnClickListener { fetchLyrics() }
    }

    private fun fetchDownload() {
        val url = binding.etDownloadUrl.text.toString().trim()
        if (url.isEmpty()) {
            Toast.makeText(requireContext(), "Tempel tautan terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        val platform = binding.spPlatform.selectedItem.toString()
        binding.tvDownloadResult.text = "Memproses melalui am.dilzx.web.id ($platform)..."
        binding.btnSaveMedia.visibility = View.GONE
        lastExtractedUrl = null

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val json: JsonElement = when (platform) {
                    "TikTok" -> ApiClient.amDilzx.downloadTikTok(url)
                    "Instagram" -> ApiClient.amDilzx.downloadInstagram(url)
                    "YouTube MP4" -> ApiClient.amDilzx.downloadYouTube(url)
                    "Facebook" -> ApiClient.amDilzx.downloadFacebook(url)
                    "Twitter / X" -> ApiClient.amDilzx.downloadTwitter(url)
                    "CapCut" -> ApiClient.amDilzx.downloadCapCut(mapOf("url" to url))
                    else -> ApiClient.amDilzx.downloadPinterest(url)
                }
                val foundUrl = findFirstMediaUrl(json)
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    if (foundUrl != null) {
                        lastExtractedUrl = foundUrl
                        binding.tvDownloadResult.text = "Media ditemukan:\n$foundUrl"
                        binding.btnSaveMedia.visibility = View.VISIBLE
                    } else {
                        binding.tvDownloadResult.text = "Respons API:\n${json.toString().take(360)}"
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvDownloadResult.text = "Gagal mengambil media: ${e.message}"
                }
            }
        }
    }

    private fun findFirstMediaUrl(el: JsonElement?): String? {
        if (el == null || el.isJsonNull) return null
        if (el.isJsonPrimitive && el.asJsonPrimitive.isString) {
            val s = el.asString
            if (s.startsWith("http") && (s.contains(".mp4") || s.contains(".mp3") || s.contains("video") || s.contains("download") || s.contains("cdn") || s.contains("media"))) {
                return s
            }
        } else if (el.isJsonObject) {
            val obj = el.asJsonObject
            for (pref in listOf("hd", "play", "video", "url", "downloadUrl", "mp4", "link")) {
                if (obj.has(pref)) findFirstMediaUrl(obj.get(pref))?.let { return it }
            }
            for ((_, v) in obj.entrySet()) {
                findFirstMediaUrl(v)?.let { return it }
            }
        } else if (el.isJsonArray) {
            for (item in el.asJsonArray) {
                findFirstMediaUrl(item)?.let { return it }
            }
        }
        return null
    }

    private fun enqueueSystemDownload(mediaUrl: String) {
        try {
            val dm = requireContext().getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val req = DownloadManager.Request(Uri.parse(mediaUrl))
                .setTitle("CERO Media Download")
                .setDescription("Mengunduh media dari am.dilzx.web.id")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "cero_${System.currentTimeMillis()}.mp4")
            dm.enqueue(req)
            Toast.makeText(requireContext(), "Unduhan dimulai (cek notifikasi).", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Gagal memulai unduhan: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun fetchLyrics() {
        val q = binding.etLyricsQuery.text.toString().trim()
        if (q.isEmpty()) return
        binding.tvLyricsOutput.text = "Mencari lirik..."
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.amDilzx.searchLyrics(q)
                withContext(Dispatchers.Main) {
                    binding.tvLyricsOutput.text = res.toString().take(1200)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { binding.tvLyricsOutput.text = "Gagal: ${e.message}" }
            }
        }
    }

    private fun checkDomain() {
        val domain = binding.etDomainQuery.text.toString().trim()
        if (domain.isEmpty()) return
        binding.tvDomainOutput.text = "Memeriksa DNS $domain..."
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.lookupDomain(domain)
                withContext(Dispatchers.Main) { binding.tvDomainOutput.text = res.toString() }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { binding.tvDomainOutput.text = "Gagal: ${e.message}" }
            }
        }
    }

    private fun createMemberAccount() {
        val u = binding.etNewAccUser.text.toString().trim()
        val p = binding.etNewAccPass.text.toString()
        val exp = binding.etNewAccExp.text.toString().trim().ifBlank { "2028-12-31" }
        if (u.isEmpty() || p.isEmpty()) {
            Toast.makeText(requireContext(), "Username & password wajib diisi.", Toast.LENGTH_SHORT).show()
            return
        }
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.adminCreateUser(mapOf("username" to u, "password" to p, "role" to "member", "expired_date" to exp))
                withContext(Dispatchers.Main) {
                    if (res.ok) {
                        binding.etNewAccUser.setText(""); binding.etNewAccPass.setText("")
                        Toast.makeText(requireContext(), "Akun @$u berhasil dibuat (exp: $exp).", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), res.error ?: "Gagal membuat akun.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
