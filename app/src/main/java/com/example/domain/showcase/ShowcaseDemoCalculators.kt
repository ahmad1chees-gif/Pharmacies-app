package com.example.domain.showcase

import com.example.domain.model.DemoBatchItem
import com.example.domain.model.MedicineUnitSpec
import com.example.domain.model.PosCartItem
import com.example.domain.model.SplitTenderAllocation
import java.math.BigInteger

/**
 * Pure, deterministic illustrative calculation helpers for Phase P2 interactive showcases.
 * Zero persistence, zero network, strictly for demo visualization.
 */
object ShowcaseDemoCalculators {

    /**
     * Converts pack count into mid-units (e.g., strips) and base-units (e.g., tablets).
     */
    fun convertPacks(spec: MedicineUnitSpec, packs: Int): Pair<Int, Int> {
        val safePacks = packs.coerceAtLeast(0)
        val midUnits = safePacks * spec.midPerPack
        val baseUnits = midUnits * spec.basePerMid
        return midUnits to baseUnits
    }

    /**
     * Orders batches by FEFO (First Expired, First Out) eligibility.
     * Eligible valid batches come first sorted by ascending daysToExpiry;
     * expired/quarantined/damaged batches are excluded from the pickable list.
     */
    fun selectFefoEligibleBatches(batches: List<DemoBatchItem>): List<DemoBatchItem> =
        batches
            .filter { it.isDispenseEligible }
            .sortedWith(compareBy<DemoBatchItem> { it.daysToExpiry }.thenBy { it.batchNumber })

    /**
     * Plans how a requested quantity would conceptually be picked across eligible batches (FEFO).
     * Returns list of (batch, pickedQty) and remaining unfulfilled quantity.
     */
    fun simulateFefoPick(
        batches: List<DemoBatchItem>,
        requestedQty: Int
    ): Pair<List<Pair<DemoBatchItem, Int>>, Int> {
        var remaining = requestedQty.coerceAtLeast(0)
        val picks = mutableListOf<Pair<DemoBatchItem, Int>>()
        for (batch in selectFefoEligibleBatches(batches)) {
            if (remaining <= 0) break
            val take = minOf(batch.availableQty, remaining)
            if (take > 0) {
                picks.add(batch to take)
                remaining -= take
            }
        }
        return picks to remaining
    }

    fun cartSubtotalIqd(items: List<PosCartItem>): Int =
        items.sumOf { it.lineTotalIqd }

    fun discountAmountIqd(subtotalIqd: Int, discountPercent: Int): Int {
        val safePct = discountPercent.coerceIn(0, 50)
        return ((subtotalIqd.toLong() * safePct) / 100L).toInt()
    }

    fun netTotalIqd(subtotalIqd: Int, discountPercent: Int): Int =
        (subtotalIqd - discountAmountIqd(subtotalIqd, discountPercent)).coerceAtLeast(0)

    /**
     * Computes integer split tender shares from a cash percentage (0..100).
     */
    fun allocateSplitTender(totalIqd: Int, cashPercent: Int): SplitTenderAllocation {
        val safeTotal = totalIqd.coerceAtLeast(0)
        val safePct = cashPercent.coerceIn(0, 100)
        val cash = ((safeTotal.toLong() * safePct) / 100L).toInt()
        val card = safeTotal - cash
        return SplitTenderAllocation(cashIqd = cash, cardIqd = card)
    }

    /**
     * Proportional split-tender refund using Largest Remainder with BigInteger precision
     * to mirror the canonical conceptual rule (e.g., 100,000 = 60,000 Cash + 40,000 Card
     * -> Refund 25,000 = 15,000 Cash + 10,000 Card).
     */
    fun allocateProportionalRefund(
        originalCashIqd: Int,
        originalCardIqd: Int,
        refundTotalIqd: Int
    ): SplitTenderAllocation {
        val origCash = BigInteger.valueOf(originalCashIqd.coerceAtLeast(0).toLong())
        val origCard = BigInteger.valueOf(originalCardIqd.coerceAtLeast(0).toLong())
        val origTotal = origCash.add(origCard)
        val refund = BigInteger.valueOf(refundTotalIqd.coerceAtLeast(0).toLong()).min(origTotal)

        if (origTotal == BigInteger.ZERO || refund == BigInteger.ZERO) {
            return SplitTenderAllocation(0, 0)
        }

        val cashDivRem = refund.multiply(origCash).divideAndRemainder(origTotal)
        val cardDivRem = refund.multiply(origCard).divideAndRemainder(origTotal)

        var cashAlloc = cashDivRem[0]
        var cardAlloc = cardDivRem[0]
        val remainder = refund.subtract(cashAlloc.add(cardAlloc))

        if (remainder > BigInteger.ZERO) {
            // Tie breaks deterministically in favor of cash share
            if (cashDivRem[1] >= cardDivRem[1]) {
                cashAlloc = cashAlloc.add(remainder)
            } else {
                cardAlloc = cardAlloc.add(remainder)
            }
        }

        return SplitTenderAllocation(
            cashIqd = cashAlloc.toInt(),
            cardIqd = cardAlloc.toInt()
        )
    }

    /**
     * Effective unit cost after receiving Free-Of-Charge (FOC) bonus packs (illustrative rounded IQD).
     */
    fun effectiveUnitCostAfterFoc(
        paidQty: Int,
        focQty: Int,
        nominalUnitCostIqd: Int
    ): Int {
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
        val digits = kotlin.math.abs(amount.toLong()).toString()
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
}
