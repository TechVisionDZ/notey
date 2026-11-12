package com.techvisiondz.notey.ui

/** Converts an unexpected failure into a message suitable for a snackbar. */
internal fun Throwable.toUserMessage(): String =
    localizedMessage?.takeIf { it.isNotBlank() }
        ?: "Something went wrong. Please try again."
