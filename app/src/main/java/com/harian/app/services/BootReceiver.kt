package com.harian.app.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.harian.app.data.local.AppDatabase
import com.harian.app.workers.PrayerWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            val db = AppDatabase.getInstance(context)
            db.alarmDao().enabledAlarms().forEach { alarm ->
                AlarmScheduler.schedule(context, alarm)
            }
            val today = java.time.LocalDate.now().toEpochDay()
            db.activityDao().getUpcomingOnce(today).forEach { activity ->
                if (!activity.done && activity.reminderMinutesBefore >= 0) {
                    val trigger = ActivityReminderReceiver.triggerFor(
                        activity.dateEpochDay, activity.startMinute, activity.reminderMinutesBefore
                    )
                    if (trigger > System.currentTimeMillis()) {
                        ActivityReminderReceiver.schedule(context, activity.id, trigger)
                    }
                }
            }
            PrayerAlarmScheduler.scheduleFromCache(context)
            PrayerWorker.schedule(context)
        }
    }
}
