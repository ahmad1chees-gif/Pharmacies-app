package com.example.shell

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
import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimActionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Dual-System Architecture (Phase 1 & Phase 2) Robolectric verification:
 * - Portal displays both Pharmacy and Wholesaler (coming-soon) cards in Arabic RTL
 * - Entering Pharmacy opens the untouched 10-module WorkspaceShell with existing testTags
 * - Switching back via sidebar and control sheet preserves in-memory PharmacyStore state
 * - Wholesaler preview honestly reports unimplemented status and returns cleanly to gate
 * - Compact, Medium, Expanded viewports plus Light and Dark themes render cleanly
 * - Theme and Motion preferences remain accessible directly from the entry portal
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class EcosystemEntryHostRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("eco_setup_${System.nanoTime()}")
    }

    private fun mountPortal(
        darkTheme: Boolean = false,
        themePreference: ThemePreference = ThemePreference.LIGHT,
        motionPreference: MotionPreference = MotionPreference.REDUCED,
        onSelectTheme: (ThemePreference) -> Unit = {},
        onSelectMotion: (MotionPreference) -> Unit = {}
    ) {
        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = darkTheme,
                motionPreference = motionPreference
            ) {
                EcosystemEntryHost(
                    appContainer = app.appContainer,
                    themePreference = themePreference,
                    onSelectTheme = onSelectTheme,
                    motionPreference = motionPreference,
                    onSelectMotionPreference = onSelectMotion
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `pharmacyStore alias references the exact same SimulationStore instance`() {
        assertSame(app.appContainer.simulationStore, app.appContainer.pharmacyStore)
    }

    @Test
    fun `portal displays both system cards and enters untouched pharmacy workspace`() {
        mountPortal()

        composeRule.onNodeWithTag("eco_system_selector_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("eco_card_pharmacy").assertIsDisplayed()
        composeRule.onNodeWithTag("eco_card_wholesaler").assertIsDisplayed()
        composeRule.onNodeWithText("نظام إدارة الصيدليات", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("نظام إدارة المذاخر", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("متاح الآن • 5 وحدات أساسية", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("eco_enter_pharmacy_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
        composeRule.onNodeWithTag("workspace_module_sec_01").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_pinned_page_header").assertIsDisplayed()
        composeRule.onNodeWithTag("ws_sidebar_switch_system").assertIsDisplayed()
    }

    @Test
    fun `switching to gate and wholesaler preview preserves pharmacy simulation state`() {
        val store = app.appContainer.pharmacyStore
        val medId = store.state.value.medicines.first().id
        val addRes = store.dispatch(
            SimulationAction.AddToCart(
                eventId = "eco_cart_${System.nanoTime()}",
                medicineId = medId,
                quantity = 2
            )
        )
        assertTrue(addRes is SimActionResult.Accepted)

        mountPortal()

        // Enter Pharmacy and verify cart count persists
        composeRule.onNodeWithTag("eco_enter_pharmacy_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
        assertEquals(2, store.state.value.activeCart.first { it.medicineId == medId }.quantity)

        // Switch back via expanded sidebar button
        composeRule.onNodeWithTag("ws_sidebar_switch_system").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("eco_system_selector_screen").assertIsDisplayed()

        // Visit live Wholesaler foundation and return via sidebar switch button
        composeRule.onNodeWithTag("eco_enter_wholesaler_preview_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wh_shell_root").assertIsDisplayed()
        composeRule.onNodeWithTag("wh_module_01").assertIsDisplayed()

        composeRule.onNodeWithTag("wh_sidebar_switch_system").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("eco_system_selector_screen").assertIsDisplayed()

        // Re-enter Pharmacy and verify exact same cart state is still present
        composeRule.onNodeWithTag("eco_enter_pharmacy_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
        assertEquals(2, app.appContainer.simulationStore.state.value.activeCart.first { it.medicineId == medId }.quantity)

        // Switch back via control sheet button too
        composeRule.onNodeWithTag("ws_demo_badge").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("control_sheet_switch_system_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("eco_system_selector_screen").assertIsDisplayed()
    }

    @Test
    fun `wholesaler dashboard back press returns to gate`() {
        mountPortal()
        composeRule.onNodeWithTag("eco_enter_wholesaler_preview_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wh_shell_root").assertIsDisplayed()

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("eco_system_selector_screen").assertIsDisplayed()
    }

    @Test
    fun `portal preferences sheet updates theme and motion callbacks`() {
        var selectedTheme: ThemePreference? = null
        var selectedMotion: MotionPreference? = null
        mountPortal(
            onSelectTheme = { selectedTheme = it },
            onSelectMotion = { selectedMotion = it }
        )

        composeRule.onNodeWithTag("eco_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("eco_preferences_sheet").assertIsDisplayed()

        composeRule.onNodeWithTag("eco_theme_pref_DARK").performClick()
        composeRule.onNodeWithTag("eco_motion_pref_AUTO").performClick()
        composeRule.waitForIdle()

        assertEquals(ThemePreference.DARK, selectedTheme)
        assertEquals(MotionPreference.AUTO, selectedMotion)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h740dp-mdpi")
    fun `compact dark mode renders both cards and allows entering pharmacy`() {
        mountPortal(darkTheme = true, themePreference = ThemePreference.DARK)
        composeRule.onNodeWithTag("eco_system_selector_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("eco_enter_pharmacy_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("eco_enter_wholesaler_preview_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("eco_enter_pharmacy_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w700dp-h960dp-mdpi")
    fun `medium light mode renders both cards side by side or stacked cleanly`() {
        mountPortal(darkTheme = false, themePreference = ThemePreference.LIGHT)
        composeRule.onNodeWithTag("eco_system_selector_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("eco_enter_pharmacy_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("eco_enter_wholesaler_preview_button").performScrollTo().assertIsDisplayed()
    }
}
