package com.techvisiondz.notey.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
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
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Filter & Sort Notes",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (uiState.activeFilterCount > 0) {
                    TextButton(onClick = onClearAllFilters) {
                        Text("Clear All")
                    }
                }
            }

            // Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Section",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoteFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.currentFilter == filter,
                            onClick = { onSetSectionFilter(filter) },
                            label = { Text(filter.label()) }
                        )
                    }
                }
            }

            HorizontalDivider()

            // Sort Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sort Order",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoteSortOrder.entries.forEach { order ->
                        FilterChip(
                            selected = uiState.sortOrder == order,
                            onClick = { onSetSortOrder(order) },
                            label = { Text(order.label()) }
                        )
                    }
                }
            }

            HorizontalDivider()

            // Quick Toggles
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick Filters",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.onlyFavorites,
                        onClick = { onSetOnlyFavorites(!uiState.onlyFavorites) },
                        label = { Text("Favorites Only") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = uiState.onlyPinned,
                        onClick = { onSetOnlyPinned(!uiState.onlyPinned) },
                        label = { Text("Pinned Only") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = uiState.hasAttachments,
                        onClick = { onSetHasAttachments(!uiState.hasAttachments) },
                        label = { Text("With Attachments") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = uiState.attachmentType == AttachmentType.IMAGE,
                        onClick = { onToggleAttachmentType(AttachmentType.IMAGE) },
                        label = { Text("Images") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = uiState.attachmentType == AttachmentType.PDF,
                        onClick = { onToggleAttachmentType(AttachmentType.PDF) },
                        label = { Text("PDFs") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = uiState.hasReminders,
                        onClick = { onSetHasReminders(!uiState.hasReminders) },
                        label = { Text("With Reminders") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Alarm,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            if (uiState.folders.isNotEmpty()) {
                HorizontalDivider()
                // Folders Filter
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Folder",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = uiState.selectedFolderId == null,
                            onClick = { onSetFolderFilter(null) },
                            label = { Text("All Folders") }
                        )
                        uiState.folders.forEach { folder ->
                            FilterChip(
                                selected = uiState.selectedFolderId == folder.id,
                                onClick = { onSetFolderFilter(folder.id) },
                                label = { Text(folder.name) }
                            )
                        }
                    }
                }
            }

            if (uiState.tags.isNotEmpty()) {
                HorizontalDivider()
                // Tags Filter
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tags",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.tags.forEach { tag ->
                            val isSelected = tag.id in uiState.selectedTagIds
                            FilterChip(
                                selected = isSelected,
                                onClick = { onToggleTagFilter(tag.id) },
                                label = { Text(tag.name) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Date ranges
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Dates",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                DateRangeFilterRow(
                    label = "Created",
                    start = uiState.createdAfter,
                    end = uiState.createdBefore,
                    onSet = onSetCreatedDateRange
                )
                DateRangeFilterRow(
                    label = "Modified",
                    start = uiState.updatedAfter,
                    end = uiState.updatedBefore,
                    onSet = onSetUpdatedDateRange
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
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
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = formatDateRange(start, end),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = { showPicker = true }) {
            Text(if (start == null && end == null) "Any time" else "Change")
        }
        if (start != null || end != null) {
            TextButton(onClick = { onSet(null, null) }) {
                Text("Clear")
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
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel")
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

private fun formatDateRange(start: Long?, end: Long?): String = when {
    start != null && end != null -> "${formatDay(start)} – ${formatDay(end)}"
    start != null -> "From ${formatDay(start)}"
    end != null -> "Until ${formatDay(end)}"
    else -> "Any time"
}

private fun formatDay(timestamp: Long): String =
    Instant.ofEpochMilli(timestamp)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))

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
