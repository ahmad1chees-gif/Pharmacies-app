package com.example.ui.modules.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.SimulationPermissionGuard
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.engine.SimulationV7Handlers
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimAuditEntry
import com.example.simulation.model.SimAuditOutcome
import com.example.simulation.model.SimStaffMember
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaModalBottomSheet
import com.example.ui.components.PharmaSurfaceDefaults
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection
import com.example.ui.components.TableToolbar

/**
 * Slim session indicator bar displaying the active in-memory demo user and role switcher trigger.
 */
@Composable
fun ActiveDemoSessionBar(
    activeMember: SimStaffMember?,
    onSwitchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = PharmaTheme.shapes.small,
        color = extended.subtleSurface.copy(alpha = 0.72f),
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.PersonOutline,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeMember?.fullName ?: "د. أحمد سالم (افتراضي)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${activeMember?.roleTitle ?: "مالك الصيدلية"} • محاكاة محلية للجلسة",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onSwitchClick,
                shape = PharmaTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_switch_user_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapHoriz,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("تبديل", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

/**
 * Interactive Demo User Switcher & role permissions preview sheet.
 * Explicitly disclaims that it is an in-memory role simulation (not real authentication).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DemoSessionSheet(
    state: SimulationState,
    onDismiss: () -> Unit,
    onConfirmSwitch: (staffId: String, demoPin: String) -> SimActionResult
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    var selectedStaffId by rememberSaveable(state.activeDemoUserId) {
        mutableStateOf(state.activeDemoUserId)
    }
    var demoPin by rememberSaveable { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedStaff = remember(state.staffMembers, selectedStaffId) {
        state.staffMembers.firstOrNull { it.id == selectedStaffId } ?: state.staffMembers.firstOrNull()
    }
    val rolePermissions = remember(selectedStaff?.roleTitle) {
        permissionsForRoleTitle(selectedStaff?.roleTitle.orEmpty())
    }

    PharmaModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("admin_demo_session_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "تبديل المستخدم التجريبي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            PharmaInlineBanner(
                message = "تبديل المستخدم يغيّر الفاعل والصلاحيات الفعلية داخل محرك المحاكاة فوراً (Deny by Default). المصادقة والحسابات تبقى محلية في الذاكرة فقط.",
                tone = BusinessStatusTone.WARNING
            )

            Text(
                text = "اختر المستخدم النشط في الجلسة:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.staffMembers.forEach { member ->
                    val selected = member.id == selectedStaffId
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedStaffId = member.id
                            errorMsg = null
                        },
                        label = {
                            Text(
                                text = "${member.fullName.substringBefore(" (")} • ${member.roleTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scheme.primaryContainer,
                            selectedLabelColor = scheme.primary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_demo_user_${member.id}")
                    )
                }
            }

            if (selectedStaff != null) {
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.infoContainer.copy(alpha = 0.4f),
                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.info.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "الصلاحيات الفعلية المطبّقة في المحرك لدور: ${selectedStaff.roleTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = extended.onInfoContainer
                        )
                        Text(
                            text = selectedStaff.accessSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rolePermissions.forEach { (label, allowed) ->
                                BusinessStatusChip(
                                    label = label,
                                    tone = if (allowed) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = demoPin,
                onValueChange = {
                    demoPin = it.filter(Char::isDigit).take(6)
                    errorMsg = null
                },
                label = { Text("رمز PIN التجريبي (مطلوب)") },
                supportingText = {
                    Text("رمز تجريبي محلي لتبديل الجلسة فقط — ليس مصادقة إنتاجية أو حماية حسابات حقيقية.")
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_demo_pin_input")
            )

            if (errorMsg != null) {
                PharmaInlineBanner(
                    message = errorMsg.orEmpty(),
                    tone = BusinessStatusTone.CRITICAL,
                    onDismiss = { errorMsg = null }
                )
            }

            Button(
                onClick = {
                    val res = onConfirmSwitch(selectedStaffId, demoPin)
                    when (res) {
                        is SimActionResult.Accepted -> onDismiss()
                        is SimActionResult.Rejected -> errorMsg = res.reasonAr
                    }
                },
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_demo_switch_confirm")
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تفعيل الجلسة التجريبية", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Audit Log tab reading real in-memory [SimulationState.auditEntries].
 */
@Composable
fun AuditLogTabContent(state: SimulationState) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("ALL") }

    val categories = remember(state.auditEntries) {
        listOf("ALL" to "الكل") + state.auditEntries.map { it.categoryAr }.distinct().map { it to it }
    }
    val filtered = remember(state.auditEntries, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        state.auditEntries.filter { entry ->
            val matchCat = selectedCategory == "ALL" || entry.categoryAr == selectedCategory
            val matchQuery = q.isEmpty() ||
                entry.titleAr.lowercase().contains(q) ||
                entry.detailAr.lowercase().contains(q) ||
                entry.actorName.lowercase().contains(q) ||
                entry.actorRole.lowercase().contains(q) ||
                entry.referenceId.orEmpty().lowercase().contains(q)
            matchCat && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = spacing.maxWorkspaceWidth)
            .testTag("admin_audit_panel"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PharmaInlineBanner(
                message = "سجل التدقيق يسجل العمليات الفعلية داخل هذه الجلسة فقط في الذاكرة المحلية ويُصفّر عند إعادة ضبط المحاكاة أو إغلاق التطبيق.",
                tone = BusinessStatusTone.INFO
            )
        }
        item {
            Surface(
                shape = PharmaTheme.shapes.medium,
                color = extended.cardSurface,
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider)
            ) {
                TableToolbar(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    searchPlaceholder = "بحث في سجل التدقيق أو اسم المستخدم...",
                    resultCountText = "${filtered.size} حدث",
                    filterOptions = categories,
                    selectedFilterKey = selectedCategory,
                    onSelectFilter = { selectedCategory = it },
                    searchTag = "admin_audit_search"
                )
            }
        }
        item {
            PharmaDataTable(
                items = filtered,
                keyOf = { it.id },
                emptyTitle = "لا توجد أحداث تدقيق بعد",
                emptyMessage = "نفّذ أي عملية بيع أو جرد أو تبديل مستخدم أو توريد لتظهر هنا تلقائياً.",
                columns = listOf(
                    PharmaTableColumn("المستخدم", weight = 1.15f) { entry ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                entry.actorName.substringBefore(" ("),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(entry.actorRole, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                        }
                    },
                    PharmaTableColumn("القسم والنتيجة", weight = 1.05f) { entry ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BusinessStatusChip(entry.categoryAr, auditCategoryTone(entry))
                            if (entry.outcome != SimAuditOutcome.ALLOWED) {
                                BusinessStatusChip(entry.outcome.labelAr, auditOutcomeTone(entry.outcome))
                            }
                        }
                    },
                    PharmaTableColumn("العملية والتفاصيل", weight = 2.0f) { entry ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(entry.titleAr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(entry.detailAr, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    PharmaTableColumn("المرجع والوقت", weight = 0.85f, alignEnd = true) { entry ->
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(formatAuditReference(state, entry), style = PharmaNumericStyles.tableCell, maxLines = 1)
                            if (entry.timestampLabel.isNotBlank()) {
                                Text(entry.timestampLabel, style = PharmaNumericStyles.badge, color = scheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                ),
                compactRowContent = { entry -> AuditEntryCompactRow(state, entry) }
            )
        }
    }
}

private fun formatAuditReference(state: SimulationState, entry: SimAuditEntry): String {
    val raw = entry.referenceId ?: return "#${entry.sequence}"
    state.shifts.firstOrNull { it.id == raw }?.let { return it.shiftCode }
    state.purchaseOrders.firstOrNull { it.id == raw }?.let { return it.poNumber }
    state.invoices.firstOrNull { it.id == raw }?.let { return it.invoiceNumber }
    state.saleReturns.firstOrNull { it.id == raw }?.let { return it.returnNumber }
    state.prescriptions.firstOrNull { it.id == raw }?.let { return it.rxNumber }
    state.batches.firstOrNull { it.id == raw }?.let { return it.batchNumber }
    state.suppliers.firstOrNull { it.id == raw }?.let { return it.name }
    state.staffMembers.firstOrNull { it.id == raw }?.let { return it.code }
    return raw
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuditEntryCompactRow(state: SimulationState, entry: SimAuditEntry) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .testTag("admin_audit_row_${entry.id}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = entry.titleAr,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            BusinessStatusChip(
                label = if (entry.outcome == SimAuditOutcome.ALLOWED) entry.categoryAr else entry.outcome.labelAr,
                tone = if (entry.outcome == SimAuditOutcome.ALLOWED) auditCategoryTone(entry) else auditOutcomeTone(entry.outcome)
            )
        }
        Text(
            text = entry.detailAr,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "${entry.actorName.substringBefore(" (")} (${entry.actorRole})",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.primary
            )
            if (entry.timestampLabel.isNotBlank()) {
                Text(text = "• ${entry.timestampLabel}", style = PharmaNumericStyles.badge, color = scheme.onSurfaceVariant)
            }
            entry.referenceId?.let {
                Text(text = "• ${formatAuditReference(state, entry)}", style = PharmaNumericStyles.badge, color = scheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Honest Offline-First status, backup/sync readiness disclosure, and read-only session snapshot.
 */
@Composable
fun SyncAndBackupTabContent(
    state: SimulationState,
    onRequestResetDemo: () -> Unit
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    var showSnapshotPreview by rememberSaveable { mutableStateOf(false) }
    val invariantsViolations = remember(state) { SimulationSelectors.verifyInvariants(state) }
    val deniedAuditCount = remember(state.auditEntries) {
        state.auditEntries.count { it.outcome != SimAuditOutcome.ALLOWED }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = spacing.maxWorkspaceWidth)
            .testTag("admin_sync_backup_panel"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PharmaInlineBanner(
                message = "التخزين الحالي داخل الذاكرة المؤقتة فقط (Offline-First) — ربط قاعدة بيانات Room المحلية الدائمة والنسخ الاحتياطي JSON مجدولان في المرحلة O6.",
                tone = BusinessStatusTone.WARNING
            )
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = if (maxWidth >= 600.dp) 3 else 1
                val cells: List<@Composable (Modifier) -> Unit> = listOf(
                    { m ->
                        KpiStripCell(
                            label = "وضع التخزين الحالي",
                            value = "في الذاكرة فقط",
                            supportingText = "ربط Room الدائم مجدول في O6",
                            accentColor = scheme.primary,
                            icon = Icons.Outlined.Storage,
                            modifier = m
                        )
                    },
                    { m ->
                        KpiStripCell(
                            label = "حالة التحقق من الاتساق",
                            value = if (invariantsViolations.isEmpty()) "سليم (0 أخطاء)" else "${invariantsViolations.size} مخالفة",
                            supportingText = "فحص مباشر لقواعد المحرك",
                            accentColor = if (invariantsViolations.isEmpty()) scheme.primary else scheme.error,
                            icon = Icons.Outlined.Security,
                            modifier = m.testTag("admin_verification_status_cell")
                        )
                    },
                    { m ->
                        KpiStripCell(
                            label = "النسخ الاحتياطي والمزامنة",
                            value = "JSON في O6",
                            supportingText = "المزامنة السحابية غير مفعّلة",
                            accentColor = extended.warning,
                            icon = Icons.Outlined.CloudOff,
                            modifier = m
                        )
                    }
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cells.chunked(cols).forEach { rowCells ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowCells.forEach { cell -> cell(Modifier.weight(1f).fillMaxHeight()) }
                            repeat(cols - rowCells.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        if (invariantsViolations.isNotEmpty()) {
            item {
                StructuredFormSection(
                    title = "ملاحظات التحقق من الاتساق",
                    subtitle = "يرجى مراجعة هذه البنود قبل اعتماد البيانات"
                ) {
                    invariantsViolations.forEach { violation ->
                        Text(
                            text = "• $violation",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.error
                        )
                    }
                }
            }
        }

        item {
            StructuredFormSection(
                title = "حجم الجلسة وحالة التحقق الحالية",
                subtitle = "أرقام فعلية مشتقة مباشرةً من حالة المحاكاة النشطة"
            ) {
                SnapshotStatRow("الأصناف الدوائية", "${state.medicines.size} صنف")
                HorizontalDivider(color = extended.divider.copy(alpha = 0.55f))
                SnapshotStatRow("الدفعات المخزنية", "${state.batches.size} دفعة")
                HorizontalDivider(color = extended.divider.copy(alpha = 0.55f))
                SnapshotStatRow("فواتير البيع والمرتجعات", "${state.invoices.size} فاتورة • ${state.saleReturns.size} مرتجع")
                HorizontalDivider(color = extended.divider.copy(alpha = 0.55f))
                SnapshotStatRow("الموردون وطلبات الشراء", "${state.suppliers.size} مورد • ${state.purchaseOrders.size} طلب")
                HorizontalDivider(color = extended.divider.copy(alpha = 0.55f))
                SnapshotStatRow("الوصفات الطبية", "${state.prescriptions.size} وصفة")
                HorizontalDivider(color = extended.divider.copy(alpha = 0.55f))
                SnapshotStatRow("أحداث سجل التدقيق", "${state.auditEntries.size} حدث (${deniedAuditCount} مرفوض)")
                HorizontalDivider(color = extended.divider.copy(alpha = 0.55f))
                SnapshotStatRow(
                    "نتيجة فحص الاتساق",
                    if (invariantsViolations.isEmpty()) "متطابق بالكامل" else "${invariantsViolations.size} ملاحظة"
                )

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showSnapshotPreview = true },
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_snapshot_preview_button")
                    ) {
                        Icon(Icons.Outlined.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("معاينة ملخص النسخة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onRequestResetDemo,
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_reset_demo_button")
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تصفير", maxLines = 1)
                    }
                }
            }
        }
    }

    if (showSnapshotPreview) {
        val (actorName, actorRole) = SimulationV7Handlers.activeActor(state)
        AlertDialog(
            onDismissRequest = { showSnapshotPreview = false },
            shape = PharmaSurfaceDefaults.dialogShape,
            containerColor = PharmaSurfaceDefaults.dialogContainerColor,
            tonalElevation = PharmaSurfaceDefaults.dialogTonalElevation,
            title = {
                Text("معاينة ملخص النسخة وحالة التحقق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("admin_snapshot_preview_dialog")
                ) {
                    Text(
                        text = "ملخص فوري للقراءة فقط للبيانات الحالية في الذاكرة — التصدير والاستعادة عبر JSON وربط Room مجدولان في O6.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = extended.divider)
                    SnapshotStatRow("المستخدم النشط", "$actorName ($actorRole)")
                    SnapshotStatRow("التاريخ التشغيلي", state.currentDateLabel)
                    SnapshotStatRow("حركات المخزون", "${state.stockMovements.size} حركة")
                    SnapshotStatRow("القيود المالية", "${state.financialEntries.size} قيد")
                    SnapshotStatRow("أحداث التدقيق", "${state.auditEntries.size} حدث (${deniedAuditCount} مرفوض)")
                    SnapshotStatRow(
                        "حالة التحقق من الاتساق",
                        if (invariantsViolations.isEmpty()) "سليم (0 أخطاء)" else "${invariantsViolations.size} مخالفة"
                    )
                    SnapshotStatRow("النسخ الاحتياطي الدائم", "غير مفعّل بعد (مجدول في O6)")
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSnapshotPreview = false },
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun SnapshotStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = PharmaNumericStyles.tableCell,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun auditCategoryTone(entry: SimAuditEntry): BusinessStatusTone = when {
    entry.outcome == SimAuditOutcome.DENIED || entry.categoryAr.contains("الأمن") -> BusinessStatusTone.CRITICAL
    entry.outcome == SimAuditOutcome.FAILED -> BusinessStatusTone.WARNING
    entry.categoryAr.contains("مرتجع") || entry.categoryAr.contains("جرد") -> BusinessStatusTone.WARNING
    entry.categoryAr.contains("دخول") || entry.categoryAr.contains("أدوار") -> BusinessStatusTone.INFO
    entry.categoryAr.contains("بيع") || entry.categoryAr.contains("مشتريات") -> BusinessStatusTone.SUCCESS
    else -> BusinessStatusTone.NEUTRAL
}

private fun auditOutcomeTone(outcome: SimAuditOutcome): BusinessStatusTone = when (outcome) {
    SimAuditOutcome.ALLOWED -> BusinessStatusTone.SUCCESS
    SimAuditOutcome.DENIED -> BusinessStatusTone.CRITICAL
    SimAuditOutcome.FAILED -> BusinessStatusTone.WARNING
}

private fun permissionsForRoleTitle(roleTitle: String): List<Pair<String, Boolean>> =
    SimulationPermissionGuard.permissionsForRoleTitle(roleTitle)
