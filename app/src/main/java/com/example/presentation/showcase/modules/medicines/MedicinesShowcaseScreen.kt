package com.example.presentation.showcase.modules.medicines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.components.BadgeTone
import com.example.core.components.PharmaCard
import com.example.core.components.StatusBadge
import com.example.data.showcase.PhaseP2DemoDataSource
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.DemoMedicineItem
import com.example.domain.model.MedicineCategory
import com.example.domain.showcase.ShowcaseDemoCalculators
import com.example.presentation.showcase.modules.MedicinePackageBadge
import com.example.presentation.showcase.modules.ModuleShowcaseTopHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicinesShowcaseScreen(
    onMarkVisited: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onMarkVisited("sec_02") }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryId by rememberSaveable { mutableStateOf(MedicineCategory.ALL.id) }
    var selectedMedicineId by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedCategory = MedicineCategory.entries.firstOrNull { it.id == selectedCategoryId }
        ?: MedicineCategory.ALL

    val filteredMedicines = PhaseP2DemoDataSource.demoMedicines.filter { med ->
        val matchesCategory = selectedCategory == MedicineCategory.ALL || med.category == selectedCategory
        val q = searchQuery.trim().lowercase()
        val matchesSearch = q.isEmpty() ||
            med.tradeName.lowercase().contains(q) ||
            med.genericName.lowercase().contains(q) ||
            med.manufacturer.lowercase().contains(q)
        matchesCategory && matchesSearch
    }

    val spacing = PharmaTheme.spacing

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = spacing.maxContentWidth)
                .testTag("medicines_showcase_list"),
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                ModuleShowcaseTopHeader(
                    sectionNumber = "02",
                    title = "إدارة الأدوية والمنتجات",
                    subtitle = "دليل أدوية ذكي مع بحث وتصفية، وحدات وتحويلات، وبدائل توضيحية",
                    demoBadgeText = "أسماء وأسعار تجريبية • ليست قاعدة دوائية إنتاجية",
                    onBack = onBack
                )
            }

            // Local Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("medicines_search_input"),
                    placeholder = { Text("ابحث بالاسم التجاري أو العلمي…") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("medicines_clear_search")
                            ) {
                                Icon(imageVector = Icons.Filled.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large
                )
            }

            // Category Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(MedicineCategory.entries, key = { it.id }) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategoryId = category.id },
                            label = {
                                Text(
                                    text = category.labelAr,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PharmaTheme.extendedColors.successContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("medicines_filter_${category.id}")
                        )
                    }
                }
            }

            item {
                Text(
                    text = "النتائج التوضيحية: ${filteredMedicines.size} أصناف",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (filteredMedicines.isEmpty()) {
                item {
                    PharmaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Medication,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "لا توجد أصناف مطابقة للبحث في البيانات التجريبية.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val twoCols = maxWidth >= 600.dp
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            if (twoCols) {
                                filteredMedicines.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                                    ) {
                                        pair.forEach { med ->
                                            MedicineShowcaseCard(
                                                medicine = med,
                                                onClick = { selectedMedicineId = med.id },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("medicine_card_${med.id}")
                                            )
                                        }
                                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            } else {
                                filteredMedicines.forEach { med ->
                                    MedicineShowcaseCard(
                                        medicine = med,
                                        onClick = { selectedMedicineId = med.id },
                                        modifier = Modifier.testTag("medicine_card_${med.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(spacing.xs)) }
        }
    }

    val activeMedicine = selectedMedicineId?.let { PhaseP2DemoDataSource.findMedicineById(it) }
    if (activeMedicine != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedMedicineId = null },
            sheetState = sheetState,
            containerColor = PharmaTheme.extendedColors.cardSurface
        ) {
            MedicineDetailSheetContent(
                medicine = activeMedicine,
                onSelectAlternative = { altId -> selectedMedicineId = altId },
                onClose = { selectedMedicineId = null }
            )
        }
    }
}

@Composable
private fun MedicineShowcaseCard(
    medicine: DemoMedicineItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = PharmaTheme.extendedColors.cardSurface,
        border = BorderStroke(1.dp, PharmaTheme.extendedColors.divider),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MedicinePackageBadge(
                formVisual = medicine.formVisual,
                accentTone = medicine.accentTone,
                size = 56.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = medicine.tradeName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${medicine.genericName} • ${medicine.strength}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge(
                        label = medicine.category.labelAr,
                        tone = BadgeTone.NEUTRAL
                    )
                    if (medicine.requiresPrescription) {
                        StatusBadge(label = "بوصفة", tone = BadgeTone.WARNING)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = ShowcaseDemoCalculators.formatIqd(medicine.priceIqd),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = medicine.unitSpec.packName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MedicineDetailSheetContent(
    medicine: DemoMedicineItem,
    onSelectAlternative: (String) -> Unit,
    onClose: () -> Unit
) {
    var packsCount by rememberSaveable(medicine.id) { mutableIntStateOf(1) }
    val (midCount, baseCount) = ShowcaseDemoCalculators.convertPacks(medicine.unitSpec, packsCount)
    val alternatives = medicine.alternativeIds.mapNotNull { PhaseP2DemoDataSource.findMedicineById(it) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .testTag("medicine_detail_sheet"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MedicinePackageBadge(
                formVisual = medicine.formVisual,
                accentTone = medicine.accentTone,
                size = 64.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = medicine.tradeName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${medicine.genericName} • ${medicine.strength} • ${medicine.formLabelAr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = medicine.manufacturer,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("medicine_detail_close")) {
                Icon(imageVector = Icons.Filled.Close, contentDescription = "إغلاق")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusBadge(label = "سعر تجريبي: ${ShowcaseDemoCalculators.formatIqd(medicine.priceIqd)}", tone = BadgeTone.SUCCESS)
            StatusBadge(label = "متوفر (تجريبي): ${medicine.demoStockPacks} ${medicine.unitSpec.packName}", tone = BadgeTone.NEUTRAL)
        }

        Text(
            text = "${medicine.usageSummary}\nالتخزين: ${medicine.storageNote}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider(color = PharmaTheme.extendedColors.divider)

        // Interactive Unit Conversion Visualizer
        PharmaCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = PharmaTheme.extendedColors.subtleSurface
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "تحويل الوحدات والتعبئة (توضيحي)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (packsCount > 1) packsCount -= 1 },
                        modifier = Modifier.testTag("unit_converter_minus")
                    ) {
                        Icon(imageVector = Icons.Filled.Remove, contentDescription = "إنقاص")
                    }
                    Text(
                        text = "$packsCount",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = { if (packsCount < 20) packsCount += 1 },
                        modifier = Modifier.testTag("unit_converter_plus")
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = "زيادة")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitBucketBox(
                    value = "$packsCount",
                    label = medicine.unitSpec.packName,
                    modifier = Modifier.weight(1f)
                )
                UnitBucketBox(
                    value = "$midCount",
                    label = medicine.unitSpec.midUnitName,
                    modifier = Modifier.weight(1f)
                )
                UnitBucketBox(
                    value = "$baseCount",
                    label = medicine.unitSpec.baseUnitName,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("unit_converter_base_value")
                )
            }
        }

        if (alternatives.isNotEmpty()) {
            Text(
                text = "بدائل توضيحية قابلة للمعاينة",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                alternatives.forEach { alt ->
                    Surface(
                        onClick = { onSelectAlternative(alt.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = PharmaTheme.extendedColors.successContainer.copy(alpha = 0.7f),
                        modifier = Modifier.testTag("medicine_alt_${alt.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = alt.tradeName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = ShowcaseDemoCalculators.formatIqd(alt.priceIqd),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitBucketBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = PharmaTheme.extendedColors.cardSurface,
        border = BorderStroke(1.dp, PharmaTheme.extendedColors.divider)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
