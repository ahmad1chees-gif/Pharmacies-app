package com.example.simulation.engine

import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimPrescriptionStatus
import com.example.simulation.model.SimShift
import com.example.simulation.model.SimulationState

enum class SimFinancialCategoryFilter(val labelAr: String) {
    ALL("الكل"),
    SALES("مبيعات"),
    RETURNS("مرتجعات"),
    SUPPLIER("الموردون"),
    CUSTOMER("التحصيلات"),
    CASH_BOX("الصندوق")
}

enum class SimPeriodFilter(val labelAr: String) {
    ALL("كل الفترات"),
    TODAY("اليوم"),
    PREVIOUS("سابقة")
}

data class SimPrescriptionStats(
    val newCount: Int,
    val underReviewCount: Int,
    val approvedCount: Int,
    val dispensedCount: Int,
    val rejectedCount: Int
) {
    val totalCount: Int get() = newCount + underReviewCount + approvedCount + dispensedCount + rejectedCount
    val pendingActionCount: Int get() = newCount + underReviewCount + approvedCount
}

data class SimPeriodReport(
    val periodLabelAr: String,
    val invoiceCount: Int,
    val returnCount: Int,
    val netSalesIqd: Int,
    val estimatedCogsIqd: Int,
    val estimatedGrossProfitIqd: Int,
    val demoExpensesTotalIqd: Int,
    val illustrativeOperatingResultIqd: Int,
    val cashCollectedIqd: Int,
    val supplierPaidIqd: Int
)

data class SimShiftReportSummary(
    val shift: SimShift,
    val openingCashIqd: Int,
    val cashSalesIqd: Int,
    val cashRefundsIqd: Int,
    val customerCollectionsIqd: Int,
    val supplierPaymentsIqd: Int,
    val expectedCashIqd: Int,
    val countedCashIqd: Int?,
    val varianceIqd: Int?,
    val invoiceCount: Int,
    val dispensedRxCount: Int,
    val returnCount: Int
)

/**
 * Pure derived selectors for Phase R4 modules (06 Prescriptions, 07 Finance, 08 Staff & Shifts).
 */
object SimulationR4Selectors {

    fun prescriptionStats(state: SimulationState): SimPrescriptionStats = SimPrescriptionStats(
        newCount = state.prescriptions.count { it.status == SimPrescriptionStatus.NEW },
        underReviewCount = state.prescriptions.count { it.status == SimPrescriptionStatus.UNDER_REVIEW },
        approvedCount = state.prescriptions.count { it.status == SimPrescriptionStatus.APPROVED },
        dispensedCount = state.prescriptions.count { it.status == SimPrescriptionStatus.DISPENSED },
        rejectedCount = state.prescriptions.count { it.status == SimPrescriptionStatus.REJECTED }
    )

    fun totalDemoExpensesIqd(state: SimulationState, onlyToday: Boolean = false): Int =
        state.demoExpenses
            .filter { !onlyToday || it.dateLabel == state.currentDateLabel }
            .sumOf { it.amountIqd }

    fun entryCategory(type: SimFinancialEntryType): SimFinancialCategoryFilter = when (type) {
        SimFinancialEntryType.SALE_CASH,
        SimFinancialEntryType.SALE_CARD,
        SimFinancialEntryType.SALE_CREDIT -> SimFinancialCategoryFilter.SALES
        SimFinancialEntryType.SALE_REFUND_CASH,
        SimFinancialEntryType.SALE_REFUND_CARD,
        SimFinancialEntryType.SALE_REFUND_CREDIT -> SimFinancialCategoryFilter.RETURNS
        SimFinancialEntryType.SUPPLIER_INVOICE,
        SimFinancialEntryType.SUPPLIER_PAYMENT_CASH,
        SimFinancialEntryType.SUPPLIER_RETURN_CREDIT -> SimFinancialCategoryFilter.SUPPLIER
        SimFinancialEntryType.CUSTOMER_COLLECTION_CASH -> SimFinancialCategoryFilter.CUSTOMER
        SimFinancialEntryType.OPENING_CASH -> SimFinancialCategoryFilter.CASH_BOX
    }

