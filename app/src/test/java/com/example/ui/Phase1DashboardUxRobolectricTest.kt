package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.ui.dashboard.WorkspaceDashboardScreen
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class Phase1DashboardUxRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("p1_dash_setup_${System.nanoTime()}")
    }

    @Test
    fun `dash alerts appear above hero on 1024dp, prioritize critical alert, expand and support review`() {
        val store = app.appContainer.simulationStore
        val initialAlerts = SimulationSelectors.activeAlerts(store.state.value)
        assertTrue("Expected multiple initial alerts", initialAlerts.size >= 2)
        val criticalAlert = initialAlerts.first { it.id == "alt_quarantined" }

        var openedTargetRef: String? = null

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                WorkspaceDashboardScreen(
                    state = state,
                    onOpenModule = {},
                    onReviewAlert = { id ->
                        store.dispatch(SimulationAction.ReviewAlert("p1_rev_$id", id))
                    },
                    onOpenAlertTarget = { _, ref -> openedTargetRef = ref }
                )
            }
        }
        composeTestRule.waitForIdle()

        val alertsBounds = composeTestRule.onNodeWithTag("dash_alerts").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val heroBounds = composeTestRule.onNodeWithTag("dash_hero_card").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected dash_alerts (${alertsBounds.bottom}) to render above dash_hero_card (${heroBounds.top})",
            alertsBounds.bottom <= heroBounds.top + 1f
        )

        // Critical alert must be surfaced first when collapsed
        composeTestRule.onNodeWithTag("dash_alert_review_${criticalAlert.id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_alert_open_${criticalAlert.id}").assertIsDisplayed()

        // Touch target check (>= 48.dp)
        val minPx = with(composeTestRule.density) { 48.dp.toPx() }
        val toggleHeight = composeTestRule.onNodeWithTag("dash_alerts_toggle").assertIsDisplayed().fetchSemanticsNode().boundsInRoot.height
        val reviewHeight = composeTestRule.onNodeWithTag("dash_alert_review_${criticalAlert.id}").fetchSemanticsNode().boundsInRoot.height
        val openHeight = composeTestRule.onNodeWithTag("dash_alert_open_${criticalAlert.id}").fetchSemanticsNode().boundsInRoot.height
        assertTrue("dash_alerts_toggle height $toggleHeight must be >= 48dp", toggleHeight >= minPx - 1f)
        assertTrue("review button height $reviewHeight must be >= 48dp", reviewHeight >= minPx - 1f)
        assertTrue("open button height $openHeight must be >= 48dp", openHeight >= minPx - 1f)

        // Expand shows remaining alerts
        composeTestRule.onNodeWithTag("dash_alerts_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dash_alert_open_alt_near_expiry").assertIsDisplayed()

        // Open action forwards reference ID
        composeTestRule.onNodeWithTag("dash_alert_open_${criticalAlert.id}").performClick()
        composeTestRule.waitForIdle()
        assertEquals(criticalAlert.referenceId, openedTargetRef)

        // Review action decrements active alert count
        composeTestRule.onNodeWithTag("dash_alert_review_${criticalAlert.id}").performClick()
        composeTestRule.waitForIdle()
        assertTrue(SimulationSelectors.activeAlerts(store.state.value).none { it.id == criticalAlert.id })
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `compact 360dp keeps dash alerts above hero and hero kpis visible above the fold`() {
        val store = app.appContainer.simulationStore
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.LIGHT,
                    onSelectTheme = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val alertsBounds = composeTestRule.onNodeWithTag("dash_alerts").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val heroBounds = composeTestRule.onNodeWithTag("dash_hero_card").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected dash_alerts (${alertsBounds.bottom}) above dash_hero_card (${heroBounds.top}) on 360dp",
            alertsBounds.bottom <= heroBounds.top + 1f
        )
        composeTestRule.onNodeWithTag("dash_kpi_sales").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_kpi_shift_cash").assertIsDisplayed()

        // On compact phone, top bar shift chip is hidden so admin header keeps shift badge
        val activeShift = store.state.value.shifts.first { it.id == store.state.value.activeShiftId }
        composeTestRule.onNode(
            hasText(activeShift.shiftCode, substring = true) and
                hasAnyAncestor(hasTestTag("admin_pinned_page_header"))
        ).assertIsDisplayed()
    }

    @Test
    fun `expanded 1024dp shows single top bar shift chip without duplicating shift badge in admin header`() {
        val store = app.appContainer.simulationStore
        val activeShift = store.state.value.shifts.first { it.id == store.state.value.activeShiftId }

        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.LIGHT,
                    onSelectTheme = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Shift chip is visible in top bar
        composeTestRule.onNodeWithTag("ws_topbar_shift_chip")
            .assertIsDisplayed()
            .assertTextContains(activeShift.labelAr, substring = true)

        // Admin pinned header must NOT duplicate the shift badge when top bar chip is shown
        val dupInAdminHeader = composeTestRule.onAllNodes(
            hasText(activeShift.shiftCode, substring = true) and
                hasAnyAncestor(hasTestTag("admin_pinned_page_header"))
        ).fetchSemanticsNodes()
        assertTrue("Shift badge must not be duplicated in admin_pinned_page_header on 1024dp", dupInAdminHeader.isEmpty())

        // Close active shift -> top bar shift chip updates to closed shift message
        val expected = SimulationSelectors.shiftExpectedCashIqd(store.state.value, activeShift.id)
        store.dispatch(SimulationAction.CloseActiveShift("p1_close_shift", expected, "إغلاق اختباري"))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ws_topbar_shift_chip")
            .assertIsDisplayed()
            .assertTextContains("لا توجد وردية مفتوحة", substring = true)

        val closedDupInAdminHeader = composeTestRule.onAllNodes(
            hasText("لا توجد وردية مفتوحة", substring = true) and
                hasAnyAncestor(hasTestTag("admin_pinned_page_header"))
        ).fetchSemanticsNodes()
        assertTrue("Closed shift label must not duplicate in admin_pinned_page_header on 1024dp", closedDupInAdminHeader.isEmpty())

        // Scroll to sales trend panel and verify it uses 'اليوم الحي' badge instead of repeating hero IQD value
        val liveTodayFormatted = SimulationCalculators.formatIqd(
            SimulationSelectors.analyticsSummary(store.state.value).liveTodayNetSalesIqd
        )
        composeTestRule.onNodeWithTag("workspace_dashboard")
            .performScrollToNode(hasTestTag("dashboard_sales_trend_chart"))
        composeTestRule.waitForIdle()
        assertTrue(
            "Expected 'اليوم الحي' label in sales trend panel",
            composeTestRule.onAllNodesWithText("اليوم الحي", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        val liveTodayNodes = composeTestRule.onAllNodesWithText(liveTodayFormatted, substring = true)
            .fetchSemanticsNodes()
        assertTrue(
            "Expected liveTodayNetSalesIqd ($liveTodayFormatted) not to be duplicated in SalesTrendPanel header, found ${liveTodayNodes.size} nodes",
            liveTodayNodes.size <= 1
        )
    }
}
