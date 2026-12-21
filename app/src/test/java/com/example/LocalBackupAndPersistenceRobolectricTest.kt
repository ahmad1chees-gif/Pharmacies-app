package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.data.showcase.DataStoreShowcasePreferencesRepository
import com.example.domain.model.ThemePreference
import com.example.presentation.showcase.ShowcaseViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalBackupAndPersistenceRobolectricTest {

    @Test
    fun `manifest disables cloud backup on api 36`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val allowBackup = (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        assertFalse("android:allowBackup must be false to keep data local-only", allowBackup)
    }

    @Test
    @Config(sdk = [29])
    fun `manifest disables cloud backup on api 29 android 10`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val allowBackup = (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        assertFalse("android:allowBackup must be false on Android 10 (API 29)", allowBackup)
    }

    @Test
    fun `datastore preferences persist to disk and reload across fresh repository and viewmodel`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val firstStore = ViewModelStore()
        val restartedStore = ViewModelStore()
        try {
            val firstRepo = DataStoreShowcasePreferencesRepository(context)
            firstRepo.setThemePreference(ThemePreference.DARK)
            firstRepo.setLastVisitedRoute("explore_hub")
            firstRepo.markSectionExplored("sec_03")
            firstRepo.markSectionExplored("sec_04")

            val prefsFile = File(context.filesDir, "datastore/pharma_showcase_prefs.preferences_pb")
            assertTrue("Expected DataStore preferences file on disk: ${prefsFile.path}", prefsFile.exists())
            assertTrue("Expected non-empty DataStore file", prefsFile.length() > 0L)

            // Simulate app restart with a fresh repository + ViewModel instance
            val restartedRepo = DataStoreShowcasePreferencesRepository(context)
            val persisted = restartedRepo.preferences.first()
            assertEquals(ThemePreference.DARK, persisted.themePreference)
            assertEquals("explore_hub", persisted.lastVisitedRoute)
            assertEquals(setOf("sec_03", "sec_04"), persisted.exploredSectionIds)

            val restartedVm = ViewModelProvider(
                restartedStore,
                ShowcaseViewModel.Factory(restartedRepo)
            )[ShowcaseViewModel::class.java]
            val loadedState = restartedVm.uiState.first {
                it.preferences.themePreference == ThemePreference.DARK &&
                    it.preferences.lastVisitedRoute == "explore_hub" &&
                    it.preferences.exploredSectionIds == setOf("sec_03", "sec_04")
            }
            assertEquals(ThemePreference.DARK, loadedState.preferences.themePreference)
            assertEquals("explore_hub", loadedState.preferences.lastVisitedRoute)
            assertEquals(setOf("sec_03", "sec_04"), loadedState.preferences.exploredSectionIds)
        } finally {
            firstStore.clear()
            restartedStore.clear()
            Dispatchers.resetMain()
        }
    }
}
