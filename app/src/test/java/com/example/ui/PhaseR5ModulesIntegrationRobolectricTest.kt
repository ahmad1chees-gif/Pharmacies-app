package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseR5ModulesIntegrationRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("r5_setup_${System.nanoTime()}")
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
    fun `digital office searches previews related doc and creates virtual memo`() {
        mountShell()
        val initialNotes = app.appContainer.simulationStore.state.value.officeNotes.size

        composeTestRule.onNodeWithTag("ws_nav_sec_09").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_09").assertIsDisplayed()

        // Search for PO-2026-105 and open preview (exclude the search TextField itself)
        composeTestRule.onNodeWithTag("office_search_input").performTextInput("PO-2026-105")
        composeTestRule.waitForIdle()
        val poRowMatcher = hasText("PO-2026-105", substring = true) and !hasSetTextAction()
        composeTestRule.onNodeWithTag("office_lazy_column").performScrollToNode(poRowMatcher)
        composeTestRule.onNode(poRowMatcher).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("office_open_source_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("office_back_to_list_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Add a new virtual operational memo through SimulationReducer
        composeTestRule.onNodeWithTag("office_add_note_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("office_note_title_input").performTextInput("متابعة استلام R5")
        composeTestRule.onNodeWithTag("office_note_body_input").performTextInput("مذكرة اختبار داخلية")
        composeTestRule.onNodeWithTag("office_note_confirm_button").performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()

        assertTrue(app.appContainer.simulationStore.state.value.officeNotes.size == initialNotes + 1)

        // Check Activity & Notes tabs
        composeTestRule.onNodeWithTag("office_tab_activity").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("office_tab_notes").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("office_lazy_column").performScrollToNode(hasText("متابعة استلام R5"))
        composeTestRule.onNodeWithText("متابعة استلام R5").assertIsDisplayed()
    }

    @Test
    fun `analytics module renders all tabs drill down dialog and report previews`() {
        mountShell()

        composeTestRule.onNodeWithTag("ws_nav_sec_10").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_10").assertIsDisplayed()

        // Tap live sales KPI to open drill-down dialog
        composeTestRule.onNodeWithTag("ana_kpi_live_sales").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ana_metric_detail_close").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Open Daily report preview dialog
        composeTestRule.onNodeWithTag("ana_preview_daily_report_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ana_report_close_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Open Cumulative report preview dialog
        composeTestRule.onNodeWithTag("ana_preview_cumulative_report_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ana_report_close_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Cycle through remaining tabs
        composeTestRule.onNodeWithTag("ana_tab_sales").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ana_tab_inventory").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ana_tab_finance").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ana_kpi_ar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ana_tab_shifts_rx").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_10").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w412dp-h915dp-mdpi")
    fun `compact phone navigates between digital office and analytics via drawer`() {
        mountShell()

        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_09").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_09").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_10").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_10").assertIsDisplayed()
    }
}
