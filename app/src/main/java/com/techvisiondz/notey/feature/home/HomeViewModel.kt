package com.techvisiondz.notey.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.domain.model.Tag
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import com.techvisiondz.notey.domain.usecase.OrganizationUseCases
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
    val selectedFolderId: String? = null,
    val selectedTagId: String? = null,
    val sortOrder: NoteSortOrder = NoteSortOrder.RECENTLY_MODIFIED,
    val folders: List<Folder> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val notes: List<Note> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val canRetry: Boolean = false
) {
    val destinationTitle: String
        get() = when {
            selectedFolderId != null ->
                folders.firstOrNull { it.id == selectedFolderId }?.name ?: "Folder"

            selectedTagId != null ->
                tags.firstOrNull { it.id == selectedTagId }?.name ?: "Tag"

            currentFilter == NoteFilter.FAVORITES -> "Favorites"
            currentFilter == NoteFilter.ARCHIVED -> "Archived"
            currentFilter == NoteFilter.TRASH -> "Trash"
            else -> "All notes"
        }

    val destinationSubtitle: String
        get() = when {
            selectedFolderId != null -> "Folder"
            selectedTagId != null -> "Tag"
            else -> "Local notes"
        }

    val isTrash: Boolean
        get() = currentFilter == NoteFilter.TRASH

    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            currentFilter != NoteFilter.ALL ||
            selectedFolderId != null ||
            selectedTagId != null
}

class HomeViewModel(
    private val useCases: NoteUseCases,
    private val organizationUseCases: OrganizationUseCases
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val currentFilter = MutableStateFlow(NoteFilter.ALL)
    private val selectedFolderId = MutableStateFlow<String?>(null)
    private val selectedTagId = MutableStateFlow<String?>(null)
    private val sortOrder = MutableStateFlow(NoteSortOrder.RECENTLY_MODIFIED)
    private val refreshTrigger = MutableStateFlow(0)
    private val error = MutableStateFlow<UiError?>(null)

    private data class Selection(
        val query: String = "",
        val filter: NoteFilter = NoteFilter.ALL,
        val folderId: String? = null,
        val tagId: String? = null,
        val sortOrder: NoteSortOrder = NoteSortOrder.RECENTLY_MODIFIED
    )

    private data class NotesSnapshot(
        val notes: List<Note> = emptyList(),
        val isLoading: Boolean = true
    )

    private data class OrganizationSnapshot(
        val folders: List<Folder> = emptyList(),
        val tags: List<Tag> = emptyList()
    )

    private data class UiError(
        val message: String,
        val canRetry: Boolean
    )

    private val selection = combine(
        searchQuery,
        currentFilter,
        selectedFolderId,
        selectedTagId,
        sortOrder
    ) { query, filter, folderId, tagId, sort ->
        Selection(
            query = query,
            filter = filter,
            folderId = folderId,
            tagId = tagId,
            sortOrder = sort
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val notesSnapshot = combine(selection, refreshTrigger) { current, _ -> current }
        .flatMapLatest { selected ->
            useCases.observeNotes(
                selected.query,
                selected.filter,
                selected.folderId,
                selected.tagId,
                selected.sortOrder
            )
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

    @OptIn(ExperimentalCoroutinesApi::class)
    private val organizationSnapshot = refreshTrigger
        .flatMapLatest {
            combine(
                organizationUseCases.observeFolders(),
                organizationUseCases.observeTags()
            ) { folders, tags -> OrganizationSnapshot(folders = folders, tags = tags) }
                .catch { throwable ->
                    error.value = UiError(
                        message = throwable.toUserMessage(),
                        canRetry = true
                    )
                    emit(OrganizationSnapshot())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = OrganizationSnapshot()
        )

    val uiState: StateFlow<HomeUiState> = combine(
        selection,
        notesSnapshot,
        organizationSnapshot,
        error
    ) { selected, snapshot, organization, uiError ->
        HomeUiState(
            searchQuery = selected.query,
            currentFilter = selected.filter,
            selectedFolderId = selected.folderId,
            selectedTagId = selected.tagId,
            sortOrder = selected.sortOrder,
            folders = organization.folders,
            tags = organization.tags,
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

    /** Resets search and returns to All notes. */
    fun clearFilters() {
        searchQuery.value = ""
        currentFilter.value = NoteFilter.ALL
        selectedFolderId.value = null
        selectedTagId.value = null
    }

    fun setSortOrder(order: NoteSortOrder) {
        sortOrder.value = order
    }

    /** Section destinations clear folder/tag selection to avoid ambiguity. */
    fun setFilter(filter: NoteFilter) {
        currentFilter.value = filter
        selectedFolderId.value = null
        selectedTagId.value = null
    }

    /** Folder destinations show active notes in that folder. */
    fun selectFolder(folderId: String?) {
        currentFilter.value = NoteFilter.ALL
        selectedFolderId.value = folderId
        selectedTagId.value = null
    }

    /** Tag destinations show active notes with that tag. */
    fun selectTag(tagId: String?) {
        currentFilter.value = NoteFilter.ALL
        selectedTagId.value = tagId
        selectedFolderId.value = null
    }

    fun createFolder(name: String) = performAction {
        organizationUseCases.createFolder(name)
    }

    fun renameFolder(id: String, name: String) = performAction {
        organizationUseCases.renameFolder(id, name)
    }

    fun deleteFolder(id: String) = performAction {
        organizationUseCases.deleteFolder(id)
        if (selectedFolderId.value == id) selectedFolderId.value = null
    }

    fun createTag(name: String) = performAction {
        organizationUseCases.createTag(name)
    }

    fun renameTag(id: String, name: String) = performAction {
        organizationUseCases.renameTag(id, name)
    }

    fun deleteTag(id: String) = performAction {
        organizationUseCases.deleteTag(id)
        if (selectedTagId.value == id) selectedTagId.value = null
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

        fun factory(
            useCases: NoteUseCases,
            organizationUseCases: OrganizationUseCases
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(HomeViewModel::class.java))
                    return HomeViewModel(useCases, organizationUseCases) as T
                }
            }
    }
}
