package com.example.ui.shellv2.dashboard

import com.example.simulation.engine.SimAnalyticsSummary
import com.example.simulation.engine.SimFinanceSummary
import com.example.simulation.engine.SimPrescriptionStats
import com.example.simulation.engine.SimStockBuckets
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.engine.SimulationV7Handlers
import com.example.simulation.model.SimAlert
import com.example.simulation.model.SimAlertSeverity
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimPurchaseOrder
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimSaleInvoice
import com.example.simulation.model.SimulationState
import com.example.ui.modules.admin.AdminReferenceData

/**
 * Pure, derived executive snapshot powering [ExecutiveDashboardV2].
 *
 * Every single figure is computed directly from the live [SimulationState] selectors
 * without modifying engine logic or introducing fabricated data.
 */
data class ExecutiveDashboardSnapshot(
    val actorName: String,
    val actorShortGreetingName: String,
    val actorRole: String,
    val pharmacyName: String,
    val pharmacyCityLabel: String,
    val dateLabel: String,
    val activeShiftCode: String?,
    val activeShiftLabel: String?,
    val activeShiftPharmacist: String?,
    val activeShiftOpeningCashIqd: Int,
    val activeShiftExpectedCashIqd: Int,
    val hasActiveShift: Boolean,
    val analytics: SimAnalyticsSummary,
    val finance: SimFinanceSummary,
    val rxStats: SimPrescriptionStats,
    val demoExpensesTotalIqd: Int,
    val demoExpensesTodayIqd: Int,
    val stockBuckets: SimStockBuckets,
    val nearExpiryBatches: List<SimBatch>,
    val quarantinedCount: Int,
    val expiredCount: Int,
    val damagedCount: Int,
    val lowStockItems: List<LowStockWatchItem>,
    val supplierObligations: SupplierObligationSummary,
    val openPurchaseOrders: List<SimPurchaseOrder>,
    val recentInvoices: List<SimSaleInvoice>,
    val supplierNameById: Map<String, String>,
    val alerts: List<SimAlert>,
    val criticalAlertsCount: Int,
    val invariantsViolations: List<String>,
    val supplierCount: Int,
    val medicineCount: Int
) {
    val isDataConsistent: Boolean get() = invariantsViolations.isEmpty()

    val totalAttentionCount: Int
        get() = alerts.size + lowStockItems.size + quarantinedCount + expiredCount
}

data class LowStockWatchItem(
    val medicineId: String,
    val tradeName: String,
    val sellablePacks: Int,
    val reorderLevelPacks: Int,
    val packUnitLabel: String
) {
    val ratio: Float
        get() = if (reorderLevelPacks <= 0) 1f
        else (sellablePacks.toFloat() / reorderLevelPacks.toFloat()).coerceIn(0f, 1f)

    val isOutOfStock: Boolean get() = sellablePacks <= 0
}

/**
 * Explicitly separates actual CASH payments to suppliers from non-cash RETURN CREDITS
 * so executive reporting never mixes the two accounting buckets.
 */
data class SupplierObligationSummary(
    val invoicedTotalIqd: Int,
    val cashPaidTotalIqd: Int,
    val returnCreditsTotalIqd: Int,
    val outstandingPayablesIqd: Int,
    val creditBalanceWithSuppliersIqd: Int,
    val suppliersWithPayablesCount: Int
) {
    val settledCoverageRatio: Float
        get() = if (invoicedTotalIqd <= 0) 0f
        else ((cashPaidTotalIqd + returnCreditsTotalIqd).toFloat() / invoicedTotalIqd.toFloat()).coerceIn(0f, 1f)

    val cashShareRatio: Float
        get() = if (invoicedTotalIqd <= 0) 0f
        else (cashPaidTotalIqd.toFloat() / invoicedTotalIqd.toFloat()).coerceIn(0f, 1f)

    val creditShareRatio: Float
        get() = if (invoicedTotalIqd <= 0) 0f
        else (returnCreditsTotalIqd.toFloat() / invoicedTotalIqd.toFloat()).coerceIn(0f, 1f)
}

object ExecutiveDashboardSnapshotBuilder {

