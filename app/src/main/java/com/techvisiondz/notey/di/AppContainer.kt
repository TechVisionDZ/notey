package com.techvisiondz.notey.di

import android.content.Context
import com.techvisiondz.notey.data.local.NoteyDatabase
import com.techvisiondz.notey.data.repository.NoteRepositoryImpl
import com.techvisiondz.notey.data.repository.OrganizationRepositoryImpl
import com.techvisiondz.notey.domain.repository.NoteRepository
import com.techvisiondz.notey.domain.repository.OrganizationRepository
import com.techvisiondz.notey.domain.usecase.NoteUseCases
import com.techvisiondz.notey.domain.usecase.OrganizationUseCases

/**
 * Manual dependency container for this small, local-first app.
 *
 * There is deliberately no service locator or annotation-based DI framework:
 * the graph is tiny and explicit construction keeps startup predictable.
 */
class AppContainer(context: Context) {
    private val applicationContext = context.applicationContext

    private val database: NoteyDatabase by lazy {
        NoteyDatabase.getInstance(applicationContext)
    }

    private val noteRepository: NoteRepository by lazy {
        NoteRepositoryImpl(database.noteDao())
    }

    private val organizationRepository: OrganizationRepository by lazy {
        OrganizationRepositoryImpl(database)
    }

    val noteUseCases: NoteUseCases by lazy {
        NoteUseCases(noteRepository)
    }

    val organizationUseCases: OrganizationUseCases by lazy {
        OrganizationUseCases(organizationRepository)
    }
}
