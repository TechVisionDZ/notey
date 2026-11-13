package com.techvisiondz.notey.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query(
        """
        SELECT * FROM notes
        WHERE isDeleted = 0 AND isArchived = 0
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observeActiveNotes(): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE isDeleted = 1
        ORDER BY updatedAt DESC
        """
    )
    fun observeTrashNotes(): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE isArchived = 1 AND isDeleted = 0
        ORDER BY updatedAt DESC
        """
    )
    fun observeArchivedNotes(): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE isFavorite = 1 AND isDeleted = 0 AND isArchived = 0
        ORDER BY updatedAt DESC
        """
    )
    fun observeFavoriteNotes(): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE isDeleted = 0
        ORDER BY updatedAt DESC
        """
    )
    fun observeAllNonTrashedNotes(): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE id = :id
        LIMIT 1
        """
    )
    suspend fun getNoteById(id: String): NoteEntity?

    @Query(
        """
        SELECT * FROM notes
        WHERE isDeleted = 0 AND isArchived = 0
          AND (INSTR(LOWER(title), LOWER(:query)) > 0
               OR INSTR(LOWER(content), LOWER(:query)) > 0)
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun searchActiveNotes(query: String): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE isDeleted = 0 AND isArchived = 0 AND isFavorite = 1
          AND (INSTR(LOWER(title), LOWER(:query)) > 0
               OR INSTR(LOWER(content), LOWER(:query)) > 0)
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun searchFavoriteNotes(query: String): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE isDeleted = 0 AND isArchived = 1
          AND (INSTR(LOWER(title), LOWER(:query)) > 0
               OR INSTR(LOWER(content), LOWER(:query)) > 0)
        ORDER BY updatedAt DESC
        """
    )
    fun searchArchivedNotes(query: String): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE isDeleted = 1
          AND (INSTR(LOWER(title), LOWER(:query)) > 0
               OR INSTR(LOWER(content), LOWER(:query)) > 0)
        ORDER BY updatedAt DESC
        """
    )
    fun searchTrashNotes(query: String): Flow<List<NoteEntity>>

    /** Legacy contract: searches every non-trashed note. */
    @Query(
        """
        SELECT * FROM notes
        WHERE isDeleted = 0
          AND (INSTR(LOWER(title), LOWER(:query)) > 0
               OR INSTR(LOWER(content), LOWER(:query)) > 0)
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun searchNotes(query: String): Flow<List<NoteEntity>>

    /**
     * Single query for the home list. [section] is 0=all, 1=favorites,
     * 2=archived, 3=trash. Passing null folder/tag disables that filter.
     * [sort] is 0=modified, 1=created, 2=title A-Z, 3=title Z-A.
     */
    @Query(
        """
        SELECT DISTINCT notes.* FROM notes
        LEFT JOIN note_tags ON notes.id = note_tags.noteId
        WHERE (
            (:section = 0 AND notes.isDeleted = 0 AND notes.isArchived = 0)
            OR (:section = 1 AND notes.isDeleted = 0 AND notes.isArchived = 0 AND notes.isFavorite = 1)
            OR (:section = 2 AND notes.isDeleted = 0 AND notes.isArchived = 1)
            OR (:section = 3 AND notes.isDeleted = 1)
        )
        AND (:folderId IS NULL OR notes.folderId = :folderId)
        AND (:tagId IS NULL OR note_tags.tagId = :tagId)
        AND (:query = '' OR INSTR(LOWER(notes.title), LOWER(:query)) > 0
             OR INSTR(LOWER(notes.content), LOWER(:query)) > 0)
        ORDER BY (CASE WHEN :section <= 1 THEN notes.isPinned ELSE 0 END) DESC,
                 CASE WHEN :sort = 0 THEN notes.updatedAt END DESC,
                 CASE WHEN :sort = 1 THEN notes.createdAt END DESC,
                 CASE WHEN :sort = 2 THEN LOWER(notes.title) END ASC,
                 CASE WHEN :sort = 3 THEN LOWER(notes.title) END DESC,
                 notes.updatedAt DESC
        """
    )
    fun observeOrganizedNotes(
        section: Int,
        query: String,
        folderId: String?,
        tagId: String?,
        sort: Int
    ): Flow<List<NoteEntity>>

    /**
     * Advanced home query. The SQL is assembled by the note repository so the
     * user's search can be split into multiple substring terms (Markdown-aware)
     * while every value remains a bound argument. All referenced tables are
     * observed so Room re-runs the query when notes, tags, folders or
     * attachments change.
     */
    @RawQuery(
        observedEntities = [
            NoteEntity::class,
            NoteTagCrossRef::class,
            TagEntity::class,
            FolderEntity::class,
            AttachmentEntity::class
        ]
    )
    fun observeAdvancedNotes(query: SupportSQLiteQuery): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity)

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("UPDATE notes SET isDeleted = :isDeleted, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setDeleted(id: String, isDeleted: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: String, isPinned: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET isArchived = :isArchived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, isArchived: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET folderId = :folderId WHERE id = :id")
    suspend fun setFolder(id: String, folderId: String?)

    @Query("UPDATE notes SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolderAssignments(folderId: String)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun permanentlyDelete(id: String)

    @Query("SELECT * FROM notes WHERE isDeleted = 1")
    suspend fun getTrashNotesList(): List<NoteEntity>

    @Query("SELECT * FROM notes")
    suspend fun getAllNotes(): List<NoteEntity>

    @Query("DELETE FROM notes WHERE isDeleted = 1")
    suspend fun clearTrash()

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()
}
