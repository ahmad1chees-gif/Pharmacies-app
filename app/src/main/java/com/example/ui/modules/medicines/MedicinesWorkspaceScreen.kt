package com.example.ui.modules.medicines

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimMedicineCategory
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ContextualOriginBar
import com.example.ui.components.EmptyState
import com.example.ui.components.MasterDetailPane
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaEmoji
import com.example.ui.components.PharmaEmojiGlyph
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.TableToolbar
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest

private enum class MedicineSort(val labelAr: String) {
    NAME("الاسم"),
    PRICE_ASC("الأقل سعراً"),
    PRICE_DESC("الأعلى سعراً"),
    STOCK_ASC("الأقل رصيداً"),
    STOCK_DESC("الأعلى رصيداً")
}

private enum class MedicineRxFilter(val key: String, val labelAr: String, val icon: ImageVector?) {
    ALL("ALL", "الكل", null),
    RX("RX", "بوصفة Rx", Icons.Outlined.Description),
    OTC("OTC", "بدون وصفة", Icons.Outlined.HealthAndSafety),
    LOW("LOW", "منخفض المخزون", Icons.Outlined.WarningAmber)
}

/**
 * Operational Module 02 (Medicines & Products) — upgraded in Phase G3-C.
 * All sellable stock figures, linked batches, FEFO priority, and alternatives derive live from [SimulationSelectors].
 * Add/Edit operations dispatch [SimulationAction.AddMedicine] / [SimulationAction.UpdateMedicine].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicinesWorkspaceScreen(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    onOpenInventory: () -> Unit,
    onQuickAddToPos: (String) -> Unit,
    modifier: Modifier = Modifier,
    navRequest: WorkspaceNavRequest? = null,
    onConsumeNavRequest: (Long) -> Unit = {},
    onOpenInventoryForMedicine: (String) -> Unit = { onOpenInventory() },
    onOpenPosForMedicine: (String) -> Unit = {},
    onReturnToModule: (WorkspaceModule) -> Unit = {}
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion

    var query by rememberSaveable { mutableStateOf("") }
    var categoryKey by rememberSaveable { mutableStateOf("ALL") }
    var rxFilterKey by rememberSaveable { mutableStateOf(MedicineRxFilter.ALL.key) }
    var sortKey by rememberSaveable { mutableStateOf(MedicineSort.NAME.name) }
    var selectedMedId by rememberSaveable { mutableStateOf<String?>(null) }
    var originModuleId by rememberSaveable { mutableStateOf<String?>(null) }

    var showEditorSheet by rememberSaveable { mutableStateOf(false) }
    var editingMedId by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(navRequest?.requestId) {
        if (navRequest != null) {
            originModuleId = navRequest.sourceModule?.id
            if (navRequest.entityType == WorkspaceEntityType.MEDICINE) {
                val targetMed = navRequest.entityId?.let { id ->
                    state.medicines.firstOrNull { it.id == id }
                }
                if (targetMed != null) {
                    if (feedbackIsError) {
                        feedbackMessage = null
                        feedbackIsError = false
                    }
                    selectedMedId = targetMed.id
                } else {
                    feedbackMessage = "الدواء المطلوب غير موجود في بيانات المحاكاة الحالية."
                    feedbackIsError = true
                }
            }
            onConsumeNavRequest(navRequest.requestId)
        }
    }

    BackHandler(enabled = selectedMedId != null && !showEditorSheet) {
        selectedMedId = null
    }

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

    val hasActiveFilters = query.isNotBlank() ||
        categoryKey != "ALL" ||
        rxFilterKey != MedicineRxFilter.ALL.key ||
        sortMode != MedicineSort.NAME

    val selectedMed = remember(state.medicines, selectedMedId) {
        selectedMedId?.let { id -> state.medicines.firstOrNull { it.id == id } }
    }
    val editingMed = remember(state.medicines, editingMedId) {
        editingMedId?.let { id -> state.medicines.firstOrNull { it.id == id } }
    }

    val totalUnits = remember(stockByMed) { stockByMed.values.sum() }
    val rxCount = remember(state.medicines) { state.medicines.count { it.requiresPrescription } }
    val outSkuCount = remember(state.medicines, stockByMed) {
        state.medicines.count { (stockByMed[it.id] ?: 0) <= 0 }
    }
    val lowSkuCount = remember(state.medicines, stockByMed) {
        state.medicines.count {
            val qty = stockByMed[it.id] ?: 0
            qty > 0 && qty <= it.reorderLevelPacks
        }
    }
    val healthySkuCount = (state.medicines.size - lowSkuCount - outSkuCount).coerceAtLeast(0)

    val ambientWash = remember(extended) {
        Brush.verticalGradient(colors = listOf(extended.ambientGlow, Color.Transparent))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_02")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(ambientWash)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Unified Page Header + Primary Add button
            PharmaPageHeader(
                title = "إدارة الأدوية والمنتجات",
                subtitle = "الدليل الدوائي، الأسعار، والرصيد الحي الصالح للبيع",
                leadingEmoji = WorkspaceModule.MEDICINES.emoji,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                actions = {
                    Button(
                        onClick = {
                            editingMedId = null
                            showEditorSheet = true
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("med_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text("إضافة دواء", maxLines = 1)
                    }
                }
            )

            val originModule = remember(originModuleId) {
                originModuleId?.let { WorkspaceModule.fromId(it) }
            }
            AnimatedVisibility(
                visible = originModule != null,
                enter = fadeIn(tween(if (reducedMotion) 0 else PharmaMotion.FAST_MS)),
                exit = fadeOut(tween(if (reducedMotion) 0 else PharmaMotion.FAST_MS))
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

            // Pinned inline feedback banner (always visible regardless of scroll offset)
            AnimatedVisibility(
                visible = feedbackMessage != null,
                enter = fadeIn(tween(if (reducedMotion) 0 else PharmaMotion.FAST_MS)),
                exit = fadeOut(tween(if (reducedMotion) 0 else PharmaMotion.FAST_MS))
            ) {
                if (feedbackMessage != null) {
                    PharmaInlineBanner(
                        message = feedbackMessage.orEmpty(),
                        tone = if (feedbackIsError) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS,
                        onDismiss = { feedbackMessage = null },
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("med_feedback_banner")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = spacing.maxWorkspaceWidth)
                    .align(Alignment.CenterHorizontally)
                    .testTag("med_list_lazy_column"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live KPI strip + stock health distribution bar (4 cols on Medium & Expanded)
                item {
                    MedicinesKpiOverview(
                        totalSkus = state.medicines.size,
                        totalSellablePacks = totalUnits,
                        rxCount = rxCount,
                        healthySkuCount = healthySkuCount,
                        lowSkuCount = lowSkuCount,
                        outSkuCount = outSkuCount
                    )
                }

                // Search, category filter, Rx/Low filter, and Sort controls
                item {
                    Surface(
                        shape = PharmaTheme.shapes.medium,
                        color = extended.cardSurface,
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                        tonalElevation = PharmaTheme.elevation.card,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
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
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                MedicineRxFilter.entries.forEach { rf ->
                                    val selected = rxFilterKey == rf.key
                                    FilterChip(
                                        selected = selected,
                                        onClick = { rxFilterKey = rf.key },
                                        leadingIcon = rf.icon?.let { ic ->
                                            {
                                                Icon(
                                                    imageVector = ic,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        },
                                        label = {
                                            Text(rf.labelAr, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = scheme.primaryContainer,
                                            selectedLabelColor = scheme.primary,
                                            selectedLeadingIconColor = scheme.primary
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("med_filter_${rf.key.lowercase()}")
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(start = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text("فرز:", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                }
                                MedicineSort.entries.forEach { s ->
                                    FilterChip(
                                        selected = sortMode == s,
                                        onClick = { sortKey = s.name },
                                        label = {
                                            Text(s.labelAr, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = extended.infoContainer,
                                            selectedLabelColor = extended.onInfoContainer
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("med_sort_${s.name.lowercase()}")
                                    )
                                }
                                if (hasActiveFilters) {
                                    TextButton(
                                        onClick = {
                                            query = ""
                                            categoryKey = "ALL"
                                            rxFilterKey = MedicineRxFilter.ALL.key
                                            sortKey = MedicineSort.NAME.name
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("med_reset_filters_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.FilterAltOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.size(4.dp))
                                        Text("مسح", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                // Responsive Master-Detail table + selected product detail panel
                item {
                    MasterDetailPane(
                        hasDetailSelection = selectedMed != null,
                        masterWeight = 0.58f,
                        detailWeight = 0.42f,
                        masterContent = {
                            PharmaDataTable(
                                items = filtered,
                                keyOf = { it.id },
                                selectedKey = selectedMedId,
                                onRowClick = { selectedMedId = it.id },
                                columns = listOf(
                                    PharmaTableColumn("الصنف والتركيز", weight = 2f) { med ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("med_row_${med.id}"),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(scheme.primaryContainer.copy(alpha = 0.55f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                PharmaEmojiGlyph(
                                                    emoji = categoryEmoji(med.category),
                                                    size = PharmaEmoji.Size.Inline,
                                                    contentDescription = med.category.labelAr
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    med.tradeName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "${med.genericName} • ${med.strength}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = scheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    },
                                    PharmaTableColumn("التصنيف / Rx", weight = 1.15f) { med ->
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                med.category.labelAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            MedicineRxStatusChip(
                                                requiresPrescription = med.requiresPrescription,
                                                compact = true
                                            )
                                        }
                                    },
                                    PharmaTableColumn("السعر", weight = 0.85f, alignEnd = true) { med ->
                                        Text(
                                            SimulationCalculators.formatIqd(med.salePriceIqd),
                                            style = PharmaNumericStyles.tableAmount
                                        )
                                    },
                                    PharmaTableColumn("المتاح", weight = 0.95f, alignEnd = true) { med ->
                                        val qty = stockByMed[med.id] ?: 0
                                        MedicineStockBadge(
                                            sellablePacks = qty,
                                            reorderLevelPacks = med.reorderLevelPacks,
                                            suffix = "علبة"
                                        )
                                    }
                                ),
                                compactRowContent = { med ->
                                    val qty = stockByMed[med.id] ?: 0
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("med_row_${med.id}"),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(scheme.primaryContainer.copy(alpha = 0.55f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            PharmaEmojiGlyph(
                                                emoji = categoryEmoji(med.category),
                                                size = PharmaEmoji.Size.Inline,
                                                contentDescription = med.category.labelAr
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    med.tradeName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                MedicineRxStatusChip(
                                                    requiresPrescription = med.requiresPrescription,
                                                    compact = true
                                                )
                                            }
                                            Text(
                                                "${med.genericName} • ${med.strength} • ${SimulationCalculators.formatIqd(med.salePriceIqd)}",
                                                style = PharmaNumericStyles.tableCell,
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        MedicineStockBadge(
                                            sellablePacks = qty,
                                            reorderLevelPacks = med.reorderLevelPacks,
                                            suffix = "متاح"
                                        )
                                    }
                                }
                            )
                        },
                        detailContent = {
                            AnimatedContent(
                                targetState = selectedMed,
                                transitionSpec = {
                                    if (reducedMotion) {
                                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                    } else {
                                        fadeIn(tween(PharmaMotion.FAST_MS)) togetherWith fadeOut(tween(PharmaMotion.FAST_MS))
                                    }
                                },
                                label = "med_detail_switch"
                            ) { activeMed ->
                                if (activeMed == null) {
                                    Surface(
                                        shape = PharmaTheme.shapes.medium,
                                        color = extended.cardSurface,
                                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        EmptyState(
                                            title = "اختر دواءً لعرض التفاصيل",
                                            message = "ستظهر هنا هرمية التعبئة، البدائل الدوائية، الدفعات الحية، وإجراءات التعديل.",
                                            modifier = Modifier.padding(24.dp)
                                        )
                                    }
                                } else {
                                    val hiddenByFilters = filtered.none { it.id == activeMed.id }
                                    MedicineDetailPanel(
                                        medicine = activeMed,
                                        state = state,
                                        onClose = { selectedMedId = null },
                                        onEdit = {
                                            editingMedId = activeMed.id
                                            showEditorSheet = true
                                        },
                                        onSelectAlternative = { selectedMedId = it },
                                        onOpenInventory = { onOpenInventoryForMedicine(activeMed.id) },
                                        onQuickAddToPos = { onQuickAddToPos(activeMed.id) },
                                        onOpenPosView = { onOpenPosForMedicine(activeMed.id) },
                                        isHiddenByFilters = hiddenByFilters
                                    )
                                }
                            }
                        }
                    )
                }
            }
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
