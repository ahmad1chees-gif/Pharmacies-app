package com.example.ui.modules.purchasing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.MoveToInbox
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimGoodsReceipt
import com.example.simulation.model.SimPurchaseOrderLine
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimSupplierInvoicePaymentStatus
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaBarSegment
import com.example.ui.components.PharmaEmoji
import com.example.ui.components.PharmaResponsiveKpiGrid
import com.example.ui.components.PharmaStackedSegmentBar
import com.example.ui.modules.inventory.BatchExpiryBadge
import com.example.ui.modules.inventory.BucketLegendDot

fun poTone(status: SimPurchaseOrderStatus): BusinessStatusTone = when (status) {
    SimPurchaseOrderStatus.RECEIVED, SimPurchaseOrderStatus.INVOICED -> BusinessStatusTone.SUCCESS
    SimPurchaseOrderStatus.ORDERED, SimPurchaseOrderStatus.PARTIALLY_RECEIVED -> BusinessStatusTone.WARNING
    SimPurchaseOrderStatus.CANCELLED -> BusinessStatusTone.CRITICAL
    SimPurchaseOrderStatus.DRAFT -> BusinessStatusTone.NEUTRAL
}

fun poStatusEmoji(status: SimPurchaseOrderStatus): String =
    PharmaEmoji.forPurchaseOrderStatus(status)

/**
 * Status badge pairing vector icon + semantic color + Arabic text label (never color alone).
 */
