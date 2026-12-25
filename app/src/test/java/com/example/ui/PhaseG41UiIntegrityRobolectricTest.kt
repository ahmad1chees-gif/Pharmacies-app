package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.simulation.action.PrescriptionLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimPrescriptionStatus
import com.example.ui.modules.admin.AdminWorkspaceScreen
import com.example.ui.modules.analytics.AnalyticsWorkspaceScreen
import com.example.ui.modules.digitaloffice.DigitalOfficeWorkspaceScreen
import com.example.ui.modules.finance.FinanceWorkspaceScreen
import com.example.ui.modules.prescriptions.PrescriptionsWorkspaceScreen
import com.example.ui.modules.staffshifts.StaffShiftsWorkspaceScreen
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
class PhaseG41UiIntegrityRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g41_setup_${System.nanoTime()}")
    }

    private fun pressBack() {
        composeTestRule.runOnIdle {
            composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `rx queue excludes dispensed and rejected while history displays only them`() {
        val store = app.appContainer.simulationStore
        // Create one NEW pending prescription and ensure we have a REJECTED and a DISPENSED one
        val createRes = store.dispatch(
            SimulationAction.CreatePrescription(
                eventId = "g41_rx_new_${System.nanoTime()}",
                patientAlias = "مريض اختبار G4.1",
                patientAgeLabel = "35 سنة",
                doctorName = "د. طارق التجريبي",
                clinicName = "عيادة الاختبار",
                lines = listOf(PrescriptionLineRequest("med_01", 1, "قرص يومياً"))
            )
        )
        assertTrue(createRes is SimActionResult.Accepted)
        val newRxId = (createRes as SimActionResult.Accepted).referenceId!!
        val newRxNumber = store.state.value.prescriptions.first { it.id == newRxId }.rxNumber

        // Reject rx_501 (ensure a rejected item exists)
        val rejectTarget = store.state.value.prescriptions.first {
            it.id != newRxId && it.status != SimPrescriptionStatus.DISPENSED && it.status != SimPrescriptionStatus.REJECTED && it.id != "rx_503"
        }
        val rejectRes = store.dispatch(
            SimulationAction.RejectPrescription(
                eventId = "g41_rx_rej_${System.nanoTime()}",
                prescriptionId = rejectTarget.id,
                reason = "اختبار السجل"
            )
        )
        assertTrue(rejectRes is SimActionResult.Accepted)

        // Load approved rx_503 into POS cart and dispense it so a DISPENSED item exists
        val loadRes = store.dispatch(
            SimulationAction.LoadPrescriptionToCart(
                eventId = "g41_rx_load_${System.nanoTime()}",
                prescriptionId = "rx_503"
            )
        )
        assertTrue(loadRes is SimActionResult.Accepted)
        val saleRes = store.dispatch(
            SimulationAction.CompleteSale(
                eventId = "g41_rx_sale_${System.nanoTime()}",
                paymentMode = SimPaymentMode.CASH
            )
        )
        assertTrue(saleRes is SimActionResult.Accepted)
        val dispensedRxNumber = store.state.value.prescriptions.first { it.id == "rx_503" }.rxNumber

        val allRx = store.state.value.prescriptions
        assertTrue(allRx.any { it.status == SimPrescriptionStatus.NEW })
        assertTrue(allRx.any { it.status == SimPrescriptionStatus.REJECTED })
        assertTrue(allRx.any { it.status == SimPrescriptionStatus.DISPENSED })

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                PrescriptionsWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenPosWithCart = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // QUEUE tab: NEW prescription must be visible; REJECTED and DISPENSED must NOT appear
        assertTrue(
            "NEW rx should appear in QUEUE",
            composeTestRule.onAllNodesWithText(newRxNumber, substring = true).fetchSemanticsNodes().isNotEmpty()
        )
        assertEquals(
            "REJECTED rx must NOT appear in QUEUE",
            0,
            composeTestRule.onAllNodesWithText(rejectTarget.rxNumber, substring = true).fetchSemanticsNodes().size
        )
        assertEquals(
            "DISPENSED rx must NOT appear in QUEUE",
            0,
            composeTestRule.onAllNodesWithText(dispensedRxNumber, substring = true).fetchSemanticsNodes().size
        )
        // Disclaimer and KPI grid appear on QUEUE
        composeTestRule.onNodeWithTag("rx_disclaimer_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("rx_kpi_grid").assertIsDisplayed()

        // Switch to HISTORY: REJECTED and DISPENSED appear; NEW must NOT appear; KPI & disclaimer hidden
        composeTestRule.onNodeWithTag("rx_tab_history").performClick()
        composeTestRule.waitForIdle()

        assertTrue(
            "REJECTED rx should appear in HISTORY",
            composeTestRule.onAllNodesWithText(rejectTarget.rxNumber, substring = true).fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "DISPENSED rx should appear in HISTORY",
            composeTestRule.onAllNodesWithText(dispensedRxNumber, substring = true).fetchSemanticsNodes().isNotEmpty()
        )
        assertEquals(
            "NEW rx must NOT appear in HISTORY",
            0,
            composeTestRule.onAllNodesWithText(newRxNumber, substring = true).fetchSemanticsNodes().size
        )
        assertEquals(0, composeTestRule.onAllNodesWithTag("rx_disclaimer_banner").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("rx_kpi_grid").fetchSemanticsNodes().size)

        // Switch to SERVICES: KPI & disclaimer hidden
        composeTestRule.onNodeWithTag("rx_tab_services").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("rx_disclaimer_banner").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("rx_kpi_grid").fetchSemanticsNodes().size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-mdpi")
    fun `finance isolates disclaimer and kpis to overview and handles back press from subtabs`() {
        val store = app.appContainer.simulationStore
        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                FinanceWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        // OVERVIEW shows disclaimer and KPIs
        composeTestRule.onNodeWithTag("fin_disclaimer_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fin_kpi_net_sales").assertIsDisplayed()

        // LEDGER hides disclaimer and KPIs so search toolbar sits directly under tabs
        composeTestRule.onNodeWithTag("fin_tab_ledger").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("fin_disclaimer_banner").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("fin_kpi_net_sales").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("fin_ledger_search").assertIsDisplayed()

        // EXPENSES hides disclaimer and KPIs
        composeTestRule.onNodeWithTag("fin_tab_expenses").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("fin_disclaimer_banner").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("fin_kpi_net_sales").fetchSemanticsNodes().size)

        // Back returns to OVERVIEW
        pressBack()
        composeTestRule.onNodeWithTag("fin_kpi_net_sales").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-mdpi")
    fun `staff shifts isolates boundary banner and kpis to active tab and handles back press`() {
        val store = app.appContainer.simulationStore
        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                StaffShiftsWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("shift_boundary_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shift_kpi_status").assertIsDisplayed()

        composeTestRule.onNodeWithTag("shift_tab_history").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("shift_boundary_banner").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("shift_kpi_status").fetchSemanticsNodes().size)

        // Back from HISTORY returns to ACTIVE
        pressBack()
        composeTestRule.onNodeWithTag("shift_kpi_status").assertIsDisplayed()

        // STAFF tab also hides banner and KPIs
        composeTestRule.onNodeWithTag("shift_tab_staff").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("shift_boundary_banner").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("shift_kpi_status").fetchSemanticsNodes().size)

        // Open staff detail on STAFF tab -> first Back closes detail, second Back returns to ACTIVE
        val firstStaff = store.state.value.staffMembers.first()
        composeTestRule.onNodeWithText(firstStaff.fullName, substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("العودة للدليل").assertIsDisplayed()

        pressBack()
        assertEquals(0, composeTestRule.onAllNodesWithText("العودة للدليل").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("shift_kpi_status").fetchSemanticsNodes().size)

        pressBack()
        composeTestRule.onNodeWithTag("shift_kpi_status").assertIsDisplayed()
    }

    @Test
    fun `digital office isolates status distribution strip to documents tab`() {
        val store = app.appContainer.simulationStore
        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                DigitalOfficeWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenModule = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("office_status_strip").assertIsDisplayed()

        composeTestRule.onNodeWithTag("office_tab_activity").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("office_status_strip").fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("office_tab_notes").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("office_status_strip").fetchSemanticsNodes().size)

        pressBack()
        composeTestRule.onNodeWithTag("office_status_strip").assertIsDisplayed()
    }

    @Test
    fun `analytics back handler returns from subtab to overview`() {
        val store = app.appContainer.simulationStore
        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                AnalyticsWorkspaceScreen(
                    state = state,
                    onOpenModule = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ana_tab_sales").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("analytics_lazy_column").assertIsDisplayed()

        pressBack()
        // Verify we returned to OVERVIEW tab by verifying overview-specific quick action/KPI text
        composeTestRule.onNodeWithTag("ana_tab_overview").assertIsDisplayed()
        assertTrue(
            "Back should return to Analytics OVERVIEW tab",
            composeTestRule.onAllNodesWithText("المؤشرات التنفيذية الحية", substring = true).fetchSemanticsNodes().isNotEmpty() ||
                composeTestRule.onAllNodesWithText("صافي المبيعات", substring = true).fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun `admin pins single PharmaPageHeader above PharmaTabStrip and handles back press`() {
        val store = app.appContainer.simulationStore
        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                AdminWorkspaceScreen(
                    state = state,
                    onOpenModule = {},
                    onReviewAlert = {},
                    onUnreviewAlert = {},
                    onRequestResetDemo = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val headerBounds = composeTestRule.onNodeWithTag("admin_pinned_page_header").fetchSemanticsNode().boundsInRoot
        val tabBounds = composeTestRule.onNodeWithTag("admin_pinned_tab_strip").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "ADMIN header (bottom=${headerBounds.bottom}) must sit above tab strip (top=${tabBounds.top})",
            headerBounds.bottom <= tabBounds.top + 1f
        )
        assertEquals(
            "Pharmacy title must appear exactly once (no duplicate header)",
            1,
            composeTestRule.onAllNodesWithText("صيدلية النخيل النموذجية").fetchSemanticsNodes().size
        )

        // Switch to PROFILE tab -> header remains pinned above tabs
        composeTestRule.onNodeWithTag("admin_tab_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_profile_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_pinned_page_header").assertIsDisplayed()

        // Back returns to DASHBOARD tab
        pressBack()
        ShadowLooper.idleMainLooper()
        composeTestRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
    }

    @Test
    fun `workspace shell opens admin with pinned header and preserves quick actions`() {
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

        composeTestRule.onNodeWithTag("admin_pinned_page_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_pinned_tab_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_quick_pos").assertIsDisplayed()
    }
}
