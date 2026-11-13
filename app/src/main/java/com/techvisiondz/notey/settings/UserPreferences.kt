package com.techvisiondz.notey.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** How Notey picks the colour scheme. */
enum class AppTheme(val storageValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStorage(value: String?): AppTheme =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

/**
 * The languages Notey ships translations for.
 *
 * English is the default so the app always has a complete set of resources,
 * even on devices whose system language is not one of the supported ones.
 */
enum class AppLanguage(val languageTag: String) {
    ENGLISH("en"),
    ARABIC("ar"),
    FRENCH("fr"),
    RUSSIAN("ru");

    val locale: Locale
        get() = Locale.forLanguageTag(languageTag)

    companion object {
        fun fromStorage(value: String?): AppLanguage =
            entries.firstOrNull { it.languageTag == value } ?: ENGLISH
    }
}

/**
 * Small, synchronous preference store for the handful of user choices that are
 * needed before Compose starts (theme and language). Everything lives in a
 * private SharedPreferences file, consistent with the app's local-only design.
 */
class UserPreferences(context: Context) {

    private val preferences = context
        .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(
        AppTheme.fromStorage(preferences.getString(KEY_THEME, null))
    )
    val theme: StateFlow<AppTheme> = _theme.asStateFlow()

    private val _language = MutableStateFlow(
        AppLanguage.fromStorage(preferences.getString(KEY_LANGUAGE, null))
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    fun setTheme(theme: AppTheme) {
        if (_theme.value == theme) return
        preferences.edit().putString(KEY_THEME, theme.storageValue).apply()
        _theme.value = theme
    }

    fun setLanguage(language: AppLanguage) {
        if (_language.value == language) return
        // Commit synchronously: the activity is recreated immediately after.
        preferences.edit().putString(KEY_LANGUAGE, language.languageTag).commit()
        _language.value = language
    }

    private companion object {
        const val FILE_NAME = "notey_settings"
        const val KEY_THEME = "theme"
        const val KEY_LANGUAGE = "language"
    }
}