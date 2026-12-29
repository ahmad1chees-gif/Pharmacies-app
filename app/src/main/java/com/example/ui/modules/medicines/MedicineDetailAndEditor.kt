package com.example.ui.modules.medicines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimMedicine
import com.example.simulation.model.SimMedicineCategory
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaEmoji
import com.example.ui.components.PharmaEmojiGlyph
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.StructuredFormSection

/**
 * Upgraded Master-Detail panel for a selected medicine.
 * All stock counts, FEFO next-batch hint, linked batches, and alternatives derive live from [state].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicineDetailPanel(
    medicine: SimMedicine,
    state: SimulationState,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onSelectAlternative: (String) -> Unit,
    onOpenInventory: () -> Unit,
    onQuickAddToPos: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenPosView: (() -> Unit)? = null,
    isHiddenByFilters: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val sellable = remember(state.batches, medicine.id) {
        SimulationSelectors.sellableStockFor(state, medicine.id)
    }
    val batches = remember(state.batches, medicine.id) {
        state.batches.filter { it.medicineId == medicine.id }.sortedBy { it.daysToExpiry }
    }
    val fefoNextBatchId = remember(state.batches, medicine.id) {
        SimulationCalculators.selectFefoEligibleBatches(state.batches, medicine.id).firstOrNull()?.id
    }
    val alternatives = remember(state.medicines, medicine.alternativeIds) {
        medicine.alternativeIds.mapNotNull { altId -> state.medicines.firstOrNull { it.id == altId } }
    }

    StructuredFormSection(
        title = medicine.tradeName,
        subtitle = "${medicine.genericName} • ${medicine.strength}",
        modifier = modifier.testTag("med_detail_panel")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MedicineIconStatusPill(
                    label = medicine.category.labelAr,
                    icon = Icons.Outlined.Medication,
                    tone = BusinessStatusTone.INFO
                )
                MedicineRxStatusChip(requiresPrescription = medicine.requiresPrescription)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "إغلاق التفاصيل")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiStripCell(
                label = "سعر البيع",
                value = SimulationCalculators.formatIqd(medicine.salePriceIqd),
                supportingText = "لل${medicine.unitSpec.packName}",
                accentColor = scheme.primary,
                icon = Icons.Outlined.Payments,
                modifier = Modifier.weight(1f)
            )
            KpiStripCell(
                label = "المتاح للبيع",
                value = "$sellable",
                supportingText = "حد الطلب: ${medicine.reorderLevelPacks}",
                accentColor = when {
                    sellable <= 0 -> extended.critical
                    sellable <= medicine.reorderLevelPacks -> extended.warning
                    else -> scheme.secondary
                },
                icon = Icons.Outlined.Inventory2,
                modifier = Modifier.weight(1f)
            )
        }

        if (isHiddenByFilters) {
            PharmaInlineBanner(
                message = "هذا الصنف مخفي حالياً من الجدول بسبب البحث أو التصفية النشطة.",
                tone = BusinessStatusTone.INFO,
                modifier = Modifier.testTag("med_hidden_by_filter_banner")
            )
        }

        MedicineUnitHierarchyCard(unitSpec = medicine.unitSpec)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("med_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text("تعديل", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenInventory,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("med_open_inventory_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text("المخزون", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onOpenPosView != null) {
                    OutlinedButton(
                        onClick = onOpenPosView,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("med_open_in_pos_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PointOfSale,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text("عرض في نقطة البيع", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Button(
                    onClick = onQuickAddToPos,
                    enabled = sellable > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("med_add_to_pos_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text("إضافة للسلة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        HorizontalDivider(color = extended.divider)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Inventory2,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "الدفعات المرتبطة (${batches.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (batches.isEmpty()) {
            Surface(
                shape = PharmaTheme.shapes.small,
                color = extended.subtleSurface.copy(alpha = 0.55f),
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "لا توجد دفعات حالياً — يمكنك استلام دفعة جديدة عبر المشتريات (GRN).",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                batches.forEach { batch ->
                    MedicineLinkedBatchCard(
                        batch = batch,
                        isFefoNext = batch.id == fefoNextBatchId
                    )
                }
            }
        }

        if (alternatives.isNotEmpty()) {
            HorizontalDivider(color = extended.divider)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapHoriz,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "البدائل الدوائية (${alternatives.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                alternatives.forEach { alt ->
                    val altStock = SimulationSelectors.sellableStockFor(state, alt.id)
                    MedicineAlternativeCard(
                        alt = alt,
                        altStock = altStock,
                        onClick = { onSelectAlternative(alt.id) }
                    )
                }
            }
        }
    }
}

/**
 * Upgraded modal editor sheet with FlowRow category chips, icons, Rx switch card,
 * and live unit-hierarchy conversion preview.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MedicineEditorSheet(
    editing: SimMedicine?,
    onDismiss: () -> Unit,
    onSave: (SimulationAction) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var tradeName by rememberSaveable(editing?.id) { mutableStateOf(editing?.tradeName ?: "") }
    var genericName by rememberSaveable(editing?.id) { mutableStateOf(editing?.genericName ?: "") }
    var strength by rememberSaveable(editing?.id) { mutableStateOf(editing?.strength ?: "") }
    var priceText by rememberSaveable(editing?.id) { mutableStateOf(editing?.salePriceIqd?.toString() ?: "") }
    var reorderText by rememberSaveable(editing?.id) { mutableStateOf(editing?.reorderLevelPacks?.toString() ?: "10") }
    var categoryName by rememberSaveable(editing?.id) { mutableStateOf((editing?.category ?: SimMedicineCategory.PAIN_RELIEF).name) }
    var requiresRx by rememberSaveable(editing?.id) { mutableStateOf(editing?.requiresPrescription ?: false) }
    var packName by rememberSaveable(editing?.id) { mutableStateOf(editing?.unitSpec?.packName ?: "علبة") }
    var midUnitName by rememberSaveable(editing?.id) { mutableStateOf(editing?.unitSpec?.midUnitName ?: "شريط") }
    var baseUnitName by rememberSaveable(editing?.id) { mutableStateOf(editing?.unitSpec?.baseUnitName ?: "حبة") }
    var midPerPackText by rememberSaveable(editing?.id) { mutableStateOf((editing?.unitSpec?.midPerPack ?: 2).toString()) }
    var basePerMidText by rememberSaveable(editing?.id) { mutableStateOf((editing?.unitSpec?.basePerMid ?: 10).toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val previewMid = (midPerPackText.toIntOrNull() ?: 2).coerceAtLeast(1)
    val previewBasePerMid = (basePerMidText.toIntOrNull() ?: 10).coerceAtLeast(1)
    val previewBasePerPack = previewMid * previewBasePerMid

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
                .testTag("med_editor_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Medication,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = if (editing == null) "إضافة منتج تجريبي جديد" else "تعديل بيانات المنتج",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            OutlinedTextField(
                value = tradeName,
                onValueChange = { tradeName = it },
                label = { Text("الاسم التجاري *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("med_input_trade_name")
            )
            OutlinedTextField(
                value = genericName,
                onValueChange = { genericName = it },
                label = { Text("الاسم العلمي *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("med_input_generic_name")
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = strength,
                    onValueChange = { strength = it },
                    label = { Text("التركيز *") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("med_input_strength")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit) },
                    label = { Text("سعر البيع (IQD) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("med_input_price")
                )
            }
            OutlinedTextField(
                value = reorderText,
                onValueChange = { reorderText = it.filter(Char::isDigit) },
                label = { Text("حد إعادة الطلب (علبة)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Text("التصنيف", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SimMedicineCategory.entries.forEach { cat ->
                    val selected = categoryName == cat.name
                    FilterChip(
                        selected = selected,
                        onClick = { categoryName = cat.name },
                        leadingIcon = {
                            PharmaEmojiGlyph(
                                emoji = categoryEmoji(cat),
                                size = PharmaEmoji.Size.Inline
                            )
                        },
                        label = { Text(cat.labelAr, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scheme.primaryContainer,
                            selectedLabelColor = scheme.primary,
                            selectedLeadingIconColor = scheme.primary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Surface(
                shape = PharmaTheme.shapes.small,
                color = if (requiresRx) extended.warningContainer.copy(alpha = 0.45f) else extended.subtleSurface.copy(alpha = 0.6f),
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, if (requiresRx) extended.warning.copy(alpha = 0.35f) else extended.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = if (requiresRx) extended.warning else scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text("يتطلب وصفة طبية (Rx)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (requiresRx) "يُصرف بموجب وصفة طبية مسجلة" else "صرف حر دون وصفة (OTC)",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(checked = requiresRx, onCheckedChange = { requiresRx = it })
                }
            }

            if (editing == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Straighten,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("هيكل الوحدات والتعبئة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = packName, onValueChange = { packName = it }, label = { Text("الكبرى") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = midUnitName, onValueChange = { midUnitName = it }, label = { Text("الوسطى") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = baseUnitName, onValueChange = { baseUnitName = it }, label = { Text("الصغرى") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = midPerPackText,
                        onValueChange = { midPerPackText = it.filter(Char::isDigit) },
                        label = { Text("وسطى / كبرى") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = basePerMidText,
                        onValueChange = { basePerMidText = it.filter(Char::isDigit) },
                        label = { Text("صغرى / وسطى") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.infoContainer.copy(alpha = 0.45f),
                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.info.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("med_unit_preview_card")
                ) {
                    Text(
                        text = "معاينة التحويل: 1 ${packName.ifBlank { "علبة" }} = $previewMid ${midUnitName.ifBlank { "شريط" }} = $previewBasePerPack ${baseUnitName.ifBlank { "حبة" }}",
                        style = PharmaNumericStyles.tableCell,
                        color = extended.onInfoContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            if (validationError != null) {
                PharmaInlineBanner(
                    message = validationError.orEmpty(),
                    tone = BusinessStatusTone.CRITICAL,
                    onDismiss = { validationError = null }
                )
            }

            Button(
                onClick = {
                    val price = priceText.toIntOrNull() ?: 0
                    val reorder = reorderText.toIntOrNull() ?: 0
                    val cat = SimMedicineCategory.entries.firstOrNull { it.name == categoryName } ?: SimMedicineCategory.PAIN_RELIEF
                    if (tradeName.isBlank() || genericName.isBlank() || strength.isBlank() || price <= 0) {
                        validationError = "يرجى تعبئة الاسم التجاري والعلمي والتركيز وسعر بيع موجب."
                        return@Button
                    }
                    validationError = null
                    val eventId = "ui_med_${System.nanoTime()}"
                    if (editing == null) {
                        onSave(
                            SimulationAction.AddMedicine(
                                eventId = eventId,
                                tradeName = tradeName,
                                genericName = genericName,
                                strength = strength,
                                category = cat,
                                salePriceIqd = price,
                                requiresPrescription = requiresRx,
                                packName = packName,
                                midUnitName = midUnitName,
                                baseUnitName = baseUnitName,
                                midPerPack = previewMid,
                                basePerMid = previewBasePerMid,
                                reorderLevelPacks = reorder
                            )
                        )
                    } else {
                        onSave(
                            SimulationAction.UpdateMedicine(
                                eventId = eventId,
                                medicineId = editing.id,
                                tradeName = tradeName,
                                genericName = genericName,
                                strength = strength,
                                category = cat,
                                salePriceIqd = price,
                                requiresPrescription = requiresRx,
                                reorderLevelPacks = reorder
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("med_save_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text(if (editing == null) "إضافة إلى الدليل" else "حفظ التعديلات")
            }
        }
    }
}
