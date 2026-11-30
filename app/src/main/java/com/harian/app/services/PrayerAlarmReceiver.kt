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

class PrayerAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_PRAYER_NAME = "prayer_name"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: return
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            val db = AppDatabase.getInstance(context)
            val settings = db.prayerDao().getSettings()
            val silent = settings?.silentMode ?: false
            val adzan = (settings?.adzanEnabled ?: false) && !silent
            NotificationHelper.show(
                context = context,
                channelId = if (adzan) NotificationHelper.CHANNEL_ADZAN else NotificationHelper.CHANNEL_PRAYER,
                notificationId = 3100 + name.hashCode().mod(200),
                title = "Waktu $name",
                text = if (settings?.notificationsEnabled == false) "Jadwal sholat HARIAN"
                else "Sudah masuk waktu $name. Semoga ibadahmu diterima.",
                targetRoute = "prayer"
            )
            // Jadwalkan ulang untuk hari berikutnya agar rantai alarm tidak putus.
            PrayerAlarmScheduler.scheduleFromCache(context)
        }
    }
}
