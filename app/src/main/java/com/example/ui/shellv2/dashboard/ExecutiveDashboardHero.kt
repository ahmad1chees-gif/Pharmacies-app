package com.example.ui.shellv2.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.theme.CairoFontFamily
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimDailySalesPoint
import com.example.ui.navigation.WorkspaceModule

/**
 * Signature executive command hero for Pharmacy OS.
 *
 * Distinct asymmetric editorial layout combining:
 * - Pharmacist greeting, pharmacy identity, live date & system consistency pill.
 * - Dominant live today net sales headline (tabular Cairo display figure).
 * - Integrated translucent Shift & Cashbox pulse module + 7-day smooth Bezier sparkline.
 */
@Composable
fun ExecutiveHeroCommandCanvas(
    snapshot: ExecutiveDashboardSnapshot,
    onOpenPos: () -> Unit,
    onOpenShifts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val heroGradient = remember(extended) {
        Brush.linearGradient(
            colors = listOf(
                extended.heroStart,
                extended.heroEnd
            )
        )
    }

    Surface(
        shape = PharmaTheme.shapes.large,
        color = extended.heroStart,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.heroBorder),
        tonalElevation = PharmaTheme.elevation.hero,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dash_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroGradient)
        ) {
            // Subtle atmospheric clinical arcs & contour (Canvas, zero bitmaps)
            Canvas(
                modifier = Modifier
                    .matchParentSize()
            ) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(extended.heroGlow, Color.Transparent),
                        center = Offset(w * 0.14f, h * 0.18f),
                        radius = w * 0.42f
                    ),
                    radius = w * 0.42f,
                    center = Offset(w * 0.14f, h * 0.18f)
                )
                drawCircle(
                    color = extended.heroBorder.copy(alpha = 0.22f),
                    radius = h * 0.92f,
                    center = Offset(w * 0.04f, h * 1.05f),
                    style = Stroke(width = 1.5f)
                )
                drawCircle(
                    color = extended.heroBorder.copy(alpha = 0.14f),
                    radius = h * 1.25f,
                    center = Offset(w * 0.04f, h * 1.05f),
                    style = Stroke(width = 1f)
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                val isWide = maxWidth >= 680.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroIdentityAndSalesColumn(
                            snapshot = snapshot,
                            isCompact = false,
                            onOpenPos = onOpenPos,
                            modifier = Modifier.weight(0.56f)
                        )
                        HeroShiftAndPulseModule(
                            snapshot = snapshot,
                            isCompact = false,
                            onOpenShifts = onOpenShifts,
                            modifier = Modifier.weight(0.44f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroIdentityAndSalesColumn(
                            snapshot = snapshot,
                            isCompact = true,
                            onOpenPos = onOpenPos
                        )
                        HeroShiftAndPulseModule(
                            snapshot = snapshot,
                            isCompact = true,
                            onOpenShifts = onOpenShifts
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroIdentityAndSalesColumn(
    snapshot: ExecutiveDashboardSnapshot,
    isCompact: Boolean,
    onOpenPos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 14.dp)
    ) {
        // Pharmacy identity & active pharmacist greeting row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 34.dp else 40.dp)
                    .clip(PharmaTheme.shapes.medium)
                    .background(extended.heroIconSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalPharmacy,
                    contentDescription = null,
                    tint = extended.heroOnSurface,
                    modifier = Modifier.size(if (isCompact) 18.dp else 22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "أهلاً ${snapshot.actorShortGreetingName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = extended.heroOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("exec_dash_greeting")
                )
                Text(
                    text = "${snapshot.pharmacyName} • ${snapshot.pharmacyCityLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.heroOnSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = if (snapshot.isDataConsistent) extended.heroPositivePill else extended.heroWarningPill,
                shape = PharmaTheme.shapes.extraLarge,
                border = BorderStroke(1.dp, extended.heroBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = extended.heroOnSurface,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (snapshot.isDataConsistent) "النظام متسق" else "${snapshot.invariantsViolations.size} ملاحظة",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = extended.heroOnSurface,
                        maxLines = 1
                    )
                }
            }
        }

        // Focal daily sales figure
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(extended.heroActiveDot)
                )
                Text(
                    text = "صافي مبيعات اليوم • ${snapshot.dateLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.heroOnSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onOpenPos,
                color = Color.Transparent,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("exec_dash_today_sales")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    Text(
                        text = SimulationCalculators.formatIqd(snapshot.analytics.liveTodayNetSalesIqd),
                        style = PharmaNumericStyles.kpiHero.copy(
                            fontFamily = CairoFontFamily,
                            fontSize = if (isCompact) 26.sp else 32.sp,
                            lineHeight = if (isCompact) 32.sp else 38.sp
                        ),
                        color = extended.heroOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            // Concise supporting metrics line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroInlineStat(
                    label = "الفواتير",
                    value = "${snapshot.analytics.invoiceCount}"
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(extended.heroDivider)
                )
                HeroInlineStat(
                    label = "متوسط الفاتورة",
                    value = SimulationCalculators.formatIqd(snapshot.analytics.averageInvoiceIqd)
                )
                if (!isCompact) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(14.dp)
                            .background(extended.heroDivider)
                    )
                    HeroInlineStat(
                        label = "الدور",
                        value = snapshot.actorRole
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroInlineStat(label: String, value: String) {
    val extended = PharmaTheme.extendedColors
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extended.heroOnSurfaceMuted.copy(alpha = 0.85f),
            maxLines = 1
        )
        Text(
            text = value,
            style = PharmaNumericStyles.tableAmount,
            color = extended.heroOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeroShiftAndPulseModule(
    snapshot: ExecutiveDashboardSnapshot,
    isCompact: Boolean,
    onOpenShifts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors

    Surface(
        onClick = onOpenShifts,
        shape = PharmaTheme.shapes.medium,
        color = extended.heroIconSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, extended.heroBorder),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("exec_dash_shift_card")
    ) {
        if (isCompact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(0.58f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = if (snapshot.hasActiveShift) extended.heroActiveDot else extended.heroOnSurfaceMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (snapshot.hasActiveShift) "${snapshot.activeShiftLabel} • ${snapshot.activeShiftCode}" else "لا توجد وردية مفتوحة",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = extended.heroOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = SimulationCalculators.formatIqd(snapshot.activeShiftExpectedCashIqd),
                        style = PharmaNumericStyles.tableAmount,
                        fontWeight = FontWeight.Bold,
                        color = extended.heroOnSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "النقد المتوقع بالصندوق",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.heroOnSurfaceMuted,
                        maxLines = 1
                    )
                }
                HeroAreaSparkline(
                    series = snapshot.analytics.dailySeries,
                    lineColor = extended.heroSparkline,
                    activeDotColor = extended.heroActiveDot,
                    modifier = Modifier
                        .weight(0.42f)
                        .height(38.dp)
                        .testTag("dash_hero_sparkline")
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = if (snapshot.hasActiveShift) extended.heroActiveDot else extended.heroOnSurfaceMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (snapshot.hasActiveShift) {
                                "${snapshot.activeShiftLabel} • ${snapshot.activeShiftCode}"
                            } else {
                                "لا توجد وردية مفتوحة"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = extended.heroOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "فتح إدارة الورديات",
                        tint = extended.heroOnSurfaceMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (snapshot.hasActiveShift) "النقد المتوقع بالصندوق" else "افتح وردية لتشغيل الصندوق",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.heroOnSurfaceMuted
                        )
                        Text(
                            text = SimulationCalculators.formatIqd(snapshot.activeShiftExpectedCashIqd),
                            style = PharmaNumericStyles.kpiValue,
                            color = extended.heroOnSurface,
                            maxLines = 1
                        )
                    }
                    if (snapshot.hasActiveShift) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "رصيد افتتاحي",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.heroOnSurfaceMuted.copy(alpha = 0.85f)
                            )
                            Text(
                                text = SimulationCalculators.formatIqd(snapshot.activeShiftOpeningCashIqd),
                                style = PharmaNumericStyles.tableCell,
                                color = extended.heroOnSurface,
                                maxLines = 1
                            )
                        }
                    }
                }

                HorizontalDivider(color = extended.heroDivider)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "نبض المبيعات (آخر ${snapshot.analytics.dailySeries.size} أيام)",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.heroOnSurfaceMuted
                        )
                        Text(
                            text = "اليوم نشط",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = extended.heroActiveDot
                        )
                    }
                    HeroAreaSparkline(
                        series = snapshot.analytics.dailySeries,
                        lineColor = extended.heroSparkline,
                        activeDotColor = extended.heroActiveDot,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dash_hero_sparkline")
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroAreaSparkline(
    series: List<SimDailySalesPoint>,
    lineColor: Color,
    activeDotColor: Color,
    modifier: Modifier = Modifier
) {
    val values = remember(series) { series.map { it.netSalesIqd.toFloat() } }
    if (values.size < 2) {
        Box(modifier = modifier)
        return
    }
    Canvas(modifier = modifier) {
        val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val minVal = (values.minOrNull() ?: 0f).coerceAtLeast(0f)
        val range = (maxVal - minVal).coerceAtLeast(maxVal * 0.25f).coerceAtLeast(1f)
        val topPad = 8f
        val bottomPad = 6f
        val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val stepX = if (values.size > 1) size.width / (values.size - 1).toFloat() else size.width

        val points = values.mapIndexed { idx, v ->
            val x = idx * stepX
            val normalized = ((v - minVal) / range).coerceIn(0f, 1f)
            val y = size.height - bottomPad - (normalized * usableH)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val cx = (prev.x + curr.x) / 2f
                cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.32f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val last = points.last()
        drawCircle(color = activeDotColor.copy(alpha = 0.28f), radius = 11f, center = last)
        drawCircle(color = activeDotColor, radius = 5.5f, center = last)
    }
}

/**
 * Smart operational action dock with contextual badge counts.
 * Preserves existing testTags (dash_quick_pos/inventory/purchasing/prescriptions)
 * while offering clear operational subtitles rather than bare links.
 */
@Composable
fun ExecutiveSmartActionDock(
    snapshot: ExecutiveDashboardSnapshot,
    onOpenModule: (WorkspaceModule) -> Unit,
    modifier: Modifier = Modifier
) {
    val actions = listOf(
        SmartActionSpec(
            title = "نقطة البيع",
            subtitle = "بيع وصرف فوري",
            icon = Icons.Filled.PointOfSale,
            badgeText = null,
            isPrimary = true,
            testTag = "dash_quick_pos",
            onClick = { onOpenModule(WorkspaceModule.POS) }
        ),
        SmartActionSpec(
            title = "المخزون",
            subtitle = "${snapshot.stockBuckets.available} علبة متاحة",
            icon = Icons.Filled.Inventory2,
            badgeText = snapshot.nearExpiryBatches.size.takeIf { it > 0 }?.toString(),
            isPrimary = false,
            testTag = "dash_quick_inventory",
            onClick = { onOpenModule(WorkspaceModule.INVENTORY) }
        ),
        SmartActionSpec(
            title = "المشتريات الداخلية",
            subtitle = "GRN والفواتير اليدوية",
            icon = Icons.Filled.LocalShipping,
            badgeText = snapshot.openPurchaseOrders.size.takeIf { it > 0 }?.toString(),
            isPrimary = false,
            testTag = "dash_quick_purchasing",
            onClick = { onOpenModule(WorkspaceModule.PURCHASING) }
        ),
        SmartActionSpec(
            title = "الوصفات",
            subtitle = "${snapshot.rxStats.dispensedCount} مصروفة",
            icon = Icons.Outlined.Description,
            badgeText = snapshot.rxStats.pendingActionCount.takeIf { it > 0 }?.toString(),
            isPrimary = false,
            testTag = "dash_quick_prescriptions",
            onClick = { onOpenModule(WorkspaceModule.PRESCRIPTIONS) }
        )
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 700.dp
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                actions.forEach { spec ->
                    SmartActionTile(spec = spec, modifier = Modifier.weight(1f))
                }
            }
        } else {
            val compactLabels = listOf("نقطة البيع", "المخزون", "المشتريات", "الوصفات")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                actions.forEachIndexed { idx, spec ->
                    CompactSmartActionTile(
                        spec = spec.copy(title = compactLabels[idx]),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactSmartActionTile(
    spec: SmartActionSpec,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val bgColor = if (spec.isPrimary) scheme.primary else extended.cardSurface
    val contentColor = if (spec.isPrimary) scheme.onPrimary else scheme.onSurface
    val iconBoxBg = if (spec.isPrimary) scheme.onPrimary.copy(alpha = 0.16f) else extended.successContainer
    val iconTint = if (spec.isPrimary) scheme.onPrimary else scheme.primary

    Surface(
        onClick = spec.onClick,
        shape = PharmaTheme.shapes.medium,
        color = bgColor,
        border = if (spec.isPrimary) null else BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        modifier = modifier
            .heightIn(min = 64.dp)
            .testTag(spec.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(PharmaTheme.shapes.small)
                        .background(iconBoxBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (spec.badgeText != null) {
                    Box(
                        modifier = Modifier
                            .clip(PharmaTheme.shapes.extraLarge)
                            .background(if (spec.isPrimary) scheme.onPrimary.copy(alpha = 0.9f) else extended.warning)
                            .padding(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = spec.badgeText,
                            style = PharmaNumericStyles.badge,
                            color = if (spec.isPrimary) scheme.primary else scheme.onPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = spec.title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class SmartActionSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeText: String?,
    val isPrimary: Boolean,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun SmartActionTile(
    spec: SmartActionSpec,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val bgColor = if (spec.isPrimary) scheme.primary else extended.cardSurface
    val contentColor = if (spec.isPrimary) scheme.onPrimary else scheme.onSurface
    val subtitleColor = if (spec.isPrimary) scheme.onPrimary.copy(alpha = 0.85f) else scheme.onSurfaceVariant
    val iconBoxBg = if (spec.isPrimary) scheme.onPrimary.copy(alpha = 0.16f) else extended.successContainer
    val iconTint = if (spec.isPrimary) scheme.onPrimary else scheme.primary

    Surface(
        onClick = spec.onClick,
        shape = PharmaTheme.shapes.medium,
        color = bgColor,
        border = if (spec.isPrimary) null else BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        modifier = modifier
            .heightIn(min = 56.dp)
            .testTag(spec.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(PharmaTheme.shapes.small)
                    .background(iconBoxBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (spec.badgeText != null) {
                        Box(
                            modifier = Modifier
                                .clip(PharmaTheme.shapes.extraLarge)
                                .background(if (spec.isPrimary) scheme.onPrimary.copy(alpha = 0.22f) else extended.warningContainer)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = spec.badgeText,
                                style = PharmaNumericStyles.badge,
                                color = if (spec.isPrimary) scheme.onPrimary else extended.onWarningContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
