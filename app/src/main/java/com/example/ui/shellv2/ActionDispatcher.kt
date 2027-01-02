package com.example.ui.shellv2

import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationStore
import com.example.simulation.model.SimActionResult
import java.util.concurrent.atomic.AtomicLong

/**
 * Thin, centralized action dispatcher wrapping [SimulationStore.dispatch].
 * Keeps event ID generation deterministic and unique per user action, filters noisy
 * incremental cart updates from snackbar banners, and never alters engine rules.
 */
class ActionDispatcher(
    private val store: SimulationStore
) {
    private val sequence = AtomicLong(1L)

    fun nextEventId(prefix: String): String =
        "${prefix}_${System.nanoTime()}_${sequence.getAndIncrement()}"

    fun dispatch(action: SimulationAction): SimActionResult =
        store.dispatch(action)

    fun reviewAlert(alertId: String): SimActionResult =
        dispatch(
            SimulationAction.ReviewAlert(
                eventId = nextEventId("v2_review_$alertId"),
                alertId = alertId
            )
        )

    fun unreviewAlert(alertId: String): SimActionResult =
        dispatch(
            SimulationAction.UnreviewAlert(
                eventId = nextEventId("v2_unreview_$alertId"),
                alertId = alertId
            )
        )

    fun quickAddToCart(medicineId: String, quantity: Int = 1): SimActionResult =
        dispatch(
            SimulationAction.AddToCart(
                eventId = nextEventId("v2_med_to_pos_$medicineId"),
                medicineId = medicineId,
                quantity = quantity
            )
        )

    fun switchDemoUser(staffId: String, demoPin: String): SimActionResult =
        dispatch(
            SimulationAction.SwitchDemoUser(
                eventId = nextEventId("v2_switch_user_$staffId"),
                staffId = staffId,
                demoPin = demoPin
            )
        )

    fun resetDemo(): SimActionResult =
        store.resetDemo(eventId = nextEventId("v2_reset"))

    companion object {
        val SILENT_CART_ACTIONS: Set<String> = setOf(
            "AddToCart",
            "UpdateCartQuantity",
            "RemoveFromCart",
            "SetCartDiscount"
        )

        fun shouldShowEventBanner(actionName: String): Boolean =
            actionName !in SILENT_CART_ACTIONS
    }
}
