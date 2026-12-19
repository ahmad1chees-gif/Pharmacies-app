package com.example.presentation.system

import com.example.domain.model.ArchitectureLayerInfo
import com.example.domain.model.FoundationSnapshot

sealed interface SystemInfoUiState {
    data object Loading : SystemInfoUiState

    data class Ready(
        val snapshot: FoundationSnapshot,
        val layers: List<ArchitectureLayerInfo>,
        val isRefreshing: Boolean = false
    ) : SystemInfoUiState

    data class Error(
        val message: String
    ) : SystemInfoUiState
}
