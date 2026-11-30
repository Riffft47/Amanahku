package com.harian.app.data.repository

import com.harian.app.data.local.dao.PrayerDao
import com.harian.app.data.local.entity.PrayerCacheEntity
import com.harian.app.data.local.entity.PrayerSettingsEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerRepository @Inject constructor(private val dao: PrayerDao) {
    fun observeSettings(): Flow<PrayerSettingsEntity?> = dao.observeSettings()
    suspend fun getSettings(): PrayerSettingsEntity? = dao.getSettings()
    suspend fun saveSettings(settings: PrayerSettingsEntity) = dao.saveSettings(settings)
    suspend fun getCache(day: Long): PrayerCacheEntity? = dao.getCache(day)
    fun observeCache(): Flow<List<PrayerCacheEntity>> = dao.observeCache()
    suspend fun saveCache(cache: PrayerCacheEntity) = dao.saveCache(cache)
}
