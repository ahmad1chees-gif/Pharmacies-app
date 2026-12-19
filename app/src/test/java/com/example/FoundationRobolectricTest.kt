package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.dispatcher.DispatcherProvider
import com.example.core.result.AppResult
import com.example.data.repository.SystemStatusRepositoryImpl
import com.example.database.DatabaseProvider
import com.example.database.PharmaDatabase
import com.example.domain.usecase.InitializeFoundationUseCase
import com.example.domain.usecase.ObserveFoundationStatusUseCase
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.presentation.home.HomeScreen
import com.example.presentation.home.HomeUiState
import com.example.presentation.home.HomeViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FoundationRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var testDispatcher: CoroutineDispatcher
    private lateinit var database: PharmaDatabase
    private lateinit var repository: SystemStatusRepositoryImpl

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        testDispatcher = UnconfinedTestDispatcher()
        val dispatchers = object : DispatcherProvider {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
        }
        database = Room.inMemoryDatabaseBuilder(context, PharmaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SystemStatusRepositoryImpl(
            metadataDao = database.systemMetadataDao(),
            dispatchers = dispatchers
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `app identity and rtl manifest flag are configured`() {
        assertEquals("Pharmaceutical Ecosystem", context.getString(R.string.app_name))
        val supportsRtl = (context.applicationInfo.flags and ApplicationInfo.FLAG_SUPPORTS_RTL) != 0
        assertTrue("Manifest must support RTL", supportsRtl)
    }

    @Test
    fun `room database initializes technical metadata idempotently and stays free of commercial tables`() = runTest {
        val firstInit = repository.ensureFoundationInitialized()
        assertTrue(firstInit is AppResult.Success)

        val initialTimestamp = database.systemMetadataDao()
            .getByKey(SystemStatusRepositoryImpl.KEY_INITIALIZED_AT)?.value
        assertNotNull(initialTimestamp)

        // Calling initialization again must not overwrite the original installation timestamp
        val secondInit = repository.ensureFoundationInitialized()
        assertTrue(secondInit is AppResult.Success)
        val afterSecondTimestamp = database.systemMetadataDao()
            .getByKey(SystemStatusRepositoryImpl.KEY_INITIALIZED_AT)?.value
        assertEquals(initialTimestamp, afterSecondTimestamp)

        val snapshot = repository.observeFoundationSnapshot().first()
        assertTrue(snapshot.isDatabaseReady)
        assertTrue(snapshot.isOfflineFirstOnly)
        assertFalse(snapshot.commercialTablesCreated)
        assertEquals(1, snapshot.schemaVersion)
        assertTrue(snapshot.metadataEntries.any { it.key == SystemStatusRepositoryImpl.KEY_APP_PHASE })
        assertTrue(snapshot.metadataEntries.any { it.key == SystemStatusRepositoryImpl.KEY_OPERATION_MODE })
        assertTrue(snapshot.metadataEntries.any { it.key == SystemStatusRepositoryImpl.KEY_LOCALE_DIRECTION })
        assertTrue(snapshot.metadataEntries.any { it.key == SystemStatusRepositoryImpl.KEY_SCHEMA_POLICY })

        assertEquals(7, repository.getArchitectureLayers().size)
        assertEquals(10, repository.getFutureDomainSlots().size)
    }

    @Test
    fun `production database builder enables WAL mode, foreign keys, and creates only technical tables`() {
        val dbName = "audit_verify_${System.nanoTime()}.db"
        val diskDb = DatabaseProvider.buildDatabase(context, dbName)
        try {
            val sqlite = diskDb.openHelper.writableDatabase

            val journalMode = sqlite.query("PRAGMA journal_mode").use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0).lowercase() else ""
            }
            assertEquals("wal", journalMode)

            val foreignKeysEnabled = sqlite.query("PRAGMA foreign_keys").use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
            assertEquals(1, foreignKeysEnabled)

            val userTables = buildList {
                sqlite.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
                    while (cursor.moveToNext()) {
                        add(cursor.getString(0))
                    }
                }
            }
            assertTrue("Expected system_metadata table", userTables.contains("system_metadata"))
            val commercialTables = userTables.filterNot {
                it == "system_metadata" || it == "room_master_table" || it == "android_metadata" || it == "sqlite_sequence"
            }
            assertTrue("Unexpected commercial tables found: $commercialTables", commercialTables.isEmpty())
        } finally {
            diskDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `home view model transitions to ready state after bootstrapping local database`() = runTest {
        val viewModelStore = ViewModelStore()
        Dispatchers.setMain(testDispatcher)
        try {
            val viewModel = ViewModelProvider(
                viewModelStore,
                HomeViewModel.Factory(
                    initializeFoundation = InitializeFoundationUseCase(repository),
                    observeFoundationStatus = ObserveFoundationStatusUseCase(repository)
                )
            )[HomeViewModel::class.java]

            val state = viewModel.uiState.first { it !is HomeUiState.Loading }
            assertTrue("Expected Ready state but got $state", state is HomeUiState.Ready)
            val ready = state as HomeUiState.Ready
            assertTrue(ready.snapshot.isDatabaseReady)
            assertEquals(10, ready.futureDomainSlots.size)
        } finally {
            viewModelStore.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `home screen enforces rtl direction and renders core foundation status`() = runTest {
        repository.ensureFoundationInitialized()
        val snapshot = repository.observeFoundationSnapshot().first()
        var capturedLayoutDirection: LayoutDirection? = null

        composeTestRule.setContent {
            PharmaceuticalEcosystemTheme {
                capturedLayoutDirection = LocalLayoutDirection.current
                HomeScreen(
                    uiState = HomeUiState.Ready(
                        snapshot = snapshot,
                        futureDomainSlots = repository.getFutureDomainSlots()
                    ),
                    onRetry = {},
                    onNavigateToSystem = {},
                    onNavigateToIdentity = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, capturedLayoutDirection)
        composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pharmaceutical Ecosystem").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_screen_list")
            .performScrollToNode(hasTestTag("home_foundation_ready_card"))
        composeTestRule.onNodeWithTag("home_foundation_ready_card").assertIsDisplayed()
    }
}
