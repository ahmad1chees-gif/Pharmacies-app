package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.ui.modules.purchasing.PurchasingWorkspaceScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseG3DPurchasingRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g3d_setup_${System.nanoTime()}")
    }

    @Test
    fun `expanded 1024dp tablet renders overview bar, filters, and PO master-detail without clipping`() {
        val store = app.appContainer.simulationStore
        val firstPo = store.state.value.purchaseOrders.first()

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

        val rootBounds = composeTestRule.onNodeWithTag("workspace_module_sec_05").fetchSemanticsNode().boundsInRoot
        val overviewBounds = composeTestRule.onNodeWithTag("po_overview_card").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val distBarBounds = composeTestRule.onNodeWithTag("po_status_distribution_bar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Overview card clipped horizontally", overviewBounds.left >= rootBounds.left - 1f && overviewBounds.right <= rootBounds.right + 1f)
        assertTrue("Status bar clipped horizontally", distBarBounds.left >= rootBounds.left - 1f && distBarBounds.right <= rootBounds.right + 1f)

        composeTestRule.onNodeWithTag("po_filter_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("po_filter_ordered").assertIsDisplayed()

        composeTestRule.onNodeWithTag("po_row_${firstPo.poNumber}", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val rowBounds = composeTestRule.onNodeWithTag("po_row_${firstPo.poNumber}", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val detailBounds = composeTestRule.onNodeWithTag("po_detail_panel").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        composeTestRule.onNodeWithTag("po_stage_stepper").assertIsDisplayed()
        assertTrue("PO detail panel clipped horizontally", detailBounds.left >= rootBounds.left - 1f && detailBounds.right <= rootBounds.right + 1f)
        assertFalse("PO row overlaps PO detail panel", rowBounds.overlaps(detailBounds))
    }

    @Test
    fun `create PO sheet shows review summary and pins feedback banner upon submit`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()
        val beforePoCount = store.state.value.purchaseOrders.size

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

        composeTestRule.onNodeWithTag("po_create_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_create_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("po_pick_med_${med.id}").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("po_add_line_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("po_review_summary_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("po_submit_create_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(beforePoCount + 1, store.state.value.purchaseOrders.size)
        composeTestRule.onNodeWithTag("po_feedback_banner").assertIsDisplayed()
    }

    @Test
    fun `full purchasing lifecycle updates GRN document, invoice preview, stock, and supplier balance`() {
        val store = app.appContainer.simulationStore
        val openPo = store.state.value.purchaseOrders.first {
            it.status == SimPurchaseOrderStatus.ORDERED || it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
        }
        val firstMedId = openPo.lines.first { it.remainingPaidPacks > 0 || it.remainingFocPacks > 0 }.medicineId
        val beforeStock = SimulationSelectors.sellableStockFor(store.state.value, firstMedId)
        val beforeGrns = store.state.value.goodsReceipts.size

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

        // 1. Select PO and receive full remaining quantities
        composeTestRule.onNodeWithTag("po_row_${openPo.poNumber}", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_action_receive").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("grn_receive_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("grn_confirm_receive_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(beforeGrns + 1, store.state.value.goodsReceipts.size)
        assertTrue("Sellable stock must grow after GRN receipt", SimulationSelectors.sellableStockFor(store.state.value, firstMedId) > beforeStock)

        val newestGrn = store.state.value.goodsReceipts.last()

        // 2. Issue Supplier Invoice and verify live preview card appears inside PO detail
        composeTestRule.onNodeWithTag("po_action_invoice").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_invoice_preview_card").performScrollTo().assertIsDisplayed()

        // 3. Verify GRN document card appears in GRN tab
        composeTestRule.onNodeWithTag("po_tab_grn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("grn_doc_${newestGrn.grnNumber}").performScrollTo().assertIsDisplayed()

        // 4. Open Suppliers tab, verify outstanding balance, and record partial payment
        val supId = openPo.supplierId
        val dueBeforePay = SimulationSelectors.supplierOutstandingIqd(store.state.value, supId)
        assertTrue("Supplier outstanding must be > 0 after invoice", dueBeforePay > 0)

        composeTestRule.onNodeWithTag("po_tab_suppliers").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_row_$supId", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_detail_panel").assertIsDisplayed()

        val payAmount = (dueBeforePay / 4).coerceAtLeast(1000).coerceAtMost(dueBeforePay)
        composeTestRule.onNodeWithTag("sup_pay_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_pay_amount_input").performTextClearance()
        composeTestRule.onNodeWithTag("sup_pay_amount_input").performTextInput(payAmount.toString())
        composeTestRule.onNodeWithTag("sup_pay_confirm_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(dueBeforePay - payAmount, SimulationSelectors.supplierOutstandingIqd(store.state.value, supId))
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-rIQ-ldrtl-w360dp-h740dp-mdpi")
    fun `compact 360dp API 29 phone renders light theme and AUTO motion cleanly`() {
        val store = app.appContainer.simulationStore
        val firstPo = store.state.value.purchaseOrders.first()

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

        val rootBounds = composeTestRule.onNodeWithTag("workspace_module_sec_05").fetchSemanticsNode().boundsInRoot
        val addBtnBounds = composeTestRule.onNodeWithTag("po_create_button").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Create PO button stays inside compact bounds", addBtnBounds.left >= rootBounds.left - 1f && addBtnBounds.right <= rootBounds.right + 1f)

        composeTestRule.onNodeWithTag("po_list_lazy_column").performScrollToIndex(2)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_row_${firstPo.poNumber}", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_detail_panel").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("po_stage_stepper").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w768dp-h1024dp-mdpi")
    fun `medium 768dp tablet portrait renders dark theme and REDUCED motion cleanly`() {
        val store = app.appContainer.simulationStore
        val firstPo = store.state.value.purchaseOrders.first()

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.REDUCED) {
                PurchasingWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("po_overview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("po_status_distribution_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("po_row_${firstPo.poNumber}", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_detail_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("po_stage_stepper").assertIsDisplayed()
    }
}
