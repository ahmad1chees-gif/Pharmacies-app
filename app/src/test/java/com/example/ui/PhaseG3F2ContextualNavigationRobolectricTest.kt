package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.ReturnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimMedicine
import com.example.simulation.model.SimMedicineCategory
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.seed.SimulationSeedData
import com.example.ui.modules.inventory.InventoryWorkspaceScreen
import com.example.ui.modules.medicines.MedicinesWorkspaceScreen
import com.example.ui.modules.pos.PosWorkspaceScreen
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
 * Phase G3-F2.1 verification tests:
 * Covers the 6 contextual navigation paths, G3E-012 exact medicineId filtering,
 * non-mutating Medicines -> POS navigation, zero-stock POS view, return context restoration,
 * and safe missing-entity handling.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseG3F2ContextualNavigationRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g3f2_setup_${System.nanoTime()}")
    }

    private fun mountShell() {
        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = false,
                motionPreference = MotionPreference.REDUCED
            ) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.LIGHT,
                    onSelectTheme = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `po to grn to received batch opens exact batch in inventory with origin bar`() {
        val store = app.appContainer.simulationStore
        val openPo = store.state.value.purchaseOrders.first {
            it.status == SimPurchaseOrderStatus.ORDERED
        }
        val firstLine = openPo.lines.first()
        val receiveRes = store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "g3f2_rx_${System.nanoTime()}",
                purchaseOrderId = openPo.id,
                lines = listOf(
                    ReceiveGrnLineRequest(
                        medicineId = firstLine.medicineId,
                        receivedPaidPacks = firstLine.remainingPaidPacks.coerceAtLeast(1),
                        receivedFocPacks = 0,
                        batchNumber = "G3F2-BATCH-01",
                        expiryDateLabel = "2028-06-01",
                        daysToExpiry = 540
                    )
                )
            )
        )
        assertTrue(receiveRes is SimActionResult.Accepted)
        val newestGrn = store.state.value.goodsReceipts.first { it.purchaseOrderId == openPo.id }
        val receivedBatchId = newestGrn.lines.first().batchId
        val receivedBatchNumber = newestGrn.lines.first().batchNumber

        mountShell()
        composeRule.onNodeWithTag("ws_nav_sec_05").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("po_row_${openPo.poNumber}", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("po_open_grn_${newestGrn.id}").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("grn_doc_${newestGrn.grnNumber}").assertIsDisplayed()
        composeRule.onNodeWithTag("grn_open_batch_$receivedBatchId").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("inv_batch_detail_panel").assertIsDisplayed()
        composeRule.onNode(
            hasText(receivedBatchNumber, substring = true) and hasAnyAncestor(hasTestTag("inv_batch_detail_panel"))
        ).assertIsDisplayed()
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun `customer return navigates to exact quarantined batch and resets status filter`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first { SimulationSelectors.sellableStockFor(store.state.value, it.id) > 0 }
        assertTrue(store.dispatch(SimulationAction.AddToCart("g3f2_add_${System.nanoTime()}", med.id, 1)) is SimActionResult.Accepted)
        val saleRes = store.dispatch(SimulationAction.CompleteSale("g3f2_sale_${System.nanoTime()}", SimPaymentMode.CASH))
        assertTrue(saleRes is SimActionResult.Accepted)
        val invoiceId = (saleRes as SimActionResult.Accepted).referenceId!!
        val retRes = store.dispatch(
            SimulationAction.ProcessReturn(
                eventId = "g3f2_ret_${System.nanoTime()}",
                originalInvoiceId = invoiceId,
                lines = listOf(ReturnLineRequest(med.id, 1)),
                reason = "اختبار العزل"
            )
        )
        assertTrue(retRes is SimActionResult.Accepted)
        val saleReturn = store.state.value.saleReturns.first { it.originalInvoiceId == invoiceId }
        val quarantineBatchId = saleReturn.lines.first().quarantineBatchId
        val quarantineBatch = store.state.value.batches.first { it.id == quarantineBatchId }

        mountShell()
        composeRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_tab_invoices").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pos_ret_row_${saleReturn.returnNumber}", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_return_detail_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("pos_ret_open_batch_$quarantineBatchId").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()
        composeRule.onNodeWithTag("inv_batch_detail_panel").assertIsDisplayed()
        composeRule.onNode(
            hasText(quarantineBatch.batchNumber, substring = true) and hasAnyAncestor(hasTestTag("inv_batch_detail_panel"))
        ).assertIsDisplayed()
        // Non-eligible FEFO note must appear on quarantined batch
        composeRule.onNode(
            hasText("غير مؤهلة", substring = true) and hasAnyAncestor(hasTestTag("inv_batch_detail_panel"))
        ).performScrollTo().assertIsDisplayed()
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun `medicines to pos focuses medicine without auto adding and works at zero stock`() {
        val base = SimulationSeedData.createInitialState()
        val zeroStockMed = base.medicines.first()
        val zeroState = base.copy(
            batches = base.batches.filterNot { it.medicineId == zeroStockMed.id },
            activeCart = emptyList()
        )
        var openedMedIdInPos: String? = null
        var dispatchedAddCount = 0

        composeRule.setContent {
            var navReq by remember { mutableStateOf<WorkspaceNavRequest?>(null) }
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                if (navReq == null && openedMedIdInPos == null) {
                    MedicinesWorkspaceScreen(
                        state = zeroState,
                        onDispatch = { action ->
                            if (action is SimulationAction.AddToCart) dispatchedAddCount++
                            SimActionResult.Accepted(eventId = "ok", summaryAr = "تم")
                        },
                        onOpenInventory = {},
                        onQuickAddToPos = { dispatchedAddCount++ },
                        onOpenPosForMedicine = { medId ->
                            openedMedIdInPos = medId
                            navReq = WorkspaceNavRequest(
                                requestId = 42L,
                                module = WorkspaceModule.POS,
                                entityId = medId,
                                entityType = WorkspaceEntityType.MEDICINE,
                                sourceModule = WorkspaceModule.MEDICINES
                            )
                        }
                    )
                } else {
                    PosWorkspaceScreen(
                        state = zeroState,
                        onDispatch = { action ->
                            if (action is SimulationAction.AddToCart) dispatchedAddCount++
                            SimActionResult.Accepted(eventId = "ok", summaryAr = "تم")
                        },
                        navRequest = navReq,
                        onConsumeNavRequest = { navReq = null }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("med_row_${zeroStockMed.id}", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        // Explicit quick-add must be disabled at zero stock; view-in-POS must remain enabled
        composeRule.onNodeWithTag("med_add_to_pos_button").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("med_open_in_pos_button").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()

        assertEquals(zeroStockMed.id, openedMedIdInPos)
        assertEquals("Navigating to POS must NEVER add medicine to cart", 0, dispatchedAddCount)
        composeRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        composeRule.onNodeWithTag("pos_focused_med_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()
    }

    @Test
    fun `inventory exact medicineId filter excludes substring tradeName collisions G3E-012`() {
        val base = SimulationSeedData.createInitialState()
        val exactMed = base.medicines.first().copy(
            id = "med_exact_g3e012",
            tradeName = "Amox",
            genericName = "Amoxicillin"
        )
        val collidingMed = base.medicines.first().copy(
            id = "med_collision_g3e012",
            tradeName = "Amox Forte",
            genericName = "Amoxicillin + Clavulanate",
            strength = "1g"
        )
        val exactBatch = SimBatch(
            id = "bat_exact_g3e012",
            batchNumber = "EXACT-012",
            medicineId = exactMed.id,
            expiryDateLabel = "2028-01-01",
            daysToExpiry = 400,
            status = SimBatchStatus.AVAILABLE,
            availableQty = 15,
            reservedQty = 0,
            damagedQty = 0,
            isolatedQty = 0,
            unitCostIqd = 1_500
        )
        val collidingBatch = exactBatch.copy(
            id = "bat_collide_g3e012",
            batchNumber = "COLLIDE-012",
            medicineId = collidingMed.id
        )
        val customState = base.copy(
            medicines = listOf(exactMed, collidingMed),
            batches = listOf(exactBatch, collidingBatch)
        )

        composeRule.setContent {
            var navReq by remember {
                mutableStateOf<WorkspaceNavRequest?>(
                    WorkspaceNavRequest(
                        requestId = 77L,
                        module = WorkspaceModule.INVENTORY,
                        entityId = exactMed.id,
                        entityType = WorkspaceEntityType.MEDICINE,
                        sourceModule = WorkspaceModule.POS
                    )
                )
            }
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                InventoryWorkspaceScreen(
                    state = customState,
                    onDispatch = { SimActionResult.Accepted(eventId = "ok", summaryAr = "تم") },
                    navRequest = navReq,
                    onConsumeNavRequest = { navReq = null }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("inv_med_filter_chip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("inv_batch_row_EXACT-012", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithTag("inv_batch_row_COLLIDE-012", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `contextual return bar returns to source module and restores previous context`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()

        mountShell()
        composeRule.onNodeWithTag("ws_nav_sec_02").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("med_row_${med.id}", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()

        // Navigate Medicines -> POS (non-mutating)
        composeRule.onNodeWithTag("med_open_in_pos_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()

        // Return via ContextualOriginBar -> back to Medicines with detail still visible
        composeRule.onNodeWithTag("ctx_return_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()
        composeRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()
        assertTrue(store.state.value.activeCart.isEmpty())
    }

    @Test
    fun `missing target entity shows warning banner and consumes navigation request once`() {
        val state = SimulationSeedData.createInitialState()
        var consumedIds = mutableListOf<Long>()

        composeRule.setContent {
            var navReq by remember {
                mutableStateOf<WorkspaceNavRequest?>(
                    WorkspaceNavRequest(
                        requestId = 901L,
                        module = WorkspaceModule.INVENTORY,
                        entityId = "bat_missing_999",
                        entityType = WorkspaceEntityType.BATCH,
                        sourceModule = WorkspaceModule.PURCHASING
                    )
                )
            }
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                InventoryWorkspaceScreen(
                    state = state,
                    onDispatch = { SimActionResult.Accepted(eventId = "ok", summaryAr = "تم") },
                    navRequest = navReq,
                    onConsumeNavRequest = { id ->
                        consumedIds.add(id)
                        navReq = null
                    }
                )
            }
        }
        composeRule.waitForIdle()

        assertEquals(listOf(901L), consumedIds)
        composeRule.onNodeWithTag("inv_feedback_banner").assertIsDisplayed()
        composeRule.onNode(
            hasText("غير موجودة", substring = true) and hasAnyAncestor(hasTestTag("inv_feedback_banner"))
        ).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w412dp-h915dp-mdpi")
    fun `compact width pos to medicine and back keeps cart intact and invariants clean`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first { SimulationSelectors.sellableStockFor(store.state.value, it.id) > 0 }
        var openedMedId: String? = null
        var openedInvMedId: String? = null

        composeRule.setContent {
            val simState by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(
                    state = simState,
                    onDispatch = { store.dispatch(it) },
                    onOpenMedicine = { openedMedId = it },
                    onOpenInventoryForMedicine = { openedInvMedId = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pos_search_input").performTextInput(med.tradeName)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_med_info_${med.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_med_inv_${med.id}").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(med.id, openedMedId)
        assertEquals(med.id, openedInvMedId)
        assertTrue(store.state.value.activeCart.isEmpty())
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }
}
