package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode
import com.example.domain.model.UiSurfaceStyle

@Immutable
data class HyrifyClayPalette(
    val isDark: Boolean,
    val surfaceStyle: UiSurfaceStyle,
    val background: Color,
    val surface: Color,
    val surfaceConvexTop: Color,
    val surfaceConvexBottom: Color,
    val surfaceSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val shadowDark: Color,
    val shadowAmbient: Color,
    val highlight: Color,
    val innerShadow: Color,
    val border: Color,
    val glassSurface: Color,
    val glassSecondary: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val primary: Color = TurquoisePrimary,
    val primaryBright: Color = TurquoisePrimaryBright,
    val primaryDark: Color = TurquoisePrimaryDark,
    val primaryLight: Color = TurquoisePrimaryLight
)

val LocalHyrifyClayPalette = staticCompositionLocalOf {
    HyrifyClayPalette(
        isDark = false,
        surfaceStyle = UiSurfaceStyle.CLAY_3D,
        background = LightBackground,
        surface = LightSurface,
        surfaceConvexTop = LightSurfaceConvexTop,
        surfaceConvexBottom = LightSurfaceConvexBottom,
        surfaceSecondary = LightSurfaceSecondary,
        textPrimary = LightTextPrimary,
        textSecondary = LightTextSecondary,
        shadowDark = LightShadowDark,
        shadowAmbient = LightShadowAmbient,
        highlight = LightHighlight,
        innerShadow = LightInnerShadow,
        border = LightBorder,
        glassSurface = LightGlassSurface,
        glassSecondary = LightGlassSecondary,
        glassBorderTop = LightGlassBorderTop,
        glassBorderBottom = LightGlassBorderBottom
    )
}

private val LightColorScheme = lightColorScheme(
    primary = TurquoisePrimary,
    onPrimary = Color.White,
    primaryContainer = TurquoisePrimaryLight,
    onPrimaryContainer = LightTextPrimary,
    secondary = TurquoisePrimaryDark,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceSecondary,
    onSecondaryContainer = LightTextPrimary,
    tertiary = TurquoisePrimaryBright,
    onTertiary = LightTextPrimary,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceSecondary,
    onSurfaceVariant = LightTextSecondary,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = LightBackground,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceSecondary,
    surfaceContainerHighest = LightSurfaceConvexBottom,
    outline = LightBorder,
    error = HyrifyError,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = TurquoisePrimary,
    onPrimary = Color.White,
    primaryContainer = TurquoisePrimaryDark,
    onPrimaryContainer = Color.White,
    secondary = TurquoisePrimaryLight,
    onSecondary = Color.Black,
    secondaryContainer = DarkSurfaceSecondary,
    onSecondaryContainer = Color.White,
    tertiary = TurquoisePrimaryBright,
    onTertiary = Color.Black,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceSecondary,
    onSurfaceVariant = DarkTextSecondary,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = Color(0xFF0E0E11),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceSecondary,
    surfaceContainerHighest = DarkSurfaceConvexTop,
    outline = DarkBorder,
    error = HyrifyError,
    onError = Color.White
)

val HyrifyShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun HyrifyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    surfaceStyle: UiSurfaceStyle = UiSurfaceStyle.CLAY_3D,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val clayPalette = if (useDark) {
        HyrifyClayPalette(
            isDark = true,
            surfaceStyle = surfaceStyle,
            background = DarkBackground,
            surface = DarkSurface,
            surfaceConvexTop = DarkSurfaceConvexTop,
            surfaceConvexBottom = DarkSurfaceConvexBottom,
            surfaceSecondary = DarkSurfaceSecondary,
            textPrimary = DarkTextPrimary,
            textSecondary = DarkTextSecondary,
            shadowDark = DarkShadowDark,
            shadowAmbient = DarkShadowAmbient,
            highlight = DarkHighlight,
            innerShadow = DarkInnerShadow,
            border = DarkBorder,
            glassSurface = DarkGlassSurface,
            glassSecondary = DarkGlassSecondary,
            glassBorderTop = DarkGlassBorderTop,
            glassBorderBottom = DarkGlassBorderBottom
        )
    } else {
        HyrifyClayPalette(
            isDark = false,
            surfaceStyle = surfaceStyle,
            background = LightBackground,
            surface = LightSurface,
            surfaceConvexTop = LightSurfaceConvexTop,
            surfaceConvexBottom = LightSurfaceConvexBottom,
            surfaceSecondary = LightSurfaceSecondary,
            textPrimary = LightTextPrimary,
            textSecondary = LightTextSecondary,
            shadowDark = LightShadowDark,
            shadowAmbient = LightShadowAmbient,
            highlight = LightHighlight,
            innerShadow = LightInnerShadow,
            border = LightBorder,
            glassSurface = LightGlassSurface,
            glassSecondary = LightGlassSecondary,
            glassBorderTop = LightGlassBorderTop,
            glassBorderBottom = LightGlassBorderBottom
        )
    }

    CompositionLocalProvider(LocalHyrifyClayPalette provides clayPalette) {
        MaterialTheme(
            colorScheme = if (useDark) DarkColorScheme else LightColorScheme,
            typography = HyrifyTypography,
            shapes = HyrifyShapes,
            content = content
        )
    }
}
