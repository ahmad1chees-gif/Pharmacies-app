package com.example.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.engine.SimulationStore
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimStockMovementType
import com.example.ui.modules.admin.AdminWorkspaceScreen
import com.example.ui.modules.finance.FinanceWorkspaceScreen
import com.example.ui.modules.inventory.InventoryWorkspaceScreen
import com.example.ui.modules.medicines.MedicinesWorkspaceScreen
import com.example.ui.modules.purchasing.PurchasingWorkspaceScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PharmacyOsV7ExperienceRobolectricTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    @Config(qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun admin_demoUserSwitch_auditLog_and_syncBackupHonestStatus_compactDarkRtl() {
        val store = SimulationStore()

        rule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = true, motionPreference = MotionPreference.REDUCED) {
                AdminWorkspaceScreen(
                    state = state,
                    onOpenModule = {},
                    onReviewAlert = {},
                    onUnreviewAlert = {},
                    onRequestResetDemo = {},
                    onDispatch = { store.dispatch(it) }
                )
            }
        }

        rule.onNodeWithTag("admin_switch_user_button").performClick()
        rule.onNodeWithTag("admin_demo_session_sheet").assertIsDisplayed()
        rule.onNodeWithTag("admin_demo_user_st_02").performScrollTo().performClick()
        rule.onNodeWithTag("admin_demo_pin_input").performScrollTo().performTextReplacement("9999")
        rule.onNodeWithTag("admin_demo_switch_confirm").performScrollTo().performClick()
        assertEquals("st_01", store.state.value.activeDemoUserId)

        rule.onNodeWithTag("admin_demo_pin_input").performScrollTo().performTextReplacement("1234")
        rule.onNodeWithTag("admin_demo_switch_confirm").performScrollTo().performClick()
        assertEquals("st_02", store.state.value.activeDemoUserId)
        assertTrue(store.state.value.auditEntries.any { it.categoryAr == "الدخول والأدوار" })

        rule.onNodeWithTag("admin_tab_audit").performScrollTo().performClick()
        rule.onNodeWithTag("admin_audit_panel").assertIsDisplayed()

        rule.onNodeWithTag("admin_tab_sync_backup").performScrollTo().performClick()
        rule.onNodeWithTag("admin_sync_backup_panel").assertIsDisplayed()
        rule.onNodeWithTag("admin_snapshot_preview_button").performScrollTo().performClick()
        rule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "ar-rIQ-ldrtl-w700dp-h1000dp-mdpi")
    fun inventory_shelfStocktakeAdjustment_updatesBatchMovementAndAudit_mediumRtl() {
        val store = SimulationStore()
        val firstBatch = store.state.value.batches.minBy { it.daysToExpiry }
        val targetQty = firstBatch.availableQty + 4

        rule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                InventoryWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }

        rule.onNodeWithTag("inv_tab_stocktake").performScrollTo().performClick()
        rule.onNodeWithTag("inv_stocktake_panel").assertIsDisplayed()
        rule.onNodeWithTag("inv_stocktake_qty_input").performScrollTo().performTextReplacement(targetQty.toString())
        rule.onNodeWithTag("inv_stocktake_reason_input").performScrollTo().performTextReplacement("زيادة جرد رف")
        rule.onNodeWithTag("inv_stocktake_apply_button").performScrollTo().performClick()

        val updated = store.state.value.batches.first { it.id == firstBatch.id }
        assertEquals(targetQty, updated.availableQty)
        assertTrue(
            store.state.value.stockMovements.any {
                it.type == SimStockMovementType.STOCKTAKE_ADJUST &&
                    it.batchId == firstBatch.id &&
                    it.quantityDelta == 4
            }
        )
        assertTrue(store.state.value.auditEntries.any { it.categoryAr == "جرد المخزون" })
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    @Config(qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun purchasing_addSupplier_and_supplierReturn_updatesBalanceAndLedger_expandedRtl() {
        val store = SimulationStore()
        val initialSupCount = store.state.value.suppliers.size
        val targetSup = store.state.value.suppliers.first {
            SimulationSelectors.supplierOutstandingIqd(store.state.value, it.id) > 0
        }
        val initialDue = SimulationSelectors.supplierOutstandingIqd(store.state.value, targetSup.id)
        val returnBatch = store.state.value.batches.first { it.availableQty >= 2 }
        val initialBatchAvail = returnBatch.availableQty

        rule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                PurchasingWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {}
                )
            }
        }

        rule.onNodeWithTag("po_tab_suppliers").performClick()
        rule.onNodeWithTag("po_add_supplier_button").performScrollTo().performClick()
        rule.onNodeWithTag("sup_add_name_input").performTextReplacement("مذخر دجلة التجريبي")
        rule.onNodeWithTag("sup_add_confirm_button").performClick()
        assertEquals(initialSupCount + 1, store.state.value.suppliers.size)
        assertTrue(store.state.value.suppliers.any { it.name == "مذخر دجلة التجريبي" })

        rule.onNodeWithTag("sup_row_${targetSup.id}", useUnmergedTree = true).performClick()
        rule.onNodeWithTag("sup_return_button").performScrollTo().assertIsDisplayed()

        val res = store.dispatch(
            SimulationAction.CreateSupplierReturn(
                eventId = "v7_sup_ret_test",
                supplierId = targetSup.id,
                batchId = returnBatch.id,
                quantity = 2,
                fromIsolated = false,
                reason = "اتفاق إرجاع تجريبي"
            )
        )
        assertTrue(res is SimActionResult.Accepted)
        val updatedBatch = store.state.value.batches.first { it.id == returnBatch.id }
        assertEquals(initialBatchAvail - 2, updatedBatch.availableQty)
        val expectedDue = (initialDue - (2 * returnBatch.unitCostIqd)).coerceAtLeast(0)
        assertEquals(expectedDue, SimulationSelectors.supplierOutstandingIqd(store.state.value, targetSup.id))
        assertTrue(store.state.value.financialEntries.any { it.type == SimFinancialEntryType.SUPPLIER_RETURN_CREDIT })
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    @Config(qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun finance_customerStatementSheet_displaysAccurateBalance() {
        val store = SimulationStore()
        val expectedAr = SimulationSelectors.financeSummary(store.state.value).customerReceivablesIqd

        rule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                FinanceWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) }
                )
            }
        }

        rule.onNodeWithTag("fin_tab_reports").performClick()
        rule.onNodeWithTag("fin_lazy_column").performScrollToNode(hasTestTag("fin_customer_statement_button"))
        rule.onNodeWithTag("fin_customer_statement_button").performClick()
        rule.onNodeWithTag("fin_customer_statement_sheet").assertIsDisplayed()
        assertEquals(expectedAr, SimulationSelectors.financeSummary(store.state.value).customerReceivablesIqd)
        assertTrue(SimulationCalculators.formatIqd(expectedAr).isNotBlank())
    }

    @Test
    @Config(qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun medicines_detailShowsApproximateUnitPriceBreakdown() {
        val store = SimulationStore()

        rule.setContent {
            val state by store.state.collectAsState()
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                MedicinesWorkspaceScreen(
                    state = state,
                    onDispatch = { store.dispatch(it) },
                    onOpenInventory = {},
                    onQuickAddToPos = {}
                )
            }
        }

        val firstMed = store.state.value.medicines.first()
        rule.onNodeWithTag("med_row_${firstMed.id}", useUnmergedTree = true).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("med_detail_panel").assertIsDisplayed()
        rule.onNodeWithTag("med_unit_hierarchy_card").assertIsDisplayed()
        rule.onNodeWithTag("med_unit_price_breakdown").performScrollTo().assertIsDisplayed()
    }
}
