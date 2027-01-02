package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimPrescriptionStatus
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
class PhaseR4ModulesIntegrationRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("r4_setup_${System.nanoTime()}")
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
    fun `approved prescription loads into POS cart and dispenses linked to invoice`() {
        mountShell()
        val stockBeforeMed07 = SimulationSelectors.sellableStockFor(app.appContainer.simulationStore.state.value, "med_07")

        composeTestRule.onNodeWithTag("ws_nav_sec_06").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_06").assertIsDisplayed()

        // Select approved prescription rx_503 from list (substring matches compact side-by-side master row)
        composeTestRule.onNodeWithTag("rx_lazy_column")
            .performScrollToNode(hasText("RX-2026-503", substring = true))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("RX-2026-503", substring = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Send approved prescription to POS (navigates to Module 04)
        composeTestRule.onNodeWithTag("rx_send_to_pos_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()

        composeTestRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_linked_rx_banner").assertIsDisplayed()

        // Proceed to CHECKOUT and complete cash sale inside split POS panel
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()

        val state = app.appContainer.simulationStore.state.value
        val rx = state.prescriptions.first { it.id == "rx_503" }
        assertEquals(SimPrescriptionStatus.DISPENSED, rx.status)
        assertTrue(rx.linkedInvoiceId != null)
        assertEquals(stockBeforeMed07 - 1, SimulationSelectors.sellableStockFor(state, "med_07"))
        assertTrue(SimulationSelectors.verifyInvariants(state).isEmpty())
    }

    @Test
    fun `finance module records isolated demo expense and renders ledger and reports tabs`() {
        mountShell()
        val startExpenses = SimulationR4Selectors.totalDemoExpensesIqd(app.appContainer.simulationStore.state.value)
        val startEntries = app.appContainer.simulationStore.state.value.financialEntries.size

        val startShiftId = app.appContainer.simulationStore.state.value.activeShiftId!!
        val startShiftCash = SimulationSelectors.shiftExpectedCashIqd(app.appContainer.simulationStore.state.value, startShiftId)

        composeTestRule.onNodeWithTag("ws_nav_sec_07").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_07").assertIsDisplayed()

        // Open operating expense dialog from overview (defaults to CASH actual expense in O2)
        composeTestRule.onNodeWithTag("fin_add_expense_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fin_exp_title_input").performTextInput("صيانة طابعة الفواتير")
        composeTestRule.onNodeWithTag("fin_exp_amount_input").performTextInput("20000")
        composeTestRule.onNodeWithTag("fin_exp_confirm_button").performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()

        val state = app.appContainer.simulationStore.state.value
        assertEquals(startExpenses + 20_000, SimulationR4Selectors.totalDemoExpensesIqd(state))
        assertEquals(startEntries + 1, state.financialEntries.size)
        assertEquals(startShiftCash - 20_000, SimulationSelectors.shiftExpectedCashIqd(state, startShiftId))

        // Check Ledger & Reports tabs
        composeTestRule.onNodeWithTag("fin_tab_ledger").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fin_ledger_search").assertIsDisplayed()

        composeTestRule.onNodeWithTag("fin_tab_reports").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fin_lazy_column")
            .performScrollToNode(hasText("ذمم الموردين (AP) وذمم العملاء (AR)"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fin_pay_sup_sup_03").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `staff and shifts module performs blind cash count close and displays report preview`() {
        mountShell()
        val shiftId = app.appContainer.simulationStore.state.value.activeShiftId!!
        val expected = SimulationSelectors.shiftExpectedCashIqd(app.appContainer.simulationStore.state.value, shiftId)

        composeTestRule.onNodeWithTag("ws_nav_sec_08").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_08").assertIsDisplayed()

        // Open blind count dialog and close with +10,000 overage
        composeTestRule.onNodeWithTag("shift_close_blind_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shift_blind_counted_input").performTextInput((expected + 10_000).toString())
        composeTestRule.onNodeWithTag("shift_blind_confirm_button").performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()
        composeTestRule.mainClock.advanceTimeBy(600L)

        val state = app.appContainer.simulationStore.state.value
        assertNull(state.activeShiftId)
        val closed = state.shifts.first { it.id == shiftId }
        assertEquals(10_000, closed.varianceIqd)
        assertTrue(state.customAlerts.any { it.id == "alt_shift_$shiftId" })
        composeTestRule.onNodeWithTag("shift_report_preview_sheet").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w412dp-h915dp-mdpi")
    fun `compact phone drawer opens prescriptions services tab cleanly`() {
        mountShell()
        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_06").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("workspace_module_sec_06").assertIsDisplayed()
        composeTestRule.onNodeWithTag("rx_tab_services").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("الخدمات الصيدلانية في التصور المستقبلي").assertIsDisplayed()
    }
}
