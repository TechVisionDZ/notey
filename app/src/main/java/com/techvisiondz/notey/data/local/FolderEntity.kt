package com.techvisiondz.notey.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.techvisiondz.notey.domain.model.Folder

@Entity(
    tableName = "folders",
    indices = [Index(value = ["name"], unique = true)]
)
data class FolderEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val createdAt: Long
)

fun FolderEntity.toDomain(): Folder = Folder(
    id = id,
    name = name,
    createdAt = createdAt
)

fun Folder.toEntity(): FolderEntity = FolderEntity(
    id = id,
    name = name,
    createdAt = createdAt
)
