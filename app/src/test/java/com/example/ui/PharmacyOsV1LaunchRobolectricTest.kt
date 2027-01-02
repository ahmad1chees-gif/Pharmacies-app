package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pharmacy OS — V1 (Identity & First Impression) verification suite.
 * Verifies direct launch into Pharmacy OS, zero dual-system switcher/wholesaler leakage,
 * clean Arabic commercial branding (no DEMO MODE / R2-R5), and FlowRow quick actions.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PharmacyOsV1LaunchRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `mainActivity launches directly into Pharmacy OS expanded RTL without gate or wholesaler`() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
        composeRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("eco_system_selector_screen").assertDoesNotExist()
        composeRule.onNodeWithTag("eco_card_wholesaler").assertDoesNotExist()
        composeRule.onNodeWithTag("ws_sidebar_switch_system").assertDoesNotExist()
        composeRule.onNodeWithTag("wh_shell_root").assertDoesNotExist()

        assert(composeRule.onAllNodesWithText("Pharmacy OS", substring = true).fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithText("بيئة تجريبية", substring = true).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("DEMO MODE", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("نشط • R", substring = true).fetchSemanticsNodes().size)

        // All 4 quick actions visible via FlowRow
        composeRule.onNodeWithTag("dash_quick_pos").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_quick_inventory").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_quick_purchasing").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_quick_prescriptions").assertIsDisplayed()

        // Control sheet has NO system switcher button
        composeRule.onNodeWithTag("ws_demo_badge").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("demo_control_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("control_sheet_switch_system_button").assertDoesNotExist()
        composeRule.onNodeWithText("بيئة تجريبية • استكشف النظام", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h740dp-mdpi")
    fun `compact phone launches directly into Pharmacy OS with تجريبي badge and no switcher`() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
        composeRule.onNodeWithTag("eco_system_selector_screen").assertDoesNotExist()
        composeRule.onNodeWithTag("ws_demo_badge").assertIsDisplayed()
        composeRule.onNodeWithText("تجريبي", substring = true).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("DEMO", substring = false).fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("dash_quick_pos").assertIsDisplayed()
        composeRule.onNodeWithTag("dash_quick_prescriptions").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w700dp-h960dp-mdpi")
    fun `medium tablet launches directly into Pharmacy OS without gate`() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
        composeRule.onNodeWithTag("eco_system_selector_screen").assertDoesNotExist()
        composeRule.onNodeWithTag("ws_sidebar_switch_system").assertDoesNotExist()
        composeRule.onNodeWithTag("dash_hero_card").assertIsDisplayed()
    }
}
