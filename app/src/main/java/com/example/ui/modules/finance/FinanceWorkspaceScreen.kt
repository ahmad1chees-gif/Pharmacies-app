package com.example.ui.modules.finance

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimFinancialCategoryFilter
import com.example.simulation.engine.SimPeriodFilter
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ContextualOriginBar
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaResponsiveKpiGrid
import com.example.ui.components.PharmaTabItem
import com.example.ui.components.PharmaTabStrip
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection
import com.example.ui.components.TableToolbar
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest

private enum class FinanceTab(val labelAr: String, val testTag: String) {
    OVERVIEW("لوحة المالية", "fin_tab_overview"),
    LEDGER("الحركات والقيود", "fin_tab_ledger"),
    EXPENSES("المصروفات التجريبية", "fin_tab_expenses"),
    REPORTS("الذمم والتقارير", "fin_tab_reports")
}

/**
 * Operational Module 07 (Financial Management) for Phase R4.
 *
 * Rules:
 * - Zero hardcoded financial metrics: every figure is derived from [SimulationSelectors] & [SimulationR4Selectors].
 * - Demo operating expenses ([SimulationState.demoExpenses]) are explicitly isolated from core sales/AP/AR entries.
 * - Clearly labeled as non-legal illustrative simulation figures.
 */
