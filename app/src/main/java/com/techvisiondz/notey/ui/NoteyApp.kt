package com.techvisiondz.notey.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techvisiondz.notey.di.AppContainer
import com.techvisiondz.notey.feature.backup.BackupScreen
import com.techvisiondz.notey.feature.backup.BackupViewModel
import com.techvisiondz.notey.feature.calendar.CalendarScreen
import com.techvisiondz.notey.feature.calendar.CalendarViewModel
import com.techvisiondz.notey.feature.dashboard.DashboardScreen
import com.techvisiondz.notey.feature.dashboard.DashboardViewModel
import com.techvisiondz.notey.feature.editor.NoteEditorScreen
import com.techvisiondz.notey.feature.editor.NoteEditorViewModel
import com.techvisiondz.notey.feature.home.HomeScreen
import com.techvisiondz.notey.feature.home.HomeViewModel

enum class NoteyScreen {
    HOME,
    CALENDAR,
    DASHBOARD,
    BACKUP
}

/**
 * Root navigation for Notey.
 */
@Composable
fun NoteyApp(container: AppContainer, initialNoteId: String? = null) {
    val homeFactory = remember(container) {
        HomeViewModel.factory(container.noteUseCases, container.organizationUseCases)
    }
    val editorFactory = remember(container) {
        NoteEditorViewModel.factory(
            container.noteUseCases,
            container.organizationUseCases,
            container.attachmentUseCases
        )
    }
    val backupFactory = remember(container) {
        BackupViewModel.factory(container.backupUseCases)
    }
    val calendarFactory = remember(container) {
        CalendarViewModel.factory(container.noteUseCases)
    }
    val dashboardFactory = remember(container) {
        DashboardViewModel.factory(container.noteUseCases)
    }

    val homeViewModel: HomeViewModel = viewModel(factory = homeFactory)
    val editorViewModel: NoteEditorViewModel = viewModel(factory = editorFactory)
    val backupViewModel: BackupViewModel = viewModel(factory = backupFactory)
    val calendarViewModel: CalendarViewModel = viewModel(factory = calendarFactory)
    val dashboardViewModel: DashboardViewModel = viewModel(factory = dashboardFactory)

    var currentScreen by rememberSaveable { mutableStateOf(NoteyScreen.HOME) }
    var isEditorOpen by rememberSaveable { mutableStateOf(initialNoteId != null) }
    var editingNoteId by rememberSaveable { mutableStateOf<String?>(initialNoteId) }

    // Rehydrate the editor after process recreation without clobbering an
    // existing editor ViewModel during a configuration change.
    LaunchedEffect(initialNoteId) {
        if (initialNoteId != null) {
            editingNoteId = initialNoteId
            editorViewModel.start(initialNoteId)
            isEditorOpen = true
        } else if (isEditorOpen && editorViewModel.uiState.value.noteId != editingNoteId) {
            editorViewModel.start(editingNoteId)
        }
    }

    if (isEditorOpen) {
        NoteEditorScreen(
            viewModel = editorViewModel,
            onClose = {
                isEditorOpen = false
                editingNoteId = null
            }
        )
    } else {
        when (currentScreen) {
            NoteyScreen.HOME -> HomeScreen(
                viewModel = homeViewModel,
                onCreateNote = {
                    editingNoteId = null
                    editorViewModel.start(noteId = null)
                    isEditorOpen = true
                },
                onOpenNote = { noteId ->
                    editingNoteId = noteId
                    editorViewModel.start(noteId)
                    isEditorOpen = true
                },
                onOpenCalendar = { currentScreen = NoteyScreen.CALENDAR },
                onOpenDashboard = { currentScreen = NoteyScreen.DASHBOARD },
                onOpenBackup = { currentScreen = NoteyScreen.BACKUP }
            )
            NoteyScreen.CALENDAR -> CalendarScreen(
                viewModel = calendarViewModel,
                onOpenNote = { noteId ->
                    editingNoteId = noteId
                    editorViewModel.start(noteId)
                    isEditorOpen = true
                },
                onClose = { currentScreen = NoteyScreen.HOME }
            )
            NoteyScreen.DASHBOARD -> DashboardScreen(
                viewModel = dashboardViewModel,
                onOpenNote = { noteId ->
                    editingNoteId = noteId
                    editorViewModel.start(noteId)
                    isEditorOpen = true
                },
                onClose = { currentScreen = NoteyScreen.HOME }
            )
            NoteyScreen.BACKUP -> BackupScreen(
                viewModel = backupViewModel,
                onClose = { currentScreen = NoteyScreen.HOME }
            )
        }
    }
}
