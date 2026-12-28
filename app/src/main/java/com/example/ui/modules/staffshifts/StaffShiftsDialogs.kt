package com.example.ui.modules.staffshifts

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
import androidx.compose.material3.ButtonDefaults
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
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimShiftReportSummary
import com.example.simulation.model.SimActionResult
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.PharmaInlineBanner

@Composable
fun ShiftLineRow(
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

/**
 * True Blind Cash Count dialog: deliberately hides expected cash balance while counting.
 * Expected cash, counted cash, variance, and alerts are revealed ONLY after closing.
 */
@Composable
fun BlindCountCloseShiftDialog(
    shiftCode: String,
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
    var countedText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var submitted by remember(shiftCode) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extended.cardSurface,
        title = { Text("جرد أعمى وإغلاق $shiftCode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "لضمان دقة الجرد الأعمى، لا يُعرض الرصيد المتوقع هنا. أدخل المبلغ النقدي المعدود فعلياً وسيُحسب الفرق فور الإغلاق.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PharmaInlineBanner(
                    message = "توضيح: المصروفات التشغيلية التجريبية محفوظة في سجل منفصل، ولا تُخصم من درج النقد ولا تدخل في حساب النقد المتوقع للوردية.",
                    tone = BusinessStatusTone.INFO,
                    modifier = Modifier.testTag("shift_blind_expenses_excluded_note")
                )
                OutlinedTextField(
                    value = countedText,
                    onValueChange = { countedText = it.filter(Char::isDigit) },
                    label = { Text("النقد المعدود (IQD)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("shift_blind_counted_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة التسليم (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("shift_blind_note_input")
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
                    val counted = countedText.toIntOrNull()
                    if (counted == null || counted < 0) {
                        localError = "يرجى إدخال مبلغ نقدي صحيح (0 أو أكثر)."
                    } else {
                        val res = onConfirm(counted, note)
                        if (res is SimActionResult.Rejected) localError = res.reasonAr else submitted = true
                    }
                },
                enabled = !submitted,
                colors = ButtonDefaults.buttonColors(containerColor = extended.critical),
                modifier = Modifier.heightIn(min = 48.dp).testTag("shift_blind_confirm_button")
            ) { Text("اعتماد الإغلاق وحساب الفرق") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        }
    )
}

@Composable
fun OpenShiftDialog(
    staffNames: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
    var label by rememberSaveable { mutableStateOf("الوردية المسائية") }
    var pharmacist by rememberSaveable { mutableStateOf(staffNames.firstOrNull() ?: "صيدلي مناوب (افتراضي)") }
    var openingText by rememberSaveable { mutableStateOf("150000") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extended.cardSurface,
        title = { Text("فتح وردية تشغيلية جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("اسم الوردية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("shift_open_label_input")
                )
                if (staffNames.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(staffNames, key = { it }) { name ->
                            FilterChip(
                                selected = name == pharmacist,
                                onClick = { pharmacist = name },
                                label = { Text(name.take(18), style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = openingText,
                    onValueChange = { openingText = it.filter(Char::isDigit) },
                    label = { Text("الرصيد الافتتاحي للصندوق (IQD)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("shift_open_cash_input")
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
                    val opening = openingText.toIntOrNull()
                    if (opening == null || opening < 0) {
                        localError = "الرصيد الافتتاحي يجب أن يكون 0 أو أكثر."
                    } else {
                        val res = onConfirm(label, pharmacist, opening)
                        if (res is SimActionResult.Rejected) localError = res.reasonAr else submitted = true
                    }
                },
                enabled = !submitted,
                modifier = Modifier.heightIn(min = 48.dp).testTag("shift_open_confirm_button")
            ) { Text("فتح الوردية") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftReportPreviewSheet(
    report: SimShiftReportSummary,
    onDismiss: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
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
                .testTag("shift_report_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("تقرير الوردية التجريبي", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }
            DocumentPreviewSurface(
                documentType = "تقرير إغلاق ومطابقة وردية",
                documentNumber = report.shift.shiftCode,
                dateLabel = report.shift.labelAr,
                headerSubtitle = report.shift.pharmacistName,
                stampText = report.shift.status.labelAr
            ) {
                ShiftLineRow("الرصيد الافتتاحي", SimulationCalculators.formatIqd(report.openingCashIqd), scheme.onSurface)
                ShiftLineRow("المبيعات النقدية", SimulationCalculators.formatIqd(report.cashSalesIqd), scheme.primary)
                ShiftLineRow("تحصيل ذمم عملاء", SimulationCalculators.formatIqd(report.customerCollectionsIqd), scheme.primary)
                ShiftLineRow("مرتجعات نقدية", SimulationCalculators.formatIqd(report.cashRefundsIqd), extended.critical)
                ShiftLineRow("مدفوعات موردين نقدية", SimulationCalculators.formatIqd(report.supplierPaymentsIqd), extended.critical)
                HorizontalDivider(color = extended.divider)
                ShiftLineRow("النقد المتوقع", SimulationCalculators.formatIqd(report.expectedCashIqd), scheme.secondary)
                Text(
                    "ملاحظة: المصروفات التشغيلية التجريبية منفصلة عن درج النقد ولا تدخل ضمن النقد المتوقع للوردية.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.testTag("shift_report_expenses_excluded_note")
                )
                if (report.countedCashIqd != null && report.varianceIqd != null) {
                    ShiftLineRow("النقد المعدود (جرد أعمى)", SimulationCalculators.formatIqd(report.countedCashIqd), scheme.onSurface)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("الفرق (Variance)", style = MaterialTheme.typography.titleSmall)
                        BusinessStatusChip(
                            label = SimulationCalculators.formatIqd(report.varianceIqd),
                            tone = if (report.varianceIqd == 0) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                        )
                    }
                }
                HorizontalDivider(color = extended.divider)
                ShiftLineRow("عدد الفواتير / الوصفات المصروفة / المرتجعات", "${report.invoiceCount} / ${report.dispensedRxCount} / ${report.returnCount}", scheme.onSurfaceVariant)
                if (!report.shift.closingNote.isNullOrBlank()) {
                    Text("ملاحظة الإغلاق: ${report.shift.closingNote}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}
