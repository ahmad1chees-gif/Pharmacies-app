package com.example.ui.modules.pos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaCountPill
import com.example.ui.components.PharmaInlineBanner

/**
 * Two-step progress toggle separating CART review from CHECKOUT tender details.
 * Preserves >= 48.dp touch targets and respects RTL layout order.
 */
@Composable
fun PosCheckoutStepBar(
    activeStep: String,
    cartEnabled: Boolean,
    onSelectStep: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val isCart = activeStep != "CHECKOUT"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pos_checkout_step_bar"),
        shape = PharmaTheme.shapes.small,
        color = extended.subtleSurface.copy(alpha = 0.75f),
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        tonalElevation = PharmaTheme.elevation.flat
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepTabButton(
                label = "1. مراجعة السلة",
                isSelected = isCart,
                enabled = true,
                testTag = "pos_step_cart",
                activeContainer = scheme.primaryContainer,
                activeContent = scheme.primary,
                inactiveContent = scheme.onSurfaceVariant,
                onClick = { onSelectStep("CART") },
                modifier = Modifier.weight(1f)
            )
            StepTabButton(
                label = "2. إتمام الدفع",
                isSelected = !isCart,
                enabled = cartEnabled,
                testTag = "pos_step_checkout",
                activeContainer = scheme.primaryContainer,
                activeContent = scheme.primary,
                inactiveContent = scheme.onSurfaceVariant,
                onClick = { onSelectStep("CHECKOUT") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StepTabButton(
    label: String,
    isSelected: Boolean,
    enabled: Boolean,
    testTag: String,
    activeContainer: Color,
    activeContent: Color,
    inactiveContent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = PharmaTheme.shapes.small,
        color = if (isSelected) activeContainer else Color.Transparent,
        border = if (isSelected) {
            BorderStroke(1.dp, scheme.primary.copy(alpha = 0.45f))
        } else null,
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics { selected = isSelected }
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    !enabled -> inactiveContent.copy(alpha = 0.45f)
                    isSelected -> activeContent
                    else -> inactiveContent
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact checkout summary replacing duplicated cart lines inside Step 2 (CHECKOUT).
 * Strictly reads totals from SimulationSelectors.cartTotals(state).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosCheckoutSummaryStrip(
    distinctItemsCount: Int,
    totalUnitsCount: Int,
    subtotalIqd: Int,
    discountPercent: Int,
    discountIqd: Int,
    netTotalIqd: Int,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pos_checkout_summary_strip"),
        shape = PharmaTheme.shapes.medium,
        color = scheme.primaryContainer.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.30f)),
        tonalElevation = PharmaTheme.elevation.flat
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                PharmaCountPill(
                    text = "الأصناف: $distinctItemsCount",
                    selected = distinctItemsCount > 0,
                    modifier = Modifier.testTag("pos_checkout_distinct_count")
                )
                PharmaCountPill(
                    text = "الكمية الإجمالية: $totalUnitsCount عبوة",
                    selected = totalUnitsCount > 0,
                    tone = BusinessStatusTone.INFO,
                    modifier = Modifier.testTag("pos_checkout_total_units")
                )
                if (discountIqd > 0) {
                    PharmaCountPill(
                        text = "خصم $discountPercent% (-${SimulationCalculators.formatIqd(discountIqd)})",
                        selected = true,
                        tone = BusinessStatusTone.WARNING,
                        modifier = Modifier.testTag("pos_checkout_discount_pill")
                    )
                }
            }
            if (discountIqd > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "المجموع الفرعي",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                    Text(
                        text = SimulationCalculators.formatIqd(subtotalIqd),
                        style = PharmaNumericStyles.tableCell,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(
                thickness = PharmaTheme.elevation.hairlineWidth,
                color = extended.divider
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الإجمالي النهائي المطلوب",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    text = SimulationCalculators.formatIqd(netTotalIqd),
                    style = PharmaNumericStyles.kpiHero,
                    color = scheme.primary,
                    modifier = Modifier.testTag("pos_net_total")
                )
            }
        }
    }
}

