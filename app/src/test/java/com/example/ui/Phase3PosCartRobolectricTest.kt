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
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPaymentMode
import com.example.ui.modules.pos.PosWorkspaceScreen
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertEquals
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
class Phase3PosCartRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("phase3_setup_${System.nanoTime()}")
    }

    private fun seedTwoOtcItems(med1Qty: Int = 2, med2Qty: Int = 1) {
        val store = app.appContainer.simulationStore
        repeat(med1Qty) { idx ->
            store.dispatch(SimulationAction.AddToCart("p3_add_m1_$idx", "med_01", 1))
        }
        repeat(med2Qty) { idx ->
            store.dispatch(SimulationAction.AddToCart("p3_add_m2_$idx", "med_02", 1))
        }
    }

    private fun assertPillText(tag: String, expected: String) {
        composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)
            .assertIsDisplayed()
            .onChild()
            .assertTextContains(expected)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-xhdpi")
    fun `1 distinct medicines and total units stay clearly separated in header summary and mobile bar`() {
        val store = app.appContainer.simulationStore
        seedTwoOtcItems(med1Qty = 2, med2Qty = 1)
        val totals = SimulationSelectors.cartTotals(store.state.value)
        assertEquals(2, store.state.value.activeCart.size)
        assertEquals(3, totals.itemCount)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        // Mobile floating cart bar distinguishes distinct medicines from total units
        assertPillText("pos_mobile_distinct_count", "الأصناف: 2")
        assertPillText("pos_mobile_total_units", "3 عبوة")

        // Shift strip pill clearly labels units instead of ambiguous count
        composeTestRule.onNodeWithTag("pos_shift_status_strip")
            .assertIsDisplayed()

        // Open mobile cart sheet and verify header pills + summary box counts
        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()

        assertPillText("pos_cart_distinct_count", "الأصناف: 2")
        assertPillText("pos_cart_total_units", "الكمية الإجمالية: 3 عبوة")

        composeTestRule.onNodeWithTag("pos_cart_summary_distinct")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("الأصناف: 2")
        composeTestRule.onNodeWithTag("pos_cart_summary_units")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("الكمية الإجمالية: 3 عبوة")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `2 cart row displays exact unit price pack name quantity and line total`() {
        val store = app.appContainer.simulationStore
        seedTwoOtcItems(med1Qty = 2, med2Qty = 1)
        val med1 = store.state.value.medicines.first { it.id == "med_01" }
        val med2 = store.state.value.medicines.first { it.id == "med_02" }

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        val expectedUnit1 = SimulationCalculators.formatIqd(med1.salePriceIqd)
        val expectedLine1 = SimulationCalculators.formatIqd(med1.salePriceIqd * 2)
        val expectedUnit2 = SimulationCalculators.formatIqd(med2.salePriceIqd)
        val expectedLine2 = SimulationCalculators.formatIqd(med2.salePriceIqd)

        composeTestRule.onNodeWithTag("pos_cart_unit_price_med_01")
            .assertIsDisplayed()
            .assertTextContains("سعر الوحدة: $expectedUnit1 / ${med1.unitSpec.packName}")
        composeTestRule.onNodeWithTag("pos_cart_qty_med_01")
            .assertIsDisplayed()
            .assertTextContains("× 2")
        composeTestRule.onNodeWithTag("pos_cart_line_total_med_01")
            .assertIsDisplayed()
            .assertTextContains("الإجمالي: $expectedLine1")

        composeTestRule.onNodeWithTag("pos_cart_unit_price_med_02")
            .assertIsDisplayed()
            .assertTextContains("سعر الوحدة: $expectedUnit2 / ${med2.unitSpec.packName}")
        composeTestRule.onNodeWithTag("pos_cart_qty_med_02")
            .assertIsDisplayed()
            .assertTextContains("× 1")
        composeTestRule.onNodeWithTag("pos_cart_line_total_med_02")
            .assertIsDisplayed()
            .assertTextContains("الإجمالي: $expectedLine2")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `3 incrementing quantity updates line total units and net total without changing unit price or distinct count`() {
        val store = app.appContainer.simulationStore
        seedTwoOtcItems(med1Qty = 2, med2Qty = 1)
        val med1 = store.state.value.medicines.first { it.id == "med_01" }
        val unitPriceText = SimulationCalculators.formatIqd(med1.salePriceIqd)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_cart_inc_med_01").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val totals = SimulationSelectors.cartTotals(store.state.value)
        assertEquals(2, store.state.value.activeCart.size)
        assertEquals(4, totals.itemCount)

        assertPillText("pos_cart_distinct_count", "الأصناف: 2")
        assertPillText("pos_cart_total_units", "الكمية الإجمالية: 4 عبوة")
        composeTestRule.onNodeWithTag("pos_cart_unit_price_med_01")
            .assertTextContains("سعر الوحدة: $unitPriceText / ${med1.unitSpec.packName}")
        composeTestRule.onNodeWithTag("pos_cart_qty_med_01").assertTextContains("× 3")
        composeTestRule.onNodeWithTag("pos_cart_line_total_med_01")
            .assertTextContains("الإجمالي: ${SimulationCalculators.formatIqd(med1.salePriceIqd * 3)}")
        composeTestRule.onNodeWithTag("pos_net_total", useUnmergedTree = true)
            .performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(totals.netTotalIqd))
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `4 decrementing quantity updates line total units and net total accurately`() {
        val store = app.appContainer.simulationStore
        seedTwoOtcItems(med1Qty = 2, med2Qty = 1)
        val med1 = store.state.value.medicines.first { it.id == "med_01" }

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_cart_dec_med_01").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val afterFirstDec = SimulationSelectors.cartTotals(store.state.value)
        assertEquals(2, store.state.value.activeCart.size)
        assertEquals(2, afterFirstDec.itemCount)

        assertPillText("pos_cart_distinct_count", "الأصناف: 2")
        assertPillText("pos_cart_total_units", "الكمية الإجمالية: 2 عبوة")
        composeTestRule.onNodeWithTag("pos_cart_qty_med_01").assertTextContains("× 1")
        composeTestRule.onNodeWithTag("pos_cart_line_total_med_01")
            .assertTextContains("الإجمالي: ${SimulationCalculators.formatIqd(med1.salePriceIqd)}")
        composeTestRule.onNodeWithTag("pos_net_total", useUnmergedTree = true)
            .performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(afterFirstDec.netTotalIqd))

        // Decrementing from 1 removes that distinct medicine line cleanly
        composeTestRule.onNodeWithTag("pos_cart_dec_med_01").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val afterSecondDec = SimulationSelectors.cartTotals(store.state.value)
        assertEquals(1, store.state.value.activeCart.size)
        assertEquals(1, afterSecondDec.itemCount)
        composeTestRule.onNodeWithTag("pos_cart_distinct_count", useUnmergedTree = true).performScrollTo()
        assertPillText("pos_cart_distinct_count", "الأصناف: 1")
        assertPillText("pos_cart_total_units", "الكمية الإجمالية: 1 عبوة")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `5 deleting item removes line and recalculates counts subtotal and final total`() {
        val store = app.appContainer.simulationStore
        seedTwoOtcItems(med1Qty = 2, med2Qty = 1)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_cart_rm_med_01").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val totals = SimulationSelectors.cartTotals(store.state.value)
        assertEquals(1, store.state.value.activeCart.size)
        assertEquals(1, totals.itemCount)

        composeTestRule.onNodeWithTag("pos_cart_line_med_01").assertDoesNotExist()
        assertPillText("pos_cart_distinct_count", "الأصناف: 1")
        assertPillText("pos_cart_total_units", "الكمية الإجمالية: 1 عبوة")
        composeTestRule.onNodeWithTag("pos_cart_subtotal")
            .performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(totals.subtotalIqd))
        composeTestRule.onNodeWithTag("pos_net_total", useUnmergedTree = true)
            .performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(totals.netTotalIqd))
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `6 applying discount displays subtotal discount deduction and exact engine final total`() {
        val store = app.appContainer.simulationStore
        seedTwoOtcItems(med1Qty = 2, med2Qty = 2)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        // Initially no discount row
        composeTestRule.onNodeWithTag("pos_cart_discount_amount").assertDoesNotExist()

        // Apply 10% discount via UI chip
        composeTestRule.onNodeWithText("10%").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val totals = SimulationSelectors.cartTotals(store.state.value)
        assertEquals(10, store.state.value.cartDiscountPercent)
        assertTrue(totals.discountIqd > 0)

        composeTestRule.onNodeWithTag("pos_cart_subtotal")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains(SimulationCalculators.formatIqd(totals.subtotalIqd))
        composeTestRule.onNodeWithTag("pos_cart_discount_amount")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("-${SimulationCalculators.formatIqd(totals.discountIqd)}")
        composeTestRule.onNodeWithTag("pos_net_total", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains(SimulationCalculators.formatIqd(totals.netTotalIqd))
        composeTestRule.onNodeWithText("الإجمالي النهائي").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-xhdpi")
    fun `7 phone 360dp cart row keeps text prices and 48dp controls strictly non overlapping`() {
        val store = app.appContainer.simulationStore
        val density = composeTestRule.density.density
        store.dispatch(SimulationAction.AddToCart("p3_360_m1", "med_01", 2))
        val med1 = store.state.value.medicines.first { it.id == "med_01" }

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()

        val nameBounds = composeTestRule.onNode(
            hasText(med1.tradeName, substring = false) and hasAnyAncestor(hasTestTag("pos_cart_line_med_01"))
        ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val unitBounds = composeTestRule.onNodeWithTag("pos_cart_unit_price_med_01")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val qtyBounds = composeTestRule.onNodeWithTag("pos_cart_qty_med_01")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val lineTotalBounds = composeTestRule.onNodeWithTag("pos_cart_line_total_med_01")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val decNode = composeTestRule.onNodeWithTag("pos_cart_dec_med_01").assertIsDisplayed().fetchSemanticsNode()
        val incNode = composeTestRule.onNodeWithTag("pos_cart_inc_med_01").assertIsDisplayed().fetchSemanticsNode()
        val medBtnNode = composeTestRule.onNodeWithTag("pos_cart_med_med_01").assertIsDisplayed().fetchSemanticsNode()
        val invBtnNode = composeTestRule.onNodeWithTag("pos_cart_inv_med_01").assertIsDisplayed().fetchSemanticsNode()
        val rmBtnNode = composeTestRule.onNodeWithTag("pos_cart_rm_med_01").assertIsDisplayed().fetchSemanticsNode()

        val decBounds = decNode.boundsInRoot
        val incBounds = incNode.boundsInRoot
        val medBtnBounds = medBtnNode.boundsInRoot
        val invBtnBounds = invBtnNode.boundsInRoot
        val rmBtnBounds = rmBtnNode.boundsInRoot

        // Touch target guarantees >= 48dp via Material3 touchBoundsInRoot on all cart row action buttons
        listOf(
            "dec" to decNode,
            "inc" to incNode,
            "med" to medBtnNode,
            "inv" to invBtnNode,
            "rm" to rmBtnNode
        ).forEach { (label, node) ->
            val tb = node.touchBoundsInRoot
            val w = (tb.right - tb.left) / density
            val h = (tb.bottom - tb.top) / density
            assertTrue("Cart action $label touch target width must be >= 48dp, got $w", w >= 47.5f)
            assertTrue("Cart action $label touch target height must be >= 48dp, got $h", h >= 47.5f)
        }

        // Strict non-overlap across Row 1, Row 2, and Row 3
        assertFalse("Trade name overlaps unit price", nameBounds.overlaps(unitBounds))
        assertFalse("Trade name overlaps line total", nameBounds.overlaps(lineTotalBounds))
        assertFalse("Unit price overlaps quantity badge", unitBounds.overlaps(qtyBounds))
        assertFalse("Unit price overlaps line total", unitBounds.overlaps(lineTotalBounds))
        assertFalse("Line total overlaps stepper dec", lineTotalBounds.overlaps(decBounds))
        assertFalse("Line total overlaps delete button", lineTotalBounds.overlaps(rmBtnBounds))
        assertFalse("Stepper dec overlaps inc", decBounds.overlaps(incBounds))
        assertFalse("Stepper inc overlaps med info", incBounds.overlaps(medBtnBounds))
        assertFalse("Med info overlaps inv", medBtnBounds.overlaps(invBtnBounds))
        assertFalse("Inv overlaps delete", invBtnBounds.overlaps(rmBtnBounds))
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `8 tablet 1024dp shell renders spacious cart panel with distinct counts unit prices and zero overlap`() {
        val store = app.appContainer.simulationStore
        val density = composeTestRule.density.density
        seedTwoOtcItems(med1Qty = 2, med2Qty = 1)

        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.LIGHT,
                    onSelectTheme = {},
                    motionPreference = MotionPreference.REDUCED
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ws_nav_sec_04").performClick()
        composeTestRule.waitForIdle()

        val cartPanel = composeTestRule.onNodeWithTag("pos_cart_panel")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val cartWidthDp = (cartPanel.right - cartPanel.left) / density
        assertTrue("Tablet cart panel must remain >= 360dp, got $cartWidthDp", cartWidthDp >= 359.5f)

        assertPillText("pos_cart_distinct_count", "الأصناف: 2")
        assertPillText("pos_cart_total_units", "الكمية الإجمالية: 3 عبوة")

        val unitBounds = composeTestRule.onNodeWithTag("pos_cart_unit_price_med_01")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val totalBounds = composeTestRule.onNodeWithTag("pos_cart_line_total_med_01")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val decBounds = composeTestRule.onNodeWithTag("pos_cart_dec_med_01")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val rmBounds = composeTestRule.onNodeWithTag("pos_cart_rm_med_01")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot

        assertFalse("Tablet unit price overlaps line total", unitBounds.overlaps(totalBounds))
        assertFalse("Tablet line total overlaps stepper", totalBounds.overlaps(decBounds))
        assertFalse("Tablet line total overlaps delete button", totalBounds.overlaps(rmBounds))
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-xhdpi")
    fun `9 payment draft survives mobile cart sheet dismiss and reopen`() {
        val store = app.appContainer.simulationStore
        seedTwoOtcItems(med1Qty = 1, med2Qty = 1)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        // Open sheet, select CREDIT, enter customer reference
        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input")
            .performScrollTo()
            .performTextInput("صيدلية الأمل")
        composeTestRule.waitForIdle()

        // Dismiss sheet and reopen
        composeTestRule.onNodeWithTag("pos_cart_sheet_container").performTouchInput { swipeDown() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()

        // Verify payment draft stayed intact
        composeTestRule.onNodeWithTag("pos_credit_customer_input")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("صيدلية الأمل")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `10 double tap and replay sale protection remains intact after cart row refactor`() {
        val store = app.appContainer.simulationStore
        seedTwoOtcItems(med1Qty = 1, med2Qty = 0)
        val beforeInvoices = store.state.value.invoices.size
        val capturedEventIds = mutableListOf<String>()

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { action ->
                        if (action is SimulationAction.CompleteSale) {
                            capturedEventIds += action.eventId
                        }
                        store.dispatch(action)
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, capturedEventIds.size)
        assertEquals(beforeInvoices + 1, store.state.value.invoices.size)

        val replayResult = store.dispatch(
            SimulationAction.CompleteSale(
                eventId = capturedEventIds.first(),
                paymentMode = SimPaymentMode.CASH,
                customAllocation = null
            )
        )
        assertTrue("Replayed CompleteSale eventId must be rejected (AUD-03)", replayResult is SimActionResult.Rejected)
        assertEquals(beforeInvoices + 1, store.state.value.invoices.size)
    }
}
