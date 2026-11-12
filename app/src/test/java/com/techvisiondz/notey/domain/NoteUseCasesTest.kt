package com.techvisiondz.notey.domain

import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.usecase.ClearTrashUseCase
import com.techvisiondz.notey.domain.usecase.CreateNoteUseCase
import com.techvisiondz.notey.domain.usecase.MoveNoteToTrashUseCase
import com.techvisiondz.notey.domain.usecase.ObserveNotesUseCase
import com.techvisiondz.notey.domain.usecase.PermanentlyDeleteNoteUseCase
import com.techvisiondz.notey.domain.usecase.RestoreNoteUseCase
import com.techvisiondz.notey.domain.usecase.ToggleArchiveUseCase
import com.techvisiondz.notey.domain.usecase.ToggleFavoriteUseCase
import com.techvisiondz.notey.domain.usecase.TogglePinUseCase
import com.techvisiondz.notey.domain.usecase.UpdateNoteUseCase
import com.techvisiondz.notey.testing.FakeNoteRepository
import com.techvisiondz.notey.testing.testNote
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteUseCasesTest {

    @Test
    fun `create note trims title and uses injected time and id`() = runTest {
        val repository = FakeNoteRepository()
        val useCase = CreateNoteUseCase(
            repository = repository,
            now = { 42_000L },
            newId = { "generated-id" }
        )

        val note = useCase(title = "  Shopping  ", content = "Milk")

        assertNotNull(note)
        assertEquals("generated-id", note!!.id)
        assertEquals("Shopping", note.title)
        assertEquals("Milk", note.content)
        assertEquals(42_000L, note.createdAt)
        assertEquals(42_000L, note.updatedAt)
        assertEquals(listOf(note), repository.notes)
    }

    @Test
    fun `blank note is not created`() = runTest {
        val repository = FakeNoteRepository()
        val useCase = CreateNoteUseCase(repository)

        val note = useCase(title = "   ", content = "\n")

        assertNull(note)
        assertTrue(repository.notes.isEmpty())
    }

    @Test
    fun `update note preserves identity flags and creation time`() = runTest {
        val original = testNote(
            id = "note-1",
            title = "Old",
            content = "Old body",
            createdAt = 1_000L,
            isPinned = true,
            isFavorite = true
        )
        val repository = FakeNoteRepository(listOf(original))
        repository.now = 99_000L
        val useCase = UpdateNoteUseCase(repository)

        val updated = useCase(id = "note-1", title = " New ", content = "New body")

        assertTrue(updated)
        val stored = repository.notes.single()
        assertEquals("note-1", stored.id)
        assertEquals("New", stored.title)
        assertEquals("New body", stored.content)
        assertEquals(1_000L, stored.createdAt)
        assertEquals(99_000L, stored.updatedAt)
        assertTrue(stored.isPinned)
        assertTrue(stored.isFavorite)
    }

    @Test
    fun `update note rejects blank content and missing note`() = runTest {
        val repository = FakeNoteRepository(listOf(testNote(id = "note-1")))
        val useCase = UpdateNoteUseCase(repository)

        assertFalse(useCase(id = "note-1", title = " ", content = " "))
        assertFalse(useCase(id = "missing", title = "Title", content = "Body"))
        assertEquals("Title", repository.notes.single().title)
    }

    @Test
    fun `trash restore permanent delete and clear trash follow expected lifecycle`() = runTest {
        val repository = FakeNoteRepository(listOf(testNote(id = "note-1")))

        MoveNoteToTrashUseCase(repository)("note-1")
        assertTrue(repository.notes.single().isDeleted)

        RestoreNoteUseCase(repository)("note-1")
        assertFalse(repository.notes.single().isDeleted)

        PermanentlyDeleteNoteUseCase(repository)("note-1")
        assertTrue(repository.notes.isEmpty())

        repository.saveNote(testNote(id = "trash-1", isDeleted = true))
        repository.saveNote(testNote(id = "trash-2", isDeleted = true))
        repository.saveNote(testNote(id = "active"))
        ClearTrashUseCase(repository)()
        assertEquals(listOf("active"), repository.notes.map { it.id })
    }

    @Test
    fun `toggle use cases flip each flag`() = runTest {
        val repository = FakeNoteRepository(listOf(testNote(id = "note-1")))
        val note = repository.notes.single()

        TogglePinUseCase(repository)(note)
        ToggleFavoriteUseCase(repository)(note)
        ToggleArchiveUseCase(repository)(note)

        val updated = repository.notes.single()
        assertTrue(updated.isPinned)
        assertTrue(updated.isFavorite)
        assertTrue(updated.isArchived)

        TogglePinUseCase(repository)(updated)
        ToggleFavoriteUseCase(repository)(updated)
        ToggleArchiveUseCase(repository)(updated)

        val restored = repository.notes.single()
        assertFalse(restored.isPinned)
        assertFalse(restored.isFavorite)
        assertFalse(restored.isArchived)
    }

    @Test
    fun `observe notes selects the requested section`() = runTest {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "active"),
                testNote(id = "favorite", isFavorite = true),
                testNote(id = "archived", isArchived = true),
                testNote(id = "trash", isDeleted = true)
            )
        )
        val useCase = ObserveNotesUseCase(repository)

        assertEquals(
            setOf("active", "favorite"),
            useCase(query = "", filter = NoteFilter.ALL).first().map { it.id }.toSet()
        )
        assertEquals(
            listOf("favorite"),
            useCase(query = "", filter = NoteFilter.FAVORITES).first().map { it.id }
        )
        assertEquals(
            listOf("archived"),
            useCase(query = "", filter = NoteFilter.ARCHIVED).first().map { it.id }
        )
        assertEquals(
            listOf("trash"),
            useCase(query = "", filter = NoteFilter.TRASH).first().map { it.id }
        )
    }

    @Test
    fun `observe notes trims search and respects filter`() = runTest {
        val repository = FakeNoteRepository(
            listOf(
                testNote(id = "active", title = "Kotlin", content = "Flows"),
                testNote(id = "archived", title = "Kotlin", content = "Room", isArchived = true),
                testNote(id = "trash", title = "Kotlin", content = "Old", isDeleted = true)
            )
        )
        val useCase = ObserveNotesUseCase(repository)

        assertEquals(
            listOf("active"),
            useCase(query = "  KOTLIN  ", filter = NoteFilter.ALL).first().map { it.id }
        )
        assertEquals(
            listOf("archived"),
            useCase(query = "room", filter = NoteFilter.ARCHIVED).first().map { it.id }
        )
        assertEquals(
            listOf("trash"),
            useCase(query = "old", filter = NoteFilter.TRASH).first().map { it.id }
        )
    }
}
