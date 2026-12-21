package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimDailySalesPoint
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimAlertSeverity
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimSaleInvoice
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaTableColumn
import com.example.ui.navigation.WorkspaceModule

/**
 * Live operational dashboard for Module 01 (ADMIN / sec_01).
 * 100% of metrics, charts, tables, and alerts are derived directly from [SimulationSelectors]
 * over the active [SimulationState] — zero hardcoded promotional showcase figures.
 */
@Composable
fun WorkspaceDashboardScreen(
    state: SimulationState,
    onOpenModule: (WorkspaceModule) -> Unit,
    onReviewAlert: (String) -> Unit,
    onRequestResetDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    val analytics = remember(state) { SimulationSelectors.analyticsSummary(state) }
    val finance = remember(state) { SimulationSelectors.financeSummary(state) }
    val rxStats = remember(state.prescriptions) { SimulationR4Selectors.prescriptionStats(state) }
    val demoExpensesTotal = remember(state.demoExpenses) { SimulationR4Selectors.totalDemoExpensesIqd(state) }
    val buckets = remember(state) { SimulationSelectors.totalStockBuckets(state) }
    val nearExpiry = remember(state) { SimulationSelectors.nearExpiryBatches(state) }
    val alerts = remember(state) { SimulationSelectors.activeAlerts(state) }
    val openPos = remember(state) {
        state.purchaseOrders.filter {
            it.status == SimPurchaseOrderStatus.ORDERED || it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
        }
    }
    val activeShift = remember(state) { state.shifts.firstOrNull { it.id == state.activeShiftId } }
    val activeShiftExpectedCash = remember(state, activeShift) {
        activeShift?.let { SimulationSelectors.shiftExpectedCashIqd(state, it.id) } ?: 0
    }
    val supplierNameById = remember(state.suppliers) {
        state.suppliers.associate { it.id to it.name }
    }

    var previewInvoiceId by rememberSaveable { mutableStateOf<String?>(null) }
    val previewInvoice = remember(state.invoices, previewInvoiceId) {
        previewInvoiceId?.let { id -> state.invoices.firstOrNull { it.id == id } }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = spacing.maxWorkspaceWidth)
            .testTag("workspace_dashboard"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Operational header strip + quick navigation actions
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = extended.cardSurface,
                border = BorderStroke(1.dp, extended.divider),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "صيدلية النخيل النموذجية",
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "لوحة تشغيل حية مرتبطة مباشرةً بمحرك المحاكاة • ${state.currentDateLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BusinessStatusChip(
                            label = activeShift?.let { "${it.labelAr} • ${it.shiftCode}" } ?: "لا توجد وردية مفتوحة",
                            tone = if (activeShift != null) BusinessStatusTone.SUCCESS else BusinessStatusTone.WARNING
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            OutlinedButton(
                                onClick = { onOpenModule(WorkspaceModule.POS) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dash_quick_pos")
                            ) {
                                Icon(Icons.Filled.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("نقطة البيع", maxLines = 1)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { onOpenModule(WorkspaceModule.INVENTORY) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dash_quick_inventory")
                            ) {
                                Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("المخزون", maxLines = 1)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { onOpenModule(WorkspaceModule.PURCHASING) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dash_quick_purchasing")
                            ) {
                                Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("المشتريات", maxLines = 1)
                            }
                        }
                        item {
                            TextButton(
                                onClick = onRequestResetDemo,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dash_reset_demo_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("إعادة ضبط المحاكاة", maxLines = 1, color = extended.critical)
                            }
                        }
                    }
                }
            }
        }

        // Responsive KPI strip derived 100% from SimulationSelectors
        item {
            val kpis = listOf(
                DashboardKpi(
                    label = "صافي مبيعات اليوم",
                    value = SimulationCalculators.formatIqd(analytics.liveTodayNetSalesIqd),
                    supporting = "${analytics.invoiceCount} فاتورة مسجلة",
                    accent = scheme.primary,
                    target = WorkspaceModule.POS,
                    testTag = "dash_kpi_sales"
                ),
                DashboardKpi(
                    label = "صندوق الوردية المتوقع",
                    value = SimulationCalculators.formatIqd(activeShiftExpectedCash),
                    supporting = activeShift?.pharmacistName ?: "مغلقة حالياً",
                    accent = scheme.secondary,
                    target = WorkspaceModule.STAFF_SHIFTS,
                    testTag = "dash_kpi_shift_cash"
                ),
                DashboardKpi(
                    label = "المخزون المتاح للبيع",
                    value = "${buckets.available} علبة",
                    supporting = "القيمة: ${SimulationCalculators.formatIqd(analytics.sellableInventoryValueIqd)}",
                    accent = scheme.primary,
                    target = WorkspaceModule.INVENTORY,
                    testTag = "dash_kpi_stock"
                ),
                DashboardKpi(
                    label = "تنبيهات قرب الانتهاء",
                    value = "${nearExpiry.size} دفعات",
                    supporting = "تتطلب أولوية FEFO",
                    accent = if (nearExpiry.isNotEmpty()) extended.warning else scheme.primary,
                    target = WorkspaceModule.INVENTORY,
                    testTag = "dash_kpi_expiry"
                ),
                DashboardKpi(
                    label = "طلبات شراء مفتوحة",
                    value = "${openPos.size} طلب",
                    supporting = "إجمالي الموردين: ${state.suppliers.size}",
                    accent = if (openPos.isNotEmpty()) extended.warning else scheme.primary,
                    target = WorkspaceModule.PURCHASING,
                    testTag = "dash_kpi_open_po"
                ),
                DashboardKpi(
                    label = "ذمم الموردين",
                    value = SimulationCalculators.formatIqd(finance.supplierPayablesIqd),
                    supporting = "تنبيهات نشطة: ${alerts.size}",
                    accent = if (finance.supplierPayablesIqd > 0) extended.critical else scheme.primary,
                    target = WorkspaceModule.FINANCE,
                    testTag = "dash_kpi_payables"
                )
            )
            ResponsiveKpiGrid(kpis = kpis, onOpenModule = onOpenModule)
        }

        // Sales chart + Financial snapshot (side-by-side on wide, stacked on phone)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth >= 840.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        SalesTrendPanel(
                            series = analytics.dailySeries,
                            liveTodayIqd = analytics.liveTodayNetSalesIqd,
                            modifier = Modifier.weight(0.58f)
                        )
                        FinancialSnapshotPanel(
                            netSalesIqd = finance.netSalesIqd,
                            cogsIqd = finance.estimatedCogsIqd,
                            grossProfitIqd = finance.estimatedGrossProfitIqd,
                            cashNetIqd = finance.cashSalesNetIqd,
                            cardNetIqd = finance.cardSalesNetIqd,
                            receivablesIqd = finance.customerReceivablesIqd,
                            payablesIqd = finance.supplierPayablesIqd,
                            demoExpensesIqd = demoExpensesTotal,
                            rxPendingCount = rxStats.pendingActionCount,
                            rxDispensedCount = rxStats.dispensedCount,
                            onOpenFinance = { onOpenModule(WorkspaceModule.FINANCE) },
                            modifier = Modifier.weight(0.42f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SalesTrendPanel(
                            series = analytics.dailySeries,
                            liveTodayIqd = analytics.liveTodayNetSalesIqd
                        )
                        FinancialSnapshotPanel(
                            netSalesIqd = finance.netSalesIqd,
                            cogsIqd = finance.estimatedCogsIqd,
                            grossProfitIqd = finance.estimatedGrossProfitIqd,
                            cashNetIqd = finance.cashSalesNetIqd,
                            cardNetIqd = finance.cardSalesNetIqd,
                            receivablesIqd = finance.customerReceivablesIqd,
                            payablesIqd = finance.supplierPayablesIqd,
                            demoExpensesIqd = demoExpensesTotal,
                            rxPendingCount = rxStats.pendingActionCount,
                            rxDispensedCount = rxStats.dispensedCount,
                            onOpenFinance = { onOpenModule(WorkspaceModule.FINANCE) }
                        )
                    }
                }
            }
        }

        // Live actionable alerts table
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DashboardSectionHeader(
                    title = "التنبيهات التشغيلية الحية (${alerts.size})",
                    subtitle = "مشتقة مباشرةً من أرصدة الدفعات وطلبات الشراء والورديات",
                    actionLabel = "كل المخزون",
                    onAction = { onOpenModule(WorkspaceModule.INVENTORY) }
                )
                PharmaDataTable(
                    items = alerts,
                    keyOf = { it.id },
                    emptyTitle = "لا توجد تنبيهات نشطة حالياً",
                    emptyMessage = "تمت مراجعة جميع التنبيهات الحالية في المحاكاة.",
                    columns = listOf(
                        PharmaTableColumn("التنبيه", weight = 2.1f) { alert ->
                            Column {
                                Text(alert.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(alert.description, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        PharmaTableColumn("الأهمية", weight = 0.8f) { alert ->
                            BusinessStatusChip(
                                label = when (alert.severity) {
                                    SimAlertSeverity.CRITICAL -> "حرج"
                                    SimAlertSeverity.WARNING -> "تنبيه"
                                    SimAlertSeverity.INFO -> "معلومة"
                                },
                                tone = when (alert.severity) {
                                    SimAlertSeverity.CRITICAL -> BusinessStatusTone.CRITICAL
                                    SimAlertSeverity.WARNING -> BusinessStatusTone.WARNING
                                    SimAlertSeverity.INFO -> BusinessStatusTone.INFO
                                }
                            )
                        },
                        PharmaTableColumn("إجراء", weight = 1.4f, alignEnd = true) { alert ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { onReviewAlert(alert.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("مراجعة", maxLines = 1)
                                }
                                TextButton(
                                    onClick = { onOpenModule(WorkspaceModule.fromId(alert.relatedSectionId)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("فتح", maxLines = 1)
                                }
                            }
                        }
                    ),
                    compactRowContent = { alert ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(alert.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                BusinessStatusChip(
                                    label = when (alert.severity) {
                                        SimAlertSeverity.CRITICAL -> "حرج"
                                        SimAlertSeverity.WARNING -> "تنبيه"
                                        SimAlertSeverity.INFO -> "معلومة"
                                    },
                                    tone = when (alert.severity) {
                                        SimAlertSeverity.CRITICAL -> BusinessStatusTone.CRITICAL
                                        SimAlertSeverity.WARNING -> BusinessStatusTone.WARNING
                                        SimAlertSeverity.INFO -> BusinessStatusTone.INFO
                                    }
                                )
                            }
                            Text(alert.description, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = { onReviewAlert(alert.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("تمت المراجعة") }
                                TextButton(
                                    onClick = { onOpenModule(WorkspaceModule.fromId(alert.relatedSectionId)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("فتح القسم") }
                            }
                        }
                    }
                )
            }
        }

        // Open Purchase Orders + Recent Invoices
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val openPoTable: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashboardSectionHeader(
                            title = "طلبات الشراء المفتوحة (${openPos.size})",
                            subtitle = "تُعرض من دورة PO ← GRN ← الفوترة",
                            actionLabel = "المشتريات",
                            onAction = { onOpenModule(WorkspaceModule.PURCHASING) }
                        )
                        PharmaDataTable(
                            items = openPos,
                            keyOf = { it.id },
                            emptyTitle = "لا توجد طلبات شراء مفتوحة",
                            emptyMessage = "تم استلام أو إغلاق جميع الطلبات الحالية.",
                            onRowClick = { onOpenModule(WorkspaceModule.PURCHASING) },
                            columns = listOf(
                                PharmaTableColumn("الطلب", weight = 1.2f) { po ->
                                    Text(po.poNumber, style = PharmaNumericStyles.tableAmount)
                                },
                                PharmaTableColumn("المورد", weight = 1.5f) { po ->
                                    Text(supplierNameById[po.supplierId] ?: po.supplierId, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                PharmaTableColumn("القيمة", weight = 1.1f, alignEnd = true) { po ->
                                    Text(SimulationCalculators.formatIqd(po.totalOrderedCostIqd), style = PharmaNumericStyles.tableAmount)
                                },
                                PharmaTableColumn("الحالة", weight = 1.1f, alignEnd = true) { po ->
                                    BusinessStatusChip(po.status.labelAr, BusinessStatusTone.WARNING)
                                }
                            ),
                            compactRowContent = { po ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(po.poNumber, style = PharmaNumericStyles.tableAmount)
                                        Text(
                                            "${supplierNameById[po.supplierId] ?: po.supplierId} • ${SimulationCalculators.formatIqd(po.totalOrderedCostIqd)}",
                                            style = PharmaNumericStyles.tableCell,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BusinessStatusChip(po.status.labelAr, BusinessStatusTone.WARNING)
                                }
                            }
                        )
                    }
                }

                val recentInvoicesTable: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashboardSectionHeader(
                            title = "أحدث الفواتير الافتراضية (${state.invoices.size})",
                            subtitle = "اضغط على أي فاتورة لمعاينة المستند التجريبي",
                            actionLabel = "نقطة البيع",
                            onAction = { onOpenModule(WorkspaceModule.POS) }
                        )
                        PharmaDataTable(
                            items = state.invoices.take(6),
                            keyOf = { it.id },
                            emptyTitle = "لا توجد فواتير مسجلة",
                            emptyMessage = "ابدأ عملية بيع من نقطة البيع لتظهر الفاتورة هنا فوراً.",
                            onRowClick = { inv -> previewInvoiceId = inv.id },
                            columns = listOf(
                                PharmaTableColumn("رقم الفاتورة", weight = 1.4f) { inv ->
                                    Text(inv.invoiceNumber, style = PharmaNumericStyles.tableAmount)
                                },
                                PharmaTableColumn("الدفع", weight = 1f) { inv ->
                                    Text(inv.paymentMode.labelAr, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                },
                                PharmaTableColumn("الصافي", weight = 1.1f, alignEnd = true) { inv ->
                                    Text(SimulationCalculators.formatIqd(inv.netTotalIqd), style = PharmaNumericStyles.tableAmount)
                                },
                                PharmaTableColumn("الحالة", weight = 1f, alignEnd = true) { inv ->
                                    BusinessStatusChip(inv.status.labelAr, BusinessStatusTone.SUCCESS)
                                }
                            ),
                            compactRowContent = { inv ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inv.invoiceNumber, style = PharmaNumericStyles.tableAmount)
                                        Text(
                                            "${inv.paymentMode.labelAr} • ${SimulationCalculators.formatIqd(inv.netTotalIqd)}",
                                            style = PharmaNumericStyles.tableCell,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BusinessStatusChip(inv.status.labelAr, BusinessStatusTone.SUCCESS)
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "معاينة الفاتورة", modifier = Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
                                    }
                                }
                            }
                        )
                    }
                }

                if (maxWidth >= 900.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(0.5f)) { openPoTable() }
                        Box(modifier = Modifier.weight(0.5f)) { recentInvoicesTable() }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        openPoTable()
                        recentInvoicesTable()
                    }
                }
            }
        }
    }

    if (previewInvoice != null) {
        InvoicePreviewSheet(
            invoice = previewInvoice,
            onDismiss = { previewInvoiceId = null }
        )
    }
}

