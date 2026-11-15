package com.techvisiondz.notey.feature.editor

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.techvisiondz.notey.domain.model.Attachment
import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.richtext.BlockType
import com.techvisiondz.notey.domain.richtext.RichText
import com.techvisiondz.notey.R
import com.techvisiondz.notey.ui.components.NoteyEmptyState
import com.techvisiondz.notey.ui.components.SectionLabel
import com.techvisiondz.notey.ui.components.TonalIcon
import com.techvisiondz.notey.ui.localizedDateTimeFormatter
import com.techvisiondz.notey.ui.localizedUserMessage
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    viewModel: NoteEditorViewModel,
    onClose: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    var folderMenuExpanded by remember { mutableStateOf(false) }
    var attachmentToDelete by remember { mutableStateOf<Attachment?>(null) }
    var viewingImageIndex by remember { mutableStateOf<Int?>(null) }
    val context = LocalContext.current
    val notificationDeniedMessage = stringResource(R.string.editor_notification_denied)
    val attachmentNotFoundMessage = stringResource(R.string.editor_attachment_not_found)
    val noPdfAppMessage = stringResource(R.string.editor_no_pdf_app)
    val localizedError = uiState.errorMessage?.let { localizedUserMessage(it) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        uris.forEach { uri ->
            viewModel.addAttachment(uri, AttachmentType.IMAGE)
        }
    }
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.addAttachment(it, AttachmentType.PDF) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showDateTimePicker(context, uiState.reminderTimestamp) { timestamp ->
                viewModel.setReminder(timestamp)
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(notificationDeniedMessage)
            }
        }
    }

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

    LaunchedEffect(localizedError) {
        val message = localizedError ?: return@LaunchedEffect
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

    val imageAttachments = remember(uiState.attachments) {
        uiState.attachments.filter { it.type == AttachmentType.IMAGE }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.noteId == null) {
                            stringResource(R.string.editor_new_note)
                        } else {
                            stringResource(R.string.editor_edit_note)
                        },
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
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !uiState.isSaving
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = stringResource(R.string.editor_attach_image_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        enabled = !uiState.isSaving
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = stringResource(R.string.editor_attach_pdf_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                when {
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED -> {
                                        showDateTimePicker(context, uiState.reminderTimestamp) { timestamp ->
                                            viewModel.setReminder(timestamp)
                                        }
                                    }
                                    else -> {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            } else {
                                showDateTimePicker(context, uiState.reminderTimestamp) { timestamp ->
                                    viewModel.setReminder(timestamp)
                                }
                            }
                        },
                        enabled = !uiState.isSaving
                    ) {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = stringResource(R.string.editor_set_reminder_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        FilledIconButton(
                            onClick = viewModel::save,
                            enabled = uiState.canSave,
                            modifier = Modifier.padding(start = 4.dp, end = 12.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.editor_save_cd)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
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
                    .padding(horizontal = 20.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (uiState.reminderTimestamp != null) {
                    ReminderBanner(
                        timestamp = uiState.reminderTimestamp!!,
                        onClear = { viewModel.setReminder(null) }
                    )
                }
                TextField(
                    value = uiState.title,
                    onValueChange = viewModel::onTitleChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.editor_title_hint),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    singleLine = true,
                    readOnly = uiState.isSaving,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = MaterialTheme.shapes.medium,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                        disabledContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                        focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        disabledIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TonalIcon(
                                icon = Icons.Default.Folder,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                size = 30.dp,
                                iconSize = 16.dp
                            )
                            Text(
                                text = stringResource(R.string.editor_folder_label),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Box {
                                TextButton(
                                    onClick = { folderMenuExpanded = true },
                                    enabled = !uiState.isSaving,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = uiState.folderName ?: stringResource(R.string.editor_no_folder),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                DropdownMenu(
                                    expanded = folderMenuExpanded,
                                    onDismissRequest = { folderMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.editor_no_folder)) },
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

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                        SectionLabel(text = stringResource(R.string.editor_tags_section))
                        if (uiState.tags.isEmpty()) {
                            Text(
                                text = stringResource(R.string.editor_tags_hint),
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
                                        label = {
                                            Text(
                                                text = tag.name,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        enabled = !uiState.isSaving,
                                        shape = CircleShape
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.attachments.isNotEmpty()) {
                    SectionLabel(
                        text = pluralStringResource(
                            R.plurals.editor_attachments_section,
                            uiState.attachments.size,
                            uiState.attachments.size
                        )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.attachments.forEach { attachment ->
                            AttachmentCard(
                                attachment = attachment,
                                onDelete = { attachmentToDelete = attachment },
                                onInsertInline = if (attachment.type == AttachmentType.IMAGE) {
                                    { viewModel.insertInlineImage(attachment) }
                                } else null,
                                onClick = {
                                    if (attachment.type == AttachmentType.IMAGE) {
                                        val idx = imageAttachments.indexOfFirst { it.id == attachment.id }
                                        if (idx != -1) viewingImageIndex = idx
                                    } else {
                                        val file = File(attachment.uri)
                                        if (!file.exists()) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(attachmentNotFoundMessage)
                                            }
                                        } else {
                                            runCatching {
                                                val uri = FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    file
                                                )
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/pdf")
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(intent)
                                            }.onFailure {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        noPdfAppMessage
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = viewModel::toggleBold, enabled = !uiState.isSaving) {
                            Icon(
                                Icons.Default.FormatBold,
                                contentDescription = stringResource(R.string.editor_bold),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = viewModel::toggleItalic, enabled = !uiState.isSaving) {
                            Icon(
                                Icons.Default.FormatItalic,
                                contentDescription = stringResource(R.string.editor_italic),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = viewModel::toggleUnderline, enabled = !uiState.isSaving) {
                            Icon(
                                Icons.Default.FormatUnderlined,
                                contentDescription = stringResource(R.string.editor_underline),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier
                                .height(22.dp)
                                .width(1.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        IconButton(onClick = viewModel::toggleBulletList, enabled = !uiState.isSaving) {
                            Icon(
                                Icons.AutoMirrored.Filled.FormatListBulleted,
                                contentDescription = stringResource(R.string.editor_bullet_list),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = viewModel::toggleNumberedList, enabled = !uiState.isSaving) {
                            Icon(
                                Icons.Default.FormatListNumbered,
                                contentDescription = stringResource(R.string.editor_numbered_list),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = viewModel::toggleChecklist, enabled = !uiState.isSaving) {
                            Icon(
                                Icons.Default.TaskAlt,
                                contentDescription = stringResource(R.string.editor_checklist),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                var textFieldValue by remember {
                    mutableStateOf(
                        TextFieldValue(
                            text = uiState.content,
                            selection = TextRange(
                                uiState.contentSelection.normalizedStart.coerceIn(0, uiState.content.length),
                                uiState.contentSelection.normalizedEnd.coerceIn(0, uiState.content.length)
                            )
                        )
                    )
                }

                LaunchedEffect(uiState.content, uiState.contentSelection) {
                    if (textFieldValue.text != uiState.content ||
                        textFieldValue.selection.start != uiState.contentSelection.normalizedStart ||
                        textFieldValue.selection.end != uiState.contentSelection.normalizedEnd
                    ) {
                        textFieldValue = TextFieldValue(
                            text = uiState.content,
                            selection = TextRange(
                                uiState.contentSelection.normalizedStart.coerceIn(0, uiState.content.length),
                                uiState.contentSelection.normalizedEnd.coerceIn(0, uiState.content.length)
                            )
                        )
                    }
                }

                TextField(
                    value = textFieldValue,
                    onValueChange = { newValue ->
                        textFieldValue = newValue
                        viewModel.onContentChange(newValue.text, newValue.selection.end)
                        viewModel.onSelectionChange(newValue.selection.start, newValue.selection.end)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.editor_start_writing),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    readOnly = uiState.isSaving,
                    shape = MaterialTheme.shapes.large,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                        disabledContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                        focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        disabledIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )

                val inlineImages = remember(uiState.content, uiState.attachments) {
                    RichText.parseInlineImages(uiState.content)
                }
                if (inlineImages.isNotEmpty()) {
                    SectionLabel(
                        text = stringResource(R.string.editor_inline_images),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        inlineImages.forEach { ref ->
                            val resolved = RichText.resolveAttachment(ref.target, uiState.attachments)
                            val fileExists = resolved != null && File(resolved.uri).exists()

                            Surface(
                                modifier = Modifier
                                    .width(140.dp)
                                    .height(110.dp)
                                    .then(
                                        if (resolved != null && fileExists) {
                                            Modifier.clickable {
                                                val idx = imageAttachments.indexOfFirst { it.id == resolved.id }
                                                if (idx != -1) viewingImageIndex = idx
                                            }
                                        } else Modifier
                                    ),
                                shape = MaterialTheme.shapes.medium,
                                color = if (fileExists) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                tonalElevation = 2.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        if (resolved != null && fileExists) {
                                            val bitmap = remember(resolved.uri) {
                                                decodeSampledBitmapFromFile(resolved.uri, 240, 200)
                                            }
                                            if (bitmap != null) {
                                                Image(
                                                    bitmap = bitmap.asImageBitmap(),
                                                    contentDescription = ref.altText,
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .padding(bottom = 2.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Image,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(32.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = ref.altText,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.BrokenImage,
                                                contentDescription = stringResource(R.string.editor_missing_inline_cd),
                                                modifier = Modifier.size(32.dp),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                            Text(
                                                text = stringResource(R.string.editor_missing, ref.altText),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val blocks = remember(uiState.content) { RichText.parseBlocks(uiState.content) }
                if (blocks.any { it.type == BlockType.CHECKLIST }) {
                    SectionLabel(
                        text = stringResource(R.string.editor_checklists),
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
                                            textDecoration = if (block.checked) {
                                                TextDecoration.LineThrough
                                            } else {
                                                null
                                            },
                                            color = if (block.checked) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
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

    if (viewingImageIndex != null) {
        FullScreenImageViewer(
            images = imageAttachments,
            initialIndex = viewingImageIndex!!,
            onDismiss = { viewingImageIndex = null }
        )
    }

    if (attachmentToDelete != null) {
        AlertDialog(
            onDismissRequest = { attachmentToDelete = null },
            icon = {
                TonalIcon(
                    icon = Icons.Default.Delete,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.editor_delete_attachment_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.editor_delete_attachment_body,
                        attachmentToDelete?.name.orEmpty()
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        attachmentToDelete?.let { viewModel.deleteAttachment(it.id) }
                        attachmentToDelete = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { attachmentToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            icon = {
                TonalIcon(
                    icon = Icons.Default.Close,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.editor_discard_title)) },
            text = { Text(stringResource(R.string.editor_discard_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onClose()
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.action_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.action_keep_editing))
                }
            }
        )
    }
}

@Composable
private fun AttachmentCard(
    attachment: Attachment,
    onDelete: () -> Unit,
    onInsertInline: (() -> Unit)?,
    onClick: () -> Unit
) {
    val fileExists = remember(attachment.uri) { File(attachment.uri).exists() }
    val thumbnail = remember(attachment.uri, attachment.type, fileExists) {
        if (fileExists && attachment.type == AttachmentType.IMAGE) {
            decodeSampledBitmapFromFile(attachment.uri, 420, 260)
        } else {
            null
        }
    }

    Surface(
        modifier = Modifier
            .width(156.dp)
            .height(126.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        !fileExists -> Icon(
                            imageVector = Icons.Default.BrokenImage,
                            contentDescription = stringResource(R.string.editor_missing_file),
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.error
                        )

                        attachment.type == AttachmentType.IMAGE && thumbnail != null -> Image(
                            bitmap = thumbnail.asImageBitmap(),
                            contentDescription = attachment.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        attachment.type == AttachmentType.IMAGE -> Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )

                        else -> Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = attachment.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (fileExists) formatFileSize(attachment.sizeBytes) else stringResource(R.string.common_missing),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (fileExists) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (onInsertInline != null && fileExists) {
                    AttachmentActionButton(
                        icon = Icons.Default.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.editor_insert_inline_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onInsertInline
                    )
                }
                AttachmentActionButton(
                    icon = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.editor_delete_attachment_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun AttachmentActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(26.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(15.dp),
                tint = tint
            )
        }
    }
}

@Composable
private fun FullScreenImageViewer(
    images: List<Attachment>,
    initialIndex: Int,
    onDismiss: () -> Unit
) {
    if (images.isEmpty()) return

    var currentIndex by rememberSaveable { mutableIntStateOf(initialIndex.coerceIn(0, images.lastIndex)) }
    val currentImage = images[currentIndex]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black.copy(alpha = 0.95f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                var scale by remember(currentIndex) { mutableFloatStateOf(1f) }
                var offset by remember(currentIndex) { mutableStateOf(Offset.Zero) }

                val bitmap = remember(currentImage.uri) {
                    decodeSampledBitmapFromFile(currentImage.uri, 1920, 1080)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentIndex) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                offset = if (scale > 1f) {
                                    Offset(offset.x + pan.x, offset.y + pan.y)
                                } else {
                                    Offset.Zero
                                }
                            }
                        }
                        .pointerInput(currentIndex) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.5f
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = currentImage.name,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.BrokenImage,
                                contentDescription = stringResource(R.string.editor_missing_file),
                                modifier = Modifier.size(64.dp),
                                tint = Color.White
                            )
                            Text(
                                text = stringResource(R.string.editor_image_load_failed),
                                color = Color.White,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.editor_close_viewer_cd),
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "${currentIndex + 1} / ${images.size}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.size(48.dp))
                }

                if (images.size > 1) {
                    if (currentIndex > 0) {
                        IconButton(
                            onClick = {
                                scale = 1f
                                offset = Offset.Zero
                                currentIndex -= 1
                            },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.editor_previous_image_cd),
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    if (currentIndex < images.lastIndex) {
                        IconButton(
                            onClick = {
                                scale = 1f
                                offset = Offset.Zero
                                currentIndex += 1
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = stringResource(R.string.editor_next_image_cd),
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingNote(
    modifier: Modifier,
    onClose: () -> Unit
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        NoteyEmptyState(
            icon = Icons.AutoMirrored.Filled.Notes,
            title = stringResource(R.string.editor_missing_note_title),
            body = stringResource(R.string.editor_missing_note_body),
            actionLabel = stringResource(R.string.editor_go_back),
            onAction = onClose
        )
    }
}

private fun decodeSampledBitmapFromFile(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
    if (!File(path).exists()) return null
    return runCatching {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
        options.inJustDecodeBounds = false
        BitmapFactory.decodeFile(path, options)
    }.getOrNull()
}

private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
    val height = options.outHeight
    val width = options.outWidth
    var inSampleSize = 1

    if (height > reqHeight || width > reqWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}

private fun formatFileSize(sizeBytes: Long): String {
    if (sizeBytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    val digitGroups = (Math.log10(sizeBytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
    val value = sizeBytes / Math.pow(1024.0, digitGroups.toDouble())
    return if (digitGroups == 0) "$sizeBytes B" else String.format(Locale.US, "%.1f %s", value, units[digitGroups])
}

private fun showDateTimePicker(
    context: android.content.Context,
    initialTimestamp: Long?,
    onSelected: (Long) -> Unit
) {
    val calendar = Calendar.getInstance()
    initialTimestamp?.let { calendar.timeInMillis = it }

    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    val selectedCalendar = Calendar.getInstance().apply {
                        set(year, month, dayOfMonth, hourOfDay, minute, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val triggerAt = selectedCalendar.timeInMillis
                    if (triggerAt <= System.currentTimeMillis()) {
                        Toast.makeText(context, context.getString(R.string.editor_past_reminder), Toast.LENGTH_SHORT).show()
                    } else {
                        onSelected(triggerAt)
                    }
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                false
            ).show()
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}

@Composable
private fun ReminderBanner(
    timestamp: Long,
    onClear: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { localizedDateTimeFormatter("MMMdyyyyHm", locale) }
    val timeText = remember(timestamp) {
        Instant.ofEpochMilli(timestamp)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TonalIcon(
                icon = Icons.Default.Alarm,
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
                size = 32.dp,
                iconSize = 17.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                SectionLabel(
                    text = stringResource(R.string.editor_reminder_label),
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f)
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.editor_remove_reminder_cd),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}
