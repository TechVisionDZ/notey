package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow

class ObserveAdvancedNotesUseCase(
    private val repository: NoteRepository
) {
    operator fun invoke(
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
    ): Flow<List<Note>> =
        repository.observeAdvancedNotes(
            query = query,
            filter = filter,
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
}
