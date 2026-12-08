package id.dilzx.cero.core

import android.app.Activity
import android.os.Build
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import eightbitlab.com.blurview.BlurView
import eightbitlab.com.blurview.RenderEffectBlur
import eightbitlab.com.blurview.RenderScriptBlur
import id.dilzx.cero.R

/**
 * REAL BLUR untuk Android 8 - 11 (RenderScriptBlur) DAN Android 12 - 15+ (RenderEffectBlur).
 * Bukan sekadar translucent tint — benar-benar memblur background di belakang card secara live.
 */
object BlurHelper {
    @Suppress("DEPRECATION")
    fun applySurfaceStyle(
        activity: Activity,
        blurView: BlurView,
        rootToBlur: ViewGroup,
        radius: Float = 18f
    ) {
        val isGlass = ThemeManager.isGlassMode(activity)
        if (isGlass) {
            val algorithm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                RenderEffectBlur()
            } else {
                RenderScriptBlur(activity)
            }
            blurView.setupWith(rootToBlur, algorithm)
                .setFrameClearDrawable(activity.window.decorView.background)
                .setBlurRadius(radius)
                .setBlurAutoUpdate(true)
            blurView.setBlurEnabled(true)
            blurView.setOverlayColor(ContextCompat.getColor(activity, R.color.cero_glass_overlay))
            blurView.setBackgroundResource(R.drawable.bg_glass_stroke)
        } else {
            // Mode Neo / Solid Clean: matikan blur untuk performa maksimal
            blurView.setBlurEnabled(false)
            blurView.setBackgroundResource(R.drawable.bg_neo_card)
        }
    }
}
