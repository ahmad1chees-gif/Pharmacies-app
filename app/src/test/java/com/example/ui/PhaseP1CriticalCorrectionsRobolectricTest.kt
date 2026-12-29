package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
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
class PhaseP1CriticalCorrectionsRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("p1_ui_reset_${System.nanoTime()}")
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
    fun `pos disables checkout and shows Rx banner when unlinked Rx medicine is in cart`() {
        val store = app.appContainer.simulationStore
        store.dispatch(SimulationAction.AddToCart("p1_rx_cart", "med_04", 1))
        val invoicesBefore = store.state.value.invoices.size

        mountShell()
        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_rx_required_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsNotEnabled()
        assertEquals(invoicesBefore, store.state.value.invoices.size)
    }

    @Test
    fun `shift active reconciliation, blind close dialog, and report explain expenses exclusion`() {
        mountShell()
        composeTestRule.onNodeWithTag("ws_nav_sec_08").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Active shift reconciliation card banner
        composeTestRule.onNodeWithTag("shift_expenses_excluded_note").performScrollTo().assertIsDisplayed()

        // Blind cash count close dialog banner
        composeTestRule.onNodeWithTag("shift_close_blind_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shift_blind_expenses_excluded_note").assertIsDisplayed()

        // Close shift with counted cash and verify report preview note displays automatically
        composeTestRule.onNodeWithTag("shift_blind_counted_input").performTextInput("260000")
        composeTestRule.onNodeWithTag("shift_blind_confirm_button").performClick()
        composeTestRule.waitForIdle()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        composeTestRule.mainClock.advanceTimeBy(600L)

        composeTestRule.onNodeWithTag("shift_report_preview_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shift_report_expenses_excluded_note").assertIsDisplayed()
        assertTrue(app.appContainer.simulationStore.state.value.activeShiftId == null)
    }
}
