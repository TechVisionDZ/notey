package com.techvisiondz.notey.feature.dashboard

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
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DayActivity(
    val dateLabel: String,
    val count: Int
)

data class DashboardUiState(
    val totalActiveNotes: Int = 0,
    val notesCreatedToday: Int = 0,
    val notesCreatedThisWeek: Int = 0,
    val favoriteNotesCount: Int = 0,
    val archivedNotesCount: Int = 0,
    val pendingRemindersCount: Int = 0,
    val overdueRemindersCount: Int = 0,
    val upcomingReminders: List<Note> = emptyList(),
    val creationActivity7Days: List<DayActivity> = emptyList(),
    val isLoading: Boolean = false
)

class DashboardViewModel(
    private val noteUseCases: NoteUseCases,
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            noteUseCases.observeAllNonTrashedNotes().collect { notes ->
                calculateStats(notes)
            }
        }
    }

    private fun calculateStats(notes: List<Note>) {
        val now = System.currentTimeMillis()
        val todayDate = LocalDate.now(zoneId)
        val firstDayOfWeek = java.time.temporal.WeekFields.of(Locale.getDefault()).firstDayOfWeek
        var startOfWeekDate = todayDate
        while (startOfWeekDate.dayOfWeek != firstDayOfWeek) {
            startOfWeekDate = startOfWeekDate.minusDays(1)
        }

        var activeCount = 0
        var todayCount = 0
        var weekCount = 0
        var favCount = 0
        var archCount = 0
        var pendingCount = 0
        var overdueCount = 0

        val upcoming = mutableListOf<Note>()
        val activityCountsMap = LinkedHashMap<LocalDate, Int>()

        for (i in 6 downTo 0) {
            val day = todayDate.minusDays(i.toLong())
            activityCountsMap[day] = 0
        }

        notes.forEach { note ->
            val createdDate = Instant.ofEpochMilli(note.createdAt).atZone(zoneId).toLocalDate()

            if (!note.isArchived) {
                activeCount++
                if (createdDate == todayDate) {
                    todayCount++
                }
                if (!createdDate.isBefore(startOfWeekDate)) {
                    weekCount++
                }
                if (note.isFavorite) {
                    favCount++
                }
            } else {
                archCount++
            }

            if (createdDate in activityCountsMap) {
                activityCountsMap[createdDate] = (activityCountsMap[createdDate] ?: 0) + 1
            }

            if (!note.isArchived && note.reminderTimestamp != null) {
                val remTime = note.reminderTimestamp
                if (remTime > now) {
                    pendingCount++
                    upcoming.add(note)
                } else {
                    overdueCount++
                }
            }
        }

        val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
        val activityList = activityCountsMap.entries.map { (date, count) ->
            DayActivity(
                dateLabel = date.format(dayFormatter),
                count = count
            )
        }

        val sortedUpcoming = upcoming.sortedBy { it.reminderTimestamp ?: 0L }

        _uiState.update {
            DashboardUiState(
                totalActiveNotes = activeCount,
                notesCreatedToday = todayCount,
                notesCreatedThisWeek = weekCount,
                favoriteNotesCount = favCount,
                archivedNotesCount = archCount,
                pendingRemindersCount = pendingCount,
                overdueRemindersCount = overdueCount,
                upcomingReminders = sortedUpcoming,
                creationActivity7Days = activityList,
                isLoading = false
            )
        }
    }

    companion object {
        fun factory(noteUseCases: NoteUseCases): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(noteUseCases) as T
                }
            }
    }
}
