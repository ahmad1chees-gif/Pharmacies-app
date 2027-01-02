package com.example.ui.modules.finance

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimCustomerAccountSummary
import com.example.simulation.engine.SimPeriodReport
import com.example.simulation.engine.SimSupplierInvoicePaymentSummary
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimCollectionPaymentMethod
import com.example.simulation.model.SimExpenseCategory
import com.example.simulation.model.SimExpensePaymentMethod
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaModalBottomSheet
import com.example.ui.components.PharmaSurfaceDefaults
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
    state.customers.firstOrNull { it.id == ref }?.code?.let { return it }

    val upper = ref.uppercase()
    val humanPrefixes = listOf("INV-", "PO-", "GRN-", "RET-", "RX-", "SH-", "SHF-", "SHIFT-", "EXP-", "MEMO-", "CUST-")
    if (humanPrefixes.any { upper.startsWith(it) }) return ref

    val lower = ref.lowercase()
    val internalPrefixes = listOf(
        "inv_", "po_", "grn_", "ret_", "rx_", "shf_", "shift_",
        "fin_", "bat_", "med_", "sup_", "ui_", "note_", "exp_", "seed_", "cust_"
    )
    if (internalPrefixes.any { lower.startsWith(it) }) return "مرجع داخلي"

    return ref
}

