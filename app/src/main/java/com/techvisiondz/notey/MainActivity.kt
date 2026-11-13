package com.techvisiondz.notey

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.techvisiondz.notey.ui.NoteyApp
import com.techvisiondz.notey.ui.theme.NoteyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as NoteyApplication).container
        val initialNoteId = intent?.getStringExtra("note_id")
        setContent {
            NoteyTheme {
                NoteyApp(container, initialNoteId)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val initialNoteId = intent.getStringExtra("note_id")
        if (initialNoteId != null) {
            val container = (application as NoteyApplication).container
            setContent {
                NoteyTheme {
                    NoteyApp(container, initialNoteId)
                }
            }
        }
    }
}
