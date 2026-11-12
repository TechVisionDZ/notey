package com.techvisiondz.notey.data.repository

import com.techvisiondz.notey.data.local.NoteDao
import com.techvisiondz.notey.data.local.toDomain
import com.techvisiondz.notey.data.local.toEntity
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.repository.NoteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class NoteRepositoryImpl(
    private val noteDao: NoteDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : NoteRepository {

    override fun observeActiveNotes(): Flow<List<Note>> =
        noteDao.observeActiveNotes().map { entities -> entities.map { it.toDomain() } }

    override fun observeTrashNotes(): Flow<List<Note>> =
        noteDao.observeTrashNotes().map { entities -> entities.map { it.toDomain() } }

    override fun observeArchivedNotes(): Flow<List<Note>> =
        noteDao.observeArchivedNotes().map { entities -> entities.map { it.toDomain() } }

    override fun observeFavoriteNotes(): Flow<List<Note>> =
        noteDao.observeFavoriteNotes().map { entities -> entities.map { it.toDomain() } }

    override fun searchNotes(query: String): Flow<List<Note>> =
        noteDao.searchNotes(query).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getNoteById(id: String): Note? = withContext(ioDispatcher) {
        noteDao.getNoteById(id)?.toDomain()
    }

    override suspend fun saveNote(note: Note) = withContext(ioDispatcher) {
        noteDao.insertNote(note.toEntity())
    }

    override suspend fun updateNote(note: Note) = withContext(ioDispatcher) {
        noteDao.updateNote(note.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun moveToTrash(id: String) = withContext(ioDispatcher) {
        noteDao.setDeleted(id, true)
    }

    override suspend fun restoreFromTrash(id: String) = withContext(ioDispatcher) {
        noteDao.setDeleted(id, false)
    }

    override suspend fun permanentlyDelete(id: String) = withContext(ioDispatcher) {
        noteDao.permanentlyDelete(id)
    }

    override suspend fun setPinned(id: String, isPinned: Boolean) = withContext(ioDispatcher) {
        noteDao.setPinned(id, isPinned)
    }

    override suspend fun setFavorite(id: String, isFavorite: Boolean) = withContext(ioDispatcher) {
        noteDao.setFavorite(id, isFavorite)
    }

    override suspend fun setArchived(id: String, isArchived: Boolean) = withContext(ioDispatcher) {
        noteDao.setArchived(id, isArchived)
    }

    override suspend fun clearTrash() = withContext(ioDispatcher) {
        noteDao.clearTrash()
    }
}
