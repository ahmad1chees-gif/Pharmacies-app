package com.example.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.database.dao.SystemMetadataDao
import com.example.database.entity.SystemMetadataEntity
import com.example.database.migration.DatabaseMigrations

/**
 * Primary local SQLite database for Pharmaceutical Ecosystem (Offline-First).
 *
 * Phase 1 intentionally includes only technical infrastructure metadata ([SystemMetadataEntity]).
 * Business tables (products, batches, invoices, suppliers, etc.) will be introduced via explicit
 * versioned migrations once the data schema is formally approved.
 */
@Database(
    entities = [SystemMetadataEntity::class],
    version = DatabaseMigrations.DATABASE_VERSION,
    exportSchema = true
)
abstract class PharmaDatabase : RoomDatabase() {
    abstract fun systemMetadataDao(): SystemMetadataDao
}
