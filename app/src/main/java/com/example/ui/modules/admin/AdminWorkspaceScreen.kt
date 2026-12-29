package com.example.ui.modules.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimAlertSeverity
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
    SHIFT_ALERTS("الوردية والتنبيهات", "admin_tab_shift_alerts")
}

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
    onOpenAlertTarget: (WorkspaceModule, String?) -> Unit = { module, _ -> onOpenModule(module) }
) {
    var selectedTabName by rememberSaveable { mutableStateOf(AdminTab.DASHBOARD.name) }
    val selectedTab = AdminTab.entries.firstOrNull { it.name == selectedTabName } ?: AdminTab.DASHBOARD
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val activeShift = remember(state.shifts, state.activeShiftId) {
        state.shifts.firstOrNull { it.id == state.activeShiftId }
    }

    BackHandler(enabled = selectedTab != AdminTab.DASHBOARD) {
        selectedTabName = AdminTab.DASHBOARD.name
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_01")
    ) {
        PharmaPageHeader(
            title = "صيدلية النخيل النموذجية",
            subtitle = "لوحة تشغيل حية مرتبطة مباشرةً بالعمليات الحالية • ${state.currentDateLabel}",
            icon = WorkspaceModule.ADMIN.icon,
            statusBadge = if (showShiftBadge) {
                {
                    BusinessStatusChip(
                        label = activeShift?.let { "${it.labelAr} • ${it.shiftCode}" } ?: "لا توجد وردية مفتوحة",
                        tone = if (activeShift != null) BusinessStatusTone.SUCCESS else BusinessStatusTone.WARNING
                    )
                }
            } else null,
            modifier = Modifier.testTag("admin_pinned_page_header")
        )

        PharmaTabStrip(
            tabs = AdminTab.entries.map { PharmaTabItem(id = it.name, label = it.labelAr, testTag = it.testTag) },
            selectedTabId = selectedTab.name,
            onSelectTab = { selectedTabName = it },
            modifier = Modifier.testTag("admin_pinned_tab_strip")
        )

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
            }
        }
    }
}

