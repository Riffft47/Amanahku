package com.harian.app.services

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.harian.app.data.local.AppDatabase
import com.harian.app.data.prayer.PrayerApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Menjadwalkan alarm tepat waktu untuk setiap waktu sholat (hari ini dan besok)
 * berdasarkan jadwal yang tersimpan di cache Room. Tidak pernah mengarang jadwal.
 */
object PrayerAlarmScheduler {

    fun schedule(context: Context, name: String, triggerMillis: Long, requestCode: Int) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, name)
        }
        val pending = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        try {
            if (canExact) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
        }
    }

    /** Membaca cache jadwal lalu menjadwalkan alarm untuk sisa waktu hari ini dan seluruh waktu besok. */
    suspend fun scheduleFromCache(context: Context) = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        val settings = db.prayerDao().getSettings() ?: return@withContext
        if (!settings.notificationsEnabled) return@withContext
        val now = LocalDateTime.now()
        var requestCode = 4100
        val dates = listOf(LocalDate.now(), LocalDate.now().plusDays(1))
        for (date in dates) {
            val cache = db.prayerDao().getCache(date.toEpochDay()) ?: continue
            for ((name, hhmm) in PrayerApi.timesOf(cache)) {
                val parts = hhmm.split(":")
                if (parts.size != 2) continue
                val hour = parts[0].toIntOrNull() ?: continue
                val minute = parts[1].toIntOrNull() ?: continue
                val target = LocalDateTime.of(date, LocalTime.of(hour, minute))
                if (target.isAfter(now)) {
                    val millis = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    schedule(context, name, millis, requestCode)
                    requestCode += 1
                }
            }
        }
    }
}
