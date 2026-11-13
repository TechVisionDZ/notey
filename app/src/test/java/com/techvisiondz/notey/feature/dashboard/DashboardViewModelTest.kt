package com.techvisiondz.notey.feature.dashboard

import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import com.techvisiondz.notey.testing.FakeNoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepository: FakeNoteRepository
    private lateinit var noteUseCases: NoteUseCases
    private val zoneId = ZoneId.of("UTC")

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeNoteRepository()
        noteUseCases = NoteUseCases(fakeRepository)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `dashboard calculates statistics correctly`() = runBlocking {
        val now = System.currentTimeMillis()
        val future = now + 3600_000L
        val past = now - 3600_000L

        fakeRepository.saveNote(
            Note(
                id = "active-1",
                title = "Active Note",
                createdAt = now,
                updatedAt = now,
                isFavorite = true
            )
        )
        fakeRepository.saveNote(
            Note(
                id = "archived-1",
                title = "Archived Note",
                createdAt = now,
                updatedAt = now,
                isArchived = true
            )
        )
        fakeRepository.saveNote(
            Note(
                id = "pending-rem",
                title = "Pending Reminder",
                createdAt = now,
                updatedAt = now,
                reminderTimestamp = future
            )
        )
        fakeRepository.saveNote(
            Note(
                id = "overdue-rem",
                title = "Overdue Reminder",
                createdAt = now,
                updatedAt = now,
                reminderTimestamp = past
            )
        )

        val viewModel = DashboardViewModel(noteUseCases, zoneId)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3, state.totalActiveNotes)
        assertEquals(1, state.favoriteNotesCount)
        assertEquals(1, state.archivedNotesCount)
        assertEquals(1, state.pendingRemindersCount)
        assertEquals(1, state.overdueRemindersCount)

        assertEquals(1, state.upcomingReminders.size)
        assertEquals("pending-rem", state.upcomingReminders[0].id)
    }
}
