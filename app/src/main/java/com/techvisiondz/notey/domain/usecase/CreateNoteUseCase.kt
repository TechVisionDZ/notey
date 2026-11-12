package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.repository.NoteRepository
import java.util.UUID

/**
 * Creates a new local note.
 *
 * Blank notes are rejected so the UI cannot create accidental empty rows.
 */
class CreateNoteUseCase(
    private val repository: NoteRepository,
    private val now: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() }
) {
    suspend operator fun invoke(title: String, content: String): Note? {
        if (title.isBlank() && content.isBlank()) return null

        val timestamp = now()
        val note = Note(
            id = newId(),
            title = title.trim(),
            content = content,
            createdAt = timestamp,
            updatedAt = timestamp
        )
        repository.saveNote(note)
        return note
    }
}
