package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    val (bg, fg) = when (tone) {
        BusinessStatusTone.SUCCESS -> extended.successContainer to extended.onSuccessContainer
        BusinessStatusTone.WARNING -> extended.warningContainer to extended.onWarningContainer
        BusinessStatusTone.CRITICAL -> extended.criticalContainer to extended.onCriticalContainer
        BusinessStatusTone.INFO -> scheme.primaryContainer to scheme.onPrimaryContainer
        BusinessStatusTone.NEUTRAL -> extended.subtleSurface to scheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
        contentColor = fg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(extended.warning)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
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
            shape = RoundedCornerShape(50),
            color = extended.warningContainer,
            contentColor = extended.onWarningContainer,
            border = BorderStroke(1.dp, extended.warning.copy(alpha = 0.35f)),
            tonalElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) { content() }
        }
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(50),
            color = extended.warningContainer,
            contentColor = extended.onWarningContainer,
            border = BorderStroke(1.dp, extended.warning.copy(alpha = 0.35f)),
            tonalElevation = 0.dp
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
                placeholder = { Text(searchPlaceholder, style = MaterialTheme.typography.bodySmall, maxLines = 1) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "مسح البحث", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag(searchTag)
            )
            Text(
                text = resultCountText,
                style = PharmaNumericStyles.tableCell,
                color = scheme.onSurfaceVariant,
                maxLines = 1
            )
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
                        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = extended.successContainer,
                            selectedLabelColor = scheme.primary
                        )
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
 * Adaptive business data table:
 * - On medium/wide widths (>= 600.dp): crisp header band + multi-column aligned rows with hairlines.
 * - On compact phone widths (< 600.dp): dense two-line operational rows without heavy nested cards.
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
    onRowClick: ((T) -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = extended.cardSurface,
        border = BorderStroke(1.dp, extended.divider),
        tonalElevation = 0.dp
    ) {
        if (items.isEmpty()) {
            EmptyState(
                title = emptyTitle,
                message = emptyMessage,
                modifier = Modifier.padding(24.dp)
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
                                .padding(horizontal = 12.dp, vertical = 9.dp),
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
                        HorizontalDivider(color = extended.divider)
                    }

                    items.forEachIndexed { index, item ->
                        val rowBg = if (index % 2 == 1) extended.subtleSurface.copy(alpha = 0.35f) else extended.cardSurface
                        val clickMod = if (onRowClick != null) {
                            Modifier.clickable { onRowClick(item) }
                        } else Modifier
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .heightIn(min = 48.dp)
                                .then(clickMod)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            HorizontalDivider(color = extended.divider)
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
    icon: ImageVector = Icons.Filled.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = scheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(36.dp)
        )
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
            OutlinedButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(actionLabel)
            }
        }
    }
}
