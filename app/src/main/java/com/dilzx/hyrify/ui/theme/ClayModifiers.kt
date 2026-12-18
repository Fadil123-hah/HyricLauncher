package com.dilzx.hyrify.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * True tactile Claymorphism surface:
 * - Soft pillow rounded geometry
 * - Elevated outer drop shadow tinted by theme
 * - Glossy top-left inner bevel highlight
 * - Subtle bottom-right inner shade for 3D puffy clay depth
 */
@Composable
fun Modifier.claySurface(
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 10.dp,
    tint: Color? = null,
    useSecondary: Boolean = false
): Modifier {
    val p = LocalClayPalette.current
    val base = tint ?: if (useSecondary) p.surfaceSecondary else p.surface
    val shape = RoundedCornerShape(cornerRadius)

    val topSurface = if (p.isDark) {
        Color(
            red = (base.red + 0.055f).coerceAtMost(1f),
            green = (base.green + 0.065f).coerceAtMost(1f),
            blue = (base.blue + 0.065f).coerceAtMost(1f),
            alpha = base.alpha
        )
    } else {
        Color.White
    }

    val bottomSurface = if (p.isDark) {
        Color(
            red = (base.red - 0.025f).coerceAtLeast(0f),
            green = (base.green - 0.025f).coerceAtLeast(0f),
            blue = (base.blue - 0.025f).coerceAtLeast(0f),
            alpha = base.alpha
        )
    } else {
        Color(0xFFEAF4F3)
    }

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            if (p.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.96f),
            Color.Transparent,
            if (p.isDark) Color.Black.copy(alpha = 0.35f) else HyrifyPrimaryDark.copy(alpha = 0.12f)
        ),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = if (p.isDark) Color.Black.copy(alpha = 0.65f) else HyrifyPrimaryDark.copy(alpha = 0.16f),
            spotColor = if (p.isDark) Color.Black.copy(alpha = 0.65f) else HyrifyPrimaryDark.copy(alpha = 0.22f)
        )
        .clip(shape)
        .background(Brush.linearGradient(listOf(topSurface, bottomSurface)))
        .border(width = 1.25.dp, brush = rimBrush, shape = shape)
        .drawWithContent {
            drawContent()
            // Subtle glossy top inner highlight arc for real clay puffiness
            val cr = cornerRadius.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        if (p.isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.55f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.45f
                ),
                topLeft = Offset(1.5f, 1.5f),
                size = Size(size.width - 3f, size.height - 3f),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = 2.5f)
            )
        }
}

@Composable
fun Modifier.clayPill(
    isSelected: Boolean,
    cornerRadius: Dp = 999.dp
): Modifier {
    val p = LocalClayPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val bg = if (isSelected) {
        Brush.verticalGradient(listOf(Color(0xFF33CFC6), HyrifyPrimary, HyrifyPrimaryDark))
    } else {
        Brush.verticalGradient(
            if (p.isDark) listOf(Color(0xFF283E40), Color(0xFF1D2F30))
            else listOf(Color.White, Color(0xFFE7F3F2))
        )
    }
    return this
        .shadow(
            elevation = if (isSelected) 10.dp else 4.dp,
            shape = shape,
            ambientColor = if (isSelected) HyrifyPrimary.copy(alpha = 0.55f) else p.dropShadow,
            spotColor = if (isSelected) HyrifyPrimaryDark.copy(alpha = 0.55f) else p.dropShadow
        )
        .clip(shape)
        .background(bg)
        .border(
            width = 1.2.dp,
            color = if (isSelected) HyrifyPrimaryLight.copy(alpha = 0.72f)
            else if (p.isDark) Color.White.copy(alpha = 0.09f) else Color.White,
            shape = shape
        )
}

@Composable
fun Modifier.clayShimmer(cornerRadius: Dp = 18.dp): Modifier {
    val p = LocalClayPalette.current
    val inf = rememberInfiniteTransition(label = "shimmer")
    val shift by inf.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    val base = if (p.isDark) Color(0xFF1E3031) else Color(0xFFE4F0EE)
    val hi = if (p.isDark) Color(0xFF2D4648) else Color(0xFFF6FCFB)
    return this
        .clip(RoundedCornerShape(cornerRadius))
        .background(
            Brush.linearGradient(
                colors = listOf(base, hi, base),
                start = Offset(shift, 0f),
                end = Offset(shift + 320f, 180f)
            )
        )
}
