package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.presentation.PharmaApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class AppStartupApi29RobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `launch MainActivity on api 29 reaches resumed state`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.moveToState(Lifecycle.State.RESUMED)
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
            scenario.onActivity { activity ->
                assertNotNull(activity.application as? PharmaApplication)
            }
        }
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp-xxhdpi")
    fun `pharmaApp renders 4-item NavigationBar without internal screens on compact phone api 29`() {
        val app = ApplicationProvider.getApplicationContext<PharmaApplication>()

        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme {
                Box(modifier = Modifier.width(412.dp).height(800.dp)) {
                    PharmaApp(appContainer = app.appContainer)
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_home_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_explorer_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_benefits_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_about_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_system_item").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_identity_item").assertDoesNotExist()

        val heroBounds = composeTestRule.onNodeWithTag("home_hero_card").getUnclippedBoundsInRoot()
        val navBounds = composeTestRule.onNodeWithTag("nav_home_item").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected NavigationBar item below hero card (nav.top=${navBounds.top}, hero.bottom=${heroBounds.bottom})",
            navBounds.top > heroBounds.bottom
        )
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun `pharmaApp renders 4-item NavigationRail on wide width on api 29`() {
        val app = ApplicationProvider.getApplicationContext<PharmaApplication>()

        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme {
                Box(modifier = Modifier.width(800.dp).height(600.dp)) {
                    PharmaApp(appContainer = app.appContainer)
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_home_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_explorer_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_benefits_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_about_item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_system_item").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_identity_item").assertDoesNotExist()

        val heroBounds = composeTestRule.onNodeWithTag("home_hero_card").getUnclippedBoundsInRoot()
        val navBounds = composeTestRule.onNodeWithTag("nav_home_item").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected RTL NavigationRail item to the right of hero card (nav.left=${navBounds.left}, hero.right=${heroBounds.right})",
            navBounds.left >= heroBounds.right
        )
    }
}
