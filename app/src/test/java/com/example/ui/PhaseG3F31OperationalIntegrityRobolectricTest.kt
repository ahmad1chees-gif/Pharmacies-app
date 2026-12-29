package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimCartLine
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.ui.modules.pos.PosCartCheckoutPanel
import com.example.ui.modules.pos.PosInvoicesReturnsSection
import com.example.ui.modules.purchasing.GrnSection
import com.example.ui.modules.purchasing.PurchasingWorkspaceScreen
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
class PhaseG3F31OperationalIntegrityRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("g3f31_setup_${System.nanoTime()}")
    }

    @Test
    fun `return quantities persist across state restoration without changing simulation state G3E-007`() {
        val store = app.appContainer.simulationStore
        assertTrue(store.dispatch(SimulationAction.AddToCart("g3f31_add_1", "med_01", 3)) is SimActionResult.Accepted)
        val sale = store.dispatch(
            SimulationAction.CompleteSale("g3f31_sale_1", SimPaymentMode.CASH)
        ) as SimActionResult.Accepted
        val invoiceId = sale.referenceId!!
        val initialReturnCount = store.state.value.saleReturns.size

        val restorationTester = StateRestorationTester(composeTestRule)
        restorationTester.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosInvoicesReturnsSection(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    initialSelectedInvoiceId = invoiceId
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ret_inc_med_01", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.onNodeWithTag("ret_inc_med_01", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_confirm_return_button", useUnmergedTree = true)
            .performScrollTo()
            .assert(hasAnyDescendant(hasText("2 علبة", substring = true)))

        restorationTester.emulateSavedInstanceStateRestore()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_return_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_confirm_return_button", useUnmergedTree = true)
            .performScrollTo()
            .assert(hasAnyDescendant(hasText("2 علبة", substring = true)))
        assertEquals(initialReturnCount, store.state.value.saleReturns.size)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `suppliers back handler closes detail before leaving suppliers tab on compact width G3E-008`() {
        val store = app.appContainer.simulationStore

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PurchasingWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("po_tab_suppliers").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sup_row_sup_03", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_detail_panel").assertIsDisplayed()

        // First back press closes supplier detail, staying on Suppliers tab
        composeTestRule.runOnUiThread {
            composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_filter_all").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("طلبات الشراء المرتبطة", substring = true).fetchSemanticsNodes().isEmpty())

        // Second back press returns from Suppliers tab to Orders tab
        composeTestRule.runOnUiThread {
            composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("po_filter_all").assertIsDisplayed()
    }

    @Test
    fun `grn empty state shows Arabic status labels instead of raw enum names G3E-005`() {
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                GrnSection(
                    goodsReceipts = emptyList(),
                    poNumberById = emptyMap(),
                    medNameById = emptyMap(),
                    supNameById = emptyMap()
                )
            }
        }
        composeTestRule.waitForIdle()

        assertTrue(composeTestRule.onAllNodesWithText("ORDERED", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("PARTIALLY_RECEIVED", substring = true).fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithText(SimPurchaseOrderStatus.ORDERED.labelAr, substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText(SimPurchaseOrderStatus.PARTIALLY_RECEIVED.labelAr, substring = true).assertIsDisplayed()
    }

    @Test
    fun `supplier invoice preview and ledger rows use po number as commercial reference G3E-006`() {
        val store = app.appContainer.simulationStore
        assertTrue(
            store.dispatch(
                SimulationAction.RecordSupplierPayment(
                    eventId = "g3f31_pay_fin4",
                    supplierId = "sup_03",
                    amountIqd = 25_000,
                    note = "دفعة جزئية",
                    targetInvoiceEntryId = "fin_4"
                )
            ) is SimActionResult.Accepted
        )
        val payEntry = store.state.value.financialEntries.last {
            it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH && it.linkedInvoiceEntryId == "fin_4"
        }

        composeTestRule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PurchasingWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("po_row_PO-2026-099", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("po_invoice_preview_card", useUnmergedTree = true)
            .performScrollTo()
            .assert(hasAnyDescendant(hasText("PO-2026-099", substring = false)))
        assertTrue(composeTestRule.onAllNodesWithText("FIN_4", substring = false).fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithTag("po_tab_suppliers").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sup_row_sup_03", useUnmergedTree = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sup_ledger_row_fin_4", useUnmergedTree = true)
            .performScrollTo()
            .assert(hasAnyDescendant(hasText("فاتورة مورد (PO-2026-099)", substring = false)))
        composeTestRule.onNodeWithTag("sup_ledger_row_${payEntry.id}", useUnmergedTree = true)
            .performScrollTo()
            .assert(hasAnyDescendant(hasText("مخصصة للفاتورة PO-2026-099", substring = true)))
    }

    @Test
    fun `missing cart medicine shows warning row blocks sale and removes only itself G3E-014`() {
        val store = app.appContainer.simulationStore
        val initial = store.state.value.copy(
            activeCart = listOf(
                SimCartLine(medicineId = "med_01", quantity = 2),
                SimCartLine(medicineId = "med_missing_999", quantity = 3)
            )
        )
        var currentState by mutableStateOf(initial)

        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PosCartCheckoutPanel(
                    state = currentState,
                    onDispatch = { action ->
                        if (action is SimulationAction.RemoveFromCart) {
                            currentState = currentState.copy(
                                activeCart = currentState.activeCart.filterNot { it.medicineId == action.medicineId }
                            )
                            SimActionResult.Accepted(
                                eventId = action.eventId,
                                summaryAr = "تم حذف الصنف من السلة.",
                                referenceId = action.medicineId
                            )
                        } else {
                            store.dispatch(action)
                        }
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pos_cart_missing_line_med_missing_999").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_cart_line_med_01").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_checkout_validation_hint").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsNotEnabled()

        composeTestRule.onNodeWithTag("pos_back_to_cart_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cart_rm_missing_med_missing_999").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf(SimCartLine(medicineId = "med_01", quantity = 2)), currentState.activeCart)
        assertTrue(composeTestRule.onAllNodesWithText("med_missing_999", substring = true).fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("pos_cart_line_med_01").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pos_proceed_to_checkout_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_complete_sale_button").performScrollTo().assertIsEnabled()
    }
}
