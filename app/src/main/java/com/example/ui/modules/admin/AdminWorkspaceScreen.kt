package com.example.ui.modules.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
    modifier: Modifier = Modifier
) {
    var selectedTabName by rememberSaveable { mutableStateOf(AdminTab.DASHBOARD.name) }
    val selectedTab = AdminTab.entries.firstOrNull { it.name == selectedTabName } ?: AdminTab.DASHBOARD
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_01")
    ) {
        // Sub-navigation strip
        Surface(color = extended.cardSurface, tonalElevation = 0.dp) {
            Column {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AdminTab.entries, key = { it.name }) { tab ->
                        FilterChip(
                            selected = tab == selectedTab,
                            onClick = { selectedTabName = tab.name },
                            label = { Text(tab.labelAr, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = extended.successContainer,
                                selectedLabelColor = scheme.primary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(tab.testTag)
                        )
                    }
                }
                HorizontalDivider(color = extended.divider)
            }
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
                    onRequestResetDemo = onRequestResetDemo
                )
                AdminTab.PROFILE_BRANCHES -> ProfileAndBranchesTab()
                AdminTab.ROLES -> RolesAndPermissionsTab()
                AdminTab.SHIFT_ALERTS -> ShiftAndAlertsTab(
                    state = state,
                    onReviewAlert = onReviewAlert,
                    onUnreviewAlert = onUnreviewAlert,
                    onOpenModule = onOpenModule,
                    onRequestResetDemo = onRequestResetDemo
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
                subtitle = "بيانات مرجعية ثابتة للعرض — منفصلة عن حالة SimulationStore التشغيلية"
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
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = extended.warningContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, extended.warning.copy(alpha = 0.35f)),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "تنويه: جدول المستخدمين ومصفوفة الصلاحيات أدناه للعرض التصوري فقط (Static Reference) — لا يوجد نظام مصادقة أو حسابات إنتاجية في هذه المحاكاة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.onWarningContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
    onRequestResetDemo: () -> Unit
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    val activeShift = remember(state) { state.shifts.firstOrNull { it.id == state.activeShiftId } }
    val expectedCash = remember(state, activeShift) {
        activeShift?.let { SimulationSelectors.shiftExpectedCashIqd(state, it.id) } ?: 0
    }
    val alerts = remember(state) { SimulationSelectors.activeAlerts(state) }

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
                    supportingText = "مشتق من SimulationSelectors",
                    accentColor = scheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            StructuredFormSection(
                title = "الإجراءات الإدارية السريعة",
                subtitle = "عمليات حقيقية تؤثر على SimulationStore"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onOpenModule(WorkspaceModule.INVENTORY) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("مراجعة المخزون") }
                    OutlinedButton(
                        onClick = { onOpenModule(WorkspaceModule.PURCHASING) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("إدارة المشتريات") }
                    OutlinedButton(
                        onClick = onRequestResetDemo,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.critical),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("إعادة ضبط المحاكاة")
                    }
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
                                TextButton(onClick = { onOpenModule(WorkspaceModule.fromId(alert.relatedSectionId)) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("فتح") }
                            }
                        }
                    ),
                    compactRowContent = { alert ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(alert.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(alert.description, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onReviewAlert(alert.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("تمت المراجعة") }
                                TextButton(onClick = { onOpenModule(WorkspaceModule.fromId(alert.relatedSectionId)) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("فتح القسم") }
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
                            OutlinedButton(
                                onClick = { onUnreviewAlert(id) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("استعادة $id", maxLines = 1)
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
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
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
                RoundedCornerShape(6.dp)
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
