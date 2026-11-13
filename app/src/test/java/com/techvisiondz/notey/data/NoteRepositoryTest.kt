package com.techvisiondz.notey.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techvisiondz.notey.data.local.AttachmentEntity
import com.techvisiondz.notey.data.local.FolderEntity
import com.techvisiondz.notey.data.local.NoteTagCrossRef
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.local.TagEntity
import com.techvisiondz.notey.data.repository.NoteRepositoryImpl
import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.model.Note
import com.techvisiondz.notey.domain.model.NoteFilter
import com.techvisiondz.notey.domain.model.NoteSortOrder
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

    @Test
    fun organizedNotesSupportEverySortOrder() = runBlocking {
        repository.saveNote(
            testNote(id = "beta", title = "Beta", createdAt = 2_000L, updatedAt = 1_000L)
        )
        repository.saveNote(
            testNote(id = "alpha", title = "alpha", createdAt = 1_000L, updatedAt = 3_000L)
        )
        repository.saveNote(
            testNote(id = "gamma", title = "Gamma", createdAt = 3_000L, updatedAt = 2_000L)
        )

        fun ids(order: NoteSortOrder): List<String> = runBlocking {
            repository.observeNotes("", NoteFilter.ALL, null, null, order)
                .first().map { it.id }
        }

        assertEquals(
            listOf("alpha", "gamma", "beta"),
            ids(NoteSortOrder.RECENTLY_MODIFIED)
        )
        assertEquals(
            listOf("gamma", "beta", "alpha"),
            ids(NoteSortOrder.RECENTLY_CREATED)
        )
        assertEquals(
            listOf("alpha", "beta", "gamma"),
            ids(NoteSortOrder.TITLE_ASCENDING)
        )
        assertEquals(
            listOf("gamma", "beta", "alpha"),
            ids(NoteSortOrder.TITLE_DESCENDING)
        )
    }

    @Test
    fun pinnedNotesStayFirstForTitleSortInAllAndFavorites() = runBlocking {
        repository.saveNote(
            testNote(id = "pinned", title = "Zulu", isPinned = true, isFavorite = true)
        )
        repository.saveNote(testNote(id = "plain", title = "Alpha", isFavorite = true))
        repository.saveNote(
            testNote(
                id = "archived-pinned",
                title = "Zulu",
                isPinned = true,
                isArchived = true
            )
        )
        repository.saveNote(testNote(id = "archived", title = "Alpha", isArchived = true))

        assertEquals(
            listOf("pinned", "plain"),
            repository.observeNotes(
                "", NoteFilter.ALL, null, null, NoteSortOrder.TITLE_ASCENDING
            ).first().map { it.id }
        )
        assertEquals(
            listOf("pinned", "plain"),
            repository.observeNotes(
                "", NoteFilter.FAVORITES, null, null, NoteSortOrder.TITLE_ASCENDING
            ).first().map { it.id }
        )
        assertEquals(
            listOf("archived", "archived-pinned"),
            repository.observeNotes(
                "", NoteFilter.ARCHIVED, null, null, NoteSortOrder.TITLE_ASCENDING
            ).first().map { it.id }
        )
    }

    @Test
    fun sortingWorksWithSearchFolderAndTagFilters() = runBlocking {
        repository.saveNote(
            testNote(id = "zebra", title = "Zebra note", folderId = "work")
        )
        repository.saveNote(
            testNote(id = "apple", title = "Apple note", folderId = "work")
        )
        repository.saveNote(
            testNote(id = "other", title = "Apple other", folderId = "work")
        )
        repository.saveNote(testNote(id = "unfiled", title = "Apple note"))

        database.tagDao().insert(TagEntity(id = "urgent", name = "Urgent", createdAt = 1_000L))
        database.tagDao().insertNoteTags(
            listOf(NoteTagCrossRef(noteId = "apple", tagId = "urgent"))
        )

        assertEquals(
            listOf("apple", "zebra"),
            repository.observeNotes(
                "note", NoteFilter.ALL, "work", null, NoteSortOrder.TITLE_ASCENDING
            ).first().map { it.id }
        )
        assertEquals(
            listOf("apple"),
            repository.observeNotes(
                "", NoteFilter.ALL, "work", "urgent", NoteSortOrder.TITLE_DESCENDING
            ).first().map { it.id }
        )
        assertEquals(
            listOf("zebra", "apple"),
            repository.observeNotes(
                "note", NoteFilter.ALL, "work", null, NoteSortOrder.TITLE_DESCENDING
            ).first().map { it.id }
        )
    }

    @Test
    fun advancedSearchMatchesMarkdownTermsAndFolderAndTagNames() = runBlocking {
        database.folderDao().insert(FolderEntity(id = "work", name = "Work Projects", createdAt = 1_000L))
        database.tagDao().insert(TagEntity(id = "urgent", name = "Urgent", createdAt = 1_000L))
        repository.saveNote(
            testNote(
                id = "match",
                title = "Ideas",
                content = "This is **bold** text and *italic* idea",
                folderId = "work"
            )
        )
        database.tagDao().insertNoteTags(listOf(NoteTagCrossRef(noteId = "match", tagId = "urgent")))
        repository.saveNote(testNote(id = "other", title = "Other", content = "Nothing here"))

        assertEquals(
            listOf("match"),
            repository.observeAdvancedNotes(query = "bold text").first().map { it.id }
        )
        assertEquals(
            listOf("match"),
            repository.observeAdvancedNotes(query = "projects").first().map { it.id }
        )
        assertEquals(
            listOf("match"),
            repository.observeAdvancedNotes(query = "urgent").first().map { it.id }
        )
        assertEquals(
            emptyList<String>(),
            repository.observeAdvancedNotes(query = "bold missing").first().map { it.id }
        )
    }

    @Test
    fun advancedSearchHandlesArabicLetterVariants() = runBlocking {
        repository.saveNote(testNote(id = "arabic", title = "ملاحظة", content = "أحمد يشري حليب"))
        repository.saveNote(testNote(id = "other", title = "Another", content = "Nothing"))

        assertEquals(
            listOf("arabic"),
            repository.observeAdvancedNotes(query = "احمد").first().map { it.id }
        )
        assertEquals(
            listOf("arabic"),
            repository.observeAdvancedNotes(query = "حلي").first().map { it.id }
        )
    }

    @Test
    fun advancedFiltersCombineFolderTagFlagsAttachmentsAndDates() = runBlocking {
        database.folderDao().insert(FolderEntity(id = "work", name = "Work", createdAt = 1_000L))
        database.tagDao().insert(TagEntity(id = "urgent", name = "Urgent", createdAt = 1_000L))
        repository.saveNote(
            Note(
                id = "match",
                title = "Target",
                content = "Content",
                createdAt = 2_000L,
                updatedAt = 3_000L,
                isFavorite = true,
                isPinned = true,
                folderId = "work",
                reminderTimestamp = 50_000L
            )
        )
        repository.saveNote(
            Note(
                id = "wrong-folder",
                title = "Target",
                content = "Content",
                createdAt = 2_000L,
                updatedAt = 3_000L,
                isFavorite = true,
                isPinned = true,
                folderId = "personal",
                reminderTimestamp = 50_000L
            )
        )
        database.tagDao().insertNoteTags(
            listOf(
                NoteTagCrossRef(noteId = "match", tagId = "urgent"),
                NoteTagCrossRef(noteId = "wrong-folder", tagId = "urgent")
            )
        )
        database.attachmentDao().insertAttachment(
            AttachmentEntity(
                id = "image",
                noteId = "match",
                uri = "/tmp/missing-image.jpg",
                name = "image.jpg",
                mimeType = "image/jpeg",
                sizeBytes = 10L,
                type = AttachmentType.IMAGE.name,
                createdAt = 1_000L
            )
        )

        val combined = repository.observeAdvancedNotes(
            filter = NoteFilter.ALL,
            folderId = "work",
            selectedTagIds = setOf("urgent"),
            onlyFavorites = true,
            onlyPinned = true,
            hasAttachments = true,
            attachmentType = AttachmentType.IMAGE,
            hasReminders = true,
            createdAfter = 1_000L,
            createdBefore = 5_000L,
            updatedAfter = 1_000L,
            updatedBefore = 5_000L
        ).first()

        assertEquals(listOf("match"), combined.map { it.id })
        assertEquals(
            emptyList<String>(),
            repository.observeAdvancedNotes(
                folderId = "work",
                hasAttachments = true,
                attachmentType = AttachmentType.PDF
            ).first().map { it.id }
        )
    }

    @Test
    fun advancedSearchKeepsArchivedAndTrashedNotesInTheirSections() = runBlocking {
        repository.saveNote(testNote(id = "active", title = "Kotlin active"))
        repository.saveNote(testNote(id = "archived", title = "Kotlin archived", isArchived = true))
        repository.saveNote(testNote(id = "trash", title = "Kotlin trash", isDeleted = true))

        assertEquals(
            listOf("active"),
            repository.observeAdvancedNotes(query = "kotlin", filter = NoteFilter.ALL)
                .first().map { it.id }
        )
        assertEquals(
            listOf("archived"),
            repository.observeAdvancedNotes(query = "kotlin", filter = NoteFilter.ARCHIVED)
                .first().map { it.id }
        )
        assertEquals(
            listOf("trash"),
            repository.observeAdvancedNotes(query = "kotlin", filter = NoteFilter.TRASH)
                .first().map { it.id }
        )
    }

    @Test
    fun advancedSortingSupportsEveryNewOrder() = runBlocking {
        repository.saveNote(
            testNote(id = "a", title = "Alpha", createdAt = 1_000L, updatedAt = 3_000L)
        )
        repository.saveNote(
            testNote(id = "b", title = "Beta", createdAt = 3_000L, updatedAt = 1_000L)
        )
        repository.saveNote(
            testNote(id = "p", title = "Pinned", createdAt = 2_000L, updatedAt = 2_000L, isPinned = true)
        )
        repository.saveNote(
            Note(
                id = "r",
                title = "Reminder",
                content = "Body",
                createdAt = 500L,
                updatedAt = 500L,
                reminderTimestamp = 9_000L
            )
        )

        fun ids(order: NoteSortOrder): List<String> = runBlocking {
            repository.observeAdvancedNotes(sortOrder = order).first().map { it.id }
        }

        assertEquals(listOf("p", "r", "b", "a"), ids(NoteSortOrder.OLDEST_MODIFIED))
        assertEquals(listOf("p", "r", "a", "b"), ids(NoteSortOrder.OLDEST_CREATED))
        assertEquals("p", ids(NoteSortOrder.PINNED_FIRST).first())
        assertEquals("r", ids(NoteSortOrder.REMINDERS_FIRST).first())
    }

    @Test
    fun advancedDateRangesAndEmptyResults() = runBlocking {
        repository.saveNote(
            testNote(id = "early", createdAt = 1_000L, updatedAt = 1_000L)
        )
        repository.saveNote(
            testNote(id = "late", createdAt = 3_000L, updatedAt = 4_000L)
        )

        assertEquals(
            listOf("late"),
            repository.observeAdvancedNotes(createdAfter = 2_000L, createdBefore = 5_000L)
                .first().map { it.id }
        )
        assertEquals(
            listOf("late"),
            repository.observeAdvancedNotes(updatedAfter = 2_000L)
                .first().map { it.id }
        )
        assertEquals(
            emptyList<String>(),
            repository.observeAdvancedNotes(query = "no-such-note").first().map { it.id }
        )
    }
}