    fun filterFinancialEntries(
        state: SimulationState,
        period: SimPeriodFilter,
        category: SimFinancialCategoryFilter,
        query: String
    ): List<SimFinancialEntry> {
        val q = query.trim().lowercase()
        return state.financialEntries
            .filter { entry ->
                val matchPeriod = when (period) {
                    SimPeriodFilter.ALL -> true
                    SimPeriodFilter.TODAY -> entry.isLiveToday
                    SimPeriodFilter.PREVIOUS -> !entry.isLiveToday
                }
                val matchCat = category == SimFinancialCategoryFilter.ALL || entryCategory(entry.type) == category
                val matchQuery = q.isEmpty() ||
                    entry.note.lowercase().contains(q) ||
                    entry.referenceId.lowercase().contains(q) ||
                    entry.type.labelAr.lowercase().contains(q) ||
                    entry.id.lowercase().contains(q)
                matchPeriod && matchCat && matchQuery
            }
            .reversed()
    }

    fun buildPeriodReport(state: SimulationState, onlyToday: Boolean): SimPeriodReport {
        val invs = if (onlyToday) state.invoices.filter { it.isLiveToday } else state.invoices
        val rets = if (onlyToday) state.saleReturns.filter { it.isLiveToday } else state.saleReturns
        val entries = if (onlyToday) state.financialEntries.filter { it.isLiveToday } else state.financialEntries

        val gross = invs.sumOf { it.subtotalIqd }
        val disc = invs.sumOf { it.discountIqd }
        val retTotal = rets.sumOf { it.refundTotalIqd }
        val netSales = (gross - disc - retTotal).coerceAtLeast(0)

        val soldCogs = invs.sumOf { it.estimatedCogsIqd }
        val returnedCogs = rets.sumOf { ret ->
            val orig = state.invoices.firstOrNull { it.id == ret.originalInvoiceId }
            ret.lines.sumOf { rl ->
                val origLine = orig?.lines?.firstOrNull { it.medicineId == rl.medicineId }
                SimulationCalculators.returnedLineCostIqd(origLine, rl)
            }
        }
        val netCogs = (soldCogs - returnedCogs).coerceAtLeast(0)
        val grossProfit = netSales - netCogs
        val demoExp = totalDemoExpensesIqd(state, onlyToday = onlyToday)

        val cashCollected = entries
            .filter { it.type == SimFinancialEntryType.SALE_CASH || it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CASH }
            .sumOf { it.amountIqd } -
            entries.filter { it.type == SimFinancialEntryType.SALE_REFUND_CASH }.sumOf { it.amountIqd }
        val supplierPaid = entries.filter { it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH }.sumOf { it.amountIqd }

        return SimPeriodReport(
            periodLabelAr = if (onlyToday) "التقرير اليومي (${state.currentDateLabel})" else "التقرير التراكمي الافتراضي (شهري/تجريبي)",
            invoiceCount = invs.size,
            returnCount = rets.size,
            netSalesIqd = netSales,
            estimatedCogsIqd = netCogs,
            estimatedGrossProfitIqd = grossProfit,
            demoExpensesTotalIqd = demoExp,
            illustrativeOperatingResultIqd = grossProfit - demoExp,
            cashCollectedIqd = cashCollected.coerceAtLeast(0),
            supplierPaidIqd = supplierPaid
        )
    }

    fun shiftReport(state: SimulationState, shiftId: String): SimShiftReportSummary? {
        val shift = state.shifts.firstOrNull { it.id == shiftId } ?: return null
        val entries = state.financialEntries.filter { it.shiftId == shiftId }
        val opening = entries.filter { it.type == SimFinancialEntryType.OPENING_CASH }.sumOf { it.amountIqd }
        val cashSales = entries.filter { it.type == SimFinancialEntryType.SALE_CASH }.sumOf { it.amountIqd }
        val cashRefunds = entries.filter { it.type == SimFinancialEntryType.SALE_REFUND_CASH }.sumOf { it.amountIqd }
        val collections = entries.filter { it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CASH }.sumOf { it.amountIqd }
        val supPayments = entries.filter { it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH }.sumOf { it.amountIqd }
        val expected = shift.expectedCashAtCloseIqd ?: SimulationSelectors.shiftExpectedCashIqd(state, shiftId)
        val invs = state.invoices.filter { it.shiftId == shiftId }
        val rxDispensed = invs.count { it.linkedPrescriptionId != null }
        val returns = state.saleReturns.count { it.shiftId == shiftId }
        return SimShiftReportSummary(
            shift = shift,
            openingCashIqd = opening,
            cashSalesIqd = cashSales,
            cashRefundsIqd = cashRefunds,
            customerCollectionsIqd = collections,
            supplierPaymentsIqd = supPayments,
            expectedCashIqd = expected,
            countedCashIqd = shift.countedCashIqd,
            varianceIqd = shift.varianceIqd,
            invoiceCount = invs.size,
            dispensedRxCount = rxDispensed,
            returnCount = returns
        )
    }
}
