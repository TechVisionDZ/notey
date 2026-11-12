package com.techvisiondz.notey.feature.editor

import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.model.Tag
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import com.techvisiondz.notey.domain.usecase.OrganizationUseCases
import com.techvisiondz.notey.testing.FakeNoteRepository
import com.techvisiondz.notey.testing.FakeOrganizationRepository
import com.techvisiondz.notey.testing.MainDispatcherRule
import com.techvisiondz.notey.testing.testNote
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoteEditorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `start with null prepares a blank new note`() {
        val viewModel = NoteEditorViewModel(
            NoteUseCases(FakeNoteRepository()),
            OrganizationUseCases(FakeOrganizationRepository())
        )

        viewModel.start(null)

        val state = viewModel.uiState.value
        assertNull(state.noteId)
        assertEquals("", state.title)
        assertEquals("", state.content)
        assertFalse(state.isLoading)
        assertFalse(state.hasChanges)
        assertFalse(state.canSave)
    }

    @Test
    fun `start loads an existing note`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val note = testNote(id = "1", title = "Existing", content = "Body")
        val viewModel = NoteEditorViewModel(
            NoteUseCases(FakeNoteRepository(listOf(note))),
            OrganizationUseCases(FakeOrganizationRepository())
        )

        viewModel.start("1")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("1", state.noteId)
        assertEquals("Existing", state.title)
        assertEquals("Body", state.content)
        assertFalse(state.isLoading)
        assertFalse(state.hasChanges)
        assertTrue(state.canSave)
    }

    @Test
    fun `editing existing note saves trimmed title and content`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(testNote(id = "1", title = "Old", content = "Old body"))
        )
        repository.now = 77_000L
        val viewModel = NoteEditorViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        viewModel.start("1")
        advanceUntilIdle()

        viewModel.onTitleChange("  Updated  ")
        viewModel.onContentChange("Updated body")
        assertTrue(viewModel.uiState.value.hasChanges)

        viewModel.save()
        advanceUntilIdle()

        val stored = repository.notes.single()
        assertEquals("Updated", stored.title)
        assertEquals("Updated body", stored.content)
        assertEquals(77_000L, stored.updatedAt)
        assertTrue(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isSaving)
    }

    @Test
    fun `creating a new note persists it and reports success`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository()
        val viewModel = NoteEditorViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        viewModel.start(null)

        viewModel.onTitleChange("New note")
        viewModel.onContentChange("Some content")
        assertTrue(viewModel.uiState.value.hasChanges)
        assertTrue(viewModel.uiState.value.canSave)

        viewModel.save()
        advanceUntilIdle()

        assertEquals(1, repository.notes.size)
        assertEquals("New note", repository.notes.single().title)
        assertEquals("Some content", repository.notes.single().content)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `blank note cannot be saved`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository()
        val viewModel = NoteEditorViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        viewModel.start(null)

        viewModel.save()
        advanceUntilIdle()

        assertEquals("A note needs a title or some content.", viewModel.uiState.value.errorMessage)
        assertTrue(repository.notes.isEmpty())
        assertFalse(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `missing note enters missing state`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val viewModel = NoteEditorViewModel(
            NoteUseCases(FakeNoteRepository()),
            OrganizationUseCases(FakeOrganizationRepository())
        )

        viewModel.start("missing")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isMissing)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("This note no longer exists.", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun `load failure is surfaced`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository().apply { failReads = true }
        val viewModel = NoteEditorViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))

        viewModel.start("1")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("Database read failed", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `save failure is surfaced and note is not reported saved`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository().apply { failWrites = true }
        val viewModel = NoteEditorViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        viewModel.start(null)
        viewModel.onTitleChange("Will fail")

        viewModel.save()
        advanceUntilIdle()

        assertEquals("Database write failed", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isSaving)
    }

    @Test
    fun `hasChanges clears when text is restored`() {
        val viewModel = NoteEditorViewModel(
            NoteUseCases(FakeNoteRepository()),
            OrganizationUseCases(FakeOrganizationRepository())
        )

        viewModel.start(null)
        viewModel.onTitleChange("Something")
        assertTrue(viewModel.uiState.value.hasChanges)

        viewModel.onTitleChange("")
        assertFalse(viewModel.uiState.value.hasChanges)
    }

    @Test
    fun `consume saved clears one-shot navigation flag`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val viewModel = NoteEditorViewModel(
            NoteUseCases(FakeNoteRepository()),
            OrganizationUseCases(FakeOrganizationRepository())
        )
        viewModel.start(null)
        viewModel.onTitleChange("Saved")
        viewModel.save()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isSaved)

        viewModel.consumeSaved()

        assertFalse(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `start loads the note folder and tags`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val folder = Folder(id = "work", name = "Work")
        val tag = Tag(id = "urgent", name = "Urgent")
        val note = testNote(id = "1", folderId = folder.id)
        val organization = FakeOrganizationRepository(
            initialFolders = listOf(folder),
            initialTags = listOf(tag)
        ).apply { assignTags("1", setOf(tag.id)) }
        val viewModel = NoteEditorViewModel(
            NoteUseCases(FakeNoteRepository(listOf(note))),
            OrganizationUseCases(organization)
        )

        viewModel.start("1")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(folder.id, state.folderId)
        assertEquals("Work", state.folderName)
        assertEquals(setOf(tag.id), state.selectedTagIds)
        assertEquals(listOf(tag), state.tags)
        assertFalse(state.hasChanges)
    }

    @Test
    fun `new note saves folder and multiple tags`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val folder = Folder(id = "work", name = "Work")
        val first = Tag(id = "urgent", name = "Urgent")
        val second = Tag(id = "idea", name = "Idea")
        val repository = FakeNoteRepository()
        val organization = FakeOrganizationRepository(
            initialFolders = listOf(folder),
            initialTags = listOf(first, second)
        )
        val viewModel = NoteEditorViewModel(
            NoteUseCases(repository),
            OrganizationUseCases(organization)
        )
        viewModel.start(null)
        advanceUntilIdle()

        viewModel.onTitleChange("Organized")
        viewModel.onFolderSelected(folder.id)
        viewModel.toggleTag(first.id)
        viewModel.toggleTag(second.id)
        assertTrue(viewModel.uiState.value.hasChanges)
        assertEquals(setOf(first.id, second.id), viewModel.uiState.value.selectedTagIds)

        viewModel.save()
        advanceUntilIdle()

        val saved = repository.notes.single()
        assertEquals(folder.id, organization.folderAssignments[saved.id])
        assertEquals(
            setOf(first.id, second.id),
            viewModel.uiState.value.selectedTagIds
        )
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `existing note can be moved and have tags removed`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val oldFolder = Folder(id = "old", name = "Old")
        val newFolder = Folder(id = "new", name = "New")
        val tag = Tag(id = "tag", name = "Tag")
        val repository = FakeNoteRepository(
            listOf(testNote(id = "1", title = "Note", folderId = oldFolder.id))
        )
        val organization = FakeOrganizationRepository(
            initialFolders = listOf(oldFolder, newFolder),
            initialTags = listOf(tag)
        ).apply { assignTags("1", setOf(tag.id)) }
        val viewModel = NoteEditorViewModel(
            NoteUseCases(repository),
            OrganizationUseCases(organization)
        )
        viewModel.start("1")
        advanceUntilIdle()

        viewModel.onFolderSelected(newFolder.id)
        viewModel.toggleTag(tag.id)
        viewModel.save()
        advanceUntilIdle()

        assertEquals(newFolder.id, organization.folderAssignments["1"])
        assertTrue(organization.observeTagsForNote("1").first().isEmpty())
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `formatting actions update content and mark changes`() {
        val viewModel = NoteEditorViewModel(
            NoteUseCases(FakeNoteRepository()),
            OrganizationUseCases(FakeOrganizationRepository())
        )
        viewModel.start(null)

        viewModel.onContentChange("Hello")
        viewModel.onSelectionChange(0, 5)
        viewModel.toggleBold()

        assertEquals("**Hello**", viewModel.uiState.value.content)
        assertTrue(viewModel.uiState.value.hasChanges)

        viewModel.toggleBulletList()
        assertEquals("- **Hello**", viewModel.uiState.value.content)
    }

    @Test
    fun `toggleChecklistItem flips checkbox in state`() {
        val viewModel = NoteEditorViewModel(
            NoteUseCases(FakeNoteRepository()),
            OrganizationUseCases(FakeOrganizationRepository())
        )
        viewModel.start(null)

        viewModel.onContentChange("- [ ] Buy milk")
        viewModel.toggleChecklistItem(0)

        assertEquals("- [x] Buy milk", viewModel.uiState.value.content)
    }

    @Test
    fun `insertInlineImage inserts markdown at cursor position`() {
        val viewModel = NoteEditorViewModel(
            NoteUseCases(FakeNoteRepository()),
            OrganizationUseCases(FakeOrganizationRepository())
        )
        viewModel.start(null)

        viewModel.onContentChange("Hello world")
        viewModel.onSelectionChange(6, 6)

        val attachment = com.techvisiondz.notey.domain.model.Attachment(
            noteId = "1",
            uri = "/path/to/image.png",
            name = "image.png",
            mimeType = "image/png",
            sizeBytes = 100L,
            type = com.techvisiondz.notey.domain.model.AttachmentType.IMAGE
        )

        viewModel.insertInlineImage(attachment)
        assertTrue(viewModel.uiState.value.content.contains("![image.png](attachment:${attachment.id})"))
    }
}
