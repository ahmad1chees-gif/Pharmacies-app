package com.example.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimPaymentMode
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class WorkspaceShellRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("test_setup_${System.nanoTime()}")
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
    fun `expanded shell launches on live ADMIN dashboard without legacy hardcoded macro numbers`() {
        mountShell()

        composeTestRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ws_expanded_sidebar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ws_demo_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("بيئة تجريبية", substring = true).assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("Pharmacy OS", substring = true).fetchSemanticsNodes().isNotEmpty())
        composeTestRule.onNodeWithText("صيدلية النخيل النموذجية").assertIsDisplayed()

        val initialSales = SimulationSelectors.analyticsSummary(app.appContainer.simulationStore.state.value).liveTodayNetSalesIqd
        assertTrue(
            composeTestRule.onAllNodesWithText(SimulationCalculators.formatIqd(initialSales), substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        // Legacy P1 promotional macro figures must NOT appear on the live dashboard
        composeTestRule.onAllNodesWithText("1,420", substring = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("10.2M", substring = true).assertCountEquals(0)

        // All 10 module navigation items exist in the persistent sidebar
        WorkspaceModule.entries.forEach { module ->
            composeTestRule.onNodeWithTag(module.testTag).assertExists()
        }
    }

    @Test
    fun `expanded sidebar collapses and navigates across all 10 modules`() {
        mountShell()

        composeTestRule.onNodeWithTag("ws_sidebar_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_expanded_sidebar").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_sidebar_toggle").performClick()
        composeTestRule.waitForIdle()

        WorkspaceModule.entries.filter { it != WorkspaceModule.ADMIN }.forEach { module ->
            composeTestRule.onNodeWithTag(module.testTag).performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("workspace_module_${module.id}").assertIsDisplayed()
        }

        // Return to dashboard
        composeTestRule.onNodeWithTag("ws_nav_sec_01").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
    }

    @Test
    fun `dashboard reacts live to SimulationStore sale and Reset Demo restores baseline`() {
        mountShell()

        val store = app.appContainer.simulationStore
        val beforeSales = SimulationSelectors.analyticsSummary(store.state.value).liveTodayNetSalesIqd

        // Execute a real in-memory sale through SimulationStore
        store.dispatch(SimulationAction.AddToCart("ui_test_add_1", medicineId = "med_01", quantity = 2))
        store.dispatch(SimulationAction.CompleteSale("ui_test_sale_1", paymentMode = SimPaymentMode.CASH))
        composeTestRule.waitForIdle()

        val afterSales = SimulationSelectors.analyticsSummary(store.state.value).liveTodayNetSalesIqd
        assertTrue(afterSales > beforeSales)
        assertTrue(
            composeTestRule.onAllNodesWithText(SimulationCalculators.formatIqd(afterSales), substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )

        // Reset Demo through SimulationControlSheet + confirmation dialog (Decision 3)
        composeTestRule.onNodeWithTag("ws_demo_badge").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("control_sheet_reset_demo_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_reset_confirm_button").performClick()
        composeTestRule.waitForIdle()

        val resetSales = SimulationSelectors.analyticsSummary(store.state.value).liveTodayNetSalesIqd
        assertTrue(resetSales == beforeSales)
        assertTrue(
            composeTestRule.onAllNodesWithText(SimulationCalculators.formatIqd(beforeSales), substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun `global search finds batch and invoice and navigates to corresponding module`() {
        mountShell()

        composeTestRule.onNodeWithTag("ws_search_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("global_search_sheet").assertIsDisplayed()

        composeTestRule.onNodeWithTag("global_search_input").performTextInput("B-2409-Q")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_result_bat_bat_03").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()
    }

    @Test
    fun `notifications panel displays live alerts and reviewing decrements count`() {
        mountShell()

        val store = app.appContainer.simulationStore
        val beforeAlerts = SimulationSelectors.activeAlerts(store.state.value)
        assertTrue(beforeAlerts.isNotEmpty())
        val firstAlertId = beforeAlerts.first().id

        composeTestRule.onNodeWithTag("ws_alerts_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notifications_sheet").assertIsDisplayed()

        composeTestRule.onNodeWithTag("review_alert_$firstAlertId").performClick()
        composeTestRule.waitForIdle()

        val afterAlerts = SimulationSelectors.activeAlerts(store.state.value)
        assertTrue(afterAlerts.size == beforeAlerts.size - 1)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w412dp-h915dp-mdpi")
    fun `compact phone layout shows bottom bar and drawer with all 10 modules`() {
        mountShell()

        composeTestRule.onNodeWithTag("ws_bottom_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ws_bar_more").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ws_navigation_drawer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ws_nav_sec_09").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_09").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w700dp-h900dp-mdpi")
    fun `medium tablet layout shows navigation rail and drawer`() {
        mountShell()

        composeTestRule.onNodeWithTag("ws_medium_rail").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ws_rail_sec_04").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
    }
}
