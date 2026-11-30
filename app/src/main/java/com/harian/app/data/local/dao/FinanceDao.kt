package com.harian.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.harian.app.data.local.entity.SavingEntryEntity
import com.harian.app.data.local.entity.SavingGoalEntity
import com.harian.app.data.local.entity.TransactionEntity
import com.harian.app.data.local.entity.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE type = :type ORDER BY dateEpochDay DESC, id DESC")
    fun observeByType(type: TransactionType): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions")
    suspend fun allOnce(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: TransactionEntity): Long

    @Update
    suspend fun update(tx: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM saving_goals ORDER BY id ASC")
    fun observeGoals(): Flow<List<SavingGoalEntity>>

    @Query("SELECT * FROM saving_goals")
    suspend fun goalsOnce(): List<SavingGoalEntity>

    @Query("SELECT * FROM saving_goals WHERE id = :id")
    suspend fun getGoal(id: Long): SavingGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: SavingGoalEntity): Long

    @Update
    suspend fun updateGoal(goal: SavingGoalEntity)

    @Query("DELETE FROM saving_goals WHERE id = :id")
    suspend fun deleteGoal(id: Long)

    @Query("SELECT * FROM saving_entries WHERE goalId = :goalId ORDER BY dateEpochDay DESC, id DESC")
    fun observeEntries(goalId: Long): Flow<List<SavingEntryEntity>>

    @Query("SELECT * FROM saving_entries")
    suspend fun entriesOnce(): List<SavingEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: SavingEntryEntity): Long

    @Query("DELETE FROM saving_entries WHERE id = :id")
    suspend fun deleteEntry(id: Long)
}
