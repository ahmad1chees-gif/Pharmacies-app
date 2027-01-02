package com.example.ui.shellv2.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimPurchaseOrder
import com.example.simulation.model.SimSaleInvoice
import com.example.simulation.model.SimSaleInvoiceStatus
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.PharmaModalBottomSheet

/**
 * Open Internal Purchase Orders card (explicitly internal planning docs, NO electronic sending / B2B).
 */
@Composable
fun ExecutiveOpenInternalPosCard(
    openPos: List<SimPurchaseOrder>,
    supplierNameById: Map<String, String>,
    onOpenPurchasing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    Surface(
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dash_kpi_open_po")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(PharmaTheme.shapes.small)
                            .background(extended.warningContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalShipping,
                            contentDescription = null,
                            tint = extended.warning,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "طلبات شراء داخلية مفتوحة (${openPos.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "وثائق تخطيط داخلية بانتظار الاستلام اليدوي GRN",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                TextButton(
                    onClick = onOpenPurchasing,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("عرض الكل")
                }
            }

            if (openPos.isEmpty()) {
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.subtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "تم استلام أو إغلاق جميع طلبات الشراء الداخلية الحالية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    openPos.take(4).forEach { po ->
                        Surface(
                            onClick = onOpenPurchasing,
                            shape = PharmaTheme.shapes.small,
                            color = extended.subtleSurface.copy(alpha = 0.6f),
                            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = po.poNumber,
                                        style = PharmaNumericStyles.tableAmount,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = supplierNameById[po.supplierId] ?: po.supplierId,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = SimulationCalculators.formatIqd(po.totalOrderedCostIqd),
                                        style = PharmaNumericStyles.tableAmount,
                                        color = scheme.onSurface,
                                        maxLines = 1
                                    )
                                    BusinessStatusChip(
                                        label = po.status.labelAr,
                                        tone = BusinessStatusTone.WARNING
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Recent sales invoices voucher list with instant preview sheet trigger.
 */
@Composable
fun ExecutiveRecentInvoicesCard(
    invoices: List<SimSaleInvoice>,
    onSelectInvoice: (String) -> Unit,
    onOpenPos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    Surface(
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        modifier = modifier
            .fillMaxWidth()
            .testTag("exec_dash_recent_invoices")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(PharmaTheme.shapes.small)
                            .background(extended.successContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "آخر الفواتير (${invoices.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "اضغط على أي فاتورة للمعاينة السريعة",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                TextButton(
                    onClick = onOpenPos,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("نقطة البيع")
                }
            }

            if (invoices.isEmpty()) {
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.subtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد فواتير مسجلة في الجلسة الحالية بعد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    invoices.take(4).forEach { inv ->
                        val tone = when (inv.status) {
                            SimSaleInvoiceStatus.COMPLETED -> BusinessStatusTone.SUCCESS
                            SimSaleInvoiceStatus.PARTIALLY_RETURNED -> BusinessStatusTone.WARNING
                            SimSaleInvoiceStatus.FULLY_RETURNED -> BusinessStatusTone.CRITICAL
                        }
                        Surface(
                            onClick = { onSelectInvoice(inv.id) },
                            shape = PharmaTheme.shapes.small,
                            color = extended.subtleSurface.copy(alpha = 0.6f),
                            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("exec_dash_invoice_${inv.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = inv.invoiceNumber,
                                        style = PharmaNumericStyles.tableAmount,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${inv.paymentMode.labelAr} • ${inv.dateLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = SimulationCalculators.formatIqd(inv.netTotalIqd),
                                        style = PharmaNumericStyles.tableAmount,
                                        color = scheme.onSurface,
                                        maxLines = 1
                                    )
                                    BusinessStatusChip(label = inv.status.labelAr, tone = tone)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean quick-preview sheet for any invoice tapped on the Executive Dashboard.
 */
@Composable
fun ExecutiveInvoicePreviewSheet(
    invoice: SimSaleInvoice,
    onOpenPos: () -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    PharmaModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag("exec_invoice_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "معاينة فاتورة ${invoice.invoiceNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${invoice.dateLabel} • ${invoice.paymentMode.labelAr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق المعاينة")
                }
            }

            DocumentPreviewSurface(
                documentType = "فاتورة بيع افتراضية",
                documentNumber = invoice.invoiceNumber,
                dateLabel = invoice.dateLabel,
                headerSubtitle = "${invoice.paymentMode.labelAr} • ${invoice.status.labelAr}",
                stampText = "مستند تجريبي — غير قانوني"
            ) {
                invoice.lines.forEach { line ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${line.medicineName} × ${line.quantity}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = SimulationCalculators.formatIqd(line.lineSubtotalIqd),
                            style = PharmaNumericStyles.tableAmount,
                            color = scheme.onSurface
                        )
                    }
                }
                HorizontalDivider(color = extended.divider, modifier = Modifier.padding(vertical = 6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("الصافي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = SimulationCalculators.formatIqd(invoice.netTotalIqd),
                        style = PharmaNumericStyles.kpiValue,
                        color = scheme.primary
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenPos()
                },
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("فتح نقطة البيع والفواتير")
            }
        }
    }
}
