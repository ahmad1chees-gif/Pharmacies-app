package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.presentation.showcase.modules.admin.PharmacyAdminShowcaseScreen
import com.example.presentation.showcase.modules.inventory.InventoryBatchesShowcaseScreen
import com.example.presentation.showcase.modules.medicines.MedicinesShowcaseScreen
import com.example.presentation.showcase.modules.pos.PosShowcaseScreen
import com.example.presentation.showcase.modules.purchasing.PurchasingSuppliersShowcaseScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class PhaseP2ShowcaseRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `admin showcase toggles alerts and displays role permission matrix`() {
        var visitedId: String? = null
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme {
                PharmacyAdminShowcaseScreen(
                    onMarkVisited = { visitedId = it },
                    onOpenRelatedSection = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        assertEquals("sec_01", visitedId)

        composeTestRule.onNodeWithTag("admin_showcase_list")
            .performScrollToNode(hasTestTag("admin_alert_toggle_alt_01"))
        composeTestRule.onNodeWithTag("admin_alert_toggle_alt_01").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("تمت المراجعة").assertIsDisplayed()

        // Switch to Roles & Permissions tab
        composeTestRule.onNodeWithTag("admin_showcase_list")
            .performScrollToNode(hasTestTag("admin_tab_1"))
        composeTestRule.onNodeWithTag("admin_tab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_showcase_list")
            .performScrollToNode(hasTestTag("admin_permission_matrix"))
        composeTestRule.onNodeWithTag("admin_permission_matrix").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_role_role_cashier").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithText("أمين الصندوق").fetchSemanticsNodes().size >= 2)
    }

    @Test
    fun `medicines showcase filters via search and opens interactive detail sheet`() {
        var visitedId: String? = null
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme {
                MedicinesShowcaseScreen(
                    onMarkVisited = { visitedId = it },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        assertEquals("sec_02", visitedId)

        composeTestRule.onNodeWithTag("medicines_search_input").performTextInput("Amoxicillin")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("medicine_card_med_04").assertIsDisplayed()
        composeTestRule.onNodeWithTag("medicine_card_med_04").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("medicine_detail_sheet").assertIsDisplayed()

        // Increase packs from 1 -> 2 (base units for med_04 = 2 * 2 * 10 = 40)
        composeTestRule.onNodeWithTag("unit_converter_plus").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("40").assertIsDisplayed()
    }

    @Test
    fun `inventory showcase switches to FEFO scenario and updates picked batches`() {
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme {
                InventoryBatchesShowcaseScreen(onMarkVisited = {}, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inventory_tab_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inventory_showcase_list")
            .performScrollToNode(hasTestTag("fefo_pick_B-2601-A"))
        composeTestRule.onNodeWithTag("fefo_pick_B-2601-A").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inventory_showcase_list")
            .performScrollToNode(hasTestTag("fefo_pick_B-2605-C"))
        composeTestRule.onNodeWithTag("fefo_pick_B-2605-C").assertIsDisplayed()
        composeTestRule.onNodeWithText("دفعة B-2409-Q").assertExists()
    }

    @Test
    fun `pos showcase updates cart total, applies discount, and displays return split refund`() {
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme {
                PosShowcaseScreen(onMarkVisited = {}, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        // Initial cart: 2 * 3,000 + 1 * 7,500 = 13,500
        composeTestRule.onNodeWithText("13,500 د.ع").assertIsDisplayed()

        // Increment med_01 -> 3 * 3,000 + 7,500 = 16,500
        composeTestRule.onNodeWithTag("pos_inc_med_01").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("16,500 د.ع").assertIsDisplayed()

        // Open Invoice tab & apply 10% discount -> 14,850
        composeTestRule.onNodeWithTag("pos_open_invoice_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_showcase_list")
            .performScrollToNode(hasTestTag("pos_discount_10"))
        composeTestRule.onNodeWithTag("pos_discount_10").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_showcase_list")
            .performScrollToNode(hasTestTag("pos_invoice_net_total"))
        composeTestRule.onNodeWithText("14,850 د.ع").assertIsDisplayed()

        // Switch to Return scenario tab -> 25,000 refund = 15,000 cash + 10,000 card
        composeTestRule.onNodeWithTag("pos_showcase_list")
            .performScrollToNode(hasTestTag("pos_tab_2"))
        composeTestRule.onNodeWithTag("pos_tab_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("15,000 د.ع").assertIsDisplayed()
        assertTrue(
            "Expected both refund preset chip and proportional card refund row to display 10,000 د.ع",
            composeTestRule.onAllNodesWithText("10,000 د.ع").fetchSemanticsNodes().size >= 2
        )
    }

    @Test
    @Config(sdk = [29], qualifiers = "w412dp-h915dp-xxhdpi")
    fun `purchasing showcase advances PO workflow and computes FOC effective cost on api 29`() {
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme {
                PurchasingSuppliersShowcaseScreen(
                    onMarkVisited = {},
                    onOpenInventorySection = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_detail_card").assertIsDisplayed()

        // Advance PO-2026-104 from GOODS_RECEIVED -> INVOICED
        composeTestRule.onNodeWithTag("purchasing_showcase_list")
            .performScrollToNode(hasTestTag("po_advance_stage_button"))
        composeTestRule.onNodeWithTag("po_advance_stage_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("معاينة أثر المخزون").assertIsDisplayed()

        // Switch to FOC tab -> default 10+2 @ 2,400 => 2,000 د.ع
        composeTestRule.onNodeWithTag("purchasing_showcase_list")
            .performScrollToNode(hasTestTag("purchasing_tab_2"))
        composeTestRule.onNodeWithTag("purchasing_tab_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("purchasing_showcase_list")
            .performScrollToNode(hasTestTag("foc_effective_cost_text"))
        composeTestRule.onNodeWithText("2,000 د.ع").assertIsDisplayed()
    }
}
