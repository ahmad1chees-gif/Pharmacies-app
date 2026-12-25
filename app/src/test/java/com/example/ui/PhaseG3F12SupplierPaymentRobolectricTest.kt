package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.simulation.action.CreatePoLineRequest
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimSupplierInvoicePaymentStatus
import com.example.ui.modules.finance.FinanceWorkspaceScreen
import com.example.ui.modules.purchasing.PurchasingWorkspaceScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseG3F12SupplierPaymentRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g3f12_setup_${System.nanoTime()}")
    }

    private fun createSecondInvoicedPoForSup03(): Pair<String, String> {
        val store = app.appContainer.simulationStore
        val create = store.dispatch(
            SimulationAction.CreatePurchaseOrder(
                eventId = "g3f12_create_po",
                supplierId = "sup_03",
                lines = listOf(CreatePoLineRequest("med_09", 8, 0, 5_000)) // 40,000 IQD
            )
        ) as SimActionResult.Accepted
        val poId = create.referenceId!!
        val poNumber = store.state.value.purchaseOrders.first { it.id == poId }.poNumber
        assertTrue(
            store.dispatch(
                SimulationAction.ReceiveGoods(
                    eventId = "g3f12_grn_po",
                    purchaseOrderId = poId,
                    lines = listOf(ReceiveGrnLineRequest("med_09", 8, 0, "G3F12-B1", "2028-07-01", 540))
                )
            ) is SimActionResult.Accepted
        )
        assertTrue(
            store.dispatch(SimulationAction.InvoicePurchaseOrder("g3f12_inv_po", poId)) is SimActionResult.Accepted
        )
        return poId to poNumber
    }

    @Test
    fun `paying one PO invoice updates only that invoice stepper and rejects overpayment without mutating state`() {
        val store = app.appContainer.simulationStore
        val (po2Id, po2Number) = createSecondInvoicedPoForSup03()
        val inv2Entry = store.state.value.financialEntries.last {
            it.type == SimFinancialEntryType.SUPPLIER_INVOICE && it.referenceId == po2Id
        }
        val po1Number = "PO-2026-099" // sup_03, fin_4, 135,000 IQD

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PurchasingWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Open PO2 -> initially unpaid
        composeTestRule.onNodeWithTag("po_row_$po2Number", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_stage_payment", useUnmergedTree = true)
            .assert(hasAnyDescendant(hasText("غير مدفوعة", substring = true)))
        composeTestRule.onNodeWithTag("po_invoice_payment_status_pill", useUnmergedTree = true)
            .performScrollTo()
            .assert(hasAnyDescendant(hasText("غير مدفوعة", substring = true)))

        // 2. Attempt overpayment on PO2 (50,000 > 40,000 remaining) -> must stay rejected inside dialog
        composeTestRule.onNodeWithTag("po_action_pay_invoice").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_pay_amount_input").performTextClearance()
        composeTestRule.onNodeWithTag("sup_pay_amount_input").performTextInput("50000")
        composeTestRule.onNodeWithTag("sup_pay_confirm_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_pay_error_banner").assertIsDisplayed()
        assertEquals(0, SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, inv2Entry.id)!!.paidAmountIqd)

        // 3. Pay partial amount (15,000) -> PO2 becomes PARTIALLY_PAID
        composeTestRule.onNodeWithTag("sup_pay_amount_input").performTextClearance()
        composeTestRule.onNodeWithTag("sup_pay_amount_input").performTextInput("15000")
        composeTestRule.onNodeWithTag("sup_pay_confirm_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("po_stage_payment", useUnmergedTree = true)
            .assert(hasAnyDescendant(hasText("سداد جزئي", substring = true)))
        composeTestRule.onNodeWithTag("po_invoice_payment_status_pill", useUnmergedTree = true)
            .performScrollTo()
            .assert(hasAnyDescendant(hasText("مدفوعة جزئياً", substring = true)))

        // 4. Switch to PO1 (same supplier sup_03) -> MUST still be UNPAID
        composeTestRule.onNodeWithTag("po_row_$po1Number", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_stage_payment", useUnmergedTree = true)
            .assert(hasAnyDescendant(hasText("غير مدفوعة", substring = true)))
        composeTestRule.onNodeWithTag("po_invoice_payment_status_pill", useUnmergedTree = true)
            .performScrollTo()
            .assert(hasAnyDescendant(hasText("غير مدفوعة", substring = true)))
        assertEquals(0, SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, "fin_4")!!.paidAmountIqd)

        // 5. Switch back to PO2 and pay remaining 25,000 -> PO2 becomes PAID, PO1 stays UNPAID
        composeTestRule.onNodeWithTag("po_row_$po2Number", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_action_pay_invoice").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_pay_confirm_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("po_stage_payment", useUnmergedTree = true)
            .assert(hasAnyDescendant(hasText("مدفوعة", substring = true)))
        composeTestRule.onNodeWithTag("po_invoice_payment_status_pill", useUnmergedTree = true)
            .performScrollTo()
            .assert(hasAnyDescendant(hasText("مدفوعة بالكامل", substring = true)))

        assertEquals(SimSupplierInvoicePaymentStatus.PAID, SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, inv2Entry.id)!!.status)
        assertEquals(SimSupplierInvoicePaymentStatus.UNPAID, SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, "fin_4")!!.status)
        assertEquals(135_000, SimulationSelectors.supplierOutstandingIqd(store.state.value, "sup_03"))
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun `finance general payment stays unallocated by default and appears in supplier notice`() {
        val store = app.appContainer.simulationStore

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                FinanceWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("fin_tab_reports").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fin_lazy_column").performScrollToNode(hasText("ذمم الموردين (AP) وذمم العملاء (AR)"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fin_pay_sup_sup_03").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Confirm WITHOUT selecting any specific invoice -> must remain unallocated (null)
        composeTestRule.onNodeWithTag("fin_sup_pay_amount_input").performTextClearance()
        composeTestRule.onNodeWithTag("fin_sup_pay_amount_input").performTextInput("30000")
        composeTestRule.onNodeWithTag("fin_sup_pay_confirm_button").performClick()
        composeTestRule.waitForIdle()

        val lastPay = store.state.value.financialEntries.last { it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH }
        assertNull("General payment from Finance must stay unallocated", lastPay.linkedInvoiceEntryId)
        assertEquals("sup_03", lastPay.referenceId)
        assertEquals(30_000, SimulationSelectors.unallocatedSupplierPaymentsIqd(store.state.value, "sup_03"))
        assertEquals(105_000, SimulationSelectors.supplierOutstandingIqd(store.state.value, "sup_03"))
        assertEquals(SimSupplierInvoicePaymentStatus.UNPAID, SimulationSelectors.supplierInvoicePaymentSummary(store.state.value, "fin_4")!!.status)
        composeTestRule.onNodeWithTag("fin_sup_unallocated_sup_03").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `purchasing suppliers tab displays unallocated legacy payment banner transparently`() {
        val store = app.appContainer.simulationStore
        assertTrue(
            store.dispatch(
                SimulationAction.RecordSupplierPayment("legacy_ui_sup03", "sup_03", 25_000)
            ) is SimActionResult.Accepted
        )

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                PurchasingWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("po_tab_suppliers").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_row_sup_03", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sup_unallocated_payments_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("sup_ledger_row_fin_4", useUnmergedTree = true)
            .performScrollTo()
            .assert(hasAnyDescendant(hasText("غير مدفوعة", substring = true)))
    }
}
