package com.techvisiondz.notey.feature.editor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.techvisiondz.notey.domain.model.Attachment
import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.Tag
import com.techvisiondz.notey.domain.richtext.InlineStyle
import com.techvisiondz.notey.domain.richtext.RichText
import com.techvisiondz.notey.domain.richtext.RichTextEdit
import com.techvisiondz.notey.domain.richtext.RichTextSelection
import com.techvisiondz.notey.domain.usecase.AttachmentUseCases
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import com.techvisiondz.notey.domain.usecase.OrganizationUseCases
import com.techvisiondz.notey.ui.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class NoteEditorUiState(
    val noteId: String? = null,
    val title: String = "",
    val content: String = "",
    val contentSelection: RichTextSelection = RichTextSelection.Zero,
    val folderId: String? = null,
    val reminderTimestamp: Long? = null,
    val folders: List<Folder> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val selectedTagIds: Set<String> = emptySet(),
    val attachments: List<Attachment> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val hasChanges: Boolean = false,
    val isMissing: Boolean = false,
    val errorMessage: String? = null
) {
    val canSave: Boolean
        get() = !isLoading && !isSaving && !isMissing && (title.isNotBlank() || content.isNotBlank() || attachments.isNotEmpty())

    val folderName: String?
        get() = folders.firstOrNull { it.id == folderId }?.name
}

