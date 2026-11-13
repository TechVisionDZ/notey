package com.techvisiondz.notey.feature.calendar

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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {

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
    fun `calendar groups notes and reminders on correct dates`() = runBlocking {
        val targetDate = LocalDate.of(2025, 10, 24)
        val timestamp = targetDate.atStartOfDay(zoneId).toInstant().toEpochMilli() + 3600_000L

        val note = Note(
            id = "note-cal-1",
            title = "Calendar Note",
            content = "Details",
            createdAt = timestamp,
            updatedAt = timestamp,
            reminderTimestamp = timestamp
        )
        fakeRepository.saveNote(note)

        val viewModel = CalendarViewModel(noteUseCases, zoneId)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.selectDate(targetDate)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(targetDate in state.noteDates)
        assertTrue(targetDate in state.reminderDates)

        assertEquals(1, state.notesForSelectedDate.size)
        assertEquals("note-cal-1", state.notesForSelectedDate[0].id)

        assertEquals(1, state.remindersForSelectedDate.size)
        assertEquals("note-cal-1", state.remindersForSelectedDate[0].id)
    }

    @Test
    fun `month navigation updates selected month`() = runBlocking {
        val viewModel = CalendarViewModel(noteUseCases, zoneId)
        val initialMonth = viewModel.uiState.value.selectedMonth

        viewModel.nextMonth()
        assertEquals(initialMonth.plusMonths(1), viewModel.uiState.value.selectedMonth)

        viewModel.previousMonth()
        assertEquals(initialMonth, viewModel.uiState.value.selectedMonth)
    }

    @Test
    fun `archived and trashed notes are excluded appropriately`() = runBlocking {
        val date = LocalDate.of(2025, 10, 24)
        val timestamp = date.atStartOfDay(zoneId).toInstant().toEpochMilli() + 3600_000L

        val archived = Note(
            id = "archived-1",
            title = "Archived Note",
            createdAt = timestamp,
            updatedAt = timestamp,
            isArchived = true,
            reminderTimestamp = timestamp
        )
        fakeRepository.saveNote(archived)

        val viewModel = CalendarViewModel(noteUseCases, zoneId)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.selectDate(date)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.notesForSelectedDate.isEmpty())
        assertTrue(state.remindersForSelectedDate.isEmpty())
    }
}
