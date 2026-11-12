package com.techvisiondz.notey.data

import com.techvisiondz.notey.data.local.toDomain
import com.techvisiondz.notey.data.local.toEntity
import com.techvisiondz.notey.domain.model.Note
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteMappingTest {
    @Test
    fun testNoteEntityMapping() {
        val note = Note(
            id = "123",
            title = "Test Title",
            content = "Test Content",
            createdAt = 1000L,
            updatedAt = 2000L,
            isPinned = true,
            isArchived = false,
            isFavorite = true,
            isDeleted = false
        )

        val entity = note.toEntity()
        assertEquals(note.id, entity.id)
        assertEquals(note.title, entity.title)
        assertEquals(note.content, entity.content)
        assertEquals(note.isPinned, entity.isPinned)

        val mappedNote = entity.toDomain()
        assertEquals(note, mappedNote)
    }
}
