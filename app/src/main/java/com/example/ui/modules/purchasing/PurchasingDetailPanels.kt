package com.example.ui.modules.purchasing

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MoveToInbox
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimSupplierInvoicePaymentSummary
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimGoodsReceipt
import com.example.simulation.model.SimPurchaseOrder
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimSupplier
import com.example.simulation.model.SimSupplierInvoicePaymentStatus
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.EmptyState
import com.example.ui.components.KpiStripCell
import com.example.ui.components.MasterDetailPane
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection

private enum class SupplierBalanceFilter(val key: String, val labelAr: String) {
    ALL("ALL", "الكل"),
    DUE("DUE", "عليها ذمة"),
    SETTLED("SETTLED", "مسددة")
}

@Composable
fun PoDetailPanel(
    po: SimPurchaseOrder,
    supplierName: String,
    medNameById: Map<String, String>,
    linkedInvoice: SimFinancialEntry?,
    onClose: () -> Unit,
    onReceive: () -> Unit,
    onInvoice: () -> Unit,
    onCancel: () -> Unit,
    onOpenInventory: () -> Unit,
    modifier: Modifier = Modifier,
    invoicePaymentSummary: SimSupplierInvoicePaymentSummary? = null,
    supplierOutstandingIqd: Int = 0,
    onPayInvoice: (() -> Unit)? = null,
    linkedGrns: List<SimGoodsReceipt> = emptyList(),
    onOpenGrn: (String) -> Unit = {}
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val canReceive = po.status == SimPurchaseOrderStatus.ORDERED || po.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
    val canInvoice = po.status == SimPurchaseOrderStatus.RECEIVED
    val canCancel = po.status == SimPurchaseOrderStatus.DRAFT || po.status == SimPurchaseOrderStatus.ORDERED
    val resolvedInvoiceStatus = invoicePaymentSummary?.status ?: SimSupplierInvoicePaymentStatus.UNPAID
    val canPayInvoice = invoicePaymentSummary != null &&
        invoicePaymentSummary.remainingIqd > 0 &&
        supplierOutstandingIqd > 0 &&
        onPayInvoice != null

    StructuredFormSection(
        title = po.poNumber,
        subtitle = "$supplierName • ${po.dateLabel}",
        modifier = modifier.testTag("po_detail_panel")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                PoStatusBadge(status = po.status)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "إغلاق")
            }
        }

        PoStageStepper(
            status = po.status,
            invoicePaymentStatus = invoicePaymentSummary?.status
        )

        if (po.note.isNotBlank()) {
            Surface(
                shape = PharmaTheme.shapes.extraSmall,
                color = extended.infoContainer.copy(alpha = 0.35f),
                border = BorderStroke(0.5.dp, extended.info.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = po.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            po.lines.forEach { line ->
                PoLineProgressCard(
                    medicineName = medNameById[line.medicineId] ?: line.medicineId,
                    line = line
                )
            }
        }

        HorizontalDivider(color = extended.divider)
        Text(
            text = "مستندات الاستلام المرتبطة (${linkedGrns.size})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        if (linkedGrns.isEmpty()) {
            Text(
                text = "لا توجد مستندات استلام (GRN) مرتبطة بهذا الطلب بعد.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                linkedGrns.forEach { grn ->
                    val grnPaid = grn.lines.sumOf { it.receivedPaidPacks }
                    val grnFoc = grn.lines.sumOf { it.receivedFocPacks }
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = extended.subtleSurface.copy(alpha = 0.65f),
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(PharmaTheme.shapes.small)
                            .clickable { onOpenGrn(grn.id) }
                            .testTag("po_open_grn_${grn.id}")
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
                                    text = grn.grnNumber,
                                    style = PharmaNumericStyles.tableAmount,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface
                                )
                                Text(
                                    text = "${grn.dateLabel} • $grnPaid + $grnFoc FOC",
                                    style = PharmaNumericStyles.tableCell,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "عرض المستند",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.primary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "عرض مستند الاستلام",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (linkedInvoice != null) {
            val statusTone = when (resolvedInvoiceStatus) {
                SimSupplierInvoicePaymentStatus.PAID -> BusinessStatusTone.SUCCESS
                SimSupplierInvoicePaymentStatus.PARTIALLY_PAID -> BusinessStatusTone.WARNING
                SimSupplierInvoicePaymentStatus.UNPAID -> BusinessStatusTone.CRITICAL
            }
            val statusIcon = when (resolvedInvoiceStatus) {
                SimSupplierInvoicePaymentStatus.PAID -> Icons.Outlined.CheckCircle
                SimSupplierInvoicePaymentStatus.PARTIALLY_PAID -> Icons.Outlined.Payments
                SimSupplierInvoicePaymentStatus.UNPAID -> Icons.Outlined.WarningAmber
            }
            DocumentPreviewSurface(
                documentType = "معاينة فاتورة المورد",
                documentNumber = po.poNumber,
                dateLabel = po.dateLabel,
                headerSubtitle = "$supplierName • مرجع القيد: ${linkedInvoice.id}",
                modifier = Modifier.testTag("po_invoice_preview_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = linkedInvoice.note.ifBlank { "فاتورة ذمة دائنة مسجلة" },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    PurchasingIconStatusPill(
                        label = resolvedInvoiceStatus.labelAr,
                        icon = statusIcon,
                        tone = statusTone,
                        modifier = Modifier.testTag("po_invoice_payment_status_pill")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "قيمة الفاتورة",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                    Text(
                        text = SimulationCalculators.formatIqd(linkedInvoice.amountIqd),
                        style = PharmaNumericStyles.tableAmount,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                }
                if (invoicePaymentSummary != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "المدفوع المخصص لها",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                        Text(
                            text = SimulationCalculators.formatIqd(invoicePaymentSummary.paidAmountIqd),
                            style = PharmaNumericStyles.tableAmount,
                            color = extended.success,
                            modifier = Modifier.testTag("po_invoice_paid_amount")
                        )
                    }
                    val hasRemaining = invoicePaymentSummary.remainingIqd > 0
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = PharmaTheme.shapes.small,
                        color = if (hasRemaining) extended.criticalContainer.copy(alpha = 0.25f) else extended.successContainer.copy(alpha = 0.25f),
                        border = BorderStroke(
                            PharmaTheme.elevation.hairlineWidth,
                            if (hasRemaining) extended.critical.copy(alpha = 0.24f) else extended.success.copy(alpha = 0.24f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "المتبقي من الفاتورة",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = SimulationCalculators.formatIqd(invoicePaymentSummary.remainingIqd),
                                style = PharmaNumericStyles.tableAmount,
                                fontWeight = FontWeight.Bold,
                                color = if (hasRemaining) extended.critical else extended.success,
                                maxLines = 1,
                                modifier = Modifier.testTag("po_invoice_remaining_amount")
                            )
                        }
                    }
                    if (invoicePaymentSummary.remainingIqd > 0 && supplierOutstandingIqd < invoicePaymentSummary.remainingIqd) {
                        Text(
                            text = "ملاحظة: رصيد المورد العام المستحق حالياً (${SimulationCalculators.formatIqd(supplierOutstandingIqd)}) أقل من متبقي الفاتورة بسبب دفعات سابقة غير مخصصة.",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.warning
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = extended.divider)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = PharmaTheme.shapes.small,
            color = scheme.primaryContainer.copy(alpha = 0.22f),
            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, scheme.primary.copy(alpha = 0.22f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("إجمالي قيمة الطلب", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${po.totalOrderedPaidPacks} مدفوع + ${po.totalOrderedFocPacks} FOC",
                        style = PharmaNumericStyles.tableCell,
                        color = scheme.onSurfaceVariant
                    )
                }
                Text(
                    text = SimulationCalculators.formatIqd(po.totalOrderedCostIqd),
                    style = PharmaNumericStyles.kpiValue,
                    color = scheme.primary,
                    maxLines = 1
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canReceive) {
                Button(
                    onClick = onReceive,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("po_action_receive")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoveToInbox,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("استلام بضاعة (GRN)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (canInvoice) {
                Button(
                    onClick = onInvoice,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("po_action_invoice")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("تسجيل فاتورة مورد يدوياً", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (canPayInvoice) {
                Button(
                    onClick = { onPayInvoice?.invoke() },
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("po_action_pay_invoice")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("سداد هذه الفاتورة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenInventory,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text("فتح المخزون", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (canCancel) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = PharmaTheme.shapes.small,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.critical),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Cancel,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text("إلغاء الطلب", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun GrnSection(
    goodsReceipts: List<SimGoodsReceipt>,
    poNumberById: Map<String, String>,
    medNameById: Map<String, String>,
    supNameById: Map<String, String>,
    modifier: Modifier = Modifier,
    initialSelectedGrnId: String? = null,
    onConsumeGrnId: () -> Unit = {},
    onOpenBatch: (String) -> Unit = {}
) {
    var highlightedGrnId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(initialSelectedGrnId) {
        if (initialSelectedGrnId != null) {
            highlightedGrnId = initialSelectedGrnId
            onConsumeGrnId()
        }
    }

    if (goodsReceipts.isEmpty()) {
        EmptyState(
            title = "لا توجد مستندات استلام GRN بعد",
            message = "افتح طلب شراء بحالة «${SimPurchaseOrderStatus.ORDERED.labelAr}» أو «${SimPurchaseOrderStatus.PARTIALLY_RECEIVED.labelAr}» واضغط استلام بضاعة.",
            modifier = modifier
        )
    } else {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            goodsReceipts.forEach { grn ->
                GrnDocumentCard(
                    grn = grn,
                    poNumber = poNumberById[grn.purchaseOrderId],
                    supplierName = supNameById[grn.supplierId] ?: grn.supplierId,
                    medNameById = medNameById,
                    isHighlighted = grn.id == highlightedGrnId,
                    onOpenBatch = onOpenBatch
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuppliersSection(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    onOpenPo: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialSelectedSupplierId: String? = null,
    onConsumeSupplierId: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion
    var selectedSupId by rememberSaveable { mutableStateOf<String?>(null) }
    var payingSupplierId by rememberSaveable { mutableStateOf<String?>(null) }
    var returningSupplierId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddSupplierDialog by rememberSaveable { mutableStateOf(false) }
    var balanceFilterKey by rememberSaveable { mutableStateOf(SupplierBalanceFilter.ALL.key) }

    LaunchedEffect(initialSelectedSupplierId) {
        if (!initialSelectedSupplierId.isNullOrBlank()) {
            if (state.suppliers.any { it.id == initialSelectedSupplierId }) {
                balanceFilterKey = SupplierBalanceFilter.ALL.key
                selectedSupId = initialSelectedSupplierId
            }
            onConsumeSupplierId()
        }
    }

    val dueBySupplier = remember(state.suppliers, state.financialEntries) {
        state.suppliers.associate { it.id to SimulationSelectors.supplierOutstandingIqd(state, it.id) }
    }
    val unallocatedBySupplier = remember(state.suppliers, state.financialEntries) {
        state.suppliers.associate { it.id to SimulationSelectors.unallocatedSupplierPaymentsIqd(state, it.id) }
    }
    val poNumberById = remember(state.purchaseOrders) {
        state.purchaseOrders.associate { it.id to it.poNumber }
    }

    val filteredSuppliers = remember(state.suppliers, dueBySupplier, balanceFilterKey) {
        when (balanceFilterKey) {
            SupplierBalanceFilter.DUE.key -> state.suppliers.filter { (dueBySupplier[it.id] ?: 0) > 0 }
            SupplierBalanceFilter.SETTLED.key -> state.suppliers.filter { (dueBySupplier[it.id] ?: 0) <= 0 }
            else -> state.suppliers
        }
    }

    val selectedSupplier = remember(state.suppliers, selectedSupId) {
        selectedSupId?.let { id -> state.suppliers.firstOrNull { it.id == id } }
    }

    BackHandler(enabled = selectedSupId != null && payingSupplierId == null) {
        selectedSupId = null
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SupplierBalanceFilter.entries.forEach { f ->
                val selected = balanceFilterKey == f.key
                FilterChip(
                    selected = selected,
                    onClick = { balanceFilterKey = f.key },
                    label = { Text(f.labelAr, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = scheme.primaryContainer,
                        selectedLabelColor = scheme.primary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("sup_filter_${f.key.lowercase()}")
                )
            }
            OutlinedButton(
                onClick = { showAddSupplierDialog = true },
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("po_add_supplier_button")
            ) {
                Text("+ مورد تجريبي", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }

        MasterDetailPane(
            hasDetailSelection = selectedSupplier != null,
            masterWeight = 0.56f,
            detailWeight = 0.44f,
            masterContent = {
                PharmaDataTable(
                    items = filteredSuppliers,
                    keyOf = { it.id },
                    selectedKey = selectedSupId,
                    onRowClick = { selectedSupId = it.id },
                    columns = listOf(
                        PharmaTableColumn("المورد", weight = 1.8f) { s ->
                            Column(modifier = Modifier.testTag("sup_row_${s.id}")) {
                                Text(s.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${s.city} • ${s.categoryFocus}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                            }
                        },
                        PharmaTableColumn("التوريد", weight = 0.7f) {
                            Text("${it.leadTimeDays} يوم", style = PharmaNumericStyles.tableCell)
                        },
                        PharmaTableColumn("الرصيد المستحق", weight = 1.15f, alignEnd = true) { s ->
                            val due = dueBySupplier[s.id] ?: 0
                            PurchasingIconStatusPill(
                                label = if (due > 0) SimulationCalculators.formatIqd(due) else "مسدد",
                                icon = if (due > 0) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircle,
                                tone = if (due > 0) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS
                            )
                        }
                    ),
                    compactRowContent = { s ->
                        val due = dueBySupplier[s.id] ?: 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .testTag("sup_row_${s.id}"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(s.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${s.city} • توريد ${s.leadTimeDays} يوم", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            PurchasingIconStatusPill(
                                label = if (due > 0) SimulationCalculators.formatIqd(due) else "مسدد",
                                icon = if (due > 0) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircle,
                                tone = if (due > 0) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS
                            )
                        }
                    }
                )
            },
            detailContent = {
                AnimatedContent(
                    targetState = selectedSupplier,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            fadeIn(tween(PharmaMotion.FAST_MS)) togetherWith fadeOut(tween(PharmaMotion.FAST_MS))
                        }
                    },
                    label = "sup_detail_switch"
                ) { activeSup ->
                    if (activeSup == null) {
                        Surface(
                            shape = PharmaTheme.shapes.medium,
                            color = extended.cardSurface,
                            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            EmptyState(
                                title = "اختر مورداً لعرض الذمم والطلبات",
                                message = "يمكنك مراجعة الفواتير والمدفوعات وتسجيل سداد نقدي من صندوق الوردية.",
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        val entries = remember(state.financialEntries, activeSup.id) {
                            state.financialEntries
                                .filter {
                                    it.supplierId == activeSup.id &&
                                        (it.type == SimFinancialEntryType.SUPPLIER_INVOICE ||
                                            it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH ||
                                            it.type == SimFinancialEntryType.SUPPLIER_RETURN_CREDIT)
                                }
                                .reversed()
                        }
                        val invoiceSummaryMap = remember(state.financialEntries, activeSup.id) {
                            SimulationSelectors.supplierInvoicePaymentSummaries(state, activeSup.id)
                                .associateBy { it.invoiceEntryId }
                        }
                        SupplierDetailPanel(
                            supplier = activeSup,
                            outstandingIqd = dueBySupplier[activeSup.id] ?: 0,
                            unallocatedPaymentsIqd = unallocatedBySupplier[activeSup.id] ?: 0,
                            linkedPos = state.purchaseOrders.filter { it.supplierId == activeSup.id },
                            ledgerEntries = entries,
                            invoiceStatusById = invoiceSummaryMap.mapValues { it.value.status },
                            onClose = { selectedSupId = null },
                            onOpenPo = onOpenPo,
                            onRecordPayment = { payingSupplierId = activeSup.id },
                            onCreateReturn = { returningSupplierId = activeSup.id }
                        )
                    }
                }
            }
        )
    }

    val payingSup = remember(state.suppliers, payingSupplierId) {
        payingSupplierId?.let { id -> state.suppliers.firstOrNull { it.id == id } }
    }
    if (payingSup != null) {
        val due = dueBySupplier[payingSup.id] ?: 0
        val unallocated = unallocatedBySupplier[payingSup.id] ?: 0
        val openInvoices = remember(state.financialEntries, payingSup.id) {
            SimulationSelectors.supplierInvoicePaymentSummaries(state, payingSup.id)
                .filter { it.remainingIqd > 0 }
        }
        SupplierPaymentDialog(
            supplier = payingSup,
            outstandingIqd = due,
            openInvoices = openInvoices,
            initialInvoiceEntryId = null,
            lockTargetInvoice = false,
            unallocatedPaymentsIqd = unallocated,
            poNumberById = poNumberById,
            onDismiss = { payingSupplierId = null },
            onConfirm = { amount, note, targetInvoiceEntryId ->
                val res = onDispatch(
                    SimulationAction.RecordSupplierPayment(
                        eventId = "ui_pay_sup_${payingSup.id}_${System.nanoTime()}",
                        supplierId = payingSup.id,
                        amountIqd = amount,
                        note = note,
                        targetInvoiceEntryId = targetInvoiceEntryId
                    )
                )
                if (res is SimActionResult.Accepted) {
                    payingSupplierId = null
                }
                res
            }
        )
    }

    if (showAddSupplierDialog) {
        AddSupplierDialog(
            onDismiss = { showAddSupplierDialog = false },
            onConfirm = { name, city, leadDays, focus ->
                val res = onDispatch(
                    SimulationAction.AddSupplier(
                        eventId = "ui_add_sup_${System.nanoTime()}",
                        name = name,
                        city = city,
                        leadTimeDays = leadDays,
                        categoryFocus = focus
                    )
                )
                if (res is SimActionResult.Accepted) {
                    selectedSupId = res.referenceId
                }
                res
            }
        )
    }

    val returningSup = remember(state.suppliers, returningSupplierId) {
        returningSupplierId?.let { id -> state.suppliers.firstOrNull { it.id == id } }
    }
    if (returningSup != null) {
        val medNameById = remember(state.medicines) { state.medicines.associate { it.id to it.tradeName } }
        SupplierReturnDialog(
            supplier = returningSup,
            batches = state.batches,
            medNameById = medNameById,
            onDismiss = { returningSupplierId = null },
            onConfirm = { batchId, qty, fromIsolated, reason ->
                onDispatch(
                    SimulationAction.CreateSupplierReturn(
                        eventId = "ui_sup_ret_${returningSup.id}_${System.nanoTime()}",
                        supplierId = returningSup.id,
                        batchId = batchId,
                        quantity = qty,
                        fromIsolated = fromIsolated,
                        reason = reason
                    )
                )
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupplierDetailPanel(
    supplier: SimSupplier,
    outstandingIqd: Int,
    linkedPos: List<SimPurchaseOrder>,
    ledgerEntries: List<SimFinancialEntry>,
    onClose: () -> Unit,
    onOpenPo: (String) -> Unit,
    onRecordPayment: () -> Unit,
    modifier: Modifier = Modifier,
    unallocatedPaymentsIqd: Int = 0,
    invoiceStatusById: Map<String, SimSupplierInvoicePaymentStatus> = emptyMap(),
    onCreateReturn: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val totalInvoiced = remember(ledgerEntries) {
        ledgerEntries.filter { it.type == SimFinancialEntryType.SUPPLIER_INVOICE }.sumOf { it.amountIqd }
    }
    val totalCashPaid = remember(ledgerEntries) {
        ledgerEntries
            .filter { it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH }
            .sumOf { it.amountIqd }
    }
    val totalReturnCredits = remember(ledgerEntries) {
        ledgerEntries
            .filter { it.type == SimFinancialEntryType.SUPPLIER_RETURN_CREDIT }
            .sumOf { it.amountIqd }
    }
    val creditBalanceIqd = (totalCashPaid + totalReturnCredits - totalInvoiced).coerceAtLeast(0)
    val poNumberById = remember(linkedPos) {
        linkedPos.associate { it.id to it.poNumber }
    }
    val poNumberByInvoiceEntryId = remember(ledgerEntries, poNumberById) {
        ledgerEntries
            .filter { it.type == SimFinancialEntryType.SUPPLIER_INVOICE }
            .mapNotNull { entry ->
                poNumberById[entry.referenceId]?.let { poNumber -> entry.id to poNumber }
            }
            .toMap()
    }

    StructuredFormSection(
        title = supplier.name,
        subtitle = supplier.categoryFocus,
        modifier = modifier.testTag("sup_detail_panel")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PurchasingIconStatusPill(
                    label = supplier.city,
                    icon = Icons.Outlined.LocationOn,
                    tone = BusinessStatusTone.INFO
                )
                PurchasingIconStatusPill(
                    label = "توريد ${supplier.leadTimeDays} يوم",
                    icon = Icons.Outlined.Schedule,
                    tone = BusinessStatusTone.NEUTRAL
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "إغلاق")
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KpiStripCell(
                label = if (creditBalanceIqd > 0) "رصيد دائن للصيدلية" else "المستحق الحالي",
                value = SimulationCalculators.formatIqd(if (creditBalanceIqd > 0) creditBalanceIqd else outstandingIqd),
                supportingText = if (creditBalanceIqd > 0) "تجاوزت التسويات الفواتير" else "الذمة القائمة",
                accentColor = if (creditBalanceIqd > 0) extended.success else if (outstandingIqd > 0) extended.critical else scheme.primary,
                icon = Icons.Outlined.Storefront,
                modifier = Modifier.weight(1f)
            )
            KpiStripCell(
                label = "المدفوع نقداً",
                value = SimulationCalculators.formatIqd(totalCashPaid),
                supportingText = "من فواتير ${SimulationCalculators.formatIqd(totalInvoiced)}",
                accentColor = extended.success,
                icon = Icons.Outlined.Payments,
                modifier = Modifier.weight(1f)
            )
        }
        if (totalReturnCredits > 0) {
            PharmaInlineBanner(
                message = "إشعارات دائن مرتجعات (غير نقدية): ${SimulationCalculators.formatIqd(totalReturnCredits)} — تُخصم من رصيد المورد الإجمالي ولا تدخل في الصندوق النقدي.",
                tone = BusinessStatusTone.INFO,
                modifier = Modifier.testTag("sup_return_credits_banner")
            )
        }
        if (totalCashPaid > totalInvoiced) {
            PharmaInlineBanner(
                message = "تنبيه: إجمالي المدفوعات النقدية يتجاوز قيمة الفواتير المسجلة بمقدار ${SimulationCalculators.formatIqd(totalCashPaid - totalInvoiced)}.",
                tone = BusinessStatusTone.WARNING,
                modifier = Modifier.testTag("sup_overpayment_banner")
            )
        }

        if (unallocatedPaymentsIqd > 0) {
            PharmaInlineBanner(
                message = "دفعات عامة غير مخصصة على فواتير: ${SimulationCalculators.formatIqd(unallocatedPaymentsIqd)} — تُخصم من رصيد المورد الكلي دون نسبتها لفاتورة بعينها.",
                tone = BusinessStatusTone.WARNING,
                modifier = Modifier.testTag("sup_unallocated_payments_banner")
            )
        }

        Button(
            onClick = onRecordPayment,
            enabled = outstandingIqd > 0,
            shape = PharmaTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("sup_pay_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Payments,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.size(6.dp))
            Text("تسجيل سداد نقدي للمورد", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        if (onCreateReturn != null) {
            OutlinedButton(
                onClick = onCreateReturn,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("sup_return_button")
            ) {
                Text("تسجيل مرتجع دفعة للمورد", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        HorizontalDivider(color = extended.divider)
        Text(
            text = "طلبات الشراء المرتبطة (${linkedPos.size})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        if (linkedPos.isEmpty()) {
            Text("لا توجد طلبات شراء مرتبطة بهذا المورد حالياً.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                linkedPos.forEach { po ->
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = extended.subtleSurface.copy(alpha = 0.65f),
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(PharmaTheme.shapes.small)
                            .clickable { onOpenPo(po.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                po.poNumber,
                                style = PharmaNumericStyles.tableAmount,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                PoStatusBadge(status = po.status)
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "فتح الطلب", tint = scheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = extended.divider)
        Text(
            text = "سجل الفواتير والسداد (${ledgerEntries.size})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        if (ledgerEntries.isEmpty()) {
            Text("لا توجد قيود مالية مسجلة لهذا المورد بعد.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ledgerEntries.take(8).forEach { entry ->
                    val linkedPoNumber = if (entry.type == SimFinancialEntryType.SUPPLIER_INVOICE) {
                        poNumberById[entry.referenceId]
                    } else {
                        entry.linkedInvoiceEntryId?.let { poNumberByInvoiceEntryId[it] }
                    }
                    SupplierLedgerEntryRow(
                        entry = entry,
                        invoiceStatus = if (entry.type == SimFinancialEntryType.SUPPLIER_INVOICE) {
                            invoiceStatusById[entry.id]
                        } else null,
                        linkedPoNumber = linkedPoNumber
                    )
                }
            }
        }
    }
}
