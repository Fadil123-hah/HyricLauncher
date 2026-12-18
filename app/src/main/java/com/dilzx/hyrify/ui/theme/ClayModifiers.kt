package com.dilzx.hyrify.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Claymorphism surface modifier with soft outer drop shadow,
 * subtle top-left bevel highlight, and rounded pillow geometry.
 */
@Composable
fun Modifier.claySurface(
    cornerRadius: Dp = 20.dp,
    elevation: Dp = 8.dp,
    tint: Color? = null,
    useSecondary: Boolean = false
): Modifier {
    val p = LocalClayPalette.current
    val base = tint ?: if (useSecondary) p.surfaceSecondary else p.surface
    val shape = RoundedCornerShape(cornerRadius)
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            p.highlightRim,
            Color.Transparent,
            p.dropShadow.copy(alpha = if (p.isDark) 0.25f else 0.08f)
        )
    )
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = p.dropShadow,
            spotColor = p.dropShadow
        )
        .clip(shape)
        .background(base)
        .border(width = 1.dp, brush = rimBrush, shape = shape)
}

@Composable
fun Modifier.clayPill(
    isSelected: Boolean,
    cornerRadius: Dp = 999.dp
): Modifier {
    val p = LocalClayPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val bg = if (isSelected) {
        Brush.verticalGradient(listOf(HyrifyPrimaryLight.copy(alpha = 0.2f).let { HyrifyPrimary }, HyrifyPrimaryDark))
    } else {
        Brush.verticalGradient(listOf(p.surfaceSecondary, p.surface))
    }
    return this
        .shadow(
            elevation = if (isSelected) 6.dp else 2.dp,
            shape = shape,
            ambientColor = if (isSelected) HyrifyPrimaryDark.copy(alpha = 0.45f) else p.dropShadow,
            spotColor = if (isSelected) HyrifyPrimaryDark.copy(alpha = 0.45f) else p.dropShadow
        )
        .clip(shape)
        .background(bg)
        .border(
            width = 1.dp,
            color = if (isSelected) HyrifyPrimaryLight.copy(alpha = 0.55f) else p.divider,
            shape = shape
        )
}
