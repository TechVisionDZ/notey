package com.techvisiondz.notey.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.repository.NoteRepositoryImpl
import com.techvisiondz.notey.data.repository.OrganizationRepositoryImpl
import com.techvisiondz.notey.domain.model.Folder
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.repository.NoteRepository
import com.techvisiondz.notey.domain.repository.OrganizationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Verifies that database migrations preserve existing data correctly.
 */
@RunWith(RobolectricTestRunner::class)
class DatabaseMigrationTest {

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
    fun `migration from 1 to 2 preserves notes and adds organization`() = runBlocking {
        createVersion1Database()

        val database = Room.databaseBuilder(context, NoteyDatabase::class.java, DATABASE_NAME)
            .addMigrations(NoteyDatabase.MIGRATION_1_2, NoteyDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val noteDao = database.noteDao()
            val legacy = noteDao.getNoteById("legacy")
            assertEquals("Existing note", legacy?.title)
            assertEquals("Survives migration", legacy?.content)
            assertNull(legacy?.folderId)

            val noteRepository: NoteRepository = NoteRepositoryImpl(
                noteDao = noteDao,
                ioDispatcher = Dispatchers.Unconfined
            )
            val organization: OrganizationRepository = OrganizationRepositoryImpl(
                database = database,
                ioDispatcher = Dispatchers.Unconfined
            )

            val folder: Folder = organization.createFolder("Migrated folder")!!
            organization.assignNoteToFolder("legacy", folder.id)
            assertEquals(folder.id, noteRepository.getNoteById("legacy")?.folderId)
            assertEquals(
                listOf("legacy"),
                noteRepository.observeNotes("", NoteFilter.ALL, folder.id, null)
                    .first().map { it.id }
            )

            val tag = organization.createTag("Migrated tag")!!
            noteRepository.saveNote(
                noteRepository.getNoteById("legacy")!!.copy(title = "Existing note")
            )
            organization.setNoteTags("legacy", setOf(tag.id))
            assertEquals(
                listOf("Migrated tag"),
                organization.observeTagsForNote("legacy").first().map { it.name }
            )
        } finally {
            database.close()
        }
    }

    @Test
    fun `reopening migrated database keeps notes and folder links`() = runBlocking {
        createVersion1Database()

        var database = openWithMigration()
        val folder = OrganizationRepositoryImpl(
            database = database,
            ioDispatcher = Dispatchers.Unconfined
        ).createFolder("Work")!!
        OrganizationRepositoryImpl(
            database = database,
            ioDispatcher = Dispatchers.Unconfined
        ).assignNoteToFolder("legacy", folder.id)
        database.close()

        database = openWithMigration()
        try {
            val note = database.noteDao().getNoteById("legacy")
            assertEquals("Existing note", note?.title)
            assertEquals(folder.id, note?.folderId)
        } finally {
            database.close()
        }
    }

    @Test
    fun `migration from 2 to 3 adds attachments table and preserves notes`() = runBlocking {
        createVersion1Database()

        val v2Db = Room.databaseBuilder(context, NoteyDatabase::class.java, DATABASE_NAME)
            .addMigrations(NoteyDatabase.MIGRATION_1_2, NoteyDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        v2Db.noteDao().getNoteById("legacy")
        v2Db.close()

        val v3Db = Room.databaseBuilder(context, NoteyDatabase::class.java, DATABASE_NAME)
            .addMigrations(NoteyDatabase.MIGRATION_1_2, NoteyDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val note = v3Db.noteDao().getNoteById("legacy")
            assertEquals("Existing note", note?.title)

            v3Db.attachmentDao().insertAttachment(
                com.techvisiondz.notey.data.local.AttachmentEntity(
                    id = "att-1",
                    noteId = "legacy",
                    uri = "/fake/path.jpg",
                    name = "photo.jpg",
                    mimeType = "image/jpeg",
                    sizeBytes = 1024L,
                    type = "IMAGE",
                    createdAt = System.currentTimeMillis()
                )
            )
            val attachments = v3Db.attachmentDao().getAttachmentsForNote("legacy")
            assertEquals(1, attachments.size)
            assertEquals("photo.jpg", attachments.single().name)
        } finally {
            v3Db.close()
        }
    }

    private fun openWithMigration(): NoteyDatabase =
        Room.databaseBuilder(context, NoteyDatabase::class.java, DATABASE_NAME)
            .addMigrations(NoteyDatabase.MIGRATION_1_2, NoteyDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

    private fun createVersion1Database() {
        val file = context.getDatabasePath(DATABASE_NAME)
        file.parentFile?.mkdirs()
        val database = SQLiteDatabase.openOrCreateDatabase(file, null)
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `notes` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `content` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                `isPinned` INTEGER NOT NULL,
                `isArchived` INTEGER NOT NULL,
                `isFavorite` INTEGER NOT NULL,
                `isDeleted` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_notes_isDeleted` ON `notes` (`isDeleted`)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_notes_isArchived` ON `notes` (`isArchived`)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_notes_isFavorite` ON `notes` (`isFavorite`)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_notes_updatedAt` ON `notes` (`updatedAt`)"
        )
        database.execSQL(
            """
            INSERT INTO `notes`
                (`id`, `title`, `content`, `createdAt`, `updatedAt`,
                 `isPinned`, `isArchived`, `isFavorite`, `isDeleted`)
            VALUES
                ('legacy', 'Existing note', 'Survives migration', 1000, 2000, 0, 0, 1, 0)
            """.trimIndent()
        )
        database.version = 1
        database.close()
    }

    private companion object {
        const val DATABASE_NAME = "notey-migration-test.db"
    }
}