@Composable
fun FinanceSummaryRow(
    label: String,
    value: String,
    valueColor: Color,
    isEmphasized: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = if (isEmphasized) 3.dp else 2.dp),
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
internal fun FinanceFramedHighlightRow(
    label: String,
    value: String,
    containerColor: Color,
    borderColor: Color,
    valueColor: Color,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    badgeLabel: String? = null,
    badgeTone: BusinessStatusTone = BusinessStatusTone.WARNING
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
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = labelColor
                )
                if (!badgeLabel.isNullOrBlank()) {
                    BusinessStatusChip(label = badgeLabel, tone = badgeTone)
                }
            }
            Text(
                text = value,
                style = PharmaNumericStyles.tableAmount,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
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
            val positiveOperating = report.illustrativeOperatingResultIqd >= 0
            StructuredFormSection(
                title = report.periodLabelAr,
                subtitle = "${report.invoiceCount} فاتورة • ${report.returnCount} مرتجع (تقرير تقديري غير قانوني)"
            ) {
                FinanceFramedHighlightRow(
                    label = "صافي المبيعات",
                    value = SimulationCalculators.formatIqd(report.netSalesIqd),
                    containerColor = scheme.primaryContainer.copy(alpha = 0.28f),
                    borderColor = scheme.primary.copy(alpha = 0.18f),
                    valueColor = scheme.primary
                )
                FinanceSummaryRow("التكلفة التقديرية (COGS)", SimulationCalculators.formatIqd(report.estimatedCogsIqd), scheme.onSurfaceVariant)
                FinanceSummaryRow("الربح الإجمالي", SimulationCalculators.formatIqd(report.estimatedGrossProfitIqd), scheme.secondary, isEmphasized = true)
                FinanceFramedHighlightRow(
                    label = "المصروفات التشغيلية",
                    value = SimulationCalculators.formatIqd(report.demoExpensesTotalIqd),
                    containerColor = extended.warningContainer.copy(alpha = 0.36f),
                    borderColor = extended.warning.copy(alpha = 0.24f),
                    valueColor = extended.warning,
                    labelColor = extended.onWarningContainer,
                    badgeLabel = "نقدي: ${SimulationCalculators.formatIqd(report.cashExpensesIqd)} • غير نقدي: ${SimulationCalculators.formatIqd(report.nonCashExpensesIqd)}",
                    badgeTone = BusinessStatusTone.WARNING
                )
                HorizontalDivider(color = extended.divider)
                FinanceFramedHighlightRow(
                    label = "صافي النتيجة التشغيلية",
                    value = SimulationCalculators.formatIqd(report.illustrativeOperatingResultIqd),
                    containerColor = if (positiveOperating) {
                        extended.successContainer.copy(alpha = 0.32f)
                    } else {
                        extended.criticalContainer.copy(alpha = 0.32f)
                    },
                    borderColor = if (positiveOperating) {
                        extended.success.copy(alpha = 0.22f)
                    } else {
                        extended.critical.copy(alpha = 0.22f)
                    },
                    valueColor = if (positiveOperating) scheme.primary else extended.critical
                )
                FinanceSummaryRow("صافي التحصيل النقدي", SimulationCalculators.formatIqd(report.cashCollectedIqd), scheme.onSurface)
                FinanceSummaryRow("صافي التحصيل بالبطاقة", SimulationCalculators.formatIqd(report.cardCollectedIqd), scheme.onSurface)
                if (report.cashInIqd > 0 || report.cashDropIqd > 0) {
                    FinanceSummaryRow("إيداعات الصندوق (Cash In)", SimulationCalculators.formatIqd(report.cashInIqd), scheme.primary)
                    FinanceSummaryRow("سحوبات الصندوق (Cash Drop)", SimulationCalculators.formatIqd(report.cashDropIqd), extended.warning)
                }
                FinanceSummaryRow("المدفوع للموردين", SimulationCalculators.formatIqd(report.supplierPaidIqd), extended.critical)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordDemoExpenseDialog(
    onDismiss: () -> Unit,
    onSubmit: (SimulationAction.RecordOperatingExpense) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    var catName by rememberSaveable { mutableStateOf(SimExpenseCategory.UTILITIES.name) }
    val selectedCategory = SimExpenseCategory.entries.firstOrNull { it.name == catName } ?: SimExpenseCategory.UTILITIES
    var paymentMethodName by rememberSaveable { mutableStateOf(SimExpensePaymentMethod.CASH.name) }
    val selectedPaymentMethod = SimExpensePaymentMethod.entries.firstOrNull { it.name == paymentMethodName } ?: SimExpensePaymentMethod.CASH
    var title by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    val submitEventId = rememberSaveable { "ui_fin_exp_${System.nanoTime()}" }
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
                        .background(extended.warningContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = extended.warning,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    "تسجيل مصروف تشغيلي فعلي",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PharmaInlineBanner(
                    message = if (selectedPaymentMethod.affectsCashDrawer) {
                        "المصروف النقدي يُخصم مباشرةً من صندوق الوردية النشطة ويُسجَّل كقيد مالي."
                    } else {
                        "المصروف غير النقدي لا يؤثر على درج النقد، ويُسجَّل ضمن المصروفات التشغيلية والتقارير."
                    },
                    tone = BusinessStatusTone.WARNING
                )
                Text(
                    "طريقة الدفع",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SimExpensePaymentMethod.entries.forEach { method ->
                        val selected = method == selectedPaymentMethod
                        FilterChip(
                            selected = selected,
                            onClick = {
                                paymentMethodName = method.name
                                if (localError != null) localError = null
                            },
                            label = {
                                Text(
                                    method.labelAr,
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
                                .testTag("fin_exp_method_${method.name}")
                        )
                    }
                }
                Text(
                    "تصنيف المصروف",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SimExpenseCategory.entries.forEach { cat ->
                        val selected = cat == selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = { catName = cat.name },
                            label = {
                                Text(
                                    cat.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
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
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (localError != null) localError = null
                    },
                    label = { Text("وصف المصروف") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("fin_exp_title_input")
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
                    modifier = Modifier.fillMaxWidth().testTag("fin_exp_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة (اختياري)") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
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
                    val res = onSubmit(
                        SimulationAction.RecordOperatingExpense(
                            eventId = submitEventId,
                            category = selectedCategory,
                            title = title,
                            amountIqd = amountText.toIntOrNull() ?: 0,
                            paymentMethod = selectedPaymentMethod,
                            note = note
                        )
                    )
                    if (res is SimActionResult.Rejected) localError = res.reasonAr else submitted = true
                },
                enabled = !submitted,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp).testTag("fin_exp_confirm_button")
            ) { Text("حفظ المصروف") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollectCustomerDebtDialog(
    customerSummaries: List<SimCustomerAccountSummary>,
    preselectedCustomerId: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (customerId: String, amountIqd: Int, paymentMethod: SimCollectionPaymentMethod, note: String) -> SimActionResult
) {
    val scheme = MaterialTheme.colorScheme
    val owingCustomers = remember(customerSummaries) {
        customerSummaries.filter { it.outstandingIqd > 0 }
    }
    var selectedCustomerId by rememberSaveable(preselectedCustomerId) {
        mutableStateOf(
            preselectedCustomerId?.takeIf { id -> owingCustomers.any { it.customer.id == id } }
                ?: owingCustomers.firstOrNull()?.customer?.id
                ?: ""
        )
    }
    val selectedSummary = owingCustomers.firstOrNull { it.customer.id == selectedCustomerId }
    val maxForCustomer = selectedSummary?.outstandingIqd ?: 0
    var methodName by rememberSaveable { mutableStateOf(SimCollectionPaymentMethod.CASH.name) }
    val selectedMethod = SimCollectionPaymentMethod.entries.firstOrNull { it.name == methodName } ?: SimCollectionPaymentMethod.CASH
    var amountText by rememberSaveable(selectedCustomerId) { mutableStateOf(maxForCustomer.toString()) }
    var note by rememberSaveable { mutableStateOf("تحصيل من ذمة عميل") }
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
                        imageVector = Icons.Outlined.Savings,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    "تحصيل ذمة عميل",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (owingCustomers.isEmpty()) {
                    PharmaInlineBanner(
                        message = "لا توجد ذمم مفتوحة على أي عميل حالياً.",
                        tone = BusinessStatusTone.INFO
                    )
                } else {
                    Text(
                        "اختر العميل",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        owingCustomers.forEach { summary ->
                            val selected = summary.customer.id == selectedCustomerId
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedCustomerId = summary.customer.id
                                    amountText = summary.outstandingIqd.toString()
                                    if (localError != null) localError = null
                                },
                                label = {
                                    Text(
                                        "${summary.customer.fullName} (${SimulationCalculators.formatIqd(summary.outstandingIqd)})",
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
                                    .testTag("fin_collect_customer_${summary.customer.id}")
                            )
                        }
                    }
                }
                FinanceFramedHighlightRow(
                    label = selectedSummary?.let { "الرصيد المستحق على ${it.customer.fullName}" } ?: "الذمم المفتوحة الحالية",
                    value = SimulationCalculators.formatIqd(maxForCustomer),
                    containerColor = scheme.primaryContainer.copy(alpha = 0.28f),
                    borderColor = scheme.primary.copy(alpha = 0.18f),
                    valueColor = scheme.primary
                )
                Text(
                    "طريقة التحصيل",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SimCollectionPaymentMethod.entries.forEach { method ->
                        val selected = method == selectedMethod
                        FilterChip(
                            selected = selected,
                            onClick = { methodName = method.name },
                            label = {
                                Text(
                                    method.labelAr,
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
                                .testTag("fin_collect_method_${method.name}")
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter(Char::isDigit)
                        if (localError != null) localError = null
                    },
                    label = { Text("مبلغ التحصيل (IQD)") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("fin_collect_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("البيان") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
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
                    if (selectedCustomerId.isBlank()) {
                        localError = "يرجى اختيار عميل أولاً."
                        return@Button
                    }
                    val res = onSubmit(
                        selectedCustomerId,
                        amountText.toIntOrNull() ?: 0,
                        selectedMethod,
                        note
                    )
                    if (res is SimActionResult.Rejected) localError = res.reasonAr else submitted = true
                },
                enabled = !submitted && owingCustomers.isNotEmpty(),
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp).testTag("fin_collect_confirm_button")
            ) { Text("تأكيد التحصيل") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("إلغاء") }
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
    val scheme = MaterialTheme.colorScheme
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
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        tint = extended.critical,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    "سداد للمورد: $supplierName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FinanceFramedHighlightRow(
                    label = if (selectedInvoice != null) {
                        val poLabel = poNumberById[selectedInvoice.poId]?.let { " ($it)" }.orEmpty()
                        "المتبقي للفاتورة ${selectedInvoice.invoiceEntryId}$poLabel"
                    } else {
                        "المبلغ المستحق العام (غير مخصّصة)"
                    },
                    value = SimulationCalculators.formatIqd(
                        if (selectedInvoice != null) selectedInvoice.remainingIqd else outstandingIqd
                    ),
                    containerColor = extended.criticalContainer.copy(alpha = 0.25f),
                    borderColor = extended.critical.copy(alpha = 0.20f),
                    valueColor = extended.critical,
                    badgeLabel = if (selectedInvoice != null) {
                        "سقف الدفع: ${SimulationCalculators.formatIqd(maxAllowedIqd)}"
                    } else null,
                    badgeTone = BusinessStatusTone.NEUTRAL
                )
                if (unallocatedPaymentsIqd > 0) {
                    PharmaInlineBanner(
                        message = "دفعات سابقة غير مخصصة: ${SimulationCalculators.formatIqd(unallocatedPaymentsIqd)}",
                        tone = BusinessStatusTone.WARNING
                    )
                }
                if (openInvoices.isNotEmpty()) {
                    Text(
                        "اختيار فاتورة (اختياري):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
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
                    onValueChange = {
                        amountText = it.filter(Char::isDigit)
                        if (localError != null) localError = null
                    },
                    label = { Text("مبلغ السداد (IQD)") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("fin_sup_pay_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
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
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp).testTag("fin_sup_pay_confirm_button")
            ) { Text("تأكيد السداد") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("إلغاء") }
        }
    )
}

@Composable
fun FinancialEntryPreviewSheet(
    state: SimulationState,
    entry: SimFinancialEntry,
    supplierName: String?,
    onDismiss: () -> Unit,
    invoiceSummary: SimSupplierInvoicePaymentSummary? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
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
    PharmaModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("fin_entry_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "تفاصيل القيد المالي التجريبي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "مرجع السجل: $resolvedReference",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }
            DocumentPreviewSurface(
                documentType = entry.type.labelAr,
                documentNumber = resolvedReference,
                dateLabel = if (entry.isLiveToday) "اليوم (حي)" else "فترة سابقة",
                headerSubtitle = "مرجع العملية: $resolvedReference"
            ) {
                FinanceFramedHighlightRow(
                    label = "المبلغ",
                    value = SimulationCalculators.formatIqd(entry.amountIqd),
                    containerColor = scheme.primaryContainer.copy(alpha = 0.28f),
                    borderColor = scheme.primary.copy(alpha = 0.18f),
                    valueColor = scheme.primary
                )
                if (resolvedShift != null) {
                    FinanceSummaryRow("الوردية المرتبطة", resolvedShift, scheme.onSurface)
                }
                if (supplierName != null) {
                    FinanceSummaryRow("المورد", supplierName, scheme.onSurface, isEmphasized = true)
                }
                entry.customerId?.let { cid ->
                    state.customers.firstOrNull { it.id == cid }?.let { customer ->
                        FinanceSummaryRow("العميل", "${customer.fullName} (${customer.code})", scheme.onSurface, isEmphasized = true)
                    }
                }
                if (entry.actorName.isNotBlank()) {
                    FinanceSummaryRow(
                        "المستخدم المنفّذ",
                        listOf(entry.actorName, entry.actorRole).filter { it.isNotBlank() }.joinToString(" • "),
                        scheme.onSurfaceVariant
                    )
                }
                if (entry.timestampLabel.isNotBlank()) {
                    FinanceSummaryRow("الوقت", entry.timestampLabel, scheme.onSurfaceVariant)
                }
                if (entry.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH) {
                    val allocated = entry.linkedInvoiceEntryId != null
                    FinanceFramedHighlightRow(
                        label = "التخصيص",
                        value = resolvedAllocation,
                        containerColor = if (allocated) {
                            extended.successContainer.copy(alpha = 0.34f)
                        } else {
                            extended.warningContainer.copy(alpha = 0.38f)
                        },
                        borderColor = if (allocated) {
                            extended.success.copy(alpha = 0.22f)
                        } else {
                            extended.warning.copy(alpha = 0.24f)
                        },
                        valueColor = if (allocated) extended.success else extended.warning
                    )
                }
                if (entry.type == SimFinancialEntryType.SUPPLIER_INVOICE && invoiceSummary != null) {
                    HorizontalDivider(color = extended.divider)
                    FinanceSummaryRow("حالة السداد", invoiceSummary.status.labelAr, scheme.onSurface, isEmphasized = true)
                    FinanceSummaryRow("المدفوع المخصص", SimulationCalculators.formatIqd(invoiceSummary.paidAmountIqd), extended.success)
                    FinanceSummaryRow("المتبقي", SimulationCalculators.formatIqd(invoiceSummary.remainingIqd), extended.warning)
                }
                HorizontalDivider(color = extended.divider)
                FinanceSummaryRow("البيان", entry.note.ifBlank { "—" }, scheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.heightIn(min = 2.dp))
        }
    }
}
