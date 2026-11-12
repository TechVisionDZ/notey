package com.techvisiondz.notey.domain.model

import java.util.UUID

enum class AttachmentType {
    IMAGE,
    PDF
}

data class Attachment(
    val id: String = UUID.randomUUID().toString(),
    val noteId: String,
    val uri: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val type: AttachmentType,
    val createdAt: Long = System.currentTimeMillis()
)
