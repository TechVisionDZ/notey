package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.repository.NoteRepository

/**
 * Small, explicit use-case container used by the presentation layer.
 *
 * This is wiring only; each use case remains independently testable.
 */
class NoteUseCases(repository: NoteRepository) {
    val observeNotes = ObserveNotesUseCase(repository)
    val observeAllNonTrashedNotes = ObserveAllNonTrashedNotesUseCase(repository)
    val observeAdvancedNotes = ObserveAdvancedNotesUseCase(repository)
    val getNote = GetNoteUseCase(repository)
    val createNote = CreateNoteUseCase(repository)
    val updateNote = UpdateNoteUseCase(repository)
    val saveNote = SaveNoteUseCase(repository)
    val moveToTrash = MoveNoteToTrashUseCase(repository)
    val restoreNote = RestoreNoteUseCase(repository)
    val permanentlyDeleteNote = PermanentlyDeleteNoteUseCase(repository)
    val clearTrash = ClearTrashUseCase(repository)
    val togglePin = TogglePinUseCase(repository)
    val toggleFavorite = ToggleFavoriteUseCase(repository)
    val toggleArchive = ToggleArchiveUseCase(repository)
}
