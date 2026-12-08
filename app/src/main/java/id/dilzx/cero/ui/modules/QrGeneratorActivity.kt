package id.dilzx.cero.ui.modules

import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import coil.load
import id.dilzx.cero.core.BlurHelper
import id.dilzx.cero.core.ThemeManager
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.databinding.ActivityQrGeneratorBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class QrGeneratorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQrGeneratorBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQrGeneratorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ThemeManager.applyWallpaper(this, binding.ivQrBg)
        BlurHelper.applySurfaceStyle(this, binding.qrHeaderBlur, binding.qrBlurRoot, 20f)
        BlurHelper.applySurfaceStyle(this, binding.cardQrBlur, binding.qrBlurRoot, 18f)

        binding.btnBackQr.setOnClickListener { finish() }
        binding.btnGenerateQr.setOnClickListener { generateQr() }
    }

    private fun generateQr() {
        val text = binding.etQrText.text.toString().trim()
        if (text.isEmpty()) {
            Toast.makeText(this, "Masukkan teks atau tautan terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        binding.tvQrStatus.text = "Membuat QR Code..."
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.generateQr(text)
                withContext(Dispatchers.Main) {
                    if (res.ok && res.dataUrl.isNotBlank()) {
                        binding.ivQrPreview.visibility = View.VISIBLE
                        if (res.dataUrl.startsWith("data:image")) {
                            val b64 = res.dataUrl.substringAfter("base64,")
                            val bytes = Base64.decode(b64, Base64.DEFAULT)
                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            binding.ivQrPreview.setImageBitmap(bmp)
                        } else {
                            binding.ivQrPreview.load(res.dataUrl)
                        }
                        binding.tvQrStatus.text = "QR berhasil dibuat untuk:\n${res.text}"
                    } else {
                        binding.tvQrStatus.text = res.error ?: "Gagal membuat QR."
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { binding.tvQrStatus.text = "Error: ${e.message}" }
            }
        }
    }
}
