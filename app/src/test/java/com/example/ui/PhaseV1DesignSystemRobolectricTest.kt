package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.DarkPharmaExtendedColors
import com.example.designsystem.theme.LightPharmaExtendedColors
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w412dp-h915dp-mdpi")
class PhaseV1DesignSystemRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("v1_setup_${System.nanoTime()}")
    }

    private fun mountShell(darkTheme: Boolean = false) {
        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = darkTheme) {
                WorkspaceShell(
                    appContainer = app.appContainer,
                    themePreference = if (darkTheme) ThemePreference.DARK else ThemePreference.LIGHT,
                    onSelectTheme = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `semantic info token is visually distinct from success and primary accents`() {
        assertNotEquals(LightPharmaExtendedColors.info, LightPharmaExtendedColors.success)
        assertNotEquals(LightPharmaExtendedColors.infoContainer, LightPharmaExtendedColors.successContainer)
        assertNotEquals(DarkPharmaExtendedColors.info, DarkPharmaExtendedColors.success)
        assertNotEquals(DarkPharmaExtendedColors.infoContainer, DarkPharmaExtendedColors.successContainer)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `compact 360dp viewport switches modules cleanly without crashes`() {
        mountShell()
        composeTestRule.onNodeWithTag("workspace_module_sec_01").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_02").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_10").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_10").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ana_tab_sales").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ana_tab_finance").performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w480dp-h854dp-mdpi")
    fun `medium phone 480dp viewport renders pos and digital office tabs`() {
        mountShell()
        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_04").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_09").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_09").assertIsDisplayed()
        composeTestRule.onNodeWithTag("office_tab_notes").performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w768dp-h1024dp-mdpi")
    fun `medium tablet 768dp viewport renders rail and module transitions`() {
        mountShell()
        composeTestRule.onNodeWithTag("workspace_module_sec_01").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ws_nav_sec_04").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
    fun `expanded 1024dp dark theme renders sidebar and key modules cleanly`() {
        mountShell(darkTheme = true)
        composeTestRule.onNodeWithTag("workspace_module_sec_01").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_nav_sec_02").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_02").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_nav_sec_09").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_09").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_nav_sec_10").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_10").assertIsDisplayed()
    }
}
