package com.techvisiondz.notey.domain.model

import java.util.UUID

/** A local tag that can be attached to any number of notes. */
data class Tag(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
