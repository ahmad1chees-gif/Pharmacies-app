package com.example.simulation.calc

import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimReturnLine
import com.example.simulation.model.SimSaleLine
import com.example.simulation.model.SimSaleLineBatchPick
import java.math.BigInteger
import kotlin.math.abs

/**
 * Pure, self-contained calculation helpers for the unified simulation engine.
 * Zero dependency on Android, Compose, Room, DataStore, or legacy UI/domain packages.
 */
object SimulationCalculators {

    fun discountAmountIqd(subtotalIqd: Int, discountPercent: Int): Int {
        val safePct = discountPercent.coerceIn(0, 50)
        return ((subtotalIqd.toLong() * safePct) / 100L).toInt()
    }

    fun netTotalIqd(subtotalIqd: Int, discountPercent: Int): Int =
        (subtotalIqd - discountAmountIqd(subtotalIqd, discountPercent)).coerceAtLeast(0)

    /**
     * Effective unit cost after receiving Free-Of-Charge (FOC) bonus packs (rounded IQD).
     */
    fun effectiveUnitCostAfterFoc(paidQty: Int, focQty: Int, nominalUnitCostIqd: Int): Int {
        val totalUnits = (paidQty.coerceAtLeast(0) + focQty.coerceAtLeast(0))
        if (totalUnits == 0) return 0
        val totalPaid = paidQty.coerceAtLeast(0).toLong() * nominalUnitCostIqd.coerceAtLeast(0).toLong()
        return ((totalPaid + totalUnits / 2) / totalUnits).toInt()
    }

    /**
     * Formats an integer IQD amount with standard thousands separators (e.g., 12,500 د.ع).
     */
    fun formatIqd(amount: Int): String {
        val sign = if (amount < 0) "-" else ""
        val digits = abs(amount.toLong()).toString()
        val grouped = buildString {
            digits.forEachIndexed { idx, ch ->
                append(ch)
                val remaining = digits.length - 1 - idx
                if (remaining > 0 && remaining % 3 == 0) {
                    append(',')
                }
            }
        }
        return "$sign$grouped د.ع"
    }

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
     * Allocates a returned quantity across the original invoice line's FEFO [batchPicks],
     * skipping units already consumed by earlier returns on the same line.
     */
    fun allocateReturnBatchPicks(
        batchPicks: List<SimSaleLineBatchPick>,
        alreadyReturnedQty: Int,
        returnQty: Int
    ): List<SimSaleLineBatchPick> {
        var skipRemaining = alreadyReturnedQty.coerceAtLeast(0)
        var needRemaining = returnQty.coerceAtLeast(0)
        val allocated = mutableListOf<SimSaleLineBatchPick>()
        for (pick in batchPicks) {
            if (needRemaining <= 0) break
            if (skipRemaining >= pick.quantity) {
                skipRemaining -= pick.quantity
                continue
            }
            val availableFromPick = pick.quantity - skipRemaining
            skipRemaining = 0
            val take = minOf(availableFromPick, needRemaining)
            if (take > 0) {
                allocated.add(pick.copy(quantity = take))
                needRemaining -= take
            }
        }
        return allocated
    }

    /**
     * Returns the exact recorded cost of a returned line when available, otherwise falls back
     * to the weighted-average unit cost across the original invoice line's [SimSaleLine.batchPicks].
     */
    fun returnedLineCostIqd(originalLine: SimSaleLine?, returnLine: SimReturnLine): Int {
        returnLine.estimatedCostIqd?.let { return it.coerceAtLeast(0) }
        val picks = originalLine?.batchPicks.orEmpty()
        val totalQty = picks.sumOf { it.quantity }
        if (totalQty <= 0) return 0
        val totalCost = picks.sumOf { it.quantity.toLong() * it.unitCostIqd.toLong() }
        return ((totalCost * returnLine.quantity.toLong() + totalQty / 2) / totalQty).toInt()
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
