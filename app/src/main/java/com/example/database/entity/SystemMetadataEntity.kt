package com.example.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Technical infrastructure table only (no commercial entities such as products, batches, or invoices).
 * Stores local foundation bootstrap metadata so Room compilation, WAL mode, and schema migrations
 * are fully operational before the business schema is approved in a subsequent phase.
 */
@Entity(tableName = "system_metadata")
data class SystemMetadataEntity(
    @PrimaryKey
    @ColumnInfo(name = "meta_key")
    val key: String,
    @ColumnInfo(name = "meta_value")
    val value: String,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long
)
