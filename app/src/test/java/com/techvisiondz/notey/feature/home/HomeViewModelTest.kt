package com.techvisiondz.notey.feature.home

import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.domain.model.Tag
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import com.techvisiondz.notey.domain.usecase.OrganizationUseCases
import com.techvisiondz.notey.testing.FakeNoteRepository
import com.techvisiondz.notey.testing.FakeOrganizationRepository
import com.techvisiondz.notey.testing.MainDispatcherRule
import com.techvisiondz.notey.testing.testNote
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `initial state is loading`() {
        val viewModel = HomeViewModel(
            NoteUseCases(FakeNoteRepository()),
            OrganizationUseCases(FakeOrganizationRepository())
        )

        assertTrue(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.notes.isEmpty())
        assertEquals(NoteFilter.ALL, viewModel.uiState.value.currentFilter)
    }

    @Test
    fun `notes from repository become visible`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "1", title = "One", updatedAt = 2_000L),
                testNote(id = "2", title = "Two", updatedAt = 1_000L)
            )
        )
        val viewModel = HomeViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf("1", "2"), viewModel.uiState.value.notes.map { it.id })
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `search query filters title and content case insensitively`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "title", title = "Kotlin Coroutines", content = "Flows"),
                testNote(id = "content", title = "Android", content = "Use KOTLIN"),
                testNote(id = "other", title = "Cooking", content = "Soup")
            )
        )
        val viewModel = HomeViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.updateSearchQuery("kotlin")
        advanceUntilIdle()

        assertEquals(
            setOf("title", "content"),
            viewModel.uiState.value.notes.map { it.id }.toSet()
        )
        assertEquals("kotlin", viewModel.uiState.value.searchQuery)

        viewModel.clearSearch()
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.notes.size)
    }

    @Test
    fun `filters select favorites archived and trash`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "active"),
                testNote(id = "favorite", isFavorite = true),
                testNote(id = "archived", isArchived = true),
                testNote(id = "trash", isDeleted = true)
            )
        )
        val viewModel = HomeViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.setFilter(NoteFilter.FAVORITES)
        advanceUntilIdle()
        assertEquals(listOf("favorite"), viewModel.uiState.value.notes.map { it.id })

        viewModel.setFilter(NoteFilter.ARCHIVED)
        advanceUntilIdle()
        assertEquals(listOf("archived"), viewModel.uiState.value.notes.map { it.id })

        viewModel.setFilter(NoteFilter.TRASH)
        advanceUntilIdle()
        assertEquals(listOf("trash"), viewModel.uiState.value.notes.map { it.id })
    }

    @Test
    fun `search is scoped to the selected filter`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "active", title = "Kotlin"),
                testNote(id = "favorite", title = "Kotlin", isFavorite = true),
                testNote(id = "trash", title = "Kotlin", isDeleted = true)
            )
        )
        val viewModel = HomeViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.setFilter(NoteFilter.FAVORITES)
        viewModel.updateSearchQuery("kotlin")
        advanceUntilIdle()

        assertEquals(listOf("favorite"), viewModel.uiState.value.notes.map { it.id })
    }

    @Test
    fun `moving note to trash updates reactive list`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(testNote(id = "1"), testNote(id = "2"))
        )
        val viewModel = HomeViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.moveToTrash("1")
        advanceUntilIdle()

        assertEquals(listOf("2"), viewModel.uiState.value.notes.map { it.id })
        assertTrue(repository.notes.first { it.id == "1" }.isDeleted)
    }

    @Test
    fun `restore and permanent delete update trash list`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "restore", isDeleted = true),
                testNote(id = "delete", isDeleted = true)
            )
        )
        val viewModel = HomeViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.setFilter(NoteFilter.TRASH)
        advanceUntilIdle()

        viewModel.restoreFromTrash("restore")
        advanceUntilIdle()
        assertEquals(listOf("delete"), viewModel.uiState.value.notes.map { it.id })

        viewModel.permanentlyDelete("delete")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.notes.isEmpty())
        assertTrue(repository.notes.any { it.id == "restore" && !it.isDeleted })
    }

    @Test
    fun `toggle actions update repository`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val note = testNote(id = "1")
        val repository = FakeNoteRepository(listOf(note))
        val viewModel = HomeViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.togglePin(note)
        viewModel.toggleFavorite(note)
        viewModel.toggleArchive(note)
        advanceUntilIdle()

        val stored = repository.notes.single()
        assertTrue(stored.isPinned)
        assertTrue(stored.isFavorite)
        assertTrue(stored.isArchived)
        assertTrue(viewModel.uiState.value.notes.isEmpty())
    }

    @Test
    fun `write failure is surfaced without retry`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(listOf(testNote(id = "1")))
        val viewModel = HomeViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        repository.failWrites = true

        viewModel.moveToTrash("1")
        advanceUntilIdle()

        assertEquals("Database write failed", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.canRetry)

        viewModel.dismissError()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `read failure can be retried`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(listOf(testNote(id = "1"))).apply {
            failReads = true
        }
        val viewModel = HomeViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        assertEquals("Database read failed", viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.canRetry)
        assertTrue(viewModel.uiState.value.notes.isEmpty())

        repository.failReads = false
        viewModel.retry()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.errorMessage)
        assertEquals(listOf("1"), viewModel.uiState.value.notes.map { it.id })
        assertFalse(viewModel.uiState.value.canRetry)
    }

    @Test
    fun `clear trash empties the trash section`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "trash-1", isDeleted = true),
                testNote(id = "trash-2", isDeleted = true)
            )
        )
        val viewModel = HomeViewModel(NoteUseCases(repository), OrganizationUseCases(FakeOrganizationRepository()))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.setFilter(NoteFilter.TRASH)
        advanceUntilIdle()

        viewModel.clearTrash()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notes.isEmpty())
        assertTrue(repository.notes.isEmpty())
    }

    @Test
    fun `folder and tag destinations are mutually exclusive`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "work-1", folderId = "work"),
                testNote(id = "work-2", folderId = "work"),
                testNote(id = "personal", folderId = "personal"),
                testNote(id = "unfiled")
            )
        )
        repository.noteTagIds["work-1"] = setOf("urgent")
        val viewModel = HomeViewModel(
            NoteUseCases(repository),
            OrganizationUseCases(FakeOrganizationRepository())
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.selectFolder("work")
        advanceUntilIdle()
        assertEquals(setOf("work-1", "work-2"), viewModel.uiState.value.notes.map { it.id }.toSet())
        assertEquals("work", viewModel.uiState.value.selectedFolderId)
        assertNull(viewModel.uiState.value.selectedTagId)

        viewModel.selectTag("urgent")
        advanceUntilIdle()
        assertEquals(listOf("work-1"), viewModel.uiState.value.notes.map { it.id })
        assertNull(viewModel.uiState.value.selectedFolderId)
        assertEquals("urgent", viewModel.uiState.value.selectedTagId)

        viewModel.selectFolder("work")
        viewModel.selectFolder(null)
        advanceUntilIdle()
        assertEquals(4, viewModel.uiState.value.notes.size)
        assertNull(viewModel.uiState.value.selectedFolderId)
        assertNull(viewModel.uiState.value.selectedTagId)
    }

    @Test
    fun `folders and tags can be created renamed and deleted`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val organization = FakeOrganizationRepository()
        val viewModel = HomeViewModel(NoteUseCases(FakeNoteRepository()), OrganizationUseCases(organization))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.createFolder("Work")
        viewModel.createTag("Urgent")
        advanceUntilIdle()

        val folder = viewModel.uiState.value.folders.single()
        val tag = viewModel.uiState.value.tags.single()
        assertEquals("Work", folder.name)
        assertEquals("Urgent", tag.name)

        viewModel.renameFolder(folder.id, "Projects")
        viewModel.renameTag(tag.id, "Important")
        advanceUntilIdle()
        assertEquals("Projects", viewModel.uiState.value.folders.single().name)
        assertEquals("Important", viewModel.uiState.value.tags.single().name)

        viewModel.selectFolder(folder.id)
        viewModel.selectTag(tag.id)
        viewModel.deleteFolder(folder.id)
        viewModel.deleteTag(tag.id)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.folders.isEmpty())
        assertTrue(viewModel.uiState.value.tags.isEmpty())
        assertNull(viewModel.uiState.value.selectedFolderId)
        assertNull(viewModel.uiState.value.selectedTagId)
    }

    @Test
    fun `duplicate folder and tag names are ignored`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val organization = FakeOrganizationRepository()
        val viewModel = HomeViewModel(NoteUseCases(FakeNoteRepository()), OrganizationUseCases(organization))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.createFolder("Work")
        viewModel.createFolder("work")
        viewModel.createTag("Urgent")
        viewModel.createTag("URGENT")
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.folders.size)
        assertEquals(1, viewModel.uiState.value.tags.size)
    }

    @Test
    fun `section selection clears folder and tag destinations`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(testNote(id = "work", folderId = "work", isFavorite = true))
        )
        repository.noteTagIds["work"] = setOf("urgent")
        val viewModel = HomeViewModel(
            NoteUseCases(repository),
            OrganizationUseCases(FakeOrganizationRepository())
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.selectTag("urgent")
        advanceUntilIdle()
        assertEquals("urgent", viewModel.uiState.value.selectedTagId)

        viewModel.setFilter(NoteFilter.FAVORITES)
        advanceUntilIdle()

        assertEquals(NoteFilter.FAVORITES, viewModel.uiState.value.currentFilter)
        assertNull(viewModel.uiState.value.selectedFolderId)
        assertNull(viewModel.uiState.value.selectedTagId)
        assertEquals(listOf("work"), viewModel.uiState.value.notes.map { it.id })
    }

    @Test
    fun `destination title reflects the active destination`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val folder = Folder(id = "work", name = "Work")
        val tag = Tag(id = "urgent", name = "Urgent")
        val organization = FakeOrganizationRepository(
            initialFolders = listOf(folder),
            initialTags = listOf(tag)
        )
        val viewModel = HomeViewModel(
            NoteUseCases(FakeNoteRepository(listOf(testNote(id = "1")))),
            OrganizationUseCases(organization)
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        assertEquals("All notes", viewModel.uiState.value.destinationTitle)

        viewModel.selectFolder(folder.id)
        advanceUntilIdle()
        assertEquals("Work", viewModel.uiState.value.destinationTitle)

        viewModel.selectTag(tag.id)
        advanceUntilIdle()
        assertEquals("Urgent", viewModel.uiState.value.destinationTitle)

        viewModel.setFilter(NoteFilter.TRASH)
        advanceUntilIdle()
        assertEquals("Trash", viewModel.uiState.value.destinationTitle)
    }

    @Test
    fun `all sort orders reorder the note list`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "beta", title = "Beta", createdAt = 2_000L, updatedAt = 1_000L),
                testNote(id = "alpha", title = "alpha", createdAt = 1_000L, updatedAt = 3_000L),
                testNote(id = "gamma", title = "Gamma", createdAt = 3_000L, updatedAt = 2_000L)
            )
        )
        val viewModel = HomeViewModel(
            NoteUseCases(repository),
            OrganizationUseCases(FakeOrganizationRepository())
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        assertEquals(NoteSortOrder.RECENTLY_MODIFIED, viewModel.uiState.value.sortOrder)
        assertEquals(listOf("alpha", "gamma", "beta"), viewModel.uiState.value.notes.map { it.id })

        viewModel.setSortOrder(NoteSortOrder.RECENTLY_CREATED)
        advanceUntilIdle()
        assertEquals(listOf("gamma", "beta", "alpha"), viewModel.uiState.value.notes.map { it.id })

        viewModel.setSortOrder(NoteSortOrder.TITLE_ASCENDING)
        advanceUntilIdle()
        assertEquals(listOf("alpha", "beta", "gamma"), viewModel.uiState.value.notes.map { it.id })

        viewModel.setSortOrder(NoteSortOrder.TITLE_DESCENDING)
        advanceUntilIdle()
        assertEquals(listOf("gamma", "beta", "alpha"), viewModel.uiState.value.notes.map { it.id })
    }

    @Test
    fun `pinned notes stay first in all notes and favorites`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "pinned", title = "Zulu", isPinned = true, isFavorite = true),
                testNote(id = "plain", title = "Alpha", isFavorite = true),
                testNote(id = "archived-pinned", title = "Zulu", isPinned = true, isArchived = true),
                testNote(id = "archived", title = "Alpha", isArchived = true)
            )
        )
        val viewModel = HomeViewModel(
            NoteUseCases(repository),
            OrganizationUseCases(FakeOrganizationRepository())
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.setSortOrder(NoteSortOrder.TITLE_ASCENDING)
        advanceUntilIdle()

        assertEquals(
            listOf("pinned", "plain"),
            viewModel.uiState.value.notes.map { it.id }
        )

        viewModel.setFilter(NoteFilter.FAVORITES)
        advanceUntilIdle()
        assertEquals(
            listOf("pinned", "plain"),
            viewModel.uiState.value.notes.map { it.id }
        )

        viewModel.setFilter(NoteFilter.ARCHIVED)
        advanceUntilIdle()
        assertEquals(
            listOf("archived", "archived-pinned"),
            viewModel.uiState.value.notes.map { it.id }
        )
    }

    @Test
    fun `search and sort combine with a folder destination`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "zebra", title = "Zebra note", folderId = "work"),
                testNote(id = "apple", title = "Apple note", folderId = "work"),
                testNote(id = "other", title = "Apple other", folderId = "work"),
                testNote(id = "unfiled", title = "Apple note")
            )
        )
        val viewModel = HomeViewModel(
            NoteUseCases(repository),
            OrganizationUseCases(FakeOrganizationRepository())
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.selectFolder("work")
        viewModel.updateSearchQuery("note")
        viewModel.setSortOrder(NoteSortOrder.TITLE_ASCENDING)
        advanceUntilIdle()

        assertEquals(listOf("apple", "zebra"), viewModel.uiState.value.notes.map { it.id })
    }

    @Test
    fun `clear filters resets search and destination`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "1", title = "Match", folderId = "work"),
                testNote(id = "2", title = "Other")
            )
        )
        repository.noteTagIds["1"] = setOf("urgent")
        val viewModel = HomeViewModel(
            NoteUseCases(repository),
            OrganizationUseCases(FakeOrganizationRepository())
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.selectFolder("work")
        viewModel.selectTag("urgent")
        viewModel.updateSearchQuery("match")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasActiveFilters)

        viewModel.clearFilters()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("", state.searchQuery)
        assertEquals(NoteFilter.ALL, state.currentFilter)
        assertNull(state.selectedFolderId)
        assertNull(state.selectedTagId)
        assertFalse(state.hasActiveFilters)
        assertEquals(2, state.notes.size)
    }
}
