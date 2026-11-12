package com.techvisiondz.notey.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.local.toEntity
import com.techvisiondz.notey.testing.testNote
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Verifies that notes survive a database close/reopen cycle, which approximates
 * an app restart on device (SQLite file persistence rather than in-memory).
 */
@RunWith(RobolectricTestRunner::class)
class NotePersistenceTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
    }

    @After
    fun teardown() {
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun `notes and flags survive database reopen`() = runBlocking {
        var database = openDatabase()
        database.noteDao().insertNote(
            testNote(
                id = "persisted",
                title = "Persisted note",
                content = "Still here",
                isPinned = true,
                isFavorite = true
            ).toEntity()
        )
        database.close()

        database = openDatabase()
        try {
            val note = database.noteDao().getNoteById("persisted")
            assertEquals("Persisted note", note?.title)
            assertEquals("Still here", note?.content)
            assertTrue(note?.isPinned == true)
            assertTrue(note?.isFavorite == true)
        } finally {
            database.close()
        }
    }

    private fun openDatabase(): NoteyDatabase =
        Room.databaseBuilder(context, NoteyDatabase::class.java, DATABASE_NAME)
            .allowMainThreadQueries()
            .build()

    private companion object {
        const val DATABASE_NAME = "notey-persistence-test.db"
    }
}
