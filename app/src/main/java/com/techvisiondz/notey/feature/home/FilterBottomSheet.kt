package com.techvisiondz.notey.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.ui.components.SectionLabel
import com.techvisiondz.notey.ui.localizedDateTimeFormatter
import com.techvisiondz.notey.R
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBottomSheet(
    uiState: HomeUiState,
    onDismiss: () -> Unit,
    onSetSectionFilter: (NoteFilter) -> Unit,
    onSetSortOrder: (NoteSortOrder) -> Unit,
    onSetFolderFilter: (String?) -> Unit,
    onToggleTagFilter: (String) -> Unit,
    onSetOnlyFavorites: (Boolean) -> Unit,
    onSetOnlyPinned: (Boolean) -> Unit,
    onSetHasAttachments: (Boolean) -> Unit,
    onToggleAttachmentType: (AttachmentType) -> Unit,
    onSetHasReminders: (Boolean) -> Unit,
    onSetCreatedDateRange: (Long?, Long?) -> Unit,
    onSetUpdatedDateRange: (Long?, Long?) -> Unit,
    onClearAllFilters: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.filter_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.filter_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (uiState.activeFilterCount > 0) {
                    TextButton(
                        onClick = onClearAllFilters,
                        colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(stringResource(R.string.action_clear_all), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            FilterGroup(title = stringResource(R.string.filter_section)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoteFilter.entries.forEach { filter ->
                        NoteyFilterChip(
                            selected = uiState.currentFilter == filter,
                            onClick = { onSetSectionFilter(filter) },
                            label = filter.localizedLabel()
                        )
                    }
                }
            }

            FilterGroup(title = stringResource(R.string.filter_sort)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoteSortOrder.entries.forEach { order ->
                        NoteyFilterChip(
                            selected = uiState.sortOrder == order,
                            onClick = { onSetSortOrder(order) },
                            label = order.localizedLabel()
                        )
                    }
                }
            }

            FilterGroup(title = stringResource(R.string.filter_quick)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoteyFilterChip(
                        selected = uiState.onlyFavorites,
                        onClick = { onSetOnlyFavorites(!uiState.onlyFavorites) },
                        label = stringResource(R.string.filter_favorites_only),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )
                    NoteyFilterChip(
                        selected = uiState.onlyPinned,
                        onClick = { onSetOnlyPinned(!uiState.onlyPinned) },
                        label = stringResource(R.string.filter_pinned_only),
                        leadingIcon = {
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )
                    NoteyFilterChip(
                        selected = uiState.hasAttachments,
                        onClick = { onSetHasAttachments(!uiState.hasAttachments) },
                        label = stringResource(R.string.filter_with_attachments),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )
                    NoteyFilterChip(
                        selected = uiState.attachmentType == AttachmentType.IMAGE,
                        onClick = { onToggleAttachmentType(AttachmentType.IMAGE) },
                        label = stringResource(R.string.common_images),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )
                    NoteyFilterChip(
                        selected = uiState.attachmentType == AttachmentType.PDF,
                        onClick = { onToggleAttachmentType(AttachmentType.PDF) },
                        label = stringResource(R.string.common_pdfs),
                        leadingIcon = {
                            Icon(
                                Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )
                    NoteyFilterChip(
                        selected = uiState.hasReminders,
                        onClick = { onSetHasReminders(!uiState.hasReminders) },
                        label = stringResource(R.string.filter_with_reminders),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Alarm,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )
                }
            }

            if (uiState.folders.isNotEmpty()) {
                FilterGroup(title = stringResource(R.string.filter_folder)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoteyFilterChip(
                            selected = uiState.selectedFolderId == null,
                            onClick = { onSetFolderFilter(null) },
                            label = stringResource(R.string.filter_all_folders)
                        )
                        uiState.folders.forEach { folder ->
                            NoteyFilterChip(
                                selected = uiState.selectedFolderId == folder.id,
                                onClick = { onSetFolderFilter(folder.id) },
                                label = folder.name
                            )
                        }
                    }
                }
            }

            if (uiState.tags.isNotEmpty()) {
                FilterGroup(title = stringResource(R.string.filter_tags)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.tags.forEach { tag ->
                            NoteyFilterChip(
                                selected = tag.id in uiState.selectedTagIds,
                                onClick = { onToggleTagFilter(tag.id) },
                                label = tag.name
                            )
                        }
                    }
                }
            }

            FilterGroup(title = stringResource(R.string.filter_dates)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DateRangeFilterRow(
                        label = stringResource(R.string.filter_created),
                        start = uiState.createdAfter,
                        end = uiState.createdBefore,
                        onSet = onSetCreatedDateRange
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    DateRangeFilterRow(
                        label = stringResource(R.string.filter_modified),
                        start = uiState.updatedAfter,
                        end = uiState.updatedBefore,
                        onSet = onSetUpdatedDateRange
                    )
                }
            }

            Text(
                text = stringResource(R.string.filter_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FilterGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(text = title.uppercase(LocalConfiguration.current.locales[0]))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                content = content
            )
        }
    }
}

@Composable
private fun NoteyFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        leadingIcon = leadingIcon,
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRangeFilterRow(
    label: String,
    start: Long?,
    end: Long?,
    onSet: (Long?, Long?) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = formatDateRange(start, end),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(
            onClick = { showPicker = true },
            shape = CircleShape
        ) {
            Text(
                text = if (start == null && end == null) {
                    stringResource(R.string.filter_any_time)
                } else {
                    stringResource(R.string.action_change)
                },
                style = MaterialTheme.typography.labelMedium
            )
        }
        if (start != null || end != null) {
            TextButton(
                onClick = { onSet(null, null) },
                shape = CircleShape,
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(stringResource(R.string.action_clear), style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    if (showPicker) {
        val state = rememberDateRangePickerState(
            initialSelectedStartDateMillis = start?.let(::localDayStartToPickerMillis),
            initialSelectedEndDateMillis = end?.let(::localDayStartToPickerMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSet(
                            state.selectedStartDateMillis?.let(::pickerMillisToLocalDayStart),
                            state.selectedEndDateMillis?.let(::pickerMillisToLocalDayEnd)
                        )
                        showPicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DateRangePicker(
                state = state,
                modifier = Modifier.height(480.dp),
                showModeToggle = false
            )
        }
    }
}

@Composable
private fun formatDateRange(start: Long?, end: Long?): String = when {
    start != null && end != null -> "${formatDay(start)} – ${formatDay(end)}"
    start != null -> stringResource(R.string.filter_from, formatDay(start))
    end != null -> stringResource(R.string.filter_until, formatDay(end))
    else -> stringResource(R.string.filter_any_time)
}

private fun formatDay(timestamp: Long): String =
    Instant.ofEpochMilli(timestamp)
        .atZone(ZoneId.systemDefault())
        .format(localizedDateTimeFormatter("MMMdyyyy"))

/** DatePickerDialog works in UTC midnights; filters compare local-day boundaries. */
private fun pickerMillisToLocalDayStart(millis: Long): Long =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneOffset.UTC)
        .toLocalDate()
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

private fun pickerMillisToLocalDayEnd(millis: Long): Long =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneOffset.UTC)
        .toLocalDate()
        .plusDays(1)
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli() - 1

private fun localDayStartToPickerMillis(millis: Long): Long =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()
