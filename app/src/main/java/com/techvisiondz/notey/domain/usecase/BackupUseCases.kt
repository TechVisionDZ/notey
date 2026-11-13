package com.techvisiondz.notey.domain.usecase

import com.techvisiondz.notey.domain.model.BackupManifest
import com.techvisiondz.notey.domain.model.RestoreStrategy
import com.techvisiondz.notey.domain.repository.BackupRepository
import java.io.InputStream
import java.io.OutputStream

class BackupUseCases(private val repository: BackupRepository) {
    suspend fun exportBackup(outputStream: OutputStream): Result<BackupManifest> =
        repository.exportBackup(outputStream)

    suspend fun inspectBackup(inputStream: InputStream): Result<BackupManifest> =
        repository.inspectBackup(inputStream)

    suspend fun restoreBackup(inputStream: InputStream, strategy: RestoreStrategy): Result<BackupManifest> =
        repository.restoreBackup(inputStream, strategy)
}
