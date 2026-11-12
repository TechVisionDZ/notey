package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.repository.NoteRepository

/** Moves a note to Trash (soft delete). */
class MoveNoteToTrashUseCase(
    private val repository: NoteRepository
) {
    suspend operator fun invoke(id: String) = repository.moveToTrash(id)
}

/** Restores a note from Trash. */
class RestoreNoteUseCase(
    private val repository: NoteRepository
) {
    suspend operator fun invoke(id: String) = repository.restoreFromTrash(id)
}

/** Removes a note permanently. This cannot be undone. */
class PermanentlyDeleteNoteUseCase(
    private val repository: NoteRepository
) {
    suspend operator fun invoke(id: String) = repository.permanentlyDelete(id)
}

/** Permanently removes every note currently in Trash. */
class ClearTrashUseCase(
    private val repository: NoteRepository
) {
    suspend operator fun invoke() = repository.clearTrash()
}
