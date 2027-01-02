package com.example.ui.modules.finance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaModalBottomSheet
import com.example.ui.components.PharmaSurfaceDefaults
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection

/**
 * Dialog for creating an independent customer account inside the O2 Customer Ledger.
 */
@Composable
fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onSubmit: (SimulationAction.AddCustomer) -> SimActionResult
) {
    val scheme = MaterialTheme.colorScheme
    var fullName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var creditLimitText by rememberSaveable { mutableStateOf("0") }
    var note by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    val submitEventId = rememberSaveable { "ui_fin_cust_${System.nanoTime()}" }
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
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    "إضافة عميل جديد",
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
                OutlinedTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        if (localError != null) localError = null
                    },
                    label = { Text("اسم العميل أو الصيدلية") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("fin_cust_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف (اختياري)") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("fin_cust_phone_input")
                )
                OutlinedTextField(
                    value = creditLimitText,
                    onValueChange = {
                        creditLimitText = it.filter(Char::isDigit)
                        if (localError != null) localError = null
                    },
                    label = { Text("سقف الائتمان (IQD — اختياري)") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("fin_cust_limit_input")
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
                    val limit = creditLimitText.ifBlank { "0" }.toIntOrNull()
                    if (limit == null || limit < 0) {
                        localError = "يرجى إدخال سقف ائتمان صحيح (0 أو أكثر)."
                        return@Button
                    }
                    val res = onSubmit(
                        SimulationAction.AddCustomer(
                            eventId = submitEventId,
                            fullName = fullName.trim(),
                            phone = phone.trim(),
                            creditLimitIqd = limit,
                            note = note.trim()
                        )
                    )
                    if (res is SimActionResult.Rejected) localError = res.reasonAr else submitted = true
                },
                enabled = !submitted,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp).testTag("fin_cust_confirm_button")
            ) { Text("حفظ العميل") }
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

/**
 * Individual Customer Ledger Bottom Sheet showing credit sales, returns, cash/card collections,
 * remaining balance, and chronological movement history.
 */
