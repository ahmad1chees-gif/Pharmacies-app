package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.PharmaApplication
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimAuditOutcome
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimMedicineCategory
import com.example.ui.shellv2.PharmacyShellV2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase O1 Robolectric UI tests verifying that PharmacyShellV2 exposes:
 * - The live engine-backed Permission Matrix (admin_roles_panel / v2_identity_permissions_matrix).
 * - Snapshot Summary & live verification status (admin_sync_backup_panel / admin_verification_status_cell).
 * - Real session switching propagating RBAC denial into the Audit Log UI.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w1024dp-h768dp-mdpi")
class PhaseO1IdentityAccessV2RobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: PharmaApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.appContainer.pharmacyStore.resetDemo("o1_ui_setup_${System.nanoTime()}")
        var theme by mutableStateOf(ThemePreference.LIGHT)
        composeRule.setContent {
            PharmaceuticalEcosystemTheme(darkTheme = theme == ThemePreference.DARK) {
                PharmacyShellV2(
                    appContainer = app.appContainer,
                    themePreference = theme,
                    onSelectTheme = { theme = it }
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun expandedRtl_identityDestination_restoresPermissionMatrixAndSnapshotVerification() {
        // Navigate to Track 4 -> Identity & Access
        composeRule.onNodeWithTag("ws_nav_sec_07").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_identity").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_identity_destination").assertIsDisplayed()

        // Open Permissions Matrix tab
        composeRule.onNodeWithTag("v2_identity_tab_permissions").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_roles_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("v2_identity_permissions_matrix").assertIsDisplayed()

        // Open Snapshot Summary & Verification tab
        composeRule.onNodeWithTag("v2_identity_tab_snapshot").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_sync_backup_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_verification_status_cell").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_snapshot_preview_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_snapshot_preview_dialog").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rIQ-ldrtl-w360dp-h740dp-mdpi")
    fun compactRtl_switchToStorekeeper_enforcesEngineDenialAndShowsInAuditLog() {
        // Switch user to Storekeeper (st_04) via V2 session switcher
        composeRule.onNodeWithTag("v2_session_user_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_demo_user_st_04").performScrollTo().performClick()

        // Verify PIN field is required and never exposes the expected PIN value
        composeRule.onNodeWithText("رمز PIN التجريبي (مطلوب)").assertIsDisplayed()
        composeRule.onNodeWithText("1234", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("اختياري", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("ليس مصادقة إنتاجية", substring = true).assertIsDisplayed()

        // Attempt confirm with empty PIN -> must reject and keep previous user (st_01)
        composeRule.onNodeWithTag("admin_demo_switch_confirm").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("st_01", app.appContainer.pharmacyStore.state.value.activeDemoUserId)
        assertEquals(SimAuditOutcome.DENIED, app.appContainer.pharmacyStore.state.value.auditEntries.first().outcome)

        // Provide valid demo PIN -> accepted, session switches to st_04, audit attributes switch to previous actor (st_01 Owner)
        composeRule.onNodeWithTag("admin_demo_pin_input").performScrollTo().performTextReplacement("1234")
        composeRule.onNodeWithTag("admin_demo_switch_confirm").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("st_04", app.appContainer.pharmacyStore.state.value.activeDemoUserId)
        val switchEntry = app.appContainer.pharmacyStore.state.value.auditEntries.first()
        assertEquals(SimAuditOutcome.ALLOWED, switchEntry.outcome)
        assertEquals("مالك الصيدلية", switchEntry.actorRole)

        // Direct unauthorized engine dispatch must be rejected and logged
        val deniedRes = app.appContainer.pharmacyStore.dispatch(
            SimulationAction.UpdateMedicine(
                eventId = "o1_ui_bypass_attempt",
                medicineId = "med_01",
                tradeName = "باراسيتامول",
                genericName = "Paracetamol",
                strength = "500 mg",
                category = SimMedicineCategory.PAIN_RELIEF,
                salePriceIqd = 9_999,
                requiresPrescription = false,
                reorderLevelPacks = 10
            )
        )
        assertTrue(deniedRes is SimActionResult.Rejected && deniedRes.code == SimErrorCode.PERMISSION_DENIED)
        assertEquals(
            SimAuditOutcome.DENIED,
            app.appContainer.pharmacyStore.state.value.auditEntries.first().outcome
        )

        // Open Audit Log destination and verify denied entry is rendered
        composeRule.onNodeWithTag("v2_dest_audit_log").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_audit_panel").assertIsDisplayed()
        composeRule.onNodeWithText("رفض صلاحية: تعديل بيانات دواء", substring = true).assertIsDisplayed()
        composeRule.onAllNodesWithText("مرفوض — صلاحية", substring = true).assertCountEquals(2)

        // Navigate to Track 4 -> Identity -> verify active role label reflects Storekeeper and both denied attempts count
        composeRule.onNodeWithTag("v2_track_finance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("v2_dest_identity").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("الدور الفعلي: أمين مخزن", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("محاولات مرفوضة: 2", substring = true).assertIsDisplayed()
    }
}
