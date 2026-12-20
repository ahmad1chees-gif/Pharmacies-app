package com.example

import com.example.navigation.AppDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDestinationUnitTest {

    @Test
    fun `topLevelDestinations contains 3 non-null unique destinations in order`() {
        // Access Home first to mirror the MainActivity -> PharmaApp class-initialization order.
        val homeRoute = AppDestination.Home.route
        val destinations: List<AppDestination> = AppDestination.topLevelDestinations

        assertEquals(3, destinations.size)

        // Inspect through nullable reference to catch any JVM static-init null slot.
        val rawItems: List<Any?> = destinations
        assertTrue(
            "Expected no null elements in topLevelDestinations, got $rawItems",
            rawItems.none { it == null }
        )

        val routes = destinations.map { it.route }
        assertEquals(listOf("home", "system", "identity"), routes)
        assertEquals(homeRoute, routes.first())
        assertEquals("Expected unique routes, got $routes", routes.size, routes.toSet().size)
    }
}
