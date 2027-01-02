package com.example.ui.modules.staffshifts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimShiftStatus
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ContextualOriginBar
import com.example.ui.components.KpiStripCell
import com.example.ui.components.MasterDetailPane
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaResponsiveKpiGrid
import com.example.ui.components.PharmaTabItem
import com.example.ui.components.PharmaTabStrip
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection
import com.example.ui.modules.admin.AdminReferenceData
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest

private enum class ShiftTab(val labelAr: String, val testTag: String) {
    ACTIVE("الوردية النشطة والصندوق", "shift_tab_active"),
    HISTORY("سجل الورديات", "shift_tab_history"),
    STAFF("دليل الموظفين والأدوار", "shift_tab_staff")
}

/**
 * Operational Module 08 (Staff & Shift Operations) for Phase R4.
 *
 * Includes:
 * - Active shift & expected cash box derived from [SimulationStore].
 * - Blind cash count close flow (hides expected balance during counting, computes variance on submit).
 * - Open shift flow, closing report preview, virtual staff directory, and reference RBAC matrix.
 * - Zero real attendance tracking, authentication, or payroll.
 */
@Composable
fun StaffShiftsWorkspaceScreen(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    modifier: Modifier = Modifier,
    navRequest: WorkspaceNavRequest? = null,
    onConsumeNavRequest: (Long) -> Unit = {},
    onReturnToModule: (WorkspaceModule) -> Unit = {}
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var selectedTabName by rememberSaveable { mutableStateOf(ShiftTab.ACTIVE.name) }
    val selectedTab = ShiftTab.entries.firstOrNull { it.name == selectedTabName } ?: ShiftTab.ACTIVE

    var showOpenDialog by rememberSaveable { mutableStateOf(false) }
    var showBlindCloseDialog by rememberSaveable { mutableStateOf(false) }
    var cashMovementMode by rememberSaveable { mutableStateOf<String?>(null) } // "IN" or "DROP"
    var reportShiftId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedStaffId by rememberSaveable { mutableStateOf<String?>(null) }
    var originModuleId by rememberSaveable { mutableStateOf<String?>(null) }

    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(navRequest?.requestId) {
        if (navRequest != null) {
            originModuleId = navRequest.sourceModule?.id
            if (navRequest.entityType == WorkspaceEntityType.SHIFT) {
                val targetId = navRequest.entityId
                val shift = targetId?.let { id -> state.shifts.firstOrNull { it.id == id } }
                when {
                    shift == null -> {
                        feedbackMessage = "تقرير الوردية المطلوب غير موجود حالياً."
                        feedbackIsError = true
                    }
                    shift.id == state.activeShiftId -> {
                        selectedTabName = ShiftTab.ACTIVE.name
                        if (feedbackIsError) {
                            feedbackMessage = null
                            feedbackIsError = false
                        }
                    }
                    else -> {
                        selectedTabName = ShiftTab.HISTORY.name
                        reportShiftId = shift.id
                        if (feedbackIsError) {
                            feedbackMessage = null
                            feedbackIsError = false
                        }
                    }
                }
            }
            onConsumeNavRequest(navRequest.requestId)
        }
    }

    val originModule = remember(originModuleId) {
        originModuleId?.let { WorkspaceModule.fromId(it) }
    }

    val noOverlayOpen = !showOpenDialog && !showBlindCloseDialog && cashMovementMode == null && reportShiftId == null
    BackHandler(enabled = selectedTab == ShiftTab.STAFF && selectedStaffId != null && noOverlayOpen) {
        selectedStaffId = null
    }
    BackHandler(
        enabled = selectedTab != ShiftTab.ACTIVE &&
            !(selectedTab == ShiftTab.STAFF && selectedStaffId != null) &&
            noOverlayOpen
    ) {
        selectedTabName = ShiftTab.ACTIVE.name
    }

    val activeShift = remember(state.shifts, state.activeShiftId) {
        state.activeShiftId?.let { id -> state.shifts.firstOrNull { it.id == id } }
    }
    val activeShiftReport = remember(state, activeShift) {
        activeShift?.let { SimulationR4Selectors.shiftReport(state, it.id) }
    }
    val closedShifts = remember(state.shifts) { state.shifts.filter { it.status == SimShiftStatus.CLOSED } }

    val dispatchWithFeedback: (SimulationAction) -> SimActionResult = { action ->
        val res = onDispatch(action)
        when (res) {
            is SimActionResult.Accepted -> {
                feedbackMessage = res.summaryAr
                feedbackIsError = false
                if (action is SimulationAction.CloseActiveShift && res.referenceId != null) {
                    reportShiftId = res.referenceId
                }
            }
            is SimActionResult.Rejected -> {
                feedbackMessage = res.reasonAr
                feedbackIsError = true
            }
        }
        res
    }

    val ambientWash = remember(extended) {
        Brush.verticalGradient(colors = listOf(extended.ambientGlow, Color.Transparent))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_08")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(ambientWash)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            PharmaPageHeader(
                title = "الموظفون والورديات",
                subtitle = "الوردية النشطة، الصندوق المتوقع، الجرد الأعمى، ودليل الأدوار المرجعي",
                leadingEmoji = WorkspaceModule.STAFF_SHIFTS.emoji,
            statusBadge = {
                BusinessStatusChip(
                    label = activeShift?.let { "وردية مفتوحة • ${it.shiftCode}" } ?: "لا توجد وردية مفتوحة",
                    tone = if (activeShift != null) BusinessStatusTone.SUCCESS else BusinessStatusTone.WARNING
                )
            }
        )

        PharmaTabStrip(
            tabs = ShiftTab.entries.map { PharmaTabItem(id = it.name, label = it.labelAr, testTag = it.testTag) },
            selectedTabId = selectedTab.name,
            onSelectTab = { selectedTabName = it }
        )

        if (originModule != null) {
            ContextualOriginBar(
                sourceModule = originModule,
                onReturn = {
                    originModuleId = null
                    onReturnToModule(originModule)
                },
                onDismiss = { originModuleId = null },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        if (feedbackMessage != null) {
            PharmaInlineBanner(
                message = feedbackMessage.orEmpty(),
                tone = if (feedbackIsError) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS,
                onDismiss = { feedbackMessage = null },
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("shift_feedback_banner")
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = spacing.maxWorkspaceWidth)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                ShiftTab.ACTIVE -> {
                    // Operational boundary notice (shown on Active Shift tab only)
                    item {
                        PharmaInlineBanner(
                            message = "بيانات موظفين وورديات افتراضية للمحاكاة فقط — لا يوجد نظام حضور وانصراف أو مصادقة أو رواتب إنتاجية.",
                            tone = BusinessStatusTone.WARNING,
                            modifier = Modifier.testTag("shift_boundary_banner")
                        )
                    }

                    // Responsive KPI Grid (shown on Active Shift tab only to preserve table space on phones)
                    item {
                        PharmaResponsiveKpiGrid(
                            compactColumns = 2,
                            mediumColumns = 4,
                            expandedColumns = 4,
                            items = listOf(
                                { m ->
                                    KpiStripCell(
                                        label = "حالة الوردية",
                                        value = activeShift?.shiftCode ?: "مغلقة",
                                        supportingText = activeShift?.labelAr ?: "يمكن فتح وردية جديدة",
                                        accentColor = if (activeShift != null) scheme.primary else extended.warning,
                                        modifier = m.testTag("shift_kpi_status")
                                    )
                                },
                                { m ->
                                    KpiStripCell(
                                        label = "الرصيد الافتتاحي",
                                        value = SimulationCalculators.formatIqd(activeShiftReport?.openingCashIqd ?: 0),
                                        supportingText = activeShift?.pharmacistName ?: "—",
                                        accentColor = scheme.onSurfaceVariant,
                                        modifier = m
                                    )
                                },
                                { m ->
                                    KpiStripCell(
                                        label = "النقد المتوقع حالياً",
                                        value = SimulationCalculators.formatIqd(activeShiftReport?.expectedCashIqd ?: 0),
                                        supportingText = "مبيعات + تحصيل - صرف",
                                        accentColor = scheme.secondary,
                                        modifier = m.testTag("shift_kpi_expected")
                                    )
                                },
                                { m ->
                                    KpiStripCell(
                                        label = "الورديات المغلقة",
                                        value = closedShifts.size.toString(),
                                        supportingText = "متاحة لمعاينة التقرير",
                                        accentColor = scheme.primary,
                                        modifier = m
                                    )
                                }
                            )
                        )
                    }
                    item {
                        if (activeShift != null && activeShiftReport != null) {
                            StructuredFormSection(
                                title = "تفاصيل الوردية النشطة (${activeShift.shiftCode})",
                                subtitle = "${activeShift.labelAr} • ${activeShift.pharmacistName}"
                            ) {
                                ShiftHighlightMetricRow(
                                    label = "النقد المتوقع في الصندوق",
                                    value = SimulationCalculators.formatIqd(activeShiftReport.expectedCashIqd),
                                    containerColor = scheme.primaryContainer.copy(alpha = 0.28f),
                                    borderColor = scheme.primary.copy(alpha = 0.20f),
                                    valueColor = scheme.primary,
                                    emphasizeValue = true
                                )
                                ShiftHighlightMetricRow(
                                    label = "مبيعات نقدية خلال الوردية",
                                    value = SimulationCalculators.formatIqd(activeShiftReport.cashSalesIqd),
                                    containerColor = extended.successContainer.copy(alpha = 0.28f),
                                    borderColor = extended.success.copy(alpha = 0.18f),
                                    valueColor = extended.success
                                )
                                HorizontalDivider(color = extended.divider)
                                ShiftLineRow("الرصيد الافتتاحي", SimulationCalculators.formatIqd(activeShiftReport.openingCashIqd), scheme.onSurface)
                                ShiftLineRow("تحصيل ذمم عملاء (نقدي)", SimulationCalculators.formatIqd(activeShiftReport.customerCollectionsIqd), scheme.primary)
                                if (activeShiftReport.customerCollectionsCardIqd > 0) {
                                    ShiftLineRow("تحصيل ذمم بالبطاقة (خارج الدرج)", SimulationCalculators.formatIqd(activeShiftReport.customerCollectionsCardIqd), scheme.onSurfaceVariant)
                                }
                                if (activeShiftReport.cashInIqd > 0) {
                                    ShiftLineRow("إيداعات نقدية (Cash In)", "+${SimulationCalculators.formatIqd(activeShiftReport.cashInIqd)}", scheme.primary)
                                }
                                ShiftLineRow("مرتجعات نقدية", SimulationCalculators.formatIqd(activeShiftReport.cashRefundsIqd), extended.critical)
                                ShiftLineRow("مدفوعات موردين (نقدي)", SimulationCalculators.formatIqd(activeShiftReport.supplierPaymentsIqd), extended.critical)
                                if (activeShiftReport.cashExpensesIqd > 0) {
                                    ShiftLineRow("مصروفات تشغيلية نقدية", "-${SimulationCalculators.formatIqd(activeShiftReport.cashExpensesIqd)}", extended.critical)
                                }
                                if (activeShiftReport.cashDropIqd > 0) {
                                    ShiftLineRow("سحوبات نقدية (Cash Drop)", "-${SimulationCalculators.formatIqd(activeShiftReport.cashDropIqd)}", extended.warning)
                                }
                                PharmaInlineBanner(
                                    message = "المصروفات النقدية تُخصم من درج النقد وتظهر ضمن حركات الوردية، بينما المصروفات غير النقدية (بطاقة / تحويل) لا تؤثر على الصندوق.",
                                    tone = BusinessStatusTone.INFO,
                                    modifier = Modifier.testTag("shift_expenses_excluded_note")
                                )
                                ShiftLineRow("عدد الفواتير / الوصفات المصروفة", "${activeShiftReport.invoiceCount} / ${activeShiftReport.dispensedRxCount}", scheme.onSurface)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { cashMovementMode = "IN" },
                                        shape = PharmaTheme.shapes.small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("shift_cash_in_button")
                                    ) {
                                        Text("إيداع نقدي (Cash In)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = { cashMovementMode = "DROP" },
                                        shape = PharmaTheme.shapes.small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("shift_cash_drop_button")
                                    ) {
                                        Text("سحب نقدي (Cash Drop)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                val shiftMovements = remember(state.financialEntries, activeShift.id) {
                                    SimulationSelectors.shiftCashMovements(state, activeShift.id)
                                }
                                if (shiftMovements.isNotEmpty()) {
                                    HorizontalDivider(color = extended.divider)
                                    Text(
                                        text = "سجل حركات الصندوق للوردية النشطة (${shiftMovements.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    shiftMovements.forEach { move ->
                                        val isInflow = move.type == SimFinancialEntryType.OPENING_CASH ||
                                            move.type == SimFinancialEntryType.SALE_CASH ||
                                            move.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CASH ||
                                            move.type == SimFinancialEntryType.CASH_IN
                                        val sign = if (isInflow) "+" else "-"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(move.type.labelAr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    buildList {
                                                        if (move.note.isNotBlank()) add(move.note)
                                                        if (move.actorName.isNotBlank()) add(move.actorName)
                                                        if (move.timestampLabel.isNotBlank()) add(move.timestampLabel)
                                                    }.joinToString(" • ").ifBlank { "—" },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = scheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "$sign${SimulationCalculators.formatIqd(move.amountIqd)}",
                                                style = PharmaNumericStyles.tableAmount,
                                                color = if (isInflow) scheme.primary else extended.critical
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.size(4.dp))
                                Button(
                                    onClick = { showBlindCloseDialog = true },
                                    shape = PharmaTheme.shapes.small,
                                    colors = ButtonDefaults.buttonColors(containerColor = extended.critical),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("shift_close_blind_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("إغلاق الوردية (جرد أعمى)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        } else {
                            StructuredFormSection(
                                title = "لا توجد وردية مفتوحة حالياً",
                                subtitle = "يجب فتح وردية جديدة لتمكين إصدار الفواتير والمرتجعات في نقطة البيع POS."
                            ) {
                                Button(
                                    onClick = { showOpenDialog = true },
                                    shape = PharmaTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("shift_open_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LockOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("فتح وردية جديدة", maxLines = 1)
                                }
                            }
                        }
                    }
                }
                ShiftTab.HISTORY -> {
                    item {
                        PharmaDataTable(
                            items = state.shifts,
                            keyOf = { it.id },
                            emptyTitle = "لا توجد ورديات مسجلة",
                            emptyMessage = "افتح وردية لبدء سجل التشغيل.",
                            onRowClick = { reportShiftId = it.id },
                            columns = listOf(
                                PharmaTableColumn("الوردية", weight = 1.2f) { sh ->
                                    Column {
                                        Text(sh.shiftCode, style = PharmaNumericStyles.tableAmount)
                                        Text(sh.labelAr, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    }
                                },
                                PharmaTableColumn("الصيدلي", weight = 1.3f) { sh ->
                                    Text(sh.pharmacistName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                PharmaTableColumn("الفرق", weight = 1.0f, alignEnd = true) { sh ->
                                    val v = sh.varianceIqd
                                    Text(
                                        if (v == null) "مفتوحة" else SimulationCalculators.formatIqd(v),
                                        style = PharmaNumericStyles.tableAmount,
                                        color = when {
                                            v == null -> scheme.primary
                                            v == 0 -> scheme.primary
                                            else -> extended.critical
                                        }
                                    )
                                },
                                PharmaTableColumn("الحالة", weight = 0.8f, alignEnd = true) { sh ->
                                    BusinessStatusChip(
                                        sh.status.labelAr,
                                        if (sh.status == SimShiftStatus.OPEN) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                                    )
                                }
                            ),
                            compactRowContent = { sh ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${sh.shiftCode} • ${sh.labelAr}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val vText = when (val v = sh.varianceIqd) {
                                            null -> "نشطة الآن"
                                            0 -> "مطابق (0 IQD)"
                                            else -> "فرق: ${SimulationCalculators.formatIqd(v)}"
                                        }
                                        Text("${sh.pharmacistName} • $vText", style = MaterialTheme.typography.labelSmall, color = if (sh.varianceIqd != null && sh.varianceIqd != 0) extended.critical else scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    BusinessStatusChip(
                                        sh.status.labelAr,
                                        if (sh.status == SimShiftStatus.OPEN) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                                    )
                                }
                            }
                        )
                    }
                }
                ShiftTab.STAFF -> {
                    item {
                        PharmaInlineBanner(
                            message = "دليل الموظفين اختياري وتصوري: الصيدلية ذات المستخدم الواحد يمكنها تشغيل جميع الأقسام من حساب واحد دون فريق، بينما يُعرض هذا الدليل كمثال لتوزيع المسؤوليات عند وجود أكثر من موظف.",
                            tone = BusinessStatusTone.INFO,
                            modifier = Modifier.testTag("staff_operating_mode_note")
                        )
                    }
                    item {
                        MasterDetailPane(
                            hasDetailSelection = selectedStaffId != null,
                            masterContent = {
                                PharmaDataTable(
                                    items = state.staffMembers,
                                    keyOf = { it.id },
                                    emptyTitle = "لا يوجد موظفون افتراضيون",
                                    emptyMessage = "القائمة المرجعية فارغة.",
                                    onRowClick = { selectedStaffId = it.id },
                                    columns = listOf(
                                        PharmaTableColumn("الموظف (افتراضي)", weight = 1.6f) { s ->
                                            Column {
                                                Text(s.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${s.code} • ${s.roleTitle}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                            }
                                        },
                                        PharmaTableColumn("الجدول", weight = 1.2f) { s ->
                                            Text(s.scheduledShiftLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        },
                                        PharmaTableColumn("الوضع", weight = 0.8f, alignEnd = true) { s ->
                                            BusinessStatusChip(
                                                if (s.isOnRoster) "على الجدول" else "احتياطي",
                                                if (s.isOnRoster) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                                            )
                                        }
                                    ),
                                    compactRowContent = { s ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(s.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${s.roleTitle} • ${s.scheduledShiftLabel}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            BusinessStatusChip(if (s.isOnRoster) "على الجدول" else "احتياطي", if (s.isOnRoster) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL)
                                        }
                                    }
                                )
                            },
                            detailContent = {
                                val staff = state.staffMembers.firstOrNull { it.id == selectedStaffId }
                                if (staff != null) {
                                    StructuredFormSection(title = staff.fullName, subtitle = "${staff.code} • ${staff.roleTitle}") {
                                        ShiftLineRow("الفرع", staff.branchLabel, scheme.onSurface)
                                        ShiftLineRow("الوردية المجدولة", staff.scheduledShiftLabel, scheme.primary)
                                        Text("نطاق الصلاحيات المرجعي: ${staff.accessSummary}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                        OutlinedButton(
                                            onClick = { selectedStaffId = null },
                                            shape = PharmaTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) { Text("العودة للدليل") }
                                    }
                                }
                            }
                        )
                    }
                    item {
                        StructuredFormSection(
                            title = "مصفوفة الأدوار والصلاحيات المرجعية (RBAC)",
                            subtitle = "للتوضيح التصوري فقط — لا توجد مصادقة حقيقية."
                        ) {
                            PharmaDataTable(
                                items = AdminReferenceData.permissionMatrix,
                                keyOf = { it.moduleLabel },
                                columns = listOf(
                                    PharmaTableColumn("الوحدة", weight = 1.8f) { r -> Text(r.moduleLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold) },
                                    PharmaTableColumn("المالك", weight = 0.7f, alignEnd = true) { r -> RbacBadge(r.owner) },
                                    PharmaTableColumn("المدير", weight = 0.7f, alignEnd = true) { r -> RbacBadge(r.manager) },
                                    PharmaTableColumn("صيدلي", weight = 0.7f, alignEnd = true) { r -> RbacBadge(r.pharmacist) },
                                    PharmaTableColumn("مخزن", weight = 0.7f, alignEnd = true) { r -> RbacBadge(r.storekeeper) },
                                    PharmaTableColumn("محاسب", weight = 0.7f, alignEnd = true) { r -> RbacBadge(r.accountant) }
                                ),
                                compactRowContent = { r ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(r.moduleLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            buildList {
                                                if (r.owner) add("المالك")
                                                if (r.manager) add("المدير")
                                                if (r.pharmacist) add("صيدلي")
                                                if (r.storekeeper) add("مخزن")
                                                if (r.accountant) add("محاسب")
                                            }.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.primary
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showBlindCloseDialog && activeShift != null) {
        val closeEventId = rememberSaveable(activeShift.id) {
            "ui_shift_close_${activeShift.id}_${System.nanoTime()}"
        }
        BlindCountCloseShiftDialog(
            shiftCode = activeShift.shiftCode,
            onDismiss = { showBlindCloseDialog = false },
            onConfirm = { counted, note ->
                val res = dispatchWithFeedback(
                    SimulationAction.CloseActiveShift(
                        eventId = closeEventId,
                        countedCashIqd = counted,
                        closingNote = note
                    )
                )
                if (res is SimActionResult.Accepted) showBlindCloseDialog = false
                res
            }
        )
    }

    if (showOpenDialog) {
        val openEventId = rememberSaveable { "ui_shift_open_${System.nanoTime()}" }
        OpenShiftDialog(
            staffNames = state.staffMembers.map { it.fullName },
            onDismiss = { showOpenDialog = false },
            onConfirm = { label, pharmacist, opening ->
                val res = dispatchWithFeedback(
                    SimulationAction.OpenShift(
                        eventId = openEventId,
                        labelAr = label,
                        pharmacistName = pharmacist,
                        openingCashIqd = opening
                    )
                )
                if (res is SimActionResult.Accepted) showOpenDialog = false
                res
            }
        )
    }

    val activeCashMode = cashMovementMode
    if (activeCashMode != null && activeShift != null && activeShiftReport != null) {
        val isCashIn = activeCashMode == "IN"
        val cashMoveEventId = rememberSaveable(activeShift.id, activeCashMode) {
            "ui_shift_cash_${activeCashMode}_${activeShift.id}_${System.nanoTime()}"
        }
        CashDrawerMovementDialog(
            isCashIn = isCashIn,
            availableCashIqd = activeShiftReport.expectedCashIqd,
            onDismiss = { cashMovementMode = null },
            onConfirm = { amount, reason ->
                val action = if (isCashIn) {
                    SimulationAction.RecordCashIn(
                        eventId = cashMoveEventId,
                        amountIqd = amount,
                        reason = reason
                    )
                } else {
                    SimulationAction.RecordCashDrop(
                        eventId = cashMoveEventId,
                        amountIqd = amount,
                        reason = reason
                    )
                }
                val res = dispatchWithFeedback(action)
                if (res is SimActionResult.Accepted) cashMovementMode = null
                res
            }
        )
    }

    val reportSummary = remember(state, reportShiftId) {
        reportShiftId?.let { id -> SimulationR4Selectors.shiftReport(state, id) }
    }
    if (reportSummary != null) {
        ShiftReportPreviewSheet(
            report = reportSummary,
            onDismiss = { reportShiftId = null }
        )
    }
}

@Composable
private fun RbacBadge(allowed: Boolean) {
    Text(
        text = if (allowed) "✓" else "—",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = if (allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    )
}
