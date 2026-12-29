package com.example.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimPaymentMode
import com.example.ui.components.formatCompactIqd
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
class PhaseV3PrecisionPolishRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: PharmaApplication

    private val forbiddenUiTerms = listOf(
        "SimulationStore",
        "SimulationSelectors",
        "SimulationR4Selectors",
        "SimulationR5Selectors",
        "SimulationSeedData",
        "QUARANTINED"
    )

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("v3_setup_${System.nanoTime()}")
    }

    private fun mountShell() {
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.LIGHT,
                    onSelectTheme = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun assertNoForbiddenEngineTermsVisible() {
        forbiddenUiTerms.forEach { term ->
            val nodes = composeTestRule.onAllNodes(hasText(term, substring = true))
                .fetchSemanticsNodes()
            assertTrue("Forbidden developer term '$term' appeared in UI", nodes.isEmpty())
        }
    }

    private fun assertNotObscuredByPinnedPosChrome(tag: String) {
        val nodeBounds = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val barcodeBarBounds = composeTestRule.onNodeWithTag("pos_barcode_bar").fetchSemanticsNode().boundsInRoot
        val cartBarBounds = composeTestRule.onNodeWithTag("pos_mobile_cart_bar").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected '$tag' (${nodeBounds.top}..${nodeBounds.bottom}) to sit below pos_barcode_bar bottom (${barcodeBarBounds.bottom})",
            nodeBounds.top >= barcodeBarBounds.bottom - 1f
        )
        assertTrue(
            "Expected '$tag' (${nodeBounds.top}..${nodeBounds.bottom}) to sit above pos_mobile_cart_bar top (${cartBarBounds.top})",
            nodeBounds.bottom <= cartBarBounds.top + 1f
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `pos 360dp supports cart inc dec delete without clipping`() {
        val medicines = app.appContainer.simulationStore.state.value.medicines
        val medId = medicines.first().id
        val lastMedId = medicines.last().id
        mountShell()

        composeTestRule.onNodeWithTag("ws_bar_sec_04").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()

        // Scroll naturally to first medicine, confirm unoccluded, add to cart, and verify cart state
        composeTestRule.onNodeWithTag("pos_add_$medId")
            .performScrollTo()
            .assertIsDisplayed()
        assertNotObscuredByPinnedPosChrome("pos_add_$medId")
        composeTestRule.onNodeWithTag("pos_add_$medId").performClick()
        composeTestRule.waitForIdle()

        val cartAfterAdd = app.appContainer.simulationStore.state.value.activeCart
        assertEquals(1, cartAfterAdd.size)
        assertEquals(medId, cartAfterAdd.first().medicineId)
        assertEquals(1, cartAfterAdd.first().quantity)

        // Confirm the bottom-most product can be scrolled into view inside LazyColumn without being hidden by pinned chrome
        composeTestRule.onNodeWithTag("pos_catalog_list")
            .performScrollToNode(hasTestTag("pos_add_$lastMedId"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_$lastMedId")
            .assertIsDisplayed()
        assertNotObscuredByPinnedPosChrome("pos_add_$lastMedId")

        composeTestRule.onNodeWithTag("pos_open_cart_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_cart_line_$medId").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_cart_inc_$medId").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, app.appContainer.simulationStore.state.value.activeCart.first().quantity)

        composeTestRule.onNodeWithTag("pos_cart_dec_$medId").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, app.appContainer.simulationStore.state.value.activeCart.first().quantity)

        composeTestRule.onNodeWithTag("pos_cart_rm_$medId").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(app.appContainer.simulationStore.state.value.activeCart.isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w412dp-h915dp-mdpi")
    fun `pos 412dp renders catalog and cart sheet cleanly`() {
        val medId = app.appContainer.simulationStore.state.value.medicines.first().id
        mountShell()

        composeTestRule.onNodeWithTag("ws_bar_sec_04").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_$medId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_open_cart_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_line_$medId").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").assertIsEnabled()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w768dp-h1024dp-mdpi")
    fun `pos 768dp renders rail navigation and cart panel cleanly`() {
        val medId = app.appContainer.simulationStore.state.value.medicines.first().id
        mountShell()

        composeTestRule.onNodeWithTag("ws_rail_sec_04").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_add_$medId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_open_cart_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_line_$medId").assertIsDisplayed()
    }

    @Test
    fun `pos 1024dp shows split catalog and persistent cart panel with single reset button`() {
        val medId = app.appContainer.simulationStore.state.value.medicines.first().id
        mountShell()

        // Reset Demo removed from Expanded top bar and confined inside SimulationControlSheet (Decision 3)
        composeTestRule.onAllNodesWithTag("ws_topbar_reset_button").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("ws_sidebar_reset_button").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("ws_drawer_reset_button").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("dash_reset_demo_button").assertCountEquals(0)
        composeTestRule.onNodeWithTag("ws_demo_badge").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("control_sheet_reset_demo_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("demo_control_sheet").performTouchInput { swipeUp() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_add_$medId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_line_$medId").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `pos split payment accepts large 1250000 iqd input without clipping`() {
        val medId = app.appContainer.simulationStore.state.value.medicines.first().id
        mountShell()

        composeTestRule.onNodeWithTag("ws_bar_sec_04").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_add_$medId")
            .performScrollTo()
            .assertIsDisplayed()
        assertNotObscuredByPinnedPosChrome("pos_add_$medId")
        composeTestRule.onNodeWithTag("pos_add_$medId").performClick()
        composeTestRule.waitForIdle()

        val cartAfterAdd = app.appContainer.simulationStore.state.value.activeCart
        assertEquals(1, cartAfterAdd.size)
        assertEquals(medId, cartAfterAdd.first().medicineId)
        assertEquals(1, cartAfterAdd.first().quantity)

        composeTestRule.onNodeWithTag("pos_open_cart_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_pay_SPLIT").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val cashField = composeTestRule.onNodeWithTag("pos_split_cash_input").performScrollTo()
        cashField.performTextClearance()
        cashField.performTextInput("1250000")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_split_cash_input")
            .assertTextContains("1250000")
        composeTestRule.onNodeWithText("1,250,000 د.ع", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun `sale split sale and return sheet preserve invariants without quarantined jargon`() {
        val store = app.appContainer.simulationStore
        val med = store.state.value.medicines.first()
        val initialInvoiceCount = store.state.value.invoices.size

        // Standard cash sale via store
        assertTrue(store.dispatch(SimulationAction.AddToCart("t_add_1", med.id, 2)) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.CompleteSale("t_sale_1", SimPaymentMode.CASH)) is SimActionResult.Accepted)
        assertEquals(initialInvoiceCount + 1, store.state.value.invoices.size)

        // Split sale via store
        assertTrue(store.dispatch(SimulationAction.AddToCart("t_add_2", med.id, 2)) is SimActionResult.Accepted)
        val netTotal = med.salePriceIqd * 2
        val half = netTotal / 2
        val splitRes = store.dispatch(
            SimulationAction.CompleteSale(
                eventId = "t_sale_split",
                paymentMode = SimPaymentMode.SPLIT,
                customAllocation = SimPaymentAllocation(cashIqd = half, cardIqd = netTotal - half, creditIqd = 0)
            )
        )
        assertTrue(splitRes is SimActionResult.Accepted)
        assertEquals(initialInvoiceCount + 2, store.state.value.invoices.size)

        val latestInvoice = store.state.value.invoices.first()
        mountShell()
        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_tab_invoices").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasText(latestInvoice.invoiceNumber)).onFirst().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_return_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_return_quarantine_banner").assertIsDisplayed()
        assertNoForbiddenEngineTermsVisible()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `analytics pinned tab strip remains displayed after scrolling content`() {
        mountShell()
        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_10").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ana_pinned_tab_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("analytics_lazy_column").performTouchInput {
            swipeUp()
            swipeUp()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ana_pinned_tab_strip").assertIsDisplayed()
        assertNoForbiddenEngineTermsVisible()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `compact 360dp dashboard analytics and purchasing render responsive kpis cleanly`() {
        mountShell()
        composeTestRule.onNodeWithTag("dash_kpi_sales").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_kpi_shift_cash").assertIsDisplayed()
        assertNoForbiddenEngineTermsVisible()

        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_05").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_05").assertIsDisplayed()
        assertNoForbiddenEngineTermsVisible()

        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_10").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ana_kpi_live_sales").assertIsDisplayed()
        assertNoForbiddenEngineTermsVisible()
    }

    @Test
    fun `formatCompactIqd formats Iraqi dinar values accurately without truncation`() {
        assertEquals("12.8 ألف", formatCompactIqd(12_800))
        assertEquals("20 ألف", formatCompactIqd(20_000))
        assertEquals("1.25 مليون", formatCompactIqd(1_250_000))
        assertEquals("850", formatCompactIqd(850))
        assertEquals("0", formatCompactIqd(0))
        assertFalse(formatCompactIqd(12_800).endsWith("أ"))
    }

    @Test
    fun `demo control sheet and key modules display zero engine identifiers`() {
        mountShell()
        assertNoForbiddenEngineTermsVisible()

        // Demo control sheet
        composeTestRule.onNodeWithTag("ws_demo_badge").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("demo_control_sheet").assertIsDisplayed()
        assertNoForbiddenEngineTermsVisible()
        if (composeTestRule.onAllNodes(hasText("إغلاق")).fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onAllNodes(hasText("إغلاق")).onFirst().performClick()
        } else {
            composeTestRule.onNodeWithTag("demo_control_sheet").performTouchInput { swipeUp() }
        }

        // Check Finance & Admin Shift/Alerts tabs
        composeTestRule.onNodeWithTag("ws_nav_sec_07").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertNoForbiddenEngineTermsVisible()

        composeTestRule.onNodeWithTag("ws_nav_sec_01").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_tab_profile").performClick()
        composeTestRule.waitForIdle()
        assertNoForbiddenEngineTermsVisible()
        composeTestRule.onNodeWithTag("admin_tab_shift_alerts").performClick()
        composeTestRule.waitForIdle()
        assertNoForbiddenEngineTermsVisible()
    }
}
