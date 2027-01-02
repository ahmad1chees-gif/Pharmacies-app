package com.example.ui.shellv2

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.engine.SimPermissionMatrixEntry
import com.example.simulation.engine.SimulationPermissionGuard
import com.example.simulation.model.SimAuditOutcome
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection
import com.example.ui.modules.admin.AdminReferenceData
import com.example.ui.modules.admin.AuditLogTabContent
import com.example.ui.modules.admin.SyncAndBackupTabContent

/**
 * Unified environment control sheet for PharmacyShellV2.
 * Preserves demo_control_sheet testTag and honest in-memory boundaries while offering
 * instant development rollback to the legacy WorkspaceShell.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShellV2ControlSheet(
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    motionPreference: MotionPreference,
    onSelectMotionPreference: (MotionPreference) -> Unit,
    shellUiState: PharmacyShellUiState,
    onOpenSessionSwitcher: () -> Unit,
    onRequestResetDemo: () -> Unit,
    onSwitchToLegacyShell: (() -> Unit)?,
    onSwitchSystem: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = PharmaTheme.shapes.extraLarge,
        containerColor = extended.elevatedSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("demo_control_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "بيئة تجريبية • استكشف النظام",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "محاكاة محلية في الذاكرة • Offline-First • بلا مصادقة أو مزامنة سحابية",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            Surface(
                shape = PharmaTheme.shapes.small,
                color = extended.cardSurface,
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "المستخدم النشط: ${shellUiState.activeActorName}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${shellUiState.activeActorRole} • أحداث التدقيق: ${shellUiState.auditCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenSessionSwitcher()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تبديل")
                    }
                }
            }

            Text("المظهر", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val options = listOf(
                    Triple(ThemePreference.SYSTEM, "تلقائي", Icons.Outlined.BrightnessAuto),
                    Triple(ThemePreference.LIGHT, "فاتح", Icons.Outlined.LightMode),
                    Triple(ThemePreference.DARK, "داكن", Icons.Outlined.DarkMode)
                )
                options.forEach { (pref, label, icon) ->
                    FilterChip(
                        selected = themePreference == pref,
                        onClick = { onSelectTheme(pref) },
                        label = { Text(label) },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("v2_theme_${pref.name.lowercase()}")
                    )
                }
            }

            Text("الحركة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = motionPreference == MotionPreference.AUTO,
                    onClick = { onSelectMotionPreference(MotionPreference.AUTO) },
                    label = { Text("تلقائي") },
                    leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = motionPreference == MotionPreference.REDUCED,
                    onClick = { onSelectMotionPreference(MotionPreference.REDUCED) },
                    label = { Text("حركة مخففة") },
                    leadingIcon = { Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            HorizontalDivider(color = extended.divider)

            if (onSwitchToLegacyShell != null) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSwitchToLegacyShell()
                    },
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("v2_switch_to_legacy_shell")
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("العودة إلى الهيكل السابق (للمراجعة والمقارنة)")
                }
            }

            if (onSwitchSystem != null) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSwitchSystem()
                    },
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("control_sheet_switch_system_button")
                ) {
                    Text("تبديل النظام (البوابة)")
                }
            }

            Button(
                onClick = {
                    onDismiss()
                    onRequestResetDemo()
                },
                colors = ButtonDefaults.buttonColors(containerColor = scheme.error),
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("v2_reset_demo_button")
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إعادة ضبط بيانات العرض")
            }
        }
    }
}

/**
 * Compact live health & pending queue strip rendered above DigitalOffice inside Operations Center.
 */
@Composable
fun ShellV2OperationsBanner(
    shellUiState: PharmacyShellUiState,
    onOpenInventory: () -> Unit,
    onOpenPurchasing: () -> Unit,
    onOpenPrescriptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = if (shellUiState.isDataConsistent) extended.successContainer.copy(alpha = 0.7f) else extended.criticalContainer,
        border = BorderStroke(
            PharmaTheme.elevation.hairlineWidth,
            if (shellUiState.isDataConsistent) scheme.primary.copy(alpha = 0.25f) else scheme.error.copy(alpha = 0.35f)
        ),
        shape = PharmaTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("v2_operations_status_banner")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = if (shellUiState.isDataConsistent) scheme.primary else scheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (shellUiState.isDataConsistent) {
                            "مركز العمليات: جميع قواعد الاتساق متحققة (${shellUiState.auditCount} حدث جلسة)"
                        } else {
                            "تنبيه اتساق: ${shellUiState.invariantsViolations.size} ملاحظة تتطلب المراجعة"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (shellUiState.isDataConsistent) extended.onSuccessContainer else extended.onCriticalContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BusinessStatusChip(
                    label = "طلبات داخلية مفتوحة: ${shellUiState.openPurchaseOrdersCount}",
                    tone = BusinessStatusTone.INFO,
                    modifier = Modifier.testTag("v2_ops_open_po_chip")
                )
                BusinessStatusChip(
                    label = "وصفات قيد الإجراء: ${shellUiState.pendingPrescriptionsCount}",
                    tone = BusinessStatusTone.WARNING,
                    modifier = Modifier.testTag("v2_ops_pending_rx_chip")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onOpenPurchasing, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("المشتريات", maxLines = 1)
                }
                OutlinedButton(onClick = onOpenInventory, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("المخزون", maxLines = 1)
                }
                OutlinedButton(onClick = onOpenPrescriptions, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("الوصفات", maxLines = 1)
                }
            }
        }
    }
}

