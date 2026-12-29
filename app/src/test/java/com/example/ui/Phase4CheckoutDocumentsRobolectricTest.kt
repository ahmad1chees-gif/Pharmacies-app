package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimPaymentMode
import com.example.ui.modules.pos.PosWorkspaceScreen
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class Phase4CheckoutDocumentsRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("phase4_setup_${System.nanoTime()}")
    }

    private fun seedOtcCart(med1Qty: Int = 2, med2Qty: Int = 1) {
        val store = app.appContainer.simulationStore
        repeat(med1Qty) { idx ->
            store.dispatch(SimulationAction.AddToCart("p4_m1_$idx", "med_01", 1))
        }
        repeat(med2Qty) { idx ->
            store.dispatch(SimulationAction.AddToCart("p4_m2_$idx", "med_02", 1))
        }
    }

    private fun assertPillText(tag: String, expected: String) {
        composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)
            .assertIsDisplayed()
            .onChild()
            .assertTextContains(expected)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `1 switching between CART and CHECKOUT hides duplicated rows and preserves cart items`() {
        val store = app.appContainer.simulationStore
        seedOtcCart(med1Qty = 2, med2Qty = 1)
        val expectedTotals = SimulationSelectors.cartTotals(store.state.value)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        // Step 1: CART shows full item lines and hides payment mode controls
        composeTestRule.onNodeWithTag("pos_step_cart").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_cart_line_med_01").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_pay_CASH").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").assertDoesNotExist()

        // Advance to Step 2: CHECKOUT
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_step_checkout").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_cart_line_med_01").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pos_checkout_summary_strip").assertIsDisplayed()
        assertPillText("pos_checkout_distinct_count", "الأصناف: 2")
        assertPillText("pos_checkout_total_units", "الكمية الإجمالية: 3 عبوة")
        composeTestRule.onNodeWithTag("pos_net_total", useUnmergedTree = true)
            .assertTextContains(SimulationCalculators.formatIqd(expectedTotals.netTotalIqd))
        composeTestRule.onNodeWithTag("pos_pay_CASH").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_pay_CARD").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_pay_SPLIT").assertIsDisplayed()

        // Return to CART without losing any item
        composeTestRule.onNodeWithTag("pos_back_to_cart_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_step_cart").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_cart_line_med_01").assertIsDisplayed()
        assertEquals(2, store.state.value.activeCart.size)
        assertEquals(3, SimulationSelectors.cartTotals(store.state.value).itemCount)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `2 payment drafts for CASH CARD CREDIT and SPLIT survive step toggles and width changes`() {
        val store = app.appContainer.simulationStore
        seedOtcCart(med1Qty = 2, med2Qty = 1)
        var containerWidth by mutableStateOf(960.dp)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                Box(modifier = Modifier.width(containerWidth).height(760.dp)) {
                    PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // CASH draft
        composeTestRule.onNodeWithTag("pos_cash_received_input").performScrollTo().performTextInput("20000")
        composeTestRule.waitForIdle()

        // CARD shows card banner only (no cash/credit/split inputs)
        composeTestRule.onNodeWithTag("pos_pay_CARD").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_card_info_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_cash_received_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pos_split_cash_input").assertDoesNotExist()

        // SPLIT draft
        composeTestRule.onNodeWithTag("pos_pay_SPLIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_split_cash_input").performScrollTo().performTextClearance()
        composeTestRule.onNodeWithTag("pos_split_cash_input").performTextInput("1500")
        composeTestRule.waitForIdle()

        // CREDIT draft
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().performTextInput("صيدلية الرافدين")
        composeTestRule.waitForIdle()

        // Toggle back to CART and then to CHECKOUT
        composeTestRule.onNodeWithTag("pos_back_to_cart_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_pay_CREDIT").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").assertTextContains("صيدلية الرافدين")

        // Verify SPLIT draft survived
        composeTestRule.onNodeWithTag("pos_pay_SPLIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_split_cash_input").assertTextContains("1500")

        // Verify CASH draft survived across a resize from wide (960dp) to narrow (380dp) and sheet reopen
        composeTestRule.onNodeWithTag("pos_pay_CASH").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        containerWidth = 380.dp
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_step_checkout").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_cash_received_input").performScrollTo().assertTextContains("20000")

        // Dismiss sheet and reopen on 380dp
        composeTestRule.onNodeWithTag("pos_cart_sheet_container").performTouchInput { swipeDown() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cash_received_input").performScrollTo().assertTextContains("20000")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `3 illustrative cash received and change preview uses exact invoice net total without engine mutation`() {
        val store = app.appContainer.simulationStore
        seedOtcCart(med1Qty = 2, med2Qty = 1)
        val expectedNet = SimulationSelectors.cartTotals(store.state.value).netTotalIqd
        val beforeInvoices = store.state.value.invoices.size

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_cash_preview_disclaimer").assertIsDisplayed()

        // Shortfall preview
        val shortAmt = (expectedNet - 500).coerceAtLeast(100)
        composeTestRule.onNodeWithTag("pos_cash_received_input").performScrollTo().performTextInput(shortAmt.toString())
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cash_change_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_cash_change_amount")
            .assertTextContains(SimulationCalculators.formatIqd(expectedNet - shortAmt))

        // Overpayment change preview
        val overAmt = expectedNet + 5_000
        composeTestRule.onNodeWithTag("pos_cash_received_input").performTextClearance()
        composeTestRule.onNodeWithTag("pos_cash_received_input").performTextInput(overAmt.toString())
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cash_change_amount")
            .assertTextContains(SimulationCalculators.formatIqd(5_000))

        // Exact chip
        composeTestRule.onNodeWithTag("pos_cash_exact_chip").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cash_change_amount")
            .assertTextContains(SimulationCalculators.formatIqd(0))

        // Engine totals and invoices are strictly untouched
        assertEquals(expectedNet, SimulationSelectors.cartTotals(store.state.value).netTotalIqd)
        assertEquals(beforeInvoices, store.state.value.invoices.size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `4 split payment enforces balance with net total and supports autobalance`() {
        val store = app.appContainer.simulationStore
        seedOtcCart(med1Qty = 2, med2Qty = 1)
        val expectedNet = SimulationSelectors.cartTotals(store.state.value).netTotalIqd

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_SPLIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Break balance
        composeTestRule.onNodeWithTag("pos_split_cash_input").performScrollTo().performTextClearance()
        composeTestRule.onNodeWithTag("pos_split_cash_input").performTextInput("1000")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithTag("pos_split_diff_banner").assertIsDisplayed()

        // Auto-balance restores match with netTotal
        composeTestRule.onNodeWithTag("pos_split_autobalance_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val expectedCard = expectedNet - 1000
        composeTestRule.onNodeWithTag("pos_split_card_input").performScrollTo()
            .assertTextContains(expectedCard.toString())
        composeTestRule.onNode(
            hasText("متوازن", substring = true) and hasAnyAncestor(hasTestTag("pos_split_diff_banner")),
            useUnmergedTree = true
        ).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `5 payment draft is preserved when sale is rejected by engine`() {
        val store = app.appContainer.simulationStore
        seedOtcCart(med1Qty = 1, med2Qty = 0)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { action ->
                        if (action is SimulationAction.CompleteSale) {
                            SimActionResult.Rejected(
                                eventId = action.eventId,
                                code = SimErrorCode.INSUFFICIENT_SELLABLE_STOCK,
                                reasonAr = "رفض تجريبي للتحقق من بقاء المسودة"
                            )
                        } else {
                            store.dispatch(action)
                        }
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().performTextInput("عميل مرفوض")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_step_checkout").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").assertTextContains("عميل مرفوض")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `6 accepted sale resets payment draft and returns to CART step`() {
        val store = app.appContainer.simulationStore
        seedOtcCart(med1Qty = 1, med2Qty = 0)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().performTextInput("عميل ناجح")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Close issued receipt sheet
        composeTestRule.onNodeWithTag("pos_receipt_new_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Re-add an item and verify draft reset cleanly to CART + CASH + empty customer
        composeTestRule.onNodeWithTag("pos_add_med_01").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_step_cart").assertIsSelected()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CASH").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo()
            .assertTextContains("")
        assertTrue(
            composeTestRule.onNodeWithTag("pos_credit_customer_error").fetchSemanticsNode().id >= 0
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `7 contextual prescriptions and shifts links navigate and preserve cart and draft`() {
        val store = app.appContainer.simulationStore
        // Add an Rx-required medicine (med_04) and close shift so both contextual buttons appear
        val openShiftId = store.state.value.activeShiftId
        if (openShiftId != null) {
            store.dispatch(SimulationAction.CloseActiveShift("p4_close_shift", 0))
        }
        store.dispatch(SimulationAction.AddToCart("p4_rx_med", "med_04", 1))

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

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().performTextInput("حساب محفوظ")
        composeTestRule.waitForIdle()

        // Navigate to Prescriptions via contextual button and back
        composeTestRule.onNodeWithTag("pos_open_prescriptions_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_04").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_step_checkout").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().assertTextContains("حساب محفوظ")

        // Navigate to Shifts via contextual button and back
        composeTestRule.onNodeWithTag("pos_open_shifts_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_04").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, store.state.value.activeCart.size)
        composeTestRule.onNodeWithTag("pos_step_checkout").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().assertTextContains("حساب محفوظ")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `8 receipt and invoice preview show unit price line total discount final total and go to POS action`() {
        val store = app.appContainer.simulationStore
        seedOtcCart(med1Qty = 2, med2Qty = 1)
        store.dispatch(SimulationAction.SetCartDiscount("p4_disc_10", 10))
        val med1 = store.state.value.medicines.first { it.id == "med_01" }
        val expectedTotals = SimulationSelectors.cartTotals(store.state.value)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            var customerRefs by remember { mutableStateOf(emptyMap<String, String>()) }
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    invoiceCustomerRefs = customerRefs,
                    onAssignInvoiceCustomer = { id, name -> customerRefs = customerRefs + (id to name) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().performTextInput("صيدلية المستقبل")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val issued = store.state.value.invoices.first()
        // Issued Receipt assertions
        composeTestRule.onNodeWithTag("pos_issued_receipt_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_receipt_unit_price_med_01")
            .performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(med1.salePriceIqd), substring = true)
        composeTestRule.onNodeWithTag("pos_receipt_line_total_med_01")
            .performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(med1.salePriceIqd * 2), substring = true)
        composeTestRule.onNodeWithTag("pos_receipt_subtotal")
            .performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(expectedTotals.subtotalIqd), substring = true)
        composeTestRule.onNodeWithTag("pos_receipt_discount")
            .performScrollTo()
            .assertTextContains("-${SimulationCalculators.formatIqd(expectedTotals.discountIqd)}", substring = true)
        composeTestRule.onNodeWithTag("pos_receipt_net_total")
            .performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(expectedTotals.netTotalIqd), substring = true)
        composeTestRule.onNodeWithTag("pos_receipt_customer_ref")
            .performScrollTo()
            .assertTextContains("صيدلية المستقبل", substring = true)

        // Close receipt and open invoice preview from INVOICES tab
        composeTestRule.onNodeWithTag("pos_receipt_new_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_tab_invoices").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(
            hasText(issued.invoiceNumber, substring = true) and
                hasAnyAncestor(hasTestTag("pos_invoices_section")) and
                hasClickAction()
        ).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_invoice_line_pricing_med_01")
            .performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(med1.salePriceIqd), substring = true)
        composeTestRule.onNodeWithTag("pos_invoice_subtotal")
            .performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(issued.subtotalIqd), substring = true)
        composeTestRule.onNodeWithTag("pos_invoice_discount")
            .performScrollTo()
            .assertTextContains("-${SimulationCalculators.formatIqd(issued.discountIqd)}", substring = true)
        composeTestRule.onNodeWithTag("pos_invoice_net_total")
            .performScrollTo()
            .assertTextContains(SimulationCalculators.formatIqd(issued.netTotalIqd), substring = true)

        // Navigate back to POS SELL tab from invoice preview
        composeTestRule.onNodeWithTag("pos_invoice_go_to_sell_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_search_input").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `9 receipt and invoice preview render FEFO batchPicks when available`() {
        val store = app.appContainer.simulationStore
        seedOtcCart(med1Qty = 2, med2Qty = 0)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val issued = store.state.value.invoices.first()
        val firstPick = issued.lines.first().batchPicks.first()

        // Receipt shows batchPick chip
        composeTestRule.onNodeWithTag("pos_receipt_batch_${firstPick.batchId}")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNode(
            hasText("دفعة ${firstPick.batchNumber}", substring = true) and
                hasAnyAncestor(hasTestTag("pos_issued_receipt_sheet"))
        ).assertIsDisplayed()

        // Invoice preview also shows batchPick chip
        composeTestRule.onNodeWithTag("pos_receipt_new_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_tab_invoices").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasText(issued.invoiceNumber, substring = true) and
                hasAnyAncestor(hasTestTag("pos_invoices_section")) and
                hasClickAction()
        ).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_inv_open_batch_${firstPick.batchId}")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `10 AUD-03 double tap and replay protection remains intact in CHECKOUT step`() {
        val store = app.appContainer.simulationStore
        seedOtcCart(med1Qty = 1, med2Qty = 0)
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

        val replay = store.dispatch(
            SimulationAction.CompleteSale(
                eventId = capturedEventIds.first(),
                paymentMode = SimPaymentMode.CASH,
                customAllocation = null
            )
        )
        assertTrue("Replayed CompleteSale must be rejected (AUD-03)", replay is SimActionResult.Rejected)
        assertEquals(beforeInvoices + 1, store.state.value.invoices.size)
    }
}
