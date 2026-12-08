package id.web.dilzx.am.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator
import id.web.dilzx.am.R
import kotlin.math.max

/**
 * Renders the HD WebP Dilzx Code logo with a restrained, Unity-style diagonal
 * metallic specular glint masked strictly to the bright logo pixels.
 * The pure OLED black canvas stays untouched.
 */
class UnityGleamLogoView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var logoBitmap: Bitmap? = null
    private var luminanceMask: Bitmap? = null

    private val drawRect = RectF()
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val gleamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    }

    private var gleamShader: LinearGradient? = null
    private val shaderMatrix = Matrix()
    private var sweepFraction = -0.6f

    private var sweepAnimator: ValueAnimator? = null

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        decodeLogo()
    }

    private fun decodeLogo() {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        logoBitmap = BitmapFactory.decodeResource(resources, R.drawable.logo_dilzx_code, opts)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        val src = logoBitmap ?: return
        val scale = minOf(w.toFloat() / src.width, h.toFloat() / src.height)
        val drawW = src.width * scale
        val drawH = src.height * scale
        val left = (w - drawW) / 2f
        val top = (h - drawH) / 2f
        drawRect.set(left, top, left + drawW, top + drawH)

        // Build luminance alpha mask at display resolution so the specular gleam
        // reflects strictly off the white/blue emblem & typography, never the black backdrop.
        val maskW = drawW.toInt().coerceAtLeast(1)
        val maskH = drawH.toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(src, maskW, maskH, true)
        luminanceMask?.recycle()
        luminanceMask = buildLuminanceMask(scaled)
        if (scaled !== src) scaled.recycle()

        // Narrow, crisp diagonal specular beam (Unity splash style)
        val bandWidth = drawW * 0.42f
        gleamShader = LinearGradient(
            0f, 0f, bandWidth, bandWidth * 0.42f,
            intArrayOf(
                Color.TRANSPARENT,
                0x1AFFFFFF,
                0xA8FFFFFF.toInt(),
                0xF2FFFFFF.toInt(),
                0xA8FFFFFF.toInt(),
                0x1AFFFFFF,
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.24f, 0.44f, 0.50f, 0.56f, 0.76f, 1f),
            Shader.TileMode.CLAMP
        )
        gleamPaint.shader = gleamShader

        startGleam()
    }

    private fun buildLuminanceMask(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val peak = max(r, max(g, b))
            val alpha = if (peak <= 24) {
                0
            } else {
                (((peak - 24) * 255) / 231).coerceIn(0, 255)
            }
            pixels[i] = (alpha shl 24) or 0x00FFFFFF
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    fun startGleam() {
        if (sweepAnimator?.isRunning == true) return
        sweepAnimator = ValueAnimator.ofFloat(-0.55f, 1.55f).apply {
            duration = 2150L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = PathInterpolator(0.28f, 0.05f, 0.22f, 1.0f)
            addUpdateListener { anim ->
                sweepFraction = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun stopGleam() {
        sweepAnimator?.cancel()
        sweepAnimator = null
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val logo = logoBitmap ?: return
        val mask = luminanceMask ?: return
        val shader = gleamShader ?: return

        // 1. Base HD WebP logo
        canvas.drawBitmap(logo, null, drawRect, bitmapPaint)

        // 2. Specular gleam masked strictly to logo luminance
        val saveCount = canvas.saveLayer(drawRect, null)
        canvas.drawBitmap(mask, null, drawRect, maskPaint)

        val travel = drawRect.width() + drawRect.height() * 0.45f
        val dx = drawRect.left + (sweepFraction * travel) - (drawRect.width() * 0.25f)
        shaderMatrix.reset()
        shaderMatrix.setTranslate(dx, drawRect.top)
        shader.setLocalMatrix(shaderMatrix)

        canvas.drawRect(drawRect, gleamPaint)
        canvas.restoreToCount(saveCount)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stopGleam()
        luminanceMask?.recycle()
        luminanceMask = null
    }
}
