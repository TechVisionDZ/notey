package com.techvisiondz.notey.domain.usecase

import android.net.Uri
import com.techvisiondz.notey.domain.model.Attachment
import com.techvisiondz.notey.domain.model.AttachmentType
import com.techvisiondz.notey.domain.repository.AttachmentRepository
import kotlinx.coroutines.flow.Flow

class AttachmentUseCases(private val repository: AttachmentRepository) {
    fun observeAttachments(noteId: String): Flow<List<Attachment>> =
        repository.observeAttachmentsForNote(noteId)

    suspend fun getAttachments(noteId: String): List<Attachment> =
        repository.getAttachmentsForNote(noteId)

    suspend fun addAttachment(noteId: String, uri: Uri, type: AttachmentType): Attachment? =
        repository.addAttachment(noteId, uri, type)

    suspend fun deleteAttachment(id: String) =
        repository.deleteAttachment(id)

    suspend fun deleteAttachmentsForNote(noteId: String) =
        repository.deleteAttachmentsForNote(noteId)
}
