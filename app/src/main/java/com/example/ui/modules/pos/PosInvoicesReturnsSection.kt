package com.example.ui.modules.pos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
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
import com.example.simulation.action.ReturnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import androidx.compose.ui.draw.clip
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimSaleInvoice
import com.example.simulation.model.SimSaleInvoiceStatus
import com.example.simulation.model.SimSaleReturn
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.PharmaCountPill
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaModalBottomSheet
import com.example.ui.components.PharmaTableColumn

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PosInvoicesReturnsSection(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    modifier: Modifier = Modifier,
    invoiceCustomerRefs: Map<String, String> = emptyMap(),
    initialSelectedInvoiceId: String? = null,
    onConsumeSelectedInvoice: () -> Unit = {},
    initialSelectedReturnId: String? = null,
    onConsumeSelectedReturn: () -> Unit = {},
    onOpenInventoryBatch: (String) -> Unit = {},
    onOpenMedicine: (String) -> Unit = {},
    onOpenPosSell: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    var selectedInvoiceId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedReturnId by rememberSaveable { mutableStateOf<String?>(null) }
    var statusFilterKey by rememberSaveable { mutableStateOf("ALL") }
    var returnDraftQtyMap by rememberSaveable(selectedInvoiceId, stateSaver = ReturnQtyMapSaver) {
        mutableStateOf(emptyMap())
    }
    var returnDraftReason by rememberSaveable(selectedInvoiceId) {
        mutableStateOf("مرتجع تجريبي من الفاتورة الأصلية")
    }

    LaunchedEffect(initialSelectedInvoiceId) {
        if (initialSelectedInvoiceId != null) {
            selectedInvoiceId = initialSelectedInvoiceId
            onConsumeSelectedInvoice()
        }
    }
    LaunchedEffect(initialSelectedReturnId) {
        if (initialSelectedReturnId != null) {
            if (state.saleReturns.any { it.id == initialSelectedReturnId }) {
                selectedReturnId = initialSelectedReturnId
            }
            onConsumeSelectedReturn()
        }
    }

    val totalInvoicesNetIqd = remember(state.invoices) {
        state.invoices.sumOf { it.netTotalIqd }
    }
    val totalRefundsIqd = remember(state.saleReturns) {
        state.saleReturns.sumOf { it.refundTotalIqd }
    }
    val filteredInvoices = remember(state.invoices, statusFilterKey) {
        if (statusFilterKey == "ALL") state.invoices
        else state.invoices.filter { it.status.name == statusFilterKey }
    }
    val selectedInvoice = remember(state.invoices, selectedInvoiceId) {
        selectedInvoiceId?.let { id -> state.invoices.firstOrNull { it.id == id } }
    }
    val selectedReturn = remember(state.saleReturns, selectedReturnId) {
        selectedReturnId?.let { id -> state.saleReturns.firstOrNull { it.id == id } }
    }
    val medNameById = remember(state.medicines) {
        state.medicines.associate { it.id to it.tradeName }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("pos_invoices_section"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "pos_invoices_summary") {
            PosInvoicesSummaryHeader(
                invoiceCount = state.invoices.size,
                netSalesIqd = totalInvoicesNetIqd,
                returnCount = state.saleReturns.size,
                refundTotalIqd = totalRefundsIqd
            )
        }

        item(key = "pos_invoices_table_block") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("الفواتير الافتراضية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    PharmaCountPill(text = filteredInvoices.size.toString(), selected = true)
                }
                Text(
                    "اضغط على أي فاتورة لمعاينة المستند أو تنفيذ مرتجع مرتبط بها (يُحوَّل تلقائياً للمعزول).",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val filters = listOf("ALL" to "الكل") + SimSaleInvoiceStatus.entries.map { it.name to it.labelAr }
                    filters.forEach { (key, label) ->
                        val selected = statusFilterKey == key
                        FilterChip(
                            selected = selected,
                            onClick = { statusFilterKey = key },
                            label = {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primaryContainer,
                                selectedLabelColor = scheme.primary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pos_inv_filter_$key")
                        )
                    }
                }
                PharmaDataTable(
                    items = filteredInvoices,
                    keyOf = { it.id },
                    selectedKey = selectedInvoiceId,
                    onRowClick = { selectedInvoiceId = it.id },
                    columns = listOf(
                        PharmaTableColumn("رقم الفاتورة", weight = 1.4f) { Text(it.invoiceNumber, style = PharmaNumericStyles.tableAmount) },
                        PharmaTableColumn("طريقة الدفع", weight = 1f) { inv ->
                            val customerRef = invoiceCustomerRefs[inv.id]
                            Column {
                                Text(inv.paymentMode.labelAr, style = MaterialTheme.typography.bodySmall)
                                if (!customerRef.isNullOrBlank()) {
                                    Text(
                                        "العميل: $customerRef",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        PharmaTableColumn("الصافي", weight = 1f, alignEnd = true) { Text(SimulationCalculators.formatIqd(it.netTotalIqd), style = PharmaNumericStyles.tableAmount) },
                        PharmaTableColumn("المرتجع", weight = 0.9f, alignEnd = true) { Text(SimulationCalculators.formatIqd(it.refundedTotalIqd), style = PharmaNumericStyles.tableCell) },
                        PharmaTableColumn("الحالة", weight = 1.1f, alignEnd = true) { inv ->
                            BusinessStatusChip(inv.status.labelAr, invoiceTone(inv.status))
                        }
                    ),
                    compactRowContent = { inv ->
                        val customerRef = invoiceCustomerRefs[inv.id]
                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("pos_inv_row_${inv.invoiceNumber}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inv.invoiceNumber, style = PharmaNumericStyles.tableAmount)
                                Text(
                                    buildString {
                                        append("${inv.paymentMode.labelAr} • ${SimulationCalculators.formatIqd(inv.netTotalIqd)}")
                                        if (!customerRef.isNullOrBlank()) append(" • العميل: $customerRef")
                                    },
                                    style = PharmaNumericStyles.tableCell,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            BusinessStatusChip(inv.status.labelAr, invoiceTone(inv.status))
                        }
                    }
                )
            }
        }

        item(key = "pos_returns_table_block") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.AssignmentReturn,
                        contentDescription = null,
                        tint = if (state.saleReturns.isNotEmpty()) extended.critical else scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("سجل المرتجعات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    PharmaCountPill(
                        text = state.saleReturns.size.toString(),
                        tone = if (state.saleReturns.isNotEmpty()) BusinessStatusTone.CRITICAL else null
                    )
                }
                PharmaDataTable(
                    items = state.saleReturns,
                    keyOf = { it.id },
                    selectedKey = selectedReturnId,
                    onRowClick = { selectedReturnId = it.id },
                    emptyTitle = "لا توجد مرتجعات مسجلة",
                    emptyMessage = "افتح أي فاتورة أعلاه واضغط تنفيذ مرتجع لتجربة التوزيع النسبي والعزل التلقائي.",
                    columns = listOf(
                        PharmaTableColumn("رقم المرتجع", weight = 1.2f) {
                            Text(
                                it.returnNumber,
                                style = PharmaNumericStyles.tableAmount,
                                modifier = Modifier.testTag("pos_ret_row_${it.returnNumber}")
                            )
                        },
                        PharmaTableColumn("الفاتورة الأصلية", weight = 1.3f) { Text(it.originalInvoiceNumber, style = PharmaNumericStyles.tableCell) },
                        PharmaTableColumn("الاسترداد", weight = 1f, alignEnd = true) { Text(SimulationCalculators.formatIqd(it.refundTotalIqd), style = PharmaNumericStyles.tableAmount, color = extended.critical) },
                        PharmaTableColumn("السبب", weight = 1.4f) { Text(it.reason, style = MaterialTheme.typography.labelSmall) }
                    ),
                    compactRowContent = { ret ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pos_ret_row_${ret.returnNumber}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ret.returnNumber} ← ${ret.originalInvoiceNumber}", style = PharmaNumericStyles.tableAmount)
                                Text(ret.reason, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            }
                            BusinessStatusChip(SimulationCalculators.formatIqd(ret.refundTotalIqd), BusinessStatusTone.CRITICAL)
                        }
                    }
                )
            }
        }
    }

    if (selectedInvoice != null) {
        val returnEventId = rememberSaveable(selectedInvoice.id) {
            "ui_ret_${selectedInvoice.id}_${System.nanoTime()}"
        }
        var returnAccepted by remember(selectedInvoice.id) { mutableStateOf(false) }
        PharmaModalBottomSheet(
            onDismissRequest = { selectedInvoiceId = null }
        ) {
            InvoiceReturnSheetContent(
                invoice = selectedInvoice,
                customerRef = invoiceCustomerRefs[selectedInvoice.id],
                qtyMap = returnDraftQtyMap,
                onQtyMapChange = { returnDraftQtyMap = it },
                reason = returnDraftReason,
                onReasonChange = { returnDraftReason = it },
                onDismiss = { selectedInvoiceId = null },
                onOpenInventoryBatch = { batchId ->
                    selectedInvoiceId = null
                    onOpenInventoryBatch(batchId)
                },
                onOpenMedicine = { medId ->
                    selectedInvoiceId = null
                    onOpenMedicine(medId)
                },
                onOpenPosSell = {
                    selectedInvoiceId = null
                    onOpenPosSell()
                },
                onSubmitReturn = { lines, reason ->
                    if (returnAccepted) return@InvoiceReturnSheetContent
                    val res = onDispatch(
                        SimulationAction.ProcessReturn(
                            eventId = returnEventId,
                            originalInvoiceId = selectedInvoice.id,
                            lines = lines,
                            reason = reason
                        )
                    )
                    if (res is SimActionResult.Accepted) {
                        returnAccepted = true
                        selectedInvoiceId = null
                    }
                }
            )
        }
    }

    if (selectedReturn != null) {
        PharmaModalBottomSheet(
            onDismissRequest = { selectedReturnId = null }
        ) {
            ReturnDetailSheetContent(
                saleReturn = selectedReturn,
                medNameById = medNameById,
                onDismiss = { selectedReturnId = null },
                onOpenQuarantinedBatch = { batchId ->
                    selectedReturnId = null
                    onOpenInventoryBatch(batchId)
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReturnDetailSheetContent(
    saleReturn: SimSaleReturn,
    medNameById: Map<String, String>,
    onDismiss: () -> Unit,
    onOpenQuarantinedBatch: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
            .testTag("pos_return_detail_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("تفاصيل المرتجع والدفعات المعزولة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
        }

        DocumentPreviewSurface(
            documentType = "مستند مرتجع عميل",
            documentNumber = saleReturn.returnNumber,
            dateLabel = saleReturn.dateLabel,
            headerSubtitle = "الفاتورة الأصلية: ${saleReturn.originalInvoiceNumber}"
        ) {
            Text(
                text = "السبب: ${saleReturn.reason}",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
            Surface(
                shape = PharmaTheme.shapes.small,
                color = extended.criticalContainer.copy(alpha = 0.42f),
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.critical.copy(alpha = 0.30f)),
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
                        text = "إجمالي الاسترداد",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = extended.onCriticalContainer
                    )
                    Text(
                        text = SimulationCalculators.formatIqd(saleReturn.refundTotalIqd),
                        style = PharmaNumericStyles.kpiValue,
                        fontWeight = FontWeight.Bold,
                        color = extended.critical
                    )
                }
            }
            HorizontalDivider(color = extended.divider)
            saleReturn.lines.forEach { line ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = medNameById[line.medicineId] ?: line.medicineId,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${line.quantity} علبة • ${SimulationCalculators.formatIqd(line.refundGrossIqd)}",
                            style = PharmaNumericStyles.tableCell,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    line.allQuarantineBatchIds.forEach { qBatchId ->
                        Surface(
                            shape = PharmaTheme.shapes.extraSmall,
                            color = extended.warningContainer.copy(alpha = 0.6f),
                            border = BorderStroke(0.5.dp, extended.warning.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(PharmaTheme.shapes.extraSmall)
                                .clickable { onOpenQuarantinedBatch(qBatchId) }
                                .testTag("pos_ret_open_batch_$qBatchId")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Inventory2,
                                        contentDescription = null,
                                        tint = extended.onWarningContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "عرض الدفعة المعزولة ($qBatchId)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = extended.onWarningContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "فتح الدفعة المعزولة في المخزون",
                                    tint = extended.onWarningContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = extended.divider)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InvoiceReturnSheetContent(
    invoice: SimSaleInvoice,
    customerRef: String?,
    qtyMap: Map<String, Int>,
    onQtyMapChange: (Map<String, Int>) -> Unit,
    reason: String,
    onReasonChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmitReturn: (List<ReturnLineRequest>, String) -> Unit,
    onOpenInventoryBatch: (String) -> Unit = {},
    onOpenMedicine: (String) -> Unit = {},
    onOpenPosSell: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val selectedLines = invoice.lines.mapNotNull { line ->
        val q = (qtyMap[line.medicineId] ?: 0).coerceIn(0, line.returnableQuantity)
        if (q > 0) ReturnLineRequest(line.medicineId, q) else null
    }
    val selectedTotalPacks = selectedLines.sumOf { it.quantity }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp)
            .testTag("pos_return_sheet"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("معاينة الفاتورة وتنفيذ المرتجع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
        }

        if (invoice.remainingRefundableIqd > 0) {
            PharmaInlineBanner(
                message = "تُحوَّل جميع الوحدات المرتجعة تلقائياً إلى دفعة معزولة قيد الفحص ولا تُعاد للبيع مباشرةً.",
                tone = BusinessStatusTone.WARNING,
                modifier = Modifier.testTag("pos_return_quarantine_banner")
            )
        }

        DocumentPreviewSurface(
            documentType = "فاتورة بيع افتراضية",
            documentNumber = invoice.invoiceNumber,
            dateLabel = invoice.dateLabel,
            headerSubtitle = "${invoice.paymentMode.labelAr} • متاح للاسترداد: ${SimulationCalculators.formatIqd(invoice.remainingRefundableIqd)}"
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BusinessStatusChip(
                    "نقد: ${SimulationCalculators.formatIqd(invoice.paymentAllocation.cashIqd)}",
                    if (invoice.paymentAllocation.cashIqd > 0) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                )
                BusinessStatusChip(
                    "بطاقة: ${SimulationCalculators.formatIqd(invoice.paymentAllocation.cardIqd)}",
                    if (invoice.paymentAllocation.cardIqd > 0) BusinessStatusTone.INFO else BusinessStatusTone.NEUTRAL
                )
                BusinessStatusChip(
                    "ذمم: ${SimulationCalculators.formatIqd(invoice.paymentAllocation.creditIqd)}",
                    if (invoice.paymentAllocation.creditIqd > 0) BusinessStatusTone.WARNING else BusinessStatusTone.NEUTRAL
                )
            }
            if (!customerRef.isNullOrBlank()) {
                Text(
                    "العميل / مرجع الذمة: $customerRef",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary,
                    modifier = Modifier.testTag("pos_invoice_customer_ref")
                )
            }
            if (invoice.linkedPrescriptionNumber != null) {
                PharmaInlineBanner(
                    message = "صرف مرتبط بالوصفة: ${invoice.linkedPrescriptionNumber}",
                    tone = BusinessStatusTone.SUCCESS,
                    modifier = Modifier.testTag("pos_invoice_rx_banner")
                )
            }
            HorizontalDivider(color = extended.divider)
            invoice.lines.forEach { line ->
                val chosen = (qtyMap[line.medicineId] ?: 0).coerceIn(0, line.returnableQuantity)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(line.medicineName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "مباع ${line.quantity} • قابل للإرجاع: ${line.returnableQuantity}",
                                style = PharmaNumericStyles.tableCell,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = "سعر الوحدة: ${SimulationCalculators.formatIqd(line.unitPriceIqd)} • الإجمالي: ${SimulationCalculators.formatIqd(line.lineSubtotalIqd)}",
                                style = PharmaNumericStyles.tableCell,
                                color = scheme.primary,
                                modifier = Modifier.testTag("pos_invoice_line_pricing_${line.medicineId}")
                            )
                        }
                        IconButton(
                            onClick = { onOpenMedicine(line.medicineId) },
                            modifier = Modifier.testTag("pos_inv_open_med_${line.medicineId}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Medication,
                                contentDescription = "تفاصيل الدواء",
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Surface(
                            shape = PharmaTheme.shapes.small,
                            color = extended.subtleSurface.copy(alpha = 0.6f),
                            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (chosen > 0) {
                                            onQtyMapChange(qtyMap.toMutableMap().apply { put(line.medicineId, chosen - 1) })
                                        }
                                    },
                                    enabled = chosen > 0,
                                    modifier = Modifier.testTag("ret_dec_${line.medicineId}")
                                ) { Icon(Icons.Filled.Remove, contentDescription = "تقليل", modifier = Modifier.size(16.dp)) }
                                Text(
                                    chosen.toString(),
                                    style = PharmaNumericStyles.tableAmount,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = {
                                        if (chosen < line.returnableQuantity) {
                                            onQtyMapChange(qtyMap.toMutableMap().apply { put(line.medicineId, chosen + 1) })
                                        }
                                    },
                                    enabled = chosen < line.returnableQuantity,
                                    modifier = Modifier.testTag("ret_inc_${line.medicineId}")
                                ) { Icon(Icons.Filled.Add, contentDescription = "زيادة", modifier = Modifier.size(16.dp)) }
                            }
                        }
                    }
                    if (line.batchPicks.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            line.batchPicks.forEach { pick ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onOpenInventoryBatch(pick.batchId) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Inventory2,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "دفعة ${pick.batchNumber} (×${pick.quantity})",
                                            style = PharmaNumericStyles.badge
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pos_inv_open_batch_${pick.batchId}")
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = extended.divider)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("المجموع الفرعي", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                Text(
                    text = SimulationCalculators.formatIqd(invoice.subtotalIqd),
                    style = PharmaNumericStyles.tableAmount,
                    modifier = Modifier.testTag("pos_invoice_subtotal")
                )
            }
            if (invoice.discountIqd > 0) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الخصم (${invoice.discountPercent}%)", style = MaterialTheme.typography.bodySmall, color = extended.warning)
                    Text(
                        text = "-${SimulationCalculators.formatIqd(invoice.discountIqd)}",
                        style = PharmaNumericStyles.tableAmount,
                        color = extended.warning,
                        modifier = Modifier.testTag("pos_invoice_discount")
                    )
                }
            }
            Surface(
                shape = PharmaTheme.shapes.small,
                color = scheme.primaryContainer.copy(alpha = 0.42f),
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, scheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الإجمالي النهائي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = SimulationCalculators.formatIqd(invoice.netTotalIqd),
                        style = PharmaNumericStyles.kpiHero,
                        color = scheme.primary,
                        modifier = Modifier.testTag("pos_invoice_net_total")
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onOpenPosSell,
            shape = PharmaTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("pos_invoice_go_to_sell_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.PointOfSale,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("الانتقال إلى نقطة البيع", fontWeight = FontWeight.SemiBold)
        }

        if (invoice.remainingRefundableIqd > 0) {
            OutlinedTextField(
                value = reason,
                onValueChange = onReasonChange,
                label = { Text("سبب المرتجع") },
                supportingText = {
                    Text(
                        "يُحسب مبلغ الاسترداد النسبي تلقائياً بواسطة محرك المحاكاة عند التأكيد.",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSubmitReturn(selectedLines, reason) },
                enabled = selectedLines.isNotEmpty(),
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("pos_confirm_return_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.AssignmentReturn,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("تأكيد المرتجع النسبي ($selectedTotalPacks علبة)", fontWeight = FontWeight.Bold)
            }
        } else {
            BusinessStatusChip("تم إرجاع هذه الفاتورة بالكامل.", BusinessStatusTone.NEUTRAL)
        }
    }
}

private fun invoiceTone(status: SimSaleInvoiceStatus): BusinessStatusTone = when (status) {
    SimSaleInvoiceStatus.COMPLETED -> BusinessStatusTone.SUCCESS
    SimSaleInvoiceStatus.PARTIALLY_RETURNED -> BusinessStatusTone.WARNING
    SimSaleInvoiceStatus.FULLY_RETURNED -> BusinessStatusTone.CRITICAL
}

private val ReturnQtyMapSaver = listSaver<Map<String, Int>, String>(
    save = { map -> map.entries.flatMap { listOf(it.key, it.value.toString()) } },
    restore = { flat ->
        flat.chunked(2).mapNotNull { chunk ->
            val qty = chunk.getOrNull(1)?.toIntOrNull()
            if (chunk.size == 2 && qty != null) chunk[0] to qty.coerceAtLeast(0) else null
        }.toMap()
    }
)
