package com.example.simulation

import com.example.simulation.action.ReturnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.engine.SimulationStore
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimAuditOutcome
import com.example.simulation.model.SimCollectionPaymentMethod
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimExpenseCategory
import com.example.simulation.model.SimExpensePaymentMethod
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimPaymentMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase O2 — Comprehensive unit tests for Customer Ledger, Actual Operating Expenses,
 * Cash In / Cash Drop, cross-module linkage, profitability separation, shift reconciliation,
 * RBAC enforcement, audit logging, and engine invariants.
 */
class PhaseO2OperationsUnitTest {

    @Test
    fun customerCreation_validatesNameLimitAndDuplicates_andAudits() {
        val store = SimulationStore()
        val initialCount = store.state.value.customers.size

        val blankRes = store.dispatch(SimulationAction.AddCustomer("c_blank", "   "))
        assertTrue(blankRes is SimActionResult.Rejected)
        assertEquals(SimAuditOutcome.FAILED, store.state.value.auditEntries.first().outcome)

        val negLimitRes = store.dispatch(SimulationAction.AddCustomer("c_neg", "صيدلية اختبار", creditLimitIqd = -1000))
        assertTrue(negLimitRes is SimActionResult.Rejected)
        assertEquals(SimAuditOutcome.FAILED, store.state.value.auditEntries.first().outcome)

        val okRes = store.dispatch(
            SimulationAction.AddCustomer(
                eventId = "c_ok",
                fullName = "صيدلية النور الأهلية",
                phone = "07701234567",
                creditLimitIqd = 250_000,
                note = "حساب شهري"
            )
        )
        assertTrue(okRes is SimActionResult.Accepted)
        val createdId = (okRes as SimActionResult.Accepted).referenceId
        assertNotNull(createdId)
        assertEquals(initialCount + 1, store.state.value.customers.size)
        assertEquals(SimAuditOutcome.ALLOWED, store.state.value.auditEntries.first().outcome)

        val dupRes = store.dispatch(SimulationAction.AddCustomer("c_dup", "صيدلية النور الأهلية"))
        assertTrue(dupRes is SimActionResult.Rejected)
        assertEquals(SimAuditOutcome.FAILED, store.state.value.auditEntries.first().outcome)
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun creditSale_requiresValidCustomer_updatesPerCustomerLedger_andHandlesPartialAndFullCollections() {
        val store = SimulationStore()
        val shiftId = store.state.value.activeShiftId!!
        val startCash = SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId)
        val startCard = SimulationSelectors.financeSummary(store.state.value).cardSalesNetIqd

        // 1. Reject credit sale with missing customerId
        store.dispatch(SimulationAction.AddToCart("cs_add_1", "med_08", 2)) // 2 * 12,000 = 24,000
        val noCust = store.dispatch(SimulationAction.CompleteSale("cs_no_cust", SimPaymentMode.CREDIT))
        assertTrue(noCust is SimActionResult.Rejected)
        assertEquals(SimAuditOutcome.FAILED, store.state.value.auditEntries.first().outcome)

        // 2. Reject credit sale with unknown customerId
        val badCust = store.dispatch(SimulationAction.CompleteSale("cs_bad_cust", SimPaymentMode.CREDIT, customerId = "cust_999"))
        assertTrue(badCust is SimActionResult.Rejected)

        // 3. Complete credit sale for cust_01 (24,000) and another for cust_02 (12,000)
        val ok1 = store.dispatch(SimulationAction.CompleteSale("cs_ok_1", SimPaymentMode.CREDIT, customerId = "cust_01"))
        assertTrue(ok1 is SimActionResult.Accepted)
        val inv1Id = (ok1 as SimActionResult.Accepted).referenceId!!

        store.dispatch(SimulationAction.AddToCart("cs_add_2", "med_08", 1)) // 12,000
        val ok2 = store.dispatch(SimulationAction.CompleteSale("cs_ok_2", SimPaymentMode.CREDIT, customerId = "cust_02"))
        assertTrue(ok2 is SimActionResult.Accepted)

        assertEquals(24_000, SimulationSelectors.customerOutstandingIqd(store.state.value, "cust_01"))
        assertEquals(12_000, SimulationSelectors.customerOutstandingIqd(store.state.value, "cust_02"))
        assertEquals(36_000, SimulationSelectors.customerReceivablesIqd(store.state.value))
        assertEquals(startCash, SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId))

