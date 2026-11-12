package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.repository.OrganizationRepository
import kotlinx.coroutines.flow.Flow

class ObserveFoldersUseCase(
    private val repository: OrganizationRepository
) {
    operator fun invoke(): Flow<List<Folder>> = repository.observeFolders()
}

class CreateFolderUseCase(
    private val repository: OrganizationRepository
) {
    suspend operator fun invoke(name: String): Folder? = repository.createFolder(name)
}

class RenameFolderUseCase(
    private val repository: OrganizationRepository
) {
    suspend operator fun invoke(id: String, name: String): Boolean =
        repository.renameFolder(id, name)
}

/** Deletes a folder while keeping all of its notes (they become unfiled). */
class DeleteFolderUseCase(
    private val repository: OrganizationRepository
) {
    suspend operator fun invoke(id: String) = repository.deleteFolder(id)
}

class AssignNoteFolderUseCase(
    private val repository: OrganizationRepository
) {
    suspend operator fun invoke(noteId: String, folderId: String?) =
        repository.assignNoteToFolder(noteId, folderId)
}
