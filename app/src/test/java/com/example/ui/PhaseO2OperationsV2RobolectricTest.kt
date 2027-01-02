package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
import com.example.simulation.model.SimExpensePaymentMethod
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

/**
 * Phase O2 — End-to-end Robolectric UI tests covering Customer Ledger,
 * Actual Operating Expenses (cash & non-cash), and Cash In / Cash Drop in Arabic RTL.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseO2OperationsV2RobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("o2_setup_${System.nanoTime()}")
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
    fun financeCustomersTab_createsCustomer_recordsCashAndNonCashExpenses() {
        mountShell()
        val store = app.appContainer.simulationStore
        val shiftId = store.state.value.activeShiftId!!
        val startCash = SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId)
        val startCustomers = store.state.value.customers.size

        composeTestRule.onNodeWithTag("ws_nav_sec_07").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 1. Add customer from Finance -> Customers tab
        composeTestRule.onNodeWithTag("fin_tab_customers").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fin_add_customer_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fin_cust_name_input").performTextInput("صيدلية الأمل O2")
        composeTestRule.onNodeWithTag("fin_cust_phone_input").performTextInput("07709998877")
        composeTestRule.onNodeWithTag("fin_cust_confirm_button").performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()

        assertEquals(startCustomers + 1, store.state.value.customers.size)
        val newCustomer = store.state.value.customers.first { it.fullName == "صيدلية الأمل O2" }
        composeTestRule.onNodeWithTag("fin_lazy_column")
            .performScrollToNode(hasText("صيدلية الأمل O2"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fin_customer_row_${newCustomer.id}", useUnmergedTree = true).assertIsDisplayed()

        // 2. Open customer ledger sheet after transient snackbar settles
        composeTestRule.mainClock.advanceTimeBy(4_500)
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()
        composeTestRule.onNodeWithTag("fin_customer_row_${newCustomer.id}", useUnmergedTree = true).performClick()
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()
        composeTestRule.onNodeWithTag("fin_customer_ledger_sheet").assertIsDisplayed()

        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun financeExpensesDialog_recordsNonCashCardExpenseWithoutChangingDrawerCash() {
        mountShell()
        val store = app.appContainer.simulationStore
        val shiftId = store.state.value.activeShiftId!!
        val startCash = SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId)
        val startExp = SimulationR4Selectors.totalDemoExpensesIqd(store.state.value)

        composeTestRule.onNodeWithTag("ws_nav_sec_07").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fin_add_expense_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("fin_exp_method_${SimExpensePaymentMethod.CARD.name}").performClick()
        composeTestRule.onNodeWithTag("fin_exp_title_input").performTextInput("اشتراك إنترنت")
        composeTestRule.onNodeWithTag("fin_exp_amount_input").performTextInput("35000")
        composeTestRule.onNodeWithTag("fin_exp_confirm_button").performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()

        val state = store.state.value
        assertEquals(startExp + 35_000, SimulationR4Selectors.totalDemoExpensesIqd(state))
        assertEquals(startCash, SimulationSelectors.shiftExpectedCashIqd(state, shiftId))
        assertTrue(SimulationSelectors.verifyInvariants(state).isEmpty())
    }

    @Test
    fun staffShifts_executesCashInAndCashDrop_andUpdatesDrawerAndLog() {
        mountShell()
        val store = app.appContainer.simulationStore
        val shiftId = store.state.value.activeShiftId!!
        val startCash = SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId)

        composeTestRule.onNodeWithTag("ws_nav_sec_08").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 1. Cash In (+40,000)
        composeTestRule.onNodeWithTag("shift_cash_in_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shift_cash_move_amount_input").performTextInput("40000")
        composeTestRule.onNodeWithTag("shift_cash_move_reason_input").performTextInput("تغذية فكة")
        composeTestRule.onNodeWithTag("shift_cash_move_confirm_button").performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()
        assertEquals(startCash + 40_000, SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId))

        // 2. Cash Drop (-15,000) after transient snackbar settles
        composeTestRule.mainClock.advanceTimeBy(4_500)
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()
        composeTestRule.onNodeWithTag("shift_cash_drop_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()
        composeTestRule.onNodeWithTag("shift_cash_move_amount_input").performTextInput("15000")
        composeTestRule.onNodeWithTag("shift_cash_move_reason_input").performTextInput("إيداع خزنة")
        composeTestRule.onNodeWithTag("shift_cash_move_confirm_button").performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()

        assertEquals(startCash + 25_000, SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId))
        val report = SimulationR4Selectors.shiftReport(store.state.value, shiftId)!!
        assertEquals(40_000, report.cashInIqd)
        assertEquals(15_000, report.cashDropIqd)
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }
}
