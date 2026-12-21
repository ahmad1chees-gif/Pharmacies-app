package com.example.ui.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.EmptyState
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.TableToolbar
import com.example.ui.navigation.WorkspaceModule

/**
 * Clean, professional ERP-style transitional workspaces for modules 2–10 during Phase R2.
 * All displayed tables and numbers read live from [SimulationState] & [SimulationSelectors]
 * — never falling back to static promotional marketing cards.
 */
@Composable
fun ModuleTransitionWorkspace(
    module: WorkspaceModule,
    state: SimulationState,
    onReturnToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = spacing.maxWorkspaceWidth)
            .testTag("workspace_module_${module.id}"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Unified module workspace header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${module.numberLabel} • ${module.titleAr}",
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BusinessStatusChip(label = module.targetPhaseLabel, tone = BusinessStatusTone.INFO)
                    }
                    Text(
                        text = module.subtitleAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onReturnToDashboard,
                    modifier = Modifier.testTag("module_back_to_dashboard")
                ) {
                    Text("لوحة التحكم", maxLines = 1)
                }
            }
        }

        item {
            when (module) {
                WorkspaceModule.MEDICINES -> MedicinesLivePreviewTable(state)
                WorkspaceModule.INVENTORY -> InventoryLivePreviewTable(state)
                WorkspaceModule.POS -> PosLivePreviewSurface(state)
                WorkspaceModule.PURCHASING -> PurchasingLivePreviewTable(state)
                WorkspaceModule.FINANCE -> FinanceLivePreviewSurface(state)
                WorkspaceModule.STAFF_SHIFTS -> ShiftsLivePreviewSurface(state)
                WorkspaceModule.ANALYTICS -> AnalyticsLivePreviewSurface(state)
                WorkspaceModule.PRESCRIPTIONS -> EmptyState(
                    title = "مساحة الوصفات والخدمات الصيدلانية جاهزة للبناء",
                    message = "ستُنفّذ نماذج الوصفات وجدولة الجرعات والتحويل المباشر لسلة نقطة البيع في المرحلة R4 ضمن نفس WorkspaceShell وSimulationStore."
                )
                WorkspaceModule.DIGITAL_OFFICE -> EmptyState(
                    title = "مساحة المكتب الرقمي والأرشيف جاهزة للبناء",
                    message = "ستُربط المستندات المتولدة تلقائياً من الفواتير والاستلام والورديات والقوالب الرسمية في المرحلة R5."
                )
                WorkspaceModule.ADMIN -> Unit
            }
        }
    }
}

