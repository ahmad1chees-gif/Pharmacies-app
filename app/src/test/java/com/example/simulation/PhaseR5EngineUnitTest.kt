package com.example.simulation

import com.example.simulation.action.CreatePoLineRequest
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.ReturnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimDocumentSort
import com.example.simulation.engine.SimDocumentStatus
import com.example.simulation.engine.SimDocumentType
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationR5Selectors
import com.example.simulation.engine.SimulationReducer
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimExpenseCategory
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.seed.SimulationSeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseR5EngineUnitTest {

    private fun apply(
        state: com.example.simulation.model.SimulationState,
        action: SimulationAction
    ): com.example.simulation.model.SimulationState {
        val transition = SimulationReducer.reduce(state, action)
        assertTrue("Expected Accepted for $action, got ${transition.result}", transition.result is SimActionResult.Accepted)
        return transition.newState
    }

    @Test
    fun `digital office projects real PO GRN invoice shift rx expense and memo documents`() {
        var state = SimulationSeedData.createInitialState()
        val baseDocs = SimulationR5Selectors.buildOfficeDocuments(state)
        val baseTypes = baseDocs.map { it.type }.toSet()

        assertTrue(SimDocumentType.PURCHASE_ORDER in baseTypes)
        assertTrue(SimDocumentType.SALE_INVOICE in baseTypes)
        assertTrue(SimDocumentType.SHIFT_REPORT in baseTypes)
        assertTrue(SimDocumentType.PRESCRIPTION in baseTypes)
        assertTrue(SimDocumentType.DEMO_EXPENSE in baseTypes)
        assertTrue(SimDocumentType.OFFICE_NOTE in baseTypes)

        // Real GRN document appears only after an actual ReceiveGoods operation (zero fabricated docs)
        val poResult = SimulationReducer.reduce(
            state,
            SimulationAction.CreatePurchaseOrder(
                eventId = "proj_po_1",
                supplierId = state.suppliers.first().id,
                lines = listOf(CreatePoLineRequest("med_01", 2, 0, 2500))
            )
        )
        assertTrue(poResult.result is SimActionResult.Accepted)
        val poId = (poResult.result as SimActionResult.Accepted).referenceId!!
        state = apply(
            poResult.newState,
            SimulationAction.ReceiveGoods(
                eventId = "proj_grn_1",
                purchaseOrderId = poId,
                lines = listOf(ReceiveGrnLineRequest("med_01", 2, 0, "B-PROJ-1", "2028-05", 500))
            )
        )
        val docs = SimulationR5Selectors.buildOfficeDocuments(state)
        assertTrue(docs.any { it.type == SimDocumentType.GOODS_RECEIPT })

        // Seeded memo MEMO-DEMO-700 links to PO-2026-105
        val memoDoc = docs.first { it.docNumber == "MEMO-DEMO-700" }
        val related = SimulationR5Selectors.findRelatedDocuments(docs, memoDoc)
        assertTrue(related.any { it.docNumber == "PO-2026-105" })

        val stats = SimulationR5Selectors.documentStats(docs)
        assertEquals(docs.size, stats.totalCount)
        assertEquals(
            docs.size,
            stats.draftCount + stats.approvedCount + stats.completedCount + stats.cancelledCount
        )
    }

    @Test
    fun `digital office search filter and sort operate deterministically`() {
        val seed = SimulationSeedData.createInitialState()
        val docs = SimulationR5Selectors.buildOfficeDocuments(seed)

        val poOnly = SimulationR5Selectors.filterOfficeDocuments(
            docs = docs,
            typeFilter = SimDocumentType.PURCHASE_ORDER.name,
            statusFilter = "ALL",
            query = "",
            sort = SimDocumentSort.NUMBER_ASC
        )
        assertTrue(poOnly.isNotEmpty())
        assertTrue(poOnly.all { it.type == SimDocumentType.PURCHASE_ORDER })

        val searchPo105 = SimulationR5Selectors.filterOfficeDocuments(
            docs = docs,
            typeFilter = "ALL",
            statusFilter = "ALL",
            query = "po-2026-105",
            sort = SimDocumentSort.DATE_DESC
        )
        assertEquals(1, searchPo105.size)
        assertEquals("PO-2026-105", searchPo105.first().docNumber)

        val byAmountDesc = SimulationR5Selectors.filterOfficeDocuments(
            docs = docs,
            typeFilter = SimDocumentType.SALE_INVOICE.name,
            statusFilter = SimDocumentStatus.COMPLETED.name,
            query = "",
            sort = SimDocumentSort.AMOUNT_DESC
        )
        assertTrue(byAmountDesc.zipWithNext().all { (a, b) -> (a.amountIqd ?: -1) >= (b.amountIqd ?: -1) })
    }

    @Test
    fun `add office note validates inputs enforces idempotency and links to activity log`() {
        var state = SimulationSeedData.createInitialState()
        val startCount = state.officeNotes.size

        // Blank title rejected
        val rejectedBlank = SimulationReducer.reduce(
            state,
            SimulationAction.AddOfficeNote("n_blank", "  ", "محتوى", "تنسيق يومي", null)
        )
        assertTrue(rejectedBlank.result is SimActionResult.Rejected)

        // Valid memo accepted
        val addAction = SimulationAction.AddOfficeNote(
            eventId = "n_valid_1",
            title = "مراجعة دفعة المضادات",
            body = "التأكد من صلاحية الدفعات الواردة.",
            categoryLabel = "مراجعة مخزون",
            relatedDocRef = "PO-2026-105"
        )
        state = apply(state, addAction)
        assertEquals(startCount + 1, state.officeNotes.size)

        // Duplicate eventId ignored (idempotent)
        val duplicate = SimulationReducer.reduce(state, addAction)
        assertTrue(duplicate.result is SimActionResult.Rejected)
        assertEquals(startCount + 1, state.officeNotes.size)

        val activity = SimulationR5Selectors.buildActivityLog(state)
        assertTrue(activity.any { it.title == "مراجعة دفعة المضادات" })
        assertTrue(SimulationSelectors.verifyInvariants(state).isEmpty())
    }

    @Test
    fun `sales inventory finance and shift analytics update live with zero contradiction`() {
        var state = SimulationSeedData.createInitialState()
        val baseBundle = SimulationR5Selectors.buildAnalyticsBundle(state)

        // 1. Add to cart and complete a cash sale -> sales analytics + Digital Office invoice update
        state = apply(state, SimulationAction.AddToCart("r5_cart_1", "med_01", 2))
        val saleTransition = SimulationReducer.reduce(state, SimulationAction.CompleteSale("r5_sale_1", SimPaymentMode.CASH))
        assertTrue(saleTransition.result is SimActionResult.Accepted)
        val newInvId = (saleTransition.result as SimActionResult.Accepted).referenceId!!
        state = saleTransition.newState
        val afterSale = SimulationR5Selectors.buildAnalyticsBundle(state)
        assertTrue(afterSale.coreAnalytics.liveTodayNetSalesIqd > baseBundle.coreAnalytics.liveTodayNetSalesIqd)
        assertEquals(baseBundle.coreAnalytics.invoiceCount + 1, afterSale.coreAnalytics.invoiceCount)

        // Dashboard parity check
        assertEquals(
            SimulationSelectors.analyticsSummary(state).liveTodayNetSalesIqd,
            afterSale.coreAnalytics.liveTodayNetSalesIqd
        )
        assertEquals(
            SimulationSelectors.financeSummary(state).estimatedGrossProfitIqd,
            afterSale.finance.estimatedGrossProfitIqd
        )

        val newInv = state.invoices.first { it.id == newInvId }
        val docsAfterSale = SimulationR5Selectors.buildOfficeDocuments(state)
        assertTrue(docsAfterSale.any { it.docNumber == newInv.invoiceNumber })

        // 2. Process return against new invoice -> stock goes to isolated, return doc appears
        val isolatedBeforeReturn = afterSale.stockBuckets.isolated
        state = apply(
            state,
            SimulationAction.ProcessReturn(
                eventId = "r5_ret_1",
                originalInvoiceId = newInv.id,
                lines = listOf(ReturnLineRequest("med_01", 1)),
                reason = "مرتجع فحص R5"
            )
        )
        val afterReturn = SimulationR5Selectors.buildAnalyticsBundle(state)
        assertEquals(isolatedBeforeReturn + 1, afterReturn.stockBuckets.isolated)
        assertTrue(SimulationR5Selectors.buildOfficeDocuments(state).any { it.type == SimDocumentType.SALE_RETURN })

        // 3. Create PO -> GRN receive -> inventory & supplier performance update
        val medBeforeGrn = afterReturn.stockBuckets.available
        val supId = state.suppliers.first().id
        val poTransition = SimulationReducer.reduce(
            state,
            SimulationAction.CreatePurchaseOrder(
                eventId = "r5_po_1",
                supplierId = supId,
                lines = listOf(CreatePoLineRequest("med_01", orderedPaidPacks = 5, orderedFocPacks = 1, unitCostIqd = 2500))
            )
        )
        assertTrue(poTransition.result is SimActionResult.Accepted)
        val poId = (poTransition.result as SimActionResult.Accepted).referenceId!!
        state = poTransition.newState
        state = apply(
            state,
            SimulationAction.ReceiveGoods(
                eventId = "r5_grn_1",
                purchaseOrderId = poId,
                lines = listOf(
                    ReceiveGrnLineRequest("med_01", 5, 1, "B-R5-01", "2028-06", 540)
                )
            )
        )
        state = apply(state, SimulationAction.InvoicePurchaseOrder("r5_po_inv_1", poId))
        val afterGrn = SimulationR5Selectors.buildAnalyticsBundle(state)
        assertEquals(medBeforeGrn + 6, afterGrn.stockBuckets.available)
        val supRow = afterGrn.supplierPerformance.first { it.supplierId == supId }
        assertTrue(supRow.receivedFocPacks >= 1)

        // 4. Customer collection & supplier payment update AR / AP analytics
        val arBefore = afterGrn.finance.customerReceivablesIqd
        val apBefore = afterGrn.finance.supplierPayablesIqd
        if (arBefore > 0) {
            state = apply(state, SimulationAction.CollectCustomerDebt("r5_col_1", 5000, "تحصيل تجريبي"))
        }
        state = apply(state, SimulationAction.RecordSupplierPayment("r5_pay_1", supId, 5000, "سداد تجريبي"))
        val afterFin = SimulationR5Selectors.buildAnalyticsBundle(state)
        if (arBefore > 0) {
            assertEquals(arBefore - 5000, afterFin.finance.customerReceivablesIqd)
        }
        assertEquals(apBefore - 5000, afterFin.finance.supplierPayablesIqd)

        // 5. Blind close active shift updates shift analytics & variance
        val activeShiftId = state.activeShiftId!!
        val expectedCash = SimulationSelectors.shiftExpectedCashIqd(state, activeShiftId)
        state = apply(state, SimulationAction.CloseActiveShift("r5_close_1", expectedCash - 2000, "فرق تجريبي"))
        val afterClose = SimulationR5Selectors.buildAnalyticsBundle(state)
        val closedRow = afterClose.shiftRows.first { it.shiftId == activeShiftId }
        assertEquals(-2000, closedRow.varianceIqd)
        assertTrue(afterClose.totalShiftVarianceAbsIqd >= 2000)

        assertTrue(SimulationSelectors.verifyInvariants(state).isEmpty())
    }

    @Test
    fun `demo expenses remain isolated from sales profit and shift cash box`() {
        val base = SimulationSeedData.createInitialState()
        val before = SimulationR5Selectors.buildAnalyticsBundle(base)

        val updated = apply(
            base,
            SimulationAction.RecordDemoExpense(
                eventId = "r5_exp_1",
                category = SimExpenseCategory.UTILITIES,
                title = "مولد كهرباء تجريبي",
                amountIqd = 30_000,
                note = "معزول عن المبيعات"
            )
        )
        val after = SimulationR5Selectors.buildAnalyticsBundle(updated)

        assertEquals(before.demoExpensesTotalIqd + 30_000, after.demoExpensesTotalIqd)
        assertEquals(before.coreAnalytics.liveTodayNetSalesIqd, after.coreAnalytics.liveTodayNetSalesIqd)
        assertEquals(before.finance.estimatedGrossProfitIqd, after.finance.estimatedGrossProfitIqd)
        assertEquals(before.finance.activeShiftCashBoxIqd, after.finance.activeShiftCashBoxIqd)
        assertEquals(SimulationR4Selectors.totalDemoExpensesIqd(updated), after.demoExpensesTotalIqd)
    }

    @Test
    fun `honest baseline comparison guards against insufficient history`() {
        val seed = SimulationSeedData.createInitialState()
        val fullBundle = SimulationR5Selectors.buildAnalyticsBundle(seed)
        assertTrue(fullBundle.salesComparison.hasSufficientComparison)

        val shortHistoryState = seed.copy(historicalBaselineDays = seed.historicalBaselineDays.take(2))
        val shortBundle = SimulationR5Selectors.buildAnalyticsBundle(shortHistoryState)
        assertFalse(shortBundle.salesComparison.hasSufficientComparison)
        assertNull(shortBundle.salesComparison.varianceVsBaselineIqd)
    }

    @Test
    fun `reset demo restores digital office documents and analytics metrics to baseline`() {
        val seed = SimulationSeedData.createInitialState()
        val seedDocsCount = SimulationR5Selectors.buildOfficeDocuments(seed).size
        val seedLiveSales = SimulationR5Selectors.buildAnalyticsBundle(seed).coreAnalytics.liveTodayNetSalesIqd

        var mutated = apply(seed, SimulationAction.AddToCart("r5_rst_c", "med_01", 2))
        mutated = apply(mutated, SimulationAction.CompleteSale("r5_rst_s", SimPaymentMode.CASH))
        mutated = apply(mutated, SimulationAction.AddOfficeNote("r5_rst_n", "مذكرة مؤقتة", "نص تجريبي", "تنسيق يومي"))
        assertTrue(SimulationR5Selectors.buildOfficeDocuments(mutated).size > seedDocsCount)

        val reset = apply(mutated, SimulationAction.ResetDemo("r5_rst_all"))
        assertEquals(seedDocsCount, SimulationR5Selectors.buildOfficeDocuments(reset).size)
        assertEquals(seedLiveSales, SimulationR5Selectors.buildAnalyticsBundle(reset).coreAnalytics.liveTodayNetSalesIqd)
        assertTrue(SimulationSelectors.verifyInvariants(reset).isEmpty())
    }
}
