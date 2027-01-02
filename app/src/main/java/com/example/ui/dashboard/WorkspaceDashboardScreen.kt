package com.example.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimDailySalesPoint
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimAlert
import com.example.simulation.model.SimAlertSeverity
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimSaleInvoice
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.PharmaBarSegment
import com.example.ui.components.PharmaBarTrendChart
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaModalBottomSheet
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaStackedSegmentBar
import com.example.ui.components.PharmaTableColumn
import com.example.ui.navigation.WorkspaceModule

/**
 * Executive Pharmacy Command Center dashboard for Module 01 (ADMIN / sec_01).
 * Visual hierarchy:
 * 1. Pharmacy / shift context (header when standalone) & calm quick-action strip
 * 2. Priority actionable alerts with accurate per-alert routing
 * 3. Focal Hero card (live daily sales + expected shift cashbox + 7-day sparkline)
 * 4. Equal-height secondary operational KPIs (2-col compact/medium, 4-col expanded)
 * 5. Sales trend chart & Financial snapshot (side-by-side >= 840dp)
 * 6. Open purchase orders & Recent virtual invoices (side-by-side >= 900dp)
 *
 * 100% of metrics and records derive directly from [SimulationSelectors] & [SimulationR4Selectors].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceDashboardScreen(
    state: SimulationState,
    onOpenModule: (WorkspaceModule) -> Unit,
    onReviewAlert: (String) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    onOpenAlertTarget: (WorkspaceModule, String?) -> Unit = { module, _ -> onOpenModule(module) }
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion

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
    var alertsExpanded by rememberSaveable { mutableStateOf(false) }
    val previewInvoice = remember(state.invoices, previewInvoiceId) {
        previewInvoiceId?.let { id -> state.invoices.firstOrNull { it.id == id } }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideViewport = maxWidth >= 840.dp
        val sectionGap = if (isWideViewport) spacing.md else spacing.sm
        val horizontalPadding = if (isWideViewport) spacing.lg else spacing.md

        // Subtle ambient emerald top wash (zero bitmaps, API 29 friendly)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(extended.ambientGlow, Color.Transparent)
                    )
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = spacing.maxWorkspaceWidth)
                .align(Alignment.TopCenter)
                .testTag("workspace_dashboard"),
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(sectionGap)
        ) {
            // 1. Pharmacy / shift context (standalone header) & visible FlowRow quick-action bar
            item(key = "dash_header") {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (showHeader) {
                        PharmaPageHeader(
                            title = "صيدلية النخيل النموذجية",
                            subtitle = "نظام التشغيل المتكامل للصيدلية • ${state.currentDateLabel}",
                            leadingEmoji = WorkspaceModule.ADMIN.emoji,
                            statusBadge = {
                                BusinessStatusChip(
                                    label = activeShift?.let { "${it.labelAr} • ${it.shiftCode}" } ?: "لا توجد وردية مفتوحة",
                                    tone = if (activeShift != null) BusinessStatusTone.SUCCESS else BusinessStatusTone.WARNING
                                )
                            },
                            contentPadding = PaddingValues(vertical = 2.dp)
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickActionPrimaryButton(
                            label = "نقطة البيع",
                            icon = Icons.Filled.PointOfSale,
                            testTag = "dash_quick_pos",
                            onClick = { onOpenModule(WorkspaceModule.POS) }
                        )
                        QuickActionSecondaryButton(
                            label = "المخزون",
                            icon = Icons.Filled.Inventory2,
                            testTag = "dash_quick_inventory",
                            onClick = { onOpenModule(WorkspaceModule.INVENTORY) }
                        )
                        QuickActionSecondaryButton(
                            label = "المشتريات",
                            icon = Icons.Filled.LocalShipping,
                            testTag = "dash_quick_purchasing",
                            onClick = { onOpenModule(WorkspaceModule.PURCHASING) }
                        )
                        QuickActionSecondaryButton(
                            label = "الوصفات",
                            icon = Icons.Outlined.Description,
                            testTag = "dash_quick_prescriptions",
                            onClick = { onOpenModule(WorkspaceModule.PRESCRIPTIONS) }
                        )
                    }
                }
            }

            // 2. Elevated actionable alerts (dynamic single-alert target routing, clear severity bar)
            item(key = "dash_alerts") {
                DashboardAlertsPriorityCard(
                    alerts = alerts,
                    expanded = alertsExpanded,
                    reducedMotion = reducedMotion,
                    onToggleExpanded = { alertsExpanded = !alertsExpanded },
                    onReviewAlert = onReviewAlert,
                    onOpenAlertTarget = onOpenAlertTarget
                )
            }

            // 3. Focal Hero Section (dominant daily net sales + expected shift cashbox + sparkline)
            item(key = "dash_hero") {
                DashboardHeroCard(
                    liveTodayNetSalesIqd = analytics.liveTodayNetSalesIqd,
                    invoiceCount = analytics.invoiceCount,
                    activeShiftExpectedCashIqd = activeShiftExpectedCash,
                    hasActiveShift = activeShift != null,
                    activeShiftSubtitle = activeShift?.let { "${it.pharmacistName} • ${it.shiftCode}" }
                        ?: "مغلقة حالياً — اضغط لفتح وردية",
                    series = analytics.dailySeries,
                    onOpenPos = { onOpenModule(WorkspaceModule.POS) },
                    onOpenShifts = { onOpenModule(WorkspaceModule.STAFF_SHIFTS) }
                )
            }

            // 4. Secondary Operational KPIs (equal-height cards, calm color restraint)
            item(key = "dash_secondary_kpis") {
                val stockSegments = remember(buckets, extended, scheme) {
                    listOf(
                        PharmaBarSegment(buckets.available.toLong(), extended.success, "متاح"),
                        PharmaBarSegment(buckets.reserved.toLong(), scheme.primary.copy(alpha = 0.60f), "محجوز"),
                        PharmaBarSegment(buckets.damaged.toLong(), extended.warning, "تالف"),
                        PharmaBarSegment(buckets.isolated.toLong(), extended.critical, "معزول")
                    )
                }
                val kpis = listOf(
                    DashboardSecondaryKpi(
                        label = "المخزون المتاح",
                        value = "${buckets.available} علبة",
                        supporting = "القيمة: ${SimulationCalculators.formatIqd(analytics.sellableInventoryValueIqd)}",
                        accent = scheme.primary,
                        icon = Icons.Outlined.Inventory2,
                        target = WorkspaceModule.INVENTORY,
                        testTag = "dash_kpi_stock",
                        bottomContent = {
                            PharmaStackedSegmentBar(segments = stockSegments, height = 5.dp)
                        }
                    ),
                    DashboardSecondaryKpi(
                        label = "قرب الانتهاء",
                        value = "${nearExpiry.size} دفعات",
                        supporting = if (nearExpiry.isNotEmpty()) "أولوية الصرف FEFO" else "لا توجد دفعات حرجة",
                        accent = if (nearExpiry.isNotEmpty()) extended.warning else extended.success,
                        icon = Icons.Outlined.Schedule,
                        target = WorkspaceModule.INVENTORY,
                        testTag = "dash_kpi_expiry"
                    ),
                    DashboardSecondaryKpi(
                        label = "طلبات شراء مفتوحة",
                        value = "${openPos.size} طلب",
                        supporting = "${state.suppliers.size} موردين مسجلين",
                        accent = if (openPos.isNotEmpty()) extended.info else scheme.primary,
                        icon = Icons.Outlined.LocalShipping,
                        target = WorkspaceModule.PURCHASING,
                        testTag = "dash_kpi_open_po"
                    ),
                    DashboardSecondaryKpi(
                        label = "ذمم الموردين",
                        value = SimulationCalculators.formatIqd(finance.supplierPayablesIqd),
                        supporting = if (finance.supplierPayablesIqd > 0) "مستحقة السداد" else "لا توجد ذمم مفتوحة",
                        accent = if (finance.supplierPayablesIqd > 0) extended.critical else extended.success,
                        icon = Icons.Outlined.AccountBalanceWallet,
                        target = WorkspaceModule.FINANCE,
                        testTag = "dash_kpi_payables"
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardGroupTitle(
                        title = "المؤشرات التشغيلية اليوم",
                        trailingLabel = "تحديث حي من العمليات"
                    )
                    DashboardEqualHeightKpiGrid(
                        kpis = kpis,
                        onOpenModule = onOpenModule
                    )
                }
            }

            // 5. Sales Trend Analytics + Financial Snapshot
            item(key = "dash_analytics_pair") {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth >= 840.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            SalesTrendPanel(
                                series = analytics.dailySeries,
                                modifier = Modifier.weight(0.57f)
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
                                modifier = Modifier.weight(0.43f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SalesTrendPanel(series = analytics.dailySeries)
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

            // 6. Open Purchase Orders + Recent Virtual Invoices
            item(key = "dash_po_invoices") {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val openPoTable: @Composable () -> Unit = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DashboardSectionHeader(
                                title = "طلبات الشراء المفتوحة (${openPos.size})",
                                subtitle = "من دورة PO ← GRN ← الفوترة",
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
                                        Text(po.poNumber, style = PharmaNumericStyles.tableAmount, maxLines = 1)
                                    },
                                    PharmaTableColumn("المورد", weight = 1.5f) { po ->
                                        Text(
                                            supplierNameById[po.supplierId] ?: po.supplierId,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    PharmaTableColumn("القيمة", weight = 1.1f, alignEnd = true) { po ->
                                        Text(SimulationCalculators.formatIqd(po.totalOrderedCostIqd), style = PharmaNumericStyles.tableAmount, maxLines = 1)
                                    },
                                    PharmaTableColumn("الحالة", weight = 1.1f, alignEnd = true) { po ->
                                        BusinessStatusChip(po.status.labelAr, BusinessStatusTone.WARNING)
                                    }
                                ),
                                compactRowContent = { po ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(po.poNumber, style = PharmaNumericStyles.tableAmount, maxLines = 1)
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
                                title = "أحدث الفواتير (${state.invoices.size})",
                                subtitle = "اضغط على أي فاتورة لمعاينة التفاصيل",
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
                                        Text(inv.invoiceNumber, style = PharmaNumericStyles.tableAmount, maxLines = 1)
                                    },
                                    PharmaTableColumn("الدفع", weight = 1f) { inv ->
                                        Text(inv.paymentMode.labelAr, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    },
                                    PharmaTableColumn("الصافي", weight = 1.1f, alignEnd = true) { inv ->
                                        Text(SimulationCalculators.formatIqd(inv.netTotalIqd), style = PharmaNumericStyles.tableAmount, maxLines = 1)
                                    },
                                    PharmaTableColumn("الحالة", weight = 1f, alignEnd = true) { inv ->
                                        BusinessStatusChip(inv.status.labelAr, BusinessStatusTone.SUCCESS)
                                    }
                                ),
                                compactRowContent = { inv ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(inv.invoiceNumber, style = PharmaNumericStyles.tableAmount, maxLines = 1)
                                            Text(
                                                "${inv.paymentMode.labelAr} • ${SimulationCalculators.formatIqd(inv.netTotalIqd)}",
                                                style = PharmaNumericStyles.tableCell,
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            BusinessStatusChip(inv.status.labelAr, BusinessStatusTone.SUCCESS)
                                            Icon(
                                                Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "معاينة الفاتورة",
                                                modifier = Modifier.size(16.dp),
                                                tint = scheme.onSurfaceVariant
                                            )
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
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            openPoTable()
                            recentInvoicesTable()
                        }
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

private data class DashboardSecondaryKpi(
    val label: String,
    val value: String,
    val supporting: String,
    val accent: Color,
    val icon: ImageVector,
    val target: WorkspaceModule,
    val testTag: String,
    val bottomContent: (@Composable () -> Unit)? = null
)

@Composable
private fun DashboardGroupTitle(
    title: String,
    trailingLabel: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = trailingLabel,
            style = MaterialTheme.typography.labelSmall,
            color = PharmaTheme.extendedColors.textTertiary
        )
    }
}

/**
 * Equal-height responsive grid for Dashboard secondary KPIs (2 cols < 840dp, 4 cols >= 840dp).
 * Using IntrinsicSize.Max per row aligns card heights cleanly even when one card hosts a stacked bar
 * or text wraps at 1.3x font scale.
 */
