package com.hardik.edgepanel

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

/**
 * The ongoing notification every foreground service has to show.
 */
object Notifications {

    const val CHANNEL_SERVICE = "edgepanel_service"
    const val ID_SIDEBAR = 101
    const val ID_FLOATING = 102
    const val ID_WATCH = 103

    private fun channel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_SERVICE) != null) return
        val channel = NotificationChannel(
            CHANNEL_SERVICE,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        channel.description = context.getString(R.string.notif_channel_desc)
        manager.createNotificationChannel(channel)
    }

    fun build(context: Context, id: Int, title: String, text: String): Notification {
        channel(context)
        val open = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
