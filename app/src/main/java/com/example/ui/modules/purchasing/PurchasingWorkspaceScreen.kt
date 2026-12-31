package com.example.ui.modules.purchasing

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimGoodsReceipt
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.ContextualOriginBar
import com.example.ui.components.EmptyState
import com.example.ui.components.MasterDetailPane
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaLifecycleStrip
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaTabItem
import com.example.ui.components.PharmaTabStrip
import com.example.ui.components.PharmaTableColumn
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest

private enum class PurchasingTab(val labelAr: String, val testTag: String) {
    ORDERS("طلبات الشراء (PO)", "po_tab_orders"),
    GRN("مستندات الاستلام (GRN)", "po_tab_grn"),
    SUPPLIERS("الموردون والذمم", "po_tab_suppliers")
}

/**
 * Operational Module 05 (Purchasing & Suppliers) — upgraded in Phase G3-D.
 * Executes PO -> GRN (full/partial + FOC cost calc) -> Supplier Invoice -> Supplier Payment
 * directly through [SimulationAction] / [SimulationStore].
 */
@Composable
fun PurchasingWorkspaceScreen(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    onOpenInventory: () -> Unit,
    modifier: Modifier = Modifier,
    navRequest: WorkspaceNavRequest? = null,
    onConsumeNavRequest: (Long) -> Unit = {},
    onOpenInventoryBatch: (String) -> Unit = {},
    onReturnToModule: (WorkspaceModule) -> Unit = {}
) {
    val spacing = PharmaTheme.spacing
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion

    var selectedTabName by rememberSaveable { mutableStateOf(PurchasingTab.ORDERS.name) }
    val selectedTab = PurchasingTab.entries.firstOrNull { it.name == selectedTabName } ?: PurchasingTab.ORDERS

    var showCreatePoSheet by rememberSaveable { mutableStateOf(false) }
    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }
    var pendingPoId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingGrnId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingSupplierId by rememberSaveable { mutableStateOf<String?>(null) }
    var originModuleId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(navRequest?.requestId) {
        if (navRequest != null) {
            originModuleId = navRequest.sourceModule?.id
            when (navRequest.entityType) {
                WorkspaceEntityType.PURCHASE_ORDER -> {
                    selectedTabName = PurchasingTab.ORDERS.name
                    val exists = state.purchaseOrders.any { it.id == navRequest.entityId }
                    if (exists) {
                        if (feedbackIsError) {
                            feedbackMessage = null
                            feedbackIsError = false
                        }
                        pendingPoId = navRequest.entityId
                    } else {
                        feedbackMessage = "طلب الشراء المطلوب (${navRequest.entityId}) غير موجود حالياً."
                        feedbackIsError = true
                    }
                }
                WorkspaceEntityType.GOODS_RECEIPT -> {
                    selectedTabName = PurchasingTab.GRN.name
                    val exists = state.goodsReceipts.any { it.id == navRequest.entityId }
                    if (exists) {
                        if (feedbackIsError) {
                            feedbackMessage = null
                            feedbackIsError = false
                        }
                        pendingGrnId = navRequest.entityId
                    } else {
                        feedbackMessage = "مستند الاستلام المطلوب (${navRequest.entityId}) غير موجود حالياً."
                        feedbackIsError = true
                    }
                }
                WorkspaceEntityType.SUPPLIER -> {
                    selectedTabName = PurchasingTab.SUPPLIERS.name
                    val targetSupId = navRequest.entityId
                    if (!targetSupId.isNullOrBlank()) {
                        val exists = state.suppliers.any { it.id == targetSupId }
                        if (exists) {
                            if (feedbackIsError) {
                                feedbackMessage = null
                                feedbackIsError = false
                            }
                            pendingSupplierId = targetSupId
                        } else {
                            feedbackMessage = "المورد المطلوب ($targetSupId) غير موجود حالياً."
                            feedbackIsError = true
                        }
                    }
                }
                else -> Unit
            }
            onConsumeNavRequest(navRequest.requestId)
        }
    }

    val originModule = remember(originModuleId) {
        originModuleId?.let { id -> WorkspaceModule.entries.firstOrNull { it.id == id } }
    }

    BackHandler(enabled = selectedTab != PurchasingTab.ORDERS && !showCreatePoSheet) {
        selectedTabName = PurchasingTab.ORDERS.name
    }

    val medNameById = remember(state.medicines) { state.medicines.associate { it.id to it.tradeName } }
    val supNameById = remember(state.suppliers) { state.suppliers.associate { it.id to it.name } }
    val poNumberById = remember(state.purchaseOrders) { state.purchaseOrders.associate { it.id to it.poNumber } }
    val totalPayables = remember(state.financialEntries, state.suppliers) {
        SimulationSelectors.totalPayablesIqd(state)
    }

    val openPosCount = remember(state.purchaseOrders) {
        state.purchaseOrders.count { it.status == SimPurchaseOrderStatus.ORDERED || it.status == SimPurchaseOrderStatus.DRAFT }
    }
    val partialPosCount = remember(state.purchaseOrders) {
        state.purchaseOrders.count { it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED }
    }
    val completedPosCount = remember(state.purchaseOrders) {
        state.purchaseOrders.count { it.status == SimPurchaseOrderStatus.RECEIVED || it.status == SimPurchaseOrderStatus.INVOICED }
    }
    val cancelledPosCount = remember(state.purchaseOrders) {
        state.purchaseOrders.count { it.status == SimPurchaseOrderStatus.CANCELLED }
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

    val ambientWash = remember(extended) {
        Brush.verticalGradient(colors = listOf(extended.ambientGlow, Color.Transparent))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_05")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(ambientWash)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            PharmaPageHeader(
                title = "المشتريات والموردون",
                subtitle = "دورة PO ← GRN (شاملة FOC) ← فاتورة المورد ← السداد تنعكس على المخزون والمالية",
                leadingEmoji = WorkspaceModule.PURCHASING.emoji,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                statusBadge = {
                    val activePending = openPosCount + partialPosCount
                    BusinessStatusChip(
                        label = if (activePending > 0) {
                            "$activePending بانتظار الاستلام"
                        } else {
                            "${state.purchaseOrders.size} طلب • ${state.suppliers.size} مورد"
                        },
                        tone = if (activePending > 0) BusinessStatusTone.WARNING else BusinessStatusTone.SUCCESS
                    )
                },
                actions = {
                    Button(
                        onClick = { showCreatePoSheet = true },
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("po_create_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text("طلب شراء", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            )

            PharmaTabStrip(
                tabs = PurchasingTab.entries.map { tab ->
                    PharmaTabItem(
                        id = tab.name,
                        label = tab.labelAr,
                        testTag = tab.testTag,
                        count = when (tab) {
                            PurchasingTab.GRN -> state.goodsReceipts.size
                            PurchasingTab.ORDERS -> state.purchaseOrders.size
                            PurchasingTab.SUPPLIERS -> state.suppliers.size
                        }
                    )
                },
                selectedTabId = selectedTab.name,
                onSelectTab = { selectedTabName = it }
            )

            if (originModule != null) {
                ContextualOriginBar(
                    sourceModule = originModule,
                    onReturn = {
                        originModuleId = null
                        onReturnToModule(originModule)
                    },
                    onDismiss = { originModuleId = null },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            AnimatedVisibility(
                visible = feedbackMessage != null,
                enter = fadeIn(tween(if (reducedMotion) 0 else PharmaMotion.FAST_MS)),
                exit = fadeOut(tween(if (reducedMotion) 0 else PharmaMotion.FAST_MS))
            ) {
                if (feedbackMessage != null) {
                    PharmaInlineBanner(
                        message = feedbackMessage.orEmpty(),
                        tone = if (feedbackIsError) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS,
                        onDismiss = { feedbackMessage = null },
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("po_feedback_banner")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = spacing.maxWorkspaceWidth)
                    .align(Alignment.CenterHorizontally)
                    .testTag("po_list_lazy_column"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    PharmaLifecycleStrip(
                        steps = listOf("طلب شراء (PO)", "استلام (GRN + FOC)", "فاتورة المورد", "السداد")
                    )
                }

                item {
                    PurchasingOverviewCard(
                        openPosCount = openPosCount,
                        partialPosCount = partialPosCount,
                        completedPosCount = completedPosCount,
                        cancelledPosCount = cancelledPosCount,
                        grnCount = state.goodsReceipts.size,
                        supplierCount = state.suppliers.size,
                        totalPayablesIqd = totalPayables
                    )
                }

                item {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(PharmaMotion.FAST_MS)) togetherWith fadeOut(tween(PharmaMotion.FAST_MS))
                            }
                        },
                        label = "purchasing_tab_switch"
                    ) { tab ->
                        when (tab) {
                            PurchasingTab.ORDERS -> OrdersSection(
                                state = state,
                                medNameById = medNameById,
                                supNameById = supNameById,
                                onDispatch = dispatchWithFeedback,
                                onOpenInventory = onOpenInventory,
                                initialSelectedPoId = pendingPoId,
                                onConsumePoId = { pendingPoId = null },
                                onOpenGrn = { grnId ->
                                    pendingGrnId = grnId
                                    selectedTabName = PurchasingTab.GRN.name
                                }
                            )
                            PurchasingTab.GRN -> GrnSection(
                                goodsReceipts = state.goodsReceipts,
                                poNumberById = poNumberById,
                                medNameById = medNameById,
                                supNameById = supNameById,
                                initialSelectedGrnId = pendingGrnId,
                                onConsumeGrnId = { pendingGrnId = null },
                                onOpenBatch = onOpenInventoryBatch
                            )
                            PurchasingTab.SUPPLIERS -> SuppliersSection(
                                state = state,
                                onDispatch = dispatchWithFeedback,
                                onOpenPo = { poId ->
                                    pendingPoId = poId
                                    selectedTabName = PurchasingTab.ORDERS.name
                                },
                                initialSelectedSupplierId = pendingSupplierId,
                                onConsumeSupplierId = { pendingSupplierId = null }
                            )
                        }
                    }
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
                    res.referenceId?.let { pendingPoId = it }
                    showCreatePoSheet = false
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrdersSection(
    state: SimulationState,
    medNameById: Map<String, String>,
    supNameById: Map<String, String>,
    onDispatch: (SimulationAction) -> SimActionResult,
    onOpenInventory: () -> Unit,
    initialSelectedPoId: String? = null,
    onConsumePoId: () -> Unit = {},
    onOpenGrn: (String) -> Unit = {}
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val reducedMotion = PharmaTheme.reducedMotion

    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedPoId by rememberSaveable { mutableStateOf<String?>(null) }
    var receivePoId by rememberSaveable { mutableStateOf<String?>(null) }
    var cancelPoId by rememberSaveable { mutableStateOf<String?>(null) }
    var payTargetSupplierId by rememberSaveable { mutableStateOf<String?>(null) }
    var payTargetInvoiceId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(initialSelectedPoId) {
        if (initialSelectedPoId != null) {
            selectedPoId = initialSelectedPoId
            statusFilter = "ALL"
            onConsumePoId()
        }
    }

    BackHandler(enabled = selectedPoId != null && receivePoId == null && cancelPoId == null) {
        selectedPoId = null
    }

    val filtered = remember(state.purchaseOrders, statusFilter) {
        if (statusFilter == "ALL") state.purchaseOrders else state.purchaseOrders.filter { it.status.name == statusFilter }
    }
    val selectedPo = remember(state.purchaseOrders, selectedPoId) {
        selectedPoId?.let { id -> state.purchaseOrders.firstOrNull { it.id == id } }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            FilterChip(
                selected = statusFilter == "ALL",
                onClick = { statusFilter = "ALL" },
                label = { Text("الكل", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = scheme.primaryContainer,
                    selectedLabelColor = scheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("po_filter_all")
            )
            SimPurchaseOrderStatus.entries.forEach { st ->
                FilterChip(
                    selected = statusFilter == st.name,
                    onClick = { statusFilter = st.name },
                    label = { Text(st.labelAr, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = scheme.primaryContainer,
                        selectedLabelColor = scheme.primary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("po_filter_${st.name.lowercase()}")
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
                    selectedKey = selectedPoId,
                    onRowClick = { selectedPoId = it.id },
                    columns = listOf(
                        PharmaTableColumn("رقم الطلب", weight = 1.2f) {
                            Text(
                                it.poNumber,
                                style = PharmaNumericStyles.tableAmount,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("po_row_${it.poNumber}")
                            )
                        },
                        PharmaTableColumn("المورد", weight = 1.45f) {
                            Text(
                                supNameById[it.supplierId] ?: it.supplierId,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        PharmaTableColumn("مدفوع / FOC", weight = 1f) {
                            Text("${it.totalOrderedPaidPacks} + ${it.totalOrderedFocPacks}", style = PharmaNumericStyles.tableCell, maxLines = 1)
                        },
                        PharmaTableColumn("القيمة", weight = 1f, alignEnd = true) {
                            Text(SimulationCalculators.formatIqd(it.totalOrderedCostIqd), style = PharmaNumericStyles.tableAmount, maxLines = 1)
                        },
                        PharmaTableColumn("الحالة", weight = 1.25f, alignEnd = true) {
                            PoStatusBadge(status = it.status)
                        }
                    ),
                    compactRowContent = { po ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .testTag("po_row_${po.poNumber}"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(po.poNumber, style = PharmaNumericStyles.tableAmount, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${supNameById[po.supplierId] ?: po.supplierId} • ${po.totalOrderedPaidPacks}+${po.totalOrderedFocPacks} FOC • ${SimulationCalculators.formatIqd(po.totalOrderedCostIqd)}",
                                    style = PharmaNumericStyles.tableCell,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PoStatusBadge(status = po.status)
                        }
                    }
                )
            },
            detailContent = {
                AnimatedContent(
                    targetState = selectedPo,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            fadeIn(tween(PharmaMotion.FAST_MS)) togetherWith fadeOut(tween(PharmaMotion.FAST_MS))
                        }
                    },
                    label = "po_detail_switch"
                ) { activePo ->
                    if (activePo == null) {
                        Surface(
                            shape = PharmaTheme.shapes.medium,
                            color = extended.cardSurface,
                            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            EmptyState(
                                title = "اختر طلب شراء لعرض التفاصيل",
                                message = "يمكنك استلام البضاعة جزئياً أو كلياً، معاينة فاتورة المورد، أو إلغاء الطلب.",
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        val linkedInvoice = remember(state.financialEntries, activePo.id) {
                            state.financialEntries.lastOrNull {
                                it.type == SimFinancialEntryType.SUPPLIER_INVOICE && it.referenceId == activePo.id
                            }
                        }
                        val invoicePaymentSummary = remember(state.financialEntries, linkedInvoice?.id) {
                            linkedInvoice?.let { SimulationSelectors.supplierInvoicePaymentSummary(state, it.id) }
                        }
                        val supplierOutstandingIqd = remember(state.financialEntries, activePo.supplierId) {
                            SimulationSelectors.supplierOutstandingIqd(state, activePo.supplierId)
                        }
                        val linkedGrns: List<SimGoodsReceipt> = remember(state.goodsReceipts, activePo.id) {
                            state.goodsReceipts.filter { it.purchaseOrderId == activePo.id }
                        }
                        val invoiceEventId = rememberSaveable(activePo.id) {
                            "ui_inv_po_${activePo.id}_${System.nanoTime()}"
                        }
                        PoDetailPanel(
                            po = activePo,
                            supplierName = supNameById[activePo.supplierId] ?: activePo.supplierId,
                            medNameById = medNameById,
                            linkedInvoice = linkedInvoice,
                            invoicePaymentSummary = invoicePaymentSummary,
                            supplierOutstandingIqd = supplierOutstandingIqd,
                            linkedGrns = linkedGrns,
                            onOpenGrn = onOpenGrn,
                            onClose = { selectedPoId = null },
                            onReceive = { receivePoId = activePo.id },
                            onInvoice = {
                                onDispatch(SimulationAction.InvoicePurchaseOrder(invoiceEventId, activePo.id))
                            },
                            onCancel = { cancelPoId = activePo.id },
                            onOpenInventory = onOpenInventory,
                            onPayInvoice = if (linkedInvoice != null) {
                                {
                                    payTargetSupplierId = activePo.supplierId
                                    payTargetInvoiceId = linkedInvoice.id
                                }
                            } else null
                        )
                    }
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
        val cancelEventId = rememberSaveable(cancelPo.id) {
            "ui_cancel_po_${cancelPo.id}_${System.nanoTime()}"
        }
        ConfirmationDialog(
            title = "إلغاء طلب الشراء ${cancelPo.poNumber}؟",
            message = "سيتم تحويل حالة الطلب إلى ملغى دون التأثير على المخزون.",
            confirmLabel = "إلغاء الطلب",
            isDestructive = true,
            onConfirm = {
                cancelPoId = null
                onDispatch(SimulationAction.CancelPurchaseOrder(cancelEventId, cancelPo.id))
            },
            onDismiss = { cancelPoId = null }
        )
    }

    val paySup = remember(state.suppliers, payTargetSupplierId) {
        payTargetSupplierId?.let { id -> state.suppliers.firstOrNull { it.id == id } }
    }
    val payInvId = payTargetInvoiceId
    if (paySup != null && payInvId != null) {
        val supDue = remember(state.financialEntries, paySup.id) {
            SimulationSelectors.supplierOutstandingIqd(state, paySup.id)
        }
        val unallocated = remember(state.financialEntries, paySup.id) {
            SimulationSelectors.unallocatedSupplierPaymentsIqd(state, paySup.id)
        }
        val poNumById = remember(state.purchaseOrders) {
            state.purchaseOrders.associate { it.id to it.poNumber }
        }
        val targetSummary = remember(state.financialEntries, payInvId) {
            SimulationSelectors.supplierInvoicePaymentSummary(state, payInvId)
        }
        if (targetSummary != null) {
            val paymentEventId = rememberSaveable(paySup.id, payInvId) {
                "ui_pay_inv_${payInvId}_${System.nanoTime()}"
            }
            SupplierPaymentDialog(
                supplier = paySup,
                outstandingIqd = supDue,
                openInvoices = listOf(targetSummary),
                initialInvoiceEntryId = targetSummary.invoiceEntryId,
                lockTargetInvoice = true,
                unallocatedPaymentsIqd = unallocated,
                poNumberById = poNumById,
                onDismiss = {
                    payTargetSupplierId = null
                    payTargetInvoiceId = null
                },
                onConfirm = { amount, note, invoiceEntryId ->
                    val res = onDispatch(
                        SimulationAction.RecordSupplierPayment(
                            eventId = paymentEventId,
                            supplierId = paySup.id,
                            amountIqd = amount,
                            note = note,
                            targetInvoiceEntryId = invoiceEntryId
                        )
                    )
                    if (res is SimActionResult.Accepted) {
                        payTargetSupplierId = null
                        payTargetInvoiceId = null
                    }
                    res
                }
            )
        }
    }
}
