package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.ui.modules.pos.DemoBarcodeCatalog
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
 * Phase 5 — Targeted Robolectric verification for the two approved POS P1 fixes:
 * 1. Pinned barcode bar above catalog scroll + safe FocusRequester management (SELL entry & post-receipt)
 *    without stealing focus from other fields during manual editing.
 * 2. General search (`pos_search_input`) matching demo barcodes alongside trade name, generic name, and strength.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class Phase5PosP1RobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("phase5_setup_${System.nanoTime()}")
    }

    private fun mountPos() {
        composeRule.setContent {
            val state by app.appContainer.simulationStore.state.collectAsState()
            PharmaceuticalEcosystemTheme(
                darkTheme = false,
                motionPreference = MotionPreference.REDUCED
            ) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { action -> app.appContainer.simulationStore.dispatch(action) }
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w412dp-h800dp-mdpi")
    fun barcodeBar_remainsVisibleWhileScrollingCatalog_onCompactPhone() {
        mountPos()
        composeRule.onNodeWithTag("pos_barcode_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("pos_catalog_list").performScrollToIndex(2)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_barcode_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("pos_barcode_input").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun barcodeInput_autoFocusedOnSellEntry_acceptsHidScan_andRestoresFocusAfterReceiptClose() {
        mountPos()
        val med01Code = DemoBarcodeCatalog.barcodeFor("med_01")!!

        // Auto-focused on entering SELL tab
        composeRule.onNodeWithTag("pos_barcode_input").assertIsFocused()

        // HID scan while focused adds 1 unit; duplicate Enter/IME/Button adds no duplicate
        composeRule.onNodeWithTag("pos_barcode_input").performTextInput(med01Code)
        composeRule.onNodeWithTag("pos_barcode_input").performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_barcode_input").performImeAction()
        composeRule.onNodeWithTag("pos_barcode_submit_button").performClick()
        composeRule.waitForIdle()

        var state = app.appContainer.simulationStore.state.value
        assertEquals(1, state.activeCart.size)
        assertEquals(1, state.activeCart.first().quantity)

        // Second independent scan of the same product immediately increments quantity to 2
        composeRule.onNodeWithTag("pos_barcode_input").performTextInput(med01Code)
        composeRule.onNodeWithTag("pos_barcode_input").performKeyInput { pressKey(Key.Tab) }
        composeRule.waitForIdle()

        state = app.appContainer.simulationStore.state.value
        assertEquals(1, state.activeCart.size)
        assertEquals(2, state.activeCart.first().quantity)

        // Complete sale and close receipt sheet -> focus returns to pos_barcode_input
        composeRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_issued_receipt_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("pos_receipt_new_sale_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pos_barcode_input").assertIsFocused()
    }

    @Test
    fun otherInputField_keepsFocusDuringManualEditingAndRecomposition() {
        mountPos()
        composeRule.onNodeWithTag("pos_search_input").performClick()
        composeRule.onNodeWithTag("pos_search_input").performTextInput("باراسيتامول")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_search_input").assertIsFocused()

        // Trigger state change / recomposition via tab roundtrip? No — trigger cart update via add button
        composeRule.onNodeWithTag("pos_add_med_01").performScrollTo().performClick()
        composeRule.waitForIdle()
        // Search field must still retain focus (barcode field must NOT steal it)
        composeRule.onNodeWithTag("pos_search_input").assertIsFocused()
    }

    @Test
    fun generalSearch_matchesKnownBarcode_preservesNameGenericStrength_andHandlesUnknownBarcode() {
        mountPos()
        val med04Code = DemoBarcodeCatalog.barcodeFor("med_04")!!

        // 1. Known barcode matches med_04
        composeRule.onNodeWithTag("pos_search_input").performTextInput(med04Code)
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("1 صنف").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("أموكسيبلس 500", substring = true).fetchSemanticsNodes().isNotEmpty())

        // 2. Trade name still works
        composeRule.onNodeWithTag("pos_search_input").performTextClearance()
        composeRule.onNodeWithTag("pos_search_input").performTextInput("باراسيتامول")
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("1 صنف").fetchSemanticsNodes().isNotEmpty())

        // 3. Generic name still works
        composeRule.onNodeWithTag("pos_search_input").performTextClearance()
        composeRule.onNodeWithTag("pos_search_input").performTextInput("Amoxicillin")
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("2 صنف").fetchSemanticsNodes().isNotEmpty())

        // 4. Strength still works
        composeRule.onNodeWithTag("pos_search_input").performTextClearance()
        composeRule.onNodeWithTag("pos_search_input").performTextInput("5000 IU")
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("1 صنف").fetchSemanticsNodes().isNotEmpty())

        // 5. Unknown barcode yields 0 results
        composeRule.onNodeWithTag("pos_search_input").performTextClearance()
        composeRule.onNodeWithTag("pos_search_input").performTextInput("9990001112223")
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("0 صنف").fetchSemanticsNodes().isNotEmpty())
    }
}