@Composable
private fun DashboardEqualHeightKpiGrid(
    kpis: List<DashboardSecondaryKpi>,
    onOpenModule: (WorkspaceModule) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 840.dp) 4 else 2
        val gap = if (maxWidth >= 840.dp) 10.dp else 8.dp
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            kpis.chunked(cols).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    rowItems.forEach { kpi ->
                        DashboardKpiCard(
                            kpi = kpi,
                            onClick = { onOpenModule(kpi.target) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag(kpi.testTag)
                        )
                    }
                    repeat(cols - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * Restrained, high-clarity secondary KPI card for the Dashboard Command Center.
 * Reserves semantic accent hue strictly for the icon badge & subtle hover/press border so numbers
 * and supporting labels remain calm and effortless to compare.
 */
@Composable
private fun DashboardKpiCard(
    kpi: DashboardSecondaryKpi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val reducedMotion = PharmaTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) PharmaMotion.PRESS_SCALE else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else PharmaMotion.PRESS_MS),
        label = "dash_kpi_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(
            PharmaTheme.elevation.hairlineWidth,
            if (isPressed) kpi.accent.copy(alpha = 0.45f) else extended.divider
        ),
        tonalElevation = PharmaTheme.elevation.card,
        shadowElevation = PharmaTheme.elevation.card,
        modifier = modifier
            .heightIn(min = 92.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(PharmaTheme.shapes.small)
                        .background(kpi.accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = kpi.icon,
                        contentDescription = null,
                        tint = kpi.accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = kpi.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!reducedMotion) {
                AnimatedContent(
                    targetState = kpi.value,
                    transitionSpec = {
                        (fadeIn(tween(PharmaMotion.FAST_MS)) + slideInVertically(tween(PharmaMotion.FAST_MS)) { it / 4 }) togetherWith
                            (fadeOut(tween(PharmaMotion.PRESS_MS)) + slideOutVertically(tween(PharmaMotion.PRESS_MS)) { -it / 4 })
                    },
                    label = "dash_kpi_value_roll"
                ) { displayValue ->
                    Text(
                        text = displayValue,
                        style = PharmaNumericStyles.kpiValue,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = kpi.value,
                    style = PharmaNumericStyles.kpiValue,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = kpi.supporting,
                style = MaterialTheme.typography.labelSmall,
                color = extended.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (kpi.bottomContent != null) {
                Spacer(modifier = Modifier.weight(1f))
                kpi.bottomContent.invoke()
            }
        }
    }
}

@Composable
private fun QuickActionPrimaryButton(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val reducedMotion = PharmaTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) PharmaMotion.PRESS_SCALE else 1f,
        animationSpec = tween(if (reducedMotion) 0 else PharmaMotion.PRESS_MS),
        label = "quick_primary_scale"
    )
    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = PharmaTheme.shapes.small,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(6.dp))
        Text(label, maxLines = 1, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun QuickActionSecondaryButton(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val reducedMotion = PharmaTheme.reducedMotion
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) PharmaMotion.PRESS_SCALE else 1f,
        animationSpec = tween(if (reducedMotion) 0 else PharmaMotion.PRESS_MS),
        label = "quick_secondary_scale"
    )
    OutlinedButton(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = PharmaTheme.shapes.small,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = extended.cardSurface,
            contentColor = scheme.onSurface
        ),
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(6.dp))
        Text(label, maxLines = 1, fontWeight = FontWeight.Medium)
    }
}

