package com.example

import com.example.data.showcase.PhaseP2DemoDataSource
import com.example.domain.model.MedicineUnitSpec
import com.example.domain.model.PosCartItem
import com.example.domain.showcase.ShowcaseDemoCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseP2CalculatorsUnitTest {

    @Test
    fun `unit conversion multiplies packs to mid and base units accurately`() {
        val spec = MedicineUnitSpec("علبة", "شريط", "حبة", midPerPack = 3, basePerMid = 10)
        val (mid, base) = ShowcaseDemoCalculators.convertPacks(spec, 4)
        assertEquals(12, mid)
        assertEquals(120, base)
    }

    @Test
    fun `fefo picker selects earliest expiring valid batches and skips blocked batches`() {
        val medBatches = PhaseP2DemoDataSource.demoBatches.filter {
            it.medicineId == PhaseP2DemoDataSource.fefoScenarioMedicineId
        }
        val (picks, unfulfilled) = ShowcaseDemoCalculators.simulateFefoPick(medBatches, requestedQty = 18)

        assertEquals(0, unfulfilled)
        assertEquals(2, picks.size)
        // B-2601-A (51 days, qty 12) must be picked before B-2605-C (273 days, take 6)
        assertEquals("B-2601-A", picks[0].first.batchNumber)
        assertEquals(12, picks[0].second)
        assertEquals("B-2605-C", picks[1].first.batchNumber)
        assertEquals(6, picks[1].second)

        val pickedNumbers = picks.map { it.first.batchNumber }
        assertFalse("Quarantined batch must be skipped", pickedNumbers.contains("B-2409-Q"))
        assertFalse("Expired batch must be skipped", pickedNumbers.contains("B-2401-X"))
    }

    @Test
    fun `fefo picker reports unfulfilled quantity when request exceeds eligible available stock`() {
        val medBatches = PhaseP2DemoDataSource.demoBatches.filter {
            it.medicineId == PhaseP2DemoDataSource.fefoScenarioMedicineId
        }
        // Eligible available for med_01 = 12 + 30 + 22 = 64
        val (picks, unfulfilled) = ShowcaseDemoCalculators.simulateFefoPick(medBatches, requestedQty = 70)
        assertEquals(64, picks.sumOf { it.second })
        assertEquals(6, unfulfilled)
    }

    @Test
    fun `pos cart subtotal, discount, and split tender stay internally balanced`() {
        val med1 = PhaseP2DemoDataSource.findMedicineById("med_01")!! // 3,000
        val med4 = PhaseP2DemoDataSource.findMedicineById("med_04")!! // 7,500
        val cart = listOf(PosCartItem(med1, 2), PosCartItem(med4, 1))

        val subtotal = ShowcaseDemoCalculators.cartSubtotalIqd(cart)
        assertEquals(13_500, subtotal)
        assertEquals(1_350, ShowcaseDemoCalculators.discountAmountIqd(subtotal, 10))
        val net = ShowcaseDemoCalculators.netTotalIqd(subtotal, 10)
        assertEquals(12_150, net)

        val split = ShowcaseDemoCalculators.allocateSplitTender(net, cashPercent = 60)
        assertEquals(net, split.totalIqd)
        assertEquals(7_290, split.cashIqd)
        assertEquals(4_860, split.cardIqd)
    }

    @Test
    fun `proportional split tender refund matches canonical ratio and largest remainder rule`() {
        val canonical = ShowcaseDemoCalculators.allocateProportionalRefund(
            originalCashIqd = 60_000,
            originalCardIqd = 40_000,
            refundTotalIqd = 25_000
        )
        assertEquals(15_000, canonical.cashIqd)
        assertEquals(10_000, canonical.cardIqd)
        assertEquals(25_000, canonical.totalIqd)

        // Uneven 2:1 ratio with refund 10,000 -> 6,667 + 3,333 = 10,000
        val uneven = ShowcaseDemoCalculators.allocateProportionalRefund(
            originalCashIqd = 20_000,
            originalCardIqd = 10_000,
            refundTotalIqd = 10_000
        )
        assertEquals(6_667, uneven.cashIqd)
        assertEquals(3_333, uneven.cardIqd)
        assertEquals(10_000, uneven.totalIqd)
    }

    @Test
    fun `foc effective unit cost reflects free bonus packs accurately`() {
        // 10 paid @ 2,400 = 24,000 / 12 total = 2,000 IQD
        assertEquals(2_000, ShowcaseDemoCalculators.effectiveUnitCostAfterFoc(10, 2, 2_400))
        // 20 paid @ 9,000 = 180,000 / 25 total = 7,200 IQD
        assertEquals(7_200, ShowcaseDemoCalculators.effectiveUnitCostAfterFoc(20, 5, 9_000))
        // 5 paid @ 5,400 = 27,000 / 6 total = 4,500 IQD
        assertEquals(4_500, ShowcaseDemoCalculators.effectiveUnitCostAfterFoc(5, 1, 5_400))
        assertTrue(ShowcaseDemoCalculators.formatIqd(12_500).contains("12,500"))
    }
}
