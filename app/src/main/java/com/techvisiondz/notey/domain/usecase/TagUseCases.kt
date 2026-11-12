package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.model.Tag
import com.techvisiondz.notey.domain.repository.OrganizationRepository
import kotlinx.coroutines.flow.Flow

class ObserveTagsUseCase(
    private val repository: OrganizationRepository
) {
    operator fun invoke(): Flow<List<Tag>> = repository.observeTags()
}

class CreateTagUseCase(
    private val repository: OrganizationRepository
) {
    suspend operator fun invoke(name: String): Tag? = repository.createTag(name)
}

class RenameTagUseCase(
    private val repository: OrganizationRepository
) {
    suspend operator fun invoke(id: String, name: String): Boolean =
        repository.renameTag(id, name)
}

class DeleteTagUseCase(
    private val repository: OrganizationRepository
) {
    suspend operator fun invoke(id: String) = repository.deleteTag(id)
}

class ObserveNoteTagsUseCase(
    private val repository: OrganizationRepository
) {
    operator fun invoke(noteId: String): Flow<List<Tag>> =
        repository.observeTagsForNote(noteId)
}

class SetNoteTagsUseCase(
    private val repository: OrganizationRepository
) {
    suspend operator fun invoke(noteId: String, tagIds: Set<String>) =
        repository.setNoteTags(noteId, tagIds)
}
