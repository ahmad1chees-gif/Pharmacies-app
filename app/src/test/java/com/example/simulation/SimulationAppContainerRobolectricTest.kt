package com.example.simulation

import androidx.test.core.app.ApplicationProvider
import com.example.core.di.AppContainer
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies Android integration of [SimulationStore] inside [AppContainer] without touching Room or DataStore.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SimulationAppContainerRobolectricTest {

    @Test
    fun `app container provides singleton in-memory simulation store and resets cleanly`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val container = AppContainer(context)

        val storeA = container.simulationStore
        val storeB = container.simulationStore
        assertSame(storeA, storeB)

        val initialCount = storeA.state.value.activeCart.size
        val res = storeA.dispatch(SimulationAction.AddToCart("robo_ev_1", "med_01", 2))
        assertTrue(res is SimActionResult.Accepted)
        assertEquals(initialCount + 1, storeA.state.value.activeCart.size)

        val resetRes = storeA.resetDemo("robo_reset_1")
        assertTrue(resetRes is SimActionResult.Accepted)
        assertEquals(0, storeA.state.value.activeCart.size)
        assertTrue(SimulationSelectors.verifyInvariants(storeA.state.value).isEmpty())
    }
}
