package com.example.systems.wholesaler

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.shell.EcosystemEntryHost
import com.example.simulation.action.SimulationAction
import com.example.systems.wholesaler.simulation.action.WholesalerAction
import com.example.systems.wholesaler.simulation.model.WholesalerOrderStatus
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 3 Robolectric UI & Dual-System integration verification:
 * - Independent WholesalerShell renders in Compact, Medium, and Expanded RTL layouts
 * - No retail shift cashbox chip (`ws_topbar_shift_chip`) leaks into WholesalerShell
 * - All 5 foundation modules (wh_01..wh_05) navigate cleanly
 * - Switching between Pharmacy and Wholesaler preserves both stores' independent in-memory states
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class WholesalerShellRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("wh_ui_ph_setup_${System.nanoTime()}")
        app.appContainer.wholesalerStore.resetDemo("wh_ui_wh_setup_${System.nanoTime()}")
    }

    private fun mountEcosystem(darkTheme: Boolean = false) {
        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = darkTheme,
                motionPreference = MotionPreference.REDUCED
            ) {
                EcosystemEntryHost(
                    appContainer = app.appContainer,
                    themePreference = if (darkTheme) ThemePreference.DARK else ThemePreference.LIGHT,
                    onSelectTheme = {},
                    motionPreference = MotionPreference.REDUCED,
                    onSelectMotionPreference = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `expanded wholesaler shell displays wholesale chip without retail shift chip and navigates all 5 modules`() {
        mountEcosystem()

        composeRule.onNodeWithTag("eco_enter_wholesaler_preview_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("wh_shell_root").assertIsDisplayed()
        composeRule.onNodeWithTag("wh_expanded_sidebar").assertIsDisplayed()
        composeRule.onNodeWithTag("wh_status_chip").assertIsDisplayed()
        composeRule.onNodeWithText("2 وارد • 1 قيد التجهيز", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("ws_topbar_shift_chip").assertDoesNotExist()
        composeRule.onNodeWithTag("wh_module_01").assertIsDisplayed()

        // Navigate through wh_02..wh_05
        composeRule.onNodeWithTag("wh_nav_02").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wh_module_02").assertIsDisplayed()

        composeRule.onNodeWithTag("wh_nav_03").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wh_module_03").assertIsDisplayed()

        composeRule.onNodeWithTag("wh_nav_04").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wh_module_04").assertIsDisplayed()

        composeRule.onNodeWithTag("wh_nav_05").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wh_module_05").assertIsDisplayed()
    }

    @Test
    fun `switching back and forth preserves both pharmacy and wholesaler states independently`() {
        val phStore = app.appContainer.pharmacyStore
        val whStore = app.appContainer.wholesalerStore
        val medId = phStore.state.value.medicines.first().id

        phStore.dispatch(SimulationAction.AddToCart("dual_ph_cart", medId, 2))
        whStore.dispatch(WholesalerAction.ApproveAndReserveOrder("dual_wh_app", "wh_ord_01"))

        mountEcosystem()

        // Enter Wholesaler and confirm approved order status persists
        composeRule.onNodeWithTag("eco_enter_wholesaler_preview_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wh_shell_root").assertIsDisplayed()
        composeRule.onNodeWithText("1 وارد • 2 قيد التجهيز", substring = true).assertIsDisplayed()

        // Switch back to gate via Wholesaler sidebar
        composeRule.onNodeWithTag("wh_sidebar_switch_system").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("eco_system_selector_screen").assertIsDisplayed()

        // Enter Pharmacy and verify cart still has 2 units
        composeRule.onNodeWithTag("eco_enter_pharmacy_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
        assertEquals(2, phStore.state.value.activeCart.first { it.medicineId == medId }.quantity)

        // Switch back to gate via Pharmacy sidebar and re-enter Wholesaler
        composeRule.onNodeWithTag("ws_sidebar_switch_system").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("eco_enter_wholesaler_preview_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(WholesalerOrderStatus.APPROVED_RESERVED, whStore.state.value.orders.first { it.id == "wh_ord_01" }.status)
        assertEquals(2, phStore.state.value.activeCart.first { it.medicineId == medId }.quantity)

        // Reset Wholesaler ONLY from control sheet -> Pharmacy cart MUST remain untouched!
        composeRule.onNodeWithTag("wh_demo_badge").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wh_control_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("wh_control_sheet_reset_button").performClick()
        composeRule.waitForIdle()

        assertEquals(WholesalerOrderStatus.INCOMING, whStore.state.value.orders.first { it.id == "wh_ord_01" }.status)
        assertEquals(2, phStore.state.value.activeCart.first { it.medicineId == medId }.quantity)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h740dp-mdpi")
    fun `compact dark wholesaler shell renders bottom bar without shift chip`() {
        mountEcosystem(darkTheme = true)
        composeRule.onNodeWithTag("eco_enter_wholesaler_preview_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("wh_shell_root").assertIsDisplayed()
        composeRule.onNodeWithTag("wh_bottom_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("ws_topbar_shift_chip").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w700dp-h960dp-mdpi")
    fun `medium light wholesaler shell renders navigation rail cleanly`() {
        mountEcosystem(darkTheme = false)
        composeRule.onNodeWithTag("eco_enter_wholesaler_preview_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("wh_shell_root").assertIsDisplayed()
        composeRule.onNodeWithTag("wh_medium_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("ws_topbar_shift_chip").assertDoesNotExist()
    }
}
