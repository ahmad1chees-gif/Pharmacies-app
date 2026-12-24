package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollTo
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimulationState
import com.example.simulation.seed.SimulationSeedData
import com.example.ui.modules.medicines.MedicineDetailPanel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase G3-F1 verification tests for G3E-002:
 * Ensures MedicineDetailPanel delegates FEFO next-batch highlighting strictly to
 * [SimulationCalculators.selectFefoEligibleBatches] with zero divergence from engine rules.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseG3F1FefoRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun stateWithBatches(batches: List<SimBatch>): SimulationState {
        val base = SimulationSeedData.createInitialState()
        return base.copy(batches = batches)
    }

    private fun renderDetail(state: SimulationState, medicineId: String) {
        val medicine = state.medicines.first { it.id == medicineId }
        composeRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false, motionPreference = MotionPreference.REDUCED) {
                Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    MedicineDetailPanel(
                        medicine = medicine,
                        state = state,
                        onClose = {},
                        onEdit = {},
                        onSelectAlternative = {},
                        onOpenInventory = {},
                        onQuickAddToPos = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun assertFefoBadgeMatchesBatch(expectedBatchNumber: String, allBatchNumbers: List<String>) {
        val fefoInteraction = composeRule.onAllNodesWithText("أولوية FEFO", useUnmergedTree = true)
            .assertCountEquals(1)[0]
        fefoInteraction.performScrollTo()
        composeRule.waitForIdle()
        val fefoBounds = fefoInteraction.fetchSemanticsNode().boundsInRoot
        val expectedInteraction = composeRule.onNode(hasText(expectedBatchNumber), useUnmergedTree = true)
        expectedInteraction.performScrollTo()
        composeRule.waitForIdle()
        val expectedBounds = expectedInteraction.fetchSemanticsNode().boundsInRoot
        val refreshedFefoBounds = fefoInteraction.fetchSemanticsNode().boundsInRoot
        assertTrue("FEFO badge should have laid-out bounds: $refreshedFefoBounds", refreshedFefoBounds.height > 0f)
        assertTrue(
            "Expected FEFO badge ($refreshedFefoBounds) to align with $expectedBatchNumber ($expectedBounds)",
            refreshedFefoBounds.top < expectedBounds.bottom && refreshedFefoBounds.bottom > expectedBounds.top
        )
        allBatchNumbers.filter { it != expectedBatchNumber }.forEach { other ->
            val otherBounds = composeRule.onNode(hasText(other), useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
            if (otherBounds.height > 0f) {
                assertFalse(
                    "FEFO badge ($refreshedFefoBounds) must not align with non-eligible/non-first batch $other ($otherBounds)",
                    refreshedFefoBounds.top < otherBounds.bottom && refreshedFefoBounds.bottom > otherBounds.top
                )
            }
        }
        assertTrue("Initial scroll bounds check: $fefoBounds", fefoBounds.height >= 0f)
    }

    @Test
    fun `excludes expired batch even when status is AVAILABLE and daysToExpiry is zero or negative`() {
        val medId = SimulationSeedData.createInitialState().medicines.first().id
        val staleExpiredStatus = SimBatch(
            id = "bat_exp_stale",
            batchNumber = "EXP-STALE-01",
            medicineId = medId,
            expiryDateLabel = "2026-01-01",
            daysToExpiry = 0,
            status = SimBatchStatus.AVAILABLE,
            availableQty = 20,
            reservedQty = 0,
            damagedQty = 0,
            isolatedQty = 0,
            unitCostIqd = 1_000
        )
        val negativeDays = staleExpiredStatus.copy(
            id = "bat_exp_neg",
            batchNumber = "EXP-NEG-02",
            daysToExpiry = -5,
            status = SimBatchStatus.NEAR_EXPIRY
        )
        val validBatch = staleExpiredStatus.copy(
            id = "bat_valid_01",
            batchNumber = "VALID-FEFO-03",
            expiryDateLabel = "2027-05-01",
            daysToExpiry = 120,
            status = SimBatchStatus.AVAILABLE
        )
        val state = stateWithBatches(listOf(negativeDays, staleExpiredStatus, validBatch))

        assertEquals(
            "bat_valid_01",
            SimulationCalculators.selectFefoEligibleBatches(state.batches, medId).firstOrNull()?.id
        )

        renderDetail(state, medId)
        assertFefoBadgeMatchesBatch("VALID-FEFO-03", state.batches.map { it.batchNumber })
    }

    @Test
    fun `excludes quarantined batch with earlier expiry and picks valid batch`() {
        val medId = SimulationSeedData.createInitialState().medicines.first().id
        val quarantined = SimBatch(
            id = "bat_q_01",
            batchNumber = "QUAR-01",
            medicineId = medId,
            expiryDateLabel = "2026-07-01",
            daysToExpiry = 15,
            status = SimBatchStatus.QUARANTINED,
            availableQty = 10,
            reservedQty = 0,
            damagedQty = 0,
            isolatedQty = 5,
            unitCostIqd = 1_000
        )
        val valid = quarantined.copy(
            id = "bat_ok_02",
            batchNumber = "OK-02",
            daysToExpiry = 95,
            status = SimBatchStatus.AVAILABLE,
            isolatedQty = 0
        )
        val state = stateWithBatches(listOf(quarantined, valid))

        assertEquals(
            "bat_ok_02",
            SimulationCalculators.selectFefoEligibleBatches(state.batches, medId).firstOrNull()?.id
        )

        renderDetail(state, medId)
        assertFefoBadgeMatchesBatch("OK-02", state.batches.map { it.batchNumber })
    }

    @Test
    fun `excludes damaged isolated batch with earlier expiry and picks valid batch`() {
        val medId = SimulationSeedData.createInitialState().medicines.first().id
        val damaged = SimBatch(
            id = "bat_dmg_01",
            batchNumber = "DMG-01",
            medicineId = medId,
            expiryDateLabel = "2026-07-10",
            daysToExpiry = 20,
            status = SimBatchStatus.DAMAGED_ISOLATED,
            availableQty = 12,
            reservedQty = 0,
            damagedQty = 4,
            isolatedQty = 0,
            unitCostIqd = 1_000
        )
        val valid = damaged.copy(
            id = "bat_ok_03",
            batchNumber = "OK-03",
            daysToExpiry = 60,
            status = SimBatchStatus.NEAR_EXPIRY,
            damagedQty = 0
        )
        val state = stateWithBatches(listOf(damaged, valid))

        assertEquals(
            "bat_ok_03",
            SimulationCalculators.selectFefoEligibleBatches(state.batches, medId).firstOrNull()?.id
        )

        renderDetail(state, medId)
        assertFefoBadgeMatchesBatch("OK-03", state.batches.map { it.batchNumber })
    }

    @Test
    fun `multiple eligible batches follow authoritative FEFO ordering including batchNumber tie breaker`() {
        val medId = SimulationSeedData.createInitialState().medicines.first().id
        val far = SimBatch("bat_far", "LOT-Z-300", medId, "2028-01-01", 300, SimBatchStatus.AVAILABLE, 10, 0, 0, 0, 1_000)
        val soonB = SimBatch("bat_soon_b", "LOT-B-45", medId, "2026-08-01", 45, SimBatchStatus.NEAR_EXPIRY, 5, 0, 0, 0, 1_000)
        val soonA = SimBatch("bat_soon_a", "LOT-A-45", medId, "2026-08-01", 45, SimBatchStatus.NEAR_EXPIRY, 5, 0, 0, 0, 1_000)
        val soonEmpty = SimBatch("bat_empty", "LOT-0-10", medId, "2026-06-20", 10, SimBatchStatus.NEAR_EXPIRY, 0, 0, 0, 0, 1_000)
        val state = stateWithBatches(listOf(far, soonB, soonEmpty, soonA))

        val expected = SimulationCalculators.selectFefoEligibleBatches(state.batches, medId).first()
        assertEquals("bat_soon_a", expected.id)

        renderDetail(state, medId)
        assertFefoBadgeMatchesBatch(expected.batchNumber, state.batches.map { it.batchNumber })
    }

    @Test
    fun `renders no FEFO priority badge when no batch is dispense eligible`() {
        val medId = SimulationSeedData.createInitialState().medicines.first().id
        val batches = listOf(
            SimBatch("b1", "EXP-1", medId, "2025-12-01", -10, SimBatchStatus.EXPIRED, 5, 0, 0, 0, 1_000),
            SimBatch("b2", "EXP-STALE-2", medId, "2026-01-01", 0, SimBatchStatus.AVAILABLE, 5, 0, 0, 0, 1_000),
            SimBatch("b3", "QUAR-3", medId, "2026-09-01", 60, SimBatchStatus.QUARANTINED, 5, 0, 0, 5, 1_000),
            SimBatch("b4", "DMG-4", medId, "2026-09-01", 60, SimBatchStatus.DAMAGED_ISOLATED, 5, 0, 3, 0, 1_000),
            SimBatch("b5", "EMPTY-5", medId, "2026-10-01", 100, SimBatchStatus.AVAILABLE, 0, 5, 0, 0, 1_000)
        )
        val state = stateWithBatches(batches)

        assertEquals(0, SimulationCalculators.selectFefoEligibleBatches(state.batches, medId).size)

        renderDetail(state, medId)
        composeRule.onAllNodesWithText("أولوية FEFO").assertCountEquals(0)
    }
}
