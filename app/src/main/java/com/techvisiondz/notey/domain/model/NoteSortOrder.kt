package com.techvisiondz.notey.domain.model

/** Sort options available for every note list. */
enum class NoteSortOrder {
    RECENTLY_MODIFIED,
    RECENTLY_CREATED,
    TITLE_ASCENDING,
    TITLE_DESCENDING,
    OLDEST_MODIFIED,
    OLDEST_CREATED,
    PINNED_FIRST,
    REMINDERS_FIRST;

    fun label(): String = when (this) {
        RECENTLY_MODIFIED -> "Recently modified"
        OLDEST_MODIFIED -> "Oldest modified"
        RECENTLY_CREATED -> "Recently created"
        OLDEST_CREATED -> "Oldest created"
        TITLE_ASCENDING -> "Title (A–Z)"
        TITLE_DESCENDING -> "Title (Z–A)"
        PINNED_FIRST -> "Pinned first"
        REMINDERS_FIRST -> "Reminders first"
    }
}
