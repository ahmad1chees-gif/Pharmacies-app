package com.example.presentation.showcase.modules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.components.DemoDataBanner
import com.example.core.components.showcaseToneColors
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.MedicineFormVisual
import com.example.domain.model.ShowcaseAccentTone

@Composable
fun ModuleShowcaseTopHeader(
    sectionNumber: String,
    title: String,
    subtitle: String,
    demoBadgeText: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("module_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = sectionNumber,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        DemoDataBanner(text = demoBadgeText)
    }
}

@Composable
fun ModuleTabStrip(
    tabs: List<String>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    tabTagPrefix: String,
    modifier: Modifier = Modifier,
    badgeCounts: Map<Int, Int> = emptyMap()
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        itemsIndexed(tabs) { index, label ->
            val selected = index == selectedIndex
            val count = badgeCounts[index] ?: 0
            Surface(
                onClick = { onSelectTab(index) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) scheme.primary else extended.cardSurface,
                contentColor = if (selected) scheme.onPrimary else scheme.onSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) scheme.primary else extended.divider
                ),
                tonalElevation = 0.dp,
                modifier = Modifier.testTag("${tabTagPrefix}_$index")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                    if (count > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) scheme.onPrimary.copy(alpha = 0.24f)
                                    else extended.successContainer
                                )
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) scheme.onPrimary else scheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Crisp Canvas-drawn pharmaceutical package illustration (zero network, zero APK image bloat,
 * adapts seamlessly across light and dark modes).
 */
@Composable
fun MedicinePackageBadge(
    formVisual: MedicineFormVisual,
    accentTone: ShowcaseAccentTone,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp
) {
    val (container, accent) = showcaseToneColors(accentTone)
    val cardBg = PharmaTheme.extendedColors.cardSurface
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.68f)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = Stroke(width = 1.8.dp.toPx())
            when (formVisual) {
                MedicineFormVisual.BOX -> {
                    drawRoundRect(
                        color = cardBg,
                        topLeft = Offset(w * 0.12f, h * 0.22f),
                        size = Size(w * 0.76f, h * 0.56f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.12f, h * 0.22f),
                        size = Size(w * 0.76f, h * 0.56f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = stroke
                    )
                    // Cross accent
                    drawRect(
                        color = accent,
                        topLeft = Offset(w * 0.26f, h * 0.44f),
                        size = Size(w * 0.22f, h * 0.12f)
                    )
                    drawRect(
                        color = accent,
                        topLeft = Offset(w * 0.33f, h * 0.34f),
                        size = Size(w * 0.08f, h * 0.32f)
                    )
                    // Label lines
                    drawLine(
                        color = accent.copy(alpha = 0.5f),
                        start = Offset(w * 0.56f, h * 0.42f),
                        end = Offset(w * 0.78f, h * 0.42f),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = accent.copy(alpha = 0.35f),
                        start = Offset(w * 0.56f, h * 0.56f),
                        end = Offset(w * 0.74f, h * 0.56f),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                MedicineFormVisual.BOTTLE -> {
                    // Cap
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.32f, h * 0.08f),
                        size = Size(w * 0.36f, h * 0.16f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    // Body
                    drawRoundRect(
                        color = cardBg,
                        topLeft = Offset(w * 0.22f, h * 0.26f),
                        size = Size(w * 0.56f, h * 0.64f),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.22f, h * 0.26f),
                        size = Size(w * 0.56f, h * 0.64f),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        style = stroke
                    )
                    // Label stripe
                    drawRect(
                        color = accent.copy(alpha = 0.22f),
                        topLeft = Offset(w * 0.25f, h * 0.46f),
                        size = Size(w * 0.50f, h * 0.24f)
                    )
                    drawCircle(
                        color = accent,
                        radius = w * 0.07f,
                        center = Offset(w * 0.50f, h * 0.58f)
                    )
                }

                MedicineFormVisual.SYRUP -> {
                    // Cap
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.36f, h * 0.08f),
                        size = Size(w * 0.28f, h * 0.14f),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    // Bottle body
                    drawRoundRect(
                        color = cardBg,
                        topLeft = Offset(w * 0.26f, h * 0.26f),
                        size = Size(w * 0.48f, h * 0.64f),
                        cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                    )
                    // Liquid level
                    drawRoundRect(
                        color = accent.copy(alpha = 0.30f),
                        topLeft = Offset(w * 0.28f, h * 0.52f),
                        size = Size(w * 0.44f, h * 0.36f),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.26f, h * 0.26f),
                        size = Size(w * 0.48f, h * 0.64f),
                        cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
                        style = stroke
                    )
                    // Graduation ticks
                    for (i in 0..2) {
                        val y = h * (0.42f + i * 0.14f)
                        drawLine(
                            color = accent,
                            start = Offset(w * 0.58f, y),
                            end = Offset(w * 0.70f, y),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                }

                MedicineFormVisual.DROPS -> {
                    // Dropper tip
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.42f, h * 0.10f),
                        size = Size(w * 0.16f, h * 0.22f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = cardBg,
                        topLeft = Offset(w * 0.28f, h * 0.34f),
                        size = Size(w * 0.44f, h * 0.54f),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.28f, h * 0.34f),
                        size = Size(w * 0.44f, h * 0.54f),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = stroke
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.75f),
                        radius = w * 0.10f,
                        center = Offset(w * 0.50f, h * 0.64f)
                    )
                }

                MedicineFormVisual.TUBE -> {
                    // Cap
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.10f, h * 0.38f),
                        size = Size(w * 0.16f, h * 0.24f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    // Body
                    drawRoundRect(
                        color = cardBg,
                        topLeft = Offset(w * 0.26f, h * 0.30f),
                        size = Size(w * 0.62f, h * 0.40f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.26f, h * 0.30f),
                        size = Size(w * 0.62f, h * 0.40f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = stroke
                    )
                    drawRect(
                        color = accent.copy(alpha = 0.28f),
                        topLeft = Offset(w * 0.40f, h * 0.36f),
                        size = Size(w * 0.34f, h * 0.28f)
                    )
                    drawLine(
                        color = accent,
                        start = Offset(w * 0.80f, h * 0.32f),
                        end = Offset(w * 0.80f, h * 0.68f),
                        strokeWidth = 1.6.dp.toPx()
                    )
                }
            }
        }
    }
}