private fun severityAccentColor(
    severity: SimAlertSeverity,
    extended: com.example.designsystem.theme.PharmaExtendedColors
): Color = when (severity) {
    SimAlertSeverity.CRITICAL -> extended.critical
    SimAlertSeverity.WARNING -> extended.warning
    SimAlertSeverity.INFO -> extended.info
}

private fun moduleShortLabelAr(module: WorkspaceModule): String = when (module) {
    WorkspaceModule.INVENTORY -> "المخزون"
    WorkspaceModule.PURCHASING -> "المشتريات"
    WorkspaceModule.STAFF_SHIFTS -> "الورديات"
    WorkspaceModule.PRESCRIPTIONS -> "الوصفات"
    WorkspaceModule.POS -> "نقطة البيع"
    WorkspaceModule.MEDICINES -> "الأدوية"
    WorkspaceModule.FINANCE -> "المالية"
    WorkspaceModule.ANALYTICS -> "التحليلات"
    WorkspaceModule.DIGITAL_OFFICE -> "المكتب"
    WorkspaceModule.ADMIN -> "الإدارة"
}

@Composable
private fun SeverityChip(severity: SimAlertSeverity) {
    BusinessStatusChip(
        label = when (severity) {
            SimAlertSeverity.CRITICAL -> "حرج"
            SimAlertSeverity.WARNING -> "تنبيه"
            SimAlertSeverity.INFO -> "معلومة"
        },
        tone = when (severity) {
            SimAlertSeverity.CRITICAL -> BusinessStatusTone.CRITICAL
            SimAlertSeverity.WARNING -> BusinessStatusTone.WARNING
            SimAlertSeverity.INFO -> BusinessStatusTone.INFO
        }
    )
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
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(actionLabel, maxLines = 1)
        }
    }
}

