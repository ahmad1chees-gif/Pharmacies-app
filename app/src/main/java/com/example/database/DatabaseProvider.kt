package com.example.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.database.migration.DatabaseMigrations

/**
 * Thread-safe Room Database builder configured for reliable Offline-First operation:
 * - Explicit Write-Ahead Logging (WAL) journal mode for safer concurrent reads/writes.
 * - Explicit migrations registry from [DatabaseMigrations.ALL_MIGRATIONS].
 * - No destructive fallback migration enabled.
 */
object DatabaseProvider {

    @Volatile
    private var instance: PharmaDatabase? = null

    fun getDatabase(context: Context): PharmaDatabase {
        return instance ?: synchronized(this) {
            instance ?: buildDatabase(context.applicationContext).also { instance = it }
        }
    }

    internal fun buildDatabase(
        appContext: Context,
        databaseName: String = DatabaseMigrations.DATABASE_NAME
    ): PharmaDatabase {
        return Room.databaseBuilder(
            appContext,
            PharmaDatabase::class.java,
            databaseName
        )
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .addCallback(DatabaseIntegrityCallback())
            .build()
    }

    private class DatabaseIntegrityCallback : RoomDatabase.Callback() {
        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            // Enforce SQLite foreign key constraints for future relational business tables.
            db.execSQL("PRAGMA foreign_keys = ON")
        }
    }
}
