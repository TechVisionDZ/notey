package com.techvisiondz.notey.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun permanentlyDelete(id: String)

    @Query("DELETE FROM notes WHERE isDeleted = 1")
    suspend fun clearTrash()
}
