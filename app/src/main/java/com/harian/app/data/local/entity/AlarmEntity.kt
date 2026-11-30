package com.harian.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    /** Hari pengulangan: 1=Senin .. 7=Minggu (ISO). Kosong = sekali. */
    val repeatDays: List<Int> = emptyList(),
    val ringtoneUri: String? = null,
    val snoozeMinutes: Int = 5
)
