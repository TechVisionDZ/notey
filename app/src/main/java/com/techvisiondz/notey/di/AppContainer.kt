package com.techvisiondz.notey.di

import android.content.Context
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.reminder.ReminderScheduler
import com.techvisiondz.notey.data.repository.AttachmentRepositoryImpl
import com.techvisiondz.notey.data.repository.BackupRepositoryImpl
import com.techvisiondz.notey.data.repository.NoteRepositoryImpl
import com.techvisiondz.notey.data.repository.OrganizationRepositoryImpl
import com.techvisiondz.notey.domain.repository.AttachmentRepository
import com.techvisiondz.notey.domain.repository.BackupRepository
import com.techvisiondz.notey.domain.repository.NoteRepository
import com.techvisiondz.notey.domain.repository.OrganizationRepository
import com.techvisiondz.notey.domain.usecase.AttachmentUseCases
import com.techvisiondz.notey.domain.usecase.BackupUseCases
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import com.techvisiondz.notey.domain.usecase.OrganizationUseCases
import com.techvisiondz.notey.settings.UserPreferences

/**
 * Manual dependency container for this small, local-first app.
 *
 * There is deliberately no service locator or annotation-based DI framework:
 * the graph is tiny and explicit construction keeps startup predictable.
 */
class AppContainer(context: Context) {
    private val applicationContext = context.applicationContext

    val userPreferences: UserPreferences by lazy {
        UserPreferences(applicationContext)
    }

    private val database: NoteyDatabase by lazy {
        NoteyDatabase.getInstance(applicationContext)
    }

    private val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(applicationContext)
    }

    private val noteRepository: NoteRepository by lazy {
        NoteRepositoryImpl(database.noteDao(), database.attachmentDao(), reminderScheduler)
    }

    private val organizationRepository: OrganizationRepository by lazy {
        OrganizationRepositoryImpl(database)
    }

    private val attachmentRepository: AttachmentRepository by lazy {
        AttachmentRepositoryImpl(applicationContext, database.attachmentDao())
    }

    private val backupRepository: BackupRepository by lazy {
        BackupRepositoryImpl(applicationContext, database)
    }

    val noteUseCases: NoteUseCases by lazy {
        NoteUseCases(noteRepository)
    }

    val organizationUseCases: OrganizationUseCases by lazy {
        OrganizationUseCases(organizationRepository)
    }

    val attachmentUseCases: AttachmentUseCases by lazy {
        AttachmentUseCases(attachmentRepository)
    }

    val backupUseCases: BackupUseCases by lazy {
        BackupUseCases(backupRepository)
    }
}
