package com.techvisiondz.notey.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class CalendarUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val noteDates: Set<LocalDate> = emptySet(),
    val reminderDates: Set<LocalDate> = emptySet(),
    val notesForSelectedDate: List<Note> = emptyList(),
    val remindersForSelectedDate: List<Note> = emptyList(),
    val isLoading: Boolean = false
)

class CalendarViewModel(
    private val noteUseCases: NoteUseCases,
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var allNotes: List<Note> = emptyList()

    init {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            noteUseCases.observeAllNonTrashedNotes().collect { notes ->
                allNotes = notes
                recalculate()
            }
        }
    }

    fun selectMonth(yearMonth: YearMonth) {
        _uiState.update { it.copy(selectedMonth = yearMonth) }
    }

    fun previousMonth() {
        _uiState.update { it.copy(selectedMonth = it.selectedMonth.minusMonths(1)) }
    }

    fun nextMonth() {
        _uiState.update { it.copy(selectedMonth = it.selectedMonth.plusMonths(1)) }
    }

    fun goToToday() {
        val today = LocalDate.now(zoneId)
        _uiState.update {
            it.copy(
                selectedMonth = YearMonth.from(today),
                selectedDate = today
            )
        }
        recalculate()
    }

    fun selectDate(date: LocalDate) {
        _uiState.update { it.copy(selectedDate = date) }
        recalculate()
    }

    private fun recalculate() {
        val state = _uiState.value
        val noteDates = mutableSetOf<LocalDate>()
        val reminderDates = mutableSetOf<LocalDate>()

        val notesOnSelectedDate = mutableListOf<Note>()
        val remindersOnSelectedDate = mutableListOf<Note>()

        val selected = state.selectedDate

        allNotes.forEach { note ->
            val createdDate = Instant.ofEpochMilli(note.createdAt).atZone(zoneId).toLocalDate()
            val updatedDate = Instant.ofEpochMilli(note.updatedAt).atZone(zoneId).toLocalDate()

            noteDates.add(createdDate)
            noteDates.add(updatedDate)

            if (!note.isArchived && note.reminderTimestamp != null) {
                val remDate = Instant.ofEpochMilli(note.reminderTimestamp).atZone(zoneId).toLocalDate()
                reminderDates.add(remDate)

                if (remDate == selected) {
                    remindersOnSelectedDate.add(note)
                }
            }

            if (!note.isArchived && (createdDate == selected || updatedDate == selected)) {
                notesOnSelectedDate.add(note)
            }
        }

        _uiState.update {
            it.copy(
                isLoading = false,
                noteDates = noteDates,
                reminderDates = reminderDates,
                notesForSelectedDate = notesOnSelectedDate.distinctBy { n -> n.id },
                remindersForSelectedDate = remindersOnSelectedDate.sortedBy { n -> n.reminderTimestamp ?: 0L }
            )
        }
    }

    companion object {
        fun factory(noteUseCases: NoteUseCases): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CalendarViewModel(noteUseCases) as T
                }
            }
    }
}
