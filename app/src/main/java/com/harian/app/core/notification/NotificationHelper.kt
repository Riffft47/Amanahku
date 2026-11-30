package com.harian.app.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.harian.app.MainActivity
import com.harian.app.R

object NotificationHelper {
    const val CHANNEL_ALARM = "alarm"
    const val CHANNEL_ACTIVITY = "activity"
    const val CHANNEL_PRAYER = "prayer"
    const val CHANNEL_ADZAN = "adzan"
    const val CHANNEL_GENERAL = "general"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(CHANNEL_ALARM, "Alarm", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Notifikasi alarm HARIAN"
                enableVibration(true)
            },
            NotificationChannel(CHANNEL_ACTIVITY, "Kegiatan", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Pengingat kegiatan harian"
            },
            NotificationChannel(CHANNEL_PRAYER, "Jadwal Sholat", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Pengingat jadwal sholat"
            },
            NotificationChannel(CHANNEL_ADZAN, "Adzan", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Suara adzan saat masuk waktu sholat"
                enableVibration(true)
                setSound(
                    android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM),
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            },
            NotificationChannel(CHANNEL_GENERAL, "Pengingat", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Pengingat umum HARIAN"
            }
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun show(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        text: String,
        targetRoute: String? = null,
        ongoing: Boolean = false,
        fullScreenIntent: Intent? = null
    ) {
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (targetRoute != null) putExtra("target_route", targetRoute)
        }
        val pending = PendingIntent.getActivity(
            context, notificationId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pending)
            .setAutoCancel(!ongoing)
            .apply {
                if (fullScreenIntent != null) {
                    val fsPending = PendingIntent.getActivity(
                        context, notificationId + 50_000, fullScreenIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    setFullScreenIntent(fsPending, true)
                }
            }
            .setOngoing(ongoing)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS belum diberikan — abaikan agar tidak crash.
        }
    }
}
