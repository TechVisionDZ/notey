package com.techvisiondz.notey

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.techvisiondz.notey.settings.AppTheme
import com.techvisiondz.notey.settings.UserPreferences
import com.techvisiondz.notey.settings.withAppLanguage
import com.techvisiondz.notey.ui.NoteyApp
import com.techvisiondz.notey.ui.theme.NoteyTheme

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val language = UserPreferences(newBase).language.value
        super.attachBaseContext(newBase.withAppLanguage(language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        presentContent(intent?.getStringExtra("note_id"))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val initialNoteId = intent.getStringExtra("note_id")
        if (initialNoteId != null) {
            presentContent(initialNoteId)
        }
    }

    private fun presentContent(initialNoteId: String?) {
        val container = (application as NoteyApplication).container
        setContent {
            val appTheme by container.userPreferences.theme.collectAsState()
            val darkTheme = when (appTheme) {
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
                AppTheme.SYSTEM -> isSystemInDarkTheme()
            }

            // Keep system bar icon contrast correct when the in-app theme changes.
            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { darkTheme }
                )
            }

            NoteyTheme(darkTheme = darkTheme) {
                NoteyApp(container, initialNoteId)
            }
        }
    }
}
