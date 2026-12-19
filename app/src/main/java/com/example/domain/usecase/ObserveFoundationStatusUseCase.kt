package com.example.domain.usecase

import com.example.domain.model.ArchitectureLayerInfo
import com.example.domain.model.FoundationSnapshot
import com.example.domain.model.FutureDomainSlot
import com.example.domain.repository.SystemStatusRepository
import kotlinx.coroutines.flow.Flow

class ObserveFoundationStatusUseCase(
    private val repository: SystemStatusRepository
) {
    operator fun invoke(): Flow<FoundationSnapshot> = repository.observeFoundationSnapshot()

    fun architectureLayers(): List<ArchitectureLayerInfo> = repository.getArchitectureLayers()

    fun futureDomainSlots(): List<FutureDomainSlot> = repository.getFutureDomainSlots()
}
