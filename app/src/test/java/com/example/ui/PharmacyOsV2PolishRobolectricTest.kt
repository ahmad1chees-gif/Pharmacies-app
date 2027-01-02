package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.simulation.model.SimBatchStatus
import com.example.ui.modules.analytics.AnalyticsWorkspaceScreen
import com.example.ui.modules.inventory.InventoryWorkspaceScreen
import com.example.ui.modules.medicines.MedicinesWorkspaceScreen
import com.example.ui.navigation.WorkspaceModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pharmacy OS — V2 (Visual Consistency & Interaction Polish) verification suite.
 * Covers the 4 updated UI modules:
 * 1) AnalyticsWorkspaceScreen FlowRow header actions & quick links (no LazyRow clipping)
 * 2) MetricDetailDialog & PeriodReportPreviewDialog (PharmaModalBottomSheet)
 * 3) Inventory BatchActionDialog (PharmaSurfaceDefaults + verticalScroll + cancel safety)
 * 4) Medicines MedicineEditorSheet (PharmaModalBottomSheet + imePadding)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PharmacyOsV2PolishRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("v2_setup_${System.nanoTime()}")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h740dp-mdpi")
    fun `analytics compact RTL dark theme wraps header and quick links with FlowRow and opens standardized dialogs`() {
        val store = app.appContainer.simulationStore
        composeRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.REDUCED) {
                AnalyticsWorkspaceScreen(
                    state = state,
                    onOpenModule = {}
                )
            }
        }
        composeRule.waitForIdle()

        val rootBounds = composeRule.onNodeWithTag("workspace_module_sec_10").fetchSemanticsNode().boundsInRoot
        val dailyBounds = composeRule.onNodeWithTag("ana_preview_daily_report_button").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val cumBounds = composeRule.onNodeWithTag("ana_preview_cumulative_report_button").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Daily report button clipped", dailyBounds.left >= rootBounds.left - 1f && dailyBounds.right <= rootBounds.right + 1f)
        assertTrue("Cumulative report button clipped", cumBounds.left >= rootBounds.left - 1f && cumBounds.right <= rootBounds.right + 1f)

        // Open and dismiss standardized MetricDetailDialog
        composeRule.onNodeWithTag("analytics_lazy_column").performScrollToNode(hasTestTag("ana_kpi_live_sales"))
        composeRule.onNodeWithTag("ana_kpi_live_sales").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ana_metric_detail_close").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ana_metric_detail_close").assertDoesNotExist()

        // Verify all 5 quick links exist inside FlowRow without horizontal clipping
        val expectedLinks = listOf(
            WorkspaceModule.ADMIN,
            WorkspaceModule.POS,
            WorkspaceModule.INVENTORY,
            WorkspaceModule.FINANCE,
            WorkspaceModule.DIGITAL_OFFICE
        )
        expectedLinks.forEach { mod ->
            val tag = "ana_link_${mod.id}"
            composeRule.onNodeWithTag("analytics_lazy_column").performScrollToNode(hasTestTag(tag))
            val b = composeRule.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("Quick link $tag clipped horizontally", b.left >= rootBounds.left - 1f && b.right <= rootBounds.right + 1f)
        }

        // Open and dismiss PeriodReportPreviewDialog (PharmaModalBottomSheet)
        composeRule.onNodeWithTag("ana_preview_daily_report_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ana_report_preview_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("ana_report_close_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ana_report_preview_sheet").assertDoesNotExist()
    }

    @Test
    fun `inventory BatchActionDialog opens and cancels cleanly without mutating state`() {
        val store = app.appContainer.simulationStore
        val targetBatch = store.state.value.batches.first { it.availableQty >= 2 && it.status == SimBatchStatus.AVAILABLE }
        val beforeAvailable = targetBatch.availableQty

        composeRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                InventoryWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(
            hasText(targetBatch.batchNumber, substring = true) and hasAnyAncestor(hasTestTag("workspace_module_sec_03"))
        ).performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("inv_action_quarantine").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inv_dialog_qty_input").assertIsDisplayed()
        composeRule.onNodeWithTag("inv_dialog_confirm_button").assertIsDisplayed()

        // Cancel dismisses without state mutation
        composeRule.onNodeWithText("إلغاء").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inv_dialog_qty_input").assertDoesNotExist()
        assertEquals(beforeAvailable, store.state.value.batches.first { it.id == targetBatch.id }.availableQty)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w700dp-h960dp-mdpi")
    fun `medicine editor PharmaModalBottomSheet opens in medium RTL dark theme and closes cleanly`() {
        val store = app.appContainer.simulationStore
        val initialCount = store.state.value.medicines.size

        composeRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.REDUCED) {
                MedicinesWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {},
                    onQuickAddToPos = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("med_add_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("med_editor_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("med_input_trade_name").assertIsDisplayed()
        composeRule.onNodeWithTag("med_input_price").assertIsDisplayed()
        composeRule.onNodeWithTag("med_unit_preview_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("med_save_button").performScrollTo().assertIsDisplayed()

        // Dismiss via close icon without adding
        composeRule.onNode(
            hasContentDescription("إغلاق") and hasAnyAncestor(hasTestTag("med_editor_sheet"))
        ).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("med_editor_sheet").assertDoesNotExist()
        assertEquals(initialCount, store.state.value.medicines.size)
    }
}
