package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimPaymentMode
import com.example.ui.modules.pos.PosWorkspaceScreen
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
class PhaseG3APosRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g3a_setup_${System.nanoTime()}")
    }

    @Test
    fun `expanded 1024dp split workspace renders catalog and checkout dock without overlap or clipping`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onNodeWithTag("workspace_module_sec_04").fetchSemanticsNode().boundsInRoot
        val stripBounds = composeTestRule.onNodeWithTag("pos_shift_status_strip").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val searchBounds = composeTestRule.onNodeWithTag("pos_search_input").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val cartBounds = composeTestRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed().fetchSemanticsNode().boundsInRoot

        // No horizontal clipping and zero overlap between catalog pane and checkout dock
        assertTrue("Shift strip clipped horizontally", stripBounds.left >= rootBounds.left - 1f && stripBounds.right <= rootBounds.right + 1f)
        assertTrue("Search bar clipped horizontally", searchBounds.left >= rootBounds.left - 1f && searchBounds.right <= rootBounds.right + 1f)
        assertTrue("Cart panel clipped horizontally", cartBounds.left >= rootBounds.left - 1f && cartBounds.right <= rootBounds.right + 1f)
        assertFalse("Search bar overlaps Cart panel in split layout", searchBounds.overlaps(cartBounds))
        assertFalse("Shift strip overlaps Cart panel in split layout", stripBounds.overlaps(cartBounds))

        // Add item and confirm in-cart badge and all 4 tender modes exist without horizontal scrolling
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_line_${med.id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_cart_total_box").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        SimPaymentMode.entries.forEach { mode ->
            composeTestRule.onNodeWithTag("pos_pay_${mode.name}").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `split mode displays live allocation bar and completes sale with receipt seal`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()
        val beforeCount = store.state.value.invoices.size

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()

        val totals = SimulationSelectors.cartTotals(store.state.value)
        composeTestRule.onNodeWithTag("pos_net_total").performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(totals.netTotalIqd), substring = true)

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_SPLIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_split_allocation_bar").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        // Receipt sheet opens with completion seal and new-sale button
        assertTrue(store.state.value.invoices.size == beforeCount + 1)
        composeTestRule.onNodeWithTag("pos_issued_receipt_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_receipt_new_sale_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("pos_issued_receipt_sheet").assertCountEquals(0)
    }

    @Test
    fun `invoices tab shows summary kpi strip status filters and return workflow`() {
        val store = app.appContainer.simulationStore

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_tab_invoices").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_invoices_summary_grid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_inv_filter_ALL").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_inv_filter_COMPLETED").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_inv_filter_PARTIALLY_RETURNED").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_inv_filter_ALL").performClick()
        composeTestRule.waitForIdle()

        // Open first invoice and verify return sheet opens cleanly
        val firstInv = store.state.value.invoices.first()
        composeTestRule.onNode(hasText(firstInv.invoiceNumber, substring = true) and hasAnyAncestor(hasTestTag("pos_invoices_section")))
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_return_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_return_quarantine_banner").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-xhdpi")
    fun `compact 360dp api 29 phone uses bottom cart bar and modal checkout sheet cleanly`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.AUTO) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onNodeWithTag("workspace_module_sec_04").fetchSemanticsNode().boundsInRoot
        val barBounds = composeTestRule.onNodeWithTag("pos_mobile_cart_bar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Mobile cart bar clipped horizontally on 360dp", barBounds.left >= rootBounds.left - 1f && barBounds.right <= rootBounds.right + 1f)

        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_sheet_container").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_cart_total_box").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CARD").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w768dp-h1024dp-mdpi")
    fun `medium 768dp tablet portrait renders cleanly in dark theme with search and credit checkout`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.AUTO) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_shift_status_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_search_input").performTextInput(med.tradeName.take(4))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().performTextInput("عميل اختبار لوحي")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled()
    }
}
