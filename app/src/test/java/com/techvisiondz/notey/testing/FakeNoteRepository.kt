package com.techvisiondz.notey.testing

import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.domain.repository.NoteRepository
import com.techvisiondz.notey.domain.search.SearchTextNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory repository used by use-case and ViewModel tests.
 *
 * It deliberately mirrors the Room implementation's filtering, ordering and
 * timestamp behavior so presentation logic is exercised without Android.
 */
class FakeNoteRepository(initialNotes: List<Note> = emptyList()) : NoteRepository {

    private val state = MutableStateFlow(initialNotes)

    /** Test-only tag assignments used by the home filter. */
    val noteTagIds: MutableMap<String, Set<String>> = mutableMapOf()

    /** Test-only display names used by folder/tag search. */
    val folderNames: MutableMap<String, String> = mutableMapOf()
    val tagNames: MutableMap<String, String> = mutableMapOf()

    /** Test-only attachment metadata used by attachment filters. */
    val noteAttachmentTypes: MutableMap<String, Set<AttachmentType>> = mutableMapOf()

    var now: Long = 5_000L
    var failReads: Boolean = false
    var failWrites: Boolean = false

    val notes: List<Note>
        get() = state.value

    override fun observeActiveNotes(): Flow<List<Note>> = observe { all ->
        all.filter { !it.isDeleted && !it.isArchived }.sortedForActive()
    }

    override fun observeTrashNotes(): Flow<List<Note>> = observe { all ->
        all.filter { it.isDeleted }.sortedByDescending { it.updatedAt }
    }

    override fun observeArchivedNotes(): Flow<List<Note>> = observe { all ->
        all.filter { it.isArchived && !it.isDeleted }.sortedByDescending { it.updatedAt }
    }

    override fun observeFavoriteNotes(): Flow<List<Note>> = observe { all ->
        all.filter { it.isFavorite && !it.isDeleted && !it.isArchived }
            .sortedByDescending { it.updatedAt }
    }

    override fun observeAllNonTrashedNotes(): Flow<List<Note>> = observe { all ->
        all.filter { !it.isDeleted }.sortedByDescending { it.updatedAt }
    }

    override fun searchNotes(query: String): Flow<List<Note>> = observe { all ->
        all.filter { !it.isDeleted && it.matches(query) }.sortedForActive()
    }

    override fun searchNotes(query: String, filter: NoteFilter): Flow<List<Note>> {
        return when (filter) {
            NoteFilter.ALL -> observe { all ->
                all.filter { !it.isDeleted && !it.isArchived && it.matches(query) }
                    .sortedForActive()
            }

            NoteFilter.FAVORITES -> observe { all ->
                all.filter {
                    it.isFavorite && !it.isDeleted && !it.isArchived && it.matches(query)
                }.sortedByDescending { note -> note.updatedAt }
            }

            NoteFilter.ARCHIVED -> observe { all ->
                all.filter { it.isArchived && !it.isDeleted && it.matches(query) }
                    .sortedByDescending { note -> note.updatedAt }
            }

            NoteFilter.TRASH -> observe { all ->
                all.filter { it.isDeleted && it.matches(query) }
                    .sortedByDescending { note -> note.updatedAt }
            }
        }
    }

    override suspend fun getNoteById(id: String): Note? {
        checkReads()
        return state.value.firstOrNull { it.id == id }
    }

