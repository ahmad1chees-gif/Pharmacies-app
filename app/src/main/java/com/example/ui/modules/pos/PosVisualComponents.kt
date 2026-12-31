package com.example.ui.modules.pos

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimShift
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaBarSegment
import com.example.ui.components.PharmaCountPill
import com.example.ui.components.PharmaEmoji
import com.example.ui.components.PharmaResponsiveKpiGrid
import com.example.ui.components.PharmaStackedSegmentBar

/**
 * Compact live shift & cart context strip placed under the POS tab bar.
 * Gives the cashier immediate visibility into shift readiness without adding clutter.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosShiftStatusStrip(
    activeShift: SimShift?,
    invoiceCount: Int,
    cartItemCount: Int,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val isShiftOpen = activeShift != null
    val statusColor = if (isShiftOpen) extended.success else extended.warning
    val statusBg = if (isShiftOpen) extended.successContainer.copy(alpha = 0.55f) else extended.warningContainer.copy(alpha = 0.65f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pos_shift_status_strip"),
        shape = PharmaTheme.shapes.small,
        color = statusBg,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, statusColor.copy(alpha = 0.24f)),
        tonalElevation = PharmaTheme.elevation.flat
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isShiftOpen) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (isShiftOpen) extended.onSuccessContainer else extended.onWarningContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = activeShift?.let { "${it.labelAr} • ${it.shiftCode} • ${it.pharmacistName}" }
                        ?: "لا توجد وردية مفتوحة — يمكنك تجهيز السلة ثم فتح وردية لإتمام البيع",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isShiftOpen) extended.onSuccessContainer else extended.onWarningContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PharmaCountPill(
                    text = "فواتير: $invoiceCount",
                    tone = BusinessStatusTone.INFO
                )
                if (cartItemCount > 0) {
                    PharmaCountPill(
                        text = "عبوات بالسلة: $cartItemCount",
                        selected = true
                    )
                }
            }
        }
    }
}

/**
 * Tactile, press-scaled POS add-to-cart button that reflects whether the item is already
 * in the active cart without hiding stock availability. Always preserves >= 48.dp height.
 */
@Composable
fun PosAddButton(
    medicineName: String,
    availableStock: Int,
    inCartQuantity: Int,
    showLabel: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && availableStock > 0 && !reducedMotion) PharmaMotion.PRESS_SCALE else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else PharmaMotion.PRESS_MS),
        label = "pos_add_press_scale"
    )
    val inCart = inCartQuantity > 0
    val containerColor = when {
        availableStock <= 0 -> extended.subtleSurface
        inCart -> scheme.primaryContainer
        else -> scheme.primary
    }
    val contentColor = when {
        availableStock <= 0 -> extended.textTertiary
        inCart -> scheme.primary
        else -> scheme.onPrimary
    }

    Button(
        onClick = onClick,
        enabled = availableStock > 0,
        interactionSource = interactionSource,
        shape = PharmaTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = extended.subtleSurface,
            disabledContentColor = extended.textTertiary
        ),
        border = if (inCart && availableStock > 0) {
            BorderStroke(1.dp, scheme.primary.copy(alpha = 0.45f))
        } else null,
        contentPadding = PaddingValues(horizontal = if (showLabel) 12.dp else 10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Outlined.AddShoppingCart,
            contentDescription = if (inCart) "إضافة وحدة أخرى من $medicineName" else "إضافة $medicineName",
            modifier = Modifier.size(18.dp)
        )
        if (showLabel) {
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (inCart) "أضف (×$inCartQuantity)" else "أضف",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        } else if (inCart) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = "×$inCartQuantity",
                style = PharmaNumericStyles.badge,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/**
 * Focal emerald-tinted summary container at the bottom of the POS cart panel.
 * Displays subtotal, discount deduction, and animated tabular net total (`pos_net_total`).
 */
