package com.example.simulation

import com.example.simulation.action.CreatePoLineRequest
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationR5Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.engine.SimulationStore
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimSupplierInvoicePaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseG3F12SupplierPaymentUnitTest {

    /**
     * Helper: creates, fully receives, and invoices a new PO for [supplierId],
     * returning the new SUPPLIER_INVOICE SimFinancialEntry.id.
     */
    private fun createInvoicedPo(
        store: SimulationStore,
        tag: String,
        supplierId: String,
        medicineId: String,
        paidPacks: Int,
        unitCostIqd: Int
    ): String {
        val createRes = store.dispatch(
            SimulationAction.CreatePurchaseOrder(
                eventId = "create_$tag",
                supplierId = supplierId,
                lines = listOf(CreatePoLineRequest(medicineId, paidPacks, 0, unitCostIqd))
            )
        ) as SimActionResult.Accepted
        val poId = createRes.referenceId!!

        val grnRes = store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "grn_$tag",
                purchaseOrderId = poId,
                lines = listOf(ReceiveGrnLineRequest(medicineId, paidPacks, 0, "B-$tag", "2028-06-01", 520))
            )
        )
        assertTrue(grnRes is SimActionResult.Accepted)

        val invRes = store.dispatch(
            SimulationAction.InvoicePurchaseOrder("inv_$tag", poId)
        )
        assertTrue(invRes is SimActionResult.Accepted)

        val invoiceEntry = store.state.value.financialEntries.last {
            it.type == SimFinancialEntryType.SUPPLIER_INVOICE && it.referenceId == poId
        }
        return invoiceEntry.id
    }

    @Test
    fun `two invoices for same supplier keep completely independent payment statuses`() {
        val store = SimulationStore()
        // Seed already has fin_4 for sup_03 (po_099) worth 135,000 IQD
        val inv1Id = "fin_4"
        val inv2Id = createInvoicedPo(store, "p2", "sup_03", "med_09", paidPacks = 10, unitCostIqd = 6_000) // 60,000 IQD

        val s1Initial = SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, inv1Id)!!
        val s2Initial = SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, inv2Id)!!
        assertEquals(SimSupplierInvoicePaymentStatus.UNPAID, s1Initial.status)
        assertEquals(0, s1Initial.paidAmountIqd)
        assertEquals(135_000, s1Initial.remainingIqd)
        assertEquals(SimSupplierInvoicePaymentStatus.UNPAID, s2Initial.status)
        assertEquals(60_000, s2Initial.remainingIqd)
        assertEquals(195_000, SimulationSelectors.supplierOutstandingIqd(store.state.value, "sup_03"))

        // Partial payment on inv2 ONLY (20,000)
        val payPartial = store.dispatch(
            SimulationAction.RecordSupplierPayment(
                eventId = "pay_inv2_partial",
                supplierId = "sup_03",
                amountIqd = 20_000,
                targetInvoiceEntryId = inv2Id
            )
        )
        assertTrue(payPartial is SimActionResult.Accepted)

        val pEntry1 = store.state.value.financialEntries.last { it.eventId == "pay_inv2_partial" }
        assertEquals("sup_03", pEntry1.referenceId)
        assertEquals(inv2Id, pEntry1.linkedInvoiceEntryId)

        val s1AfterPartial = SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, inv1Id)!!
        val s2AfterPartial = SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, inv2Id)!!
        assertEquals(SimSupplierInvoicePaymentStatus.UNPAID, s1AfterPartial.status)
        assertEquals(0, s1AfterPartial.paidAmountIqd)
        assertEquals(135_000, s1AfterPartial.remainingIqd)
        assertEquals(SimSupplierInvoicePaymentStatus.PARTIALLY_PAID, s2AfterPartial.status)
        assertEquals(20_000, s2AfterPartial.paidAmountIqd)
        assertEquals(40_000, s2AfterPartial.remainingIqd)

        // Complete payment on inv2 (40,000)
        val payRest = store.dispatch(
            SimulationAction.RecordSupplierPayment(
                eventId = "pay_inv2_rest",
                supplierId = "sup_03",
                amountIqd = 40_000,
                targetInvoiceEntryId = inv2Id
            )
        )
        assertTrue(payRest is SimActionResult.Accepted)

        val s1AfterFull = SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, inv1Id)!!
        val s2AfterFull = SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, inv2Id)!!
        assertEquals(SimSupplierInvoicePaymentStatus.UNPAID, s1AfterFull.status)
        assertEquals(0, s1AfterFull.paidAmountIqd)
        assertEquals(135_000, s1AfterFull.remainingIqd)
        assertEquals(SimSupplierInvoicePaymentStatus.PAID, s2AfterFull.status)
        assertEquals(60_000, s2AfterFull.paidAmountIqd)
        assertEquals(0, s2AfterFull.remainingIqd)

        // No double counting across selectors & reports
        assertEquals(135_000, SimulationSelectors.supplierOutstandingIqd(store.state.value, "sup_03"))
        assertEquals(0, SimulationSelectors.unallocatedSupplierPaymentsIqd(store.state.value, "sup_03"))
        assertEquals(135_000, SimulationSelectors.totalPayablesIqd(store.state.value))
        assertEquals(60_000, SimulationR4Selectors.buildPeriodReport(store.state.value, onlyToday = true).supplierPaidIqd)
        val supPerf = SimulationR5Selectors.buildAnalyticsBundle(store.state.value).supplierPerformance.first { it.supplierId == "sup_03" }
        assertEquals(195_000, supPerf.invoicedTotalIqd)
        assertEquals(60_000, supPerf.cashPaidTotalIqd)
        assertEquals(0, supPerf.returnCreditsTotalIqd)
        @Suppress("DEPRECATION")
        assertEquals(60_000, supPerf.paidTotalIqd)
        assertEquals(135_000, supPerf.netBalanceIqd)
        assertEquals(0, supPerf.creditBalanceIqd)
        assertEquals(135_000, supPerf.outstandingIqd)
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun `unallocated legacy payment reduces supplier balance without altering invoice status or double counting`() {
        val store = SimulationStore()
        val invId = "fin_4" // 135,000 IQD for sup_03

        val res = store.dispatch(
            SimulationAction.RecordSupplierPayment(
                eventId = "legacy_pay_1",
                supplierId = "sup_03",
                amountIqd = 50_000
                // targetInvoiceEntryId omitted (null)
            )
        )
        assertTrue(res is SimActionResult.Accepted)

        val paymentEntry = store.state.value.financialEntries.last { it.eventId == "legacy_pay_1" }
        assertNull(paymentEntry.linkedInvoiceEntryId)
        assertEquals("sup_03", paymentEntry.referenceId)

        // Unallocated payment must NOT mark fin_4 as paid or partially paid
        val invSummary = SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, invId)!!
        assertEquals(SimSupplierInvoicePaymentStatus.UNPAID, invSummary.status)
        assertEquals(0, invSummary.paidAmountIqd)
        assertEquals(135_000, invSummary.remainingIqd)

        assertEquals(50_000, SimulationSelectors.unallocatedSupplierPaymentsIqd(store.state.value, "sup_03"))
        assertEquals(85_000, SimulationSelectors.supplierOutstandingIqd(store.state.value, "sup_03"))
        assertEquals(85_000, SimulationSelectors.totalPayablesIqd(store.state.value))

        // Paying full invoice amount (135,000) must be REJECTED because supplier outstanding is only 85,000
        // (must NOT auto-clamp to 85,000!)
        val beforeCount = store.state.value.financialEntries.size
        val overOutstanding = store.dispatch(
            SimulationAction.RecordSupplierPayment(
                eventId = "alloc_over_outstanding",
                supplierId = "sup_03",
                amountIqd = 135_000,
                targetInvoiceEntryId = invId
            )
        )
        assertTrue(overOutstanding is SimActionResult.Rejected)
        assertEquals(SimErrorCode.NEGATIVE_RESULT_PREVENTED, (overOutstanding as SimActionResult.Rejected).code)
        assertEquals(beforeCount, store.state.value.financialEntries.size)
        assertEquals(85_000, SimulationSelectors.supplierOutstandingIqd(store.state.value, "sup_03"))
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun `rejects overpayment exceeding invoice remaining even when total supplier outstanding is higher`() {
        val store = SimulationStore()
        val inv2Id = createInvoicedPo(store, "cap", "sup_03", "med_09", paidPacks = 5, unitCostIqd = 8_000) // 40,000 IQD
        // Total outstanding for sup_03 = 135,000 (fin_4) + 40,000 (inv2) = 175,000
        val beforeEntries = store.state.value.financialEntries

        val overPay = store.dispatch(
            SimulationAction.RecordSupplierPayment(
                eventId = "over_inv2",
                supplierId = "sup_03",
                amountIqd = 50_000, // > 40,000 invoice remaining, even though < 175,000 supplier total
                targetInvoiceEntryId = inv2Id
            )
        )
        assertTrue(overPay is SimActionResult.Rejected)
        assertEquals(SimErrorCode.NEGATIVE_RESULT_PREVENTED, (overPay as SimActionResult.Rejected).code)
        assertEquals(beforeEntries, store.state.value.financialEntries)
        assertEquals(0, SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, inv2Id)!!.paidAmountIqd)
    }

    @Test
    fun `rejects wrong supplier, missing invoice id, non-invoice entry, and non-positive amounts atomically`() {
        val store = SimulationStore()
        val sup1InvId = createInvoicedPo(store, "sup1", "sup_01", "med_01", paidPacks = 5, unitCostIqd = 2_000) // 10,000
        val beforeEntries = store.state.value.financialEntries

        // 1. Missing invoice id
        val missingRes = store.dispatch(
            SimulationAction.RecordSupplierPayment("bad_missing", "sup_03", 1_000, targetInvoiceEntryId = "fin_does_not_exist")
        )
        assertTrue(missingRes is SimActionResult.Rejected)
        assertEquals(SimErrorCode.ENTITY_NOT_FOUND, (missingRes as SimActionResult.Rejected).code)

        // 2. Non-SUPPLIER_INVOICE entry id (fin_1 is OPENING_CASH)
        val wrongTypeRes = store.dispatch(
            SimulationAction.RecordSupplierPayment("bad_type", "sup_03", 1_000, targetInvoiceEntryId = "fin_1")
        )
        assertTrue(wrongTypeRes is SimActionResult.Rejected)
        assertEquals(SimErrorCode.INVALID_STATE_TRANSITION, (wrongTypeRes as SimActionResult.Rejected).code)

        // 3. Invoice belongs to sup_01, payment specifies sup_03
        val wrongSupRes = store.dispatch(
            SimulationAction.RecordSupplierPayment("bad_sup", "sup_03", 1_000, targetInvoiceEntryId = sup1InvId)
        )
        assertTrue(wrongSupRes is SimActionResult.Rejected)
        assertEquals(SimErrorCode.INVALID_PAYMENT_ALLOCATION, (wrongSupRes as SimActionResult.Rejected).code)

        // 4. Zero & negative amounts (allocated & unallocated)
        listOf(
            SimulationAction.RecordSupplierPayment("bad_zero_alloc", "sup_03", 0, targetInvoiceEntryId = "fin_4"),
            SimulationAction.RecordSupplierPayment("bad_neg_alloc", "sup_03", -500, targetInvoiceEntryId = "fin_4"),
            SimulationAction.RecordSupplierPayment("bad_zero_gen", "sup_03", 0),
            SimulationAction.RecordSupplierPayment("bad_neg_gen", "sup_03", -100)
        ).forEach { act ->
            val r = store.dispatch(act)
            assertTrue("Expected reject for ${act.eventId}", r is SimActionResult.Rejected)
            assertEquals(SimErrorCode.INVALID_AMOUNT, (r as SimActionResult.Rejected).code)
        }

        // State completely untouched
        assertEquals(beforeEntries, store.state.value.financialEntries)
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun `idempotency prevents duplicate allocated payment and verifyInvariants flags corrupted links`() {
        val store = SimulationStore()
        val first = store.dispatch(
            SimulationAction.RecordSupplierPayment("idem_pay_1", "sup_03", 25_000, targetInvoiceEntryId = "fin_4")
        )
        assertTrue(first is SimActionResult.Accepted)

        val dup = store.dispatch(
            SimulationAction.RecordSupplierPayment("idem_pay_1", "sup_03", 25_000, targetInvoiceEntryId = "fin_4")
        )
        assertTrue(dup is SimActionResult.Rejected)
        assertEquals(SimErrorCode.DUPLICATE_EVENT, (dup as SimActionResult.Rejected).code)
        assertEquals(25_000, SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, "fin_4")!!.paidAmountIqd)

        // Corrupted state checks for verifyInvariants
        val corruptedMissing = store.state.value.copy(
            financialEntries = store.state.value.financialEntries + SimFinancialEntry(
                id = "fin_bad_missing",
                eventId = "ev_bad1",
                type = SimFinancialEntryType.SUPPLIER_PAYMENT_CASH,
                amountIqd = 1_000,
                referenceId = "sup_03",
                supplierId = "sup_03",
                linkedInvoiceEntryId = "fin_nonexistent"
            )
        )
        assertTrue(SimulationSelectors.verifyInvariants(corruptedMissing).any { it.contains("missing invoice") })

        val corruptedOver = store.state.value.copy(
            financialEntries = store.state.value.financialEntries + SimFinancialEntry(
                id = "fin_bad_over",
                eventId = "ev_bad2",
                type = SimFinancialEntryType.SUPPLIER_PAYMENT_CASH,
                amountIqd = 120_000, // 25k + 120k = 145k > 135k
                referenceId = "sup_03",
                supplierId = "sup_03",
                linkedInvoiceEntryId = "fin_4"
            )
        )
        assertTrue(SimulationSelectors.verifyInvariants(corruptedOver).any { it.contains("exceed invoice amount") })

        assertNotNull(SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, "fin_4"))
    }

    @Test
    fun `return credit exceeding invoices surfaces explicit credit balance without affecting cash and overpayment is flagged`() {
        val store = SimulationStore()
        val base = store.state.value
        val activeShiftId = base.activeShiftId!!
        val expectedCashBefore = SimulationSelectors.shiftExpectedCashIqd(base, activeShiftId)
        val periodCashPaidBefore = SimulationR4Selectors.buildPeriodReport(base, onlyToday = true).supplierPaidIqd
        val supId = "sup_03"
        val invoicedBefore = SimulationSelectors.supplierInvoicedTotalIqd(base, supId)

        // Add non-cash return credit exceeding total invoiced for sup_03
        val excessCredit = invoicedBefore + 40_000
        val creditState = base.copy(
            financialEntries = base.financialEntries + SimFinancialEntry(
                id = "fin_ret_credit_excess",
                eventId = "ev_ret_credit_excess",
                type = SimFinancialEntryType.SUPPLIER_RETURN_CREDIT,
                amountIqd = excessCredit,
                referenceId = "BATCH-EXCESS-01",
                supplierId = supId,
                shiftId = activeShiftId,
                isLiveToday = true
            )
        )
        assertEquals(expectedCashBefore, SimulationSelectors.shiftExpectedCashIqd(creditState, activeShiftId))
        assertEquals(periodCashPaidBefore, SimulationR4Selectors.buildPeriodReport(creditState, onlyToday = true).supplierPaidIqd)
        assertEquals(-40_000, SimulationSelectors.supplierNetBalanceIqd(creditState, supId))
        assertEquals(40_000, SimulationSelectors.supplierCreditBalanceIqd(creditState, supId))
        assertEquals(0, SimulationSelectors.supplierOutstandingIqd(creditState, supId))
        val perf = SimulationR5Selectors.buildAnalyticsBundle(creditState).supplierPerformance.first { it.supplierId == supId }
        assertEquals(0, perf.cashPaidTotalIqd)
        assertEquals(excessCredit, perf.returnCreditsTotalIqd)
        @Suppress("DEPRECATION")
        assertEquals(perf.cashPaidTotalIqd + perf.returnCreditsTotalIqd, perf.paidTotalIqd)
        assertEquals(-40_000, perf.netBalanceIqd)
        assertEquals(40_000, perf.creditBalanceIqd)
        assertEquals(0, perf.outstandingIqd)

        // Verify abnormal total cash overpayment is explicitly flagged by verifyInvariants
        val overpaidState = base.copy(
            financialEntries = base.financialEntries + SimFinancialEntry(
                id = "fin_cash_over_total",
                eventId = "ev_cash_over_total",
                type = SimFinancialEntryType.SUPPLIER_PAYMENT_CASH,
                amountIqd = invoicedBefore + 10_000,
                referenceId = supId,
                supplierId = supId,
                linkedInvoiceEntryId = null,
                shiftId = activeShiftId,
                isLiveToday = true
            )
        )
        assertTrue(
            SimulationSelectors.verifyInvariants(overpaidState)
                .any { it.contains("total cash payments") && it.contains("exceed total invoiced") }
        )
    }
}
