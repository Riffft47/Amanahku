package com.harian.app.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.harian.app.MainActivity
import com.harian.app.R

data class NotifAction(val label: String, val intent: PendingIntent)

object NotificationHelper {
    const val CHANNEL_ALARM = "alarm"
    const val CHANNEL_ACTIVITY = "activity"
    const val CHANNEL_PRAYER = "prayer"
    const val CHANNEL_ADZAN = "adzan"
    const val CHANNEL_SILENT = "silent"
    const val CHANNEL_GENERAL = "general"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val notifSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val notifAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channels = listOf(
            NotificationChannel(CHANNEL_ALARM, "Alarm", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alarm HARIAN yang berbunyi penuh"
                enableVibration(true)
                setSound(alarmSound, alarmAttributes)
            },
            NotificationChannel(CHANNEL_ACTIVITY, "Pengingat Kegiatan", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alarm & notifikasi jadwal kegiatan supaya tidak terlewat"
                enableVibration(true)
                setSound(alarmSound, alarmAttributes)
            },
            NotificationChannel(CHANNEL_PRAYER, "Jadwal Sholat", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Pemberitahuan jadwal sholat"
                setSound(notifSound, notifAttributes)
            },
            NotificationChannel(CHANNEL_ADZAN, "Adzan", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Suara adzan saat masuk waktu sholat"
                enableVibration(true)
                setSound(alarmSound, alarmAttributes)
            },
            NotificationChannel(CHANNEL_SILENT, "Aktivitas Latar Belakang", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Notifikasi senyap (mis. azan sedang diputar)"
                setSound(null, null)
            },
            NotificationChannel(CHANNEL_GENERAL, "Pengingat Umum", NotificationManager.IMPORTANCE_DEFAULT).apply {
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
        fullScreenIntent: Intent? = null,
        actions: List<NotifAction> = emptyList()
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
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(
                if (channelId == CHANNEL_ACTIVITY || channelId == CHANNEL_ALARM || channelId == CHANNEL_ADZAN)
                    NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
            )
            .setContentIntent(pending)
            .setAutoCancel(!ongoing)
            .setOngoing(ongoing)

        actions.forEach { action ->
            builder.addAction(0, action.label, action.intent)
        }
        if (fullScreenIntent != null) {
            val fsPending = PendingIntent.getActivity(
                context, notificationId + 50_000, fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setFullScreenIntent(fsPending, true)
        }
        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS belum diberikan — abaikan agar tidak crash.
        }
    }

    fun cancel(context: Context, notificationId: Int) {
        runCatching { NotificationManagerCompat.from(context).cancel(notificationId) }
    }
}
