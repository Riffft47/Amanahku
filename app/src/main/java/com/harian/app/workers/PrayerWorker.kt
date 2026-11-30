package com.harian.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.harian.app.core.notification.NotificationHelper
import com.harian.app.data.local.AppDatabase
import com.harian.app.data.prayer.PrayerApi
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class PrayerWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val settings = db.prayerDao().getSettings() ?: return Result.success()
        val today = LocalDate.now()
        val fetched = PrayerApi.fetch(
            method = settings.method,
            city = settings.city,
            country = settings.country,
            latitude = settings.latitude,
            longitude = settings.longitude,
            date = today
        )
        val cache = fetched ?: db.prayerDao().getCache(today.toEpochDay()) ?: return Result.success()
        if (fetched != null) db.prayerDao().saveCache(fetched)

        if (settings.notificationsEnabled) {
            val next = PrayerApi.nextPrayer(cache, LocalDateTime.now())
            if (next != null) {
                NotificationHelper.show(
                    context = applicationContext,
                    channelId = NotificationHelper.CHANNEL_PRAYER,
                    notificationId = 3001,
                    title = "Jadwal Sholat",
                    text = "${next.first} ${next.second} — dalam ${next.third / 60000} menit",
                    targetRoute = "prayer"
                )
            }
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE = "prayer_daily"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<PrayerWorker>(6, TimeUnit.HOURS)
                .addTag("prayer")
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE, ExistingPeriodicWorkPolicy.KEEP, request
            )
        }
    }
}
