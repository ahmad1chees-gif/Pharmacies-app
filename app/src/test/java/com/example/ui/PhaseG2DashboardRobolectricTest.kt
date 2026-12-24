package com.example.ui

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.data.showcase.DataStoreShowcasePreferencesRepository
import com.example.designsystem.theme.PharmaTheme
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimDailySalesPoint
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPaymentMode
import com.example.ui.components.PharmaBarTrendChart
import com.example.ui.components.computeBaselineAverageIqd
import com.example.ui.components.resolveChartBarIndex
import com.example.ui.dashboard.WorkspaceDashboardScreen
import com.example.ui.shell.SimulationControlSheet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseG2DashboardRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g2_setup_${System.nanoTime()}")
    }

    @Test
    fun `chart helpers resolve pointer offsets and baseline average accurately`() {
        assertNull(resolveChartBarIndex(10f, 0f, 7))
        assertNull(resolveChartBarIndex(10f, 200f, 0))
        assertEquals(0, resolveChartBarIndex(-5f, 700f, 7))
        assertEquals(0, resolveChartBarIndex(50f, 700f, 7))
        assertEquals(3, resolveChartBarIndex(350f, 700f, 7))
        assertEquals(6, resolveChartBarIndex(999f, 700f, 7))

        val points = listOf(
            SimDailySalesPoint("ي-2", 10_000, isLiveToday = false),
            SimDailySalesPoint("ي-1", 20_000, isLiveToday = false),
            SimDailySalesPoint("اليوم", 50_000, isLiveToday = true)
        )
        assertEquals(15_000, computeBaselineAverageIqd(points))
        assertNull(computeBaselineAverageIqd(listOf(SimDailySalesPoint("اليوم", 12_000, isLiveToday = true))))
    }

    @Test
    fun `interactive bar chart opens tooltip on tap shows variance and dismisses cleanly`() {
        val points = listOf(
            SimDailySalesPoint("السبت", 100_000, isLiveToday = false),
            SimDailySalesPoint("الأحد", 200_000, isLiveToday = false),
            SimDailySalesPoint("اليوم", 250_000, isLiveToday = true)
        )

        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PharmaBarTrendChart(
                    points = points,
                    showBarValues = false,
                    interactive = true
                )
            }
        }
        composeTestRule.waitForIdle()

        // Tooltip hidden initially
        composeTestRule.onAllNodesWithTag("chart_tooltip_card").assertCountEquals(0)

        // Tap historical bar
        composeTestRule.onNodeWithTag("chart_bar_select_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chart_tooltip_card").assertIsDisplayed()
        composeTestRule.onNode(
            hasText(SimulationCalculators.formatIqd(100_000), substring = true) and
                hasAnyAncestor(hasTestTag("chart_tooltip_card"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("مرجعي ثابت", substring = true) and hasAnyAncestor(hasTestTag("chart_tooltip_card"))
        ).assertIsDisplayed()

        // Tap live bar (index 2) — shows exact amount + variance vs baseline avg (150k -> +100 ألف)
        composeTestRule.onNodeWithTag("chart_bar_select_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasText(SimulationCalculators.formatIqd(250_000), substring = true) and
                hasAnyAncestor(hasTestTag("chart_tooltip_card"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("اليوم الحي", substring = true) and hasAnyAncestor(hasTestTag("chart_tooltip_card"))
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("+100 ألف", substring = true) and hasAnyAncestor(hasTestTag("chart_tooltip_card"))
        ).assertIsDisplayed()

        // Dismiss tooltip
        composeTestRule.onNodeWithTag("chart_tooltip_dismiss").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("chart_tooltip_card").assertCountEquals(0)
    }

    @Test
    fun `motion preference persists strictly in datastore across repository instances`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = DataStoreShowcasePreferencesRepository(context)
        repo1.setMotionPreference(MotionPreference.REDUCED)

        val repo2 = DataStoreShowcasePreferencesRepository(context)
        val loaded = repo2.preferences.first()
        assertEquals(MotionPreference.REDUCED, loaded.motionPreference)

        repo2.setMotionPreference(MotionPreference.AUTO)
        assertEquals(MotionPreference.AUTO, repo1.preferences.first().motionPreference)
    }

    @Test
    fun `theme respects explicit reduced motion and system animator duration scale`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var observedReduced = false
        var observedAutoWhenZero = false
        var observedAutoWhenOne = true

        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(motionPreference = MotionPreference.REDUCED) {
                observedReduced = PharmaTheme.reducedMotion
            }
            PharmaceuticalEcosystemTheme(motionPreference = MotionPreference.AUTO) {
                observedAutoWhenZero = PharmaTheme.reducedMotion
            }
        }
        composeTestRule.waitForIdle()
        assertTrue("Explicit REDUCED must force reducedMotion = true", observedReduced)
        assertTrue("AUTO must follow system ANIMATOR_DURATION_SCALE == 0f", observedAutoWhenZero)

        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(motionPreference = MotionPreference.AUTO) {
                observedAutoWhenOne = PharmaTheme.reducedMotion
            }
        }
        composeTestRule.waitForIdle()
        assertFalse("AUTO must return false when system ANIMATOR_DURATION_SCALE == 1f", observedAutoWhenOne)
    }

    @Test
    fun `control sheet displays motion preference toggle and triggers callback`() {
        var selected: MotionPreference? = null
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                SimulationControlSheet(
                    themePreference = ThemePreference.LIGHT,
                    motionPreference = MotionPreference.AUTO,
                    onSelectTheme = {},
                    onSelectMotionPreference = { selected = it },
                    onRequestResetDemo = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("motion_pref_AUTO").assertIsDisplayed()
        composeTestRule.onNodeWithTag("motion_pref_REDUCED").performClick()
        assertEquals(MotionPreference.REDUCED, selected)
    }

    @Test
    fun `dashboard hero and kpis reflect live simulation sales accurately`() {
        val store = app.appContainer.simulationStore
        val beforeAnalytics = SimulationSelectors.analyticsSummary(store.state.value)

        composeTestRule.setContent {
            val currentState by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                WorkspaceDashboardScreen(
                    state = currentState,
                    onOpenModule = {},
                    onReviewAlert = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dash_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_hero_sparkline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_kpi_sales").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_kpi_shift_cash").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_kpi_sales")
            .assertIsDisplayed()
            .assertTextContains(SimulationCalculators.formatIqd(beforeAnalytics.liveTodayNetSalesIqd), substring = true)

        // Complete a real cash sale in SimulationStore
        val med = store.state.value.medicines.first()
        assertTrue(store.dispatch(SimulationAction.AddToCart("g2_add_${System.nanoTime()}", med.id, 2)) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.CompleteSale("g2_sale_${System.nanoTime()}", SimPaymentMode.CASH)) is SimActionResult.Accepted)
        val afterAnalytics = SimulationSelectors.analyticsSummary(store.state.value)
        assertTrue(afterAnalytics.liveTodayNetSalesIqd > beforeAnalytics.liveTodayNetSalesIqd)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dash_kpi_sales")
            .assertTextContains(SimulationCalculators.formatIqd(afterAnalytics.liveTodayNetSalesIqd), substring = true)

        composeTestRule.onNodeWithTag("workspace_dashboard").performScrollToNode(hasTestTag("dashboard_sales_trend_chart"))
        composeTestRule.onNodeWithTag("dashboard_sales_trend_chart").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_finance_composition_bar").assertIsDisplayed()
    }

    @Test
    fun `dashboard renders live closed shift state when no shift is open`() {
        val store = app.appContainer.simulationStore
        val activeId = store.state.value.activeShiftId
        if (activeId != null) {
            val expected = SimulationSelectors.shiftExpectedCashIqd(store.state.value, activeId)
            store.dispatch(SimulationAction.CloseActiveShift("g2_close_${System.nanoTime()}", expected, "إغلاق اختباري"))
        }

        val closedState = store.state.value
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.REDUCED) {
                WorkspaceDashboardScreen(
                    state = closedState,
                    onOpenModule = {},
                    onReviewAlert = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dash_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_kpi_shift_cash")
            .assertIsDisplayed()
            .assertTextContains("مغلقة حالياً", substring = true)
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-xhdpi")
    fun `dashboard works cleanly on compact 360dp android 10 api 29`() {
        val state = app.appContainer.simulationStore.state.value
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                WorkspaceDashboardScreen(
                    state = state,
                    onOpenModule = {},
                    onReviewAlert = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dash_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_kpi_sales").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_dashboard").performScrollToNode(hasTestTag("dash_kpi_payables"))
        composeTestRule.onNodeWithTag("dash_kpi_payables").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_dashboard").performScrollToNode(hasTestTag("dashboard_sales_trend_chart"))
        composeTestRule.onNodeWithTag("dashboard_sales_trend_chart").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w768dp-h1024dp-mdpi")
    fun `dashboard works cleanly on medium 768dp tablet portrait in dark theme`() {
        val state = app.appContainer.simulationStore.state.value
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.AUTO) {
                WorkspaceDashboardScreen(
                    state = state,
                    onOpenModule = {},
                    onReviewAlert = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dash_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_hero_sparkline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_kpi_stock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_dashboard").performScrollToNode(hasTestTag("dashboard_sales_trend_chart"))
        composeTestRule.onNodeWithTag("dashboard_sales_trend_chart").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `dashboard works cleanly on expanded 1024dp tablet with no overlap or clipping`() {
        val state = app.appContainer.simulationStore.state.value
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                WorkspaceDashboardScreen(
                    state = state,
                    onOpenModule = {},
                    onReviewAlert = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onNodeWithTag("workspace_dashboard").fetchSemanticsNode().boundsInRoot
        val heroBounds = composeTestRule.onNodeWithTag("dash_hero_card").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val sparkBounds = composeTestRule.onNodeWithTag("dash_hero_sparkline").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val salesBounds = composeTestRule.onNodeWithTag("dash_kpi_sales").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val shiftBounds = composeTestRule.onNodeWithTag("dash_kpi_shift_cash").assertIsDisplayed().fetchSemanticsNode().boundsInRoot

        // No horizontal clipping outside dashboard viewport
        assertTrue("Hero card clipped horizontally", heroBounds.left >= rootBounds.left - 1f && heroBounds.right <= rootBounds.right + 1f)
        assertTrue("Sparkline clipped outside hero card", sparkBounds.left >= heroBounds.left - 1f && sparkBounds.right <= heroBounds.right + 1f)
        assertTrue("Sales KPI clipped outside hero card", salesBounds.left >= heroBounds.left - 1f && salesBounds.right <= heroBounds.right + 1f)
        assertTrue("Shift cash KPI clipped outside hero card", shiftBounds.left >= heroBounds.left - 1f && shiftBounds.right <= heroBounds.right + 1f)
        // Sales KPI and shift cash KPI must not overlap
        assertFalse("Sales KPI overlaps Shift Cash KPI", salesBounds.overlaps(shiftBounds))

        // Secondary KPI strip — verify visibility, unclipped width, and non-overlapping bounds
        val kpiTags = listOf("dash_kpi_stock", "dash_kpi_expiry", "dash_kpi_open_po", "dash_kpi_payables")
        composeTestRule.onNodeWithTag("workspace_dashboard").performScrollToNode(hasTestTag("dash_kpi_stock"))
        composeTestRule.waitForIdle()
        val kpiBounds = kpiTags.map { tag ->
            val bounds = composeTestRule.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("$tag clipped horizontally", bounds.left >= rootBounds.left - 1f && bounds.right <= rootBounds.right + 1f)
            assertTrue("$tag has collapsed width/height", bounds.width > 0f && bounds.height > 0f)
            tag to bounds
        }
        for (i in kpiBounds.indices) {
            for (j in i + 1 until kpiBounds.size) {
                assertFalse(
                    "${kpiBounds[i].first} overlaps ${kpiBounds[j].first}",
                    kpiBounds[i].second.overlaps(kpiBounds[j].second)
                )
            }
        }

        // Chart & financial composition bar must fit without horizontal clipping
        composeTestRule.onNodeWithTag("workspace_dashboard").performScrollToNode(hasTestTag("dashboard_sales_trend_chart"))
        composeTestRule.waitForIdle()
        val chartBounds = composeTestRule.onNodeWithTag("dashboard_sales_trend_chart").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Sales trend chart clipped horizontally", chartBounds.left >= rootBounds.left - 1f && chartBounds.right <= rootBounds.right + 1f)

        composeTestRule.onNodeWithTag("workspace_dashboard").performScrollToNode(hasTestTag("dash_finance_composition_bar"))
        composeTestRule.waitForIdle()
        val financeBarBounds = composeTestRule.onNodeWithTag("dash_finance_composition_bar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Finance composition bar clipped horizontally", financeBarBounds.left >= rootBounds.left - 1f && financeBarBounds.right <= rootBounds.right + 1f)
    }
}

