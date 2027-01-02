package com.example.simulation.engine

import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimulationEvent
import com.example.simulation.model.SimulationState
import com.example.simulation.seed.SimulationSeedData
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single in-memory source of truth for the Pharmaceutical Ecosystem Interactive Simulation.
 *
 * Lifecycle & Storage Notice:
 * - State lives strictly in memory via [StateFlow]. Full OS process termination resets the sandbox
 *   back to [SimulationSeedData.createInitialState]; this is intentional so each demo session starts clean.
 * - Zero writes to Room ([com.example.database.PharmaDatabase]) and zero commercial data in DataStore.
 * - Zero network calls, zero backend, zero cloud sync.
 */
class SimulationStore(
    initialState: SimulationState = SimulationSeedData.createInitialState()
) {
    private val lock = Any()
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<SimulationState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<SimulationEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<SimulationEvent> = _events.asSharedFlow()

    /**
     * Atomically reduces [action] against the current snapshot.
     * On rejection, state remains strictly unchanged and no event is emitted.
     */
    fun dispatch(action: SimulationAction): SimActionResult {
        val transition: SimulationTransition
        synchronized(lock) {
            transition = SimulationReducer.reduce(_state.value, action)
            if (transition.result is SimActionResult.Accepted || transition.auditOnlyOnReject) {
                _state.value = transition.newState
            }
        }
        transition.event?.let { _events.tryEmit(it) }
        return transition.result
    }

    /**
     * Convenience wrapper to reset all simulated entities, movements, balances, and counters
     * back to the deterministic [SimulationSeedData] snapshot.
     */
    fun resetDemo(eventId: String = "reset_${System.nanoTime()}"): SimActionResult =
        dispatch(SimulationAction.ResetDemo(eventId = eventId))
}
