package com.example.ui.modules.prescriptions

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.PrescriptionLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimMedicine
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaEmoji
import com.example.ui.components.PharmaEmojiGlyph
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaModalBottomSheet
import com.example.ui.components.PharmaSurfaceDefaults

private data class DraftRxLine(
    val medicineId: String,
    val quantityText: String,
    val dosage: String
)

private val DraftRxLinesSaver = listSaver<List<DraftRxLine>, String>(
    save = { list -> list.flatMap { listOf(it.medicineId, it.quantityText, it.dosage) } },
    restore = { flat ->
        flat.chunked(3).mapNotNull { chunk ->
            if (chunk.size == 3) DraftRxLine(chunk[0], chunk[1], chunk[2]) else null
        }
    }
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePrescriptionSheet(
    medicines: List<SimMedicine>,
    onDismiss: () -> Unit,
    onSubmit: (SimulationAction.CreatePrescription) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val rxDefaults = remember(medicines) { medicines.filter { it.requiresPrescription }.ifEmpty { medicines } }

    var patientAlias by rememberSaveable { mutableStateOf("") }
    var patientAge by rememberSaveable { mutableStateOf("35 سنة") }
    var doctorName by rememberSaveable { mutableStateOf("") }
    var clinicName by rememberSaveable { mutableStateOf("عيادة افتراضية") }
    var note by rememberSaveable { mutableStateOf("") }
    var selectedMedId by rememberSaveable { mutableStateOf(rxDefaults.firstOrNull()?.id.orEmpty()) }
    var qtyText by rememberSaveable { mutableStateOf("1") }
    var dosageText by rememberSaveable { mutableStateOf("قرص مرتين يومياً بعد الأكل") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    var draftLines by rememberSaveable(stateSaver = DraftRxLinesSaver) { mutableStateOf(emptyList()) }

    PharmaModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag("rx_create_sheet"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(PharmaTheme.shapes.small)
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    "تسجيل وصفة طبية افتراضية",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            PharmaInlineBanner(
                message = "استخدم رموزاً أو أسماء افتراضية فقط — لا تُدخل بيانات مرضى حقيقية.",
                tone = BusinessStatusTone.WARNING
            )

            Text(
                "بيانات المريض والطبيب (افتراضية)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.primary
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = patientAlias,
                    onValueChange = {
                        patientAlias = it
                        if (localError != null) localError = null
                    },
                    label = { Text("اسم/رمز المريض الافتراضي") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.weight(0.65f).testTag("rx_patient_input")
                )
                OutlinedTextField(
                    value = patientAge,
                    onValueChange = { patientAge = it },
                    label = { Text("العمر") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.weight(0.35f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = {
                        doctorName = it
                        if (localError != null) localError = null
                    },
                    label = { Text("اسم الطبيب الافتراضي") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.weight(0.52f).testTag("rx_doctor_input")
                )
                OutlinedTextField(
                    value = clinicName,
                    onValueChange = { clinicName = it },
                    label = { Text("العيادة / الاختصاص") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.weight(0.48f)
                )
            }

            HorizontalDivider(color = extended.divider)

            Text(
                "إضافة دواء إلى الوصفة",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.primary
            )
            if (medicines.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    medicines.forEach { med ->
                        val selected = med.id == selectedMedId
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedMedId = med.id
                                if (localError != null) localError = null
                            },
                            label = {
                                Text(
                                    text = med.tradeName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primaryContainer,
                                selectedLabelColor = scheme.primary
                            )
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = {
                        qtyText = it.filter(Char::isDigit)
                        if (localError != null) localError = null
                    },
                    label = { Text("العلب") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.3f)
                )
                OutlinedTextField(
                    value = dosageText,
                    onValueChange = { dosageText = it },
                    label = { Text("إرشادات الجرعة") },
                    singleLine = true,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.weight(0.7f)
                )
            }
            OutlinedButton(
                onClick = {
                    val qty = qtyText.toIntOrNull() ?: 0
                    if (selectedMedId.isBlank() || qty <= 0) {
                        localError = "اختر دواء وأدخل كمية موجبة."
                    } else if (draftLines.any { it.medicineId == selectedMedId }) {
                        localError = "الصنف مضاف مسبقاً للوصفة."
                    } else {
                        draftLines = draftLines + DraftRxLine(selectedMedId, qty.toString(), dosageText)
                        localError = null
                    }
                },
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rx_add_line_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("إضافة الدواء للقائمة", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            if (draftLines.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "الأدوية المضافة (${draftLines.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant
                    )
                    draftLines.forEachIndexed { idx, line ->
                        val medName = medicines.firstOrNull { it.id == line.medicineId }?.tradeName ?: line.medicineId
                        Surface(
                            shape = PharmaTheme.shapes.small,
                            color = extended.subtleSurface.copy(alpha = 0.7f),
                            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "$medName × ${line.quantityText}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        line.dosage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { draftLines = draftLines.filterIndexed { i, _ -> i != idx } }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "حذف السطر",
                                        tint = extended.critical,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("ملاحظة عامة (اختياري)") },
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )

            if (localError != null) {
                PharmaInlineBanner(
                    message = localError.orEmpty(),
                    tone = BusinessStatusTone.CRITICAL
                )
            }

            Button(
                onClick = {
                    val result = onSubmit(
                        SimulationAction.CreatePrescription(
                            eventId = "ui_rx_create_${System.nanoTime()}",
                            patientAlias = patientAlias,
                            patientAgeLabel = patientAge,
                            doctorName = doctorName,
                            clinicName = clinicName,
                            lines = draftLines.map {
                                PrescriptionLineRequest(
                                    medicineId = it.medicineId,
                                    quantityPacks = it.quantityText.toIntOrNull() ?: 0,
                                    dosageInstructions = it.dosage
                                )
                            },
                            note = note
                        )
                    )
                    if (result is SimActionResult.Rejected) {
                        localError = result.reasonAr
                    }
                },
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rx_submit_create_button")
            ) {
                Text("حفظ الوصفة بحالة جديدة", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun RejectPrescriptionDialog(
    rxNumber: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by rememberSaveable { mutableStateOf("عدم وضوح الجرعة أو مدة الاستخدام") }
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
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
                        .background(extended.criticalContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Block,
                        contentDescription = null,
                        tint = extended.critical,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "رفض الوصفة $rxNumber",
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
                Text(
                    "أدخل سبب الرفض ليُحفظ في سجل المراجعة التجريبي.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب الرفض") },
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().testTag("rx_reject_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                enabled = reason.isNotBlank(),
                shape = PharmaTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(containerColor = extended.critical),
                modifier = Modifier.heightIn(min = 48.dp).testTag("rx_reject_confirm_button")
            ) {
                Text("تأكيد الرفض", maxLines = 1)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء", maxLines = 1)
            }
        }
    )
}

private data class ConceptualServiceItem(
    val title: String,
    val description: String,
    val stageLabel: String,
    val stageTone: BusinessStatusTone,
    val emoji: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PharmacyServicesCatalogSection() {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val services = remember {
        listOf(
            ConceptualServiceItem(
                title = "الاستشارة الدوائية الموثقة",
                description = "نموذج مستقبلي لتوثيق إرشادات الاستخدام ومراجعة التحفظات قبل الصرف من الصيدلي.",
                stageLabel = "تصور مستقبلي",
                stageTone = BusinessStatusTone.INFO,
                emoji = PharmaEmoji.SERVICE_CONSULT
            ),
            ConceptualServiceItem(
                title = "متابعة الأمراض المزمنة وإعادة الصرف",
                description = "تذكير دوري اختياري بمواعيد إعادة تعبئة أدوية الضغط والسكري والمعدة (دون بيانات حقيقية حالياً).",
                stageLabel = "تصور مستقبلي",
                stageTone = BusinessStatusTone.INFO,
                emoji = PharmaEmoji.ALERT_BELL
            ),
            ConceptualServiceItem(
                title = "فحص السلامة والتعارضات (مفهومي)",
                description = "قائمة تحقق داخلية لإبراز الأصناف التي تتطلب انتباهاً صيدلانياً قبل انتقالها لنقطة البيع.",
                stageLabel = "مفهوم فقط",
                stageTone = BusinessStatusTone.WARNING,
                emoji = PharmaEmoji.MED_RX_PROTECTED
            ),
            ConceptualServiceItem(
                title = "تنسيق التوصيل الصيدلاني المحلي",
                description = "تصور مستقبلي لربط الوصفات المعتمدة بمسار توصيل محلي مع تتبع حالة التسليم.",
                stageLabel = "خارج النطاق الحالي",
                stageTone = BusinessStatusTone.NEUTRAL,
                emoji = PharmaEmoji.MODULE_PURCHASING
            )
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = PharmaTheme.shapes.medium,
            color = extended.cardSurface,
            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
            tonalElevation = PharmaTheme.elevation.card,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "الخدمات الصيدلانية في التصور المستقبلي",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    "عرض تصوري للمزايا السريرية والخدمية المخطط لها في النظام الإنتاجي المستقبلي — لا توجد تكاملات طبية خارجية أو تشخيص آلي في هذه المحاكاة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }

        services.forEach { item ->
            Surface(
                shape = PharmaTheme.shapes.medium,
                color = extended.cardSurface,
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                tonalElevation = PharmaTheme.elevation.card,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = extended.subtleSurface,
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            PharmaEmojiGlyph(emoji = item.emoji, size = PharmaEmoji.Size.Hero)
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            BusinessStatusChip(item.stageLabel, item.stageTone)
                        }
                        Text(
                            item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
