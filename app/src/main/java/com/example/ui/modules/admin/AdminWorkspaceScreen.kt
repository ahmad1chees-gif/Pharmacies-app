package com.example.ui.modules.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimAlertSeverity
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaTabItem
import com.example.ui.components.PharmaTabStrip
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection
import com.example.ui.dashboard.WorkspaceDashboardScreen
import com.example.ui.navigation.WorkspaceModule

private enum class AdminTab(val labelAr: String, val testTag: String) {
    DASHBOARD("لوحة التحكم", "admin_tab_dashboard"),
    PROFILE_BRANCHES("ملف الصيدلية والفروع", "admin_tab_profile"),
    ROLES("المستخدمون والأدوار", "admin_tab_roles"),
    SHIFT_ALERTS("الوردية والتنبيهات", "admin_tab_shift_alerts"),
    AUDIT("سجل التدقيق", "admin_tab_audit"),
    SYNC_BACKUP("المزامنة والنسخ", "admin_tab_sync_backup")
}

private data class AlertSeverityStyle(
    val labelAr: String,
    val tone: BusinessStatusTone,
    val icon: ImageVector,
    val containerColor: Color,
    val iconTint: Color
)

/**
 * Operational Module 01 (Pharmacy Admin) for Phase R3.
 * Default tab embeds the live [WorkspaceDashboardScreen] so all R2 behaviors & tests stay intact.
 * Clearly distinguishes LIVE mutable simulation state vs STATIC reference organizational display.
 */
