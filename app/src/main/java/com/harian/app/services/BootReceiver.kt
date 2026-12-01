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
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                val db = AppDatabase.getInstance(context)
                db.alarmDao().enabledAlarms().forEach { alarm ->
                    AlarmScheduler.schedule(context, alarm)
                }
                ActivityScheduler.ensureRepeating(context)
                ActivityScheduler.rescheduleAll(context)
                PrayerAlarmScheduler.scheduleFromCache(context)
                PrayerWorker.schedule(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
