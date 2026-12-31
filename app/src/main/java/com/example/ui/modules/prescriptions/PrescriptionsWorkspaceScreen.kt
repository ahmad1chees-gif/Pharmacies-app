package com.example.ui.modules.prescriptions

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPrescription
import com.example.simulation.model.SimPrescriptionStatus
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ContextualOriginBar
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.EmptyState
import com.example.ui.components.KpiStripCell
import com.example.ui.components.MasterDetailPane
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaResponsiveKpiGrid
import com.example.ui.components.PharmaTabItem
import com.example.ui.components.PharmaTabStrip
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection
import com.example.ui.components.TableToolbar
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest

private enum class RxTab(val labelAr: String, val testTag: String) {
    QUEUE("قائمة الوصفات", "rx_tab_queue"),
    HISTORY("السجل والمصروفة", "rx_tab_history"),
    SERVICES("الخدمات الصيدلانية", "rx_tab_services")
}

/**
 * Operational Module 06 (Prescriptions & Pharmaceutical Services) for Phase R4.
 *
 * Boundaries:
 * - Strictly fictional patient & doctor aliases (zero real PHI/medical records).
 * - Approving a prescription NEVER deducts inventory; stock deduction happens solely in POS.
 */
@Composable
fun PrescriptionsWorkspaceScreen(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    onOpenPosWithCart: () -> Unit,
    modifier: Modifier = Modifier,
    navRequest: WorkspaceNavRequest? = null,
    onConsumeNavRequest: (Long) -> Unit = {},
    onReturnToModule: (WorkspaceModule) -> Unit = {}
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var selectedTabName by rememberSaveable { mutableStateOf(RxTab.QUEUE.name) }
    val selectedTab = RxTab.entries.firstOrNull { it.name == selectedTabName } ?: RxTab.QUEUE

    var query by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedRxId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateSheet by rememberSaveable { mutableStateOf(false) }
    var rejectTargetRxId by rememberSaveable { mutableStateOf<String?>(null) }
    var originModuleId by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(navRequest?.requestId) {
        if (navRequest != null) {
            originModuleId = navRequest.sourceModule?.id
            if (navRequest.entityType == WorkspaceEntityType.PRESCRIPTION) {
                val targetId = navRequest.entityId
                val targetRx = targetId?.let { id -> state.prescriptions.firstOrNull { it.id == id } }
                if (targetRx != null) {
                    val targetTab = if (
                        targetRx.status == SimPrescriptionStatus.DISPENSED ||
                        targetRx.status == SimPrescriptionStatus.REJECTED
                    ) {
                        RxTab.HISTORY
                    } else {
                        RxTab.QUEUE
                    }
                    selectedTabName = targetTab.name
                    if (statusFilter != "ALL" && statusFilter != targetRx.status.name) {
                        statusFilter = "ALL"
                    }
                    if (query.isNotBlank()) {
                        query = ""
                    }
                    selectedRxId = targetRx.id
                    if (feedbackIsError) {
                        feedbackMessage = null
                        feedbackIsError = false
                    }
                } else {
                    feedbackMessage = "الوصفة المطلوبة (${targetId.orEmpty()}) غير موجودة حالياً."
                    feedbackIsError = true
                }
            }
            onConsumeNavRequest(navRequest.requestId)
        }
    }

    val originModule = remember(originModuleId) {
        originModuleId?.let { WorkspaceModule.fromId(it) }
    }

    androidx.activity.compose.BackHandler(enabled = selectedRxId != null && !showCreateSheet && rejectTargetRxId == null) {
        selectedRxId = null
    }
    androidx.activity.compose.BackHandler(enabled = selectedRxId == null && selectedTab != RxTab.QUEUE && !showCreateSheet && rejectTargetRxId == null) {
        selectedTabName = RxTab.QUEUE.name
    }

    val stats = remember(state.prescriptions) { SimulationR4Selectors.prescriptionStats(state) }
    val medById = remember(state.medicines) { state.medicines.associateBy { it.id } }

    val activeQueueStatuses = remember {
        listOf(
            SimPrescriptionStatus.NEW,
            SimPrescriptionStatus.UNDER_REVIEW,
            SimPrescriptionStatus.APPROVED
        )
    }
    val historyStatuses = remember {
        listOf(
            SimPrescriptionStatus.DISPENSED,
            SimPrescriptionStatus.REJECTED
        )
    }
    val tabStatusOptions = remember(selectedTab) {
        when (selectedTab) {
            RxTab.QUEUE -> activeQueueStatuses
            RxTab.HISTORY -> historyStatuses
            RxTab.SERVICES -> emptyList()
        }
    }

    val filteredPrescriptions = remember(state.prescriptions, query, statusFilter, selectedTab) {
        val q = query.trim().lowercase()
        state.prescriptions.filter { rx ->
            val matchTab = when (selectedTab) {
                RxTab.QUEUE -> rx.status != SimPrescriptionStatus.DISPENSED && rx.status != SimPrescriptionStatus.REJECTED
                RxTab.HISTORY -> rx.status == SimPrescriptionStatus.DISPENSED || rx.status == SimPrescriptionStatus.REJECTED
                RxTab.SERVICES -> false
            }
            val matchStatus = statusFilter == "ALL" || rx.status.name == statusFilter
            val matchQuery = q.isEmpty() ||
                rx.rxNumber.lowercase().contains(q) ||
                rx.patientAlias.lowercase().contains(q) ||
                rx.doctorName.lowercase().contains(q) ||
                rx.clinicName.lowercase().contains(q)
            matchTab && matchStatus && matchQuery
        }
    }

    val selectedRx = remember(state.prescriptions, selectedRxId) {
        selectedRxId?.let { id -> state.prescriptions.firstOrNull { it.id == id } }
    }

    val dispatchWithFeedback: (SimulationAction) -> SimActionResult = { action ->
        val res = onDispatch(action)
        when (res) {
            is SimActionResult.Accepted -> {
                feedbackMessage = res.summaryAr
                feedbackIsError = false
                if (action is SimulationAction.CreatePrescription && res.referenceId != null) {
                    selectedRxId = res.referenceId
                }
            }
            is SimActionResult.Rejected -> {
                feedbackMessage = res.reasonAr
                feedbackIsError = true
            }
        }
        res
    }

    val activeQueueCount = stats.newCount + stats.underReviewCount + stats.approvedCount
    val historyCount = stats.dispensedCount + stats.rejectedCount
    val ambientWash = remember(extended) {
        Brush.verticalGradient(colors = listOf(extended.ambientGlow, Color.Transparent))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_06")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(ambientWash)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            PharmaPageHeader(
                title = "الوصفات والخدمات الصيدلانية",
                subtitle = "مراجعة الوصفات الافتراضية، التحقق من التوفر، وإرسالها للصرف عبر نقطة البيع",
                leadingEmoji = WorkspaceModule.PRESCRIPTIONS.emoji,
                statusBadge = {
                    BusinessStatusChip(
                        label = if (stats.approvedCount > 0) {
                            "$activeQueueCount معلّقة • ${stats.approvedCount} جاهزة لـ POS"
                        } else {
                            "$activeQueueCount معلّقة"
                        },
                        tone = if (stats.approvedCount > 0) BusinessStatusTone.SUCCESS else BusinessStatusTone.INFO
                    )
                },
                actions = {
                    Button(
                        onClick = { showCreateSheet = true },
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("rx_create_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("وصفة جديدة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            )

            PharmaTabStrip(
            tabs = RxTab.entries.map { tab ->
                PharmaTabItem(
                    id = tab.name,
                    label = tab.labelAr,
                    testTag = tab.testTag,
                    count = when (tab) {
                        RxTab.QUEUE -> activeQueueCount
                        RxTab.HISTORY -> historyCount
                        RxTab.SERVICES -> null
                    }
                )
            },
            selectedTabId = selectedTab.name,
            onSelectTab = { newTabId ->
                selectedTabName = newTabId
                val nextTab = RxTab.entries.firstOrNull { it.name == newTabId } ?: RxTab.QUEUE
                val validStatuses = when (nextTab) {
                    RxTab.QUEUE -> activeQueueStatuses
                    RxTab.HISTORY -> historyStatuses
                    RxTab.SERVICES -> emptyList()
                }
                if (statusFilter != "ALL" && validStatuses.none { it.name == statusFilter }) {
                    statusFilter = "ALL"
                }
                val selectedStatus = selectedRxId?.let { id ->
                    state.prescriptions.firstOrNull { it.id == id }?.status
                }
                if (selectedStatus != null && validStatuses.none { it == selectedStatus }) {
                    selectedRxId = null
                }
            }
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

        if (feedbackMessage != null) {
            PharmaInlineBanner(
                message = feedbackMessage.orEmpty(),
                tone = if (feedbackIsError) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS,
                onDismiss = { feedbackMessage = null },
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("rx_feedback_banner")
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = spacing.maxWorkspaceWidth)
                .align(Alignment.CenterHorizontally)
                .testTag("rx_lazy_column"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                RxTab.SERVICES -> {
                    item { PharmacyServicesCatalogSection() }
                }
                RxTab.QUEUE, RxTab.HISTORY -> {
                    if (selectedTab == RxTab.QUEUE) {
                        // Fictional medical disclaimer banner (shown on default queue tab only)
                        item {
                            PharmaInlineBanner(
                                message = "بيانات مرضى وأطباء افتراضية بالكامل للعرض التجريبي. اعتماد الوصفة لا يخصم المخزون؛ الخصم يتم فقط عبر نقطة البيع POS.",
                                tone = BusinessStatusTone.WARNING,
                                modifier = Modifier.testTag("rx_disclaimer_banner")
                            )
                        }

                        // Responsive KPI Grid (shown on default queue tab only)
                        item {
                            PharmaResponsiveKpiGrid(
                                compactColumns = 2,
                                mediumColumns = 3,
                                expandedColumns = 5,
                                items = listOf(
                                    { m -> KpiStripCell("جديدة", stats.newCount.toString(), "بانتظار المراجعة", scheme.primary, m) },
                                    { m -> KpiStripCell("قيد المراجعة", stats.underReviewCount.toString(), "تدقيق الصيدلي", extended.warning, m) },
                                    { m -> KpiStripCell("معتمدة", stats.approvedCount.toString(), "جاهزة لـ POS", scheme.secondary, m) },
                                    { m -> KpiStripCell("مصروفة", stats.dispensedCount.toString(), "مرتبطة بفاتورة", scheme.primary, m) },
                                    { m -> KpiStripCell("مرفوضة", stats.rejectedCount.toString(), "مسجلة السبب", extended.critical, m) }
                                ),
                                modifier = Modifier.testTag("rx_kpi_grid")
                            )
                        }
                    }
                    item {
                        Surface(
                            shape = PharmaTheme.shapes.medium,
                            color = extended.cardSurface,
                            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                            tonalElevation = PharmaTheme.elevation.card
                        ) {
                            TableToolbar(
                                searchQuery = query,
                                onSearchChange = { query = it },
                                searchPlaceholder = "بحث برقم الوصفة، المريض الافتراضي، أو الطبيب...",
                                resultCountText = "${filteredPrescriptions.size} وصفة",
                                filterOptions = listOf("ALL" to "الكل") + tabStatusOptions.map { it.name to it.labelAr },
                                selectedFilterKey = statusFilter,
                                onSelectFilter = { statusFilter = it },
                                searchTag = "rx_search_input"
                            )
                        }
                    }
                    item {
                        MasterDetailPane(
                            hasDetailSelection = selectedRx != null,
                            masterContent = {
                                PharmaDataTable(
                                    items = filteredPrescriptions,
                                    keyOf = { it.id },
                                    emptyTitle = if (selectedTab == RxTab.QUEUE) "لا توجد وصفات معلّقة حالياً" else "لا توجد وصفات في السجل",
                                    emptyMessage = if (selectedTab == RxTab.QUEUE) {
                                        "عدّل المرشحات أو سجّل وصفة افتراضية جديدة. الوصفات المصروفة والمرفوضة تظهر في تبويب السجل."
                                    } else {
                                        "ستظهر هنا الوصفات المصروفة أو المرفوضة بعد إتمام إجراءاتها."
                                    },
                                    onRowClick = { rx -> selectedRxId = rx.id },
                                    columns = listOf(
                                        PharmaTableColumn("الوصفة", weight = 1.2f) { rx ->
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(rx.rxNumber, style = PharmaNumericStyles.tableAmount, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(rx.dateLabel, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        },
                                        PharmaTableColumn("المريض (افتراضي)", weight = 1.4f) { rx ->
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(rx.patientAlias, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(rx.doctorName, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        },
                                        PharmaTableColumn("الأصناف", weight = 0.6f, alignEnd = true) { rx ->
                                            Text(rx.lines.size.toString(), style = PharmaNumericStyles.tableAmount, maxLines = 1)
                                        },
                                        PharmaTableColumn("الحالة", weight = 1.0f, alignEnd = true) { rx ->
                                            BusinessStatusChip(rx.status.labelAr, prescriptionTone(rx.status))
                                        }
                                    ),
                                    compactRowContent = { rx ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    "${rx.rxNumber} • ${rx.patientAlias}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "${rx.doctorName} • ${rx.lines.size} أصناف • ${rx.dateLabel}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = scheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            BusinessStatusChip(rx.status.labelAr, prescriptionTone(rx.status))
                                        }
                                    }
                                )
                            },
                            detailContent = {
                                if (selectedRx == null) {
                                    Surface(
                                        shape = PharmaTheme.shapes.medium,
                                        color = extended.cardSurface,
                                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider)
                                    ) {
                                        EmptyState(
                                            title = "اختر وصفة لعرض التفاصيل",
                                            message = "اضغط على أي وصفة في القائمة لمراجعتها أو إرسالها إلى نقطة البيع.",
                                            modifier = Modifier.padding(24.dp)
                                        )
                                    }
                                } else {
                                    PrescriptionDetailPanel(
                                        rx = selectedRx,
                                        state = state,
                                        medName = { medById[it]?.tradeName ?: it },
                                        medPrice = { medById[it]?.salePriceIqd ?: 0 },
                                        onBackToList = { selectedRxId = null },
                                        onStartReview = {
                                            dispatchWithFeedback(
                                                SimulationAction.StartPrescriptionReview("ui_rx_rev_${selectedRx.id}_${System.nanoTime()}", selectedRx.id)
                                            )
                                        },
                                        onApprove = {
                                            dispatchWithFeedback(
                                                SimulationAction.ApprovePrescription("ui_rx_app_${selectedRx.id}_${System.nanoTime()}", selectedRx.id)
                                            )
                                        },
                                        onReject = { rejectTargetRxId = selectedRx.id },
                                        onSendToPos = {
                                            val res = dispatchWithFeedback(
                                                SimulationAction.LoadPrescriptionToCart("ui_rx_pos_${selectedRx.id}_${System.nanoTime()}", selectedRx.id)
                                            )
                                            if (res is SimActionResult.Accepted) {
                                                onOpenPosWithCart()
                                            }
                                        }
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
    }

    if (showCreateSheet) {
        CreatePrescriptionSheet(
            medicines = state.medicines,
            onDismiss = { showCreateSheet = false },
            onSubmit = { action ->
                val res = dispatchWithFeedback(action)
                if (res is SimActionResult.Accepted) {
                    showCreateSheet = false
                }
                res
            }
        )
    }

    val rejectTarget = remember(state.prescriptions, rejectTargetRxId) {
        rejectTargetRxId?.let { id -> state.prescriptions.firstOrNull { it.id == id } }
    }
    if (rejectTarget != null) {
        RejectPrescriptionDialog(
            rxNumber = rejectTarget.rxNumber,
            onDismiss = { rejectTargetRxId = null },
            onConfirm = { reason ->
                val res = dispatchWithFeedback(
                    SimulationAction.RejectPrescription(
                        eventId = "ui_rx_rej_${rejectTarget.id}_${System.nanoTime()}",
                        prescriptionId = rejectTarget.id,
                        reason = reason
                    )
                )
                if (res is SimActionResult.Accepted) {
                    rejectTargetRxId = null
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrescriptionDetailPanel(
    rx: SimPrescription,
    state: SimulationState,
    medName: (String) -> String,
    medPrice: (String) -> Int,
    onBackToList: () -> Unit,
    onStartReview: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onSendToPos: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val estimatedTotal = rx.lines.sumOf { medPrice(it.medicineId) * it.quantityPacks }

    Column(
        modifier = Modifier.fillMaxWidth().testTag("rx_detail_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DocumentPreviewSurface(
            documentType = "وصفة طبية افتراضية",
            documentNumber = rx.rxNumber,
            dateLabel = rx.dateLabel,
            headerSubtitle = "${rx.clinicName} • ${rx.doctorName}",
            stampText = rx.status.labelAr
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "المريض (افتراضي): ${rx.patientAlias}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "العمر التقريبي: ${rx.patientAgeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BusinessStatusChip(rx.status.labelAr, prescriptionTone(rx.status))
            }

            if (rx.linkedInvoiceNumber != null) {
                PharmaInlineBanner(
                    message = "تم صرفها عبر الفاتورة: ${rx.linkedInvoiceNumber}",
                    tone = BusinessStatusTone.SUCCESS
                )
            }

            HorizontalDivider(color = extended.divider)
            Text(
                "الأدوية الموصوفة (${rx.lines.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )

            rx.lines.forEach { line ->
                val avail = SimulationSelectors.sellableStockFor(state, line.medicineId)
                val sufficient = avail >= line.quantityPacks
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.subtleSurface.copy(alpha = 0.7f),
                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${medName(line.medicineId)} × ${line.quantityPacks}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            BusinessStatusChip(
                                if (sufficient) "متاح: $avail" else "نقص: $avail",
                                if (sufficient) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                            )
                        }
                        Text(
                            "الجرعة الافتراضية: ${line.dosageInstructions}",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = PharmaTheme.shapes.small,
                color = scheme.primaryContainer.copy(alpha = 0.24f),
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, scheme.primary.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "القيمة التقديرية عند الصرف",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        SimulationCalculators.formatIqd(estimatedTotal),
                        style = PharmaNumericStyles.tableAmount,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        maxLines = 1
                    )
                }
            }

            if (rx.reviewNote.isNotBlank()) {
                Text(
                    "ملاحظة المراجعة: ${rx.reviewNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }

        StructuredFormSection(title = "إجراءات دورة الوصفة") {
            if (rx.status == SimPrescriptionStatus.NEW || rx.status == SimPrescriptionStatus.UNDER_REVIEW) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (rx.status == SimPrescriptionStatus.NEW) {
                        OutlinedButton(
                            onClick = onStartReview,
                            shape = PharmaTheme.shapes.small,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("rx_start_review_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RateReview,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("بدء المراجعة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Button(
                        onClick = onApprove,
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("rx_approve_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("اعتماد", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (rx.status == SimPrescriptionStatus.APPROVED) {
                Button(
                    onClick = onSendToPos,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rx_send_to_pos_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PointOfSale,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("إرسال الأدوية المعتمدة إلى نقطة البيع POS", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (rx.status == SimPrescriptionStatus.NEW || rx.status == SimPrescriptionStatus.UNDER_REVIEW || rx.status == SimPrescriptionStatus.APPROVED) {
                OutlinedButton(
                    onClick = onReject,
                    shape = PharmaTheme.shapes.small,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.critical),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rx_reject_button")
                ) {
                    Text("رفض الوصفة مع ذكر السبب", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            OutlinedButton(
                onClick = onBackToList,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("العودة لقائمة الوصفات", maxLines = 1)
            }
        }
    }
}

private fun prescriptionTone(status: SimPrescriptionStatus): BusinessStatusTone = when (status) {
    SimPrescriptionStatus.NEW -> BusinessStatusTone.INFO
    SimPrescriptionStatus.UNDER_REVIEW -> BusinessStatusTone.WARNING
    SimPrescriptionStatus.APPROVED -> BusinessStatusTone.SUCCESS
    SimPrescriptionStatus.DISPENSED -> BusinessStatusTone.SUCCESS
    SimPrescriptionStatus.REJECTED -> BusinessStatusTone.CRITICAL
}
