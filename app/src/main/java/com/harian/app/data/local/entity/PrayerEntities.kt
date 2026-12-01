package com.harian.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prayer_settings")
data class PrayerSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val method: Int = 20,
    val city: String = "Cirebon",
    val country: String = "Indonesia",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val notificationsEnabled: Boolean = true,
    val adzanEnabled: Boolean = false,
    val volume: Float = 1f,
    val silentMode: Boolean = false,
    /** URI nada azan pilihan pengguna (null = nada alarm bawaan perangkat). */
    val azanSoundUri: String? = null,
    /** Durasi pemutaran azan (detik). */
    val azanDurationSeconds: Int = 120
)

@Entity(tableName = "prayer_cache")
data class PrayerCacheEntity(
    @PrimaryKey val dateEpochDay: Long,
    val fajr: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val fetchedAt: Long
)
