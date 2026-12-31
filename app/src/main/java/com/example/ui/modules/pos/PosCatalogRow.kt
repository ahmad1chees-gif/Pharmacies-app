package com.example.ui.modules.pos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimMedicine
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaCountPill

/**
 * Wide catalog table row for POS when inner catalog width >= 600.dp.
 * Displays strictly supported medicine fields (P0-3): packName, Rx requirement, and near-expiry alert.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PosCatalogWideRow(
    med: SimMedicine,
    avail: Int,
    inCart: Int,
    isNearExpiry: Boolean,
    onOpenMedicine: (String) -> Unit,
    onOpenInventoryForMedicine: (String) -> Unit,
    onAdd: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.weight(1.9f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = med.tradeName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (inCart > 0) {
                    PharmaCountPill(text = "×$inCart", selected = true)
                }
            }
            Text(
                text = "${med.genericName} • ${med.strength}",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            PosSupportedBadgesRow(
                med = med,
                isNearExpiry = isNearExpiry
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DemoBarcodeCatalog.barcodeFor(med.id)?.let { demoCode ->
                    Text(
                        text = "باركود: $demoCode",
                        style = PharmaNumericStyles.tableCell,
                        color = extended.textTertiary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                IconButton(
                    onClick = { onOpenMedicine(med.id) },
                    modifier = Modifier.testTag("pos_med_info_${med.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Medication,
                        contentDescription = "تفاصيل الدواء ${med.tradeName}",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onOpenInventoryForMedicine(med.id) },
                    modifier = Modifier.testTag("pos_med_inv_${med.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = "دفعات المخزون لـ ${med.tradeName}",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(0.9f),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = SimulationCalculators.formatIqd(med.salePriceIqd),
                style = PharmaNumericStyles.tableAmount,
                fontWeight = FontWeight.Bold,
                color = if (avail > 0) scheme.primary else scheme.onSurfaceVariant
            )
            Text(
                text = "/ ${med.unitSpec.packName}",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier.weight(0.75f),
            contentAlignment = Alignment.CenterEnd
        ) {
            BusinessStatusChip(
                label = avail.toString(),
                tone = when {
                    avail == 0 -> BusinessStatusTone.CRITICAL
                    avail <= med.reorderLevelPacks -> BusinessStatusTone.WARNING
                    else -> BusinessStatusTone.SUCCESS
                }
            )
        }
        Box(
            modifier = Modifier.weight(0.95f),
            contentAlignment = Alignment.CenterEnd
        ) {
            PosAddButton(
                medicineName = med.tradeName,
                availableStock = avail,
                inCartQuantity = inCart,
                showLabel = false,
                testTag = "pos_add_${med.id}",
                onClick = onAdd
            )
        }
    }
}

/**
 * Compact catalog row for POS when inner catalog width < 600.dp.
 * Wraps supported badges cleanly via FlowRow so nothing clips on 360dp phones.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PosCatalogCompactRow(
    med: SimMedicine,
    avail: Int,
    inCart: Int,
    isNearExpiry: Boolean,
    onOpenMedicine: (String) -> Unit,
    onOpenInventoryForMedicine: (String) -> Unit,
    onAdd: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = med.tradeName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (inCart > 0) {
                    PharmaCountPill(text = "×$inCart", selected = true)
                }
            }
            Text(
                text = "${med.genericName} • ${med.strength}",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = SimulationCalculators.formatIqd(med.salePriceIqd),
                        style = PharmaNumericStyles.tableAmount,
                        fontWeight = FontWeight.Bold,
                        color = if (avail > 0) scheme.primary else scheme.onSurfaceVariant
                    )
                    Text(
                        text = "/ ${med.unitSpec.packName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Text(
                    text = "متاح: $avail",
                    style = PharmaNumericStyles.badge,
                    color = when {
                        avail == 0 -> extended.critical
                        avail <= med.reorderLevelPacks -> extended.warning
                        else -> scheme.onSurfaceVariant
                    },
                    maxLines = 1
                )
            }
            PosSupportedBadgesRow(
                med = med,
                isNearExpiry = isNearExpiry
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DemoBarcodeCatalog.barcodeFor(med.id)?.let { demoCode ->
                    Text(
                        text = "باركود: $demoCode",
                        style = PharmaNumericStyles.tableCell,
                        color = extended.textTertiary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                IconButton(
                    onClick = { onOpenMedicine(med.id) },
                    modifier = Modifier.testTag("pos_med_info_${med.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Medication,
                        contentDescription = "تفاصيل الدواء ${med.tradeName}",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onOpenInventoryForMedicine(med.id) },
                    modifier = Modifier.testTag("pos_med_inv_${med.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = "دفعات المخزون لـ ${med.tradeName}",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        PosAddButton(
            medicineName = med.tradeName,
            availableStock = avail,
            inCartQuantity = inCart,
            showLabel = true,
            testTag = "pos_add_${med.id}",
            onClick = onAdd
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PosSupportedBadgesRow(
    med: SimMedicine,
    isNearExpiry: Boolean
) {
    if (!med.requiresPrescription && !isNearExpiry) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (med.requiresPrescription) {
            BusinessStatusChip(
                label = "يتطلب وصفة",
                tone = BusinessStatusTone.CRITICAL,
                modifier = Modifier.testTag("pos_med_rx_badge_${med.id}")
            )
        }
        if (isNearExpiry) {
            BusinessStatusChip(
                label = "قرب انتهاء",
                tone = BusinessStatusTone.WARNING,
                modifier = Modifier.testTag("pos_med_near_expiry_badge_${med.id}")
            )
        }
    }
}
