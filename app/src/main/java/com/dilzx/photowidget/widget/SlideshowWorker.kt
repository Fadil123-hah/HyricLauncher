package com.dilzx.photowidget.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dilzx.photowidget.data.WidgetRepository
import java.util.concurrent.TimeUnit

class SlideshowWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val appWidgetId = inputData.getInt(KEY_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return Result.success()

        val repo = WidgetRepository(applicationContext)
        val config = repo.advancePhotoIndex(appWidgetId) ?: return Result.success()
        if (config.photos.isNotEmpty()) {
            WidgetUpdater.updateWidget(applicationContext, appWidgetId)
        }
        return Result.success()
    }

    companion object {
        private const val KEY_WIDGET_ID = "app_widget_id"

        private fun workName(appWidgetId: Int) = "photo_widget_slideshow_$appWidgetId"

        fun schedule(context: Context, appWidgetId: Int, intervalMinutes: Long, photoCount: Int) {
            val wm = WorkManager.getInstance(context)
            if (intervalMinutes < 15L || photoCount <= 1) {
                wm.cancelUniqueWork(workName(appWidgetId))
                return
            }

            val input = Data.Builder()
                .putInt(KEY_WIDGET_ID, appWidgetId)
                .build()

            val request = PeriodicWorkRequestBuilder<SlideshowWorker>(
                intervalMinutes,
                TimeUnit.MINUTES
            )
                .setInputData(input)
                .build()

            wm.enqueueUniquePeriodicWork(
                workName(appWidgetId),
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context, appWidgetId: Int) {
            WorkManager.getInstance(context).cancelUniqueWork(workName(appWidgetId))
        }
    }
}
