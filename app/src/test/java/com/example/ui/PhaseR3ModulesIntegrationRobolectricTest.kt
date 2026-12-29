package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.simulation.action.CreatePoLineRequest
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.ReturnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimPaymentMode
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseR3ModulesIntegrationRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("r3_setup_${System.nanoTime()}")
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

    @Test
    fun `admin module shows static profile and RBAC tabs separated from live shift alerts`() {
        mountShell()

        composeTestRule.onNodeWithTag("admin_tab_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_profile_panel").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("بيانات مرجعية ثابتة", substring = true).fetchSemanticsNodes().isNotEmpty())

        composeTestRule.onNodeWithTag("admin_tab_roles").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_roles_panel").assertIsDisplayed()

        composeTestRule.onNodeWithTag("admin_tab_shift_alerts").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_shift_alerts_panel").assertIsDisplayed()
    }

    @Test
    fun `medicines module adds new demo product through SimulationStore and filters it`() {
        mountShell()

        composeTestRule.onNodeWithTag("ws_nav_sec_02").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()

        composeTestRule.onNodeWithTag("med_add_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_editor_sheet").assertIsDisplayed()

        composeTestRule.onNodeWithTag("med_input_trade_name").performTextInput("أزيثرومايسين تجريبي")
        composeTestRule.onNodeWithTag("med_input_generic_name").performTextInput("Azithromycin")
        composeTestRule.onNodeWithTag("med_input_strength").performTextInput("500 mg")
        composeTestRule.onNodeWithTag("med_input_price").performTextInput("9500")
        composeTestRule.onNodeWithTag("med_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(app.appContainer.simulationStore.state.value.medicines.any { it.tradeName == "أزيثرومايسين تجريبي" })
        assertTrue(composeTestRule.onAllNodesWithText("أزيثرومايسين تجريبي", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `inventory module displays FEFO planner and stock movements tabs`() {
        mountShell()

        composeTestRule.onNodeWithTag("ws_nav_sec_03").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()

        composeTestRule.onNodeWithTag("inv_tab_fefo").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithText("FEFO", substring = true).fetchSemanticsNodes().isNotEmpty())

        composeTestRule.onNodeWithTag("inv_tab_movements").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithText("B-2601-A", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `expanded POS shows split catalog and persistent cart, executes sale, and updates dashboard`() {
        mountShell()
        val store = app.appContainer.simulationStore
        val beforeSales = SimulationSelectors.analyticsSummary(store.state.value).liveTodayNetSalesIqd
        val beforeMed01Stock = SimulationSelectors.sellableStockFor(store.state.value, "med_01")

        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed()

        composeTestRule.onNodeWithTag("pos_add_med_01").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_line_med_01").assertIsDisplayed()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_issued_receipt_sheet").assertIsDisplayed()

        assertEquals(beforeMed01Stock - 1, SimulationSelectors.sellableStockFor(store.state.value, "med_01"))
        val afterSales = SimulationSelectors.analyticsSummary(store.state.value).liveTodayNetSalesIqd
        assertEquals(beforeSales + 3_000, afterSales)

        // Check dashboard displays the live updated sales amount
        composeTestRule.onNodeWithTag("ws_nav_sec_01").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(
            composeTestRule.onAllNodesWithText(SimulationCalculators.formatIqd(afterSales), substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun `integrated workflow PO to GRN to Inventory to POS SPLIT to Return reflects across all modules`() {
        mountShell()
        val store = app.appContainer.simulationStore

        // 1. Create PO & Receive GRN via reducer (verifies UI reflects immediately with zero parallel state)
        val poRes = store.dispatch(
            SimulationAction.CreatePurchaseOrder(
                eventId = "ui_int_po",
                supplierId = "sup_01",
                lines = listOf(CreatePoLineRequest("med_02", orderedPaidPacks = 5, orderedFocPacks = 1, unitCostIqd = 3_000))
            )
        ) as SimActionResult.Accepted
        store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "ui_int_grn",
                purchaseOrderId = poRes.referenceId!!,
                lines = listOf(ReceiveGrnLineRequest("med_02", 5, 1, "INT-BAT-77", "2028-07-01", 550))
            )
        )
        composeTestRule.waitForIdle()

        // 2. Verify batch appears live in Inventory module (sec_03)
        composeTestRule.onNodeWithTag("ws_nav_sec_03").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inv_search_input").performTextInput("INT-BAT-77")
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithText("INT-BAT-77", substring = true).fetchSemanticsNodes().isNotEmpty())

        // 3. Complete SPLIT sale on POS
        store.dispatch(SimulationAction.AddToCart("ui_int_cart", "med_02", 2))
        val saleRes = store.dispatch(
            SimulationAction.CompleteSale("ui_int_sale", SimPaymentMode.SPLIT, SimPaymentAllocation(cashIqd = 5_000, cardIqd = 4_000))
        ) as SimActionResult.Accepted

        // 4. Execute partial return from original invoice -> routed to quarantine
        store.dispatch(
            SimulationAction.ProcessReturn("ui_int_ret", saleRes.referenceId!!, listOf(ReturnLineRequest("med_02", 1)), "مرتجع اختبار تكامل")
        )
        composeTestRule.waitForIdle()

        // 5. Verify Purchasing GRN tab shows document & Dashboard invariants are clean
        composeTestRule.onNodeWithTag("ws_nav_sec_05").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_tab_grn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithText("INT-BAT-77", substring = true).fetchSemanticsNodes().isNotEmpty())

        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w412dp-h915dp-mdpi")
    fun `compact phone POS displays persistent mobile cart bar without losing cart`() {
        mountShell()

        composeTestRule.onNodeWithTag("ws_bar_sec_04").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_mobile_cart_bar").assertIsDisplayed()

        composeTestRule.onNodeWithTag("pos_add_med_01").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithText("1", substring = true).fetchSemanticsNodes().isNotEmpty())

        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        ShadowLooper.idleMainLooper()
        composeTestRule.mainClock.advanceTimeBy(600L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_cart_line_med_01").assertIsDisplayed()
    }
}
