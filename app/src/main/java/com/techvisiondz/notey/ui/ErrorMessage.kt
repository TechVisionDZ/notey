package com.techvisiondz.notey.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.techvisiondz.notey.R

/** Converts an unexpected failure into a message suitable for a snackbar. */
internal fun Throwable.toUserMessage(): String =
    localizedMessage?.takeIf { it.isNotBlank() }
        ?: "Something went wrong. Please try again."

/**
 * ViewModels keep stable English messages so their behaviour is testable and
 * independent of Android resources. The UI maps the known ones to localized
 * text and leaves anything else (for example a system-provided message) as-is.
 */
@Composable
fun localizedUserMessage(message: String): String = when (message) {
    "Database read failed",
    "Database write failed",
    "Database read/write failed" -> stringResource(R.string.error_database)

    "A note needs a title or some content." -> stringResource(R.string.editor_error_empty)
    "This note no longer exists." -> stringResource(R.string.editor_error_missing)
    "Unable to save this note." -> stringResource(R.string.editor_error_save)
    "Something went wrong. Please try again." -> stringResource(R.string.error_generic)
    else -> message
}
