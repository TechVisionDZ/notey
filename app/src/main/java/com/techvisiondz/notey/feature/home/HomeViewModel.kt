package com.techvisiondz.notey.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import com.techvisiondz.notey.ui.toUserMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val searchQuery: String = "",
    val currentFilter: NoteFilter = NoteFilter.ALL,
    val notes: List<Note> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val canRetry: Boolean = false
)

class HomeViewModel(
    private val useCases: NoteUseCases
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val currentFilter = MutableStateFlow(NoteFilter.ALL)
    private val refreshTrigger = MutableStateFlow(0)
    private val error = MutableStateFlow<UiError?>(null)

    private data class NotesSnapshot(
        val notes: List<Note> = emptyList(),
        val isLoading: Boolean = true
    )

    private data class UiError(
        val message: String,
        val canRetry: Boolean
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val notesSnapshot = combine(
        searchQuery,
        currentFilter,
        refreshTrigger
    ) { query, filter, _ -> query to filter }
        .flatMapLatest { (query, filter) ->
            useCases.observeNotes(query, filter)
                .map { notes -> NotesSnapshot(notes = notes, isLoading = false) }
                .onStart { emit(NotesSnapshot(isLoading = true)) }
                .catch { throwable ->
                    error.value = UiError(
                        message = throwable.toUserMessage(),
                        canRetry = true
                    )
                    emit(NotesSnapshot(isLoading = false))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = NotesSnapshot()
        )

    val uiState: StateFlow<HomeUiState> = combine(
        searchQuery,
        currentFilter,
        notesSnapshot,
        error
    ) { query, filter, snapshot, uiError ->
        HomeUiState(
            searchQuery = query,
            currentFilter = filter,
            notes = snapshot.notes,
            isLoading = snapshot.isLoading,
            errorMessage = uiError?.message,
            canRetry = uiError?.canRetry == true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HomeUiState()
    )

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun clearSearch() {
        searchQuery.value = ""
    }

    fun setFilter(filter: NoteFilter) {
        currentFilter.value = filter
    }

    fun moveToTrash(id: String) = performAction {
        useCases.moveToTrash(id)
    }

    fun restoreFromTrash(id: String) = performAction {
        useCases.restoreNote(id)
    }

    fun permanentlyDelete(id: String) = performAction {
        useCases.permanentlyDeleteNote(id)
    }

    fun togglePin(note: Note) = performAction {
        useCases.togglePin(note)
    }

    fun toggleFavorite(note: Note) = performAction {
        useCases.toggleFavorite(note)
    }

    fun toggleArchive(note: Note) = performAction {
        useCases.toggleArchive(note)
    }

    fun clearTrash() = performAction {
        useCases.clearTrash()
    }

    fun dismissError() {
        error.value = null
    }

    fun retry() {
        error.value = null
        refreshTrigger.value += 1
    }

    private fun performAction(action: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { action() }
                .onFailure { throwable ->
                    error.value = UiError(
                        message = throwable.toUserMessage(),
                        canRetry = false
                    )
                }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(useCases: NoteUseCases): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(HomeViewModel::class.java))
                    return HomeViewModel(useCases) as T
                }
            }
    }
}
