package com.harian.app.data.repository

import com.harian.app.data.local.dao.FinanceDao
import com.harian.app.data.local.entity.SavingEntryEntity
import com.harian.app.data.local.entity.SavingGoalEntity
import com.harian.app.data.local.entity.TransactionEntity
import com.harian.app.data.local.entity.TransactionType
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FinanceRepository @Inject constructor(private val dao: FinanceDao) {
    fun observeTransactions(): Flow<List<TransactionEntity>> = dao.observeAll()
    fun observeByType(type: TransactionType): Flow<List<TransactionEntity>> = dao.observeByType(type)
    suspend fun getTransaction(id: Long): TransactionEntity? = dao.getById(id)
    suspend fun allTransactionsOnce(): List<TransactionEntity> = dao.allOnce()
    suspend fun insertTransaction(tx: TransactionEntity): Long = dao.insert(tx)
    suspend fun updateTransaction(tx: TransactionEntity) = dao.update(tx)
    suspend fun deleteTransaction(id: Long) = dao.deleteById(id)

    fun observeGoals(): Flow<List<SavingGoalEntity>> = dao.observeGoals()
    suspend fun goalsOnce(): List<SavingGoalEntity> = dao.goalsOnce()
    suspend fun getGoal(id: Long): SavingGoalEntity? = dao.getGoal(id)
    suspend fun insertGoal(goal: SavingGoalEntity): Long = dao.insertGoal(goal)
    suspend fun updateGoal(goal: SavingGoalEntity) = dao.updateGoal(goal)
    suspend fun deleteGoal(id: Long) = dao.deleteGoal(id)

    fun observeEntries(goalId: Long): Flow<List<SavingEntryEntity>> = dao.observeEntries(goalId)
    suspend fun entriesOnce(): List<SavingEntryEntity> = dao.entriesOnce()
    suspend fun insertEntry(entry: SavingEntryEntity): Long = dao.insertEntry(entry)
    suspend fun deleteEntry(id: Long) = dao.deleteEntry(id)
}
