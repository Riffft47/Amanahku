package com.harian.app.services

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.harian.app.data.local.entity.AlarmEntity
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object AlarmScheduler {
    const val ACTION_FIRE = "com.harian.app.ALARM_FIRE"
    const val ACTION_SNOOZE = "com.harian.app.ALARM_SNOOZE"
    const val EXTRA_ALARM_ID = "alarm_id"

    fun pendingIntent(context: Context, alarmId: Long, action: String = ACTION_FIRE): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context, alarmId.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(context: Context, alarm: AlarmEntity) {
        if (!alarm.enabled) {
            cancel(context, alarm.id)
            return
        }
        val trigger = nextTrigger(alarm) ?: return
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingIntent(context, alarm.id)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        try {
            if (canExact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    fun cancel(context: Context, alarmId: Long) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(pendingIntent(context, alarmId))
    }

    fun scheduleSnooze(context: Context, alarmId: Long, minutes: Int) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val trigger = System.currentTimeMillis() + minutes * 60_000L
        val pending = pendingIntent(context, alarmId, ACTION_SNOOZE)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        try {
            if (canExact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    fun nextTrigger(alarm: AlarmEntity): Long? {
        val now = LocalDateTime.now()
        val time = LocalTime.of(alarm.hour, alarm.minute)
        if (alarm.repeatDays.isEmpty()) {
            var candidate = LocalDateTime.of(now.toLocalDate(), time)
            if (!candidate.isAfter(now)) candidate = candidate.plusDays(1)
            return candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
        for (offset in 0..7) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            val isoDay = date.dayOfWeek.value // Senin=1 .. Minggu=7
            if (isoDay in alarm.repeatDays) {
                val candidate = LocalDateTime.of(date, time)
                if (candidate.isAfter(now)) {
                    return candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
            }
        }
        return null
    }

    fun describeNext(alarm: AlarmEntity): String {
        val trigger = nextTrigger(alarm) ?: return "-"
        val dt = LocalDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(trigger), ZoneId.systemDefault()
        )
        val dayName = when (dt.dayOfWeek) {
            DayOfWeek.MONDAY -> "Senin"
            DayOfWeek.TUESDAY -> "Selasa"
            DayOfWeek.WEDNESDAY -> "Rabu"
            DayOfWeek.THURSDAY -> "Kamis"
            DayOfWeek.FRIDAY -> "Jumat"
            DayOfWeek.SATURDAY -> "Sabtu"
            DayOfWeek.SUNDAY -> "Minggu"
        }
        val today = LocalDateTime.now().toLocalDate()
        val prefix = when (dt.toLocalDate()) {
            today -> "Hari ini"
            today.plusDays(1) -> "Besok"
            else -> dayName
        }
        return "$prefix, %02d:%02d".format(alarm.hour, alarm.minute)
    }
}
