package com.example.ui.components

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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme

/**
 * Adaptive Master-Detail container:
 * - On wide content panes (>= 720.dp, incl. 1024dp tablets with open 244dp sidebar): places master list and detail pane side-by-side.
 * - On narrower screens: transitions smoothly between master list and detail pane.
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
        if (maxWidth >= 720.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(masterWeight)) { masterContent() }
                Box(modifier = Modifier.weight(detailWeight)) { detailContent() }
            }
        } else {
            AnimatedContent(
                targetState = hasDetailSelection,
                transitionSpec = {
                    fadeIn(tween(PharmaMotion.FAST_MS)) togetherWith fadeOut(tween(PharmaMotion.FAST_MS))
                },
                label = "master_detail_switch"
            ) { showDetail ->
                if (showDetail) detailContent() else masterContent()
            }
        }
    }
}

/**
 * Formal document voucher preview surface (invoices, return receipts, PO, GRN, Rx, reports).
 * Features a signature emerald top accent bar and clear non-legal demo stamp.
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
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.borderStrong.copy(alpha = 0.72f)),
        tonalElevation = PharmaTheme.elevation.focal,
        shadowElevation = PharmaTheme.elevation.floating
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Signature emerald brand bar for vouchers/documents
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(scheme.primary)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = documentType,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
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

                // Crisp two-column metadata band
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PharmaTheme.shapes.small)
                        .background(extended.subtleSurface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("رقم المستند", style = MaterialTheme.typography.labelSmall, color = extended.textTertiary)
                        Text(documentNumber, style = PharmaNumericStyles.tableAmount, color = scheme.onSurface)
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text("التاريخ", style = MaterialTheme.typography.labelSmall, color = extended.textTertiary)
                        Text(dateLabel, style = PharmaNumericStyles.tableCell, color = scheme.onSurface)
                    }
                }

                HorizontalDivider(color = extended.divider)
                content()
            }
        }
    }
}

@Composable
fun StructuredFormSection(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
                trailingContent?.invoke()
            }
            HorizontalDivider(color = extended.divider.copy(alpha = 0.8f))
            content()
        }
    }
}

/**
 * Single source of truth for AlertDialog & ModalBottomSheet surface styling across light and dark themes.
 * Reused by [ConfirmationDialog], [PharmaFormDialog], [PharmaModalBottomSheet], and module migrations in Wave C.
 */
object PharmaSurfaceDefaults {
    val dialogShape: Shape
        @Composable
        @ReadOnlyComposable
        get() = PharmaTheme.shapes.large

    val dialogContainerColor: Color
        @Composable
        @ReadOnlyComposable
        get() = PharmaTheme.extendedColors.elevatedSurface

    val dialogTonalElevation: Dp
        @Composable
        @ReadOnlyComposable
        get() = PharmaTheme.elevation.modal

    val sheetShape: Shape
        @Composable
        @ReadOnlyComposable
        get() = PharmaTheme.shapes.extraLarge

    val sheetContainerColor: Color
        @Composable
        @ReadOnlyComposable
        get() = PharmaTheme.extendedColors.elevatedSurface

    val sheetDragHandleColor: Color
        @Composable
        @ReadOnlyComposable
        get() = PharmaTheme.extendedColors.borderStrong
}

/**
 * Opt-in atmospheric emerald top wash for overview/catalog screens.
 * Intentionally NOT forced onto every module so data-dense forms & ledgers stay calm.
 */
@Composable
fun PharmaAmbientBackdrop(
    modifier: Modifier = Modifier,
    height: Dp = 180.dp
) {
    val glow = PharmaTheme.extendedColors.ambientGlow
    val wash = remember(glow) {
        Brush.verticalGradient(colors = listOf(glow, Color.Transparent))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(wash)
    )
}

/**
 * Unified elevated modal dialog wrapper preserving light/dark contrast, corner radius, and spacing.
 */