    override fun observeNotes(
        query: String,
        filter: NoteFilter,
        folderId: String?,
        tagId: String?,
        sortOrder: NoteSortOrder
    ): Flow<List<Note>> = observe { all ->
        all.filter { note ->
            note.matchesSection(filter) &&
                note.matches(query) &&
                (folderId == null || note.folderId == folderId) &&
                (tagId == null || tagId in noteTagIds[note.id].orEmpty())
        }.sortedFor(filter, sortOrder)
    }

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
    ): Flow<List<Note>> = observe { all ->
        all.filter { note ->
            val attachments = noteAttachmentTypes[note.id].orEmpty()
            note.matchesSection(filter) &&
                note.matches(query) &&
                (folderId == null || note.folderId == folderId) &&
                (selectedTagIds.isEmpty() || selectedTagIds.any { tagId -> tagId in noteTagIds[note.id].orEmpty() }) &&
                (!onlyFavorites || note.isFavorite) &&
                (!onlyPinned || note.isPinned) &&
                (!hasAttachments || attachments.isNotEmpty()) &&
                (attachmentType == null || attachmentType in attachments) &&
                (!hasReminders || note.reminderTimestamp != null) &&
                (createdAfter == null || note.createdAt >= createdAfter) &&
                (createdBefore == null || note.createdAt <= createdBefore) &&
                (updatedAfter == null || note.updatedAt >= updatedAfter) &&
                (updatedBefore == null || note.updatedAt <= updatedBefore)
        }.sortedFor(filter, sortOrder)
    }

    override suspend fun saveNote(note: Note) = mutate { all ->
        all.filterNot { it.id == note.id } + note
    }

    override suspend fun updateNote(note: Note) = mutate { all ->
        all.map { existing ->
            if (existing.id == note.id) note.copy(updatedAt = now) else existing
        }
    }

    override suspend fun moveToTrash(id: String) = mutate { all ->
        all.map { note ->
            if (note.id == id) note.copy(isDeleted = true, updatedAt = now) else note
        }
    }

    override suspend fun restoreFromTrash(id: String) = mutate { all ->
        all.map { note ->
            if (note.id == id) note.copy(isDeleted = false, updatedAt = now) else note
        }
    }

    override suspend fun permanentlyDelete(id: String) = mutate { all ->
        all.filterNot { it.id == id }
    }

    override suspend fun setPinned(id: String, isPinned: Boolean) = mutate { all ->
        all.map { note ->
            if (note.id == id) note.copy(isPinned = isPinned, updatedAt = now) else note
        }
    }

    override suspend fun setFavorite(id: String, isFavorite: Boolean) = mutate { all ->
        all.map { note ->
            if (note.id == id) note.copy(isFavorite = isFavorite, updatedAt = now) else note
        }
    }

    override suspend fun setArchived(id: String, isArchived: Boolean) = mutate { all ->
        all.map { note ->
            if (note.id == id) note.copy(isArchived = isArchived, updatedAt = now) else note
        }
    }

    override suspend fun clearTrash() = mutate { all ->
        all.filterNot { it.isDeleted }
    }

    private fun observe(transform: (List<Note>) -> List<Note>): Flow<List<Note>> =
        state.map { notes ->
            checkReads()
            transform(notes)
        }

    private fun mutate(transform: (List<Note>) -> List<Note>) {
        checkWrites()
        state.value = transform(state.value)
    }

    private fun checkReads() {
        if (failReads) throw IllegalStateException("Database read failed")
    }

    private fun checkWrites() {
        if (failWrites) throw IllegalStateException("Database write failed")
    }

    private fun Note.matches(query: String): Boolean {
        val terms = SearchTextNormalizer.terms(query)
        if (terms.isEmpty()) return true
        val searchable = buildList {
            add(title)
            add(content)
            folderId?.let { folderNames[it]?.let(::add) }
            noteTagIds[id].orEmpty().forEach { tagId -> tagNames[tagId]?.let(::add) }
        }.map(SearchTextNormalizer::normalize)
        return terms.all { term -> searchable.any { text -> text.contains(term) } }
    }

    private fun Note.matchesSection(filter: NoteFilter): Boolean = when (filter) {
        NoteFilter.ALL -> !isDeleted && !isArchived
        NoteFilter.FAVORITES -> isFavorite && !isDeleted && !isArchived
        NoteFilter.ARCHIVED -> isArchived && !isDeleted
        NoteFilter.TRASH -> isDeleted
    }

    private fun List<Note>.sortedFor(
        filter: NoteFilter,
        sortOrder: NoteSortOrder
    ): List<Note> {
        val comparator: Comparator<Note> = when (sortOrder) {
            NoteSortOrder.RECENTLY_MODIFIED -> compareByDescending { it.updatedAt }
            NoteSortOrder.RECENTLY_CREATED -> compareByDescending { it.createdAt }
            NoteSortOrder.TITLE_ASCENDING -> compareBy { it.title.lowercase() }
            NoteSortOrder.TITLE_DESCENDING -> compareByDescending { it.title.lowercase() }
            NoteSortOrder.OLDEST_MODIFIED -> compareBy { it.updatedAt }
            NoteSortOrder.OLDEST_CREATED -> compareBy { it.createdAt }
            NoteSortOrder.PINNED_FIRST -> compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt }
            NoteSortOrder.REMINDERS_FIRST -> compareByDescending<Note> { it.reminderTimestamp != null }.thenByDescending { it.updatedAt }
        }
        val pinAware = if (
            (filter == NoteFilter.ALL || filter == NoteFilter.FAVORITES) &&
            sortOrder != NoteSortOrder.REMINDERS_FIRST
        ) {
            compareByDescending<Note> { it.isPinned }.then(comparator)
        } else {
            comparator
        }
        return sortedWith(pinAware)
    }

    private fun List<Note>.sortedForActive(): List<Note> =
        sortedWith(
            compareByDescending<Note> { it.isPinned }
                .thenByDescending { it.updatedAt }
        )
}
