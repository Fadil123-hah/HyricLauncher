package id.dilzx.cero.ui.modules

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import id.dilzx.cero.R
import id.dilzx.cero.core.BlurHelper
import id.dilzx.cero.core.ThemeManager
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.data.WaSenderItem
import id.dilzx.cero.databinding.ActivityWhatsappBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WhatsAppActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWhatsappBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWhatsappBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ThemeManager.applyWallpaper(this, binding.ivWaBg)
        BlurHelper.applySurfaceStyle(this, binding.waHeaderBlur, binding.waBlurRoot, 20f)
        BlurHelper.applySurfaceStyle(this, binding.cardWaPairingBlur, binding.waBlurRoot, 18f)
        BlurHelper.applySurfaceStyle(this, binding.cardWaSendBlur, binding.waBlurRoot, 18f)
        BlurHelper.applySurfaceStyle(this, binding.cardWaSendersBlur, binding.waBlurRoot, 18f)

        binding.btnBackWa.setOnClickListener { finish() }
        binding.spWaMode.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("private", "global"))

        binding.btnRequestPairing.setOnClickListener { requestPairing() }
        binding.btnSendWa.setOnClickListener { sendMessage() }
        binding.btnCheckWaInfo.setOnClickListener { checkWaInfo() }
        binding.btnRefreshSenders.setOnClickListener { loadStatsAndSenders() }

        loadStatsAndSenders()
    }

    private fun loadStatsAndSenders() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val stats = ApiClient.cero.getWaStats()
                val senders = ApiClient.cero.getWaSenders()
                withContext(Dispatchers.Main) {
                    binding.tvWaStats.text = "Private: ${stats.privateCount} • Global: ${stats.globalCount} • Total: ${stats.total}"
                    renderSenders(senders.connections)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvWaStats.text = "Gagal memuat status WA: ${e.message}"
                }
            }
        }
    }

    private fun renderSenders(list: List<WaSenderItem>) {
        binding.llWaSendersList.removeAllViews()
        if (list.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Belum ada sender WhatsApp tertaut."
                setTextColor(ContextCompat.getColor(this@WhatsAppActivity, R.color.cero_text_muted))
                textSize = 12f
            }
            binding.llWaSendersList.addView(empty)
            return
        }

        for (item in list) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundResource(R.drawable.bg_neo_card)
                setPadding(24, 18, 24, 18)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.bottomMargin = 14
                layoutParams = lp
            }
            val info = TextView(this).apply {
                text = "${item.sessionName} (+${item.number})\nMode: ${item.source.uppercase()} • ${item.status.uppercase()}"
                setTextColor(ContextCompat.getColor(this@WhatsAppActivity, R.color.cero_text_primary))
                textSize = 12f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val btnDel = Button(this).apply {
                text = "Hapus"
                isAllCaps = false
                textSize = 11f
                setTextColor(ContextCompat.getColor(this@WhatsAppActivity, R.color.cero_danger_red))
                setBackgroundResource(R.drawable.bg_input_formal)
                setOnClickListener { deleteSender(item.id) }
            }
            row.addView(info)
            row.addView(btnDel)
            binding.llWaSendersList.addView(row)
        }
    }

    private fun requestPairing() {
        val number = binding.etWaPairNumber.text.toString().trim()
        if (number.length < 8) {
            Toast.makeText(this, "Masukkan nomor WhatsApp internasional (misal 628xxxx).", Toast.LENGTH_SHORT).show()
            return
        }
        binding.tvPairingResult.text = "Membuat kode pairing..."
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.requestWaPairing(mapOf("number" to number))
                withContext(Dispatchers.Main) {
                    if (res.ok) {
                        binding.tvPairingResult.text = "Kode Pairing: ${res.pairingCode}\nSession: ${res.sessionName}"
                        binding.etWaPairNumber.setText("")
                        loadStatsAndSenders()
                    } else {
                        binding.tvPairingResult.text = res.error ?: "Gagal membuat pairing."
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { binding.tvPairingResult.text = "Error: ${e.message}" }
            }
        }
    }

    private fun sendMessage() {
        val target = binding.etWaTarget.text.toString().trim()
        val msg = binding.etWaMessage.text.toString().trim()
        val mode = binding.spWaMode.selectedItem?.toString() ?: "private"
        if (target.length < 8 || msg.isEmpty()) {
            Toast.makeText(this, "Nomor target dan pesan wajib diisi.", Toast.LENGTH_SHORT).show()
            return
        }
        binding.tvWaOutput.text = "Mengirim pesan..."
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.sendWaMessage(mapOf("target" to target, "message" to msg, "sender_mode" to mode))
                withContext(Dispatchers.Main) {
                    binding.tvWaOutput.text = if (res.ok) (res.message ?: "Pesan terkirim.") else (res.error ?: "Gagal mengirim.")
                    if (res.ok) binding.etWaMessage.setText("")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { binding.tvWaOutput.text = "Error: ${e.message}" }
            }
        }
    }

    private fun checkWaInfo() {
        val target = binding.etWaTarget.text.toString().trim()
        if (target.length < 8) {
            Toast.makeText(this, "Masukkan nomor pada kolom target.", Toast.LENGTH_SHORT).show()
            return
        }
        binding.tvWaOutput.text = "Memeriksa info nomor..."
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.getWaInfo(target)
                withContext(Dispatchers.Main) {
                    binding.tvWaOutput.text = "Nomor: ${res.number}\nStatus: ${res.status}\nSession: ${res.sessionName}\nInfo: ${res.bio}"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { binding.tvWaOutput.text = "Error: ${e.message}" }
            }
        }
    }

    private fun deleteSender(id: Int) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.deleteWaSender(id)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@WhatsAppActivity, res.message ?: "Selesai.", Toast.LENGTH_SHORT).show()
                    loadStatsAndSenders()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { Toast.makeText(this@WhatsAppActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }
    }
}
