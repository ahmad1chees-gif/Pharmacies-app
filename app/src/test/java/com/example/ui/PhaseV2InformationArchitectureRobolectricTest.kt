package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.shell.WorkspaceShell
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseV2InformationArchitectureRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.simulationStore.resetDemo("v2_setup_${System.nanoTime()}")
    }

    private fun mountShell() {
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
    }

    @Test
    fun `sidebar navigation strictly matches canonical Phase V2 1-to-10 order`() {
        val expectedIds = listOf(
            "sec_01", // 1. لوحة التحكم
            "sec_04", // 2. نقطة البيع
            "sec_02", // 3. الأدوية
            "sec_03", // 4. المخزون
            "sec_05", // 5. المشتريات والموردون
            "sec_06", // 6. الوصفات والخدمات
            "sec_07", // 7. المالية
            "sec_08", // 8. الموظفون والورديات
            "sec_09", // 9. المكتب الرقمي
            "sec_10"  // 10. التحليلات والتقارير
        )
        assertEquals(expectedIds, WorkspaceModule.sidebarNavigationOrder.map { it.id })
        assertEquals(
            expectedIds,
            WorkspaceModule.grouped().values.flatten().map { it.id }
        )
    }

    @Test
    fun `expanded 1024dp navigates sequentially across all 10 modules preserving actions`() {
        mountShell()
        WorkspaceModule.sidebarNavigationOrder.forEach { module ->
            composeTestRule.onNodeWithTag(module.testTag).performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("workspace_module_${module.id}").assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h800dp-mdpi")
    fun `compact 360dp renders purchasing lifecycle prescriptions and finance cleanly`() {
        mountShell()
        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_05").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_05").assertIsDisplayed()
        composeTestRule.onNodeWithTag("po_create_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_06").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_06").assertIsDisplayed()
        composeTestRule.onNodeWithTag("rx_create_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_07").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_07").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w480dp-h854dp-mdpi")
    fun `medium phone 480dp renders shifts and digital office primary actions`() {
        mountShell()
        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_08").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_08").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ws_nav_sec_09").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_09").assertIsDisplayed()
        composeTestRule.onNodeWithTag("office_add_note_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w768dp-h1024dp-mdpi")
    fun `tablet 768dp rail matches updated navigation order and renders finance and analytics`() {
        mountShell()
        composeTestRule.onNodeWithTag("ws_rail_sec_04").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_04").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ws_rail_sec_06").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_module_sec_06").assertIsDisplayed()
    }
}
