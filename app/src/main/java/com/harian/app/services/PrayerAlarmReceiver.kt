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
            val notificationsEnabled = settings?.notificationsEnabled ?: true
            val silent = settings?.silentMode ?: false
            val playAzan = (settings?.adzanEnabled ?: false) && !silent

            if (playAzan) {
                // Suara azan benar-benar diputar (foreground service + audio focus).
                PrayerAdzanService.start(
                    context = context,
                    prayer = name,
                    uri = settings?.azanSoundUri,
                    seconds = settings?.azanDurationSeconds ?: 120
                )
            }

            if (notificationsEnabled) {
                NotificationHelper.show(
                    context = context,
                    channelId = when {
                        playAzan -> NotificationHelper.CHANNEL_SILENT
                        silent -> NotificationHelper.CHANNEL_SILENT
                        else -> NotificationHelper.CHANNEL_PRAYER
                    },
                    notificationId = 3100 + (name.hashCode().mod(200)),
                    title = "Waktu $name",
                    text = "Sudah masuk waktu $name. Semoga ibadahmu diterima.",
                    targetRoute = "prayer",
                    ongoing = playAzan
                )
            }

            // Jadwalkan ulang untuk hari berikutnya agar rantai alarm tidak putus.
            PrayerAlarmScheduler.scheduleFromCache(context)
        }
    }
}
