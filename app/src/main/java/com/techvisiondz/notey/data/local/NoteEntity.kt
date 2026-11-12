package com.techvisiondz.notey.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.techvisiondz.notey.domain.model.Note

@Entity(tableName = "notes")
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
    val isDeleted: Boolean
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
    isDeleted = isDeleted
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
    isDeleted = isDeleted
)
