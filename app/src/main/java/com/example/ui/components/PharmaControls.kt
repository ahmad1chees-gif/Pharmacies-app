package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.sp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme

data class PharmaTabItem(
    val id: String,
    val label: String,
    val testTag: String? = null,
    val count: Int? = null,
    val icon: ImageVector? = null,
    val emoji: String? = null
)

/**
 * Unified SaaS horizontal sub-navigation tab strip for all 10 operational modules.
 * Clearly distinguishes primary module tabs from table filter chips using a crisp
 * active emerald bottom indicator bar and subtle hover/press feedback.
 */
@Composable
fun PharmaTabStrip(
    tabs: List<PharmaTabItem>,
    selectedTabId: String,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val reducedMotion = PharmaTheme.reducedMotion
    val animDuration = if (reducedMotion) 0 else PharmaMotion.FAST_MS

    Surface(
        color = extended.cardSurface,
        tonalElevation = PharmaTheme.elevation.flat,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        val selected = tab.id == selectedTabId
                        val interactionSource = remember { MutableInteractionSource() }
                        val hovered by interactionSource.collectIsHoveredAsState()
                        val textColor by animateColorAsState(
                            targetValue = when {
                                selected -> scheme.primary
                                hovered -> scheme.onSurface
                                else -> scheme.onSurfaceVariant
                            },
                            animationSpec = tween(durationMillis = animDuration),
                            label = "tab_text"
                        )
                        val indicatorColor by animateColorAsState(
                            targetValue = if (selected) scheme.primary else Color.Transparent,
                            animationSpec = tween(durationMillis = animDuration),
                            label = "tab_indicator"
                        )
                        val indicatorWidth by animateDpAsState(
                            targetValue = if (selected) 44.dp else 0.dp,
                            animationSpec = tween(durationMillis = animDuration),
                            label = "tab_indicator_width"
                        )
                        val tabBg by animateColorAsState(
                            targetValue = when {
                                selected -> scheme.primaryContainer.copy(alpha = 0.28f)
                                hovered -> extended.subtleSurface.copy(alpha = 0.65f)
                                else -> Color.Transparent
                            },
                            animationSpec = tween(durationMillis = animDuration),
                            label = "tab_bg"
                        )

                        Column(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(PharmaTheme.shapes.small)
                                .background(tabBg)
                                .hoverable(interactionSource)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = androidx.compose.material3.ripple(),
                                    onClick = { onSelectTab(tab.id) }
                                )
                                .let { if (tab.testTag != null) it.testTag(tab.testTag) else it }
                                .padding(horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                if (tab.icon != null) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = null,
                                        tint = textColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else if (tab.emoji != null) {
                                    PharmaEmojiGlyph(
                                        emoji = tab.emoji,
                                        size = PharmaEmoji.Size.Inline
                                    )
                                }
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (tab.count != null) {
                                    PharmaCountPill(
                                        text = tab.count.toString(),
                                        selected = selected
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(indicatorWidth)
                                    .height(3.dp)
                                    .background(indicatorColor, PharmaTheme.shapes.extraSmall)
                            )
                        }
                    }
                }
                if (trailingAction != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.padding(vertical = 4.dp)) {
                        trailingAction()
                    }
                }
            }
            HorizontalDivider(color = extended.divider)
        }
    }
}

/**
 * Compact tabular count pill for tabs, toolbars, and module headers.
 */
@Composable
fun PharmaCountPill(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    tone: BusinessStatusTone? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val (bg, fg) = when {
        tone == BusinessStatusTone.CRITICAL -> extended.criticalContainer to extended.onCriticalContainer
        tone == BusinessStatusTone.WARNING -> extended.warningContainer to extended.onWarningContainer
        tone == BusinessStatusTone.SUCCESS -> extended.successContainer to extended.onSuccessContainer
        tone == BusinessStatusTone.INFO -> extended.infoContainer to extended.onInfoContainer
        selected -> scheme.primaryContainer to scheme.primary
        else -> extended.subtleSurface to scheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = PharmaNumericStyles.badge,
            color = fg,
            maxLines = 1
        )
    }
}

/**
 * Standardized surface card for Premium Healthcare SaaS hierarchy.
 * Uses hairline divider border and restrained zero/minimal elevation.
 */
@Composable
fun PharmaSurfaceCard(
    modifier: Modifier = Modifier,
    borderColor: Color = PharmaTheme.extendedColors.divider,
    containerColor: Color = PharmaTheme.extendedColors.cardSurface,
    contentPadding: androidx.compose.foundation.layout.PaddingValues =
        androidx.compose.foundation.layout.PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PharmaTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, borderColor),
        tonalElevation = PharmaTheme.elevation.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

/**
 * Unified section header with clear visual hierarchy, optional subtitle, and trailing action.
 */
@Composable
fun PharmaSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(actionLabel, maxLines = 1)
            }
        }
    }
}

