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
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.ui.modules.analytics.AnalyticsWorkspaceScreen
import com.example.ui.modules.inventory.InventoryWorkspaceScreen
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pharmacy OS — V4 (Stocktake & Analytics Experience Polish) verification suite.
 * Covers:
 * 1) Compact RTL Dark: Inventory batch 4-bucket non-truncated rows, totalQty reconciliation, FEFO & movements tabs
 * 2) Medium RTL Light: Analytics in-sheet period report switcher (DAILY <-> CUMULATIVE) & Finance isolated expenses
 * 3) Expanded RTL Light: Analytics shifts blind-cash-count variance ("المعدود" / "الفرق") & KPI rendering
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PharmacyOsV4StocktakeAnalyticsRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("v4_setup_${System.nanoTime()}")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h740dp-mdpi")
    fun `compact RTL dark inventory shows unclipped buckets, total reconciliation, FEFO, and movements`() {
        val store = app.appContainer.simulationStore
        val targetBatch = store.state.value.batches.first { it.availableQty > 0 }

        composeRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.REDUCED) {
                InventoryWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeRule.waitForIdle()

        val rootBounds = composeRule.onNodeWithTag("workspace_module_sec_03").fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithTag("inv_bucket_overview_card").assertIsDisplayed()

        composeRule.onNode(
            hasText(targetBatch.batchNumber, substring = true) and hasAnyAncestor(hasTestTag("workspace_module_sec_03"))
        ).performScrollTo().performClick()
        composeRule.waitForIdle()

        val totalBounds = composeRule.onNodeWithTag("inv_batch_total_qty")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("${targetBatch.totalQty}", substring = true)
            .fetchSemanticsNode()
            .boundsInRoot
        assertTrue("Batch total qty clipped horizontally", totalBounds.left >= rootBounds.left - 1f && totalBounds.right <= rootBounds.right + 1f)

        composeRule.onNodeWithTag("inv_tab_fefo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inv_fefo_planner_section").assertIsDisplayed()

        composeRule.onNodeWithTag("inv_tab_movements").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inv_movements_section").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w700dp-h960dp-mdpi")
    fun `medium RTL light analytics toggles daily and cumulative reports directly inside sheet`() {
        val store = app.appContainer.simulationStore
        val dateLabel = store.state.value.currentDateLabel

        composeRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                AnalyticsWorkspaceScreen(
                    state = state,
                    onOpenModule = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ana_preview_daily_report_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ana_report_period_toggle").assertIsDisplayed()
        composeRule.onNodeWithText("RPT-DAY-$dateLabel", substring = true).assertIsDisplayed()

        // Switch directly to Cumulative inside the open sheet
        composeRule.onNodeWithTag("ana_report_toggle_cumulative").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("RPT-CUM-$dateLabel", substring = true).assertIsDisplayed()

        // Switch back to Daily
        composeRule.onNodeWithTag("ana_report_toggle_daily").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("RPT-DAY-$dateLabel", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("ana_report_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ana_report_preview_sheet").assertDoesNotExist()

        // Finance tab isolated expenses row
        composeRule.onNodeWithTag("ana_tab_finance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_lazy_column")
            .performScrollToNode(hasText("إجمالي المصروفات التجريبية المعزولة"))
        composeRule.onNodeWithText("إجمالي المصروفات التجريبية المعزولة").assertIsDisplayed()
    }

    @Test
    fun `expanded RTL light analytics renders blind cash count column and shift variances cleanly`() {
        val store = app.appContainer.simulationStore

        composeRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                AnalyticsWorkspaceScreen(
                    state = state,
                    onOpenModule = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ana_kpi_live_sales").assertIsDisplayed()
        composeRule.onNodeWithTag("ana_tab_shifts_rx").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("analytics_lazy_column")
            .performScrollToNode(hasText("أداء الورديات والفروقات النقدية"))
        assertTrue(composeRule.onAllNodesWithText("المعدود", substring = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("الفرق", substring = true).fetchSemanticsNodes().isNotEmpty())
    }
}