@Composable
private fun DashboardAlertsPriorityCard(
    alerts: List<SimAlert>,
    expanded: Boolean,
    reducedMotion: Boolean,
    onToggleExpanded: () -> Unit,
    onReviewAlert: (String) -> Unit,
    onOpenAlertTarget: (WorkspaceModule, String?) -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val fontScale = LocalDensity.current.fontScale
    val sortedAlerts = remember(alerts) {
        alerts.sortedBy {
            when (it.severity) {
                SimAlertSeverity.CRITICAL -> 0
                SimAlertSeverity.WARNING -> 1
                SimAlertSeverity.INFO -> 2
            }
        }
    }
    val topAlert = sortedAlerts.firstOrNull()
    val hasMultiple = sortedAlerts.size > 1
    val topAccent = topAlert?.let { severityAccentColor(it.severity, extended) }

    Surface(
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(
            PharmaTheme.elevation.hairlineWidth,
            topAccent?.copy(alpha = 0.36f) ?: extended.divider
        ),
        tonalElevation = PharmaTheme.elevation.card,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (reducedMotion) Modifier else Modifier.animateContentSize(tween(PharmaMotion.ALERT_EXIT_MS))
            )
            .testTag("dash_alerts")
    ) {
        if (topAlert == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extended.successContainer.copy(alpha = 0.30f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = extended.success,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "كل المؤشرات مستقرة حالياً — تمت مراجعة جميع التنبيهات.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            val visibleAlerts = if (expanded) sortedAlerts else listOf(topAlert)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(topAccent!!.copy(alpha = 0.045f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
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
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(PharmaTheme.shapes.small)
                                .background(topAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (topAlert.severity) {
                                    SimAlertSeverity.CRITICAL -> Icons.Outlined.ErrorOutline
                                    SimAlertSeverity.WARNING -> Icons.Outlined.WarningAmber
                                    SimAlertSeverity.INFO -> Icons.Outlined.Info
                                },
                                contentDescription = null,
                                tint = topAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "تنبيهات حية (${sortedAlerts.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        SeverityChip(topAlert.severity)
                    }
                    if (hasMultiple) {
                        TextButton(
                            onClick = onToggleExpanded,
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dash_alerts_toggle")
                        ) {
                            Text(
                                text = if (expanded) "إخفاء" else "عرض الكل (${sortedAlerts.size})",
                                maxLines = 1
                            )
                        }
                    } else {
                        // Fixed routing: follow the single alert's actual target module & reference ID
                        val targetModule = WorkspaceModule.fromId(topAlert.relatedSectionId)
                        TextButton(
                            onClick = { onOpenAlertTarget(targetModule, topAlert.referenceId) },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dash_alert_header_target")
                        ) {
                            Text(moduleShortLabelAr(targetModule), maxLines = 1)
                        }
                    }
                }

                visibleAlerts.forEachIndexed { index, alert ->
                    if (index > 0) {
                        HorizontalDivider(color = extended.divider.copy(alpha = 0.7f))
                    }
                    val accent = severityAccentColor(alert.severity, extended)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stackActions = fontScale >= 1.2f || maxWidth < 300.dp
                        val actionButtons: @Composable () -> Unit = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { onReviewAlert(alert.id) },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dash_alert_review_${alert.id}")
                                ) {
                                    Text("مراجعة", maxLines = 1)
                                }
                                TextButton(
                                    onClick = {
                                        onOpenAlertTarget(
                                            WorkspaceModule.fromId(alert.relatedSectionId),
                                            alert.referenceId
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dash_alert_open_${alert.id}")
                                ) {
                                    Text("فتح", maxLines = 1)
                                }
                            }
                        }

                        if (stackActions) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 3.5.dp, height = 34.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = alert.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = alert.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = if (expanded) 3 else 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    actionButtons()
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 3.5.dp, height = 34.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = alert.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (expanded && index > 0) {
                                            SeverityChip(alert.severity)
                                        }
                                    }
                                    Text(
                                        text = alert.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = if (expanded) 2 else 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                actionButtons()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesTrendPanel(
    series: List<SimDailySalesPoint>,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        tonalElevation = PharmaTheme.elevation.card,
        shadowElevation = PharmaTheme.elevation.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "اتجاه المبيعات (آخر 7 أيام)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "اضغط على أي عمود لمعاينة التفاصيل والمقارنة بالمتوسط",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BusinessStatusChip(
                    label = "اليوم الحي",
                    tone = BusinessStatusTone.SUCCESS
                )
            }

            PharmaBarTrendChart(
                points = series,
                chartHeight = 156.dp,
                showBarValues = false,
                showChartSurface = true,
                interactive = true,
                modifier = Modifier.testTag("dashboard_sales_trend_chart")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompositionDot(color = extended.chartBaseline, label = "مرجعي ثابت (6 أيام)")
                CompositionDot(color = extended.chartLive, label = "اليوم الحي")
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
    val compositionSegments = remember(cogsIqd, grossProfitIqd, extended, scheme) {
        listOf(
            PharmaBarSegment(cogsIqd.coerceAtLeast(0).toLong(), extended.chartBaseline, "COGS"),
            PharmaBarSegment(grossProfitIqd.coerceAtLeast(0).toLong(), scheme.primary, "ربح إجمالي")
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        tonalElevation = PharmaTheme.elevation.card,
        shadowElevation = PharmaTheme.elevation.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "الملخص المالي التقديري",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                TextButton(onClick = onOpenFinance, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("التفاصيل", maxLines = 1)
                }
            }
            if (cogsIqd > 0 || grossProfitIqd > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    PharmaStackedSegmentBar(
                        segments = compositionSegments,
                        height = 7.dp,
                        modifier = Modifier.testTag("dash_finance_composition_bar")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CompositionDot(color = extended.chartBaseline, label = "التكلفة التقديرية")
                        CompositionDot(color = scheme.primary, label = "الربح الإجمالي")
                    }
                }
            }
            HorizontalDivider(color = extended.divider.copy(alpha = 0.7f))
            SnapshotRow("صافي المبيعات", SimulationCalculators.formatIqd(netSalesIqd), scheme.primary)
            SnapshotRow("التكلفة التقديرية (COGS)", SimulationCalculators.formatIqd(cogsIqd), scheme.onSurfaceVariant)
            SnapshotRow("الربح الإجمالي التقديري", SimulationCalculators.formatIqd(grossProfitIqd), scheme.secondary)

            // Isolated demo expenses framed calmly so they are never confused with operating sales
            Surface(
                shape = PharmaTheme.shapes.small,
                color = extended.warningContainer.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    SnapshotRow("مصروفات تجريبية (معزولة)", SimulationCalculators.formatIqd(demoExpensesIqd), extended.warning)
                }
            }

            HorizontalDivider(color = extended.divider.copy(alpha = 0.7f))
            SnapshotRow("صافي النقد", SimulationCalculators.formatIqd(cashNetIqd), scheme.onSurface)
            SnapshotRow("صافي البطاقة", SimulationCalculators.formatIqd(cardNetIqd), scheme.onSurface)
            SnapshotRow("ذمم العملاء", SimulationCalculators.formatIqd(receivablesIqd), scheme.onSurfaceVariant)
            SnapshotRow(
                "ذمم الموردين المفتوحة",
                SimulationCalculators.formatIqd(payablesIqd),
                if (payablesIqd > 0) extended.critical else extended.success
            )
            SnapshotRow("الوصفات (بانتظار / مصروفة)", "$rxPendingCount / $rxDispensedCount", scheme.primary)
        }
    }
}

@Composable
private fun CompositionDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SnapshotRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(value, style = PharmaNumericStyles.tableAmount, color = valueColor, maxLines = 1)
    }
}

@Composable
private fun InvoicePreviewSheet(
    invoice: SimSaleInvoice,
    onDismiss: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    PharmaModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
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
                Text("معاينة مستند تجريبي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            "${line.medicineName} × ${line.quantity}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text(SimulationCalculators.formatIqd(line.lineSubtotalIqd), style = PharmaNumericStyles.tableAmount)
                    }
                }
                HorizontalDivider(color = extended.divider)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("طريقة الدفع", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(invoice.paymentMode.labelAr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("صافي الفاتورة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(SimulationCalculators.formatIqd(invoice.netTotalIqd), style = PharmaNumericStyles.kpiValue, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
