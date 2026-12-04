package com.dilzx.photowidget.data

import android.content.Context
import com.google.gson.Gson
import java.io.File

class WidgetRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getQualityMode(): WebpQualityMode {
        val name = prefs.getString(KEY_QUALITY_MODE, WebpQualityMode.HIGH.name)
        return runCatching { WebpQualityMode.valueOf(name ?: "") }
            .getOrDefault(WebpQualityMode.HIGH)
    }

    fun setQualityMode(mode: WebpQualityMode) {
        prefs.edit().putString(KEY_QUALITY_MODE, mode.name).apply()
    }

    fun getWidgetConfig(appWidgetId: Int): WidgetConfig? {
        val raw = prefs.getString("$KEY_WIDGET_PREFIX$appWidgetId", null) ?: return null
        return runCatching { gson.fromJson(raw, WidgetConfig::class.java) }.getOrNull()
    }

    fun saveWidgetConfig(config: WidgetConfig) {
        val json = gson.toJson(config)
        prefs.edit().putString("$KEY_WIDGET_PREFIX${config.appWidgetId}", json).apply()
    }

    fun getAllWidgetConfigs(): List<WidgetConfig> {
        return prefs.all.entries
            .filter { it.key.startsWith(KEY_WIDGET_PREFIX) }
            .mapNotNull { entry ->
                val raw = entry.value as? String ?: return@mapNotNull null
                runCatching { gson.fromJson(raw, WidgetConfig::class.java) }.getOrNull()
            }
            .sortedBy { it.appWidgetId }
    }

    fun deleteWidgetConfig(appWidgetId: Int) {
        prefs.edit().remove("$KEY_WIDGET_PREFIX$appWidgetId").apply()
        val dir = File(context.filesDir, "widgets/widget_$appWidgetId")
        if (dir.exists()) {
            dir.deleteRecursively()
        }
    }

    fun deletePhotoFile(path: String) {
        val f = File(path)
        if (f.exists()) f.delete()
    }

    fun advancePhotoIndex(appWidgetId: Int): WidgetConfig? {
        val config = getWidgetConfig(appWidgetId) ?: return null
        if (config.photos.size <= 1) return config
        val nextIdx = (config.currentIndex + 1) % config.photos.size
        val updated = config.copy(currentIndex = nextIdx)
        saveWidgetConfig(updated)
        return updated
    }

    companion object {
        private const val PREFS_NAME = "photowidget_prefs"
        private const val KEY_QUALITY_MODE = "webp_quality_mode"
        private const val KEY_WIDGET_PREFIX = "widget_cfg_"
    }
}
