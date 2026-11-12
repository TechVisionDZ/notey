package com.techvisiondz.notey.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.local.toEntity
import com.techvisiondz.notey.data.repository.AttachmentRepositoryImpl
import com.techvisiondz.notey.testing.testNote
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AttachmentRepositoryTest {

    private lateinit var context: Context
    private lateinit var database: NoteyDatabase
    private lateinit var repository: AttachmentRepositoryImpl

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase("notey-attachment-test.db")
        database = Room.databaseBuilder(context, NoteyDatabase::class.java, "notey-attachment-test.db")
            .allowMainThreadQueries()
            .build()
        repository = AttachmentRepositoryImpl(context, database.attachmentDao())
    }

    @After
    fun teardown() {
        database.close()
        context.deleteDatabase("notey-attachment-test.db")
    }

    @Test
    fun `delete note cascades and deletes attachments`() = runBlocking {
        val note = testNote(id = "note-1")
        database.noteDao().insertNote(note.toEntity())

        database.attachmentDao().insertAttachment(
            com.techvisiondz.notey.data.local.AttachmentEntity(
                id = "att-1",
                noteId = "note-1",
                uri = "/fake/uri",
                name = "file.pdf",
                mimeType = "application/pdf",
                sizeBytes = 500L,
                type = "PDF",
                createdAt = 100L
            )
        )

        assertEquals(1, database.attachmentDao().getAttachmentsForNote("note-1").size)

        database.noteDao().permanentlyDelete("note-1")
        assertTrue(database.attachmentDao().getAttachmentsForNote("note-1").isEmpty())
    }
}
