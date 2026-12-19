package com.example.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.database.entity.SystemMetadataEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SystemMetadataDao {
    @Query("SELECT * FROM system_metadata ORDER BY meta_key ASC")
    fun observeAll(): Flow<List<SystemMetadataEntity>>

    @Query("SELECT * FROM system_metadata WHERE meta_key = :key LIMIT 1")
    fun observeByKey(key: String): Flow<SystemMetadataEntity?>

    @Query("SELECT * FROM system_metadata WHERE meta_key = :key LIMIT 1")
    suspend fun getByKey(key: String): SystemMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<SystemMetadataEntity>)

    @Query("SELECT COUNT(*) FROM system_metadata")
    suspend fun count(): Int
}
