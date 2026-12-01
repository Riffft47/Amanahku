package com.harian.app

import android.app.Application
import com.harian.app.core.notification.NotificationHelper
import com.harian.app.services.ActivityScheduler
import com.harian.app.services.AlarmScheduler
import com.harian.app.workers.PrayerWorker
import com.harian.app.data.local.AppDatabase
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class HarianApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)

        appScope.launch {
            // Pastikan alarm & pengingat selalu terjadwal setiap aplikasi dibuka.
            runCatching {
                AppDatabase.getInstance(this@HarianApp).alarmDao().enabledAlarms().forEach { alarm ->
                    AlarmScheduler.schedule(this@HarianApp, alarm)
                }
                ActivityScheduler.ensureRepeating(this@HarianApp)
                ActivityScheduler.rescheduleAll(this@HarianApp)
                PrayerWorker.schedule(this@HarianApp)
            }
        }
    }
}
