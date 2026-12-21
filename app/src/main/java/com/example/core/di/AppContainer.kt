package com.example.core.di

import android.content.Context
import com.example.core.dispatcher.DefaultDispatcherProvider
import com.example.core.dispatcher.DispatcherProvider
import com.example.data.repository.SystemStatusRepositoryImpl
import com.example.data.showcase.DataStoreShowcasePreferencesRepository
import com.example.database.DatabaseProvider
import com.example.database.PharmaDatabase
import com.example.domain.repository.ShowcasePreferencesRepository
import com.example.domain.repository.SystemStatusRepository
import com.example.domain.usecase.InitializeFoundationUseCase
import com.example.domain.usecase.ObserveFoundationStatusUseCase
import com.example.simulation.engine.SimulationStore

/**
 * Lightweight manual dependency container (constructor injection).
 * Avoids heavy DI framework overhead while keeping dependencies explicit, testable, and replaceable.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val dispatchers: DispatcherProvider = DefaultDispatcherProvider()

    val database: PharmaDatabase by lazy {
        DatabaseProvider.getDatabase(appContext)
    }

    val systemStatusRepository: SystemStatusRepository by lazy {
        SystemStatusRepositoryImpl(
            metadataDao = database.systemMetadataDao(),
            dispatchers = dispatchers
        )
    }

    val showcasePreferencesRepository: ShowcasePreferencesRepository by lazy {
        DataStoreShowcasePreferencesRepository(appContext)
    }

    /**
     * In-memory single source of truth for the interactive product simulation (Phase R1).
     * Never writes commercial data into Room or DataStore; resets cleanly on process restart.
     */
    val simulationStore: SimulationStore by lazy {
        SimulationStore()
    }

    val initializeFoundationUseCase: InitializeFoundationUseCase by lazy {
        InitializeFoundationUseCase(systemStatusRepository)
    }

    val observeFoundationStatusUseCase: ObserveFoundationStatusUseCase by lazy {
        ObserveFoundationStatusUseCase(systemStatusRepository)
    }
}
