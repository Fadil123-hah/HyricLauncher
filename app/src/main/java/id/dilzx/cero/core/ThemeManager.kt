package id.dilzx.cero.core

import android.content.Context
import android.net.Uri
import android.widget.ImageView
import coil.load
import id.dilzx.cero.R
import java.io.File

/**
 * Mengatur 2 Mode Tema Utama:
 * 1. MODE_GLASS — Real GPU/RenderScript Blur di atas wallpaper bawaan/galeri
 * 2. MODE_NEO   — Solid Matte Formal Graphite tanpa blur berat
 * + Pilihan Wallpaper 9:16: Cero Abu (Default), Cero Cyber (Tambahan), Graphite, atau Custom Galeri HP
 */
object ThemeManager {
    const val MODE_GLASS = "glass"
    const val MODE_NEO = "neo"

    const val BG_CERO_GRAY = "cero_gray"
    const val BG_CERO_CYBER = "cero_cyber"
    const val BG_FORMAL_GRAPHITE = "formal_graphite"
    const val BG_CUSTOM = "custom"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("cero_theme_prefs", Context.MODE_PRIVATE)

    fun getThemeMode(ctx: Context): String = prefs(ctx).getString("theme_mode", MODE_GLASS) ?: MODE_GLASS
    fun setThemeMode(ctx: Context, mode: String) = prefs(ctx).edit().putString("theme_mode", mode).apply()
    fun isGlassMode(ctx: Context): Boolean = getThemeMode(ctx) == MODE_GLASS

    fun isFpsHudEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean("fps_hud", true)
    fun setFpsHudEnabled(ctx: Context, enabled: Boolean) = prefs(ctx).edit().putBoolean("fps_hud", enabled).apply()

    fun getWallpaperPreset(ctx: Context): String = prefs(ctx).getString("bg_preset", BG_CERO_GRAY) ?: BG_CERO_GRAY
    fun setWallpaperPreset(ctx: Context, preset: String) = prefs(ctx).edit().putString("bg_preset", preset).apply()

    fun saveCustomWallpaper(ctx: Context, uri: Uri): Boolean {
        return try {
            val outFile = File(ctx.filesDir, "user_wallpaper.jpg")
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            setWallpaperPreset(ctx, BG_CUSTOM)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun applyWallpaper(ctx: Context, target: ImageView) {
        when (getWallpaperPreset(ctx)) {
            BG_CUSTOM -> {
                val f = File(ctx.filesDir, "user_wallpaper.jpg")
                if (f.exists()) target.load(f) { crossfade(true) }
                else target.setImageResource(R.drawable.bg_cero_gray)
            }
            BG_CERO_CYBER -> target.setImageResource(R.drawable.bg_cero_cyber)
            BG_FORMAL_GRAPHITE -> target.setImageResource(R.drawable.bg_formal_graphite)
            else -> target.setImageResource(R.drawable.bg_cero_gray)
        }
    }
}
