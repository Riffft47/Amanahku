package com.harian.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ActivityCategory { PRIBADI, SEKOLAH, KERJA, IBADAH, OLAHRAGA, LAINNYA }
enum class ActivityPriority { RENDAH, SEDANG, TINGGI }
enum class RepeatType { TIDAK, HARIAN, MINGGUAN, BULANAN }

@Entity(tableName = "activities")
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    /** Epoch day (LocalDate.toEpochDay) */
    val dateEpochDay: Long,
    val startMinute: Int,
    val endMinute: Int,
    val category: ActivityCategory = ActivityCategory.LAINNYA,
    val priority: ActivityPriority = ActivityPriority.SEDANG,
    val done: Boolean = false,
    /** Menit sebelum mulai untuk pengingat; -1 = tanpa pengingat */
    val reminderMinutesBefore: Int = 15,
    val repeatType: RepeatType = RepeatType.TIDAK
)
