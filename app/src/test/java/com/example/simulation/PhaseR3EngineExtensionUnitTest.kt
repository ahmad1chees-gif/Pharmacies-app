package com.example.simulation

import com.example.simulation.action.CreatePoLineRequest
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.ReturnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.engine.SimulationStore
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimMedicineCategory
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimPaymentMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseR3EngineExtensionUnitTest {

    @Test
    fun `AddMedicine validates inputs, enforces uniqueness, and respects idempotency`() {
        val store = SimulationStore()
        val initialCount = store.state.value.medicines.size

        // Invalid price rejected
        val badPrice = store.dispatch(
            SimulationAction.AddMedicine("add_bad_1", "دواء تجريبي جديد", "TestGeneric", "10 mg", SimMedicineCategory.CARE, 0, false)
        )
        assertTrue(badPrice is SimActionResult.Rejected)
        assertEquals(SimErrorCode.INVALID_AMOUNT, (badPrice as SimActionResult.Rejected).code)
        assertEquals(initialCount, store.state.value.medicines.size)

        // Valid add succeeds
        val added = store.dispatch(
            SimulationAction.AddMedicine("add_ok_1", "سيتيريزين بلس (تجريبي)", "Cetirizine", "10 mg", SimMedicineCategory.CARE, 4_000, false, reorderLevelPacks = 12)
        )
        assertTrue(added is SimActionResult.Accepted)
        val medId = (added as SimActionResult.Accepted).referenceId!!
        assertEquals(initialCount + 1, store.state.value.medicines.size)
        assertEquals(0, SimulationSelectors.sellableStockFor(store.state.value, medId))

        // Duplicate eventId blocked
        val replay = store.dispatch(
            SimulationAction.AddMedicine("add_ok_1", "سيتيريزين مكرر", "Cetirizine", "10 mg", SimMedicineCategory.CARE, 4_000, false)
        )
        assertTrue(replay is SimActionResult.Rejected)
        assertEquals(SimErrorCode.DUPLICATE_EVENT, (replay as SimActionResult.Rejected).code)

        // Duplicate trade name blocked
        val dupName = store.dispatch(
            SimulationAction.AddMedicine("add_dup_name", "سيتيريزين بلس (تجريبي)", "Cetirizine", "10 mg", SimMedicineCategory.CARE, 4_500, false)
        )
        assertTrue(dupName is SimActionResult.Rejected)
    }

    @Test
    fun `UpdateMedicine modifies metadata without breaking batch links`() {
        val store = SimulationStore()
        val beforeStock = SimulationSelectors.sellableStockFor(store.state.value, "med_01")

        val res = store.dispatch(
            SimulationAction.UpdateMedicine(
                eventId = "upd_med_01",
                medicineId = "med_01",
                tradeName = "باراسيتامول برو (تجريبي)",
                genericName = "Paracetamol",
                strength = "500 mg",
                category = SimMedicineCategory.PAIN_RELIEF,
                salePriceIqd = 3_500,
                requiresPrescription = false,
                reorderLevelPacks = 20
            )
        )
        assertTrue(res is SimActionResult.Accepted)
        val updated = store.state.value.medicines.first { it.id == "med_01" }
        assertEquals("باراسيتامول برو (تجريبي)", updated.tradeName)
        assertEquals(3_500, updated.salePriceIqd)
        assertEquals(20, updated.reorderLevelPacks)
        assertEquals(beforeStock, SimulationSelectors.sellableStockFor(store.state.value, "med_01"))
    }

    @Test
    fun `full R3 business cycle PO to GRN to Inventory to SPLIT POS sale to Return preserves invariants`() {
        val store = SimulationStore()
        val baselineSales = SimulationSelectors.analyticsSummary(store.state.value).liveTodayNetSalesIqd
        val baselinePayables = SimulationSelectors.totalPayablesIqd(store.state.value)

        // 1. Add a new medicine
        val medRes = store.dispatch(
            SimulationAction.AddMedicine("e2e_med", "لوراتادين تجريبي", "Loratadine", "10 mg", SimMedicineCategory.CARE, 5_000, false)
        ) as SimActionResult.Accepted
        val medId = medRes.referenceId!!

        // 2. Create PO with paid + FOC packs
        val poRes = store.dispatch(
            SimulationAction.CreatePurchaseOrder(
                eventId = "e2e_po",
                supplierId = "sup_01",
                lines = listOf(CreatePoLineRequest(medId, orderedPaidPacks = 10, orderedFocPacks = 2, unitCostIqd = 3_000))
            )
        ) as SimActionResult.Accepted
        val poId = poRes.referenceId!!

        // 3. Receive goods (GRN) -> 12 sellable units added immediately with effective cost 2,500
        val grnRes = store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "e2e_grn",
                purchaseOrderId = poId,
                lines = listOf(ReceiveGrnLineRequest(medId, 10, 2, "LOR-99", "2028-05-01", 495))
            )
        ) as SimActionResult.Accepted
        assertTrue(grnRes.referenceId != null)
        assertEquals(12, SimulationSelectors.sellableStockFor(store.state.value, medId))
        val newBatch = store.state.value.batches.first { it.batchNumber == "LOR-99" }
        assertEquals(2_500, newBatch.unitCostIqd)

        // 4. Invoice PO & verify supplier payable increased by 30,000
        assertTrue(store.dispatch(SimulationAction.InvoicePurchaseOrder("e2e_inv_po", poId)) is SimActionResult.Accepted)
        assertEquals(baselinePayables + 30_000, SimulationSelectors.totalPayablesIqd(store.state.value))

        // 5. Pay supplier 10,000 cash
        assertTrue(store.dispatch(SimulationAction.RecordSupplierPayment("e2e_pay", "sup_01", 10_000)) is SimActionResult.Accepted)
        assertEquals(baselinePayables + 20_000, SimulationSelectors.totalPayablesIqd(store.state.value))

        // 6. Add 4 packs to POS cart & complete SPLIT sale (12,000 cash + 8,000 card = 20,000)
        assertTrue(store.dispatch(SimulationAction.AddToCart("e2e_cart", medId, 4)) is SimActionResult.Accepted)
        val saleRes = store.dispatch(
            SimulationAction.CompleteSale("e2e_sale", SimPaymentMode.SPLIT, SimPaymentAllocation(cashIqd = 12_000, cardIqd = 8_000))
        ) as SimActionResult.Accepted
        val invoiceId = saleRes.referenceId!!
        assertEquals(8, SimulationSelectors.sellableStockFor(store.state.value, medId))
        assertEquals(baselineSales + 20_000, SimulationSelectors.analyticsSummary(store.state.value).liveTodayNetSalesIqd)

        // 7. Return 2 packs from original invoice -> routed to QUARANTINED, proportional refund 10,000 (6,000 cash + 4,000 card)
        val retRes = store.dispatch(
            SimulationAction.ProcessReturn("e2e_ret", invoiceId, listOf(ReturnLineRequest(medId, 2)), "إرجاع تجريبي")
        ) as SimActionResult.Accepted
        assertTrue(retRes.referenceId != null)
        assertEquals(8, SimulationSelectors.sellableStockFor(store.state.value, medId))
        val qBatches = store.state.value.batches.filter { it.medicineId == medId && it.status == SimBatchStatus.QUARANTINED }
        assertEquals(2, qBatches.sumOf { it.isolatedQty })
        assertEquals(baselineSales + 10_000, SimulationSelectors.analyticsSummary(store.state.value).liveTodayNetSalesIqd)

        // 8. Verify all simulation invariants hold cleanly
        val violations = SimulationSelectors.verifyInvariants(store.state.value)
        assertTrue("Expected zero invariant violations, got: $violations", violations.isEmpty())
    }
}
