package com.techvisiondz.notey.domain.repository

import android.net.Uri
import com.techvisiondz.notey.domain.model.Attachment
import com.techvisiondz.notey.domain.model.AttachmentType
import kotlinx.coroutines.flow.Flow

interface AttachmentRepository {
    fun observeAttachmentsForNote(noteId: String): Flow<List<Attachment>>
    suspend fun getAttachmentsForNote(noteId: String): List<Attachment>
    suspend fun addAttachment(noteId: String, contentUri: Uri, type: AttachmentType): Attachment?
    suspend fun deleteAttachment(id: String)
    suspend fun deleteAttachmentsForNote(noteId: String)
}
