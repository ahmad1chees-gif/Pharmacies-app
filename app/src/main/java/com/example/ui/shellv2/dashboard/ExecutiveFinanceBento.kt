package com.example.ui.shellv2.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimDailySalesPoint
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaBarSegment
import com.example.ui.components.PharmaStackedSegmentBar

/**
 * Interactive 7-day sales performance & cash collection breakdown card.
 * Allows tapping any day bar to inspect its exact IQD figure.
 */
@Composable
fun ExecutiveSalesAndCollectionCard(
    snapshot: ExecutiveDashboardSnapshot,
    onOpenAnalytics: () -> Unit,
    onOpenFinance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val series = snapshot.analytics.dailySeries
    var selectedIdx by rememberSaveable(series.size) {
        mutableIntStateOf((series.size - 1).coerceAtLeast(0))
    }
    val selectedPoint = series.getOrNull(selectedIdx)

    Surface(
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_sales_trend_chart")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(PharmaTheme.shapes.small)
                            .background(extended.successContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "الأداء اليومي والتحصيل",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "اضغط على أي يوم لعرض صافي المبيعات",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                TextButton(
                    onClick = onOpenAnalytics,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("التحليلات")
                }
            }

            // Selected day readout strip
            if (selectedPoint != null) {
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = if (selectedPoint.isLiveToday) extended.successContainer else extended.subtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (selectedPoint.isLiveToday) scheme.primary else extended.chartBaseline)
                            )
                            Text(
                                text = if (selectedPoint.isLiveToday) "${selectedPoint.label} (حي من العمليات)" else "${selectedPoint.label} (مرجع تاريخي)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedPoint.isLiveToday) extended.onSuccessContainer else scheme.onSurface
                            )
                        }
                        Text(
                            text = SimulationCalculators.formatIqd(selectedPoint.netSalesIqd),
                            style = PharmaNumericStyles.tableAmount,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedPoint.isLiveToday) scheme.primary else scheme.onSurface
                        )
                    }
                }
            }

            // Interactive Bar Trend Visualization
            InteractiveSalesBarRow(
                series = series,
                selectedIdx = selectedIdx,
                onSelectIndex = { selectedIdx = it }
            )

            HorizontalDivider(color = extended.divider)

            // Collection composition bar (Cash / Card / Customer Credit)
            val fin = snapshot.finance
            val collectionSegments = remember(fin, extended, scheme) {
                listOf(
                    PharmaBarSegment(fin.cashSalesNetIqd.toLong().coerceAtLeast(0), scheme.primary, "نقد"),
                    PharmaBarSegment(fin.cardSalesNetIqd.toLong().coerceAtLeast(0), extended.info, "بطاقة"),
                    PharmaBarSegment(fin.customerReceivablesIqd.toLong().coerceAtLeast(0), extended.warning, "ذمم عملاء")
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dash_finance_composition_bar"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "توزيع التحصيل والربحية",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    TextButton(
                        onClick = onOpenFinance,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("المالية")
                    }
                }
                PharmaStackedSegmentBar(segments = collectionSegments, height = 8.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniMetricBlock(
                        label = "صافي المبيعات",
                        value = SimulationCalculators.formatIqd(fin.netSalesIqd),
                        dotColor = scheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MiniMetricBlock(
                        label = "مجمل الربح التقديري",
                        value = SimulationCalculators.formatIqd(fin.estimatedGrossProfitIqd),
                        dotColor = extended.success,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniMetricBlock(
                        label = "نقد: ${SimulationCalculators.formatIqd(fin.cashSalesNetIqd)}",
                        value = "بطاقة: ${SimulationCalculators.formatIqd(fin.cardSalesNetIqd)}",
                        dotColor = extended.info,
                        modifier = Modifier.weight(1f)
                    )
                    MiniMetricBlock(
                        label = "مصروفات افتراضية للعرض",
                        value = SimulationCalculators.formatIqd(snapshot.demoExpensesTotalIqd),
                        dotColor = extended.warning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractiveSalesBarRow(
    series: List<SimDailySalesPoint>,
    selectedIdx: Int,
    onSelectIndex: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val maxVal = remember(series) { (series.maxOfOrNull { it.netSalesIqd } ?: 1).coerceAtLeast(1) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        series.forEachIndexed { idx, point ->
            val fraction = (point.netSalesIqd.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
            val isSelected = idx == selectedIdx
            val barBrush = when {
                point.isLiveToday -> Brush.verticalGradient(listOf(extended.chartLiveTop, extended.chartLive))
                isSelected -> Brush.verticalGradient(listOf(scheme.primary.copy(alpha = 0.85f), scheme.primary))
                else -> Brush.verticalGradient(listOf(extended.chartBaselineTop.copy(alpha = 0.7f), extended.chartBaseline.copy(alpha = 0.65f)))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(PharmaTheme.shapes.small)
                    .clickable { onSelectIndex(idx) }
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (isSelected) 0.78f else 0.62f)
                            .height((82f * fraction).dp)
                            .clip(PharmaTheme.shapes.extraSmall)
                            .background(barBrush)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (point.isLiveToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (point.isLiveToday || isSelected) scheme.primary else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Dedicated Supplier Obligations executive card.
 *
 * Enforces the approved accounting separation rule:
 * Actual CASH payments to suppliers and non-cash RETURN CREDITS are NEVER summed
 * into a single ambiguous "paid" figure.
 */
@Composable
fun ExecutiveSupplierObligationsCard(
    snapshot: ExecutiveDashboardSnapshot,
    onOpenPurchasing: () -> Unit,
    onOpenFinance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val sup = snapshot.supplierObligations

    Surface(
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dash_kpi_payables")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(PharmaTheme.shapes.small)
                            .background(if (sup.outstandingPayablesIqd > 0) extended.criticalContainer else extended.successContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = if (sup.outstandingPayablesIqd > 0) scheme.error else scheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "التزامات الموردين والمذاخر",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "فصل صريح بين النقد المدفوع وإشعارات الدائن",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                BusinessStatusChip(
                    label = "${snapshot.supplierCount} موردين",
                    tone = BusinessStatusTone.NEUTRAL
                )
            }

            // Headline outstanding payables
            Surface(
                shape = PharmaTheme.shapes.small,
                color = if (sup.outstandingPayablesIqd > 0) extended.criticalContainer.copy(alpha = 0.6f) else extended.successContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "الذمم المفتوحة المستحقة",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sup.outstandingPayablesIqd > 0) extended.onCriticalContainer else extended.onSuccessContainer
                        )
                        Text(
                            text = SimulationCalculators.formatIqd(sup.outstandingPayablesIqd),
                            style = PharmaNumericStyles.kpiValue,
                            color = if (sup.outstandingPayablesIqd > 0) scheme.error else scheme.primary,
                            maxLines = 1
                        )
                    }
                    BusinessStatusChip(
                        label = if (sup.suppliersWithPayablesCount > 0) "${sup.suppliersWithPayablesCount} بذمة مفتوحة" else "مسدد بالكامل",
                        tone = if (sup.suppliersWithPayablesCount > 0) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS
                    )
                }
            }

            // Explicit Cash vs Return Credits 2-column separation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountingBucketBox(
                    title = "مدفوع نقدي فعلي",
                    subtitle = "تدفّق نقدي صادر",
                    value = SimulationCalculators.formatIqd(sup.cashPaidTotalIqd),
                    accent = scheme.primary,
                    bgColor = extended.successContainer.copy(alpha = 0.45f),
                    icon = Icons.Outlined.Payments,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exec_dash_supplier_cash_paid")
                )
                AccountingBucketBox(
                    title = "إشعارات دائن",
                    subtitle = "مرتجعات (غير نقدي)",
                    value = SimulationCalculators.formatIqd(sup.returnCreditsTotalIqd),
                    accent = extended.info,
                    bgColor = extended.infoContainer.copy(alpha = 0.55f),
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exec_dash_supplier_return_credits")
                )
            }

            // Coverage bar against invoiced totals
            val supSegments = remember(sup, scheme, extended) {
                listOf(
                    PharmaBarSegment(sup.cashPaidTotalIqd.toLong().coerceAtLeast(0), scheme.primary, "مدفوع نقداً"),
                    PharmaBarSegment(sup.returnCreditsTotalIqd.toLong().coerceAtLeast(0), extended.info, "إشعارات دائن"),
                    PharmaBarSegment(sup.outstandingPayablesIqd.toLong().coerceAtLeast(0), extended.critical.copy(alpha = 0.7f), "متبقي")
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "إجمالي الفواتير المسجلة",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                    Text(
                        text = SimulationCalculators.formatIqd(sup.invoicedTotalIqd),
                        style = PharmaNumericStyles.tableAmount,
                        color = scheme.onSurface
                    )
                }
                PharmaStackedSegmentBar(segments = supSegments, height = 7.dp)
            }

            if (sup.creditBalanceWithSuppliersIqd > 0) {
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.infoContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "رصيد دائن لصالح الصيدلية لدى الموردين: ${SimulationCalculators.formatIqd(sup.creditBalanceWithSuppliersIqd)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = extended.onInfoContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onOpenPurchasing,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("إدارة الموردين")
                }
                TextButton(
                    onClick = onOpenFinance,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("كشف الذمم")
                }
            }
        }
    }
}

@Composable
private fun AccountingBucketBox(
    title: String,
    subtitle: String,
    value: String,
    accent: Color,
    bgColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = PharmaTheme.shapes.small,
        color = bgColor,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, accent.copy(alpha = 0.22f)),
        modifier = modifier.semantics(mergeDescendants = true) {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = PharmaNumericStyles.tableAmount,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniMetricBlock(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = PharmaTheme.shapes.small,
        color = extended.subtleSurface.copy(alpha = 0.72f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = PharmaNumericStyles.tableAmount,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
