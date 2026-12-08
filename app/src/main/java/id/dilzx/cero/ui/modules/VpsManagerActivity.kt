package id.dilzx.cero.ui.modules

import android.os.Bundle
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
import id.dilzx.cero.data.VpsNodeItem
import id.dilzx.cero.databinding.ActivityVpsManagerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VpsManagerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVpsManagerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVpsManagerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ThemeManager.applyWallpaper(this, binding.ivVpsBg)
        BlurHelper.applySurfaceStyle(this, binding.vpsHeaderBlur, binding.vpsBlurRoot, 20f)
        BlurHelper.applySurfaceStyle(this, binding.cardVpsAddBlur, binding.vpsBlurRoot, 18f)
        BlurHelper.applySurfaceStyle(this, binding.cardVpsListBlur, binding.vpsBlurRoot, 18f)
        BlurHelper.applySurfaceStyle(this, binding.cardVpsDiagBlur, binding.vpsBlurRoot, 18f)

        binding.btnBackVps.setOnClickListener { finish() }
        binding.btnAddVps.setOnClickListener { addVpsNode() }
        binding.btnRefreshVps.setOnClickListener { loadVpsAndMetrics() }
        binding.btnRunVpsCmd.setOnClickListener { runDiagnostic() }

        loadVpsAndMetrics()
    }

    private fun loadVpsAndMetrics() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val metrics = ApiClient.cero.getMetrics()
                val vpsRes = ApiClient.cero.getVpsNodes()
                withContext(Dispatchers.Main) {
                    binding.tvVpsMetrics.text = "CPU: ${metrics.cpuPercent}% • RAM: ${metrics.ramPercent}% • Nodes: ${vpsRes.servers.size}"
                    renderVpsList(vpsRes.servers)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvVpsMetrics.text = "Gagal memuat metrik: ${e.message}"
                }
            }
        }
    }

    private fun renderVpsList(list: List<VpsNodeItem>) {
        binding.llVpsList.removeAllViews()
        if (list.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Belum ada node VPS terhubung."
                setTextColor(ContextCompat.getColor(this@VpsManagerActivity, R.color.cero_text_muted))
                textSize = 12f
            }
            binding.llVpsList.addView(empty)
            return
        }

        for (node in list) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundResource(R.drawable.bg_neo_card)
                setPadding(24, 18, 24, 18)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.bottomMargin = 14
                layoutParams = lp
            }
            val info = TextView(this).apply {
                text = "${node.host} (${node.sshUser})\nPing: ${node.lastPingMs}ms • Owner: @${node.ownerUsername}"
                setTextColor(ContextCompat.getColor(this@VpsManagerActivity, R.color.cero_text_primary))
                textSize = 12f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val btnDel = Button(this).apply {
                text = "Hapus"
                isAllCaps = false
                textSize = 11f
                setTextColor(ContextCompat.getColor(this@VpsManagerActivity, R.color.cero_danger_red))
                setBackgroundResource(R.drawable.bg_input_formal)
                setOnClickListener { deleteVpsNode(node.id, node.host) }
            }
            row.addView(info)
            row.addView(btnDel)
            binding.llVpsList.addView(row)
        }
    }

    private fun addVpsNode() {
        val host = binding.etVpsHost.text.toString().trim()
        val user = binding.etVpsUser.text.toString().trim().ifBlank { "root" }
        val pass = binding.etVpsPass.text.toString()
        if (host.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Host dan SSH Password wajib diisi.", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.addVpsNode(mapOf("host" to host, "username" to user, "password" to pass))
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@VpsManagerActivity, res.message ?: res.error ?: "Selesai.", Toast.LENGTH_SHORT).show()
                    if (res.ok) {
                        binding.etVpsHost.setText("")
                        binding.etVpsPass.setText("")
                        loadVpsAndMetrics()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { Toast.makeText(this@VpsManagerActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    private fun deleteVpsNode(id: Int, host: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.deleteVpsNode(mapOf("id" to id, "host" to host))
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@VpsManagerActivity, res.message ?: "Node dihapus.", Toast.LENGTH_SHORT).show()
                    loadVpsAndMetrics()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { Toast.makeText(this@VpsManagerActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    private fun runDiagnostic() {
        val cmd = binding.etVpsCmd.text.toString().trim().ifBlank { "uptime" }
        binding.tvVpsCmdOutput.text = "Menjalankan '$cmd'..."
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.sendVpsCommand(mapOf("command" to cmd, "host" to "all"))
                withContext(Dispatchers.Main) {
                    binding.tvVpsCmdOutput.text = res.message ?: res.error ?: "Selesai."
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { binding.tvVpsCmdOutput.text = "Error: ${e.message}" }
            }
        }
    }
}
