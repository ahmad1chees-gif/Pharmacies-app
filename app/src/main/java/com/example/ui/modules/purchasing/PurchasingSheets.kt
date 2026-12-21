package com.example.ui.modules.purchasing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.CreatePoLineRequest
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimPurchaseOrder
import com.example.simulation.model.SimSupplier
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone

private data class DraftPoLine(
    val medicineId: String,
    val paidText: String,
    val focText: String,
    val costText: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePoSheet(
    state: SimulationState,
    onDismiss: () -> Unit,
    onSubmit: (SimulationAction.CreatePurchaseOrder) -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    var selectedSupId by rememberSaveable { mutableStateOf(state.suppliers.firstOrNull()?.id ?: "") }
    var note by rememberSaveable { mutableStateOf("") }
    var draftMedId by rememberSaveable { mutableStateOf(state.medicines.firstOrNull()?.id ?: "") }
    var draftPaid by rememberSaveable { mutableStateOf("10") }
    var draftFoc by rememberSaveable { mutableStateOf("2") }
    var draftCost by rememberSaveable { mutableStateOf("2000") }
    val lines = remember { mutableStateListOf<DraftPoLine>() }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = extended.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("po_create_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("إنشاء طلب شراء تجريبي (PO)", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }

            Text("اختر المورد", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.suppliers, key = { it.id }) { sup ->
                    FilterChip(
                        selected = selectedSupId == sup.id,
                        onClick = { selectedSupId = sup.id },
                        label = { Text(sup.name.substringBefore("(").trim(), maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            HorizontalDivider(color = extended.divider)
            Text("إضافة بند للطلب", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.medicines, key = { it.id }) { med ->
                    FilterChip(
                        selected = draftMedId == med.id,
                        onClick = {
                            draftMedId = med.id
                            draftCost = (med.salePriceIqd * 7 / 10).coerceAtLeast(500).toString()
                        },
                        label = { Text(med.tradeName.substringBefore("(").trim(), maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("po_pick_med_${med.id}")
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = draftPaid,
                    onValueChange = { draftPaid = it.filter(Char::isDigit) },
                    label = { Text("مدفوع") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("po_draft_paid")
                )
                OutlinedTextField(
                    value = draftFoc,
                    onValueChange = { draftFoc = it.filter(Char::isDigit) },
                    label = { Text("بونص FOC") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("po_draft_foc")
                )
                OutlinedTextField(
                    value = draftCost,
                    onValueChange = { draftCost = it.filter(Char::isDigit) },
                    label = { Text("تكلفة الوحدة") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("po_draft_cost")
                )
            }
            val paidInt = draftPaid.toIntOrNull() ?: 0
            val focInt = draftFoc.toIntOrNull() ?: 0
            val costInt = draftCost.toIntOrNull() ?: 0
            if (paidInt > 0 && costInt > 0) {
                val eff = SimulationCalculators.effectiveUnitCostAfterFoc(paidInt, focInt, costInt)
                BusinessStatusChip("التكلفة الفعالة بعد FOC: ${SimulationCalculators.formatIqd(eff)}", BusinessStatusTone.INFO)
            }
            OutlinedButton(
                onClick = {
                    if (paidInt <= 0 || costInt <= 0) {
                        error = "أدخل كمية مدفوعة وتكلفة موجبة."
                        return@OutlinedButton
                    }
                    if (lines.any { it.medicineId == draftMedId }) {
                        error = "هذا الصنف مضاف مسبقاً في الطلب."
                        return@OutlinedButton
                    }
                    error = null
                    lines.add(DraftPoLine(draftMedId, draftPaid, draftFoc.ifEmpty { "0" }, draftCost))
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("po_add_line_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("إضافة البند إلى القائمة")
            }

            if (lines.isNotEmpty()) {
                HorizontalDivider(color = extended.divider)
                Text("البنود المضافة (${lines.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                lines.forEachIndexed { idx, line ->
                    val medName = state.medicines.firstOrNull { it.id == line.medicineId }?.tradeName ?: line.medicineId
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("$medName — ${line.paidText}+${line.focText} FOC @ ${line.costText}", style = PharmaNumericStyles.tableCell, modifier = Modifier.weight(1f))
                        IconButton(onClick = { lines.removeAt(idx) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف البند", tint = extended.critical, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("ملاحظة الطلب (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (error != null) {
                Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extended.critical)
            }
            Button(
                onClick = {
                    if (lines.isEmpty()) {
                        error = "أضف بنداً واحداً على الأقل قبل إنشاء الطلب."
                        return@Button
                    }
                    error = null
                    onSubmit(
                        SimulationAction.CreatePurchaseOrder(
                            eventId = "ui_po_create_${System.nanoTime()}",
                            supplierId = selectedSupId,
                            lines = lines.map {
                                CreatePoLineRequest(
                                    medicineId = it.medicineId,
                                    orderedPaidPacks = it.paidText.toInt(),
                                    orderedFocPacks = it.focText.toIntOrNull() ?: 0,
                                    unitCostIqd = it.costText.toInt()
                                )
                            },
                            note = note
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("po_submit_create_button")
            ) {
                Text("اعتماد طلب الشراء")
            }
        }
    }
}

private data class DraftReceiveLine(
    val medicineId: String,
    var paidText: String,
    var focText: String,
    var batchNumber: String,
    var expiryDate: String,
    var daysText: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiveGrnSheet(
    po: SimPurchaseOrder,
    medNameById: Map<String, String>,
    onDismiss: () -> Unit,
    onSubmit: (SimulationAction.ReceiveGoods) -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val draftLines = remember(po.id) {
        mutableStateListOf<DraftReceiveLine>().apply {
            po.lines.filter { it.remainingPaidPacks > 0 || it.remainingFocPacks > 0 }.forEachIndexed { idx, line ->
                add(
                    DraftReceiveLine(
                        medicineId = line.medicineId,
                        paidText = line.remainingPaidPacks.toString(),
                        focText = line.remainingFocPacks.toString(),
                        batchNumber = "GRN-${po.poNumber.takeLast(3)}-${idx + 1}",
                        expiryDate = "2028-04-15",
                        daysText = "480"
                    )
                )
            }
        }
    }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = extended.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("grn_receive_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("استلام بضاعة (GRN) للطلب ${po.poNumber}", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }
            Text("عدّل الكميات لتجربة الاستلام الجزئي، أو احتفظ بها للاستلام الكامل.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            draftLines.forEachIndexed { idx, line ->
                val medName = medNameById[line.medicineId] ?: line.medicineId
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(medName, style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = line.paidText,
                            onValueChange = { draftLines[idx] = line.copy(paidText = it.filter(Char::isDigit)) },
                            label = { Text("مدفوع") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = line.focText,
                            onValueChange = { draftLines[idx] = line.copy(focText = it.filter(Char::isDigit)) },
                            label = { Text("FOC") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = line.daysText,
                            onValueChange = { draftLines[idx] = line.copy(daysText = it.filter(Char::isDigit)) },
                            label = { Text("أيام صلاحية") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = line.batchNumber,
                            onValueChange = { draftLines[idx] = line.copy(batchNumber = it) },
                            label = { Text("رقم الدفعة") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = line.expiryDate,
                            onValueChange = { draftLines[idx] = line.copy(expiryDate = it) },
                            label = { Text("تاريخ الانتهاء") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = extended.divider)
                }
            }

            if (error != null) {
                Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extended.critical)
            }
            Button(
                onClick = {
                    val reqs = draftLines.mapNotNull { l ->
                        val p = l.paidText.toIntOrNull() ?: 0
                        val f = l.focText.toIntOrNull() ?: 0
                        if (p + f > 0) {
                            ReceiveGrnLineRequest(
                                medicineId = l.medicineId,
                                receivedPaidPacks = p,
                                receivedFocPacks = f,
                                batchNumber = l.batchNumber.trim(),
                                expiryDateLabel = l.expiryDate.trim(),
                                daysToExpiry = l.daysText.toIntOrNull() ?: 365
                            )
                        } else null
                    }
                    if (reqs.isEmpty()) {
                        error = "أدخل كمية موجبة لسطر واحد على الأقل."
                        return@Button
                    }
                    if (reqs.any { it.batchNumber.isBlank() }) {
                        error = "رقم الدفعة مطلوب لكل سطر مستلم."
                        return@Button
                    }
                    error = null
                    onSubmit(
                        SimulationAction.ReceiveGoods(
                            eventId = "ui_grn_${po.id}_${System.nanoTime()}",
                            purchaseOrderId = po.id,
                            lines = reqs
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("grn_confirm_receive_button")
            ) {
                Text("اعتماد الاستلام وإضافة الدفعات للمخزون")
            }
        }
    }
}

@Composable
fun SupplierPaymentDialog(
    supplier: SimSupplier,
    outstandingIqd: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit
) {
    var amountText by rememberSaveable(supplier.id) { mutableStateOf(outstandingIqd.toString()) }
    var note by rememberSaveable(supplier.id) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PharmaTheme.extendedColors.cardSurface,
        title = { Text("سداد نقدي للمورد — ${supplier.name}", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الرصيد المستحق الحالي: ${SimulationCalculators.formatIqd(outstandingIqd)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("المبلغ المسدد (IQD)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("sup_pay_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = PharmaTheme.extendedColors.critical)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toIntOrNull() ?: 0
                    if (amt <= 0 || amt > outstandingIqd) {
                        error = "أدخل مبلغاً موجباً لا يتجاوز ${SimulationCalculators.formatIqd(outstandingIqd)}."
                        return@Button
                    }
                    error = null
                    onConfirm(amt, note)
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("sup_pay_confirm_button")
            ) { Text("تأكيد السداد") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        }
    )
}
