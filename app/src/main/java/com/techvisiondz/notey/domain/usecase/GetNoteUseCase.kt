package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.repository.NoteRepository

/** Loads a single note for the editor. */
class GetNoteUseCase(
    private val repository: NoteRepository
) {
    suspend operator fun invoke(id: String): Note? = repository.getNoteById(id)
}
