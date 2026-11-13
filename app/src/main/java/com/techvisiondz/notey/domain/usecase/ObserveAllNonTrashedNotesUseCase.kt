package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow

class ObserveAllNonTrashedNotesUseCase(
    private val repository: NoteRepository
) {
    operator fun invoke(): Flow<List<Note>> = repository.observeAllNonTrashedNotes()
}