class NoteEditorViewModel(
    private val useCases: NoteUseCases,
    private val organizationUseCases: OrganizationUseCases,
    private val attachmentUseCases: AttachmentUseCases? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoteEditorUiState())
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    private var originalNote: Note? = null
    private var originalFolderId: String? = null
    private var originalTagIds: Set<String>? = null
    private var loadJob: Job? = null
    private var tagsJob: Job? = null
    private var attachmentsJob: Job? = null

    init {
        viewModelScope.launch {
            organizationUseCases.observeFolders()
                .catch { throwable -> reportError(throwable) }
                .collect { folders ->
                    _uiState.update { it.copy(folders = folders) }
                }
        }
        viewModelScope.launch {
            organizationUseCases.observeTags()
                .catch { throwable -> reportError(throwable) }
                .collect { tags ->
                    _uiState.update { it.copy(tags = tags) }
                }
        }
    }

    /**
     * Prepares the editor for [noteId], or for a new note when it is null.
     * Safe to call repeatedly when navigating between notes.
     */
    fun start(noteId: String?) {
        loadJob?.cancel()
        tagsJob?.cancel()
        attachmentsJob?.cancel()
        originalNote = null
        originalFolderId = null
        originalTagIds = null

        val current = _uiState.value
        if (noteId == null) {
            originalTagIds = emptySet()
            _uiState.value = NoteEditorUiState(
                folders = current.folders,
                tags = current.tags,
                attachments = emptyList()
            )
            return
        }

        _uiState.value = NoteEditorUiState(
            noteId = noteId,
            folders = current.folders,
            tags = current.tags,
            isLoading = true
        )
        loadJob = viewModelScope.launch {
            runCatching { useCases.getNote(noteId) }
                .onSuccess { note ->
                    val latest = _uiState.value
                    if (note == null) {
                        _uiState.value = NoteEditorUiState(
                            noteId = noteId,
                            folders = latest.folders,
                            tags = latest.tags,
                            isLoading = false,
                            isMissing = true,
                            errorMessage = "This note no longer exists."
                        )
                    } else {
                        originalNote = note
                        originalFolderId = note.folderId
                        _uiState.value = NoteEditorUiState(
                            noteId = note.id,
                            title = note.title,
                            content = note.content,
                            contentSelection = RichTextSelection.at(note.content.length),
                            folderId = note.folderId,
                            reminderTimestamp = note.reminderTimestamp,
                            folders = latest.folders,
                            tags = latest.tags,
                            isLoading = false
                        )
                        observeNoteTags(note.id)
                        observeNoteAttachments(note.id)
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

    fun setReminder(timestamp: Long?) {
        _uiState.update {
            it.copy(
                reminderTimestamp = timestamp,
                hasChanges = hasChanges(
                    title = it.title,
                    content = it.content,
                    folderId = it.folderId,
                    tagIds = it.selectedTagIds,
                    reminderTimestamp = timestamp
                )
            )
        }
    }

    private fun observeNoteAttachments(noteId: String) {
        attachmentsJob?.cancel()
        val uc = attachmentUseCases ?: return
        attachmentsJob = viewModelScope.launch {
            uc.observeAttachments(noteId)
                .catch { throwable -> reportError(throwable) }
                .collect { attachments ->
                    _uiState.update { it.copy(attachments = attachments) }
                }
        }
    }

    fun addAttachment(uri: Uri, type: AttachmentType) {
        val uc = attachmentUseCases ?: return
        viewModelScope.launch {
            var currentNoteId = _uiState.value.noteId
            if (currentNoteId == null) {
                currentNoteId = UUID.randomUUID().toString()
                val state = _uiState.value
                val placeholderNote = Note(
                    id = currentNoteId,
                    title = state.title,
                    content = state.content,
                    folderId = state.folderId,
                    reminderTimestamp = state.reminderTimestamp
                )
                originalNote = placeholderNote
                runCatching {
                    useCases.saveNote(placeholderNote)
                }
                _uiState.update { it.copy(noteId = currentNoteId) }
                observeNoteTags(currentNoteId)
                observeNoteAttachments(currentNoteId)
            }
            runCatching {
                uc.addAttachment(currentNoteId, uri, type)
            }.onFailure { throwable ->
                reportError(throwable)
            }
        }
    }

    fun deleteAttachment(attachmentId: String) {
        val uc = attachmentUseCases ?: return
        val state = _uiState.value
        val attachment = state.attachments.firstOrNull { it.id == attachmentId }
        val uri = attachment?.uri ?: ""
        val newContent = RichText.removeInlineImageReference(
            content = state.content,
            attachmentId = attachmentId,
            attachmentUri = uri,
            replacement = "[Deleted image: ${attachment?.name ?: "Image"}]"
        )
        if (newContent != state.content) {
            onContentChange(newContent)
        }
        viewModelScope.launch {
            runCatching {
                uc.deleteAttachment(attachmentId)
            }.onFailure { throwable ->
                reportError(throwable)
            }
        }
    }

    fun insertInlineImage(attachment: Attachment) {
        val state = _uiState.value
        val altText = attachment.name.ifBlank { "Image" }
        val imageMarkdown = "![${altText}](attachment:${attachment.id})\n"
        val start = state.contentSelection.normalizedStart.coerceIn(0, state.content.length)
        val before = state.content.substring(0, start)
        val after = state.content.substring(start)
        val newContent = before + imageMarkdown + after
        val newCaret = start + imageMarkdown.length
        updateContentAndSelection(newContent, RichTextSelection.at(newCaret))
    }

    fun onTitleChange(title: String) {
        _uiState.update {
            it.copy(
                title = title,
                hasChanges = hasChanges(
                    title = title,
                    content = it.content,
                    folderId = it.folderId,
                    tagIds = it.selectedTagIds
                )
            )
        }
    }

    fun onContentChange(content: String, cursorPosition: Int = content.length) {
        val currentState = _uiState.value
        val edit = RichText.handleListContinuation(currentState.content, content, cursorPosition)
        _uiState.update {
            it.copy(
                content = edit.text,
                contentSelection = edit.selection,
                hasChanges = hasChanges(
                    title = it.title,
                    content = edit.text,
                    folderId = it.folderId,
                    tagIds = it.selectedTagIds
                )
            )
        }
    }

    fun onSelectionChange(start: Int, end: Int) {
        _uiState.update {
            it.copy(contentSelection = RichTextSelection(start, end))
        }
    }

    fun toggleBold() {
        val state = _uiState.value
        val edit = RichText.toggleInline(state.content, state.contentSelection, InlineStyle.BOLD)
        updateContentAndSelection(edit.text, edit.selection)
    }

    fun toggleItalic() {
        val state = _uiState.value
        val edit = RichText.toggleInline(state.content, state.contentSelection, InlineStyle.ITALIC)
        updateContentAndSelection(edit.text, edit.selection)
    }

    fun toggleUnderline() {
        val state = _uiState.value
        val edit = RichText.toggleInline(state.content, state.contentSelection, InlineStyle.UNDERLINE)
        updateContentAndSelection(edit.text, edit.selection)
    }

    fun toggleBulletList() {
        val state = _uiState.value
        val edit = RichText.toggleBulletList(state.content, state.contentSelection)
        updateContentAndSelection(edit.text, edit.selection)
    }

    fun toggleNumberedList() {
        val state = _uiState.value
        val edit = RichText.toggleNumberedList(state.content, state.contentSelection)
        updateContentAndSelection(edit.text, edit.selection)
    }

    fun toggleChecklist() {
        val state = _uiState.value
        val edit = RichText.toggleChecklist(state.content, state.contentSelection)
        updateContentAndSelection(edit.text, edit.selection)
    }

    fun toggleChecklistItem(lineIndex: Int) {
        val state = _uiState.value
        val newContent = RichText.toggleChecklistItem(state.content, lineIndex)
        if (newContent != state.content) {
            onContentChange(newContent)
        }
    }

    private fun updateContentAndSelection(text: String, selection: RichTextSelection) {
        _uiState.update {
            it.copy(
                content = text,
                contentSelection = selection,
                hasChanges = hasChanges(
                    title = it.title,
                    content = text,
                    folderId = it.folderId,
                    tagIds = it.selectedTagIds
                )
            )
        }
    }

    fun onFolderSelected(folderId: String?) {
        _uiState.update {
            it.copy(
                folderId = folderId,
                hasChanges = hasChanges(
                    title = it.title,
                    content = it.content,
                    folderId = folderId,
                    tagIds = it.selectedTagIds
                )
            )
        }
    }

    fun toggleTag(tagId: String) {
        _uiState.update {
            val updated = if (tagId in it.selectedTagIds) {
                it.selectedTagIds - tagId
            } else {
                it.selectedTagIds + tagId
            }
            it.copy(
                selectedTagIds = updated,
                hasChanges = hasChanges(
                    title = it.title,
                    content = it.content,
                    folderId = it.folderId,
                    tagIds = updated
                )
            )
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading || state.isMissing) return

        if (state.title.isBlank() && state.content.isBlank() && state.attachments.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "A note needs a title or some content.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }

            val result = runCatching {
                val note = if (state.noteId == null) {
                    Note(
                        title = state.title.trim(),
                        content = state.content,
                        folderId = state.folderId,
                        reminderTimestamp = state.reminderTimestamp
                    )
                } else {
                    val orig = originalNote ?: useCases.getNote(state.noteId) ?: Note(id = state.noteId)
                    orig.copy(
                        title = state.title.trim(),
                        content = state.content,
                        folderId = state.folderId,
                        reminderTimestamp = state.reminderTimestamp
                    )
                }

                if (state.noteId == null) {
                    useCases.saveNote(note)
                    organizationUseCases.assignNoteFolder(note.id, state.folderId)
                    organizationUseCases.setNoteTags(note.id, state.selectedTagIds)
                } else {
                    useCases.updateNote(note)
                    organizationUseCases.assignNoteFolder(state.noteId, state.folderId)
                    organizationUseCases.setNoteTags(state.noteId, state.selectedTagIds)
                }
                true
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

    private fun observeNoteTags(noteId: String) {
        tagsJob?.cancel()
        tagsJob = viewModelScope.launch {
            organizationUseCases.observeNoteTags(noteId)
                .catch { throwable -> reportError(throwable) }
                .collect { tags ->
                    val tagIds = tags.map { it.id }.toSet()
                    if (originalTagIds == null) originalTagIds = tagIds
                    _uiState.update {
                        it.copy(
                            selectedTagIds = tagIds,
                            hasChanges = hasChanges(
                                title = it.title,
                                content = it.content,
                                folderId = it.folderId,
                                tagIds = tagIds
                            )
                        )
                    }
                }
        }
    }

    private fun hasChanges(
        title: String,
        content: String,
        folderId: String?,
        tagIds: Set<String>,
        reminderTimestamp: Long? = _uiState.value.reminderTimestamp
    ): Boolean {
        val original = originalNote
        return if (original == null) {
            title.isNotBlank() ||
                content.isNotBlank() ||
                folderId != null ||
                tagIds.isNotEmpty() ||
                reminderTimestamp != null ||
                _uiState.value.attachments.isNotEmpty()
        } else {
            title != original.title ||
                content != original.content ||
                folderId != originalFolderId ||
                reminderTimestamp != original.reminderTimestamp ||
                (originalTagIds != null && tagIds != originalTagIds)
        }
    }

    private fun reportError(throwable: Throwable) {
        _uiState.update { it.copy(errorMessage = throwable.toUserMessage()) }
    }

    companion object {
        fun factory(
            useCases: NoteUseCases,
            organizationUseCases: OrganizationUseCases,
            attachmentUseCases: AttachmentUseCases? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(NoteEditorViewModel::class.java))
                    return NoteEditorViewModel(useCases, organizationUseCases, attachmentUseCases) as T
                }
            }
    }
}
