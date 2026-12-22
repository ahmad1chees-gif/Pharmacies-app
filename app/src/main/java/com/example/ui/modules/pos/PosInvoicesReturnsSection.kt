package com.example.ui.modules.pos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.ReturnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimSaleInvoice
import com.example.simulation.model.SimSaleInvoiceStatus
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaTableColumn

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosInvoicesReturnsSection(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    var selectedInvoiceId by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedInvoice = remember(state.invoices, selectedInvoiceId) {
        selectedInvoiceId?.let { id -> state.invoices.firstOrNull { it.id == id } }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("pos_invoices_section"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الفواتير الافتراضية (${state.invoices.size})", style = MaterialTheme.typography.titleSmall)
                Text("اضغط على أي فاتورة لمعاينة المستند أو تنفيذ مرتجع مرتبط بها (يُحوَّل تلقائياً للمعزول).", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                PharmaDataTable(
                    items = state.invoices,
                    keyOf = { it.id },
                    onRowClick = { selectedInvoiceId = it.id },
                    columns = listOf(
                        PharmaTableColumn("رقم الفاتورة", weight = 1.4f) { Text(it.invoiceNumber, style = PharmaNumericStyles.tableAmount) },
                        PharmaTableColumn("طريقة الدفع", weight = 1f) { Text(it.paymentMode.labelAr, style = MaterialTheme.typography.bodySmall) },
                        PharmaTableColumn("الصافي", weight = 1f, alignEnd = true) { Text(SimulationCalculators.formatIqd(it.netTotalIqd), style = PharmaNumericStyles.tableAmount) },
                        PharmaTableColumn("المرتجع", weight = 0.9f, alignEnd = true) { Text(SimulationCalculators.formatIqd(it.refundedTotalIqd), style = PharmaNumericStyles.tableCell) },
                        PharmaTableColumn("الحالة", weight = 1.1f, alignEnd = true) { inv ->
                            BusinessStatusChip(inv.status.labelAr, invoiceTone(inv.status))
                        }
                    ),
                    compactRowContent = { inv ->
                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("pos_inv_row_${inv.invoiceNumber}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inv.invoiceNumber, style = PharmaNumericStyles.tableAmount)
                                Text("${inv.paymentMode.labelAr} • ${SimulationCalculators.formatIqd(inv.netTotalIqd)}", style = PharmaNumericStyles.tableCell, color = scheme.onSurfaceVariant)
                            }
                            BusinessStatusChip(inv.status.labelAr, invoiceTone(inv.status))
                        }
                    }
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("سجل المرتجعات (${state.saleReturns.size})", style = MaterialTheme.typography.titleSmall)
                PharmaDataTable(
                    items = state.saleReturns,
                    keyOf = { it.id },
                    emptyTitle = "لا توجد مرتجعات مسجلة",
                    emptyMessage = "افتح أي فاتورة أعلاه واضغط تنفيذ مرتجع لتجربة التوزيع النسبي والعزل التلقائي.",
                    columns = listOf(
                        PharmaTableColumn("رقم المرتجع", weight = 1.2f) { Text(it.returnNumber, style = PharmaNumericStyles.tableAmount) },
                        PharmaTableColumn("الفاتورة الأصلية", weight = 1.3f) { Text(it.originalInvoiceNumber, style = PharmaNumericStyles.tableCell) },
                        PharmaTableColumn("الاسترداد", weight = 1f, alignEnd = true) { Text(SimulationCalculators.formatIqd(it.refundTotalIqd), style = PharmaNumericStyles.tableAmount, color = extended.critical) },
                        PharmaTableColumn("السبب", weight = 1.4f) { Text(it.reason, style = MaterialTheme.typography.labelSmall) }
                    ),
                    compactRowContent = { ret ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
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
        ModalBottomSheet(
            onDismissRequest = { selectedInvoiceId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = extended.cardSurface
        ) {
            InvoiceReturnSheetContent(
                invoice = selectedInvoice,
                onDismiss = { selectedInvoiceId = null },
                onSubmitReturn = { lines, reason ->
                    val res = onDispatch(
                        SimulationAction.ProcessReturn(
                            eventId = "ui_ret_${selectedInvoice.id}_${System.nanoTime()}",
                            originalInvoiceId = selectedInvoice.id,
                            lines = lines,
                            reason = reason
                        )
                    )
                    if (res is SimActionResult.Accepted) {
                        selectedInvoiceId = null
                    }
                }
            )
        }
    }
}

@Composable
private fun InvoiceReturnSheetContent(
    invoice: SimSaleInvoice,
    onDismiss: () -> Unit,
    onSubmitReturn: (List<ReturnLineRequest>, String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val qtyMap = remember(invoice.id) {
        mutableStateMapOf<String, Int>().apply {
            invoice.lines.forEach { put(it.medicineId, 0) }
        }
    }
    var reason by rememberSaveable(invoice.id) { mutableStateOf("مرتجع تجريبي من الفاتورة الأصلية") }
    val selectedLines = invoice.lines.mapNotNull { line ->
        val q = qtyMap[line.medicineId] ?: 0
        if (q > 0) ReturnLineRequest(line.medicineId, q) else null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
            .testTag("pos_return_sheet"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("معاينة الفاتورة وتنفيذ المرتجع", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
        }

        DocumentPreviewSurface(
            documentType = "فاتورة بيع افتراضية",
            documentNumber = invoice.invoiceNumber,
            dateLabel = invoice.dateLabel,
            headerSubtitle = "${invoice.paymentMode.labelAr} • متاح للاسترداد: ${SimulationCalculators.formatIqd(invoice.remainingRefundableIqd)}"
        ) {
            Text(
                "التوزيع الأصلي: نقد ${SimulationCalculators.formatIqd(invoice.paymentAllocation.cashIqd)} • بطاقة ${SimulationCalculators.formatIqd(invoice.paymentAllocation.cardIqd)} • ذمم ${SimulationCalculators.formatIqd(invoice.paymentAllocation.creditIqd)}",
                style = PharmaNumericStyles.tableCell,
                color = scheme.onSurfaceVariant
            )
            HorizontalDivider(color = extended.divider)
            invoice.lines.forEach { line ->
                val chosen = qtyMap[line.medicineId] ?: 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(line.medicineName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("مباع ${line.quantity} • قابل للإرجاع: ${line.returnableQuantity}", style = PharmaNumericStyles.tableCell, color = scheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (chosen > 0) qtyMap[line.medicineId] = chosen - 1 },
                            enabled = chosen > 0
                        ) { Icon(Icons.Filled.Remove, contentDescription = "تقليل", modifier = Modifier.size(16.dp)) }
                        Text(chosen.toString(), style = PharmaNumericStyles.tableAmount)
                        IconButton(
                            onClick = { if (chosen < line.returnableQuantity) qtyMap[line.medicineId] = chosen + 1 },
                            enabled = chosen < line.returnableQuantity,
                            modifier = Modifier.testTag("ret_inc_${line.medicineId}")
                        ) { Icon(Icons.Filled.Add, contentDescription = "زيادة", modifier = Modifier.size(16.dp)) }
                    }
                }
            }
        }

        if (invoice.remainingRefundableIqd > 0) {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("سبب المرتجع") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            PharmaInlineBanner(
                message = "تُحوَّل جميع الوحدات المرتجعة تلقائياً إلى دفعة معزولة قيد الفحص ولا تُعاد للبيع مباشرةً.",
                tone = BusinessStatusTone.WARNING,
                modifier = Modifier.testTag("pos_return_quarantine_banner")
            )
            Button(
                onClick = { onSubmitReturn(selectedLines, reason) },
                enabled = selectedLines.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pos_confirm_return_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.AssignmentReturn, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("تأكيد المرتجع النسبي (${selectedLines.sumOf { it.quantity }} علبة)")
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
