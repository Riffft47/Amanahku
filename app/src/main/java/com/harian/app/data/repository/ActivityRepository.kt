package com.harian.app.data.repository

import com.harian.app.data.local.dao.ActivityDao
import com.harian.app.data.local.entity.ActivityEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActivityRepository @Inject constructor(private val dao: ActivityDao) {
    fun observeAll(): Flow<List<ActivityEntity>> = dao.observeAll()
    fun observeByDay(day: Long): Flow<List<ActivityEntity>> = dao.observeByDay(day)
    fun observeUpcoming(fromDay: Long): Flow<List<ActivityEntity>> = dao.observeUpcoming(fromDay)
    suspend fun getById(id: Long): ActivityEntity? = dao.getById(id)
    suspend fun insert(activity: ActivityEntity): Long = dao.insert(activity)
    suspend fun update(activity: ActivityEntity) = dao.update(activity)
    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun deleteAll() = dao.deleteAll()
}