private data class DashboardKpi(
    val label: String,
    val value: String,
    val supporting: String,
    val accent: androidx.compose.ui.graphics.Color,
    val target: WorkspaceModule,
    val testTag: String
)

@Composable
private fun ResponsiveKpiGrid(
    kpis: List<DashboardKpi>,
    onOpenModule: (WorkspaceModule) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 840.dp -> 3
            maxWidth >= 560.dp -> 3
            else -> 2
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            kpis.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { kpi ->
                        KpiStripCell(
                            label = kpi.label,
                            value = kpi.value,
                            supportingText = kpi.supporting,
                            accentColor = kpi.accent,
                            onClick = { onOpenModule(kpi.target) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag(kpi.testTag)
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardSectionHeader(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TextButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(actionLabel, maxLines = 1)
        }
    }
}

@Composable
private fun SalesTrendPanel(
    series: List<SimDailySalesPoint>,
    liveTodayIqd: Int,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val maxVal = (series.maxOfOrNull { it.netSalesIqd } ?: 1).coerceAtLeast(1)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = extended.cardSurface,
        border = BorderStroke(1.dp, extended.divider),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("اتجاه المبيعات (آخر 7 أيام)", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    Text("العمود المبرز يعكس صافي اليوم الحي من SimulationStore", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                BusinessStatusChip(
                    label = SimulationCalculators.formatIqd(liveTodayIqd),
                    tone = BusinessStatusTone.INFO
                )
            }

            val barPrimary = scheme.primary
            val barMuted = scheme.primary.copy(alpha = 0.25f)
            val baselineColor = extended.divider

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                val count = series.size.coerceAtLeast(1)
                val gap = 10.dp.toPx()
                val usableWidth = size.width - gap * (count - 1)
                val barWidth = (usableWidth / count).coerceAtLeast(6f)
                val bottomY = size.height - 4.dp.toPx()

                drawLine(
                    color = baselineColor,
                    start = Offset(0f, bottomY),
                    end = Offset(size.width, bottomY),
                    strokeWidth = 1.dp.toPx()
                )

                series.forEachIndexed { idx, point ->
                    val ratio = (point.netSalesIqd.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                    val barHeight = (bottomY - 8.dp.toPx()) * ratio
                    val x = idx * (barWidth + gap)
                    drawRoundRect(
                        color = if (point.isLiveToday) barPrimary else barMuted,
                        topLeft = Offset(x, bottomY - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                series.forEach { point ->
                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (point.isLiveToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (point.isLiveToday) scheme.primary else scheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun FinancialSnapshotPanel(
    netSalesIqd: Int,
    cogsIqd: Int,
    grossProfitIqd: Int,
    cashNetIqd: Int,
    cardNetIqd: Int,
    receivablesIqd: Int,
    payablesIqd: Int,
    demoExpensesIqd: Int,
    rxPendingCount: Int,
    rxDispensedCount: Int,
    onOpenFinance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = extended.cardSurface,
        border = BorderStroke(1.dp, extended.divider),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الملخص المالي التقديري", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                TextButton(onClick = onOpenFinance, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("التفاصيل", maxLines = 1)
                }
            }
            HorizontalDivider(color = extended.divider)
            SnapshotRow("صافي المبيعات", SimulationCalculators.formatIqd(netSalesIqd), scheme.primary)
            SnapshotRow("التكلفة التقديرية (COGS)", SimulationCalculators.formatIqd(cogsIqd), scheme.onSurfaceVariant)
            SnapshotRow("الربح الإجمالي التقديري", SimulationCalculators.formatIqd(grossProfitIqd), scheme.secondary)
            SnapshotRow("مصروفات تجريبية (معزولة)", SimulationCalculators.formatIqd(demoExpensesIqd), extended.warning)
            HorizontalDivider(color = extended.divider)
            SnapshotRow("صافي النقد / البطاقة", "${SimulationCalculators.formatIqd(cashNetIqd)} / ${SimulationCalculators.formatIqd(cardNetIqd)}", scheme.onSurface)
            SnapshotRow("ذمم العملاء", SimulationCalculators.formatIqd(receivablesIqd), scheme.onSurfaceVariant)
            SnapshotRow("ذمم الموردين المفتوحة", SimulationCalculators.formatIqd(payablesIqd), if (payablesIqd > 0) extended.critical else scheme.primary)
            SnapshotRow("الوصفات (بانتظار / مصروفة)", "$rxPendingCount / $rxDispensedCount", scheme.primary)
        }
    }
}

@Composable
private fun SnapshotRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = PharmaNumericStyles.tableAmount, color = valueColor, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvoicePreviewSheet(
    invoice: SimSaleInvoice,
    onDismiss: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = extended.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("dashboard_invoice_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("معاينة مستند تجريبي", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }
            DocumentPreviewSurface(
                documentType = "فاتورة بيع افتراضية",
                documentNumber = invoice.invoiceNumber,
                dateLabel = invoice.dateLabel,
                headerSubtitle = "صيدلية النخيل النموذجية (بيئة محاكاة)"
            ) {
                invoice.lines.forEach { line ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${line.medicineName} × ${line.quantity}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(SimulationCalculators.formatIqd(line.lineSubtotalIqd), style = PharmaNumericStyles.tableAmount)
                    }
                }
                HorizontalDivider(color = extended.divider)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("طريقة الدفع", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(invoice.paymentMode.labelAr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("صافي الفاتورة", style = MaterialTheme.typography.titleSmall)
                    Text(SimulationCalculators.formatIqd(invoice.netTotalIqd), style = PharmaNumericStyles.kpiValue, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
