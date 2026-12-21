package com.example.ui.modules.medicines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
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
import androidx.compose.material3.Switch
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
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimMedicine
import com.example.simulation.model.SimMedicineCategory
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

private enum class MedicineSort(val labelAr: String) {
    NAME("الاسم"),
    PRICE_ASC("الأقل سعراً"),
    PRICE_DESC("الأعلى سعراً"),
    STOCK_ASC("الأقل رصيداً"),
    STOCK_DESC("الأعلى رصيداً")
}

private enum class MedicineRxFilter(val key: String, val labelAr: String) {
    ALL("ALL", "الكل"),
    RX("RX", "بوصفة Rx"),
    OTC("OTC", "بدون وصفة"),
    LOW("LOW", "منخفض المخزون")
}

/**
 * Operational Module 02 (Medicines & Products) for Phase R3.
 * All sellable stock figures and batches derive live from [SimulationSelectors].
 * Add/Edit operations dispatch [SimulationAction.AddMedicine] / [SimulationAction.UpdateMedicine].
 */
@Composable
fun MedicinesWorkspaceScreen(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    onOpenInventory: () -> Unit,
    onQuickAddToPos: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var query by rememberSaveable { mutableStateOf("") }
    var categoryKey by rememberSaveable { mutableStateOf("ALL") }
    var rxFilterKey by rememberSaveable { mutableStateOf(MedicineRxFilter.ALL.key) }
    var sortKey by rememberSaveable { mutableStateOf(MedicineSort.NAME.name) }
    var selectedMedId by rememberSaveable { mutableStateOf<String?>(null) }

    var showEditorSheet by rememberSaveable { mutableStateOf(false) }
    var editingMedId by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    val sortMode = MedicineSort.entries.firstOrNull { it.name == sortKey } ?: MedicineSort.NAME
    val stockByMed = remember(state.medicines, state.batches) {
        state.medicines.associate { it.id to SimulationSelectors.sellableStockFor(state, it.id) }
    }

    val filtered = remember(state.medicines, stockByMed, query, categoryKey, rxFilterKey, sortMode) {
        val q = query.trim().lowercase()
        val base = state.medicines.filter { med ->
            val matchQuery = q.isEmpty() ||
                med.tradeName.lowercase().contains(q) ||
                med.genericName.lowercase().contains(q) ||
                med.strength.lowercase().contains(q)
            val matchCat = categoryKey == "ALL" || med.category.name == categoryKey
            val stock = stockByMed[med.id] ?: 0
            val matchRx = when (rxFilterKey) {
                MedicineRxFilter.RX.key -> med.requiresPrescription
                MedicineRxFilter.OTC.key -> !med.requiresPrescription
                MedicineRxFilter.LOW.key -> stock <= med.reorderLevelPacks
                else -> true
            }
            matchQuery && matchCat && matchRx
        }
        when (sortMode) {
            MedicineSort.NAME -> base.sortedBy { it.tradeName }
            MedicineSort.PRICE_ASC -> base.sortedBy { it.salePriceIqd }
            MedicineSort.PRICE_DESC -> base.sortedByDescending { it.salePriceIqd }
            MedicineSort.STOCK_ASC -> base.sortedBy { stockByMed[it.id] ?: 0 }
            MedicineSort.STOCK_DESC -> base.sortedByDescending { stockByMed[it.id] ?: 0 }
        }
    }

    val selectedMed = remember(state.medicines, selectedMedId) {
        selectedMedId?.let { id -> state.medicines.firstOrNull { it.id == id } }
    }
    val editingMed = remember(state.medicines, editingMedId) {
        editingMedId?.let { id -> state.medicines.firstOrNull { it.id == id } }
    }

    val totalUnits = remember(stockByMed) { stockByMed.values.sum() }
    val rxCount = remember(state.medicines) { state.medicines.count { it.requiresPrescription } }
    val lowCount = remember(state.medicines, stockByMed) {
        state.medicines.count { (stockByMed[it.id] ?: 0) <= it.reorderLevelPacks }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = spacing.maxWorkspaceWidth)
            .testTag("workspace_module_sec_02"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Add button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("02 • إدارة الأدوية والمنتجات", style = MaterialTheme.typography.titleLarge, color = scheme.onBackground)
                    Text("دليل تشغيلي مرتبط حياً بالدفعات والرصيد الصالح للبيع في SimulationStore", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                Button(
                    onClick = {
                        editingMedId = null
                        showEditorSheet = true
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("med_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("إضافة دواء", maxLines = 1)
                }
            }
        }

        // Inline feedback banner
        if (feedbackMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (feedbackIsError) extended.criticalContainer else extended.successContainer,
                    modifier = Modifier.fillMaxWidth().testTag("med_feedback_banner")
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

        // KPI strip
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 600.dp
                if (wide) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiStripCell("إجمالي الأصناف", state.medicines.size.toString(), "في الدليل", scheme.primary, Modifier.weight(1f))
                        KpiStripCell("الرصيد الصالح للبيع", "$totalUnits علبة", "محسوب من الدفعات", scheme.secondary, Modifier.weight(1f))
                        KpiStripCell("أصناف بوصفة Rx", rxCount.toString(), "مراقبة الصرف", extended.warning, Modifier.weight(1f))
                        KpiStripCell("تحت حد إعادة الطلب", lowCount.toString(), "تتطلب تمويناً", if (lowCount > 0) extended.critical else scheme.primary, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KpiStripCell("إجمالي الأصناف", state.medicines.size.toString(), "في الدليل", scheme.primary, Modifier.weight(1f))
                            KpiStripCell("الرصيد الصالح", "$totalUnits علبة", "من الدفعات", scheme.secondary, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KpiStripCell("بوصفة Rx", rxCount.toString(), "مراقبة الصرف", extended.warning, Modifier.weight(1f))
                            KpiStripCell("تحت حد الطلب", lowCount.toString(), "تحتاج شراء", if (lowCount > 0) extended.critical else scheme.primary, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Search, category filter, Rx/Low filter, sort
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = extended.cardSurface,
                border = BorderStroke(1.dp, extended.divider),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TableToolbar(
                        searchQuery = query,
                        onSearchChange = { query = it },
                        searchPlaceholder = "بحث بالاسم التجاري، العلمي، أو التركيز...",
                        resultCountText = "${filtered.size} صنف",
                        filterOptions = listOf("ALL" to "كل التصنيفات") + SimMedicineCategory.entries.map { it.name to it.labelAr },
                        selectedFilterKey = categoryKey,
                        onSelectFilter = { categoryKey = it },
                        searchTag = "med_search_input"
                    )
                    HorizontalDivider(color = extended.divider)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(MedicineRxFilter.entries, key = { it.key }) { rf ->
                            FilterChip(
                                selected = rxFilterKey == rf.key,
                                onClick = { rxFilterKey = rf.key },
                                label = { Text(rf.labelAr, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = scheme.primaryContainer,
                                    selectedLabelColor = scheme.primary
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        item { Text("| فرز:", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp)) }
                        items(MedicineSort.entries, key = { it.name }) { s ->
                            FilterChip(
                                selected = sortMode == s,
                                onClick = { sortKey = s.name },
                                label = { Text(s.labelAr, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        // Responsive Master-Detail table + selected product detail
        item {
            MasterDetailPane(
                hasDetailSelection = selectedMed != null,
                masterWeight = 0.58f,
                detailWeight = 0.42f,
                masterContent = {
                    PharmaDataTable(
                        items = filtered,
                        keyOf = { it.id },
                        onRowClick = { selectedMedId = it.id },
                        columns = listOf(
                            PharmaTableColumn("الصنف والتركيز", weight = 2f) { med ->
                                Column {
                                    Text(med.tradeName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${med.genericName} • ${med.strength}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                                }
                            },
                            PharmaTableColumn("التصنيف / Rx", weight = 1.1f) { med ->
                                BusinessStatusChip(
                                    "${med.category.labelAr}${if (med.requiresPrescription) " • Rx" else ""}",
                                    if (med.requiresPrescription) BusinessStatusTone.WARNING else BusinessStatusTone.NEUTRAL
                                )
                            },
                            PharmaTableColumn("السعر", weight = 0.9f, alignEnd = true) { med ->
                                Text(SimulationCalculators.formatIqd(med.salePriceIqd), style = PharmaNumericStyles.tableAmount)
                            },
                            PharmaTableColumn("المتاح", weight = 0.9f, alignEnd = true) { med ->
                                val qty = stockByMed[med.id] ?: 0
                                BusinessStatusChip(
                                    "$qty علبة",
                                    when {
                                        qty == 0 -> BusinessStatusTone.CRITICAL
                                        qty <= med.reorderLevelPacks -> BusinessStatusTone.WARNING
                                        else -> BusinessStatusTone.SUCCESS
                                    }
                                )
                            }
                        ),
                        compactRowContent = { med ->
                            val qty = stockByMed[med.id] ?: 0
                            Row(modifier = Modifier.fillMaxWidth().testTag("med_row_${med.id}"), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(med.tradeName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${med.genericName} • ${med.strength} • ${SimulationCalculators.formatIqd(med.salePriceIqd)}", style = PharmaNumericStyles.tableCell, color = scheme.onSurfaceVariant, maxLines = 1)
                                }
                                BusinessStatusChip(
                                    "$qty متاح",
                                    when {
                                        qty == 0 -> BusinessStatusTone.CRITICAL
                                        qty <= med.reorderLevelPacks -> BusinessStatusTone.WARNING
                                        else -> BusinessStatusTone.SUCCESS
                                    }
                                )
                            }
                        }
                    )
                },
                detailContent = {
                    if (selectedMed == null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extended.cardSurface,
                            border = BorderStroke(1.dp, extended.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            EmptyState(
                                title = "اختر دواءً لعرض التفاصيل",
                                message = "ستظهر هنا التعبئة، البدائل، الدفعات الحية، وإجراءات التعديل.",
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        MedicineDetailPanel(
                            medicine = selectedMed,
                            state = state,
                            onClose = { selectedMedId = null },
                            onEdit = {
                                editingMedId = selectedMed.id
                                showEditorSheet = true
                            },
                            onSelectAlternative = { selectedMedId = it },
                            onOpenInventory = onOpenInventory,
                            onQuickAddToPos = { onQuickAddToPos(selectedMed.id) }
                        )
                    }
                }
            )
        }
    }

    if (showEditorSheet) {
        MedicineEditorSheet(
            editing = editingMed,
            onDismiss = { showEditorSheet = false },
            onSave = { action ->
                val result = onDispatch(action)
                when (result) {
                    is SimActionResult.Accepted -> {
                        feedbackMessage = result.summaryAr
                        feedbackIsError = false
                        result.referenceId?.let { selectedMedId = it }
                        showEditorSheet = false
                    }
                    is SimActionResult.Rejected -> {
                        feedbackMessage = result.reasonAr
                        feedbackIsError = true
                    }
                }
            }
        )
    }
}

@Composable
private fun MedicineDetailPanel(
    medicine: SimMedicine,
    state: SimulationState,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onSelectAlternative: (String) -> Unit,
    onOpenInventory: () -> Unit,
    onQuickAddToPos: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val sellable = SimulationSelectors.sellableStockFor(state, medicine.id)
    val batches = remember(state.batches, medicine.id) {
        state.batches.filter { it.medicineId == medicine.id }.sortedBy { it.daysToExpiry }
    }
    val alternatives = remember(state.medicines, medicine.alternativeIds) {
        medicine.alternativeIds.mapNotNull { altId -> state.medicines.firstOrNull { it.id == altId } }
    }

    StructuredFormSection(
        title = medicine.tradeName,
        subtitle = "${medicine.genericName} • ${medicine.strength}",
        modifier = Modifier.testTag("med_detail_panel")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BusinessStatusChip(medicine.category.labelAr, BusinessStatusTone.INFO)
                BusinessStatusChip(
                    if (medicine.requiresPrescription) "يتطلب وصفة Rx" else "صرف حر OTC",
                    if (medicine.requiresPrescription) BusinessStatusTone.WARNING else BusinessStatusTone.SUCCESS
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "إغلاق التفاصيل")
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiStripCell("سعر البيع", SimulationCalculators.formatIqd(medicine.salePriceIqd), "لل${medicine.unitSpec.packName}", scheme.primary, Modifier.weight(1f))
            KpiStripCell("المتاح للبيع", "$sellable", "حد الطلب: ${medicine.reorderLevelPacks}", if (sellable <= medicine.reorderLevelPacks) extended.warning else scheme.secondary, Modifier.weight(1f))
        }

        Text(
            text = "التعبئة والوحدات: 1 ${medicine.unitSpec.packName} = ${medicine.unitSpec.midPerPack} ${medicine.unitSpec.midUnitName} = ${medicine.unitSpec.basePerPack} ${medicine.unitSpec.baseUnitName}",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("med_edit_button")) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("تعديل")
            }
            OutlinedButton(onClick = onOpenInventory, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("المخزون")
            }
            Button(
                onClick = onQuickAddToPos,
                enabled = sellable > 0,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("med_add_to_pos_button")
            ) {
                Icon(Icons.Filled.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("للبيع")
            }
        }

        HorizontalDivider(color = extended.divider)
        Text("الدفعات المرتبطة (${batches.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        if (batches.isEmpty()) {
            Text("لا توجد دفعات حالياً — يمكنك استلام دفعة جديدة عبر المشتريات (GRN).", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        } else {
            batches.forEach { batch ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${batch.batchNumber} (${batch.expiryDateLabel})", style = PharmaNumericStyles.tableCell)
                    BusinessStatusChip(
                        "متاح ${batch.availableQty} • ${batch.status.labelAr}",
                        when (batch.status) {
                            SimBatchStatus.AVAILABLE -> BusinessStatusTone.SUCCESS
                            SimBatchStatus.NEAR_EXPIRY -> BusinessStatusTone.WARNING
                            else -> BusinessStatusTone.CRITICAL
                        }
                    )
                }
            }
        }

        if (alternatives.isNotEmpty()) {
            HorizontalDivider(color = extended.divider)
            Text("البدائل الدوائية", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            alternatives.forEach { alt ->
                val altStock = SimulationSelectors.sellableStockFor(state, alt.id)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = extended.subtleSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { onSelectAlternative(alt.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${alt.tradeName} (${alt.strength})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text("$altStock متاح", style = PharmaNumericStyles.tableCell, color = scheme.primary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MedicineEditorSheet(
    editing: SimMedicine?,
    onDismiss: () -> Unit,
    onSave: (SimulationAction) -> Unit
) {
    var tradeName by rememberSaveable(editing?.id) { mutableStateOf(editing?.tradeName ?: "") }
    var genericName by rememberSaveable(editing?.id) { mutableStateOf(editing?.genericName ?: "") }
    var strength by rememberSaveable(editing?.id) { mutableStateOf(editing?.strength ?: "") }
    var priceText by rememberSaveable(editing?.id) { mutableStateOf(editing?.salePriceIqd?.toString() ?: "") }
    var reorderText by rememberSaveable(editing?.id) { mutableStateOf(editing?.reorderLevelPacks?.toString() ?: "10") }
    var categoryName by rememberSaveable(editing?.id) { mutableStateOf((editing?.category ?: SimMedicineCategory.PAIN_RELIEF).name) }
    var requiresRx by rememberSaveable(editing?.id) { mutableStateOf(editing?.requiresPrescription ?: false) }
    var packName by rememberSaveable(editing?.id) { mutableStateOf(editing?.unitSpec?.packName ?: "علبة") }
    var midUnitName by rememberSaveable(editing?.id) { mutableStateOf(editing?.unitSpec?.midUnitName ?: "شريط") }
    var baseUnitName by rememberSaveable(editing?.id) { mutableStateOf(editing?.unitSpec?.baseUnitName ?: "حبة") }
    var midPerPackText by rememberSaveable(editing?.id) { mutableStateOf((editing?.unitSpec?.midPerPack ?: 2).toString()) }
    var basePerMidText by rememberSaveable(editing?.id) { mutableStateOf((editing?.unitSpec?.basePerMid ?: 10).toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PharmaTheme.extendedColors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("med_editor_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (editing == null) "إضافة منتج تجريبي جديد" else "تعديل بيانات المنتج", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }

            OutlinedTextField(
                value = tradeName,
                onValueChange = { tradeName = it },
                label = { Text("الاسم التجاري *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("med_input_trade_name")
            )
            OutlinedTextField(
                value = genericName,
                onValueChange = { genericName = it },
                label = { Text("الاسم العلمي *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("med_input_generic_name")
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = strength,
                    onValueChange = { strength = it },
                    label = { Text("التركيز *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("med_input_strength")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit) },
                    label = { Text("سعر البيع (IQD) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("med_input_price")
                )
            }
            OutlinedTextField(
                value = reorderText,
                onValueChange = { reorderText = it.filter(Char::isDigit) },
                label = { Text("حد إعادة الطلب (علبة)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Text("التصنيف", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SimMedicineCategory.entries, key = { it.name }) { cat ->
                    FilterChip(
                        selected = categoryName == cat.name,
                        onClick = { categoryName = cat.name },
                        label = { Text(cat.labelAr) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("يتطلب وصفة طبية (Rx)", style = MaterialTheme.typography.bodySmall)
                Switch(checked = requiresRx, onCheckedChange = { requiresRx = it })
            }

            if (editing == null) {
                Text("هيكل الوحدات والتعبئة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = packName, onValueChange = { packName = it }, label = { Text("الكبرى") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = midUnitName, onValueChange = { midUnitName = it }, label = { Text("الوسطى") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = baseUnitName, onValueChange = { baseUnitName = it }, label = { Text("الصغرى") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = midPerPackText, onValueChange = { midPerPackText = it.filter(Char::isDigit) }, label = { Text("وسطى / كبرى") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = basePerMidText, onValueChange = { basePerMidText = it.filter(Char::isDigit) }, label = { Text("صغرى / وسطى") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
            }

            if (validationError != null) {
                Text(validationError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = PharmaTheme.extendedColors.critical)
            }

            Button(
                onClick = {
                    val price = priceText.toIntOrNull() ?: 0
                    val reorder = reorderText.toIntOrNull() ?: 0
                    val cat = SimMedicineCategory.entries.firstOrNull { it.name == categoryName } ?: SimMedicineCategory.PAIN_RELIEF
                    if (tradeName.isBlank() || genericName.isBlank() || strength.isBlank() || price <= 0) {
                        validationError = "يرجى تعبئة الاسم التجاري والعلمي والتركيز وسعر بيع موجب."
                        return@Button
                    }
                    validationError = null
                    val eventId = "ui_med_${System.nanoTime()}"
                    if (editing == null) {
                        onSave(
                            SimulationAction.AddMedicine(
                                eventId = eventId,
                                tradeName = tradeName,
                                genericName = genericName,
                                strength = strength,
                                category = cat,
                                salePriceIqd = price,
                                requiresPrescription = requiresRx,
                                packName = packName,
                                midUnitName = midUnitName,
                                baseUnitName = baseUnitName,
                                midPerPack = (midPerPackText.toIntOrNull() ?: 2).coerceAtLeast(1),
                                basePerMid = (basePerMidText.toIntOrNull() ?: 10).coerceAtLeast(1),
                                reorderLevelPacks = reorder
                            )
                        )
                    } else {
                        onSave(
                            SimulationAction.UpdateMedicine(
                                eventId = eventId,
                                medicineId = editing.id,
                                tradeName = tradeName,
                                genericName = genericName,
                                strength = strength,
                                category = cat,
                                salePriceIqd = price,
                                requiresPrescription = requiresRx,
                                reorderLevelPacks = reorder
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("med_save_button")
            ) {
                Text(if (editing == null) "إضافة إلى الدليل" else "حفظ التعديلات")
            }
        }
    }
}
