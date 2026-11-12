package com.techvisiondz.notey.domain.model

import java.util.UUID

/** A local, user-created folder. Notes reference folders by id. */
data class Folder(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
