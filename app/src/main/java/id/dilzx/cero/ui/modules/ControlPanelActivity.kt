package id.dilzx.cero.ui.modules

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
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
import id.dilzx.cero.data.ManagedDeviceItem
import id.dilzx.cero.databinding.ActivityControlPanelBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ControlPanelActivity : AppCompatActivity() {

    private lateinit var binding: ActivityControlPanelBinding
    private var selectedDevice: ManagedDeviceItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityControlPanelBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ThemeManager.applyWallpaper(this, binding.ivCpBg)
        BlurHelper.applySurfaceStyle(this, binding.cpHeaderBlur, binding.cpBlurRoot, 20f)
        BlurHelper.applySurfaceStyle(this, binding.cardCpDevicesBlur, binding.cpBlurRoot, 18f)
        BlurHelper.applySurfaceStyle(this, binding.cardCpControlBlur, binding.cpBlurRoot, 18f)

        binding.btnBackCp.setOnClickListener { finish() }
        binding.btnRefreshDevices.setOnClickListener { loadDevices() }
        binding.btnRegisterThisDevice.setOnClickListener { registerCurrentDevice() }

        binding.btnCmdInfo.setOnClickListener { sendCommand("device_info", "") }
        binding.btnCmdBattery.setOnClickListener { sendCommand("battery_status", "") }
        binding.btnCmdPing.setOnClickListener { sendCommand("ping_status", "") }
        binding.btnSendCustomCmd.setOnClickListener {
            val cmd = binding.etCustomCmd.text.toString().trim()
            if (cmd.isEmpty()) {
                Toast.makeText(this, "Masukkan perintah terlebih dahulu.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            sendCommand(cmd, "")
        }

        loadDevices()
    }

    private fun getCurrentBatteryPct(): Int {
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100) / scale else 100
    }

    private fun registerCurrentDevice() {
        val androidId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID) ?: "android-${System.currentTimeMillis()}"
        val model = "${Build.MANUFACTURER} ${Build.MODEL}"
        val androidVer = "Android ${Build.VERSION.RELEASE}"
        val battery = getCurrentBatteryPct()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.registerDevice(
                    mapOf(
                        "device_id" to androidId,
                        "name" to model,
                        "model" to model,
                        "android_version" to androidVer,
                        "battery" to battery
                    )
                )
                withContext(Dispatchers.Main) {
                    if (res.ok) {
                        Toast.makeText(this@ControlPanelActivity, "Perangkat ini berhasil didaftarkan.", Toast.LENGTH_SHORT).show()
                        loadDevices()
                    } else {
                        Toast.makeText(this@ControlPanelActivity, res.error ?: "Gagal mendaftarkan perangkat.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { Toast.makeText(this@ControlPanelActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    private fun loadDevices() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.getDevices()
                withContext(Dispatchers.Main) {
                    binding.tvCpStatus.text = "${res.data.size} perangkat terdaftar"
                    renderDevices(res.data)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvCpStatus.text = "Gagal memuat perangkat: ${e.message}"
                }
            }
        }
    }

    private fun renderDevices(list: List<ManagedDeviceItem>) {
        binding.llDeviceList.removeAllViews()
        if (list.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Belum ada perangkat terhubung. Tekan '+ HP Ini' di kanan atas untuk mendaftarkan perangkat Anda."
                setTextColor(ContextCompat.getColor(this@ControlPanelActivity, R.color.cero_text_muted))
                textSize = 12f
            }
            binding.llDeviceList.addView(empty)
            return
        }

        for (dev in list) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundResource(R.drawable.bg_neo_card)
                setPadding(24, 18, 24, 18)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.bottomMargin = 14
                layoutParams = lp
                setOnClickListener { selectDevice(dev) }
            }
            val info = TextView(this).apply {
                text = "${dev.name} (${dev.androidVersion})\nIP: ${dev.ip} • Baterai: ${dev.battery}% • ${dev.status}"
                setTextColor(ContextCompat.getColor(this@ControlPanelActivity, R.color.cero_text_primary))
                textSize = 12f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val btnDel = Button(this).apply {
                text = "Hapus"
                isAllCaps = false
                textSize = 11f
                setTextColor(ContextCompat.getColor(this@ControlPanelActivity, R.color.cero_danger_red))
                setBackgroundResource(R.drawable.bg_input_formal)
                setOnClickListener { deleteDevice(dev.deviceId) }
            }
            row.addView(info)
            row.addView(btnDel)
            binding.llDeviceList.addView(row)
        }

        if (selectedDevice == null) {
            selectDevice(list.first())
        }
    }

    private fun selectDevice(dev: ManagedDeviceItem) {
        selectedDevice = dev
        binding.tvSelectedDevice.text = "Aktif: ${dev.name} (${dev.deviceId.take(12)})"
        loadDeviceHistory(dev.deviceId)
    }

    private fun sendCommand(command: String, value: String) {
        val dev = selectedDevice
        if (dev == null) {
            Toast.makeText(this, "Pilih perangkat terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        binding.tvCmdOutput.text = "Mengirim perintah '$command'..."
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.sendDeviceCommand(dev.deviceId, mapOf("command" to command, "value" to value))
                withContext(Dispatchers.Main) {
                    binding.tvCmdOutput.text = if (res.ok) (res.result ?: "Perintah berhasil.") else (res.error ?: "Gagal.")
                    binding.etCustomCmd.setText("")
                    loadDeviceHistory(dev.deviceId)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { binding.tvCmdOutput.text = "Error: ${e.message}" }
            }
        }
    }

    private fun loadDeviceHistory(deviceId: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.getDeviceResponse(deviceId)
                withContext(Dispatchers.Main) {
                    if (res.history.isNotEmpty()) {
                        binding.tvCmdOutput.text = res.history.joinToString("\n") { "• [${it.command}] ${it.responseText}" }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private fun deleteDevice(deviceId: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.deleteDevice(deviceId)
                withContext(Dispatchers.Main) {
                    if (selectedDevice?.deviceId == deviceId) selectedDevice = null
                    Toast.makeText(this@ControlPanelActivity, res.message ?: "Selesai.", Toast.LENGTH_SHORT).show()
                    loadDevices()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { Toast.makeText(this@ControlPanelActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }
    }
}
