package com.harian.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class NoteCategory { PRIBADI, IDE, SEKOLAH, KERJA, PENTING, LAINNYA }

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val category: NoteCategory = NoteCategory.LAINNYA,
    val pinned: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)
