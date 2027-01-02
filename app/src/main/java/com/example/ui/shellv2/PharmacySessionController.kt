package com.example.ui.shellv2

import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.engine.SimulationStore
import com.example.simulation.engine.SimulationV7Handlers
import com.example.simulation.model.SimAlert
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimShift
import com.example.simulation.model.SimulationEvent
import com.example.simulation.model.SimulationState
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Immutable UI summary snapshot derived purely from [SimulationState].
 * Keeps AppChrome, track badges, and status bars consistent across the entire shell.
 */
data class PharmacyShellUiState(
    val simulationState: SimulationState,
    val activeActorName: String,
    val activeActorRole: String,
    val activeShift: SimShift?,
    val shiftExpectedCashIqd: Int,
    val shiftSummaryLabel: String,
    val alerts: List<SimAlert>,
    val openPurchaseOrdersCount: Int,
    val pendingPrescriptionsCount: Int,
    val cartItemCount: Int,
    val auditCount: Int,
    val invariantsViolations: List<String>,
    val pendingOperationsCount: Int
) {
    val hasActiveShift: Boolean get() = activeShift != null
    val isDataConsistent: Boolean get() = invariantsViolations.isEmpty()

    fun badgeCountFor(destination: PharmacyDestination): Int = when (destination) {
        PharmacyDestination.DASHBOARD -> alerts.size
        PharmacyDestination.OPERATIONS_CENTER -> invariantsViolations.size
        PharmacyDestination.POS -> cartItemCount
        PharmacyDestination.PURCHASING -> openPurchaseOrdersCount
        PharmacyDestination.PRESCRIPTIONS -> pendingPrescriptionsCount
        else -> 0
    }

    fun badgeCountFor(track: PharmacyTrack): Int =
        track.destinations.sumOf { badgeCountFor(it) }
}

/**
 * Thin session controller observing [SimulationStore] and exposing derived shell snapshots.
 * Contains zero business rule mutations; all writes flow through [ActionDispatcher].
 */
class PharmacySessionController(
    private val store: SimulationStore
) {
    val state: StateFlow<SimulationState> = store.state
    val events: SharedFlow<SimulationEvent> = store.events

    fun buildShellUiState(snapshot: SimulationState): PharmacyShellUiState {
        val (actorName, actorRole) = SimulationV7Handlers.activeActor(snapshot)
        val activeShift = snapshot.shifts.firstOrNull { it.id == snapshot.activeShiftId }
        val expectedCash = activeShift?.let {
            SimulationSelectors.shiftExpectedCashIqd(snapshot, it.id)
        } ?: 0
        val shiftLabel = activeShift?.let {
            "${it.labelAr} • ${SimulationCalculators.formatIqd(expectedCash)}"
        } ?: "لا توجد وردية مفتوحة"
        val alerts = SimulationSelectors.activeAlerts(snapshot)
        val openPos = snapshot.purchaseOrders.count {
            it.status == SimPurchaseOrderStatus.ORDERED ||
                it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
        }
        val pendingRx = SimulationR4Selectors.prescriptionStats(snapshot).pendingActionCount
        val cartCount = SimulationSelectors.cartTotals(snapshot).itemCount
        val violations = SimulationSelectors.verifyInvariants(snapshot)
        val quarantinedCount = SimulationSelectors.quarantinedBatches(snapshot).size

        return PharmacyShellUiState(
            simulationState = snapshot,
            activeActorName = actorName,
            activeActorRole = actorRole,
            activeShift = activeShift,
            shiftExpectedCashIqd = expectedCash,
            shiftSummaryLabel = shiftLabel,
            alerts = alerts,
            openPurchaseOrdersCount = openPos,
            pendingPrescriptionsCount = pendingRx,
            cartItemCount = cartCount,
            auditCount = snapshot.auditEntries.size,
            invariantsViolations = violations,
            pendingOperationsCount = openPos + pendingRx + quarantinedCount
        )
    }
}
