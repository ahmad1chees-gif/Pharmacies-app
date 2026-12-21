package com.example.ui.modules.purchasing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimGoodsReceipt
import com.example.simulation.model.SimPurchaseOrder
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimSupplier
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.EmptyState
import com.example.ui.components.KpiStripCell
import com.example.ui.components.MasterDetailPane
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection

private enum class PurchasingTab(val labelAr: String, val testTag: String) {
    ORDERS("طلبات الشراء (PO)", "po_tab_orders"),
    GRN("مستندات الاستلام (GRN)", "po_tab_grn"),
    SUPPLIERS("الموردون والذمم", "po_tab_suppliers")
}

/**
 * Operational Module 05 (Purchasing & Suppliers) for Phase R3.
 * Executes PO -> GRN (full/partial + FOC cost calc) -> Supplier Invoice -> Supplier Payment
 * directly through [SimulationAction] / [SimulationStore].
 */
@Composable
fun PurchasingWorkspaceScreen(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    onOpenInventory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var selectedTabName by rememberSaveable { mutableStateOf(PurchasingTab.ORDERS.name) }
    val selectedTab = PurchasingTab.entries.firstOrNull { it.name == selectedTabName } ?: PurchasingTab.ORDERS

    var showCreatePoSheet by rememberSaveable { mutableStateOf(false) }
    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    val medNameById = remember(state.medicines) { state.medicines.associate { it.id to it.tradeName } }
    val supNameById = remember(state.suppliers) { state.suppliers.associate { it.id to it.name } }
    val totalPayables = remember(state.financialEntries, state.suppliers) {
        SimulationSelectors.totalPayablesIqd(state)
    }
    val openPosCount = remember(state.purchaseOrders) {
        state.purchaseOrders.count {
            it.status == SimPurchaseOrderStatus.ORDERED || it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
        }
    }

    val dispatchWithFeedback: (SimulationAction) -> SimActionResult = { action ->
        val res = onDispatch(action)
        when (res) {
            is SimActionResult.Accepted -> {
                feedbackMessage = res.summaryAr
                feedbackIsError = false
            }
            is SimActionResult.Rejected -> {
                feedbackMessage = res.reasonAr
                feedbackIsError = true
            }
        }
        res
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_05")
    ) {
        Surface(color = extended.cardSurface, tonalElevation = 0.dp) {
            Column {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PurchasingTab.entries, key = { it.name }) { tab ->
                        FilterChip(
                            selected = tab == selectedTab,
                            onClick = { selectedTabName = tab.name },
                            label = {
                                Text(
                                    when (tab) {
                                        PurchasingTab.GRN -> "${tab.labelAr} (${state.goodsReceipts.size})"
                                        PurchasingTab.ORDERS -> "${tab.labelAr} (${state.purchaseOrders.size})"
                                        PurchasingTab.SUPPLIERS -> tab.labelAr
                                    },
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = extended.successContainer,
                                selectedLabelColor = scheme.primary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag(tab.testTag)
                        )
                    }
                }
                HorizontalDivider(color = extended.divider)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = spacing.maxWorkspaceWidth)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("05 • المشتريات والموردون", style = MaterialTheme.typography.titleLarge, color = scheme.onBackground)
                        Text("دورة PO ← GRN (بما فيها FOC) ← فاتورة المورد ← السداد تنعكس حياً على المخزون والمالية", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = { showCreatePoSheet = true },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("po_create_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("طلب شراء", maxLines = 1)
                    }
                }
            }

            if (feedbackMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (feedbackIsError) extended.criticalContainer else extended.successContainer,
                        modifier = Modifier.fillMaxWidth().testTag("po_feedback_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = feedbackMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (feedbackIsError) extended.onCriticalContainer else extended.onSuccessContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { feedbackMessage = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "إغلاق", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiStripCell("طلبات مفتوحة", openPosCount.toString(), "جاهزة للاستلام GRN", extended.warning, Modifier.weight(1f))
                    KpiStripCell("مستندات GRN", state.goodsReceipts.size.toString(), "منفذة بهذه الجلسة", scheme.primary, Modifier.weight(1f))
                    KpiStripCell("إجمالي الذمم", SimulationCalculators.formatIqd(totalPayables), "للموردين", if (totalPayables > 0) extended.critical else scheme.primary, Modifier.weight(1f))
                }
            }

            item {
                when (selectedTab) {
                    PurchasingTab.ORDERS -> OrdersSection(
                        state = state,
                        medNameById = medNameById,
                        supNameById = supNameById,
                        onDispatch = dispatchWithFeedback,
                        onOpenInventory = onOpenInventory
                    )
                    PurchasingTab.GRN -> GrnSection(
                        goodsReceipts = state.goodsReceipts,
                        medNameById = medNameById,
                        supNameById = supNameById
                    )
                    PurchasingTab.SUPPLIERS -> SuppliersSection(
                        state = state,
                        onDispatch = dispatchWithFeedback
                    )
                }
            }
        }
    }

    if (showCreatePoSheet) {
        CreatePoSheet(
            state = state,
            onDismiss = { showCreatePoSheet = false },
            onSubmit = { action ->
                val res = dispatchWithFeedback(action)
                if (res is SimActionResult.Accepted) {
                    showCreatePoSheet = false
                }
            }
        )
    }
}

