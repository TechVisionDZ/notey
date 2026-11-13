package com.techvisiondz.notey.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import com.techvisiondz.notey.domain.richtext.RichText
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.domain.model.Tag
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onCreateNote: () -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var pendingPermanentDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var showEmptyTrashDialog by rememberSaveable { mutableStateOf(false) }
    var showOrganizationDialog by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val closeDrawer = { scope.launch { drawerState.close() } }

    LaunchedEffect(uiState.errorMessage, uiState.canRetry) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = if (uiState.canRetry) "Retry" else null,
            withDismissAction = true,
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.retry()
        } else {
            viewModel.dismissError()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HomeDrawer(
                uiState = uiState,
                onSectionSelected = { filter ->
                    viewModel.setFilter(filter)
                    closeDrawer()
                },
                onFolderSelected = { folderId ->
                    viewModel.selectFolder(folderId)
                    closeDrawer()
                },
                onTagSelected = { tagId ->
                    viewModel.selectTag(tagId)
                    closeDrawer()
                },
                onManageOrganization = {
                    showOrganizationDialog = true
                    closeDrawer()
                },
                onOpenCalendar = {
                    onOpenCalendar()
                    closeDrawer()
                },
                onOpenDashboard = {
                    onOpenDashboard()
                    closeDrawer()
                },
                onOpenBackup = {
                    onOpenBackup()
                    closeDrawer()
                }
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open navigation"
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = uiState.destinationTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = uiState.destinationSubtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        if (uiState.hasActiveFilters) {
                            IconButton(onClick = viewModel::clearFilters) {
                                Icon(
                                    imageVector = Icons.Default.FilterAltOff,
                                    contentDescription = "Clear search and filters"
                                )
                            }
                        }
                        if (uiState.isTrash && uiState.notes.isNotEmpty()) {
                            IconButton(onClick = { showEmptyTrashDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Empty trash"
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onCreateNote,
                    modifier = Modifier.semantics {
                        contentDescription = "Create new note"
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add note"
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Search notes, folders, tags…") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = viewModel::clearSearch) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { keyboardController?.hide() }
                        ),
                        shape = MaterialTheme.shapes.medium
                    )

                    IconButton(onClick = { showFilterSheet = true }) {
                        BadgedBox(
                            badge = {
                                if (uiState.activeFilterCount > 0) {
                                    Badge { Text(uiState.activeFilterCount.toString()) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filter & Sort"
                            )
                        }
                    }
                }

                if (uiState.activeFilterCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Filters:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.selectedFolderId != null) {
                            val folderName = uiState.folders.firstOrNull { it.id == uiState.selectedFolderId }?.name ?: "Folder"
                            InputChip(
                                selected = true,
                                onClick = { viewModel.setFolderFilter(null) },
                                label = { Text("Folder: $folderName") },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        uiState.selectedTagIds.forEach { tagId ->
                            val tagName = uiState.tags.firstOrNull { it.id == tagId }?.name ?: "Tag"
                            InputChip(
                                selected = true,
                                onClick = { viewModel.toggleTagFilter(tagId) },
                                label = { Text("Tag: $tagName") },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        if (uiState.onlyFavorites) {
                            InputChip(
                                selected = true,
                                onClick = { viewModel.setOnlyFavorites(false) },
                                label = { Text("Favorites") },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        if (uiState.onlyPinned) {
                            InputChip(
                                selected = true,
                                onClick = { viewModel.setOnlyPinned(false) },
                                label = { Text("Pinned") },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        if (uiState.hasAttachments) {
                            val attachmentLabel = when (uiState.attachmentType) {
                                AttachmentType.IMAGE -> "Images"
                                AttachmentType.PDF -> "PDFs"
                                null -> "Attachments"
                            }
                            InputChip(
                                selected = true,
                                onClick = { viewModel.setHasAttachments(false) },
                                label = { Text(attachmentLabel) },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        if (uiState.hasReminders) {
                            InputChip(
                                selected = true,
                                onClick = { viewModel.setHasReminders(false) },
                                label = { Text("Reminders") },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        if (uiState.createdAfter != null || uiState.createdBefore != null) {
                            InputChip(
                                selected = true,
                                onClick = { viewModel.setCreatedDateRange(null, null) },
                                label = { Text("Created: ${formatActiveDateRange(uiState.createdAfter, uiState.createdBefore)}") },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        if (uiState.updatedAfter != null || uiState.updatedBefore != null) {
                            InputChip(
                                selected = true,
                                onClick = { viewModel.setUpdatedDateRange(null, null) },
                                label = { Text("Modified: ${formatActiveDateRange(uiState.updatedAfter, uiState.updatedBefore)}") },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        TextButton(onClick = viewModel::clearAllAdvancedFilters) {
                            Text("Clear all", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            uiState.isLoading -> "Loading notes…"
                            uiState.searchQuery.isNotBlank() || uiState.activeFilterCount > 0 -> {
                                if (uiState.notes.size == 1) "1 result" else "${uiState.notes.size} results"
                            }
                            uiState.notes.size == 1 -> "1 note"
                            else -> "${uiState.notes.size} notes"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SortControl(
                        sortOrder = uiState.sortOrder,
                        onSortSelected = viewModel::setSortOrder
                    )
                }

                when {
                    uiState.isLoading -> LoadingState()
                    uiState.notes.isEmpty() -> EmptyState(
                        filter = uiState.currentFilter,
                        isSearching = uiState.searchQuery.isNotBlank(),
                        hasFilters = uiState.activeFilterCount > 0,
                        onClearFilters = viewModel::clearFilters,
                        destinationName = when {
                            uiState.selectedFolderId != null -> uiState.destinationTitle
                            uiState.selectedTagId != null -> uiState.destinationTitle
                            else -> null
                        },
                        destinationKind = when {
                            uiState.selectedFolderId != null -> "folder"
                            uiState.selectedTagId != null -> "tag"
                            else -> null
                        }
                    )

                    else -> LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalItemSpacing = 8.dp
                    ) {
                        items(uiState.notes, key = { it.id }) { note ->
                            NoteCard(
                                note = note,
                                searchQuery = uiState.searchQuery,
                                isTrash = uiState.currentFilter == NoteFilter.TRASH,
                                onClick = {
                                    if (uiState.currentFilter != NoteFilter.TRASH) {
                                        onOpenNote(note.id)
                                    }
                                },
                                onPinClick = { viewModel.togglePin(note) },
                                onFavoriteClick = { viewModel.toggleFavorite(note) },
                                onArchiveClick = { viewModel.toggleArchive(note) },
                                onDeleteClick = { viewModel.moveToTrash(note.id) },
                                onRestoreClick = { viewModel.restoreFromTrash(note.id) },
                                onPermanentDeleteClick = { pendingPermanentDeleteId = note.id }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterBottomSheet(
            uiState = uiState,
            onDismiss = { showFilterSheet = false },
            onSetSectionFilter = viewModel::setSectionFilter,
            onSetSortOrder = viewModel::setSortOrder,
            onSetFolderFilter = viewModel::setFolderFilter,
            onToggleTagFilter = viewModel::toggleTagFilter,
            onSetOnlyFavorites = viewModel::setOnlyFavorites,
            onSetOnlyPinned = viewModel::setOnlyPinned,
            onSetHasAttachments = viewModel::setHasAttachments,
            onToggleAttachmentType = viewModel::toggleAttachmentType,
            onSetHasReminders = viewModel::setHasReminders,
            onSetCreatedDateRange = viewModel::setCreatedDateRange,
            onSetUpdatedDateRange = viewModel::setUpdatedDateRange,
            onClearAllFilters = viewModel::clearAllAdvancedFilters
        )
    }

    pendingPermanentDeleteId?.let { id ->
        val title = uiState.notes.firstOrNull { it.id == id }?.title.orEmpty()
        AlertDialog(
            onDismissRequest = { pendingPermanentDeleteId = null },
            title = { Text("Delete permanently?") },
            text = {
                Text(
                    if (title.isBlank()) {
                        "This note will be removed forever."
                    } else {
                        "\"$title\" will be removed forever."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingPermanentDeleteId = null
                        viewModel.permanentlyDelete(id)
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPermanentDeleteId = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showEmptyTrashDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashDialog = false },
            title = { Text("Empty trash?") },
            text = { Text("All notes in Trash will be removed forever.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmptyTrashDialog = false
                        viewModel.clearTrash()
                    }
                ) {
                    Text("Empty trash")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showOrganizationDialog) {
        OrganizationDialog(
            folders = uiState.folders,
            tags = uiState.tags,
            onDismiss = { showOrganizationDialog = false },
            onCreateFolder = viewModel::createFolder,
            onRenameFolder = viewModel::renameFolder,
            onDeleteFolder = viewModel::deleteFolder,
            onCreateTag = viewModel::createTag,
            onRenameTag = viewModel::renameTag,
            onDeleteTag = viewModel::deleteTag
        )
    }
}

@Composable
private fun HomeDrawer(
    uiState: HomeUiState,
    onSectionSelected: (NoteFilter) -> Unit,
    onFolderSelected: (String) -> Unit,
    onTagSelected: (String) -> Unit,
    onManageOrganization: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val isLibraryDestination = uiState.currentFilter != NoteFilter.ALL ||
        uiState.selectedFolderId != null ||
        uiState.selectedTagId != null

    ModalDrawerSheet {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Notey",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Local-first notes",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            DrawerSectionLabel(text = "Library")

            DrawerDestination(
                label = "All notes",
                icon = Icons.AutoMirrored.Filled.Notes,
                selected = !isLibraryDestination && uiState.currentFilter == NoteFilter.ALL,
                onClick = { onSectionSelected(NoteFilter.ALL) }
            )
            DrawerDestination(
                label = "Favorites",
                icon = Icons.Default.FavoriteBorder,
                selected = !isLibraryDestination && uiState.currentFilter == NoteFilter.FAVORITES,
                onClick = { onSectionSelected(NoteFilter.FAVORITES) }
            )
            DrawerDestination(
                label = "Archived",
                icon = Icons.Default.Archive,
                selected = !isLibraryDestination && uiState.currentFilter == NoteFilter.ARCHIVED,
                onClick = { onSectionSelected(NoteFilter.ARCHIVED) }
            )
            DrawerDestination(
                label = "Trash",
                icon = Icons.Default.Delete,
                selected = !isLibraryDestination && uiState.currentFilter == NoteFilter.TRASH,
                onClick = { onSectionSelected(NoteFilter.TRASH) }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            DrawerSectionLabel(text = "Productivity")

            DrawerDestination(
                label = "Calendar",
                icon = Icons.Default.CalendarMonth,
                selected = false,
                onClick = onOpenCalendar
            )
            DrawerDestination(
                label = "Dashboard",
                icon = Icons.Default.Dashboard,
                selected = false,
                onClick = onOpenDashboard
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            DrawerSectionLabel(
                text = "Folders",
                onAction = onManageOrganization
            )
            if (uiState.folders.isEmpty()) {
                DrawerEmptyLabel("No folders yet")
            } else {
                uiState.folders.forEach { folder ->
                    DrawerDestination(
                        label = folder.name,
                        icon = Icons.Default.Folder,
                        selected = uiState.selectedFolderId == folder.id,
                        onClick = { onFolderSelected(folder.id) }
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            DrawerSectionLabel(
                text = "Tags",
                onAction = onManageOrganization
            )
            if (uiState.tags.isEmpty()) {
                DrawerEmptyLabel("No tags yet")
            } else {
                uiState.tags.forEach { tag ->
                    DrawerDestination(
                        label = tag.name,
                        icon = Icons.AutoMirrored.Filled.Label,
                        selected = uiState.selectedTagId == tag.id,
                        onClick = { onTagSelected(tag.id) }
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            DrawerDestination(
                label = "Backup & Restore",
                icon = Icons.Default.Backup,
                selected = false,
                onClick = onOpenBackup
            )

            DrawerDestination(
                label = "Manage folders & tags",
                icon = Icons.Default.Settings,
                selected = false,
                onClick = onManageOrganization
            )
        }
    }
}

@Composable
private fun DrawerSectionLabel(
    text: String,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 28.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (onAction != null) {
            TextButton(onClick = onAction) {
                Text("Manage")
            }
        }
    }
}

@Composable
private fun DrawerDestination(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        icon = {
            Icon(imageVector = icon, contentDescription = null)
        },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp)
    )
}

@Composable
private fun DrawerEmptyLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp)
    )
}

@Composable
private fun SortControl(
    sortOrder: NoteSortOrder,
    onSortSelected: (NoteSortOrder) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        TextButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Sort,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(sortOrder.label())
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            NoteSortOrder.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label()) },
                    onClick = {
                        expanded = false
                        onSortSelected(option)
                    },
                    leadingIcon = {
                        if (option == sortOrder) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected"
                            )
                        } else {
                            Spacer(modifier = Modifier.size(24.dp))
                        }
                    }
                )
            }
        }
    }
}

// NoteSortOrder.label() is defined on NoteSortOrder enum in domain model

@Composable
private fun OrganizationDialog(
    folders: List<Folder>,
    tags: List<Tag>,
    onDismiss: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onCreateTag: (String) -> Unit,
    onRenameTag: (String, String) -> Unit,
    onDeleteTag: (String) -> Unit
) {
    var newFolderName by remember { mutableStateOf("") }
    var newTagName by remember { mutableStateOf("") }
    var folderToRename by remember { mutableStateOf<Folder?>(null) }
    var folderToDelete by remember { mutableStateOf<Folder?>(null) }
    var tagToRename by remember { mutableStateOf<Tag?>(null) }
    var tagToDelete by remember { mutableStateOf<Tag?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Organize notes") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Folders",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("New folder") },
                        leadingIcon = {
                            Icon(Icons.Default.Folder, contentDescription = null)
                        },
                        singleLine = true
                    )
                    TextButton(
                        onClick = {
                            onCreateFolder(newFolderName)
                            newFolderName = ""
                        },
                        enabled = newFolderName.isNotBlank()
                    ) {
                        Text("Add")
                    }
                }
                if (folders.isEmpty()) {
                    Text(
                        text = "No folders yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                folders.forEach { folder ->
                    OrganizationRow(
                        name = folder.name,
                        onRename = { folderToRename = folder },
                        onDelete = { folderToDelete = folder }
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Tags",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTagName,
                        onValueChange = { newTagName = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("New tag") },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null)
                        },
                        singleLine = true
                    )
                    TextButton(
                        onClick = {
                            onCreateTag(newTagName)
                            newTagName = ""
                        },
                        enabled = newTagName.isNotBlank()
                    ) {
                        Text("Add")
                    }
                }
                if (tags.isEmpty()) {
                    Text(
                        text = "No tags yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                tags.forEach { tag ->
                    OrganizationRow(
                        name = tag.name,
                        onRename = { tagToRename = tag },
                        onDelete = { tagToDelete = tag }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )

    folderToRename?.let { folder ->
        NameDialog(
            title = "Rename folder",
            initialValue = folder.name,
            confirmLabel = "Rename",
            onConfirm = { name ->
                onRenameFolder(folder.id, name)
                folderToRename = null
            },
            onDismiss = { folderToRename = null }
        )
    }

    tagToRename?.let { tag ->
        NameDialog(
            title = "Rename tag",
            initialValue = tag.name,
            confirmLabel = "Rename",
            onConfirm = { name ->
                onRenameTag(tag.id, name)
                tagToRename = null
            },
            onDismiss = { tagToRename = null }
        )
    }

    folderToDelete?.let { folder ->
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            title = { Text("Delete folder?") },
            text = {
                Text(
                    "\"${folder.name}\" will be removed. Its notes are kept and become unfiled."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFolder(folder.id)
                        folderToDelete = null
                    }
                ) {
                    Text("Delete folder")
                }
            },
            dismissButton = {
                TextButton(onClick = { folderToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    tagToDelete?.let { tag ->
        AlertDialog(
            onDismissRequest = { tagToDelete = null },
            title = { Text("Delete tag?") },
            text = {
                Text(
                    "\"${tag.name}\" will be removed from every note. The notes are kept."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTag(tag.id)
                        tagToDelete = null
                    }
                ) {
                    Text("Delete tag")
                }
            },
            dismissButton = {
                TextButton(onClick = { tagToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun OrganizationRow(
    name: String,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onRename) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Rename $name"
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete $name"
            )
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    initialValue: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value) },
                enabled = value.isNotBlank()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ColumnScope.LoadingState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ColumnScope.EmptyState(
    filter: NoteFilter,
    isSearching: Boolean,
    hasFilters: Boolean,
    onClearFilters: () -> Unit,
    destinationName: String?,
    destinationKind: String?
) {
    val (icon, title, body) = when {
        isSearching || hasFilters -> Triple(
            Icons.Default.Search,
            "No matching notes",
            if (destinationName != null) {
                "Nothing in $destinationName matches your search or filters. Try another word or clear the filters."
            } else {
                "Try another word, change a filter, or clear the search."
            }
        )

        destinationName != null -> Triple(
            if (destinationKind == "tag") {
                Icons.AutoMirrored.Filled.Label
            } else {
                Icons.Default.Folder
            },
            "No notes in $destinationName",
            "Assign notes to this ${destinationKind ?: "folder"} to see them here."
        )

        filter == NoteFilter.FAVORITES -> Triple(
            Icons.Default.FavoriteBorder,
            "No favorite notes",
            "Mark a note as a favorite to find it here."
        )

        filter == NoteFilter.ARCHIVED -> Triple(
            Icons.Default.Archive,
            "No archived notes",
            "Archived notes stay out of the way until you need them."
        )

        filter == NoteFilter.TRASH -> Triple(
            Icons.Default.Delete,
            "Trash is empty",
            "Deleted notes will appear here."
        )

        else -> Triple(
            Icons.Default.Search,
            "No notes yet",
            "Tap the plus button to create your first local note."
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (isSearching || hasFilters) {
                TextButton(onClick = onClearFilters) {
                    Text("Clear search and filters")
                }
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: Note,
    searchQuery: String = "",
    isTrash: Boolean,
    onClick: () -> Unit,
    onPinClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onArchiveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onPermanentDeleteClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val dateText = remember(note.updatedAt) { formatDate(note.updatedAt) }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val titleText = note.title.ifBlank { "Untitled note" }
                val highlightedTitle = buildSearchHighlightedText(titleText, searchQuery)
                Text(
                    text = highlightedTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontStyle = if (note.title.isBlank()) {
                        androidx.compose.ui.text.font.FontStyle.Italic
                    } else {
                        null
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (note.isPinned && !isTrash) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "Pinned",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                if (note.isFavorite && !isTrash) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Favorite",
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(16.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (note.content.isNotBlank()) {
                val plainText = RichText.toPlainText(note.content)
                val highlightedContent = buildSearchHighlightedText(plainText, searchQuery)
                Text(
                    text = highlightedContent,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    if (note.reminderTimestamp != null && !isTrash) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Alarm,
                                contentDescription = "Reminder set",
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = remember(note.reminderTimestamp) {
                                    DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault())
                                        .format(Instant.ofEpochMilli(note.reminderTimestamp).atZone(ZoneId.systemDefault()))
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(28.dp)
                            .semantics { contentDescription = "Note options" }
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (isTrash) {
                            DropdownMenuItem(
                                text = { Text("Restore") },
                                onClick = {
                                    menuExpanded = false
                                    onRestoreClick()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete permanently") },
                                onClick = {
                                    menuExpanded = false
                                    onPermanentDeleteClick()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, contentDescription = null)
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text(if (note.isPinned) "Unpin" else "Pin") },
                                onClick = {
                                    menuExpanded = false
                                    onPinClick()
                                },
                                leadingIcon = {
                                    Icon(
                                        if (note.isPinned) {
                                            Icons.Outlined.PushPin
                                        } else {
                                            Icons.Default.PushPin
                                        },
                                        contentDescription = null
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(if (note.isFavorite) "Remove favorite" else "Favorite")
                                },
                                onClick = {
                                    menuExpanded = false
                                    onFavoriteClick()
                                },
                                leadingIcon = {
                                    Icon(
                                        if (note.isFavorite) {
                                            Icons.Default.Favorite
                                        } else {
                                            Icons.Default.FavoriteBorder
                                        },
                                        contentDescription = null
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (note.isArchived) "Unarchive" else "Archive") },
                                onClick = {
                                    menuExpanded = false
                                    onArchiveClick()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Archive, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Move to trash") },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteClick()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, contentDescription = null)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatDate(timestamp: Long): String =
    Instant.ofEpochMilli(timestamp)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))

private fun formatActiveDateRange(start: Long?, end: Long?): String = when {
    start != null && end != null -> "${formatDate(start)} – ${formatDate(end)}"
    start != null -> "from ${formatDate(start)}"
    end != null -> "until ${formatDate(end)}"
    else -> "any time"
}

@Composable
private fun buildSearchHighlightedText(text: String, query: String): AnnotatedString {
    if (query.isBlank() || text.isEmpty()) return AnnotatedString(text)
    val terms = query.trim().split(WHITESPACE).filter { it.isNotBlank() }
    if (terms.isEmpty()) return AnnotatedString(text)

    val foldedText = foldForHighlight(text)
    val ranges = mutableListOf<IntRange>()
    terms.forEach { term ->
        val foldedTerm = foldForHighlight(term)
        if (foldedTerm.isEmpty()) return@forEach
        var index = foldedText.indexOf(foldedTerm)
        while (index >= 0) {
            ranges += index until (index + foldedTerm.length)
            index = foldedText.indexOf(foldedTerm, index + foldedTerm.length)
        }
    }
    if (ranges.isEmpty()) return AnnotatedString(text)

    val merged = mutableListOf<IntRange>()
    ranges.sortedBy { it.first }.forEach { range ->
        val previous = merged.lastOrNull()
        if (previous != null && range.first <= previous.last + 1) {
            merged[merged.lastIndex] = previous.first..maxOf(previous.last, range.last)
        } else {
            merged += range
        }
    }

    val highlightStyle = SpanStyle(
        background = MaterialTheme.colorScheme.primaryContainer,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        fontWeight = FontWeight.Bold
    )
    val builder = AnnotatedString.Builder()
    var cursor = 0
    merged.forEach { range ->
        if (range.first > cursor) {
            builder.append(text.substring(cursor, range.first))
        }
        builder.pushStyle(highlightStyle)
        builder.append(text.substring(range.first, range.last + 1))
        builder.pop()
        cursor = range.last + 1
    }
    if (cursor < text.length) {
        builder.append(text.substring(cursor))
    }
    return builder.toAnnotatedString()
}

/**
 * One-to-one folding (no character removal) so match offsets stay aligned with
 * the displayed string. Arabic variants are folded the same way as the search
 * normalizer without needing an index map.
 */
private fun foldForHighlight(text: String): String {
    val builder = StringBuilder(text.length)
    text.forEach { character ->
        val mapped = when (character) {
            '\u0623', '\u0625', '\u0622', '\u0671' -> '\u0627'
            '\u0649', '\u0626' -> '\u064A'
            '\u0624' -> '\u0648'
            '\u0629' -> '\u0647'
            else -> character
        }
        builder.append(mapped.lowercaseChar())
    }
    return builder.toString()
}

private val WHITESPACE = Regex("\\s+")
