package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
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
import com.example.simulation.model.SimAlert
import com.example.simulation.model.SimAlertSeverity
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.ui.modules.medicines.MedicinesWorkspaceScreen
import com.example.ui.modules.pos.PosWorkspaceScreen
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest
import com.example.ui.navigation.WorkspaceNavRequestSaver
import com.example.ui.shell.EntityNavigationResolution
import com.example.ui.shell.NotificationsPanelSheet
import com.example.ui.shell.WorkspaceShell
import com.example.ui.shell.entityExistsInState
import com.example.ui.shell.inferAlertEntityType
import com.example.ui.shell.isEntityTypeCompatibleWithModule
import com.example.ui.shell.resolveEntityNavigation
import com.example.ui.shell.showReplacingSnackbar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * Phase G4.2.2 — Global Search & Notifications Integrity tests (Lean Testing).
 * Covers the 6 new search record types, target routing, sourceModule propagation
 * with anti-loop guard, alert prefix inference (rx_, shf_, shift_, sup_),
 * missing-record handling, and one-shot consumption.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseG422SearchAndNotificationsRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g422_setup_${System.nanoTime()}")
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

    private fun createLiveGrnAndReturn(): Pair<String, String> {
        val store = app.appContainer.simulationStore
        val openPo = store.state.value.purchaseOrders.first {
            it.status == SimPurchaseOrderStatus.ORDERED
        }
        val poLine = openPo.lines.first()
        val rxRes = store.dispatch(
            SimulationAction.ReceiveGoods(
                eventId = "g422_grn_${System.nanoTime()}",
                purchaseOrderId = openPo.id,
                lines = listOf(
                    ReceiveGrnLineRequest(
                        medicineId = poLine.medicineId,
                        receivedPaidPacks = poLine.remainingPaidPacks.coerceAtLeast(1),
                        receivedFocPacks = 0,
                        batchNumber = "G422-GRN-01",
                        expiryDateLabel = "2028-10-01",
                        daysToExpiry = 620
                    )
                )
            )
        )
        assertTrue(rxRes is SimActionResult.Accepted)
        val grnId = store.state.value.goodsReceipts.first { it.purchaseOrderId == openPo.id }.id

        val sellableMed = store.state.value.medicines.first {
            SimulationSelectors.sellableStockFor(store.state.value, it.id) > 0
        }
        assertTrue(store.dispatch(SimulationAction.AddToCart("g422_add_${System.nanoTime()}", sellableMed.id, 1)) is SimActionResult.Accepted)
        val saleRes = store.dispatch(SimulationAction.CompleteSale("g422_sale_${System.nanoTime()}", SimPaymentMode.CASH))
        assertTrue(saleRes is SimActionResult.Accepted)
        val invoiceId = (saleRes as SimActionResult.Accepted).referenceId!!
        val retRes = store.dispatch(
            SimulationAction.ProcessReturn(
                eventId = "g422_ret_${System.nanoTime()}",
                originalInvoiceId = invoiceId,
                lines = listOf(ReturnLineRequest(sellableMed.id, 1)),
                reason = "اختبار بحث المرتجع"
            )
        )
        assertTrue(retRes is SimActionResult.Accepted)
        val retId = store.state.value.saleReturns.first { it.originalInvoiceId == invoiceId }.id
        return grnId to retId
    }

    private fun searchAndOpen(query: String, resultTag: String) {
        composeRule.onNodeWithTag("ws_search_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_input").performTextClearance()
        composeRule.onNodeWithTag("global_search_input").performTextInput(query)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(resultTag).assertIsDisplayed().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `inferAlertEntityType recognizes rx_ shf_ shift_ sup_ and existing prefixes safely`() {
        assertEquals(WorkspaceEntityType.PRESCRIPTION, inferAlertEntityType("rx_01"))
        assertEquals(WorkspaceEntityType.SHIFT, inferAlertEntityType("shf_01"))
        assertEquals(WorkspaceEntityType.SHIFT, inferAlertEntityType("shift_01"))
        assertEquals(WorkspaceEntityType.SUPPLIER, inferAlertEntityType("sup_01"))
        assertEquals(WorkspaceEntityType.BATCH, inferAlertEntityType("bat_03"))
        assertEquals(WorkspaceEntityType.PURCHASE_ORDER, inferAlertEntityType("po_01"))
        assertEquals(WorkspaceEntityType.GOODS_RECEIPT, inferAlertEntityType("grn_01"))
        assertEquals(WorkspaceEntityType.SALE_RETURN, inferAlertEntityType("ret_01"))
        assertEquals(WorkspaceEntityType.MEDICINE, inferAlertEntityType("med_01"))
        assertEquals(WorkspaceEntityType.INVOICE, inferAlertEntityType("inv_01"))
        assertNull(inferAlertEntityType(null))
        assertNull(inferAlertEntityType(""))
        assertNull(inferAlertEntityType("   "))
        assertNull(inferAlertEntityType("unknown_99"))
    }

    @Test
    fun `entityExistsInState and saver support all 11 entity types cleanly`() {
        val (grnId, retId) = createLiveGrnAndReturn()
        val state = app.appContainer.simulationStore.state.value

        assertTrue(entityExistsInState(state, WorkspaceEntityType.MEDICINE, state.medicines.first().id))
        assertTrue(entityExistsInState(state, WorkspaceEntityType.BATCH, state.batches.first().id))
        assertTrue(entityExistsInState(state, WorkspaceEntityType.PURCHASE_ORDER, state.purchaseOrders.first().id))
        assertTrue(entityExistsInState(state, WorkspaceEntityType.SUPPLIER, state.suppliers.first().id))
        assertTrue(entityExistsInState(state, WorkspaceEntityType.GOODS_RECEIPT, grnId))
        assertTrue(entityExistsInState(state, WorkspaceEntityType.INVOICE, state.invoices.first().id))
        assertTrue(entityExistsInState(state, WorkspaceEntityType.SALE_RETURN, retId))
        assertTrue(entityExistsInState(state, WorkspaceEntityType.PRESCRIPTION, state.prescriptions.first().id))
        assertTrue(entityExistsInState(state, WorkspaceEntityType.EXPENSE, state.demoExpenses.first().id))
        assertTrue(entityExistsInState(state, WorkspaceEntityType.SHIFT, state.shifts.first().id))
        assertTrue(entityExistsInState(state, WorkspaceEntityType.OFFICE_NOTE, state.officeNotes.first().id))

        assertFalse(entityExistsInState(state, WorkspaceEntityType.PRESCRIPTION, "rx_missing"))
        assertFalse(entityExistsInState(state, WorkspaceEntityType.SHIFT, ""))
        assertFalse(entityExistsInState(state, null, "bat_01"))

        val scope = SaverScope { true }
        listOf(
            WorkspaceEntityType.PRESCRIPTION to WorkspaceModule.PRESCRIPTIONS,
            WorkspaceEntityType.EXPENSE to WorkspaceModule.FINANCE,
            WorkspaceEntityType.SHIFT to WorkspaceModule.STAFF_SHIFTS,
            WorkspaceEntityType.OFFICE_NOTE to WorkspaceModule.DIGITAL_OFFICE
        ).forEachIndexed { idx, (type, mod) ->
            val req = WorkspaceNavRequest(
                requestId = 50L + idx,
                module = mod,
                entityId = "id_$idx",
                entityType = type,
                sourceModule = WorkspaceModule.ADMIN
            )
            val saved = with(WorkspaceNavRequestSaver) { scope.save(req) }
            assertNotNull(saved)
            val restored = WorkspaceNavRequestSaver.restore(saved!!)
            assertEquals(req, restored)
        }
    }

    @Test
    fun `global search finds all 6 new record types and routes each to its target module`() {
        val (grnId, retId) = createLiveGrnAndReturn()
        val state = app.appContainer.simulationStore.state.value
        val grn = state.goodsReceipts.first { it.id == grnId }
        val ret = state.saleReturns.first { it.id == retId }
        val rx = state.prescriptions.first()
        val exp = state.demoExpenses.first()
        val shift = state.shifts.first()
        val note = state.officeNotes.first()

        mountShell()

        // 1. GRN -> PURCHASING (GRN tab + exact doc + origin bar)
        searchAndOpen(grn.grnNumber, "search_result_grn_${grn.id}")
        composeRule.onNodeWithTag("workspace_module_sec_05").assertIsDisplayed()
        composeRule.onNodeWithTag("grn_doc_${grn.grnNumber}").assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("ctx_return_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()

        // Direct revisit to PURCHASING must NOT replay consumed GRN request
        composeRule.onNodeWithTag("ws_nav_sec_05").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("contextual_origin_bar").assertCountEquals(0)

        // 2. Sale Return -> POS (INVOICES tab + ReturnDetailSheetContent + scoped returnNumber)
        searchAndOpen(ret.returnNumber, "search_result_ret_${ret.id}")
        composeRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        composeRule.onNodeWithTag("pos_return_detail_sheet").assertIsDisplayed()
        composeRule.onNode(
            hasText(ret.returnNumber, substring = true) and hasAnyAncestor(hasTestTag("pos_return_detail_sheet"))
        ).assertIsDisplayed()
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("pos_return_detail_sheet").assertCountEquals(0)
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()

        // 3. Prescription -> PRESCRIPTIONS
        searchAndOpen(rx.rxNumber, "search_result_rx_${rx.id}")
        composeRule.onNodeWithTag("workspace_module_sec_06").assertIsDisplayed()

        // 4. Demo Expense -> FINANCE
        searchAndOpen(exp.expenseNumber, "search_result_exp_${exp.id}")
        composeRule.onNodeWithTag("workspace_module_sec_07").assertIsDisplayed()

        // 5. Shift -> STAFF_SHIFTS
        searchAndOpen(shift.shiftCode, "search_result_shf_${shift.id}")
        composeRule.onNodeWithTag("workspace_module_sec_08").assertIsDisplayed()

        // 6. Office Note -> DIGITAL_OFFICE
        searchAndOpen(note.noteNumber, "search_result_note_${note.id}")
        composeRule.onNodeWithTag("workspace_module_sec_09").assertIsDisplayed()
    }

    @Test
    fun `search and notifications pass sourceModule without self-loop and return cleanly`() {
        val state = app.appContainer.simulationStore.state.value
        val targetSup = state.suppliers.first()
        val batAlert = SimulationSelectors.activeAlerts(state).firstOrNull {
            it.referenceId.startsWith("bat_")
        }
        assertNotNull("Expected an active batch alert in seed data", batAlert)

        mountShell()

        // Search from INVENTORY -> PURCHASING (SUPPLIER) sets sourceModule = INVENTORY
        composeRule.onNodeWithTag("ws_nav_sec_03").performScrollTo().performClick()
        composeRule.waitForIdle()
        searchAndOpen(targetSup.name, "search_result_sup_${targetSup.id}")
        composeRule.onNodeWithTag("workspace_module_sec_05").assertIsDisplayed()
        composeRule.onNodeWithTag("sup_detail_panel").assertIsDisplayed()
        composeRule.onNode(
            hasText("المخزون", substring = true) and hasAnyAncestor(hasTestTag("contextual_origin_bar"))
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("ctx_return_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()

        // Alert from POS -> INVENTORY (bat_) sets sourceModule = POS
        composeRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ws_alerts_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(
            hasText("فتح القسم") and hasAnyAncestor(hasTestTag("alert_item_${batAlert!!.id}"))
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()
        composeRule.onNode(
            hasText("نقطة البيع", substring = true) and hasAnyAncestor(hasTestTag("contextual_origin_bar"))
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("ctx_return_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()

        // Self-loop guard: opening bat_ alert while already on INVENTORY must NOT set origin bar to INVENTORY
        composeRule.onNodeWithTag("ws_nav_sec_03").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ws_alerts_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(
            hasText("فتح القسم") and hasAnyAncestor(hasTestTag("alert_item_${batAlert.id}"))
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()
        composeRule.onAllNodesWithTag("contextual_origin_bar").assertCountEquals(0)
    }

    @Test
    fun `missing sale return request displays arabic error banner and consumes request once`() {
        val state = app.appContainer.simulationStore.state.value
        var consumedId: Long? = null

        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = false,
                motionPreference = MotionPreference.REDUCED
            ) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { app.appContainer.simulationStore.dispatch(it) },
                    navRequest = WorkspaceNavRequest(
                        requestId = 777L,
                        module = WorkspaceModule.POS,
                        entityId = "ret_missing_404",
                        entityType = WorkspaceEntityType.SALE_RETURN,
                        sourceModule = WorkspaceModule.ADMIN
                    ),
                    onConsumeNavRequest = { consumedId = it }
                )
            }
        }
        composeRule.waitForIdle()

        assertEquals(777L, consumedId)
        composeRule.onNode(
            hasText("ret_missing_404", substring = true) and hasAnyAncestor(hasTestTag("pos_feedback_banner"))
        ).assertIsDisplayed()
        composeRule.onAllNodesWithTag("pos_return_detail_sheet").assertCountEquals(0)
    }

    @Test
    fun `notifications panel dispatches rx_ shf_ shift_ and sup_ prefixes to expected modules`() {
        val calls = mutableListOf<Pair<WorkspaceModule, String?>>()
        val syntheticAlerts = listOf(
            SimAlert("al_rx", "وصفة تجريبية", "وصف", SimAlertSeverity.INFO, "sec_06", "rx_01"),
            SimAlert("al_shf", "وردية", "وصف", SimAlertSeverity.WARNING, "sec_08", "shf_01"),
            SimAlert("al_shift", "وردية 2", "وصف", SimAlertSeverity.WARNING, "sec_08", "shift_01"),
            SimAlert("al_sup", "مورد", "وصف", SimAlertSeverity.CRITICAL, "sec_05", "sup_01")
        )

        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = false,
                motionPreference = MotionPreference.REDUCED
            ) {
                NotificationsPanelSheet(
                    alerts = syntheticAlerts,
                    onReviewAlert = {},
                    onOpenModule = {},
                    onDismiss = {},
                    onOpenAlertTarget = { mod, refId -> calls += mod to refId }
                )
            }
        }
        composeRule.waitForIdle()

        val alertsList = composeRule.onNode(
            androidx.compose.ui.test.hasScrollToIndexAction() and hasAnyAncestor(hasTestTag("notifications_sheet"))
        )
        syntheticAlerts.forEach { alert ->
            alertsList.performScrollToNode(hasTestTag("alert_item_${alert.id}"))
            composeRule.waitForIdle()
            composeRule.onNode(
                hasText("فتح القسم") and hasAnyAncestor(hasTestTag("alert_item_${alert.id}"))
            ).performClick()
            composeRule.waitForIdle()
        }

        assertEquals(
            listOf(
                WorkspaceModule.PRESCRIPTIONS to "rx_01",
                WorkspaceModule.STAFF_SHIFTS to "shf_01",
                WorkspaceModule.STAFF_SHIFTS to "shift_01",
                WorkspaceModule.PURCHASING to "sup_01"
            ),
            calls
        )
        assertEquals(
            listOf(
                WorkspaceEntityType.PRESCRIPTION,
                WorkspaceEntityType.SHIFT,
                WorkspaceEntityType.SHIFT,
                WorkspaceEntityType.SUPPLIER
            ),
            calls.map { inferAlertEntityType(it.second) }
        )
    }

    @Test
    fun `entityExistsInState and resolver isolate identical IDs across different entity types`() {
        val baseState = app.appContainer.simulationStore.state.value
        val sharedId = "dup_shared_01"
        val collidingState = baseState.copy(
            medicines = baseState.medicines.mapIndexed { idx, med ->
                if (idx == 0) med.copy(id = sharedId) else med
            },
            batches = baseState.batches.mapIndexed { idx, bat ->
                if (idx == 0) bat.copy(id = sharedId) else bat
            }
        )

        assertTrue(entityExistsInState(collidingState, WorkspaceEntityType.MEDICINE, sharedId))
        assertTrue(entityExistsInState(collidingState, WorkspaceEntityType.BATCH, sharedId))
        assertFalse(entityExistsInState(collidingState, WorkspaceEntityType.SUPPLIER, sharedId))
        assertFalse(entityExistsInState(collidingState, WorkspaceEntityType.INVOICE, sharedId))
        assertFalse(entityExistsInState(collidingState, WorkspaceEntityType.PRESCRIPTION, sharedId))

        val unwiredResolution = resolveEntityNavigation(
            state = collidingState,
            currentModule = WorkspaceModule.ADMIN,
            target = WorkspaceModule.FINANCE,
            entityId = sharedId,
            entityType = WorkspaceEntityType.EXPENSE,
            isAlert = true
        )
        assertTrue(unwiredResolution is EntityNavigationResolution.OpenModuleWithMessage)
    }

    @Test
    fun `missing record in unwired module produces unified message while section alerts open cleanly`() {
        val state = app.appContainer.simulationStore.state.value

        val alertMissingUnwired = resolveEntityNavigation(
            state = state,
            currentModule = WorkspaceModule.ADMIN,
            target = WorkspaceModule.FINANCE,
            entityId = "exp_missing_404",
            entityType = WorkspaceEntityType.EXPENSE,
            isAlert = true
        )
        val searchMissingUnwired = resolveEntityNavigation(
            state = state,
            currentModule = WorkspaceModule.ADMIN,
            target = WorkspaceModule.FINANCE,
            entityId = "exp_missing_404",
            entityType = WorkspaceEntityType.EXPENSE,
            isAlert = false
        )
        assertEquals(
            EntityNavigationResolution.OpenModuleWithMessage(
                target = WorkspaceModule.FINANCE,
                messageAr = "السجل المطلوب (exp_missing_404) غير موجود حالياً."
            ),
            alertMissingUnwired
        )
        assertEquals(alertMissingUnwired, searchMissingUnwired)

        val alertMissingWired = resolveEntityNavigation(
            state = state,
            currentModule = WorkspaceModule.ADMIN,
            target = WorkspaceModule.POS,
            entityId = "ret_missing_404",
            entityType = WorkspaceEntityType.SALE_RETURN,
            isAlert = true
        )
        val searchMissingWired = resolveEntityNavigation(
            state = state,
            currentModule = WorkspaceModule.ADMIN,
            target = WorkspaceModule.POS,
            entityId = "ret_missing_404",
            entityType = WorkspaceEntityType.SALE_RETURN,
            isAlert = false
        )
        assertTrue(alertMissingWired is EntityNavigationResolution.OpenEntity)
        assertEquals(alertMissingWired, searchMissingWired)

        val sectionOnlyAlert = resolveEntityNavigation(
            state = state,
            currentModule = WorkspaceModule.ADMIN,
            target = WorkspaceModule.ANALYTICS,
            entityId = null,
            entityType = null,
            isAlert = true
        )
        assertEquals(EntityNavigationResolution.OpenModuleOnly(WorkspaceModule.ANALYTICS), sectionOnlyAlert)

        val unknownPrefixAlert = resolveEntityNavigation(
            state = state,
            currentModule = WorkspaceModule.ADMIN,
            target = WorkspaceModule.FINANCE,
            entityId = "misc_99",
            entityType = inferAlertEntityType("misc_99"),
            isAlert = true
        )
        assertEquals(EntityNavigationResolution.OpenModuleOnly(WorkspaceModule.FINANCE), unknownPrefixAlert)
    }

    @Test
    fun `compatibility matrix permits valid cross-module types and blocks genuine conflicts safely`() {
        val state = app.appContainer.simulationStore.state.value

        // Valid many-to-many & canonical pairs
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.MEDICINES, WorkspaceEntityType.MEDICINE))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.INVENTORY, WorkspaceEntityType.MEDICINE))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.POS, WorkspaceEntityType.MEDICINE))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.INVENTORY, WorkspaceEntityType.BATCH))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.POS, WorkspaceEntityType.INVOICE))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.POS, WorkspaceEntityType.SALE_RETURN))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.PURCHASING, WorkspaceEntityType.PURCHASE_ORDER))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.PURCHASING, WorkspaceEntityType.GOODS_RECEIPT))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.PURCHASING, WorkspaceEntityType.SUPPLIER))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.PRESCRIPTIONS, WorkspaceEntityType.PRESCRIPTION))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.FINANCE, WorkspaceEntityType.EXPENSE))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.STAFF_SHIFTS, WorkspaceEntityType.SHIFT))
        assertTrue(isEntityTypeCompatibleWithModule(WorkspaceModule.DIGITAL_OFFICE, WorkspaceEntityType.OFFICE_NOTE))

        // Genuine conflicts
        assertFalse(isEntityTypeCompatibleWithModule(WorkspaceModule.POS, WorkspaceEntityType.BATCH))
        assertFalse(isEntityTypeCompatibleWithModule(WorkspaceModule.PURCHASING, WorkspaceEntityType.PRESCRIPTION))
        assertFalse(isEntityTypeCompatibleWithModule(WorkspaceModule.MEDICINES, WorkspaceEntityType.SUPPLIER))
        assertFalse(isEntityTypeCompatibleWithModule(WorkspaceModule.ADMIN, WorkspaceEntityType.BATCH))
        assertFalse(isEntityTypeCompatibleWithModule(WorkspaceModule.ANALYTICS, WorkspaceEntityType.INVOICE))

        val conflict = resolveEntityNavigation(
            state = state,
            currentModule = WorkspaceModule.ADMIN,
            target = WorkspaceModule.POS,
            entityId = "bat_03",
            entityType = WorkspaceEntityType.BATCH,
            isAlert = true
        )
        assertTrue(conflict is EntityNavigationResolution.OpenModuleWithMessage)
        val msg = (conflict as EntityNavigationResolution.OpenModuleWithMessage).messageAr
        assertTrue(msg.contains("bat_03"))
        assertTrue(msg.contains("غير متوافق"))
        assertTrue(msg.contains(WorkspaceModule.POS.shortTitleAr))
    }

    @Test
    fun `valid navRequest clears stale error banner but preserves unrelated success banner`() {
        val (_, retId) = createLiveGrnAndReturn()
        val state = app.appContainer.simulationStore.state.value
        val ret = state.saleReturns.first { it.id == retId }
        val med = state.medicines.first { SimulationSelectors.sellableStockFor(state, it.id) > 0 }
        var activeRequest by mutableStateOf<WorkspaceNavRequest?>(
            WorkspaceNavRequest(
                requestId = 1001L,
                module = WorkspaceModule.POS,
                entityId = "ret_missing_404",
                entityType = WorkspaceEntityType.SALE_RETURN,
                sourceModule = WorkspaceModule.ADMIN
            )
        )

        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = false,
                motionPreference = MotionPreference.REDUCED
            ) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { app.appContainer.simulationStore.dispatch(it) },
                    navRequest = activeRequest,
                    onConsumeNavRequest = { id ->
                        if (activeRequest?.requestId == id) activeRequest = null
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Stale error banner appears after missing return
        composeRule.onNode(
            hasText("ret_missing_404", substring = true) and hasAnyAncestor(hasTestTag("pos_feedback_banner"))
        ).assertIsDisplayed()

        // 2. Valid SALE_RETURN navRequest clears stale error banner and opens exact detail sheet
        composeRule.runOnIdle {
            activeRequest = WorkspaceNavRequest(
                requestId = 1002L,
                module = WorkspaceModule.POS,
                entityId = ret.id,
                entityType = WorkspaceEntityType.SALE_RETURN,
                sourceModule = WorkspaceModule.ADMIN
            )
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("pos_feedback_banner").assertCountEquals(0)
        composeRule.onNodeWithTag("pos_return_detail_sheet").assertIsDisplayed()
        composeRule.onNode(
            hasText(ret.returnNumber, substring = true) and hasAnyAncestor(hasTestTag("pos_return_detail_sheet"))
        ).assertIsDisplayed()

        // Dismiss sheet, trigger an accepted simulation action (non-error banner), then open valid invoice
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_tab_sell").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_add_${med.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_feedback_banner").assertIsDisplayed()

        val validInvoice = state.invoices.first()
        composeRule.runOnIdle {
            activeRequest = WorkspaceNavRequest(
                requestId = 1003L,
                module = WorkspaceModule.POS,
                entityId = validInvoice.id,
                entityType = WorkspaceEntityType.INVOICE,
                sourceModule = WorkspaceModule.ADMIN
            )
        }
        composeRule.waitForIdle()
        // Unrelated success message from AddToCart must remain visible
        composeRule.onNodeWithTag("pos_feedback_banner").assertIsDisplayed()
    }

    @Test
    fun `showReplacingSnackbar dismisses previous snackbar immediately without overlap`() {
        lateinit var snackbarHostState: SnackbarHostState
        lateinit var scope: CoroutineScope

        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = false,
                motionPreference = MotionPreference.REDUCED
            ) {
                snackbarHostState = remember { SnackbarHostState() }
                scope = rememberCoroutineScope()
                SnackbarHost(hostState = snackbarHostState)
            }
        }
        composeRule.waitForIdle()

        composeRule.runOnIdle {
            scope.launch { showReplacingSnackbar(snackbarHostState, "رسالة خطأ أولى") }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("رسالة خطأ أولى").assertIsDisplayed()

        composeRule.runOnIdle {
            scope.launch { showReplacingSnackbar(snackbarHostState, "رسالة بديلة ثانية") }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("رسالة بديلة ثانية").assertIsDisplayed()
        composeRule.onAllNodes(hasText("رسالة خطأ أولى")).assertCountEquals(0)
    }

    @Test
    fun `valid navRequest clears stale error banner in MedicinesWorkspaceScreen`() {
        val state = app.appContainer.simulationStore.state.value
        val validMed = state.medicines.first()
        var activeRequest by mutableStateOf<WorkspaceNavRequest?>(
            WorkspaceNavRequest(
                requestId = 2001L,
                module = WorkspaceModule.MEDICINES,
                entityId = "med_missing_404",
                entityType = WorkspaceEntityType.MEDICINE,
                sourceModule = WorkspaceModule.ADMIN
            )
        )

        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = false,
                motionPreference = MotionPreference.REDUCED
            ) {
                MedicinesWorkspaceScreen(
                    state = state,
                    onDispatch = { app.appContainer.simulationStore.dispatch(it) },
                    onOpenInventory = {},
                    onQuickAddToPos = {},
                    navRequest = activeRequest,
                    onConsumeNavRequest = { id ->
                        if (activeRequest?.requestId == id) activeRequest = null
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("med_feedback_banner").assertIsDisplayed()

        composeRule.runOnIdle {
            activeRequest = WorkspaceNavRequest(
                requestId = 2002L,
                module = WorkspaceModule.MEDICINES,
                entityId = validMed.id,
                entityType = WorkspaceEntityType.MEDICINE,
                sourceModule = WorkspaceModule.ADMIN
            )
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("med_feedback_banner").assertCountEquals(0)
    }
}
