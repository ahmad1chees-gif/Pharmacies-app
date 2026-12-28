package com.example.simulation

import com.example.simulation.action.CreatePoLineRequest
import com.example.simulation.action.PrescriptionLineRequest
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.ReturnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.engine.SimulationStore
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimSaleInvoiceStatus
import com.example.simulation.model.SimShiftStatus
import com.example.simulation.model.SimStockMovementType
import com.example.simulation.seed.SimulationSeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM tests for the Phase R1 Unified Simulation Engine.
 * Every test creates its own fresh [SimulationStore] for complete test isolation.
 */
class SimulationEngineUnitTest {

    @Test
    fun `seed data satisfies all structural and relational invariants`() {
        val store = SimulationStore()
        val state = store.state.value

        assertTrue(SimulationSelectors.verifyInvariants(state).isEmpty())
        assertEquals(10, state.medicines.size)
        assertEquals(4, state.suppliers.size)
        assertEquals(15, state.batches.size)
        assertEquals(3, state.purchaseOrders.size)
        assertNotNull(state.activeShiftId)

        // med_01 has 12 (near-expiry) + 30 (available) = 42 sellable; quarantined (8) & expired (5) excluded!
        assertEquals(42, SimulationSelectors.sellableStockFor(state, "med_01"))

        val refInv = state.invoices.first { it.id == SimulationSeedData.REF_SPLIT_INVOICE_ID }
        assertEquals(100_000, refInv.netTotalIqd)
        assertEquals(60_000, refInv.paymentAllocation.cashIqd)
        assertEquals(40_000, refInv.paymentAllocation.cardIqd)

        // Active shift expected cash = opening 200,000 + cash sale 60,000 = 260,000
        assertEquals(260_000, SimulationSelectors.shiftExpectedCashIqd(state, SimulationSeedData.INITIAL_SHIFT_ID))

        // Alerts derive dynamically from real lists
        val alerts = SimulationSelectors.activeAlerts(state)
        assertTrue(alerts.any { it.id == "alt_near_expiry" })
        assertTrue(alerts.any { it.id == "alt_quarantined" })
        assertTrue(alerts.any { it.id == "alt_open_po" })
    }

