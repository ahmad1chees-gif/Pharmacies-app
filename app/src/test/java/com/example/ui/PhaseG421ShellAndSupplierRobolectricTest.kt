package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPrescriptionStatus
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.ui.modules.purchasing.PurchasingWorkspaceScreen
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase G4.2.1 verification tests:
 * Covers Reset Demo confinement, SUPPLIER deep-link detail opening,
 * clean returnToSource backstack truncation, clickable shift chip,
 * removal of "01 • " top-bar prefix without altering WorkspaceModule IDs,
 * and quiet dot badge on compact «الأقسام» / medium «الكل».
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseG421ShellAndSupplierRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g421_setup_${System.nanoTime()}")
    }

    private fun mountShell(darkTheme: Boolean = false) {
        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = darkTheme,
                motionPreference = MotionPreference.REDUCED
            ) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = if (darkTheme) ThemePreference.DARK else ThemePreference.LIGHT,
                    onSelectTheme = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `topbar reset button is absent on 360dp and reset works through control sheet`() {
        mountShell()
        composeRule.onAllNodesWithTag("ws_topbar_reset_button").assertCountEquals(0)
        composeRule.onNodeWithTag("ws_demo_badge").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("control_sheet_reset_demo_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ws_reset_confirm_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w768dp-h1024dp-mdpi")
    fun `topbar reset button is absent and shift chip opens staff shifts on medium 768dp`() {
        mountShell()
        composeRule.onAllNodesWithTag("ws_topbar_reset_button").assertCountEquals(0)
        composeRule.onNodeWithTag("ws_topbar_shift_chip").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_08").assertIsDisplayed()
    }

    @Test
    fun `topbar reset button is absent and shift chip opens staff shifts on expanded 1024dp`() {
        mountShell()
        composeRule.onAllNodesWithTag("ws_topbar_reset_button").assertCountEquals(0)
        composeRule.onNodeWithTag("ws_topbar_shift_chip").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_08").assertIsDisplayed()
    }

    @Test
    fun `topbar subtitle hides navOrder prefix while module ids and routes stay intact`() {
        assertEquals("sec_01", WorkspaceModule.ADMIN.id)
        assertEquals("sec_04", WorkspaceModule.POS.id)
        assertEquals("sec_02", WorkspaceModule.MEDICINES.id)
        assertEquals("sec_03", WorkspaceModule.INVENTORY.id)
        assertEquals("workspace/admin", WorkspaceModule.ADMIN.route)
        assertEquals("workspace/pos", WorkspaceModule.POS.route)
        assertEquals("workspace/medicines", WorkspaceModule.MEDICINES.route)
        assertEquals("workspace/inventory", WorkspaceModule.INVENTORY.route)

        mountShell()
        composeRule.onNode(
            hasText(WorkspaceModule.ADMIN.shortTitleAr) and hasAnyAncestor(hasTestTag("ws_top_bar"))
        ).assertIsDisplayed()
        composeRule.onAllNodesWithText("01 •", substring = true).assertCountEquals(0)

        composeRule.onNodeWithTag("ws_nav_sec_05").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNode(
            hasText(WorkspaceModule.PURCHASING.shortTitleAr) and hasAnyAncestor(hasTestTag("ws_top_bar"))
        ).assertIsDisplayed()
        composeRule.onAllNodesWithText("05 •", substring = true).assertCountEquals(0)
    }

    @Test
    fun `global search supplier selection opens purchasing suppliers tab with exact detail panel`() {
        val store = app.appContainer.simulationStore
        val dueSupplier = store.state.value.suppliers.firstOrNull {
            SimulationSelectors.supplierOutstandingIqd(store.state.value, it.id) > 0
        } ?: store.state.value.suppliers.first()

        mountShell()

        // First set balance filter to SETTLED so we verify deep-link resets the filter to reveal dueSupplier
        composeRule.onNodeWithTag("ws_nav_sec_05").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("po_tab_suppliers").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sup_filter_settled").performClick()
        composeRule.waitForIdle()

        // Switch back to ADMIN, then jump to dueSupplier via GlobalSearchSheet
        composeRule.onNodeWithTag("ws_nav_sec_01").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ws_search_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_input").performTextInput(dueSupplier.name)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_result_sup_${dueSupplier.id}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_module_sec_05").assertIsDisplayed()
        composeRule.onNodeWithTag("sup_detail_panel").assertIsDisplayed()
        composeRule.onNode(
            hasText(dueSupplier.name, substring = true) and hasAnyAncestor(hasTestTag("sup_detail_panel"))
        ).assertIsDisplayed()

        // Close detail, leave via direct nav, return via direct nav -> stale request must NOT re-open detail
        composeRule.onNodeWithTag("sup_detail_panel").performScrollTo()
        composeRule.onNode(
            androidx.compose.ui.test.hasContentDescription("إغلاق") and
                hasAnyAncestor(hasTestTag("sup_detail_panel"))
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("sup_detail_panel").assertCountEquals(0)

        composeRule.onNodeWithTag("ws_nav_sec_01").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ws_nav_sec_05").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("sup_detail_panel").assertCountEquals(0)
    }

    @Test
    fun `missing supplier navRequest displays arabic error banner without opening detail panel`() {
        val state = app.appContainer.simulationStore.state.value
        var consumedId: Long? = null

        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = false,
                motionPreference = MotionPreference.REDUCED
            ) {
                PurchasingWorkspaceScreen(
                    state = state,
                    onDispatch = { app.appContainer.simulationStore.dispatch(it) },
                    onOpenInventory = {},
                    navRequest = WorkspaceNavRequest(
                        requestId = 99L,
                        module = WorkspaceModule.PURCHASING,
                        entityId = "sup_missing_999",
                        entityType = WorkspaceEntityType.SUPPLIER,
                        sourceModule = WorkspaceModule.ADMIN
                    ),
                    onConsumeNavRequest = { consumedId = it }
                )
            }
        }
        composeRule.waitForIdle()

        assertEquals(99L, consumedId)
        composeRule.onAllNodesWithTag("sup_detail_panel").assertCountEquals(0)
        composeRule.onNodeWithText("تعذّر العثور على المورد المطلوب حالياً.", substring = true).assertIsDisplayed()
        composeRule.onAllNodesWithText("sup_missing_999", substring = true).assertCountEquals(0)
    }

    @Test
    fun `returnToSource truncates backstack without creating loop between purchasing and inventory`() {
        val store = app.appContainer.simulationStore
        val openPo = store.state.value.purchaseOrders.first {
            it.status == SimPurchaseOrderStatus.ORDERED
        }
        val firstLine = openPo.lines.first()
        val receiveRes = store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "g421_rx_${System.nanoTime()}",
                purchaseOrderId = openPo.id,
                lines = listOf(
                    ReceiveGrnLineRequest(
                        medicineId = firstLine.medicineId,
                        receivedPaidPacks = firstLine.remainingPaidPacks.coerceAtLeast(1),
                        receivedFocPacks = 0,
                        batchNumber = "G421-BATCH-01",
                        expiryDateLabel = "2028-09-01",
                        daysToExpiry = 600
                    )
                )
            )
        )
        assertTrue(receiveRes is SimActionResult.Accepted)
        val newestGrn = store.state.value.goodsReceipts.first { it.purchaseOrderId == openPo.id }
        val receivedBatchId = newestGrn.lines.first().batchId

        mountShell()
        // ADMIN -> PURCHASING -> GRN -> INVENTORY (batch)
        composeRule.onNodeWithTag("ws_nav_sec_05").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("po_row_${openPo.poNumber}", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("po_open_grn_${newestGrn.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("grn_open_batch_$receivedBatchId").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()
        composeRule.onNodeWithTag("ctx_return_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Returned to PURCHASING
        composeRule.onNodeWithTag("workspace_module_sec_05").assertIsDisplayed()

        // System Back from PURCHASING must exit directly to ADMIN (never loop back to INVENTORY)
        composeRule.runOnIdle {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        // First back inside PURCHASING (GRN tab) returns to ORDERS tab if not on ORDERS
        if (composeRule.onAllNodesWithTag("workspace_module_sec_05").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.runOnIdle {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `compact bottom bar shows quiet dot without number for hidden module actions and hides when cleared`() {
        val store = app.appContainer.simulationStore
        val initialHiddenCount = store.state.value.purchaseOrders.count {
            it.status == SimPurchaseOrderStatus.ORDERED || it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
        } + SimulationR4Selectors.prescriptionStats(store.state.value).pendingActionCount
        assertTrue("Expected default seed to have hidden module actions", initialHiddenCount > 0)

        mountShell()
        composeRule.onNodeWithTag("ws_bar_more_dot", useUnmergedTree = true).assertIsDisplayed()
        // Verify quiet dot has no text/numeric nodes inside ws_bar_more_dot
        val dotChildren = composeRule.onAllNodes(
            hasAnyAncestor(hasTestTag("ws_bar_more_dot")),
            useUnmergedTree = true
        ).fetchSemanticsNodes()
        assertTrue(
            "Quiet dot must not carry numeric text",
            dotChildren.all { node ->
                node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }
                    .isEmpty()
            }
        )

        // Clear all open POs (cancel ORDERED, receive remaining on PARTIALLY_RECEIVED) and reject pending prescriptions
        store.state.value.purchaseOrders
            .filter { it.status == SimPurchaseOrderStatus.ORDERED || it.status == SimPurchaseOrderStatus.DRAFT }
            .forEach { po ->
                val res = store.dispatch(
                    SimulationAction.CancelPurchaseOrder(
                        eventId = "g421_cancel_${po.id}_${System.nanoTime()}",
                        purchaseOrderId = po.id,
                        reason = "تصفير اختبار النقطة"
                    )
                )
                assertTrue("Expected cancel accepted for ${po.id}: $res", res is SimActionResult.Accepted)
            }
        store.state.value.purchaseOrders
            .filter { it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED }
            .forEach { po ->
                val remainingLines = po.lines.mapNotNull { line ->
                    if (line.remainingPaidPacks > 0 || line.remainingFocPacks > 0) {
                        ReceiveGrnLineRequest(
                            medicineId = line.medicineId,
                            receivedPaidPacks = line.remainingPaidPacks,
                            receivedFocPacks = line.remainingFocPacks,
                            batchNumber = "G421-CLR-${po.id}-${line.medicineId}",
                            expiryDateLabel = "2028-12-01",
                            daysToExpiry = 650
                        )
                    } else null
                }
                if (remainingLines.isNotEmpty()) {
                    val res = store.dispatch(
                        SimulationAction.ReceiveGoods(
                            eventId = "g421_rx_clr_${po.id}_${System.nanoTime()}",
                            purchaseOrderId = po.id,
                            lines = remainingLines
                        )
                    )
                    assertTrue("Expected receive accepted for ${po.id}: $res", res is SimActionResult.Accepted)
                }
            }
        store.state.value.prescriptions
            .filter {
                it.status == SimPrescriptionStatus.NEW ||
                    it.status == SimPrescriptionStatus.UNDER_REVIEW ||
                    it.status == SimPrescriptionStatus.APPROVED
            }
            .forEach { rx ->
                store.dispatch(
                    SimulationAction.RejectPrescription(
                        eventId = "g421_reject_${rx.id}_${System.nanoTime()}",
                        prescriptionId = rx.id,
                        reason = "تصفير اختبار النقطة"
                    )
                )
            }
        composeRule.waitForIdle()

        val remainingHidden = store.state.value.purchaseOrders.count {
            it.status == SimPurchaseOrderStatus.ORDERED || it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
        } + SimulationR4Selectors.prescriptionStats(store.state.value).pendingActionCount
        assertEquals(0, remainingHidden)
        composeRule.onAllNodesWithTag("ws_bar_more_dot", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w768dp-h1024dp-mdpi")
    fun `medium rail hides quiet dot when no hidden modules have actions`() {
        mountShell()
        composeRule.onNodeWithTag("ws_rail_more").assertIsDisplayed()
        composeRule.onAllNodesWithTag("ws_rail_more_dot", useUnmergedTree = true).assertCountEquals(0)
    }
}
