package com.techvisiondz.notey.domain.model

/** The visible section of the local note collection. */
enum class NoteFilter {
    ALL,
    FAVORITES,
    ARCHIVED,
    TRASH;

    fun label(): String = when (this) {
        ALL -> "All notes"
        FAVORITES -> "Favorites"
        ARCHIVED -> "Archived"
        TRASH -> "Trash"
    }
}
