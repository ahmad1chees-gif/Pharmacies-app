package com.example.ui.modules.inventory

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ContextualOriginBar
import com.example.ui.components.EmptyState
import com.example.ui.components.KpiStripCell
import com.example.ui.components.MasterDetailPane
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaResponsiveKpiGrid
import com.example.ui.components.PharmaSurfaceDefaults
import com.example.ui.components.PharmaTabItem
import com.example.ui.components.PharmaTabStrip
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection
import com.example.ui.components.TableToolbar
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest

private enum class InventoryTab(val labelAr: String, val testTag: String) {
    BATCHES("جدول الدفعات", "inv_tab_batches"),
    FEFO("معاينة FEFO", "inv_tab_fefo"),
    MOVEMENTS("سجل الحركات", "inv_tab_movements"),
    STOCKTAKE("جرد الرفوف", "inv_tab_stocktake")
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
 * Operational Module 03 (Inventory & Batches) — upgraded in Phase G3-B.
 * Directly reads batches, 4 buckets, FEFO order, and movements from [SimulationState] / [SimulationSelectors].
 */
@Composable
fun InventoryWorkspaceScreen(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    modifier: Modifier = Modifier,
    navRequest: WorkspaceNavRequest? = null,
    onConsumeNavRequest: (Long) -> Unit = {},
    onOpenMedicine: (String) -> Unit = {},
    onOpenPosForMedicine: (String) -> Unit = {},
    onReturnToModule: (WorkspaceModule) -> Unit = {}
) {
    val spacing = PharmaTheme.spacing
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion

    var selectedTabName by rememberSaveable { mutableStateOf(InventoryTab.BATCHES.name) }
    val selectedTab = InventoryTab.entries.firstOrNull { it.name == selectedTabName } ?: InventoryTab.BATCHES

    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    var pendingBatchId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingMedicineIdFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var originModuleId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(navRequest?.requestId) {
        if (navRequest != null) {
            originModuleId = navRequest.sourceModule?.id
            val entityId = navRequest.entityId
            when (navRequest.entityType) {
                WorkspaceEntityType.BATCH -> {
                    selectedTabName = InventoryTab.BATCHES.name
                    val exists = !entityId.isNullOrBlank() && state.batches.any { it.id == entityId }
                    if (exists) {
                        if (feedbackIsError) {
                            feedbackMessage = null
                            feedbackIsError = false
                        }
                        pendingBatchId = entityId
                    } else {
                        feedbackMessage = "الدفعة المطلوبة غير موجودة في بيانات المحاكاة الحالية."
                        feedbackIsError = true
                    }
                }
                WorkspaceEntityType.MEDICINE -> {
                    selectedTabName = InventoryTab.BATCHES.name
                    val exists = !entityId.isNullOrBlank() && state.medicines.any { it.id == entityId }
                    if (exists) {
                        if (feedbackIsError) {
                            feedbackMessage = null
                            feedbackIsError = false
                        }
                        pendingMedicineIdFilter = entityId
                    } else {
                        feedbackMessage = "الدواء المطلوب غير موجود في بيانات المحاكاة الحالية."
                        feedbackIsError = true
                    }
                }
                else -> Unit
            }
            onConsumeNavRequest(navRequest.requestId)
        }
    }

    BackHandler(enabled = selectedTab != InventoryTab.BATCHES) {
        selectedTabName = InventoryTab.BATCHES.name
    }

    val buckets = remember(state.batches) { SimulationSelectors.totalStockBuckets(state) }
    val valuationIqd = remember(state.batches) { SimulationSelectors.inventoryValuationIqd(state) }
    val nearExpiryCount = remember(state.batches) { SimulationSelectors.nearExpiryBatches(state).size }
    val medNameById = remember(state.medicines) { state.medicines.associate { it.id to it.tradeName } }

    val ambientWash = remember(extended) {
        Brush.verticalGradient(colors = listOf(extended.ambientGlow, Color.Transparent))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_03")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(ambientWash)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            PharmaPageHeader(
                title = "إدارة المخزون والدفعات",
                subtitle = "أوعية الكميات الأربعة (متاح، محجوز، تالف، معزول) وترتيب الصرف FEFO",
                leadingEmoji = WorkspaceModule.INVENTORY.emoji,
                statusBadge = { BusinessStatusChip("${state.batches.size} دفعة", BusinessStatusTone.INFO) }
            )

            PharmaTabStrip(
                tabs = InventoryTab.entries.map { tab ->
                    PharmaTabItem(
                        id = tab.name,
                        label = tab.labelAr,
                        testTag = tab.testTag,
                        count = when (tab) {
                            InventoryTab.BATCHES -> state.batches.size
                            InventoryTab.MOVEMENTS -> state.stockMovements.size
                            InventoryTab.FEFO, InventoryTab.STOCKTAKE -> null
                        }
                    )
                },
                selectedTabId = selectedTab.name,
                onSelectTab = { selectedTabName = it }
            )

            val originModule = remember(originModuleId) {
                originModuleId?.let { WorkspaceModule.fromId(it) }
            }
            AnimatedVisibility(
                visible = originModule != null,
                enter = fadeIn(tween(if (reducedMotion) 0 else PharmaMotion.FAST_MS)),
                exit = fadeOut(tween(if (reducedMotion) 0 else PharmaMotion.ALERT_EXIT_MS))
            ) {
                if (originModule != null) {
                    ContextualOriginBar(
                        sourceModule = originModule,
                        onReturn = {
                            originModuleId = null
                            onReturnToModule(originModule)
                        },
                        onDismiss = { originModuleId = null },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = feedbackMessage != null,
                enter = fadeIn(tween(if (reducedMotion) 0 else PharmaMotion.FAST_MS)),
                exit = fadeOut(tween(if (reducedMotion) 0 else PharmaMotion.ALERT_EXIT_MS))
            ) {
                PharmaInlineBanner(
                    message = feedbackMessage.orEmpty(),
                    tone = if (feedbackIsError) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS,
                    onDismiss = { feedbackMessage = null },
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("inv_feedback_banner")
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = spacing.maxWorkspaceWidth)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "inv_overview_kpis") {
                    InventoryBucketOverviewCard(
                        buckets = buckets,
                        valuationIqd = valuationIqd,
                        nearExpiryCount = nearExpiryCount
                    )
                }

                item(key = "inv_active_tab_${selectedTab.name}") {
                    when (selectedTab) {
                        InventoryTab.BATCHES -> BatchesSection(
                            state = state,
                            medNameById = medNameById,
                            initialSelectedBatchId = pendingBatchId,
                            onConsumeBatchId = { pendingBatchId = null },
                            initialMedicineIdFilter = pendingMedicineIdFilter,
                            onConsumeMedicineIdFilter = { pendingMedicineIdFilter = null },
                            onOpenMedicine = onOpenMedicine,
                            onOpenPosForMedicine = onOpenPosForMedicine,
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
                        InventoryTab.STOCKTAKE -> InventoryStocktakeSection(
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
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatchesSection(
    state: SimulationState,
    medNameById: Map<String, String>,
    initialSelectedBatchId: String? = null,
    onConsumeBatchId: () -> Unit = {},
    initialMedicineIdFilter: String? = null,
    onConsumeMedicineIdFilter: () -> Unit = {},
    onOpenMedicine: (String) -> Unit = {},
    onOpenPosForMedicine: (String) -> Unit = {},
    onDispatch: (SimulationAction) -> SimActionResult
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var query by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var filterMedicineId by rememberSaveable { mutableStateOf<String?>(null) }
    var sortKey by rememberSaveable { mutableStateOf(BatchSort.EXPIRY.name) }
    var selectedBatchId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingActionKind by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(initialSelectedBatchId) {
        if (initialSelectedBatchId != null) {
            selectedBatchId = initialSelectedBatchId
            statusFilter = "ALL"
            filterMedicineId = null
            onConsumeBatchId()
        }
    }
    LaunchedEffect(initialMedicineIdFilter) {
        if (initialMedicineIdFilter != null) {
            filterMedicineId = initialMedicineIdFilter
            statusFilter = "ALL"
            selectedBatchId = null
            onConsumeMedicineIdFilter()
        }
    }

    BackHandler(enabled = selectedBatchId != null && pendingActionKind == null) {
        selectedBatchId = null
    }

    val sortMode = BatchSort.entries.firstOrNull { it.name == sortKey } ?: BatchSort.EXPIRY

    val filtered = remember(state.batches, medNameById, query, statusFilter, filterMedicineId, sortMode) {
        val q = query.trim().lowercase()
        val base = state.batches.filter { batch ->
            val medName = medNameById[batch.medicineId].orEmpty()
            val matchMedId = filterMedicineId == null || batch.medicineId == filterMedicineId
            val matchQuery = q.isEmpty() ||
                batch.batchNumber.lowercase().contains(q) ||
                medName.lowercase().contains(q)
            val matchStatus = statusFilter == "ALL" || batch.status.name == statusFilter
            matchMedId && matchQuery && matchStatus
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
            shape = PharmaTheme.shapes.medium,
            color = extended.cardSurface,
            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
            tonalElevation = PharmaTheme.elevation.focal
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
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("فرز:", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    }
                    BatchSort.entries.forEach { s ->
                        val selected = sortMode == s
                        FilterChip(
                            selected = selected,
                            onClick = { sortKey = s.name },
                            label = {
                                Text(
                                    s.labelAr,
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
                                .testTag("inv_sort_${s.name}")
                        )
                    }
                }
                if (filterMedicineId != null) {
                    val activeMedLabel = medNameById[filterMedicineId] ?: filterMedicineId.orEmpty()
                    HorizontalDivider(color = extended.divider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = true,
                            onClick = { filterMedicineId = null },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Medication,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                Icon(Icons.Filled.Close, contentDescription = "إزالة تصفية الصنف", modifier = Modifier.size(16.dp))
                            },
                            label = {
                                Text(
                                    text = "تصفية الصنف: $activeMedLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = extended.infoContainer,
                                selectedLabelColor = extended.onInfoContainer,
                                selectedLeadingIconColor = extended.onInfoContainer,
                                selectedTrailingIconColor = extended.onInfoContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("inv_med_filter_chip")
                        )
                    }
                }
            }
        }

        MasterDetailPane(
            hasDetailSelection = selectedBatch != null,
            masterWeight = 0.58f,
            detailWeight = 0.42f,
            masterContent = {
                PharmaDataTable(
                    items = filtered,
                    keyOf = { it.id },
                    selectedKey = selectedBatchId,
                    onRowClick = { selectedBatchId = it.id },
                    columns = listOf(
                        PharmaTableColumn("الدفعة / الصنف", weight = 1.75f) { b ->
                            Column(
                                modifier = Modifier.testTag("inv_batch_row_${b.batchNumber}"),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(b.batchNumber, style = PharmaNumericStyles.tableAmount)
                                Text(
                                    medNameById[b.medicineId] ?: b.medicineId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        PharmaTableColumn("الصلاحية", weight = 1.15f) { b ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(b.expiryDateLabel, style = PharmaNumericStyles.tableCell)
                                BatchExpiryBadge(daysToExpiry = b.daysToExpiry)
                            }
                        },
                        PharmaTableColumn("متاح / محجوز", weight = 0.9f, alignEnd = true) { b ->
                            Text("${b.availableQty} / ${b.reservedQty}", style = PharmaNumericStyles.tableAmount)
                        },
                        PharmaTableColumn("معزول / تالف", weight = 0.9f, alignEnd = true) { b ->
                            Text("${b.isolatedQty} / ${b.damagedQty}", style = PharmaNumericStyles.tableCell)
                        },
                        PharmaTableColumn("الحالة", weight = 1.15f, alignEnd = true) { b ->
                            BusinessStatusChip(b.status.labelAr, batchStatusTone(b.status))
                        }
                    ),
                    compactRowContent = { b ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inv_batch_row_${b.batchNumber}"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    "${b.batchNumber} • ${medNameById[b.medicineId] ?: b.medicineId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "انتهاء ${b.expiryDateLabel} • إجمالي: ${b.totalQty} علبة",
                                    style = PharmaNumericStyles.tableCell,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("متاح: ${b.availableQty}", style = PharmaNumericStyles.badge, color = scheme.primary)
                                    if (b.reservedQty > 0) {
                                        Text("محجوز: ${b.reservedQty}", style = PharmaNumericStyles.badge, color = extended.info)
                                    }
                                    if (b.isolatedQty > 0) {
                                        Text("معزول: ${b.isolatedQty}", style = PharmaNumericStyles.badge, color = extended.warning)
                                    }
                                    if (b.damagedQty > 0) {
                                        Text("تالف: ${b.damagedQty}", style = PharmaNumericStyles.badge, color = extended.critical)
                                    }
                                    BatchExpiryBadge(daysToExpiry = b.daysToExpiry)
                                }
                            }
                            BusinessStatusChip(b.status.labelAr, batchStatusTone(b.status))
                        }
                    }
                )
            },
            detailContent = {
                if (selectedBatch == null) {
                    Surface(
                        shape = PharmaTheme.shapes.medium,
                        color = extended.cardSurface,
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                        tonalElevation = PharmaTheme.elevation.flat,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        EmptyState(
                            title = "اختر دفعة لعرض التفاصيل",
                            message = "يمكنك عزل كمية، تسجيل تلف، أو إفراج كمية من المحجور عبر المحرك.",
                            icon = Icons.Outlined.Inventory2,
                            modifier = Modifier.padding(28.dp)
                        )
                    }
                } else {
                    BatchDetailPanel(
                        batch = selectedBatch,
                        medicineName = medNameById[selectedBatch.medicineId] ?: selectedBatch.medicineId,
                        onClose = { selectedBatchId = null },
                        onActionClick = { pendingActionKind = it.name },
                        onOpenMedicine = { onOpenMedicine(selectedBatch.medicineId) },
                        onOpenPosForMedicine = { onOpenPosForMedicine(selectedBatch.medicineId) }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatchDetailPanel(
    batch: SimBatch,
    medicineName: String,
    onClose: () -> Unit,
    onActionClick: (BatchActionKind) -> Unit,
    modifier: Modifier = Modifier,
    onOpenMedicine: () -> Unit = {},
    onOpenPosForMedicine: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    StructuredFormSection(
        title = "دفعة ${batch.batchNumber}",
        subtitle = "$medicineName • انتهاء ${batch.expiryDateLabel}",
        modifier = modifier.testTag("inv_batch_detail_panel"),
        trailingContent = {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
        }
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BusinessStatusChip(batch.status.labelAr, batchStatusTone(batch.status))
            BatchExpiryBadge(daysToExpiry = batch.daysToExpiry)
            BusinessStatusChip(
                if (batch.isDispenseEligible) "صالحة للصرف FEFO" else "ممنوعة من البيع",
                if (batch.isDispenseEligible) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
            )
        }

        BatchFourBucketDistribution(batch = batch)

        // Spacious 2x2 grid so numbers remain clear in both 360dp phone and 42% wide tablet detail pane
        PharmaResponsiveKpiGrid(
            compactColumns = 2,
            mediumColumns = 2,
            expandedColumns = 2,
            items = listOf(
                { m -> KpiStripCell("متاح", batch.availableQty.toString(), "للبيع", scheme.primary, m, icon = Icons.Outlined.Inventory2) },
                { m -> KpiStripCell("محجوز", batch.reservedQty.toString(), "غير حر", extended.info, m, icon = Icons.Outlined.Lock) },
                { m -> KpiStripCell("معزول", batch.isolatedQty.toString(), "جودة", extended.warning, m, icon = Icons.Outlined.WarningAmber) },
                { m -> KpiStripCell("تالف", batch.damagedQty.toString(), "مستبعد", extended.critical, m, icon = Icons.Outlined.Block) }
            )
        )

        Surface(
            shape = PharmaTheme.shapes.small,
            color = extended.subtleSurface.copy(alpha = 0.6f),
            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "إجمالي الدفعة (مجموع الأوعية الأربعة): ${batch.totalQty} علبة",
                    style = PharmaNumericStyles.tableCell,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    modifier = Modifier.testTag("inv_batch_total_qty")
                )
                Text(
                    text = "التكلفة الفعلية للوحدة (بعد FOC): ${SimulationCalculators.formatIqd(batch.unitCostIqd)}${batch.sourceGrnId?.let { " • المرجع: $it" } ?: ""}",
                    style = PharmaNumericStyles.tableCell,
                    color = scheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider(color = extended.divider)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onActionClick(BatchActionKind.QUARANTINE) },
                    enabled = batch.availableQty > 0,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("inv_action_quarantine")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("عزل جودة", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onActionClick(BatchActionKind.DAMAGE) },
                    enabled = batch.availableQty > 0,
                    shape = PharmaTheme.shapes.small,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.critical),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("inv_action_damage")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Block,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("تسجيل تلف", maxLines = 1)
                }
            }
            Button(
                onClick = { onActionClick(BatchActionKind.RELEASE) },
                enabled = batch.isolatedQty > 0 && batch.daysToExpiry > 0 && batch.status != SimBatchStatus.EXPIRED,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("inv_action_release")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (batch.status == SimBatchStatus.EXPIRED) "لا يمكن إفراج دفعة منتهية الصلاحية"
                    else "إفراج كمية من المعزول إلى المتاح",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold
                )
            }
            HorizontalDivider(color = extended.divider)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenMedicine,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("inv_open_medicine_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Medication,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("تفاصيل الدواء", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenPosForMedicine,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("inv_open_pos_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PointOfSale,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("نقطة البيع", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (!batch.isDispenseEligible) {
                Text(
                    text = "يعرض الصنف في نقطة البيع حسب قواعد FEFO فقط — هذه الدفعة غير مؤهلة للصرف.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatchQuantityActionDialog(
    batch: SimBatch,
    kind: BatchActionKind,
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val maxQty = when (kind) {
        BatchActionKind.QUARANTINE, BatchActionKind.DAMAGE -> batch.availableQty
        BatchActionKind.RELEASE -> batch.isolatedQty
    }
    val (dialogIcon, dialogTint) = when (kind) {
        BatchActionKind.QUARANTINE -> Icons.Outlined.WarningAmber to extended.warning
        BatchActionKind.DAMAGE -> Icons.Outlined.Block to extended.critical
        BatchActionKind.RELEASE -> Icons.Outlined.CheckCircle to extended.success
    }
    var qtyText by rememberSaveable(batch.id, kind.name) { mutableStateOf(minOf(1, maxQty).coerceAtLeast(1).toString()) }
    var reason by rememberSaveable(batch.id, kind.name) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PharmaSurfaceDefaults.dialogShape,
        containerColor = PharmaSurfaceDefaults.dialogContainerColor,
        tonalElevation = PharmaSurfaceDefaults.dialogTonalElevation,
        icon = {
            Icon(
                imageVector = dialogIcon,
                contentDescription = null,
                tint = dialogTint,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text("${kind.titleAr} — ${batch.batchNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BusinessStatusChip("الحد الأقصى المسموح: $maxQty علبة", BusinessStatusTone.INFO)
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = { Text("الكمية") },
                    singleLine = true,
                    textStyle = PharmaNumericStyles.tableAmount,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("inv_dialog_qty_input")
                )
                if (maxQty >= 2) {
                    val half = (maxQty / 2).coerceAtLeast(1)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = qtyText == half.toString(),
                            onClick = { qtyText = half.toString() },
                            label = { Text("نصف ($half)", style = PharmaNumericStyles.badge) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = qtyText == maxQty.toString(),
                            onClick = { qtyText = maxQty.toString() },
                            label = { Text("الكل ($maxQty)", style = PharmaNumericStyles.badge) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("السبب / الملاحظة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extended.critical)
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
                shape = PharmaTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (kind == BatchActionKind.DAMAGE) extended.critical else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("inv_dialog_confirm_button")
            ) { Text(kind.confirmLabel, fontWeight = FontWeight.Bold) }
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