    fun build(state: SimulationState): ExecutiveDashboardSnapshot {
        val actor = SimulationV7Handlers.activeActor(state)
        val rawName = actor.first.replace("(افتراضي)", "").trim().ifBlank { "دكتور" }
        val shortName = rawName.split(" ").take(2).joinToString(" ")

        val activeShift = state.shifts.firstOrNull { it.id == state.activeShiftId }
        val expectedCash = activeShift?.let { SimulationSelectors.shiftExpectedCashIqd(state, it.id) } ?: 0

        val analytics = SimulationSelectors.analyticsSummary(state)
        val finance = SimulationSelectors.financeSummary(state)
        val rxStats = SimulationR4Selectors.prescriptionStats(state)
        val demoExpensesTotal = SimulationR4Selectors.totalDemoExpensesIqd(state, onlyToday = false)
        val demoExpensesToday = SimulationR4Selectors.totalDemoExpensesIqd(state, onlyToday = true)

        val buckets = SimulationSelectors.totalStockBuckets(state)
        val nearExpiry = SimulationSelectors.nearExpiryBatches(state)
        val quarantined = SimulationSelectors.quarantinedBatches(state).size
        val expired = SimulationSelectors.expiredBatches(state).size
        val damaged = SimulationSelectors.damagedBatches(state).size

        val lowStock = state.medicines
            .map { med ->
                val sellable = SimulationSelectors.sellableStockFor(state, med.id)
                LowStockWatchItem(
                    medicineId = med.id,
                    tradeName = med.tradeName,
                    sellablePacks = sellable,
                    reorderLevelPacks = med.reorderLevelPacks,
                    packUnitLabel = med.unitSpec.packName
                )
            }
            .filter { it.sellablePacks <= it.reorderLevelPacks }
            .sortedBy { it.ratio }
            .take(5)

        var supInvoiced = 0
        var supCashPaid = 0
        var supReturnCredits = 0
        var supOutstanding = 0
        var supCreditBalance = 0
        var supWithPayables = 0
        state.suppliers.forEach { supplier ->
            supInvoiced += SimulationSelectors.supplierInvoicedTotalIqd(state, supplier.id)
            supCashPaid += SimulationSelectors.supplierCashPaidIqd(state, supplier.id)
            supReturnCredits += SimulationSelectors.supplierReturnCreditsIqd(state, supplier.id)
            val outstanding = SimulationSelectors.supplierOutstandingIqd(state, supplier.id)
            supOutstanding += outstanding
            if (outstanding > 0) supWithPayables++
            supCreditBalance += SimulationSelectors.supplierCreditBalanceIqd(state, supplier.id)
        }

        val openPos = state.purchaseOrders
            .filter {
                it.status == SimPurchaseOrderStatus.ORDERED ||
                    it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
            }
            .sortedByDescending { it.id }

        val alerts = SimulationSelectors.activeAlerts(state)
            .sortedByDescending {
                when (it.severity) {
                    SimAlertSeverity.CRITICAL -> 3
                    SimAlertSeverity.WARNING -> 2
                    SimAlertSeverity.INFO -> 1
                }
            }

        val profile = AdminReferenceData.pharmacyProfile

        return ExecutiveDashboardSnapshot(
            actorName = rawName,
            actorShortGreetingName = shortName,
            actorRole = actor.second,
            pharmacyName = profile.displayName.replace("(افتراضي)", "").trim(),
            pharmacyCityLabel = profile.cityRegion,
            dateLabel = state.currentDateLabel,
            activeShiftCode = activeShift?.shiftCode,
            activeShiftLabel = activeShift?.labelAr,
            activeShiftPharmacist = activeShift?.pharmacistName?.replace("(افتراضي)", "")?.trim(),
            activeShiftOpeningCashIqd = activeShift?.openingCashIqd ?: 0,
            activeShiftExpectedCashIqd = expectedCash,
            hasActiveShift = activeShift != null,
            analytics = analytics,
            finance = finance,
            rxStats = rxStats,
            demoExpensesTotalIqd = demoExpensesTotal,
            demoExpensesTodayIqd = demoExpensesToday,
            stockBuckets = buckets,
            nearExpiryBatches = nearExpiry,
            quarantinedCount = quarantined,
            expiredCount = expired,
            damagedCount = damaged,
            lowStockItems = lowStock,
            supplierObligations = SupplierObligationSummary(
                invoicedTotalIqd = supInvoiced,
                cashPaidTotalIqd = supCashPaid,
                returnCreditsTotalIqd = supReturnCredits,
                outstandingPayablesIqd = supOutstanding,
                creditBalanceWithSuppliersIqd = supCreditBalance,
                suppliersWithPayablesCount = supWithPayables
            ),
            openPurchaseOrders = openPos,
            recentInvoices = state.invoices.take(6),
            supplierNameById = state.suppliers.associate { it.id to it.name },
            alerts = alerts,
            criticalAlertsCount = alerts.count { it.severity == SimAlertSeverity.CRITICAL },
            invariantsViolations = SimulationSelectors.verifyInvariants(state),
            supplierCount = state.suppliers.size,
            medicineCount = state.medicines.size
        )
    }
}
