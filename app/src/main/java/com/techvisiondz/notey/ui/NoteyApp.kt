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
import com.techvisiondz.notey.feature.editor.NoteEditorScreen
import com.techvisiondz.notey.feature.editor.NoteEditorViewModel
import com.techvisiondz.notey.feature.home.HomeScreen
import com.techvisiondz.notey.feature.home.HomeViewModel

/**
 * Root navigation for Phase 2.
 *
 * The app intentionally uses a tiny two-screen state machine instead of a
 * navigation dependency. This keeps the local-first build small while still
 * giving the editor proper system-back handling and ViewModel-scoped state.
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
    val homeViewModel: HomeViewModel = viewModel(factory = homeFactory)
    val editorViewModel: NoteEditorViewModel = viewModel(factory = editorFactory)
    val backupViewModel: BackupViewModel = viewModel(factory = backupFactory)

    var isEditorOpen by rememberSaveable { mutableStateOf(initialNoteId != null) }
    var isBackupOpen by rememberSaveable { mutableStateOf(false) }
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
    } else if (isBackupOpen) {
        BackupScreen(
            viewModel = backupViewModel,
            onClose = { isBackupOpen = false }
        )
    } else {
        HomeScreen(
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
            onOpenBackup = {
                isBackupOpen = true
            }
        )
    }
}