@Composable
fun FinanceWorkspaceScreen(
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

    var selectedTabName by rememberSaveable { mutableStateOf(FinanceTab.OVERVIEW.name) }
    val selectedTab = FinanceTab.entries.firstOrNull { it.name == selectedTabName } ?: FinanceTab.OVERVIEW

    var periodName by rememberSaveable { mutableStateOf(SimPeriodFilter.ALL.name) }
    val periodFilter = SimPeriodFilter.entries.firstOrNull { it.name == periodName } ?: SimPeriodFilter.ALL
    var categoryName by rememberSaveable { mutableStateOf(SimFinancialCategoryFilter.ALL.name) }
    val categoryFilter = SimFinancialCategoryFilter.entries.firstOrNull { it.name == categoryName } ?: SimFinancialCategoryFilter.ALL
    var query by rememberSaveable { mutableStateOf("") }

    var previewEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var showExpenseDialog by rememberSaveable { mutableStateOf(false) }
    var showCollectDialog by rememberSaveable { mutableStateOf(false) }
    var paySupplierId by rememberSaveable { mutableStateOf<String?>(null) }
    var originModuleId by rememberSaveable { mutableStateOf<String?>(null) }

    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(navRequest?.requestId) {
        if (navRequest != null) {
            originModuleId = navRequest.sourceModule?.id
            if (navRequest.entityType == WorkspaceEntityType.EXPENSE) {
                val targetId = navRequest.entityId
                val exists = !targetId.isNullOrBlank() && state.demoExpenses.any { it.id == targetId }
                selectedTabName = FinanceTab.EXPENSES.name
                if (!exists) {
                    feedbackMessage = "المصروف التجريبي المطلوب غير موجود حالياً."
                    feedbackIsError = true
                } else if (feedbackIsError) {
                    feedbackMessage = null
                    feedbackIsError = false
                }
            }
            onConsumeNavRequest(navRequest.requestId)
        }
    }

    val originModule = remember(originModuleId) {
        originModuleId?.let { WorkspaceModule.fromId(it) }
    }

    BackHandler(
        enabled = selectedTab != FinanceTab.OVERVIEW &&
            previewEntryId == null &&
            !showExpenseDialog &&
            !showCollectDialog &&
            paySupplierId == null
    ) {
        selectedTabName = FinanceTab.OVERVIEW.name
    }

    val finance = remember(state) { SimulationSelectors.financeSummary(state) }
    val demoExpensesTotal = remember(state.demoExpenses) { SimulationR4Selectors.totalDemoExpensesIqd(state) }
    val filteredEntries = remember(state.financialEntries, periodFilter, categoryFilter, query) {
        SimulationR4Selectors.filterFinancialEntries(state, periodFilter, categoryFilter, query)
    }
    val dailyReport = remember(state) { SimulationR4Selectors.buildPeriodReport(state, onlyToday = true) }
    val cumulativeReport = remember(state) { SimulationR4Selectors.buildPeriodReport(state, onlyToday = false) }
    val supplierNameById = remember(state.suppliers) { state.suppliers.associate { it.id to it.name } }

    val dispatchWithFeedback: (SimulationAction) -> SimActionResult = { action ->
        val res = onDispatch(action)
        when (res) {
            is SimActionResult.Accepted -> {
                feedbackMessage = res.summaryAr
                feedbackIsError = false
            }
            is SimActionResult.Rejected -> {
                feedbackMessage = res.reasonAr
                feedbackIsError = true
            }
        }
        res
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_07")
    ) {
        PharmaPageHeader(
            title = "الإدارة المالية",
            subtitle = "ملخص الإيرادات والتكلفة، القيود، المصروفات التجريبية المعزولة، والذمم",
            icon = WorkspaceModule.FINANCE.icon
        )

        PharmaTabStrip(
            tabs = FinanceTab.entries.map { PharmaTabItem(id = it.name, label = it.labelAr, testTag = it.testTag) },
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
                    .testTag("fin_feedback_banner")
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = spacing.maxWorkspaceWidth)
                .align(Alignment.CenterHorizontally)
                .testTag("fin_lazy_column"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                FinanceTab.OVERVIEW -> {
                    // Non-legal disclaimer (shown on Overview tab only)
                    item {
                        PharmaInlineBanner(
                            message = "أرقام مالية تقديرية مشتقة من بيانات المحاكاة المحلية — ليست تقارير محاسبية قانونية أو معتمدة.",
                            tone = BusinessStatusTone.WARNING,
                            modifier = Modifier.testTag("fin_disclaimer_banner")
                        )
                    }

                    // Responsive KPI Grid (shown on Overview tab only to preserve table space on phones)
                    item {
                        PharmaResponsiveKpiGrid(
                            compactColumns = 2,
                            mediumColumns = 3,
                            expandedColumns = 3,
                            items = listOf(
                                { m ->
                                    KpiStripCell(
                                        label = "صافي المبيعات",
                                        value = SimulationCalculators.formatIqd(finance.netSalesIqd),
                                        supportingText = "خصم: ${SimulationCalculators.formatIqd(finance.discountsIqd)}",
                                        accentColor = scheme.primary,
                                        modifier = m.testTag("fin_kpi_net_sales")
                                    )
                                },
                                { m ->
                                    KpiStripCell(
                                        label = "التكلفة التقديرية (COGS)",
                                        value = SimulationCalculators.formatIqd(finance.estimatedCogsIqd),
                                        supportingText = "صافي بعد المرتجعات",
                                        accentColor = scheme.onSurfaceVariant,
                                        modifier = m
                                    )
                                },
                                { m ->
                                    KpiStripCell(
                                        label = "الربح الإجمالي التقديري",
                                        value = SimulationCalculators.formatIqd(finance.estimatedGrossProfitIqd),
                                        supportingText = "قبل المصروفات التجريبية",
                                        accentColor = scheme.secondary,
                                        modifier = m
                                    )
                                },
                                { m ->
                                    KpiStripCell(
                                        label = "مصروفات تجريبية (معزولة)",
                                        value = SimulationCalculators.formatIqd(demoExpensesTotal),
                                        supportingText = "${state.demoExpenses.size} بند توضيحي",
                                        accentColor = extended.warning,
                                        modifier = m.testTag("fin_kpi_demo_expenses")
                                    )
                                },
                                { m ->
                                    KpiStripCell(
                                        label = "ذمم العملاء (AR)",
                                        value = SimulationCalculators.formatIqd(finance.customerReceivablesIqd),
                                        supportingText = "قابلة للتحصيل التجريبي",
                                        accentColor = if (finance.customerReceivablesIqd > 0) extended.warning else scheme.primary,
                                        modifier = m.testTag("fin_kpi_receivables")
                                    )
                                },
                                { m ->
                                    KpiStripCell(
                                        label = "ذمم الموردين (AP)",
                                        value = SimulationCalculators.formatIqd(finance.supplierPayablesIqd),
                                        supportingText = "المستحق المفتوح",
                                        accentColor = if (finance.supplierPayablesIqd > 0) extended.critical else scheme.primary,
                                        modifier = m.testTag("fin_kpi_payables")
                                    )
                                }
                            )
                        )
                    }
                    item {
                        StructuredFormSection(
                            title = "الإجراءات المالية السريعة",
                            subtitle = "تحديث مباشر لذمم العملاء والموردين وبنود المصروفات التجريبية"
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                if (maxWidth < 360.dp) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { showCollectDialog = true },
                                            enabled = finance.customerReceivablesIqd > 0,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fin_collect_ar_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Payments,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("تحصيل ذمة عميل", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = { showExpenseDialog = true },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fin_add_expense_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("مصروف تجريبي", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { showCollectDialog = true },
                                            enabled = finance.customerReceivablesIqd > 0,
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("fin_collect_ar_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Payments,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("تحصيل ذمة عميل", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = { showExpenseDialog = true },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("fin_add_expense_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("مصروف تجريبي", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        StructuredFormSection(
                            title = "ملخص الإيرادات والتكلفة والسيولة",
                            subtitle = "مشتق لحظياً من العمليات المسجلة"
                        ) {
                            FinanceSummaryRow("إجمالي المبيعات قبل الخصم", SimulationCalculators.formatIqd(finance.grossSalesIqd), scheme.onSurface)
                            FinanceSummaryRow("إجمالي الخصومات التوضيحية", SimulationCalculators.formatIqd(finance.discountsIqd), extended.warning)
                            FinanceSummaryRow("إجمالي المرتجعات", SimulationCalculators.formatIqd(finance.returnsIqd), extended.critical)
                            FinanceSummaryRow("صافي المبيعات", SimulationCalculators.formatIqd(finance.netSalesIqd), scheme.primary)
                            HorizontalDivider(color = extended.divider)
                            FinanceSummaryRow("صافي النقدي من المبيعات", SimulationCalculators.formatIqd(finance.cashSalesNetIqd), scheme.onSurface)
                            FinanceSummaryRow("صافي البطاقة (توضيحي)", SimulationCalculators.formatIqd(finance.cardSalesNetIqd), scheme.onSurface)
                            FinanceSummaryRow("النقد المتوقع بصندوق الوردية النشطة", SimulationCalculators.formatIqd(finance.activeShiftCashBoxIqd), scheme.secondary)
                            HorizontalDivider(color = extended.divider)
                            FinanceSummaryRow("المصروفات التشغيلية التجريبية (منفصلة)", SimulationCalculators.formatIqd(demoExpensesTotal), extended.warning)
                        }
                    }
                }
                FinanceTab.LEDGER -> {
                    item {
                        Surface(
                            shape = PharmaTheme.shapes.medium,
                            color = extended.cardSurface,
                            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                            tonalElevation = PharmaTheme.elevation.card
                        ) {
                            Column {
                                TableToolbar(
                                    searchQuery = query,
                                    onSearchChange = { query = it },
                                    searchPlaceholder = "بحث في الملاحظات أو رقم القيد أو المرجع...",
                                    resultCountText = "${filteredEntries.size} قيد",
                                    filterOptions = SimFinancialCategoryFilter.entries.map { it.name to it.labelAr },
                                    selectedFilterKey = categoryFilter.name,
                                    onSelectFilter = { categoryName = it },
                                    searchTag = "fin_ledger_search"
                                )
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(SimPeriodFilter.entries, key = { it.name }) { p ->
                                        FilterChip(
                                            selected = p == periodFilter,
                                            onClick = { periodName = p.name },
                                            label = { Text(p.labelAr, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        PharmaDataTable(
                            items = filteredEntries,
                            keyOf = { it.id },
                            emptyTitle = "لا توجد قيود مطابقة",
                            emptyMessage = "عدّل مرشحات الفترة أو التصنيف لعرض الحركات.",
                            onRowClick = { previewEntryId = it.id },
                            columns = listOf(
                                PharmaTableColumn("المرجع", weight = 1.2f) { entry ->
                                    val resolvedRef = remember(state, entry.referenceId) {
                                        formatSimulationReference(state, entry.referenceId)
                                    }
                                    Column {
                                        Text(resolvedRef, style = PharmaNumericStyles.tableAmount, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(if (entry.isLiveToday) "اليوم" else "فترة سابقة", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    }
                                },
                                PharmaTableColumn("النوع والوصف", weight = 1.8f) { entry ->
                                    Column {
                                        Text(entry.type.labelAr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(entry.note, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                },
                                PharmaTableColumn("الفترة", weight = 0.8f) { entry ->
                                    BusinessStatusChip(
                                        if (entry.isLiveToday) "اليوم" else "سابقة",
                                        if (entry.isLiveToday) BusinessStatusTone.INFO else BusinessStatusTone.NEUTRAL
                                    )
                                },
                                PharmaTableColumn("المبلغ", weight = 1.0f, alignEnd = true) { entry ->
                                    Text(
                                        SimulationCalculators.formatIqd(entry.amountIqd),
                                        style = PharmaNumericStyles.tableAmount,
                                        color = entryAmountTone(entry.type)
                                    )
                                }
                            ),
                            compactRowContent = { entry ->
                                val resolvedRef = remember(state, entry.referenceId) {
                                    formatSimulationReference(state, entry.referenceId)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.type.labelAr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("$resolvedRef • ${if (entry.isLiveToday) "اليوم" else "سابقة"}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        SimulationCalculators.formatIqd(entry.amountIqd),
                                        style = PharmaNumericStyles.tableAmount,
                                        color = entryAmountTone(entry.type)
                                    )
                                }
                            }
                        )
                    }
                }
                FinanceTab.EXPENSES -> {
                    item {
                        StructuredFormSection(
                            title = "المصروفات التشغيلية التجريبية (مفصولة عن المبيعات)",
                            subtitle = "تُعرض للتخطيط التقديري فقط ولا تُعدّل صندوق البيع النقدي الفعلي أو ذمم الموردين."
                        ) {
                            Button(
                                onClick = { showExpenseDialog = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fin_expenses_tab_add")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("تسجيل مصروف تشغيلي تجريبي")
                            }
                        }
                    }
                    item {
                        PharmaDataTable(
                            items = state.demoExpenses,
                            keyOf = { it.id },
                            emptyTitle = "لا توجد مصروفات تجريبية",
                            emptyMessage = "أضف بند مصروف تجريبي لمحاكاة أثره في التقرير التقديري.",
                            columns = listOf(
                                PharmaTableColumn("الرقم", weight = 1.1f) { exp -> Text(exp.expenseNumber, style = PharmaNumericStyles.tableAmount) },
                                PharmaTableColumn("البند والتصنيف", weight = 1.9f) { exp ->
                                    Column {
                                        Text(exp.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${exp.category.labelAr} • ${exp.dateLabel}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    }
                                },
                                PharmaTableColumn("المبلغ", weight = 1.0f, alignEnd = true) { exp ->
                                    Text(SimulationCalculators.formatIqd(exp.amountIqd), style = PharmaNumericStyles.tableAmount, color = extended.warning)
                                }
                            ),
                            compactRowContent = { exp ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exp.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${exp.expenseNumber} • ${exp.category.labelAr}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    }
                                    Text(SimulationCalculators.formatIqd(exp.amountIqd), style = PharmaNumericStyles.tableAmount, color = extended.warning)
                                }
                            }
                        )
                    }
                }
                FinanceTab.REPORTS -> {
                    item {
                        FinancePeriodReportSection(dailyReport = dailyReport, cumulativeReport = cumulativeReport)
                    }
                    item {
                        StructuredFormSection(title = "ذمم الموردين (AP) وذمم العملاء (AR)") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ذمم العملاء المفتوحة (AR)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(SimulationCalculators.formatIqd(finance.customerReceivablesIqd), style = PharmaNumericStyles.tableAmount, color = scheme.primary)
                                }
                                OutlinedButton(
                                    onClick = { showCollectDialog = true },
                                    enabled = finance.customerReceivablesIqd > 0,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("تحصيل نقدي") }
                            }
                            HorizontalDivider(color = extended.divider)
                            state.suppliers.forEach { sup ->
                                val outstanding = SimulationSelectors.supplierOutstandingIqd(state, sup.id)
                                val unallocated = SimulationSelectors.unallocatedSupplierPaymentsIqd(state, sup.id)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sup.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("المستحق: ${SimulationCalculators.formatIqd(outstanding)}", style = PharmaNumericStyles.tableCell, color = if (outstanding > 0) extended.critical else scheme.onSurfaceVariant)
                                        if (unallocated > 0) {
                                            Text(
                                                "دفعات غير مخصصة: ${SimulationCalculators.formatIqd(unallocated)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extended.warning,
                                                modifier = Modifier.testTag("fin_sup_unallocated_${sup.id}")
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { paySupplierId = sup.id },
                                        enabled = outstanding > 0,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("fin_pay_sup_${sup.id}")
                                    ) { Text("سداد") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        RecordDemoExpenseDialog(
            onDismiss = { showExpenseDialog = false },
            onSubmit = { action ->
                val res = dispatchWithFeedback(action)
                if (res is SimActionResult.Accepted) showExpenseDialog = false
                res
            }
        )
    }

    if (showCollectDialog) {
        val collectEventId = rememberSaveable { "ui_fin_collect_${System.nanoTime()}" }
        CollectCustomerDebtDialog(
            maxReceivableIqd = finance.customerReceivablesIqd,
            onDismiss = { showCollectDialog = false },
            onSubmit = { amount, note ->
                val res = dispatchWithFeedback(
                    SimulationAction.CollectCustomerDebt(
                        eventId = collectEventId,
                        amountIqd = amount,
                        note = note
                    )
                )
                if (res is SimActionResult.Accepted) showCollectDialog = false
                res
            }
        )
    }

    val paySupplier = remember(state.suppliers, paySupplierId) {
        paySupplierId?.let { id -> state.suppliers.firstOrNull { it.id == id } }
    }
    if (paySupplier != null) {
        val outstanding = SimulationSelectors.supplierOutstandingIqd(state, paySupplier.id)
        val unallocated = SimulationSelectors.unallocatedSupplierPaymentsIqd(state, paySupplier.id)
        val openInvoices = remember(state.financialEntries, paySupplier.id) {
            SimulationSelectors.supplierInvoicePaymentSummaries(state, paySupplier.id)
                .filter { it.remainingIqd > 0 }
        }
        val poNumberById = remember(state.purchaseOrders) {
            state.purchaseOrders.associate { it.id to it.poNumber }
        }
        val payEventId = rememberSaveable(paySupplier.id) {
            "ui_fin_pay_${paySupplier.id}_${System.nanoTime()}"
        }
        FinanceSupplierPayDialog(
            supplierName = paySupplier.name,
            outstandingIqd = outstanding,
            openInvoices = openInvoices,
            unallocatedPaymentsIqd = unallocated,
            poNumberById = poNumberById,
            onDismiss = { paySupplierId = null },
            onSubmit = { amount, note, targetInvoiceEntryId ->
                val res = dispatchWithFeedback(
                    SimulationAction.RecordSupplierPayment(
                        eventId = payEventId,
                        supplierId = paySupplier.id,
                        amountIqd = amount,
                        note = note,
                        targetInvoiceEntryId = targetInvoiceEntryId
                    )
                )
                if (res is SimActionResult.Accepted) paySupplierId = null
                res
            }
        )
    }

    val previewEntry = remember(state.financialEntries, previewEntryId) {
        previewEntryId?.let { id -> state.financialEntries.firstOrNull { it.id == id } }
    }
    if (previewEntry != null) {
        val previewInvoiceSummary = remember(state.financialEntries, previewEntry.id, previewEntry.type) {
            if (previewEntry.type == SimFinancialEntryType.SUPPLIER_INVOICE) {
                SimulationSelectors.supplierInvoicePaymentSummary(state, previewEntry.id)
            } else null
        }
        FinancialEntryPreviewSheet(
            state = state,
            entry = previewEntry,
            supplierName = previewEntry.supplierId?.let { supplierNameById[it] },
            onDismiss = { previewEntryId = null },
            invoiceSummary = previewInvoiceSummary
        )
    }
}

@Composable
private fun entryAmountTone(type: SimFinancialEntryType) = when (type) {
    SimFinancialEntryType.SALE_CASH,
    SimFinancialEntryType.SALE_CARD,
    SimFinancialEntryType.CUSTOMER_COLLECTION_CASH,
    SimFinancialEntryType.OPENING_CASH -> MaterialTheme.colorScheme.primary
    SimFinancialEntryType.SALE_REFUND_CASH,
    SimFinancialEntryType.SALE_REFUND_CARD,
    SimFinancialEntryType.SALE_REFUND_CREDIT,
    SimFinancialEntryType.SUPPLIER_PAYMENT_CASH -> PharmaTheme.extendedColors.critical
    SimFinancialEntryType.SALE_CREDIT,
    SimFinancialEntryType.SUPPLIER_INVOICE -> PharmaTheme.extendedColors.warning
}