@Composable
private fun ProfileAndBranchesTab() {
    val profile = AdminReferenceData.pharmacyProfile
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = spacing.maxWorkspaceWidth)
            .testTag("admin_profile_panel"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StructuredFormSection(
                title = "ملف الصيدلية",
                subtitle = "بيانات مرجعية ثابتة للعرض — منفصلة عن العمليات التشغيلية الحية"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(profile.displayName, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                    BusinessStatusChip("بيانات مرجعية ثابتة", BusinessStatusTone.NEUTRAL)
                }
                ProfileDetailRow("نوع المنشأة", profile.tradeType)
                ProfileDetailRow("المدينة والسوق", profile.cityRegion)
                ProfileDetailRow("العملة الافتراضية", profile.currencyLabel)
                ProfileDetailRow("ساعات العمل", profile.operatingHours)
                ProfileDetailRow("الترخيص", profile.demoLicenseTag)
                ProfileDetailRow("نمط التشغيل", profile.operatingMode)
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إدارة الفروع (عرض تصوري ثابت)", style = MaterialTheme.typography.titleSmall)
                    BusinessStatusChip("${AdminReferenceData.branches.size} فروع", BusinessStatusTone.INFO)
                }
                PharmaDataTable(
                    items = AdminReferenceData.branches,
                    keyOf = { it.id },
                    columns = listOf(
                        PharmaTableColumn("الرمز", weight = 0.9f) { Text(it.code, style = PharmaNumericStyles.tableAmount) },
                        PharmaTableColumn("الفرع", weight = 1.6f) { Text(it.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold) },
                        PharmaTableColumn("المنطقة", weight = 1.1f) { Text(it.district, style = MaterialTheme.typography.bodySmall) },
                        PharmaTableColumn("نمط الوردية", weight = 1.1f) { Text(it.shiftPattern, style = MaterialTheme.typography.labelSmall) },
                        PharmaTableColumn("الحالة", weight = 1f, alignEnd = true) { branch ->
                            BusinessStatusChip(
                                branch.statusLabel,
                                if (branch.id == "br_01") BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                            )
                        }
                    ),
                    compactRowContent = { branch ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${branch.code} • ${branch.name}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("${branch.district} • ${branch.shiftPattern}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            }
                            BusinessStatusChip(branch.statusLabel, if (branch.id == "br_01") BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL)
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
                Text("فريق العمل الافتراضي", style = MaterialTheme.typography.titleSmall)
                PharmaDataTable(
                    items = AdminReferenceData.staffDirectory,
                    keyOf = { it.id },
                    columns = listOf(
                        PharmaTableColumn("الموظف", weight = 1.5f) { Text(it.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold) },
                        PharmaTableColumn("الدور", weight = 1f) { BusinessStatusChip(it.roleTitle, BusinessStatusTone.INFO) },
                        PharmaTableColumn("الفرع", weight = 0.8f) { Text(it.branchCode, style = PharmaNumericStyles.tableCell) },
                        PharmaTableColumn("نطاق الصلاحيات", weight = 1.8f) { Text(it.accessSummary, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        PharmaTableColumn("الحالة", weight = 0.8f, alignEnd = true) { staff ->
                            BusinessStatusChip(if (staff.isActiveDemo) "مناوب" else "مرجعي", if (staff.isActiveDemo) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL)
                        }
                    ),
                    compactRowContent = { staff ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(staff.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                BusinessStatusChip(staff.roleTitle, BusinessStatusTone.INFO)
                            }
                            Text(staff.accessSummary, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        }
                    }
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("مصفوفة الصلاحيات النموذجية (RBAC)", style = MaterialTheme.typography.titleSmall)
                PharmaDataTable(
                    items = AdminReferenceData.permissionMatrix,
                    keyOf = { it.moduleLabel },
                    columns = listOf(
                        PharmaTableColumn("الصلاحية / القسم", weight = 1.9f) { Text(it.moduleLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold) },
                        PharmaTableColumn("مالك", weight = 0.7f) { PermMark(it.owner) },
                        PharmaTableColumn("مدير", weight = 0.7f) { PermMark(it.manager) },
                        PharmaTableColumn("مبيعات", weight = 0.7f) { PermMark(it.pharmacist) },
                        PharmaTableColumn("مخزن", weight = 0.7f) { PermMark(it.storekeeper) },
                        PharmaTableColumn("محاسب", weight = 0.7f) { PermMark(it.accountant) }
                    ),
                    compactRowContent = { row ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(row.moduleLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiStripCell(
                    label = "الوردية الحالية (حية)",
                    value = activeShift?.shiftCode ?: "لا توجد",
                    supportingText = activeShift?.let { "${it.labelAr} • ${it.pharmacistName}" } ?: "مغلقة حالياً",
                    accentColor = if (activeShift != null) scheme.primary else extended.warning,
                    modifier = Modifier.weight(1f)
                )
                KpiStripCell(
                    label = "النقد المتوقع بالصندوق",
                    value = SimulationCalculators.formatIqd(expectedCash),
                    supportingText = "محسوب فورياً من حركات الوردية",
                    accentColor = scheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            StructuredFormSection(
                title = "الإجراءات الإدارية السريعة",
                subtitle = "انتقال مباشر للأقسام التشغيلية المرتبطة بالوردية"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onOpenModule(WorkspaceModule.INVENTORY) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("مراجعة المخزون", maxLines = 1) }
                    OutlinedButton(
                        onClick = { onOpenModule(WorkspaceModule.PURCHASING) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("إدارة المشتريات", maxLines = 1) }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("التنبيهات النشطة (${alerts.size})", style = MaterialTheme.typography.titleSmall)
                PharmaDataTable(
                    items = alerts,
                    keyOf = { it.id },
                    emptyTitle = "لا توجد تنبيهات نشطة",
                    emptyMessage = "تمت مراجعة جميع التنبيهات الحالية في المحاكاة.",
                    columns = listOf(
                        PharmaTableColumn("التنبيه", weight = 2f) { alert ->
                            Column {
                                Text(alert.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(alert.description, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        PharmaTableColumn("الأهمية", weight = 0.8f) { alert ->
                            BusinessStatusChip(
                                when (alert.severity) {
                                    SimAlertSeverity.CRITICAL -> "حرج"
                                    SimAlertSeverity.WARNING -> "تنبيه"
                                    SimAlertSeverity.INFO -> "معلومة"
                                },
                                when (alert.severity) {
                                    SimAlertSeverity.CRITICAL -> BusinessStatusTone.CRITICAL
                                    SimAlertSeverity.WARNING -> BusinessStatusTone.WARNING
                                    SimAlertSeverity.INFO -> BusinessStatusTone.INFO
                                }
                            )
                        },
                        PharmaTableColumn("إجراء", weight = 1.3f, alignEnd = true) { alert ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { onReviewAlert(alert.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("مراجعة") }
                                TextButton(onClick = { onOpenAlertTarget(WorkspaceModule.fromId(alert.relatedSectionId), alert.referenceId) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("فتح") }
                            }
                        }
                    ),
                    compactRowContent = { alert ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(alert.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(alert.description, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onReviewAlert(alert.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("تمت المراجعة") }
                                TextButton(onClick = { onOpenAlertTarget(WorkspaceModule.fromId(alert.relatedSectionId), alert.referenceId) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("فتح القسم") }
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
                    subtitle = "يمكنك استعادتها إلى القائمة النشطة"
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.reviewedAlertIds.toList(), key = { it }) { id ->
                            val alertTitle = allAlertsById[id]?.title ?: "تنبيه مراجع"
                            OutlinedButton(
                                onClick = { onUnreviewAlert(id) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("استعادة: $alertTitle", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.40f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.60f)
        )
    }
}

@Composable
private fun PermMark(allowed: Boolean) {
    val extended = PharmaTheme.extendedColors
    Box(
        modifier = Modifier
            .size(22.dp)
            .background(
                if (allowed) extended.successContainer else extended.subtleSurface,
                PharmaTheme.shapes.extraSmall
            ),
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
