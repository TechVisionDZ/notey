package com.techvisiondz.notey.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.local.NoteEntity
import com.techvisiondz.notey.data.local.FolderEntity
import com.techvisiondz.notey.data.local.TagEntity
import com.techvisiondz.notey.data.local.NoteTagCrossRef
import com.techvisiondz.notey.data.local.AttachmentEntity
import com.techvisiondz.notey.data.repository.BackupRepositoryImpl
import com.techvisiondz.notey.domain.model.RestoreStrategy
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
class BackupRepositoryTest {

    private lateinit var context: Context
    private lateinit var database: NoteyDatabase
    private lateinit var backupRepository: BackupRepositoryImpl

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase("notey-backup-test.db")
        database = Room.databaseBuilder(context, NoteyDatabase::class.java, "notey-backup-test.db")
            .allowMainThreadQueries()
            .build()
        backupRepository = BackupRepositoryImpl(context, database)
    }

    @After
    fun teardown() {
        database.close()
        context.deleteDatabase("notey-backup-test.db")
    }

    @Test
    fun `export and restore integrity preserves notes folders tags and relationships`() = runBlocking {
        val folder = FolderEntity(id = "folder-1", name = "Work", createdAt = 100L)
        val tag = TagEntity(id = "tag-1", name = "Important", createdAt = 100L)
        val note = NoteEntity(
            id = "note-1",
            title = "Project Plan",
            content = "Meeting notes with ![Image](attachment:att-1)",
            createdAt = 100L,
            updatedAt = 200L,
            isPinned = true,
            isArchived = false,
            isFavorite = true,
            isDeleted = false,
            folderId = "folder-1"
        )
        val noteTag = NoteTagCrossRef(noteId = "note-1", tagId = "tag-1")
        val attachment = AttachmentEntity(
            id = "att-1",
            noteId = "note-1",
            uri = File(context.filesDir, "test_img.jpg").apply { writeText("fake image content") }.absolutePath,
            name = "test_img.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 1024L,
            type = "IMAGE",
            createdAt = 150L
        )

        database.folderDao().insert(folder)
        database.tagDao().insert(tag)
        database.noteDao().insertNote(note)
        database.tagDao().insertNoteTags(listOf(noteTag))
        database.attachmentDao().insertAttachment(attachment)

        val outputStream = ByteArrayOutputStream()
        val exportResult = backupRepository.exportBackup(outputStream)
        assertTrue(exportResult.isSuccess)
        val manifest = exportResult.getOrThrow()
        assertEquals(1, manifest.noteCount)
        assertEquals(1, manifest.folderCount)
        assertEquals(1, manifest.tagCount)
        assertEquals(1, manifest.attachmentCount)

        database.tagDao().deleteAllNoteTags()
        database.attachmentDao().deleteAllAttachments()
        database.noteDao().deleteAllNotes()
        database.folderDao().deleteAllFolders()
        database.tagDao().deleteAllTags()

        assertTrue(database.noteDao().getAllNotes().isEmpty())

        val inputStream = ByteArrayInputStream(outputStream.toByteArray())
        val restoreResult = backupRepository.restoreBackup(inputStream, RestoreStrategy.MERGE)
        assertTrue(restoreResult.isSuccess)

        val restoredNotes = database.noteDao().getAllNotes()
        assertEquals(1, restoredNotes.size)
        val restoredNote = restoredNotes[0]
        assertEquals("note-1", restoredNote.id)
        assertEquals("Project Plan", restoredNote.title)
        assertEquals("folder-1", restoredNote.folderId)
        assertTrue(restoredNote.isPinned)
        assertTrue(restoredNote.isFavorite)

        val restoredFolders = database.folderDao().getAllFolders()
        assertEquals(1, restoredFolders.size)
        assertEquals("Work", restoredFolders[0].name)

        val restoredTags = database.tagDao().getAllTags()
        assertEquals(1, restoredTags.size)
        assertEquals("Important", restoredTags[0].name)

        val restoredAttachments = database.attachmentDao().getAllAttachments()
        assertEquals(1, restoredAttachments.size)
        assertEquals("att-1", restoredAttachments[0].id)
        assertTrue(File(restoredAttachments[0].uri).exists())
    }

    @Test
    fun `inspect backup validates manifest and missing data`() = runBlocking {
        val outputStream = ByteArrayOutputStream()
        backupRepository.exportBackup(outputStream)

        val inputStream = ByteArrayInputStream(outputStream.toByteArray())
        val inspectResult = backupRepository.inspectBackup(inputStream)
        assertTrue(inspectResult.isSuccess)
    }

    @Test
    fun `restore rejects unsupported backup version greater than 2`() = runBlocking {
        val outputStream = ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(outputStream).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry("manifest.json"))
            zip.write("""{"version":3,"appVersion":"3.0","createdAt":100}""".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(java.util.zip.ZipEntry("data.json"))
            zip.write("""{"notes":[],"folders":[],"tags":[],"noteTags":[],"attachments":[]}""".toByteArray())
            zip.closeEntry()
        }

        val inputStream = ByteArrayInputStream(outputStream.toByteArray())
        val result = backupRepository.restoreBackup(inputStream, RestoreStrategy.MERGE)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `replace strategy clears existing data before restoring`() = runBlocking {
        val outputStream = ByteArrayOutputStream()
        backupRepository.exportBackup(outputStream)

        database.noteDao().insertNote(
            NoteEntity(
                id = "old-note",
                title = "Old Note",
                content = "Old content",
                createdAt = 10L,
                updatedAt = 10L,
                isPinned = false,
                isArchived = false,
                isFavorite = false,
                isDeleted = false
            )
        )
        assertEquals(1, database.noteDao().getAllNotes().size)

        val inputStream = ByteArrayInputStream(outputStream.toByteArray())
        val result = backupRepository.restoreBackup(inputStream, RestoreStrategy.REPLACE)
        assertTrue(result.isSuccess)
        assertTrue(database.noteDao().getAllNotes().isEmpty())
    }

    @Test
    fun `backup and restore preserves reminderTimestamp`() = runBlocking {
        val futureTime = System.currentTimeMillis() + 3600_000L
        val note = NoteEntity(
            id = "reminder-note",
            title = "Meeting",
            content = "Prepare slides",
            createdAt = 100L,
            updatedAt = 200L,
            isPinned = false,
            isArchived = false,
            isFavorite = false,
            isDeleted = false,
            reminderTimestamp = futureTime
        )
        database.noteDao().insertNote(note)

        val outputStream = ByteArrayOutputStream()
        backupRepository.exportBackup(outputStream)

        database.noteDao().deleteAllNotes()

        val inputStream = ByteArrayInputStream(outputStream.toByteArray())
        val result = backupRepository.restoreBackup(inputStream, RestoreStrategy.MERGE)
        assertTrue(result.isSuccess)

        val restored = database.noteDao().getNoteById("reminder-note")
        assertNotNull(restored)
        assertEquals(futureTime, restored?.reminderTimestamp)
    }
}