/**
 * Dedicated Audit Log destination inside Track 1 reusing the existing AuditLogTabContent.
 */
@Composable
fun ShellV2AuditDestination(
    state: SimulationState,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 1040.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("v2_audit_destination")
    ) {
        PharmaPageHeader(
            title = "سجل التدقيق",
            subtitle = "توثيق زمني لكل إجراء داخل الجلسة الحالية مع الفاعل والدور والمرجع البشري",
            icon = Icons.Outlined.History
        )
        PharmaInlineBanner(
            message = "سجل جلسة داخل الذاكرة فقط — غير محصّن ضد التلاعب أو محفوظ سحابياً، ويُعاد ضبطه عند إغلاق التطبيق أو إعادة ضبط العرض.",
            tone = BusinessStatusTone.INFO
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AuditLogTabContent(state = state)
        }
    }
}

private enum class IdentityDestinationTab(val labelAr: String, val tag: String) {
    PROFILE("الهوية والفروع", "v2_identity_tab_profile"),
    PERMISSIONS("مصفوفة الصلاحيات", "v2_identity_tab_permissions"),
    SNAPSHOT("حالة النسخة والتحقق", "v2_identity_tab_snapshot")
}

/**
 * Dedicated Identity, Branches, live RBAC Permission Matrix, and Snapshot/Verification destination
 * inside Track 4. Uses the exact engine-enforced [SimulationPermissionGuard] matrix as its single
 * source of truth and reuses [SyncAndBackupTabContent] without nested LazyColumns.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShellV2IdentityDestination(
    shellUiState: PharmacyShellUiState,
    onOpenSessionSwitcher: () -> Unit,
    onRequestResetDemo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val profile = AdminReferenceData.pharmacyProfile
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val state = shellUiState.simulationState
    var selectedTab by rememberSaveable { mutableStateOf(IdentityDestinationTab.PROFILE) }
    val matrixRows = remember { SimulationPermissionGuard.matrixRows() }
    val activeRole = remember(state.activeDemoUserId, state.staffMembers) {
        SimulationPermissionGuard.resolveActiveRole(state)
    }
    val deniedAuditCount = remember(state.auditEntries) {
        state.auditEntries.count { it.outcome != SimAuditOutcome.ALLOWED }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 1040.dp)
            .testTag("v2_identity_destination")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PharmaPageHeader(
                title = "الهوية والمستخدمون والصلاحيات",
                subtitle = "ملف الصيدلية النموذجية، مصفوفة الصلاحيات الفعلية، وملخص النسخة والتحقق",
                icon = Icons.Outlined.VerifiedUser
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(IdentityDestinationTab.entries) { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.labelAr, maxLines = 1) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(tab.tag)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (selectedTab) {
                IdentityDestinationTab.PROFILE -> LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        PharmaInlineBanner(
                            message = "الصلاحيات مفعّلة فعلياً داخل محرك المحاكاة وفق مبدأ الرفض الافتراضي (Deny by Default). تبديل المستخدم يغيّر الهوية والصلاحيات في الجلسة الحالية، وتبقى الحسابات محلية في الذاكرة فقط.",
                            tone = BusinessStatusTone.INFO
                        )
                    }
                    item {
                        StructuredFormSection(
                            title = profile.displayName,
                            subtitle = "${profile.cityRegion} • ${profile.currencyLabel}"
                        ) {
                            Text("النمط: ${profile.tradeType}", style = MaterialTheme.typography.bodySmall)
                            Text("أوقات الدوام: ${profile.operatingHours}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            Text("الوضع التشغيلي: ${profile.operatingMode}", style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BusinessStatusChip(
                                    label = "الدور الفعلي: ${activeRole?.labelAr ?: "غير مصنف"}",
                                    tone = if (activeRole != null) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                                )
                                BusinessStatusChip(
                                    label = if (shellUiState.isDataConsistent) "التحقق: سليم" else "التحقق: ${shellUiState.invariantsViolations.size} ملاحظة",
                                    tone = if (shellUiState.isDataConsistent) BusinessStatusTone.INFO else BusinessStatusTone.CRITICAL
                                )
                                if (deniedAuditCount > 0) {
                                    BusinessStatusChip(
                                        label = "محاولات مرفوضة: $deniedAuditCount",
                                        tone = BusinessStatusTone.WARNING
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onOpenSessionSwitcher,
                                shape = PharmaTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("v2_identity_switch_user_button")
                            ) {
                                Icon(Icons.Outlined.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("المستخدم النشط: ${shellUiState.activeActorName} — تبديل الجلسة")
                            }
                        }
                    }
                    item {
                        StructuredFormSection(
                            title = "الفروع المرجعية (${AdminReferenceData.branches.size})",
                            subtitle = "بيانات تعريفية غير متصلة شبكياً"
                        ) {
                            AdminReferenceData.branches.forEach { branch ->
                                Surface(
                                    color = extended.cardSurface,
                                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                                    shape = PharmaTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(branch.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                            Text("${branch.district} • ${branch.shiftPattern}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                        }
                                        BusinessStatusChip(label = branch.statusLabel, tone = BusinessStatusTone.NEUTRAL)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        StructuredFormSection(
                            title = "دليل الموظفين في الجلسة (${state.staffMembers.size})",
                            subtitle = "يُستخدم لتبديل المستخدم النشط وتطبيق صلاحياته الفعلية"
                        ) {
                            state.staffMembers.forEach { staff ->
                                val isActive = staff.id == state.activeDemoUserId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(staff.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text("${staff.roleTitle} — ${staff.accessSummary}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    }
                                    if (isActive) {
                                        BusinessStatusChip(label = "نشط", tone = BusinessStatusTone.SUCCESS)
                                    }
                                }
                            }
                        }
                    }
                }

                IdentityDestinationTab.PERMISSIONS -> LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("admin_roles_panel")
                ) {
                    item {
                        PharmaInlineBanner(
                            message = "مصفوفة الصلاحيات التالية متصلة مباشرةً بحارس المحرك (SimulationPermissionGuard) — أي محاولة تنفيذ أمر دون صلاحية صريحة تُرفض وتُسجل في سجل التدقيق.",
                            tone = BusinessStatusTone.INFO
                        )
                    }
                    item {
                        StructuredFormSection(
                            title = "صلاحيات الجلسة النشطة الآن",
                            subtitle = "${shellUiState.activeActorName} • الدور: ${activeRole?.labelAr ?: "غير مصنف (مرفوض افتراضياً)"}"
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                matrixRows.forEach { row ->
                                    val allowed = row.permission.isAllowedFor(activeRole)
                                    BusinessStatusChip(
                                        label = row.labelAr,
                                        tone = if (allowed) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = onOpenSessionSwitcher,
                                shape = PharmaTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تبديل المستخدم لاختبار صلاحيات دور آخر")
                            }
                        }
                    }
                    item {
                        PharmaDataTable(
                            items = matrixRows,
                            keyOf = { it.permission.name },
                            columns = listOf(
                                PharmaTableColumn("الصلاحية / العملية", weight = 2.0f) { row ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = row.labelAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = row.scopeNoteAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                PharmaTableColumn("مالك", weight = 0.65f) { MatrixMark(it.owner) },
                                PharmaTableColumn("مدير", weight = 0.65f) { MatrixMark(it.manager) },
                                PharmaTableColumn("مبيعات", weight = 0.65f) { MatrixMark(it.salesPharmacist) },
                                PharmaTableColumn("مخزن", weight = 0.65f) { MatrixMark(it.storekeeper) },
                                PharmaTableColumn("محاسب", weight = 0.65f) { MatrixMark(it.accountant) }
                            ),
                            compactRowContent = { row -> MatrixCompactRow(row) },
                            modifier = Modifier.testTag("v2_identity_permissions_matrix")
                        )
                    }
                }

                IdentityDestinationTab.SNAPSHOT -> SyncAndBackupTabContent(
                    state = state,
                    onRequestResetDemo = onRequestResetDemo
                )
            }
        }
    }
}

@Composable
private fun MatrixMark(allowed: Boolean) {
    Icon(
        imageVector = if (allowed) Icons.Filled.Check else Icons.Filled.Close,
        contentDescription = if (allowed) "مسموح" else "ممنوع",
        tint = if (allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.size(16.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatrixCompactRow(row: SimPermissionMatrixEntry) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = row.labelAr,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = row.scopeNoteAr,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (row.owner) BusinessStatusChip("مالك", BusinessStatusTone.SUCCESS)
            if (row.manager) BusinessStatusChip("مدير", BusinessStatusTone.INFO)
            if (row.salesPharmacist) BusinessStatusChip("مبيعات", BusinessStatusTone.NEUTRAL)
            if (row.storekeeper) BusinessStatusChip("مخزن", BusinessStatusTone.WARNING)
            if (row.accountant) BusinessStatusChip("محاسب", BusinessStatusTone.INFO)
        }
    }
}
