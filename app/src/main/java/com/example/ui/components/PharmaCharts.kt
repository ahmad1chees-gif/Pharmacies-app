package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.engine.SimDailySalesPoint
import java.util.Locale

/**
 * Formats Iraqi Dinar amounts cleanly for tight chart axes without misleading integer truncation.
 * Examples: 12,800 -> "12.8 ألف", 20,000 -> "20 ألف", 1,250,000 -> "1.25 مليون", 850 -> "850".
 */
fun formatCompactIqd(amountIqd: Int): String {
    val absVal = kotlin.math.abs(amountIqd.toLong())
    val sign = if (amountIqd < 0) "-" else ""
    return when {
        absVal >= 1_000_000L -> {
            val scaled = absVal / 1_000_000.0
            val formatted = if (absVal % 1_000_000L == 0L) {
                (absVal / 1_000_000L).toString()
            } else {
                String.format(Locale.US, "%.2f", scaled).trimEnd('0').trimEnd('.')
            }
            "$sign$formatted مليون"
        }
        absVal >= 1_000L -> {
            val scaled = absVal / 1_000.0
            val formatted = if (absVal % 1_000L == 0L) {
                (absVal / 1_000L).toString()
            } else {
                String.format(Locale.US, "%.1f", scaled).trimEnd('0').trimEnd('.')
            }
            "$sign$formatted ألف"
        }
        else -> "$sign$absVal"
    }
}

/**
 * Shared pure-Compose Canvas bar chart used across Dashboard & Analytics.
 * Dynamically measures the Y-axis column width so X-axis labels remain accurately aligned
 * regardless of font scale, RTL direction, or IQD magnitude.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PharmaBarTrendChart(
    points: List<SimDailySalesPoint>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 152.dp,
    showBarValues: Boolean = true,
    showChartSurface: Boolean = true,
    baselineLegend: String = "أيام مرجعية سابقة",
    liveLegend: String = "اليوم الحي"
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (points.isEmpty()) {
            Text(
                text = "لا توجد نقاط بيع كافية لعرض المنحنى.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
            return
        }

        val maxVal = points.maxOf { it.netSalesIqd }.coerceAtLeast(1)
        val midVal = (maxVal + 1) / 2
        val baselineColor = extended.chartBaseline
        val liveColor = extended.chartLive
        val gridColor = extended.divider
        val axisGap = 8.dp
        val canvasHorizontalPadding = if (showChartSurface) 10.dp else 0.dp
        var yAxisWidthPx by remember { mutableIntStateOf(0) }
        val measuredAxisOffset = with(density) { yAxisWidthPx.toDp() } + axisGap + canvasHorizontalPadding

        // Wrapping legend so Arabic labels never clip on 360dp phones
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TrendLegendDot(color = baselineColor, label = baselineLegend)
            TrendLegendDot(color = liveColor, label = liveLegend)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(axisGap),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .height(chartHeight)
                    .padding(vertical = if (showChartSurface) 10.dp else 2.dp)
                    .onSizeChanged { yAxisWidthPx = it.width },
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(formatCompactIqd(maxVal), style = PharmaNumericStyles.badge, color = extended.textTertiary, maxLines = 1)
                Text(formatCompactIqd(midVal), style = PharmaNumericStyles.badge, color = extended.textTertiary, maxLines = 1)
                Text("0", style = PharmaNumericStyles.badge, color = extended.textTertiary, maxLines = 1)
            }

            val canvasSurfaceMod = if (showChartSurface) {
                Modifier
                    .background(extended.subtleSurface.copy(alpha = 0.45f), PharmaTheme.shapes.small)
                    .padding(horizontal = canvasHorizontalPadding, vertical = 10.dp)
            } else {
                Modifier
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(chartHeight)
                    .then(canvasSurfaceMod)
            ) {
                val w = size.width
                val h = size.height
                val bottomY = h - 1.dp.toPx()
                val usableH = (bottomY - 4.dp.toPx()).coerceAtLeast(1f)

                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = bottomY - usableH * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val count = points.size.coerceAtLeast(1)
                val slotW = w / count.toFloat()
                val barW = (slotW * 0.56f).coerceAtMost(40.dp.toPx()).coerceAtLeast(8f)
                points.forEachIndexed { idx, pt ->
                    val ratio = (pt.netSalesIqd.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val barH = (usableH * ratio).coerceAtLeast(if (pt.netSalesIqd > 0) 6.dp.toPx() else 2.dp.toPx())
                    val x = idx * slotW + (slotW - barW) / 2f
                    val y = bottomY - barH
                    drawRoundRect(
                        color = if (pt.isLiveToday) liveColor else baselineColor,
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
            }
        }

        // Dynamically aligned X-axis labels matching the measured Y-axis width
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = measuredAxisOffset, end = canvasHorizontalPadding),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    if (showBarValues) {
                        Text(
                            text = formatCompactIqd(pt.netSalesIqd),
                            style = PharmaNumericStyles.badge,
                            fontWeight = if (pt.isLiveToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (pt.isLiveToday) liveColor else scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (pt.isLiveToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (pt.isLiveToday) scheme.onSurface else scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
