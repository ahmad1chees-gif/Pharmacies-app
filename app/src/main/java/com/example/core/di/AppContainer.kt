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
import com.example.systems.wholesaler.simulation.engine.WholesalerStore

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

    /**
     * Explicit pharmacy-scoped alias for the existing [simulationStore] instance (Phase 2).
     * Guarantees zero state duplication while preparing the Dual-System boundary.
     */
    val pharmacyStore: SimulationStore
        get() = simulationStore

    /**
     * Independent in-memory single source of truth for the Wholesaler Management System (Phase 3).
     * Strictly isolated from [simulationStore] / [pharmacyStore] with zero shared mutable state.
     */
    val wholesalerStore: WholesalerStore by lazy {
        WholesalerStore()
    }

    val initializeFoundationUseCase: InitializeFoundationUseCase by lazy {
        InitializeFoundationUseCase(systemStatusRepository)
    }

    val observeFoundationStatusUseCase: ObserveFoundationStatusUseCase by lazy {
        ObserveFoundationStatusUseCase(systemStatusRepository)
    }
}
