package com.harian.app.data.repository

import com.harian.app.data.local.dao.NoteDao
import com.harian.app.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoteRepository @Inject constructor(private val dao: NoteDao) {
    fun observeAll(): Flow<List<NoteEntity>> = dao.observeAll()
    suspend fun getById(id: Long): NoteEntity? = dao.getById(id)
    suspend fun allOnce(): List<NoteEntity> = dao.allOnce()
    suspend fun insert(note: NoteEntity): Long = dao.insert(note)
    suspend fun update(note: NoteEntity) = dao.update(note)
    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun deleteAll() = dao.deleteAll()
}
