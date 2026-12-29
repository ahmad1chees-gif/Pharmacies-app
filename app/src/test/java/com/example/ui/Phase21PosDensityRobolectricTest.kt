package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPaymentMode
import com.example.ui.modules.pos.DemoBarcodeCatalog
import com.example.ui.modules.pos.PosWorkspaceScreen
import com.example.ui.shell.WorkspaceShell
import kotlin.math.abs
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
class Phase21PosDensityRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("phase21_setup_${System.nanoTime()}")
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-xhdpi")
    fun `phone 360dp recovers vertical list space keeps 48dp targets and demo badge visible`() {
        val density = composeTestRule.density.density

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

        composeTestRule.onNodeWithTag("ws_bar_sec_04").performClick()
        composeTestRule.waitForIdle()

        val pinned = composeTestRule.onNodeWithTag("pos_pinned_controls").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val barcode = composeTestRule.onNodeWithTag("pos_barcode_bar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val barcodeInput = composeTestRule.onNodeWithTag("pos_barcode_input").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val barcodeBtn = composeTestRule.onNodeWithTag("pos_barcode_submit_button").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val search = composeTestRule.onNodeWithTag("pos_search_input").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val catAll = composeTestRule.onNodeWithTag("pos_cat_chip_ALL").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val catalog = composeTestRule.onNodeWithTag("pos_catalog_list").assertIsDisplayed().fetchSemanticsNode().boundsInRoot

        val pinnedH = (pinned.bottom - pinned.top) / density
        val barcodeH = (barcode.bottom - barcode.top) / density
        val barcodeInputH = (barcodeInput.bottom - barcodeInput.top) / density
        val barcodeBtnH = (barcodeBtn.bottom - barcodeBtn.top) / density
        val searchH = (search.bottom - search.top) / density
        val catH = (catAll.bottom - catAll.top) / density
        val catalogH = (catalog.bottom - catalog.top) / density

        println("PHASE21_360dp: pinnedH=$pinnedH barcodeH=$barcodeH barcodeInputH=$barcodeInputH searchH=$searchH catH=$catH catalogH=$catalogH")

        // Demo badge stays clearly visible on compact phone
        composeTestRule.onNodeWithText("تجريبي • بدون دفع حقيقي").assertIsDisplayed()

        // Touch targets >= 48dp
        assertTrue("Barcode input height must be >= 48dp, got $barcodeInputH", barcodeInputH >= 47.5f)
        assertTrue("Barcode submit height must be >= 48dp, got $barcodeBtnH", barcodeBtnH >= 47.5f)
        assertTrue("Search input height must be >= 48dp, got $searchH", searchH >= 47.5f)
        assertTrue("Category chip height must be >= 48dp, got $catH", catH >= 47.5f)

        // Recovered catalog vertical space (> 280dp inside full WorkspaceShell at 780dp height)
        assertTrue("Pinned controls should be tighter (< 190dp), got $pinnedH", pinnedH < 190f)
        assertTrue("Catalog list height should be > 280dp on 360x780, got $catalogH", catalogH > 280f)
        assertFalse("Pinned controls must not overlap catalog list", pinned.overlaps(catalog))
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w393dp-h852dp-xhdpi")
    fun `phone 393dp keeps header barcode search and categories clean without overlap`() {
        val density = composeTestRule.density.density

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

        composeTestRule.onNodeWithTag("ws_bar_sec_04").performClick()
        composeTestRule.waitForIdle()

        val pinned = composeTestRule.onNodeWithTag("pos_pinned_controls").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val barcode = composeTestRule.onNodeWithTag("pos_barcode_bar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val search = composeTestRule.onNodeWithTag("pos_search_input").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val categories = composeTestRule.onNodeWithTag("pos_category_chips").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val catalog = composeTestRule.onNodeWithTag("pos_catalog_list").assertIsDisplayed().fetchSemanticsNode().boundsInRoot

        val pinnedH = (pinned.bottom - pinned.top) / density
        val catalogH = (catalog.bottom - catalog.top) / density
        println("PHASE21_393dp: pinnedH=$pinnedH catalogH=$catalogH")

        composeTestRule.onNodeWithText("تجريبي • بدون دفع حقيقي").assertIsDisplayed()
        assertFalse("Barcode overlaps search on 393dp", barcode.overlaps(search))
        assertFalse("Search overlaps categories on 393dp", search.overlaps(categories))
        assertFalse("Pinned controls overlap catalog on 393dp", pinned.overlaps(catalog))
        assertTrue("Catalog height should be > 350dp on 393x852, got $catalogH", catalogH > 350f)

        // Scrolling catalog keeps controls pinned
        composeTestRule.onNodeWithTag("pos_catalog_list").performScrollToIndex(5)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_barcode_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_category_chips").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `tablet 1024dp inside shell with 562dp catalog stacks barcode above search cleanly`() {
        val density = composeTestRule.density.density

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

        val cartPanel = composeTestRule.onNodeWithTag("pos_cart_panel").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val barcodeBar = composeTestRule.onNodeWithTag("pos_barcode_bar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val barcodeInput = composeTestRule.onNodeWithTag("pos_barcode_input").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val searchInput = composeTestRule.onNodeWithTag("pos_search_input").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val pinned = composeTestRule.onNodeWithTag("pos_pinned_controls").assertIsDisplayed().fetchSemanticsNode().boundsInRoot

        val barcodeInputW = (barcodeInput.right - barcodeInput.left) / density
        val barcodeBarW = (barcodeBar.right - barcodeBar.left) / density
        val pinnedH = (pinned.bottom - pinned.top) / density
        val cartW = (cartPanel.right - cartPanel.left) / density
        println("PHASE21_1024dp_SHELL_562dp: barcodeBarW=$barcodeBarW barcodeInputW=$barcodeInputW pinnedH=$pinnedH cartW=$cartW")

        // Stacked vertically: search starts below barcode bar
        assertTrue(
            "Expected search to be stacked below barcode at 562dp catalog (barcode.bottom=${barcodeBar.bottom}, search.top=${searchInput.top})",
            searchInput.top >= barcodeBar.bottom - 1f
        )
        // Barcode input gets generous width (not squeezed to ~157dp anymore!)
        assertTrue("Barcode input should be >= 350dp when stacked at 562dp catalog, got $barcodeInputW", barcodeInputW >= 350f)
        // isWide = 840dp unchanged & cart dock still >= 360dp
        assertTrue("Cart panel should remain >= 360dp, got $cartW", cartW >= 359.5f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1280dp-h800dp-mdpi")
    fun `catalog width 640dp and above renders barcode and search side by side`() {
        val store = app.appContainer.simulationStore
        val density = composeTestRule.density.density

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                Box(modifier = Modifier.width(640.dp).height(760.dp)) {
                    PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
                }
            }
        }
        composeTestRule.waitForIdle()

        val barcodeBar = composeTestRule.onNodeWithTag("pos_barcode_bar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val searchInput = composeTestRule.onNodeWithTag("pos_search_input").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val pinned = composeTestRule.onNodeWithTag("pos_pinned_controls").assertIsDisplayed().fetchSemanticsNode().boundsInRoot

        val pinnedH = (pinned.bottom - pinned.top) / density
        val topDiffDp = abs(barcodeBar.top - searchInput.top) / density
        println("PHASE21_640dp_CATALOG: pinnedH=$pinnedH topDiffDp=$topDiffDp")

        assertTrue("Barcode and search should align horizontally at 640dp catalog (topDiffDp=$topDiffDp)", topDiffDp < 16f)
        assertFalse("Barcode and search must not overlap horizontally at 640dp", barcodeBar.overlaps(searchInput))
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h780dp-xhdpi")
    fun `long medicine name wraps cleanly on compact phone without overlapping price badges or add button`() {
        val store = app.appContainer.simulationStore
        val longNameMed = store.state.value.medicines.first { it.id == "med_05" }

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosWorkspaceScreen(state = state, onDispatch = { store.dispatch(it) })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_search_input").performTextInput("معلق")
        composeTestRule.waitForIdle()

        val nameBounds = composeTestRule.onNodeWithText(longNameMed.tradeName, substring = false)
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val priceBounds = composeTestRule.onNodeWithText("علبة", substring = true)
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val rxBounds = composeTestRule.onNodeWithTag("pos_med_rx_badge_${longNameMed.id}")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val addBounds = composeTestRule.onNodeWithTag("pos_add_${longNameMed.id}")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot

        assertFalse("Long trade name overlaps price/packName", nameBounds.overlaps(priceBounds))
        assertFalse("Long trade name overlaps Rx badge", nameBounds.overlaps(rxBounds))
        assertFalse("Long trade name overlaps add button", nameBounds.overlaps(addBounds))
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `compact text fields preserve barcode submit search focus payment draft and double tap protection`() {
        val store = app.appContainer.simulationStore
        val code = DemoBarcodeCatalog.barcodeFor("med_01")!!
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

        // Barcode HID/manual submit still works cleanly
        composeTestRule.onNodeWithTag("pos_barcode_input").performTextInput(code)
        composeTestRule.onNodeWithTag("pos_barcode_submit_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(store.state.value.activeCart.any { it.medicineId == "med_01" && it.quantity == 1 })

        // Search retains focus during cart add recomposition
        composeTestRule.onNodeWithTag("pos_search_input").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_search_input").assertIsFocused()
        composeTestRule.onNodeWithTag("pos_add_med_01").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_search_input").assertIsFocused()

        // Double-tap / replay idempotency remains intact
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(beforeInvoices + 1, store.state.value.invoices.size)
        val replay = store.dispatch(
            SimulationAction.CompleteSale(
                eventId = capturedEventIds.first(),
                paymentMode = SimPaymentMode.CASH,
                customAllocation = null
            )
        )
        assertTrue(replay is SimActionResult.Rejected)
        assertEquals(beforeInvoices + 1, store.state.value.invoices.size)
    }
}
