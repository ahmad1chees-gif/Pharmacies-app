package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme

enum class BusinessStatusTone {
    NEUTRAL,
    SUCCESS,
    WARNING,
    CRITICAL,
    INFO
}

@Composable
fun BusinessStatusChip(
    label: String,
    tone: BusinessStatusTone,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val (bg, fg, borderAlpha) = when (tone) {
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
        border = BorderStroke(0.5.dp, borderAlpha.copy(alpha = if (tone == BusinessStatusTone.NEUTRAL) 0.9f else 0.30f))
    ) {
        Text(
            text = label,
            style = PharmaNumericStyles.badge,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun DemoDataIndicator(
    modifier: Modifier = Modifier,
    label: String = "DEMO MODE",
    onClick: (() -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(extended.warning)
            )
            Text(
                text = label,
                style = PharmaNumericStyles.badge,
                color = extended.onWarningContainer,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.heightIn(min = 48.dp),
            shape = CircleShape,
            color = extended.warningContainer.copy(alpha = 0.85f),
            contentColor = extended.onWarningContainer,
            border = BorderStroke(1.dp, extended.warning.copy(alpha = 0.28f)),
            tonalElevation = PharmaTheme.elevation.flat
        ) {
            Box(contentAlignment = Alignment.Center) { content() }
        }
    } else {
        Surface(
            modifier = modifier,
            shape = CircleShape,
            color = extended.warningContainer.copy(alpha = 0.85f),
            contentColor = extended.onWarningContainer,
            border = BorderStroke(1.dp, extended.warning.copy(alpha = 0.28f)),
            tonalElevation = PharmaTheme.elevation.flat
        ) {
            content()
        }
    }
}

@Composable
fun TableToolbar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    searchPlaceholder: String,
    resultCountText: String,
    modifier: Modifier = Modifier,
    filterOptions: List<Pair<String, String>> = emptyList(),
    selectedFilterKey: String? = null,
    onSelectFilter: ((String) -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    searchTag: String = "table_search_input"
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(extended.cardSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        searchPlaceholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "مسح البحث",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                shape = PharmaTheme.shapes.small,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = extended.borderStrong.copy(alpha = 0.65f),
                    focusedContainerColor = extended.cardSurface,
                    unfocusedContainerColor = extended.subtleSurface.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag(searchTag)
            )
            PharmaCountPill(text = resultCountText)
            trailingAction?.invoke()
        }

        if (filterOptions.isNotEmpty() && onSelectFilter != null) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filterOptions, key = { it.first }) { (key, label) ->
                    val selected = key == selectedFilterKey
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(key) },
                        label = {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        shape = PharmaTheme.shapes.small,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = extended.divider,
                            selectedBorderColor = scheme.primary.copy(alpha = 0.35f)
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = extended.cardSurface,
                            selectedContainerColor = extended.successContainer,
                            selectedLabelColor = scheme.primary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
    }
}

data class PharmaTableColumn<T>(
    val header: String,
    val weight: Float = 1f,
    val alignEnd: Boolean = false,
    val content: @Composable (T) -> Unit
)

/**
 * Adaptive Premium Healthcare SaaS business data table:
 * - On medium/wide widths (>= 600.dp): crisp sunken column header band + hairline rows with hover/press feedback.
 * - On compact phone widths (< 600.dp): dense two-line operational rows with comfortable spacing.
 */
@Composable
fun <T> PharmaDataTable(
    items: List<T>,
    columns: List<PharmaTableColumn<T>>,
    keyOf: (T) -> Any,
    compactRowContent: @Composable (T) -> Unit,
    modifier: Modifier = Modifier,
    emptyTitle: String = "لا توجد سجلات مطابقة",
    emptyMessage: String = "جرّب تعديل نص البحث أو مسح المرشحات.",
    selectedKey: Any? = null,
    onRowClick: ((T) -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        tonalElevation = PharmaTheme.elevation.card
    ) {
        if (items.isEmpty()) {
            EmptyState(
                title = emptyTitle,
                message = emptyMessage,
                modifier = Modifier.padding(28.dp)
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useTableGrid = maxWidth >= 600.dp
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (useTableGrid) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(extended.subtleSurface)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            columns.forEach { col ->
                                Text(
                                    text = col.header,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = if (col.alignEnd) TextAlign.End else TextAlign.Start,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(col.weight)
                                )
                            }
                        }
                        HorizontalDivider(color = extended.borderStrong.copy(alpha = 0.55f))
                    }

                    items.forEachIndexed { index, item ->
                        val isSelected = selectedKey != null && keyOf(item) == selectedKey
                        val interactionSource = remember { MutableInteractionSource() }
                        val hovered by interactionSource.collectIsHoveredAsState()
                        val rowBg = when {
                            isSelected -> scheme.primaryContainer.copy(alpha = 0.55f)
                            hovered && onRowClick != null -> extended.hoverSurface.copy(alpha = 0.6f)
                            index % 2 == 1 -> extended.subtleSurface.copy(alpha = 0.25f)
                            else -> extended.cardSurface
                        }
                        val clickMod = if (onRowClick != null) {
                            Modifier
                                .hoverable(interactionSource)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(),
                                    onClick = { onRowClick(item) }
                                )
                        } else Modifier
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .heightIn(min = 50.dp)
                                .then(clickMod)
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (useTableGrid) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    columns.forEach { col ->
                                        Box(
                                            modifier = Modifier.weight(col.weight),
                                            contentAlignment = if (col.alignEnd) Alignment.CenterEnd else Alignment.CenterStart
                                        ) {
                                            col.content(item)
                                        }
                                    }
                                }
                            } else {
                                compactRowContent(item)
                            }
                        }
                        if (index < items.lastIndex) {
                            HorizontalDivider(color = extended.divider.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    emoji: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(extended.subtleSurface),
            contentAlignment = Alignment.Center
        ) {
            if (emoji != null) {
                PharmaEmojiGlyph(
                    emoji = emoji,
                    size = PharmaEmoji.Size.Empty
                )
            } else {
                Icon(
                    imageVector = icon ?: Icons.Outlined.Inbox,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = scheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onAction,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}
