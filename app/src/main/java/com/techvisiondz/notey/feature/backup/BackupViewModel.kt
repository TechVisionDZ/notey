package com.techvisiondz.notey.feature.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.techvisiondz.notey.domain.model.BackupManifest
import com.techvisiondz.notey.domain.model.RestoreStrategy
import com.techvisiondz.notey.domain.usecase.BackupUseCases
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.InputStream
import java.io.OutputStream

data class BackupUiState(
    val isLoading: Boolean = false,
    val pendingManifest: BackupManifest? = null,
    val pendingUri: Uri? = null,
    val showStrategyDialog: Boolean = false,
    val showReplaceConfirmDialog: Boolean = false,
    val successMessage: BackupMessage? = null,
    val errorMessage: BackupMessage? = null
)

/**
 * UI-ready description of a backup outcome. The ViewModel deliberately does not
 * format text: the screen turns these into localized strings, while the domain
 * layer stays independent of Android resources.
 */
sealed interface BackupMessage {
    data class ExportSuccess(
        val notes: Int,
        val folders: Int,
        val tags: Int,
        val attachments: Int
    ) : BackupMessage

    data class RestoreSuccess(val notes: Int) : BackupMessage
    data class ExportFailed(val detail: String?) : BackupMessage
    data class InvalidBackup(val detail: String?) : BackupMessage
    data class RestoreFailed(val detail: String?) : BackupMessage
}

class BackupViewModel(
    private val backupUseCases: BackupUseCases
) : ViewModel() {
    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun exportBackup(outputStream: OutputStream) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            backupUseCases.exportBackup(outputStream)
                .onSuccess { manifest ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            successMessage = BackupMessage.ExportSuccess(
                                notes = manifest.noteCount,
                                folders = manifest.folderCount,
                                tags = manifest.tagCount,
                                attachments = manifest.attachmentCount
                            )
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = BackupMessage.ExportFailed(error.localizedMessage)
                        )
                    }
                }
        }
    }

    fun inspectBackup(inputStream: InputStream, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            backupUseCases.inspectBackup(inputStream)
                .onSuccess { manifest ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingManifest = manifest,
                            pendingUri = uri,
                            showStrategyDialog = true
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = BackupMessage.InvalidBackup(error.localizedMessage)
                        )
                    }
                }
        }
    }

    fun restoreBackup(inputStream: InputStream, strategy: RestoreStrategy) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    showStrategyDialog = false,
                    showReplaceConfirmDialog = false,
                    errorMessage = null,
                    successMessage = null
                )
            }
            backupUseCases.restoreBackup(inputStream, strategy)
                .onSuccess { manifest ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingManifest = null,
                            pendingUri = null,
                            successMessage = BackupMessage.RestoreSuccess(manifest.noteCount)
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingManifest = null,
                            pendingUri = null,
                            errorMessage = BackupMessage.RestoreFailed(error.localizedMessage)
                        )
                    }
                }
        }
    }

    fun dismissDialogs() {
        _uiState.update {
            it.copy(
                showStrategyDialog = false,
                showReplaceConfirmDialog = false,
                pendingManifest = null,
                pendingUri = null
            )
        }
    }

    fun requestReplaceConfirmation() {
        _uiState.update {
            it.copy(
                showStrategyDialog = false,
                showReplaceConfirmDialog = true
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(successMessage = null, errorMessage = null) }
    }

    companion object {
        fun factory(backupUseCases: BackupUseCases): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BackupViewModel(backupUseCases) as T
                }
            }
    }
}