    @Test
    fun `receiving purchase order with FOC updates stock, effective unit cost, and blocks over-receiving`() {
        val store = SimulationStore()
        val initialMed08Stock = SimulationSelectors.sellableStockFor(store.state.value, "med_08")

        // Partial receive of PO-2026-105 (med_08 ordered 10 paid + 2 FOC @ 8,600)
        val res1 = store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "ev_grn_partial",
                purchaseOrderId = "po_105",
                lines = listOf(
                    ReceiveGrnLineRequest(
                        medicineId = "med_08",
                        receivedPaidPacks = 5,
                        receivedFocPacks = 1,
                        batchNumber = "VD-2701-NEW",
                        expiryDateLabel = "2028-01-10",
                        daysToExpiry = 385
                    )
                )
            )
        )
        assertTrue(res1 is SimActionResult.Accepted)
        assertEquals(initialMed08Stock + 6, SimulationSelectors.sellableStockFor(store.state.value, "med_08"))
        val poAfterPartial = store.state.value.purchaseOrders.first { it.id == "po_105" }
        assertEquals(SimPurchaseOrderStatus.PARTIALLY_RECEIVED, poAfterPartial.status)

        // Effective unit cost = (5 * 8,600) / 6 = 7,167 rounded
        val newBatch = store.state.value.batches.first { it.batchNumber == "VD-2701-NEW" }
        assertEquals(7_167, newBatch.unitCostIqd)

        // Attempt to over-receive med_08 beyond remaining (5 paid left) -> rejected & state unchanged
        val snapshotBeforeFail = store.state.value
        val overRes = store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "ev_grn_over",
                purchaseOrderId = "po_105",
                lines = listOf(
                    ReceiveGrnLineRequest(
                        medicineId = "med_08",
                        receivedPaidPacks = 6,
                        receivedFocPacks = 0,
                        batchNumber = "VD-OVER",
                        expiryDateLabel = "2028-01-10",
                        daysToExpiry = 385
                    )
                )
            )
        )
        assertTrue(overRes is SimActionResult.Rejected)
        assertEquals(SimErrorCode.OVER_RECEIVE_NOT_ALLOWED, (overRes as SimActionResult.Rejected).code)
        assertEquals(snapshotBeforeFail, store.state.value)
    }

    @Test
    fun `cancelled purchase order cannot be received`() {
        val store = SimulationStore()
        assertTrue(
            store.dispatch(
                SimulationAction.CancelPurchaseOrder(eventId = "ev_cancel_po", purchaseOrderId = "po_105")
            ) is SimActionResult.Accepted
        )
        val snapshotBefore = store.state.value
        val recvRes = store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "ev_recv_cancelled",
                purchaseOrderId = "po_105",
                lines = listOf(
                    ReceiveGrnLineRequest("med_07", 5, 0, "AL-BLOCK", "2028-01-01", 376)
                )
            )
        )
        assertTrue(recvRes is SimActionResult.Rejected)
        assertEquals(SimErrorCode.INVALID_STATE_TRANSITION, (recvRes as SimActionResult.Rejected).code)
        assertEquals(snapshotBefore, store.state.value)
    }

    @Test
    fun `sale deducts FEFO batches and strictly skips expired and quarantined stock`() {
        val store = SimulationStore()
        // med_01: B-2601-A (12 near-expiry, 51d), B-2605-C (30 available, 273d), B-2409-Q (8 quarantined), B-2401-X (5 expired)
        assertTrue(store.dispatch(SimulationAction.AddToCart("ev_c1", "med_01", 15)) is SimActionResult.Accepted)
        val saleRes = store.dispatch(SimulationAction.CompleteSale("ev_s1", SimPaymentMode.CASH))
        assertTrue(saleRes is SimActionResult.Accepted)

        val state = store.state.value
        val bat1 = state.batches.first { it.id == "bat_01" }
        val bat2 = state.batches.first { it.id == "bat_02" }
        val batQ = state.batches.first { it.id == "bat_03" }
        val batX = state.batches.first { it.id == "bat_04" }

        assertEquals(0, bat1.availableQty)
        assertEquals(27, bat2.availableQty)
        assertEquals(8, batQ.isolatedQty) // untouched!
        assertEquals(5, batX.isolatedQty) // untouched!
        assertEquals(27, SimulationSelectors.sellableStockFor(state, "med_01"))
        assertTrue(SimulationSelectors.verifyInvariants(state).isEmpty())
    }

    @Test
    fun `selling more than sellable stock is rejected atomically without partial state changes`() {
        val store = SimulationStore()
        // med_01 has only 42 sellable even though totalQty across quarantined/expired is 55
        val before = store.state.value
        val addRes = store.dispatch(SimulationAction.AddToCart("ev_too_much", "med_01", 43))
        assertTrue(addRes is SimActionResult.Rejected)
        assertEquals(SimErrorCode.INSUFFICIENT_SELLABLE_STOCK, (addRes as SimActionResult.Rejected).code)
        assertEquals(before, store.state.value)

        // Even if cart holds 40 and then 5 get quarantined, checkout MUST fail atomically with zero deduction!
        assertTrue(store.dispatch(SimulationAction.AddToCart("ev_cart_40", "med_01", 40)) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.QuarantineBatchQuantity("ev_q5", "bat_02", 5, "فحص جودة")) is SimActionResult.Accepted)
        val beforeSaleAttempt = store.state.value
        val checkoutRes = store.dispatch(SimulationAction.CompleteSale("ev_fail_sale", SimPaymentMode.CASH))
        assertTrue(checkoutRes is SimActionResult.Rejected)
        assertEquals(SimErrorCode.INSUFFICIENT_SELLABLE_STOCK, (checkoutRes as SimActionResult.Rejected).code)
        assertEquals(beforeSaleAttempt, store.state.value)
    }

    @Test
    fun `duplicate eventId is strictly ignored without repeating side effects`() {
        val store = SimulationStore()
        val first = store.dispatch(SimulationAction.AddToCart("ev_dup_01", "med_04", 2))
        assertTrue(first is SimActionResult.Accepted)
        val stateAfterFirst = store.state.value

        val duplicate = store.dispatch(SimulationAction.AddToCart("ev_dup_01", "med_04", 2))
        assertTrue(duplicate is SimActionResult.Rejected)
        assertEquals(SimErrorCode.DUPLICATE_EVENT, (duplicate as SimActionResult.Rejected).code)
        assertEquals(stateAfterFirst, store.state.value)
        assertEquals(2, store.state.value.activeCart.first().quantity)
    }

    @Test
    fun `full return on split-tender invoice preserves original reference, allocates refund proportionally, and quarantines stock`() {
        val store = SimulationStore()
        val invId = SimulationSeedData.REF_SPLIT_INVOICE_ID // 100,000 = 60k Cash + 40k Card (5 med_08 + 8 med_03)
        val initialMed03Sellable = SimulationSelectors.sellableStockFor(store.state.value, "med_03")

        // Return 5 units of med_03 (25,000 IQD -> 15,000 Cash + 10,000 Card)
        val retRes = store.dispatch(
            SimulationAction.ProcessReturn(
                eventId = "ev_ret_1",
                originalInvoiceId = invId,
                lines = listOf(ReturnLineRequest("med_03", 5)),
                reason = "مرتجع عميل جزئي"
            )
        )
        assertTrue(retRes is SimActionResult.Accepted)

        val state = store.state.value
        val updatedInv = state.invoices.first { it.id == invId }
        assertEquals(SimSaleInvoiceStatus.PARTIALLY_RETURNED, updatedInv.status)
        assertEquals(25_000, updatedInv.refundedTotalIqd)

        val saleReturn = state.saleReturns.first()
        assertEquals(invId, saleReturn.originalInvoiceId)
        assertEquals(25_000, saleReturn.refundTotalIqd)
        assertEquals(15_000, saleReturn.refundAllocation.cashIqd)
        assertEquals(10_000, saleReturn.refundAllocation.cardIqd)

        // Returned qty routed to QUARANTINED — sellable stock must NOT increase!
        assertEquals(initialMed03Sellable, SimulationSelectors.sellableStockFor(state, "med_03"))
        assertTrue(state.batches.any { it.id == saleReturn.lines.first().quarantineBatchId && it.status == SimBatchStatus.QUARANTINED && it.isolatedQty == 5 })

        // Shift expected cash drops by 15,000 (from 260,000 to 245,000)
        assertEquals(245_000, SimulationSelectors.shiftExpectedCashIqd(state, SimulationSeedData.INITIAL_SHIFT_ID))

        // Attempt to return 4 more med_03 (only 3 returnable left) -> rejected atomically
        val snapshotBeforeBadRet = store.state.value
        val badRet = store.dispatch(
            SimulationAction.ProcessReturn("ev_ret_bad", invId, listOf(ReturnLineRequest("med_03", 4)), "زيادة")
        )
        assertTrue(badRet is SimActionResult.Rejected)
        assertEquals(SimErrorCode.RETURN_EXCEEDS_SOLD, (badRet as SimActionResult.Rejected).code)
        assertEquals(snapshotBeforeBadRet, store.state.value)
    }

    @Test
    fun `end-to-end PO to GRN to Stock to POS to Return to Shift to Finance to Analytics cycle stays consistent`() {
        val store = SimulationStore()

        // 1. Create PO for med_05 (10 paid + 2 FOC @ 4,200)
        val poRes = store.dispatch(
            SimulationAction.CreatePurchaseOrder(
                eventId = "e2e_1",
                supplierId = "sup_01",
                lines = listOf(CreatePoLineRequest("med_05", orderedPaidPacks = 10, orderedFocPacks = 2, unitCostIqd = 4_200)),
                note = "اختبار دورة كاملة"
            )
        ) as SimActionResult.Accepted
        val poId = poRes.referenceId!!

        // 2. Receive full GRN -> adds 12 units of med_05 at effective cost 3,500
        val beforeStock = SimulationSelectors.sellableStockFor(store.state.value, "med_05")
        val grnRes = store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "e2e_2",
                purchaseOrderId = poId,
                lines = listOf(ReceiveGrnLineRequest("med_05", 10, 2, "AS-E2E-01", "2028-05-01", 497))
            )
        )
        assertTrue(grnRes is SimActionResult.Accepted)
        assertEquals(beforeStock + 12, SimulationSelectors.sellableStockFor(store.state.value, "med_05"))

        // 3. Invoice the PO -> updates supplier payables by 42,000
        val payablesBefore = SimulationSelectors.supplierOutstandingIqd(store.state.value, "sup_01")
        assertTrue(store.dispatch(SimulationAction.InvoicePurchaseOrder("e2e_3", poId)) is SimActionResult.Accepted)
        assertEquals(payablesBefore + 42_000, SimulationSelectors.supplierOutstandingIqd(store.state.value, "sup_01"))

        // 4. Create/approve/load Rx for Rx-only med_05 (4 packs, price 6,000 -> 24,000) & complete split sale (14k cash + 10k card)
        val rxRes = store.dispatch(
            SimulationAction.CreatePrescription(
                eventId = "e2e_rx_create",
                patientAlias = "مريض اختبار E2E",
                patientAgeLabel = "35 سنة",
                doctorName = "د. اختبار",
                clinicName = "عيادة افتراضية",
                lines = listOf(PrescriptionLineRequest("med_05", 4, "حسب الإرشادات"))
            )
        ) as SimActionResult.Accepted
        val rxId = rxRes.referenceId!!
        assertTrue(store.dispatch(SimulationAction.ApprovePrescription("e2e_rx_approve", rxId)) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.LoadPrescriptionToCart("e2e_rx_load", rxId)) is SimActionResult.Accepted)
        val saleRes = store.dispatch(
            SimulationAction.CompleteSale(
                eventId = "e2e_5",
                paymentMode = SimPaymentMode.SPLIT,
                customAllocation = SimPaymentAllocation(cashIqd = 14_000, cardIqd = 10_000, creditIqd = 0)
            )
        ) as SimActionResult.Accepted
        val invId = saleRes.referenceId!!
        assertEquals(beforeStock + 8, SimulationSelectors.sellableStockFor(store.state.value, "med_05"))

        // 5. Return 1 pack of med_05 (6,000 -> 3,500 cash + 2,500 card) into Quarantine
        assertTrue(
            store.dispatch(
                SimulationAction.ProcessReturn("e2e_6", invId, listOf(ReturnLineRequest("med_05", 1)), "فحص عينة")
            ) is SimActionResult.Accepted
        )

        // 6. Pay supplier 20,000 cash from active shift
        assertTrue(store.dispatch(SimulationAction.RecordSupplierPayment("e2e_7", "sup_01", 20_000)) is SimActionResult.Accepted)

        // 7. Close active shift with blind cash count 500 short
        val expectedCash = SimulationSelectors.shiftExpectedCashIqd(store.state.value, SimulationSeedData.INITIAL_SHIFT_ID)
        // Expected: 200,000 (open) + 60,000 (ref cash) + 14,000 (sale cash) - 3,500 (refund cash) - 20,000 (supplier) = 250,500
        assertEquals(250_500, expectedCash)
        assertTrue(store.dispatch(SimulationAction.CloseActiveShift("e2e_8", countedCashIqd = 250_000, closingNote = "فرق 500 تجريبي")) is SimActionResult.Accepted)

        val finalState = store.state.value
        assertNull(finalState.activeShiftId)
        assertEquals(SimShiftStatus.CLOSED, finalState.shifts.first().status)
        assertEquals(-500, finalState.shifts.first().varianceIqd)

        // 8. Verify derived Finance & Analytics match live state 100%
        val finance = SimulationSelectors.financeSummary(finalState)
        // Net sales: 100,000 (ref) + 24,000 (sale) - 6,000 (return) = 118,000
        assertEquals(118_000, finance.netSalesIqd)
        // Remaining supplier payables: 135,000 (po_099) + 42,000 (new po) - 20,000 (paid) = 157,000
        assertEquals(157_000, finance.supplierPayablesIqd)

        val analytics = SimulationSelectors.analyticsSummary(finalState)
        assertEquals(118_000, analytics.liveTodayNetSalesIqd)
        assertEquals(118_000, analytics.dailySeries.last().netSalesIqd)
        assertTrue(analytics.dailySeries.last().isLiveToday)
        assertTrue(finalState.stockMovements.any { it.type == SimStockMovementType.GRN_IN })
        assertTrue(finalState.stockMovements.any { it.type == SimStockMovementType.SALE_OUT })
        assertTrue(finalState.stockMovements.any { it.type == SimStockMovementType.RETURN_TO_QUARANTINE })
        assertTrue(SimulationSelectors.verifyInvariants(finalState).isEmpty())

        // 9. Reset Demo restores exact initial seed snapshot
        assertTrue(store.resetDemo("e2e_reset") is SimActionResult.Accepted)
        val resetState = store.state.value
        val freshSeed = SimulationSeedData.createInitialState()
        assertEquals(freshSeed.medicines, resetState.medicines)
        assertEquals(freshSeed.batches, resetState.batches)
        assertEquals(freshSeed.purchaseOrders, resetState.purchaseOrders)
        assertEquals(freshSeed.invoices, resetState.invoices)
        assertEquals(freshSeed.saleReturns, resetState.saleReturns)
        assertEquals(freshSeed.financialEntries, resetState.financialEntries)
        assertEquals(freshSeed.activeShiftId, resetState.activeShiftId)
        assertEquals(100_000, SimulationSelectors.analyticsSummary(resetState).liveTodayNetSalesIqd)
    }

    @Test
    fun `invalid split payment and negative quantities are rejected`() {
        val store = SimulationStore()
        assertTrue(store.dispatch(SimulationAction.AddToCart("ev_ok", "med_02", 2)) is SimActionResult.Accepted) // 9,000 IQD
        val badSplit = store.dispatch(
            SimulationAction.CompleteSale(
                eventId = "ev_bad_split",
                paymentMode = SimPaymentMode.SPLIT,
                customAllocation = SimPaymentAllocation(cashIqd = 5_000, cardIqd = 3_000, creditIqd = 0)
            )
        )
        assertTrue(badSplit is SimActionResult.Rejected)
        assertEquals(SimErrorCode.INVALID_PAYMENT_ALLOCATION, (badSplit as SimActionResult.Rejected).code)
        assertEquals(2, store.state.value.activeCart.first().quantity)

        val negQty = store.dispatch(SimulationAction.UpdateCartQuantity("ev_neg", "med_02", -1))
        assertTrue(negQty is SimActionResult.Rejected)
        assertEquals(SimErrorCode.INVALID_QUANTITY, (negQty as SimActionResult.Rejected).code)
    }
}
