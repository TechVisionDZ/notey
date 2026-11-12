package com.techvisiondz.notey.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techvisiondz.notey.data.local.NoteDao
import com.techvisiondz.notey.data.local.NoteEntity
import com.techvisiondz.notey.data.local.NoteyDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NoteDaoTest {
    private lateinit var database: NoteyDatabase
    private lateinit var noteDao: NoteDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, NoteyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        noteDao = database.noteDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun insertAndObserveActiveNotes() = runBlocking {
        val entity = NoteEntity(
            id = "1",
            title = "Note 1",
            content = "Content 1",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            isPinned = false,
            isArchived = false,
            isFavorite = false,
            isDeleted = false
        )
        noteDao.insertNote(entity)

        val notes = noteDao.observeActiveNotes().first()
        assertEquals(1, notes.size)
        assertEquals("Note 1", notes[0].title)
    }

    @Test
    fun softDeleteAndTrashObservation() = runBlocking {
        val entity = NoteEntity(
            id = "2",
            title = "Note 2",
            content = "Content 2",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            isPinned = false,
            isArchived = false,
            isFavorite = false,
            isDeleted = false
        )
        noteDao.insertNote(entity)
        noteDao.setDeleted("2", true)

        val activeNotes = noteDao.observeActiveNotes().first()
        assertEquals(0, activeNotes.size)

        val trashNotes = noteDao.observeTrashNotes().first()
        assertEquals(1, trashNotes.size)
        assertEquals("Note 2", trashNotes[0].title)
    }
}
