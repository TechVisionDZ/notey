package com.techvisiondz.notey.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import com.techvisiondz.notey.ui.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NoteEditorUiState(
    val noteId: String? = null,
    val title: String = "",
    val content: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val hasChanges: Boolean = false,
    val isMissing: Boolean = false,
    val errorMessage: String? = null
) {
    val canSave: Boolean
        get() = !isLoading && !isSaving && !isMissing && (title.isNotBlank() || content.isNotBlank())
}

class NoteEditorViewModel(
    private val useCases: NoteUseCases
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoteEditorUiState())
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    private var originalNote: Note? = null
    private var loadJob: Job? = null

    /**
     * Prepares the editor for [noteId], or for a new note when it is null.
     * Safe to call repeatedly when navigating between notes.
     */
    fun start(noteId: String?) {
        loadJob?.cancel()
        originalNote = null

        if (noteId == null) {
            _uiState.value = NoteEditorUiState()
            return
        }

        _uiState.value = NoteEditorUiState(noteId = noteId, isLoading = true)
        loadJob = viewModelScope.launch {
            runCatching { useCases.getNote(noteId) }
                .onSuccess { note ->
                    if (note == null) {
                        _uiState.value = NoteEditorUiState(
                            noteId = noteId,
                            isLoading = false,
                            isMissing = true,
                            errorMessage = "This note no longer exists."
                        )
                    } else {
                        originalNote = note
                        _uiState.value = NoteEditorUiState(
                            noteId = note.id,
                            title = note.title,
                            content = note.content,
                            isLoading = false
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = throwable.toUserMessage()
                        )
                    }
                }
        }
    }

    fun onTitleChange(title: String) {
        _uiState.update {
            it.copy(
                title = title,
                hasChanges = hasChanges(title, it.content)
            )
        }
    }

    fun onContentChange(content: String) {
        _uiState.update {
            it.copy(
                content = content,
                hasChanges = hasChanges(it.title, content)
            )
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading || state.isMissing) return

        if (state.title.isBlank() && state.content.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "A note needs a title or some content.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }

            val result = runCatching {
                if (state.noteId == null) {
                    useCases.createNote(state.title, state.content) != null
                } else {
                    useCases.updateNote(state.noteId, state.title, state.content)
                }
            }

            result.onSuccess { saved ->
                _uiState.update {
                    if (saved) {
                        it.copy(
                            isSaving = false,
                            isSaved = true,
                            hasChanges = false
                        )
                    } else {
                        it.copy(
                            isSaving = false,
                            errorMessage = "Unable to save this note."
                        )
                    }
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = throwable.toUserMessage()
                    )
                }
            }
        }
    }

    fun consumeSaved() {
        _uiState.update { it.copy(isSaved = false) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun hasChanges(title: String, content: String): Boolean {
        val original = originalNote
        return if (original == null) {
            title.isNotBlank() || content.isNotBlank()
        } else {
            title != original.title || content != original.content
        }
    }

    companion object {
        fun factory(useCases: NoteUseCases): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(NoteEditorViewModel::class.java))
                    return NoteEditorViewModel(useCases) as T
                }
            }
    }
}
