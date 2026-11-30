package com.harian.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.harian.app.data.local.entity.ActivityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activities ORDER BY dateEpochDay ASC, startMinute ASC")
    fun observeAll(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE dateEpochDay = :day ORDER BY startMinute ASC")
    fun observeByDay(day: Long): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE dateEpochDay >= :fromDay ORDER BY dateEpochDay ASC, startMinute ASC")
    fun observeUpcoming(fromDay: Long): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE dateEpochDay >= :fromDay ORDER BY dateEpochDay ASC, startMinute ASC")
    suspend fun getUpcomingOnce(fromDay: Long): List<ActivityEntity>

    @Query("SELECT * FROM activities WHERE id = :id")
    suspend fun getById(id: Long): ActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(activity: ActivityEntity): Long

    @Update
    suspend fun update(activity: ActivityEntity)

    @Query("DELETE FROM activities WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM activities")
    suspend fun deleteAll()
}
