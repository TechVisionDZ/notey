package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.repository.OrganizationRepository

/** Wiring for folder and tag use cases, mirroring [NoteUseCases]. */
class OrganizationUseCases(repository: OrganizationRepository) {
    val observeFolders = ObserveFoldersUseCase(repository)
    val createFolder = CreateFolderUseCase(repository)
    val renameFolder = RenameFolderUseCase(repository)
    val deleteFolder = DeleteFolderUseCase(repository)
    val assignNoteFolder = AssignNoteFolderUseCase(repository)

    val observeTags = ObserveTagsUseCase(repository)
    val createTag = CreateTagUseCase(repository)
    val renameTag = RenameTagUseCase(repository)
    val deleteTag = DeleteTagUseCase(repository)
    val observeNoteTags = ObserveNoteTagsUseCase(repository)
    val setNoteTags = SetNoteTagsUseCase(repository)
}
