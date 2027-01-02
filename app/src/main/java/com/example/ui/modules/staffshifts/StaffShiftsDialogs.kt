package com.example.ui.modules.staffshifts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.PharmaModalBottomSheet
import com.example.ui.components.PharmaSurfaceDefaults

@Composable
fun ShiftLineRow(
    label: String,
    value: String,
    valueColor: Color,
    isEmphasized: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (isEmphasized) 3.dp else 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isEmphasized) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isEmphasized) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = PharmaNumericStyles.tableAmount,
            fontWeight = if (isEmphasized) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
internal fun ShiftHighlightMetricRow(
    label: String,
    value: String,
    containerColor: Color,
    borderColor: Color,
    valueColor: Color,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    badgeLabel: String? = null,
    badgeTone: BusinessStatusTone = BusinessStatusTone.INFO,
    emphasizeValue: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PharmaTheme.shapes.small,
        color = containerColor,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, borderColor),
        tonalElevation = PharmaTheme.elevation.flat
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (emphasizeValue) 10.dp else 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = label,
                    style = if (emphasizeValue) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = labelColor
                )
                if (!badgeLabel.isNullOrBlank()) {
                    BusinessStatusChip(label = badgeLabel, tone = badgeTone)
                }
            }
            Text(
                text = value,
                style = if (emphasizeValue) PharmaNumericStyles.kpiValue else PharmaNumericStyles.tableAmount,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1
            )
        }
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
    val scheme = MaterialTheme.colorScheme
    var countedText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var submitted by remember(shiftCode) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PharmaSurfaceDefaults.dialogShape,
        containerColor = PharmaSurfaceDefaults.dialogContainerColor,
        tonalElevation = PharmaSurfaceDefaults.dialogTonalElevation,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(PharmaTheme.shapes.small)
                        .background(extended.criticalContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = extended.critical,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "جرد أعمى وإغلاق $shiftCode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "لضمان دقة الجرد الأعمى، لا يُعرض الرصيد المتوقع هنا. أدخل المبلغ النقدي المعدود فعلياً وسيُحسب الفرق فور الإغلاق.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
                PharmaInlineBanner(
                    message = "توضيح: المصروفات النقدية تُخصم مباشرةً من صندوق الوردية، أما المصروفات غير النقدية (بطاقة / تحويل) فلا تؤثر على درج النقد.",
                    tone = BusinessStatusTone.INFO,
                    modifier = Modifier.testTag("shift_blind_expenses_excluded_note")
                )
                OutlinedTextField(
                    value = countedText,
                    onValueChange = {
                        countedText = it.filter(Char::isDigit)
                        if (localError != null) localError = null
                    },
                    label = { Text("النقد المعدود (IQD)") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shift_blind_counted_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة التسليم (اختياري)") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shift_blind_note_input")
                )
                if (localError != null) {
                    PharmaInlineBanner(
                        message = localError.orEmpty(),
                        tone = BusinessStatusTone.CRITICAL
                    )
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
                shape = PharmaTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(containerColor = extended.critical),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("shift_blind_confirm_button")
            ) {
                Text("اعتماد الإغلاق وحساب الفرق", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء", maxLines = 1)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpenShiftDialog(
    staffNames: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int) -> SimActionResult
) {
    val scheme = MaterialTheme.colorScheme
    var label by rememberSaveable { mutableStateOf("الوردية المسائية") }
    var pharmacist by rememberSaveable { mutableStateOf(staffNames.firstOrNull() ?: "صيدلي مناوب (افتراضي)") }
    var openingText by rememberSaveable { mutableStateOf("150000") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PharmaSurfaceDefaults.dialogShape,
        containerColor = PharmaSurfaceDefaults.dialogContainerColor,
        tonalElevation = PharmaSurfaceDefaults.dialogTonalElevation,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(PharmaTheme.shapes.small)
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LockOpen,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "فتح وردية تشغيلية جديدة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = {
                        label = it
                        if (localError != null) localError = null
                    },
                    label = { Text("اسم الوردية") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shift_open_label_input")
                )
                if (staffNames.isNotEmpty()) {
                    Text(
                        text = "الصيدلي المسؤول",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        staffNames.forEach { name ->
                            val selected = name == pharmacist
                            FilterChip(
                                selected = selected,
                                onClick = { pharmacist = name },
                                label = {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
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
                OutlinedTextField(
                    value = openingText,
                    onValueChange = {
                        openingText = it.filter(Char::isDigit)
                        if (localError != null) localError = null
                    },
                    label = { Text("الرصيد الافتتاحي للصندوق (IQD)") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shift_open_cash_input")
                )
                if (localError != null) {
                    PharmaInlineBanner(
                        message = localError.orEmpty(),
                        tone = BusinessStatusTone.CRITICAL
                    )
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
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("shift_open_confirm_button")
            ) {
                Text("فتح الوردية", maxLines = 1)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء", maxLines = 1)
            }
        }
    )
}

@Composable
fun ShiftReportPreviewSheet(
    report: SimShiftReportSummary,
    onDismiss: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val variance = report.varianceIqd
    val hasCountedResult = report.countedCashIqd != null && variance != null
    val reconciliationTone = when {
        !hasCountedResult -> BusinessStatusTone.INFO
        variance == 0 -> BusinessStatusTone.SUCCESS
        else -> BusinessStatusTone.CRITICAL
    }
    val reconciliationLabel = when {
        !hasCountedResult -> "وردية نشطة — لم يُجرَ الجرد بعد"
        variance == 0 -> "الصندوق مطابق تماماً"
        variance != null && variance > 0 -> "زيادة في الصندوق"
        else -> "عجز في الصندوق"
    }

    PharmaModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("shift_report_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "تقرير الوردية التجريبي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${report.shift.shiftCode} • ${report.shift.labelAr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            // Reconciliation Status Banner at the top for immediate scan
            PharmaInlineBanner(
                title = "حالة مطابقة الصندوق",
                message = if (hasCountedResult && variance != null) {
                    "$reconciliationLabel • الفرق المسجل: ${SimulationCalculators.formatIqd(variance)}"
                } else {
                    reconciliationLabel
                },
                tone = reconciliationTone
            )

            DocumentPreviewSurface(
                documentType = "تقرير إغلاق ومطابقة وردية",
                documentNumber = report.shift.shiftCode,
                dateLabel = report.shift.labelAr,
                headerSubtitle = report.shift.pharmacistName,
                stampText = report.shift.status.labelAr
            ) {
                // Focal expected cash balance
                ShiftHighlightMetricRow(
                    label = "النقد المتوقع في الصندوق",
                    value = SimulationCalculators.formatIqd(report.expectedCashIqd),
                    containerColor = scheme.primaryContainer.copy(alpha = 0.30f),
                    borderColor = scheme.primary.copy(alpha = 0.22f),
                    valueColor = scheme.primary,
                    emphasizeValue = true
                )

                // Focal cash sales summary
                ShiftHighlightMetricRow(
                    label = "إجمالي المبيعات النقدية",
                    value = SimulationCalculators.formatIqd(report.cashSalesIqd),
                    containerColor = extended.successContainer.copy(alpha = 0.30f),
                    borderColor = extended.success.copy(alpha = 0.20f),
                    valueColor = extended.success
                )

                if (hasCountedResult && report.countedCashIqd != null && variance != null) {
                    val isMatched = variance == 0
                    ShiftHighlightMetricRow(
                        label = "الفرق (Variance)",
                        value = SimulationCalculators.formatIqd(variance),
                        containerColor = if (isMatched) {
                            extended.successContainer.copy(alpha = 0.34f)
                        } else {
                            extended.criticalContainer.copy(alpha = 0.34f)
                        },
                        borderColor = if (isMatched) {
                            extended.success.copy(alpha = 0.24f)
                        } else {
                            extended.critical.copy(alpha = 0.24f)
                        },
                        valueColor = if (isMatched) extended.success else extended.critical,
                        badgeLabel = reconciliationLabel,
                        badgeTone = reconciliationTone
                    )
                    ShiftLineRow(
                        label = "النقد المعدود (جرد أعمى)",
                        value = SimulationCalculators.formatIqd(report.countedCashIqd),
                        valueColor = scheme.onSurface,
                        isEmphasized = true
                    )
                }

                PharmaInlineBanner(
                    message = "ملاحظة: المصروفات النقدية تُخصم من درج النقد وتظهر أدناه، بينما المصروفات غير النقدية لا تدخل في النقد المتوقع للوردية.",
                    tone = BusinessStatusTone.INFO,
                    modifier = Modifier.testTag("shift_report_expenses_excluded_note")
                )

                HorizontalDivider(color = extended.divider)
                ShiftLineRow("الرصيد الافتتاحي", SimulationCalculators.formatIqd(report.openingCashIqd), scheme.onSurface)
                ShiftLineRow("تحصيل ذمم عملاء (نقدي)", SimulationCalculators.formatIqd(report.customerCollectionsIqd), scheme.primary)
                if (report.customerCollectionsCardIqd > 0) {
                    ShiftLineRow("تحصيل ذمم بالبطاقة (خارج الدرج)", SimulationCalculators.formatIqd(report.customerCollectionsCardIqd), scheme.onSurfaceVariant)
                }
                if (report.cashInIqd > 0) {
                    ShiftLineRow("إيداعات نقدية (Cash In)", "+${SimulationCalculators.formatIqd(report.cashInIqd)}", scheme.primary)
                }
                ShiftLineRow("مرتجعات نقدية", SimulationCalculators.formatIqd(report.cashRefundsIqd), extended.critical)
                ShiftLineRow("مدفوعات موردين نقدية", SimulationCalculators.formatIqd(report.supplierPaymentsIqd), extended.critical)
                if (report.cashExpensesIqd > 0) {
                    ShiftLineRow("مصروفات تشغيلية نقدية", "-${SimulationCalculators.formatIqd(report.cashExpensesIqd)}", extended.critical)
                }
                if (report.cashDropIqd > 0) {
                    ShiftLineRow("سحوبات نقدية (Cash Drop)", "-${SimulationCalculators.formatIqd(report.cashDropIqd)}", extended.warning)
                }
                if (report.nonCashExpensesIqd > 0) {
                    ShiftLineRow("مصروفات غير نقدية (معلومة فقط)", SimulationCalculators.formatIqd(report.nonCashExpensesIqd), scheme.onSurfaceVariant)
                }

                HorizontalDivider(color = extended.divider)
                ShiftLineRow(
                    "عدد الفواتير / الوصفات المصروفة / المرتجعات",
                    "${report.invoiceCount} / ${report.dispensedRxCount} / ${report.returnCount}",
                    scheme.onSurfaceVariant
                )
                if (!report.shift.closingNote.isNullOrBlank()) {
                    Text(
                        "ملاحظة الإغلاق: ${report.shift.closingNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.heightIn(min = 2.dp))
        }
    }
}

/**
 * Dialog for recording Cash In (drawer deposit) or Cash Drop (safe/bank withdrawal)
 * during an active shift.
 */
@Composable
fun CashDrawerMovementDialog(
    isCashIn: Boolean,
    availableCashIqd: Int,
    onDismiss: () -> Unit,
    onConfirm: (amountIqd: Int, reason: String) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    var amountText by rememberSaveable(isCashIn) { mutableStateOf("") }
    var reason by rememberSaveable(isCashIn) { mutableStateOf("") }
    var localError by rememberSaveable(isCashIn) { mutableStateOf<String?>(null) }
    var submitted by remember(isCashIn) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PharmaSurfaceDefaults.dialogShape,
        containerColor = PharmaSurfaceDefaults.dialogContainerColor,
        tonalElevation = PharmaSurfaceDefaults.dialogTonalElevation,
        title = {
            Text(
                text = if (isCashIn) "إيداع نقدي في الصندوق (Cash In)" else "سحب نقدي من الصندوق (Cash Drop)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShiftHighlightMetricRow(
                    label = "النقد المتاح حالياً في الصندوق",
                    value = SimulationCalculators.formatIqd(availableCashIqd),
                    containerColor = scheme.primaryContainer.copy(alpha = 0.28f),
                    borderColor = scheme.primary.copy(alpha = 0.20f),
                    valueColor = scheme.primary
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter(Char::isDigit)
                        if (localError != null) localError = null
                    },
                    label = { Text("المبلغ (IQD)") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shift_cash_move_amount_input")
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = {
                        reason = it
                        if (localError != null) localError = null
                    },
                    label = { Text(if (isCashIn) "سبب الإيداع" else "سبب السحب") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shift_cash_move_reason_input")
                )
                if (localError != null) {
                    PharmaInlineBanner(
                        message = localError.orEmpty(),
                        tone = BusinessStatusTone.CRITICAL
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (submitted) return@Button
                    val amount = amountText.toIntOrNull() ?: 0
                    val res = onConfirm(amount, reason.trim())
                    if (res is SimActionResult.Rejected) {
                        localError = res.reasonAr
                    } else {
                        submitted = true
                    }
                },
                enabled = !submitted,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCashIn) scheme.primary else extended.warning
                ),
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("shift_cash_move_confirm_button")
            ) {
                Text(if (isCashIn) "تأكيد الإيداع" else "تأكيد السحب")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء")
            }
        }
    )
}