@Composable
fun PharmaFormDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = PharmaSurfaceDefaults.dialogShape,
        containerColor = PharmaSurfaceDefaults.dialogContainerColor,
        tonalElevation = PharmaSurfaceDefaults.dialogTonalElevation,
        icon = icon,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton
    )
}

/**
 * Unified elevated modal bottom sheet wrapper with consistent corner radius, surface contrast, and drag handle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PharmaModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    skipPartiallyExpanded: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded),
        shape = PharmaSurfaceDefaults.sheetShape,
        containerColor = PharmaSurfaceDefaults.sheetContainerColor,
        dragHandle = { BottomSheetDefaults.DragHandle(color = PharmaSurfaceDefaults.sheetDragHandleColor) },
        modifier = modifier,
        content = content
    )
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
    val iconBg = if (isDestructive) extended.criticalContainer else extended.warningContainer

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PharmaSurfaceDefaults.dialogShape,
        containerColor = PharmaSurfaceDefaults.dialogContainerColor,
        tonalElevation = PharmaSurfaceDefaults.dialogTonalElevation,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = if (isDestructive) extended.critical else extended.warning,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onSurface)
        },
        text = {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = PharmaTheme.shapes.small,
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
                shape = PharmaTheme.shapes.small,
                border = BorderStroke(1.dp, extended.divider),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(dismissTestTag)
            ) {
                Text(dismissLabel)
            }
        }
    )
}

/**
 * Unified KPI card shared across Dashboard, Analytics, and operational modules.
 * Displays a restrained accent rail or icon badge, crisp tabular value (optionally animated),
 * status line, optional bottom micro-visualization slot, and subtle press feedback.
 */
@Composable
fun KpiStripCell(
    label: String,
    value: String,
    supportingText: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    emoji: String? = null,
    showInfoHint: Boolean = false,
    animateValue: Boolean = false,
    bottomContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val reducedMotion = PharmaTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null && !reducedMotion) PharmaMotion.PRESS_SCALE else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else PharmaMotion.PRESS_MS),
        label = "kpi_press_scale"
    )
    val borderColor = if (isPressed && onClick != null) {
        accentColor.copy(alpha = 0.40f)
    } else {
        extended.divider
    }

    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (emoji != null || icon != null) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(PharmaTheme.shapes.small)
                            .background(accentColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                        } else if (emoji != null) {
                            PharmaEmojiGlyph(
                                emoji = emoji,
                                size = PharmaEmoji.Size.Inline
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 3.dp, height = 14.dp)
                            .background(accentColor, PharmaTheme.shapes.extraSmall)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (showInfoHint) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "عرض التفاصيل",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(1.dp))
            if (animateValue && !reducedMotion) {
                AnimatedContent(
                    targetState = value,
                    transitionSpec = {
                        (fadeIn(tween(PharmaMotion.FAST_MS)) + slideInVertically(tween(PharmaMotion.FAST_MS)) { it / 4 }) togetherWith
                            (fadeOut(tween(PharmaMotion.PRESS_MS)) + slideOutVertically(tween(PharmaMotion.PRESS_MS)) { -it / 4 })
                    },
                    label = "kpi_value_roll"
                ) { displayValue ->
                    Text(
                        text = displayValue,
                        style = PharmaNumericStyles.kpiValue,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = value,
                    style = PharmaNumericStyles.kpiValue,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = supportingText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (bottomContent != null) {
                Spacer(modifier = Modifier.height(2.dp))
                bottomContent()
            }
        }
    }

    val scaledModifier = modifier
        .heightIn(min = 84.dp)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = scaledModifier,
            shape = PharmaTheme.shapes.medium,
            color = extended.cardSurface,
            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, borderColor),
            tonalElevation = PharmaTheme.elevation.focal,
            shadowElevation = PharmaTheme.elevation.focal
        ) { body() }
    } else {
        Surface(
            modifier = scaledModifier,
            shape = PharmaTheme.shapes.medium,
            color = extended.cardSurface,
            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
            tonalElevation = PharmaTheme.elevation.card
        ) { body() }
    }
}
