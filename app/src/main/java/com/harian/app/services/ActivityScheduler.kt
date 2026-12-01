package com.harian.app.services

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.harian.app.data.local.AppDatabase
import com.harian.app.data.local.entity.ActivityEntity
import com.harian.app.data.local.entity.RepeatType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Penjadwalan pengingat kegiatan (alarm + notifikasi) dan pembuatan
 * kemunculan berikutnya untuk kegiatan berulang.
 */
object ActivityScheduler {

    /** Membuat salinan kegiatan berulang untuk 7 hari ke depan (idempoten). */
    suspend fun ensureRepeating(context: Context) = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        val today = LocalDate.now()
        val existing = db.activityDao().getUpcomingOnce(today.minusDays(1).toEpochDay())
        if (existing.isEmpty()) return@withContext

        val templates = existing.filter { it.repeatType != RepeatType.TIDAK }
        if (templates.isEmpty()) return@withContext

        for (offset in 0..7) {
            val date = today.plusDays(offset.toLong())
            for (template in templates) {
                val sourceDay = LocalDate.ofEpochDay(template.dateEpochDay)
                if (sourceDay == date) continue
                val matches = when (template.repeatType) {
                    RepeatType.HARIAN -> true
                    RepeatType.MINGGUAN -> sourceDay.dayOfWeek == date.dayOfWeek
                    RepeatType.BULANAN -> sourceDay.dayOfMonth == date.dayOfMonth
                    RepeatType.TIDAK -> false
                }
                if (!matches) continue
                val alreadyExists = existing.any {
                    it.dateEpochDay == date.toEpochDay() && it.title == template.title &&
                        it.startMinute == template.startMinute && it.category == template.category
                }
                if (!alreadyExists) {
                    db.activityDao().insert(
                        template.copy(
                            id = 0,
                            dateEpochDay = date.toEpochDay(),
                            done = false
                        )
                    )
                }
            }
        }
    }

    /** Menjadwalkan ulang pengingat untuk kegiatan hari ini sampai 7 hari ke depan. */
    suspend fun rescheduleAll(context: Context) = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        val today = LocalDate.now()
        val activities = db.activityDao().getUpcomingOnce(today.toEpochDay())
        activities.forEach { activity ->
            if (!activity.done && activity.reminderMinutesBefore >= 0) {
                val trigger = triggerFor(
                    activity.dateEpochDay, activity.startMinute, activity.reminderMinutesBefore
                )
                if (trigger > System.currentTimeMillis()) {
                    schedule(context, activity.id, trigger)
                }
            }
        }
    }

    fun triggerFor(dateEpochDay: Long, startMinute: Int, reminderMinutesBefore: Int): Long {
        val date = LocalDate.ofEpochDay(dateEpochDay)
        val time = LocalTime.of(startMinute / 60, startMinute % 60)
        val start = LocalDateTime.of(date, time).minusMinutes(reminderMinutesBefore.toLong())
        return start.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun schedule(context: Context, activityId: Long, triggerMillis: Long) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingIntent(context, activityId)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        try {
            if (canExact) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
        }
    }

    fun cancel(context: Context, activityId: Long) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(pendingIntent(context, activityId))
    }

    private fun pendingIntent(context: Context, activityId: Long): PendingIntent {
        val intent = Intent(context, ActivityReminderReceiver::class.java).apply {
            action = ActivityReminderReceiver.ACTION_REMIND
            putExtra(ActivityReminderReceiver.EXTRA_ACTIVITY_ID, activityId)
        }
        return PendingIntent.getBroadcast(
            context, activityId.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun sample(activity: ActivityEntity): Long =
        triggerFor(activity.dateEpochDay, activity.startMinute, activity.reminderMinutesBefore)
}
