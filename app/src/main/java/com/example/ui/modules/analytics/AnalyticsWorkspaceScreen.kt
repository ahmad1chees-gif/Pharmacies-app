package com.example.ui.modules.analytics

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimExecutiveAnalyticsBundle
import com.example.simulation.engine.SimLowStockItem
import com.example.simulation.engine.SimRxTopMedicineRow
import com.example.simulation.engine.SimShiftAnalyticsRow
import com.example.simulation.engine.SimSupplierPerformanceRow
import com.example.simulation.engine.SimulationR5Selectors
import com.example.simulation.model.SimShiftStatus
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaResponsiveKpiGrid
import com.example.ui.components.PharmaSectionHeader
import com.example.ui.components.PharmaTabItem
import com.example.ui.components.PharmaTabStrip
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection
import com.example.ui.navigation.WorkspaceModule

private enum class AnalyticsTab(val labelAr: String, val testTag: String) {
    OVERVIEW("نظرة عامة", "ana_tab_overview"),
    SALES("المبيعات والأصناف", "ana_tab_sales"),
    INVENTORY("المخزون والمشتريات", "ana_tab_inventory"),
    FINANCE("المالية والمصروفات", "ana_tab_finance"),
    SHIFTS_RX("الورديات والوصفات", "ana_tab_shifts_rx")
}

private enum class ReportPreviewMode { DAILY, CUMULATIVE }

