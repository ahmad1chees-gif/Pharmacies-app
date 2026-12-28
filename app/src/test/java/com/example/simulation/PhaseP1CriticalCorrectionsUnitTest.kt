package com.example.simulation

import com.example.simulation.action.CreatePoLineRequest
import com.example.simulation.action.PrescriptionLineRequest
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.ReturnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.engine.SimulationStore
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimMedicineCategory
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimReturnLine
import com.example.simulation.model.SimSaleLine
import com.example.simulation.model.SimSaleLineBatchPick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Focused acceptance tests for P1 Critical Operational Corrections:
 * - AUD-01: Exact returnedCogs for multi-batch & sequential returns (+ weighted-avg fallback).
 * - AUD-02: Quarantined return batches preserve original batch expiry & unit cost.
 * - AUD-04: Rx-only medicines require a linked APPROVED prescription covering them at checkout.
 */
class PhaseP1CriticalCorrectionsUnitTest {

    private fun setupMultiBatchOtcMedicine(store: SimulationStore): Triple<String, String, String> {
        val medRes = store.dispatch(
            SimulationAction.AddMedicine(
                eventId = "p1_med_add",
                tradeName = "مسكن متعدد الدفعات",
                genericName = "MultiBatchTest",
                strength = "250 mg",
                category = SimMedicineCategory.PAIN_RELIEF,
                salePriceIqd = 10_000,
                requiresPrescription = false
            )
        ) as SimActionResult.Accepted
        val medId = medRes.referenceId!!

        // Batch 1 (earlier expiry, cheaper cost): 3 packs @ 2,000 IQD, expires 2027-03-01 (60 days)
        val po1 = (store.dispatch(
            SimulationAction.CreatePurchaseOrder(
                eventId = "p1_po1",
                supplierId = "sup_01",
                lines = listOf(CreatePoLineRequest(medId, orderedPaidPacks = 3, orderedFocPacks = 0, unitCostIqd = 2_000))
            )
        ) as SimActionResult.Accepted).referenceId!!
        store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "p1_grn1",
                purchaseOrderId = po1,
                lines = listOf(ReceiveGrnLineRequest(medId, 3, 0, "MB-EARLY-01", "2027-03-01", 60))
            )
        )

        // Batch 2 (later expiry, higher cost): 5 packs @ 5,000 IQD, expires 2028-09-15 (520 days)
        val po2 = (store.dispatch(
            SimulationAction.CreatePurchaseOrder(
                eventId = "p1_po2",
                supplierId = "sup_01",
                lines = listOf(CreatePoLineRequest(medId, orderedPaidPacks = 5, orderedFocPacks = 0, unitCostIqd = 5_000))
            )
        ) as SimActionResult.Accepted).referenceId!!
        store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "p1_grn2",
                purchaseOrderId = po2,
                lines = listOf(ReceiveGrnLineRequest(medId, 5, 0, "MB-LATE-02", "2028-09-15", 520))
            )
        )

        val earlyBatchId = store.state.value.batches.first { it.batchNumber == "MB-EARLY-01" }.id
        val lateBatchId = store.state.value.batches.first { it.batchNumber == "MB-LATE-02" }.id
        return Triple(medId, earlyBatchId, lateBatchId)
    }

    @Test
    fun `AUD01 and AUD02 multi-batch sequential returns compute exact COGS and preserve expiry and cost`() {
        val store = SimulationStore()
        val baseFinance = SimulationSelectors.financeSummary(store.state.value)
        val (medId, _, _) = setupMultiBatchOtcMedicine(store)

        // Sell 5 packs -> FEFO picks 3 @ 2,000 (6,000) + 2 @ 5,000 (10,000) = 16,000 total COGS
        assertTrue(store.dispatch(SimulationAction.AddToCart("p1_cart", medId, 5)) is SimActionResult.Accepted)
        val saleRes = store.dispatch(SimulationAction.CompleteSale("p1_sale", SimPaymentMode.CASH)) as SimActionResult.Accepted
        val invoiceId = saleRes.referenceId!!
        val sellableAfterSale = SimulationSelectors.sellableStockFor(store.state.value, medId)
        assertEquals(3, sellableAfterSale)

        val financeAfterSale = SimulationSelectors.financeSummary(store.state.value)
        assertEquals(baseFinance.estimatedCogsIqd + 16_000, financeAfterSale.estimatedCogsIqd)

        // First partial return: 4 packs -> consumes 3 from MB-EARLY-01 (6,000) + 1 from MB-LATE-02 (5,000) = 11,000 COGS
        val ret1Res = store.dispatch(
            SimulationAction.ProcessReturn("p1_ret1", invoiceId, listOf(ReturnLineRequest(medId, 4)), "مرتجع جزئي أول")
        ) as SimActionResult.Accepted
        val ret1 = store.state.value.saleReturns.first { it.id == ret1Res.referenceId }
        val ret1Line = ret1.lines.single()
        assertEquals(11_000, ret1Line.estimatedCostIqd)
        assertEquals(2, ret1Line.allQuarantineBatchIds.size)

        // Verify quarantined batches preserve original expiry, daysToExpiry, and unitCost, and stay out of sellable stock
        val qBatches1 = ret1Line.allQuarantineBatchIds.map { id -> store.state.value.batches.first { it.id == id } }
        assertTrue(qBatches1.all { it.status == SimBatchStatus.QUARANTINED && it.availableQty == 0 && !it.isDispenseEligible })
        assertEquals("2027-03-01", qBatches1[0].expiryDateLabel)
        assertEquals(60, qBatches1[0].daysToExpiry)
        assertEquals(2_000, qBatches1[0].unitCostIqd)
        assertEquals(3, qBatches1[0].isolatedQty)
        assertEquals("2028-09-15", qBatches1[1].expiryDateLabel)
        assertEquals(520, qBatches1[1].daysToExpiry)
        assertEquals(5_000, qBatches1[1].unitCostIqd)
        assertEquals(1, qBatches1[1].isolatedQty)
        assertEquals(sellableAfterSale, SimulationSelectors.sellableStockFor(store.state.value, medId))

        // Both FinanceSummary and PeriodReport must reflect exact remaining COGS (16,000 - 11,000 = 5,000)
        assertEquals(baseFinance.estimatedCogsIqd + 5_000, SimulationSelectors.financeSummary(store.state.value).estimatedCogsIqd)
        assertEquals(baseFinance.estimatedCogsIqd + 5_000, SimulationR4Selectors.buildPeriodReport(store.state.value, onlyToday = true).estimatedCogsIqd)

        // Second return: remaining 1 pack -> must come from MB-LATE-02 @ 5,000 (NOT first pick @ 2,000!)
        val ret2Res = store.dispatch(
            SimulationAction.ProcessReturn("p1_ret2", invoiceId, listOf(ReturnLineRequest(medId, 1)), "مرتجع متبقٍ")
        ) as SimActionResult.Accepted
        val ret2Line = store.state.value.saleReturns.first { it.id == ret2Res.referenceId }.lines.single()
        assertEquals(5_000, ret2Line.estimatedCostIqd)
        assertEquals(1, ret2Line.allQuarantineBatchIds.size)
        val qBatch2 = store.state.value.batches.first { it.id == ret2Line.allQuarantineBatchIds.single() }
        assertEquals("2028-09-15", qBatch2.expiryDateLabel)
        assertEquals(520, qBatch2.daysToExpiry)
        assertEquals(5_000, qBatch2.unitCostIqd)
        assertEquals(1, qBatch2.isolatedQty)

        // Total COGS after full return must equal exact baseline again (zero drift)
        assertEquals(baseFinance.estimatedCogsIqd, SimulationSelectors.financeSummary(store.state.value).estimatedCogsIqd)
        assertEquals(baseFinance.estimatedCogsIqd, SimulationR4Selectors.buildPeriodReport(store.state.value, onlyToday = true).estimatedCogsIqd)
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun `AUD01 legacy return line without explicit cost falls back to weighted average`() {
        val origLine = SimSaleLine(
            medicineId = "med_x",
            medicineName = "دواء اختبار",
            quantity = 4,
            unitPriceIqd = 10_000,
            lineSubtotalIqd = 40_000,
            batchPicks = listOf(
                SimSaleLineBatchPick("b1", "B-1", quantity = 1, unitCostIqd = 2_000),
                SimSaleLineBatchPick("b2", "B-2", quantity = 3, unitCostIqd = 6_000)
            )
        )
        // Total cost = 2,000 + 18,000 = 20,000 over 4 units -> weighted avg = 5,000/unit -> 2 units = 10,000
        val legacyReturn = SimReturnLine("med_x", quantity = 2, refundGrossIqd = 20_000, quarantineBatchId = "q1")
        assertEquals(10_000, SimulationCalculators.returnedLineCostIqd(origLine, legacyReturn))
    }

    @Test
    fun `AUD04 blocks Rx-only sale without matching approved prescription and allows once linked`() {
        val store = SimulationStore()
        val stockBefore = SimulationSelectors.sellableStockFor(store.state.value, "med_04")
        val invoicesBefore = store.state.value.invoices.size

        // Direct add to cart stays allowed so pharmacist sees warning; checkout MUST reject
        assertTrue(store.dispatch(SimulationAction.AddToCart("rx_add_1", "med_04", 1)) is SimActionResult.Accepted)
        val blocked = store.dispatch(SimulationAction.CompleteSale("rx_sale_blocked", SimPaymentMode.CASH))
        assertTrue(blocked is SimActionResult.Rejected)
        assertEquals(SimErrorCode.INVALID_STATE_TRANSITION, (blocked as SimActionResult.Rejected).code)
        assertEquals(stockBefore, SimulationSelectors.sellableStockFor(store.state.value, "med_04"))
        assertEquals(invoicesBefore, store.state.value.invoices.size)

        // Linking an approved prescription for a DIFFERENT medicine (med_06) must STILL reject med_04
        val otherRxId = (store.dispatch(
            SimulationAction.CreatePrescription(
                eventId = "rx_other_create",
                patientAlias = "مريض آخر",
                patientAgeLabel = "29 سنة",
                doctorName = "د. سامر",
                clinicName = "عيادة",
                lines = listOf(PrescriptionLineRequest("med_06", 1, "قرص يومياً"))
            )
        ) as SimActionResult.Accepted).referenceId!!
        store.dispatch(SimulationAction.ApprovePrescription("rx_other_approve", otherRxId))
        store.dispatch(SimulationAction.LoadPrescriptionToCart("rx_other_load", otherRxId))
        store.dispatch(SimulationAction.AddToCart("rx_add_med04_extra", "med_04", 1))
        val mismatched = store.dispatch(SimulationAction.CompleteSale("rx_sale_mismatch", SimPaymentMode.CASH))
        assertTrue(mismatched is SimActionResult.Rejected)
        assertEquals(SimErrorCode.INVALID_STATE_TRANSITION, (mismatched as SimActionResult.Rejected).code)

        // Linking an approved prescription covering med_04 succeeds cleanly
        val validRxId = (store.dispatch(
            SimulationAction.CreatePrescription(
                eventId = "rx_valid_create",
                patientAlias = "مريض مطابق",
                patientAgeLabel = "42 سنة",
                doctorName = "د. ريم",
                clinicName = "عيادة",
                lines = listOf(PrescriptionLineRequest("med_04", 1, "كبسولة كل 8 ساعات"))
            )
        ) as SimActionResult.Accepted).referenceId!!
        store.dispatch(SimulationAction.ApprovePrescription("rx_valid_approve", validRxId))
        store.dispatch(SimulationAction.LoadPrescriptionToCart("rx_valid_load", validRxId))
        val ok = store.dispatch(SimulationAction.CompleteSale("rx_sale_ok", SimPaymentMode.CASH))
        assertTrue(ok is SimActionResult.Accepted)
        assertEquals(stockBefore - 1, SimulationSelectors.sellableStockFor(store.state.value, "med_04"))
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }
}
