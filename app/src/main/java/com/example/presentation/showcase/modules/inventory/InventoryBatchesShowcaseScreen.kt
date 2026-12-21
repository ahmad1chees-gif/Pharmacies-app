package com.example.presentation.showcase.modules.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.core.components.BadgeTone
import com.example.core.components.PharmaCard
import com.example.core.components.SectionHeader
import com.example.core.components.SegmentedShareBar
import com.example.core.components.StatusBadge
import com.example.data.showcase.PhaseP2DemoDataSource
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.BatchStatus
import com.example.domain.model.DemoBatchItem
import com.example.domain.model.DemoShareSlice
import com.example.domain.model.ShowcaseAccentTone
import com.example.domain.showcase.ShowcaseDemoCalculators
import com.example.presentation.showcase.modules.ModuleShowcaseTopHeader
import com.example.presentation.showcase.modules.ModuleTabStrip

@Composable
fun InventoryBatchesShowcaseScreen(
    onMarkVisited: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onMarkVisited("sec_03") }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var batchFilterKey by rememberSaveable { mutableStateOf("all") }
    var fefoRequestQty by rememberSaveable { mutableIntStateOf(18) }

    val allBatches = PhaseP2DemoDataSource.demoBatches
    val filteredBatches = when (batchFilterKey) {
        "available" -> allBatches.filter { it.status == BatchStatus.AVAILABLE }
        "near_expiry" -> allBatches.filter { it.status == BatchStatus.NEAR_EXPIRY }
        "blocked" -> allBatches.filter {
            it.status == BatchStatus.QUARANTINED ||
                it.status == BatchStatus.EXPIRED ||
                it.status == BatchStatus.DAMAGED_ISOLATED
        }
        else -> allBatches
    }

    val totalAvailable = allBatches.sumOf { it.availableQty }
    val totalReserved = allBatches.sumOf { it.reservedQty }
    val totalDamaged = allBatches.sumOf { it.damagedQty }
    val totalIsolated = allBatches.sumOf { it.isolatedDamagedQty }
    val grandTotal = (totalAvailable + totalReserved + totalDamaged + totalIsolated).coerceAtLeast(1)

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
                .testTag("inventory_showcase_list"),
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                ModuleShowcaseTopHeader(
                    sectionNumber = "03",
                    title = "إدارة المخزون والدفعات",
                    subtitle = "جدول دفعات ملوّن حسب الصلاحية، حالات الكمية، ومثال FEFO التوضيحي",
                    demoBadgeText = "مثال توضيحي فقط • ليس محرك مخزون فعلياً",
                    onBack = onBack
                )
            }

            item {
                ModuleTabStrip(
                    tabs = listOf("جدول الدفعات", "حالات الكميات", "سيناريو FEFO"),
                    selectedIndex = selectedTab,
                    onSelectTab = { selectedTab = it },
                    tabTagPrefix = "inventory_tab"
                )
            }

            when (selectedTab) {
                0 -> {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val filters = listOf(
                                "all" to "الكل (${allBatches.size})",
                                "available" to "متاح سليم",
                                "near_expiry" to "قريب الانتهاء",
                                "blocked" to "محجور / منتهي / تالف"
                            )
                            items(filters, key = { it.first }) { (key, label) ->
                                FilterChip(
                                    selected = batchFilterKey == key,
                                    onClick = { batchFilterKey = key },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PharmaTheme.extendedColors.successContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("inventory_filter_$key")
                                )
                            }
                        }
                    }

                    items(filteredBatches, key = { it.id }) { batch ->
                        BatchTableCard(batch = batch)
                    }
                }

                1 -> {
                    item {
                        val availPct = (totalAvailable * 100) / grandTotal
                        val resPct = (totalReserved * 100) / grandTotal
                        val dmgPct = (totalDamaged * 100) / grandTotal
                        val isoPct = (100 - availPct - resPct - dmgPct).coerceAtLeast(0)
                        SegmentedShareBar(
                            title = "توزيع حالات المخزون في الدفعات التجريبية",
                            slices = listOf(
                                DemoShareSlice("متاح للصرف ($totalAvailable)", availPct, ShowcaseAccentTone.PRIMARY),
                                DemoShareSlice("محجوز ($totalReserved)", resPct, ShowcaseAccentTone.INFO),
                                DemoShareSlice("تالف ($totalDamaged)", dmgPct, ShowcaseAccentTone.WARNING),
                                DemoShareSlice("محجور / تالف معزول ($totalIsolated)", isoPct, ShowcaseAccentTone.SECONDARY)
                            )
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                QuantityBucketCard(
                                    title = "متاح",
                                    quantity = "$totalAvailable",
                                    note = "جاهز للصرف (تجريبي)",
                                    tone = BadgeTone.SUCCESS,
                                    modifier = Modifier.weight(1f)
                                )
                                QuantityBucketCard(
                                    title = "محجوز",
                                    quantity = "$totalReserved",
                                    note = "مخصص لطلبات مفتوحة",
                                    tone = BadgeTone.NEUTRAL,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                QuantityBucketCard(
                                    title = "تالف",
                                    quantity = "$totalDamaged",
                                    note = "قيد الفحص والتوثيق",
                                    tone = BadgeTone.WARNING,
                                    modifier = Modifier.weight(1f)
                                )
                                QuantityBucketCard(
                                    title = "معزول / محجور",
                                    quantity = "$totalIsolated",
                                    note = "ممنوع من الصرف والبيع",
                                    tone = BadgeTone.CRITICAL,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    item {
                        PharmaCard(
                            containerColor = PharmaTheme.extendedColors.subtleSurface,
                            borderColor = PharmaTheme.extendedColors.divider
                        ) {
                            Text(
                                text = "لماذا تُفصل الكميات؟",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "فصل الكمية المتاحة عن المحجوزة والمحجورة والتالفة المعزولة يحمي المريض من صرف دفعات غير صالحة ويمنح الصيدلي صورة دقيقة لما يمكن بيعه فعلياً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                2 -> {
                    val medBatches = allBatches.filter { it.medicineId == PhaseP2DemoDataSource.fefoScenarioMedicineId }
                    val (picks, unfulfilled) = ShowcaseDemoCalculators.simulateFefoPick(medBatches, fefoRequestQty)
                    val skippedBatches = medBatches.filterNot { it.isDispenseEligible }

                    item {
                        PharmaCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "سيناريو اختيار الدفعة وفق FEFO",
                                subtitle = "مثال بصري توضيحي فقط — وليس محرك صرف فعلياً",
                                icon = Icons.Filled.Inventory2
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "الصنف التجريبي: باراسيتامول إكسترا (تجريبي) — اختر كمية الطلب التوضيحية:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "الكمية المطلوبة",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { fefoRequestQty = (fefoRequestQty - 6).coerceAtLeast(6) },
                                        modifier = Modifier.testTag("fefo_qty_minus")
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "إنقاص الكمية")
                                    }
                                    Text(
                                        text = "$fefoRequestQty علبة",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("fefo_qty_value")
                                    )
                                    IconButton(
                                        onClick = { fefoRequestQty = (fefoRequestQty + 6).coerceAtMost(72) },
                                        modifier = Modifier.testTag("fefo_qty_plus")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "زيادة الكمية")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "الدفعات المقترحة بالترتيب (الأقرب انتهاءً أولاً)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    items(picks, key = { it.first.id }) { (batch, pickedQty) ->
                        PharmaCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fefo_pick_${batch.batchNumber}"),
                            containerColor = PharmaTheme.extendedColors.successContainer.copy(alpha = 0.45f),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "دفعة ${batch.batchNumber}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "تنتهي في ${batch.expiryDateLabel} (متبقٍ ${batch.daysToExpiry} يوماً)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                StatusBadge(
                                    label = "سحب $pickedQty من ${batch.availableQty}",
                                    tone = BadgeTone.SUCCESS
                                )
                            }
                        }
                    }

                    if (unfulfilled > 0) {
                        item {
                            PharmaCard(
                                containerColor = PharmaTheme.extendedColors.warningContainer.copy(alpha = 0.55f),
                                borderColor = PharmaTheme.extendedColors.warning.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = PharmaTheme.extendedColors.warning)
                                    Text(
                                        text = "متبقٍ غير مغطى في المثال التجريبي: $unfulfilled علبة.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "دفعات مستبعدة تلقائياً من الاقتراح",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    items(skippedBatches, key = { it.id }) { skipped ->
                        PharmaCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = PharmaTheme.extendedColors.criticalContainer.copy(alpha = 0.35f),
                            borderColor = PharmaTheme.extendedColors.critical.copy(alpha = 0.25f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "دفعة ${skipped.batchNumber}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "مستبعدة لأنها ${skipped.status.labelAr} (${skipped.expiryDateLabel})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadge(label = skipped.status.labelAr, tone = BadgeTone.CRITICAL)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(spacing.xs)) }
        }
    }
}

@Composable
private fun BatchTableCard(batch: DemoBatchItem) {
    val (tone, daysText) = when (batch.status) {
        BatchStatus.AVAILABLE -> BadgeTone.SUCCESS to "متبقٍ ${batch.daysToExpiry} يوماً"
        BatchStatus.NEAR_EXPIRY -> BadgeTone.WARNING to "متبقٍ ${batch.daysToExpiry} يوماً"
        BatchStatus.QUARANTINED -> BadgeTone.CRITICAL to "معزولة للمراجعة"
        BatchStatus.EXPIRED -> BadgeTone.CRITICAL to "منتهية منذ ${-batch.daysToExpiry} يوماً"
        BatchStatus.DAMAGED_ISOLATED -> BadgeTone.CRITICAL to "تالف معزول"
    }

    PharmaCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("batch_card_${batch.batchNumber}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${batch.batchNumber} • ${batch.medicineName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "الصلاحية: ${batch.expiryDateLabel} • $daysText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(label = batch.status.labelAr, tone = tone)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiniQtyPill("متاح", batch.availableQty, Modifier.weight(1f))
            MiniQtyPill("محجوز", batch.reservedQty, Modifier.weight(1f))
            MiniQtyPill("تالف", batch.damagedQty, Modifier.weight(1f))
            MiniQtyPill("معزول", batch.isolatedDamagedQty, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MiniQtyPill(label: String, qty: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = PharmaTheme.extendedColors.subtleSurface
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = qty.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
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

@Composable
private fun QuantityBucketCard(
    title: String,
    quantity: String,
    note: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier
) {
    PharmaCard(modifier = modifier) {
        StatusBadge(label = title, tone = tone)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = quantity,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
