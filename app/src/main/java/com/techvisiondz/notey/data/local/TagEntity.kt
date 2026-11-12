package com.techvisiondz.notey.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.techvisiondz.notey.domain.model.Tag

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)]
)
data class TagEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val createdAt: Long
)

fun TagEntity.toDomain(): Tag = Tag(
    id = id,
    name = name,
    createdAt = createdAt
)

fun Tag.toEntity(): TagEntity = TagEntity(
    id = id,
    name = name,
    createdAt = createdAt
)
