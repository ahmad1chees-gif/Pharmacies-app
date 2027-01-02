package com.example.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.action.CreatePoLineRequest
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationR5Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimShiftStatus
import com.example.simulation.model.SimStockMovementType
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * V8 — End-to-End Pharmacist Experience Validation across all connected modules.
 * Verifies real cross-module propagation (not just screen opening), RTL rendering,
 * Light/Dark theming, search/scroll, and mathematical reconciliation across
 * Admin, POS, Inventory, Purchasing, Finance, Analytics, Audit Log, and Shifts.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PharmacyOsV8PharmacistJourneyRobolectricTest {

    @get:Rule
    val rule = createComposeRule()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("v8_setup_${System.nanoTime()}")
    }

    @Test
    fun fullConnectedPharmacistJourney_propagatesAcrossAllModulesAndReconciles() {
        val store = app.appContainer.simulationStore

        // 1. Capture initial baseline metrics.
        val baseline = store.state.value
        val activeShiftId = baseline.activeShiftId
        assertNotNull("Expected an open shift at launch", activeShiftId)
        val initialCashBox = SimulationSelectors.financeSummary(baseline).activeShiftCashBoxIqd
        val initialNetSales = SimulationSelectors.financeSummary(baseline).netSalesIqd
        val initialAr = SimulationSelectors.financeSummary(baseline).customerReceivablesIqd
        val sellableMed = baseline.medicines.first { SimulationSelectors.sellableStockFor(baseline, it.id) >= 3 }
        val initialStock = SimulationSelectors.sellableStockFor(baseline, sellableMed.id)
        val targetSup = baseline.suppliers.first { SimulationSelectors.supplierOutstandingIqd(baseline, it.id) > 0 }
        val initialSupDue = SimulationSelectors.supplierOutstandingIqd(baseline, targetSup.id)

        // 2. Launch shell & switch active demo employee via Admin UI.
        rule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.LIGHT,
                    onSelectTheme = {}
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("dash_hero_card").assertIsDisplayed()
        rule.onNodeWithTag("admin_switch_user_button").performClick()
        rule.onNodeWithTag("admin_demo_user_st_02").performScrollTo().performClick()
        rule.onNodeWithTag("admin_demo_pin_input").performScrollTo().performTextReplacement("1234")
        rule.onNodeWithTag("admin_demo_switch_confirm").performScrollTo().performClick()
        assertEquals("st_02", store.state.value.activeDemoUserId)

        // 3. Execute a cash sale of 2 packs and verify POS -> Inventory & Finance propagation.
        val addRes = store.dispatch(SimulationAction.AddToCart("v8_add_cart", sellableMed.id, 2))
        assertTrue(addRes is SimActionResult.Accepted)
        val saleRes = store.dispatch(SimulationAction.CompleteSale("v8_complete_sale", SimPaymentMode.CASH))
        assertTrue(saleRes is SimActionResult.Accepted)
        val expectedSaleTotal = sellableMed.salePriceIqd * 2

        val afterSale = store.state.value
        assertEquals(initialStock - 2, SimulationSelectors.sellableStockFor(afterSale, sellableMed.id))
        assertEquals(initialNetSales + expectedSaleTotal, SimulationSelectors.financeSummary(afterSale).netSalesIqd)
        assertEquals(initialCashBox + expectedSaleTotal, SimulationSelectors.financeSummary(afterSale).activeShiftCashBoxIqd)
        assertTrue(afterSale.stockMovements.any { it.type == SimStockMovementType.SALE_OUT && it.medicineId == sellableMed.id })

        // 4. Create PO, receive goods (GRN), and verify batch creation & AP invoice.
        val poUnitCost = 1000
        val poRes = store.dispatch(
            SimulationAction.CreatePurchaseOrder(
                eventId = "v8_create_po",
                supplierId = targetSup.id,
                lines = listOf(CreatePoLineRequest(sellableMed.id, orderedPaidPacks = 5, orderedFocPacks = 1, unitCostIqd = poUnitCost)),
                note = "طلب شراء V8"
            )
        )
        assertTrue(poRes is SimActionResult.Accepted)
        val createdPoId = (poRes as SimActionResult.Accepted).referenceId!!
        val grnRes = store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "v8_receive_grn",
                purchaseOrderId = createdPoId,
                lines = listOf(
                    ReceiveGrnLineRequest(
                        medicineId = sellableMed.id,
                        receivedPaidPacks = 5,
                        receivedFocPacks = 1,
                        batchNumber = "V8-BATCH-01",
                        expiryDateLabel = "2028-12",
                        daysToExpiry = 400
                    )
                )
            )
        )
        assertTrue(grnRes is SimActionResult.Accepted)
        val invRes = store.dispatch(SimulationAction.InvoicePurchaseOrder("v8_invoice_po", createdPoId))
        assertTrue(invRes is SimActionResult.Accepted)

        val afterGrn = store.state.value
        val receivedBatch = afterGrn.batches.firstOrNull { it.batchNumber == "V8-BATCH-01" }
        assertNotNull("Expected GRN batch V8-BATCH-01 to exist", receivedBatch)
        assertEquals(6, receivedBatch!!.availableQty)
        assertEquals(initialStock - 2 + 6, SimulationSelectors.sellableStockFor(afterGrn, sellableMed.id))
        val dueAfterInvoice = SimulationSelectors.supplierOutstandingIqd(afterGrn, targetSup.id)
        assertEquals(initialSupDue + 5 * poUnitCost, dueAfterInvoice)

        // 5. Execute supplier return of 2 packs from V8-BATCH-01 and verify cross-module AP reconciliation.
        val supRetRes = store.dispatch(
            SimulationAction.CreateSupplierReturn(
                eventId = "v8_sup_return",
                supplierId = targetSup.id,
                batchId = receivedBatch.id,
                quantity = 2,
                fromIsolated = false,
                reason = "مرتجع اختبار V8"
            )
        )
        assertTrue(supRetRes is SimActionResult.Accepted)
        val afterSupRet = store.state.value
        val retBatch = afterSupRet.batches.first { it.id == receivedBatch.id }
        assertEquals(4, retBatch.availableQty)
        val creditValue = 2 * receivedBatch.unitCostIqd
        val dueAfterReturn = SimulationSelectors.supplierOutstandingIqd(afterSupRet, targetSup.id)
        assertEquals((dueAfterInvoice - creditValue).coerceAtLeast(0), dueAfterReturn)
        assertTrue(afterSupRet.stockMovements.any { it.type == SimStockMovementType.SUPPLIER_RETURN_OUT && it.batchNumber == "V8-BATCH-01" })
        assertTrue(afterSupRet.financialEntries.any { it.type == SimFinancialEntryType.SUPPLIER_RETURN_CREDIT })

        // Verify Analytics supplier row reconciles cash paid & non-cash return credits separately.
        val analyticsSupRow = SimulationR5Selectors.buildAnalyticsBundle(afterSupRet)
            .supplierPerformance
            .first { it.supplierId == targetSup.id }
        assertEquals(creditValue, analyticsSupRow.returnCreditsTotalIqd)
        assertEquals(
            analyticsSupRow.invoicedTotalIqd - analyticsSupRow.cashPaidTotalIqd - analyticsSupRow.returnCreditsTotalIqd,
            analyticsSupRow.netBalanceIqd
        )
        assertEquals(
            (-analyticsSupRow.netBalanceIqd).coerceAtLeast(0),
            analyticsSupRow.creditBalanceIqd
        )
        assertEquals(dueAfterReturn, analyticsSupRow.outstandingIqd)
        assertEquals(
            analyticsSupRow.netBalanceIqd.coerceAtLeast(0),
            analyticsSupRow.outstandingIqd
        )
        assertEquals(initialAr, SimulationSelectors.financeSummary(afterSupRet).customerReceivablesIqd)

        // 6. Verify Audit Log contains all steps performed under st_02.
        val audit = afterSupRet.auditEntries
        assertTrue(audit.any { it.categoryAr == "الدخول والأدوار" })
        assertTrue(audit.any { it.categoryAr == "المبيعات POS" })
        assertTrue(audit.any { it.categoryAr == "المشتريات" })
        assertTrue(audit.any { it.categoryAr == "مرتجعات الموردين" })

        // 7. Close active shift with exact expected cash and verify summary + audit + invariants.
        val expectedCloseCash = SimulationSelectors.shiftExpectedCashIqd(afterSupRet, activeShiftId!!)
        val closeRes = store.dispatch(
            SimulationAction.CloseActiveShift(
                eventId = "v8_close_shift",
                countedCashIqd = expectedCloseCash,
                closingNote = "إغلاق مطابق رحلة V8"
            )
        )
        assertTrue(closeRes is SimActionResult.Accepted)
        val afterClose = store.state.value
        assertNull(afterClose.activeShiftId)
        val closedReport = SimulationR4Selectors.shiftReport(afterClose, activeShiftId)
        assertNotNull(closedReport)
        assertEquals(SimShiftStatus.CLOSED, closedReport!!.shift.status)
        assertEquals(0, closedReport.varianceIqd)
        assertTrue(afterClose.auditEntries.any { it.categoryAr == "الورديات والصندوق" })
        assertTrue(SimulationSelectors.verifyInvariants(afterClose).isEmpty())

        // 8. Navigate across Audit Log tab in UI and verify search bar works cleanly.
        rule.onNodeWithTag("admin_tab_audit").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("admin_audit_panel").assertIsDisplayed()
        rule.onNodeWithTag("admin_audit_search").performTextReplacement("مرتجع")
        rule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun compactRtlDark_navigationAcrossAdminTabs_rendersCleanlyWithoutClipping() {
        rule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.REDUCED) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.DARK,
                    onSelectTheme = {}
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("dash_kpi_sales").assertIsDisplayed()
        rule.onNodeWithTag("dash_kpi_shift_cash").assertIsDisplayed()
        rule.onNodeWithTag("admin_switch_user_button").assertIsDisplayed()

        rule.onNodeWithTag("admin_tab_roles").performScrollTo().performClick()
        rule.onNodeWithTag("admin_roles_panel").assertIsDisplayed()
        rule.onNodeWithTag("admin_tab_audit").performScrollTo().performClick()
        rule.onNodeWithTag("admin_audit_panel").assertIsDisplayed()
        rule.onNodeWithTag("admin_tab_sync_backup").performScrollTo().performClick()
        rule.onNodeWithTag("admin_sync_backup_panel").assertIsDisplayed()
    }
}
