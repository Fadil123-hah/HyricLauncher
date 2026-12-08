package id.dilzx.cero.ui.modules

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import id.dilzx.cero.core.BlurHelper
import id.dilzx.cero.core.ThemeManager
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.data.SupportContacts
import id.dilzx.cero.databinding.ActivitySupportBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ActivitySupportActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySupportBinding
    private var contacts = SupportContacts()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySupportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ThemeManager.applyWallpaper(this, binding.ivSupportBg)
        BlurHelper.applySurfaceStyle(this, binding.supportHeaderBlur, binding.supportBlurRoot, 20f)
        BlurHelper.applySurfaceStyle(this, binding.cardNetInfoBlur, binding.supportBlurRoot, 18f)
        BlurHelper.applySurfaceStyle(this, binding.cardSupportBlur, binding.supportBlurRoot, 18f)
        BlurHelper.applySurfaceStyle(this, binding.cardActivityBlur, binding.supportBlurRoot, 18f)

        binding.btnBackSupport.setOnClickListener { finish() }
        binding.btnContactDev1.setOnClickListener { openUrl(contacts.dev1) }
        binding.btnContactDev2.setOnClickListener { openUrl(contacts.dev2) }
        binding.btnContactChannel.setOnClickListener { openUrl(contacts.channel) }
        binding.btnContactWa.setOnClickListener { openUrl(contacts.whatsapp) }

        loadData()
    }

    private fun openUrl(url: String) {
        if (url.startsWith("http")) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun loadData() {
        val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val net = ApiClient.cero.getNetworkInfo()
                val act = ApiClient.cero.getMyActivity()
                val sup = ApiClient.cero.getSupportContacts()
                withContext(Dispatchers.Main) {
                    if (sup.ok) contacts = sup.contacts
                    binding.tvNetInfoOutput.text = buildString {
                        append("Host: ${net.hostname} (${net.iface})\n")
                        append("IP: ${net.ip} • Gateway: ${net.gateway}\n")
                        append("MAC: ${net.mac}\n")
                        append("OS: ${net.os}")
                    }
                    binding.tvActivityOutput.text = if (act.data.isEmpty()) {
                        "Belum ada catatan aktivitas."
                    } else {
                        act.data.take(25).joinToString("\n") {
                            "[${fmt.format(Date(it.createdAt))}] ${it.action} — ${it.detail}"
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvNetInfoOutput.text = "Gagal memuat info: ${e.message}"
                    binding.tvActivityOutput.text = "Gagal memuat riwayat."
                }
            }
        }
    }
}
