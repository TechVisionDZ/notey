package com.techvisiondz.notey.domain.model

data class BackupManifest(
    val version: Int = 1,
    val appVersion: String = com.techvisiondz.notey.BuildConfig.VERSION_NAME,
    val createdAt: Long = System.currentTimeMillis(),
    val noteCount: Int = 0,
    val folderCount: Int = 0,
    val tagCount: Int = 0,
    val attachmentCount: Int = 0
)
