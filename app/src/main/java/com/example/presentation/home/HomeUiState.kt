package com.example.presentation.home

import com.example.domain.model.FoundationSnapshot
import com.example.domain.model.FutureDomainSlot

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Ready(
        val snapshot: FoundationSnapshot,
        val futureDomainSlots: List<FutureDomainSlot>
    ) : HomeUiState

    data class Error(
        val message: String
    ) : HomeUiState
}
