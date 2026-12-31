package com.example.systems.wholesaler.simulation.engine

import com.example.systems.wholesaler.simulation.model.WholesalerBatch
import com.example.systems.wholesaler.simulation.model.WholesalerBatchStatus
import com.example.systems.wholesaler.simulation.model.WholesalerOrderStatus
import com.example.systems.wholesaler.simulation.model.WholesalerState
import java.text.NumberFormat
import java.util.Locale

data class WholesalerStockBuckets(
    val availableUnits: Int,
    val reservedUnits: Int,
    val damagedUnits: Int,
    val isolatedUnits: Int,
    val expiredBatchCount: Int,
    val quarantinedBatchCount: Int
) {
    val totalUnits: Int get() = availableUnits + reservedUnits + damagedUnits + isolatedUnits
}

data class WholesalerDashboardSummary(
    val customerCount: Int,
    val incomingOrdersCount: Int,
    val preparingOrdersCount: Int,
    val invoicedOrdersCount: Int,
    val issuedSalesIqd: Int,
    val collectedCashIqd: Int,
    val totalReceivablesIqd: Int,
    val stockBuckets: WholesalerStockBuckets
)

/**
 * Pure read-only selectors for the Wholesaler system (Phase 3).
 * Every KPI derives strictly from [WholesalerState] with zero hardcoded figures.
 */
object WholesalerSelectors {

    fun stockBuckets(state: WholesalerState): WholesalerStockBuckets = WholesalerStockBuckets(
        availableUnits = state.batches.sumOf { it.availableQty },
        reservedUnits = state.batches.sumOf { it.reservedQty },
        damagedUnits = state.batches.sumOf { it.damagedQty },
        isolatedUnits = state.batches.sumOf { it.isolatedQty },
        expiredBatchCount = state.batches.count { it.status == WholesalerBatchStatus.EXPIRED || it.daysToExpiry <= 0 },
        quarantinedBatchCount = state.batches.count { it.status == WholesalerBatchStatus.QUARANTINED }
    )

    fun dashboardSummary(state: WholesalerState): WholesalerDashboardSummary = WholesalerDashboardSummary(
        customerCount = state.customers.size,
        incomingOrdersCount = state.orders.count { it.status == WholesalerOrderStatus.INCOMING },
        preparingOrdersCount = state.orders.count {
            it.status == WholesalerOrderStatus.APPROVED_RESERVED || it.status == WholesalerOrderStatus.PICKING
        },
        invoicedOrdersCount = state.orders.count { it.status == WholesalerOrderStatus.INVOICED },
        issuedSalesIqd = state.invoices.sumOf { it.totalIqd },
        collectedCashIqd = state.invoices.sumOf { it.collectedIqd },
        totalReceivablesIqd = state.invoices.sumOf { it.remainingIqd },
        stockBuckets = stockBuckets(state)
    )

    fun eligibleBatchesFor(state: WholesalerState, productId: String): List<WholesalerBatch> =
        state.batches
            .filter { it.productId == productId && it.isPickEligible }
            .sortedBy { it.daysToExpiry }

    fun eligibleStockFor(state: WholesalerState, productId: String): Int =
        eligibleBatchesFor(state, productId).sumOf { it.availableQty }

    fun formatIqd(amount: Int): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return "${formatter.format(amount)} د.ع"
    }

    /**
     * Checks fundamental structural invariants of [WholesalerState].
     * Returns empty list when completely consistent.
     */
    fun verifyInvariants(state: WholesalerState): List<String> {
        val issues = mutableListOf<String>()

        fun checkUnique(label: String, ids: List<String>) {
            if (ids.size != ids.toSet().size) issues.add("Duplicate IDs found in $label")
            if (ids.any { !it.startsWith("wh_") }) issues.add("Non-wh_ ID found in $label")
        }

        checkUnique("products", state.products.map { it.id })
        checkUnique("batches", state.batches.map { it.id })
        checkUnique("customers", state.customers.map { it.id })
        checkUnique("orders", state.orders.map { it.id })
        checkUnique("invoices", state.invoices.map { it.id })

        for (b in state.batches) {
            if (b.availableQty < 0 || b.reservedQty < 0 || b.damagedQty < 0 || b.isolatedQty < 0) {
                issues.add("Negative bucket in batch ${b.batchNumber}")
            }
            if ((b.status == WholesalerBatchStatus.EXPIRED || b.daysToExpiry <= 0 || b.status == WholesalerBatchStatus.QUARANTINED) && b.isPickEligible) {
                issues.add("Non-eligible batch ${b.batchNumber} marked pick-eligible")
            }
        }

        val invoiceRemainingSum = state.invoices.sumOf { it.remainingIqd }
        val customerReceivableSum = state.customers.sumOf { it.receivableBalanceIqd }
        if (invoiceRemainingSum != customerReceivableSum) {
            issues.add("Receivables mismatch: invoices=$invoiceRemainingSum vs customers=$customerReceivableSum")
        }

        return issues
    }
}
