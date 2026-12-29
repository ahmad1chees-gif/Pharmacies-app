package com.example.ui.modules.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimPeriodReport
import com.example.simulation.engine.SimSupplierInvoicePaymentSummary
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimExpenseCategory
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimulationState
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.StructuredFormSection

/**
 * Resolves internal simulation reference IDs to human-readable document numbers
 * strictly from current [SimulationState] without inventing numbers or leaking raw IDs.
 */
internal fun formatSimulationReference(state: SimulationState, referenceId: String): String {
    val ref = referenceId.trim()
    if (ref.isEmpty()) return "—"
    if (ref.equals("SEED", ignoreCase = true)) return "رصيد افتتاحي"

    state.invoices.firstOrNull { it.id == ref }?.invoiceNumber?.let { return it }
    state.purchaseOrders.firstOrNull { it.id == ref }?.poNumber?.let { return it }
    state.goodsReceipts.firstOrNull { it.id == ref }?.grnNumber?.let { return it }
    state.saleReturns.firstOrNull { it.id == ref }?.returnNumber?.let { return it }
    state.prescriptions.firstOrNull { it.id == ref }?.rxNumber?.let { return it }
    state.shifts.firstOrNull { it.id == ref }?.shiftCode?.let { return it }
    state.batches.firstOrNull { it.id == ref }?.batchNumber?.let { return it }
    state.demoExpenses.firstOrNull { it.id == ref }?.expenseNumber?.let { return it }
    state.officeNotes.firstOrNull { it.id == ref }?.noteNumber?.let { return it }

    val upper = ref.uppercase()
    val humanPrefixes = listOf("INV-", "PO-", "GRN-", "RET-", "RX-", "SH-", "SHF-", "SHIFT-", "EXP-", "MEMO-")
    if (humanPrefixes.any { upper.startsWith(it) }) return ref

    val lower = ref.lowercase()
    val internalPrefixes = listOf(
        "inv_", "po_", "grn_", "ret_", "rx_", "shf_", "shift_",
        "fin_", "bat_", "med_", "sup_", "ui_", "note_", "exp_", "seed_"
    )
    if (internalPrefixes.any { lower.startsWith(it) }) return "مرجع داخلي"

    return ref
}

@Composable
fun FinanceSummaryRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = PharmaNumericStyles.tableAmount, color = valueColor)
    }
}

@Composable
fun FinancePeriodReportSection(
    dailyReport: SimPeriodReport,
    cumulativeReport: SimPeriodReport
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(dailyReport, cumulativeReport).forEach { report ->
            StructuredFormSection(
                title = report.periodLabelAr,
                subtitle = "${report.invoiceCount} فاتورة • ${report.returnCount} مرتجع (تقرير تقديري غير قانوني)"
            ) {
                FinanceSummaryRow("صافي المبيعات", SimulationCalculators.formatIqd(report.netSalesIqd), scheme.primary)
                FinanceSummaryRow("التكلفة التقديرية (COGS)", SimulationCalculators.formatIqd(report.estimatedCogsIqd), scheme.onSurfaceVariant)
                FinanceSummaryRow("الربح الإجمالي التقديري", SimulationCalculators.formatIqd(report.estimatedGrossProfitIqd), scheme.secondary)
                FinanceSummaryRow("المصروفات التجريبية (مفصولة)", SimulationCalculators.formatIqd(report.demoExpensesTotalIqd), extended.warning)
                HorizontalDivider(color = extended.divider)
                FinanceSummaryRow("النتيجة التشغيلية التوضيحية", SimulationCalculators.formatIqd(report.illustrativeOperatingResultIqd), if (report.illustrativeOperatingResultIqd >= 0) scheme.primary else extended.critical)
                FinanceSummaryRow("صافي التحصيل النقدي", SimulationCalculators.formatIqd(report.cashCollectedIqd), scheme.onSurface)
                FinanceSummaryRow("المدفوع للموردين", SimulationCalculators.formatIqd(report.supplierPaidIqd), extended.critical)
            }
        }
    }
}

