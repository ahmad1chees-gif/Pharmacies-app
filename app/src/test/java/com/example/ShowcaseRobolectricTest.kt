package com.example

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.data.showcase.ShowcaseDemoDataSource
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ShowcasePreferences
import com.example.domain.model.ThemePreference
import com.example.domain.repository.ShowcasePreferencesRepository
import com.example.presentation.PharmaApp
import com.example.presentation.showcase.ShowcaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShowcaseRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private class FakeShowcasePreferencesRepository : ShowcasePreferencesRepository {
        private val state = MutableStateFlow(ShowcasePreferences())
        override val preferences: Flow<ShowcasePreferences> = state.asStateFlow()

        override suspend fun setThemePreference(preference: ThemePreference) {
            state.update { it.copy(themePreference = preference) }
        }

        override suspend fun setMotionPreference(preference: MotionPreference) {
            state.update { it.copy(motionPreference = preference) }
        }

        override suspend fun setLastVisitedRoute(route: String) {
            state.update { it.copy(lastVisitedRoute = route) }
        }

        override suspend fun markSectionExplored(sectionId: String) {
            state.update { it.copy(exploredSectionIds = it.exploredSectionIds + sectionId) }
        }

        override suspend fun resetExplorationProgress() {
            state.update { it.copy(exploredSectionIds = emptySet(), lastVisitedRoute = "") }
        }
    }

    @Test
    fun `demo dataset is internally consistent and contains all 10 approved sections`() {
        val weeklySum = ShowcaseDemoDataSource.weeklySalesDemoBars.sumOf { it.valueThousandsIqd }
        assertEquals(10_200, weeklySum)

        val paymentPctSum = ShowcaseDemoDataSource.demoPaymentMix.sumOf { it.percentage }
        assertEquals(100, paymentPctSum)

        val inventoryPctSum = ShowcaseDemoDataSource.demoInventoryMix.sumOf { it.percentage }
        assertEquals(100, inventoryPctSum)

        assertEquals(
            ShowcaseDemoDataSource.DEMO_TOTAL_PRODUCTS,
            ShowcaseDemoDataSource.DEMO_HEALTHY_PRODUCTS +
                ShowcaseDemoDataSource.DEMO_NEAR_EXPIRY_BATCHES +
                ShowcaseDemoDataSource.DEMO_QUARANTINED_BATCHES
        )

        val expectedTitles = listOf(
            "إدارة الصيدلية",
            "إدارة الأدوية والمنتجات",
            "إدارة المخزون والدفعات",
            "المبيعات ونقطة البيع",
            "المشتريات والموردون",
            "الوصفات والخدمات الصيدلانية",
            "الإدارة المالية",
            "الموظفون والورديات",
            "المكتب الرقمي",
            "التحليلات وذكاء البيانات"
        )
        assertEquals(expectedTitles, ShowcaseDemoDataSource.sections.map { it.titleAr })
        assertEquals(10, ShowcaseDemoDataSource.sections.map { it.id }.toSet().size)
    }

    @Test
    fun `showcase view model tracks theme preference, visited sections, and reset cleanly`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val store = ViewModelStore()
        try {
            val fakeRepo = FakeShowcasePreferencesRepository()
            val vm = ViewModelProvider(
                store,
                ShowcaseViewModel.Factory(fakeRepo)
            )[ShowcaseViewModel::class.java]

            vm.setThemePreference(ThemePreference.DARK)
            assertEquals(ThemePreference.DARK, vm.uiState.value.preferences.themePreference)

            vm.markSectionExplored("sec_03")
            vm.markSectionExplored("sec_04")
            assertEquals(setOf("sec_03", "sec_04"), vm.uiState.value.preferences.exploredSectionIds)

            vm.recordRouteVisited("explore_hub")
            assertEquals("explore_hub", vm.uiState.value.preferences.lastVisitedRoute)

            vm.resetExplorationProgress()
            assertTrue(vm.uiState.value.preferences.exploredSectionIds.isEmpty())
            assertEquals(ThemePreference.DARK, vm.uiState.value.preferences.themePreference)
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `showcase navigation traverses home, explorer, section preview, benefits, and about in rtl`() {
        val app = ApplicationProvider.getApplicationContext<PharmaApplication>()
        val fakeRepo = FakeShowcasePreferencesRepository()
        val vm = ShowcaseViewModel(fakeRepo)
        var capturedDirection: LayoutDirection? = null

        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme {
                capturedDirection = LocalLayoutDirection.current
                PharmaApp(
                    appContainer = app.appContainer,
                    showcaseViewModel = vm
                )
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, capturedDirection)
        composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_system_item").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_identity_item").assertDoesNotExist()

        // Navigate Home -> Explorer
        composeTestRule.onNodeWithTag("nav_explorer_item").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("explorer_screen_list").assertIsDisplayed()
        composeTestRule.onNodeWithText("مركز استكشاف النظام").assertIsDisplayed()

        // Open featured section sec_03 -> now opens full interactive Inventory module and marks explored
        composeTestRule.onNodeWithTag("explorer_screen_list")
            .performScrollToNode(hasTestTag("explorer_card_sec_03"))
        composeTestRule.onNodeWithTag("explorer_card_sec_03").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inventory_showcase_list").assertIsDisplayed()
        composeTestRule.onNodeWithText("إدارة المخزون والدفعات").assertIsDisplayed()
        assertTrue(vm.uiState.value.preferences.exploredSectionIds.contains("sec_03"))

        // Return to Explorer via back button
        composeTestRule.onNodeWithTag("module_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("explorer_screen_list").assertIsDisplayed()

        // Navigate to Benefits
        composeTestRule.onNodeWithTag("nav_benefits_item").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("benefits_screen_list").assertIsDisplayed()
        composeTestRule.onNodeWithText("فوائد النظام للصيدلي").assertIsDisplayed()

        // Navigate to About & toggle theme
        composeTestRule.onNodeWithTag("nav_about_item").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("about_screen_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_theme_dark"))
        composeTestRule.onNodeWithTag("about_theme_dark").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemePreference.DARK, vm.uiState.value.preferences.themePreference)

        // Reset progress clears explored sections while keeping theme
        composeTestRule.onNodeWithTag("about_screen_list")
            .performScrollToNode(hasTestTag("about_reset_progress_button"))
        composeTestRule.onNodeWithTag("about_reset_progress_button").performClick()
        composeTestRule.waitForIdle()
        assertFalse(vm.uiState.value.preferences.exploredSectionIds.contains("sec_03"))
    }
}
