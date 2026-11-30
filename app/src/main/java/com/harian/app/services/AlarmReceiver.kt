package com.harian.app.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.harian.app.core.notification.NotificationHelper
import com.harian.app.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        if (alarmId < 0) return
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            val db = AppDatabase.getInstance(context)
            val alarm = db.alarmDao().getById(alarmId) ?: return@launch
            if (!alarm.enabled && intent.action != AlarmScheduler.ACTION_SNOOZE) return@launch
            // Tampilkan layar penuh alarm (jika diizinkan) + notifikasi.
            val ringIntent = Intent(context, com.harian.app.services.AlarmRingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            }
            try {
                context.startActivity(ringIntent)
            } catch (_: Exception) {
                // Fallback: notifikasi saja.
            }
            NotificationHelper.show(
                context = context,
                channelId = NotificationHelper.CHANNEL_ALARM,
                notificationId = 1001,
                title = "Alarm",
                text = alarm.label.ifBlank { "Alarm berbunyi" } + " — %02d:%02d".format(alarm.hour, alarm.minute),
                targetRoute = "alarm",
                fullScreenIntent = ringIntent
            )
        }
    }
}
