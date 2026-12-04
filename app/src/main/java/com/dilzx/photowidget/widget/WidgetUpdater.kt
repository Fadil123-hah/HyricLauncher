package com.dilzx.photowidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.dilzx.photowidget.R
import com.dilzx.photowidget.data.TapAction
import com.dilzx.photowidget.data.WebpImageProcessor
import com.dilzx.photowidget.data.WidgetRepository
import com.dilzx.photowidget.data.WidgetSizeCatalog
import com.dilzx.photowidget.ui.WidgetConfigActivity
import kotlin.math.max

object WidgetUpdater {

    const val ACTION_NEXT_PHOTO = "com.dilzx.photowidget.ACTION_NEXT_PHOTO"

    fun updateWidget(
        context: Context,
        appWidgetId: Int,
        optionsOverride: Bundle? = null
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val repo = WidgetRepository(context)
        val config = repo.getWidgetConfig(appWidgetId)
        val views = RemoteViews(context.packageName, R.layout.widget_photo)

        val currentPhoto = config?.photos?.takeIf { it.isNotEmpty() }?.let { list ->
            list[config.currentIndex.coerceIn(0, list.lastIndex)]
        }

        if (config == null || currentPhoto == null) {
            views.setViewVisibility(R.id.widget_image, View.GONE)
            views.setViewVisibility(R.id.widget_empty_state, View.VISIBLE)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                createOpenConfigIntent(context, appWidgetId)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
            return
        }

        val options = optionsOverride ?: appWidgetManager.getAppWidgetOptions(appWidgetId)
        val density = context.resources.displayMetrics.density
        val spec = WidgetSizeCatalog.byCode(config.sizePreset)

        val defaultW = spec.cols * 90
        val defaultH = spec.rows * 90
        val widthDp = max(
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, defaultW),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, defaultW)
        ).coerceAtLeast(60)
        val heightDp = max(
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, defaultH),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, defaultH)
        ).coerceAtLeast(60)

        val targetW = (widthDp * density).toInt()
        val targetH = (heightDp * density).toInt()
        val radiusPx = config.cornerRadiusDp * density

        val rendered = WebpImageProcessor.renderForWidget(
            webpPath = currentPhoto.webpPath,
            targetWidthPx = targetW,
            targetHeightPx = targetH,
            cornerRadiusPx = radiusPx,
            scaleMode = config.scaleMode
        )

        if (rendered != null) {
            views.setViewVisibility(R.id.widget_empty_state, View.GONE)
            views.setViewVisibility(R.id.widget_image, View.VISIBLE)
            views.setImageViewBitmap(R.id.widget_image, rendered)
        } else {
            views.setViewVisibility(R.id.widget_image, View.GONE)
            views.setViewVisibility(R.id.widget_empty_state, View.VISIBLE)
        }

        val clickIntent = if (config.photos.size > 1 && config.tapAction == TapAction.NEXT_PHOTO) {
            createNextPhotoIntent(context, appWidgetId, spec.providerClassName)
        } else {
            createOpenConfigIntent(context, appWidgetId)
        }
        views.setOnClickPendingIntent(R.id.widget_root, clickIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    fun getAllActiveWidgetIds(context: Context): Map<Int, String> {
        val manager = AppWidgetManager.getInstance(context)
        val map = linkedMapOf<Int, String>()
        for (spec in WidgetSizeCatalog.all) {
            val component = ComponentName(context, spec.providerClassName)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                map[id] = spec.code
            }
        }
        return map
    }

    fun detectSizePreset(context: Context, appWidgetId: Int): String {
        val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)
        val className = info?.provider?.className ?: return "2x2"
        return WidgetSizeCatalog.all.firstOrNull { it.providerClassName == className }?.code ?: "2x2"
    }

    private fun createOpenConfigIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, WidgetConfigActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            appWidgetId * 10 + 1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNextPhotoIntent(
        context: Context,
        appWidgetId: Int,
        providerClassName: String
    ): PendingIntent {
        val intent = Intent(ACTION_NEXT_PHOTO).apply {
            component = ComponentName(context, providerClassName)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        return PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 2,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
