package com.example.ui.modules.medicines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimMedicine
import com.example.simulation.model.SimMedicineCategory
import com.example.simulation.model.SimUnitSpec
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaBarSegment
import com.example.ui.components.PharmaEmoji
import com.example.ui.components.PharmaEmojiGlyph
import com.example.ui.components.PharmaResponsiveKpiGrid
import com.example.ui.components.PharmaStackedSegmentBar
import com.example.ui.modules.inventory.BatchExpiryBadge
import com.example.ui.modules.inventory.BucketLegendDot
import com.example.ui.modules.inventory.batchStatusTone

/**
 * Returns a consistent emoji for each medicine category.
 * Always rendered alongside the Arabic category label.
 */
fun categoryEmoji(category: SimMedicineCategory): String = PharmaEmoji.forMedicineCategory(category)

/**
 * Status pill that always pairs vector icon + color + text label (never color alone).
 */
@Composable
fun MedicineIconStatusPill(
    label: String,
    icon: ImageVector,
    tone: BusinessStatusTone,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val (bg, fg, borderColor) = when (tone) {
        BusinessStatusTone.SUCCESS -> Triple(extended.successContainer, extended.onSuccessContainer, extended.success)
        BusinessStatusTone.WARNING -> Triple(extended.warningContainer, extended.onWarningContainer, extended.warning)
        BusinessStatusTone.CRITICAL -> Triple(extended.criticalContainer, extended.onCriticalContainer, extended.critical)
        BusinessStatusTone.INFO -> Triple(extended.infoContainer, extended.onInfoContainer, extended.info)
        BusinessStatusTone.NEUTRAL -> Triple(extended.subtleSurface, scheme.onSurfaceVariant, extended.divider)
    }
    Surface(
        modifier = modifier,
        shape = PharmaTheme.shapes.extraSmall,
        color = bg,
        contentColor = fg,
        border = BorderStroke(
            width = 0.5.dp,
            color = borderColor.copy(alpha = if (tone == BusinessStatusTone.NEUTRAL) 0.9f else 0.25f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = PharmaNumericStyles.badge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact Rx / OTC pill pairing icon, color, and explicit Arabic label.
 */
@Composable
fun MedicineRxStatusChip(
    requiresPrescription: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val label = when {
        requiresPrescription && compact -> "Rx"
        requiresPrescription -> "يتطلب وصفة Rx"
        compact -> "OTC"
        else -> "صرف حر OTC"
    }
    val icon = if (requiresPrescription) Icons.Outlined.Description else Icons.Outlined.HealthAndSafety
    val tone = if (requiresPrescription) BusinessStatusTone.WARNING else BusinessStatusTone.SUCCESS
    MedicineIconStatusPill(label = label, icon = icon, tone = tone, modifier = modifier)
}

/**
 * Compact live stock health badge combining icon + semantic tone + label.
 */
@Composable
fun MedicineStockBadge(
    sellablePacks: Int,
    reorderLevelPacks: Int,
    modifier: Modifier = Modifier,
    suffix: String = "علبة"
) {
    val (label, icon, tone) = when {
        sellablePacks <= 0 -> Triple("نفذ (0)", Icons.Outlined.ErrorOutline, BusinessStatusTone.CRITICAL)
        sellablePacks <= reorderLevelPacks -> Triple("منخفض • $sellablePacks", Icons.Outlined.WarningAmber, BusinessStatusTone.WARNING)
        else -> Triple("$sellablePacks $suffix", Icons.Outlined.CheckCircle, BusinessStatusTone.SUCCESS)
    }
    MedicineIconStatusPill(label = label, icon = icon, tone = tone, modifier = modifier)
}

/**
 * Live catalog KPI strip with a sleek stacked stock-health distribution bar.
 * Uses 4 columns on Medium & Expanded widths so Master-Detail panels stay above the fold on 1024x768 tablets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicinesKpiOverview(
    totalSkus: Int,
    totalSellablePacks: Int,
    rxCount: Int,
    healthySkuCount: Int,
    lowSkuCount: Int,
    outSkuCount: Int,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val needsReorderCount = lowSkuCount + outSkuCount
    val totalSafe = totalSkus.coerceAtLeast(1)

    val segments = remember(healthySkuCount, lowSkuCount, outSkuCount, scheme, extended) {
        listOf(
            PharmaBarSegment(healthySkuCount.toLong(), scheme.primary, "صحي"),
            PharmaBarSegment(lowSkuCount.toLong(), extended.warning, "منخفض"),
            PharmaBarSegment(outSkuCount.toLong(), extended.critical, "نفذ")
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("med_overview_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PharmaResponsiveKpiGrid(
            compactColumns = 2,
            mediumColumns = 4,
            expandedColumns = 4,
            items = listOf(
                { m ->
                    KpiStripCell(
                        label = "إجمالي الأصناف",
                        value = totalSkus.toString(),
                        supportingText = "في الدليل الحي",
                        accentColor = scheme.primary,
                        icon = Icons.Outlined.Medication,
                        modifier = m
                    )
                },
                { m ->
                    KpiStripCell(
                        label = "الرصيد الصالح للبيع",
                        value = "$totalSellablePacks علبة",
                        supportingText = "محسوب من الدفعات",
                        accentColor = scheme.secondary,
                        icon = Icons.Outlined.Inventory2,
                        modifier = m
                    )
                },
                { m ->
                    KpiStripCell(
                        label = "أصناف بوصفة Rx",
                        value = rxCount.toString(),
                        supportingText = "مراقبة الصرف",
                        accentColor = extended.warning,
                        icon = Icons.Outlined.Description,
                        modifier = m
                    )
                },
                { m ->
                    KpiStripCell(
                        label = "تحت حد إعادة الطلب",
                        value = needsReorderCount.toString(),
                        supportingText = if (outSkuCount > 0) "منها $outSkuCount نافد" else "تتطلب متابعة",
                        accentColor = if (needsReorderCount > 0) extended.critical else scheme.primary,
                        icon = Icons.Outlined.WarningAmber,
                        modifier = m
                    )
                }
            )
        )

        Surface(
            shape = PharmaTheme.shapes.small,
            color = extended.cardSurface,
            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
            tonalElevation = PharmaTheme.elevation.flat,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PharmaStackedSegmentBar(
                    segments = segments,
                    height = 6.dp,
                    modifier = Modifier.testTag("med_stock_health_bar")
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    BucketLegendDot("توفر صحي", scheme.primary, (healthySkuCount * 100L / totalSafe).toInt())
                    BucketLegendDot("منخفض", extended.warning, (lowSkuCount * 100L / totalSafe).toInt())
                    BucketLegendDot("نفذ", extended.critical, (outSkuCount * 100L / totalSafe).toInt())
                    Text(
                        text = "• صحة التوفر: $healthySkuCount / $totalSkus صنف",
                        style = PharmaNumericStyles.badge,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Three-tier visual packaging ladder derived strictly from [SimUnitSpec].
 */
@Composable
fun MedicineUnitHierarchyCard(
    unitSpec: SimUnitSpec,
    modifier: Modifier = Modifier,
    packSalePriceIqd: Int? = null
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("med_unit_hierarchy_card"),
        shape = PharmaTheme.shapes.small,
        color = extended.subtleSurface.copy(alpha = 0.65f),
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Straighten,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "هرم التعبئة والوحدات",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                UnitTierTile(
                    quantity = "1",
                    unitName = unitSpec.packName,
                    subtitle = "كبرى",
                    accentColor = scheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                UnitTierTile(
                    quantity = unitSpec.midPerPack.toString(),
                    unitName = unitSpec.midUnitName,
                    subtitle = "وسطى",
                    accentColor = scheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                UnitTierTile(
                    quantity = unitSpec.basePerPack.toString(),
                    unitName = unitSpec.baseUnitName,
                    subtitle = "صغرى",
                    accentColor = extended.info,
                    modifier = Modifier.weight(1f)
                )
            }

            if (packSalePriceIqd != null && packSalePriceIqd > 0) {
                val midPrice = if (unitSpec.midPerPack > 0) packSalePriceIqd / unitSpec.midPerPack else packSalePriceIqd
                val basePrice = if (unitSpec.basePerPack > 0) packSalePriceIqd / unitSpec.basePerPack else packSalePriceIqd
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.infoContainer.copy(alpha = 0.35f),
                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.info.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("med_unit_price_breakdown")
                ) {
                    Text(
                        text = "معاينة السعر التقريبي: ${unitSpec.midUnitName} ≈ ${com.example.simulation.calc.SimulationCalculators.formatIqd(midPrice)} • ${unitSpec.baseUnitName} ≈ ${com.example.simulation.calc.SimulationCalculators.formatIqd(basePrice)} (البيع بالمحاكاة يتم بالعلبة الكاملة فقط)",
                        style = PharmaNumericStyles.badge,
                        color = extended.onInfoContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UnitTierTile(
    quantity: String,
    unitName: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    Surface(
        modifier = modifier,
        shape = PharmaTheme.shapes.extraSmall,
        color = extended.cardSurface,
        border = BorderStroke(0.5.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = quantity,
                style = PharmaNumericStyles.tableAmount,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = unitName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = PharmaNumericStyles.badge,
                color = extended.textTertiary,
                maxLines = 1
            )
        }
    }
}

/**
 * Compact linked batch card reusing [BatchExpiryBadge] and [batchStatusTone] from Inventory module.
 */
@Composable
fun MedicineLinkedBatchCard(
    batch: SimBatch,
    isFefoNext: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val tone = batchStatusTone(batch.status)
    val accent = when (tone) {
        BusinessStatusTone.SUCCESS -> extended.success
        BusinessStatusTone.WARNING -> extended.warning
        else -> extended.critical
    }
    val statusIcon = when (batch.status) {
        SimBatchStatus.AVAILABLE -> Icons.Outlined.CheckCircle
        SimBatchStatus.NEAR_EXPIRY -> Icons.Outlined.WarningAmber
        else -> Icons.Outlined.ErrorOutline
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PharmaTheme.shapes.small,
        color = if (isFefoNext) extended.successContainer.copy(alpha = 0.35f) else extended.cardSurface,
        border = BorderStroke(
            width = PharmaTheme.elevation.hairlineWidth,
            color = if (isFefoNext) extended.success.copy(alpha = 0.3f) else extended.divider
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .heightIn(min = 52.dp)
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = batch.batchNumber,
                            style = PharmaNumericStyles.tableAmount,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isFefoNext) {
                            MedicineIconStatusPill(
                                label = "أولوية FEFO",
                                icon = Icons.Outlined.CheckCircle,
                                tone = BusinessStatusTone.SUCCESS
                            )
                        }
                    }
                    BatchExpiryBadge(daysToExpiry = batch.daysToExpiry)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "انتهاء ${batch.expiryDateLabel} • متاح ${batch.availableQty} • محجوز ${batch.reservedQty} • معزول ${batch.isolatedQty}",
                        style = PharmaNumericStyles.tableCell,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    MedicineIconStatusPill(
                        label = batch.status.labelAr,
                        icon = statusIcon,
                        tone = tone
                    )
                }
            }
        }
    }
}

/**
 * Interactive alternative medicine card displaying category icon, live price, Rx pill, and stock badge.
 */
@Composable
fun MedicineAlternativeCard(
    alt: SimMedicine,
    altStock: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    Surface(
        shape = PharmaTheme.shapes.small,
        color = extended.subtleSurface.copy(alpha = 0.7f),
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(PharmaTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag("med_alt_${alt.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(scheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                PharmaEmojiGlyph(
                    emoji = categoryEmoji(alt.category),
                    size = PharmaEmoji.Size.Inline,
                    contentDescription = alt.category.labelAr
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${alt.tradeName} (${alt.strength})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = SimulationCalculators.formatIqd(alt.salePriceIqd),
                        style = PharmaNumericStyles.tableCell,
                        color = scheme.onSurfaceVariant
                    )
                    MedicineRxStatusChip(requiresPrescription = alt.requiresPrescription, compact = true)
                }
            }
            MedicineStockBadge(
                sellablePacks = altStock,
                reorderLevelPacks = alt.reorderLevelPacks,
                suffix = "متاح"
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "عرض تفاصيل البديل",
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