@Composable
fun CustomerLedgerSheet(
    state: SimulationState,
    summary: SimCustomerAccountSummary,
    onDismiss: () -> Unit,
    onCollectClick: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val ledgerEntries = remember(state.financialEntries, summary.customer.id) {
        SimulationSelectors.customerLedgerEntries(state, summary.customer.id)
    }

    PharmaModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("fin_customer_ledger_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.customer.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append(summary.customer.code)
                            if (summary.customer.phone.isNotBlank()) append(" • ${summary.customer.phone}")
                            if (summary.customer.creditLimitIqd > 0) {
                                append(" • السقف: ${SimulationCalculators.formatIqd(summary.customer.creditLimitIqd)}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق كشف العميل")
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiStripCell(
                    label = "المبيعات الآجلة",
                    value = SimulationCalculators.formatIqd(summary.totalCreditSalesIqd),
                    supportingText = "${summary.invoiceCount} فاتورة",
                    accentColor = extended.warning,
                    modifier = Modifier.weight(1f)
                )
                KpiStripCell(
                    label = "المحصّل / المرتجع",
                    value = SimulationCalculators.formatIqd(summary.totalCreditsAppliedIqd),
                    supportingText = "نقد: ${SimulationCalculators.formatIqd(summary.totalCollectedCashIqd)} • بطاقة: ${SimulationCalculators.formatIqd(summary.totalCollectedCardIqd)}",
                    accentColor = extended.success,
                    modifier = Modifier.weight(1f)
                )
            }

            FinanceFramedHighlightRow(
                label = "الرصيد المتبقي على العميل",
                value = SimulationCalculators.formatIqd(summary.outstandingIqd),
                containerColor = if (summary.outstandingIqd > 0) extended.warningContainer.copy(alpha = 0.35f) else scheme.primaryContainer.copy(alpha = 0.25f),
                borderColor = if (summary.outstandingIqd > 0) extended.warning.copy(alpha = 0.28f) else scheme.primary.copy(alpha = 0.2f),
                valueColor = if (summary.outstandingIqd > 0) extended.warning else scheme.primary
            )

            if (summary.outstandingIqd > 0) {
                Button(
                    onClick = { onCollectClick(summary.customer.id) },
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("fin_ledger_collect_button")
                ) {
                    Text("تحصيل دفعة من هذا العميل")
                }
            }

            HorizontalDivider(color = extended.divider)
            Text(
                text = "سجل حركات حساب العميل (${ledgerEntries.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )

            if (ledgerEntries.isEmpty()) {
                Text(
                    text = "لا توجد حركات آجلة أو تحصيلات مسجلة لهذا العميل بعد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            } else {
                ledgerEntries.forEach { entry ->
                    val isDebit = entry.type == SimFinancialEntryType.SALE_CREDIT
                    val sign = if (isDebit) "+" else "-"
                    val refLabel = formatSimulationReference(state, entry.referenceId)
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = extended.subtleSurface.copy(alpha = 0.55f),
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(entry.type.labelAr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "$refLabel • ${entry.note.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.actorName.isNotBlank() || entry.timestampLabel.isNotBlank()) {
                                    Text(
                                        listOf(entry.actorName, entry.timestampLabel).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                            BusinessStatusChip(
                                label = "$sign${SimulationCalculators.formatIqd(entry.amountIqd)}",
                                tone = if (isDebit) BusinessStatusTone.WARNING else BusinessStatusTone.SUCCESS
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Header & list section for the O2 Customer Ledger tab inside FinanceWorkspaceScreen.
 */
@Composable
fun FinanceCustomersSummaryHeader(
    customerCount: Int,
    totalReceivablesIqd: Int,
    onAddCustomerClick: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    StructuredFormSection(
        title = "دفتر حسابات العملاء والذمم الفردية (AR)",
        subtitle = "كل فاتورة بيع آجل وتحصيل ومرتجع مربوطة بحساب عميل مستقل داخل المحرك."
    ) {
        FinanceFramedHighlightRow(
            label = "إجمالي الذمم القائمة (${customerCount} عميل)",
            value = SimulationCalculators.formatIqd(totalReceivablesIqd),
            containerColor = if (totalReceivablesIqd > 0) extended.warningContainer.copy(alpha = 0.34f) else scheme.primaryContainer.copy(alpha = 0.25f),
            borderColor = if (totalReceivablesIqd > 0) extended.warning.copy(alpha = 0.24f) else scheme.primary.copy(alpha = 0.18f),
            valueColor = if (totalReceivablesIqd > 0) extended.warning else scheme.primary
        )
        Button(
            onClick = onAddCustomerClick,
            shape = PharmaTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("fin_add_customer_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.PersonAdd,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("إضافة عميل جديد")
        }
    }
}

@Composable
fun FinanceCustomersTable(
    summaries: List<SimCustomerAccountSummary>,
    onSelectCustomer: (String) -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    PharmaDataTable(
        items = summaries,
        keyOf = { it.customer.id },
        emptyTitle = "لا يوجد عملاء مسجلون",
        emptyMessage = "أضف عميلاً جديداً لربط مبيعات الآجل والتحصيلات بحسابه.",
        onRowClick = { onSelectCustomer(it.customer.id) },
        columns = listOf(
            PharmaTableColumn("العميل", weight = 1.6f) { s ->
                Column(modifier = Modifier.testTag("fin_customer_row_${s.customer.id}")) {
                    Text(s.customer.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${s.customer.code}${if (s.customer.phone.isNotBlank()) " • ${s.customer.phone}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            },
            PharmaTableColumn("المستحق", weight = 0.9f, alignEnd = true) { s ->
                Text(SimulationCalculators.formatIqd(s.totalCreditSalesIqd), style = PharmaNumericStyles.tableAmount)
            },
            PharmaTableColumn("المدفوع/المرتجع", weight = 0.9f, alignEnd = true) { s ->
                Text(SimulationCalculators.formatIqd(s.totalCreditsAppliedIqd), style = PharmaNumericStyles.tableAmount, color = extended.success)
            },
            PharmaTableColumn("المتبقي", weight = 1.0f, alignEnd = true) { s ->
                Text(
                    SimulationCalculators.formatIqd(s.outstandingIqd),
                    style = PharmaNumericStyles.tableAmount,
                    color = if (s.outstandingIqd > 0) extended.warning else scheme.primary
                )
            }
        ),
        compactRowContent = { s ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fin_customer_row_${s.customer.id}"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(s.customer.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${s.customer.code} • آجل: ${SimulationCalculators.formatIqd(s.totalCreditSalesIqd)} • مدفوع: ${SimulationCalculators.formatIqd(s.totalCreditsAppliedIqd)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BusinessStatusChip(
                    label = SimulationCalculators.formatIqd(s.outstandingIqd),
                    tone = if (s.outstandingIqd > 0) BusinessStatusTone.WARNING else BusinessStatusTone.SUCCESS
                )
            }
        }
    )
}
