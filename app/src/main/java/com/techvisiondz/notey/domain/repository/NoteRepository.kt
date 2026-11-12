package com.techvisiondz.notey.domain.repository

import com.techvisiondz.notey.domain.model.Note
import kotlinx.coroutines.flow.Flow

interface NoteRepository {
    fun observeActiveNotes(): Flow<List<Note>>
    fun observeTrashNotes(): Flow<List<Note>>
    fun observeArchivedNotes(): Flow<List<Note>>
    fun observeFavoriteNotes(): Flow<List<Note>>
    fun searchNotes(query: String): Flow<List<Note>>
    suspend fun getNoteById(id: String): Note?
    suspend fun saveNote(note: Note)
    suspend fun updateNote(note: Note)
    suspend fun moveToTrash(id: String)
    suspend fun restoreFromTrash(id: String)
    suspend fun permanentlyDelete(id: String)
    suspend fun setPinned(id: String, isPinned: Boolean)
    suspend fun setFavorite(id: String, isFavorite: Boolean)
    suspend fun setArchived(id: String, isArchived: Boolean)
    suspend fun clearTrash()
}
