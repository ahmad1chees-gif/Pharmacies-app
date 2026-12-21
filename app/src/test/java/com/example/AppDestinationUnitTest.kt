package com.example

import com.example.navigation.AppDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDestinationUnitTest {

    @Test
    fun `topLevelDestinations contains 4 pharmacist-facing showcase destinations without internal screens`() {
        val homeRoute = AppDestination.Home.route
        val destinations: List<AppDestination> = AppDestination.topLevelDestinations

        assertEquals(4, destinations.size)

        val rawItems: List<Any?> = destinations
        assertTrue(
            "Expected no null elements in topLevelDestinations, got $rawItems",
            rawItems.none { it == null }
        )

        val routes = destinations.map { it.route }
        assertEquals(listOf("showcase_home", "explore_hub", "benefits", "about"), routes)
        assertEquals(homeRoute, routes.first())
        assertEquals("Expected unique routes, got $routes", routes.size, routes.toSet().size)
        assertFalse("System internal screen must be hidden from showcase nav", routes.contains("system"))
        assertFalse("Identity internal screen must be hidden from showcase nav", routes.contains("identity"))
    }
}
