package com.techvisiondz.notey.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.local.NoteTagCrossRef
import com.techvisiondz.notey.data.local.AttachmentEntity
import com.techvisiondz.notey.data.local.FolderEntity
import com.techvisiondz.notey.data.local.NoteEntity
import com.techvisiondz.notey.data.local.TagEntity
import com.techvisiondz.notey.data.reminder.ReminderScheduler
import com.techvisiondz.notey.domain.model.BackupManifest
import com.techvisiondz.notey.domain.model.RestoreStrategy
import com.techvisiondz.notey.domain.repository.BackupRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupRepositoryImpl(
    private val context: Context,
    private val database: NoteyDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : BackupRepository {

    private val noteDao = database.noteDao()
    private val folderDao = database.folderDao()
    private val tagDao = database.tagDao()
    private val attachmentDao = database.attachmentDao()
    private val reminderScheduler = ReminderScheduler(context)

    override suspend fun exportBackup(outputStream: OutputStream): Result<BackupManifest> =
        withContext(ioDispatcher) {
            runCatching {
                val notes = noteDao.getAllNotes()
                val folders = folderDao.getAllFolders()
                val tags = tagDao.getAllTags()
                val noteTags = tagDao.getAllNoteTags()
                val attachments = attachmentDao.getAllAttachments()

                val manifest = BackupManifest(
                    version = 2,
                    appVersion = com.techvisiondz.notey.BuildConfig.VERSION_NAME,
                    createdAt = System.currentTimeMillis(),
                    noteCount = notes.size,
                    folderCount = folders.size,
                    tagCount = tags.size,
                    attachmentCount = attachments.size
                )

                ZipOutputStream(BufferedOutputStream(outputStream)).use { zipOut ->
                    // 1. manifest.json
                    zipOut.putNextEntry(ZipEntry("manifest.json"))
                    val manifestJson = JSONObject().apply {
                        put("version", manifest.version)
                        put("appVersion", manifest.appVersion)
                        put("createdAt", manifest.createdAt)
                        put("noteCount", manifest.noteCount)
                        put("folderCount", manifest.folderCount)
                        put("tagCount", manifest.tagCount)
                        put("attachmentCount", manifest.attachmentCount)
                    }.toString()
                    zipOut.write(manifestJson.toByteArray(Charsets.UTF_8))
                    zipOut.closeEntry()

                    // 2. data.json
                    zipOut.putNextEntry(ZipEntry("data.json"))
                    val dataJson = JSONObject().apply {
                        put("notes", JSONArray().apply {
                            notes.forEach { note ->
                                put(JSONObject().apply {
                                    put("id", note.id)
                                    put("title", note.title)
                                    put("content", note.content)
                                    put("createdAt", note.createdAt)
                                    put("updatedAt", note.updatedAt)
                                    put("isPinned", note.isPinned)
                                    put("isArchived", note.isArchived)
                                    put("isFavorite", note.isFavorite)
                                    put("isDeleted", note.isDeleted)
                                    put("folderId", note.folderId ?: JSONObject.NULL)
                                    put("reminderTimestamp", note.reminderTimestamp ?: JSONObject.NULL)
                                })
                            }
                        })
                        put("folders", JSONArray().apply {
                            folders.forEach { folder ->
                                put(JSONObject().apply {
                                    put("id", folder.id)
                                    put("name", folder.name)
                                    put("createdAt", folder.createdAt)
                                })
                            }
                        })
                        put("tags", JSONArray().apply {
                            tags.forEach { tag ->
                                put(JSONObject().apply {
                                    put("id", tag.id)
                                    put("name", tag.name)
                                    put("createdAt", tag.createdAt)
                                })
                            }
                        })
                        put("noteTags", JSONArray().apply {
                            noteTags.forEach { nt ->
                                put(JSONObject().apply {
                                    put("noteId", nt.noteId)
                                    put("tagId", nt.tagId)
                                })
                            }
                        })
                        put("attachments", JSONArray().apply {
                            attachments.forEach { att ->
                                val file = File(att.uri)
                                val fileName = if (file.exists()) file.name else File(att.name).name
                                put(JSONObject().apply {
                                    put("id", att.id)
                                    put("noteId", att.noteId)
                                    put("uri", "attachments/$fileName")
                                    put("name", att.name)
                                    put("mimeType", att.mimeType)
                                    put("sizeBytes", att.sizeBytes)
                                    put("type", att.type)
                                    put("createdAt", att.createdAt)
                                })
                            }
                        })
                    }.toString()
                    zipOut.write(dataJson.toByteArray(Charsets.UTF_8))
                    zipOut.closeEntry()

                    // 3. Attachment files
                    attachments.forEach { att ->
                        val file = File(att.uri)
                        if (file.exists() && file.isFile) {
                            val entryName = "attachments/${file.name}"
                            zipOut.putNextEntry(ZipEntry(entryName))
                            file.inputStream().use { input ->
                                input.copyTo(zipOut)
                            }
                            zipOut.closeEntry()
                        }
                    }
                }
                manifest
            }
        }

    override suspend fun inspectBackup(inputStream: InputStream): Result<BackupManifest> =
        withContext(ioDispatcher) {
            runCatching {
                var manifest: BackupManifest? = null
                var hasDataJson = false

                ZipInputStream(inputStream).use { zipIn ->
                    var entry = zipIn.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (name.contains("..") || name.startsWith("/") || name.contains("\\")) {
                            throw SecurityException("Unsafe zip entry path: $name")
                        }
                        if (name == "manifest.json") {
                            val content = zipIn.bufferedReader(Charsets.UTF_8).readText()
                            val json = JSONObject(content)
                            val version = json.optInt("version", 1)
                            if (version > 2) {
                                throw IllegalArgumentException("Unsupported backup version: $version")
                            }
                            manifest = BackupManifest(
                                version = version,
                                appVersion = json.optString("appVersion", com.techvisiondz.notey.BuildConfig.VERSION_NAME),
                                createdAt = json.optLong("createdAt", System.currentTimeMillis()),
                                noteCount = json.optInt("noteCount", 0),
                                folderCount = json.optInt("folderCount", 0),
                                tagCount = json.optInt("tagCount", 0),
                                attachmentCount = json.optInt("attachmentCount", 0)
                            )
                        } else if (name == "data.json") {
                            hasDataJson = true
                        }
                        zipIn.closeEntry()
                        entry = zipIn.nextEntry
                    }
                }

                val resultManifest = manifest ?: throw IllegalArgumentException("Missing manifest.json in backup")
                if (!hasDataJson) {
                    throw IllegalArgumentException("Missing data.json in backup")
                }
                resultManifest
            }
        }

    override suspend fun restoreBackup(
        inputStream: InputStream,
        strategy: RestoreStrategy
    ): Result<BackupManifest> = withContext(ioDispatcher) {
        runCatching {
            var manifest: BackupManifest? = null
            val notes = mutableListOf<NoteEntity>()
            val folders = mutableListOf<FolderEntity>()
            val tags = mutableListOf<TagEntity>()
            val noteTags = mutableListOf<NoteTagCrossRef>()
            val attachments = mutableListOf<AttachmentEntity>()
            val extractedAttachments = mutableMapOf<String, File>()

            val tempDir = File(context.cacheDir, "restore_temp_${System.currentTimeMillis()}").apply { mkdirs() }

            try {
                ZipInputStream(inputStream).use { zipIn ->
                    var entry = zipIn.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (name.contains("..") || name.startsWith("/") || name.contains("\\")) {
                            throw SecurityException("Unsafe zip entry path: $name")
                        }
                        if (name == "manifest.json") {
                            val content = zipIn.bufferedReader(Charsets.UTF_8).readText()
                            val json = JSONObject(content)
                            val version = json.optInt("version", 1)
                            if (version > 2) {
                                throw IllegalArgumentException("Unsupported backup version: $version")
                            }
                            manifest = BackupManifest(
                                version = version,
                                appVersion = json.optString("appVersion", com.techvisiondz.notey.BuildConfig.VERSION_NAME),
                                createdAt = json.optLong("createdAt", System.currentTimeMillis()),
                                noteCount = json.optInt("noteCount", 0),
                                folderCount = json.optInt("folderCount", 0),
                                tagCount = json.optInt("tagCount", 0),
                                attachmentCount = json.optInt("attachmentCount", 0)
                            )
                        } else if (name == "data.json") {
                            val content = zipIn.bufferedReader(Charsets.UTF_8).readText()
                            val json = JSONObject(content)

                            val notesArray = json.optJSONArray("notes") ?: JSONArray()
                            for (i in 0 until notesArray.length()) {
                                val obj = notesArray.getJSONObject(i)
                                val reminderTimestamp = if (obj.has("reminderTimestamp") && !obj.isNull("reminderTimestamp")) {
                                    obj.getLong("reminderTimestamp")
                                } else {
                                    null
                                }
                                notes.add(
                                    NoteEntity(
                                        id = obj.getString("id"),
                                        title = obj.getString("title"),
                                        content = obj.getString("content"),
                                        createdAt = obj.getLong("createdAt"),
                                        updatedAt = obj.getLong("updatedAt"),
                                        isPinned = obj.getBoolean("isPinned"),
                                        isArchived = obj.getBoolean("isArchived"),
                                        isFavorite = obj.getBoolean("isFavorite"),
                                        isDeleted = obj.getBoolean("isDeleted"),
                                        folderId = if (obj.isNull("folderId")) null else obj.getString("folderId"),
                                        reminderTimestamp = reminderTimestamp
                                    )
                                )
                            }

                            val foldersArray = json.optJSONArray("folders") ?: JSONArray()
                            for (i in 0 until foldersArray.length()) {
                                val obj = foldersArray.getJSONObject(i)
                                folders.add(
                                    FolderEntity(
                                        id = obj.getString("id"),
                                        name = obj.getString("name"),
                                        createdAt = obj.getLong("createdAt")
                                    )
                                )
                            }

                            val tagsArray = json.optJSONArray("tags") ?: JSONArray()
                            for (i in 0 until tagsArray.length()) {
                                val obj = tagsArray.getJSONObject(i)
                                tags.add(
                                    TagEntity(
                                        id = obj.getString("id"),
                                        name = obj.getString("name"),
                                        createdAt = obj.getLong("createdAt")
                                    )
                                )
                            }

                            val noteTagsArray = json.optJSONArray("noteTags") ?: JSONArray()
                            for (i in 0 until noteTagsArray.length()) {
                                val obj = noteTagsArray.getJSONObject(i)
                                noteTags.add(
                                    NoteTagCrossRef(
                                        noteId = obj.getString("noteId"),
                                        tagId = obj.getString("tagId")
                                    )
                                )
                            }

                            val attachmentsArray = json.optJSONArray("attachments") ?: JSONArray()
                            for (i in 0 until attachmentsArray.length()) {
                                val obj = attachmentsArray.getJSONObject(i)
                                attachments.add(
                                    AttachmentEntity(
                                        id = obj.getString("id"),
                                        noteId = obj.getString("noteId"),
                                        uri = obj.getString("uri"),
                                        name = obj.getString("name"),
                                        mimeType = obj.getString("mimeType"),
                                        sizeBytes = obj.getLong("sizeBytes"),
                                        type = obj.getString("type"),
                                        createdAt = obj.getLong("createdAt")
                                    )
                                )
                            }
                        } else if (name.startsWith("attachments/")) {
                            val fileName = File(name).name
                            if (fileName.isNotBlank()) {
                                val outFile = File(tempDir, fileName)
                                outFile.outputStream().use { output ->
                                    zipIn.copyTo(output)
                                }
                                extractedAttachments[fileName] = outFile
                            }
                        }
                        zipIn.closeEntry()
                        entry = zipIn.nextEntry
                    }
                }

                val finalManifest = manifest ?: throw IllegalArgumentException("Missing manifest.json in backup")

                val attachmentsDir = File(context.filesDir, "attachments").apply { mkdirs() }

                val processedNotes: List<NoteEntity>
                val processedFolders: List<FolderEntity>
                val processedTags: List<TagEntity>
                val processedNoteTags: List<NoteTagCrossRef>

                if (strategy == RestoreStrategy.MERGE) {
                    val existingFolders = folderDao.getAllFolders()
                    val existingTags = tagDao.getAllTags()

                    val folderIdMap = mutableMapOf<String, String>()
                    folders.forEach { backupFolder ->
                        val match = existingFolders.find { it.id == backupFolder.id }
                            ?: existingFolders.find { it.name.equals(backupFolder.name, ignoreCase = true) }
                        if (match != null) {
                            folderIdMap[backupFolder.id] = match.id
                        } else {
                            folderIdMap[backupFolder.id] = backupFolder.id
                        }
                    }

                    val tagIdMap = mutableMapOf<String, String>()
                    tags.forEach { backupTag ->
                        val match = existingTags.find { it.id == backupTag.id }
                            ?: existingTags.find { it.name.equals(backupTag.name, ignoreCase = true) }
                        if (match != null) {
                            tagIdMap[backupTag.id] = match.id
                        } else {
                            tagIdMap[backupTag.id] = backupTag.id
                        }
                    }

                    processedNotes = notes.map { note ->
                        note.copy(folderId = note.folderId?.let { folderIdMap[it] })
                    }
                    processedFolders = folders.map { folder ->
                        folder.copy(id = folderIdMap[folder.id] ?: folder.id)
                    }.distinctBy { it.id }
                    processedTags = tags.map { tag ->
                        tag.copy(id = tagIdMap[tag.id] ?: tag.id)
                    }.distinctBy { it.id }
                    processedNoteTags = noteTags.mapNotNull { nt ->
                        val mappedTagId = tagIdMap[nt.tagId]
                        if (mappedTagId != null) {
                            NoteTagCrossRef(noteId = nt.noteId, tagId = mappedTagId)
                        } else {
                            null
                        }
                    }.distinct()
                } else {
                    processedNotes = notes
                    processedFolders = folders
                    processedTags = tags
                    processedNoteTags = noteTags
                }

                database.withTransaction {
                    if (strategy == RestoreStrategy.REPLACE) {
                        noteDao.getAllNotes().forEach { note ->
                            reminderScheduler.cancelReminder(note.id)
                        }
                        attachmentDao.getAllAttachments().forEach { att ->
                            runCatching { File(att.uri).delete() }
                        }
                        tagDao.deleteAllNoteTags()
                        attachmentDao.deleteAllAttachments()
                        noteDao.deleteAllNotes()
                        folderDao.deleteAllFolders()
                        tagDao.deleteAllTags()
                    }

                    processedFolders.forEach { folderDao.insert(it) }
                    processedTags.forEach { tagDao.insert(it) }
                    processedNotes.forEach { noteDao.insertNote(it) }
                    if (processedNoteTags.isNotEmpty()) {
                        tagDao.insertNoteTags(processedNoteTags)
                    }
                    attachments.forEach { att ->
                        val originalUriName = File(att.uri).name
                        val tempFile = extractedAttachments[originalUriName]
                        val finalFile = if (tempFile != null && tempFile.exists()) {
                            val dest = File(attachmentsDir, tempFile.name)
                            tempFile.copyTo(dest, overwrite = true)
                            dest
                        } else {
                            File(attachmentsDir, originalUriName)
                        }

                        val resolvedEntity = att.copy(uri = finalFile.absolutePath)
                        attachmentDao.insertAttachment(resolvedEntity)
                    }
                }

                val now = System.currentTimeMillis()
                processedNotes.forEach { note ->
                    if (note.reminderTimestamp != null && note.reminderTimestamp > now && !note.isDeleted && !note.isArchived) {
                        reminderScheduler.scheduleReminder(note.id, note.title, note.content, note.reminderTimestamp)
                    }
                }

                finalManifest
            } finally {
                runCatching { tempDir.deleteRecursively() }
            }
        }
    }
}