@Composable
fun RecordDemoExpenseDialog(
    onDismiss: () -> Unit,
    onSubmit: (SimulationAction.RecordDemoExpense) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
    var catName by rememberSaveable { mutableStateOf(SimExpenseCategory.UTILITIES.name) }
    val selectedCategory = SimExpenseCategory.entries.firstOrNull { it.name == catName } ?: SimExpenseCategory.UTILITIES
    var title by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    val submitEventId = rememberSaveable { "ui_fin_exp_${System.nanoTime()}" }
    var submitted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extended.cardSurface,
        title = { Text("تسجيل مصروف تشغيلي تجريبي") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "يُحفظ هذا البند في سجل المصروفات التجريبية المنفصل ولا يغيّر نقد البيع الفعلي.",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.onWarningContainer
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SimExpenseCategory.entries, key = { it.name }) { cat ->
                        FilterChip(
                            selected = cat == selectedCategory,
                            onClick = { catName = cat.name },
                            label = { Text(cat.labelAr, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("وصف المصروف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("fin_exp_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("المبلغ (IQD)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("fin_exp_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (localError != null) {
                    Text(localError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extended.critical)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (submitted) return@Button
                    val res = onSubmit(
                        SimulationAction.RecordDemoExpense(
                            eventId = submitEventId,
                            category = selectedCategory,
                            title = title,
                            amountIqd = amountText.toIntOrNull() ?: 0,
                            note = note
                        )
                    )
                    if (res is SimActionResult.Rejected) localError = res.reasonAr else submitted = true
                },
                enabled = !submitted,
                modifier = Modifier.heightIn(min = 48.dp).testTag("fin_exp_confirm_button")
            ) { Text("حفظ البند") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        }
    )
}

@Composable
fun CollectCustomerDebtDialog(
    maxReceivableIqd: Int,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
    var amountText by rememberSaveable { mutableStateOf(maxReceivableIqd.toString()) }
    var note by rememberSaveable { mutableStateOf("تحصيل نقدي تجريبي من ذمم العملاء") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extended.cardSurface,
        title = { Text("تحصيل نقدي من ذمم العملاء") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الذمم المفتوحة الحالية: ${SimulationCalculators.formatIqd(maxReceivableIqd)}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("مبلغ التحصيل (IQD)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("fin_collect_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("البيان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (localError != null) {
                    Text(localError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extended.critical)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (submitted) return@Button
                    val res = onSubmit(amountText.toIntOrNull() ?: 0, note)
                    if (res is SimActionResult.Rejected) localError = res.reasonAr else submitted = true
                },
                enabled = !submitted,
                modifier = Modifier.heightIn(min = 48.dp).testTag("fin_collect_confirm_button")
            ) { Text("تأكيد التحصيل") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceSupplierPayDialog(
    supplierName: String,
    outstandingIqd: Int,
    onDismiss: () -> Unit,
    onSubmit: (amountIqd: Int, note: String, targetInvoiceEntryId: String?) -> SimActionResult,
    openInvoices: List<SimSupplierInvoicePaymentSummary> = emptyList(),
    unallocatedPaymentsIqd: Int = 0,
    poNumberById: Map<String, String> = emptyMap()
) {
    val extended = PharmaTheme.extendedColors
    // Default is strictly null (general unallocated payment — never auto-allocated to an invoice).
    var selectedInvoiceId by rememberSaveable(supplierName) { mutableStateOf<String?>(null) }
    val selectedInvoice = remember(openInvoices, selectedInvoiceId) {
        selectedInvoiceId?.let { id -> openInvoices.firstOrNull { it.invoiceEntryId == id } }
    }
    val maxAllowedIqd = if (selectedInvoice != null) {
        minOf(selectedInvoice.remainingIqd, outstandingIqd)
    } else {
        outstandingIqd
    }
    var amountText by rememberSaveable(supplierName) { mutableStateOf(outstandingIqd.toString()) }
    var note by rememberSaveable(supplierName) { mutableStateOf("سداد نقدي تجريبي للمورد") }
    var localError by rememberSaveable(supplierName) { mutableStateOf<String?>(null) }
    var submitted by remember(supplierName) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extended.cardSurface,
        title = { Text("سداد للمورد: $supplierName") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    if (selectedInvoice != null) {
                        val poLabel = poNumberById[selectedInvoice.poId]?.let { " ($it)" }.orEmpty()
                        "الفاتورة المختارة: ${selectedInvoice.invoiceEntryId}$poLabel — المتبقي: ${SimulationCalculators.formatIqd(selectedInvoice.remainingIqd)} (سقف الدفع: ${SimulationCalculators.formatIqd(maxAllowedIqd)})"
                    } else {
                        "المبلغ المستحق العام: ${SimulationCalculators.formatIqd(outstandingIqd)} (غير مخصّصة لفاتورة)"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                if (unallocatedPaymentsIqd > 0) {
                    Text(
                        "دفعات سابقة غير مخصصة: ${SimulationCalculators.formatIqd(unallocatedPaymentsIqd)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.warning
                    )
                }
                if (openInvoices.isNotEmpty()) {
                    Text("اختيار فاتورة (اختياري):", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedInvoiceId == null,
                            onClick = {
                                selectedInvoiceId = null
                                amountText = outstandingIqd.toString()
                                localError = null
                            },
                            label = { Text("حساب عام (غير مخصصة)", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("fin_sup_pay_invoice_general")
                        )
                        openInvoices.forEach { inv ->
                            val poLabel = poNumberById[inv.poId] ?: inv.poId
                            FilterChip(
                                selected = selectedInvoiceId == inv.invoiceEntryId,
                                onClick = {
                                    selectedInvoiceId = inv.invoiceEntryId
                                    amountText = minOf(inv.remainingIqd, outstandingIqd).toString()
                                    localError = null
                                },
                                label = { Text("${inv.invoiceEntryId} ($poLabel)", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("fin_sup_pay_invoice_${inv.invoiceEntryId}")
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("مبلغ السداد (IQD)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("fin_sup_pay_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (localError != null) {
                    Text(localError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extended.critical)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (submitted) return@Button
                    val amt = amountText.toIntOrNull()
                    if (amt == null) {
                        localError = "أدخل مبلغاً رقمياً صالحاً."
                        return@Button
                    }
                    val res = onSubmit(amt, note, selectedInvoiceId)
                    if (res is SimActionResult.Rejected) {
                        localError = res.reasonAr
                    } else {
                        submitted = true
                        localError = null
                    }
                },
                enabled = !submitted,
                modifier = Modifier.heightIn(min = 48.dp).testTag("fin_sup_pay_confirm_button")
            ) { Text("تأكيد السداد") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialEntryPreviewSheet(
    state: SimulationState,
    entry: SimFinancialEntry,
    supplierName: String?,
    onDismiss: () -> Unit,
    invoiceSummary: SimSupplierInvoicePaymentSummary? = null
) {
    val extended = PharmaTheme.extendedColors
    val resolvedReference = remember(state, entry.referenceId) {
        formatSimulationReference(state, entry.referenceId)
    }
    val resolvedShift = remember(state.shifts, entry.shiftId) {
        entry.shiftId?.let { id ->
            state.shifts.firstOrNull { it.id == id }?.let { "${it.shiftCode} • ${it.labelAr}" }
        }
    }
    val resolvedAllocation = remember(state, entry.linkedInvoiceEntryId) {
        entry.linkedInvoiceEntryId?.let { linkedId ->
            state.financialEntries.firstOrNull { it.id == linkedId }
                ?.let { formatSimulationReference(state, it.referenceId) }
                ?.takeIf { it != "—" && it != "مرجع داخلي" }
                ?.let { "مخصصة للفاتورة $it" }
                ?: "مخصصة لفاتورة مورد"
        } ?: "غير مخصصة (حساب عام)"
    }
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
                .testTag("fin_entry_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("تفاصيل القيد المالي التجريبي", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }
            DocumentPreviewSurface(
                documentType = entry.type.labelAr,
                documentNumber = resolvedReference,
                dateLabel = if (entry.isLiveToday) "اليوم (حي)" else "فترة سابقة",
                headerSubtitle = "مرجع العملية: $resolvedReference"
            ) {
                FinanceSummaryRow("المبلغ", SimulationCalculators.formatIqd(entry.amountIqd), MaterialTheme.colorScheme.primary)
                if (resolvedShift != null) {
                    FinanceSummaryRow("الوردية المرتبطة", resolvedShift, MaterialTheme.colorScheme.onSurface)
                }
                if (supplierName != null) {
                    FinanceSummaryRow("المورد", supplierName, MaterialTheme.colorScheme.onSurface)
                }
                if (entry.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH) {
                    FinanceSummaryRow(
                        "التخصيص",
                        resolvedAllocation,
                        if (entry.linkedInvoiceEntryId != null) extended.success else extended.warning
                    )
                }
                if (entry.type == SimFinancialEntryType.SUPPLIER_INVOICE && invoiceSummary != null) {
                    FinanceSummaryRow("حالة السداد", invoiceSummary.status.labelAr, MaterialTheme.colorScheme.onSurface)
                    FinanceSummaryRow("المدفوع المخصص", SimulationCalculators.formatIqd(invoiceSummary.paidAmountIqd), extended.success)
                    FinanceSummaryRow("المتبقي", SimulationCalculators.formatIqd(invoiceSummary.remainingIqd), extended.warning)
                }
                FinanceSummaryRow("البيان", entry.note.ifBlank { "—" }, MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
