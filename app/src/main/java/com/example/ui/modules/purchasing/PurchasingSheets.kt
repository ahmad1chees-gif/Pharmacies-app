package com.example.ui.modules.purchasing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.MoveToInbox
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.CreatePoLineRequest
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimSupplierInvoicePaymentSummary
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPurchaseOrder
import com.example.simulation.model.SimSupplier
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.modules.inventory.BatchExpiryBadge

private data class DraftPoLine(
    val medicineId: String,
    val paidText: String,
    val focText: String,
    val costText: String
)

private val DraftPoLinesSaver = listSaver<List<DraftPoLine>, String>(
    save = { list -> list.flatMap { listOf(it.medicineId, it.paidText, it.focText, it.costText) } },
    restore = { flat ->
        flat.chunked(4).mapNotNull { chunk ->
            if (chunk.size == 4) DraftPoLine(chunk[0], chunk[1], chunk[2], chunk[3]) else null
        }
    }
)

private val DraftReceiveLinesSaver = listSaver<List<DraftReceiveLine>, String>(
    save = { list ->
        list.flatMap { listOf(it.medicineId, it.paidText, it.focText, it.batchNumber, it.expiryDate, it.daysText) }
    },
    restore = { flat ->
        flat.chunked(6).mapNotNull { chunk ->
            if (chunk.size == 6) DraftReceiveLine(chunk[0], chunk[1], chunk[2], chunk[3], chunk[4], chunk[5]) else null
        }
    }
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var lines by rememberSaveable(stateSaver = DraftPoLinesSaver) { mutableStateOf(emptyList()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val submitEventId = rememberSaveable { "ui_po_create_${System.nanoTime()}" }

    val totalDraftPaid = lines.sumOf { it.paidText.toIntOrNull() ?: 0 }
    val totalDraftFoc = lines.sumOf { it.focText.toIntOrNull() ?: 0 }
    val totalDraftCost = lines.sumOf { (it.paidText.toIntOrNull() ?: 0) * (it.costText.toIntOrNull() ?: 0) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text("إنشاء طلب شراء تجريبي (PO)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Storefront,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text("اختر المورد", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                state.suppliers.forEach { sup ->
                    FilterChip(
                        selected = selectedSupId == sup.id,
                        onClick = { selectedSupId = sup.id },
                        label = { Text(sup.name.substringBefore("(").trim(), maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scheme.primaryContainer,
                            selectedLabelColor = scheme.primary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            HorizontalDivider(color = extended.divider)
            Text("إضافة بند للطلب", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                state.medicines.forEach { med ->
                    FilterChip(
                        selected = draftMedId == med.id,
                        onClick = {
                            draftMedId = med.id
                            draftCost = (med.salePriceIqd * 7 / 10).coerceAtLeast(500).toString()
                        },
                        label = { Text(med.tradeName.substringBefore("(").trim(), maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = extended.infoContainer,
                            selectedLabelColor = extended.onInfoContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("po_pick_med_${med.id}")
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
                PurchasingIconStatusPill(
                    label = "التكلفة الفعالة بعد FOC: ${SimulationCalculators.formatIqd(eff)}",
                    icon = Icons.Outlined.CheckCircle,
                    tone = BusinessStatusTone.INFO
                )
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
                    lines = lines + DraftPoLine(draftMedId, draftPaid, draftFoc.ifEmpty { "0" }, draftCost)
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("po_add_line_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text("إضافة البند إلى القائمة")
            }

            if (lines.isNotEmpty()) {
                HorizontalDivider(color = extended.divider)
                Text("البنود المضافة (${lines.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    lines.forEachIndexed { idx, line ->
                        val medName = state.medicines.firstOrNull { it.id == line.medicineId }?.tradeName ?: line.medicineId
                        val linePaid = line.paidText.toIntOrNull() ?: 0
                        val lineFoc = line.focText.toIntOrNull() ?: 0
                        val lineCost = line.costText.toIntOrNull() ?: 0
                        Surface(
                            shape = PharmaTheme.shapes.extraSmall,
                            color = extended.subtleSurface.copy(alpha = 0.6f),
                            border = BorderStroke(0.5.dp, extended.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(medName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "$linePaid + $lineFoc FOC • ${SimulationCalculators.formatIqd(linePaid * lineCost)}",
                                        style = PharmaNumericStyles.tableCell,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { lines = lines.filterIndexed { i, _ -> i != idx } }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "حذف البند",
                                        tint = extended.critical,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.successContainer.copy(alpha = 0.45f),
                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.success.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth().testTag("po_review_summary_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ملخص المراجعة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "$totalDraftPaid مدفوع + $totalDraftFoc بونص FOC",
                                style = PharmaNumericStyles.tableCell,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Text(
                            SimulationCalculators.formatIqd(totalDraftCost),
                            style = PharmaNumericStyles.kpiValue,
                            color = scheme.primary
                        )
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
                PharmaInlineBanner(
                    message = error.orEmpty(),
                    tone = BusinessStatusTone.CRITICAL,
                    onDismiss = { error = null }
                )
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
                            eventId = submitEventId,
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
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(6.dp))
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
    val scheme = MaterialTheme.colorScheme
    val pendingLines = remember(po.id, po.lines) {
        po.lines.filter { it.remainingPaidPacks > 0 || it.remainingFocPacks > 0 }
    }

    var draftLines by rememberSaveable(po.id, stateSaver = DraftReceiveLinesSaver) {
        mutableStateOf(
            pendingLines.mapIndexed { idx, line ->
                DraftReceiveLine(
                    medicineId = line.medicineId,
                    paidText = line.remainingPaidPacks.toString(),
                    focText = line.remainingFocPacks.toString(),
                    batchNumber = "GRN-${po.poNumber.takeLast(3)}-${idx + 1}",
                    expiryDate = "2028-04-15",
                    daysText = "480"
                )
            }
        )
    }
    var error by rememberSaveable(po.id) { mutableStateOf<String?>(null) }
    val submitEventId = rememberSaveable(po.id) { "ui_grn_${po.id}_${System.nanoTime()}" }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.MoveToInbox,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text("استلام بضاعة (GRN) — ${po.poNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "عدّل الكميات للاستلام الجزئي، أو اعتمد كامل المتبقي.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        draftLines = draftLines.map { dl ->
                            val orig = pendingLines.firstOrNull { it.medicineId == dl.medicineId }
                            dl.copy(
                                paidText = (orig?.remainingPaidPacks ?: 0).toString(),
                                focText = (orig?.remainingFocPacks ?: 0).toString()
                            )
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("كامل المتبقي", style = MaterialTheme.typography.labelSmall) }
                TextButton(
                    onClick = { draftLines = draftLines.map { it.copy(paidText = "0", focText = "0") } },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("تصفير", style = MaterialTheme.typography.labelSmall) }
            }

            draftLines.forEachIndexed { idx, line ->
                val medName = medNameById[line.medicineId] ?: line.medicineId
                val orig = pendingLines.firstOrNull { it.medicineId == line.medicineId }
                val paidNow = line.paidText.toIntOrNull() ?: 0
                val focNow = line.focText.toIntOrNull() ?: 0
                val daysNow = line.daysText.toIntOrNull() ?: 365

                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.subtleSurface.copy(alpha = 0.5f),
                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(medName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (orig != null) {
                                    Text(
                                        "المتبقي للاستلام: ${orig.remainingPaidPacks} + ${orig.remainingFocPacks} FOC",
                                        style = PharmaNumericStyles.tableCell,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                            BatchExpiryBadge(daysToExpiry = daysNow)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = line.paidText,
                                onValueChange = { v ->
                                    draftLines = draftLines.toMutableList().also { it[idx] = line.copy(paidText = v.filter(Char::isDigit)) }
                                },
                                label = { Text("مدفوع") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("grn_paid_input_${line.medicineId}")
                            )
                            OutlinedTextField(
                                value = line.focText,
                                onValueChange = { v ->
                                    draftLines = draftLines.toMutableList().also { it[idx] = line.copy(focText = v.filter(Char::isDigit)) }
                                },
                                label = { Text("FOC") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = line.daysText,
                                onValueChange = { v ->
                                    draftLines = draftLines.toMutableList().also { it[idx] = line.copy(daysText = v.filter(Char::isDigit)) }
                                },
                                label = { Text("أيام صلاحية") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = line.batchNumber,
                                onValueChange = { v ->
                                    draftLines = draftLines.toMutableList().also { it[idx] = line.copy(batchNumber = v) }
                                },
                                label = { Text("رقم الدفعة") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("grn_batch_input_${line.medicineId}")
                            )
                            OutlinedTextField(
                                value = line.expiryDate,
                                onValueChange = { v ->
                                    draftLines = draftLines.toMutableList().also { it[idx] = line.copy(expiryDate = v) }
                                },
                                label = { Text("تاريخ الانتهاء") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (orig != null && paidNow > 0) {
                            val eff = SimulationCalculators.effectiveUnitCostAfterFoc(paidNow, focNow, orig.unitCostIqd)
                            Text(
                                text = "التكلفة الفعالة للدفعة المستلمة: ${SimulationCalculators.formatIqd(eff)}",
                                style = PharmaNumericStyles.tableCell,
                                color = scheme.primary
                            )
                        }
                    }
                }
            }

            if (error != null) {
                PharmaInlineBanner(
                    message = error.orEmpty(),
                    tone = BusinessStatusTone.CRITICAL,
                    onDismiss = { error = null }
                )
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
                            eventId = submitEventId,
                            purchaseOrderId = po.id,
                            lines = reqs
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("grn_confirm_receive_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text("اعتماد الاستلام وإضافة الدفعات للمخزون")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupplierPaymentDialog(
    supplier: SimSupplier,
    outstandingIqd: Int,
    onDismiss: () -> Unit,
    onConfirm: (amountIqd: Int, note: String, targetInvoiceEntryId: String?) -> SimActionResult,
    openInvoices: List<SimSupplierInvoicePaymentSummary> = emptyList(),
    initialInvoiceEntryId: String? = null,
    lockTargetInvoice: Boolean = false,
    unallocatedPaymentsIqd: Int = 0,
    poNumberById: Map<String, String> = emptyMap()
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    var selectedInvoiceId by rememberSaveable(supplier.id, initialInvoiceEntryId) {
        mutableStateOf(initialInvoiceEntryId)
    }
    val selectedInvoice = remember(openInvoices, selectedInvoiceId) {
        selectedInvoiceId?.let { id -> openInvoices.firstOrNull { it.invoiceEntryId == id } }
    }
    val maxAllowedIqd = if (selectedInvoice != null) {
        minOf(selectedInvoice.remainingIqd, outstandingIqd)
    } else {
        outstandingIqd
    }

    var amountText by rememberSaveable(supplier.id, initialInvoiceEntryId) {
        mutableStateOf(maxAllowedIqd.toString())
    }
    var note by rememberSaveable(supplier.id, initialInvoiceEntryId) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitted by remember(supplier.id, initialInvoiceEntryId) { mutableStateOf(false) }

    val enteredAmt = amountText.toIntOrNull() ?: 0
    val remainingAfter = (maxAllowedIqd - enteredAmt).coerceAtLeast(0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extended.cardSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Payments,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    if (selectedInvoice != null && lockTargetInvoice) {
                        "سداد فاتورة ${selectedInvoice.invoiceEntryId} — ${supplier.name}"
                    } else {
                        "سداد نقدي للمورد — ${supplier.name}"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedInvoice != null) {
                    val poLabel = poNumberById[selectedInvoice.poId]?.let { " ($it)" }.orEmpty()
                    Text(
                        "الفاتورة المستهدفة: ${selectedInvoice.invoiceEntryId}$poLabel — المتبقي منها: ${SimulationCalculators.formatIqd(selectedInvoice.remainingIqd)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary
                    )
                    if (outstandingIqd < selectedInvoice.remainingIqd) {
                        Text(
                            "الحد الأعلى المسموح حالياً: ${SimulationCalculators.formatIqd(maxAllowedIqd)} بسبب دفعات سابقة غير مخصصة (${SimulationCalculators.formatIqd(unallocatedPaymentsIqd)}).",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.warning
                        )
                    }
                } else {
                    Text(
                        "الرصيد المستحق العام للمورد: ${SimulationCalculators.formatIqd(outstandingIqd)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }

                if (!lockTargetInvoice && openInvoices.isNotEmpty()) {
                    Text("تخصيص السداد:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedInvoiceId == null,
                            onClick = {
                                selectedInvoiceId = null
                                amountText = outstandingIqd.toString()
                                error = null
                            },
                            label = { Text("حساب عام (غير مخصصة)", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sup_pay_invoice_general")
                        )
                        openInvoices.forEach { inv ->
                            val poLabel = poNumberById[inv.poId] ?: inv.poId
                            FilterChip(
                                selected = selectedInvoiceId == inv.invoiceEntryId,
                                onClick = {
                                    selectedInvoiceId = inv.invoiceEntryId
                                    val cap = minOf(inv.remainingIqd, outstandingIqd)
                                    amountText = cap.toString()
                                    error = null
                                },
                                label = {
                                    Text(
                                        "${inv.invoiceEntryId} ($poLabel) • ${SimulationCalculators.formatIqd(inv.remainingIqd)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sup_pay_invoice_${inv.invoiceEntryId}")
                            )
                        }
                    }
                }

                if (unallocatedPaymentsIqd > 0 && selectedInvoice == null) {
                    Text(
                        "دفعات سابقة غير مخصصة: ${SimulationCalculators.formatIqd(unallocatedPaymentsIqd)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.warning
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("25%" to (maxAllowedIqd / 4), "50%" to (maxAllowedIqd / 2), "كامل" to maxAllowedIqd).forEach { (label, valIqd) ->
                        FilterChip(
                            selected = enteredAmt == valIqd && valIqd > 0,
                            onClick = {
                                if (valIqd > 0) {
                                    amountText = valIqd.toString()
                                    error = null
                                }
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("المبلغ المسدد (IQD)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("sup_pay_amount_input")
                )
                if (enteredAmt in 1..maxAllowedIqd) {
                    Text(
                        text = if (selectedInvoice != null) {
                            "المتبقي من الفاتورة بعد السداد: ${SimulationCalculators.formatIqd((selectedInvoice.remainingIqd - enteredAmt).coerceAtLeast(0))}"
                        } else {
                            "المتبقي على المورد بعد السداد: ${SimulationCalculators.formatIqd(remainingAfter)}"
                        },
                        style = PharmaNumericStyles.tableCell,
                        color = if (remainingAfter == 0) extended.success else scheme.primary
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    PharmaInlineBanner(
                        message = error.orEmpty(),
                        tone = BusinessStatusTone.CRITICAL,
                        onDismiss = { error = null },
                        modifier = Modifier.testTag("sup_pay_error_banner")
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
                        error = "أدخل مبلغاً رقمياً صالحاً."
                        return@Button
                    }
                    val res = onConfirm(amt, note, selectedInvoiceId)
                    if (res is SimActionResult.Rejected) {
                        error = res.reasonAr
                    } else {
                        submitted = true
                        error = null
                    }
                },
                enabled = !submitted,
                modifier = Modifier.heightIn(min = 48.dp).testTag("sup_pay_confirm_button")
            ) { Text("تأكيد السداد") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        }
    )
}
