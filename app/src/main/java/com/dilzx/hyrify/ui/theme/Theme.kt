package com.dilzx.hyrify.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class ClayPalette(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceSecondary: Color,
    val text: Color,
    val textSecondary: Color,
    val divider: Color,
    val highlightRim: Color,
    val dropShadow: Color,
    val primary: Color = HyrifyPrimary,
    val primaryDark: Color = HyrifyPrimaryDark,
    val primaryLight: Color = HyrifyPrimaryLight
)

val LocalClayPalette = staticCompositionLocalOf {
    ClayPalette(
        isDark = true,
        bg = DarkBackground,
        surface = DarkSurface,
        surfaceSecondary = DarkSurfaceSecondary,
        text = DarkText,
        textSecondary = DarkTextSecondary,
        divider = DarkDivider,
        highlightRim = Color.White.copy(alpha = 0.08f),
        dropShadow = Color.Black.copy(alpha = 0.45f)
    )
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val DarkScheme = darkColorScheme(
    primary = HyrifyPrimary,
    onPrimary = HyrifyOnPrimary,
    secondary = HyrifyPrimaryLight,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceSecondary,
    onBackground = DarkText,
    onSurface = DarkText,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkDivider
)

private val LightScheme = lightColorScheme(
    primary = HyrifyPrimary,
    onPrimary = HyrifyOnPrimary,
    secondary = HyrifyPrimaryDark,
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = LightSurfaceSecondary,
    onBackground = LightText,
    onSurface = LightText,
    onSurfaceVariant = LightTextSecondary,
    outline = LightDivider
)

@Composable
fun HyrifyTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val clay = if (isDark) {
        ClayPalette(
            isDark = true,
            bg = DarkBackground,
            surface = DarkSurface,
            surfaceSecondary = DarkSurfaceSecondary,
            text = DarkText,
            textSecondary = DarkTextSecondary,
            divider = DarkDivider,
            highlightRim = Color.White.copy(alpha = 0.09f),
            dropShadow = Color.Black.copy(alpha = 0.48f)
        )
    } else {
        ClayPalette(
            isDark = false,
            bg = LightBackground,
            surface = LightSurface,
            surfaceSecondary = LightSurfaceSecondary,
            text = LightText,
            textSecondary = LightTextSecondary,
            divider = LightDivider,
            highlightRim = Color.White.copy(alpha = 0.90f),
            dropShadow = Color(0xFF173536).copy(alpha = 0.10f)
        )
    }

    CompositionLocalProvider(LocalClayPalette provides clay) {
        MaterialTheme(
            colorScheme = if (isDark) DarkScheme else LightScheme,
            typography = HyrifyTypography,
            content = content
        )
    }
}
