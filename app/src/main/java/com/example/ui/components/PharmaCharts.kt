package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimDailySalesPoint
import java.util.Locale
import kotlin.math.abs

/**
 * Formats Iraqi Dinar amounts cleanly for tight chart axes without misleading integer truncation.
 * Examples: 12,800 -> "12.8 ألف", 20,000 -> "20 ألف", 1,250,000 -> "1.25 مليون", 850 -> "850".
 */
fun formatCompactIqd(amountIqd: Int): String {
    val absVal = abs(amountIqd.toLong())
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
 * Pure helper mapping a horizontal pointer offset in a chart plot to a bar index.
 */
fun resolveChartBarIndex(offsetX: Float, plotWidth: Float, barCount: Int): Int? {
    if (plotWidth <= 0f || barCount <= 0) return null
    val raw = ((offsetX / plotWidth) * barCount).toInt()
    return raw.coerceIn(0, barCount - 1)
}

/**
 * Computes the real baseline average strictly from non-live historical points.
 * Returns null if no baseline points exist (zero fabricated comparison values).
 */
fun computeBaselineAverageIqd(points: List<SimDailySalesPoint>): Int? {
    val baseline = points.filter { !it.isLiveToday }
    if (baseline.isEmpty()) return null
    return (baseline.sumOf { it.netSalesIqd.toLong() } / baseline.size).toInt()
}

/**
 * Shared pure-Compose interactive Canvas bar chart used across Dashboard & Analytics.
 * Phase G2 enhancements:
 * - Subtle vertical gradient fills matching the Clinical Depth emerald palette.
 * - One-shot bar grow animation respecting [PharmaTheme.reducedMotion].
 * - Tap & horizontal drag/scrub selection with gentle haptics and elevated Tooltip card.
 * - Explicit LTR plot alignment (with RTL Arabic text/tooltip) so bars, hit slots, and labels always align.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PharmaBarTrendChart(
    points: List<SimDailySalesPoint>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 152.dp,
    showBarValues: Boolean = true,
    showChartSurface: Boolean = true,
    interactive: Boolean = true,
    baselineLegend: String = "أيام مرجعية سابقة",
    liveLegend: String = "اليوم الحي",
    selectedIndexOverride: Int? = null,
    onSelectedIndexChange: ((Int?) -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val reducedMotion = PharmaTheme.reducedMotion
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    var internalSelectedIndex by remember(points.size) { mutableStateOf<Int?>(null) }
    val activeIndex = (selectedIndexOverride ?: internalSelectedIndex)?.takeIf { it in points.indices }

    val updateSelection: (Int?, Boolean) -> Unit = { nextIdx, triggerHaptic ->
        val changed = nextIdx != activeIndex
        if (triggerHaptic && changed && nextIdx != null && !reducedMotion) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        if (selectedIndexOverride == null) {
            internalSelectedIndex = nextIdx
        }
        onSelectedIndexChange?.invoke(nextIdx)
    }

    val revealProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion, points.isNotEmpty()) {
        if (reducedMotion) {
            revealProgress.snapTo(1f)
        } else if (revealProgress.value < 1f) {
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = PharmaMotion.DATA_REVEAL_MS, easing = FastOutSlowInEasing)
            )
        }
    }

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
        val baselineAvg = remember(points) { computeBaselineAverageIqd(points) }

        val baselineColor = extended.chartBaseline
        val baselineTopColor = extended.chartBaselineTop
        val liveColor = extended.chartLive
        val liveTopColor = extended.chartLiveTop
        val haloColor = extended.chartSelectionHalo
        val gridColor = extended.divider
        val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }

        val axisGap = 8.dp
        val canvasHorizontalPadding = if (showChartSurface) 10.dp else 0.dp
        var yAxisWidthPx by remember { mutableIntStateOf(0) }
        val measuredAxisOffset = with(density) { yAxisWidthPx.toDp() } + axisGap + canvasHorizontalPadding

        // Wrapping legend + concise interaction hint
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TrendLegendDot(color = baselineColor, label = baselineLegend)
            TrendLegendDot(color = liveColor, label = liveLegend)
            if (interactive && activeIndex == null) {
                Text(
                    text = "• المس أو اسحب لمعاينة القيمة",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.textTertiary
                )
            }
        }

        // Interactive Tooltip card (strictly real point data + real baseline comparison)
        AnimatedVisibility(
            visible = interactive && activeIndex != null,
            enter = if (reducedMotion) fadeIn(tween(0)) else (fadeIn(tween(PharmaMotion.FAST_MS)) + expandVertically(tween(PharmaMotion.FAST_MS))),
            exit = if (reducedMotion) fadeOut(tween(0)) else (fadeOut(tween(PharmaMotion.PRESS_MS)) + shrinkVertically(tween(PharmaMotion.PRESS_MS)))
        ) {
            val selectedPt = activeIndex?.let { points.getOrNull(it) }
            if (selectedPt != null) {
                ChartTooltipCard(
                    point = selectedPt,
                    baselineAverageIqd = baselineAvg,
                    onDismiss = { updateSelection(null, false) }
                )
            }
        }

        // Plot area kept explicitly LTR so chronological order, Y-axis offset, bars, and drag hit-slots always align 1:1.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

                    val pointerMod = if (interactive) {
                        Modifier
                            .testTag("chart_interactive_canvas")
                            .pointerInput(points.size) {
                                detectTapGestures { offset ->
                                    val idx = resolveChartBarIndex(offset.x, size.width.toFloat(), points.size)
                                    val next = if (idx == activeIndex) null else idx
                                    updateSelection(next, true)
                                }
                            }
                            .pointerInput(points.size) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val idx = resolveChartBarIndex(change.position.x, size.width.toFloat(), points.size)
                                    if (idx != null) {
                                        updateSelection(idx, true)
                                    }
                                }
                            }
                    } else {
                        Modifier
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(chartHeight)
                            .then(canvasSurfaceMod)
                            .then(pointerMod)
                    ) {
                        val w = size.width
                        val h = size.height
                        val bottomY = h - 1.dp.toPx()
                        val usableH = (bottomY - 6.dp.toPx()).coerceAtLeast(1f)
                        val progress = revealProgress.value.coerceIn(0f, 1f)

                        // Grid lines
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = bottomY - usableH * frac
                            drawLine(
                                color = if (frac == 0f) gridColor else gridColor.copy(alpha = 0.7f),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = if (frac == 0f) null else dashEffect
                            )
                        }

                        // Real baseline reference line if baseline points exist
                        if (baselineAvg != null && baselineAvg > 0) {
                            val avgRatio = (baselineAvg.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                            val avgY = bottomY - usableH * avgRatio
                            drawLine(
                                color = baselineColor.copy(alpha = 0.55f),
                                start = Offset(0f, avgY),
                                end = Offset(w, avgY),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }

                        val count = points.size.coerceAtLeast(1)
                        val slotW = w / count.toFloat()
                        val barW = (slotW * 0.58f).coerceAtMost(40.dp.toPx()).coerceAtLeast(8f)

                        // Draw selection halo column behind active bar
                        if (activeIndex != null && activeIndex in points.indices) {
                            val haloX = activeIndex * slotW + 2.dp.toPx()
                            val haloW = (slotW - 4.dp.toPx()).coerceAtLeast(8f)
                            drawRoundRect(
                                color = haloColor,
                                topLeft = Offset(haloX, 0f),
                                size = Size(haloW, bottomY),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }

                        points.forEachIndexed { idx, pt ->
                            val ratio = (pt.netSalesIqd.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                            val targetH = (usableH * ratio).coerceAtLeast(if (pt.netSalesIqd > 0) 6.dp.toPx() else 2.dp.toPx())
                            val barH = (targetH * progress).coerceAtLeast(2.dp.toPx())
                            val x = idx * slotW + (slotW - barW) / 2f
                            val y = bottomY - barH
                            val isSelected = idx == activeIndex
                            val isDimmed = activeIndex != null && !isSelected

                            val topColor = if (pt.isLiveToday) liveTopColor else baselineTopColor
                            val botColor = if (pt.isLiveToday) liveColor else baselineColor
                            val alpha = if (isDimmed) 0.42f else 1f

                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(topColor.copy(alpha = alpha), botColor.copy(alpha = alpha)),
                                    startY = y,
                                    endY = bottomY
                                ),
                                topLeft = Offset(x, y),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )

                            if (isSelected) {
                                // Crisp dot cap above selected bar
                                drawCircle(
                                    color = if (pt.isLiveToday) liveColor else baselineColor,
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(x + barW / 2f, (y - 6.dp.toPx()).coerceAtLeast(3.5.dp.toPx()))
                                )
                            }
                        }
                    }
                }

                // Dynamically aligned X-axis labels matching measured Y-axis width
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = measuredAxisOffset, end = canvasHorizontalPadding),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.forEachIndexed { idx, pt ->
                        val isSelected = idx == activeIndex
                        val itemModifier = Modifier
                            .weight(1f)
                            .clip(PharmaTheme.shapes.extraSmall)
                            .let { mod ->
                                if (interactive) {
                                    mod
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            selected = isSelected
                                            contentDescription = "${pt.label} ${SimulationCalculators.formatIqd(pt.netSalesIqd)}"
                                        }
                                        .clickable(
                                            role = Role.Button,
                                            onClick = {
                                                val next = if (idx == activeIndex) null else idx
                                                updateSelection(next, true)
                                            }
                                        )
                                        .testTag("chart_bar_select_$idx")
                                } else mod
                            }
                            .background(if (isSelected) haloColor else Color.Transparent)
                            .padding(vertical = 4.dp, horizontal = 2.dp)

                        Column(
                            modifier = itemModifier,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (showBarValues) {
                                Text(
                                    text = formatCompactIqd(pt.netSalesIqd),
                                    style = PharmaNumericStyles.badge,
                                    fontWeight = if (pt.isLiveToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (pt.isLiveToday) liveColor else if (isSelected) scheme.onSurface else scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (pt.isLiveToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (pt.isLiveToday || isSelected) scheme.onSurface else scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartTooltipCard(
    point: SimDailySalesPoint,
    baselineAverageIqd: Int?,
    onDismiss: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val diffVsBaseline = if (baselineAverageIqd != null && !point.isLiveToday) {
        null
    } else {
        baselineAverageIqd?.let { point.netSalesIqd - it }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chart_tooltip_card"),
        shape = PharmaTheme.shapes.small,
        color = extended.elevatedSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (point.isLiveToday) extended.chartLive.copy(alpha = 0.45f) else extended.divider
        ),
        shadowElevation = PharmaTheme.elevation.floating,
        tonalElevation = PharmaTheme.elevation.focal
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1
                    )
                    BusinessStatusChip(
                        label = if (point.isLiveToday) "اليوم الحي" else "مرجعي ثابت",
                        tone = if (point.isLiveToday) BusinessStatusTone.SUCCESS else BusinessStatusTone.INFO
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = SimulationCalculators.formatIqd(point.netSalesIqd),
                        style = PharmaNumericStyles.tableAmount,
                        fontWeight = FontWeight.Bold,
                        color = if (point.isLiveToday) extended.chartLive else scheme.onSurface
                    )
                    if (diffVsBaseline != null) {
                        val sign = if (diffVsBaseline >= 0) "+" else ""
                        Text(
                            text = "($sign${formatCompactIqd(diffVsBaseline)} عن المتوسط)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (diffVsBaseline >= 0) extended.success else extended.warning,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("chart_tooltip_dismiss")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "إغلاق المعاينة",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Lightweight pure-Compose sparkline for Hero & KPI cards.
 * Draws a smooth curve with subtle vertical fill strictly from real numeric values.
 */
@Composable
fun PharmaMiniSparkline(
    values: List<Int>,
    lineColor: Color,
    modifier: Modifier = Modifier,
    fillAlpha: Float = 0.22f
) {
    if (values.size < 2) return
    val reducedMotion = PharmaTheme.reducedMotion
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion, values) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else if (progress.value < 1f) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = PharmaMotion.DATA_REVEAL_MS, easing = FastOutSlowInEasing)
            )
        }
    }

    val minVal = remember(values) { values.minOrNull() ?: 0 }
    val maxVal = remember(values) { values.maxOrNull() ?: 1 }
    val span = (maxVal - minVal).coerceAtLeast(1)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val padY = 4.dp.toPx()
        val usableH = (h - padY * 2f).coerceAtLeast(1f)
        val stepX = w / (values.size - 1).toFloat()
        val revealFrac = progress.value.coerceIn(0f, 1f)
        val maxDrawX = w * revealFrac

        val pts = values.mapIndexed { idx, v ->
            val norm = (v - minVal).toFloat() / span.toFloat()
            Offset(idx * stepX, padY + usableH * (1f - norm))
        }

        val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) {
                val prev = pts[i - 1]
                val curr = pts[i]
                val cx = (prev.x + curr.x) / 2f
                cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(pts.last().x, h)
            lineTo(pts.first().x, h)
            close()
        }

        // Clip reveal progressively along X without reallocating path segments
        val clipW = maxDrawX.coerceAtLeast(1f)
        drawContext.canvas.save()
        drawContext.canvas.clipRect(0f, 0f, clipW, h)
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = fillAlpha), Color.Transparent),
                startY = 0f,
                endY = h
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawContext.canvas.restore()

        if (revealFrac >= 0.98f) {
            val last = pts.last()
            drawCircle(color = lineColor.copy(alpha = 0.28f), radius = 6.dp.toPx(), center = last)
            drawCircle(color = lineColor, radius = 3.dp.toPx(), center = last)
        }
    }
}

/**
 * Single data segment for [PharmaStackedSegmentBar].
 */
data class PharmaBarSegment(
    val value: Long,
    val color: Color,
    val label: String
)

/**
 * Clean proportional horizontal stacked bar (e.g., 4 stock buckets or COGS vs Gross Profit).
 * Animates once on reveal unless [PharmaTheme.reducedMotion] is enabled.
 */
@Composable
fun PharmaStackedSegmentBar(
    segments: List<PharmaBarSegment>,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp
) {
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion
    val total = remember(segments) { segments.sumOf { it.value.coerceAtLeast(0L) } }

    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion, total) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else if (progress.value < 1f) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = PharmaMotion.DATA_REVEAL_MS, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(extended.subtleSurface)
    ) {
        if (total > 0L) {
            val factor = progress.value.coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .fillMaxWidth(factor)
                    .height(height),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                segments.filter { it.value > 0L }.forEach { seg ->
                    val weight = (seg.value.toFloat() / total.toFloat()).coerceAtLeast(0.02f)
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .height(height)
                            .clip(CircleShape)
                            .background(seg.color)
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
