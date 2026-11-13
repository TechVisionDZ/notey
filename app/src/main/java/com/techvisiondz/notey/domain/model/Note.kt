package com.techvisiondz.notey.domain.model

import java.util.UUID

/**
 * A single local note.
 *
 * Defaults are intentionally permissive so new notes can be created without
 * duplicating timestamp/id plumbing. Future rich-content features can extend
 * this model (or add a separate content entity) without changing note identity.
 */
data class Note(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isFavorite: Boolean = false,
    val isDeleted: Boolean = false,
    /** The containing folder, or null when the note is unfiled. */
    val folderId: String? = null,
    val reminderTimestamp: Long? = null
)
