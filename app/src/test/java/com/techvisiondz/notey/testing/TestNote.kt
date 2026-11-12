package com.techvisiondz.notey.testing

import com.techvisiondz.notey.domain.model.Note

fun testNote(
    id: String = "note-1",
    title: String = "Title",
    content: String = "Content",
    createdAt: Long = 1_000L,
    updatedAt: Long = 2_000L,
    isPinned: Boolean = false,
    isArchived: Boolean = false,
    isFavorite: Boolean = false,
    isDeleted: Boolean = false,
    folderId: String? = null
): Note = Note(
    id = id,
    title = title,
    content = content,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPinned = isPinned,
    isArchived = isArchived,
    isFavorite = isFavorite,
    isDeleted = isDeleted,
    folderId = folderId
)