@Composable
fun PurchasingIconStatusPill(
    label: String,
    icon: ImageVector,
    tone: BusinessStatusTone,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val (bg, fg, borderColor) = when (tone) {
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
        border = BorderStroke(0.5.dp, borderColor.copy(alpha = if (tone == BusinessStatusTone.NEUTRAL) 0.9f else 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = PharmaNumericStyles.badge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PoStatusBadge(
    status: SimPurchaseOrderStatus,
    modifier: Modifier = Modifier
) {
    val statusIcon = when (status) {
        SimPurchaseOrderStatus.DRAFT -> Icons.Outlined.EditNote
        SimPurchaseOrderStatus.ORDERED -> Icons.Outlined.LocalShipping
        SimPurchaseOrderStatus.PARTIALLY_RECEIVED -> Icons.Outlined.MoveToInbox
        SimPurchaseOrderStatus.RECEIVED -> Icons.Outlined.CheckCircle
        SimPurchaseOrderStatus.INVOICED -> Icons.Outlined.ReceiptLong
        SimPurchaseOrderStatus.CANCELLED -> Icons.Outlined.Cancel
    }
    PurchasingIconStatusPill(
        label = status.labelAr,
        icon = statusIcon,
        tone = poTone(status),
        modifier = modifier
    )
}

/**
 * Compact 4-column KPI overview + live PO status distribution stacked bar.
 * Keeps 4 columns on Medium & Expanded widths so Master-Detail panels remain above the fold on 1024x768 tablets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PurchasingOverviewCard(
    openPosCount: Int,
    partialPosCount: Int,
    completedPosCount: Int,
    cancelledPosCount: Int,
    grnCount: Int,
    supplierCount: Int,
    totalPayablesIqd: Int,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val totalPos = (openPosCount + partialPosCount + completedPosCount + cancelledPosCount).coerceAtLeast(1)

    val segments = remember(openPosCount, partialPosCount, completedPosCount, cancelledPosCount, scheme, extended) {
        listOf(
            PharmaBarSegment(completedPosCount.toLong(), scheme.primary, "مكتمل"),
            PharmaBarSegment(openPosCount.toLong(), extended.info, "مفتوح"),
            PharmaBarSegment(partialPosCount.toLong(), extended.warning, "جزئي"),
            PharmaBarSegment(cancelledPosCount.toLong(), extended.critical, "ملغى")
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("po_overview_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PharmaResponsiveKpiGrid(
            compactColumns = 2,
            mediumColumns = 4,
            expandedColumns = 4,
            items = listOf(
                { m ->
                    KpiStripCell(
                        label = "طلبات مفتوحة",
                        value = (openPosCount + partialPosCount).toString(),
                        supportingText = if (partialPosCount > 0) "منها $partialPosCount جزئي" else "جاهزة للاستلام GRN",
                        accentColor = extended.warning,
                        icon = Icons.Outlined.EditNote,
                        modifier = m
                    )
                },
                { m ->
                    KpiStripCell(
                        label = "مستندات GRN",
                        value = grnCount.toString(),
                        supportingText = "استلام مسجل",
                        accentColor = scheme.primary,
                        icon = Icons.Outlined.MoveToInbox,
                        modifier = m
                    )
                },
                { m ->
                    KpiStripCell(
                        label = "الموردون النشطون",
                        value = supplierCount.toString(),
                        supportingText = "جهات توريد",
                        accentColor = extended.info,
                        icon = Icons.Outlined.Storefront,
                        modifier = m
                    )
                },
                { m ->
                    KpiStripCell(
                        label = "إجمالي الذمم",
                        value = SimulationCalculators.formatIqd(totalPayablesIqd),
                        supportingText = "مستحقة للموردين",
                        accentColor = if (totalPayablesIqd > 0) extended.critical else scheme.primary,
                        icon = Icons.Outlined.Payments,
                        modifier = m
                    )
                }
            )
        )

        Surface(
            shape = PharmaTheme.shapes.small,
            color = extended.cardSurface,
            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
            tonalElevation = PharmaTheme.elevation.flat,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PharmaStackedSegmentBar(
                    segments = segments,
                    height = 6.dp,
                    modifier = Modifier.testTag("po_status_distribution_bar")
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    BucketLegendDot("مستلم/مفوتر", scheme.primary, (completedPosCount * 100L / totalPos).toInt())
                    BucketLegendDot("طلب مفتوح", extended.info, (openPosCount * 100L / totalPos).toInt())
                    BucketLegendDot("استلام جزئي", extended.warning, (partialPosCount * 100L / totalPos).toInt())
                    BucketLegendDot("ملغى", extended.critical, (cancelledPosCount * 100L / totalPos).toInt())
                }
            }
        }
    }
}

/**
 * Interactive 4-stage visual purchasing cycle stepper derived strictly from [status] & [invoicePaymentStatus].
 */
@Composable
fun PoStageStepper(
    status: SimPurchaseOrderStatus,
    modifier: Modifier = Modifier,
    invoicePaymentStatus: SimSupplierInvoicePaymentStatus? = null
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    if (status == SimPurchaseOrderStatus.CANCELLED) {
        PurchasingIconStatusPill(
            label = "تم إلغاء دورة الشراء لهذا الطلب",
            icon = Icons.Outlined.ErrorOutline,
            tone = BusinessStatusTone.CRITICAL,
            modifier = modifier
        )
        return
    }

    val activeStage = when (status) {
        SimPurchaseOrderStatus.DRAFT -> 0
        SimPurchaseOrderStatus.ORDERED -> 1
        SimPurchaseOrderStatus.PARTIALLY_RECEIVED -> 1
        SimPurchaseOrderStatus.RECEIVED -> 2
        SimPurchaseOrderStatus.INVOICED -> if (invoicePaymentStatus == SimSupplierInvoicePaymentStatus.PAID) 4 else 3
        SimPurchaseOrderStatus.CANCELLED -> 0
    }

    val paymentStageLabel = when {
        status != SimPurchaseOrderStatus.INVOICED -> "سداد"
        invoicePaymentStatus == SimSupplierInvoicePaymentStatus.PAID -> "مدفوعة"
        invoicePaymentStatus == SimSupplierInvoicePaymentStatus.PARTIALLY_PAID -> "سداد جزئي"
        else -> "غير مدفوعة"
    }

    val stages = listOf(
        "PO" to Icons.Outlined.EditNote,
        "GRN" to Icons.Outlined.MoveToInbox,
        "فاتورة" to Icons.Outlined.ReceiptLong,
        paymentStageLabel to Icons.Outlined.Payments
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("po_stage_stepper"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stages.forEachIndexed { idx, (label, stageIcon) ->
            val done = idx < activeStage
            val current = idx == activeStage && activeStage < 4
            val isUnpaidInvoiceStage = idx == 3 &&
                status == SimPurchaseOrderStatus.INVOICED &&
                (invoicePaymentStatus == null || invoicePaymentStatus == SimSupplierInvoicePaymentStatus.UNPAID)
            val bg = when {
                done -> extended.successContainer
                isUnpaidInvoiceStage -> extended.criticalContainer
                current -> extended.warningContainer
                else -> extended.subtleSurface
            }
            val fg = when {
                done -> extended.onSuccessContainer
                isUnpaidInvoiceStage -> extended.onCriticalContainer
                current -> extended.onWarningContainer
                else -> scheme.onSurfaceVariant
            }
            val border = when {
                done -> extended.success.copy(alpha = 0.35f)
                isUnpaidInvoiceStage -> extended.critical.copy(alpha = 0.45f)
                current -> extended.warning.copy(alpha = 0.45f)
                else -> extended.divider
            }
            val stageTag = when (idx) {
                0 -> "po_stage_po"
                1 -> "po_stage_grn"
                2 -> "po_stage_invoice"
                else -> "po_stage_payment"
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .testTag(stageTag),
                shape = PharmaTheme.shapes.extraSmall,
                color = bg,
                border = BorderStroke(0.5.dp, border)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = when {
                            done -> Icons.Outlined.CheckCircle
                            isUnpaidInvoiceStage -> Icons.Outlined.WarningAmber
                            else -> stageIcon
                        },
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = label,
                        style = PharmaNumericStyles.badge,
                        fontWeight = if (done || current) FontWeight.Bold else FontWeight.Normal,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Structured PO line card showing live receiving progress bar and FOC effective unit cost.
 */
@Composable
fun PoLineProgressCard(
    medicineName: String,
    line: SimPurchaseOrderLine,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val totalOrdered = (line.orderedPaidPacks + line.orderedFocPacks).coerceAtLeast(1)
    val totalReceived = (line.receivedPaidPacks + line.receivedFocPacks).coerceAtLeast(0)
    val frac = (totalReceived.toFloat() / totalOrdered.toFloat()).coerceIn(0f, 1f)
    val effCost = SimulationCalculators.effectiveUnitCostAfterFoc(
        line.orderedPaidPacks,
        line.orderedFocPacks,
        line.unitCostIqd
    )
    val complete = line.remainingPaidPacks == 0 && line.remainingFocPacks == 0

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PharmaTheme.shapes.small,
        color = extended.subtleSurface.copy(alpha = 0.55f),
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = medicineName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                PurchasingIconStatusPill(
                    label = if (complete) "مكتمل" else "متبقي ${line.remainingPaidPacks + line.remainingFocPacks}",
                    icon = if (complete) Icons.Outlined.CheckCircle else Icons.Outlined.Schedule,
                    tone = if (complete) BusinessStatusTone.SUCCESS else BusinessStatusTone.WARNING
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(extended.divider.copy(alpha = 0.55f))
            ) {
                if (frac > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (complete) extended.success else scheme.primary)
                    )
                }
            }
            Text(
                text = "مطلوب: ${line.orderedPaidPacks}+${line.orderedFocPacks} FOC • مستلم: ${line.receivedPaidPacks}+${line.receivedFocPacks} FOC",
                style = PharmaNumericStyles.tableCell,
                color = scheme.onSurfaceVariant
            )
            Text(
                text = "الاسمي: ${SimulationCalculators.formatIqd(line.unitCostIqd)} • الفعالة بعد FOC: ${SimulationCalculators.formatIqd(effCost)}",
                style = PharmaNumericStyles.tableCell,
                color = scheme.primary
            )
        }
    }
}

/**
 * Upgraded Goods Receipt document preview card using [DocumentPreviewSurface] + [BatchExpiryBadge].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrnDocumentCard(
    grn: SimGoodsReceipt,
    poNumber: String?,
    supplierName: String,
    medNameById: Map<String, String>,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    onOpenBatch: (String) -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val totalPaid = remember(grn.lines) { grn.lines.sumOf { it.receivedPaidPacks } }
    val totalFoc = remember(grn.lines) { grn.lines.sumOf { it.receivedFocPacks } }
    val totalValueIqd = remember(grn.lines) { grn.lines.sumOf { it.receivedPaidPacks * it.nominalUnitCostIqd } }

    Surface(
        shape = PharmaTheme.shapes.medium,
        color = Color.Transparent,
        border = if (isHighlighted) BorderStroke(1.5.dp, scheme.primary) else null,
        modifier = modifier
    ) {
        DocumentPreviewSurface(
            documentType = if (isHighlighted) "مستند استلام بضاعة (GRN) • محدد" else "مستند استلام بضاعة (GRN)",
            documentNumber = grn.grnNumber,
            dateLabel = grn.dateLabel,
            headerSubtitle = if (poNumber != null) "$supplierName • مرجع $poNumber" else supplierName,
            modifier = Modifier.testTag("grn_doc_${grn.grnNumber}")
        ) {
            grn.lines.forEach { line ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = medNameById[line.medicineId] ?: line.medicineId,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        BatchExpiryBadge(daysToExpiry = line.daysToExpiry)
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "دفعة ${line.batchNumber} • انتهاء ${line.expiryDateLabel}",
                            style = PharmaNumericStyles.tableCell,
                            color = scheme.onSurfaceVariant
                        )
                        Text(
                            text = "${line.receivedPaidPacks} + ${line.receivedFocPacks} FOC • فعالة ${SimulationCalculators.formatIqd(line.effectiveUnitCostIqd)}",
                            style = PharmaNumericStyles.tableCell,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary
                        )
                    }
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = extended.infoContainer.copy(alpha = 0.45f),
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.info.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(PharmaTheme.shapes.small)
                            .clickable { onOpenBatch(line.batchId) }
                            .testTag("grn_open_batch_${line.batchId}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = extended.onInfoContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "عرض الدفعة ${line.batchNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = extended.onInfoContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.size(2.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "فتح الدفعة في المخزون",
                                tint = extended.onInfoContainer,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = extended.divider)
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = PharmaTheme.shapes.small,
                color = scheme.primaryContainer.copy(alpha = 0.20f),
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, scheme.primary.copy(alpha = 0.20f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "إجمالي المستلم: $totalPaid + $totalFoc FOC",
                        style = PharmaNumericStyles.tableCell,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "القيمة: ${SimulationCalculators.formatIqd(totalValueIqd)}",
                        style = PharmaNumericStyles.tableAmount,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Single financial ledger row for a supplier (Invoice vs Cash Payment) with icon + color + label.
 */
@Composable
fun SupplierLedgerEntryRow(
    entry: SimFinancialEntry,
    modifier: Modifier = Modifier,
    invoiceStatus: SimSupplierInvoicePaymentStatus? = null,
    linkedPoNumber: String? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val isPayment = entry.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH
    val isReturnCredit = entry.type == SimFinancialEntryType.SUPPLIER_RETURN_CREDIT
    val isCredit = isPayment || isReturnCredit
    val rowIcon = if (isCredit) Icons.Outlined.Payments else Icons.Outlined.ReceiptLong
    val tone = when {
        isReturnCredit -> BusinessStatusTone.INFO
        isPayment -> BusinessStatusTone.SUCCESS
        invoiceStatus == SimSupplierInvoicePaymentStatus.PAID -> BusinessStatusTone.SUCCESS
        invoiceStatus == SimSupplierInvoicePaymentStatus.PARTIALLY_PAID -> BusinessStatusTone.WARNING
        else -> BusinessStatusTone.CRITICAL
    }
    val subtitleText = when {
        isReturnCredit -> entry.note.ifBlank { "إشعار دائن مرتجع دفعة للمورد" }
        isPayment -> {
            val allocLabel = entry.linkedInvoiceEntryId?.let { invId ->
                "مخصصة للفاتورة ${linkedPoNumber ?: invId}"
            } ?: "دفعة عامة غير مخصصة"
            if (entry.note.isBlank()) allocLabel else "$allocLabel • ${entry.note}"
        }
        else -> {
            val statusPrefix = invoiceStatus?.labelAr?.let { "$it • " }.orEmpty()
            val refLabel = linkedPoNumber ?: entry.id
            "$statusPrefix$refLabel • ${entry.note.ifBlank { entry.referenceId }}"
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sup_ledger_row_${entry.id}"),
        shape = PharmaTheme.shapes.small,
        color = extended.subtleSurface.copy(alpha = 0.55f),
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(PharmaTheme.shapes.small)
                    .background(
                        when {
                            isReturnCredit -> extended.infoContainer.copy(alpha = 0.7f)
                            isPayment -> extended.successContainer.copy(alpha = 0.7f)
                            else -> extended.cardSurface
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = rowIcon,
                    contentDescription = null,
                    tint = when {
                        isReturnCredit -> extended.onInfoContainer
                        isPayment -> extended.success
                        else -> scheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = when {
                        isReturnCredit -> "إشعار دائن (مرتجع مورد)"
                        isPayment -> "سداد نقدي"
                        else -> "فاتورة مورد (${linkedPoNumber ?: entry.id})"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = PharmaNumericStyles.badge,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PurchasingIconStatusPill(
                label = "${if (isCredit) "-" else "+"}${SimulationCalculators.formatIqd(entry.amountIqd)}",
                icon = when {
                    isCredit -> Icons.Outlined.CheckCircle
                    invoiceStatus == SimSupplierInvoicePaymentStatus.PAID -> Icons.Outlined.CheckCircle
                    invoiceStatus == SimSupplierInvoicePaymentStatus.PARTIALLY_PAID -> Icons.Outlined.Schedule
                    else -> Icons.Outlined.WarningAmber
                },
                tone = tone
            )
        }
    }
}