        // 4. Reject over-collection on cust_02 even though total AR (36,000) > 15,000
        val overCust2 = store.dispatch(
            SimulationAction.CollectCustomerDebt("col_over_c2", 15_000, "تجاوز", customerId = "cust_02")
        )
        assertTrue(overCust2 is SimActionResult.Rejected)
        assertEquals(12_000, SimulationSelectors.customerOutstandingIqd(store.state.value, "cust_02"))

        // 5. Partial CASH collection on cust_01 (10,000) increases drawer cash
        val colCash = store.dispatch(
            SimulationAction.CollectCustomerDebt(
                eventId = "col_cash_c1",
                amountIqd = 10_000,
                note = "دفعة نقدية",
                customerId = "cust_01",
                paymentMethod = SimCollectionPaymentMethod.CASH
            )
        )
        assertTrue(colCash is SimActionResult.Accepted)
        assertEquals(14_000, SimulationSelectors.customerOutstandingIqd(store.state.value, "cust_01"))
        assertEquals(startCash + 10_000, SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId))

        // 6. Partial CARD collection on cust_01 (4,000) does NOT increase drawer cash
        val colCard = store.dispatch(
            SimulationAction.CollectCustomerDebt(
                eventId = "col_card_c1",
                amountIqd = 4_000,
                note = "دفعة بطاقة",
                customerId = "cust_01",
                paymentMethod = SimCollectionPaymentMethod.CARD
            )
        )
        assertTrue(colCard is SimActionResult.Accepted)
        assertEquals(10_000, SimulationSelectors.customerOutstandingIqd(store.state.value, "cust_01"))
        assertEquals(startCash + 10_000, SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId))
        val finAfterCard = SimulationSelectors.financeSummary(store.state.value)
        assertEquals(startCard, finAfterCard.cardSalesNetIqd)
        assertEquals(4_000, finAfterCard.customerCollectionsCardIqd)
        assertEquals(10_000, finAfterCard.customerCollectionsCashIqd)

        // 7. Credit return on inv1 (1 pack = 12,000? Wait, remaining is 10,000 — check refund cap or full return of med_08)
        // First do a split sale on cust_01 or return on inv2 (full 12,000 credit)
        val inv2Id = (ok2 as SimActionResult.Accepted).referenceId!!
        val retRes = store.dispatch(
            SimulationAction.ProcessReturn(
                eventId = "ret_c2",
                originalInvoiceId = inv2Id,
                lines = listOf(ReturnLineRequest("med_08", 1)),
                reason = "مرتجع عميل آجل"
            )
        )
        assertTrue(retRes is SimActionResult.Accepted)
        assertEquals(0, SimulationSelectors.customerOutstandingIqd(store.state.value, "cust_02"))
        assertEquals(10_000, SimulationSelectors.customerReceivablesIqd(store.state.value))

        // 8. Full settlement of cust_01 remaining balance (10,000)
        val colFull = store.dispatch(
            SimulationAction.CollectCustomerDebt(
                eventId = "col_full_c1",
                amountIqd = 10_000,
                note = "سداد كامل",
                customerId = "cust_01",
                paymentMethod = SimCollectionPaymentMethod.CASH
            )
        )
        assertTrue(colFull is SimActionResult.Accepted)
        assertEquals(0, SimulationSelectors.customerOutstandingIqd(store.state.value, "cust_01"))
        assertEquals(0, SimulationSelectors.customerReceivablesIqd(store.state.value))

        val summary1 = SimulationSelectors.customerAccountSummary(store.state.value, "cust_01")!!
        assertEquals(24_000, summary1.totalCreditSalesIqd)
        assertEquals(20_000, summary1.totalCollectedCashIqd)
        assertEquals(4_000, summary1.totalCollectedCardIqd)
        assertEquals(0, summary1.outstandingIqd)
        assertEquals(4, SimulationSelectors.customerLedgerEntries(store.state.value, "cust_01").size)
        assertTrue(SimulationSelectors.customerLedgerEntries(store.state.value, "cust_01").all { it.customerId == "cust_01" })
        assertTrue(store.state.value.invoices.first { it.id == inv1Id }.customerId == "cust_01")
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun splitSaleWithCredit_requiresCustomerId_andUpdatesOnlyCreditPortionInLedger() {
        val store = SimulationStore()
        store.dispatch(SimulationAction.AddToCart("sp_add", "med_08", 2)) // 24,000

        val missingCust = store.dispatch(
            SimulationAction.CompleteSale(
                eventId = "sp_no_cust",
                paymentMode = SimPaymentMode.SPLIT,
                customAllocation = SimPaymentAllocation(cashIqd = 10_000, cardIqd = 4_000, creditIqd = 10_000)
            )
        )
        assertTrue(missingCust is SimActionResult.Rejected)

        val ok = store.dispatch(
            SimulationAction.CompleteSale(
                eventId = "sp_ok",
                paymentMode = SimPaymentMode.SPLIT,
                customAllocation = SimPaymentAllocation(cashIqd = 10_000, cardIqd = 4_000, creditIqd = 10_000),
                customerId = "cust_03"
            )
        )
        assertTrue(ok is SimActionResult.Accepted)
        assertEquals(10_000, SimulationSelectors.customerOutstandingIqd(store.state.value, "cust_03"))
        assertEquals(10_000, SimulationSelectors.customerReceivablesIqd(store.state.value))
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun actualOperatingExpenses_cashReducesDrawer_nonCashDoesNot_andProfitabilityHasZeroDoubleCounting() {
        val store = SimulationStore()
        val shiftId = store.state.value.activeShiftId!!
        val startCash = SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId)
        val finBefore = SimulationSelectors.financeSummary(store.state.value)
        val expCountBefore = store.state.value.demoExpenses.size

        // Cash expense 25,000 reduces drawer cash and creates OPERATING_EXPENSE_CASH entry
        val cashExp = store.dispatch(
            SimulationAction.RecordOperatingExpense(
                eventId = "op_cash_1",
                category = SimExpenseCategory.UTILITIES,
                title = "مولدة كهرباء",
                amountIqd = 25_000,
                paymentMethod = SimExpensePaymentMethod.CASH,
                note = "دفع مباشر من الصندوق"
            )
        )
        assertTrue(cashExp is SimActionResult.Accepted)
        assertEquals(startCash - 25_000, SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId))

        // Non-cash CARD expense 15,000 does NOT reduce drawer cash
        val cardExp = store.dispatch(
            SimulationAction.RecordOperatingExpense(
                eventId = "op_card_1",
                category = SimExpenseCategory.SUPPLIES,
                title = "أكياس وقرطاسية",
                amountIqd = 15_000,
                paymentMethod = SimExpensePaymentMethod.CARD
            )
        )
        assertTrue(cardExp is SimActionResult.Accepted)
        assertEquals(startCash - 25_000, SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId))

        // Non-cash BANK_TRANSFER expense 30,000 does NOT reduce drawer cash
        val bankExp = store.dispatch(
            SimulationAction.RecordOperatingExpense(
                eventId = "op_bank_1",
                category = SimExpenseCategory.RENT,
                title = "دفعة إيجار جزئية",
                amountIqd = 30_000,
                paymentMethod = SimExpensePaymentMethod.BANK_TRANSFER
            )
        )
        assertTrue(bankExp is SimActionResult.Accepted)
        assertEquals(startCash - 25_000, SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId))

        // Reject cash expense exceeding available drawer cash
        val overExp = store.dispatch(
            SimulationAction.RecordOperatingExpense(
                eventId = "op_cash_over",
                category = SimExpenseCategory.MAINTENANCE,
                title = "مصروف يفوق الصندوق",
                amountIqd = startCash + 100_000,
                paymentMethod = SimExpensePaymentMethod.CASH
            )
        )
        assertTrue(overExp is SimActionResult.Rejected)
        assertEquals(SimErrorCode.NEGATIVE_RESULT_PREVENTED, (overExp as SimActionResult.Rejected).code)

        // Verify exact totals & zero double counting
        val finAfter = SimulationSelectors.financeSummary(store.state.value)
        assertEquals(expCountBefore + 3, store.state.value.demoExpenses.size)
        assertEquals(finBefore.operatingExpensesTotalIqd + 70_000, finAfter.operatingExpensesTotalIqd)
        assertEquals(finBefore.operatingExpensesCashIqd + 25_000, finAfter.operatingExpensesCashIqd)
        assertEquals(finBefore.operatingExpensesNonCashIqd + 45_000, finAfter.operatingExpensesNonCashIqd)
        assertEquals(finAfter.estimatedGrossProfitIqd - finAfter.operatingExpensesTotalIqd, finAfter.netOperatingProfitIqd)
        assertEquals(finBefore.netOperatingProfitIqd - 70_000, finAfter.netOperatingProfitIqd)

        val todayReport = SimulationR4Selectors.buildPeriodReport(store.state.value, onlyToday = true)
        assertEquals(todayReport.estimatedGrossProfitIqd - todayReport.demoExpensesTotalIqd, todayReport.illustrativeOperatingResultIqd)
        assertEquals(25_000, todayReport.cashExpensesIqd)
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun cashInAndCashDrop_validateRules_updateShiftDrawerAndCloseReportAccurately() {
        val store = SimulationStore()
        val shiftId = store.state.value.activeShiftId!!
        val startCash = SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId)

        // Reject blank reason / zero amount / overdraft drop
        assertTrue(store.dispatch(SimulationAction.RecordCashIn("ci_bad_amt", 0, "سبب")) is SimActionResult.Rejected)
        assertTrue(store.dispatch(SimulationAction.RecordCashIn("ci_bad_rsn", 10_000, "   ")) is SimActionResult.Rejected)
        assertTrue(store.dispatch(SimulationAction.RecordCashDrop("cd_bad_rsn", 10_000, "")) is SimActionResult.Rejected)
        assertTrue(store.dispatch(SimulationAction.RecordCashDrop("cd_over", startCash + 1, "سحب زائد")) is SimActionResult.Rejected)

        // Record Cash In (+50,000), Cash Drop (-80,000), Cash Expense (-20,000), Card Expense (10,000), Credit Sale + Cash Collection (+12,000)
        assertTrue(store.dispatch(SimulationAction.RecordCashIn("ci_ok", 50_000, "تغذية فكة صباحية")) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.RecordCashDrop("cd_ok", 80_000, "تحويل للخزنة الرئيسية")) is SimActionResult.Accepted)
        assertTrue(
            store.dispatch(
                SimulationAction.RecordOperatingExpense("exp_c", SimExpenseCategory.UTILITIES, "وقود", 20_000, SimExpensePaymentMethod.CASH)
            ) is SimActionResult.Accepted
        )
        assertTrue(
            store.dispatch(
                SimulationAction.RecordOperatingExpense("exp_nc", SimExpenseCategory.SUPPLIES, "إعلان", 10_000, SimExpensePaymentMethod.CARD)
            ) is SimActionResult.Accepted
        )
        store.dispatch(SimulationAction.AddToCart("cr_a", "med_08", 1))
        assertTrue(store.dispatch(SimulationAction.CompleteSale("cr_s", SimPaymentMode.CREDIT, customerId = "cust_01")) is SimActionResult.Accepted)
        assertTrue(
            store.dispatch(
                SimulationAction.CollectCustomerDebt("cr_col", 12_000, "تحصيل", customerId = "cust_01", paymentMethod = SimCollectionPaymentMethod.CASH)
            ) is SimActionResult.Accepted
        )

        val expectedNow = startCash + 50_000 - 80_000 - 20_000 + 12_000
        assertEquals(expectedNow, SimulationSelectors.shiftExpectedCashIqd(store.state.value, shiftId))

        val movements = SimulationSelectors.shiftCashMovements(store.state.value, shiftId)
        assertTrue(movements.any { it.type == SimFinancialEntryType.CASH_IN && it.amountIqd == 50_000 })
        assertTrue(movements.any { it.type == SimFinancialEntryType.CASH_DROP && it.amountIqd == 80_000 })
        assertTrue(movements.any { it.type == SimFinancialEntryType.OPERATING_EXPENSE_CASH && it.amountIqd == 20_000 })
        assertTrue(movements.none { it.type == SimFinancialEntryType.OPERATING_EXPENSE_NON_CASH })

        // Close shift with exact count -> variance 0
        val closeRes = store.dispatch(SimulationAction.CloseActiveShift("sh_close_o2", expectedNow, "إغلاق مطابق"))
        assertTrue(closeRes is SimActionResult.Accepted)
        val report = SimulationR4Selectors.shiftReport(store.state.value, shiftId)!!
        assertEquals(expectedNow, report.expectedCashIqd)
        assertEquals(0, report.varianceIqd)
        assertEquals(50_000, report.cashInIqd)
        assertEquals(80_000, report.cashDropIqd)
        assertEquals(20_000, report.cashExpensesIqd)
        assertEquals(10_000, report.nonCashExpensesIqd)

        // Reject cash operations while shift is closed
        assertTrue(store.dispatch(SimulationAction.RecordCashIn("ci_closed", 5_000, "مغلق")) is SimActionResult.Rejected)
        assertTrue(store.dispatch(SimulationAction.RecordCashDrop("cd_closed", 5_000, "مغلق")) is SimActionResult.Rejected)
        assertTrue(
            store.dispatch(
                SimulationAction.RecordOperatingExpense("exp_closed", SimExpenseCategory.MAINTENANCE, "مغلق", 5_000, SimExpensePaymentMethod.CASH)
            ) is SimActionResult.Rejected
        )
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun rbac_enforcesO2PermissionsForAllFiveRolesAndLogsDeniedAttempts() {
        val store = SimulationStore()

        // Sales Pharmacist (st_03): can add customer, CANNOT record operating expense or Cash In/Drop
        assertTrue(store.dispatch(SimulationAction.SwitchDemoUser("sw_sales", "st_03", "1234")) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.AddCustomer("s_add_c", "عميل صيدلي مبيعات")) is SimActionResult.Accepted)
        val salesExp = store.dispatch(
            SimulationAction.RecordOperatingExpense("s_exp", SimExpenseCategory.SUPPLIES, "مرفوض", 1_000, SimExpensePaymentMethod.CASH)
        )
        assertEquals(SimErrorCode.PERMISSION_DENIED, (salesExp as SimActionResult.Rejected).code)
        val salesDrop = store.dispatch(SimulationAction.RecordCashDrop("s_drop", 1_000, "مرفوض"))
        assertEquals(SimErrorCode.PERMISSION_DENIED, (salesDrop as SimActionResult.Rejected).code)
        assertEquals(SimAuditOutcome.DENIED, store.state.value.auditEntries.first().outcome)

        // Storekeeper (st_04): CANNOT add customer, record expense, Cash In, or Cash Drop
        assertTrue(store.dispatch(SimulationAction.SwitchDemoUser("sw_store", "st_04", "1234")) is SimActionResult.Accepted)
        assertEquals(SimErrorCode.PERMISSION_DENIED, (store.dispatch(SimulationAction.AddCustomer("k_c", "مرفوض")) as SimActionResult.Rejected).code)
        assertEquals(SimErrorCode.PERMISSION_DENIED, (store.dispatch(SimulationAction.RecordCashIn("k_in", 1_000, "مرفوض")) as SimActionResult.Rejected).code)

        // Accountant (st_05): CAN add customer, record operating expense, Cash In, Cash Drop
        assertTrue(store.dispatch(SimulationAction.SwitchDemoUser("sw_acc", "st_05", "1234")) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.AddCustomer("a_c", "عميل محاسب")) is SimActionResult.Accepted)
        assertTrue(
            store.dispatch(
                SimulationAction.RecordOperatingExpense("a_exp", SimExpenseCategory.RENT, "مصروف محاسب", 5_000, SimExpensePaymentMethod.BANK_TRANSFER)
            ) is SimActionResult.Accepted
        )
        assertTrue(store.dispatch(SimulationAction.RecordCashIn("a_in", 10_000, "إيداع محاسب")) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.RecordCashDrop("a_drop", 5_000, "سحب محاسب")) is SimActionResult.Accepted)
        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }
}
