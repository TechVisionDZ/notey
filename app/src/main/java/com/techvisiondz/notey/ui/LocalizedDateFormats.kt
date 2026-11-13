package com.techvisiondz.notey.ui

import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Builds a formatter from a locale-agnostic skeleton (for example "MMMdyyyy")
 * using the platform's best pattern for the active locale. This keeps date and
 * time order, separators and connectors correct without hardcoded English.
 */
internal fun localizedDateTimeFormatter(
    skeleton: String,
    locale: Locale = Locale.getDefault()
): DateTimeFormatter = DateTimeFormatter.ofPattern(
    android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton),
    locale
)