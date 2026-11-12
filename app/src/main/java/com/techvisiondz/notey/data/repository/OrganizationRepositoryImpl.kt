package com.techvisiondz.notey.data.repository

import androidx.room.withTransaction
import com.techvisiondz.notey.data.local.FolderEntity
import com.techvisiondz.notey.data.local.NoteTagCrossRef
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.local.TagEntity
import com.techvisiondz.notey.data.local.toDomain
import com.techvisiondz.notey.data.local.toEntity
import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.model.Tag
import com.techvisiondz.notey.domain.repository.OrganizationRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class OrganizationRepositoryImpl(
    private val database: NoteyDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() }
) : OrganizationRepository {

    private val folderDao = database.folderDao()
    private val tagDao = database.tagDao()
    private val noteDao = database.noteDao()

    override fun observeFolders(): Flow<List<Folder>> =
        folderDao.observeFolders()
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(ioDispatcher)

    override fun observeTags(): Flow<List<Tag>> =
        tagDao.observeTags()
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(ioDispatcher)

    override fun observeTagsForNote(noteId: String): Flow<List<Tag>> =
        tagDao.observeTagsForNote(noteId)
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(ioDispatcher)

    override suspend fun createFolder(name: String): Folder? = withContext(ioDispatcher) {
        val normalized = name.trim()
        if (normalized.isEmpty()) return@withContext null
        if (folderDao.findByName(normalized) != null) return@withContext null

        val folder = Folder(id = newId(), name = normalized, createdAt = now())
        folderDao.insert(folder.toEntity())
        folder
    }

    override suspend fun renameFolder(id: String, name: String): Boolean =
        withContext(ioDispatcher) {
            val normalized = name.trim()
            if (normalized.isEmpty()) return@withContext false

            val duplicate = folderDao.findByName(normalized)
            if (duplicate != null && duplicate.id != id) return@withContext false

            folderDao.rename(id, normalized)
            true
        }

    override suspend fun deleteFolder(id: String) = withContext(ioDispatcher) {
        database.withTransaction {
            // Keep the notes and only remove their folder association.
            noteDao.clearFolderAssignments(id)
            folderDao.delete(id)
        }
    }

    override suspend fun assignNoteToFolder(noteId: String, folderId: String?) =
        withContext(ioDispatcher) {
            noteDao.setFolder(noteId, folderId)
        }

    override suspend fun createTag(name: String): Tag? = withContext(ioDispatcher) {
        val normalized = name.trim()
        if (normalized.isEmpty()) return@withContext null
        if (tagDao.findByName(normalized) != null) return@withContext null

        val tag = Tag(id = newId(), name = normalized, createdAt = now())
        tagDao.insert(tag.toEntity())
        tag
    }

    override suspend fun renameTag(id: String, name: String): Boolean =
        withContext(ioDispatcher) {
            val normalized = name.trim()
            if (normalized.isEmpty()) return@withContext false

            val duplicate = tagDao.findByName(normalized)
            if (duplicate != null && duplicate.id != id) return@withContext false

            tagDao.rename(id, normalized)
            true
        }

    override suspend fun deleteTag(id: String) = withContext(ioDispatcher) {
        database.withTransaction {
            tagDao.deleteAssignmentsForTag(id)
            tagDao.delete(id)
        }
    }

    override suspend fun setNoteTags(noteId: String, tagIds: Set<String>) =
        withContext(ioDispatcher) {
            database.withTransaction {
                tagDao.deleteTagsForNote(noteId)
                if (tagIds.isNotEmpty()) {
                    tagDao.insertNoteTags(
                        tagIds.map { tagId -> NoteTagCrossRef(noteId = noteId, tagId = tagId) }
                    )
                }
            }
        }
}
