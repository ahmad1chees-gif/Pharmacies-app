package com.example.domain.repository

import com.example.core.result.AppResult
import com.example.domain.model.ArchitectureLayerInfo
import com.example.domain.model.FoundationSnapshot
import com.example.domain.model.FutureDomainSlot
import kotlinx.coroutines.flow.Flow

interface SystemStatusRepository {
    fun observeFoundationSnapshot(): Flow<FoundationSnapshot>
    suspend fun ensureFoundationInitialized(): AppResult<Unit>
    fun getArchitectureLayers(): List<ArchitectureLayerInfo>
    fun getFutureDomainSlots(): List<FutureDomainSlot>
}
