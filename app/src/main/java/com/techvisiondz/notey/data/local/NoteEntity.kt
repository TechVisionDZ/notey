package com.techvisiondz.notey.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.techvisiondz.notey.domain.model.Note

/**
 * Persistence representation of a note.
 *
 * Booleans are stored as SQLite INTEGER values by Room. Keeping them separate
 * from the domain model means future columns (rich text, attachments, etc.) can
 * be added through migrations without weakening the domain contract.
 */
@Entity(
    tableName = "notes",
    indices = [
        Index(value = ["isDeleted"]),
        Index(value = ["isArchived"]),
        Index(value = ["isFavorite"]),
        Index(value = ["updatedAt"]),
        Index(value = ["folderId"]),
        Index(value = ["reminderTimestamp"])
    ]
)
data class NoteEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val isFavorite: Boolean,
    val isDeleted: Boolean,
    val folderId: String? = null,
    val reminderTimestamp: Long? = null
)

fun NoteEntity.toDomain(): Note = Note(
    id = id,
    title = title,
    content = content,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPinned = isPinned,
    isArchived = isArchived,
    isFavorite = isFavorite,
    isDeleted = isDeleted,
    folderId = folderId,
    reminderTimestamp = reminderTimestamp
)

fun Note.toEntity(): NoteEntity = NoteEntity(
    id = id,
    title = title,
    content = content,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPinned = isPinned,
    isArchived = isArchived,
    isFavorite = isFavorite,
    isDeleted = isDeleted,
    folderId = folderId,
    reminderTimestamp = reminderTimestamp
)
