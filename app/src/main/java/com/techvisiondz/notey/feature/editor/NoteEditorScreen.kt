package com.techvisiondz.notey.feature.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Checkbox
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.techvisiondz.notey.domain.richtext.BlockType
import com.techvisiondz.notey.domain.richtext.RichText
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    viewModel: NoteEditorViewModel,
    onClose: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    var folderMenuExpanded by remember { mutableStateOf(false) }

    val requestClose = {
        if (uiState.hasChanges) {
            showDiscardDialog = true
        } else {
            onClose()
        }
    }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            viewModel.consumeSaved()
            onClose()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message,
            withDismissAction = true,
            duration = SnackbarDuration.Long
        )
        viewModel.dismissError()
    }

    BackHandler(enabled = !uiState.isSaving) {
        requestClose()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.noteId == null) "New note" else "Edit note",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = requestClose,
                        enabled = !uiState.isSaving
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(
                            onClick = viewModel::save,
                            enabled = uiState.canSave
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Save note"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        when {
            uiState.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            uiState.isMissing -> MissingNote(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                onClose = onClose
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = viewModel::onTitleChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Title") },
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    singleLine = true,
                    readOnly = uiState.isSaving,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = MaterialTheme.shapes.medium
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Folder",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Box {
                        TextButton(
                            onClick = { folderMenuExpanded = true },
                            enabled = !uiState.isSaving
                        ) {
                            Text(uiState.folderName ?: "No folder")
                        }
                        DropdownMenu(
                            expanded = folderMenuExpanded,
                            onDismissRequest = { folderMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("No folder") },
                                onClick = {
                                    folderMenuExpanded = false
                                    viewModel.onFolderSelected(null)
                                }
                            )
                            uiState.folders.forEach { folder ->
                                DropdownMenuItem(
                                    text = { Text(folder.name) },
                                    onClick = {
                                        folderMenuExpanded = false
                                        viewModel.onFolderSelected(folder.id)
                                    }
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Tags",
                    style = MaterialTheme.typography.labelLarge
                )
                if (uiState.tags.isEmpty()) {
                    Text(
                        text = "Create tags from the home screen to organize notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.tags.forEach { tag ->
                            FilterChip(
                                selected = tag.id in uiState.selectedTagIds,
                                onClick = { viewModel.toggleTag(tag.id) },
                                label = { Text(tag.name) },
                                enabled = !uiState.isSaving
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = viewModel::toggleBold, enabled = !uiState.isSaving) {
                            Icon(Icons.Default.FormatBold, contentDescription = "Bold")
                        }
                        IconButton(onClick = viewModel::toggleItalic, enabled = !uiState.isSaving) {
                            Icon(Icons.Default.FormatItalic, contentDescription = "Italic")
                        }
                        IconButton(onClick = viewModel::toggleUnderline, enabled = !uiState.isSaving) {
                            Icon(Icons.Default.FormatUnderlined, contentDescription = "Underline")
                        }
                        HorizontalDivider(
                            modifier = Modifier
                                .height(24.dp)
                                .width(1.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        IconButton(onClick = viewModel::toggleBulletList, enabled = !uiState.isSaving) {
                            Icon(Icons.Default.FormatListBulleted, contentDescription = "Bullet list")
                        }
                        IconButton(onClick = viewModel::toggleNumberedList, enabled = !uiState.isSaving) {
                            Icon(Icons.Default.FormatListNumbered, contentDescription = "Numbered list")
                        }
                        IconButton(onClick = viewModel::toggleChecklist, enabled = !uiState.isSaving) {
                            Icon(Icons.Default.TaskAlt, contentDescription = "Checklist")
                        }
                    }
                }

                val textFieldValue = remember(uiState.content, uiState.contentSelection) {
                    TextFieldValue(
                        text = uiState.content,
                        selection = TextRange(
                            uiState.contentSelection.normalizedStart.coerceIn(0, uiState.content.length),
                            uiState.contentSelection.normalizedEnd.coerceIn(0, uiState.content.length)
                        )
                    )
                }

                OutlinedTextField(
                    value = textFieldValue,
                    onValueChange = { newValue ->
                        viewModel.onContentChange(newValue.text, newValue.selection.end)
                        viewModel.onSelectionChange(newValue.selection.start, newValue.selection.end)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    placeholder = { Text("Start writing...") },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    readOnly = uiState.isSaving,
                    shape = MaterialTheme.shapes.medium
                )

                val blocks = remember(uiState.content) { RichText.parseBlocks(uiState.content) }
                if (blocks.any { it.type == BlockType.CHECKLIST }) {
                    Text(
                        text = "Checklists",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val lines = uiState.content.split('\n')
                        lines.forEachIndexed { index, line ->
                            if (RichText.isChecklistLine(uiState.content, index)) {
                                val block = RichText.parseBlocks(line).firstOrNull()
                                if (block != null && block.type == BlockType.CHECKLIST) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Checkbox(
                                            checked = block.checked,
                                            onCheckedChange = { viewModel.toggleChecklistItem(index) },
                                            enabled = !uiState.isSaving
                                        )
                                        Text(
                                            text = block.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("Your edits will be lost.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onClose()
                    }
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep editing")
                }
            }
        )
    }
}

@Composable
private fun MissingNote(
    modifier: Modifier,
    onClose: () -> Unit
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "This note no longer exists.",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        TextButton(onClick = onClose) {
            Text("Go back")
        }
    }
}
