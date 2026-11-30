package com.harian.app.data.repository

import com.harian.app.data.local.dao.AlarmDao
import com.harian.app.data.local.entity.AlarmEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmRepository @Inject constructor(private val dao: AlarmDao) {
    fun observeAll(): Flow<List<AlarmEntity>> = dao.observeAll()
    suspend fun enabledAlarms(): List<AlarmEntity> = dao.enabledAlarms()
    suspend fun getById(id: Long): AlarmEntity? = dao.getById(id)
    suspend fun insert(alarm: AlarmEntity): Long = dao.insert(alarm)
    suspend fun update(alarm: AlarmEntity) = dao.update(alarm)
    suspend fun delete(id: Long) = dao.deleteById(id)
}