@Composable
fun AdminWorkspaceScreen(
    state: SimulationState,
    onOpenModule: (WorkspaceModule) -> Unit,
    onReviewAlert: (String) -> Unit,
    onUnreviewAlert: (String) -> Unit,
    onRequestResetDemo: () -> Unit,
    modifier: Modifier = Modifier,
    showShiftBadge: Boolean = true,
    onOpenAlertTarget: (WorkspaceModule, String?) -> Unit = { module, _ -> onOpenModule(module) },
    onDispatch: (SimulationAction) -> SimActionResult = { action ->
        SimActionResult.Rejected(
            action.eventId,
            SimErrorCode.INVALID_STATE_TRANSITION,
            "الإجراء غير متاح في هذا العرض."
        )
    }
) {
    var selectedTabName by rememberSaveable { mutableStateOf(AdminTab.DASHBOARD.name) }
    var showDemoSessionSheet by rememberSaveable { mutableStateOf(false) }
    val selectedTab = AdminTab.entries.firstOrNull { it.name == selectedTabName } ?: AdminTab.DASHBOARD
    val extended = PharmaTheme.extendedColors
    val activeShift = remember(state.shifts, state.activeShiftId) {
        state.shifts.firstOrNull { it.id == state.activeShiftId }
    }
    val activeMember = remember(state.staffMembers, state.activeDemoUserId) {
        state.staffMembers.firstOrNull { it.id == state.activeDemoUserId } ?: state.staffMembers.firstOrNull()
    }
    val activeAlertCount = remember(state) {
        SimulationSelectors.activeAlerts(state).size
    }
    val ambientWash = remember(extended) {
        Brush.verticalGradient(colors = listOf(extended.ambientGlow, Color.Transparent))
    }

    BackHandler(enabled = selectedTab != AdminTab.DASHBOARD && !showDemoSessionSheet) {
        selectedTabName = AdminTab.DASHBOARD.name
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_01")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(ambientWash)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            PharmaPageHeader(
                title = "صيدلية النخيل النموذجية",
                subtitle = "نظام التشغيل المتكامل للصيدلية • ${state.currentDateLabel}",
                leadingEmoji = WorkspaceModule.ADMIN.emoji,
                statusBadge = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (showShiftBadge) {
                            BusinessStatusChip(
                                label = activeShift?.let { "${it.labelAr} • ${it.shiftCode}" } ?: "لا توجد وردية مفتوحة",
                                tone = if (activeShift != null) BusinessStatusTone.SUCCESS else BusinessStatusTone.WARNING
                            )
                        }
                        if (selectedTab == AdminTab.DASHBOARD) {
                            IconButton(
                                onClick = { showDemoSessionSheet = true },
                                modifier = Modifier.testTag("admin_switch_user_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ManageAccounts,
                                    contentDescription = "تبديل المستخدم التجريبي (${activeMember?.roleTitle ?: "مالك الصيدلية"})",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("admin_pinned_page_header")
            )

            PharmaTabStrip(
                tabs = AdminTab.entries.map { tab ->
                    PharmaTabItem(
                        id = tab.name,
                        label = tab.labelAr,
                        testTag = tab.testTag,
                        count = when (tab) {
                            AdminTab.SHIFT_ALERTS -> activeAlertCount.takeIf { it > 0 }
                            AdminTab.AUDIT -> state.auditEntries.size.takeIf { it > 0 }
                            else -> null
                        }
                    )
                },
                selectedTabId = selectedTab.name,
                onSelectTab = { selectedTabName = it },
                modifier = Modifier.testTag("admin_pinned_tab_strip")
            )

            if (selectedTab != AdminTab.DASHBOARD) {
                ActiveDemoSessionBar(
                    activeMember = activeMember,
                    onSwitchClick = { showDemoSessionSheet = true }
                )
            }

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (selectedTab) {
                    AdminTab.DASHBOARD -> WorkspaceDashboardScreen(
                        state = state,
                        onOpenModule = onOpenModule,
                        onReviewAlert = onReviewAlert,
                        showHeader = false,
                        onOpenAlertTarget = onOpenAlertTarget
                    )
                    AdminTab.PROFILE_BRANCHES -> ProfileAndBranchesTab()
                    AdminTab.ROLES -> RolesAndPermissionsTab()
                    AdminTab.SHIFT_ALERTS -> ShiftAndAlertsTab(
                        state = state,
                        onReviewAlert = onReviewAlert,
                        onUnreviewAlert = onUnreviewAlert,
                        onOpenModule = onOpenModule,
                        onOpenAlertTarget = onOpenAlertTarget
                    )
                    AdminTab.AUDIT -> AuditLogTabContent(state = state)
                    AdminTab.SYNC_BACKUP -> SyncAndBackupTabContent(
                        state = state,
                        onRequestResetDemo = onRequestResetDemo
                    )
                }
            }
        }
    }

    if (showDemoSessionSheet) {
        DemoSessionSheet(
            state = state,
            onDismiss = { showDemoSessionSheet = false },
            onConfirmSwitch = { staffId, demoPin ->
                onDispatch(
                    SimulationAction.SwitchDemoUser(
                        eventId = "ui_switch_user_${staffId}_${System.nanoTime()}",
                        staffId = staffId,
                        demoPin = demoPin
                    )
                )
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileAndBranchesTab() {
    val profile = AdminReferenceData.pharmacyProfile
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    val profileRows = remember(profile) {
        listOf(
            "نوع المنشأة" to profile.tradeType,
            "المدينة والسوق" to profile.cityRegion,
            "العملة الافتراضية" to profile.currencyLabel,
            "ساعات العمل" to profile.operatingHours,
            "الترخيص" to profile.demoLicenseTag,
            "نمط التشغيل" to profile.operatingMode
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = spacing.maxWorkspaceWidth)
            .testTag("admin_profile_panel"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StructuredFormSection(
                title = "ملف الصيدلية",
                subtitle = "بيانات مرجعية ثابتة للعرض — منفصلة عن العمليات التشغيلية الحية"
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = PharmaTheme.shapes.small,
                    color = scheme.primaryContainer.copy(alpha = 0.22f),
                    border = BorderStroke(
                        PharmaTheme.elevation.hairlineWidth,
                        scheme.primary.copy(alpha = 0.20f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(PharmaTheme.shapes.small)
                                .background(scheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalPharmacy,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            BusinessStatusChip("بيانات مرجعية ثابتة", BusinessStatusTone.NEUTRAL)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    profileRows.forEachIndexed { index, (label, value) ->
                        ProfileDetailRow(label = label, value = value)
                        if (index < profileRows.lastIndex) {
                            HorizontalDivider(color = extended.divider.copy(alpha = 0.55f))
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminSectionHeader(
                    icon = Icons.Outlined.Business,
                    title = "إدارة الفروع (عرض تصوري ثابت)",
                    badgeText = "${AdminReferenceData.branches.size} فروع",
                    badgeTone = BusinessStatusTone.INFO,
                    iconContainerColor = extended.infoContainer,
                    iconTint = extended.onInfoContainer
                )
                PharmaDataTable(
                    items = AdminReferenceData.branches,
                    keyOf = { it.id },
                    columns = listOf(
                        PharmaTableColumn("الرمز", weight = 0.9f) {
                            Text(
                                it.code,
                                style = PharmaNumericStyles.tableAmount,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        PharmaTableColumn("الفرع", weight = 1.6f) {
                            Text(
                                it.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        PharmaTableColumn("المنطقة", weight = 1.1f) {
                            Text(
                                it.district,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        PharmaTableColumn("نمط الوردية", weight = 1.1f) {
                            Text(
                                it.shiftPattern,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        PharmaTableColumn("الحالة", weight = 1f, alignEnd = true) { branch ->
                            BusinessStatusChip(
                                branch.statusLabel,
                                if (branch.id == "br_01") BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                            )
                        }
                    ),
                    compactRowContent = { branch ->
                        val isMain = branch.id == "br_01"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(PharmaTheme.shapes.small)
                                    .background(if (isMain) extended.successContainer else extended.subtleSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = if (isMain) extended.onSuccessContainer else scheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${branch.code} • ${branch.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${branch.district} • ${branch.shiftPattern}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    BusinessStatusChip(
                                        branch.statusLabel,
                                        if (isMain) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RolesAndPermissionsTab() {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = spacing.maxWorkspaceWidth)
            .testTag("admin_roles_panel"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PharmaInlineBanner(
                message = "يعمل النظام بسلاسة مع صيدلي واحد (المالك يدير جميع الوظائف دون الحاجة لفريق إلزامي)، ويتيح أيضاً تصوراً منظماً لفريق متعدد الأدوار عند التوسع.",
                tone = BusinessStatusTone.INFO,
                modifier = Modifier.testTag("admin_operating_mode_note")
            )
        }
        item {
            PharmaInlineBanner(
                message = "جدول المستخدمين ومصفوفة الصلاحيات أدناه للعرض التصوري فقط (Static Reference) — لا يوجد نظام مصادقة أو حسابات إنتاجية في هذه المحاكاة.",
                tone = BusinessStatusTone.WARNING
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminSectionHeader(
                    icon = Icons.Outlined.Groups,
                    title = "فريق العمل الافتراضي",
                    badgeText = "${AdminReferenceData.staffDirectory.size} أعضاء",
                    badgeTone = BusinessStatusTone.INFO,
                    iconContainerColor = extended.infoContainer,
                    iconTint = extended.onInfoContainer
                )
                PharmaDataTable(
                    items = AdminReferenceData.staffDirectory,
                    keyOf = { it.id },
                    columns = listOf(
                        PharmaTableColumn("الموظف", weight = 1.5f) {
                            Text(
                                it.fullName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        PharmaTableColumn("الدور", weight = 1f) { BusinessStatusChip(it.roleTitle, BusinessStatusTone.INFO) },
                        PharmaTableColumn("الفرع", weight = 0.8f) {
                            Text(it.branchCode, style = PharmaNumericStyles.tableCell, maxLines = 1)
                        },
                        PharmaTableColumn("نطاق الصلاحيات", weight = 1.8f) {
                            Text(
                                it.accessSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        PharmaTableColumn("الحالة", weight = 0.8f, alignEnd = true) { staff ->
                            BusinessStatusChip(
                                if (staff.isActiveDemo) "مناوب" else "مرجعي",
                                if (staff.isActiveDemo) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                            )
                        }
                    ),
                    compactRowContent = { staff ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = staff.fullName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = staff.branchCode,
                                    style = PharmaNumericStyles.tableCell,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = staff.accessSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BusinessStatusChip(staff.roleTitle, BusinessStatusTone.INFO)
                                BusinessStatusChip(
                                    if (staff.isActiveDemo) "مناوب" else "مرجعي",
                                    if (staff.isActiveDemo) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                                )
                            }
                        }
                    }
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminSectionHeader(
                    icon = Icons.Outlined.AdminPanelSettings,
                    title = "مصفوفة الصلاحيات النموذجية (RBAC)",
                    badgeText = "${AdminReferenceData.permissionMatrix.size} صلاحيات",
                    badgeTone = BusinessStatusTone.NEUTRAL,
                    iconContainerColor = scheme.primaryContainer,
                    iconTint = scheme.primary
                )
                PharmaDataTable(
                    items = AdminReferenceData.permissionMatrix,
                    keyOf = { it.moduleLabel },
                    columns = listOf(
                        PharmaTableColumn("الصلاحية / القسم", weight = 1.9f) {
                            Text(
                                it.moduleLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        PharmaTableColumn("مالك", weight = 0.7f) { PermMark(it.owner) },
                        PharmaTableColumn("مدير", weight = 0.7f) { PermMark(it.manager) },
                        PharmaTableColumn("مبيعات", weight = 0.7f) { PermMark(it.pharmacist) },
                        PharmaTableColumn("مخزن", weight = 0.7f) { PermMark(it.storekeeper) },
                        PharmaTableColumn("محاسب", weight = 0.7f) { PermMark(it.accountant) }
                    ),
                    compactRowContent = { row ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                row.moduleLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (row.owner) BusinessStatusChip("مالك", BusinessStatusTone.SUCCESS)
                                if (row.manager) BusinessStatusChip("مدير", BusinessStatusTone.INFO)
                                if (row.pharmacist) BusinessStatusChip("مبيعات", BusinessStatusTone.NEUTRAL)
                                if (row.storekeeper) BusinessStatusChip("مخزن", BusinessStatusTone.WARNING)
                                if (row.accountant) BusinessStatusChip("محاسب", BusinessStatusTone.INFO)
                            }
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShiftAndAlertsTab(
    state: SimulationState,
    onReviewAlert: (String) -> Unit,
    onUnreviewAlert: (String) -> Unit,
    onOpenModule: (WorkspaceModule) -> Unit,
    onOpenAlertTarget: (WorkspaceModule, String?) -> Unit
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    val activeShift = remember(state) { state.shifts.firstOrNull { it.id == state.activeShiftId } }
    val expectedCash = remember(state, activeShift) {
        activeShift?.let { SimulationSelectors.shiftExpectedCashIqd(state, it.id) } ?: 0
    }
    val alerts = remember(state) {
        SimulationSelectors.activeAlerts(state).sortedBy {
            when (it.severity) {
                SimAlertSeverity.CRITICAL -> 0
                SimAlertSeverity.WARNING -> 1
                SimAlertSeverity.INFO -> 2
            }
        }
    }
    val criticalCount = remember(alerts) { alerts.count { it.severity == SimAlertSeverity.CRITICAL } }
    val allAlertsById = remember(state) {
        SimulationSelectors.activeAlerts(state.copy(reviewedAlertIds = emptySet())).associateBy { it.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = spacing.maxWorkspaceWidth)
            .testTag("admin_shift_alerts_panel"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackVertically = maxWidth < 340.dp
                if (stackVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiStripCell(
                            label = "الوردية الحالية (حية)",
                            value = activeShift?.shiftCode ?: "لا توجد",
                            supportingText = activeShift?.let { "${it.labelAr} • ${it.pharmacistName}" } ?: "مغلقة حالياً",
                            accentColor = if (activeShift != null) scheme.primary else extended.warning,
                            modifier = Modifier.fillMaxWidth()
                        )
                        KpiStripCell(
                            label = "النقد المتوقع بالصندوق",
                            value = SimulationCalculators.formatIqd(expectedCash),
                            supportingText = "محسوب فورياً من حركات الوردية",
                            accentColor = scheme.secondary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KpiStripCell(
                            label = "الوردية الحالية (حية)",
                            value = activeShift?.shiftCode ?: "لا توجد",
                            supportingText = activeShift?.let { "${it.labelAr} • ${it.pharmacistName}" } ?: "مغلقة حالياً",
                            accentColor = if (activeShift != null) scheme.primary else extended.warning,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        KpiStripCell(
                            label = "النقد المتوقع بالصندوق",
                            value = SimulationCalculators.formatIqd(expectedCash),
                            supportingText = "محسوب فورياً من حركات الوردية",
                            accentColor = scheme.secondary,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }

        item {
            StructuredFormSection(
                title = "الإجراءات الإدارية السريعة",
                subtitle = "انتقال مباشر للأقسام التشغيلية المرتبطة بالوردية"
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackButtons = maxWidth < 320.dp
                    if (stackButtons) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuickModuleActionButton(
                                icon = Icons.Outlined.Inventory2,
                                label = "مراجعة المخزون",
                                onClick = { onOpenModule(WorkspaceModule.INVENTORY) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            QuickModuleActionButton(
                                icon = Icons.Outlined.ShoppingCart,
                                label = "إدارة المشتريات",
                                onClick = { onOpenModule(WorkspaceModule.PURCHASING) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QuickModuleActionButton(
                                icon = Icons.Outlined.Inventory2,
                                label = "مراجعة المخزون",
                                onClick = { onOpenModule(WorkspaceModule.INVENTORY) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickModuleActionButton(
                                icon = Icons.Outlined.ShoppingCart,
                                label = "إدارة المشتريات",
                                onClick = { onOpenModule(WorkspaceModule.PURCHASING) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminSectionHeader(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "التنبيهات النشطة (${alerts.size})",
                    badgeText = if (criticalCount > 0) "$criticalCount حرج" else "لا توجد حرجة",
                    badgeTone = if (criticalCount > 0) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS,
                    iconContainerColor = if (criticalCount > 0) extended.criticalContainer else extended.successContainer,
                    iconTint = if (criticalCount > 0) extended.onCriticalContainer else extended.onSuccessContainer
                )
                PharmaDataTable(
                    items = alerts,
                    keyOf = { it.id },
                    emptyTitle = "لا توجد تنبيهات نشطة",
                    emptyMessage = "تمت مراجعة جميع التنبيهات الحالية في المحاكاة.",
                    columns = listOf(
                        PharmaTableColumn("التنبيه", weight = 2.1f) { alert ->
                            val style = alertSeverityStyle(alert.severity, extended)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(PharmaTheme.shapes.small)
                                        .background(style.containerColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = style.icon,
                                        contentDescription = null,
                                        tint = style.iconTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        alert.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        alert.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        PharmaTableColumn("الأهمية", weight = 0.8f) { alert ->
                            val style = alertSeverityStyle(alert.severity, extended)
                            BusinessStatusChip(style.labelAr, style.tone)
                        },
                        PharmaTableColumn("إجراء", weight = 1.3f, alignEnd = true) { alert ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { onReviewAlert(alert.id) },
                                    shape = PharmaTheme.shapes.small,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("مراجعة", maxLines = 1) }
                                TextButton(
                                    onClick = { onOpenAlertTarget(WorkspaceModule.fromId(alert.relatedSectionId), alert.referenceId) },
                                    shape = PharmaTheme.shapes.small,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("فتح", maxLines = 1) }
                            }
                        }
                    ),
                    compactRowContent = { alert ->
                        val style = alertSeverityStyle(alert.severity, extended)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(PharmaTheme.shapes.small)
                                        .background(style.containerColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = style.icon,
                                        contentDescription = null,
                                        tint = style.iconTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        alert.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        alert.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BusinessStatusChip(style.labelAr, style.tone)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                TextButton(
                                    onClick = { onReviewAlert(alert.id) },
                                    shape = PharmaTheme.shapes.small,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("تمت المراجعة", maxLines = 1) }
                                TextButton(
                                    onClick = { onOpenAlertTarget(WorkspaceModule.fromId(alert.relatedSectionId), alert.referenceId) },
                                    shape = PharmaTheme.shapes.small,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("فتح القسم", maxLines = 1) }
                            }
                        }
                    }
                )
            }
        }

        if (state.reviewedAlertIds.isNotEmpty()) {
            item {
                StructuredFormSection(
                    title = "تنبيهات تمت مراجعتها (${state.reviewedAlertIds.size})",
                    subtitle = "يمكنك استعادتها مباشرةً إلى القائمة النشطة"
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.reviewedAlertIds.toList().forEach { id ->
                            val alertTitle = allAlertsById[id]?.title ?: "تنبيه مراجع"
                            OutlinedButton(
                                onClick = { onUnreviewAlert(id) },
                                shape = PharmaTheme.shapes.small,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Restore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "استعادة: $alertTitle",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSectionHeader(
    icon: ImageVector,
    title: String,
    badgeText: String,
    badgeTone: BusinessStatusTone,
    iconContainerColor: Color,
    iconTint: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(PharmaTheme.shapes.small)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        BusinessStatusChip(badgeText, badgeTone)
    }
}

@Composable
private fun QuickModuleActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = PharmaTheme.shapes.small,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun PermMark(allowed: Boolean) {
    val extended = PharmaTheme.extendedColors
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(PharmaTheme.shapes.small)
            .background(if (allowed) extended.successContainer else extended.subtleSurface),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (allowed) Icons.Filled.Check else Icons.Filled.Close,
            contentDescription = if (allowed) "مسموح" else "غير مسموح",
            tint = if (allowed) extended.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
    }
}

private fun alertSeverityStyle(
    severity: SimAlertSeverity,
    extended: com.example.designsystem.theme.PharmaExtendedColors
): AlertSeverityStyle = when (severity) {
    SimAlertSeverity.CRITICAL -> AlertSeverityStyle(
        labelAr = "حرج",
        tone = BusinessStatusTone.CRITICAL,
        icon = Icons.Outlined.ErrorOutline,
        containerColor = extended.criticalContainer,
        iconTint = extended.onCriticalContainer
    )
    SimAlertSeverity.WARNING -> AlertSeverityStyle(
        labelAr = "تنبيه",
        tone = BusinessStatusTone.WARNING,
        icon = Icons.Outlined.WarningAmber,
        containerColor = extended.warningContainer,
        iconTint = extended.onWarningContainer
    )
    SimAlertSeverity.INFO -> AlertSeverityStyle(
        labelAr = "معلومة",
        tone = BusinessStatusTone.INFO,
        icon = Icons.Outlined.Info,
        containerColor = extended.infoContainer,
        iconTint = extended.onInfoContainer
    )
}
