package com.techvisiondz.notey.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
import com.techvisiondz.notey.domain.model.Tag
import com.techvisiondz.notey.ui.components.BrandMark
import com.techvisiondz.notey.ui.components.NoteyEmptyState
import com.techvisiondz.notey.ui.components.SectionLabel
import com.techvisiondz.notey.ui.components.TonalIcon
import com.techvisiondz.notey.ui.components.pressScale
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
                                letterSpacing = 0.8.sp,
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
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = onCreateNote,
                    modifier = Modifier.semantics {
                        contentDescription = "Create new note"
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = "New note",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 6.dp,
                        pressedElevation = 2.dp
                    )
                )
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
                    TextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                text = "Search notes, folders, tags…",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = viewModel::clearSearch) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { keyboardController?.hide() }
                        ),
                        shape = CircleShape,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                            unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                            disabledIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                            cursorColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    FilledTonalIconButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier.size(52.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        BadgedBox(
                            badge = {
                                if (uiState.activeFilterCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Text(uiState.activeFilterCount.toString())
                                    }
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

                AnimatedVisibility(
                    visible = uiState.activeFilterCount > 0,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel(text = "FILTERS")
                        if (uiState.selectedFolderId != null) {
                            val folderName = uiState.folders.firstOrNull { it.id == uiState.selectedFolderId }?.name ?: "Folder"
                            ActiveFilterChip(
                                text = "Folder: $folderName",
                                onClick = { viewModel.setFolderFilter(null) }
                            )
                        }
                        uiState.selectedTagIds.forEach { tagId ->
                            val tagName = uiState.tags.firstOrNull { it.id == tagId }?.name ?: "Tag"
                            ActiveFilterChip(
                                text = "Tag: $tagName",
                                onClick = { viewModel.toggleTagFilter(tagId) }
                            )
                        }
                        if (uiState.onlyFavorites) {
                            ActiveFilterChip(
                                text = "Favorites",
                                onClick = { viewModel.setOnlyFavorites(false) }
                            )
                        }
                        if (uiState.onlyPinned) {
                            ActiveFilterChip(
                                text = "Pinned",
                                onClick = { viewModel.setOnlyPinned(false) }
                            )
                        }
                        if (uiState.hasAttachments) {
                            val attachmentLabel = when (uiState.attachmentType) {
                                AttachmentType.IMAGE -> "Images"
                                AttachmentType.PDF -> "PDFs"
                                null -> "Attachments"
                            }
                            ActiveFilterChip(
                                text = attachmentLabel,
                                onClick = { viewModel.setHasAttachments(false) }
                            )
                        }
                        if (uiState.hasReminders) {
                            ActiveFilterChip(
                                text = "Reminders",
                                onClick = { viewModel.setHasReminders(false) }
                            )
                        }
                        if (uiState.createdAfter != null || uiState.createdBefore != null) {
                            ActiveFilterChip(
                                text = "Created: ${formatActiveDateRange(uiState.createdAfter, uiState.createdBefore)}",
                                onClick = { viewModel.setCreatedDateRange(null, null) }
                            )
                        }
                        if (uiState.updatedAfter != null || uiState.updatedBefore != null) {
                            ActiveFilterChip(
                                text = "Modified: ${formatActiveDateRange(uiState.updatedAfter, uiState.updatedBefore)}",
                                onClick = { viewModel.setUpdatedDateRange(null, null) }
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
                        onCreateNote = onCreateNote,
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
                        contentPadding = PaddingValues(bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalItemSpacing = 12.dp
                    ) {
                        items(uiState.notes, key = { it.id }) { note ->
                            NoteCard(
                                note = note,
                                modifier = Modifier.animateItem(),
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
            icon = {
                TonalIcon(
                    icon = Icons.Default.Delete,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            },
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
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete forever")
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
            icon = {
                TonalIcon(
                    icon = Icons.Default.Delete,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Empty trash?") },
            text = { Text("All notes in Trash will be removed forever.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmptyTrashDialog = false
                        viewModel.clearTrash()
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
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

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BrandMark(size = 46.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Notey",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Local-first notes",
                        style = MaterialTheme.typography.labelMedium,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.size(8.dp))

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

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TonalIcon(
                        icon = Icons.Default.Security,
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        size = 36.dp,
                        iconSize = 18.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Stored on this device",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "No cloud. No tracking. Just your notes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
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
            .padding(start = 28.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionLabel(text = text.uppercase(LocalConfiguration.current.locales[0]))
        if (onAction != null) {
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Text("Manage", style = MaterialTheme.typography.labelMedium)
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
        modifier = Modifier.padding(horizontal = 12.dp),
        shape = MaterialTheme.shapes.medium,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
            unselectedContainerColor = MaterialTheme.colorScheme.surface,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurface
        )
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
private fun ActiveFilterChip(
    text: String,
    onClick: () -> Unit
) {
    InputChip(
        selected = true,
        onClick = onClick,
        label = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium
            )
        },
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove filter",
                modifier = Modifier.size(14.dp)
            )
        },
        shape = CircleShape,
        colors = InputChipDefaults.inputChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTrailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    )
}

@Composable
private fun SortControl(
    sortOrder: NoteSortOrder,
    onSortSelected: (NoteSortOrder) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        TextButton(
            onClick = { expanded = true },
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Sort,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = sortOrder.label(),
                style = MaterialTheme.typography.labelMedium
            )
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
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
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
        icon = {
            TonalIcon(
                icon = Icons.Default.Folder,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        },
        title = { Text("Organize notes") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionLabel(text = "FOLDERS")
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SectionLabel(text = "TAGS")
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
            icon = {
                TonalIcon(
                    icon = Icons.Default.Delete,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            },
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
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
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
            icon = {
                TonalIcon(
                    icon = Icons.Default.Delete,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            },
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
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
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
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeWidth = 3.dp
            )
            Text(
                text = "Gathering your notes…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ColumnScope.EmptyState(
    filter: NoteFilter,
    isSearching: Boolean,
    hasFilters: Boolean,
    onClearFilters: () -> Unit,
    onCreateNote: () -> Unit,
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
            Icons.AutoMirrored.Filled.Notes,
            "A blank page awaits",
            "Capture a thought, a list, or a plan. Everything stays on this device."
        )
    }

    val showClearAction = isSearching || hasFilters
    val showCreateAction = !showClearAction && destinationName == null &&
        filter == NoteFilter.ALL

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        contentAlignment = Alignment.Center
    ) {
        NoteyEmptyState(
            icon = icon,
            title = title,
            body = body,
            actionLabel = when {
                showClearAction -> "Clear search & filters"
                showCreateAction -> "Create a note"
                else -> null
            },
            onAction = when {
                showClearAction -> onClearFilters
                showCreateAction -> onCreateNote
                else -> null
            }
        )
    }
}

@Composable
private fun NoteCard(
    note: Note,
    modifier: Modifier = Modifier,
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
    val interactionSource = remember { MutableInteractionSource() }

    val isPinned = note.isPinned && !isTrash
    val isFavorite = note.isFavorite && !isTrash
    val reminderTimestamp = note.reminderTimestamp
    val isOverdue = reminderTimestamp != null && !isTrash &&
        reminderTimestamp < System.currentTimeMillis()

    val containerColor = when {
        isTrash -> MaterialTheme.colorScheme.surfaceContainer
        note.isArchived -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val border = if (isPinned) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    } else {
        null
    }

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = MaterialTheme.shapes.large,
        border = border,
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isPinned) 2.dp else 0.dp,
            pressedElevation = 3.dp
        ),
        interactionSource = interactionSource
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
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
                if (isPinned) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "Pinned",
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(15.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Favorite",
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(15.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (note.content.isNotBlank()) {
                val plainText = RichText.toPlainText(note.content)
                val highlightedContent = buildSearchHighlightedText(plainText, searchQuery)
                Text(
                    text = highlightedContent,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                        alpha = if (note.isArchived && !isTrash) 0.75f else 1f
                    ),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (note.isArchived && !isTrash) {
                        Icon(
                            imageVector = Icons.Default.Archive,
                            contentDescription = "Archived",
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (reminderTimestamp != null && !isTrash) {
                        val reminderText = remember(reminderTimestamp) {
                            DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault())
                                .format(
                                    Instant.ofEpochMilli(reminderTimestamp)
                                        .atZone(ZoneId.systemDefault())
                                )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (isOverdue) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Alarm,
                                    contentDescription = if (isOverdue) {
                                        "Overdue reminder"
                                    } else {
                                        "Reminder set"
                                    },
                                    modifier = Modifier.size(11.dp),
                                    tint = if (isOverdue) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                Text(
                                    text = reminderText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOverdue) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(30.dp)
                            .semantics { contentDescription = "Note options" }
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                                text = {
                                    Text(
                                        text = "Delete permanently",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onPermanentDeleteClick()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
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
                                text = {
                                    Text(
                                        text = "Move to trash",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteClick()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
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