/**
 * Operational Module 10 (Analytics & Reporting) for Phase R5.
 *
 * Strictly derived from [SimulationState] via [SimulationR5Selectors.buildAnalyticsBundle].
 * Every KPI matches the Admin Dashboard & Financial module with zero parallel sources of truth.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsWorkspaceScreen(
    state: SimulationState,
    onOpenModule: (WorkspaceModule) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var selectedTabName by rememberSaveable { mutableStateOf(AnalyticsTab.OVERVIEW.name) }
    val selectedTab = AnalyticsTab.entries.firstOrNull { it.name == selectedTabName } ?: AnalyticsTab.OVERVIEW
    var activeMetricDetail by remember { mutableStateOf<AnalyticsMetricDetail?>(null) }
    var activeReportMode by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(
        enabled = selectedTab != AnalyticsTab.OVERVIEW &&
            activeMetricDetail == null &&
            activeReportMode == null
    ) {
        selectedTabName = AnalyticsTab.OVERVIEW.name
    }

    val bundle = remember(state) { SimulationR5Selectors.buildAnalyticsBundle(state) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_10")
    ) {
        // Unified Page Header pinned at top with edge-aligned 16dp horizontal padding
        PharmaPageHeader(
            title = "التحليلات والتقارير",
            subtitle = "مؤشرات حية مترابطة مع لوحة التحكم والمالية والمخزون والورديات",
            leadingEmoji = WorkspaceModule.ANALYTICS.emoji,
            statusBadge = { BusinessStatusChip(label = "تحديث حي", tone = BusinessStatusTone.SUCCESS) },
            actions = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { activeReportMode = ReportPreviewMode.DAILY.name },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ana_preview_daily_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("التقرير اليومي", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { activeReportMode = ReportPreviewMode.CUMULATIVE.name },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ana_preview_cumulative_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("التقرير التراكمي", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        )

        // Full-bleed pinned PharmaTabStrip matching all other 9 operational modules
        PharmaTabStrip(
            tabs = AnalyticsTab.entries.map { PharmaTabItem(id = it.name, label = it.labelAr, testTag = it.testTag) },
            selectedTabId = selectedTab.name,
            onSelectTab = { selectedTabName = it },
            modifier = Modifier.testTag("ana_pinned_tab_strip")
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = spacing.maxWorkspaceWidth)
                .align(Alignment.CenterHorizontally)
                .testTag("analytics_lazy_column"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                AnalyticsTab.OVERVIEW -> item("overview_body") {
                    OverviewTabBody(
                        bundle = bundle,
                        onShowDetail = { activeMetricDetail = it },
                        onOpenModule = onOpenModule
                    )
                }
                AnalyticsTab.SALES -> item("sales_body") {
                    SalesTabBody(
                        bundle = bundle,
                        onShowDetail = { activeMetricDetail = it },
                        onOpenModule = onOpenModule
                    )
                }
                AnalyticsTab.INVENTORY -> item("inventory_body") {
                    InventoryAndPurchasingTabBody(
                        bundle = bundle,
                        onShowDetail = { activeMetricDetail = it },
                        onOpenModule = onOpenModule
                    )
                }
                AnalyticsTab.FINANCE -> item("finance_body") {
                    FinanceAndExpensesTabBody(
                        bundle = bundle,
                        onShowDetail = { activeMetricDetail = it },
                        onOpenModule = onOpenModule
                    )
                }
                AnalyticsTab.SHIFTS_RX -> item("shifts_rx_body") {
                    ShiftsAndRxTabBody(
                        bundle = bundle,
                        onShowDetail = { activeMetricDetail = it },
                        onOpenModule = onOpenModule
                    )
                }
            }

            // Permanent honest disclaimer footer (clean pharmacist-facing Arabic copy)
            item("footer_disclaimer") {
                PharmaInlineBanner(
                    message = "جميع المؤشرات والرسوم البيانية أعلاه تُحسب فورياً من بيانات المحاكاة المحلية ولا تمثل بيانات مالية أو محاسبية قانونية أو فعلية.",
                    tone = BusinessStatusTone.INFO,
                    title = "تنويه شفافية"
                )
            }
        }
    }

    activeMetricDetail?.let { detail ->
        MetricDetailDialog(
            detail = detail,
            onDismiss = { activeMetricDetail = null }
        )
    }

    activeReportMode?.let { modeName ->
        val mode = ReportPreviewMode.entries.firstOrNull { it.name == modeName } ?: ReportPreviewMode.DAILY
        val report = if (mode == ReportPreviewMode.DAILY) bundle.dailyReport else bundle.cumulativeReport
        val docCode = if (mode == ReportPreviewMode.DAILY) "RPT-DAY-${state.currentDateLabel}" else "RPT-CUM-${state.currentDateLabel}"
        PeriodReportPreviewDialog(
            report = report,
            dateLabel = state.currentDateLabel,
            docCode = docCode,
            isDailySelected = mode == ReportPreviewMode.DAILY,
            onSelectPeriod = { selectDaily ->
                activeReportMode = if (selectDaily) ReportPreviewMode.DAILY.name else ReportPreviewMode.CUMULATIVE.name
            },
            onDismiss = { activeReportMode = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverviewTabBody(
    bundle: SimExecutiveAnalyticsBundle,
    onShowDetail: (AnalyticsMetricDetail) -> Unit,
    onOpenModule: (WorkspaceModule) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val comp = bundle.salesComparison

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Responsive KPI Grid (2 cols on compact/medium, 4 cols on expanded tablets)
        PharmaResponsiveKpiGrid(
            compactColumns = 2,
            mediumColumns = 2,
            expandedColumns = 4,
            items = listOf(
                { m ->
                    AnalyticsMetricTile(
                        label = "صافي مبيعات اليوم الحي",
                        value = SimulationCalculators.formatIqd(bundle.coreAnalytics.liveTodayNetSalesIqd),
                        subtitle = "${bundle.coreAnalytics.invoiceCount} فواتير كلية",
                        accentColor = scheme.primary,
                        modifier = m,
                        testTag = "ana_kpi_live_sales",
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "صافي مبيعات اليوم الحي",
                                    primaryValue = SimulationCalculators.formatIqd(bundle.coreAnalytics.liveTodayNetSalesIqd),
                                    formulaAr = "مجموع فواتير اليوم الحي (بعد الخصم) مطروحاً منها مرتجعات اليوم الحي. مطابقة تماماً لمؤشر لوحة التحكم.",
                                    sourceLabelAr = "المصدر: ملخص المبيعات اليومي",
                                    breakdown = listOf(
                                        "صافي المبيعات التراكمي" to SimulationCalculators.formatIqd(bundle.finance.netSalesIqd),
                                        "إجمالي المرتجعات التراكمي" to SimulationCalculators.formatIqd(bundle.finance.returnsIqd),
                                        "متوسط الفاتورة" to SimulationCalculators.formatIqd(bundle.coreAnalytics.averageInvoiceIqd)
                                    )
                                )
                            )
                        }
                    )
                },
                { m ->
                    AnalyticsMetricTile(
                        label = "قيمة المخزون المتاح",
                        value = SimulationCalculators.formatIqd(bundle.coreAnalytics.sellableInventoryValueIqd),
                        subtitle = "${bundle.stockBuckets.available} علبة صالحة",
                        accentColor = extended.success,
                        modifier = m,
                        testTag = "ana_kpi_inventory_value",
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "قيمة المخزون المتاح للبيع",
                                    primaryValue = SimulationCalculators.formatIqd(bundle.coreAnalytics.sellableInventoryValueIqd),
                                    formulaAr = "مجموع (الكمية المتاحة الصالحة للصرف × تكلفة الوحدة الفعلية) لكل الدفعات المؤهلة FEFO.",
                                    sourceLabelAr = "المصدر: أرصدة الدفعات المتاحة",
                                    breakdown = listOf(
                                        "متاح للبيع" to "${bundle.stockBuckets.available} علبة",
                                        "محجوز" to "${bundle.stockBuckets.reserved} علبة",
                                        "تالف" to "${bundle.stockBuckets.damaged} علبة",
                                        "معزول/محجور" to "${bundle.stockBuckets.isolated} علبة"
                                    )
                                )
                            )
                        }
                    )
                },
                { m ->
                    AnalyticsMetricTile(
                        label = "مجمل الربح التقديري",
                        value = SimulationCalculators.formatIqd(bundle.finance.estimatedGrossProfitIqd),
                        subtitle = "صافي المبيعات - COGS",
                        accentColor = scheme.primary,
                        modifier = m,
                        testTag = "ana_kpi_gross_profit",
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "مجمل الربح التقديري (تراكمي)",
                                    primaryValue = SimulationCalculators.formatIqd(bundle.finance.estimatedGrossProfitIqd),
                                    formulaAr = "صافي المبيعات التراكمي مطروحاً منه التكلفة التقديرية للبضاعة المباعة (COGS). لا يُخصم منه المصروف التجريبي المعزول.",
                                    sourceLabelAr = "المصدر: الملخص المالي التقديري",
                                    breakdown = listOf(
                                        "صافي المبيعات" to SimulationCalculators.formatIqd(bundle.finance.netSalesIqd),
                                        "COGS التقديري" to SimulationCalculators.formatIqd(bundle.finance.estimatedCogsIqd),
                                        "المصروف التجريبي (معزول)" to SimulationCalculators.formatIqd(bundle.demoExpensesTotalIqd)
                                    ),
                                    noteAr = "المصروفات التشغيلية التجريبية معزولة عمداً ولا تُخلط بصندوق البيع أو مجمل الربح."
                                )
                            )
                        }
                    )
                },
                { m ->
                    AnalyticsMetricTile(
                        label = "نسبة صرف الوصفات",
                        value = "${bundle.rxAnalytics.dispensedRatePercent}%",
                        subtitle = "${bundle.rxAnalytics.stats.dispensedCount} من ${bundle.rxAnalytics.stats.totalCount} وصفة",
                        accentColor = extended.warning,
                        modifier = m,
                        testTag = "ana_kpi_rx_rate",
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "معدل إنجاز وصرف الوصفات",
                                    primaryValue = "${bundle.rxAnalytics.dispensedRatePercent}%",
                                    formulaAr = "(عدد الوصفات بحالة مصروف ÷ إجمالي الوصفات) × 100.",
                                    sourceLabelAr = "المصدر: إحصاءات الوصفات",
                                    breakdown = listOf(
                                        "جديدة" to "${bundle.rxAnalytics.stats.newCount}",
                                        "قيد المراجعة" to "${bundle.rxAnalytics.stats.underReviewCount}",
                                        "معتمدة بانتظار الصرف" to "${bundle.rxAnalytics.stats.approvedCount}",
                                        "مصروفة" to "${bundle.rxAnalytics.stats.dispensedCount}",
                                        "مرفوضة" to "${bundle.rxAnalytics.stats.rejectedCount}"
                                    )
                                )
                            )
                        }
                    )
                }
            )
        )

        // Daily Sales Trend Chart + Honest Baseline Comparison
        StructuredFormSection(
            title = "منحنى المبيعات اليومي (أيام مرجعية vs اليوم الحي)",
            subtitle = comp.noteAr
        ) {
            DailySalesTrendCanvasChart(points = bundle.coreAnalytics.dailySeries)
            Surface(
                shape = PharmaTheme.shapes.small,
                color = if (comp.hasSufficientComparison) extended.subtleSurface else extended.warningContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, extended.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (comp.hasSufficientComparison) {
                            "متوسط ${comp.historicalBaselineDaysCount} أيام سابقة: ${SimulationCalculators.formatIqd(comp.historicalBaselineAvgIqd)}"
                        } else {
                            "بيانات مرجعية غير كافية لإجراء مقارنة"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurface
                    )
                    comp.varianceVsBaselineIqd?.let { diff ->
                        val sign = if (diff >= 0) "+" else ""
                        BusinessStatusChip(
                            label = "الفرق: $sign${SimulationCalculators.formatIqd(diff)}",
                            tone = if (diff >= 0) BusinessStatusTone.SUCCESS else BusinessStatusTone.WARNING
                        )
                    }
                }
            }
        }

        // Cross-navigation quick links
        StructuredFormSection(
            title = "روابط التحقق السريع مع الأقسام المصدر",
            subtitle = "افتح أي قسم تشغيلي لمطابقة السجلات الفعلية التي بُنيت عليها المؤشرات"
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val links = listOf(
                    WorkspaceModule.ADMIN to "لوحة التحكم",
                    WorkspaceModule.POS to "نقطة البيع",
                    WorkspaceModule.INVENTORY to "المخزون",
                    WorkspaceModule.FINANCE to "المالية",
                    WorkspaceModule.DIGITAL_OFFICE to "المكتب الرقمي"
                )
                links.forEach { (mod, label) ->
                    OutlinedButton(
                        onClick = { onOpenModule(mod) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ana_link_${mod.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(label, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesTabBody(
    bundle: SimExecutiveAnalyticsBundle,
    onShowDetail: (AnalyticsMetricDetail) -> Unit,
    onOpenModule: (WorkspaceModule) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val mixTotal = bundle.paymentMix.sumOf { it.amountIqd }.coerceAtLeast(1)
    val maxMoved = bundle.coreAnalytics.topMovers.maxOfOrNull { it.netSoldPacks }?.coerceAtLeast(1) ?: 1

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PharmaResponsiveKpiGrid(
            compactColumns = 2,
            mediumColumns = 2,
            expandedColumns = 2,
            items = listOf(
                { m ->
                    AnalyticsMetricTile(
                        label = "إجمالي المبيعات (قبل الخصم)",
                        value = SimulationCalculators.formatIqd(bundle.finance.grossSalesIqd),
                        subtitle = "خصومات: ${SimulationCalculators.formatIqd(bundle.finance.discountsIqd)}",
                        accentColor = scheme.primary,
                        modifier = m,
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "تفصيل المبيعات والخصومات والمرتجعات",
                                    primaryValue = SimulationCalculators.formatIqd(bundle.finance.netSalesIqd),
                                    formulaAr = "صافي المبيعات = الإجمالي - الخصومات - المرتجعات.",
                                    sourceLabelAr = "المصدر: الملخص المالي التقديري",
                                    breakdown = listOf(
                                        "إجمالي المبيعات" to SimulationCalculators.formatIqd(bundle.finance.grossSalesIqd),
                                        "الخصومات" to SimulationCalculators.formatIqd(bundle.finance.discountsIqd),
                                        "المرتجعات" to SimulationCalculators.formatIqd(bundle.finance.returnsIqd),
                                        "صافي المبيعات" to SimulationCalculators.formatIqd(bundle.finance.netSalesIqd)
                                    )
                                )
                            )
                        }
                    )
                },
                { m ->
                    AnalyticsMetricTile(
                        label = "متوسط قيمة الفاتورة",
                        value = SimulationCalculators.formatIqd(bundle.coreAnalytics.averageInvoiceIqd),
                        subtitle = "${bundle.coreAnalytics.invoiceCount} فواتير",
                        accentColor = extended.success,
                        modifier = m,
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "متوسط قيمة الفاتورة",
                                    primaryValue = SimulationCalculators.formatIqd(bundle.coreAnalytics.averageInvoiceIqd),
                                    formulaAr = "مجموع صافي الفواتير ÷ عدد الفواتير المصدرة.",
                                    sourceLabelAr = "المصدر: ملخص المبيعات اليومي",
                                    breakdown = listOf("عدد الفواتير" to "${bundle.coreAnalytics.invoiceCount}")
                                )
                            )
                        }
                    )
                }
            )
        )

        StructuredFormSection(title = "توزيع المبيعات حسب طريقة الدفع") {
            bundle.paymentMix.forEachIndexed { idx, slice ->
                val barColor = when (idx) {
                    0 -> extended.success
                    1 -> scheme.primary
                    else -> extended.warning
                }
                ProportionalBarRow(
                    label = slice.labelAr,
                    valueText = SimulationCalculators.formatIqd(slice.amountIqd),
                    ratio = slice.amountIqd.toFloat() / mixTotal.toFloat(),
                    barColor = barColor
                )
            }
        }

        StructuredFormSection(
            title = "الأصناف الأكثر حركة (صافي المباع)",
            subtitle = "مرتبة ديناميكياً حسب صافي العلب المباعة بعد طرح المرتجعات"
        ) {
            bundle.coreAnalytics.topMovers.forEach { mover ->
                ProportionalBarRow(
                    label = mover.tradeName,
                    sublabel = "متاح حالياً: ${mover.sellableStockPacks} علبة",
                    valueText = "${mover.netSoldPacks} علبة",
                    ratio = mover.netSoldPacks.toFloat() / maxMoved.toFloat(),
                    barColor = scheme.primary
                )
            }
            OutlinedButton(
                onClick = { onOpenModule(WorkspaceModule.POS) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("الانتقال إلى نقطة البيع")
            }
        }
    }
}

@Composable
private fun InventoryAndPurchasingTabBody(
    bundle: SimExecutiveAnalyticsBundle,
    onShowDetail: (AnalyticsMetricDetail) -> Unit,
    onOpenModule: (WorkspaceModule) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val totalUnits = bundle.stockBuckets.total.coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PharmaResponsiveKpiGrid(
            compactColumns = 2,
            mediumColumns = 2,
            expandedColumns = 2,
            items = listOf(
                { m ->
                    AnalyticsMetricTile(
                        label = "الأصناف عند/دون حد الطلب",
                        value = "${bundle.lowStockItems.size}",
                        subtitle = "تحتاج متابعة شراء",
                        accentColor = if (bundle.lowStockItems.isEmpty()) extended.success else extended.warning,
                        modifier = m,
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "أصناف تحتاج إعادة تزويد",
                                    primaryValue = "${bundle.lowStockItems.size} أصناف",
                                    formulaAr = "الأدوية التي يكون فيها الرصيد المتاح الصالح للصرف أقل من أو يساوي حد إعادة الطلب.",
                                    sourceLabelAr = "المصدر: تحليل المخزون الفوري",
                                    breakdown = bundle.lowStockItems.map { it.tradeName to "${it.sellablePacks} / حد ${it.reorderLevelPacks}" }
                                )
                            )
                        }
                    )
                },
                { m ->
                    AnalyticsMetricTile(
                        label = "قيمة الدفعات المنتهية (معزولة)",
                        value = SimulationCalculators.formatIqd(bundle.expiredValuationIqd),
                        subtitle = "مستبعدة من البيع",
                        accentColor = extended.critical,
                        modifier = m,
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "قيمة المخزون المنتهي المعزول",
                                    primaryValue = SimulationCalculators.formatIqd(bundle.expiredValuationIqd),
                                    formulaAr = "مجموع (الكمية المعزولة للدفعات المنتهية × تكلفة الوحدة).",
                                    sourceLabelAr = "المصدر: الدفعات المنتهية المعزولة",
                                    breakdown = bundle.batchStatusBreakdown.map { it.status.labelAr to "${it.batchCount} دفعات • ${it.totalUnits} علبة" }
                                )
                            )
                        }
                    )
                }
            )
        )

        StructuredFormSection(title = "توزيع أوعية المخزون الأربعة") {
            ProportionalBarRow("متاح سليم للبيع", "${bundle.stockBuckets.available} علبة", bundle.stockBuckets.available.toFloat() / totalUnits, extended.success)
            ProportionalBarRow("محجوز", "${bundle.stockBuckets.reserved} علبة", bundle.stockBuckets.reserved.toFloat() / totalUnits, scheme.primary)
            ProportionalBarRow("تالف معزول", "${bundle.stockBuckets.damaged} علبة", bundle.stockBuckets.damaged.toFloat() / totalUnits, extended.warning)
            ProportionalBarRow("محجور / منتهي معزول", "${bundle.stockBuckets.isolated} علبة", bundle.stockBuckets.isolated.toFloat() / totalUnits, extended.critical)
        }

        StructuredFormSection(title = "مخاطر انتهاء الصلاحية (النوافذ الزمنية)") {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wideRow = maxWidth >= 460.dp
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    bundle.coreAnalytics.expiryRiskBuckets.forEach { b ->
                        val tone = if (b.maxDays <= 60) BusinessStatusTone.CRITICAL else BusinessStatusTone.WARNING
                        if (wideRow) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "خلال ${b.maxDays} يوماً",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                BusinessStatusChip(label = "${b.batchCount} دفعات • ${b.totalUnits} علبة", tone = tone)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    SimulationCalculators.formatIqd(b.estimatedValueIqd),
                                    style = PharmaNumericStyles.tableAmount,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("خلال ${b.maxDays} يوماً", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                                    Text(SimulationCalculators.formatIqd(b.estimatedValueIqd), style = PharmaNumericStyles.tableAmount, maxLines = 1)
                                }
                                BusinessStatusChip(label = "${b.batchCount} دفعات • ${b.totalUnits} علبة", tone = tone)
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { onOpenModule(WorkspaceModule.INVENTORY) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("مراجعة الدفعات في المخزون")
            }
        }

        if (bundle.lowStockItems.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PharmaSectionHeader(title = "أصناف منخفضة الرصيد")
                val cols = listOf(
                    PharmaTableColumn<SimLowStockItem>("الدواء", 2.2f) { Text(it.tradeName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    PharmaTableColumn<SimLowStockItem>("المتاح", 1f, alignEnd = true) { Text("${it.sellablePacks}", style = PharmaNumericStyles.tableAmount, color = extended.critical) },
                    PharmaTableColumn<SimLowStockItem>("حد الطلب", 1f, alignEnd = true) { Text("${it.reorderLevelPacks}", style = PharmaNumericStyles.tableCell) }
                )
                PharmaDataTable(
                    items = bundle.lowStockItems,
                    columns = cols,
                    keyOf = { it.medicineId },
                    compactRowContent = { item ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.tradeName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text("${item.sellablePacks} / ${item.reorderLevelPacks}", style = PharmaNumericStyles.tableAmount, color = extended.critical)
                        }
                    }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PharmaSectionHeader(
                title = "أداء الموردين والمشتريات (PO / FOC / الذمم)",
                actionLabel = "المشتريات",
                onAction = { onOpenModule(WorkspaceModule.PURCHASING) }
            )
            val cols = listOf(
                PharmaTableColumn<SimSupplierPerformanceRow>("المورد", 1.6f) { Text(it.supplierName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                PharmaTableColumn<SimSupplierPerformanceRow>("الطلبات", 0.6f, alignEnd = true) { Text("${it.poCount}", style = PharmaNumericStyles.tableCell) },
                PharmaTableColumn<SimSupplierPerformanceRow>("مستلم+FOC", 0.9f, alignEnd = true) { Text("${it.receivedPaidPacks}+${it.receivedFocPacks}", style = PharmaNumericStyles.tableCell) },
                PharmaTableColumn<SimSupplierPerformanceRow>("نقداً", 1f, alignEnd = true) { Text(SimulationCalculators.formatIqd(it.cashPaidTotalIqd), style = PharmaNumericStyles.tableAmount) },
                PharmaTableColumn<SimSupplierPerformanceRow>("إشعار دائن", 1f, alignEnd = true) { Text(SimulationCalculators.formatIqd(it.returnCreditsTotalIqd), style = PharmaNumericStyles.tableAmount, color = if (it.returnCreditsTotalIqd > 0) scheme.secondary else scheme.onSurfaceVariant) },
                PharmaTableColumn<SimSupplierPerformanceRow>("المتبقي/دائن", 1.2f, alignEnd = true) {
                    val label = if (it.creditBalanceIqd > 0) "دائن ${SimulationCalculators.formatIqd(it.creditBalanceIqd)}" else SimulationCalculators.formatIqd(it.outstandingIqd)
                    val color = if (it.creditBalanceIqd > 0) extended.success else if (it.outstandingIqd > 0) extended.warning else extended.success
                    Text(label, style = PharmaNumericStyles.tableAmount, color = color)
                }
            )
            PharmaDataTable(
                items = bundle.supplierPerformance,
                columns = cols,
                keyOf = { it.supplierId },
                compactRowContent = { s ->
                    val balanceText = if (s.creditBalanceIqd > 0) {
                        "رصيد دائن للصيدلية: ${SimulationCalculators.formatIqd(s.creditBalanceIqd)}"
                    } else {
                        "متبقي: ${SimulationCalculators.formatIqd(s.outstandingIqd)}"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(s.supplierName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(balanceText, style = PharmaNumericStyles.tableAmount)
                        }
                        Text(
                            "طلبات: ${s.poCount} • مستلم: ${s.receivedPaidPacks}+${s.receivedFocPacks} FOC • نقداً: ${SimulationCalculators.formatIqd(s.cashPaidTotalIqd)} • إشعار دائن: ${SimulationCalculators.formatIqd(s.returnCreditsTotalIqd)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun FinanceAndExpensesTabBody(
    bundle: SimExecutiveAnalyticsBundle,
    onShowDetail: (AnalyticsMetricDetail) -> Unit,
    onOpenModule: (WorkspaceModule) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val maxExp = bundle.demoExpensesByCategory.maxOfOrNull { it.totalIqd }?.coerceAtLeast(1) ?: 1

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PharmaResponsiveKpiGrid(
            compactColumns = 2,
            mediumColumns = 2,
            expandedColumns = 2,
            items = listOf(
                { m ->
                    AnalyticsMetricTile(
                        label = "ذمم العملاء (AR)",
                        value = SimulationCalculators.formatIqd(bundle.finance.customerReceivablesIqd),
                        subtitle = "بعد طرح التحصيلات",
                        accentColor = scheme.primary,
                        modifier = m,
                        testTag = "ana_kpi_ar",
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "رصيد ذمم العملاء (AR)",
                                    primaryValue = SimulationCalculators.formatIqd(bundle.finance.customerReceivablesIqd),
                                    formulaAr = "المبيعات الآجلة - مرتجعات الآجل - التحصيلات النقدية من العملاء.",
                                    sourceLabelAr = "المصدر: سجل ذمم العملاء",
                                    breakdown = listOf(
                                        "صندوق الوردية النشطة" to SimulationCalculators.formatIqd(bundle.finance.activeShiftCashBoxIqd)
                                    )
                                )
                            )
                        }
                    )
                },
                { m ->
                    AnalyticsMetricTile(
                        label = "ذمم الموردين (AP)",
                        value = SimulationCalculators.formatIqd(bundle.finance.supplierPayablesIqd),
                        subtitle = "بعد طرح الدفعات المسددة",
                        accentColor = extended.warning,
                        modifier = m,
                        testTag = "ana_kpi_ap",
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "رصيد ذمم الموردين (AP)",
                                    primaryValue = SimulationCalculators.formatIqd(bundle.finance.supplierPayablesIqd),
                                    formulaAr = "فواتير الموردين المعتمدة - المدفوعات النقدية للموردين.",
                                    sourceLabelAr = "المصدر: سجل ذمم الموردين",
                                    breakdown = bundle.supplierPerformance.map { it.supplierName to SimulationCalculators.formatIqd(it.outstandingIqd) }
                                )
                            )
                        }
                    )
                }
            )
        )

        StructuredFormSection(
            title = "المصروفات التشغيلية التجريبية (معزولة عن المبيعات)",
            subtitle = "بنود توضيحية منفصلة تماماً ولا تؤثر على صندوق البيع أو صافي المبيعات"
        ) {
            Surface(
                shape = PharmaTheme.shapes.small,
                color = extended.warningContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, extended.warning.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "إجمالي المصروفات التجريبية المعزولة",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = extended.onWarningContainer,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        SimulationCalculators.formatIqd(bundle.demoExpensesTotalIqd),
                        style = PharmaNumericStyles.tableAmount,
                        fontWeight = FontWeight.Bold,
                        color = extended.onWarningContainer
                    )
                }
            }
            if (bundle.demoExpensesByCategory.isEmpty()) {
                Text("لا توجد مصروفات تجريبية مسجلة حالياً.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            } else {
                bundle.demoExpensesByCategory.forEach { slice ->
                    ProportionalBarRow(
                        label = slice.category.labelAr,
                        sublabel = "${slice.count} بند",
                        valueText = SimulationCalculators.formatIqd(slice.totalIqd),
                        ratio = slice.totalIqd.toFloat() / maxExp.toFloat(),
                        barColor = extended.warning
                    )
                }
            }
            OutlinedButton(
                onClick = { onOpenModule(WorkspaceModule.FINANCE) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("فتح الإدارة المالية")
            }
        }
    }
}

@Composable
private fun ShiftsAndRxTabBody(
    bundle: SimExecutiveAnalyticsBundle,
    onShowDetail: (AnalyticsMetricDetail) -> Unit,
    onOpenModule: (WorkspaceModule) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PharmaResponsiveKpiGrid(
            compactColumns = 2,
            mediumColumns = 2,
            expandedColumns = 2,
            items = listOf(
                { m ->
                    AnalyticsMetricTile(
                        label = "الوردية المفتوحة / الإجمالي",
                        value = "${bundle.shiftRows.count { it.status == SimShiftStatus.OPEN }} / ${bundle.shiftRows.size}",
                        subtitle = "فروقات مطلقة: ${SimulationCalculators.formatIqd(bundle.totalShiftVarianceAbsIqd)}",
                        accentColor = scheme.primary,
                        modifier = m,
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "ملخص الورديات والفروقات النقدية",
                                    primaryValue = SimulationCalculators.formatIqd(bundle.totalShiftVarianceAbsIqd),
                                    formulaAr = "مجموع القيم المطلقة للفرق بين النقد المعدود (الجرد الأعمى) والنقد المتوقع في الورديات المغلقة.",
                                    sourceLabelAr = "المصدر: تقارير الورديات",
                                    breakdown = bundle.shiftRows.map { sh ->
                                        sh.shiftCode to (sh.varianceIqd?.let { "فرق ${SimulationCalculators.formatIqd(it)}" } ?: "مفتوحة (قيد التشغيل)")
                                    }
                                )
                            )
                        }
                    )
                },
                { m ->
                    AnalyticsMetricTile(
                        label = "الوصفات المصروفة",
                        value = "${bundle.rxAnalytics.stats.dispensedCount}",
                        subtitle = "معدل الصرف: ${bundle.rxAnalytics.dispensedRatePercent}%",
                        accentColor = extended.success,
                        modifier = m,
                        onClick = {
                            onShowDetail(
                                AnalyticsMetricDetail(
                                    title = "تحليل الوصفات الافتراضية",
                                    primaryValue = "${bundle.rxAnalytics.stats.totalCount} وصفة",
                                    formulaAr = "تصنيف الوصفات المسجلة حسب حالتها الحالية مع ربط الفواتير المصروفة.",
                                    sourceLabelAr = "المصدر: إحصاءات الوصفات",
                                    breakdown = listOf(
                                        "جديدة / مراجعة" to "${bundle.rxAnalytics.stats.newCount + bundle.rxAnalytics.stats.underReviewCount}",
                                        "معتمدة" to "${bundle.rxAnalytics.stats.approvedCount}",
                                        "مصروفة" to "${bundle.rxAnalytics.stats.dispensedCount}",
                                        "مرفوضة" to "${bundle.rxAnalytics.stats.rejectedCount}"
                                    )
                                )
                            )
                        }
                    )
                }
            )
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PharmaSectionHeader(
                title = "أداء الورديات والفروقات النقدية",
                actionLabel = "الورديات",
                onAction = { onOpenModule(WorkspaceModule.STAFF_SHIFTS) }
            )
            val shiftCols = listOf(
                PharmaTableColumn<SimShiftAnalyticsRow>("الوردية", 1.4f) { Text("${it.shiftCode}\n${it.pharmacistName}", style = MaterialTheme.typography.labelSmall, maxLines = 2) },
                PharmaTableColumn<SimShiftAnalyticsRow>("الحالة", 0.85f) {
                    BusinessStatusChip(
                        label = it.status.labelAr,
                        tone = if (it.status == SimShiftStatus.OPEN) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                    )
                },
                PharmaTableColumn<SimShiftAnalyticsRow>("المتوقع", 1f, alignEnd = true) { Text(SimulationCalculators.formatIqd(it.expectedCashIqd), style = PharmaNumericStyles.tableAmount) },
                PharmaTableColumn<SimShiftAnalyticsRow>("المعدود", 1f, alignEnd = true) { Text(it.countedCashIqd?.let { c -> SimulationCalculators.formatIqd(c) } ?: "—", style = PharmaNumericStyles.tableCell) },
                PharmaTableColumn<SimShiftAnalyticsRow>("الفرق", 1f, alignEnd = true) {
                    val v = it.varianceIqd
                    Text(
                        text = v?.let { SimulationCalculators.formatIqd(it) } ?: "—",
                        style = PharmaNumericStyles.tableAmount,
                        color = when {
                            v == null -> scheme.onSurfaceVariant
                            v == 0 -> extended.success
                            v < 0 -> extended.critical
                            else -> extended.warning
                        }
                    )
                }
            )
            PharmaDataTable(
                items = bundle.shiftRows,
                columns = shiftCols,
                keyOf = { it.shiftId },
                compactRowContent = { sh ->
                    val v = sh.varianceIqd
                    val varianceColor = when {
                        v == null -> scheme.onSurfaceVariant
                        v == 0 -> extended.success
                        v < 0 -> extended.critical
                        else -> extended.warning
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${sh.shiftCode} • ${sh.labelAr}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            BusinessStatusChip(
                                label = sh.status.labelAr,
                                tone = if (sh.status == SimShiftStatus.OPEN) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("المتوقع", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                Text(SimulationCalculators.formatIqd(sh.expectedCashIqd), style = PharmaNumericStyles.tableCell, maxLines = 1)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("المعدود (جرد)", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                Text(sh.countedCashIqd?.let { SimulationCalculators.formatIqd(it) } ?: "—", style = PharmaNumericStyles.tableCell, maxLines = 1)
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text("الفرق", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                Text(
                                    text = v?.let { SimulationCalculators.formatIqd(it) } ?: "—",
                                    style = PharmaNumericStyles.tableAmount,
                                    color = varianceColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PharmaSectionHeader(
                title = "أكثر الأدوية تكراراً في الوصفات الافتراضية",
                actionLabel = "الوصفات",
                onAction = { onOpenModule(WorkspaceModule.PRESCRIPTIONS) }
            )
            val rxCols = listOf(
                PharmaTableColumn<SimRxTopMedicineRow>("الدواء", 2.2f) { Text(it.tradeName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                PharmaTableColumn<SimRxTopMedicineRow>("مرات الوصف", 1f, alignEnd = true) { Text("${it.prescribedCount}", style = PharmaNumericStyles.tableCell) },
                PharmaTableColumn<SimRxTopMedicineRow>("العلب", 1f, alignEnd = true) { Text("${it.totalPacks}", style = PharmaNumericStyles.tableAmount) }
            )
            PharmaDataTable(
                items = bundle.rxAnalytics.topMedicines,
                columns = rxCols,
                keyOf = { it.medicineId },
                emptyTitle = "لا توجد أدوية موصوفة بعد",
                compactRowContent = { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(row.tradeName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text("${row.prescribedCount} وصفة • ${row.totalPacks} علبة", style = PharmaNumericStyles.tableAmount)
                    }
                }
            )
        }
    }
}
