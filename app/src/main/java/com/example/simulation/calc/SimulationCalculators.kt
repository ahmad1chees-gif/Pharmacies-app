package com.example.simulation.calc

import com.example.domain.showcase.ShowcaseDemoCalculators
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimSaleLineBatchPick
import java.math.BigInteger

/**
 * Pure calculation helpers for the unified simulation engine.
 * Reuses existing [ShowcaseDemoCalculators] deterministic math where applicable
 * and adds 3-way (Cash/Card/Credit) proportional allocation and FEFO planning.
 */
object SimulationCalculators {

    fun discountAmountIqd(subtotalIqd: Int, discountPercent: Int): Int =
        ShowcaseDemoCalculators.discountAmountIqd(subtotalIqd, discountPercent)

    fun netTotalIqd(subtotalIqd: Int, discountPercent: Int): Int =
        ShowcaseDemoCalculators.netTotalIqd(subtotalIqd, discountPercent)

    fun effectiveUnitCostAfterFoc(paidQty: Int, focQty: Int, nominalUnitCostIqd: Int): Int =
        ShowcaseDemoCalculators.effectiveUnitCostAfterFoc(paidQty, focQty, nominalUnitCostIqd)

    fun formatIqd(amount: Int): String =
        ShowcaseDemoCalculators.formatIqd(amount)

    /**
     * FEFO (First Expired, First Out) selection over sellable batches of a medicine.
     * Strictly excludes expired, quarantined, damaged, zero-available, and daysToExpiry <= 0 batches.
     */
    fun selectFefoEligibleBatches(batches: List<SimBatch>, medicineId: String): List<SimBatch> =
        batches
            .filter { it.medicineId == medicineId && it.isDispenseEligible }
            .sortedWith(compareBy<SimBatch> { it.daysToExpiry }.thenBy { it.batchNumber }.thenBy { it.id })

    /**
     * Plans a FEFO pick for [requestedQty]. Returns (picks, remainingUnfulfilled).
     */
    fun planFefoPick(
        batches: List<SimBatch>,
        medicineId: String,
        requestedQty: Int
    ): Pair<List<SimSaleLineBatchPick>, Int> {
        var remaining = requestedQty.coerceAtLeast(0)
        val picks = mutableListOf<SimSaleLineBatchPick>()
        for (batch in selectFefoEligibleBatches(batches, medicineId)) {
            if (remaining <= 0) break
            val take = minOf(batch.availableQty, remaining)
            if (take > 0) {
                picks.add(
                    SimSaleLineBatchPick(
                        batchId = batch.id,
                        batchNumber = batch.batchNumber,
                        quantity = take,
                        unitCostIqd = batch.unitCostIqd
                    )
                )
                remaining -= take
            }
        }
        return picks to remaining
    }

    /**
     * Proportional 3-way split-tender refund using Largest Remainder with BigInteger precision.
     * Guarantees cash + card + credit == refundTotalIqd and deterministic tie-breaking (Cash > Card > Credit).
     */
    fun allocateProportionalRefund(
        originalAllocation: SimPaymentAllocation,
        refundTotalIqd: Int
    ): SimPaymentAllocation {
        val origCash = BigInteger.valueOf(originalAllocation.cashIqd.coerceAtLeast(0).toLong())
        val origCard = BigInteger.valueOf(originalAllocation.cardIqd.coerceAtLeast(0).toLong())
        val origCredit = BigInteger.valueOf(originalAllocation.creditIqd.coerceAtLeast(0).toLong())
        val origTotal = origCash.add(origCard).add(origCredit)
        val refund = BigInteger.valueOf(refundTotalIqd.coerceAtLeast(0).toLong()).min(origTotal)

        if (origTotal == BigInteger.ZERO || refund == BigInteger.ZERO) {
            return SimPaymentAllocation()
        }

        // Exact shortcut for pure 2-way cash/card to match ShowcaseDemoCalculators behavior identically
        if (origCredit == BigInteger.ZERO) {
            val pair = ShowcaseDemoCalculators.allocateProportionalRefund(
                originalCashIqd = originalAllocation.cashIqd,
                originalCardIqd = originalAllocation.cardIqd,
                refundTotalIqd = refund.toInt()
            )
            return SimPaymentAllocation(cashIqd = pair.cashIqd, cardIqd = pair.cardIqd, creditIqd = 0)
        }

        val cashDiv = refund.multiply(origCash).divideAndRemainder(origTotal)
        val cardDiv = refund.multiply(origCard).divideAndRemainder(origTotal)
        val creditDiv = refund.multiply(origCredit).divideAndRemainder(origTotal)

        val buckets = mutableListOf(
            RefundBucket(index = 0, allocated = cashDiv[0], remainder = cashDiv[1]),
            RefundBucket(index = 1, allocated = cardDiv[0], remainder = cardDiv[1]),
            RefundBucket(index = 2, allocated = creditDiv[0], remainder = creditDiv[1])
        )

        var leftover = refund.subtract(buckets.fold(BigInteger.ZERO) { acc, b -> acc.add(b.allocated) })
        val priorityOrder = buckets.sortedWith(
            compareByDescending<RefundBucket> { it.remainder }.thenBy { it.index }
        )
        var cursor = 0
        while (leftover > BigInteger.ZERO) {
            val target = priorityOrder[cursor % priorityOrder.size]
            target.allocated = target.allocated.add(BigInteger.ONE)
            leftover = leftover.subtract(BigInteger.ONE)
            cursor++
        }

        return SimPaymentAllocation(
            cashIqd = buckets[0].allocated.toInt(),
            cardIqd = buckets[1].allocated.toInt(),
            creditIqd = buckets[2].allocated.toInt()
        )
    }

    private class RefundBucket(
        val index: Int,
        var allocated: BigInteger,
        val remainder: BigInteger
    )
}
