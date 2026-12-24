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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.simulation.model.SimBatchStatus
import com.example.ui.modules.inventory.InventoryWorkspaceScreen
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
class PhaseG3BInventoryRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g3b_setup_${System.nanoTime()}")
    }

    @Test
    fun `expanded 1024dp tablet renders 4-bucket overview and master-detail without overlap or clipping`() {
        val store = app.appContainer.simulationStore
        val availableBatch = store.state.value.batches.first { it.availableQty > 0 && it.isDispenseEligible }

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                InventoryWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onNodeWithTag("workspace_module_sec_03").fetchSemanticsNode().boundsInRoot
        val overviewBounds = composeTestRule.onNodeWithTag("inv_bucket_overview_card").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val distBarBounds = composeTestRule.onNodeWithTag("inv_buckets_distribution_bar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Overview card clipped horizontally", overviewBounds.left >= rootBounds.left - 1f && overviewBounds.right <= rootBounds.right + 1f)
        assertTrue("Distribution bar clipped horizontally", distBarBounds.left >= rootBounds.left - 1f && distBarBounds.right <= rootBounds.right + 1f)

        composeTestRule.onNodeWithTag("inv_sort_EXPIRY").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inv_sort_QTY_DESC").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inv_sort_COST_DESC").assertIsDisplayed()

        // Select a batch to verify Master-Detail split bounds
        composeTestRule.onNode(
            hasText(availableBatch.batchNumber, substring = true) and hasAnyAncestor(hasTestTag("workspace_module_sec_03"))
        ).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val searchBounds = composeTestRule.onNodeWithTag("inv_search_input").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val detailBounds = composeTestRule.onNodeWithTag("inv_batch_detail_panel").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        composeTestRule.onNodeWithTag("inv_batch_detail_bar").assertIsDisplayed()
        assertTrue("Detail panel clipped horizontally", detailBounds.left >= rootBounds.left - 1f && detailBounds.right <= rootBounds.right + 1f)
        assertFalse("Search bar overlaps Batch Detail panel", searchBounds.overlaps(detailBounds))
    }

    @Test
    fun `quarantine action updates live buckets and appears in movements audit`() {
        val store = app.appContainer.simulationStore
        val targetBatch = store.state.value.batches.first { it.availableQty >= 4 && it.status == SimBatchStatus.AVAILABLE }
        val beforeAvailable = targetBatch.availableQty
        val beforeIsolated = targetBatch.isolatedQty
        val beforeMovements = store.state.value.stockMovements.size

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                InventoryWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNode(
            hasText(targetBatch.batchNumber, substring = true) and hasAnyAncestor(hasTestTag("workspace_module_sec_03"))
        ).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("inv_action_quarantine").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inv_dialog_qty_input").performTextClearance()
        composeTestRule.onNodeWithTag("inv_dialog_qty_input").performTextInput("2")
        composeTestRule.onNodeWithTag("inv_dialog_confirm_button").performClick()
        composeTestRule.waitForIdle()

        val updated = store.state.value.batches.first { it.id == targetBatch.id }
        assertTrue("Available should drop by 2", updated.availableQty == beforeAvailable - 2)
        assertTrue("Isolated should rise by 2", updated.isolatedQty == beforeIsolated + 2)
        assertTrue("Movements count should grow", store.state.value.stockMovements.size == beforeMovements + 1)
        composeTestRule.onNodeWithTag("inv_feedback_banner").assertIsDisplayed()

        // Switch to movements tab and search by batch number
        composeTestRule.onNodeWithTag("inv_tab_movements").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inv_movements_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inv_mov_search_input").performScrollTo().performTextInput(targetBatch.batchNumber)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inv_mov_search_input").assertTextContains(targetBatch.batchNumber)
    }

    @Test
    fun `fefo planner presets and coverage bar update interactively`() {
        val store = app.appContainer.simulationStore

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                InventoryWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("inv_tab_fefo").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inv_fefo_planner_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inv_fefo_coverage_bar").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("inv_fefo_preset_30").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inv_fefo_qty_input").assertTextContains("30")
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-xhdpi")
    fun `compact 360dp api 29 phone displays overview bar and batch list without clipping`() {
        val store = app.appContainer.simulationStore
        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                InventoryWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onNodeWithTag("workspace_module_sec_03").fetchSemanticsNode().boundsInRoot
        val overviewBounds = composeTestRule.onNodeWithTag("inv_bucket_overview_card").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Overview clipped horizontally on 360dp", overviewBounds.left >= rootBounds.left - 1f && overviewBounds.right <= rootBounds.right + 1f)
        composeTestRule.onNodeWithTag("inv_search_input").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w768dp-h1024dp-mdpi")
    fun `medium 768dp tablet portrait works cleanly in dark theme with reduced motion`() {
        val store = app.appContainer.simulationStore
        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.REDUCED) {
                InventoryWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inv_bucket_overview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inv_buckets_distribution_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inv_tab_fefo").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inv_fefo_planner_section").assertIsDisplayed()
    }
}
