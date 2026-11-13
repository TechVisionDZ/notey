package com.techvisiondz.notey.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.techvisiondz.notey.R
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder

/*
 * Localized labels for the domain enums. The enums keep plain English labels
 * for non-UI callers and tests; screens use these helpers instead.
 */

@Composable
internal fun NoteFilter.localizedLabel(): String = when (this) {
    NoteFilter.ALL -> stringResource(R.string.common_all_notes)
    NoteFilter.FAVORITES -> stringResource(R.string.common_favorites)
    NoteFilter.ARCHIVED -> stringResource(R.string.common_archived)
    NoteFilter.TRASH -> stringResource(R.string.common_trash)
}

@Composable
internal fun NoteSortOrder.localizedLabel(): String = when (this) {
    NoteSortOrder.RECENTLY_MODIFIED -> stringResource(R.string.sort_recently_modified)
    NoteSortOrder.RECENTLY_CREATED -> stringResource(R.string.sort_recently_created)
    NoteSortOrder.TITLE_ASCENDING -> stringResource(R.string.sort_title_ascending)
    NoteSortOrder.TITLE_DESCENDING -> stringResource(R.string.sort_title_descending)
    NoteSortOrder.OLDEST_MODIFIED -> stringResource(R.string.sort_oldest_modified)
    NoteSortOrder.OLDEST_CREATED -> stringResource(R.string.sort_oldest_created)
    NoteSortOrder.PINNED_FIRST -> stringResource(R.string.sort_pinned_first)
    NoteSortOrder.REMINDERS_FIRST -> stringResource(R.string.sort_reminders_first)
}