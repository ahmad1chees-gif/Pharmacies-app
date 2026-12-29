package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.model.SimAlertSeverity
import com.example.simulation.model.SimShiftStatus
import com.example.ui.modules.admin.AdminWorkspaceScreen
import com.example.ui.modules.digitaloffice.DigitalOfficeWorkspaceScreen
import com.example.ui.modules.finance.FinanceWorkspaceScreen
import com.example.ui.modules.finance.formatSimulationReference
import com.example.ui.modules.staffshifts.StaffShiftsWorkspaceScreen
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest
import com.example.ui.shell.WorkspaceShell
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
class Phase5FinalPolishRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("phase5_polish_${System.nanoTime()}")
    }

    @Test
    fun `p1_1 formatSimulationReference resolves document numbers and hides raw internal ids`() {
        val state = app.appContainer.simulationStore.state.value
        val firstInvoice = state.invoices.first()
        val firstPo = state.purchaseOrders.first()
        val firstShift = state.shifts.first()
        val firstExpense = state.demoExpenses.first()

        assertEquals("رصيد افتتاحي", formatSimulationReference(state, "SEED"))
        assertEquals("—", formatSimulationReference(state, ""))
        assertEquals(firstInvoice.invoiceNumber, formatSimulationReference(state, firstInvoice.id))
        assertEquals(firstPo.poNumber, formatSimulationReference(state, firstPo.id))
        assertEquals(firstShift.shiftCode, formatSimulationReference(state, firstShift.id))
        assertEquals(firstExpense.expenseNumber, formatSimulationReference(state, firstExpense.id))
        assertEquals("SH-2026-99", formatSimulationReference(state, "SH-2026-99"))
        assertEquals("مرجع داخلي", formatSimulationReference(state, "inv_missing_999"))
        assertEquals("مرجع داخلي", formatSimulationReference(state, "ui_fin_123456"))
        assertEquals("مرجع داخلي", formatSimulationReference(state, "fin_999"))
    }

    @Test
    fun `p1_1 finance ledger and preview sheet hide raw event and fin ids`() {
        val store = app.appContainer.simulationStore
        val state = store.state.value
        val invoiceEntry = state.financialEntries.first { it.referenceId.startsWith("po_") || it.referenceId.startsWith("inv_") }
        val expectedHumanRef = formatSimulationReference(state, invoiceEntry.referenceId)

        composeTestRule.setContent {
            val s by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                FinanceWorkspaceScreen(
                    state = s,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("fin_tab_ledger").performClick()
        composeTestRule.waitForIdle()

        assertTrue(
            composeTestRule.onAllNodesWithText(invoiceEntry.id.uppercase(), substring = false)
                .fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodesWithText(invoiceEntry.eventId, substring = false)
                .fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodesWithText(expectedHumanRef, substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )

        composeTestRule.onAllNodesWithText(expectedHumanRef, substring = true)[0].performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("fin_entry_preview_sheet").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText("معرّف الحدث", substring = true)
                .fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodesWithText(invoiceEntry.eventId, substring = false)
                .fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodesWithText(invoiceEntry.id.uppercase(), substring = false)
                .fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun `p1_1 digital office activity tab groups by category with honest banner and no raw ids`() {
        val store = app.appContainer.simulationStore

        composeTestRule.setContent {
            val s by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                DigitalOfficeWorkspaceScreen(
                    state = s,
                    onDispatch = { store.dispatch(it) },
                    onOpenModule = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("office_tab_activity").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("office_activity_grouping_note").assertIsDisplayed()
        composeTestRule.onNodeWithText("حركة مخزون", substring = false).assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText("SEED", substring = false)
                .fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun `p1_2 finance navRequest opens expenses tab shows origin bar consumes once and returns`() {
        val store = app.appContainer.simulationStore
        val firstExpense = store.state.value.demoExpenses.first()
        var pendingRequest by mutableStateOf<WorkspaceNavRequest?>(
            WorkspaceNavRequest(
                requestId = 101L,
                module = WorkspaceModule.FINANCE,
                entityType = WorkspaceEntityType.EXPENSE,
                entityId = firstExpense.id,
                sourceModule = WorkspaceModule.DIGITAL_OFFICE
            )
        )
        var consumedId: Long? = null
        var returnedTo: WorkspaceModule? = null

        composeTestRule.setContent {
            val s by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                FinanceWorkspaceScreen(
                    state = s,
                    onDispatch = { store.dispatch(it) },
                    navRequest = pendingRequest,
                    onConsumeNavRequest = { id ->
                        consumedId = id
                        pendingRequest = null
                    },
                    onReturnToModule = { returnedTo = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(101L, consumedId)
        composeTestRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fin_expenses_tab_add").assertIsDisplayed()

        // Switching tabs after consumption must not snap back to EXPENSES
        composeTestRule.onNodeWithTag("fin_tab_overview").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fin_disclaimer_banner").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ctx_return_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(WorkspaceModule.DIGITAL_OFFICE, returnedTo)
    }

    @Test
    fun `p1_2 staff shifts navRequest routes closed shift to history report and returns`() {
        val store = app.appContainer.simulationStore
        val closedShift = store.state.value.shifts.first { it.status == SimShiftStatus.CLOSED }
        var pendingRequest by mutableStateOf<WorkspaceNavRequest?>(
            WorkspaceNavRequest(
                requestId = 202L,
                module = WorkspaceModule.STAFF_SHIFTS,
                entityType = WorkspaceEntityType.SHIFT,
                entityId = closedShift.id,
                sourceModule = WorkspaceModule.DIGITAL_OFFICE
            )
        )
        var consumedId: Long? = null
        var returnedTo: WorkspaceModule? = null

        composeTestRule.setContent {
            val s by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                StaffShiftsWorkspaceScreen(
                    state = s,
                    onDispatch = { store.dispatch(it) },
                    navRequest = pendingRequest,
                    onConsumeNavRequest = { id ->
                        consumedId = id
                        pendingRequest = null
                    },
                    onReturnToModule = { returnedTo = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(202L, consumedId)
        composeTestRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText(closedShift.shiftCode, substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        composeTestRule.onNodeWithTag("ctx_return_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(WorkspaceModule.DIGITAL_OFFICE, returnedTo)
    }

    @Test
    fun `p1_3 notifications sheet and admin shift alerts sort critical before warning before info`() {
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.LIGHT,
                    onSelectTheme = {},
                    motionPreference = MotionPreference.REDUCED
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ws_alerts_button").performClick()
        composeTestRule.waitForIdle()

        val sheetNode = composeTestRule.onNodeWithTag("notifications_sheet").assertIsDisplayed()
        val quarantinedBounds = composeTestRule.onNodeWithTag("alert_item_alt_quarantined").getUnclippedBoundsInRoot()
        val nearExpiryBounds = composeTestRule.onNodeWithTag("alert_item_alt_near_expiry").getUnclippedBoundsInRoot()
        val openPoBounds = composeTestRule.onNodeWithTag("alert_item_alt_open_po").getUnclippedBoundsInRoot()

        assertTrue("CRITICAL quarantined alert must appear above WARNING near-expiry", quarantinedBounds.top < nearExpiryBounds.top)
        assertTrue("WARNING near-expiry alert must appear above INFO open PO", nearExpiryBounds.top < openPoBounds.top)
        assertTrue(sheetNode.fetchSemanticsNode().children.isNotEmpty())
    }

    @Test
    fun `p1_3 admin shift alerts table orders severities descending`() {
        val store = app.appContainer.simulationStore

        composeTestRule.setContent {
            val s by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                AdminWorkspaceScreen(
                    state = s,
                    onOpenModule = {},
                    onReviewAlert = {},
                    onUnreviewAlert = {},
                    onRequestResetDemo = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_tab_shift_alerts").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_shift_alerts_panel").assertIsDisplayed()

        // Confirm alert rows exist and CRITICAL appears before INFO
        val alerts = com.example.simulation.engine.SimulationSelectors.activeAlerts(store.state.value)
        val critical = alerts.first { it.severity == SimAlertSeverity.CRITICAL }
        val info = alerts.first { it.severity == SimAlertSeverity.INFO }
        val critTop = composeTestRule.onAllNodesWithText(critical.title, substring = false)[0].getUnclippedBoundsInRoot().top
        val infoTop = composeTestRule.onAllNodesWithText(info.title, substring = false)[0].getUnclippedBoundsInRoot().top
        assertTrue("CRITICAL alert must precede INFO alert in Admin Shift & Alerts", critTop < infoTop)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-mdpi")
    fun `p1_4 narrow 360dp with fontScale 1_3 stacks finance quick actions and wraps admin chips cleanly`() {
        val store = app.appContainer.simulationStore

        composeTestRule.setContent {
            val s by store.state.collectAsState()
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)) {
                PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                    Box(modifier = Modifier.width(360.dp)) {
                        FinanceWorkspaceScreen(
                            state = s,
                            onDispatch = { store.dispatch(it) }
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("fin_lazy_column")
            .performScrollToNode(hasTestTag("fin_collect_ar_button"))
        composeTestRule.onNodeWithTag("fin_lazy_column")
            .performScrollToNode(hasTestTag("fin_add_expense_button"))

        val collectBounds = composeTestRule.onNodeWithTag("fin_collect_ar_button").getUnclippedBoundsInRoot()
        val expenseBounds = composeTestRule.onNodeWithTag("fin_add_expense_button").getUnclippedBoundsInRoot()

        assertTrue(
            "Below 360dp inner width, quick action buttons should stack vertically instead of crowding one row",
            expenseBounds.top >= collectBounds.bottom - 1.dp
        )
        assertTrue(collectBounds.width >= 200.dp)
        assertTrue(expenseBounds.width >= 200.dp)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-mdpi")
    fun `p1_4 admin profile detail rows and roles chips render cleanly at 360dp fontScale 1_3`() {
        val store = app.appContainer.simulationStore

        composeTestRule.setContent {
            val s by store.state.collectAsState()
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)) {
                PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                    Box(modifier = Modifier.width(360.dp)) {
                        AdminWorkspaceScreen(
                            state = s,
                            onOpenModule = {},
                            onReviewAlert = {},
                            onUnreviewAlert = {},
                            onRequestResetDemo = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_tab_profile").performClick()
        composeTestRule.waitForIdle()
        val profileBounds = composeTestRule.onNodeWithTag("admin_profile_panel").getUnclippedBoundsInRoot()
        assertFalse(profileBounds.width > 361.dp)

        composeTestRule.onNodeWithTag("admin_tab_roles").performClick()
        composeTestRule.waitForIdle()
        val rolesBounds = composeTestRule.onNodeWithTag("admin_roles_panel").getUnclippedBoundsInRoot()
        assertFalse(rolesBounds.width > 361.dp)
        composeTestRule.onNodeWithTag("admin_operating_mode_note").assertIsDisplayed()
    }
}