@Composable
fun PosCartSummaryTotalBox(
    subtotalIqd: Int,
    discountPercent: Int,
    discountIqd: Int,
    netTotalIqd: Int,
    modifier: Modifier = Modifier,
    distinctItemsCount: Int? = null,
    totalUnitsCount: Int? = null
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion
    val bgBrush = remember(scheme, extended) {
        Brush.verticalGradient(
            colors = listOf(
                scheme.primaryContainer.copy(alpha = 0.55f),
                extended.subtleSurface.copy(alpha = 0.75f)
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pos_cart_total_box"),
        shape = PharmaTheme.shapes.medium,
        color = Color.Transparent,
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.30f)),
        tonalElevation = PharmaTheme.elevation.flat
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (distinctItemsCount != null && totalUnitsCount != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الأصناف: $distinctItemsCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.testTag("pos_cart_summary_distinct")
                    )
                    Text(
                        text = "الكمية الإجمالية: $totalUnitsCount عبوة",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.testTag("pos_cart_summary_units")
                    )
                }
                HorizontalDivider(
                    thickness = PharmaTheme.elevation.hairlineWidth,
                    color = scheme.primary.copy(alpha = 0.16f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("المجموع الفرعي", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                Text(
                    text = SimulationCalculators.formatIqd(subtotalIqd),
                    style = PharmaNumericStyles.tableAmount,
                    color = scheme.onSurface,
                    modifier = Modifier.testTag("pos_cart_subtotal")
                )
            }
            if (discountIqd > 0) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الخصم ($discountPercent%)", style = MaterialTheme.typography.bodySmall, color = extended.warning)
                    Text(
                        text = "-${SimulationCalculators.formatIqd(discountIqd)}",
                        style = PharmaNumericStyles.tableAmount,
                        color = extended.warning,
                        modifier = Modifier.testTag("pos_cart_discount_amount")
                    )
                }
            }
            HorizontalDivider(
                thickness = PharmaTheme.elevation.hairlineWidth,
                color = scheme.primary.copy(alpha = 0.22f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الإجمالي النهائي",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                val formattedNet = SimulationCalculators.formatIqd(netTotalIqd)
                if (!reducedMotion) {
                    AnimatedContent(
                        targetState = formattedNet,
                        transitionSpec = {
                            (fadeIn(tween(PharmaMotion.FAST_MS)) + slideInVertically(tween(PharmaMotion.FAST_MS)) { it / 3 }) togetherWith
                                (fadeOut(tween(PharmaMotion.PRESS_MS)) + slideOutVertically(tween(PharmaMotion.PRESS_MS)) { -it / 3 })
                        },
                        label = "pos_net_total_roll"
                    ) { value ->
                        Text(
                            text = value,
                            style = PharmaNumericStyles.kpiHero,
                            color = scheme.primary,
                            modifier = Modifier.testTag("pos_net_total")
                        )
                    }
                } else {
                    Text(
                        text = formattedNet,
                        style = PharmaNumericStyles.kpiHero,
                        color = scheme.primary,
                        modifier = Modifier.testTag("pos_net_total")
                    )
                }
            }
        }
    }
}

