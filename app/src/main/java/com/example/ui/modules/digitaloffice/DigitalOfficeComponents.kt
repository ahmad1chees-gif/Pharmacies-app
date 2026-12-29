package com.example.ui.modules.digitaloffice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.simulation.engine.SimDocumentStatus
import com.example.simulation.engine.SimOfficeDocument
import com.example.simulation.model.SimActionResult
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DocumentPreviewSurface(
            documentType = document.type.labelAr,
            documentNumber = document.docNumber,
            dateLabel = document.dateLabel,
            headerSubtitle = document.title,
            stampText = document.stampText
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BusinessStatusChip(document.status.labelAr, documentStatusTone(document.status))
                document.amountIqd?.let { amt ->
                    Text(
                        SimulationCalculators.formatIqd(amt),
                        style = PharmaNumericStyles.kpiValue,
                        color = scheme.primary
                    )
                }
            }
            HorizontalDivider(color = extended.divider)
            document.details.forEach { (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.45f)
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(0.55f)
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
                        color = extended.subtleSurface.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, extended.divider),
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
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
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
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("office_open_source_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("فتح القسم المصدر", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = onBackToList,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("office_back_to_list_button")
            ) {
                Text("العودة للقائمة", maxLines = 1)
            }
        }
    }
}

@Composable
fun AddOfficeNoteDialog(
    suggestedDocNumbers: List<String>,
    onDismiss: () -> Unit,
    onSubmit: (SimulationAction.AddOfficeNote) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
    val categories = listOf("تنسيق يومي", "مراجعة مخزون", "متابعة مشتريات", "ملاحظة إدارية")

    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(categories.first()) }
    var docRef by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extended.cardSurface,
        title = { Text("إضافة مذكرة تشغيلية افتراضية") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "مراسلة محلية مؤقتة داخل الذاكرة للعرض التصوري فقط (بدون رفع سحابي أو بريد أو توقيع إلكتروني).",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.onWarningContainer
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories, key = { it }) { cat ->
                        FilterChip(
                            selected = cat == category,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان المذكرة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("office_note_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("محتوى الملاحظة التشغيلية") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("office_note_body_input")
                )
                OutlinedTextField(
                    value = docRef,
                    onValueChange = { docRef = it },
                    label = { Text("رقم مستند مرتبط (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("office_note_ref_input")
                )
                if (suggestedDocNumbers.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(suggestedDocNumbers.take(5), key = { it }) { num ->
                            TextButton(
                                onClick = { docRef = num },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(num, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
                if (localError != null) {
                    Text(localError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extended.critical)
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
                modifier = Modifier.heightIn(min = 48.dp).testTag("office_note_confirm_button")
            ) { Text("حفظ المذكرة") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        }
    )
}
