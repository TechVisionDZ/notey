package com.techvisiondz.notey.domain.repository

import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.model.Tag
import kotlinx.coroutines.flow.Flow

/**
 * Local-only organization contract for folders, tags and their note links.
 *
 * Deleting a folder never deletes notes; those notes simply become unfiled.
 */
interface OrganizationRepository {
    fun observeFolders(): Flow<List<Folder>>
    fun observeTags(): Flow<List<Tag>>
    fun observeTagsForNote(noteId: String): Flow<List<Tag>>

    /** Returns null for blank or duplicate names. */
    suspend fun createFolder(name: String): Folder?

    /** Returns false for blank/duplicate names or a missing folder. */
    suspend fun renameFolder(id: String, name: String): Boolean

    suspend fun deleteFolder(id: String)
    suspend fun assignNoteToFolder(noteId: String, folderId: String?)

    /** Returns null for blank or duplicate names. */
    suspend fun createTag(name: String): Tag?

    /** Returns false for blank/duplicate names or a missing tag. */
    suspend fun renameTag(id: String, name: String): Boolean

    suspend fun deleteTag(id: String)

    /** Replaces the complete tag set for [noteId]. */
    suspend fun setNoteTags(noteId: String, tagIds: Set<String>)
}
