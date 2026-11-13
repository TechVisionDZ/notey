package com.techvisiondz.notey.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.domain.model.Tag
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import com.techvisiondz.notey.domain.usecase.OrganizationUseCases
import com.techvisiondz.notey.ui.toUserMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val searchQuery: String = "",
    val currentFilter: NoteFilter = NoteFilter.ALL,
    val selectedFolderId: String? = null,
    val selectedTagIds: Set<String> = emptySet(),
    val onlyFavorites: Boolean = false,
    val onlyPinned: Boolean = false,
    val hasAttachments: Boolean = false,
    val attachmentType: AttachmentType? = null,
    val hasReminders: Boolean = false,
    val createdAfter: Long? = null,
    val createdBefore: Long? = null,
    val updatedAfter: Long? = null,
    val updatedBefore: Long? = null,
    val sortOrder: NoteSortOrder = NoteSortOrder.RECENTLY_MODIFIED,
    val folders: List<Folder> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val notes: List<Note> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val canRetry: Boolean = false
) {
    val selectedTagId: String?
        get() = selectedTagIds.firstOrNull()

    val destinationTitle: String
        get() = when {
            selectedFolderId != null ->
                folders.firstOrNull { it.id == selectedFolderId }?.name ?: "Folder"

            selectedTagIds.isNotEmpty() ->
                tags.firstOrNull { it.id in selectedTagIds }?.name ?: "Tag"

            currentFilter == NoteFilter.FAVORITES -> "Favorites"
            currentFilter == NoteFilter.ARCHIVED -> "Archived"
            currentFilter == NoteFilter.TRASH -> "Trash"
            else -> "All notes"
        }

    val destinationSubtitle: String
        get() = when {
            selectedFolderId != null -> "Folder"
            selectedTagIds.isNotEmpty() -> "Tag"
            else -> "Local notes"
        }

    val isTrash: Boolean
        get() = currentFilter == NoteFilter.TRASH

    val activeFilterCount: Int
        get() {
            var count = 0
            if (selectedFolderId != null) count++
            if (selectedTagIds.isNotEmpty()) count += selectedTagIds.size
            if (onlyFavorites) count++
            if (onlyPinned) count++
            if (hasAttachments || attachmentType != null) count++
            if (hasReminders) count++
            if (createdAfter != null || createdBefore != null) count++
            if (updatedAfter != null || updatedBefore != null) count++
            return count
        }

    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            currentFilter != NoteFilter.ALL ||
            activeFilterCount > 0
}

