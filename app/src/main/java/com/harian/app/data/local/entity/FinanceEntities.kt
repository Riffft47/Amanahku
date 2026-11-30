package com.harian.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TransactionType { PEMASUKAN, PENGELUARAN }

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    val amount: Long,
    val category: String,
    val dateEpochDay: Long,
    val description: String = ""
)

@Entity(tableName = "saving_goals")
data class SavingGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val target: Long,
    val current: Long = 0,
    val deadlineEpochDay: Long? = null
)

@Entity(tableName = "saving_entries")
data class SavingEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val amount: Long,
    val dateEpochDay: Long,
    val note: String = ""
)
