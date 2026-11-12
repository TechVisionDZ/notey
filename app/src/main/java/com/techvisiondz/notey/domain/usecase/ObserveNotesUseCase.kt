package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow

/** Returns the reactive note list for the selected section and filters. */
class ObserveNotesUseCase(
    private val repository: NoteRepository
) {
    operator fun invoke(
        query: String,
        filter: NoteFilter,
        folderId: String? = null,
        tagId: String? = null,
        sortOrder: NoteSortOrder = NoteSortOrder.RECENTLY_MODIFIED
    ): Flow<List<Note>> =
        repository.observeNotes(
            query = query.trim(),
            filter = filter,
            folderId = folderId,
            tagId = tagId,
            sortOrder = sortOrder
        )
}
