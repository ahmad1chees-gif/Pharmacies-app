package com.example.ui.modules.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimStockMovementType
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.StructuredFormSection

/**
 * Interactive Shelf Stocktake & Variance Adjustment tab for V7.
 * Dispatches [SimulationAction.ApplyStocktakeAdjustment] updating live batch qty,
 * stockMovements, and auditEntries strictly in-memory.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InventoryStocktakeSection(
    state: SimulationState,
    medNameById: Map<String, String>,
    onDispatch: (SimulationAction) -> SimActionResult,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    val sortableBatches = remember(state.batches) {
        state.batches.sortedBy { it.daysToExpiry }
    }
    var selectedBatchId by rememberSaveable {
        mutableStateOf(sortableBatches.firstOrNull()?.id.orEmpty())
    }
    val activeBatch = remember(sortableBatches, selectedBatchId) {
        sortableBatches.firstOrNull { it.id == selectedBatchId } ?: sortableBatches.firstOrNull()
    }
    var countedText by rememberSaveable(activeBatch?.id) {
        mutableStateOf(activeBatch?.availableQty?.toString() ?: "0")
    }
    var reasonText by rememberSaveable(activeBatch?.id) { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val countedQty = countedText.toIntOrNull()
    val variance = if (activeBatch != null && countedQty != null) {
        countedQty - activeBatch.availableQty
    } else null

    val recentAdjustments = remember(state.stockMovements) {
        state.stockMovements
            .filter { it.type == SimStockMovementType.STOCKTAKE_ADJUST }
            .reversed()
            .take(5)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("inv_stocktake_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PharmaInlineBanner(
            message = "معاينة جرد الرفوف والتسوية (تجريبي في الذاكرة) — يعدّل الرصيد المتاح للدفعة المختارة ويضيف قيداً فورياً في سجل الحركات والتدقيق.",
            tone = BusinessStatusTone.INFO
        )

        StructuredFormSection(
            title = "اختيار الدفعة وتسجيل العدّ الفعلي",
            subtitle = "اختر دفعة من القائمة وأدخل الكمية المعدودة على الرف"
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sortableBatches.take(10).forEach { batch ->
                    val selected = batch.id == activeBatch?.id
                    val medLabel = medNameById[batch.medicineId]?.substringBefore(" ") ?: batch.batchNumber
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedBatchId = batch.id
                            countedText = batch.availableQty.toString()
                            reasonText = ""
                            localError = null
                        },
                        label = {
                            Text(
                                text = "${batch.batchNumber} ($medLabel)",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scheme.primaryContainer,
                            selectedLabelColor = scheme.primary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("inv_stocktake_batch_${batch.batchNumber}")
                    )
                }
            }

            if (activeBatch != null) {
                val medName = medNameById[activeBatch.medicineId] ?: activeBatch.batchNumber
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.subtleSurface.copy(alpha = 0.7f),
                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${activeBatch.batchNumber} • $medName",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "انتهاء: ${activeBatch.expiryDateLabel} • الرصيد المتاح المسجل: ${activeBatch.availableQty} علبة",
                                style = PharmaNumericStyles.tableCell,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        if (variance != null) {
                            val (label, tone) = when {
                                variance == 0 -> "مطابق (0)" to BusinessStatusTone.SUCCESS
                                variance > 0 -> "زيادة (+$variance)" to BusinessStatusTone.INFO
                                else -> "عجز ($variance)" to BusinessStatusTone.CRITICAL
                            }
                            BusinessStatusChip(
                                label = label,
                                tone = tone,
                                modifier = Modifier.testTag("inv_stocktake_variance_chip")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = countedText,
                    onValueChange = {
                        countedText = it.filter(Char::isDigit)
                        localError = null
                    },
                    label = { Text("الكمية المعدودة فعلياً (علبة)") },
                    singleLine = true,
                    textStyle = PharmaNumericStyles.tableAmount,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inv_stocktake_qty_input")
                )

                OutlinedTextField(
                    value = reasonText,
                    onValueChange = { reasonText = it },
                    label = { Text("سبب التسوية / ملاحظة الجرد") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inv_stocktake_reason_input")
                )

                if (localError != null) {
                    Text(
                        text = localError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.critical
                    )
                }

                Button(
                    onClick = {
                        val qty = countedText.toIntOrNull()
                        if (qty == null || qty < 0) {
                            localError = "أدخل كمية صحيحة غير سالبة."
                            return@Button
                        }
                        val res = onDispatch(
                            SimulationAction.ApplyStocktakeAdjustment(
                                eventId = "ui_stocktake_${activeBatch.id}_${System.nanoTime()}",
                                batchId = activeBatch.id,
                                countedAvailableQty = qty,
                                reason = reasonText
                            )
                        )
                        when (res) {
                            is SimActionResult.Accepted -> {
                                localError = null
                                reasonText = ""
                            }
                            is SimActionResult.Rejected -> localError = res.reasonAr
                        }
                    },
                    enabled = variance != null && variance != 0,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("inv_stocktake_apply_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("اعتماد تسوية الجرد", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (recentAdjustments.isNotEmpty()) {
            StructuredFormSection(
                title = "آخر تسويات الجرد في الجلسة (${recentAdjustments.size})",
                subtitle = "حركات فعلية مضافة إلى سجل المخزون والتدقيق"
            ) {
                recentAdjustments.forEach { mov ->
                    val signed = if (mov.quantityDelta > 0) "+${mov.quantityDelta}" else mov.quantityDelta.toString()
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = extended.subtleSurface.copy(alpha = 0.5f),
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "دفعة ${mov.batchNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = mov.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BusinessStatusChip(
                                label = "$signed علبة",
                                tone = if (mov.quantityDelta >= 0) BusinessStatusTone.INFO else BusinessStatusTone.WARNING
                            )
                        }
                    }
                }
            }
        }
    }
}