@Composable
private fun MedicinesLivePreviewTable(state: SimulationState) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(state.medicines, state.batches, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) state.medicines else state.medicines.filter {
            it.tradeName.lowercase().contains(q) || it.genericName.lowercase().contains(q)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TableToolbar(
            searchQuery = query,
            onSearchChange = { query = it },
            searchPlaceholder = "بحث في الدليل الدوائي...",
            resultCountText = "${filtered.size} صنف"
        )
        PharmaDataTable(
            items = filtered,
            keyOf = { it.id },
            columns = listOf(
                PharmaTableColumn("الصنف", weight = 2f) { med ->
                    Column {
                        Text(med.tradeName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${med.genericName} • ${med.strength}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                },
                PharmaTableColumn("التصنيف", weight = 1f) { med ->
                    BusinessStatusChip(med.category.labelAr, BusinessStatusTone.NEUTRAL)
                },
                PharmaTableColumn("السعر", weight = 1f, alignEnd = true) { med ->
                    Text(SimulationCalculators.formatIqd(med.salePriceIqd), style = PharmaNumericStyles.tableAmount)
                },
                PharmaTableColumn("الرصيد الصالح", weight = 1f, alignEnd = true) { med ->
                    val qty = SimulationSelectors.sellableStockFor(state, med.id)
                    BusinessStatusChip("$qty علبة", if (qty > 0) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL)
                }
            ),
            compactRowContent = { med ->
                val qty = SimulationSelectors.sellableStockFor(state, med.id)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(med.tradeName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${med.genericName} • ${SimulationCalculators.formatIqd(med.salePriceIqd)}", style = PharmaNumericStyles.tableCell, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BusinessStatusChip("$qty متاح", if (qty > 0) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL)
                }
            }
        )
    }
}

@Composable
private fun InventoryLivePreviewTable(state: SimulationState) {
    val buckets = remember(state) { SimulationSelectors.totalStockBuckets(state) }
    var filterKey by rememberSaveable { mutableStateOf("ALL") }
    val filtered = remember(state.batches, filterKey) {
        if (filterKey == "ALL") state.batches else state.batches.filter { it.status.name == filterKey }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiStripCell("متاح سليم", buckets.available.toString(), "قابل للبيع", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            KpiStripCell("محجوز", buckets.reserved.toString(), "غير حر", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
            KpiStripCell("معزول / تالف", (buckets.isolated + buckets.damaged).toString(), "ممنوع بيعه", PharmaTheme.extendedColors.critical, Modifier.weight(1f))
        }
        TableToolbar(
            searchQuery = "",
            onSearchChange = {},
            searchPlaceholder = "تصفية الدفعات حسب الحالة أدناه",
            resultCountText = "${filtered.size} دفعة",
            filterOptions = listOf("ALL" to "الكل") + SimBatchStatus.entries.map { it.name to it.labelAr },
            selectedFilterKey = filterKey,
            onSelectFilter = { filterKey = it }
        )
        PharmaDataTable(
            items = filtered,
            keyOf = { it.id },
            columns = listOf(
                PharmaTableColumn("رقم الدفعة", weight = 1.2f) { Text(it.batchNumber, style = PharmaNumericStyles.tableAmount) },
                PharmaTableColumn("الانتهاء", weight = 1.2f) { Text("${it.expiryDateLabel} (${it.daysToExpiry}ي)", style = PharmaNumericStyles.tableCell) },
                PharmaTableColumn("متاح", weight = 0.7f, alignEnd = true) { Text(it.availableQty.toString(), style = PharmaNumericStyles.tableAmount) },
                PharmaTableColumn("معزول/تالف", weight = 0.9f, alignEnd = true) { Text("${it.isolatedQty + it.damagedQty}", style = PharmaNumericStyles.tableCell) },
                PharmaTableColumn("الحالة", weight = 1.2f, alignEnd = true) { batch ->
                    val tone = when (batch.status) {
                        SimBatchStatus.AVAILABLE -> BusinessStatusTone.SUCCESS
                        SimBatchStatus.NEAR_EXPIRY -> BusinessStatusTone.WARNING
                        else -> BusinessStatusTone.CRITICAL
                    }
                    BusinessStatusChip(batch.status.labelAr, tone)
                }
            ),
            compactRowContent = { batch ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(batch.batchNumber, style = PharmaNumericStyles.tableAmount)
                        Text("${batch.expiryDateLabel} • متاح: ${batch.availableQty} • معزول: ${batch.isolatedQty + batch.damagedQty}", style = PharmaNumericStyles.tableCell, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BusinessStatusChip(
                        batch.status.labelAr,
                        when (batch.status) {
                            SimBatchStatus.AVAILABLE -> BusinessStatusTone.SUCCESS
                            SimBatchStatus.NEAR_EXPIRY -> BusinessStatusTone.WARNING
                            else -> BusinessStatusTone.CRITICAL
                        }
                    )
                }
            }
        )
    }
}

@Composable
private fun PosLivePreviewSurface(state: SimulationState) {
    val refInvoice = state.invoices.firstOrNull()
    val cartTotals = remember(state) { SimulationSelectors.cartTotals(state) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiStripCell(
            label = "السلة النشطة في SimulationStore",
            value = "${cartTotals.itemCount} أصناف • ${SimulationCalculators.formatIqd(cartTotals.netTotalIqd)}",
            supportingText = "واجهة البيع والخصم والدفع والمرتجع الكاملة في R3",
            accentColor = MaterialTheme.colorScheme.primary
        )
        if (refInvoice != null) {
            DocumentPreviewSurface(
                documentType = "معاينة فاتورة بيع افتراضية",
                documentNumber = refInvoice.invoiceNumber,
                dateLabel = refInvoice.dateLabel,
                headerSubtitle = "صيدلية النخيل النموذجية (افتراضي)"
            ) {
                refInvoice.lines.forEach { line ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${line.medicineName} × ${line.quantity}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(SimulationCalculators.formatIqd(line.lineSubtotalIqd), style = PharmaNumericStyles.tableAmount)
                    }
                }
                HorizontalDivider(color = PharmaTheme.extendedColors.divider)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("صافي الفاتورة (${refInvoice.paymentMode.labelAr})", style = MaterialTheme.typography.titleSmall)
                    Text(SimulationCalculators.formatIqd(refInvoice.netTotalIqd), style = PharmaNumericStyles.kpiValue, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun PurchasingLivePreviewTable(state: SimulationState) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PharmaDataTable(
            items = state.purchaseOrders,
            keyOf = { it.id },
            columns = listOf(
                PharmaTableColumn("رقم الطلب", weight = 1.2f) { Text(it.poNumber, style = PharmaNumericStyles.tableAmount) },
                PharmaTableColumn("التاريخ", weight = 1f) { Text(it.dateLabel, style = PharmaNumericStyles.tableCell) },
                PharmaTableColumn("الأصناف / FOC", weight = 1.2f) { Text("${it.totalOrderedPaidPacks} + ${it.totalOrderedFocPacks} مجاناً", style = PharmaNumericStyles.tableCell) },
                PharmaTableColumn("القيمة", weight = 1f, alignEnd = true) { Text(SimulationCalculators.formatIqd(it.totalOrderedCostIqd), style = PharmaNumericStyles.tableAmount) },
                PharmaTableColumn("الحالة", weight = 1.2f, alignEnd = true) { po ->
                    val tone = when (po.status) {
                        SimPurchaseOrderStatus.RECEIVED, SimPurchaseOrderStatus.INVOICED -> BusinessStatusTone.SUCCESS
                        SimPurchaseOrderStatus.ORDERED, SimPurchaseOrderStatus.PARTIALLY_RECEIVED -> BusinessStatusTone.WARNING
                        SimPurchaseOrderStatus.CANCELLED -> BusinessStatusTone.CRITICAL
                        SimPurchaseOrderStatus.DRAFT -> BusinessStatusTone.NEUTRAL
                    }
                    BusinessStatusChip(po.status.labelAr, tone)
                }
            ),
            compactRowContent = { po ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(po.poNumber, style = PharmaNumericStyles.tableAmount)
                        Text("${po.totalOrderedPaidPacks}+${po.totalOrderedFocPacks} FOC • ${SimulationCalculators.formatIqd(po.totalOrderedCostIqd)}", style = PharmaNumericStyles.tableCell, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BusinessStatusChip(po.status.labelAr, BusinessStatusTone.INFO)
                }
            }
        )
    }
}

@Composable
private fun FinanceLivePreviewSurface(state: SimulationState) {
    val fin = remember(state) { SimulationSelectors.financeSummary(state) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiStripCell("صافي المبيعات", SimulationCalculators.formatIqd(fin.netSalesIqd), "مشتق حياً", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            KpiStripCell("الربح التقديري", SimulationCalculators.formatIqd(fin.estimatedGrossProfitIqd), "بعد التكلفة التقديرية", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiStripCell("ذمم الموردين", SimulationCalculators.formatIqd(fin.supplierPayablesIqd), "التزامات مفتوحة", PharmaTheme.extendedColors.warning, Modifier.weight(1f))
            KpiStripCell("صندوق الوردية", SimulationCalculators.formatIqd(fin.activeShiftCashBoxIqd), "النقد المتوقع", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ShiftsLivePreviewSurface(state: SimulationState) {
    val active = state.shifts.firstOrNull { it.id == state.activeShiftId }
    val expected = active?.let { SimulationSelectors.shiftExpectedCashIqd(state, it.id) } ?: 0
    KpiStripCell(
        label = active?.let { "${it.labelAr} • ${it.shiftCode}" } ?: "لا توجد وردية مفتوحة",
        value = SimulationCalculators.formatIqd(expected),
        supportingText = active?.pharmacistName ?: "معالج الجرد الأعمى الكامل في المرحلة R4",
        accentColor = if (active != null) MaterialTheme.colorScheme.primary else PharmaTheme.extendedColors.warning
    )
}

@Composable
private fun AnalyticsLivePreviewSurface(state: SimulationState) {
    val analytics = remember(state) { SimulationSelectors.analyticsSummary(state) }
    PharmaDataTable(
        items = analytics.topMovers.take(5),
        keyOf = { it.medicineId },
        columns = listOf(
            PharmaTableColumn("الصنف", weight = 2f) { Text(it.tradeName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            PharmaTableColumn("صافي المباع", weight = 1f, alignEnd = true) { Text(it.netSoldPacks.toString(), style = PharmaNumericStyles.tableAmount) },
            PharmaTableColumn("المتبقي", weight = 1f, alignEnd = true) { Text(it.sellableStockPacks.toString(), style = PharmaNumericStyles.tableCell) }
        ),
        compactRowContent = { rank ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(rank.tradeName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("مباع ${rank.netSoldPacks} • متاح ${rank.sellableStockPacks}", style = PharmaNumericStyles.tableCell)
            }
        }
    )
}