/**
 * Illustrative-only cash tender preview for CASH mode in CHECKOUT.
 * Never mutates engine state, never creates ledger entries, and always reads netTotalIqd directly.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosCashTenderPreviewCard(
    netTotalIqd: Int,
    cashReceivedDraft: String,
    onCashReceivedChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val hasInput = cashReceivedDraft.isNotBlank()
    val receivedIqd = cashReceivedDraft.toIntOrNull() ?: 0
    val deltaIqd = receivedIqd - netTotalIqd
    val round5k = if (netTotalIqd > 0) ((netTotalIqd + 4_999) / 5_000) * 5_000 else 0
    val round10k = if (netTotalIqd > 0) ((netTotalIqd + 9_999) / 10_000) * 10_000 else 0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pos_cash_tender_card"),
        shape = PharmaTheme.shapes.medium,
        color = extended.subtleSurface.copy(alpha = 0.50f),
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        tonalElevation = PharmaTheme.elevation.flat
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Payments,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "المبلغ النقدي المستلم والباقي (توضيحي)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedTextField(
                value = cashReceivedDraft,
                onValueChange = { raw ->
                    onCashReceivedChange(raw.filter(Char::isDigit).take(9))
                },
                label = { Text("المبلغ المستلم (IQD)") },
                placeholder = { Text(SimulationCalculators.formatIqd(netTotalIqd)) },
                supportingText = {
                    Text(
                        text = if (hasInput) {
                            "المستلم: ${SimulationCalculators.formatIqd(receivedIqd)}"
                        } else {
                            "اختياري للعرض التوضيحي فقط — اتركه فارغاً أو أدخل المبلغ لحساب الباقي."
                        },
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                singleLine = true,
                textStyle = PharmaNumericStyles.tableAmount,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pos_cash_received_input")
            )
            val iqdPresets = listOf(1_000, 5_000, 10_000, 25_000, 50_000)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (netTotalIqd > 0) {
                    FilterChip(
                        selected = cashReceivedDraft == netTotalIqd.toString(),
                        onClick = { onCashReceivedChange(netTotalIqd.toString()) },
                        label = { Text("المبلغ الدقيق", style = MaterialTheme.typography.labelSmall) },
                        shape = PharmaTheme.shapes.small,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scheme.primaryContainer,
                            selectedLabelColor = scheme.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = cashReceivedDraft == netTotalIqd.toString(),
                            borderColor = extended.divider,
                            selectedBorderColor = scheme.primary.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pos_cash_exact_chip")
                    )
                }
                if (round5k > netTotalIqd && round5k !in iqdPresets) {
                    FilterChip(
                        selected = cashReceivedDraft == round5k.toString(),
                        onClick = { onCashReceivedChange(round5k.toString()) },
                        label = {
                            Text(
                                SimulationCalculators.formatIqd(round5k),
                                style = PharmaNumericStyles.badge
                            )
                        },
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                if (round10k > netTotalIqd && round10k != round5k && round10k !in iqdPresets) {
                    FilterChip(
                        selected = cashReceivedDraft == round10k.toString(),
                        onClick = { onCashReceivedChange(round10k.toString()) },
                        label = {
                            Text(
                                SimulationCalculators.formatIqd(round10k),
                                style = PharmaNumericStyles.badge
                            )
                        },
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                if (hasInput) {
                    FilterChip(
                        selected = false,
                        onClick = { onCashReceivedChange("") },
                        label = { Text("مسح", style = MaterialTheme.typography.labelSmall) },
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pos_cash_clear_chip")
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "فئات نقدية سريعة (د.ع)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pos_cash_iqd_presets"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    iqdPresets.forEach { preset ->
                        val selected = cashReceivedDraft == preset.toString()
                        val presetLabel = "%,d".format(java.util.Locale.US, preset)
                        FilterChip(
                            selected = selected,
                            onClick = { onCashReceivedChange(preset.toString()) },
                            label = {
                                Text(
                                    text = presetLabel,
                                    style = PharmaNumericStyles.badge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            shape = PharmaTheme.shapes.small,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primaryContainer,
                                selectedLabelColor = scheme.primary,
                                containerColor = extended.cardSurface,
                                labelColor = scheme.onSurface
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = extended.divider,
                                selectedBorderColor = scheme.primary.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pos_cash_preset_$preset")
                        )
                    }
                }
            }
            if (hasInput) {
                val (labelText, amountText, toneBg, toneFg) = if (deltaIqd >= 0) {
                    Quad(
                        "الباقي للعميل (توضيحي)",
                        SimulationCalculators.formatIqd(deltaIqd),
                        extended.successContainer.copy(alpha = 0.65f),
                        extended.onSuccessContainer
                    )
                } else {
                    Quad(
                        "المتبقي عن الصافي (توضيحي)",
                        SimulationCalculators.formatIqd(-deltaIqd),
                        extended.warningContainer.copy(alpha = 0.72f),
                        extended.onWarningContainer
                    )
                }
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = toneBg,
                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, toneFg.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pos_cash_change_preview")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = toneFg
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = amountText,
                            style = PharmaNumericStyles.kpiValue,
                            color = toneFg,
                            modifier = Modifier.testTag("pos_cash_change_amount")
                        )
                    }
                }
            }
            PharmaInlineBanner(
                message = "حاسبة توضيحية للعرض التجريبي فقط — لا تنشئ قيوداً مالية إضافية ولا تغيّر إجمالي الفاتورة.",
                tone = BusinessStatusTone.INFO,
                modifier = Modifier.testTag("pos_cash_preview_disclaimer")
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
