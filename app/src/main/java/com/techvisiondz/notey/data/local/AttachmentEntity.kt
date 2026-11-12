package com.techvisiondz.notey.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.techvisiondz.notey.domain.model.Attachment
import com.techvisiondz.notey.domain.model.AttachmentType

@Entity(
    tableName = "attachments",
    indices = [Index(value = ["noteId"])],
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AttachmentEntity(
    @PrimaryKey
    val id: String,
    val noteId: String,
    val uri: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val type: String,
    val createdAt: Long
)

fun AttachmentEntity.toDomain(): Attachment = Attachment(
    id = id,
    noteId = noteId,
    uri = uri,
    name = name,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    type = runCatching { AttachmentType.valueOf(type) }.getOrDefault(AttachmentType.IMAGE),
    createdAt = createdAt
)

fun Attachment.toEntity(): AttachmentEntity = AttachmentEntity(
    id = id,
    noteId = noteId,
    uri = uri,
    name = name,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    type = type.name,
    createdAt = createdAt
)
