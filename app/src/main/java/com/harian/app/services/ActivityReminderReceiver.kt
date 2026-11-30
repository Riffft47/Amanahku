package com.harian.app.services

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.harian.app.core.notification.NotificationHelper
import com.harian.app.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

class ActivityReminderReceiver : BroadcastReceiver() {
    companion object {
        const val EXTRA_ACTIVITY_ID = "activity_id"

        fun schedule(context: Context, activityId: Long, triggerMillis: Long) {
            val intent = Intent(context, ActivityReminderReceiver::class.java).apply {
                putExtra(EXTRA_ACTIVITY_ID, activityId)
            }
            val pending = PendingIntent.getBroadcast(
                context, activityId.toInt(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
            try {
                if (canExact) {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
                } else {
                    manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
                }
            } catch (_: SecurityException) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            }
        }

        fun cancel(context: Context, activityId: Long) {
            val intent = Intent(context, ActivityReminderReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context, activityId.toInt(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        }

        fun triggerFor(dateEpochDay: Long, startMinute: Int, reminderMinutesBefore: Int): Long {
            val date = java.time.LocalDate.ofEpochDay(dateEpochDay)
            val time = java.time.LocalTime.of(startMinute / 60, startMinute % 60)
            val start = LocalDateTime.of(date, time).minusMinutes(reminderMinutesBefore.toLong())
            return start.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val activityId = intent.getLongExtra(EXTRA_ACTIVITY_ID, -1L)
        if (activityId < 0) return
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            val db = AppDatabase.getInstance(context)
            val activity = db.activityDao().getById(activityId) ?: return@launch
            if (activity.done) return@launch
            NotificationHelper.show(
                context = context,
                channelId = NotificationHelper.CHANNEL_ACTIVITY,
                notificationId = (2000 + activityId).toInt(),
                title = "Pengingat kegiatan",
                text = activity.title,
                targetRoute = "activity"
            )
        }
    }
}
