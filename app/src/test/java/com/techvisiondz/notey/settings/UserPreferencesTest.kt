package com.techvisiondz.notey.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UserPreferencesTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `defaults to system theme and English`() {
        val preferences = UserPreferences(context)

        assertEquals(AppTheme.SYSTEM, preferences.theme.value)
        assertEquals(AppLanguage.ENGLISH, preferences.language.value)
    }

    @Test
    fun `theme and language survive a new instance`() {
        UserPreferences(context).apply {
            setTheme(AppTheme.DARK)
            setLanguage(AppLanguage.ARABIC)
        }

        val restored = UserPreferences(context)

        assertEquals(AppTheme.DARK, restored.theme.value)
        assertEquals(AppLanguage.ARABIC, restored.language.value)
    }

    @Test
    fun `stored values map back to enums and unknown values fall back`() {
        assertEquals(AppTheme.LIGHT, AppTheme.fromStorage("light"))
        assertEquals(AppTheme.SYSTEM, AppTheme.fromStorage("unknown"))
        assertEquals(AppTheme.SYSTEM, AppTheme.fromStorage(null))

        assertEquals(AppLanguage.FRENCH, AppLanguage.fromStorage("fr"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromStorage("de"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromStorage(null))
    }
}