@Composable
private fun OrdersSection(
    state: SimulationState,
    medNameById: Map<String, String>,
    supNameById: Map<String, String>,
    onDispatch: (SimulationAction) -> SimActionResult,
    onOpenInventory: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedPoId by rememberSaveable { mutableStateOf<String?>(null) }
    var receivePoId by rememberSaveable { mutableStateOf<String?>(null) }
    var cancelPoId by rememberSaveable { mutableStateOf<String?>(null) }

    val filtered = remember(state.purchaseOrders, statusFilter) {
        if (statusFilter == "ALL") state.purchaseOrders else state.purchaseOrders.filter { it.status.name == statusFilter }
    }
    val selectedPo = remember(state.purchaseOrders, selectedPoId) {
        selectedPoId?.let { id -> state.purchaseOrders.firstOrNull { it.id == id } }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = statusFilter == "ALL",
                    onClick = { statusFilter = "ALL" },
                    label = { Text("الكل") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
            items(SimPurchaseOrderStatus.entries, key = { it.name }) { st ->
                FilterChip(
                    selected = statusFilter == st.name,
                    onClick = { statusFilter = st.name },
                    label = { Text(st.labelAr, maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        MasterDetailPane(
            hasDetailSelection = selectedPo != null,
            masterWeight = 0.56f,
            detailWeight = 0.44f,
            masterContent = {
                PharmaDataTable(
                    items = filtered,
                    keyOf = { it.id },
                    onRowClick = { selectedPoId = it.id },
                    columns = listOf(
                        PharmaTableColumn("رقم الطلب", weight = 1.2f) { Text(it.poNumber, style = PharmaNumericStyles.tableAmount) },
                        PharmaTableColumn("المورد", weight = 1.5f) { Text(supNameById[it.supplierId] ?: it.supplierId, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        PharmaTableColumn("مدفوع / FOC", weight = 1f) { Text("${it.totalOrderedPaidPacks} + ${it.totalOrderedFocPacks}", style = PharmaNumericStyles.tableCell) },
                        PharmaTableColumn("القيمة", weight = 1f, alignEnd = true) { Text(SimulationCalculators.formatIqd(it.totalOrderedCostIqd), style = PharmaNumericStyles.tableAmount) },
                        PharmaTableColumn("الحالة", weight = 1.2f, alignEnd = true) { BusinessStatusChip(it.status.labelAr, poTone(it.status)) }
                    ),
                    compactRowContent = { po ->
                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("po_row_${po.poNumber}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(po.poNumber, style = PharmaNumericStyles.tableAmount)
                                Text("${supNameById[po.supplierId] ?: po.supplierId} • ${SimulationCalculators.formatIqd(po.totalOrderedCostIqd)}", style = PharmaNumericStyles.tableCell, color = scheme.onSurfaceVariant, maxLines = 1)
                            }
                            BusinessStatusChip(po.status.labelAr, poTone(po.status))
                        }
                    }
                )
            },
            detailContent = {
                if (selectedPo == null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extended.cardSurface,
                        border = BorderStroke(1.dp, extended.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        EmptyState(
                            title = "اختر طلب شراء لعرض التفاصيل",
                            message = "يمكنك استلام البضاعة جزئياً أو كلياً، إصدار فاتورة المورد، أو إلغاء الطلب.",
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                } else {
                    PoDetailPanel(
                        po = selectedPo,
                        supplierName = supNameById[selectedPo.supplierId] ?: selectedPo.supplierId,
                        medNameById = medNameById,
                        onClose = { selectedPoId = null },
                        onReceive = { receivePoId = selectedPo.id },
                        onInvoice = {
                            onDispatch(SimulationAction.InvoicePurchaseOrder("ui_inv_po_${selectedPo.id}_${System.nanoTime()}", selectedPo.id))
                        },
                        onCancel = { cancelPoId = selectedPo.id },
                        onOpenInventory = onOpenInventory
                    )
                }
            }
        )
    }

    val receivePo = remember(state.purchaseOrders, receivePoId) {
        receivePoId?.let { id -> state.purchaseOrders.firstOrNull { it.id == id } }
    }
    if (receivePo != null) {
        ReceiveGrnSheet(
            po = receivePo,
            medNameById = medNameById,
            onDismiss = { receivePoId = null },
            onSubmit = { action ->
                val res = onDispatch(action)
                if (res is SimActionResult.Accepted) {
                    receivePoId = null
                }
            }
        )
    }

    val cancelPo = remember(state.purchaseOrders, cancelPoId) {
        cancelPoId?.let { id -> state.purchaseOrders.firstOrNull { it.id == id } }
    }
    if (cancelPo != null) {
        ConfirmationDialog(
            title = "إلغاء طلب الشراء ${cancelPo.poNumber}؟",
            message = "سيتم تحويل حالة الطلب إلى ملغى دون التأثير على المخزون.",
            confirmLabel = "إلغاء الطلب",
            isDestructive = true,
            onConfirm = {
                cancelPoId = null
                onDispatch(SimulationAction.CancelPurchaseOrder("ui_cancel_po_${cancelPo.id}_${System.nanoTime()}", cancelPo.id))
            },
            onDismiss = { cancelPoId = null }
        )
    }
}

@Composable
private fun PoDetailPanel(
    po: SimPurchaseOrder,
    supplierName: String,
    medNameById: Map<String, String>,
    onClose: () -> Unit,
    onReceive: () -> Unit,
    onInvoice: () -> Unit,
    onCancel: () -> Unit,
    onOpenInventory: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val canReceive = po.status == SimPurchaseOrderStatus.ORDERED || po.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
    val canInvoice = po.status == SimPurchaseOrderStatus.RECEIVED
    val canCancel = po.status == SimPurchaseOrderStatus.DRAFT || po.status == SimPurchaseOrderStatus.ORDERED

    StructuredFormSection(
        title = po.poNumber,
        subtitle = "$supplierName • ${po.dateLabel}",
        modifier = Modifier.testTag("po_detail_panel")
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BusinessStatusChip(po.status.labelAr, poTone(po.status))
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
        }
        if (po.note.isNotBlank()) {
            Text(po.note, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        HorizontalDivider(color = extended.divider)
        po.lines.forEach { line ->
            val effCost = SimulationCalculators.effectiveUnitCostAfterFoc(line.orderedPaidPacks, line.orderedFocPacks, line.unitCostIqd)
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text(medNameById[line.medicineId] ?: line.medicineId, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "مطلوب: ${line.orderedPaidPacks} + ${line.orderedFocPacks} FOC • مستلم: ${line.receivedPaidPacks} + ${line.receivedFocPacks} • متبقي: ${line.remainingPaidPacks}+${line.remainingFocPacks}",
                    style = PharmaNumericStyles.tableCell,
                    color = scheme.onSurfaceVariant
                )
                Text(
                    "سعر الوحدة: ${SimulationCalculators.formatIqd(line.unitCostIqd)} • التكلفة الفعالة بعد FOC: ${SimulationCalculators.formatIqd(effCost)}",
                    style = PharmaNumericStyles.tableCell,
                    color = scheme.primary
                )
            }
        }
        HorizontalDivider(color = extended.divider)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("إجمالي قيمة الطلب", style = MaterialTheme.typography.titleSmall)
            Text(SimulationCalculators.formatIqd(po.totalOrderedCostIqd), style = PharmaNumericStyles.kpiValue, color = scheme.primary)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canReceive) {
                Button(
                    onClick = onReceive,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("po_action_receive")
                ) {
                    Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("استلام بضاعة (GRN)")
                }
            }
            if (canInvoice) {
                Button(
                    onClick = onInvoice,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("po_action_invoice")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("إصدار فاتورة مورد تجريبية")
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenInventory,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("فتح المخزون") }
                if (canCancel) {
                    OutlinedButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.critical),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("إلغاء الطلب") }
                }
            }
        }
    }
}

@Composable
private fun GrnSection(
    goodsReceipts: List<SimGoodsReceipt>,
    medNameById: Map<String, String>,
    supNameById: Map<String, String>
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    if (goodsReceipts.isEmpty()) {
        EmptyState(
            title = "لا توجد مستندات استلام GRN بعد",
            message = "افتح طلب شراء بحالة ORDERED أو PARTIALLY_RECEIVED واضغط استلام بضاعة."
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            goodsReceipts.forEach { grn ->
                DocumentPreviewSurface(
                    documentType = "مستند استلام بضاعة (GRN)",
                    documentNumber = grn.grnNumber,
                    dateLabel = grn.dateLabel,
                    headerSubtitle = supNameById[grn.supplierId] ?: grn.supplierId
                ) {
                    grn.lines.forEach { line ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(medNameById[line.medicineId] ?: line.medicineId, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("دفعة ${line.batchNumber} • انتهاء ${line.expiryDateLabel}", style = PharmaNumericStyles.tableCell, color = scheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${line.receivedPaidPacks} + ${line.receivedFocPacks} FOC", style = PharmaNumericStyles.tableAmount)
                                Text("فعالة ${SimulationCalculators.formatIqd(line.effectiveUnitCostIqd)}", style = PharmaNumericStyles.tableCell, color = scheme.primary)
                            }
                        }
                        HorizontalDivider(color = extended.divider)
                    }
                }
            }
        }
    }
}

@Composable
private fun SuppliersSection(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    var selectedSupId by rememberSaveable { mutableStateOf<String?>(null) }
    var payingSupplierId by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedSupplier = remember(state.suppliers, selectedSupId) {
        selectedSupId?.let { id -> state.suppliers.firstOrNull { it.id == id } }
    }

    MasterDetailPane(
        hasDetailSelection = selectedSupplier != null,
        masterWeight = 0.56f,
        detailWeight = 0.44f,
        masterContent = {
            PharmaDataTable(
                items = state.suppliers,
                keyOf = { it.id },
                onRowClick = { selectedSupId = it.id },
                columns = listOf(
                    PharmaTableColumn("المورد", weight = 1.8f) { s ->
                        Column {
                            Text(s.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${s.city} • ${s.categoryFocus}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                        }
                    },
                    PharmaTableColumn("التوريد", weight = 0.7f) { Text("${it.leadTimeDays} يوم", style = PharmaNumericStyles.tableCell) },
                    PharmaTableColumn("الرصيد المستحق", weight = 1.1f, alignEnd = true) { s ->
                        val due = SimulationSelectors.supplierOutstandingIqd(state, s.id)
                        BusinessStatusChip(SimulationCalculators.formatIqd(due), if (due > 0) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS)
                    }
                ),
                compactRowContent = { s ->
                    val due = SimulationSelectors.supplierOutstandingIqd(state, s.id)
                    Row(modifier = Modifier.fillMaxWidth().testTag("sup_row_${s.id}"), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("${s.city} • توريد ${s.leadTimeDays} يوم", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        }
                        BusinessStatusChip(SimulationCalculators.formatIqd(due), if (due > 0) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS)
                    }
                }
            )
        },
        detailContent = {
            if (selectedSupplier == null) {
                Surface(shape = RoundedCornerShape(10.dp), color = extended.cardSurface, border = BorderStroke(1.dp, extended.divider), modifier = Modifier.fillMaxWidth()) {
                    EmptyState(title = "اختر مورداً لعرض الذمم والطلبات", message = "يمكنك تسجيل سداد نقدي للمورد من صندوق الوردية.", modifier = Modifier.padding(24.dp))
                }
            } else {
                SupplierDetailPanel(
                    supplier = selectedSupplier,
                    outstandingIqd = SimulationSelectors.supplierOutstandingIqd(state, selectedSupplier.id),
                    linkedPos = state.purchaseOrders.filter { it.supplierId == selectedSupplier.id },
                    onClose = { selectedSupId = null },
                    onRecordPayment = { payingSupplierId = selectedSupplier.id }
                )
            }
        }
    )

    val payingSup = remember(state.suppliers, payingSupplierId) {
        payingSupplierId?.let { id -> state.suppliers.firstOrNull { it.id == id } }
    }
    if (payingSup != null) {
        val due = SimulationSelectors.supplierOutstandingIqd(state, payingSup.id)
        SupplierPaymentDialog(
            supplier = payingSup,
            outstandingIqd = due,
            onDismiss = { payingSupplierId = null },
            onConfirm = { amount, note ->
                val res = onDispatch(
                    SimulationAction.RecordSupplierPayment(
                        eventId = "ui_pay_sup_${payingSup.id}_${System.nanoTime()}",
                        supplierId = payingSup.id,
                        amountIqd = amount,
                        note = note
                    )
                )
                if (res is SimActionResult.Accepted) {
                    payingSupplierId = null
                }
            }
        )
    }
}

@Composable
private fun SupplierDetailPanel(
    supplier: SimSupplier,
    outstandingIqd: Int,
    linkedPos: List<SimPurchaseOrder>,
    onClose: () -> Unit,
    onRecordPayment: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    StructuredFormSection(title = supplier.name, subtitle = "${supplier.city} • ${supplier.categoryFocus}") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BusinessStatusChip("مدة التوريد: ${supplier.leadTimeDays} يوم", BusinessStatusTone.INFO)
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
        }
        KpiStripCell(
            label = "المستحق للمورد",
            value = SimulationCalculators.formatIqd(outstandingIqd),
            supportingText = "مشتق من الفواتير والسداد في SimulationStore",
            accentColor = if (outstandingIqd > 0) extended.critical else scheme.primary
        )
        Button(
            onClick = onRecordPayment,
            enabled = outstandingIqd > 0,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sup_pay_button")
        ) {
            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text("تسجيل سداد نقدي للمورد")
        }
        HorizontalDivider(color = extended.divider)
        Text("طلبات الشراء المرتبطة (${linkedPos.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        linkedPos.forEach { po ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(po.poNumber, style = PharmaNumericStyles.tableAmount)
                BusinessStatusChip(po.status.labelAr, poTone(po.status))
            }
        }
    }
}

private fun poTone(status: SimPurchaseOrderStatus): BusinessStatusTone = when (status) {
    SimPurchaseOrderStatus.RECEIVED, SimPurchaseOrderStatus.INVOICED -> BusinessStatusTone.SUCCESS
    SimPurchaseOrderStatus.ORDERED, SimPurchaseOrderStatus.PARTIALLY_RECEIVED -> BusinessStatusTone.WARNING
    SimPurchaseOrderStatus.CANCELLED -> BusinessStatusTone.CRITICAL
    SimPurchaseOrderStatus.DRAFT -> BusinessStatusTone.NEUTRAL
}
