package com.example.ui.modules.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimExpenseCategory
import com.example.simulation.model.SimFinancialEntry
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.StructuredFormSection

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
                    val res = onSubmit(
                        SimulationAction.RecordDemoExpense(
                            eventId = "ui_fin_exp_${System.nanoTime()}",
                            category = selectedCategory,
                            title = title,
                            amountIqd = amountText.toIntOrNull() ?: 0,
                            note = note
                        )
                    )
                    if (res is SimActionResult.Rejected) localError = res.reasonAr
                },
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
                    val res = onSubmit(amountText.toIntOrNull() ?: 0, note)
                    if (res is SimActionResult.Rejected) localError = res.reasonAr
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("fin_collect_confirm_button")
            ) { Text("تأكيد التحصيل") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        }
    )
}

@Composable
fun FinanceSupplierPayDialog(
    supplierName: String,
    outstandingIqd: Int,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
    var amountText by rememberSaveable { mutableStateOf(outstandingIqd.toString()) }
    var note by rememberSaveable { mutableStateOf("سداد نقدي تجريبي للمورد") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extended.cardSurface,
        title = { Text("سداد للمورد: $supplierName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("المبلغ المستحق: ${SimulationCalculators.formatIqd(outstandingIqd)}", style = MaterialTheme.typography.bodySmall)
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
                    val res = onSubmit(amountText.toIntOrNull() ?: 0, note)
                    if (res is SimActionResult.Rejected) localError = res.reasonAr
                },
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
    entry: SimFinancialEntry,
    supplierName: String?,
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
                .testTag("fin_entry_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("تفاصيل القيد المالي التجريبي", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }
            DocumentPreviewSurface(
                documentType = entry.type.labelAr,
                documentNumber = entry.id.uppercase(),
                dateLabel = if (entry.isLiveToday) "اليوم (حي)" else "فترة سابقة",
                headerSubtitle = "مرجع العملية: ${entry.referenceId}"
            ) {
                FinanceSummaryRow("المبلغ", SimulationCalculators.formatIqd(entry.amountIqd), MaterialTheme.colorScheme.primary)
                FinanceSummaryRow("معرّف الحدث", entry.eventId, MaterialTheme.colorScheme.onSurfaceVariant)
                if (entry.shiftId != null) {
                    FinanceSummaryRow("الوردية المرتبطة", entry.shiftId, MaterialTheme.colorScheme.onSurface)
                }
                if (supplierName != null) {
                    FinanceSummaryRow("المورد", supplierName, MaterialTheme.colorScheme.onSurface)
                }
                FinanceSummaryRow("البيان", entry.note.ifBlank { "—" }, MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
