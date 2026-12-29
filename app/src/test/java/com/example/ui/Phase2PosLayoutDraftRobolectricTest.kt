package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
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
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimPaymentMode
import com.example.ui.modules.pos.DemoBarcodeCatalog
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
class Phase2PosLayoutDraftRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("phase2_setup_${System.nanoTime()}")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-xhdpi")
    fun `payment draft survives modal bottom sheet close and reopen for split and credit`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()

        // Open sheet, select SPLIT and type custom cash amount
        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_SPLIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_split_cash_input").performScrollTo().performTextClearance()
        composeTestRule.onNodeWithTag("pos_split_cash_input").performTextInput("1234")
        composeTestRule.waitForIdle()

        // Dismiss sheet by swiping down
        composeTestRule.onNodeWithTag("pos_cart_sheet_container").performTouchInput { swipeDown() }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("pos_cart_sheet_container").assertCountEquals(0)

        // Reopen sheet: SPLIT mode & typed cash value survive
        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_SPLIT").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("pos_split_cash_input").performScrollTo()
            .assertTextContains("1234", substring = true)

        // Switch to CREDIT, enter customer name, close and reopen
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo()
            .performTextInput("صيدلية الوفاء")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_sheet_container").performTouchInput { swipeDown() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo()
            .assertTextContains("صيدلية الوفاء", substring = true)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1280dp-h800dp-mdpi")
    fun `payment draft survives layout flip between 768dp and 1024dp without losing inputs`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()
        var containerWidth by mutableStateOf(1024.dp)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                Box(modifier = Modifier.width(containerWidth).height(768.dp)) {
                    PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo()
            .performTextInput("عميل التدوير")
        composeTestRule.waitForIdle()

        // Flip to 768dp (< 840dp -> mobile bar + sheet)
        composeTestRule.runOnUiThread { containerWidth = 768.dp }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_mobile_cart_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo()
            .assertTextContains("عميل التدوير", substring = true)

        // Flip back to 1024dp (>= 840dp -> sheet auto-closes and split dock keeps draft)
        composeTestRule.runOnUiThread { containerWidth = 1024.dp }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("pos_cart_sheet_container").assertCountEquals(0)
        composeTestRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo()
            .assertTextContains("عميل التدوير", substring = true)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `payment draft survives shell navigation to prescriptions and shifts and sidebar toggle`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()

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

        // Navigate to POS on 1024dp: sidebar auto-collapses once (width shrinks to ~76dp)
        val density = composeTestRule.density.density
        composeTestRule.onNodeWithTag("ws_nav_sec_04").performClick()
        composeTestRule.waitForIdle()
        val collapsedBounds = composeTestRule.onNodeWithTag("ws_expanded_sidebar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val collapsedDp = (collapsedBounds.right - collapsedBounds.left) / density
        assertTrue("Expected sidebar auto-collapsed (~76dp), got $collapsedDp", collapsedDp < 100f)
        composeTestRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed()

        // Enter CREDIT draft
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo()
            .performTextInput("عميل الجلسة")
        composeTestRule.waitForIdle()

        // Manually expand sidebar -> content width drops to 779dp (< 840dp), draft preserved
        composeTestRule.onNodeWithTag("ws_sidebar_toggle").performClick()
        composeTestRule.waitForIdle()
        val expandedBounds = composeTestRule.onNodeWithTag("ws_expanded_sidebar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val expandedDp = (expandedBounds.right - expandedBounds.left) / density
        assertTrue("Expected sidebar expanded (~244dp), got $expandedDp", expandedDp > 200f)
        composeTestRule.onNodeWithTag("pos_mobile_cart_bar").assertIsDisplayed()

        // Navigate to Prescriptions then Shifts then back to POS -> sidebar STAYS expanded (user choice respected!)
        composeTestRule.onNodeWithTag("ws_nav_sec_03").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_06").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_04").performClick()
        composeTestRule.waitForIdle()

        val afterReturnBounds = composeTestRule.onNodeWithTag("ws_expanded_sidebar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val afterReturnDp = (afterReturnBounds.right - afterReturnBounds.left) / density
        assertTrue("Expected sidebar to STAY expanded after returning to POS, got $afterReturnDp", afterReturnDp > 200f)
        composeTestRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo()
            .assertTextContains("عميل الجلسة", substring = true)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `rejected sale keeps draft while accepted sale resets draft to cash`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()
        var rejectNextSale = true

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(
                    state = state,
                    onDispatch = { action ->
                        if (action is SimulationAction.CompleteSale && rejectNextSale) {
                            SimActionResult.Rejected(
                                eventId = action.eventId,
                                code = SimErrorCode.INVALID_STATE_TRANSITION,
                                reasonAr = "رفض تجريبي للتحقق من حفظ المسودة"
                            )
                        } else {
                            store.dispatch(action)
                        }
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo()
            .performTextInput("عميل محفوظ بعد الرفض")
        composeTestRule.waitForIdle()

        // Rejected sale must keep CREDIT mode and customer name
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").assertIsSelected()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo()
            .assertTextContains("عميل محفوظ بعد الرفض", substring = true)

        // Accepted sale must reset payment mode to CASH and clear customer name
        rejectNextSale = false
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_receipt_new_sale_button").performClick()
        composeTestRule.waitForIdle()

        // Re-add an item to inspect reset checkout controls (empty cart hides tender buttons)
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CASH").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val clearedCustomer = composeTestRule.onNodeWithTag("pos_credit_customer_input")
            .performScrollTo().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals("", clearedCustomer)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `emptying cart via clear decrement and remove all reset payment draft`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        // 1) ClearCart reset
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().performTextInput("عميل 1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("تفريغ السلة").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_dialog_accept").performClick()
        composeTestRule.waitForIdle()

        // Re-add item to verify draft reset to CART + CASH and empty customer
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CASH").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val afterClear = composeTestRule.onNodeWithTag("pos_credit_customer_input")
            .performScrollTo().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals("", afterClear)

        // 2) Decrement last item to 0 reset
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().performTextInput("عميل 2")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_back_to_cart_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_dec_${med.id}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CASH").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val afterDec = composeTestRule.onNodeWithTag("pos_credit_customer_input")
            .performScrollTo().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals("", afterDec)

        // 3) Remove last item reset
        composeTestRule.onNodeWithTag("pos_credit_customer_input").performScrollTo().performTextInput("عميل 3")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_back_to_cart_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_rm_${med.id}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_CASH").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("pos_pay_CREDIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val afterRemove = composeTestRule.onNodeWithTag("pos_credit_customer_input")
            .performScrollTo().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals("", afterRemove)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `double tap sale action stays idempotent using hoisted saleAttemptEventId`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()
        val capturedEventIds = mutableListOf<String>()
        val beforeInvoices = store.state.value.invoices.size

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

        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(beforeInvoices + 1, store.state.value.invoices.size)
        assertEquals(1, capturedEventIds.size)
        // Re-dispatching the exact same hoisted eventId must be deduplicated by the store
        val replayResult = store.dispatch(
            SimulationAction.CompleteSale(
                eventId = capturedEventIds.first(),
                paymentMode = SimPaymentMode.CASH,
                customAllocation = null
            )
        )
        assertTrue(replayResult is SimActionResult.Rejected)
        assertEquals(beforeInvoices + 1, store.state.value.invoices.size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-xhdpi")
    fun `pinned controls stay visible while scrolling and search keeps focus on cart add`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_catalog_list").performScrollToIndex(5)
        composeTestRule.waitForIdle()

        // Barcode, search, and categories stay pinned and displayed while scrolled
        composeTestRule.onNodeWithTag("pos_barcode_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_category_chips").assertIsDisplayed()

        // Manual search keeps focus during cart add recomposition
        composeTestRule.onNodeWithTag("pos_search_input").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_search_input").assertIsFocused()
        composeTestRule.onNodeWithTag("pos_search_input").performTextInput(med.tradeName.take(2))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_catalog_list").performScrollToIndex(0)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_${med.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_search_input").assertIsFocused()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `barcode submit adds matching medicine via coordinator`() {
        val store = app.appContainer.simulationStore
        val code = DemoBarcodeCatalog.barcodeFor("med_01")!!

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_barcode_input").performTextInput(code)
        composeTestRule.onNodeWithTag("pos_barcode_submit_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue(store.state.value.activeCart.any { it.medicineId == "med_01" && it.quantity == 1 })
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1280dp-h800dp-mdpi")
    fun `supported medicine badges show packName Rx and near expiry accurately`() {
        val store = app.appContainer.simulationStore

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        // med_01: OTC + NEAR_EXPIRY
        composeTestRule.onNodeWithTag("pos_med_near_expiry_badge_med_01").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("pos_med_rx_badge_med_01").assertCountEquals(0)

        // med_04: Rx + NEAR_EXPIRY
        composeTestRule.onNodeWithTag("pos_catalog_list").performScrollToIndex(4)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_med_rx_badge_med_04").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_med_near_expiry_badge_med_04").assertIsDisplayed()

        // Pack name shown in catalog
        val packNameFound = composeTestRule.onAllNodesWithText("علبة", substring = true)
            .fetchSemanticsNodes().isNotEmpty()
        assertTrue("Expected packName to be displayed", packNameFound)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1280dp-h800dp-mdpi")
    fun `responsive matrix enforces 840dp split threshold and cart panel minimum 360dp`() {
        val store = app.appContainer.simulationStore
        var testWidth by mutableStateOf(720.dp)

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                Box(modifier = Modifier.width(testWidth).height(800.dp)) {
                    PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
                }
            }
        }

        // 720dp & 800dp -> mobile cart bar
        listOf(720.dp, 800.dp).forEach { w ->
            composeTestRule.runOnUiThread { testWidth = w }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("pos_mobile_cart_bar").assertIsDisplayed()
            composeTestRule.onAllNodesWithTag("pos_cart_panel").assertCountEquals(0)
        }

        // 1024dp -> split layout, cart >= 360dp, compact rows (no wide "السعر" column header)
        composeTestRule.runOnUiThread { testWidth = 1024.dp }
        composeTestRule.waitForIdle()
        val cart1024 = composeTestRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val density = composeTestRule.density.density
        val cart1024Dp = (cart1024.right - cart1024.left) / density
        assertTrue("Cart panel at 1024dp should be >= 360dp, got $cart1024Dp", cart1024Dp >= 359.5f)
        composeTestRule.onAllNodesWithText("السعر").assertCountEquals(0)
        val search1024 = composeTestRule.onNodeWithTag("pos_search_input").fetchSemanticsNode().boundsInRoot
        assertFalse("Search overlaps cart at 1024dp", search1024.overlaps(cart1024))

        // 1280dp -> split layout, cart >= 360dp, wide table header ("السعر") shown
        composeTestRule.runOnUiThread { testWidth = 1280.dp }
        composeTestRule.waitForIdle()
        val cart1280 = composeTestRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val cart1280Dp = (cart1280.right - cart1280.left) / density
        assertTrue("Cart panel at 1280dp should be >= 360dp, got $cart1280Dp", cart1280Dp >= 359.5f)
        composeTestRule.onNodeWithText("السعر").assertIsDisplayed()
    }
}
