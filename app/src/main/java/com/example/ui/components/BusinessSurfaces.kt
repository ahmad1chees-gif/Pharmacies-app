package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme

/**
 * Adaptive Master-Detail container:
 * - On wide screens (>= 840.dp): places master list and detail pane side-by-side.
 * - On narrower screens: shows master only, or detail when [hasDetailSelection] is true.
 */
@Composable
fun MasterDetailPane(
    hasDetailSelection: Boolean,
    masterContent: @Composable () -> Unit,
    detailContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    masterWeight: Float = 0.58f,
    detailWeight: Float = 0.42f
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= 840.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(masterWeight)) { masterContent() }
                Box(modifier = Modifier.weight(detailWeight)) { detailContent() }
            }
        } else {
            if (hasDetailSelection) detailContent() else masterContent()
        }
    }
}

/**
 * Formal document preview surface (invoices, return receipts, PO, GRN, archived forms).
 * Always carries a clear non-legal demo stamp.
 */
@Composable
fun DocumentPreviewSurface(
    documentType: String,
    documentNumber: String,
    dateLabel: String,
    headerSubtitle: String,
    modifier: Modifier = Modifier,
    stampText: String = "مستند تجريبي — غير قانوني",
    content: @Composable ColumnScope.() -> Unit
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = documentType,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.primary
                    )
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                BusinessStatusChip(label = stampText, tone = BusinessStatusTone.WARNING)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extended.subtleSurface, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "الرقم: $documentNumber",
                    style = PharmaNumericStyles.tableAmount,
                    color = scheme.onSurface
                )
                Text(
                    text = "التاريخ: $dateLabel",
                    style = PharmaNumericStyles.tableCell,
                    color = scheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = extended.divider)
            content()
        }
    }
}

@Composable
fun StructuredFormSection(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = extended.divider)
            content()
        }
    }
}

@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false,
    dismissLabel: String = "إلغاء",
    confirmTestTag: String = "confirm_dialog_accept",
    dismissTestTag: String = "confirm_dialog_cancel"
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extended.cardSurface,
        icon = {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = if (isDestructive) extended.critical else extended.warning
            )
        },
        title = {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
        },
        text = {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) extended.critical else scheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(confirmTestTag)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(dismissTestTag)
            ) {
                Text(dismissLabel)
            }
        }
    )
}

@Composable
fun KpiStripCell(
    label: String,
    value: String,
    supportingText: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = 14.dp)
                        .background(accentColor, RoundedCornerShape(2.dp))
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = PharmaNumericStyles.kpiValue,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = supportingText,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.heightIn(min = 76.dp),
            shape = RoundedCornerShape(10.dp),
            color = extended.cardSurface,
            border = BorderStroke(1.dp, extended.divider),
            tonalElevation = 0.dp
        ) { body() }
    } else {
        Surface(
            modifier = modifier.heightIn(min = 76.dp),
            shape = RoundedCornerShape(10.dp),
            color = extended.cardSurface,
            border = BorderStroke(1.dp, extended.divider),
            tonalElevation = 0.dp
        ) { body() }
    }
}
