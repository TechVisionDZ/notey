package com.techvisiondz.notey.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.techvisiondz.notey.data.local.AttachmentDao
import com.techvisiondz.notey.data.local.toDomain
import com.techvisiondz.notey.data.local.toEntity
import com.techvisiondz.notey.domain.model.Attachment
import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.repository.AttachmentRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class AttachmentRepositoryImpl(
    private val context: Context,
    private val attachmentDao: AttachmentDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AttachmentRepository {

    override fun observeAttachmentsForNote(noteId: String): Flow<List<Attachment>> =
        attachmentDao.observeAttachmentsForNote(noteId)
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(ioDispatcher)

    override suspend fun getAttachmentsForNote(noteId: String): List<Attachment> =
        withContext(ioDispatcher) {
            attachmentDao.getAttachmentsForNote(noteId).map { it.toDomain() }
        }

    override suspend fun addAttachment(
        noteId: String,
        contentUri: Uri,
        type: AttachmentType
    ): Attachment? = withContext(ioDispatcher) {
        val resolver = context.contentResolver
        var fileName = "attachment_${System.currentTimeMillis()}"
        var fileSize = 0L
        val mimeType = resolver.getType(contentUri) ?: "application/octet-stream"

        resolver.query(contentUri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIndex != -1) {
                    cursor.getString(nameIndex)?.let { fileName = it }
                }
                if (sizeIndex != -1) {
                    fileSize = cursor.getLong(sizeIndex)
                }
            }
        }

        val attachmentsDir = File(context.filesDir, "attachments").apply { mkdirs() }
        val extension = when (type) {
            AttachmentType.IMAGE -> if (fileName.contains(".")) fileName.substringAfterLast('.') else "jpg"
            AttachmentType.PDF -> "pdf"
        }
        val destFile = File(attachmentsDir, "${UUID.randomUUID()}.$extension")

        runCatching {
            resolver.openInputStream(contentUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
        }.onFailure { return@withContext null }

        if (fileSize == 0L) {
            fileSize = destFile.length()
        }

        val attachment = Attachment(
            noteId = noteId,
            uri = destFile.absolutePath,
            name = fileName,
            mimeType = mimeType,
            sizeBytes = fileSize,
            type = type
        )

        attachmentDao.insertAttachment(attachment.toEntity())
        attachment
    }

    override suspend fun deleteAttachment(id: String) = withContext(ioDispatcher) {
        val entity = attachmentDao.getAttachmentById(id)
        if (entity != null) {
            runCatching { File(entity.uri).delete() }
            attachmentDao.deleteAttachment(id)
        }
    }

    override suspend fun deleteAttachmentsForNote(noteId: String) = withContext(ioDispatcher) {
        val entities = attachmentDao.getAttachmentsForNote(noteId)
        entities.forEach { entity ->
            runCatching { File(entity.uri).delete() }
        }
        attachmentDao.deleteAttachmentsForNote(noteId)
    }
}
