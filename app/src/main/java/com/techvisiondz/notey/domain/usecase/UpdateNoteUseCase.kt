package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.repository.NoteRepository

/**
 * Updates the editable fields of an existing note.
 *
 * Returns false when the note no longer exists or the edit would leave the
 * note completely blank.
 */
class UpdateNoteUseCase(
    private val repository: NoteRepository
) {
    suspend operator fun invoke(id: String, title: String, content: String): Boolean {
        if (title.isBlank() && content.isBlank()) return false

        val existing = repository.getNoteById(id) ?: return false
        repository.updateNote(
            existing.copy(
                title = title.trim(),
                content = content
            )
        )
        return true
    }

    suspend operator fun invoke(note: Note): Boolean {
        if (note.title.isBlank() && note.content.isBlank()) return false
        if (repository.getNoteById(note.id) == null) return false
        repository.updateNote(note)
        return true
    }
}