/**
 * Clean inline feedback/notice banner replacing ad-hoc colored Surface blocks across modules.
 */
@Composable
fun PharmaInlineBanner(
    message: String,
    tone: BusinessStatusTone,
    modifier: Modifier = Modifier,
    title: String? = null,
    onDismiss: (() -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val (bg, fg, iconColor, iconVec) = when (tone) {
        BusinessStatusTone.SUCCESS -> BannerPalette(
            extended.successContainer, extended.onSuccessContainer, extended.success, Icons.Outlined.CheckCircle
        )
        BusinessStatusTone.WARNING -> BannerPalette(
            extended.warningContainer, extended.onWarningContainer, extended.warning, Icons.Outlined.WarningAmber
        )
        BusinessStatusTone.CRITICAL -> BannerPalette(
            extended.criticalContainer, extended.onCriticalContainer, extended.critical, Icons.Outlined.ErrorOutline
        )
        BusinessStatusTone.INFO -> BannerPalette(
            extended.infoContainer, extended.onInfoContainer, extended.info, Icons.Outlined.Info
        )
        BusinessStatusTone.NEUTRAL -> BannerPalette(
            extended.subtleSurface, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Outlined.Info
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PharmaTheme.shapes.small,
        color = bg,
        border = BorderStroke(1.dp, iconColor.copy(alpha = 0.2f)),
        tonalElevation = PharmaTheme.elevation.flat
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = iconVec,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = fg
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = fg
                )
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق",
                        tint = fg,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private data class BannerPalette(
    val bg: Color,
    val fg: Color,
    val iconColor: Color,
    val icon: ImageVector
)

/**
 * Canonical Enterprise SaaS Page Header used uniformly across all 10 modules.
 * Renders cleanly directly on the workspace canvas (no unnecessary card wrapper)
 * with consistent hierarchy: Title (+ optional badge) -> Context Description -> Actions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PharmaPageHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    leadingEmoji: String? = null,
    contentPadding: androidx.compose.foundation.layout.PaddingValues =
        androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    statusBadge: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding)
    ) {
        val wide = maxWidth >= 640.dp
        if (wide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (leadingEmoji != null || icon != null) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(PharmaTheme.shapes.small)
                                .background(scheme.primaryContainer)
                                .border(1.dp, scheme.primary.copy(alpha = 0.14f), PharmaTheme.shapes.small),
                            contentAlignment = Alignment.Center
                        ) {
                            if (icon != null) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else if (leadingEmoji != null) {
                                PharmaEmojiGlyph(
                                    emoji = leadingEmoji,
                                    size = PharmaEmoji.Size.HeaderWide
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (statusBadge != null) {
                                statusBadge()
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (actions != null) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        actions()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (leadingEmoji != null || icon != null) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(PharmaTheme.shapes.small)
                                    .background(scheme.primaryContainer)
                                    .border(1.dp, scheme.primary.copy(alpha = 0.14f), PharmaTheme.shapes.small),
                                contentAlignment = Alignment.Center
                            ) {
                                if (icon != null) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else if (leadingEmoji != null) {
                                    PharmaEmojiGlyph(
                                        emoji = leadingEmoji,
                                        size = PharmaEmoji.Size.Inline
                                    )
                                }
                            }
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (statusBadge != null) {
                        statusBadge()
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                if (actions != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        actions()
                    }
                }
            }
        }
    }
}

/**
 * Lightweight step indicator for sequential workflows (e.g., PO -> GRN -> Invoice -> Payment).
 * Rendered inline with minimal visual weight to clarify process order without extra cards.
 */
@Composable
fun PharmaLifecycleStrip(
    steps: List<String>,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PharmaTheme.shapes.small,
        color = extended.subtleSurface.copy(alpha = 0.7f),
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        tonalElevation = PharmaTheme.elevation.flat
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(steps.indices.toList()) { idx ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = PharmaNumericStyles.badge,
                            color = scheme.primary
                        )
                    }
                    Text(
                        text = steps[idx],
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1
                    )
                    if (idx < steps.lastIndex) {
                        Text(
                            text = "←",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.textTertiary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Responsive KPI grid avoiding unnecessary horizontal scrolling on tablets while keeping
 * clean 2-column scannable density on compact phones.
 */
@Composable
fun PharmaResponsiveKpiGrid(
    items: List<@Composable (Modifier) -> Unit>,
    modifier: Modifier = Modifier,
    compactColumns: Int = 2,
    mediumColumns: Int = 3,
    expandedColumns: Int = 4
) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cols = when {
            maxWidth >= 840.dp -> expandedColumns.coerceAtMost(items.size.coerceAtLeast(1))
            maxWidth >= 600.dp -> mediumColumns.coerceAtMost(items.size.coerceAtLeast(1))
            else -> compactColumns.coerceAtMost(items.size.coerceAtLeast(1))
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.chunked(cols).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { cell ->
                        cell(Modifier.weight(1f))
                    }
                    repeat(cols - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

