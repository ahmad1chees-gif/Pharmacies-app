package com.example.systems.wholesaler.simulation.engine

import com.example.systems.wholesaler.simulation.action.WholesalerAction
import com.example.systems.wholesaler.simulation.model.WholesalerActionResult
import com.example.systems.wholesaler.simulation.model.WholesalerEvent
import com.example.systems.wholesaler.simulation.model.WholesalerState
import com.example.systems.wholesaler.simulation.seed.WholesalerSeedData
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Independent in-memory single source of truth for the Wholesaler Management System (Phase 3).
 *
 * Completely isolated from Pharmacy's SimulationStore:
 * - Zero shared mutable state.
 * - Zero writes to Room or DataStore.
 * - Zero network calls or B2B broker integration.
 */
class WholesalerStore(
    initialState: WholesalerState = WholesalerSeedData.createInitialState()
) {
    private val lock = Any()
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<WholesalerState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<WholesalerEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<WholesalerEvent> = _events.asSharedFlow()

    fun dispatch(action: WholesalerAction): WholesalerActionResult {
        val transition: WholesalerTransition
        synchronized(lock) {
            transition = WholesalerReducer.reduce(_state.value, action)
            if (transition.result is WholesalerActionResult.Accepted) {
                _state.value = transition.newState
            }
        }
        transition.event?.let { _events.tryEmit(it) }
        return transition.result
    }

    fun resetDemo(eventId: String = "wh_reset_${System.nanoTime()}"): WholesalerActionResult =
        dispatch(WholesalerAction.ResetDemo(eventId = eventId))
}
