package com.example.ui.modules.digitaloffice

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
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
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
import com.example.simulation.engine.SimDocumentSort
import com.example.simulation.engine.SimDocumentStatus
import com.example.simulation.engine.SimDocumentType
import com.example.simulation.engine.SimulationR5Selectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ContextualOriginBar
import com.example.ui.components.EmptyState
import com.example.ui.components.MasterDetailPane
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaTabItem
import com.example.ui.components.PharmaTabStrip
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.TableToolbar
import com.example.ui.modules.finance.formatSimulationReference
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest

private enum class DigitalOfficeTab(val labelAr: String, val testTag: String) {
    DOCUMENTS("مستعرض المستندات", "office_tab_docs"),
    ACTIVITY("سجل النشاط", "office_tab_activity"),
    NOTES("المراسلات والملاحظات", "office_tab_notes")
}

/**
 * Operational Module 09 (Digital Office) for Phase R5.
 *
 * Strictly projects real in-memory entities from [SimulationStore] via [SimulationR5Selectors]:
 * - POs, GRNs, Sale Invoices, Returns, Shift Reports, Prescriptions, Demo Expenses, and Virtual Memos.
 * - Zero fabricated operation documents, zero cloud upload, zero e-signature, zero external sync.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DigitalOfficeWorkspaceScreen(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    onOpenModule: (WorkspaceModule) -> Unit,
    modifier: Modifier = Modifier,
    navRequest: WorkspaceNavRequest? = null,
    onConsumeNavRequest: (Long) -> Unit = {},
    onOpenSourceEntity: ((String, String, SimDocumentType) -> Unit)? = null,
    onReturnToModule: (WorkspaceModule) -> Unit = {}
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var selectedTabName by rememberSaveable { mutableStateOf(DigitalOfficeTab.DOCUMENTS.name) }
    val selectedTab = DigitalOfficeTab.entries.firstOrNull { it.name == selectedTabName } ?: DigitalOfficeTab.DOCUMENTS

    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf("ALL") }
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var sortName by rememberSaveable { mutableStateOf(SimDocumentSort.DATE_DESC.name) }
    val sortMode = SimDocumentSort.entries.firstOrNull { it.name == sortName } ?: SimDocumentSort.DATE_DESC

    var selectedDocId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddNoteDialog by rememberSaveable { mutableStateOf(false) }
    var originModuleId by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    androidx.activity.compose.BackHandler(enabled = selectedDocId != null && !showAddNoteDialog) {
        selectedDocId = null
    }
    androidx.activity.compose.BackHandler(enabled = selectedDocId == null && selectedTab != DigitalOfficeTab.DOCUMENTS && !showAddNoteDialog) {
        selectedTabName = DigitalOfficeTab.DOCUMENTS.name
    }

    val allDocuments = remember(state) { SimulationR5Selectors.buildOfficeDocuments(state) }
    val stats = remember(allDocuments) { SimulationR5Selectors.documentStats(allDocuments) }
    val filteredDocs = remember(allDocuments, typeFilter, statusFilter, query, sortMode) {
        SimulationR5Selectors.filterOfficeDocuments(allDocuments, typeFilter, statusFilter, query, sortMode)
    }
    val activityLog = remember(state) { SimulationR5Selectors.buildActivityLog(state) }

    LaunchedEffect(navRequest?.requestId) {
        if (navRequest != null) {
            originModuleId = navRequest.sourceModule?.id
            if (navRequest.entityType == WorkspaceEntityType.OFFICE_NOTE) {
                val targetId = navRequest.entityId
                val noteExists = !targetId.isNullOrBlank() && state.officeNotes.any { it.id == targetId }
                val docId = "doc_note_${targetId.orEmpty()}"
                if (noteExists && allDocuments.any { it.id == docId }) {
                    selectedTabName = DigitalOfficeTab.DOCUMENTS.name
                    if (typeFilter != "ALL") typeFilter = "ALL"
                    if (statusFilter != "ALL") statusFilter = "ALL"
                    if (query.isNotBlank()) query = ""
                    selectedDocId = docId
                    if (feedbackIsError) {
                        feedbackMessage = null
                        feedbackIsError = false
                    }
                } else {
                    feedbackMessage = "المذكرة المطلوبة (${targetId.orEmpty()}) غير موجودة حالياً."
                    feedbackIsError = true
                }
            }
            onConsumeNavRequest(navRequest.requestId)
        }
    }

    val originModule = remember(originModuleId) {
        originModuleId?.let { WorkspaceModule.fromId(it) }
    }

    val selectedDoc = remember(allDocuments, selectedDocId) {
        selectedDocId?.let { id -> allDocuments.firstOrNull { it.id == id } }
    }
    val relatedDocs = remember(allDocuments, selectedDoc) {
        selectedDoc?.let { SimulationR5Selectors.findRelatedDocuments(allDocuments, it) }.orEmpty()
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
            .testTag("workspace_module_sec_09")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(ambientWash)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            PharmaPageHeader(
                title = "المكتب الرقمي",
                subtitle = "مستعرض المستندات المشتقة من المحاكاة، سجل النشاط، والمذكرات الداخلية",
                leadingEmoji = WorkspaceModule.DIGITAL_OFFICE.emoji,
                statusBadge = {
                    BusinessStatusChip(
                        label = "${stats.totalCount} مستند • ${state.officeNotes.size} مذكرة",
                        tone = BusinessStatusTone.INFO
                    )
                },
                actions = {
                    Button(
                        onClick = { showAddNoteDialog = true },
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("office_add_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("مذكرة جديدة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            )

        PharmaTabStrip(
            tabs = DigitalOfficeTab.entries.map { tab ->
                PharmaTabItem(
                    id = tab.name,
                    label = tab.labelAr,
                    testTag = tab.testTag,
                    count = when (tab) {
                        DigitalOfficeTab.DOCUMENTS -> stats.totalCount
                        DigitalOfficeTab.NOTES -> state.officeNotes.size
                        DigitalOfficeTab.ACTIVITY -> null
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

        if (feedbackMessage != null) {
            PharmaInlineBanner(
                message = feedbackMessage.orEmpty(),
                tone = if (feedbackIsError) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS,
                onDismiss = { feedbackMessage = null },
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("office_feedback_banner")
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = spacing.maxWorkspaceWidth)
                .align(Alignment.CenterHorizontally)
                .testTag("office_lazy_column"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                DigitalOfficeTab.DOCUMENTS -> {
                    // Compact document status distribution strip (shown on Documents tab only)
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("office_status_strip")
                        ) {
                            BusinessStatusChip("الكل: ${stats.totalCount}", BusinessStatusTone.INFO)
                            BusinessStatusChip("مكتمل: ${stats.completedCount}", BusinessStatusTone.SUCCESS)
                            BusinessStatusChip("معتمد: ${stats.approvedCount}", BusinessStatusTone.INFO)
                            BusinessStatusChip("مسودة: ${stats.draftCount}", BusinessStatusTone.WARNING)
                            BusinessStatusChip("ملغي: ${stats.cancelledCount}", BusinessStatusTone.CRITICAL)
                        }
                    }
                    item {
                        Surface(
                            shape = PharmaTheme.shapes.medium,
                            color = extended.cardSurface,
                            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                            tonalElevation = PharmaTheme.elevation.card
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                TableToolbar(
                                    searchQuery = query,
                                    onSearchChange = { query = it },
                                    searchPlaceholder = "بحث برقم المستند، النوع، أو العنوان...",
                                    resultCountText = "${filteredDocs.size} مستند",
                                    filterOptions = listOf("ALL" to "الكل") + SimDocumentType.entries.map { it.name to it.labelAr },
                                    selectedFilterKey = typeFilter,
                                    onSelectFilter = { typeFilter = it },
                                    searchTag = "office_search_input"
                                )
                                HorizontalDivider(color = extended.divider.copy(alpha = 0.6f))
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .padding(top = 4.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    (listOf("ALL" to "كل الحالات") + SimDocumentStatus.entries.map { it.name to it.labelAr }).forEach { (key, label) ->
                                        FilterChip(
                                            selected = statusFilter == key,
                                            onClick = { statusFilter = key },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = scheme.primaryContainer,
                                                selectedLabelColor = scheme.primary
                                            )
                                        )
                                    }
                                    SimDocumentSort.entries.forEach { s ->
                                        FilterChip(
                                            selected = sortMode == s,
                                            onClick = { sortName = s.name },
                                            label = { Text("فرز: ${s.labelAr}", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = extended.infoContainer,
                                                selectedLabelColor = extended.onInfoContainer
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        MasterDetailPane(
                            hasDetailSelection = selectedDoc != null,
                            masterContent = {
                                PharmaDataTable(
                                    items = filteredDocs,
                                    keyOf = { it.id },
                                    emptyTitle = "لا توجد مستندات مطابقة",
                                    emptyMessage = "عدّل البحث أو مرشحات النوع والحالة.",
                                    onRowClick = { doc -> selectedDocId = doc.id },
                                    columns = listOf(
                                        PharmaTableColumn("الرقم / التاريخ", weight = 1.2f) { doc ->
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(doc.docNumber, style = PharmaNumericStyles.tableAmount, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(doc.dateLabel, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        },
                                        PharmaTableColumn("المستند والنوع", weight = 1.8f) { doc ->
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(doc.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(doc.type.labelAr, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        },
                                        PharmaTableColumn("القيمة", weight = 0.9f, alignEnd = true) { doc ->
                                            Text(
                                                doc.amountIqd?.let { SimulationCalculators.formatIqd(it) } ?: "—",
                                                style = PharmaNumericStyles.tableAmount,
                                                color = if (doc.amountIqd != null) scheme.onSurface else scheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        },
                                        PharmaTableColumn("الحالة", weight = 0.9f, alignEnd = true) { doc ->
                                            BusinessStatusChip(doc.status.labelAr, documentStatusTone(doc.status))
                                        }
                                    ),
                                    compactRowContent = { doc ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text("${doc.docNumber} • ${doc.type.labelAr}", style = PharmaNumericStyles.tableAmount, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    buildString {
                                                        append(doc.title)
                                                        doc.amountIqd?.let { append(" • ${SimulationCalculators.formatIqd(it)}") }
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = scheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            BusinessStatusChip(doc.status.labelAr, documentStatusTone(doc.status))
                                        }
                                    }
                                )
                            },
                            detailContent = {
                                if (selectedDoc == null) {
                                    Surface(
                                        shape = PharmaTheme.shapes.medium,
                                        color = extended.cardSurface,
                                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider)
                                    ) {
                                        EmptyState(
                                            title = "اختر مستنداً لمعاينته",
                                            message = "اضغط على أي سجل في المستعرض لعرض تفاصيله ومستنداته المرتبطة.",
                                            modifier = Modifier.padding(24.dp)
                                        )
                                    }
                                } else {
                                    OfficeDocumentDetailPanel(
                                        document = selectedDoc,
                                        relatedDocuments = relatedDocs,
                                        onSelectRelated = { relatedId -> selectedDocId = relatedId },
                                        onOpenSourceModule = { modId -> onOpenModule(WorkspaceModule.fromId(modId)) },
                                        onBackToList = { selectedDocId = null },
                                        onOpenSourceDocument = { doc ->
                                            if (onOpenSourceEntity != null && doc.sourceEntityId.isNotBlank()) {
                                                onOpenSourceEntity(doc.sourceModuleId, doc.sourceEntityId, doc.type)
                                            } else {
                                                onOpenModule(WorkspaceModule.fromId(doc.sourceModuleId))
                                            }
                                        }
                                    )
                                }
                            }
                        )
                    }
                }

                DigitalOfficeTab.ACTIVITY -> {
                    item {
                        PharmaInlineBanner(
                            message = "مجمّع حسب الفئة داخل الجلسة المحلية — بدون طابع زمني موحد بين المصادر.",
                            tone = BusinessStatusTone.INFO,
                            modifier = Modifier.testTag("office_activity_grouping_note")
                        )
                    }
                    if (activityLog.isEmpty()) {
                        item {
                            PharmaDataTable(
                                items = emptyList<com.example.simulation.engine.SimOfficeActivityItem>(),
                                keyOf = { it.id },
                                emptyTitle = "لا يوجد نشاط مسجل بعد",
                                emptyMessage = "نفّذ عمليات شراء أو بيع أو إغلاق وردية لتظهر هنا تلقائياً.",
                                columns = listOf(
                                    PharmaTableColumn("الحدث والمرجع", weight = 1f) { }
                                ),
                                compactRowContent = { }
                            )
                        }
                    } else {
                        val preferredOrder = listOf("حركة مخزون", "قيد مالي", "مذكرة مكتب")
                        val grouped = activityLog.groupBy { it.categoryLabel }
                        val orderedCategories = preferredOrder.filter { grouped.containsKey(it) } +
                            grouped.keys.filter { it !in preferredOrder }
                        orderedCategories.forEach { categoryLabel ->
                            val groupItems = grouped[categoryLabel].orEmpty().take(20)
                            val (catIcon, catTone, catBg, catTint) = when (categoryLabel) {
                                "حركة مخزون" -> arrayOf(Icons.Outlined.Inventory2, BusinessStatusTone.INFO, extended.infoContainer, extended.onInfoContainer)
                                "قيد مالي" -> arrayOf(Icons.Outlined.Payments, BusinessStatusTone.SUCCESS, extended.successContainer, extended.onSuccessContainer)
                                "مذكرة مكتب" -> arrayOf(Icons.Outlined.Description, BusinessStatusTone.WARNING, extended.warningContainer, extended.onWarningContainer)
                                else -> arrayOf(Icons.Outlined.History, BusinessStatusTone.NEUTRAL, extended.subtleSurface, scheme.onSurfaceVariant)
                            }
                            val resolvedIcon = catIcon as androidx.compose.ui.graphics.vector.ImageVector
                            val resolvedTone = catTone as BusinessStatusTone
                            val resolvedBg = catBg as Color
                            val resolvedTint = catTint as Color

                            item(key = "activity_group_$categoryLabel") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(PharmaTheme.shapes.small)
                                                .background(resolvedBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = resolvedIcon,
                                                contentDescription = null,
                                                tint = resolvedTint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = categoryLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        BusinessStatusChip("${groupItems.size} سجل", resolvedTone)
                                    }
                                    PharmaDataTable(
                                        items = groupItems,
                                        keyOf = { it.id },
                                        emptyTitle = "لا يوجد نشاط في هذه الفئة",
                                        emptyMessage = "",
                                        columns = listOf(
                                            PharmaTableColumn("الحدث والمرجع", weight = 1.6f) { act ->
                                                val resolvedRef = remember(state, act.reference) {
                                                    formatSimulationReference(state, act.reference)
                                                }
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(PharmaTheme.shapes.small)
                                                            .background(resolvedBg.copy(alpha = 0.65f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = resolvedIcon,
                                                            contentDescription = null,
                                                            tint = resolvedTint,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(act.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("المرجع: $resolvedRef", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            },
                                            PharmaTableColumn("التفصيل", weight = 1.5f) { act ->
                                                Text(act.detail, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                        ),
                                        compactRowContent = { act ->
                                            val resolvedRef = remember(state, act.reference) {
                                                formatSimulationReference(state, act.reference)
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(PharmaTheme.shapes.small)
                                                        .background(resolvedBg.copy(alpha = 0.65f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = resolvedIcon,
                                                        contentDescription = null,
                                                        tint = resolvedTint,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(act.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                    Text(
                                                        "المرجع: $resolvedRef",
                                                        style = PharmaNumericStyles.badge,
                                                        color = scheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(act.detail, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                DigitalOfficeTab.NOTES -> {
                    item {
                        PharmaDataTable(
                            items = state.officeNotes,
                            keyOf = { it.id },
                            emptyTitle = "لا توجد مذكرات تشغيلية",
                            emptyMessage = "أضف مذكرة محلية لربطها بمستندات الدورة التشغيلية.",
                            onRowClick = { note ->
                                selectedTabName = DigitalOfficeTab.DOCUMENTS.name
                                selectedDocId = "doc_note_${note.id}"
                            },
                            columns = listOf(
                                PharmaTableColumn("الرقم", weight = 1.0f) { n ->
                                    Text(n.noteNumber, style = PharmaNumericStyles.tableAmount, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                PharmaTableColumn("العنوان والمحتوى", weight = 2.0f) { n ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(n.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(n.body, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                },
                                PharmaTableColumn("المرجع", weight = 1.0f, alignEnd = true) { n ->
                                    Text(n.relatedDocRef ?: n.categoryLabel, style = MaterialTheme.typography.labelSmall, color = scheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            ),
                            compactRowContent = { n ->
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            n.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            n.noteNumber,
                                            style = PharmaNumericStyles.tableCell,
                                            color = scheme.primary,
                                            maxLines = 1
                                        )
                                    }
                                    Text(n.body, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        BusinessStatusChip(n.categoryLabel, BusinessStatusTone.INFO)
                                        n.relatedDocRef?.let { ref ->
                                            BusinessStatusChip(ref, BusinessStatusTone.NEUTRAL)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
        }
    }

    if (showAddNoteDialog) {
        AddOfficeNoteDialog(
            suggestedDocNumbers = allDocuments.take(8).map { it.docNumber },
            onDismiss = { showAddNoteDialog = false },
            onSubmit = { action ->
                val res = dispatchWithFeedback(action)
                if (res is SimActionResult.Accepted) showAddNoteDialog = false
                res
            }
        )
    }
}
