package com.example.ui.modules.prescriptions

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Receipt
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
import com.example.simulation.engine.SimulationR4Selectors
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPrescription
import com.example.simulation.model.SimPrescriptionStatus
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.EmptyState
import com.example.ui.components.KpiStripCell
import com.example.ui.components.MasterDetailPane
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.StructuredFormSection
import com.example.ui.components.TableToolbar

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
    modifier: Modifier = Modifier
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
    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    val stats = remember(state.prescriptions) { SimulationR4Selectors.prescriptionStats(state) }
    val medById = remember(state.medicines) { state.medicines.associateBy { it.id } }

    val filteredPrescriptions = remember(state.prescriptions, query, statusFilter, selectedTab) {
        val q = query.trim().lowercase()
        state.prescriptions.filter { rx ->
            val matchTab = when (selectedTab) {
                RxTab.HISTORY -> rx.status == SimPrescriptionStatus.DISPENSED || rx.status == SimPrescriptionStatus.REJECTED
                else -> true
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_06")
    ) {
        // Tab bar
        Surface(color = extended.cardSurface, tonalElevation = 0.dp) {
            Column {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(RxTab.entries, key = { it.name }) { tab ->
                        FilterChip(
                            selected = tab == selectedTab,
                            onClick = { selectedTabName = tab.name },
                            label = {
                                Text(
                                    if (tab == RxTab.QUEUE) "${tab.labelAr} (${stats.totalCount})" else tab.labelAr,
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
                    item {
                        Button(
                            onClick = { showCreateSheet = true },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("rx_create_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("وصفة جديدة", maxLines = 1)
                        }
                    }
                }
                HorizontalDivider(color = extended.divider)
            }
        }

        if (feedbackMessage != null) {
            Surface(
                color = if (feedbackIsError) extended.criticalContainer else extended.successContainer,
                modifier = Modifier.fillMaxWidth().testTag("rx_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        feedbackMessage.orEmpty(),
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

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = spacing.maxWorkspaceWidth)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Fictional medical disclaimer banner
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extended.warningContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, extended.warning.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Receipt, contentDescription = null, tint = extended.onWarningContainer, modifier = Modifier.size(18.dp))
                        Text(
                            "بيانات مرضى وأطباء افتراضية بالكامل للعرض التجريبي. اعتماد الوصفة لا يخصم المخزون؛ الخصم يتم فقط عبر نقطة البيع POS.",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.onWarningContainer
                        )
                    }
                }
            }

            // KPI Strip
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    item {
                        KpiStripCell(
                            label = "جديدة",
                            value = stats.newCount.toString(),
                            supportingText = "بانتظار المراجعة",
                            accentColor = scheme.primary,
                            modifier = Modifier.width(136.dp)
                        )
                    }
                    item {
                        KpiStripCell(
                            label = "قيد المراجعة",
                            value = stats.underReviewCount.toString(),
                            supportingText = "تدقيق الصيدلي",
                            accentColor = extended.warning,
                            modifier = Modifier.width(136.dp)
                        )
                    }
                    item {
                        KpiStripCell(
                            label = "معتمدة",
                            value = stats.approvedCount.toString(),
                            supportingText = "جاهزة لـ POS",
                            accentColor = scheme.secondary,
                            modifier = Modifier.width(136.dp)
                        )
                    }
                    item {
                        KpiStripCell(
                            label = "مصروفة",
                            value = stats.dispensedCount.toString(),
                            supportingText = "مرتبطة بفاتورة",
                            accentColor = scheme.primary,
                            modifier = Modifier.width(136.dp)
                        )
                    }
                    item {
                        KpiStripCell(
                            label = "مرفوضة",
                            value = stats.rejectedCount.toString(),
                            supportingText = "مسجلة السبب",
                            accentColor = extended.critical,
                            modifier = Modifier.width(136.dp)
                        )
                    }
                }
            }

            when (selectedTab) {
                RxTab.SERVICES -> {
                    item { PharmacyServicesCatalogSection() }
                }
                RxTab.QUEUE, RxTab.HISTORY -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extended.cardSurface,
                            border = BorderStroke(1.dp, extended.divider),
                            tonalElevation = 0.dp
                        ) {
                            TableToolbar(
                                searchQuery = query,
                                onSearchChange = { query = it },
                                searchPlaceholder = "بحث برقم الوصفة، المريض الافتراضي، أو الطبيب...",
                                resultCountText = "${filteredPrescriptions.size} وصفة",
                                filterOptions = listOf("ALL" to "الكل") + SimPrescriptionStatus.entries.map { it.name to it.labelAr },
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
                                    emptyTitle = "لا توجد وصفات مطابقة",
                                    emptyMessage = "عدّل المرشحات أو سجّل وصفة افتراضية جديدة.",
                                    onRowClick = { rx -> selectedRxId = rx.id },
                                    columns = listOf(
                                        PharmaTableColumn("الوصفة", weight = 1.2f) { rx ->
                                            Column {
                                                Text(rx.rxNumber, style = PharmaNumericStyles.tableAmount)
                                                Text(rx.dateLabel, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                            }
                                        },
                                        PharmaTableColumn("المريض (افتراضي)", weight = 1.4f) { rx ->
                                            Column {
                                                Text(rx.patientAlias, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(rx.doctorName, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                                            }
                                        },
                                        PharmaTableColumn("الأصناف", weight = 0.6f, alignEnd = true) { rx ->
                                            Text(rx.lines.size.toString(), style = PharmaNumericStyles.tableAmount)
                                        },
                                        PharmaTableColumn("الحالة", weight = 1.0f, alignEnd = true) { rx ->
                                            BusinessStatusChip(rx.status.labelAr, prescriptionTone(rx.status))
                                        }
                                    ),
                                    compactRowContent = { rx ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${rx.rxNumber} • ${rx.patientAlias}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${rx.doctorName} • ${rx.lines.size} أصناف", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                                            }
                                            BusinessStatusChip(rx.status.labelAr, prescriptionTone(rx.status))
                                        }
                                    }
                                )
                            },
                            detailContent = {
                                if (selectedRx == null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = extended.cardSurface,
                                        border = BorderStroke(1.dp, extended.divider)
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DocumentPreviewSurface(
            documentType = "وصفة طبية افتراضية",
            documentNumber = rx.rxNumber,
            dateLabel = rx.dateLabel,
            headerSubtitle = "${rx.clinicName} • ${rx.doctorName}",
            stampText = rx.status.labelAr
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("المريض (افتراضي): ${rx.patientAlias}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text("العمر التقريبي: ${rx.patientAgeLabel}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
                BusinessStatusChip(rx.status.labelAr, prescriptionTone(rx.status))
            }

            if (rx.linkedInvoiceNumber != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = extended.successContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "تم صرفها عبر الفاتورة: ${rx.linkedInvoiceNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = extended.onSuccessContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(color = extended.divider)
            Text("الأدوية الموصوفة (${rx.lines.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)

            rx.lines.forEach { line ->
                val avail = SimulationSelectors.sellableStockFor(state, line.medicineId)
                val sufficient = avail >= line.quantityPacks
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = extended.subtleSurface.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${medName(line.medicineId)} × ${line.quantityPacks}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            BusinessStatusChip(
                                if (sufficient) "متاح: $avail" else "نقص: $avail",
                                if (sufficient) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                            )
                        }
                        Text("الجرعة الافتراضية: ${line.dosageInstructions}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("القيمة التقديرية عند الصرف", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                Text(SimulationCalculators.formatIqd(estimatedTotal), style = PharmaNumericStyles.tableAmount, color = scheme.primary)
            }

            if (rx.reviewNote.isNotBlank()) {
                Text("ملاحظة المراجعة: ${rx.reviewNote}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
        }

        StructuredFormSection(title = "إجراءات دورة الوصفة") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (rx.status == SimPrescriptionStatus.NEW) {
                    OutlinedButton(
                        onClick = onStartReview,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("rx_start_review_button")
                    ) {
                        Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("بدء المراجعة", maxLines = 1)
                    }
                }
                if (rx.status == SimPrescriptionStatus.NEW || rx.status == SimPrescriptionStatus.UNDER_REVIEW) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("rx_approve_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اعتماد", maxLines = 1)
                    }
                }
            }

            if (rx.status == SimPrescriptionStatus.APPROVED) {
                Button(
                    onClick = onSendToPos,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rx_send_to_pos_button")
                ) {
                    Icon(Icons.Filled.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إرسال الأدوية المعتمدة إلى نقطة البيع POS")
                }
            }

            if (rx.status == SimPrescriptionStatus.NEW || rx.status == SimPrescriptionStatus.UNDER_REVIEW || rx.status == SimPrescriptionStatus.APPROVED) {
                OutlinedButton(
                    onClick = onReject,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.critical),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rx_reject_button")
                ) {
                    Text("رفض الوصفة مع ذكر السبب")
                }
            }

            OutlinedButton(
                onClick = onBackToList,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("العودة لقائمة الوصفات")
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
