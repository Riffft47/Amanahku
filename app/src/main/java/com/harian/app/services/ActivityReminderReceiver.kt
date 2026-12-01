package com.harian.app.services

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.harian.app.core.notification.NotificationHelper
import com.harian.app.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ActivityReminderReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_REMIND = "com.harian.app.ACTIVITY_REMIND"
        const val ACTION_COMPLETE = "com.harian.app.ACTIVITY_COMPLETE"
        const val ACTION_SNOOZE = "com.harian.app.ACTIVITY_SNOOZE"
        const val EXTRA_ACTIVITY_ID = "activity_id"

        fun schedule(context: Context, activityId: Long, triggerMillis: Long) =
            ActivityScheduler.schedule(context, activityId, triggerMillis)

        fun cancel(context: Context, activityId: Long) = ActivityScheduler.cancel(context, activityId)

        fun triggerFor(dateEpochDay: Long, startMinute: Int, reminderMinutesBefore: Int): Long =
            ActivityScheduler.triggerFor(dateEpochDay, startMinute, reminderMinutesBefore)

        private fun notificationId(activityId: Long) = (2000 + activityId).toInt()
    }

    override fun onReceive(context: Context, intent: Intent) {
        val activityId = intent.getLongExtra(EXTRA_ACTIVITY_ID, -1L)
        if (activityId < 0) return
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        when (intent.action) {
            ACTION_COMPLETE -> scope.launch {
                val db = AppDatabase.getInstance(context)
                db.activityDao().getById(activityId)?.let { activity ->
                    db.activityDao().update(activity.copy(done = true))
                }
                NotificationManagerCompat.from(context).cancel(notificationId(activityId))
            }

            ACTION_SNOOZE -> scope.launch {
                ActivityScheduler.schedule(
                    context, activityId, System.currentTimeMillis() + 10 * 60_000L
                )
                NotificationManagerCompat.from(context).cancel(notificationId(activityId))
            }

            else -> scope.launch {
                val db = AppDatabase.getInstance(context)
                val activity = db.activityDao().getById(activityId) ?: return@launch
                if (activity.done) return@launch

                val time = "%02d:%02d".format(activity.startMinute / 60, activity.startMinute % 60)
                val completeIntent = PendingIntent.getBroadcast(
                    context, (activityId + 10_000).toInt(),
                    Intent(context, ActivityReminderReceiver::class.java).apply {
                        action = ACTION_COMPLETE
                        putExtra(EXTRA_ACTIVITY_ID, activityId)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val snoozeIntent = PendingIntent.getBroadcast(
                    context, (activityId + 20_000).toInt(),
                    Intent(context, ActivityReminderReceiver::class.java).apply {
                        action = ACTION_SNOOZE
                        putExtra(EXTRA_ACTIVITY_ID, activityId)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                NotificationHelper.show(
                    context = context,
                    channelId = NotificationHelper.CHANNEL_ACTIVITY,
                    notificationId = notificationId(activityId),
                    title = activity.title,
                    text = "Jadwal pukul $time — ${activity.category.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    targetRoute = "activity",
                    actionLabel = "Tandai selesai",
                    actionIntent = completeIntent
                )
                NotificationHelper.show(
                    context = context,
                    channelId = NotificationHelper.CHANNEL_ACTIVITY,
                    notificationId = notificationId(activityId) + 20_000,
                    title = "Tunda 10 menit?",
                    text = "Ketuk untuk menunda pengingat \"${activity.title}\" selama 10 menit.",
                    targetRoute = "activity",
                    actionLabel = "Tunda 10 menit",
                    actionIntent = snoozeIntent
                )
            }
        }
    }
}
