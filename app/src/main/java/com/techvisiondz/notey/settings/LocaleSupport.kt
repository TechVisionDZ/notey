package com.techvisiondz.notey.settings

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Applies the stored language to a context.
 *
 * Notey uses plain Android resources, so overriding the base context before the
 * activity is created is enough to make every `stringResource`, plural and
 * layout-direction decision follow the selected language. `Locale.setDefault`
 * also keeps `DateTimeFormatter` and `SimpleDateFormat` instances in sync.
 */
fun Context.withAppLanguage(language: AppLanguage): Context {
    val locale = language.locale
    Locale.setDefault(locale)
    val configuration = Configuration(resources.configuration)
    configuration.setLocale(locale)
    configuration.setLayoutDirection(locale)
    return createConfigurationContext(configuration)
}