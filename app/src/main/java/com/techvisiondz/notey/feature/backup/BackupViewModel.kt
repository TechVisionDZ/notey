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
    val successMessage: String? = null,
    val errorMessage: String? = null
)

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
                            successMessage = "Successfully exported backup (${manifest.noteCount} notes, ${manifest.folderCount} folders, ${manifest.tagCount} tags, ${manifest.attachmentCount} attachments)"
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Export failed: ${error.localizedMessage ?: "Unknown error"}"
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
                            errorMessage = "Invalid or corrupted backup file: ${error.localizedMessage ?: "Unknown error"}"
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
                            successMessage = "Successfully restored backup (${manifest.noteCount} notes restored via ${strategy.name.lowercase()})"
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingManifest = null,
                            pendingUri = null,
                            errorMessage = "Restore failed: ${error.localizedMessage ?: "Unknown error"}"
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
