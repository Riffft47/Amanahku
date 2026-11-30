package com.harian.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.harian.app.data.local.entity.PrayerCacheEntity
import com.harian.app.data.local.entity.PrayerSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerDao {
    @Query("SELECT * FROM prayer_settings WHERE id = 1")
    fun observeSettings(): Flow<PrayerSettingsEntity?>

    @Query("SELECT * FROM prayer_settings WHERE id = 1")
    suspend fun getSettings(): PrayerSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: PrayerSettingsEntity)

    @Query("SELECT * FROM prayer_cache WHERE dateEpochDay = :day")
    suspend fun getCache(day: Long): PrayerCacheEntity?

    @Query("SELECT * FROM prayer_cache ORDER BY dateEpochDay DESC LIMIT 30")
    fun observeCache(): Flow<List<PrayerCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCache(cache: PrayerCacheEntity)
}
