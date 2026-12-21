package com.example.ui.modules.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimStockMovementType
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.EmptyState
import com.example.ui.components.KpiStripCell
import com.example.ui.components.MasterDetailPane
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection
import com.example.ui.components.TableToolbar

private enum class InventoryTab(val labelAr: String, val testTag: String) {
    BATCHES("جدول الدفعات", "inv_tab_batches"),
    FEFO("معاينة FEFO", "inv_tab_fefo"),
    MOVEMENTS("سجل الحركات", "inv_tab_movements")
}

private enum class BatchSort(val labelAr: String) {
    EXPIRY("الأقرب انتهاءً"),
    QTY_DESC("الأعلى كمية"),
    COST_DESC("الأعلى تكلفة")
}

private enum class BatchActionKind(val titleAr: String, val confirmLabel: String) {
    QUARANTINE("عزل جودة إلى المحجور", "تنفيذ العزل"),
    DAMAGE("تسجيل كمية تالفة", "تسجيل التلف"),
    RELEASE("إفراج جودة إلى المتاح", "تنفيذ الإفراج")
}

/**
 * Operational Module 03 (Inventory & Batches) for Phase R3.
 * Directly reads batches, buckets, FEFO order, and movements from [SimulationState] / [SimulationSelectors].
 */
@Composable
fun InventoryWorkspaceScreen(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var selectedTabName by rememberSaveable { mutableStateOf(InventoryTab.BATCHES.name) }
    val selectedTab = InventoryTab.entries.firstOrNull { it.name == selectedTabName } ?: InventoryTab.BATCHES

    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    val buckets = remember(state.batches) { SimulationSelectors.totalStockBuckets(state) }
    val valuationIqd = remember(state.batches) { SimulationSelectors.inventoryValuationIqd(state) }
    val nearExpiryCount = remember(state.batches) { SimulationSelectors.nearExpiryBatches(state).size }
    val medNameById = remember(state.medicines) { state.medicines.associate { it.id to it.tradeName } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_03")
    ) {
        // Sub-tab strip
        Surface(color = extended.cardSurface, tonalElevation = 0.dp) {
            Column {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(InventoryTab.entries, key = { it.name }) { tab ->
                        FilterChip(
                            selected = tab == selectedTab,
                            onClick = { selectedTabName = tab.name },
                            label = { Text(tab.labelAr, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = extended.successContainer,
                                selectedLabelColor = scheme.primary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag(tab.testTag)
                        )
                    }
                }
                HorizontalDivider(color = extended.divider)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = spacing.maxWorkspaceWidth)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("03 • إدارة المخزون والدفعات", style = MaterialTheme.typography.titleLarge, color = scheme.onBackground)
                    Text("أوعية الكميات الأربعة (متاح، محجوز، تالف، معزول) مرتبطة حياً بـ SimulationStore", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }

            if (feedbackMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (feedbackIsError) extended.criticalContainer else extended.successContainer,
                        modifier = Modifier.fillMaxWidth().testTag("inv_feedback_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = feedbackMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (feedbackIsError) extended.onCriticalContainer else extended.onSuccessContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { feedbackMessage = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "إغلاق", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Live 4-bucket KPI strip
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth >= 600.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KpiStripCell("متاح سليم", buckets.available.toString(), "القيمة ${SimulationCalculators.formatIqd(valuationIqd)}", scheme.primary, Modifier.weight(1f))
                            KpiStripCell("محجوز", buckets.reserved.toString(), "مستبعد من الحر", scheme.secondary, Modifier.weight(1f))
                            KpiStripCell("معزول / محجور جودة", buckets.isolated.toString(), "ممنوع بيعه", extended.warning, Modifier.weight(1f))
                            KpiStripCell("تالف / قرب انتهاء", "${buckets.damaged} / $nearExpiryCount", "تالف • دفعات ≤90ي", extended.critical, Modifier.weight(1f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KpiStripCell("متاح سليم", buckets.available.toString(), SimulationCalculators.formatIqd(valuationIqd), scheme.primary, Modifier.weight(1f))
                                KpiStripCell("محجوز", buckets.reserved.toString(), "غير حر", scheme.secondary, Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KpiStripCell("معزول جودة", buckets.isolated.toString(), "ممنوع بيعه", extended.warning, Modifier.weight(1f))
                                KpiStripCell("تالف / ≤90ي", "${buckets.damaged} / $nearExpiryCount", "مراقبة فورية", extended.critical, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item {
                when (selectedTab) {
                    InventoryTab.BATCHES -> BatchesSection(
                        state = state,
                        medNameById = medNameById,
                        onDispatch = { action ->
                            val result = onDispatch(action)
                            when (result) {
                                is SimActionResult.Accepted -> {
                                    feedbackMessage = result.summaryAr
                                    feedbackIsError = false
                                }
                                is SimActionResult.Rejected -> {
                                    feedbackMessage = result.reasonAr
                                    feedbackIsError = true
                                }
                            }
                            result
                        }
                    )
                    InventoryTab.FEFO -> FefoPlannerSection(state = state)
                    InventoryTab.MOVEMENTS -> StockMovementsSection(state = state, medNameById = medNameById)
                }
            }
        }
    }
}

@Composable
private fun BatchesSection(
    state: SimulationState,
    medNameById: Map<String, String>,
    onDispatch: (SimulationAction) -> SimActionResult
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var query by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var sortKey by rememberSaveable { mutableStateOf(BatchSort.EXPIRY.name) }
    var selectedBatchId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingActionKind by rememberSaveable { mutableStateOf<String?>(null) }

    val sortMode = BatchSort.entries.firstOrNull { it.name == sortKey } ?: BatchSort.EXPIRY

    val filtered = remember(state.batches, medNameById, query, statusFilter, sortMode) {
        val q = query.trim().lowercase()
        val base = state.batches.filter { batch ->
            val medName = medNameById[batch.medicineId].orEmpty()
            val matchQuery = q.isEmpty() ||
                batch.batchNumber.lowercase().contains(q) ||
                medName.lowercase().contains(q)
            val matchStatus = statusFilter == "ALL" || batch.status.name == statusFilter
            matchQuery && matchStatus
        }
        when (sortMode) {
            BatchSort.EXPIRY -> base.sortedBy { it.daysToExpiry }
            BatchSort.QTY_DESC -> base.sortedByDescending { it.totalQty }
            BatchSort.COST_DESC -> base.sortedByDescending { it.unitCostIqd }
        }
    }

    val selectedBatch = remember(state.batches, selectedBatchId) {
        selectedBatchId?.let { id -> state.batches.firstOrNull { it.id == id } }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = extended.cardSurface,
            border = BorderStroke(1.dp, extended.divider),
            tonalElevation = 0.dp
        ) {
            Column {
                TableToolbar(
                    searchQuery = query,
                    onSearchChange = { query = it },
                    searchPlaceholder = "بحث برقم الدفعة أو اسم الدواء...",
                    resultCountText = "${filtered.size} دفعة",
                    filterOptions = listOf("ALL" to "الكل") + SimBatchStatus.entries.map { it.name to it.labelAr },
                    selectedFilterKey = statusFilter,
                    onSelectFilter = { statusFilter = it },
                    searchTag = "inv_search_input"
                )
                HorizontalDivider(color = extended.divider)
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item { Text("فرز:", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant) }
                    items(BatchSort.entries, key = { it.name }) { s ->
                        FilterChip(
                            selected = sortMode == s,
                            onClick = { sortKey = s.name },
                            label = { Text(s.labelAr, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        MasterDetailPane(
            hasDetailSelection = selectedBatch != null,
            masterWeight = 0.6f,
            detailWeight = 0.4f,
            masterContent = {
                PharmaDataTable(
                    items = filtered,
                    keyOf = { it.id },
                    onRowClick = { selectedBatchId = it.id },
                    columns = listOf(
                        PharmaTableColumn("الدفعة / الصنف", weight = 1.8f) { b ->
                            Column {
                                Text(b.batchNumber, style = PharmaNumericStyles.tableAmount)
                                Text(medNameById[b.medicineId] ?: b.medicineId, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        PharmaTableColumn("الانتهاء", weight = 1.1f) { b ->
                            Text("${b.expiryDateLabel}\n(${b.daysToExpiry}ي)", style = PharmaNumericStyles.tableCell)
                        },
                        PharmaTableColumn("متاح / محجوز", weight = 0.9f, alignEnd = true) { b ->
                            Text("${b.availableQty} / ${b.reservedQty}", style = PharmaNumericStyles.tableAmount)
                        },
                        PharmaTableColumn("معزول / تالف", weight = 0.9f, alignEnd = true) { b ->
                            Text("${b.isolatedQty} / ${b.damagedQty}", style = PharmaNumericStyles.tableCell)
                        },
                        PharmaTableColumn("الحالة", weight = 1.2f, alignEnd = true) { b ->
                            BusinessStatusChip(b.status.labelAr, batchTone(b.status))
                        }
                    ),
                    compactRowContent = { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("inv_batch_row_${b.batchNumber}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${b.batchNumber} • ${medNameById[b.medicineId] ?: b.medicineId}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("انتهاء ${b.expiryDateLabel} • متاح: ${b.availableQty} • معزول: ${b.isolatedQty} • تالف: ${b.damagedQty}", style = PharmaNumericStyles.tableCell, color = scheme.onSurfaceVariant, maxLines = 1)
                            }
                            BusinessStatusChip(b.status.labelAr, batchTone(b.status))
                        }
                    }
                )
            },
            detailContent = {
                if (selectedBatch == null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extended.cardSurface,
                        border = BorderStroke(1.dp, extended.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        EmptyState(
                            title = "اختر دفعة لعرض التفاصيل",
                            message = "يمكنك عزل كمية، تسجيل تلف، أو إفراج كمية من المحجور عبر المحرك.",
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                } else {
                    BatchDetailPanel(
                        batch = selectedBatch,
                        medicineName = medNameById[selectedBatch.medicineId] ?: selectedBatch.medicineId,
                        onClose = { selectedBatchId = null },
                        onActionClick = { pendingActionKind = it.name }
                    )
                }
            }
        )
    }

    val activeKind = BatchActionKind.entries.firstOrNull { it.name == pendingActionKind }
    if (selectedBatch != null && activeKind != null) {
        BatchQuantityActionDialog(
            batch = selectedBatch,
            kind = activeKind,
            onDismiss = { pendingActionKind = null },
            onConfirm = { qty, reason ->
                val eventId = "ui_inv_${activeKind.name}_${System.nanoTime()}"
                val action = when (activeKind) {
                    BatchActionKind.QUARANTINE -> SimulationAction.QuarantineBatchQuantity(eventId, selectedBatch.id, qty, reason)
                    BatchActionKind.DAMAGE -> SimulationAction.MarkBatchDamaged(eventId, selectedBatch.id, qty, reason)
                    BatchActionKind.RELEASE -> SimulationAction.ReleaseBatchFromQuarantine(eventId, selectedBatch.id, qty, reason)
                }
                val result = onDispatch(action)
                if (result is SimActionResult.Accepted) {
                    pendingActionKind = null
                }
            }
        )
    }
}

@Composable
private fun BatchDetailPanel(
    batch: SimBatch,
    medicineName: String,
    onClose: () -> Unit,
    onActionClick: (BatchActionKind) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val total = batch.totalQty.coerceAtLeast(1)

    StructuredFormSection(
        title = "دفعة ${batch.batchNumber}",
        subtitle = "$medicineName • انتهاء ${batch.expiryDateLabel} (${batch.daysToExpiry} يوم)",
        modifier = Modifier.testTag("inv_batch_detail_panel")
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BusinessStatusChip(batch.status.labelAr, batchTone(batch.status))
                BusinessStatusChip(
                    if (batch.isDispenseEligible) "صالحة للصرف FEFO" else "ممنوعة من البيع",
                    if (batch.isDispenseEligible) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                )
            }
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
        }

        // Visual 4-bucket distribution bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(extended.subtleSurface)
        ) {
            if (batch.availableQty > 0) Box(Modifier.weight(batch.availableQty.toFloat() / total).height(12.dp).background(scheme.primary))
            if (batch.reservedQty > 0) Box(Modifier.weight(batch.reservedQty.toFloat() / total).height(12.dp).background(scheme.secondary))
            if (batch.isolatedQty > 0) Box(Modifier.weight(batch.isolatedQty.toFloat() / total).height(12.dp).background(extended.warning))
            if (batch.damagedQty > 0) Box(Modifier.weight(batch.damagedQty.toFloat() / total).height(12.dp).background(extended.critical))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KpiStripCell("متاح", batch.availableQty.toString(), "للبيع", scheme.primary, Modifier.weight(1f))
            KpiStripCell("محجوز", batch.reservedQty.toString(), "غير حر", scheme.secondary, Modifier.weight(1f))
            KpiStripCell("معزول", batch.isolatedQty.toString(), "جودة", extended.warning, Modifier.weight(1f))
            KpiStripCell("تالف", batch.damagedQty.toString(), "مستبعد", extended.critical, Modifier.weight(1f))
        }

        Text(
            text = "التكلفة الفعلية للوحدة (بعد FOC): ${SimulationCalculators.formatIqd(batch.unitCostIqd)}${batch.sourceGrnId?.let { " • المرجع: $it" } ?: ""}",
            style = PharmaNumericStyles.tableCell,
            color = scheme.onSurfaceVariant
        )

        HorizontalDivider(color = extended.divider)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onActionClick(BatchActionKind.QUARANTINE) },
                    enabled = batch.availableQty > 0,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("inv_action_quarantine")
                ) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("عزل جودة", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onActionClick(BatchActionKind.DAMAGE) },
                    enabled = batch.availableQty > 0,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.critical),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("inv_action_damage")
                ) {
                    Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("تسجيل تلف", maxLines = 1)
                }
            }
            Button(
                onClick = { onActionClick(BatchActionKind.RELEASE) },
                enabled = batch.isolatedQty > 0 && batch.daysToExpiry > 0 && batch.status != SimBatchStatus.EXPIRED,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("inv_action_release")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(
                    if (batch.status == SimBatchStatus.EXPIRED) "لا يمكن إفراج دفعة منتهية الصلاحية" else "إفراج كمية من المعزول إلى المتاح",
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun BatchQuantityActionDialog(
    batch: SimBatch,
    kind: BatchActionKind,
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit
) {
    val maxQty = when (kind) {
        BatchActionKind.QUARANTINE, BatchActionKind.DAMAGE -> batch.availableQty
        BatchActionKind.RELEASE -> batch.isolatedQty
    }
    var qtyText by rememberSaveable(batch.id, kind.name) { mutableStateOf(minOf(1, maxQty).coerceAtLeast(1).toString()) }
    var reason by rememberSaveable(batch.id, kind.name) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PharmaTheme.extendedColors.cardSurface,
        title = { Text("${kind.titleAr} — ${batch.batchNumber}", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الحد الأقصى المسموح في هذه الحركة: $maxQty علبة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = { Text("الكمية") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("inv_dialog_qty_input")
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("السبب / الملاحظة") },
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
                    val qty = qtyText.toIntOrNull() ?: 0
                    if (qty <= 0 || qty > maxQty) {
                        error = "أدخل كمية صحيحة بين 1 و$maxQty."
                        return@Button
                    }
                    error = null
                    onConfirm(qty, reason)
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("inv_dialog_confirm_button")
            ) { Text(kind.confirmLabel) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        }
    )
}

@Composable
private fun FefoPlannerSection(state: SimulationState) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    var selectedMedId by rememberSaveable { mutableStateOf(state.medicines.firstOrNull()?.id ?: "") }
    var reqQtyText by rememberSaveable { mutableStateOf("15") }
    val requestedQty = (reqQtyText.toIntOrNull() ?: 1).coerceAtLeast(1)

    val plan = remember(state.batches, selectedMedId, requestedQty) {
        SimulationSelectors.fefoPlan(state, selectedMedId, requestedQty)
    }
    val excluded = remember(state.batches, selectedMedId) {
        state.batches.filter { it.medicineId == selectedMedId && !it.isDispenseEligible }
    }

    StructuredFormSection(
        title = "محاكي ترتيب الصرف FEFO (الأقرب انتهاءً أولاً)",
        subtitle = "يوضح بصرياً كيف يختار المحرك الدفعات الصالحة ويستبعد المحجورة والمنتهية والتالفة"
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.medicines, key = { it.id }) { med ->
                FilterChip(
                    selected = selectedMedId == med.id,
                    onClick = { selectedMedId = med.id },
                    label = { Text(med.tradeName.substringBefore("(").trim(), maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        OutlinedTextField(
            value = reqQtyText,
            onValueChange = { reqQtyText = it.filter(Char::isDigit) },
            label = { Text("الكمية المطلوب محاكاة صرفها") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        val (picks, unfulfilled) = plan
        Text("خطة الصرف المقترحة (${picks.size} دفعة):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        if (picks.isEmpty()) {
            BusinessStatusChip("لا توجد دفعات صالحة للصرف", BusinessStatusTone.CRITICAL)
        } else {
            picks.forEachIndexed { idx, pick ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(extended.successContainer.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${idx + 1}. دفعة ${pick.batchNumber}", style = PharmaNumericStyles.tableAmount, color = scheme.onSurface)
                    BusinessStatusChip("صرف ${pick.quantity} علبة • تكلفة ${SimulationCalculators.formatIqd(pick.unitCostIqd)}", BusinessStatusTone.SUCCESS)
                }
            }
        }
        if (unfulfilled > 0) {
            BusinessStatusChip("كمية غير مغطاة: $unfulfilled علبة", BusinessStatusTone.CRITICAL)
        }

        if (excluded.isNotEmpty()) {
            HorizontalDivider(color = extended.divider)
            Text("دفعات مستبعدة تلقائياً بواسطة FEFO (${excluded.size}):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            excluded.forEach { b ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${b.batchNumber} (${b.expiryDateLabel})", style = PharmaNumericStyles.tableCell, color = scheme.onSurfaceVariant)
                    BusinessStatusChip("${b.status.labelAr} • مستبعدة", BusinessStatusTone.CRITICAL)
                }
            }
        }
    }
}

@Composable
private fun StockMovementsSection(
    state: SimulationState,
    medNameById: Map<String, String>
) {
    val movements = remember(state.stockMovements) {
        state.stockMovements.sortedByDescending { it.sequence }
    }
    PharmaDataTable(
        items = movements,
        keyOf = { it.id },
        emptyTitle = "لا توجد حركات مخزون بعد",
        emptyMessage = "ستظهر هنا كل حركة استلام أو بيع أو عزل أو مرتجع فور تنفيذها.",
        columns = listOf(
            PharmaTableColumn("#", weight = 0.5f) { Text(it.sequence.toString(), style = PharmaNumericStyles.tableCell) },
            PharmaTableColumn("النوع", weight = 1.2f) { m ->
                BusinessStatusChip(
                    m.type.labelAr,
                    when (m.type) {
                        SimStockMovementType.GRN_IN, SimStockMovementType.RELEASE_TO_AVAILABLE, SimStockMovementType.OPENING -> BusinessStatusTone.SUCCESS
                        SimStockMovementType.SALE_OUT -> BusinessStatusTone.INFO
                        SimStockMovementType.RETURN_TO_QUARANTINE, SimStockMovementType.QUARANTINE_MOVE -> BusinessStatusTone.WARNING
                        SimStockMovementType.DAMAGE_MOVE -> BusinessStatusTone.CRITICAL
                    }
                )
            },
            PharmaTableColumn("الصنف / الدفعة", weight = 1.6f) { m ->
                Column {
                    Text(medNameById[m.medicineId] ?: m.medicineId, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(m.batchNumber, style = PharmaNumericStyles.tableCell, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            PharmaTableColumn("التغير", weight = 0.7f, alignEnd = true) { m ->
                val sign = if (m.quantityDelta > 0) "+" else ""
                Text("$sign${m.quantityDelta}", style = PharmaNumericStyles.tableAmount, color = if (m.quantityDelta >= 0) MaterialTheme.colorScheme.primary else PharmaTheme.extendedColors.critical)
            },
            PharmaTableColumn("ملاحظة", weight = 1.4f) { m ->
                Text(m.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        ),
        compactRowContent = { m ->
            val sign = if (m.quantityDelta > 0) "+" else ""
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${m.type.labelAr} • ${m.batchNumber}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(m.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("$sign${m.quantityDelta}", style = PharmaNumericStyles.tableAmount, color = if (m.quantityDelta >= 0) MaterialTheme.colorScheme.primary else PharmaTheme.extendedColors.critical)
            }
        }
    )
}

private fun batchTone(status: SimBatchStatus): BusinessStatusTone = when (status) {
    SimBatchStatus.AVAILABLE -> BusinessStatusTone.SUCCESS
    SimBatchStatus.NEAR_EXPIRY -> BusinessStatusTone.WARNING
    else -> BusinessStatusTone.CRITICAL
}
