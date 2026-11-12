package com.techvisiondz.notey.data

import com.techvisiondz.notey.data.local.toDomain
import com.techvisiondz.notey.data.local.toEntity
import com.techvisiondz.notey.domain.model.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteMappingTest {

    @Test
    fun `note entity mapping preserves every field`() {
        val note = Note(
            id = "note-123",
            title = "Shopping",
            content = "Milk\nBread",
            createdAt = 1_000L,
            updatedAt = 2_000L,
            isPinned = true,
            isArchived = true,
            isFavorite = true,
            isDeleted = true,
            folderId = "folder-1"
        )

        val entity = note.toEntity()

        assertEquals(note.id, entity.id)
        assertEquals(note.title, entity.title)
        assertEquals(note.content, entity.content)
        assertEquals(note.createdAt, entity.createdAt)
        assertEquals(note.updatedAt, entity.updatedAt)
        assertTrue(entity.isPinned)
        assertTrue(entity.isArchived)
        assertTrue(entity.isFavorite)
        assertTrue(entity.isDeleted)
        assertEquals("folder-1", entity.folderId)

        assertEquals(note, entity.toDomain())
    }

    @Test
    fun `mapping booleans false survives round trip`() {
        val note = Note(
            id = "note-456",
            title = "",
            content = "Only content",
            createdAt = 10L,
            updatedAt = 20L,
            isPinned = false,
            isArchived = false,
            isFavorite = false,
            isDeleted = false
        )

        val mapped = note.toEntity().toDomain()

        assertEquals(note, mapped)
        assertFalse(mapped.isPinned)
        assertFalse(mapped.isArchived)
        assertFalse(mapped.isFavorite)
        assertFalse(mapped.isDeleted)
    }

    @Test
    fun `new note has safe defaults`() {
        val note = Note()

        assertTrue(note.id.isNotBlank())
        assertEquals("", note.title)
        assertEquals("", note.content)
        assertTrue(note.createdAt > 0L)
        assertTrue(note.updatedAt > 0L)
        assertFalse(note.isPinned)
        assertFalse(note.isArchived)
        assertFalse(note.isFavorite)
        assertFalse(note.isDeleted)
        assertNull(note.folderId)
    }
}