class HomeViewModel(
    private val useCases: NoteUseCases,
    private val organizationUseCases: OrganizationUseCases
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val currentFilter = MutableStateFlow(NoteFilter.ALL)
    private val selectedFolderId = MutableStateFlow<String?>(null)
    private val selectedTagIds = MutableStateFlow<Set<String>>(emptySet())
    private val onlyFavorites = MutableStateFlow(false)
    private val onlyPinned = MutableStateFlow(false)
    private val hasAttachments = MutableStateFlow(false)
    private val attachmentType = MutableStateFlow<AttachmentType?>(null)
    private val hasReminders = MutableStateFlow(false)
    private val createdAfter = MutableStateFlow<Long?>(null)
    private val createdBefore = MutableStateFlow<Long?>(null)
    private val updatedAfter = MutableStateFlow<Long?>(null)
    private val updatedBefore = MutableStateFlow<Long?>(null)
    private val sortOrder = MutableStateFlow(NoteSortOrder.RECENTLY_MODIFIED)

    private val refreshTrigger = MutableStateFlow(0)
    private val error = MutableStateFlow<UiError?>(null)

    private data class Selection(
        val query: String = "",
        val filter: NoteFilter = NoteFilter.ALL,
        val folderId: String? = null,
        val tagIds: Set<String> = emptySet(),
        val onlyFavorites: Boolean = false,
        val onlyPinned: Boolean = false,
        val hasAttachments: Boolean = false,
        val attachmentType: AttachmentType? = null,
        val hasReminders: Boolean = false,
        val createdAfter: Long? = null,
        val createdBefore: Long? = null,
        val updatedAfter: Long? = null,
        val updatedBefore: Long? = null,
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
        combine(searchQuery, currentFilter, selectedFolderId, selectedTagIds, sortOrder) { q, f, folder, tags, sort ->
            arrayOf<Any?>(q, f, folder, tags, sort)
        },
        combine(onlyFavorites, onlyPinned, hasAttachments, attachmentType, hasReminders) { fav, pin, att, type, rem ->
            arrayOf<Any?>(fav, pin, att, type, rem)
        },
        combine(createdAfter, createdBefore, updatedAfter, updatedBefore) { ca, cb, ua, ub ->
            arrayOf<Any?>(ca, cb, ua, ub)
        }
    ) { sel1, sel2, sel3 ->
        @Suppress("UNCHECKED_CAST")
        Selection(
            query = sel1[0] as String,
            filter = sel1[1] as NoteFilter,
            folderId = sel1[2] as String?,
            tagIds = sel1[3] as Set<String>,
            sortOrder = sel1[4] as NoteSortOrder,
            onlyFavorites = sel2[0] as Boolean,
            onlyPinned = sel2[1] as Boolean,
            hasAttachments = sel2[2] as Boolean,
            attachmentType = sel2[3] as AttachmentType?,
            hasReminders = sel2[4] as Boolean,
            createdAfter = sel3[0] as Long?,
            createdBefore = sel3[1] as Long?,
            updatedAfter = sel3[2] as Long?,
            updatedBefore = sel3[3] as Long?
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    private val notesSnapshot = combine(selection, refreshTrigger) { current, _ -> current }
        .debounce { selected ->
            if (selected.query.isBlank()) 0L else SEARCH_DEBOUNCE_MILLIS
        }
        .flatMapLatest { selected ->
            useCases.observeAdvancedNotes(
                query = selected.query,
                filter = selected.filter,
                folderId = selected.folderId,
                selectedTagIds = selected.tagIds,
                onlyFavorites = selected.onlyFavorites,
                onlyPinned = selected.onlyPinned,
                hasAttachments = selected.hasAttachments,
                attachmentType = selected.attachmentType,
                hasReminders = selected.hasReminders,
                createdAfter = selected.createdAfter,
                createdBefore = selected.createdBefore,
                updatedAfter = selected.updatedAfter,
                updatedBefore = selected.updatedBefore,
                sortOrder = selected.sortOrder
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
            selectedTagIds = selected.tagIds,
            onlyFavorites = selected.onlyFavorites,
            onlyPinned = selected.onlyPinned,
            hasAttachments = selected.hasAttachments,
            attachmentType = selected.attachmentType,
            hasReminders = selected.hasReminders,
            createdAfter = selected.createdAfter,
            createdBefore = selected.createdBefore,
            updatedAfter = selected.updatedAfter,
            updatedBefore = selected.updatedBefore,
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

    fun toggleTagFilter(tagId: String) {
        val current = selectedTagIds.value
        selectedTagIds.value = if (tagId in current) current - tagId else current + tagId
    }

    fun setFolderFilter(folderId: String?) {
        selectedFolderId.value = folderId
    }

    fun setOnlyFavorites(enabled: Boolean) {
        onlyFavorites.value = enabled
    }

    fun setOnlyPinned(enabled: Boolean) {
        onlyPinned.value = enabled
    }

    fun setHasAttachments(enabled: Boolean) {
        hasAttachments.value = enabled
        if (!enabled) {
            attachmentType.value = null
        }
    }

    fun setAttachmentType(type: AttachmentType?) {
        attachmentType.value = type
        if (type != null) {
            hasAttachments.value = true
        }
    }

    /** Selecting the active type again removes the attachment filter entirely. */
    fun toggleAttachmentType(type: AttachmentType) {
        if (attachmentType.value == type) {
            attachmentType.value = null
            hasAttachments.value = false
        } else {
            attachmentType.value = type
            hasAttachments.value = true
        }
    }

    fun setHasReminders(enabled: Boolean) {
        hasReminders.value = enabled
    }

    fun setCreatedDateRange(start: Long?, end: Long?) {
        createdAfter.value = start
        createdBefore.value = end
    }

    fun setUpdatedDateRange(start: Long?, end: Long?) {
        updatedAfter.value = start
        updatedBefore.value = end
    }

    fun clearAllAdvancedFilters() {
        selectedFolderId.value = null
        selectedTagIds.value = emptySet()
        onlyFavorites.value = false
        onlyPinned.value = false
        hasAttachments.value = false
        attachmentType.value = null
        hasReminders.value = false
        createdAfter.value = null
        createdBefore.value = null
        updatedAfter.value = null
        updatedBefore.value = null
    }

    /** Resets search and returns to All notes. */
    fun clearFilters() {
        searchQuery.value = ""
        currentFilter.value = NoteFilter.ALL
        clearAllAdvancedFilters()
    }

    fun setSortOrder(order: NoteSortOrder) {
        sortOrder.value = order
    }

    /** Section destinations clear folder/tag selection to avoid ambiguity. */
    fun setFilter(filter: NoteFilter) {
        currentFilter.value = filter
        clearAllAdvancedFilters()
    }

    /**
     * Section switch used by the advanced filter sheet. Unlike the drawer
     * destination action above, it keeps the user's filters so they can combine
     * (for example) Archived + a date range + attachments.
     */
    fun setSectionFilter(filter: NoteFilter) {
        currentFilter.value = filter
    }

    /** Folder destinations show active notes in that folder. */
    fun selectFolder(folderId: String?) {
        currentFilter.value = NoteFilter.ALL
        selectedFolderId.value = folderId
        selectedTagIds.value = emptySet()
    }

    /** Tag destinations show active notes with that tag. */
    fun selectTag(tagId: String?) {
        currentFilter.value = NoteFilter.ALL
        selectedTagIds.value = if (tagId != null) setOf(tagId) else emptySet()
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
        if (id in selectedTagIds.value) selectedTagIds.value = selectedTagIds.value - id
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
        private const val SEARCH_DEBOUNCE_MILLIS = 250L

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
