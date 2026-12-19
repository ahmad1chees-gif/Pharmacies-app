package com.example.domain.model

data class SystemMetadataEntry(
    val key: String,
    val value: String,
    val updatedAtEpochMs: Long
)

data class FoundationSnapshot(
    val isDatabaseReady: Boolean,
    val databaseName: String,
    val schemaVersion: Int,
    val metadataEntries: List<SystemMetadataEntry>,
    val isOfflineFirstOnly: Boolean = true,
    val commercialTablesCreated: Boolean = false
)

enum class LayerStatus {
    ACTIVE,
    READY_FOR_SCHEMA
}

data class ArchitectureLayerInfo(
    val id: String,
    val titleAr: String,
    val packageName: String,
    val responsibilityAr: String,
    val status: LayerStatus
)

/**
 * Architectural placeholder describing a future business domain slot.
 * Intentionally carries no operational metrics or simulated data.
 */
data class FutureDomainSlot(
    val id: String,
    val orderNumber: Int,
    val titleAr: String,
    val noteAr: String
)
