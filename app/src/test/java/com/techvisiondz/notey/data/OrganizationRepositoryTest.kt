package com.techvisiondz.notey.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.repository.NoteRepositoryImpl
import com.techvisiondz.notey.data.repository.OrganizationRepositoryImpl
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.repository.NoteRepository
import com.techvisiondz.notey.domain.repository.OrganizationRepository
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
class OrganizationRepositoryTest {

    private lateinit var database: NoteyDatabase
    private lateinit var repository: OrganizationRepository
    private lateinit var noteRepository: NoteRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, NoteyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = OrganizationRepositoryImpl(
            database = database,
            ioDispatcher = Dispatchers.Unconfined
        )
        noteRepository = NoteRepositoryImpl(
            noteDao = database.noteDao(),
            ioDispatcher = Dispatchers.Unconfined
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun createAndRenameFolder() = runBlocking {
        val folder = repository.createFolder("  Work  ")!!
        assertEquals("Work", folder.name)

        assertTrue(repository.renameFolder(folder.id, "Projects"))
        assertEquals(listOf("Projects"), repository.observeFolders().first().map { it.name })

        assertNull(repository.createFolder("   "))
        assertNull(repository.createFolder("projects"))
        assertFalse(repository.renameFolder(folder.id, "  "))
    }

    @Test
    fun deleteFolderKeepsItsNotesAndUnfilesThem() = runBlocking {
        val folder = repository.createFolder("Work")!!
        noteRepository.saveNote(testNote(id = "keep", title = "Keep me"))
        repository.assignNoteToFolder("keep", folder.id)

        repository.deleteFolder(folder.id)

        val stored = noteRepository.getNoteById("keep")
        assertEquals("Keep me", stored?.title)
        assertNull(stored?.folderId)
        assertTrue(repository.observeFolders().first().isEmpty())
    }

    @Test
    fun notesCanMoveBetweenFolders() = runBlocking {
        val first = repository.createFolder("First")!!
        val second = repository.createFolder("Second")!!
        noteRepository.saveNote(testNote(id = "note"))

        repository.assignNoteToFolder("note", first.id)
        assertEquals(
            listOf("note"),
            noteRepository.observeNotes("", NoteFilter.ALL, first.id, null)
                .first().map { it.id }
        )

        repository.assignNoteToFolder("note", second.id)
        assertTrue(
            noteRepository.observeNotes("", NoteFilter.ALL, first.id, null).first().isEmpty()
        )
        assertEquals(
            listOf("note"),
            noteRepository.observeNotes("", NoteFilter.ALL, second.id, null)
                .first().map { it.id }
        )
    }

    @Test
    fun queryWithoutFolderFilterStillReturnsEveryNote() = runBlocking {
        val folder = repository.createFolder("Work")!!
        noteRepository.saveNote(testNote(id = "filed"))
        noteRepository.saveNote(testNote(id = "unfiled"))
        repository.assignNoteToFolder("filed", folder.id)

        val unfiled = noteRepository.observeNotes("", NoteFilter.ALL, null, null).first()
        assertEquals(setOf("filed", "unfiled"), unfiled.map { it.id }.toSet())
    }

    @Test
    fun tagsCanBeAssignedRemovedAndRenamed() = runBlocking {
        val work = repository.createTag("Work")!!
        val urgent = repository.createTag("Urgent")!!
        noteRepository.saveNote(testNote(id = "note"))

        repository.setNoteTags("note", setOf(work.id, urgent.id))
        assertEquals(
            setOf("Urgent", "Work"),
            repository.observeTagsForNote("note").first().map { it.name }.toSet()
        )

        assertTrue(repository.renameTag(work.id, "Office"))
        assertEquals(
            setOf("Office", "Urgent"),
            repository.observeTagsForNote("note").first().map { it.name }.toSet()
        )

        repository.setNoteTags("note", setOf(urgent.id))
        assertEquals(
            listOf("Urgent"),
            repository.observeTagsForNote("note").first().map { it.name }
        )
    }

    @Test
    fun duplicateTagNamesAreRejected() = runBlocking {
        repository.createTag("Work")

        assertNull(repository.createTag("work"))
        assertNull(repository.createTag("  "))
    }

    @Test
    fun deletingTagRemovesItFromEveryNote() = runBlocking {
        val work = repository.createTag("Work")!!
        val urgent = repository.createTag("Urgent")!!
        noteRepository.saveNote(testNote(id = "one"))
        noteRepository.saveNote(testNote(id = "two"))
        repository.setNoteTags("one", setOf(work.id, urgent.id))
        repository.setNoteTags("two", setOf(work.id))

        repository.deleteTag(work.id)

        assertEquals(
            listOf("Urgent"),
            repository.observeTagsForNote("one").first().map { it.name }
        )
        assertTrue(repository.observeTagsForNote("two").first().isEmpty())
        assertEquals(listOf("Urgent"), repository.observeTags().first().map { it.name })
    }

    @Test
    fun noteQueryFiltersByTagAndCombinesWithFolder() = runBlocking {
        val folder = repository.createFolder("Work")!!
        val tag = repository.createTag("Urgent")!!
        noteRepository.saveNote(testNote(id = "match", title = "Kotlin"))
        noteRepository.saveNote(testNote(id = "other", title = "Kotlin"))
        repository.assignNoteToFolder("match", folder.id)
        repository.assignNoteToFolder("other", folder.id)
        repository.setNoteTags("match", setOf(tag.id))

        assertEquals(
            listOf("match"),
            noteRepository.observeNotes("kotlin", NoteFilter.ALL, null, tag.id)
                .first().map { it.id }
        )
        assertEquals(
            listOf("match"),
            noteRepository.observeNotes("", NoteFilter.ALL, folder.id, tag.id)
                .first().map { it.id }
        )
        assertEquals(
            setOf("match", "other"),
            noteRepository.observeNotes("", NoteFilter.ALL, folder.id, null)
                .first().map { it.id }.toSet()
        )
    }

    @Test
    fun deletingNoteCascadesTagLinks() = runBlocking {
        val tag = repository.createTag("Work")!!
        noteRepository.saveNote(testNote(id = "note"))
        repository.setNoteTags("note", setOf(tag.id))

        noteRepository.permanentlyDelete("note")

        assertTrue(repository.observeTagsForNote("note").first().isEmpty())
        assertEquals(listOf("Work"), repository.observeTags().first().map { it.name })
    }
}
