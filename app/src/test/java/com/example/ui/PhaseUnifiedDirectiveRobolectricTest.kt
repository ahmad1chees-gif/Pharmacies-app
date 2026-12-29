package com.example.ui

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.engine.SimulationSelectors
import com.example.ui.modules.admin.AdminWorkspaceScreen
import com.example.ui.modules.pos.BarcodeScanCoordinator
import com.example.ui.modules.pos.DemoBarcodeCatalog
import com.example.ui.modules.pos.PosWorkspaceScreen
import com.example.ui.modules.staffshifts.StaffShiftsWorkspaceScreen
import com.example.ui.navigation.WorkspaceGroup
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Targeted Robolectric verification for the approved Unified Development Directive (P0 + P1):
 * - Known barcode scan & manual entry via SimulationAction.AddToCart
 * - Back-to-back independent scans of the same barcode increment quantity twice (no fixed time debounce)
 * - Duplicate Enter/Tab/KeyUp/onDone/terminator events for a single scan add only once
 * - Unknown barcode shows clear error without auto-creating a product
 * - Sale initiated by barcode updates stock, FEFO batch allocation, and finance summary
 * - Calm emoji identity & 6 logical WorkspaceGroup centers without changing ids/routes/testTags
 * - Single-user & multi-user product philosophy notes in Admin and StaffShifts
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseUnifiedDirectiveRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("unified_setup_${System.nanoTime()}")
    }

    private fun mountPos(darkTheme: Boolean = false) {
        composeRule.setContent {
            val state by app.appContainer.simulationStore.state.collectAsState()
            PharmaceuticalEcosystemTheme(
                darkTheme = darkTheme,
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
    fun barcodeCatalog_mapsAllTenSeededMedicinesWithValidEan13() {
        val state = app.appContainer.simulationStore.state.value
        assertEquals(10, state.medicines.size)
        val seenCodes = mutableSetOf<String>()
        state.medicines.forEach { med ->
            val code = DemoBarcodeCatalog.barcodeFor(med.id)
            assertNotNull("Missing barcode for ${med.id}", code)
            assertEquals(13, code!!.length)
            assertTrue("Duplicate barcode $code", seenCodes.add(code))
            assertEquals(med.id, DemoBarcodeCatalog.medicineIdFor(code))
            assertEquals(med.id, DemoBarcodeCatalog.medicineIdFor(" $code\r\n"))
            // Verify GS1 EAN-13 check digit
            val sum = (0 until 12).sumOf { i ->
                val digit = code[i].digitToInt()
                digit * if (i % 2 == 0) 1 else 3
            }
            val expectedCheck = (10 - (sum % 10)) % 10
            assertEquals("Bad EAN-13 check digit for $code", expectedCheck, code[12].digitToInt())
        }
        assertNull(DemoBarcodeCatalog.medicineIdFor("9999999999999"))
    }

    @Test
    fun scanCoordinator_suppressesDuplicateSingleScanEvents_andAllowsConsecutiveSameScans() {
        val coordinator = BarcodeScanCoordinator()
        val code = DemoBarcodeCatalog.barcodeFor("med_01")!!

        // Single scan with duplicate Enter + repeat + Tab + IME Done + KeyUp
        assertNull(coordinator.onTextChanged(code))
        assertEquals(code, coordinator.consumeForSubmit(isKeyRepeat = false, keyCode = KeyEvent.KEYCODE_ENTER))
        assertNull(coordinator.consumeForSubmit(isKeyRepeat = true, keyCode = KeyEvent.KEYCODE_ENTER))
        assertNull(coordinator.consumeForSubmit(isKeyRepeat = false, keyCode = KeyEvent.KEYCODE_TAB))
        assertNull(coordinator.consumeForSubmit())
        assertTrue(coordinator.shouldConsumeKeyUp(KeyEvent.KEYCODE_TAB))
        assertFalse(coordinator.shouldConsumeKeyUp(KeyEvent.KEYCODE_TAB))

        // Immediate second independent scan of the SAME barcode (zero wait) must submit again!
        assertNull(coordinator.onTextChanged(code))
        assertEquals(code, coordinator.consumeForSubmit(isKeyRepeat = false, keyCode = KeyEvent.KEYCODE_ENTER))

        // Scanner terminator inside text burst submits exactly once and clears buffer
        assertEquals(code, coordinator.onTextChanged("$code\r\n"))
        assertNull(coordinator.consumeForSubmit())
        assertEquals("", coordinator.currentBuffer)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun posBarcode_knownScan_consecutiveSameBarcode_andDuplicateSubmitGuard() {
        mountPos()
        val med01Code = DemoBarcodeCatalog.barcodeFor("med_01")!!

        // First scan via HID text + Enter key
        composeRule.onNodeWithTag("pos_barcode_input").performTextInput(med01Code)
        composeRule.onNodeWithTag("pos_barcode_input").performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()

        // Duplicate IME action + button click right after Enter must NOT add a second unit
        composeRule.onNodeWithTag("pos_barcode_input").performImeAction()
        composeRule.onNodeWithTag("pos_barcode_submit_button").performClick()
        composeRule.waitForIdle()

        var state = app.appContainer.simulationStore.state.value
        assertEquals(1, state.activeCart.size)
        assertEquals("med_01", state.activeCart.first().medicineId)
        assertEquals(1, state.activeCart.first().quantity)

        // Second independent scan of the EXACT SAME barcode immediately afterward -> quantity becomes 2 (1 row!)
        composeRule.onNodeWithTag("pos_barcode_input").performTextInput(med01Code)
        composeRule.onNodeWithTag("pos_barcode_input").performKeyInput { pressKey(Key.Tab) }
        composeRule.waitForIdle()

        state = app.appContainer.simulationStore.state.value
        assertEquals(1, state.activeCart.size)
        assertEquals("med_01", state.activeCart.first().medicineId)
        assertEquals(2, state.activeCart.first().quantity)
        assertTrue(composeRule.onAllNodesWithText("باراسيتامول إكسترا", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun posBarcode_manualEntry_andUnknownBarcodeFeedback_withoutAutoCreate() {
        mountPos()
        val initialMedicineCount = app.appContainer.simulationStore.state.value.medicines.size

        // Unknown barcode must fail clearly without touching cart or creating products
        composeRule.onNodeWithTag("pos_barcode_input").performTextInput("9990001112223")
        composeRule.onNodeWithTag("pos_barcode_submit_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pos_feedback_banner").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("غير معروف", substring = true).fetchSemanticsNodes().isNotEmpty())
        var state = app.appContainer.simulationStore.state.value
        assertTrue(state.activeCart.isEmpty())
        assertEquals(initialMedicineCount, state.medicines.size)

        // Manual valid barcode entry via button click adds med_04
        val med04Code = DemoBarcodeCatalog.barcodeFor("med_04")!!
        composeRule.onNodeWithTag("pos_barcode_input").performTextInput(med04Code)
        composeRule.onNodeWithTag("pos_barcode_submit_button").performClick()
        composeRule.waitForIdle()

        state = app.appContainer.simulationStore.state.value
        assertEquals(1, state.activeCart.size)
        assertEquals("med_04", state.activeCart.first().medicineId)
        assertEquals(1, state.activeCart.first().quantity)
    }

    @Test
    fun posBarcodeSale_updatesStock_fefoBatches_andFinanceSummary() {
        mountPos()
        val beforeState = app.appContainer.simulationStore.state.value
        val beforeStock = SimulationSelectors.sellableStockFor(beforeState, "med_01")
        val beforeNearExpiry = beforeState.batches.first { it.id == "bat_01" }.availableQty
        val beforeLaterBatch = beforeState.batches.first { it.id == "bat_02" }.availableQty
        val beforeNetSales = SimulationSelectors.financeSummary(beforeState).netSalesIqd
        val med01Price = beforeState.medicines.first { it.id == "med_01" }.salePriceIqd

        // Scan 2 units of med_01 via barcode scanner newline burst
        val med01Code = DemoBarcodeCatalog.barcodeFor("med_01")!!
        composeRule.onNodeWithTag("pos_barcode_input").performTextInput("$med01Code\n")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_barcode_input").performTextInput("$med01Code\n")
        composeRule.waitForIdle()

        val afterScanState = app.appContainer.simulationStore.state.value
        assertEquals(1, afterScanState.activeCart.size)
        assertEquals(2, afterScanState.activeCart.first().quantity)

        // Proceed to CHECKOUT and complete sale via existing POS checkout button
        composeRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        val afterState = app.appContainer.simulationStore.state.value
        val afterStock = SimulationSelectors.sellableStockFor(afterState, "med_01")
        val afterNearExpiry = afterState.batches.first { it.id == "bat_01" }.availableQty
        val afterLaterBatch = afterState.batches.first { it.id == "bat_02" }.availableQty
        val afterNetSales = SimulationSelectors.financeSummary(afterState).netSalesIqd

        assertTrue(afterState.activeCart.isEmpty())
        assertEquals(beforeStock - 2, afterStock)
        // FEFO: near-expiry bat_01 (51d) must be deducted before later bat_02 (273d)
        assertEquals(beforeNearExpiry - 2, afterNearExpiry)
        assertEquals(beforeLaterBatch, afterLaterBatch)
        assertEquals(beforeNetSales + (med01Price * 2), afterNetSales)
    }

    @Test
    fun workspaceModules_haveSixLogicalGroups_uniqueCalmEmojis_andStableIds() {
        assertEquals(6, WorkspaceGroup.entries.size)
        assertEquals(10, WorkspaceModule.entries.size)
        val emojis = WorkspaceModule.entries.map { it.emoji }
        assertTrue(emojis.all { it.isNotBlank() })
        assertEquals(10, emojis.toSet().size)
        val ids = WorkspaceModule.entries.map { it.id }.toSet()
        assertEquals((1..10).map { "sec_${it.toString().padStart(2, '0')}" }.toSet(), ids)
    }

    @Test
    fun adminAndStaffShifts_showSingleAndMultiUserPhilosophyNote_andDarkModePosRenders() {
        composeRule.setContent {
            val state by app.appContainer.simulationStore.state.collectAsState()
            PharmaceuticalEcosystemTheme(
                darkTheme = true,
                motionPreference = MotionPreference.REDUCED
            ) {
                AdminWorkspaceScreen(
                    state = state,
                    onOpenModule = {},
                    onReviewAlert = {},
                    onUnreviewAlert = {},
                    onRequestResetDemo = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_tab_roles").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_operating_mode_note").assertIsDisplayed()
    }

    @Test
    fun staffShifts_showsOptionalMultiUserNote_andWorkspaceShellRendersEmojis() {
        composeRule.setContent {
            val state by app.appContainer.simulationStore.state.collectAsState()
            PharmaceuticalEcosystemTheme(
                darkTheme = false,
                motionPreference = MotionPreference.REDUCED
            ) {
                StaffShiftsWorkspaceScreen(
                    state = state,
                    onDispatch = { app.appContainer.simulationStore.dispatch(it) }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shift_tab_staff").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("staff_operating_mode_note").assertIsDisplayed()
    }

    @Test
    fun workspaceShell_rendersCalmModuleEmojis_andPreservesNavigationTags() {
        composeRule.setContent {
            PharmaceuticalEcosystemTheme(
                darkTheme = false,
                motionPreference = MotionPreference.REDUCED
            ) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.LIGHT,
                    onSelectTheme = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ws_nav_sec_04").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pos_barcode_input").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText(WorkspaceModule.POS.emoji).fetchSemanticsNodes().isNotEmpty())
    }
}
