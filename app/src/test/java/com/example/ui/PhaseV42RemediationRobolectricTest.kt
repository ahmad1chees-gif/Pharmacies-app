package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.ui.modules.purchasing.CreatePoSheet
import com.example.ui.modules.purchasing.ReceiveGrnSheet
import com.example.ui.modules.prescriptions.CreatePrescriptionSheet
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseV42RemediationRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("v42_setup_${System.nanoTime()}")
    }

    private fun mountShell() {
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.LIGHT,
                    onSelectTheme = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun assertSplitBannerContains(text: String) {
        composeTestRule.onNodeWithTag("pos_split_diff_banner").performScrollTo()
        composeTestRule.onNode(
            hasText(text, substring = true) and hasAnyAncestor(hasTestTag("pos_split_diff_banner"))
        ).assertIsDisplayed()
    }

    // 1. Modifying invoice total after SPLIT setup keeps split balanced
    @Test
    fun `split payment updates automatically when cart total increases after setup`() {
        val med = app.appContainer.simulationStore.state.value.medicines.first()
        mountShell()

        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo()
        val splitChip = composeTestRule.onNodeWithTag("pos_pay_SPLIT")
        splitChip.performScrollTo().performClick()
        composeTestRule.waitForIdle()
        splitChip.assertIsSelected()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled()

        // Return to CART to increase quantity -> netTotal doubles -> split must rebalance automatically
        composeTestRule.onNodeWithTag("pos_back_to_cart_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_inc_${med.id}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val expectedTotal = med.salePriceIqd * 2
        val half = med.salePriceIqd / 2
        val expectedCard = expectedTotal - half
        composeTestRule.onNodeWithTag("pos_split_card_input").performScrollTo().assertTextContains(expectedCard.toString())
        assertSplitBannerContains("متوازن")
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled()
    }

    // 2. Discount applied after SPLIT keeps split balanced
    @Test
    fun `split payment updates automatically when discount is applied after setup`() {
        val med = app.appContainer.simulationStore.state.value.medicines.first()
        mountShell()

        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo()
        val splitChip = composeTestRule.onNodeWithTag("pos_pay_SPLIT")
        splitChip.performScrollTo().performClick()
        composeTestRule.waitForIdle()
        splitChip.assertIsSelected()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled()

        // Return to CART to apply 10% discount, then return to CHECKOUT
        composeTestRule.onNodeWithTag("pos_back_to_cart_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("الخصم التجريبي (%)").performScrollTo()
        composeTestRule.onNodeWithText("10%").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertSplitBannerContains("متوازن")
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled()
    }

    // 3. Prevent sale when split is unbalanced, show remaining/excess, recover via auto-balance
    @Test
    fun `unbalanced split blocks sale with explicit message and auto balance recovers`() {
        val med = app.appContainer.simulationStore.state.value.medicines.first()
        mountShell()

        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo()
        val splitChip = composeTestRule.onNodeWithTag("pos_pay_SPLIT")
        splitChip.performScrollTo().performClick()
        composeTestRule.waitForIdle()
        splitChip.assertIsSelected()

        // Remaining case (cash = 0, card = 0)
        val cashField = composeTestRule.onNodeWithTag("pos_split_cash_input").performScrollTo()
        cashField.performTextClearance()
        cashField.performTextInput("0")
        val cardField = composeTestRule.onNodeWithTag("pos_split_card_input").performScrollTo()
        cardField.performTextClearance()
        cardField.performTextInput("0")
        composeTestRule.waitForIdle()

        assertSplitBannerContains("المتبقي للتوزيع")
        composeTestRule.onNodeWithTag("pos_checkout_validation_hint").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsNotEnabled()

        // Excess case (cash > netTotal)
        cashField.performScrollTo()
        cashField.performTextClearance()
        cashField.performTextInput("999000")
        composeTestRule.waitForIdle()

        assertSplitBannerContains("مبلغ زائد")
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsNotEnabled()

        // Safe auto-balance must recover even from excess cash
        composeTestRule.onNodeWithTag("pos_split_autobalance_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertSplitBannerContains("متوازن")
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled()
    }

    // 4 & 5. Credit sale without customer blocked; credit sale with valid customer succeeds and displays in receipt & invoices
    @Test
    fun `credit sale requires customer reference and displays it in receipt and invoices`() {
        val med = app.appContainer.simulationStore.state.value.medicines.first()
        mountShell()

        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo()
        val creditChip = composeTestRule.onNodeWithTag("pos_pay_CREDIT")
        creditChip.performScrollTo().performClick()
        composeTestRule.waitForIdle()
        creditChip.assertIsSelected()

        // Without customer: blocked with explicit warning
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_credit_customer_error").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsNotEnabled()

        // With valid customer: completes and displays on receipt & invoices list
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().performTextInput("صيدلية الشفاء الافتراضية")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_receipt_customer_ref")
            .assertIsDisplayed()
            .assertTextContains("صيدلية الشفاء الافتراضية", substring = true)

        // Close receipt dialog and check invoices tab
        composeTestRule.onNode(
            hasContentDescription("إغلاق") and hasAnyAncestor(isDialog())
        ).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_tab_invoices").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_invoices_section")
            .performScrollToNode(hasText("صيدلية الشفاء الافتراضية", substring = true))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("صيدلية الشفاء الافتراضية", substring = true).assertIsDisplayed()
    }

    // 6 & 13. Preserve search/filter AND cart items when navigating between modules
    @Test
    fun `switching modules preserves medicines search query and simulation cart items`() {
        val med = app.appContainer.simulationStore.state.value.medicines.first()
        mountShell()

        // Add item to POS cart
        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, app.appContainer.simulationStore.state.value.activeCart.size)

        // Type search query in Medicines
        composeTestRule.onNodeWithTag("ws_nav_sec_02").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_search_input").performTextInput("Amox")
        composeTestRule.waitForIdle()

        // Switch away to Inventory
        composeTestRule.onNodeWithTag("ws_nav_sec_03").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Return to Medicines -> search query must be preserved via SaveableStateHolder
        composeTestRule.onNodeWithTag("ws_nav_sec_02").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_search_input").assertTextContains("Amox")

        // Return to POS -> cart must still hold the item owned by SimulationStore
        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_line_${med.id}").assertIsDisplayed()
        assertEquals(1, app.appContainer.simulationStore.state.value.activeCart.size)
    }

    // 7. Entity context passed from Global Search directly opens target detail panel
    @Test
    fun `global search result opens target medicine and batch details directly`() {
        val med = app.appContainer.simulationStore.state.value.medicines.first()
        val batch = app.appContainer.simulationStore.state.value.batches.first()
        mountShell()

        // Search medicine -> opens Medicines detail panel
        composeTestRule.onNodeWithTag("ws_search_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_search_input").performTextInput(med.tradeName)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_result_med_${med.id}").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()
        composeTestRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()

        // Search batch -> opens Inventory batch detail panel
        composeTestRule.onNodeWithTag("ws_search_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_search_input").performTextInput(batch.batchNumber)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_result_bat_${batch.id}").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inv_batch_detail_panel").assertIsDisplayed()
    }

    // 8. BackHandler hierarchy: detail -> tab -> previous module -> ADMIN
    @Test
    fun `back handler respects secondary tab and module backstack before admin`() {
        val med = app.appContainer.simulationStore.state.value.medicines.first()
        mountShell()

        // ADMIN -> MEDICINES -> select detail
        composeTestRule.onNodeWithTag("ws_nav_sec_02").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_row_${med.id}", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()

        // Navigate to POS -> Invoices secondary tab
        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_tab_invoices").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_invoices_section").assertIsDisplayed()

        // 1st Back: secondary tab -> SELL tab (still inside POS)
        composeTestRule.runOnIdle { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed()

        // 2nd Back: pops module backstack -> MEDICINES (not ADMIN!)
        composeTestRule.runOnIdle { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()

        // 3rd Back: closes open medicine detail panel first
        composeTestRule.runOnIdle { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()
        composeTestRule.onAllNodes(hasText("اختر دواءً لعرض التفاصيل")).fetchSemanticsNodes().isNotEmpty().let {
            assertTrue("Expected empty detail prompt after Back closes medicine detail", it)
        }

        // 4th Back: returns to ADMIN dashboard
        composeTestRule.runOnIdle { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_01").assertIsDisplayed()
    }

    // 9. Master-Detail on 1024dp WITH open 244dp sidebar shows both list and detail side-by-side
    @Test
    fun `master detail shows list and detail side by side on 1024dp with open sidebar`() {
        val med = app.appContainer.simulationStore.state.value.medicines.first()
        mountShell()

        composeTestRule.onNodeWithTag("ws_expanded_sidebar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ws_nav_sec_02").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_row_${med.id}", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Both list row and detail panel must be visible simultaneously without collapsing sidebar
        composeTestRule.onNodeWithTag("med_row_${med.id}", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()
    }

    // 10. PO draft survives rotation/state restoration without creating a real PO
    @Test
    fun `create po draft lines survive state restoration`() {
        val state = app.appContainer.simulationStore.state.value
        val initialPoCount = state.purchaseOrders.size
        val med = state.medicines.first()
        val tester = StateRestorationTester(composeTestRule)
        tester.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                CreatePoSheet(state = state, onDismiss = {}, onSubmit = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_pick_med_${med.id}").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("po_add_line_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("البنود المضافة (1)", substring = true).assertIsDisplayed()

        tester.emulateSavedInstanceStateRestore()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("البنود المضافة (1)", substring = true).assertIsDisplayed()
        assertEquals(initialPoCount, app.appContainer.simulationStore.state.value.purchaseOrders.size)
    }

    // 11. GRN draft edited qty and batch number survive rotation/state restoration
    @Test
    fun `receive grn draft edits survive state restoration`() {
        val state = app.appContainer.simulationStore.state.value
        val openPo = state.purchaseOrders.first {
            it.status == SimPurchaseOrderStatus.ORDERED || it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
        }
        val firstLineMedId = openPo.lines.first { it.remainingPaidPacks > 0 || it.remainingFocPacks > 0 }.medicineId
        val medNames = state.medicines.associate { it.id to it.tradeName }
        val initialGrnCount = state.goodsReceipts.size

        val tester = StateRestorationTester(composeTestRule)
        tester.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                ReceiveGrnSheet(po = openPo, medNameById = medNames, onDismiss = {}, onSubmit = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("grn_paid_input_$firstLineMedId").performScrollTo().performTextClearance()
        composeTestRule.onNodeWithTag("grn_paid_input_$firstLineMedId").performTextInput("3")
        composeTestRule.onNodeWithTag("grn_batch_input_$firstLineMedId").performScrollTo().performTextClearance()
        composeTestRule.onNodeWithTag("grn_batch_input_$firstLineMedId").performTextInput("B-ROT-99")
        composeTestRule.waitForIdle()

        tester.emulateSavedInstanceStateRestore()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("grn_paid_input_$firstLineMedId").assertTextContains("3")
        composeTestRule.onNodeWithTag("grn_batch_input_$firstLineMedId").assertTextContains("B-ROT-99")
        assertEquals(initialGrnCount, app.appContainer.simulationStore.state.value.goodsReceipts.size)
    }

    // 12. Prescription draft survives rotation/state restoration
    @Test
    fun `create prescription draft lines survive state restoration`() {
        val state = app.appContainer.simulationStore.state.value
        val initialRxCount = state.prescriptions.size
        val tester = StateRestorationTester(composeTestRule)
        tester.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                CreatePrescriptionSheet(
                    medicines = state.medicines,
                    onDismiss = {},
                    onSubmit = { SimActionResult.Rejected(it.eventId, com.example.simulation.model.SimErrorCode.INVALID_AMOUNT, "test") }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("rx_patient_input").performScrollTo().performTextInput("مريض تجريبي 42")
        composeTestRule.onNodeWithTag("rx_doctor_input").performScrollTo().performTextInput("د. سامي")
        composeTestRule.onNodeWithTag("rx_add_line_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        tester.emulateSavedInstanceStateRestore()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("rx_patient_input").assertTextContains("مريض تجريبي 42")
        composeTestRule.onNodeWithTag("rx_doctor_input").assertTextContains("د. سامي")
        composeTestRule.onNodeWithText("× 1", substring = true).assertIsDisplayed()
        assertEquals(initialRxCount, app.appContainer.simulationStore.state.value.prescriptions.size)
    }

    // 14. Engine invariants unchanged (credit sale accepted at engine layer directly, cash/stock exact)
    @Test
    fun `simulation engine results and credit contract remain completely unchanged`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()
        val initialInv = store.state.value.invoices.size
        assertTrue(store.dispatch(SimulationAction.AddToCart("v42_add_eng", med.id, 1)) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.CompleteSale("v42_cr_eng", SimPaymentMode.CREDIT, customerId = "cust_01")) is SimActionResult.Accepted)
        assertEquals(initialInv + 1, store.state.value.invoices.size)
    }
}
