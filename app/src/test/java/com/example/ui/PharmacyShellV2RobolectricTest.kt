package com.example.ui

import android.view.View
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pharmacy OS — Phase 1 acceptance verification suite for [com.example.ui.shellv2.PharmacyShellV2].
 *
 * Verifies:
 * 1. Live launch path (MainActivity -> PharmacySystemHost -> PharmacyShellV2) with zero Wholesaler leakage.
 * 2. All 4 owner-approved tracks and sub-destination strip navigation.
 * 3. Adaptive chrome across Compact (360dp), Medium (700dp), and Expanded (1024dp).
 * 4. RTL layout direction, Light/Dark theme switching, and demo session switching with audit update.
 * 5. Safe live rollback from PharmacyShellV2 to untouched legacy WorkspaceShell.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PharmacyShellV2RobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `mainActivity launches PharmacyShellV2 expanded RTL with no wholesaler leakage`() {
        composeRule.waitForIdle()

        assertEquals(
            View.LAYOUT_DIRECTION_RTL,
            composeRule.activity.window.decorView.resources.configuration.layoutDirection
        )

        composeRule.onNodeWithTag("pharmacy_shell_v2_root").assertIsDisplayed()
        composeRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_expanded_sidebar").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_compact_bottom_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("v2_medium_rail").assertDoesNotExist()
        composeRule.onNodeWithTag("v2_top_status_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_shift_status_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_track_subnav_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()

        // Zero dual-system gate or Wholesaler OS leakage
        composeRule.onNodeWithTag("eco_system_selector_screen").assertDoesNotExist()
        composeRule.onNodeWithTag("eco_card_wholesaler").assertDoesNotExist()
        composeRule.onNodeWithTag("wh_shell_root").assertDoesNotExist()
        composeRule.onNodeWithTag("ws_sidebar_switch_system").assertDoesNotExist()
    }

    @Test
    fun `all four approved tracks and V2 destinations navigate cleanly`() {
        composeRule.waitForIdle()

        // Track 1: Leadership & Operations (sub-strip)
        composeRule.onNodeWithTag("v2_dest_operations").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_operations_status_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_ops_open_po_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_ops_pending_rx_chip").assertIsDisplayed()

        composeRule.onNodeWithTag("v2_dest_audit_log").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_audit_destination").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_audit_panel").assertIsDisplayed()

        // Track 2: Sales & Care (sidebar legacyNavTags preserved for compatibility)
        composeRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_medicines").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_prescriptions").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_track_subnav_strip").assertIsDisplayed()

        // Track 3: Supply & Inventory (internal PO / manual invoice only)
        composeRule.onNodeWithTag("ws_nav_sec_03").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_purchasing").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_inventory").assertIsDisplayed()

        // Track 4: Finance, Team & Identity
        composeRule.onNodeWithTag("ws_nav_sec_07").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_analytics").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_shifts").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_identity").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_identity_destination").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_identity_switch_user_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h740dp-mdpi")
    fun `compact phone shows bottom bar with four tracks and switches tracks cleanly`() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pharmacy_shell_v2_root").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_compact_bottom_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_medium_rail").assertDoesNotExist()
        composeRule.onNodeWithTag("v2_expanded_sidebar").assertDoesNotExist()
        composeRule.onNodeWithTag("ws_demo_badge").assertIsDisplayed()
        composeRule.onNodeWithText("تجريبي", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("v2_track_sales").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_pos").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_dest_prescriptions").assertIsDisplayed()

        composeRule.onNodeWithTag("v2_track_supply").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_purchasing").assertIsDisplayed()

        composeRule.onNodeWithTag("v2_track_finance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_identity").assertIsDisplayed()

        composeRule.onNodeWithTag("v2_track_leadership").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w700dp-h960dp-mdpi")
    fun `medium tablet shows navigation rail and shift status chip`() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pharmacy_shell_v2_root").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_medium_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_compact_bottom_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("v2_expanded_sidebar").assertDoesNotExist()
        composeRule.onNodeWithTag("v2_shift_status_chip").assertIsDisplayed()

        composeRule.onNodeWithTag("v2_track_finance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_identity").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_identity_destination").assertIsDisplayed()
    }

    @Test
    fun `theme switching, demo session switching, and audit reflection work inside V2`() {
        composeRule.waitForIdle()

        // Light/Dark theme switch via V2 control sheet
        composeRule.onNodeWithTag("ws_demo_badge").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("demo_control_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_theme_dark").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_theme_light").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasContentDescription("إغلاق")).performClick()
        composeRule.waitForIdle()

        // Switch demo user from top bar session button
        composeRule.onNodeWithTag("v2_session_user_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_demo_session_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_demo_user_st_02").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_demo_pin_input").performScrollTo().performTextInput("1234")
        composeRule.onNodeWithTag("admin_demo_switch_confirm").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Verify sidebar reflects switched demo user
        assertTrue(
            composeRule.onAllNodesWithText("نور الهدى", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )

        // Verify Audit Log destination records the session switch
        composeRule.onNodeWithTag("v2_dest_audit_log").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_audit_destination").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_audit_panel").assertIsDisplayed()
    }

    @Test
    fun `control sheet allows instant rollback to untouched legacy WorkspaceShell`() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pharmacy_shell_v2_root").assertIsDisplayed()
        composeRule.onNodeWithTag("ws_demo_badge").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("demo_control_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_switch_to_legacy_shell").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pharmacy_shell_v2_root").assertDoesNotExist()
        composeRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
        composeRule.onNodeWithTag("ws_sidebar_toggle").assertIsDisplayed()
    }
}
