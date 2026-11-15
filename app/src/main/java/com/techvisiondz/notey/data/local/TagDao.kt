package com.techvisiondz.notey.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY LOWER(name) ASC")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags")
    suspend fun getAllTags(): List<TagEntity>

    @Query("SELECT * FROM note_tags")
    suspend fun getAllNoteTags(): List<NoteTagCrossRef>

    @Query("SELECT * FROM tags WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: TagEntity)

    @Query("UPDATE tags SET name = :name WHERE id = :id")
    suspend fun rename(id: String, name: String)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()

    @Query("DELETE FROM note_tags")
    suspend fun deleteAllNoteTags()

    @Query(
        """
        SELECT tags.* FROM tags
        INNER JOIN note_tags ON tags.id = note_tags.tagId
        WHERE note_tags.noteId = :noteId
        ORDER BY LOWER(tags.name) ASC
        """
    )
    fun observeTagsForNote(noteId: String): Flow<List<TagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoteTags(crossRefs: List<NoteTagCrossRef>)

    @Query("DELETE FROM note_tags WHERE noteId = :noteId")
    suspend fun deleteTagsForNote(noteId: String)

    @Query("DELETE FROM note_tags WHERE tagId = :tagId")
    suspend fun deleteAssignmentsForTag(tagId: String)
}
