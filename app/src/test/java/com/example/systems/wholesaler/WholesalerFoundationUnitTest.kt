package com.example.systems.wholesaler

import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationStore
import com.example.systems.wholesaler.simulation.action.WholesalerAction
import com.example.systems.wholesaler.simulation.engine.WholesalerReducer
import com.example.systems.wholesaler.simulation.engine.WholesalerSelectors
import com.example.systems.wholesaler.simulation.engine.WholesalerStore
import com.example.systems.wholesaler.simulation.model.WholesalerActionResult
import com.example.systems.wholesaler.simulation.model.WholesalerCustomerStatus
import com.example.systems.wholesaler.simulation.model.WholesalerErrorCode
import com.example.systems.wholesaler.simulation.model.WholesalerInvoicePaymentStatus
import com.example.systems.wholesaler.simulation.model.WholesalerOrder
import com.example.systems.wholesaler.simulation.model.WholesalerOrderLine
import com.example.systems.wholesaler.simulation.model.WholesalerOrderStatus
import com.example.systems.wholesaler.simulation.seed.WholesalerSeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests verifying Phase 3 Wholesaler foundation rules and strict isolation.
 */
class WholesalerFoundationUnitTest {

    @Test
    fun `seed dataset satisfies all structural and financial invariants`() {
        val state = WholesalerSeedData.createInitialState()
        val issues = WholesalerSelectors.verifyInvariants(state)
        assertTrue("Expected zero invariant issues, got: $issues", issues.isEmpty())

        val summary = WholesalerSelectors.dashboardSummary(state)
        assertEquals(4, summary.customerCount)
        assertEquals(2, summary.incomingOrdersCount)
        assertEquals(1, summary.preparingOrdersCount)
        assertEquals(1, summary.invoicedOrdersCount)
        assertEquals(3_300_000, summary.issuedSalesIqd)
        assertEquals(600_000, summary.collectedCashIqd)
        assertEquals(2_700_000, summary.totalReceivablesIqd)
        assertEquals(1, summary.stockBuckets.expiredBatchCount)
        assertEquals(1, summary.stockBuckets.quarantinedBatchCount)
    }

    @Test
    fun `wholesaler and pharmacy stores are completely isolated`() {
        val pharmacyStore = SimulationStore()
        val wholesalerStore = WholesalerStore()

        val initialWhBatches = wholesalerStore.state.value.batches
        val initialPhCart = pharmacyStore.state.value.activeCart

        val whResult = wholesalerStore.dispatch(
            WholesalerAction.ApproveAndReserveOrder("wh_iso_1", "wh_ord_01")
        )
        assertTrue(whResult is WholesalerActionResult.Accepted)
        assertEquals(initialPhCart, pharmacyStore.state.value.activeCart)

        val medId = pharmacyStore.state.value.medicines.first().id
        pharmacyStore.dispatch(SimulationAction.AddToCart("ph_iso_1", medId, 3))
        assertNotEquals(initialWhBatches, wholesalerStore.state.value.batches)

        val whOrdersAfterPharmacyMutation = wholesalerStore.state.value.orders
        pharmacyStore.resetDemo("ph_reset_iso")
        assertEquals(whOrdersAfterPharmacyMutation, wholesalerStore.state.value.orders)
    }

    @Test
    fun `order lifecycle approves FEFO reserves picks and issues unpaid invoice`() {
        val store = WholesalerStore()
        val initialCash = WholesalerSelectors.dashboardSummary(store.state.value).collectedCashIqd
        val initialReceivables = WholesalerSelectors.dashboardSummary(store.state.value).totalReceivablesIqd

        // Approve wh_ord_01 (50 paid + 5 bonus of wh_prod_02, 40 paid of wh_prod_04)
        val approveRes = store.dispatch(WholesalerAction.ApproveAndReserveOrder("ev_app_1", "wh_ord_01"))
        assertTrue(approveRes is WholesalerActionResult.Accepted)

        val afterApprove = store.state.value
        val ord1 = afterApprove.orders.first { it.id == "wh_ord_01" }
        assertEquals(WholesalerOrderStatus.APPROVED_RESERVED, ord1.status)
        // Must NOT allocate from expired wh_bat_04 or quarantined wh_bat_07
        assertTrue(ord1.allocations.none { it.batchId == "wh_bat_04" || it.batchId == "wh_bat_07" })
        assertEquals(55, afterApprove.batches.first { it.id == "wh_bat_03" }.reservedQty)
        assertEquals(40, afterApprove.batches.first { it.id == "wh_bat_06" }.reservedQty)

        // Start picking
        val pickRes = store.dispatch(WholesalerAction.StartOrderPicking("ev_pick_1", "wh_ord_01"))
        assertTrue(pickRes is WholesalerActionResult.Accepted)
        assertEquals(WholesalerOrderStatus.PICKING, store.state.value.orders.first { it.id == "wh_ord_01" }.status)

        // Issue invoice -> MUST be UNPAID (collectedIqd == 0) and increase receivables, NOT cash!
        val invRes = store.dispatch(WholesalerAction.IssueWholesaleInvoice("ev_inv_1", "wh_ord_01"))
        assertTrue(invRes is WholesalerActionResult.Accepted)

        val finalState = store.state.value
        val newInv = finalState.invoices.first { it.orderId == "wh_ord_01" }
        assertEquals(0, newInv.collectedIqd)
        assertEquals(WholesalerInvoicePaymentStatus.UNPAID, newInv.paymentStatus)
        assertEquals(430_000, newInv.totalIqd) // 50*5000 + 40*4500 = 250k + 180k

        val finalSummary = WholesalerSelectors.dashboardSummary(finalState)
        assertEquals("Issuing invoice must never record cash collection", initialCash, finalSummary.collectedCashIqd)
        assertEquals(initialReceivables + 430_000, finalSummary.totalReceivablesIqd)
        assertTrue(WholesalerSelectors.verifyInvariants(finalState).isEmpty())
    }

