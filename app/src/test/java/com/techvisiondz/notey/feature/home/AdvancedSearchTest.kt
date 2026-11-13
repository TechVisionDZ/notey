package com.techvisiondz.notey.feature.home

import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import com.techvisiondz.notey.domain.usecase.OrganizationUseCases
import com.techvisiondz.notey.testing.FakeNoteRepository
import com.techvisiondz.notey.testing.FakeOrganizationRepository
import com.techvisiondz.notey.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
class AdvancedSearchTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun TestScope.startCollecting(viewModel: HomeViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
    }

    private fun viewModel(
        notes: FakeNoteRepository,
        organization: FakeOrganizationRepository = FakeOrganizationRepository()
    ) = HomeViewModel(NoteUseCases(notes), OrganizationUseCases(organization))

    @Test
    fun `search matches title and content case-insensitively and partially`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val notes = FakeNoteRepository().apply {
            saveNote(Note(id = "n1", title = "Shopping List", content = "Milk and eggs"))
            saveNote(Note(id = "n2", title = "Meeting Notes", content = "Discuss budget"))
        }
        val vm = viewModel(notes)
        startCollecting(vm)
        advanceUntilIdle()

        vm.updateSearchQuery("SHOPP")
        advanceUntilIdle()
        assertEquals(listOf("n1"), vm.uiState.value.notes.map { it.id })

        vm.updateSearchQuery("budget")
        advanceUntilIdle()
        assertEquals(listOf("n2"), vm.uiState.value.notes.map { it.id })

        vm.updateSearchQuery("nothing-matches")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.notes.isEmpty())
    }

    @Test
    fun `arabic and algerian darija search folds common letter variants`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val notes = FakeNoteRepository().apply {
            saveNote(
                Note(
                    id = "a1",
                    title = "ملاحظات السفر",
                    content = "واش راك لاباس الحمد لله"
                )
            )
            saveNote(
                Note(
                    id = "a2",
                    title = "قائمة التسوق",
                    content = "أحمد يشري حليب و خبز"
                )
            )
        }
        val vm = viewModel(notes)
        startCollecting(vm)
        advanceUntilIdle()

        vm.updateSearchQuery("لابا")
        advanceUntilIdle()
        assertEquals(listOf("a1"), vm.uiState.value.notes.map { it.id })

        // Query without hamza must still match content written with hamza.
        vm.updateSearchQuery("احمد")
        advanceUntilIdle()
        assertEquals(listOf("a2"), vm.uiState.value.notes.map { it.id })
    }

    @Test
    fun `markdown content matches plain terms without typing syntax`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val notes = FakeNoteRepository().apply {
            saveNote(
                Note(
                    id = "m1",
                    title = "Markdown Note",
                    content = "This is **bold** text and *italic* idea\n- [ ] task one"
                )
            )
        }
        val vm = viewModel(notes)
        startCollecting(vm)
        advanceUntilIdle()

        // Both terms appear in the rendered text; the ** markers sit between them.
        vm.updateSearchQuery("bold text")
        advanceUntilIdle()
        assertEquals(listOf("m1"), vm.uiState.value.notes.map { it.id })

        vm.updateSearchQuery("task one")
        advanceUntilIdle()
        assertEquals(listOf("m1"), vm.uiState.value.notes.map { it.id })
    }

    @Test
    fun `search matches folder and tag names`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val notes = FakeNoteRepository().apply {
            saveNote(Note(id = "f1", title = "Groceries", folderId = "work"))
            saveNote(Note(id = "f2", title = "Ideas", folderId = "personal"))
        }
        notes.folderNames["work"] = "Work Projects"
        notes.noteTagIds["f2"] = setOf("urgent")
        notes.tagNames["urgent"] = "Urgent"

        val vm = viewModel(notes)
        startCollecting(vm)
        advanceUntilIdle()

        vm.updateSearchQuery("projects")
        advanceUntilIdle()
        assertEquals(listOf("f1"), vm.uiState.value.notes.map { it.id })

        vm.updateSearchQuery("urgent")
        advanceUntilIdle()
        assertEquals(listOf("f2"), vm.uiState.value.notes.map { it.id })
    }

    @Test
    fun `combining advanced filters restricts results`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val now = 10_000L
        val notes = FakeNoteRepository().apply {
            saveNote(
                Note(
                    id = "match",
                    title = "Target Note",
                    content = "Content",
                    createdAt = 2_000L,
                    updatedAt = 3_000L,
                    isFavorite = true,
                    isPinned = true,
                    folderId = "work",
                    reminderTimestamp = now + 100_000L
                )
            )
            saveNote(
                Note(
                    id = "wrong-folder",
                    title = "Target Note",
                    content = "Content",
                    isFavorite = true,
                    isPinned = true,
                    folderId = "personal"
                )
            )
            saveNote(
                Note(
                    id = "not-favorite",
                    title = "Target Note",
                    content = "Content",
                    isPinned = true,
                    folderId = "work"
                )
            )
        }
        notes.noteTagIds["match"] = setOf("urgent")
        notes.noteAttachmentTypes["match"] = setOf(AttachmentType.IMAGE)

        val vm = viewModel(notes)
        startCollecting(vm)
        advanceUntilIdle()

        vm.setFolderFilter("work")
        vm.toggleTagFilter("urgent")
        vm.setOnlyFavorites(true)
        vm.setOnlyPinned(true)
        vm.setHasAttachments(true)
        vm.setHasReminders(true)
        vm.setCreatedDateRange(1_000L, 5_000L)
        vm.setUpdatedDateRange(1_000L, 5_000L)
        advanceUntilIdle()

        assertEquals(listOf("match"), vm.uiState.value.notes.map { it.id })
        assertEquals(8, vm.uiState.value.activeFilterCount)
    }

    @Test
    fun `attachment filters distinguish images and pdfs`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val notes = FakeNoteRepository().apply {
            saveNote(Note(id = "image", title = "Photo note"))
            saveNote(Note(id = "pdf", title = "Document note"))
            saveNote(Note(id = "none", title = "Plain note"))
        }
        notes.noteAttachmentTypes["image"] = setOf(AttachmentType.IMAGE)
        notes.noteAttachmentTypes["pdf"] = setOf(AttachmentType.PDF)

        val vm = viewModel(notes)
        startCollecting(vm)
        advanceUntilIdle()

        vm.setHasAttachments(true)
        advanceUntilIdle()
        assertEquals(setOf("image", "pdf"), vm.uiState.value.notes.map { it.id }.toSet())

        vm.toggleAttachmentType(AttachmentType.IMAGE)
        advanceUntilIdle()
        assertEquals(listOf("image"), vm.uiState.value.notes.map { it.id })

        vm.toggleAttachmentType(AttachmentType.PDF)
        advanceUntilIdle()
        assertEquals(listOf("pdf"), vm.uiState.value.notes.map { it.id })

        vm.toggleAttachmentType(AttachmentType.PDF)
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.notes.size)
    }

    @Test
    fun `archived and trashed notes stay out of ordinary search`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val notes = FakeNoteRepository().apply {
            saveNote(Note(id = "active", title = "Kotlin active"))
            saveNote(Note(id = "archived", title = "Kotlin archived", isArchived = true))
            saveNote(Note(id = "trash", title = "Kotlin trash", isDeleted = true))
        }
        val vm = viewModel(notes)
        startCollecting(vm)
        advanceUntilIdle()

        vm.updateSearchQuery("kotlin")
        advanceUntilIdle()
        assertEquals(listOf("active"), vm.uiState.value.notes.map { it.id })

        vm.setFilter(NoteFilter.ARCHIVED)
        advanceUntilIdle()
        assertEquals(listOf("archived"), vm.uiState.value.notes.map { it.id })

        vm.setFilter(NoteFilter.TRASH)
        advanceUntilIdle()
        assertEquals(listOf("trash"), vm.uiState.value.notes.map { it.id })
    }

    @Test
    fun `date ranges filter creation and modification timestamps`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val notes = FakeNoteRepository().apply {
            saveNote(Note(id = "old", createdAt = 1_000L, updatedAt = 1_000L))
            saveNote(Note(id = "middle", createdAt = 3_000L, updatedAt = 7_000L))
            saveNote(Note(id = "new", createdAt = 9_000L, updatedAt = 9_000L))
        }
        val vm = viewModel(notes)
        startCollecting(vm)
        advanceUntilIdle()

        vm.setCreatedDateRange(2_000L, 9_500L)
        advanceUntilIdle()
        assertEquals(setOf("middle", "new"), vm.uiState.value.notes.map { it.id }.toSet())

        vm.setUpdatedDateRange(6_000L, 9_500L)
        advanceUntilIdle()
        assertEquals(setOf("middle", "new"), vm.uiState.value.notes.map { it.id }.toSet())

        vm.setUpdatedDateRange(9_000L, 9_500L)
        advanceUntilIdle()
        assertEquals(listOf("new"), vm.uiState.value.notes.map { it.id })
    }

    @Test
    fun `new sorting options reorder with search and filters active`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val notes = FakeNoteRepository().apply {
            saveNote(
                Note(
                    id = "beta",
                    title = "Beta",
                    createdAt = 2_000L,
                    updatedAt = 1_000L,
                    isPinned = true
                )
            )
            saveNote(
                Note(
                    id = "alpha",
                    title = "Alpha",
                    createdAt = 1_000L,
                    updatedAt = 3_000L,
                    reminderTimestamp = 5_000L
                )
            )
            saveNote(
                Note(
                    id = "gamma",
                    title = "Gamma",
                    createdAt = 3_000L,
                    updatedAt = 2_000L
                )
            )
        }
        val vm = viewModel(notes)
        startCollecting(vm)
        advanceUntilIdle()

        vm.setSortOrder(NoteSortOrder.OLDEST_MODIFIED)
        advanceUntilIdle()
        assertEquals(listOf("beta", "gamma", "alpha"), vm.uiState.value.notes.map { it.id })

        vm.setSortOrder(NoteSortOrder.OLDEST_CREATED)
        advanceUntilIdle()
        assertEquals(listOf("beta", "alpha", "gamma"), vm.uiState.value.notes.map { it.id })

        vm.setSortOrder(NoteSortOrder.PINNED_FIRST)
        advanceUntilIdle()
        assertEquals("beta", vm.uiState.value.notes.first().id)

        vm.setSortOrder(NoteSortOrder.REMINDERS_FIRST)
        advanceUntilIdle()
        assertEquals("alpha", vm.uiState.value.notes.first().id)

        vm.updateSearchQuery("a")
        vm.setOnlyFavorites(false)
        vm.setSortOrder(NoteSortOrder.TITLE_ASCENDING)
        advanceUntilIdle()
        assertEquals(listOf("beta", "alpha", "gamma"), vm.uiState.value.notes.map { it.id })
    }

    @Test
    fun `filter sheet section switch combines with advanced filters`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val notes = FakeNoteRepository().apply {
            saveNote(Note(id = "archived-favorite", title = "Kotlin", isArchived = true, isFavorite = true))
            saveNote(Note(id = "archived-plain", title = "Kotlin", isArchived = true))
            saveNote(Note(id = "active", title = "Kotlin", isFavorite = true))
        }
        val vm = viewModel(notes)
        startCollecting(vm)
        advanceUntilIdle()

        vm.updateSearchQuery("kotlin")
        vm.setOnlyFavorites(true)
        vm.setSectionFilter(NoteFilter.ARCHIVED)
        advanceUntilIdle()

        assertEquals(NoteFilter.ARCHIVED, vm.uiState.value.currentFilter)
        assertTrue(vm.uiState.value.onlyFavorites)
        assertEquals(listOf("archived-favorite"), vm.uiState.value.notes.map { it.id })
    }

    @Test
    fun `empty results and clear actions behave predictably`() = runTest(
        mainDispatcherRule.dispatcher.scheduler
    ) {
        val notes = FakeNoteRepository().apply {
            saveNote(Note(id = "n1", title = "One"))
        }
        val vm = viewModel(notes)
        startCollecting(vm)
        advanceUntilIdle()

        vm.updateSearchQuery("missing")
        vm.setOnlyFavorites(true)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.notes.isEmpty())
        assertEquals("missing", vm.uiState.value.searchQuery)

        vm.clearSearch()
        vm.setOnlyFavorites(false)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.hasActiveFilters)
        assertEquals(1, vm.uiState.value.notes.size)

        vm.updateSearchQuery("one")
        vm.setOnlyFavorites(true)
        vm.setSortOrder(NoteSortOrder.TITLE_DESCENDING)
        advanceUntilIdle()
        assertEquals("one", vm.uiState.value.searchQuery)
        assertEquals(NoteSortOrder.TITLE_DESCENDING, vm.uiState.value.sortOrder)

        // Clearing advanced filters keeps the search term, which is what the
        // filter sheet's "Clear All" action does.
        vm.clearAllAdvancedFilters()
        advanceUntilIdle()
        assertEquals("one", vm.uiState.value.searchQuery)
        assertEquals(0, vm.uiState.value.activeFilterCount)
        assertEquals(listOf("n1"), vm.uiState.value.notes.map { it.id })

        vm.clearFilters()
        advanceUntilIdle()
        assertEquals("", vm.uiState.value.searchQuery)
        assertNull(vm.uiState.value.selectedFolderId)
        assertTrue(vm.uiState.value.selectedTagIds.isEmpty())
    }
}
