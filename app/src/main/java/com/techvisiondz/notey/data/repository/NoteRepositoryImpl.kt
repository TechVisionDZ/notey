package com.techvisiondz.notey.data.repository

import com.techvisiondz.notey.data.local.AttachmentDao
import com.techvisiondz.notey.data.local.NoteDao
import java.io.File
import com.techvisiondz.notey.data.local.NoteEntity
import com.techvisiondz.notey.data.local.toDomain
import com.techvisiondz.notey.data.local.toEntity
import com.techvisiondz.notey.data.reminder.ReminderScheduler
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.domain.repository.NoteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class NoteRepositoryImpl(
    private val noteDao: NoteDao,
    private val attachmentDao: AttachmentDao? = null,
    private val reminderScheduler: ReminderScheduler? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> Long = System::currentTimeMillis
) : NoteRepository {

    override fun observeActiveNotes(): Flow<List<Note>> =
        noteDao.observeActiveNotes().mapToDomain()

    override fun observeTrashNotes(): Flow<List<Note>> =
        noteDao.observeTrashNotes().mapToDomain()

    override fun observeArchivedNotes(): Flow<List<Note>> =
        noteDao.observeArchivedNotes().mapToDomain()

    override fun observeFavoriteNotes(): Flow<List<Note>> =
        noteDao.observeFavoriteNotes().mapToDomain()

    override fun observeAllNonTrashedNotes(): Flow<List<Note>> =
        noteDao.observeAllNonTrashedNotes().mapToDomain()

    override fun searchNotes(query: String): Flow<List<Note>> =
        noteDao.searchNotes(query).mapToDomain()

    override fun searchNotes(query: String, filter: NoteFilter): Flow<List<Note>> {
        val results = when (filter) {
            NoteFilter.ALL -> noteDao.searchActiveNotes(query)
            NoteFilter.FAVORITES -> noteDao.searchFavoriteNotes(query)
            NoteFilter.ARCHIVED -> noteDao.searchArchivedNotes(query)
            NoteFilter.TRASH -> noteDao.searchTrashNotes(query)
        }
        return results.mapToDomain()
    }

    override fun observeNotes(
        query: String,
        filter: NoteFilter,
        folderId: String?,
        tagId: String?,
        sortOrder: NoteSortOrder
    ): Flow<List<Note>> =
        noteDao.observeOrganizedNotes(
            section = filter.section,
            query = query.trim(),
            folderId = folderId,
            tagId = tagId,
            sort = sortOrder.ordinal
        ).mapToDomain()

    override suspend fun getNoteById(id: String): Note? = withContext(ioDispatcher) {
        noteDao.getNoteById(id)?.toDomain()
    }

    override suspend fun saveNote(note: Note) = withContext(ioDispatcher) {
        noteDao.insertNote(note.toEntity())
        syncReminder(note)
    }

    override suspend fun updateNote(note: Note) = withContext(ioDispatcher) {
        val updated = note.copy(updatedAt = now())
        noteDao.updateNote(updated.toEntity())
        syncReminder(updated)
    }

    override suspend fun moveToTrash(id: String) = withContext(ioDispatcher) {
        noteDao.setDeleted(id = id, isDeleted = true, updatedAt = now())
        reminderScheduler?.cancelReminder(id)
        Unit
    }

    override suspend fun restoreFromTrash(id: String) = withContext(ioDispatcher) {
        noteDao.setDeleted(id = id, isDeleted = false, updatedAt = now())
        noteDao.getNoteById(id)?.toDomain()?.let { syncReminder(it) }
        Unit
    }

    override suspend fun permanentlyDelete(id: String) = withContext(ioDispatcher) {
        reminderScheduler?.cancelReminder(id)
        attachmentDao?.let { dao ->
            val attachments = dao.getAttachmentsForNote(id)
            attachments.forEach { entity ->
                runCatching { File(entity.uri).delete() }
            }
            dao.deleteAttachmentsForNote(id)
        }
        noteDao.permanentlyDelete(id)
    }

    override suspend fun setPinned(id: String, isPinned: Boolean) = withContext(ioDispatcher) {
        noteDao.setPinned(id = id, isPinned = isPinned, updatedAt = now())
    }

    override suspend fun setFavorite(id: String, isFavorite: Boolean) = withContext(ioDispatcher) {
        noteDao.setFavorite(id = id, isFavorite = isFavorite, updatedAt = now())
    }

    override suspend fun setArchived(id: String, isArchived: Boolean) = withContext(ioDispatcher) {
        noteDao.setArchived(id = id, isArchived = isArchived, updatedAt = now())
    }

    override suspend fun clearTrash() = withContext(ioDispatcher) {
        attachmentDao?.let { dao ->
            val trashedNotes = noteDao.getTrashNotesList()
            trashedNotes.forEach { note ->
                reminderScheduler?.cancelReminder(note.id)
                val attachments = dao.getAttachmentsForNote(note.id)
                attachments.forEach { entity ->
                    runCatching { File(entity.uri).delete() }
                }
            }
        }
        noteDao.clearTrash()
    }

    private fun syncReminder(note: Note) {
        if (note.reminderTimestamp != null && note.reminderTimestamp > now() && !note.isDeleted && !note.isArchived) {
            reminderScheduler?.scheduleReminder(note.id, note.title, note.content, note.reminderTimestamp)
        } else {
            reminderScheduler?.cancelReminder(note.id)
        }
    }

    private fun Flow<List<NoteEntity>>.mapToDomain(): Flow<List<Note>> =
        map { entities -> entities.map { it.toDomain() } }
            .flowOn(ioDispatcher)
}

private val NoteFilter.section: Int
    get() = when (this) {
        NoteFilter.ALL -> 0
        NoteFilter.FAVORITES -> 1
        NoteFilter.ARCHIVED -> 2
        NoteFilter.TRASH -> 3
    }
