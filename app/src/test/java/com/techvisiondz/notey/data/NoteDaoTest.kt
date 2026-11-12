package com.techvisiondz.notey.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techvisiondz.notey.data.local.NoteDao
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.local.toEntity
import com.techvisiondz.notey.testing.testNote
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        noteDao.insertNote(testNote(id = "1", title = "Note 1").toEntity())

        val notes = noteDao.observeActiveNotes().first()

        assertEquals(1, notes.size)
        assertEquals("Note 1", notes[0].title)
    }

    @Test
    fun softDeleteMovesNoteToTrashAndRestoreBringsItBack() = runBlocking {
        noteDao.insertNote(testNote(id = "2", title = "Note 2").toEntity())

        noteDao.setDeleted(id = "2", isDeleted = true, updatedAt = 3_000L)

        assertEquals(0, noteDao.observeActiveNotes().first().size)
        assertEquals(1, noteDao.observeTrashNotes().first().size)
        assertEquals("Note 2", noteDao.observeTrashNotes().first()[0].title)

        noteDao.setDeleted(id = "2", isDeleted = false, updatedAt = 4_000L)

        assertEquals(1, noteDao.observeActiveNotes().first().size)
        assertEquals(0, noteDao.observeTrashNotes().first().size)
    }

    @Test
    fun archivedAndFavoriteQueriesAreIndependent() = runBlocking {
        noteDao.insertNote(testNote(id = "favorite", isFavorite = true).toEntity())
        noteDao.insertNote(
            testNote(id = "archived", isArchived = true, isFavorite = true).toEntity()
        )
        noteDao.insertNote(testNote(id = "plain").toEntity())

        assertEquals(listOf("favorite"), noteDao.observeFavoriteNotes().first().map { it.id })
        assertEquals(listOf("archived"), noteDao.observeArchivedNotes().first().map { it.id })
        assertEquals(
            setOf("favorite", "plain"),
            noteDao.observeActiveNotes().first().map { it.id }.toSet()
        )
    }

    @Test
    fun searchMatchesTitleAndContentCaseInsensitively() = runBlocking {
        noteDao.insertNote(
            testNote(
                id = "title-match",
                title = "Kotlin Coroutines",
                content = "Learn about flows"
            ).toEntity()
        )
        noteDao.insertNote(
            testNote(
                id = "content-match",
                title = "Android",
                content = "Room uses KOTLIN and Compose"
            ).toEntity()
        )
        noteDao.insertNote(
            testNote(id = "no-match", title = "Cooking", content = "Pasta").toEntity()
        )

        val lowerCase = noteDao.searchActiveNotes("kotlin").first().map { it.id }.toSet()
        val upperCase = noteDao.searchActiveNotes("KOTLIN").first().map { it.id }.toSet()

        assertEquals(setOf("title-match", "content-match"), lowerCase)
        assertEquals(lowerCase, upperCase)
    }

    @Test
    fun searchRespectsCurrentSection() = runBlocking {
        noteDao.insertNote(testNote(id = "active", title = "Kotlin").toEntity())
        noteDao.insertNote(
            testNote(id = "archived", title = "Kotlin notes", isArchived = true).toEntity()
        )
        noteDao.insertNote(
            testNote(id = "trash", title = "Kotlin trash", isDeleted = true).toEntity()
        )

        assertEquals(
            listOf("active"),
            noteDao.searchActiveNotes("kotlin").first().map { it.id }
        )
        assertEquals(
            listOf("archived"),
            noteDao.searchArchivedNotes("kotlin").first().map { it.id }
        )
        assertEquals(
            listOf("trash"),
            noteDao.searchTrashNotes("kotlin").first().map { it.id }
        )
        assertEquals(
            setOf("active", "archived"),
            noteDao.searchNotes("kotlin").first().map { it.id }.toSet()
        )
    }

    @Test
    fun pinnedNotesAreOrderedFirstThenByUpdatedAt() = runBlocking {
        noteDao.insertNote(
            testNote(id = "old", updatedAt = 1_000L).toEntity()
        )
        noteDao.insertNote(
            testNote(id = "new", updatedAt = 3_000L).toEntity()
        )
        noteDao.insertNote(
            testNote(id = "pinned", updatedAt = 2_000L, isPinned = true).toEntity()
        )

        val orderedIds = noteDao.observeActiveNotes().first().map { it.id }

        assertEquals(listOf("pinned", "new", "old"), orderedIds)
    }

    @Test
    fun permanentDeleteRemovesOnlyTheSelectedNote() = runBlocking {
        noteDao.insertNote(testNote(id = "keep").toEntity())
        noteDao.insertNote(testNote(id = "delete", isDeleted = true).toEntity())

        noteDao.permanentlyDelete("delete")

        assertEquals(1, noteDao.observeActiveNotes().first().size)
        assertNull(noteDao.getNoteById("delete"))
        assertEquals(0, noteDao.observeTrashNotes().first().size)
    }

    @Test
    fun clearTrashRemovesEveryDeletedNote() = runBlocking {
        noteDao.insertNote(testNote(id = "keep").toEntity())
        noteDao.insertNote(testNote(id = "trash-1", isDeleted = true).toEntity())
        noteDao.insertNote(testNote(id = "trash-2", isDeleted = true).toEntity())

        noteDao.clearTrash()

        assertEquals(0, noteDao.observeTrashNotes().first().size)
        assertEquals(1, noteDao.observeActiveNotes().first().size)
    }

    @Test
    fun updateWritesAllEditableFields() = runBlocking {
        noteDao.insertNote(testNote(id = "edit", title = "Old", content = "Old body").toEntity())

        noteDao.updateNote(
            testNote(
                id = "edit",
                title = "New",
                content = "New body",
                updatedAt = 9_000L
            ).toEntity()
        )

        val updated = noteDao.getNoteById("edit")!!
        assertEquals("New", updated.title)
        assertEquals("New body", updated.content)
        assertEquals(9_000L, updated.updatedAt)
    }
}
