package id.dilzx.cero.ui.modules

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import id.dilzx.cero.R
import id.dilzx.cero.core.BlurHelper
import id.dilzx.cero.core.ThemeManager
import id.dilzx.cero.data.ApiClient
import id.dilzx.cero.databinding.ActivityAiChatBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AiChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiChatBinding
    private val history = mutableListOf<Map<String, Any>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ThemeManager.applyWallpaper(this, binding.ivAiBg)
        BlurHelper.applySurfaceStyle(this, binding.aiHeaderBlur, binding.aiBlurRoot, 20f)

        binding.btnBackAi.setOnClickListener { finish() }
        binding.btnClearAi.setOnClickListener {
            history.clear()
            binding.llAiMessages.removeAllViews()
            addBubble("Halo! Saya KrakenX AI. Ada yang bisa saya bantu hari ini?", false)
        }
        binding.btnSendAi.setOnClickListener { sendPrompt() }

        addBubble("Halo! Saya KrakenX AI. Ada yang bisa saya bantu hari ini?", false)
    }

    private fun addBubble(text: String, isUser: Boolean) {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (isUser) Gravity.END else Gravity.START
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = 16
            layoutParams = lp
        }
        val tv = TextView(this).apply {
            this.text = text
            textSize = 13f
            setPadding(28, 20, 28, 20)
            setBackgroundResource(if (isUser) R.drawable.bg_bubble_me else R.drawable.bg_bubble_other)
            setTextColor(
                ContextCompat.getColor(
                    this@AiChatActivity,
                    if (isUser) R.color.cero_accent_contrast else R.color.cero_text_primary
                )
            )
            maxWidth = (resources.displayMetrics.widthPixels * 0.78).toInt()
        }
        wrapper.addView(tv)
        binding.llAiMessages.addView(wrapper)
        binding.svAiChat.post { binding.svAiChat.fullScroll(View.FOCUS_DOWN) }
    }

    private fun sendPrompt() {
        val prompt = binding.etAiPrompt.text.toString().trim()
        if (prompt.isEmpty()) return
        binding.etAiPrompt.setText("")
        addBubble(prompt, true)
        binding.tvAiStatus.text = "KrakenX AI sedang mengetik..."

        val snapshot = history.takeLast(6)
        history.add(mapOf("isUser" to true, "text" to prompt))

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = ApiClient.cero.sendAiChat(mapOf("prompt" to prompt, "history" to snapshot))
                withContext(Dispatchers.Main) {
                    binding.tvAiStatus.text = "Siap membantu diskusi & kode"
                    val reply = if (res.ok && !res.reply.isNullOrBlank()) res.reply else (res.error ?: "Tidak ada respons.")
                    history.add(mapOf("isUser" to false, "text" to reply))
                    addBubble(reply, false)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvAiStatus.text = "Gagal terhubung"
                    addBubble("Gagal menghubungi AI: ${e.message}", false)
                }
            }
        }
    }
}
