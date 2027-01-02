package com.example.ui.modules.purchasing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimSupplier
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaSurfaceDefaults

/**
 * Dialog for adding a new demo supplier / warehouse to in-memory simulation state.
 */
@Composable
fun AddSupplierDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, city: String, leadTimeDays: Int, categoryFocus: String) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
    var name by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("بغداد") }
    var leadDaysText by rememberSaveable { mutableStateOf("2") }
    var focus by rememberSaveable { mutableStateOf("أدوية ومستلزمات عامة") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PharmaSurfaceDefaults.dialogShape,
        containerColor = PharmaSurfaceDefaults.dialogContainerColor,
        tonalElevation = PharmaSurfaceDefaults.dialogTonalElevation,
        title = {
            Text("إضافة مورد / مذخر تجريبي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("اسم المورد أو المذخر *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sup_add_name_input")
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("المدينة") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sup_add_city_input")
                    )
                    OutlinedTextField(
                        value = leadDaysText,
                        onValueChange = { leadDaysText = it.filter(Char::isDigit).take(2) },
                        label = { Text("التوريد (يوم)") },
                        singleLine = true,
                        textStyle = PharmaNumericStyles.tableAmount,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("sup_add_lead_input")
                    )
                }
                OutlinedTextField(
                    value = focus,
                    onValueChange = { focus = it },
                    label = { Text("التخصص الدوائي") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extended.critical)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = leadDaysText.toIntOrNull() ?: 2
                    val res = onConfirm(name, city, days, focus)
                    when (res) {
                        is SimActionResult.Accepted -> onDismiss()
                        is SimActionResult.Rejected -> errorMsg = res.reasonAr
                    }
                },
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sup_add_confirm_button")
            ) {
                Text("حفظ المورد", fontWeight = FontWeight.Bold)
            }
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
 * Dialog for registering a batch return to a supplier (reduces batch qty and posts credit note).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupplierReturnDialog(
    supplier: SimSupplier,
    batches: List<SimBatch>,
    medNameById: Map<String, String>,
    onDismiss: () -> Unit,
    onConfirm: (batchId: String, qty: Int, fromIsolated: Boolean, reason: String) -> SimActionResult
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    val returnableBatches = remember(batches) {
        batches.filter { it.availableQty > 0 || it.isolatedQty > 0 }.sortedBy { it.daysToExpiry }
    }
    var selectedBatchId by rememberSaveable {
        mutableStateOf(returnableBatches.firstOrNull()?.id.orEmpty())
    }
    val activeBatch = remember(returnableBatches, selectedBatchId) {
        returnableBatches.firstOrNull { it.id == selectedBatchId } ?: returnableBatches.firstOrNull()
    }
    var fromIsolated by rememberSaveable(activeBatch?.id) {
        mutableStateOf(activeBatch != null && activeBatch.isolatedQty > 0)
    }
    val maxQty = activeBatch?.let { if (fromIsolated) it.isolatedQty else it.availableQty } ?: 0
    var qtyText by rememberSaveable(activeBatch?.id, fromIsolated) {
        mutableStateOf(if (maxQty > 0) "1" else "0")
    }
    var reasonText by rememberSaveable { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedQty = qtyText.toIntOrNull() ?: 0
    val estimatedCredit = if (activeBatch != null) parsedQty * activeBatch.unitCostIqd else 0

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PharmaSurfaceDefaults.dialogShape,
        containerColor = PharmaSurfaceDefaults.dialogContainerColor,
        tonalElevation = PharmaSurfaceDefaults.dialogTonalElevation,
        title = {
            Text(
                text = "مرتجع دفعة إلى ${supplier.name}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "اختر الدفعة المراد إرجاعها (معاينة إشعار دائن تجريبي):",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    returnableBatches.take(8).forEach { batch ->
                        val labelMed = medNameById[batch.medicineId]?.substringBefore(" ") ?: batch.batchNumber
                        FilterChip(
                            selected = batch.id == activeBatch?.id,
                            onClick = {
                                selectedBatchId = batch.id
                                errorMsg = null
                            },
                            label = {
                                Text(
                                    "${batch.batchNumber} ($labelMed)",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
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

                if (activeBatch != null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !fromIsolated,
                            onClick = { fromIsolated = false },
                            enabled = activeBatch.availableQty > 0,
                            label = { Text("من المتاح (${activeBatch.availableQty})", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = fromIsolated,
                            onClick = { fromIsolated = true },
                            enabled = activeBatch.isolatedQty > 0,
                            label = { Text("من المعزول (${activeBatch.isolatedQty})", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    BusinessStatusChip(
                        label = "قيمة الإشعار الدائن التقديرية: ${SimulationCalculators.formatIqd(estimatedCredit)}",
                        tone = BusinessStatusTone.INFO
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = {
                            qtyText = it.filter(Char::isDigit)
                            errorMsg = null
                        },
                        label = { Text("كمية الإرجاع (الحد: $maxQty)") },
                        singleLine = true,
                        textStyle = PharmaNumericStyles.tableAmount,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sup_return_qty_input")
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it },
                        label = { Text("سبب الإرجاع (قرب انتهاء / اتفاق مورد)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sup_return_reason_input")
                    )
                }

                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extended.critical)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val batch = activeBatch ?: return@Button
                    val res = onConfirm(batch.id, parsedQty, fromIsolated, reasonText)
                    when (res) {
                        is SimActionResult.Accepted -> onDismiss()
                        is SimActionResult.Rejected -> errorMsg = res.reasonAr
                    }
                },
                enabled = activeBatch != null && parsedQty in 1..maxQty,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sup_return_confirm_button")
            ) {
                Text("تسجيل المرتجع", fontWeight = FontWeight.Bold)
            }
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
