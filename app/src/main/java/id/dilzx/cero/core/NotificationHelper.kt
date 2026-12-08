package id.dilzx.cero.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import id.dilzx.cero.R
import id.dilzx.cero.ui.main.MainActivity

/**
 * Notifikasi real Android API (NotificationChannel + NotificationCompat)
 * untuk Music Playback, Chat DM/Grup real-time, dan System/FPS alert.
 */
object NotificationHelper {
    const val CHANNEL_MUSIC = "cero_music_channel"
    const val CHANNEL_CHAT = "cero_chat_channel"
    const val CHANNEL_SYSTEM = "cero_system_channel"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_MUSIC, "Pemutar Musik CERO", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Kontrol pemutaran musik latar belakang"
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_CHAT, "Pesan & Chat Real-Time", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Notifikasi pesan DM dan Grup baru"
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_SYSTEM, "Info & Performa Sistem", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Peringatan performa FPS dan berita penting"
                }
            )
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun showChatNotification(context: Context, title: String, body: String, notifId: Int = System.currentTimeMillis().toInt()) {
        if (!hasNotificationPermission(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(context, notifId, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val notification = NotificationCompat.Builder(context, CHANNEL_CHAT)
            .setSmallIcon(R.drawable.ic_nav_chat)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {}
    }

    fun showSystemNotification(context: Context, title: String, body: String) {
        if (!hasNotificationPermission(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_SYSTEM)
            .setSmallIcon(R.drawable.ic_nav_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(9001, notification)
        } catch (_: SecurityException) {}
    }
}
