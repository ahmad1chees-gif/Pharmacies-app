package com.example.simulation

import com.example.simulation.action.PrescriptionLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.engine.SimulationStore
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimExpenseCategory
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimPrescriptionStatus
import com.example.simulation.model.SimShiftStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseR4EngineUnitTest {

    @Test
    fun `prescription lifecycle create review approve never deducts stock until POS sale`() {
        val store = SimulationStore()
        val initialMed06Stock = SimulationSelectors.sellableStockFor(store.state.value, "med_06")
        val initialMed01Stock = SimulationSelectors.sellableStockFor(store.state.value, "med_01")

        val createRes = store.dispatch(
            SimulationAction.CreatePrescription(
                eventId = "rx_create_1",
                patientAlias = "مريض اختبار (أ. ب.)",
                patientAgeLabel = "40 سنة",
                doctorName = "د. علي الاختباري",
                clinicName = "عيادة الباطنية",
                lines = listOf(
                    PrescriptionLineRequest("med_06", 2, "كبسولة يومياً"),
                    PrescriptionLineRequest("med_01", 1, "عند اللزوم")
                )
            )
        )
        assertTrue(createRes is SimActionResult.Accepted)
        val rxId = (createRes as SimActionResult.Accepted).referenceId!!
        assertEquals(SimPrescriptionStatus.NEW, store.state.value.prescriptions.first { it.id == rxId }.status)

        // Cannot send NEW prescription to POS
        val earlyLoad = store.dispatch(SimulationAction.LoadPrescriptionToCart("rx_load_early", rxId))
        assertTrue(earlyLoad is SimActionResult.Rejected)
        assertEquals(SimErrorCode.INVALID_STATE_TRANSITION, (earlyLoad as SimActionResult.Rejected).code)
        assertTrue(store.state.value.activeCart.isEmpty())

        // Start review
        assertTrue(store.dispatch(SimulationAction.StartPrescriptionReview("rx_rev_1", rxId)) is SimActionResult.Accepted)
        assertEquals(SimPrescriptionStatus.UNDER_REVIEW, store.state.value.prescriptions.first { it.id == rxId }.status)

        // Approve — stock MUST remain unchanged
        assertTrue(store.dispatch(SimulationAction.ApprovePrescription("rx_app_1", rxId, "معتمدة للاختبار")) is SimActionResult.Accepted)
        assertEquals(SimPrescriptionStatus.APPROVED, store.state.value.prescriptions.first { it.id == rxId }.status)
        assertEquals(initialMed06Stock, SimulationSelectors.sellableStockFor(store.state.value, "med_06"))
        assertEquals(initialMed01Stock, SimulationSelectors.sellableStockFor(store.state.value, "med_01"))

        // Load approved Rx into POS cart
        assertTrue(store.dispatch(SimulationAction.LoadPrescriptionToCart("rx_load_1", rxId)) is SimActionResult.Accepted)
        assertEquals(rxId, store.state.value.linkedPrescriptionId)
        assertEquals(2, store.state.value.activeCart.size)

        // Complete POS sale -> marks Rx DISPENSED and links invoice bidirectionally + deducts stock
        val saleRes = store.dispatch(SimulationAction.CompleteSale("rx_sale_1", SimPaymentMode.CASH))
        assertTrue(saleRes is SimActionResult.Accepted)
        val invoiceId = (saleRes as SimActionResult.Accepted).referenceId!!

        val dispensedRx = store.state.value.prescriptions.first { it.id == rxId }
        val invoice = store.state.value.invoices.first { it.id == invoiceId }

        assertEquals(SimPrescriptionStatus.DISPENSED, dispensedRx.status)
        assertEquals(invoiceId, dispensedRx.linkedInvoiceId)
        assertEquals(invoice.invoiceNumber, dispensedRx.linkedInvoiceNumber)
        assertEquals(rxId, invoice.linkedPrescriptionId)
        assertEquals(dispensedRx.rxNumber, invoice.linkedPrescriptionNumber)
        assertNull(store.state.value.linkedPrescriptionId)
        assertEquals(initialMed06Stock - 2, SimulationSelectors.sellableStockFor(store.state.value, "med_06"))
        assertEquals(initialMed01Stock - 1, SimulationSelectors.sellableStockFor(store.state.value, "med_01"))
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun `rejecting invalid prescription validates reason and prevents partial mutation`() {
        val store = SimulationStore()
        val before = store.state.value

        // Blank reason rejected atomically
        val blankReject = store.dispatch(SimulationAction.RejectPrescription("rx_rej_bad", "rx_501", "   "))
        assertTrue(blankReject is SimActionResult.Rejected)
        assertEquals(before, store.state.value)

        // Valid rejection works and blocks later approval
        val okReject = store.dispatch(SimulationAction.RejectPrescription("rx_rej_ok", "rx_501", "جرعة غير واضحة"))
        assertTrue(okReject is SimActionResult.Accepted)
        assertEquals(SimPrescriptionStatus.REJECTED, store.state.value.prescriptions.first { it.id == "rx_501" }.status)

        val approveAfterReject = store.dispatch(SimulationAction.ApprovePrescription("rx_app_after_rej", "rx_501"))
        assertTrue(approveAfterReject is SimActionResult.Rejected)
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun `demo expense stays isolated from cash box and AP AR while updating period report`() {
        val store = SimulationStore()
        val finBefore = SimulationSelectors.financeSummary(store.state.value)
        val entriesBefore = store.state.value.financialEntries.size
        val expBefore = SimulationR4Selectors.totalDemoExpensesIqd(store.state.value)

        // Reject invalid zero amount atomically
        val badExp = store.dispatch(SimulationAction.RecordDemoExpense("exp_bad", SimExpenseCategory.RENT, "إيجار", 0))
        assertTrue(badExp is SimActionResult.Rejected)
        assertEquals(expBefore, SimulationR4Selectors.totalDemoExpensesIqd(store.state.value))

        // Record valid demo expense
        val okExp = store.dispatch(
            SimulationAction.RecordDemoExpense("exp_ok", SimExpenseCategory.MAINTENANCE, "صيانة جهاز تبريد", 40_000, "توضيحي")
        )
        assertTrue(okExp is SimActionResult.Accepted)

        val finAfter = SimulationSelectors.financeSummary(store.state.value)
        assertEquals(entriesBefore, store.state.value.financialEntries.size)
        assertEquals(finBefore.activeShiftCashBoxIqd, finAfter.activeShiftCashBoxIqd)
        assertEquals(finBefore.netSalesIqd, finAfter.netSalesIqd)
        assertEquals(finBefore.supplierPayablesIqd, finAfter.supplierPayablesIqd)
        assertEquals(expBefore + 40_000, SimulationR4Selectors.totalDemoExpensesIqd(store.state.value))

        val report = SimulationR4Selectors.buildPeriodReport(store.state.value, onlyToday = true)
        assertEquals(report.estimatedGrossProfitIqd - report.demoExpensesTotalIqd, report.illustrativeOperatingResultIqd)
    }

    @Test
    fun `credit sale customer collection and supplier payment update balances and shift cash`() {
        val store = SimulationStore()
        val activeShiftId = store.state.value.activeShiftId!!
        val startBox = SimulationSelectors.shiftExpectedCashIqd(store.state.value, activeShiftId)
        val startPayables = SimulationSelectors.supplierOutstandingIqd(store.state.value, "sup_03")

        // Credit sale of med_08 x 2 = 24,000 IQD (no immediate cash inflow)
        store.dispatch(SimulationAction.AddToCart("cr_add", "med_08", 2))
        assertTrue(store.dispatch(SimulationAction.CompleteSale("cr_sale", SimPaymentMode.CREDIT, customerId = "cust_01")) is SimActionResult.Accepted)
        assertEquals(24_000, SimulationSelectors.customerReceivablesIqd(store.state.value))
        assertEquals(startBox, SimulationSelectors.shiftExpectedCashIqd(store.state.value, activeShiftId))

        // Over-collection rejected atomically
        val overCollect = store.dispatch(SimulationAction.CollectCustomerDebt("cr_col_bad", 30_000, customerId = "cust_01"))
        assertTrue(overCollect is SimActionResult.Rejected)
        assertEquals(24_000, SimulationSelectors.customerReceivablesIqd(store.state.value))

        // Valid collection updates AR and expected shift cash
        assertTrue(store.dispatch(SimulationAction.CollectCustomerDebt("cr_col_ok", 14_000, customerId = "cust_01")) is SimActionResult.Accepted)
        assertEquals(10_000, SimulationSelectors.customerReceivablesIqd(store.state.value))
        assertEquals(startBox + 14_000, SimulationSelectors.shiftExpectedCashIqd(store.state.value, activeShiftId))

        // Supplier payment reduces AP and expected shift cash
        assertTrue(store.dispatch(SimulationAction.RecordSupplierPayment("sup_pay_ok", "sup_03", 35_000)) is SimActionResult.Accepted)
        assertEquals(startPayables - 35_000, SimulationSelectors.supplierOutstandingIqd(store.state.value, "sup_03"))
        assertEquals(startBox + 14_000 - 35_000, SimulationSelectors.shiftExpectedCashIqd(store.state.value, activeShiftId))
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun `blind count close shift computes variance creates alert and open shift starts new cash box`() {
        val store = SimulationStore()
        val oldShiftId = store.state.value.activeShiftId!!
        val expected = SimulationSelectors.shiftExpectedCashIqd(store.state.value, oldShiftId)

        // Cannot open another shift while one is open
        val doubleOpen = store.dispatch(SimulationAction.OpenShift("sh_bad_open", "مسائية", "صيدلي", 100_000))
        assertTrue(doubleOpen is SimActionResult.Rejected)
        assertEquals(SimErrorCode.SHIFT_ALREADY_OPEN, (doubleOpen as SimActionResult.Rejected).code)

        // Close with -5,000 IQD shortage (blind count)
        val closeRes = store.dispatch(SimulationAction.CloseActiveShift("sh_close_1", expected - 5_000, "عجز تجريبي"))
        assertTrue(closeRes is SimActionResult.Accepted)
        assertNull(store.state.value.activeShiftId)

        val closedShift = store.state.value.shifts.first { it.id == oldShiftId }
        assertEquals(SimShiftStatus.CLOSED, closedShift.status)
        assertEquals(expected, closedShift.expectedCashAtCloseIqd)
        assertEquals(expected - 5_000, closedShift.countedCashIqd)
        assertEquals(-5_000, closedShift.varianceIqd)
        assertTrue(store.state.value.customAlerts.any { it.id == "alt_shift_$oldShiftId" })

        val report = SimulationR4Selectors.shiftReport(store.state.value, oldShiftId)
        assertNotNull(report)
        assertEquals(-5_000, report!!.varianceIqd)

        // Open new shift
        val openRes = store.dispatch(SimulationAction.OpenShift("sh_open_2", "مسائية جديدة", "د. نور الهدى", 120_000))
        assertTrue(openRes is SimActionResult.Accepted)
        val newShiftId = store.state.value.activeShiftId!!
        assertEquals(120_000, SimulationSelectors.shiftExpectedCashIqd(store.state.value, newShiftId))
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }
}
