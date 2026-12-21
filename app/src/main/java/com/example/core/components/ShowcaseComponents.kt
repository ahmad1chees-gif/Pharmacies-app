package com.example.core.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.BenefitComparison
import com.example.domain.model.DemoBarPoint
import com.example.domain.model.DemoKpiMetric
import com.example.domain.model.DemoShareSlice
import com.example.domain.model.ShowcaseAccentTone
import com.example.domain.model.ShowcaseSectionItem

/**
 * Resolves brand-aligned container and foreground colors for a showcase accent tone.
 */
@Composable
fun showcaseToneColors(tone: ShowcaseAccentTone): Pair<Color, Color> {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    return when (tone) {
        ShowcaseAccentTone.PRIMARY -> extended.successContainer to scheme.primary
        ShowcaseAccentTone.SECONDARY -> extended.subtleSurface to scheme.secondary
        ShowcaseAccentTone.WARNING -> extended.warningContainer to extended.warning
        ShowcaseAccentTone.INFO -> scheme.primaryContainer.copy(alpha = 0.7f) to scheme.onPrimaryContainer
    }
}

/**
 * Maps each approved section ID (sec_01..sec_10) to a distinct Material icon.
 */
fun sectionIconFor(sectionId: String): ImageVector = when (sectionId) {
    "sec_01" -> Icons.Filled.AdminPanelSettings
    "sec_02" -> Icons.Filled.Medication
    "sec_03" -> Icons.Filled.Inventory2
    "sec_04" -> Icons.Filled.PointOfSale
    "sec_05" -> Icons.Filled.LocalShipping
    "sec_06" -> Icons.Filled.Description
    "sec_07" -> Icons.Filled.AccountBalanceWallet
    "sec_08" -> Icons.Filled.Badge
    "sec_09" -> Icons.Filled.FolderOpen
    "sec_10" -> Icons.Filled.Analytics
    else -> Icons.Filled.Science
}

@Composable
fun DemoDataBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = extended.warningContainer,
        contentColor = extended.onWarningContainer,
        border = BorderStroke(1.dp, extended.warning.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(extended.warning)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = extended.onWarningContainer,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ShowcaseMetricTile(
    metric: DemoKpiMetric,
    modifier: Modifier = Modifier
) {
    val (container, accent) = showcaseToneColors(metric.accentTone)
    PharmaCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = metric.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = metric.value,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = container
        ) {
            Text(
                text = metric.supportingText,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Lightweight Canvas bar chart (zero third-party chart libraries, 100% offline).
 */
@Composable
fun MiniBarChartCard(
    title: String,
    subtitle: String,
    bars: List<DemoBarPoint>,
    demoBadgeText: String,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryBarColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.58f)
    val gridColor = PharmaTheme.extendedColors.divider
    val peakColor = PharmaTheme.extendedColors.warning
    val maxVal = (bars.maxOfOrNull { it.valueThousandsIqd } ?: 1).coerceAtLeast(1)

    PharmaCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusBadge(
                label = demoBadgeText,
                tone = BadgeTone.WARNING
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (bars.isEmpty()) {
            Text(
                text = "لا توجد بيانات توضيحية متاحة حالياً.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
            ) {
                val chartHeight = size.height
                val chartWidth = size.width

                // Subtle horizontal guide lines
                for (i in 0..2) {
                    val y = chartHeight * (i / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(chartWidth, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val slotWidth = chartWidth / bars.size
                val barWidth = (slotWidth * 0.52f).coerceAtMost(32.dp.toPx())
                val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                bars.forEachIndexed { index, point ->
                    val fraction = (point.valueThousandsIqd.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                    val barHeight = (chartHeight - 10.dp.toPx()) * fraction
                    val left = slotWidth * index + (slotWidth - barWidth) / 2f
                    val top = chartHeight - barHeight

                    drawRoundRect(
                        color = when {
                            point.isPeak -> peakColor
                            index % 2 == 0 -> primaryColor
                            else -> secondaryBarColor
                        },
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = radius
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                bars.forEach { point ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (point.isPeak) {
                                PharmaTheme.extendedColors.warning
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (point.isPeak) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SegmentedShareBar(
    title: String,
    slices: List<DemoShareSlice>,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.percentage }.coerceAtLeast(1)
    PharmaCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(50)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            slices.forEach { slice ->
                val (_, accent) = showcaseToneColors(slice.accentTone)
                Box(
                    modifier = Modifier
                        .weight((slice.percentage.toFloat() / total.toFloat()).coerceAtLeast(0.02f))
                        .height(12.dp)
                        .background(accent)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slices.forEach { slice ->
                val (_, accent) = showcaseToneColors(slice.accentTone)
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
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${slice.percentage}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                }
            }
        }
    }
}

@Composable
fun SectionExplorerCard(
    section: ShowcaseSectionItem,
    isExplored: Boolean,
    featuredStyle: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (container, accent) = showcaseToneColors(section.accentTone)
    val extended = PharmaTheme.extendedColors
    val cardColor = if (featuredStyle) container.copy(alpha = 0.42f) else extended.cardSurface
    val borderColor = if (featuredStyle) accent.copy(alpha = 0.35f) else extended.divider

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = cardColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PharmaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (featuredStyle) 48.dp else 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (featuredStyle) extended.cardSurface else container),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = sectionIconFor(section.id),
                            contentDescription = section.titleAr,
                            modifier = Modifier.size(if (featuredStyle) 24.dp else 22.dp),
                            tint = accent
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = section.number.toString().padStart(2, '0'),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = section.titleAr,
                            style = if (featuredStyle) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isExplored) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = section.subtitleAr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (featuredStyle) extended.cardSurface else extended.subtleSurface
                ) {
                    Text(
                        text = "${section.demoMetricLabel}: ${section.demoMetricValue}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    label = section.plannedPhaseLabel,
                    tone = if (featuredStyle) BadgeTone.SUCCESS else BadgeTone.NEUTRAL
                )
            }
        }
    }
}

@Composable
fun BenefitComparisonCard(
    comparison: BenefitComparison,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    PharmaCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = comparison.areaTitle,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = extended.warningContainer.copy(alpha = 0.65f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "التحدي اليومي",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.onWarningContainer,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = comparison.challengeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = extended.successContainer.copy(alpha = 0.72f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "كيف ينظمه النظام المستقبلي",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.onSuccessContainer,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = comparison.solutionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun ShowcaseHighlightChip(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = contentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
