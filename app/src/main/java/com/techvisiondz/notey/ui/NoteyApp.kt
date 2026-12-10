package com.techvisiondz.notey.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techvisiondz.notey.di.AppContainer
import com.techvisiondz.notey.ui.components.NoteyBackdrop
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
import com.techvisiondz.notey.feature.settings.AboutScreen
import com.techvisiondz.notey.feature.settings.NotificationsScreen
import com.techvisiondz.notey.feature.settings.PermissionsScreen
import com.techvisiondz.notey.feature.settings.PrivacyPolicyScreen
import com.techvisiondz.notey.feature.settings.SettingsScreen

enum class NoteyScreen {
    HOME,
    CALENDAR,
    DASHBOARD,
    BACKUP,
    SETTINGS,
    ABOUT,
    PRIVACY,
    PERMISSIONS,
    NOTIFICATIONS
}

/** Immutable description of what fills the window, used for transitions. */
private data class NoteyDestination(
    val screen: NoteyScreen,
    val editorOpen: Boolean
)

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

    val destination = if (isEditorOpen) {
        NoteyDestination(screen = currentScreen, editorOpen = true)
    } else {
        NoteyDestination(screen = currentScreen, editorOpen = false)
    }
    // Horizontal slides follow the reading direction so RTL transitions feel
    // identical to LTR ones.
    val rtlFactor = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    BackHandler(enabled = !isEditorOpen && currentScreen != NoteyScreen.HOME) {
        currentScreen = when (currentScreen) {
            NoteyScreen.ABOUT,
            NoteyScreen.PRIVACY,
            NoteyScreen.PERMISSIONS,
            NoteyScreen.NOTIFICATIONS -> NoteyScreen.SETTINGS

            else -> NoteyScreen.HOME
        }
    }

    NoteyBackdrop {
    AnimatedContent(
        targetState = destination,
        transitionSpec = {
            val enteringEditor = targetState.editorOpen && !initialState.editorOpen
            val leavingEditor = !targetState.editorOpen && initialState.editorOpen
            when {
                enteringEditor -> {
                    (slideInHorizontally(tween(320)) { rtlFactor * it / 5 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(320)) { -rtlFactor * it / 14 } + fadeOut(tween(180)))
                }

                leavingEditor -> {
                    (slideInHorizontally(tween(300)) { -rtlFactor * it / 14 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(300)) { rtlFactor * it / 5 } + fadeOut(tween(180)))
                }

                else -> {
                    val forward = targetState.screen.ordinal > initialState.screen.ordinal
                    val direction = if (forward) 1 else -1
                    (slideInHorizontally(tween(300)) { direction * rtlFactor * it / 8 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(300)) { -direction * rtlFactor * it / 12 } + fadeOut(tween(160)))
                }
            }.using(SizeTransform(clip = false))
        },
        label = "NoteyNavigation"
    ) { target ->
        if (target.editorOpen) {
            NoteEditorScreen(
                viewModel = editorViewModel,
                onClose = {
                    isEditorOpen = false
                    editingNoteId = null
                }
            )
        } else {
            when (target.screen) {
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
                    onOpenBackup = { currentScreen = NoteyScreen.BACKUP },
                    onOpenSettings = { currentScreen = NoteyScreen.SETTINGS }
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

                NoteyScreen.SETTINGS -> SettingsScreen(
                    userPreferences = container.userPreferences,
                    onOpenNotifications = { currentScreen = NoteyScreen.NOTIFICATIONS },
                    onOpenPermissions = { currentScreen = NoteyScreen.PERMISSIONS },
                    onOpenPrivacy = { currentScreen = NoteyScreen.PRIVACY },
                    onOpenAbout = { currentScreen = NoteyScreen.ABOUT },
                    onClose = { currentScreen = NoteyScreen.HOME }
                )

                NoteyScreen.ABOUT -> AboutScreen(
                    onClose = { currentScreen = NoteyScreen.SETTINGS }
                )

                NoteyScreen.PRIVACY -> PrivacyPolicyScreen(
                    onClose = { currentScreen = NoteyScreen.SETTINGS }
                )

                NoteyScreen.PERMISSIONS -> PermissionsScreen(
                    onClose = { currentScreen = NoteyScreen.SETTINGS }
                )

                NoteyScreen.NOTIFICATIONS -> NotificationsScreen(
                    onClose = { currentScreen = NoteyScreen.SETTINGS }
                )
            }
        }
    }
    }
}