    @Test
    fun `cancel order releases reserved stock back to available`() {
        val store = WholesalerStore()
        val batBefore = store.state.value.batches.first { it.id == "wh_bat_01" }
        assertEquals(180, batBefore.availableQty)
        assertEquals(66, batBefore.reservedQty)

        val cancelRes = store.dispatch(WholesalerAction.CancelOrder("ev_cancel_1", "wh_ord_04", "طلب العميل"))
        assertTrue(cancelRes is WholesalerActionResult.Accepted)

        val batAfter = store.state.value.batches.first { it.id == "wh_bat_01" }
        assertEquals(246, batAfter.availableQty)
        assertEquals(0, batAfter.reservedQty)
        assertEquals(WholesalerOrderStatus.CANCELLED, store.state.value.orders.first { it.id == "wh_ord_04" }.status)
        assertTrue(WholesalerSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun `rejects reserving expired and quarantined batches`() {
        val store = WholesalerStore()

        val expiredRes = store.dispatch(WholesalerAction.ReserveBatchQuantity("ev_exp_1", "wh_bat_04", 5))
        assertTrue(expiredRes is WholesalerActionResult.Rejected)
        assertEquals(WholesalerErrorCode.EXPIRED_BATCH_NOT_ALLOWED, (expiredRes as WholesalerActionResult.Rejected).code)

        val quarantinedRes = store.dispatch(WholesalerAction.ReserveBatchQuantity("ev_quar_1", "wh_bat_07", 5))
        assertTrue(quarantinedRes is WholesalerActionResult.Rejected)
        assertEquals(WholesalerErrorCode.INVALID_STATE_TRANSITION, (quarantinedRes as WholesalerActionResult.Rejected).code)
    }

    @Test
    fun `rejects over-reservation and invalid quantities`() {
        val store = WholesalerStore()

        val overRes = store.dispatch(WholesalerAction.ReserveBatchQuantity("ev_over_1", "wh_bat_09", 9999))
        assertTrue(overRes is WholesalerActionResult.Rejected)
        assertEquals(WholesalerErrorCode.INSUFFICIENT_AVAILABLE_STOCK, (overRes as WholesalerActionResult.Rejected).code)

        val zeroRes = store.dispatch(WholesalerAction.ReserveBatchQuantity("ev_zero_1", "wh_bat_09", 0))
        assertTrue(zeroRes is WholesalerActionResult.Rejected)
        assertEquals(WholesalerErrorCode.INVALID_QUANTITY, (zeroRes as WholesalerActionResult.Rejected).code)
    }

    @Test
    fun `rejects credit-hold customer and credit-limit violation`() {
        val seed = WholesalerSeedData.createInitialState()
        val holdOrder = WholesalerOrder(
            id = "wh_ord_hold",
            orderNumber = "WHO-HOLD",
            customerId = "wh_cust_04",
            dateLabel = seed.currentDateLabel,
            status = WholesalerOrderStatus.INCOMING,
            lines = listOf(WholesalerOrderLine("wh_prod_01", 10, 0, 2_500))
        )
        val overCreditOrder = WholesalerOrder(
            id = "wh_ord_credit",
            orderNumber = "WHO-CR",
            customerId = "wh_cust_03", // credit limit 2,500,000
            dateLabel = seed.currentDateLabel,
            status = WholesalerOrderStatus.INCOMING,
            lines = listOf(WholesalerOrderLine("wh_prod_05", 500, 0, 6_000)) // 3,000,000
        )
        val customState = seed.copy(orders = seed.orders + holdOrder + overCreditOrder)
        assertEquals(WholesalerCustomerStatus.CREDIT_HOLD, customState.customers.first { it.id == "wh_cust_04" }.accountStatus)

        val holdRes = WholesalerReducer.reduce(customState, WholesalerAction.ApproveAndReserveOrder("ev_hold", "wh_ord_hold")).result
        assertTrue(holdRes is WholesalerActionResult.Rejected)
        assertEquals(WholesalerErrorCode.CUSTOMER_ON_CREDIT_HOLD, (holdRes as WholesalerActionResult.Rejected).code)

        val creditRes = WholesalerReducer.reduce(customState, WholesalerAction.ApproveAndReserveOrder("ev_cred", "wh_ord_credit")).result
        assertTrue(creditRes is WholesalerActionResult.Rejected)
        assertEquals(WholesalerErrorCode.CREDIT_LIMIT_EXCEEDED, (creditRes as WholesalerActionResult.Rejected).code)
    }

    @Test
    fun `duplicate eventId is rejected idempotently`() {
        val store = WholesalerStore()
        val first = store.dispatch(WholesalerAction.ReserveBatchQuantity("dup_ev_1", "wh_bat_02", 10))
        val second = store.dispatch(WholesalerAction.ReserveBatchQuantity("dup_ev_1", "wh_bat_02", 10))

        assertTrue(first is WholesalerActionResult.Accepted)
        assertTrue(second is WholesalerActionResult.Rejected)
        assertEquals(WholesalerErrorCode.DUPLICATE_EVENT, (second as WholesalerActionResult.Rejected).code)
        assertEquals(410, store.state.value.batches.first { it.id == "wh_bat_02" }.availableQty)
    }
}
