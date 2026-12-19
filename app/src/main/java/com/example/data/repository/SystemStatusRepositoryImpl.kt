package com.example.data.repository

import com.example.core.dispatcher.DispatcherProvider
import com.example.core.result.AppResult
import com.example.data.local.LocalFoundationDataSource
import com.example.database.dao.SystemMetadataDao
import com.example.database.entity.SystemMetadataEntity
import com.example.database.migration.DatabaseMigrations
import com.example.domain.model.ArchitectureLayerInfo
import com.example.domain.model.FoundationSnapshot
import com.example.domain.model.FutureDomainSlot
import com.example.domain.model.SystemMetadataEntry
import com.example.domain.repository.SystemStatusRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SystemStatusRepositoryImpl(
    private val metadataDao: SystemMetadataDao,
    private val dispatchers: DispatcherProvider
) : SystemStatusRepository {

    override fun observeFoundationSnapshot(): Flow<FoundationSnapshot> {
        return metadataDao.observeAll().map { entities ->
            FoundationSnapshot(
                isDatabaseReady = entities.isNotEmpty(),
                databaseName = DatabaseMigrations.DATABASE_NAME,
                schemaVersion = DatabaseMigrations.DATABASE_VERSION,
                metadataEntries = entities.map { entity ->
                    SystemMetadataEntry(
                        key = entity.key,
                        value = entity.value,
                        updatedAtEpochMs = entity.updatedAtEpochMs
                    )
                },
                isOfflineFirstOnly = true,
                commercialTablesCreated = false
            )
        }
    }

    override suspend fun ensureFoundationInitialized(): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                val now = System.currentTimeMillis()
                val existingInitialized = metadataDao.getByKey(KEY_INITIALIZED_AT)
                val entries = buildList {
                    add(
                        SystemMetadataEntity(
                            key = KEY_APP_PHASE,
                            value = VALUE_APP_PHASE,
                            updatedAtEpochMs = now
                        )
                    )
                    add(
                        SystemMetadataEntity(
                            key = KEY_OPERATION_MODE,
                            value = VALUE_OPERATION_MODE,
                            updatedAtEpochMs = now
                        )
                    )
                    add(
                        SystemMetadataEntity(
                            key = KEY_LOCALE_DIRECTION,
                            value = VALUE_LOCALE_DIRECTION,
                            updatedAtEpochMs = now
                        )
                    )
                    add(
                        SystemMetadataEntity(
                            key = KEY_SCHEMA_POLICY,
                            value = VALUE_SCHEMA_POLICY,
                            updatedAtEpochMs = now
                        )
                    )
                    if (existingInitialized == null) {
                        add(
                            SystemMetadataEntity(
                                key = KEY_INITIALIZED_AT,
                                value = now.toString(),
                                updatedAtEpochMs = now
                            )
                        )
                    }
                }
                metadataDao.upsertAll(entries)
                AppResult.Success(Unit)
            } catch (throwable: Throwable) {
                AppResult.Error(
                    message = throwable.localizedMessage ?: "خطأ غير متوقع أثناء تهيئة قاعدة البيانات المحلية",
                    cause = throwable
                )
            }
        }

    override fun getArchitectureLayers(): List<ArchitectureLayerInfo> =
        LocalFoundationDataSource.architectureLayers()

    override fun getFutureDomainSlots(): List<FutureDomainSlot> =
        LocalFoundationDataSource.futureDomainSlots()

    companion object {
        const val KEY_APP_PHASE = "foundation.phase"
        const val KEY_OPERATION_MODE = "runtime.operation_mode"
        const val KEY_LOCALE_DIRECTION = "ui.locale_direction"
        const val KEY_SCHEMA_POLICY = "db.migration_policy"
        const val KEY_INITIALIZED_AT = "foundation.initialized_at_ms"

        private const val VALUE_APP_PHASE = "phase_1_native_foundation"
        private const val VALUE_OPERATION_MODE = "offline_first_local_only"
        private const val VALUE_LOCALE_DIRECTION = "ar_RTL"
        private const val VALUE_SCHEMA_POLICY = "explicit_migrations_no_destructive_fallback"
    }
}
