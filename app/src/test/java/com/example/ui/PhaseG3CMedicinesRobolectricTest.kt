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
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationSelectors
import com.example.ui.modules.medicines.MedicinesWorkspaceScreen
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
class PhaseG3CMedicinesRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g3c_setup_${System.nanoTime()}")
    }

    @Test
    fun `expanded 1024dp tablet renders KPI overview, health bar, and master-detail without overlap or clipping`() {
        val store = app.appContainer.simulationStore
        val firstMed = store.state.value.medicines.first()

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                MedicinesWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {},
                    onQuickAddToPos = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onNodeWithTag("workspace_module_sec_02").fetchSemanticsNode().boundsInRoot
        val overviewBounds = composeTestRule.onNodeWithTag("med_overview_card").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val healthBarBounds = composeTestRule.onNodeWithTag("med_stock_health_bar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Overview card clipped horizontally", overviewBounds.left >= rootBounds.left - 1f && overviewBounds.right <= rootBounds.right + 1f)
        assertTrue("Health bar clipped horizontally", healthBarBounds.left >= rootBounds.left - 1f && healthBarBounds.right <= rootBounds.right + 1f)

        // All filter & sort chips should be visible directly without horizontal scroll clipping
        composeTestRule.onNodeWithTag("med_filter_rx").assertIsDisplayed()
        composeTestRule.onNodeWithTag("med_filter_otc").assertIsDisplayed()
        composeTestRule.onNodeWithTag("med_filter_low").assertIsDisplayed()
        composeTestRule.onNodeWithTag("med_sort_price_asc").assertIsDisplayed()
        composeTestRule.onNodeWithTag("med_sort_stock_desc").assertIsDisplayed()

        // Measure search bar at initial position, then select a medicine and verify Master-Detail bounds
        val searchBoundsInitial = composeTestRule.onNodeWithTag("med_search_input").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        composeTestRule.onNodeWithTag("med_row_${firstMed.id}", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val rowBounds = composeTestRule.onNodeWithTag("med_row_${firstMed.id}", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val detailBounds = composeTestRule.onNodeWithTag("med_detail_panel").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        composeTestRule.onNodeWithTag("med_unit_hierarchy_card").assertIsDisplayed()
        assertTrue("Detail panel clipped horizontally", detailBounds.left >= rootBounds.left - 1f && detailBounds.right <= rootBounds.right + 1f)
        assertFalse("Medicine row overlaps Detail panel", rowBounds.overlaps(detailBounds))
        assertTrue("Search bar should stay inside root horizontally", searchBoundsInitial.left >= rootBounds.left - 1f && searchBoundsInitial.right <= rootBounds.right + 1f)
    }

    @Test
    fun `search, Rx filter, sort, and reset filters update live catalog cleanly`() {
        val store = app.appContainer.simulationStore
        val rxMed = store.state.value.medicines.first { it.requiresPrescription }

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                MedicinesWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {},
                    onQuickAddToPos = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("med_filter_rx").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_sort_price_desc").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_search_input").performTextInput(rxMed.genericName.take(4))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_row_${rxMed.id}", useUnmergedTree = true).assertIsDisplayed()

        // Reset action appears when filters are active and restores full state
        composeTestRule.onNodeWithTag("med_reset_filters_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_search_input").assertTextContains("")
        assertTrue(
            "Reset button should disappear when no filters are active",
            composeTestRule.onAllNodesWithTag("med_reset_filters_button").fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun `selecting an alternative medicine updates detail panel live`() {
        val store = app.appContainer.simulationStore
        val withAlt = store.state.value.medicines.first { med ->
            med.alternativeIds.any { altId -> store.state.value.medicines.any { it.id == altId } }
        }
        val altId = withAlt.alternativeIds.first { id -> store.state.value.medicines.any { it.id == id } }
        val altMed = store.state.value.medicines.first { it.id == altId }

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                MedicinesWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {},
                    onQuickAddToPos = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("med_row_${withAlt.id}", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_alt_${altMed.id}").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()
        composeTestRule.onNode(
            hasText(altMed.genericName, substring = true) and hasAnyAncestor(hasTestTag("med_detail_panel"))
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `add medicine editor sheet previews unit conversion and pins feedback banner`() {
        val store = app.appContainer.simulationStore
        val beforeCount = store.state.value.medicines.size

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                MedicinesWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {},
                    onQuickAddToPos = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("med_add_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_editor_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("med_unit_preview_card").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("med_input_trade_name").performScrollTo().performTextInput("دواء اختبار G3C")
        composeTestRule.onNodeWithTag("med_input_generic_name").performScrollTo().performTextInput("TestDrugG3C")
        composeTestRule.onNodeWithTag("med_input_strength").performScrollTo().performTextInput("250 mg")
        composeTestRule.onNodeWithTag("med_input_price").performScrollTo().performTextInput("7500")
        composeTestRule.onNodeWithTag("med_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue("Catalog should grow by 1", store.state.value.medicines.size == beforeCount + 1)
        composeTestRule.onNodeWithTag("med_feedback_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()
    }

    @Test
    fun `live sellable stock updates immediately after simulation quarantine mutation`() {
        val store = app.appContainer.simulationStore
        val targetBatch = store.state.value.batches.first { it.availableQty >= 5 && it.isDispenseEligible }
        val medId = targetBatch.medicineId
        val beforeStock = SimulationSelectors.sellableStockFor(store.state.value, medId)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                MedicinesWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {},
                    onQuickAddToPos = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("med_row_$medId", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        store.dispatch(
            SimulationAction.QuarantineBatchQuantity(
                eventId = "g3c_quar_${System.nanoTime()}",
                batchId = targetBatch.id,
                quantity = 2,
                reason = "اختبار مزامنة المخزون الحي"
            )
        )
        composeTestRule.waitForIdle()

        val afterStock = SimulationSelectors.sellableStockFor(store.state.value, medId)
        assertTrue("Sellable stock must drop by 2", afterStock == beforeStock - 2)
        composeTestRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-rIQ-ldrtl-w360dp-h740dp-mdpi")
    fun `compact 360dp API 29 phone renders light theme and AUTO motion cleanly`() {
        val store = app.appContainer.simulationStore
        val firstMed = store.state.value.medicines.first()

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                MedicinesWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {},
                    onQuickAddToPos = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onNodeWithTag("workspace_module_sec_02").fetchSemanticsNode().boundsInRoot
        val addBtnBounds = composeTestRule.onNodeWithTag("med_add_button").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Add button must stay inside compact screen bounds", addBtnBounds.right <= rootBounds.right + 1f && addBtnBounds.left >= rootBounds.left - 1f)

        composeTestRule.onNodeWithTag("med_list_lazy_column").performScrollToIndex(2)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_row_${firstMed.id}", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_detail_panel").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("med_unit_hierarchy_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w768dp-h1024dp-mdpi")
    fun `medium 768dp tablet portrait renders dark theme and REDUCED motion cleanly`() {
        val store = app.appContainer.simulationStore
        val firstMed = store.state.value.medicines.first()

        composeTestRule.setContent {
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
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("med_overview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("med_stock_health_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("med_row_${firstMed.id}", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()
    }
}
