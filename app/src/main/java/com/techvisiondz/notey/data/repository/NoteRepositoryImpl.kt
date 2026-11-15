package com.techvisiondz.notey.data.repository

import com.techvisiondz.notey.data.local.AttachmentDao
import com.techvisiondz.notey.data.local.NoteDao
import java.io.File
import com.techvisiondz.notey.data.local.NoteEntity
import com.techvisiondz.notey.data.local.toDomain
import com.techvisiondz.notey.data.local.toEntity
import com.techvisiondz.notey.data.reminder.ReminderScheduler
import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.domain.repository.NoteRepository
import com.techvisiondz.notey.domain.search.SearchTextNormalizer
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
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

    override fun observeAdvancedNotes(
        query: String,
        filter: NoteFilter,
        folderId: String?,
        selectedTagIds: Set<String>,
        onlyFavorites: Boolean,
        onlyPinned: Boolean,
        hasAttachments: Boolean,
        attachmentType: AttachmentType?,
        hasReminders: Boolean,
        createdAfter: Long?,
        createdBefore: Long?,
        updatedAfter: Long?,
        updatedBefore: Long?,
        sortOrder: NoteSortOrder
    ): Flow<List<Note>> =
        noteDao.observeAdvancedNotes(
            buildAdvancedNotesQuery(
                section = filter.section,
                query = query,
                folderId = folderId,
                selectedTagIds = selectedTagIds,
                onlyFavorites = onlyFavorites,
                onlyPinned = onlyPinned,
                hasAttachments = hasAttachments,
                attachmentType = attachmentType,
                hasReminders = hasReminders,
                createdAfter = createdAfter,
                createdBefore = createdBefore,
                updatedAfter = updatedAfter,
                updatedBefore = updatedBefore,
                sortOrder = sortOrder
            )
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
        noteDao.getNoteById(id)?.toDomain()?.let { syncReminder(it) }
        Unit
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

    /**
     * Builds the advanced search SQL. Values are always bound, never
     * interpolated. Search terms are normalized (case, Arabic letter variants)
     * and every term must be contained in the title, content, folder name or
     * tag name. Splitting into terms is what makes Markdown-aware search work:
     * "bold text" matches `This is **bold** text` without typing `**`.
     */
    private fun buildAdvancedNotesQuery(
        section: Int,
        query: String,
        folderId: String?,
        selectedTagIds: Set<String>,
        onlyFavorites: Boolean,
        onlyPinned: Boolean,
        hasAttachments: Boolean,
        attachmentType: AttachmentType?,
        hasReminders: Boolean,
        createdAfter: Long?,
        createdBefore: Long?,
        updatedAfter: Long?,
        updatedBefore: Long?,
        sortOrder: NoteSortOrder
    ): SupportSQLiteQuery {
        val sql = StringBuilder()
        val args = mutableListOf<Any?>()

        sql.append("SELECT DISTINCT notes.* FROM notes")
        sql.append(" LEFT JOIN note_tags ON notes.id = note_tags.noteId")
        sql.append(" LEFT JOIN tags ON note_tags.tagId = tags.id")
        sql.append(" LEFT JOIN folders ON notes.folderId = folders.id")
        sql.append(" LEFT JOIN attachments ON notes.id = attachments.noteId")
        sql.append(" WHERE (")
        when (section) {
            0 -> sql.append("notes.isDeleted = 0 AND notes.isArchived = 0")
            1 -> sql.append("notes.isDeleted = 0 AND notes.isArchived = 0 AND notes.isFavorite = 1")
            2 -> sql.append("notes.isDeleted = 0 AND notes.isArchived = 1")
            else -> sql.append("notes.isDeleted = 1")
        }
        sql.append(")")

        if (folderId != null) {
            sql.append(" AND notes.folderId = ?")
            args += folderId
        }
        if (selectedTagIds.isNotEmpty()) {
            sql.append(" AND note_tags.tagId IN (")
            selectedTagIds.forEachIndexed { index, tagId ->
                if (index > 0) sql.append(", ")
                sql.append("?")
                args += tagId
            }
            sql.append(")")
        }
        if (onlyFavorites) {
            sql.append(" AND notes.isFavorite = 1")
        }
        if (onlyPinned) {
            sql.append(" AND notes.isPinned = 1")
        }
        if (hasAttachments || attachmentType != null) {
            sql.append(" AND attachments.id IS NOT NULL")
        }
        if (attachmentType != null) {
            sql.append(" AND attachments.type = ?")
            args += attachmentType.name
        }
        if (hasReminders) {
            sql.append(" AND notes.reminderTimestamp IS NOT NULL AND notes.reminderTimestamp > 0")
        }
        if (createdAfter != null) {
            sql.append(" AND notes.createdAt >= ?")
            args += createdAfter
        }
        if (createdBefore != null) {
            sql.append(" AND notes.createdAt <= ?")
            args += createdBefore
        }
        if (updatedAfter != null) {
            sql.append(" AND notes.updatedAt >= ?")
            args += updatedAfter
        }
        if (updatedBefore != null) {
            sql.append(" AND notes.updatedAt <= ?")
            args += updatedBefore
        }

        val terms = SearchTextNormalizer.terms(query).take(MAX_SEARCH_TERMS)
        terms.forEach { term ->
            sql.append(" AND (")
            SEARCHABLE_COLUMNS.forEachIndexed { index, column ->
                if (index > 0) sql.append(" OR ")
                sql.append("INSTR(")
                    .append(normalizedColumn(column))
                    .append(", ?) > 0")
                args += term
            }
            sql.append(")")
        }

        sql.append(" ORDER BY ")
        // Phase 3 behaviour: pinned notes lead the All and Favorites sections.
        // "Reminders first" is an explicit order and therefore takes priority.
        if (section <= 1 && sortOrder != NoteSortOrder.REMINDERS_FIRST) {
            sql.append("notes.isPinned DESC, ")
        }
        sql.append(orderByClause(sortOrder))

        return SimpleSQLiteQuery(sql.toString(), args.toTypedArray())
    }

    /**
     * Mirrors [SearchTextNormalizer.normalize] in SQL: folds Arabic letter
     * variants, drops tatweel and lowercases. Arabic has no case, so LOWER()
     * is only meaningful for ASCII text but is harmless for Arabic.
     */
    private fun normalizedColumn(column: String): String {
        var expression = column
        ARABIC_SQL_VARIANTS.forEach { (from, to) ->
            expression = "REPLACE($expression, '$from', '$to')"
        }
        expression = "REPLACE($expression, '\u0640', '')"
        return "LOWER($expression)"
    }

    private fun orderByClause(sortOrder: NoteSortOrder): String = when (sortOrder) {
        NoteSortOrder.RECENTLY_MODIFIED -> "notes.updatedAt DESC"
        NoteSortOrder.RECENTLY_CREATED -> "notes.createdAt DESC"
        NoteSortOrder.TITLE_ASCENDING -> "LOWER(notes.title) ASC, notes.updatedAt DESC"
        NoteSortOrder.TITLE_DESCENDING -> "LOWER(notes.title) DESC, notes.updatedAt DESC"
        NoteSortOrder.OLDEST_MODIFIED -> "notes.updatedAt ASC"
        NoteSortOrder.OLDEST_CREATED -> "notes.createdAt ASC"
        NoteSortOrder.PINNED_FIRST -> "notes.isPinned DESC, notes.updatedAt DESC"
        NoteSortOrder.REMINDERS_FIRST ->
            "(CASE WHEN notes.reminderTimestamp IS NOT NULL THEN 1 ELSE 0 END) DESC, " +
                "notes.updatedAt DESC"
    }

    private fun Flow<List<NoteEntity>>.mapToDomain(): Flow<List<Note>> =
        map { entities -> entities.map { it.toDomain() } }
            .flowOn(ioDispatcher)

    private companion object {
        const val MAX_SEARCH_TERMS = 8

        val SEARCHABLE_COLUMNS = listOf(
            "notes.title",
            "notes.content",
            "folders.name",
            "tags.name"
        )

        val ARABIC_SQL_VARIANTS = listOf(
            '\u0623' to '\u0627',
            '\u0625' to '\u0627',
            '\u0622' to '\u0627',
            '\u0671' to '\u0627',
            '\u0649' to '\u064A',
            '\u0626' to '\u064A',
            '\u0624' to '\u0648',
            '\u0629' to '\u0647'
        )
    }
}

private val NoteFilter.section: Int
    get() = when (this) {
        NoteFilter.ALL -> 0
        NoteFilter.FAVORITES -> 1
        NoteFilter.ARCHIVED -> 2
        NoteFilter.TRASH -> 3
    }
