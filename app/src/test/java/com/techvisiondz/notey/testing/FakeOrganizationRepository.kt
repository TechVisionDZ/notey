package com.techvisiondz.notey.testing

import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.model.Tag
import com.techvisiondz.notey.domain.repository.OrganizationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory implementation used by ViewModel and use-case tests. */
class FakeOrganizationRepository(
    initialFolders: List<Folder> = emptyList(),
    initialTags: List<Tag> = emptyList()
) : OrganizationRepository {

    private val folders = MutableStateFlow(initialFolders)
    private val tags = MutableStateFlow(initialTags)
    private val noteTags = MutableStateFlow<Map<String, Set<String>>>(emptyMap())

    val folderAssignments: MutableMap<String, String?> = mutableMapOf()

    var failReads: Boolean = false
    var failWrites: Boolean = false

    override fun observeFolders(): Flow<List<Folder>> = folders.map {
        checkReads()
        it
    }

    override fun observeTags(): Flow<List<Tag>> = tags.map {
        checkReads()
        it
    }

    override fun observeTagsForNote(noteId: String): Flow<List<Tag>> =
        noteTags.map { assignments ->
            checkReads()
            val ids = assignments[noteId].orEmpty()
            tags.value.filter { it.id in ids }.sortedBy { it.name.lowercase() }
        }

    override suspend fun createFolder(name: String): Folder? {
        checkWrites()
        val normalized = name.trim()
        if (normalized.isEmpty()) return null
        if (folders.value.any { it.name.equals(normalized, ignoreCase = true) }) return null

        val folder = Folder(id = UUID.randomUUID().toString(), name = normalized)
        folders.value = folders.value + folder
        return folder
    }

    override suspend fun renameFolder(id: String, name: String): Boolean {
        checkWrites()
        val normalized = name.trim()
        if (normalized.isEmpty()) return false
        if (folders.value.any { it.id != id && it.name.equals(normalized, true) }) return false
        if (folders.value.none { it.id == id }) return false

        folders.value = folders.value.map {
            if (it.id == id) it.copy(name = normalized) else it
        }
        return true
    }

    override suspend fun deleteFolder(id: String) {
        checkWrites()
        folders.value = folders.value.filterNot { it.id == id }
        folderAssignments.replaceAll { _, folderId -> if (folderId == id) null else folderId }
    }

    override suspend fun assignNoteToFolder(noteId: String, folderId: String?) {
        checkWrites()
        folderAssignments[noteId] = folderId
    }

    override suspend fun createTag(name: String): Tag? {
        checkWrites()
        val normalized = name.trim()
        if (normalized.isEmpty()) return null
        if (tags.value.any { it.name.equals(normalized, ignoreCase = true) }) return null

        val tag = Tag(id = UUID.randomUUID().toString(), name = normalized)
        tags.value = tags.value + tag
        return tag
    }

    override suspend fun renameTag(id: String, name: String): Boolean {
        checkWrites()
        val normalized = name.trim()
        if (normalized.isEmpty()) return false
        if (tags.value.any { it.id != id && it.name.equals(normalized, true) }) return false
        if (tags.value.none { it.id == id }) return false

        tags.value = tags.value.map {
            if (it.id == id) it.copy(name = normalized) else it
        }
        return true
    }

    override suspend fun deleteTag(id: String) {
        checkWrites()
        tags.value = tags.value.filterNot { it.id == id }
        noteTags.value = noteTags.value.mapValues { (_, ids) -> ids - id }
    }

    override suspend fun setNoteTags(noteId: String, tagIds: Set<String>) {
        checkWrites()
        noteTags.value = noteTags.value + (noteId to tagIds)
    }

    /** Test helper for setting up tag assignments before a ViewModel starts. */
    fun assignTags(noteId: String, tagIds: Set<String>) {
        noteTags.value = noteTags.value + (noteId to tagIds)
    }

    private fun checkReads() {
        if (failReads) throw IllegalStateException("Database read failed")
    }

    private fun checkWrites() {
        if (failWrites) throw IllegalStateException("Database write failed")
    }
}
