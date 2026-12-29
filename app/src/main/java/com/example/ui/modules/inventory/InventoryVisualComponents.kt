package com.example.ui.modules.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimStockBuckets
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimBatchStatus
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaBarSegment
import com.example.ui.components.PharmaResponsiveKpiGrid
import com.example.ui.components.PharmaStackedSegmentBar

/**
 * Shared semantic tone helper for [SimBatchStatus].
 */
fun batchStatusTone(status: SimBatchStatus): BusinessStatusTone = when (status) {
    SimBatchStatus.AVAILABLE -> BusinessStatusTone.SUCCESS
    SimBatchStatus.NEAR_EXPIRY -> BusinessStatusTone.WARNING
    else -> BusinessStatusTone.CRITICAL
}

/**
 * Pharmacy-wide 4-bucket overview combining animated [PharmaStackedSegmentBar]
 * with responsive icon-equipped [KpiStripCell] cards.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InventoryBucketOverviewCard(
    buckets: SimStockBuckets,
    valuationIqd: Int,
    nearExpiryCount: Int,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val totalSafe = buckets.total.coerceAtLeast(1)
    val segments = remember(buckets, scheme, extended) {
        listOf(
            PharmaBarSegment(buckets.available.toLong(), scheme.primary, "متاح"),
            PharmaBarSegment(buckets.reserved.toLong(), extended.info, "محجوز"),
            PharmaBarSegment(buckets.isolated.toLong(), extended.warning, "معزول"),
            PharmaBarSegment(buckets.damaged.toLong(), extended.critical, "تالف")
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("inv_bucket_overview_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PharmaResponsiveKpiGrid(
            compactColumns = 2,
            mediumColumns = 4,
            expandedColumns = 4,
            items = listOf(
                { m ->
                    KpiStripCell(
                        label = "متاح سليم",
                        value = buckets.available.toString(),
                        supportingText = "القيمة ${SimulationCalculators.formatIqd(valuationIqd)}",
                        accentColor = scheme.primary,
                        icon = Icons.Outlined.Inventory2,
                        modifier = m
                    )
                },
                { m ->
                    KpiStripCell(
                        label = "محجوز",
                        value = buckets.reserved.toString(),
                        supportingText = "مستبعد من الحر",
                        accentColor = extended.info,
                        icon = Icons.Outlined.Lock,
                        modifier = m
                    )
                },
                { m ->
                    KpiStripCell(
                        label = "معزول / محجور جودة",
                        value = buckets.isolated.toString(),
                        supportingText = "ممنوع بيعه",
                        accentColor = extended.warning,
                        icon = Icons.Outlined.WarningAmber,
                        modifier = m
                    )
                },
                { m ->
                    KpiStripCell(
                        label = "تالف / قرب انتهاء",
                        value = "${buckets.damaged} / $nearExpiryCount",
                        supportingText = "تالف • دفعات ≤90ي",
                        accentColor = extended.critical,
                        icon = Icons.Outlined.Block,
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
                    modifier = Modifier.testTag("inv_buckets_distribution_bar")
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    BucketLegendDot("متاح سليم", scheme.primary, (buckets.available * 100L / totalSafe).toInt())
                    BucketLegendDot("محجوز", extended.info, (buckets.reserved * 100L / totalSafe).toInt())
                    BucketLegendDot("معزول جودة", extended.warning, (buckets.isolated * 100L / totalSafe).toInt())
                    BucketLegendDot("تالف", extended.critical, (buckets.damaged * 100L / totalSafe).toInt())
                    Text(
                        text = "• الإجمالي: ${buckets.total} علبة",
                        style = PharmaNumericStyles.badge,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun BucketLegendDot(label: String, color: Color, percent: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label ($percent%)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Compact semantic expiry urgency badge driven strictly by [daysToExpiry].
 */
@Composable
fun BatchExpiryBadge(
    daysToExpiry: Int,
    modifier: Modifier = Modifier
) {
    val (label, tone) = when {
        daysToExpiry <= 0 -> "منتهي" to BusinessStatusTone.CRITICAL
        daysToExpiry <= 30 -> "$daysToExpiry ي • عاجل" to BusinessStatusTone.CRITICAL
        daysToExpiry <= 90 -> "$daysToExpiry ي • قريب" to BusinessStatusTone.WARNING
        else -> "$daysToExpiry ي" to BusinessStatusTone.SUCCESS
    }
    BusinessStatusChip(label = label, tone = tone, modifier = modifier)
}

/**
 * Crisp visual stacked bar for a single batch's 4 buckets inside the detail pane.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchFourBucketDistribution(
    batch: SimBatch,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val totalSafe = batch.totalQty.coerceAtLeast(1)
    val segments = remember(batch, scheme, extended) {
        listOf(
            PharmaBarSegment(batch.availableQty.toLong(), scheme.primary, "متاح"),
            PharmaBarSegment(batch.reservedQty.toLong(), extended.info, "محجوز"),
            PharmaBarSegment(batch.isolatedQty.toLong(), extended.warning, "معزول"),
            PharmaBarSegment(batch.damagedQty.toLong(), extended.critical, "تالف")
        )
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PharmaStackedSegmentBar(
            segments = segments,
            height = 10.dp,
            modifier = Modifier.testTag("inv_batch_detail_bar")
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BucketLegendDot("متاح", scheme.primary, (batch.availableQty * 100L / totalSafe).toInt())
            BucketLegendDot("محجوز", extended.info, (batch.reservedQty * 100L / totalSafe).toInt())
            BucketLegendDot("معزول", extended.warning, (batch.isolatedQty * 100L / totalSafe).toInt())
            BucketLegendDot("تالف", extended.critical, (batch.damagedQty * 100L / totalSafe).toInt())
        }
    }
}

/**
 * Ranked FEFO allocation step card displaying ordinal number, batch, expiry urgency, and cost.
 */
@Composable
fun FefoStepCard(
    order: Int,
    batchNumber: String,
    quantity: Int,
    unitCostIqd: Int,
    daysToExpiry: Int?,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PharmaTheme.shapes.small,
        color = extended.successContainer.copy(alpha = 0.45f),
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.success.copy(alpha = 0.25f))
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
                    .background(extended.success)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = order.toString(),
                        style = PharmaNumericStyles.badge,
                        color = scheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "دفعة $batchNumber",
                        style = PharmaNumericStyles.tableAmount,
                        color = scheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "تكلفة الوحدة: ${SimulationCalculators.formatIqd(unitCostIqd)}",
                            style = PharmaNumericStyles.tableCell,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BusinessStatusChip("صرف $quantity علبة", BusinessStatusTone.SUCCESS)
                    if (daysToExpiry != null) {
                        BatchExpiryBadge(daysToExpiry = daysToExpiry)
                    }
                }
            }
        }
    }
}

/**
 * Striped excluded-batch card clarifying why FEFO skipped a batch.
 */
@Composable
fun FefoExcludedBatchCard(
    batch: SimBatch,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PharmaTheme.shapes.small,
        color = extended.criticalContainer.copy(alpha = 0.32f),
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.critical.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .heightIn(min = 48.dp)
                    .background(extended.critical)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = batch.batchNumber,
                        style = PharmaNumericStyles.tableAmount,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "انتهاء ${batch.expiryDateLabel} • متاح ${batch.availableQty} • معزول ${batch.isolatedQty} • تالف ${batch.damagedQty}",
                        style = PharmaNumericStyles.tableCell,
                        color = scheme.onSurfaceVariant
                    )
                }
                BusinessStatusChip("${batch.status.labelAr} • مستبعدة", BusinessStatusTone.CRITICAL)
            }
        }
    }
}
