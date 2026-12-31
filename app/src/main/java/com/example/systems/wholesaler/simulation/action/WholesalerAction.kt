package com.example.systems.wholesaler.simulation.action

/**
 * Strongly typed actions handled atomically by [com.example.systems.wholesaler.simulation.engine.WholesalerReducer].
 * Completely independent from Pharmacy's SimulationAction.
 */
sealed interface WholesalerAction {
    val eventId: String

    data class ApproveAndReserveOrder(
        override val eventId: String,
        val orderId: String
    ) : WholesalerAction

    data class StartOrderPicking(
        override val eventId: String,
        val orderId: String
    ) : WholesalerAction

    data class IssueWholesaleInvoice(
        override val eventId: String,
        val orderId: String
    ) : WholesalerAction

    data class CancelOrder(
        override val eventId: String,
        val orderId: String,
        val reason: String = ""
    ) : WholesalerAction

    data class ReserveBatchQuantity(
        override val eventId: String,
        val batchId: String,
        val quantity: Int
    ) : WholesalerAction

    data class ResetDemo(
        override val eventId: String
    ) : WholesalerAction
}
