package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimMedicineCategory
import com.example.ui.modules.pos.PosWorkspaceScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pharmacy OS — V3 (POS Experience & Sales Flow Polish) verification suite.
 * Verifies real interactive end-to-end POS flows across Compact/Medium/Expanded RTL & Light/Dark:
 * - Compact category LazyRow + empty-filter one-tap recovery ("عرض جميع الأصناف")
 * - Adaptive mobile cart bar CTA ("عرض السلة" when empty -> "مراجعة السلة والدفع" with items)
 * - Iraqi Dinar quick cash preset chips (1,000 / 5,000 / 10,000 / 25,000 / 50,000) without clipping
 * - Cart -> Checkout -> Back to Cart -> Complete Sale -> Receipt Sheet close flow
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PharmacyOsV3PosPolishRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("v3_pos_${System.nanoTime()}")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h740dp-mdpi")
    fun `compact RTL dark phone verifies empty reset, adaptive cart CTA, IQD presets, and full sale flow`() {
        val store = app.appContainer.simulationStore
        val otcMed = store.state.value.medicines.first {
            !it.requiresPrescription && SimulationSelectors.sellableStockFor(store.state.value, it.id) >= 3
        }
        val beforeInvoices = store.state.value.invoices.size

        composeRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeRule.waitForIdle()

        // 1. Category LazyRow visible inside root bounds
        val rootBounds = composeRule.onNodeWithTag("workspace_module_sec_04").fetchSemanticsNode().boundsInRoot
        val catBounds = composeRule.onNodeWithTag("pos_category_chips").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Category chips clipped", catBounds.left >= rootBounds.left - 1f && catBounds.right <= rootBounds.right + 1f)

        // 2. Empty cart CTA says "عرض السلة"
        composeRule.onNodeWithText("عرض السلة").assertIsDisplayed()

        // 3. Non-matching search shows empty state with one-tap reset
        composeRule.onNodeWithTag("pos_search_input").performTextInput("zzz_not_found_999")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_catalog_empty_state").assertIsDisplayed()
        composeRule.onNodeWithText("عرض جميع الأصناف").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // 4. Add OTC medicine and check CTA changes to "مراجعة السلة والدفع"
        composeRule.onNodeWithTag("pos_catalog_list").performScrollToNode(hasTestTag("pos_add_${otcMed.id}"))
        composeRule.onNodeWithTag("pos_add_${otcMed.id}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("مراجعة السلة والدفع").assertIsDisplayed()

        // 5. Open mobile cart sheet, increment quantity, proceed to checkout
        composeRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_cart_sheet_container").assertIsDisplayed()
        composeRule.onNodeWithTag("pos_cart_inc_${otcMed.id}").performScrollTo().performClick()
        composeRule.waitForIdle()

        val expectedNet = SimulationSelectors.cartTotals(store.state.value).netTotalIqd
        assertEquals(otcMed.salePriceIqd * 2, expectedNet)
        composeRule.onNodeWithTag("pos_net_total").performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(expectedNet))

        composeRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 6. All 5 IQD presets rendered inside sheet bounds without horizontal clipping
        val sheetBounds = composeRule.onNodeWithTag("pos_cart_sheet_container").fetchSemanticsNode().boundsInRoot
        val presets = listOf(1_000, 5_000, 10_000, 25_000, 50_000)
        presets.forEach { amt ->
            val b = composeRule.onNodeWithTag("pos_cash_preset_$amt")
                .performScrollTo()
                .assertIsDisplayed()
                .fetchSemanticsNode()
                .boundsInRoot
            assertTrue("Preset $amt clipped horizontally", b.left >= sheetBounds.left - 1f && b.right <= sheetBounds.right + 1f)
        }

        // 7. Tap 25,000 IQD preset -> verify illustrative change or shortfall
        composeRule.onNodeWithTag("pos_cash_preset_25000").performScrollTo().performClick()
        composeRule.waitForIdle()
        val delta25k = kotlin.math.abs(25_000 - expectedNet)
        composeRule.onNodeWithTag("pos_cash_change_amount").performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(delta25k))

        // 8. Clear preset chip works cleanly
        composeRule.onNodeWithTag("pos_cash_clear_chip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_cash_change_preview").assertDoesNotExist()

        // 9. Back to cart preserves item, then back to checkout and complete sale
        composeRule.onNodeWithTag("pos_back_to_cart_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_cart_line_${otcMed.id}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()

        assertEquals(beforeInvoices + 1, store.state.value.invoices.size)
        composeRule.onNodeWithTag("pos_issued_receipt_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("pos_receipt_new_sale_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_issued_receipt_sheet").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w700dp-h960dp-mdpi")
    fun `medium RTL light tablet filters by category and preserves draft when dismissing cart sheet`() {
        val store = app.appContainer.simulationStore
        val painMed = store.state.value.medicines.first {
            !it.requiresPrescription &&
                it.category == SimMedicineCategory.PAIN_RELIEF &&
                SimulationSelectors.sellableStockFor(store.state.value, it.id) >= 1
        }

        composeRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pos_cat_chip_${SimMedicineCategory.PAIN_RELIEF.name}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_catalog_list").performScrollToNode(hasTestTag("pos_add_${painMed.id}"))
        composeRule.onNodeWithTag("pos_add_${painMed.id}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_cash_preset_10000").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Dismiss sheet and reopen — draft preset stays selected
        composeRule.onNodeWithTag("pos_cart_sheet_container").performTouchInput { swipeDown() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_cash_iqd_presets").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pos_cash_received_input").assertTextContains("10000")
    }

    @Test
    fun `expanded RTL light tablet runs split catalog checkout with IQD 50000 preset and completes sale`() {
        val store = app.appContainer.simulationStore
        val otcMed = store.state.value.medicines.first {
            !it.requiresPrescription && SimulationSelectors.sellableStockFor(store.state.value, it.id) >= 2
        }
        val beforeInvoices = store.state.value.invoices.size

        composeRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pos_catalog_list").performScrollToNode(hasTestTag("pos_add_${otcMed.id}"))
        composeRule.onNodeWithTag("pos_add_${otcMed.id}").performClick()
        composeRule.waitForIdle()

        val expectedNet = SimulationSelectors.cartTotals(store.state.value).netTotalIqd
        composeRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pos_cash_preset_50000").performScrollTo().performClick()
        composeRule.waitForIdle()
        val expectedChange = kotlin.math.abs(50_000 - expectedNet)
        composeRule.onNodeWithTag("pos_cash_change_amount").performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(expectedChange))

        // Confirm sale works cleanly without altering invoice net total
        composeRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(beforeInvoices + 1, store.state.value.invoices.size)
        assertEquals(expectedNet, store.state.value.invoices.first().netTotalIqd)
        composeRule.onNodeWithTag("pos_issued_receipt_sheet").assertIsDisplayed()
    }
}
