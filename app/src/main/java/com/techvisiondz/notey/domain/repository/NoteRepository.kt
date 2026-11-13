package com.techvisiondz.notey.domain.repository

import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import kotlinx.coroutines.flow.Flow

/**
 * Local-only note storage contract.
 *
 * Implementations must never perform network I/O. Reactive reads use [Flow];
 * writes are suspending so callers cannot accidentally block the main thread.
 */
interface NoteRepository {
    fun observeActiveNotes(): Flow<List<Note>>
    fun observeTrashNotes(): Flow<List<Note>>
    fun observeArchivedNotes(): Flow<List<Note>>
    fun observeFavoriteNotes(): Flow<List<Note>>
    fun observeAllNonTrashedNotes(): Flow<List<Note>>

    /**
     * Searches non-trashed notes (active and archived) by title/content.
     * Matching is case-insensitive.
     */
    fun searchNotes(query: String): Flow<List<Note>>

    /** Search restricted to the section represented by [filter]. */
    fun searchNotes(query: String, filter: NoteFilter): Flow<List<Note>>

    /**
     * Reactive list for the home screen, combining section, text, folder and
     * tag filters. A null folder/tag disables that dimension.
     */
    fun observeNotes(
        query: String,
        filter: NoteFilter,
        folderId: String?,
        tagId: String?,
        sortOrder: NoteSortOrder = NoteSortOrder.RECENTLY_MODIFIED
    ): Flow<List<Note>>

    fun observeAdvancedNotes(
        query: String = "",
        filter: NoteFilter = NoteFilter.ALL,
        folderId: String? = null,
        selectedTagIds: Set<String> = emptySet(),
        onlyFavorites: Boolean = false,
        onlyPinned: Boolean = false,
        hasAttachments: Boolean = false,
        attachmentType: AttachmentType? = null,
        hasReminders: Boolean = false,
        createdAfter: Long? = null,
        createdBefore: Long? = null,
        updatedAfter: Long? = null,
        updatedBefore: Long? = null,
        sortOrder: NoteSortOrder = NoteSortOrder.RECENTLY_MODIFIED
    ): Flow<List<Note>>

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