/**
 * Proportional visual allocation bar for SPLIT payments reusing [PharmaStackedSegmentBar].
 * Displays Cash (emerald), Card (info blue), Credit (amber), and any unallocated gap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosSplitAllocationBar(
    netTotalIqd: Int,
    cashIqd: Int,
    cardIqd: Int,
    creditIqd: Int,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val remaining = (netTotalIqd - (cashIqd + cardIqd + creditIqd)).coerceAtLeast(0)
    val segments = remember(cashIqd, cardIqd, creditIqd, remaining, extended) {
        buildList {
            if (cashIqd > 0) add(PharmaBarSegment(cashIqd.toLong(), extended.success, "نقد"))
            if (cardIqd > 0) add(PharmaBarSegment(cardIqd.toLong(), extended.info, "بطاقة"))
            if (creditIqd > 0) add(PharmaBarSegment(creditIqd.toLong(), extended.warning, "ذمم"))
            if (remaining > 0) add(PharmaBarSegment(remaining.toLong(), extended.divider, "متبقٍ"))
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pos_split_allocation_bar"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PharmaStackedSegmentBar(segments = segments, height = 8.dp)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val denom = (cashIqd + cardIqd + creditIqd).coerceAtLeast(netTotalIqd).coerceAtLeast(1)
            SplitLegendDot("نقد", extended.success, (cashIqd * 100L / denom).toInt())
            SplitLegendDot("بطاقة", extended.info, (cardIqd * 100L / denom).toInt())
            SplitLegendDot("ذمم", extended.warning, (creditIqd * 100L / denom).toInt())
        }
    }
}

@Composable
private fun SplitLegendDot(label: String, color: Color, sharePercent: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label ($sharePercent%)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Semantic emoji for each [SimPaymentMode].
 */
fun paymentModeEmoji(mode: SimPaymentMode): String = PharmaEmoji.forPaymentMode(mode)

/**
 * Crisp animated completion seal at the top of the issued receipt sheet.
 * Honors [PharmaTheme.reducedMotion] cleanly.
 */
@Composable
fun PosReceiptHeaderSuccess(
    invoiceNumber: String,
    paymentLabel: String,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion
    val sealScale = remember { Animatable(if (reducedMotion) 1f else 0.72f) }
    LaunchedEffect(invoiceNumber, reducedMotion) {
        if (reducedMotion) {
            sealScale.snapTo(1f)
        } else {
            sealScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = PharmaMotion.SPRING_STIFFNESS_MED_LOW
                )
            )
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .graphicsLayer {
                    scaleX = sealScale.value
                    scaleY = sealScale.value
                }
                .clip(CircleShape)
                .background(extended.successContainer)
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = "تم إصدار الإيصال",
                tint = extended.onSuccessContainer,
                modifier = Modifier.size(26.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "تم إصدار الإيصال التجريبي",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$invoiceNumber • $paymentLabel",
                style = PharmaNumericStyles.tableCell,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        BusinessStatusChip("مكتملة", BusinessStatusTone.SUCCESS)
    }
}

/**
 * Compact 3-cell summary strip for the POS Invoices & Returns tab.
 */
@Composable
fun PosInvoicesSummaryHeader(
    invoiceCount: Int,
    netSalesIqd: Int,
    returnCount: Int,
    refundTotalIqd: Int,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    PharmaResponsiveKpiGrid(
        modifier = modifier.testTag("pos_invoices_summary_grid"),
        compactColumns = 2,
        mediumColumns = 3,
        expandedColumns = 3,
        items = listOf(
            { mod ->
                KpiStripCell(
                    label = "الفواتير المسجلة",
                    value = "$invoiceCount فاتورة",
                    supportingText = "إجمالي السجل التجريبي",
                    accentColor = scheme.primary,
                    icon = Icons.Outlined.ReceiptLong,
                    modifier = mod
                )
            },
            { mod ->
                KpiStripCell(
                    label = "صافي مبيعات الفواتير",
                    value = SimulationCalculators.formatIqd(netSalesIqd),
                    supportingText = "بعد الخصم (بدون طرح المرتجع)",
                    accentColor = extended.info,
                    icon = Icons.Outlined.Payments,
                    modifier = mod
                )
            },
            { mod ->
                KpiStripCell(
                    label = "المرتجعات المسجلة",
                    value = "$returnCount مرتجع",
                    supportingText = "الإجمالي: ${SimulationCalculators.formatIqd(refundTotalIqd)}",
                    accentColor = if (returnCount > 0) extended.critical else scheme.primary,
                    icon = Icons.AutoMirrored.Outlined.AssignmentReturn,
                    modifier = mod
                )
            }
        )
    )
}
