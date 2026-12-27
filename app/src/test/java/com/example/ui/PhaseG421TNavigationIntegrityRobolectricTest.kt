package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.engine.SimulationSelectors
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * G4.2.1-T — Navigation Integrity Test Hardening.
 *
 * Closes the 3 coverage gaps identified after G4.2.1:
 * 1. A -> B -> C -> returnToSource(A) truncates intermediate entries (B, C) without looping.
 * 2. A -> B -> returnToSource(A) -> B clears origin bar context and maintains a clean backstack.
 * 3. Unconsumed pendingNavRequest cleared by navigateTo or overwritten by a new navigateWithEntity,
 *    while valid new navigateWithEntity requests are preserved until consumed in the target module.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseG421TNavigationIntegrityRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g421t_setup_${System.nanoTime()}")
    }

    private fun mountShell() {
        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = false,
                motionPreference = MotionPreference.REDUCED
            ) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.LIGHT,
                    onSelectTheme = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `scenario1 A to B to C then returnToSource A removes intermediates and avoids loop`() {
        val med = app.appContainer.simulationStore.state.value.medicines.first()
        mountShell()

        // ADMIN -> MEDICINES (A) -> select med -> open POS (C) with origin = MEDICINES (A)
        composeRule.onNodeWithTag("ws_nav_sec_02").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("med_row_${med.id}", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()

        composeRule.onNodeWithTag("med_open_in_pos_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()

        // Navigate POS (C) -> INVENTORY (B) -> POS (C) so backstack is [ADMIN, A, C, B]
        composeRule.onNodeWithTag("ws_nav_sec_03").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()

        composeRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()

        // Return directly to A (MEDICINES) via returnToSource(A)
        composeRule.onNodeWithTag("ctx_return_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()
        composeRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()

        // 1st Back closes medicine detail panel (stays in MEDICINES)
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()

        // 2nd Back must go straight to ADMIN (intermediates INVENTORY and POS were removed)
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
        composeRule.onAllNodesWithTag("workspace_module_sec_03").assertCountEquals(0)
        composeRule.onAllNodesWithTag("workspace_module_sec_04").assertCountEquals(0)
    }

    @Test
    fun `scenario2 A to B returnToSource A then reenter B clears origin and keeps clean backstack`() {
        val med = app.appContainer.simulationStore.state.value.medicines.first()
        mountShell()

        // ADMIN -> MEDICINES (A) -> select med -> open POS (B)
        composeRule.onNodeWithTag("ws_nav_sec_02").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("med_row_${med.id}", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("med_open_in_pos_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()

        // Return to A via returnToSource(A)
        composeRule.onNodeWithTag("ctx_return_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()

        // Re-enter B (POS) directly
        composeRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        // Old origin bar must NOT be restored on direct re-entry
        composeRule.onAllNodesWithTag("contextual_origin_bar").assertCountEquals(0)

        // Back sequence from 2nd visit to B: B -> A (close detail) -> ADMIN (no duplicates/loop)
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
    }

    @Test
    fun `scenario3a unconsumed pendingNavRequest is cleared by direct navigateTo and never runs later`() {
        val store = app.appContainer.simulationStore
        val dueSupplier = store.state.value.suppliers.firstOrNull {
            SimulationSelectors.supplierOutstandingIqd(store.state.value, it.id) > 0
        } ?: store.state.value.suppliers.first()

        mountShell()

        // Open search and locate target supplier
        composeRule.onNodeWithTag("ws_search_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_input").performTextInput(dueSupplier.name)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_result_sup_${dueSupplier.id}").assertIsDisplayed()

        // Pause frame clock so request #1 (SUPPLIER -> PURCHASING) is queued but NOT consumed yet
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("search_result_sup_${dueSupplier.id}")
            .performSemanticsAction(SemanticsActions.OnClick)

        // Prove request #1 has genuinely not executed/opened supplier detail yet
        assertTrue(
            "Expected supplier detail panel not to be rendered before frame advance",
            composeRule.onAllNodesWithTag("sup_detail_panel").fetchSemanticsNodes().isEmpty()
        )

        // Fire direct navigateTo(INVENTORY) while request #1 is unconsumed
        composeRule.onNodeWithTag("ws_nav_sec_03")
            .performSemanticsAction(SemanticsActions.OnClick)

        // Resume clock and verify we land on INVENTORY
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()

        // Now visit PURCHASING directly — stale request #1 must NOT execute or open supplier detail
        composeRule.onNodeWithTag("ws_nav_sec_05").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_05").assertIsDisplayed()
        composeRule.onAllNodesWithTag("sup_detail_panel").assertCountEquals(0)
    }

    @Test
    fun `scenario3b unconsumed pendingNavRequest is overwritten by new navigateWithEntity request`() {
        val store = app.appContainer.simulationStore
        val targetSupplier = store.state.value.suppliers.first() // sup_01
        val targetBatch = store.state.value.batches.last() // bat_15 (adjacent to sup_01 in GlobalSearchSheet)

        mountShell()

        // Open GlobalSearchSheet and filter by "•" so bat_15 and sup_01 are adjacent in the LazyColumn
        composeRule.onNodeWithTag("ws_search_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_input").performTextInput("•")
        composeRule.waitForIdle()

        // Scroll to bring both adjacent rows (bat_15 then sup_01) into view simultaneously
        val searchList = composeRule.onNode(
            androidx.compose.ui.test.hasScrollToIndexAction() and hasAnyAncestor(hasTestTag("global_search_sheet"))
        )
        val batchIdx = store.state.value.medicines.size + store.state.value.batches.size - 1
        searchList.performScrollToIndex(batchIdx)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_result_bat_${targetBatch.id}").assertIsDisplayed()
        composeRule.onNodeWithTag("search_result_sup_${targetSupplier.id}").assertIsDisplayed()

        // Pause frame clock so request #1 (SUPPLIER -> PURCHASING) and request #2 (BATCH -> INVENTORY)
        // fire back-to-back with ZERO frame advance / recomposition between them
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("search_result_sup_${targetSupplier.id}")
            .performSemanticsAction(SemanticsActions.OnClick)

        // Prove request #1 has genuinely NOT composed PurchasingWorkspaceScreen or opened detail yet
        assertTrue(
            "Expected PurchasingWorkspaceScreen not to be composed before frame advance",
            composeRule.onAllNodesWithTag("workspace_module_sec_05").fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Expected supplier detail panel not to be rendered before frame advance",
            composeRule.onAllNodesWithTag("sup_detail_panel").fetchSemanticsNodes().isEmpty()
        )

        // Immediately overwrite with request #2 (BATCH -> INVENTORY)
        composeRule.onNodeWithTag("search_result_bat_${targetBatch.id}")
            .performSemanticsAction(SemanticsActions.OnClick)

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        // New request #2 MUST execute in INVENTORY and show exact batch detail
        composeRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()
        composeRule.onNodeWithTag("inv_batch_detail_panel").assertIsDisplayed()
        composeRule.onNode(
            hasText(targetBatch.batchNumber, substring = true) and hasAnyAncestor(hasTestTag("inv_batch_detail_panel"))
        ).assertIsDisplayed()

        // Navigating to PURCHASING later must NOT execute overwritten request #1
        composeRule.onNodeWithTag("ws_nav_sec_05").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_module_sec_05").assertIsDisplayed()
        composeRule.onAllNodesWithTag("sup_detail_panel").assertCountEquals(0)
    }

    @Test
    fun `scenario3c valid new navigateWithEntity preserves entityId until consumed once in target module`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()
        mountShell()

        // MEDICINES -> POS with valid entityId
        composeRule.onNodeWithTag("ws_nav_sec_02").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("med_row_${med.id}", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("med_open_in_pos_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Valid request preserved through transition and consumed in POS
        composeRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
        composeRule.onNodeWithTag("pos_focused_med_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("contextual_origin_bar").assertIsDisplayed()

        // Dismiss focus chip and origin bar, leave and return directly -> request must NOT replay
        composeRule.onNodeWithTag("pos_focused_med_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ctx_return_dismiss").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("pos_focused_med_chip").assertCountEquals(0)

        composeRule.onNodeWithTag("ws_nav_sec_01").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("pos_focused_med_chip").assertCountEquals(0)
        composeRule.onAllNodesWithTag("contextual_origin_bar").assertCountEquals(0)

        // Also verify valid GlobalSearchSheet BATCH -> INVENTORY preserves entityId once
        val targetBatch = store.state.value.batches.first()
        composeRule.onNodeWithTag("ws_search_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_input").performTextInput(targetBatch.batchNumber)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_result_bat_${targetBatch.id}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_module_sec_03").assertIsDisplayed()
        composeRule.onNodeWithTag("inv_batch_detail_panel").assertIsDisplayed()
        composeRule.onNode(
            hasText(targetBatch.batchNumber, substring = true) and hasAnyAncestor(hasTestTag("inv_batch_detail_panel"))
        ).assertIsDisplayed()

        composeRule.onNode(
            hasContentDescription("إغلاق") and hasAnyAncestor(hasTestTag("inv_batch_detail_panel"))
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("inv_batch_detail_panel").assertCountEquals(0)

        composeRule.onNodeWithTag("ws_nav_sec_01").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ws_nav_sec_03").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("inv_batch_detail_panel").assertCountEquals(0)
    }
}
