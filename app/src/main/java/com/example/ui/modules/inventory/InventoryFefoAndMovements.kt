package com.example.ui.modules.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimStockMovementType
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaBarSegment
import com.example.ui.components.PharmaCountPill
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaStackedSegmentBar
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection
import com.example.ui.components.TableToolbar

/**
 * Interactive FEFO dispensing simulator tab — FlowRow medicine selection, quick quantity presets,
 * animated coverage bar (Fulfilled vs Unfulfilled), ranked pick cards, and excluded batch reasons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FefoPlannerSection(state: SimulationState) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    var selectedMedId by rememberSaveable { mutableStateOf(state.medicines.firstOrNull()?.id ?: "") }
    var reqQtyText by rememberSaveable { mutableStateOf("15") }
    val requestedQty = (reqQtyText.toIntOrNull() ?: 1).coerceAtLeast(1)

    val plan = remember(state.batches, selectedMedId, requestedQty) {
        SimulationSelectors.fefoPlan(state, selectedMedId, requestedQty)
    }
    val batchDaysById = remember(state.batches) {
        state.batches.associate { it.id to it.daysToExpiry }
    }
    val excluded = remember(state.batches, selectedMedId) {
        state.batches.filter { it.medicineId == selectedMedId && !it.isDispenseEligible }
    }
    val (picks, unfulfilled) = plan
    val fulfilledQty = picks.sumOf { it.quantity }
    val coverageSegments = remember(fulfilledQty, unfulfilled, extended) {
        buildList {
            if (fulfilledQty > 0) add(PharmaBarSegment(fulfilledQty.toLong(), extended.success, "مغطاة"))
            if (unfulfilled > 0) add(PharmaBarSegment(unfulfilled.toLong(), extended.critical, "عجز"))
        }
    }

    StructuredFormSection(
        title = "محاكي ترتيب الصرف FEFO (الأقرب انتهاءً أولاً)",
        subtitle = "يوضح بصرياً كيف يختار المحرك الدفعات الصالحة ويستبعد المحجورة والمنتهية والتالفة",
        modifier = Modifier.testTag("inv_fefo_planner_section")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Outlined.Medication,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text("اختر الدواء", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.medicines.forEach { med ->
                val selected = selectedMedId == med.id
                FilterChip(
                    selected = selected,
                    onClick = { selectedMedId = med.id },
                    label = {
                        Text(
                            med.tradeName.substringBefore("(").trim(),
                            maxLines = 1,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = scheme.primaryContainer,
                        selectedLabelColor = scheme.primary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("inv_fefo_med_${med.id}")
                )
            }
        }

        OutlinedTextField(
            value = reqQtyText,
            onValueChange = { reqQtyText = it.filter(Char::isDigit) },
            label = { Text("الكمية المطلوب محاكاة صرفها") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            },
            singleLine = true,
            textStyle = PharmaNumericStyles.tableAmount,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("inv_fefo_qty_input")
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(5, 15, 30, 50).forEach { preset ->
                val selected = requestedQty == preset
                FilterChip(
                    selected = selected,
                    onClick = { reqQtyText = preset.toString() },
                    label = { Text("$preset علبة", style = PharmaNumericStyles.badge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = extended.successContainer,
                        selectedLabelColor = scheme.primary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("inv_fefo_preset_$preset")
                )
            }
        }

        // Coverage bar
        Surface(
            shape = PharmaTheme.shapes.small,
            color = extended.subtleSurface.copy(alpha = 0.55f),
            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("نسبة تغطية الطلب", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    BusinessStatusChip(
                        label = if (unfulfilled == 0) "مغطى بالكامل ($fulfilledQty/$requestedQty)" else "عجز: $unfulfilled علبة",
                        tone = if (unfulfilled == 0) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                    )
                }
                PharmaStackedSegmentBar(
                    segments = coverageSegments,
                    height = 8.dp,
                    modifier = Modifier.testTag("inv_fefo_coverage_bar")
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("خطة الصرف المقترحة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            PharmaCountPill(text = "${picks.size} دفعة", selected = picks.isNotEmpty())
        }
        if (picks.isEmpty()) {
            BusinessStatusChip("لا توجد دفعات صالحة للصرف", BusinessStatusTone.CRITICAL)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                picks.forEachIndexed { idx, pick ->
                    FefoStepCard(
                        order = idx + 1,
                        batchNumber = pick.batchNumber,
                        quantity = pick.quantity,
                        unitCostIqd = pick.unitCostIqd,
                        daysToExpiry = batchDaysById[pick.batchId]
                    )
                }
            }
        }

        if (excluded.isNotEmpty()) {
            HorizontalDivider(color = extended.divider)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("دفعات مستبعدة تلقائياً بواسطة FEFO", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                PharmaCountPill(text = excluded.size.toString(), tone = BusinessStatusTone.CRITICAL)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                excluded.forEach { batch ->
                    FefoExcludedBatchCard(batch = batch)
                }
            }
        }
    }
}

/**
 * Filterable & searchable Stock Movements audit table — pure UI filter over [SimulationState.stockMovements].
 */
