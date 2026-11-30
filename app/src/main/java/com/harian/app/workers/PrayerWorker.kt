package com.harian.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.harian.app.data.local.AppDatabase
import com.harian.app.data.prayer.PrayerApi
import com.harian.app.services.PrayerAlarmScheduler
import java.time.LocalDate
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
        if (fetched != null) {
            db.prayerDao().saveCache(fetched)
        } else if (db.prayerDao().getCache(today.toEpochDay()) == null) {
            // Tidak ada jaringan dan tidak ada cache: coba lagi nanti.
            return Result.retry()
        }

        // Ambil juga jadwal besok agar rantai alarm sholat tetap berjalan.
        val tomorrow = today.plusDays(1)
        if (db.prayerDao().getCache(tomorrow.toEpochDay()) == null) {
            PrayerApi.fetch(
                method = settings.method,
                city = settings.city,
                country = settings.country,
                latitude = settings.latitude,
                longitude = settings.longitude,
                date = tomorrow
            )?.let { db.prayerDao().saveCache(it) }
        }
        PrayerAlarmScheduler.scheduleFromCache(applicationContext)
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
