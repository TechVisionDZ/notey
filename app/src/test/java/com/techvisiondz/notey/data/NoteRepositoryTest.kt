package com.techvisiondz.notey.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.repository.NoteRepositoryImpl
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.repository.NoteRepository
import com.techvisiondz.notey.testing.testNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NoteRepositoryTest {

    private lateinit var database: NoteyDatabase
    private lateinit var repository: NoteRepository
    private var clock: Long = 10_000L

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, NoteyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = NoteRepositoryImpl(
            noteDao = database.noteDao(),
            ioDispatcher = Dispatchers.Unconfined,
            now = { clock }
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun saveAndObserveNotes() = runBlocking {
        repository.saveNote(testNote(id = "1", title = "First"))
        repository.saveNote(testNote(id = "2", title = "Second"))

        val active = repository.observeActiveNotes().first()

        assertEquals(2, active.size)
        assertTrue(active.any { it.title == "First" })
        assertTrue(active.any { it.title == "Second" })
        assertEquals("First", repository.getNoteById("1")?.title)
    }

    @Test
    fun updateNoteAppliesRepositoryTimestamp() = runBlocking {
        repository.saveNote(testNote(id = "1", title = "Before", updatedAt = 1_000L))
        clock = 20_000L

        repository.updateNote(testNote(id = "1", title = "After", content = "Body"))

        val updated = repository.getNoteById("1")!!
        assertEquals("After", updated.title)
        assertEquals(20_000L, updated.updatedAt)
        assertEquals(1_000L, updated.createdAt)
    }

    @Test
    fun softDeleteAndRestoreMoveNoteBetweenLists() = runBlocking {
        repository.saveNote(testNote(id = "1"))
        clock = 11_000L

        repository.moveToTrash("1")

        assertEquals(0, repository.observeActiveNotes().first().size)
        assertEquals(1, repository.observeTrashNotes().first().size)
        assertEquals(11_000L, repository.observeTrashNotes().first().single().updatedAt)

        clock = 12_000L
        repository.restoreFromTrash("1")

        assertEquals(1, repository.observeActiveNotes().first().size)
        assertEquals(0, repository.observeTrashNotes().first().size)
        assertEquals(12_000L, repository.observeActiveNotes().first().single().updatedAt)
    }

    @Test
    fun permanentDeleteRemovesTheNote() = runBlocking {
        repository.saveNote(testNote(id = "1"))

        repository.permanentlyDelete("1")

        assertNull(repository.getNoteById("1"))
        assertEquals(0, repository.observeActiveNotes().first().size)
    }

    @Test
    fun pinFavoriteAndArchiveFlagsPersist() = runBlocking {
        repository.saveNote(testNote(id = "1"))
        clock = 13_000L

        repository.setPinned("1", true)
        repository.setFavorite("1", true)
        repository.setArchived("1", true)

        val note = repository.getNoteById("1")!!
        assertTrue(note.isPinned)
        assertTrue(note.isFavorite)
        assertTrue(note.isArchived)
        assertEquals(13_000L, note.updatedAt)
        assertEquals(0, repository.observeActiveNotes().first().size)
        assertEquals(1, repository.observeArchivedNotes().first().size)
        assertEquals(0, repository.observeFavoriteNotes().first().size)

        repository.setArchived("1", false)
        repository.setPinned("1", false)
        repository.setFavorite("1", false)

        val restored = repository.getNoteById("1")!!
        assertFalse(restored.isPinned)
        assertFalse(restored.isFavorite)
        assertFalse(restored.isArchived)
    }

    @Test
    fun searchIsCaseInsensitiveAcrossTitleAndContent() = runBlocking {
        repository.saveNote(
            testNote(id = "title", title = "Kotlin Notes", content = "Coroutines")
        )
        repository.saveNote(
            testNote(id = "content", title = "Android", content = "Room and KOTLIN")
        )
        repository.saveNote(testNote(id = "other", title = "Cooking", content = "Soup"))

        val lowercase = repository.searchNotes("kotlin").first().map { it.id }.toSet()
        val uppercase = repository.searchNotes("KOTLIN").first().map { it.id }.toSet()

        assertEquals(setOf("title", "content"), lowercase)
        assertEquals(lowercase, uppercase)
    }

    @Test
    fun filteredSearchOnlyReturnsMatchingSection() = runBlocking {
        repository.saveNote(testNote(id = "active", title = "Kotlin"))
        repository.saveNote(testNote(id = "archived", title = "Kotlin", isArchived = true))
        repository.saveNote(testNote(id = "favorite", title = "Kotlin", isFavorite = true))
        repository.saveNote(testNote(id = "trash", title = "Kotlin", isDeleted = true))

        assertEquals(
            setOf("active", "favorite"),
            repository.searchNotes("kotlin", NoteFilter.ALL).first().map { it.id }.toSet()
        )
        assertEquals(
            listOf("favorite"),
            repository.searchNotes("kotlin", NoteFilter.FAVORITES).first().map { it.id }
        )
        assertEquals(
            listOf("archived"),
            repository.searchNotes("kotlin", NoteFilter.ARCHIVED).first().map { it.id }
        )
        assertEquals(
            listOf("trash"),
            repository.searchNotes("kotlin", NoteFilter.TRASH).first().map { it.id }
        )
    }

    @Test
    fun clearTrashRemovesOnlyDeletedNotes() = runBlocking {
        repository.saveNote(testNote(id = "active"))
        repository.saveNote(testNote(id = "trash-1", isDeleted = true))
        repository.saveNote(testNote(id = "trash-2", isDeleted = true))

        repository.clearTrash()

        assertEquals(0, repository.observeTrashNotes().first().size)
        assertEquals(listOf("active"), repository.observeActiveNotes().first().map { it.id })
    }

    @Test
    fun pinnedNotesAppearFirstInActiveList() = runBlocking {
        repository.saveNote(testNote(id = "plain", updatedAt = 5_000L))
        repository.saveNote(
            testNote(id = "pinned", updatedAt = 1_000L, isPinned = true)
        )

        assertEquals(
            listOf("pinned", "plain"),
            repository.observeActiveNotes().first().map { it.id }
        )
    }

    @Test
    fun saveWithExistingIdReplacesNote() = runBlocking {
        repository.saveNote(testNote(id = "1", title = "Old"))
        repository.saveNote(testNote(id = "1", title = "New"))

        val all = repository.observeActiveNotes().first()
        assertEquals(1, all.size)
        assertEquals("New", all.single().title)
    }

    @Test
    fun noteModelWithDefaultsCanBeSaved() = runBlocking {
        val note = Note(title = "Default note")
        repository.saveNote(note)

        val loaded = repository.getNoteById(note.id)
        assertEquals(note, loaded)
    }
}
