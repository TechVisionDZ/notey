package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow

/** Returns the reactive note list for the selected section and search text. */
class ObserveNotesUseCase(
    private val repository: NoteRepository
) {
    operator fun invoke(query: String, filter: NoteFilter): Flow<List<Note>> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isNotEmpty()) {
            return repository.searchNotes(normalizedQuery, filter)
        }

        return when (filter) {
            NoteFilter.ALL -> repository.observeActiveNotes()
            NoteFilter.FAVORITES -> repository.observeFavoriteNotes()
            NoteFilter.ARCHIVED -> repository.observeArchivedNotes()
            NoteFilter.TRASH -> repository.observeTrashNotes()
        }
    }
}
