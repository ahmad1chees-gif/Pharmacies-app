package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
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
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimPrescriptionStatus
import com.example.ui.modules.admin.AdminWorkspaceScreen
import com.example.ui.modules.digitaloffice.DigitalOfficeWorkspaceScreen
import com.example.ui.modules.prescriptions.PrescriptionsWorkspaceScreen
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase G4.2.3-MIN — Lean Robolectric verification for the approved promotional scope:
 * A. PRESCRIPTIONS search deep link (QUEUE & HISTORY) + missing-record feedback banner
 * B. PRESCRIPTIONS -> POS (SELL tab + ContextualOriginBar + return)
 * C. DIGITAL_OFFICE note deep link (doc_note_${id}) + missing-note banner + sourceEntityId forwarding
 * D. ADMIN alert open buttons forwarding referenceId + sourceModule = ADMIN
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseG423MinRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g423_setup_${System.nanoTime()}")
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

    private fun searchAndOpen(query: String, resultTag: String) {
        composeRule.onNodeWithTag("ws_search_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_input").performTextClearance()
        composeRule.onNodeWithTag("global_search_input").performTextInput(query)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(resultTag).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `search opens prescription detail in QUEUE and HISTORY with origin bar`() {
        val store = app.appContainer.simulationStore
        val queueRx = store.state.value.prescriptions.first {
            it.status != SimPrescriptionStatus.DISPENSED && it.status != SimPrescriptionStatus.REJECTED
        }
        val historyRx = store.state.value.prescriptions.firstOrNull {
            it.status == SimPrescriptionStatus.DISPENSED || it.status == SimPrescriptionStatus.REJECTED
        } ?: run {
            val candidate = store.state.value.prescriptions.last { it.id != queueRx.id }
            store.dispatch(
                SimulationAction.RejectPrescription(
                    eventId = "g423_rej_${System.nanoTime()}",
                    prescriptionId = candidate.id,
                    reason = "اختبار تبويب السجل"
                )
            )
            store.state.value.prescriptions.first { it.id == candidate.id }
        }

        mountShell()

        // QUEUE prescription (disclaimer=0, kpi=1, toolbar=2, masterDetail=3)
        searchAndOpen(queueRx.rxNumber, "search_result_rx_${queueRx.id}")
        composeRule.onNodeWithTag("workspace_module_sec_06").assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("rx_lazy_column").performScrollToIndex(3)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rx_detail_panel").performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText(queueRx.rxNumber, substring = true) and hasAnyAncestor(hasTestTag("rx_detail_panel"))
        ).assertIsDisplayed()

        // HISTORY prescription (toolbar=0, masterDetail=1)
        searchAndOpen(historyRx.rxNumber, "search_result_rx_${historyRx.id}")
        composeRule.onNodeWithTag("rx_lazy_column").performScrollToIndex(1)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rx_detail_panel").performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText(historyRx.rxNumber, substring = true) and hasAnyAncestor(hasTestTag("rx_detail_panel"))
        ).assertIsDisplayed()
    }

    @Test
    fun `missing prescription shows rx_feedback_banner and valid request clears stale error`() {
        val state = app.appContainer.simulationStore.state.value
        val validRx = state.prescriptions.first()
        var currentReq by mutableStateOf<WorkspaceNavRequest?>(
            WorkspaceNavRequest(
                requestId = 1L,
                module = WorkspaceModule.PRESCRIPTIONS,
                entityId = "rx_missing_404",
                entityType = WorkspaceEntityType.PRESCRIPTION,
                sourceModule = WorkspaceModule.ADMIN
            )
        )

        composeRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PrescriptionsWorkspaceScreen(
                    state = state,
                    onDispatch = { app.appContainer.simulationStore.dispatch(it) },
                    onOpenPosWithCart = {},
                    navRequest = currentReq,
                    onConsumeNavRequest = { consumedId ->
                        if (currentReq?.requestId == consumedId) currentReq = null
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rx_feedback_banner").assertIsDisplayed()
        composeRule.onNode(
            hasText("تعذّر العثور على الوصفة المطلوبة حالياً.", substring = true) and hasAnyAncestor(hasTestTag("rx_feedback_banner"))
        ).assertIsDisplayed()
        composeRule.onAllNodes(
            hasText("rx_missing_404", substring = true) and hasAnyAncestor(hasTestTag("rx_feedback_banner"))
        ).assertCountEquals(0)

        composeRule.runOnIdle {
            currentReq = WorkspaceNavRequest(
                requestId = 2L,
                module = WorkspaceModule.PRESCRIPTIONS,
                entityId = validRx.id,
                entityType = WorkspaceEntityType.PRESCRIPTION,
                sourceModule = WorkspaceModule.ADMIN
            )
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("rx_feedback_banner").assertCountEquals(0)
        composeRule.onNodeWithTag("rx_detail_panel").assertIsDisplayed()
    }

    @Test
    fun `sending approved prescription to POS opens SELL tab with origin bar and returns cleanly`() {
        val store = app.appContainer.simulationStore
        val approvedRx = store.state.value.prescriptions.firstOrNull {
            it.status == SimPrescriptionStatus.APPROVED
        } ?: run {
            val target = store.state.value.prescriptions.first {
                it.status == SimPrescriptionStatus.NEW || it.status == SimPrescriptionStatus.UNDER_REVIEW
            }
            store.dispatch(
                SimulationAction.ApprovePrescription(
                    eventId = "g423_app_${System.nanoTime()}",
                    prescriptionId = target.id
                )
            )
            store.state.value.prescriptions.first { it.id == target.id }
        }

        mountShell()

        // First put POS on INVOICES tab so we prove tabHint = "SELL" actually switches it back
        composeRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_tab_invoices").performClick()
        composeRule.waitForIdle()

        // Open approved prescription via search and click Send to POS
        searchAndOpen(approvedRx.rxNumber, "search_result_rx_${approvedRx.id}")
        composeRule.onNodeWithTag("rx_lazy_column").performScrollToIndex(3)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rx_detail_panel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("rx_send_to_pos_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        composeRule.onAllNodesWithTag("pos_invoices_section").assertCountEquals(0)
        composeRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("pos_linked_rx_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()
        composeRule.onNode(
            hasText("الوصفات", substring = true) and hasAnyAncestor(hasTestTag("contextual_origin_bar"))
        ).assertIsDisplayed()

        // Return to PRESCRIPTIONS
        composeRule.onNodeWithTag("ctx_return_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_06").assertIsDisplayed()
    }

    @Test
    fun `missing office note shows office_feedback_banner`() {
        val state = app.appContainer.simulationStore.state.value
        var currentReq by mutableStateOf<WorkspaceNavRequest?>(
            WorkspaceNavRequest(
                requestId = 10L,
                module = WorkspaceModule.DIGITAL_OFFICE,
                entityId = "note_missing_404",
                entityType = WorkspaceEntityType.OFFICE_NOTE,
                sourceModule = WorkspaceModule.ADMIN
            )
        )
        composeRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                DigitalOfficeWorkspaceScreen(
                    state = state,
                    onDispatch = { app.appContainer.simulationStore.dispatch(it) },
                    onOpenModule = {},
                    navRequest = currentReq,
                    onConsumeNavRequest = { if (currentReq?.requestId == it) currentReq = null }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("office_feedback_banner").assertIsDisplayed()
        composeRule.onNode(
            hasText("تعذّر العثور على المذكرة المطلوبة حالياً.", substring = true) and hasAnyAncestor(hasTestTag("office_feedback_banner"))
        ).assertIsDisplayed()
        composeRule.onAllNodes(
            hasText("note_missing_404", substring = true) and hasAnyAncestor(hasTestTag("office_feedback_banner"))
        ).assertCountEquals(0)
    }

    @Test
    fun `digital office opens note from search and forwards sourceEntityId`() {
        val state = app.appContainer.simulationStore.state.value
        val note = state.officeNotes.first()
        val rx = state.prescriptions.first()

        mountShell()
        searchAndOpen(note.noteNumber, "search_result_note_${note.id}")
        composeRule.onNodeWithTag("workspace_module_sec_09").assertIsDisplayed()
        composeRule.onNodeWithTag("office_document_detail_panel").assertIsDisplayed()
        composeRule.onNode(
            hasText(note.noteNumber, substring = true) and hasAnyAncestor(hasTestTag("office_document_detail_panel"))
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()

        // 3. Open linked Prescription document in DIGITAL_OFFICE -> source button opens exact Rx with origin bar
        composeRule.onNodeWithTag("office_back_to_list_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("office_lazy_column").performScrollToIndex(0)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("office_search_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("office_search_input").performTextInput(rx.rxNumber)
        composeRule.waitForIdle()
        composeRule.onNode(
            hasText(rx.rxNumber, substring = true) and
                hasText("وصفة افتراضية", substring = true) and
                hasAnyAncestor(hasTestTag("office_lazy_column"))
        ).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("office_open_source_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_module_sec_06").assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()
        composeRule.onNode(
            hasText("المكتب", substring = true) and hasAnyAncestor(hasTestTag("contextual_origin_bar"))
        ).assertIsDisplayed()
        val rxListIndex = if (
            rx.status == SimPrescriptionStatus.DISPENSED || rx.status == SimPrescriptionStatus.REJECTED
        ) 1 else 3
        composeRule.onNodeWithTag("rx_lazy_column").performScrollToIndex(rxListIndex)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rx_detail_panel").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `admin alert open buttons forward referenceId and sourceModule = ADMIN`() {
        val state = app.appContainer.simulationStore.state.value
        val sortedAlerts = SimulationSelectors.activeAlerts(state).sortedBy {
            when (it.severity) {
                com.example.simulation.model.SimAlertSeverity.CRITICAL -> 0
                com.example.simulation.model.SimAlertSeverity.WARNING -> 1
                com.example.simulation.model.SimAlertSeverity.INFO -> 2
            }
        }
        val firstBatchAlert = sortedAlerts.firstOrNull { it.referenceId.startsWith("bat_") }
        assertNotNull("Expected an active batch alert in seed state", firstBatchAlert)
        assertEquals("First sorted alert should be critical quarantined batch alert", firstBatchAlert, sortedAlerts.first())

        var capturedTarget: WorkspaceModule? = null
        var capturedRefId: String? = null

        composeRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                AdminWorkspaceScreen(
                    state = state,
                    onOpenModule = {},
                    onReviewAlert = {},
                    onUnreviewAlert = {},
                    onRequestResetDemo = {},
                    onOpenAlertTarget = { target, refId ->
                        capturedTarget = target
                        capturedRefId = refId
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Switch to SHIFT_ALERTS tab and click "فتح" on the first (highest-severity) alert
        composeRule.onNodeWithTag("admin_tab_shift_alerts").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("فتح")[0].performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(WorkspaceModule.fromId(firstBatchAlert!!.relatedSectionId), capturedTarget)
        assertEquals(firstBatchAlert.referenceId, capturedRefId)
        assertEquals("bat_03", capturedRefId)
    }
}
