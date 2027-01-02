package com.example.ui

import android.view.View
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.MainActivity
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.seed.SimulationSeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Acceptance verification suite for the redesigned [com.example.ui.shellv2.dashboard.ExecutiveDashboardV2]
 * running inside the live launch path (`MainActivity -> PharmacySystemHost -> PharmacyShellV2`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class ExecutiveDashboardV2RobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `live launch renders new ExecutiveDashboardV2 without legacy redundant header or tab strip`() {
        composeRule.waitForIdle()

        assertEquals(
            View.LAYOUT_DIRECTION_RTL,
            composeRule.activity.window.decorView.resources.configuration.layoutDirection
        )

        // New V2 executive canvas markers present
        composeRule.onNodeWithTag("pharmacy_shell_v2_root").assertIsDisplayed()
        composeRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("exec_dash_greeting").assertIsDisplayed()
        composeRule.onNodeWithTag("exec_dash_today_sales").assertIsDisplayed()
        composeRule.onNodeWithTag("exec_dash_shift_card").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_hero_sparkline", useUnmergedTree = true).assertIsDisplayed()

        // Structural proof: redundant AdminWorkspaceScreen header & 6-tab strip are GONE
        composeRule.onNodeWithTag("admin_pinned_page_header").assertDoesNotExist()
        composeRule.onNodeWithTag("admin_pinned_tab_strip").assertDoesNotExist()
        composeRule.onNodeWithTag("admin_switch_user_button").assertDoesNotExist()

        // Smart operational action dock visible
        composeRule.onNodeWithTag("dash_quick_pos").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_quick_inventory").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_quick_purchasing").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_quick_prescriptions").assertIsDisplayed()

        // Zero Wholesaler leakage
        composeRule.onNodeWithTag("wh_shell_root").assertDoesNotExist()
        composeRule.onNodeWithTag("eco_system_selector_screen").assertDoesNotExist()
    }

    @Test
    fun `supplier card separates cash paid from return credits and shows real simulation totals`() {
        composeRule.waitForIdle()

        val seed = SimulationSeedData.createInitialState()
        val expectedCash = seed.suppliers.sumOf { SimulationSelectors.supplierCashPaidIqd(seed, it.id) }
        val expectedCredits = seed.suppliers.sumOf { SimulationSelectors.supplierReturnCreditsIqd(seed, it.id) }

        // Scroll to supplier obligations card and verify separate accounting buckets
        composeRule.onNodeWithTag("workspace_dashboard")
            .performScrollToNode(hasTestTag("dash_kpi_payables"))
        composeRule.onNodeWithTag("exec_dash_supplier_cash_paid")
            .assertIsDisplayed()
            .assertTextContains(SimulationCalculators.formatIqd(expectedCash), substring = true)
        composeRule.onNodeWithTag("exec_dash_supplier_return_credits")
            .assertIsDisplayed()
            .assertTextContains(SimulationCalculators.formatIqd(expectedCredits), substring = true)

        // Check sales trend & inventory radar & honest footer reachable
        composeRule.onNodeWithTag("workspace_dashboard")
            .performScrollToNode(hasTestTag("dashboard_sales_trend_chart"))
        composeRule.onNodeWithTag("dash_finance_composition_bar").assertIsDisplayed()

        composeRule.onNodeWithTag("workspace_dashboard")
            .performScrollToNode(hasTestTag("exec_dash_footer"))
        composeRule.onNodeWithTag("exec_dash_footer").assertIsDisplayed()
    }

    @Test
    fun `attention center alert review, invoice preview, and smart dock navigation execute real actions`() {
        composeRule.waitForIdle()

        val seed = SimulationSeedData.createInitialState()
        val firstInvoice = seed.invoices.first()
        val firstAlert = SimulationSelectors.activeAlerts(seed).firstOrNull()

        // 1. Open invoice quick preview bottom sheet
        composeRule.onNodeWithTag("workspace_dashboard")
            .performScrollToNode(hasTestTag("exec_dash_invoice_${firstInvoice.id}"))
        composeRule.onNodeWithTag("exec_dash_invoice_${firstInvoice.id}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exec_invoice_preview_sheet").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodes(
                hasText(firstInvoice.invoiceNumber, substring = true) and
                    hasAnyAncestor(hasTestTag("exec_invoice_preview_sheet"))
            ).fetchSemanticsNodes().isNotEmpty()
        )
        // Dismiss preview
        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()

        // 2. Dismiss first alert via real review button
        if (firstAlert != null) {
            composeRule.onNodeWithTag("workspace_dashboard")
                .performScrollToNode(hasTestTag("exec_alert_review_${firstAlert.id}"))
            composeRule.onNodeWithTag("exec_alert_review_${firstAlert.id}").performClick()
            composeRule.waitForIdle()
            assertEquals(
                0,
                composeRule.onAllNodesWithTag("exec_alert_row_${firstAlert.id}").fetchSemanticsNodes().size
            )
        }

        // 3. Navigate via smart action dock to POS
        composeRule.onNodeWithTag("workspace_dashboard")
            .performScrollToNode(hasTestTag("dash_quick_pos"))
        composeRule.onNodeWithTag("dash_quick_pos").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_pos").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h740dp-mdpi")
    fun `compact phone displays vertical executive hero, shift card, and all quick actions cleanly`() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("exec_dash_greeting").assertIsDisplayed()
        composeRule.onNodeWithTag("exec_dash_shift_card").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_quick_pos").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_quick_prescriptions").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_pinned_page_header").assertDoesNotExist()
        composeRule.onNodeWithTag("v2_compact_bottom_bar").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w700dp-h960dp-mdpi")
    fun `medium tablet adapts hero and bento attention plus inventory cards side by side`() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_medium_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_alerts").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_kpi_stock").assertIsDisplayed()
        val alertsBounds = composeRule.onNodeWithTag("dash_alerts").fetchSemanticsNode().boundsInRoot
        val stockBounds = composeRule.onNodeWithTag("dash_kpi_stock").fetchSemanticsNode().boundsInRoot
        // On 700dp medium tablet they sit side-by-side in Bento layout (overlapping Y band)
        assertTrue(
            "Expected alerts ($alertsBounds) and stock radar ($stockBounds) side-by-side on medium tablet",
            kotlin.math.abs(alertsBounds.top - stockBounds.top) < 20f
        )
    }
}
