package com.example.ui.modules.prescriptions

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePrescriptionSheet(
    medicines: List<SimMedicine>,
    onDismiss: () -> Unit,
    onSubmit: (SimulationAction.CreatePrescription) -> SimActionResult
) {
    val extended = PharmaTheme.extendedColors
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = extended.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("rx_create_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("تسجيل وصفة طبية افتراضية", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }
            Text(
                "استخدم رموزاً أو أسماء افتراضية فقط — لا تُدخل بيانات مرضى حقيقية.",
                style = MaterialTheme.typography.labelSmall,
                color = extended.onWarningContainer
            )

            OutlinedTextField(
                value = patientAlias,
                onValueChange = { patientAlias = it },
                label = { Text("اسم/رمز المريض الافتراضي") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("rx_patient_input")
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = patientAge,
                    onValueChange = { patientAge = it },
                    label = { Text("العمر التقريبي") },
                    singleLine = true,
                    modifier = Modifier.weight(0.45f)
                )
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it },
                    label = { Text("اسم الطبيب الافتراضي") },
                    singleLine = true,
                    modifier = Modifier.weight(0.55f).testTag("rx_doctor_input")
                )
            }
            OutlinedTextField(
                value = clinicName,
                onValueChange = { clinicName = it },
                label = { Text("العيادة / الاختصاص") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = extended.divider)
            Text("إضافة دواء إلى الوصفة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(medicines, key = { it.id }) { med ->
                    FilterChip(
                        selected = med.id == selectedMedId,
                        onClick = { selectedMedId = med.id },
                        label = { Text(med.tradeName.take(18), maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = { Text("العلب") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.3f)
                )
                OutlinedTextField(
                    value = dosageText,
                    onValueChange = { dosageText = it },
                    label = { Text("إرشادات الجرعة") },
                    singleLine = true,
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
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rx_add_line_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("إضافة الدواء للقائمة")
            }

            if (draftLines.isNotEmpty()) {
                draftLines.forEachIndexed { idx, line ->
                    val medName = medicines.firstOrNull { it.id == line.medicineId }?.tradeName ?: line.medicineId
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$medName × ${line.quantityText}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(line.dosage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("ملاحظة عامة (اختياري)") },
                modifier = Modifier.fillMaxWidth()
            )

            if (localError != null) {
                Text(localError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extended.critical)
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
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rx_submit_create_button")
            ) {
                Text("حفظ الوصفة بحالة جديدة")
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
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = extended.cardSurface,
        title = { Text("رفض الوصفة $rxNumber") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("أدخل سبب الرفض ليُحفظ في سجل المراجعة التجريبي.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب الرفض") },
                    modifier = Modifier.fillMaxWidth().testTag("rx_reject_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                enabled = reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = extended.critical),
                modifier = Modifier.heightIn(min = 48.dp).testTag("rx_reject_confirm_button")
            ) { Text("تأكيد الرفض") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        }
    )
}

private data class ConceptualServiceItem(
    val title: String,
    val description: String,
    val stageLabel: String,
    val emoji: String
)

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
                emoji = PharmaEmoji.SERVICE_CONSULT
            ),
            ConceptualServiceItem(
                title = "متابعة الأمراض المزمنة وإعادة الصرف",
                description = "تذكير دوري اختياري بمواعيد إعادة تعبئة أدوية الضغط والسكري والمعدة (دون بيانات حقيقية حالياً).",
                stageLabel = "تصور مستقبلي",
                emoji = PharmaEmoji.ALERT_BELL
            ),
            ConceptualServiceItem(
                title = "فحص السلامة والتعارضات (مفهومي)",
                description = "قائمة تحقق داخلية لإبراز الأصناف التي تتطلب انتباهاً صيدلانياً قبل انتقالها لنقطة البيع.",
                stageLabel = "مفهوم فقط",
                emoji = PharmaEmoji.MED_RX_PROTECTED
            ),
            ConceptualServiceItem(
                title = "تنسيق التوصيل الصيدلاني المحلي",
                description = "تصور مستقبلي لربط الوصفات المعتمدة بمسار توصيل محلي مع تتبع حالة التسليم.",
                stageLabel = "خارج النطاق الحالي",
                emoji = PharmaEmoji.MODULE_PURCHASING
            )
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("الخدمات الصيدلانية في التصور المستقبلي", style = MaterialTheme.typography.titleSmall)
        Text(
            "عرض تصوري للمزايا السريرية والخدمية المخطط لها في النظام الإنتاجي المستقبلي — لا توجد تكاملات طبية خارجية أو تشخيص آلي في هذه المحاكاة.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
        services.forEach { item ->
            Surface(
                shape = PharmaTheme.shapes.small,
                color = extended.cardSurface,
                border = BorderStroke(1.dp, extended.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    PharmaEmojiGlyph(emoji = item.emoji, size = PharmaEmoji.Size.Hero)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            BusinessStatusChip(item.stageLabel, BusinessStatusTone.INFO)
                        }
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
