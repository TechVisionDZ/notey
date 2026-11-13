package com.techvisiondz.notey.domain.repository

import com.techvisiondz.notey.domain.model.BackupManifest
import com.techvisiondz.notey.domain.model.RestoreStrategy
import java.io.InputStream
import java.io.OutputStream

interface BackupRepository {
    suspend fun exportBackup(outputStream: OutputStream): Result<BackupManifest>
    suspend fun inspectBackup(inputStream: InputStream): Result<BackupManifest>
    suspend fun restoreBackup(inputStream: InputStream, strategy: RestoreStrategy): Result<BackupManifest>
}
