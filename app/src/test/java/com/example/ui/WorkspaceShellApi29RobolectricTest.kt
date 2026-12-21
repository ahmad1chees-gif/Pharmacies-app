package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.ui.shell.WorkspaceShell
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], qualifiers = "ar-rIQ-ldrtl-w412dp-h915dp-mdpi")
class WorkspaceShellApi29RobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `workspace shell renders cleanly on Android 10 API 29 RTL phone`() {
        val app = ApplicationProvider.getApplicationContext<PharmaApplication>()
        app.appContainer.simulationStore.resetDemo("api29_ws_${System.nanoTime()}")

        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = false) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = ThemePreference.LIGHT,
                    onSelectTheme = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("workspace_shell_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ws_top_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ws_bottom_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_dashboard").assertIsDisplayed()
    }
}
