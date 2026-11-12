package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.repository.NoteRepository

/** Toggles the pinned state of a note. */
class TogglePinUseCase(
    private val repository: NoteRepository
) {
    suspend operator fun invoke(note: Note) =
        repository.setPinned(note.id, !note.isPinned)
}

/** Toggles the favorite state of a note. */
class ToggleFavoriteUseCase(
    private val repository: NoteRepository
) {
    suspend operator fun invoke(note: Note) =
        repository.setFavorite(note.id, !note.isFavorite)
}

/** Toggles the archived state of a note. */
class ToggleArchiveUseCase(
    private val repository: NoteRepository
) {
    suspend operator fun invoke(note: Note) =
        repository.setArchived(note.id, !note.isArchived)
}
