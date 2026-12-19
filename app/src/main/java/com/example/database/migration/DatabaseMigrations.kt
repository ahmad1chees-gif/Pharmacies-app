package com.example.database.migration

import androidx.room.migration.Migration

/**
 * Central registry for explicit Room schema migrations.
 * Commercial pharmacy data must never be wiped silently: destructive fallback migrations are
 * intentionally forbidden in production builds.
 *
 * Future migrations should be added here as the approved schema evolves, e.g.:
 *   val MIGRATION_1_2 = object : Migration(1, 2) {
 *       override fun migrate(db: SupportSQLiteDatabase) { ... }
 *   }
 */
object DatabaseMigrations {
    const val DATABASE_NAME: String = "pharmaceutical_ecosystem.db"
    const val DATABASE_VERSION: Int = 1

    val ALL_MIGRATIONS: Array<Migration> = emptyArray()
}
