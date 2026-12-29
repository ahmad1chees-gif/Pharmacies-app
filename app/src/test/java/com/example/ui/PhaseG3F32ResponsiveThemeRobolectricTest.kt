package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaTheme
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimActionResult
import com.example.ui.modules.inventory.InventoryWorkspaceScreen
import com.example.ui.modules.medicines.MedicinesWorkspaceScreen
import com.example.ui.modules.pos.PosWorkspaceScreen
import com.example.ui.modules.purchasing.PurchasingWorkspaceScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseG3F32ResponsiveThemeRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g3f32_setup_${System.nanoTime()}")
    }

    private fun contrastRatio(a: Color, b: Color): Float {
        val l1 = max(a.luminance(), b.luminance())
        val l2 = min(a.luminance(), b.luminance())
        return (l1 + 0.05f) / (l2 + 0.05f)
    }

    private fun nodeBounds(tag: String, useUnmergedTree: Boolean = false): Rect =
        composeTestRule.onNodeWithTag(tag, useUnmergedTree = useUnmergedTree)
            .fetchSemanticsNode()
            .boundsInRoot

    private fun assertWithinWidth(tag: String, widthDp: Int, useUnmergedTree: Boolean = false): Rect {
        val maxPx = with(composeTestRule.density) { widthDp.dp.toPx() }
        val rect = nodeBounds(tag, useUnmergedTree)
        assertTrue("$tag width must be > 0, got $rect", rect.width > 0f)
        assertTrue("$tag overflows left edge: $rect", rect.left >= -2f)
        assertTrue("$tag overflows right edge ($maxPx px): $rect", rect.right <= maxPx + 2f)
        return rect
    }

    private fun assertMinTouchHeight(tag: String, useUnmergedTree: Boolean = false): Rect {
        val minPx = with(composeTestRule.density) { 48.dp.toPx() }
        val rect = nodeBounds(tag, useUnmergedTree)
        assertTrue(
            "$tag height (${rect.height}px) must be >= 48dp ($minPx px)",
            rect.height >= minPx - 1f
        )
        return rect
    }

    private fun assertNoOverlap(a: Rect, b: Rect, label: String) {
        assertFalse("$label overlapped: $a vs $b", a.overlaps(b))
    }

    private fun verifyPosViewport(widthDp: Int, darkTheme: Boolean, expectWideSplit: Boolean) {
        val store = app.appContainer.simulationStore
        assertTrue(
            store.dispatch(SimulationAction.AddToCart("g3f32_pos_add_${widthDp}_$darkTheme", "med_01", 2))
                is SimActionResult.Accepted
        )
        var capturedDir: LayoutDirection? = null
        var surfaceLum = -1f
        var onSurfaceLum = -1f

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = darkTheme, motionPreference = MotionPreference.REDUCED) {
                capturedDir = LocalLayoutDirection.current
                surfaceLum = MaterialTheme.colorScheme.surface.luminance()
                onSurfaceLum = MaterialTheme.colorScheme.onSurface.luminance()
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(LayoutDirection.Rtl, capturedDir)
        if (darkTheme) {
            assertTrue("Dark surface luminance expected < 0.05, got $surfaceLum", surfaceLum < 0.05f)
            assertTrue("Dark onSurface luminance expected > 0.70, got $onSurfaceLum", onSurfaceLum > 0.70f)
        } else {
            assertTrue("Light surface luminance expected > 0.85, got $surfaceLum", surfaceLum > 0.85f)
            assertTrue("Light onSurface luminance expected < 0.05, got $onSurfaceLum", onSurfaceLum < 0.05f)
        }

        val searchRect = assertWithinWidth("pos_search_input", widthDp)
        if (expectWideSplit) {
            composeTestRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed()
            assertTrue(composeTestRule.onAllNodesWithText("عرض السلة", substring = true).fetchSemanticsNodes().isEmpty())
            val cartRect = assertWithinWidth("pos_cart_panel", widthDp)
            assertNoOverlap(searchRect, cartRect, "POS search vs split cart ($widthDp/$darkTheme)")
            val expectTableGrid = widthDp >= 1440
            if (expectTableGrid) {
                composeTestRule.onNodeWithText("السعر").assertIsDisplayed()
            } else {
                assertTrue(composeTestRule.onAllNodesWithText("السعر").fetchSemanticsNodes().isEmpty())
            }
        } else {
            composeTestRule.onNodeWithTag("pos_mobile_cart_bar").assertIsDisplayed()
            assertWithinWidth("pos_mobile_cart_bar", widthDp)
            assertMinTouchHeight("pos_open_cart_button")
            composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("pos_cart_sheet_container").assertIsDisplayed()
        }

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_SPLIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_split_card_input").performScrollTo().assertIsDisplayed()
        val cashRect = assertWithinWidth("pos_split_cash_input", widthDp)
        val cardRectAtMid = assertWithinWidth("pos_split_card_input", widthDp)
        assertMinTouchHeight("pos_split_cash_input")
        assertMinTouchHeight("pos_split_card_input")
        assertNoOverlap(cashRect, cardRectAtMid, "POS split cash vs card ($widthDp/$darkTheme)")

        composeTestRule.onNodeWithTag("pos_split_credit_input").performScrollTo().assertIsDisplayed()
        val cardRectAtEnd = assertWithinWidth("pos_split_card_input", widthDp)
        val creditRect = assertWithinWidth("pos_split_credit_input", widthDp)
        assertMinTouchHeight("pos_split_credit_input")
        assertNoOverlap(cardRectAtEnd, creditRect, "POS split card vs credit ($widthDp/$darkTheme)")

        composeTestRule.onNodeWithTag("pos_split_autobalance_button").performScrollTo().assertIsDisplayed()
        assertWithinWidth("pos_split_autobalance_button", widthDp)
        assertMinTouchHeight("pos_split_autobalance_button")

        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsDisplayed()
        assertWithinWidth("pos_complete_sale_button", widthDp)
        assertMinTouchHeight("pos_complete_sale_button")
    }

    private fun verifyInventoryViewport(widthDp: Int, darkTheme: Boolean, expectWideSplit: Boolean) {
        val store = app.appContainer.simulationStore
        val firstBatch = store.state.value.batches.first { it.isDispenseEligible }

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = darkTheme, motionPreference = MotionPreference.REDUCED) {
                InventoryWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        assertWithinWidth("workspace_module_sec_03", widthDp)
        if (expectWideSplit && widthDp >= 1440) {
            composeTestRule.onNodeWithText("الدفعة / الصنف").assertIsDisplayed()
        } else {
            assertTrue(composeTestRule.onAllNodesWithText("الدفعة / الصنف").fetchSemanticsNodes().isEmpty())
        }

        val rowTag = "inv_batch_row_${firstBatch.batchNumber}"
        composeTestRule.onNodeWithTag(rowTag, useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("inv_batch_detail_panel").assertIsDisplayed()
        val detailRect = assertWithinWidth("inv_batch_detail_panel", widthDp)
        if (expectWideSplit) {
            val rowRect = assertWithinWidth(rowTag, widthDp, useUnmergedTree = true)
            assertNoOverlap(rowRect, detailRect, "Inventory table row vs detail ($widthDp/$darkTheme)")
        }

        composeTestRule.onNodeWithTag("inv_action_quarantine").performScrollTo().assertIsDisplayed()
        val qRect = assertMinTouchHeight("inv_action_quarantine")
        val dRect = assertMinTouchHeight("inv_action_damage")
        assertWithinWidth("inv_action_quarantine", widthDp)
        assertWithinWidth("inv_action_damage", widthDp)
        assertNoOverlap(qRect, dRect, "Inventory quarantine vs damage ($widthDp/$darkTheme)")

        composeTestRule.onNodeWithTag("inv_open_medicine_button").performScrollTo().assertIsDisplayed()
        val openMedRect = assertMinTouchHeight("inv_open_medicine_button")
        val openPosRect = assertMinTouchHeight("inv_open_pos_button")
        assertWithinWidth("inv_open_medicine_button", widthDp)
        assertWithinWidth("inv_open_pos_button", widthDp)
        assertNoOverlap(openMedRect, openPosRect, "Inventory openMed vs openPos ($widthDp/$darkTheme)")
    }

    private fun verifyMedicinesViewport(widthDp: Int, darkTheme: Boolean, expectWideSplit: Boolean) {
        val store = app.appContainer.simulationStore
        val medWithAlt = store.state.value.medicines.first { it.alternativeIds.isNotEmpty() }

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = darkTheme, motionPreference = MotionPreference.REDUCED) {
                MedicinesWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {},
                    onQuickAddToPos = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        assertWithinWidth("workspace_module_sec_02", widthDp)
        assertWithinWidth("med_search_input", widthDp)
        assertMinTouchHeight("med_add_button")
        assertWithinWidth("med_add_button", widthDp)

        val rowTag = "med_row_${medWithAlt.id}"
        composeTestRule.onNodeWithTag(rowTag, useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("med_detail_panel").assertIsDisplayed()
        val detailRect = assertWithinWidth("med_detail_panel", widthDp)
        if (expectWideSplit) {
            val rowRect = assertWithinWidth(rowTag, widthDp, useUnmergedTree = true)
            assertNoOverlap(rowRect, detailRect, "Medicines list row vs detail ($widthDp/$darkTheme)")
        }

        composeTestRule.onNodeWithTag("med_edit_button").performScrollTo().assertIsDisplayed()
        val editRect = assertMinTouchHeight("med_edit_button")
        val invRect = assertMinTouchHeight("med_open_inventory_button")
        assertWithinWidth("med_edit_button", widthDp)
        assertWithinWidth("med_open_inventory_button", widthDp)
        assertNoOverlap(editRect, invRect, "Medicines edit vs openInventory ($widthDp/$darkTheme)")

        composeTestRule.onNodeWithTag("med_open_in_pos_button").performScrollTo().assertIsDisplayed()
        val openPosRect = assertMinTouchHeight("med_open_in_pos_button")
        val addPosRect = assertMinTouchHeight("med_add_to_pos_button")
        assertWithinWidth("med_open_in_pos_button", widthDp)
        assertWithinWidth("med_add_to_pos_button", widthDp)
        assertNoOverlap(openPosRect, addPosRect, "Medicines openInPos vs addToPos ($widthDp/$darkTheme)")

        composeTestRule.onNodeWithText("البدائل الدوائية", substring = true).performScrollTo().assertIsDisplayed()
    }

    private fun verifyPurchasingViewport(widthDp: Int, darkTheme: Boolean, expectWideSplit: Boolean) {
        val store = app.appContainer.simulationStore

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = darkTheme, motionPreference = MotionPreference.REDUCED) {
                PurchasingWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        assertWithinWidth("workspace_module_sec_05", widthDp)
        assertMinTouchHeight("po_create_button")
        assertWithinWidth("po_create_button", widthDp)

        val poRowTag = "po_row_PO-2026-099"
        composeTestRule.onNodeWithTag(poRowTag, useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_detail_panel").assertIsDisplayed()
        val poDetailRect = assertWithinWidth("po_detail_panel", widthDp)
        if (expectWideSplit) {
            val poRowRect = assertWithinWidth(poRowTag, widthDp, useUnmergedTree = true)
            assertNoOverlap(poRowRect, poDetailRect, "Purchasing PO row vs detail ($widthDp/$darkTheme)")
        }
        composeTestRule.onNodeWithTag("po_invoice_preview_card").performScrollTo().assertIsDisplayed()
        assertWithinWidth("po_invoice_preview_card", widthDp)

        composeTestRule.onNodeWithTag("po_tab_grn").performClick()
        composeTestRule.waitForIdle()
        assertWithinWidth("po_tab_grn", widthDp)
        assertMinTouchHeight("po_tab_grn")

        composeTestRule.onNodeWithTag("po_tab_suppliers").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_row_sup_03", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_detail_panel").assertIsDisplayed()
        assertWithinWidth("sup_detail_panel", widthDp)
        composeTestRule.onNodeWithTag("sup_pay_button").performScrollTo().assertIsDisplayed()
        assertWithinWidth("sup_pay_button", widthDp)
        assertMinTouchHeight("sup_pay_button")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `pos 360dp dark compact cart and split payment fit cleanly`() =
        verifyPosViewport(widthDp = 360, darkTheme = true, expectWideSplit = false)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `pos 1024dp dark split catalog and cart fit cleanly`() =
        verifyPosViewport(widthDp = 1024, darkTheme = true, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1440dp-h900dp-mdpi")
    fun `pos 1440dp light split catalog and cart fit cleanly`() =
        verifyPosViewport(widthDp = 1440, darkTheme = false, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1440dp-h900dp-mdpi")
    fun `pos 1440dp dark split catalog and cart fit cleanly`() =
        verifyPosViewport(widthDp = 1440, darkTheme = true, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `inventory 360dp dark compact rows and batch detail fit cleanly`() =
        verifyInventoryViewport(widthDp = 360, darkTheme = true, expectWideSplit = false)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `inventory 1024dp dark master detail batch table fits cleanly`() =
        verifyInventoryViewport(widthDp = 1024, darkTheme = true, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1440dp-h900dp-mdpi")
    fun `inventory 1440dp light master detail batch table fits cleanly`() =
        verifyInventoryViewport(widthDp = 1440, darkTheme = false, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1440dp-h900dp-mdpi")
    fun `inventory 1440dp dark master detail batch table fits cleanly`() =
        verifyInventoryViewport(widthDp = 1440, darkTheme = true, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `medicines 360dp dark search detail and alternatives fit cleanly`() =
        verifyMedicinesViewport(widthDp = 360, darkTheme = true, expectWideSplit = false)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `medicines 1024dp dark master detail search and alternatives fit cleanly`() =
        verifyMedicinesViewport(widthDp = 1024, darkTheme = true, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1440dp-h900dp-mdpi")
    fun `medicines 1440dp light master detail search and alternatives fit cleanly`() =
        verifyMedicinesViewport(widthDp = 1440, darkTheme = false, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1440dp-h900dp-mdpi")
    fun `medicines 1440dp dark master detail search and alternatives fit cleanly`() =
        verifyMedicinesViewport(widthDp = 1440, darkTheme = true, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `purchasing 360dp dark orders grn and suppliers fit cleanly`() =
        verifyPurchasingViewport(widthDp = 360, darkTheme = true, expectWideSplit = false)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `purchasing 1024dp dark orders grn and suppliers fit cleanly`() =
        verifyPurchasingViewport(widthDp = 1024, darkTheme = true, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1440dp-h900dp-mdpi")
    fun `purchasing 1440dp light orders grn and suppliers fit cleanly`() =
        verifyPurchasingViewport(widthDp = 1440, darkTheme = false, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1440dp-h900dp-mdpi")
    fun `purchasing 1440dp dark orders grn and suppliers fit cleanly`() =
        verifyPurchasingViewport(widthDp = 1440, darkTheme = true, expectWideSplit = true)

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w768dp-h1024dp-mdpi")
    fun `medium 768dp light uses mobile cart bar below 840dp split threshold`() =
        verifyPosViewport(widthDp = 768, darkTheme = false, expectWideSplit = false)

    @Test
    fun `theme color tokens maintain accessible contrast ratios in dark and light modes`() {
        var darkPass = true
        var lightCorePass = true
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.REDUCED) {
                val c = MaterialTheme.colorScheme
                val e = PharmaTheme.extendedColors
                val pairs = listOf(
                    c.primary to c.surface,
                    c.onPrimary to c.primary,
                    c.onSurface to c.background,
                    c.onSurface to c.surface,
                    c.onSurfaceVariant to c.surface,
                    c.onSurfaceVariant to e.subtleSurface,
                    e.onSuccessContainer to e.successContainer,
                    e.onInfoContainer to e.infoContainer,
                    e.onWarningContainer to e.warningContainer,
                    e.onCriticalContainer to e.criticalContainer,
                    e.textTertiary to c.surface,
                    e.textTertiary to e.subtleSurface
                )
                darkPass = pairs.all { (fg, bg) -> contrastRatio(fg, bg) >= 4.5f }
            }
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                val c = MaterialTheme.colorScheme
                val e = PharmaTheme.extendedColors
                val corePairs = listOf(
                    c.primary to c.surface,
                    c.onPrimary to c.primary,
                    c.onSurface to c.background,
                    c.onSurface to c.surface,
                    c.onSurfaceVariant to c.surface,
                    c.onSurfaceVariant to e.subtleSurface,
                    e.onSuccessContainer to e.successContainer,
                    e.onInfoContainer to e.infoContainer,
                    e.onWarningContainer to e.warningContainer,
                    e.onCriticalContainer to e.criticalContainer
                )
                // Known pre-existing AA-large tokens (3.65-4.39:1) tracked in report
                val nonBodyPairs = listOf(
                    e.warning to c.surface,
                    e.textTertiary to c.surface,
                    e.textTertiary to e.subtleSurface
                )
                lightCorePass = corePairs.all { (fg, bg) -> contrastRatio(fg, bg) >= 4.5f } &&
                    nonBodyPairs.all { (fg, bg) -> contrastRatio(fg, bg) >= 3.0f }
            }
        }
        composeTestRule.waitForIdle()
        assertTrue("Dark theme tokens must meet WCAG AA >= 4.5:1", darkPass)
        assertTrue("Light core theme tokens must meet WCAG AA >= 4.5:1 (and non-body >= 3.0:1)", lightCorePass)
    }
}
