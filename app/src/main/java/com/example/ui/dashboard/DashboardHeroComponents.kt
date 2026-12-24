package com.example.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimDailySalesPoint
import com.example.ui.components.PharmaMiniSparkline
import com.example.ui.components.computeBaselineAverageIqd
import com.example.ui.components.formatCompactIqd

/**
 * Single focal Operational Hero Card for WorkspaceDashboardScreen (Phase G2).
 * Visual style: "Clinical Depth. Calm Precision." — layered emerald gradient, subtle corner glow,
 * specular hairline border, real sparkline derived from [series], and two live tappable zones
 * preserving `dash_kpi_sales` and `dash_kpi_shift_cash`.
 */
@Composable
fun DashboardHeroCard(
    liveTodayNetSalesIqd: Int,
    invoiceCount: Int,
    activeShiftExpectedCashIqd: Int,
    hasActiveShift: Boolean,
    activeShiftSubtitle: String,
    series: List<SimDailySalesPoint>,
    onOpenPos: () -> Unit,
    onOpenShifts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion
    val baselineAvg = remember(series) { computeBaselineAverageIqd(series) }
    val varianceIqd = remember(liveTodayNetSalesIqd, baselineAvg) {
        baselineAvg?.let { liveTodayNetSalesIqd - it }
    }
    val sparklineValues = remember(series) { series.map { it.netSalesIqd } }

    val heroGradient = remember(extended.heroStart, extended.heroEnd) {
        Brush.linearGradient(
            colors = listOf(extended.heroStart, extended.heroEnd)
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dash_hero_card"),
        shape = PharmaTheme.shapes.large,
        color = extended.heroEnd,
        border = BorderStroke(1.dp, extended.heroBorder),
        shadowElevation = PharmaTheme.elevation.hero
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroGradient)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(extended.heroGlow, Color.Transparent),
                            center = Offset(size.width * 0.14f, size.height * 0.18f),
                            radius = size.maxDimension * 0.58f
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.18f),
                        radius = size.maxDimension * 0.58f
                    )
                }
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                val wideHero = maxWidth >= 600.dp

                val salesBlock: @Composable (Modifier) -> Unit = { m ->
                    HeroInteractiveZone(
                        onClick = onOpenPos,
                        modifier = m.testTag("dash_kpi_sales")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(PharmaTheme.shapes.small)
                                    .background(Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PointOfSale,
                                    contentDescription = null,
                                    tint = extended.heroOnSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "صافي مبيعات اليوم",
                                style = MaterialTheme.typography.labelLarge,
                                color = extended.heroOnSurfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "فتح نقطة البيع",
                                tint = extended.heroOnSurfaceMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (!reducedMotion) {
                            AnimatedContent(
                                targetState = SimulationCalculators.formatIqd(liveTodayNetSalesIqd),
                                transitionSpec = {
                                    (fadeIn(tween(PharmaMotion.FAST_MS)) + slideInVertically(tween(PharmaMotion.FAST_MS)) { it / 4 }) togetherWith
                                        (fadeOut(tween(PharmaMotion.PRESS_MS)) + slideOutVertically(tween(PharmaMotion.PRESS_MS)) { -it / 4 })
                                },
                                label = "hero_sales_value"
                            ) { text ->
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.headlineSmall.merge(PharmaNumericStyles.kpiValue),
                                    fontWeight = FontWeight.Bold,
                                    color = extended.heroOnSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = SimulationCalculators.formatIqd(liveTodayNetSalesIqd),
                                style = MaterialTheme.typography.headlineSmall.merge(PharmaNumericStyles.kpiValue),
                                fontWeight = FontWeight.Bold,
                                color = extended.heroOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroPillBadge(
                                text = "$invoiceCount فاتورة مسجلة",
                                background = Color.White.copy(alpha = 0.14f),
                                contentColor = extended.heroOnSurface
                            )
                            if (varianceIqd != null) {
                                val sign = if (varianceIqd >= 0) "+" else ""
                                val pillBg = if (varianceIqd >= 0) {
                                    Color(0x337CE0B4)
                                } else {
                                    Color(0x33F5B74C)
                                }
                                HeroPillBadge(
                                    text = "$sign${formatCompactIqd(varianceIqd)} عن المتوسط",
                                    background = pillBg,
                                    contentColor = extended.heroOnSurface
                                )
                            }
                        }
                    }
                }

                val shiftBlock: @Composable (Modifier) -> Unit = { m ->
                    HeroInteractiveZone(
                        onClick = onOpenShifts,
                        modifier = m.testTag("dash_kpi_shift_cash")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(PharmaTheme.shapes.small)
                                    .background(
                                        if (hasActiveShift) Color.White.copy(alpha = 0.14f) else extended.warning.copy(alpha = 0.28f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = extended.heroOnSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "صندوق الوردية المتوقع",
                                style = MaterialTheme.typography.labelLarge,
                                color = extended.heroOnSurfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "فتح الورديات",
                                tint = extended.heroOnSurfaceMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = SimulationCalculators.formatIqd(activeShiftExpectedCashIqd),
                            style = PharmaNumericStyles.kpiValue,
                            fontWeight = FontWeight.Bold,
                            color = extended.heroOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (hasActiveShift) Color(0xFF7CE0B4) else extended.warning)
                            )
                            Text(
                                text = activeShiftSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.heroOnSurfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (wideHero) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        salesBlock(Modifier.weight(0.46f))
                        if (sparklineValues.size >= 2) {
                            Column(
                                modifier = Modifier.weight(0.22f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                PharmaMiniSparkline(
                                    values = sparklineValues,
                                    lineColor = Color(0xE695EFC7),
                                    fillAlpha = 0.24f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("dash_hero_sparkline")
                                )
                                Text(
                                    text = "مسار 7 أيام",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.heroOnSurfaceMuted,
                                    maxLines = 1
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(68.dp)
                                .background(Color.White.copy(alpha = 0.16f))
                        )
                        shiftBlock(Modifier.weight(0.32f))
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        salesBlock(Modifier.fillMaxWidth())
                        if (sparklineValues.size >= 2) {
                            PharmaMiniSparkline(
                                values = sparklineValues,
                                lineColor = Color(0xE695EFC7),
                                fillAlpha = 0.20f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .testTag("dash_hero_sparkline")
                            )
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                        shiftBlock(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroInteractiveZone(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = PharmaTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) PharmaMotion.PRESS_SCALE else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else PharmaMotion.PRESS_MS),
        label = "hero_zone_scale"
    )
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(PharmaTheme.shapes.small)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .padding(4.dp)
    ) {
        content()
    }
}

@Composable
private fun HeroPillBadge(
    text: String,
    background: Color,
    contentColor: Color
) {
    Surface(
        shape = CircleShape,
        color = background
    ) {
        Text(
            text = text,
            style = PharmaNumericStyles.badge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
