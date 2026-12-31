package com.example.ui.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimAlert
import com.example.simulation.model.SimAlertSeverity
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DemoDataIndicator
import com.example.ui.components.EmptyState
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule

private data class GlobalSearchResult(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val targetModule: WorkspaceModule,
    val entityId: String,
    val entityType: WorkspaceEntityType
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
    state: SimulationState,
    onSelectModule: (WorkspaceModule) -> Unit,
    onDismiss: () -> Unit,
    onSelectResult: (WorkspaceModule, String, WorkspaceEntityType) -> Unit = { module, _, _ -> onSelectModule(module) }
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    var query by rememberSaveable { mutableStateOf("") }

    val results = remember(state, query) {
        val q = query.trim().lowercase()
        val all = buildList {
            state.medicines.forEach { med ->
                val stock = SimulationSelectors.sellableStockFor(state, med.id)
                add(
                    GlobalSearchResult(
                        id = "med_${med.id}",
                        title = med.tradeName,
                        subtitle = "${med.genericName} • ${med.strength} • متاح: $stock",
                        badge = "دواء",
                        targetModule = WorkspaceModule.MEDICINES,
                        entityId = med.id,
                        entityType = WorkspaceEntityType.MEDICINE
                    )
                )
            }
            state.batches.forEach { batch ->
                add(
                    GlobalSearchResult(
                        id = "bat_${batch.id}",
                        title = "دفعة ${batch.batchNumber}",
                        subtitle = "انتهاء ${batch.expiryDateLabel} • ${batch.status.labelAr}",
                        badge = "دفعة",
                        targetModule = WorkspaceModule.INVENTORY,
                        entityId = batch.id,
                        entityType = WorkspaceEntityType.BATCH
                    )
                )
            }
            state.suppliers.forEach { sup ->
                add(
                    GlobalSearchResult(
                        id = "sup_${sup.id}",
                        title = sup.name,
                        subtitle = "${sup.city} • ${sup.categoryFocus}",
                        badge = "مورد",
                        targetModule = WorkspaceModule.PURCHASING,
                        entityId = sup.id,
                        entityType = WorkspaceEntityType.SUPPLIER
                    )
                )
            }
            state.purchaseOrders.forEach { po ->
                add(
                    GlobalSearchResult(
                        id = "po_${po.id}",
                        title = po.poNumber,
                        subtitle = "${po.status.labelAr} • ${SimulationCalculators.formatIqd(po.totalOrderedCostIqd)}",
                        badge = "طلب شراء",
                        targetModule = WorkspaceModule.PURCHASING,
                        entityId = po.id,
                        entityType = WorkspaceEntityType.PURCHASE_ORDER
                    )
                )
            }
            state.invoices.forEach { inv ->
                add(
                    GlobalSearchResult(
                        id = "inv_${inv.id}",
                        title = inv.invoiceNumber,
                        subtitle = "${inv.status.labelAr} • ${SimulationCalculators.formatIqd(inv.netTotalIqd)}",
                        badge = "فاتورة",
                        targetModule = WorkspaceModule.POS,
                        entityId = inv.id,
                        entityType = WorkspaceEntityType.INVOICE
                    )
                )
            }
            state.goodsReceipts.forEach { grn ->
                add(
                    GlobalSearchResult(
                        id = "grn_${grn.id}",
                        title = grn.grnNumber,
                        subtitle = "${grn.dateLabel} • ${grn.lines.size} أصناف مستلمة",
                        badge = "استلام GRN",
                        targetModule = WorkspaceModule.PURCHASING,
                        entityId = grn.id,
                        entityType = WorkspaceEntityType.GOODS_RECEIPT
                    )
                )
            }
            state.saleReturns.forEach { ret ->
                add(
                    GlobalSearchResult(
                        id = "ret_${ret.id}",
                        title = ret.returnNumber,
                        subtitle = "فاتورة ${ret.originalInvoiceNumber} • ${SimulationCalculators.formatIqd(ret.refundTotalIqd)}",
                        badge = "مرتجع",
                        targetModule = WorkspaceModule.POS,
                        entityId = ret.id,
                        entityType = WorkspaceEntityType.SALE_RETURN
                    )
                )
            }
            state.prescriptions.forEach { rx ->
                add(
                    GlobalSearchResult(
                        id = "rx_${rx.id}",
                        title = rx.rxNumber,
                        subtitle = "${rx.patientAlias} • ${rx.doctorName} • ${rx.status.labelAr}",
                        badge = "وصفة",
                        targetModule = WorkspaceModule.PRESCRIPTIONS,
                        entityId = rx.id,
                        entityType = WorkspaceEntityType.PRESCRIPTION
                    )
                )
            }
            state.demoExpenses.forEach { exp ->
                add(
                    GlobalSearchResult(
                        id = "exp_${exp.id}",
                        title = "${exp.expenseNumber} • ${exp.title}",
                        subtitle = "${exp.category.labelAr} • ${SimulationCalculators.formatIqd(exp.amountIqd)}",
                        badge = "مصروف",
                        targetModule = WorkspaceModule.FINANCE,
                        entityId = exp.id,
                        entityType = WorkspaceEntityType.EXPENSE
                    )
                )
            }
            state.shifts.forEach { shift ->
                add(
                    GlobalSearchResult(
                        id = "shf_${shift.id}",
                        title = "${shift.shiftCode} • ${shift.labelAr}",
                        subtitle = "${shift.pharmacistName} • ${shift.status.labelAr}",
                        badge = "وردية",
                        targetModule = WorkspaceModule.STAFF_SHIFTS,
                        entityId = shift.id,
                        entityType = WorkspaceEntityType.SHIFT
                    )
                )
            }
            state.officeNotes.forEach { note ->
                add(
                    GlobalSearchResult(
                        id = "note_${note.id}",
                        title = "${note.noteNumber} • ${note.title}",
                        subtitle = "${note.categoryLabel} • ${note.dateLabel}",
                        badge = "مذكرة",
                        targetModule = WorkspaceModule.DIGITAL_OFFICE,
                        entityId = note.id,
                        entityType = WorkspaceEntityType.OFFICE_NOTE
                    )
                )
            }
        }
        if (q.isEmpty()) all.take(12) else all.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) || it.badge.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = PharmaTheme.shapes.extraLarge,
        containerColor = extended.elevatedSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag("global_search_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(PharmaTheme.shapes.small)
                            .background(extended.infoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = extended.info,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text("البحث الشامل في المحاكاة", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                        Text("أدوية، دفعات، موردون، طلبات شراء، استلام، فواتير ومرتجعات، وصفات، مصاريف، ورديات ومذكرات", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث عن دواء، دفعة، مورد، PO، GRN، فاتورة، مرتجع، وصفة، وردية...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = PharmaTheme.shapes.small,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = extended.divider,
                    unfocusedContainerColor = extended.subtleSurface.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )
            if (results.isEmpty()) {
                EmptyState(title = "لا توجد نتائج مطابقة", message = "جرّب كلمة مثل Amoxicillin أو B-2409-Q أو INV-DEMO-2041 أو وصفة أو وردية.")
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                ) {
                    items(results, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable {
                                    onSelectResult(item.targetModule, item.entityId, item.entityType)
                                    onDismiss()
                                }
                                .padding(vertical = 8.dp)
                                .testTag("search_result_${item.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BusinessStatusChip(label = item.badge, tone = BusinessStatusTone.INFO)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.subtitle, style = PharmaNumericStyles.tableCell, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
                        }
                        HorizontalDivider(color = extended.divider)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsPanelSheet(
    alerts: List<SimAlert>,
    onReviewAlert: (String) -> Unit,
    onOpenModule: (WorkspaceModule) -> Unit,
    onDismiss: () -> Unit,
    onOpenAlertTarget: (WorkspaceModule, String?) -> Unit = { module, _ -> onOpenModule(module) }
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val sortedAlerts = remember(alerts) {
        alerts.sortedBy {
            when (it.severity) {
                SimAlertSeverity.CRITICAL -> 0
                SimAlertSeverity.WARNING -> 1
                SimAlertSeverity.INFO -> 2
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = PharmaTheme.shapes.extraLarge,
        containerColor = extended.elevatedSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag("notifications_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(PharmaTheme.shapes.small)
                            .background(extended.warningContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = extended.warning,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text("مركز التنبيهات الحية (${sortedAlerts.size})", style = MaterialTheme.typography.titleMedium)
                        Text("مشتقة مباشرةً من المخزون والمشتريات والورديات", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }
            HorizontalDivider(color = extended.divider)

            if (sortedAlerts.isEmpty()) {
                EmptyState(
                    title = "لا توجد تنبيهات نشطة",
                    message = "تمت مراجعة جميع التنبيهات الحالية في المحاكاة.",
                    icon = Icons.Outlined.CheckCircle
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sortedAlerts, key = { it.id }) { alert ->
                        val (tone, accent) = when (alert.severity) {
                            SimAlertSeverity.CRITICAL -> BusinessStatusTone.CRITICAL to extended.critical
                            SimAlertSeverity.WARNING -> BusinessStatusTone.WARNING to extended.warning
                            SimAlertSeverity.INFO -> BusinessStatusTone.INFO to extended.info
                        }
                        Surface(
                            shape = PharmaTheme.shapes.medium,
                            color = extended.cardSurface,
                            border = BorderStroke(1.dp, extended.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alert_item_${alert.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .fillMaxHeight()
                                        .background(accent)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(alert.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    BusinessStatusChip(
                                        label = when (alert.severity) {
                                            SimAlertSeverity.CRITICAL -> "حرج"
                                            SimAlertSeverity.WARNING -> "تنبيه"
                                            SimAlertSeverity.INFO -> "معلومة"
                                        },
                                        tone = tone
                                    )
                                }
                                Text(alert.description, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = { onReviewAlert(alert.id) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("review_alert_${alert.id}")
                                    ) {
                                        Text("تمت المراجعة")
                                    }
                                    TextButton(
                                        onClick = {
                                            onOpenAlertTarget(WorkspaceModule.fromId(alert.relatedSectionId), alert.referenceId)
                                            onDismiss()
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("فتح القسم")
                                    }
                                }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimulationControlSheet(
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    onRequestResetDemo: () -> Unit,
    onDismiss: () -> Unit,
    motionPreference: MotionPreference = MotionPreference.AUTO,
    onSelectMotionPreference: (MotionPreference) -> Unit = {},
    onSwitchSystem: (() -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = PharmaTheme.shapes.extraLarge,
        containerColor = extended.elevatedSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("demo_control_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DemoDataIndicator(label = "DEMO MODE • محاكاة محلية")
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }
            PharmaInlineBanner(
                title = "بيئة تشغيل معزولة دون إنترنت",
                message = "يعمل التطبيق بالكامل ببيانات تجريبية مؤقتة أثناء الجلسة فقط. لا تُحفظ أي عمليات تجارية على السحابة ولا تُنفَّذ مدفوعات حقيقية.",
                tone = BusinessStatusTone.INFO
            )
            HorizontalDivider(color = extended.divider)
            Text("المظهر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(ThemePreference.SYSTEM, "تلقائي", Icons.Outlined.BrightnessAuto),
                    Triple(ThemePreference.LIGHT, "فاتح", Icons.Outlined.LightMode),
                    Triple(ThemePreference.DARK, "داكن", Icons.Outlined.DarkMode)
                ).forEach { (pref, label, iconVec) ->
                    val selected = themePreference == pref
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTheme(pref) },
                        leadingIcon = { Icon(iconVec, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        shape = PharmaTheme.shapes.small,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = extended.divider,
                            selectedBorderColor = scheme.primary.copy(alpha = 0.35f)
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = extended.successContainer,
                            selectedLabelColor = scheme.primary
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                }
            }
            HorizontalDivider(color = extended.divider)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("الحركة والمؤثرات البصرية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                Text(
                    "تلقائي: يتبع إعدادات النظام • مخففة: يقلّل الحركات والمؤثرات غير الضرورية.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(MotionPreference.AUTO, "تلقائي", Icons.Outlined.AutoAwesome),
                    Triple(MotionPreference.REDUCED, "مخففة", Icons.Outlined.Bolt)
                ).forEach { (pref, label, iconVec) ->
                    val selected = motionPreference == pref
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMotionPreference(pref) },
                        leadingIcon = { Icon(iconVec, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        shape = PharmaTheme.shapes.small,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = extended.divider,
                            selectedBorderColor = scheme.primary.copy(alpha = 0.35f)
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = extended.successContainer,
                            selectedLabelColor = scheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("motion_pref_${pref.name}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            if (onSwitchSystem != null) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSwitchSystem()
                    },
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("control_sheet_switch_system_button")
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("تبديل النظام (العودة للبوابة)", maxLines = 1)
                }
            }
            Button(
                onClick = {
                    onDismiss()
                    onRequestResetDemo()
                },
                shape = PharmaTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(containerColor = extended.critical),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("control_sheet_reset_demo_button")
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("إعادة ضبط بيانات المحاكاة (Reset Demo)")
            }
        }
    }
}
