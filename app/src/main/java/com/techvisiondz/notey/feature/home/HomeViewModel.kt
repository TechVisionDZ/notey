package com.techvisiondz.notey.feature.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.repository.NoteRepositoryImpl
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.repository.NoteRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NoteFilter {
    ALL, FAVORITES, ARCHIVED, TRASH
}

data class HomeUiState(
    val searchQuery: String = "",
    val currentFilter: NoteFilter = NoteFilter.ALL,
    val notes: List<Note> = emptyList(),
    val isLoading: Boolean = false,
    val isEditorOpen: Boolean = false,
    val selectedNote: Note? = null
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val noteRepository: NoteRepository

    init {
        val database = NoteyDatabase.getInstance(application)
        noteRepository = NoteRepositoryImpl(database.noteDao())
    }

    private val _searchQuery = MutableStateFlow("")
    private val _currentFilter = MutableStateFlow(NoteFilter.ALL)
    private val _isEditorOpen = MutableStateFlow(false)
    private val _selectedNote = MutableStateFlow<Note?>(null)
    private val _isLoading = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val _notes = combine(_currentFilter, _searchQuery) { filter, query ->
        Pair(filter, query)
    }.flatMapLatest { (filter, query) ->
        if (query.isNotBlank()) {
            noteRepository.searchNotes(query)
        } else {
            when (filter) {
                NoteFilter.ALL -> noteRepository.observeActiveNotes()
                NoteFilter.FAVORITES -> noteRepository.observeFavoriteNotes()
                NoteFilter.ARCHIVED -> noteRepository.observeArchivedNotes()
                NoteFilter.TRASH -> noteRepository.observeTrashNotes()
            }
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        _notes,
        _searchQuery,
        _currentFilter,
        _isEditorOpen,
        _selectedNote
    ) { notes, query, filter, editorOpen, selectedNote ->
        HomeUiState(
            notes = notes,
            searchQuery = query,
            currentFilter = filter,
            isLoading = false,
            isEditorOpen = editorOpen,
            selectedNote = selectedNote
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: NoteFilter) {
        _currentFilter.value = filter
    }

    fun openNewNoteEditor() {
        _selectedNote.value = null
        _isEditorOpen.value = true
    }

    fun openEditNoteEditor(note: Note) {
        _selectedNote.value = note
        _isEditorOpen.value = true
    }

    fun closeEditor() {
        _isEditorOpen.value = false
        _selectedNote.value = null
    }

    fun saveNote(title: String, content: String) {
        viewModelScope.launch {
            val currentSelected = _selectedNote.value
            if (currentSelected == null) {
                if (title.isNotBlank() || content.isNotBlank()) {
                    val newNote = Note(title = title.trim(), content = content.trim())
                    noteRepository.saveNote(newNote)
                }
            } else {
                val updated = currentSelected.copy(
                    title = title.trim(),
                    content = content.trim(),
                    updatedAt = System.currentTimeMillis()
                )
                noteRepository.updateNote(updated)
            }
            closeEditor()
        }
    }

    fun moveToTrash(id: String) {
        viewModelScope.launch {
            noteRepository.moveToTrash(id)
        }
    }

    fun restoreFromTrash(id: String) {
        viewModelScope.launch {
            noteRepository.restoreFromTrash(id)
        }
    }

    fun permanentlyDelete(id: String) {
        viewModelScope.launch {
            noteRepository.permanentlyDelete(id)
        }
    }

    fun togglePin(note: Note) {
        viewModelScope.launch {
            noteRepository.setPinned(note.id, !note.isPinned)
        }
    }

    fun toggleFavorite(note: Note) {
        viewModelScope.launch {
            noteRepository.setFavorite(note.id, !note.isFavorite)
        }
    }

    fun toggleArchive(note: Note) {
        viewModelScope.launch {
            noteRepository.setArchived(note.id, !note.isArchived)
        }
    }

    fun clearTrash() {
        viewModelScope.launch {
            noteRepository.clearTrash()
        }
    }
}
