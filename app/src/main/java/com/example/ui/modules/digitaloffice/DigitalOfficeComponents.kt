package com.example.ui.modules.digitaloffice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimDocumentStatus
import com.example.simulation.engine.SimOfficeDocument
import com.example.simulation.model.SimActionResult
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaSurfaceDefaults
import com.example.ui.components.StructuredFormSection

fun documentStatusTone(status: SimDocumentStatus): BusinessStatusTone = when (status) {
    SimDocumentStatus.DRAFT -> BusinessStatusTone.WARNING
    SimDocumentStatus.APPROVED -> BusinessStatusTone.INFO
    SimDocumentStatus.COMPLETED -> BusinessStatusTone.SUCCESS
    SimDocumentStatus.CANCELLED -> BusinessStatusTone.CRITICAL
}

@Composable
fun OfficeDocumentDetailPanel(
    document: SimOfficeDocument,
    relatedDocuments: List<SimOfficeDocument>,
    onSelectRelated: (String) -> Unit,
    onOpenSourceModule: (String) -> Unit,
    onBackToList: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSourceDocument: ((SimOfficeDocument) -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("office_document_detail_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DocumentPreviewSurface(
            documentType = document.type.labelAr,
            documentNumber = document.docNumber,
            dateLabel = document.dateLabel,
            headerSubtitle = document.title,
            stampText = document.stampText
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = PharmaTheme.shapes.small,
                color = if (document.amountIqd != null) {
                    scheme.primaryContainer.copy(alpha = 0.22f)
                } else {
                    extended.subtleSurface.copy(alpha = 0.6f)
                },
                border = BorderStroke(
                    PharmaTheme.elevation.hairlineWidth,
                    if (document.amountIqd != null) scheme.primary.copy(alpha = 0.20f) else extended.divider
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        BusinessStatusChip(document.status.labelAr, documentStatusTone(document.status))
                    }
                    document.amountIqd?.let { amt ->
                        Text(
                            SimulationCalculators.formatIqd(amt),
                            style = PharmaNumericStyles.kpiValue,
                            color = scheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }
            HorizontalDivider(color = extended.divider)
            document.details.forEach { (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.44f)
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(0.56f)
                    )
                }
            }
        }

        if (relatedDocuments.isNotEmpty()) {
            StructuredFormSection(
                title = "المستندات المرتبطة (${relatedDocuments.size})",
                subtitle = "اضغط لفتح معاينة أي مستند مرتبط في نفس الدورة"
            ) {
                relatedDocuments.forEach { rel ->
                    Surface(
                        onClick = { onSelectRelated(rel.id) },
                        shape = PharmaTheme.shapes.small,
                        color = extended.subtleSurface.copy(alpha = 0.65f),
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("office_related_${rel.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(PharmaTheme.shapes.small)
                                    .background(scheme.primaryContainer.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    "${rel.type.labelAr} • ${rel.docNumber}",
                                    style = PharmaNumericStyles.tableAmount,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    rel.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BusinessStatusChip(rel.status.labelAr, documentStatusTone(rel.status))
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (document.sourceModuleId != "sec_09") {
                Button(
                    onClick = {
                        if (onOpenSourceDocument != null) {
                            onOpenSourceDocument(document)
                        } else {
                            onOpenSourceModule(document.sourceModuleId)
                        }
                    },
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("office_open_source_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("فتح القسم المصدر", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(
                onClick = onBackToList,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("office_back_to_list_button")
            ) {
                Text("العودة للقائمة", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddOfficeNoteDialog(
    suggestedDocNumbers: List<String>,
    onDismiss: () -> Unit,
    onSubmit: (SimulationAction.AddOfficeNote) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val categories = listOf("تنسيق يومي", "مراجعة مخزون", "متابعة مشتريات", "ملاحظة إدارية")

    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(categories.first()) }
    var docRef by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PharmaSurfaceDefaults.dialogShape,
        containerColor = PharmaSurfaceDefaults.dialogContainerColor,
        tonalElevation = PharmaSurfaceDefaults.dialogTonalElevation,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(PharmaTheme.shapes.small)
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NoteAdd,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    "إضافة مذكرة تشغيلية افتراضية",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PharmaInlineBanner(
                    message = "مراسلة محلية مؤقتة داخل الذاكرة للعرض التصوري فقط (بدون رفع سحابي أو بريد أو توقيع إلكتروني).",
                    tone = BusinessStatusTone.WARNING
                )
                Text(
                    "التصنيف",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = cat == category
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            label = {
                                Text(
                                    cat,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primaryContainer,
                                selectedLabelColor = scheme.primary
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (localError != null) localError = null
                    },
                    label = { Text("عنوان المذكرة") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("office_note_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = {
                        body = it
                        if (localError != null) localError = null
                    },
                    label = { Text("محتوى الملاحظة التشغيلية") },
                    minLines = 2,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("office_note_body_input")
                )
                OutlinedTextField(
                    value = docRef,
                    onValueChange = { docRef = it },
                    label = { Text("رقم مستند مرتبط (اختياري)") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("office_note_ref_input")
                )
                if (suggestedDocNumbers.isNotEmpty()) {
                    Text(
                        "اختيار سريع لمستند مرتبط",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        suggestedDocNumbers.take(5).forEach { num ->
                            FilterChip(
                                selected = docRef == num,
                                onClick = { docRef = num },
                                label = { Text(num, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = extended.infoContainer,
                                    selectedLabelColor = extended.onInfoContainer
                                )
                            )
                        }
                    }
                }
                if (localError != null) {
                    PharmaInlineBanner(
                        message = localError.orEmpty(),
                        tone = BusinessStatusTone.CRITICAL,
                        onDismiss = { localError = null }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val res = onSubmit(
                        SimulationAction.AddOfficeNote(
                            eventId = "ui_note_${System.nanoTime()}",
                            title = title,
                            body = body,
                            categoryLabel = category,
                            relatedDocRef = docRef.ifBlank { null }
                        )
                    )
                    if (res is SimActionResult.Rejected) localError = res.reasonAr
                },
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp).testTag("office_note_confirm_button")
            ) { Text("حفظ المذكرة", maxLines = 1) }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("إلغاء", maxLines = 1) }
        }
    )
}