@Composable
fun StockMovementsSection(
    state: SimulationState,
    medNameById: Map<String, String>
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf("ALL") }

    val movements = remember(state.stockMovements, medNameById, searchQuery, typeFilter) {
        val q = searchQuery.trim().lowercase()
        state.stockMovements
            .asSequence()
            .filter { m ->
                val matchType = typeFilter == "ALL" || m.type.name == typeFilter
                val medName = medNameById[m.medicineId].orEmpty().lowercase()
                val matchQuery = q.isEmpty() ||
                    m.batchNumber.lowercase().contains(q) ||
                    m.note.lowercase().contains(q) ||
                    medName.contains(q)
                matchType && matchQuery
            }
            .sortedByDescending { it.sequence }
            .toList()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inv_movements_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = PharmaTheme.shapes.medium,
            color = extended.cardSurface,
            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
            tonalElevation = PharmaTheme.elevation.focal
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("سجل حركات المخزون التدقيقي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    PharmaCountPill(text = movements.size.toString(), selected = true)
                }
                HorizontalDivider(color = extended.divider)
                TableToolbar(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    searchPlaceholder = "بحث برقم الدفعة أو الصنف أو الملاحظة...",
                    resultCountText = "${movements.size} حركة",
                    filterOptions = listOf("ALL" to "الكل") + SimStockMovementType.entries.map { it.name to it.labelAr },
                    selectedFilterKey = typeFilter,
                    onSelectFilter = { typeFilter = it },
                    searchTag = "inv_mov_search_input"
                )
            }
        }

        PharmaDataTable(
            items = movements,
            keyOf = { it.id },
            emptyTitle = "لا توجد حركات مطابقة",
            emptyMessage = "ستظهر هنا كل حركة استلام أو بيع أو عزل أو مرتجع فور تنفيذها، أو جرّب مسح المرشحات.",
            columns = listOf(
                PharmaTableColumn("#", weight = 0.45f) { Text(it.sequence.toString(), style = PharmaNumericStyles.tableCell) },
                PharmaTableColumn("النوع", weight = 1.25f) { m ->
                    BusinessStatusChip(m.type.labelAr, movementTone(m.type))
                },
                PharmaTableColumn("الصنف / الدفعة", weight = 1.6f) { m ->
                    Column {
                        Text(medNameById[m.medicineId] ?: m.medicineId, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(m.batchNumber, style = PharmaNumericStyles.tableCell, color = scheme.onSurfaceVariant)
                    }
                },
                PharmaTableColumn("التغير", weight = 0.7f, alignEnd = true) { m ->
                    val sign = if (m.quantityDelta > 0) "+" else ""
                    Text(
                        "$sign${m.quantityDelta}",
                        style = PharmaNumericStyles.tableAmount,
                        color = if (m.quantityDelta >= 0) scheme.primary else extended.critical
                    )
                },
                PharmaTableColumn("ملاحظة", weight = 1.4f) { m ->
                    Text(m.note, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            ),
            compactRowContent = { m ->
                val sign = if (m.quantityDelta > 0) "+" else ""
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BusinessStatusChip(m.type.labelAr, movementTone(m.type))
                            Text(m.batchNumber, style = PharmaNumericStyles.tableAmount)
                        }
                        Text(
                            "${medNameById[m.medicineId] ?: m.medicineId} • ${m.note}",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        "$sign${m.quantityDelta}",
                        style = PharmaNumericStyles.tableAmount,
                        color = if (m.quantityDelta >= 0) scheme.primary else extended.critical
                    )
                }
            }
        )
    }
}

private fun movementTone(type: SimStockMovementType): BusinessStatusTone = when (type) {
    SimStockMovementType.GRN_IN, SimStockMovementType.RELEASE_TO_AVAILABLE, SimStockMovementType.OPENING -> BusinessStatusTone.SUCCESS
    SimStockMovementType.SALE_OUT, SimStockMovementType.STOCKTAKE_ADJUST -> BusinessStatusTone.INFO
    SimStockMovementType.RETURN_TO_QUARANTINE, SimStockMovementType.QUARANTINE_MOVE, SimStockMovementType.SUPPLIER_RETURN_OUT -> BusinessStatusTone.WARNING
    SimStockMovementType.DAMAGE_MOVE -> BusinessStatusTone.CRITICAL
}
