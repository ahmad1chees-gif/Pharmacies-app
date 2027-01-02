package com.example.ui.modules.finance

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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ContextualOriginBar
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaModalBottomSheet
import com.example.ui.components.PharmaPageHeader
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
    CUSTOMERS("العملاء والذمم", "fin_tab_customers"),
    LEDGER("الحركات والقيود", "fin_tab_ledger"),
    EXPENSES("المصروفات التشغيلية", "fin_tab_expenses"),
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
@OptIn(ExperimentalLayoutApi::class)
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
    var collectPreselectedCustomerId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddCustomerDialog by rememberSaveable { mutableStateOf(false) }
    var selectedCustomerLedgerId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCustomerStatementSheet by rememberSaveable { mutableStateOf(false) }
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
            !showAddCustomerDialog &&
            selectedCustomerLedgerId == null &&
            !showCustomerStatementSheet &&
            paySupplierId == null
    ) {
        selectedTabName = FinanceTab.OVERVIEW.name
    }

    val finance = remember(state) { SimulationSelectors.financeSummary(state) }
    val customerSummaries = remember(state) { SimulationSelectors.allCustomerSummaries(state) }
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

    val ambientWash = remember(extended) {
        Brush.verticalGradient(colors = listOf(extended.ambientGlow, Color.Transparent))
    }
    val heroGradient = remember(extended.heroStart, extended.heroEnd) {
        Brush.linearGradient(colors = listOf(extended.heroStart, extended.heroEnd))
    }
    val fontScale = LocalDensity.current.fontScale

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_07")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(ambientWash)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            PharmaPageHeader(
                title = "الإدارة المالية",
                subtitle = "ملخص الإيرادات والتكلفة، القيود، المصروفات التجريبية المعزولة، والذمم",
                leadingEmoji = WorkspaceModule.FINANCE.emoji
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

                        // Focal Executive Hero highlighting Net Sales & Shift Liquidity
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = PharmaTheme.shapes.large,
                                color = extended.heroEnd,
                                border = BorderStroke(1.dp, extended.heroBorder),
                                shadowElevation = PharmaTheme.elevation.hero
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(heroGradient)
                                ) {
                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                    ) {
                                        val wideHero = maxWidth >= 600.dp
                                        val netSalesBlock: @Composable (Modifier) -> Unit = { m ->
                                            Column(
                                                modifier = m.testTag("fin_kpi_net_sales"),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(PharmaTheme.shapes.small)
                                                            .background(extended.heroIconSurface),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.TrendingUp,
                                                            contentDescription = null,
                                                            tint = extended.heroOnSurface,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = "صافي المبيعات",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = extended.heroOnSurfaceMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = SimulationCalculators.formatIqd(finance.netSalesIqd),
                                                    style = PharmaNumericStyles.kpiHero,
                                                    color = extended.heroOnSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Surface(
                                                        shape = PharmaTheme.shapes.extraSmall,
                                                        color = extended.heroIconSurface
                                                    ) {
                                                        Text(
                                                            text = "خصم: ${SimulationCalculators.formatIqd(finance.discountsIqd)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = extended.heroOnSurface,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                    Surface(
                                                        shape = PharmaTheme.shapes.extraSmall,
                                                        color = extended.heroPositivePill
                                                    ) {
                                                        Text(
                                                            text = "الربح الإجمالي: ${SimulationCalculators.formatIqd(finance.estimatedGrossProfitIqd)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = extended.heroOnSurface,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        val liquidityBlock: @Composable (Modifier) -> Unit = { m ->
                                            Column(
                                                modifier = m,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(PharmaTheme.shapes.small)
                                                            .background(extended.heroIconSurface),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.AccountBalanceWallet,
                                                            contentDescription = null,
                                                            tint = extended.heroOnSurface,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = "السيولة النقدية بالوردية",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = extended.heroOnSurfaceMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = SimulationCalculators.formatIqd(finance.activeShiftCashBoxIqd),
                                                    style = PharmaNumericStyles.kpiValue,
                                                    color = extended.heroOnSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "نقد المبيعات: ${SimulationCalculators.formatIqd(finance.cashSalesNetIqd)} • بطاقة: ${SimulationCalculators.formatIqd(finance.cardSalesNetIqd)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = extended.heroOnSurfaceMuted,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (wideHero) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(IntrinsicSize.Max),
                                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                netSalesBlock(Modifier.weight(1.25f))
                                                VerticalDivider(
                                                    color = extended.heroOnSurfaceMuted.copy(alpha = 0.25f),
                                                    modifier = Modifier.fillMaxHeight()
                                                )
                                                liquidityBlock(Modifier.weight(1f))
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                netSalesBlock(Modifier.fillMaxWidth())
                                                HorizontalDivider(color = extended.heroOnSurfaceMuted.copy(alpha = 0.25f))
                                                liquidityBlock(Modifier.fillMaxWidth())
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Quick Actions (kept directly under the focal hero card for immediate above-the-fold access)
                        item {
                            StructuredFormSection(
                                title = "الإجراءات المالية السريعة",
                                subtitle = "تحديث مباشر لذمم العملاء والموردين وبنود المصروفات التجريبية"
                            ) {
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val stackButtons = maxWidth < 360.dp || fontScale >= 1.2f
                                    if (stackButtons) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { showCollectDialog = true },
                                                enabled = finance.customerReceivablesIqd > 0,
                                                shape = PharmaTheme.shapes.small,
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fin_collect_ar_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Payments,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("تحصيل ذمة عميل", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            OutlinedButton(
                                                onClick = { showExpenseDialog = true },
                                                shape = PharmaTheme.shapes.small,
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fin_add_expense_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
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
                                                shape = PharmaTheme.shapes.small,
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("fin_collect_ar_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Payments,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("تحصيل ذمة عميل", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            OutlinedButton(
                                                onClick = { showExpenseDialog = true },
                                                shape = PharmaTheme.shapes.small,
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("fin_add_expense_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("مصروف تجريبي", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Equal-height AR / AP / COGS / Isolated Demo Expenses KPI Grid
                        item {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val kpiCells: List<@Composable (Modifier) -> Unit> = listOf(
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
                                    },
                                    { m ->
                                        KpiStripCell(
                                            label = "مصروفات تجريبية (معزولة)",
                                            value = SimulationCalculators.formatIqd(demoExpensesTotal),
                                            supportingText = "${state.demoExpenses.size} بند توضيحي منفصل",
                                            accentColor = extended.warning,
                                            icon = Icons.Outlined.ReceiptLong,
                                            modifier = m.testTag("fin_kpi_demo_expenses")
                                        )
                                    }
                                )
                                val cols = if (maxWidth >= 840.dp) 4 else 2
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    kpiCells.chunked(cols).forEach { rowCells ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(IntrinsicSize.Max),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowCells.forEach { cell ->
                                                cell(Modifier.weight(1f).fillMaxHeight())
                                            }
                                            repeat(cols - rowCells.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Structured Revenue / Cost / Liquidity Summary with framed isolated demo expenses
                        item {
                            StructuredFormSection(
                                title = "ملخص الإيرادات والتكلفة والسيولة",
                                subtitle = "مشتق لحظياً من العمليات المسجلة مع فصل المصروفات التجريبية"
                            ) {
                                FinanceSummaryRow("إجمالي المبيعات قبل الخصم", SimulationCalculators.formatIqd(finance.grossSalesIqd), scheme.onSurface)
                                FinanceSummaryRow("إجمالي الخصومات التوضيحية", SimulationCalculators.formatIqd(finance.discountsIqd), extended.warning)
                                FinanceSummaryRow("إجمالي المرتجعات", SimulationCalculators.formatIqd(finance.returnsIqd), extended.critical)
                                FinanceFramedHighlightRow(
                                    label = "صافي المبيعات",
                                    value = SimulationCalculators.formatIqd(finance.netSalesIqd),
                                    containerColor = scheme.primaryContainer.copy(alpha = 0.28f),
                                    borderColor = scheme.primary.copy(alpha = 0.18f),
                                    valueColor = scheme.primary
                                )
                                HorizontalDivider(color = extended.divider)
                                FinanceSummaryRow("صافي النقدي من المبيعات", SimulationCalculators.formatIqd(finance.cashSalesNetIqd), scheme.onSurface)
                                FinanceSummaryRow("صافي البطاقة (توضيحي)", SimulationCalculators.formatIqd(finance.cardSalesNetIqd), scheme.onSurface)
                                FinanceFramedHighlightRow(
                                    label = "النقد المتوقع بصندوق الوردية النشطة",
                                    value = SimulationCalculators.formatIqd(finance.activeShiftCashBoxIqd),
                                    containerColor = scheme.secondaryContainer.copy(alpha = 0.34f),
                                    borderColor = scheme.secondary.copy(alpha = 0.20f),
                                    valueColor = scheme.secondary
                                )
                                HorizontalDivider(color = extended.divider)
                                FinanceSummaryRow("مصروفات نقدية (تؤثر على الصندوق)", SimulationCalculators.formatIqd(finance.operatingExpensesCashIqd), extended.critical)
                                FinanceSummaryRow("مصروفات غير نقدية (بطاقة / تحويل)", SimulationCalculators.formatIqd(finance.operatingExpensesNonCashIqd), extended.warning)
                                if (finance.cashInTotalIqd > 0 || finance.cashDropTotalIqd > 0) {
                                    FinanceSummaryRow("إيداعات الصندوق (Cash In)", SimulationCalculators.formatIqd(finance.cashInTotalIqd), scheme.primary)
                                    FinanceSummaryRow("سحوبات الصندوق (Cash Drop)", SimulationCalculators.formatIqd(finance.cashDropTotalIqd), extended.warning)
                                }
                                FinanceFramedHighlightRow(
                                    label = "إجمالي المصروفات التشغيلية",
                                    value = SimulationCalculators.formatIqd(finance.operatingExpensesTotalIqd),
                                    containerColor = extended.warningContainer.copy(alpha = 0.38f),
                                    borderColor = extended.warning.copy(alpha = 0.24f),
                                    valueColor = extended.warning,
                                    labelColor = extended.onWarningContainer,
                                    badgeLabel = "صافي النتيجة التشغيلية: ${SimulationCalculators.formatIqd(finance.netOperatingProfitIqd)}",
                                    badgeTone = if (finance.netOperatingProfitIqd >= 0) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                                )
                            }
                        }
                    }
                    FinanceTab.CUSTOMERS -> {
                        item {
                            FinanceCustomersSummaryHeader(
                                customerCount = customerSummaries.size,
                                totalReceivablesIqd = finance.customerReceivablesIqd,
                                onAddCustomerClick = { showAddCustomerDialog = true }
                            )
                        }
                        item {
                            FinanceCustomersTable(
                                summaries = customerSummaries,
                                onSelectCustomer = { selectedCustomerLedgerId = it }
                            )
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
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp)
                                            .padding(bottom = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SimPeriodFilter.entries.forEach { p ->
                                            val selected = p == periodFilter
                                            FilterChip(
                                                selected = selected,
                                                onClick = { periodName = p.name },
                                                label = {
                                                    Text(
                                                        p.labelAr,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = scheme.primaryContainer,
                                                    selectedLabelColor = scheme.primary
                                                ),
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
                            title = "المصروفات التشغيلية الفعلية",
                            subtitle = "المصروف النقدي يخصم من درج الوردية النشطة، وغير النقدي (بطاقة / تحويل) يُسجل في التقارير دون تعديل الصندوق."
                        ) {
                            FinanceFramedHighlightRow(
                                label = "إجمالي المصروفات التشغيلية",
                                value = SimulationCalculators.formatIqd(demoExpensesTotal),
                                containerColor = extended.warningContainer.copy(alpha = 0.36f),
                                borderColor = extended.warning.copy(alpha = 0.24f),
                                valueColor = extended.warning,
                                labelColor = extended.onWarningContainer,
                                badgeLabel = "نقدي: ${SimulationCalculators.formatIqd(finance.operatingExpensesCashIqd)} • غير نقدي: ${SimulationCalculators.formatIqd(finance.operatingExpensesNonCashIqd)}",
                                badgeTone = BusinessStatusTone.WARNING
                            )
                            Button(
                                onClick = { showExpenseDialog = true },
                                shape = PharmaTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fin_expenses_tab_add")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("تسجيل مصروف تشغيلي فعلي")
                            }
                        }
                    }
                    item {
                        PharmaDataTable(
                            items = state.demoExpenses,
                            keyOf = { it.id },
                            emptyTitle = "لا توجد مصروفات مسجلة",
                            emptyMessage = "أضف مصروفاً فعلياً وحدد طريقة الدفع لمحاكاة أثره في الصندوق والربحية.",
                            columns = listOf(
                                PharmaTableColumn("الرقم", weight = 1.0f) { exp ->
                                    Column {
                                        Text(exp.expenseNumber, style = PharmaNumericStyles.tableAmount)
                                        Text(if (exp.isActualExpense) "فعلي" else "تقديري", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    }
                                },
                                PharmaTableColumn("البند والدفع", weight = 2.0f) { exp ->
                                    Column {
                                        Text(exp.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val shiftCode = exp.shiftId?.let { id -> state.shifts.firstOrNull { it.id == id }?.shiftCode }
                                        val meta = buildList {
                                            add(exp.category.labelAr)
                                            add(exp.paymentMethod.labelAr)
                                            if (shiftCode != null) add(shiftCode)
                                            if (exp.actorName.isNotBlank()) add(exp.actorName)
                                            if (exp.timestampLabel.isNotBlank()) add(exp.timestampLabel)
                                        }.joinToString(" • ")
                                        Text(meta, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                },
                                PharmaTableColumn("المبلغ", weight = 1.0f, alignEnd = true) { exp ->
                                    Text(
                                        SimulationCalculators.formatIqd(exp.amountIqd),
                                        style = PharmaNumericStyles.tableAmount,
                                        color = if (exp.paymentMethod.affectsCashDrawer) extended.critical else extended.warning
                                    )
                                }
                            ),
                            compactRowContent = { exp ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exp.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${exp.expenseNumber} • ${exp.category.labelAr} • ${exp.paymentMethod.labelAr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        SimulationCalculators.formatIqd(exp.amountIqd),
                                        style = PharmaNumericStyles.tableAmount,
                                        color = if (exp.paymentMethod.affectsCashDrawer) extended.critical else extended.warning
                                    )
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ذمم العملاء المفتوحة (AR)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(SimulationCalculators.formatIqd(finance.customerReceivablesIqd), style = PharmaNumericStyles.tableAmount, color = scheme.primary)
                                }
                                OutlinedButton(
                                    onClick = { showCollectDialog = true },
                                    enabled = finance.customerReceivablesIqd > 0,
                                    shape = PharmaTheme.shapes.small,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("تحصيل نقدي", maxLines = 1) }
                            }
                            OutlinedButton(
                                onClick = { showCustomerStatementSheet = true },
                                shape = PharmaTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("fin_customer_statement_button")
                            ) {
                                Text("كشف حركة ذمم العملاء (تجريبي)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            HorizontalDivider(color = extended.divider)
                            state.suppliers.forEach { sup ->
                                val outstanding = SimulationSelectors.supplierOutstandingIqd(state, sup.id)
                                val unallocated = SimulationSelectors.unallocatedSupplierPaymentsIqd(state, sup.id)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(sup.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                                        shape = PharmaTheme.shapes.small,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("fin_pay_sup_${sup.id}")
                                    ) { Text("سداد", maxLines = 1) }
                                }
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

    if (showAddCustomerDialog) {
        AddCustomerDialog(
            onDismiss = { showAddCustomerDialog = false },
            onSubmit = { action ->
                val res = dispatchWithFeedback(action)
                if (res is SimActionResult.Accepted) showAddCustomerDialog = false
                res
            }
        )
    }

    val selectedCustomerSummary = remember(customerSummaries, selectedCustomerLedgerId) {
        selectedCustomerLedgerId?.let { id -> customerSummaries.firstOrNull { it.customer.id == id } }
    }
    if (selectedCustomerSummary != null) {
        CustomerLedgerSheet(
            state = state,
            summary = selectedCustomerSummary,
            onDismiss = { selectedCustomerLedgerId = null },
            onCollectClick = { cid ->
                selectedCustomerLedgerId = null
                collectPreselectedCustomerId = cid
                showCollectDialog = true
            }
        )
    }

    if (showCollectDialog) {
        val collectEventId = rememberSaveable(collectPreselectedCustomerId) {
            "ui_fin_collect_${System.nanoTime()}"
        }
        CollectCustomerDebtDialog(
            customerSummaries = customerSummaries,
            preselectedCustomerId = collectPreselectedCustomerId,
            onDismiss = {
                showCollectDialog = false
                collectPreselectedCustomerId = null
            },
            onSubmit = { customerId, amount, method, note ->
                val res = dispatchWithFeedback(
                    SimulationAction.CollectCustomerDebt(
                        eventId = collectEventId,
                        amountIqd = amount,
                        note = note,
                        customerId = customerId,
                        paymentMethod = method
                    )
                )
                if (res is SimActionResult.Accepted) {
                    showCollectDialog = false
                    collectPreselectedCustomerId = null
                }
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
    if (showCustomerStatementSheet) {
        CustomerArStatementSheet(
            state = state,
            receivablesIqd = finance.customerReceivablesIqd,
            onDismiss = { showCustomerStatementSheet = false }
        )
    }
}

@Composable
private fun CustomerArStatementSheet(
    state: SimulationState,
    receivablesIqd: Int,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val arEntries = remember(state.financialEntries) {
        state.financialEntries.filter {
            it.type == SimFinancialEntryType.SALE_CREDIT ||
                it.type == SimFinancialEntryType.SALE_REFUND_CREDIT ||
                it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CASH ||
                it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CARD
        }.reversed()
    }
    val totalCreditSales = remember(arEntries) {
        arEntries.filter { it.type == SimFinancialEntryType.SALE_CREDIT }.sumOf { it.amountIqd }
    }
    val totalCredits = remember(arEntries) {
        arEntries.filter {
            it.type == SimFinancialEntryType.SALE_REFUND_CREDIT ||
                it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CASH ||
                it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CARD
        }.sumOf { it.amountIqd }
    }
    val computedBalance = (totalCreditSales - totalCredits).coerceAtLeast(0)

    PharmaModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("fin_customer_statement_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "كشف حركة ذمم العملاء (تجريبي)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            PharmaInlineBanner(
                message = "ملخص تجميعي مشتق من مبيعات الآجل ومرتجعاتها وتحصيلات النقد داخل هذه الجلسة فقط (بدون حسابات عملاء اسمية منفصلة).",
                tone = BusinessStatusTone.INFO
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiStripCell(
                    label = "إجمالي الآجل",
                    value = SimulationCalculators.formatIqd(totalCreditSales),
                    supportingText = "مبيعات آجلة",
                    accentColor = extended.warning,
                    modifier = Modifier.weight(1f)
                )
                KpiStripCell(
                    label = "المحصّل / المرتجع",
                    value = SimulationCalculators.formatIqd(totalCredits),
                    supportingText = "يُخصم من الذمة",
                    accentColor = extended.success,
                    modifier = Modifier.weight(1f)
                )
            }
            Surface(
                shape = PharmaTheme.shapes.small,
                color = scheme.primaryContainer.copy(alpha = 0.25f),
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, scheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الرصيد القائم المطابق (AR)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = SimulationCalculators.formatIqd(receivablesIqd),
                        style = PharmaNumericStyles.tableAmount,
                        color = scheme.primary,
                        modifier = Modifier.testTag("fin_customer_statement_balance")
                    )
                }
            }
            if (computedBalance != receivablesIqd) {
                Text(
                    text = "ملاحظة مطابقة: الرصيد المحسوب من القيود ${SimulationCalculators.formatIqd(computedBalance)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.warning
                )
            }
            HorizontalDivider(color = extended.divider)
            if (arEntries.isEmpty()) {
                Text(
                    text = "لا توجد حركات بيع آجل أو تحصيل مسجلة بعد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            } else {
                arEntries.forEach { entry ->
                    val isDebit = entry.type == SimFinancialEntryType.SALE_CREDIT
                    val sign = if (isDebit) "+" else "-"
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = extended.subtleSurface.copy(alpha = 0.55f),
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.type.labelAr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    entry.note.ifBlank { entry.referenceId },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BusinessStatusChip(
                                label = "$sign${SimulationCalculators.formatIqd(entry.amountIqd)}",
                                tone = if (isDebit) BusinessStatusTone.WARNING else BusinessStatusTone.SUCCESS
                            )
                        }
                    }
                }
            }
            Button(
                onClick = onDismiss,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("إغلاق الكشف") }
        }
    }
}

@Composable
private fun entryAmountTone(type: SimFinancialEntryType) = when (type) {
    SimFinancialEntryType.SALE_CASH,
    SimFinancialEntryType.SALE_CARD,
    SimFinancialEntryType.CUSTOMER_COLLECTION_CASH,
    SimFinancialEntryType.CUSTOMER_COLLECTION_CARD,
    SimFinancialEntryType.CASH_IN,
    SimFinancialEntryType.OPENING_CASH -> MaterialTheme.colorScheme.primary
    SimFinancialEntryType.SALE_REFUND_CASH,
    SimFinancialEntryType.SALE_REFUND_CARD,
    SimFinancialEntryType.SALE_REFUND_CREDIT,
    SimFinancialEntryType.OPERATING_EXPENSE_CASH,
    SimFinancialEntryType.CASH_DROP,
    SimFinancialEntryType.SUPPLIER_PAYMENT_CASH -> PharmaTheme.extendedColors.critical
    SimFinancialEntryType.SUPPLIER_RETURN_CREDIT -> MaterialTheme.colorScheme.secondary
    SimFinancialEntryType.SALE_CREDIT,
    SimFinancialEntryType.OPERATING_EXPENSE_NON_CASH,
    SimFinancialEntryType.SUPPLIER_INVOICE -> PharmaTheme.extendedColors.warning
}
