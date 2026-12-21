package com.example.presentation.showcase.modules.purchasing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.components.BadgeTone
import com.example.core.components.PharmaCard
import com.example.core.components.SectionHeader
import com.example.core.components.StatusBadge
import com.example.core.components.showcaseToneColors
import com.example.data.showcase.PhaseP2DemoDataSource
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.DemoPurchaseOrder
import com.example.domain.model.PurchaseOrderStage
import com.example.domain.showcase.ShowcaseDemoCalculators
import com.example.presentation.showcase.modules.ModuleShowcaseTopHeader
import com.example.presentation.showcase.modules.ModuleTabStrip

@Composable
fun PurchasingSuppliersShowcaseScreen(
    onMarkVisited: (String) -> Unit,
    onOpenInventorySection: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onMarkVisited("sec_05") }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedPoId by rememberSaveable { mutableStateOf(PhaseP2DemoDataSource.demoPurchaseOrders.first().id) }
    var selectedFocId by rememberSaveable { mutableStateOf(PhaseP2DemoDataSource.focOffers.first().id) }

    val stageOverrides = remember {
        mutableStateMapOf<String, PurchaseOrderStage>().apply {
            PhaseP2DemoDataSource.demoPurchaseOrders.forEach { put(it.id, it.initialStage) }
        }
    }

    val spacing = PharmaTheme.spacing

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = spacing.maxContentWidth)
                .testTag("purchasing_showcase_list"),
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                ModuleShowcaseTopHeader(
                    sectionNumber = "05",
                    title = "المشتريات والموردون",
                    subtitle = "دليل موردين، مسار طلب شراء ← استلام ← فاتورة، وأمثلة البونص FOC",
                    demoBadgeText = "مسار توضيحي فقط • لا توجد أوامر شراء أو استلام حقيقية",
                    onBack = onBack
                )
            }

            item {
                ModuleTabStrip(
                    tabs = listOf("مسار طلبات الشراء", "دليل الموردين", "البونص FOC"),
                    selectedIndex = selectedTab,
                    onSelectTab = { selectedTab = it },
                    tabTagPrefix = "purchasing_tab"
                )
            }

            when (selectedTab) {
                0 -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "اختر طلب شراء تجريبياً لمعاينة تفاصيله وحالته:",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PhaseP2DemoDataSource.demoPurchaseOrders.forEach { po ->
                                    FilterChip(
                                        selected = po.id == selectedPoId,
                                        onClick = { selectedPoId = po.id },
                                        label = { Text(po.poNumber, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PharmaTheme.extendedColors.successContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("po_select_${po.id}")
                                    )
                                }
                            }
                        }
                    }

                    val activePo = PhaseP2DemoDataSource.demoPurchaseOrders.firstOrNull { it.id == selectedPoId }
                        ?: PhaseP2DemoDataSource.demoPurchaseOrders.first()
                    val currentStage = stageOverrides[activePo.id] ?: activePo.initialStage

                    item {
                        PurchaseOrderWorkflowCard(
                            po = activePo,
                            currentStage = currentStage,
                            onChangeStage = { nextStage -> stageOverrides[activePo.id] = nextStage },
                            onOpenInventorySection = onOpenInventorySection
                        )
                    }
                }

                1 -> {
                    items(PhaseP2DemoDataSource.demoSuppliers, key = { it.id }) { supplier ->
                        val (container, accent) = showcaseToneColors(supplier.accentTone)
                        PharmaCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("supplier_card_${supplier.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(container),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalShipping,
                                        contentDescription = supplier.name,
                                        tint = accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = supplier.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${supplier.city} • ${supplier.categoryFocus}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusBadge("مدة التوريد: ${supplier.leadTimeDays} يوم", BadgeTone.NEUTRAL)
                                StatusBadge("${supplier.activeOffersCount} عروض نشطة", BadgeTone.SUCCESS)
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        SectionHeader(
                            title = "أمثلة الكميات المجانية (FOC)",
                            subtitle = "توضيح أثر البونص المجاني على متوسط التكلفة التقديرية للوحدة",
                            icon = Icons.Filled.CardGiftcard
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PhaseP2DemoDataSource.focOffers.forEach { offer ->
                                FilterChip(
                                    selected = offer.id == selectedFocId,
                                    onClick = { selectedFocId = offer.id },
                                    label = { Text("${offer.paidQty}+${offer.focQty}", style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PharmaTheme.extendedColors.successContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("foc_chip_${offer.id}")
                                )
                            }
                        }
                    }

                    val activeOffer = PhaseP2DemoDataSource.focOffers.firstOrNull { it.id == selectedFocId }
                        ?: PhaseP2DemoDataSource.focOffers.first()
                    val effectiveCost = ShowcaseDemoCalculators.effectiveUnitCostAfterFoc(
                        paidQty = activeOffer.paidQty,
                        focQty = activeOffer.focQty,
                        nominalUnitCostIqd = activeOffer.nominalUnitCostIqd
                    )
                    val totalQty = activeOffer.paidQty + activeOffer.focQty
                    val totalPaid = activeOffer.paidQty * activeOffer.nominalUnitCostIqd

                    item {
                        PharmaCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("foc_detail_card")
                        ) {
                            StatusBadge(activeOffer.title, BadgeTone.SUCCESS, icon = Icons.Filled.CardGiftcard)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(activeOffer.medicineName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = activeOffer.supplierName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = PharmaTheme.extendedColors.divider)
                            Spacer(modifier = Modifier.height(10.dp))
                            SimpleInfoRow("الكمية المدفوعة", "${activeOffer.paidQty} علبة")
                            SimpleInfoRow("الكمية المجانية (FOC)", "${activeOffer.focQty} علبة")
                            SimpleInfoRow("إجمالي المستلم للمخزون", "$totalQty علبة")
                            SimpleInfoRow("إجمالي المبلغ التوضيحي", ShowcaseDemoCalculators.formatIqd(totalPaid))
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = PharmaTheme.extendedColors.successContainer.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("التكلفة الاسمية للعلبة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(ShowcaseDemoCalculators.formatIqd(activeOffer.nominalUnitCostIqd), style = MaterialTheme.typography.titleSmall)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("المتوسط الفعلي بعد FOC", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = ShowcaseDemoCalculators.formatIqd(effectiveCost),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.testTag("foc_effective_cost_text")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        PharmaCard(
                            containerColor = PharmaTheme.extendedColors.subtleSurface,
                            borderColor = PharmaTheme.extendedColors.divider
                        ) {
                            Text("العلاقة بين المشتريات والمخزون", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "عند إتمام الاستلام التوضيحي (GRN) تُضاف الكميات المدفوعة والمجانية (FOC) كدفعات محددة التاريخ إلى المخزون لتسهيل مراقبة الصلاحيات والبيع.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = onOpenInventorySection) {
                                Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("استعراض إدارة المخزون والدفعات")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(spacing.xs)) }
        }
    }
}

@Composable
private fun PurchaseOrderWorkflowCard(
    po: DemoPurchaseOrder,
    currentStage: PurchaseOrderStage,
    onChangeStage: (PurchaseOrderStage) -> Unit,
    onOpenInventorySection: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val stages = PurchaseOrderStage.entries

    PharmaCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("po_detail_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(po.poNumber, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${po.supplierName} • ${po.dateLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(currentStage.labelAr, BadgeTone.SUCCESS)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Interactive visual workflow stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            stages.forEachIndexed { idx, stage ->
                val active = stage.stepIndex <= currentStage.stepIndex
                val isCurrent = stage == currentStage
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        onClick = { onChangeStage(stage) },
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.primary else extended.subtleSurface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else extended.divider
                        ),
                        modifier = Modifier.testTag("po_stage_${stage.stepIndex}")
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (stage) {
                                    PurchaseOrderStage.ORDER_CREATED -> Icons.AutoMirrored.Filled.ReceiptLong
                                    PurchaseOrderStage.GOODS_RECEIVED -> Icons.Filled.Inventory2
                                    PurchaseOrderStage.INVOICED -> Icons.Filled.CheckCircle
                                },
                                contentDescription = stage.labelAr,
                                tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stage.labelAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                    )
                }
                if (idx < stages.lastIndex) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = if (stage.stepIndex < currentStage.stepIndex) MaterialTheme.colorScheme.primary else extended.divider,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = extended.subtleSurface
        ) {
            val explanation = when (currentStage) {
                PurchaseOrderStage.ORDER_CREATED -> "المرحلة 1: إعداد طلب الشراء وتحديد الكميات والعروض المتفق عليها مع المورد (لا أثر على المخزون بعد)."
                PurchaseOrderStage.GOODS_RECEIVED -> "المرحلة 2: استلام البضاعة (GRN) وتسجيل الدفعات وتواريخ الصلاحية والكميات المجانية FOC لترتبط بالمخزون."
                PurchaseOrderStage.INVOICED -> "المرحلة 3: مطابقة فاتورة المشتريات مع ما تم استلامه فعلياً وتوثيق الالتزام التوضيحي."
            }
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = extended.divider)
        Spacer(modifier = Modifier.height(10.dp))

        Text("بنود الطلب التجريبي", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            po.lines.forEach { line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(line.medicineName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "طلب ${line.orderedPacks} + بونص ${line.focBonusPacks} FOC (المجموع ${line.totalReceivedPacks})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = ShowcaseDemoCalculators.formatIqd(line.lineCostIqd),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        SimpleInfoRow("إجمالي القيمة التوضيحية", ShowcaseDemoCalculators.formatIqd(po.totalCostIqd))
        SimpleInfoRow("مجموع الكميات المدفوعة / FOC", "${po.totalPaidPacks} + ${po.totalFocPacks} مجاناً")

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (currentStage != PurchaseOrderStage.INVOICED) {
                Button(
                    onClick = {
                        val next = stages.firstOrNull { it.stepIndex == currentStage.stepIndex + 1 }
                            ?: currentStage
                        onChangeStage(next)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("po_advance_stage_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text("المرحلة التالية")
                }
            } else {
                OutlinedButton(
                    onClick = onOpenInventorySection,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text("معاينة أثر المخزون")
                }
            }
            if (currentStage != PurchaseOrderStage.ORDER_CREATED) {
                OutlinedButton(
                    onClick = { onChangeStage(PurchaseOrderStage.ORDER_CREATED) },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text("إعادة")
                }
            }
        }
    }
}

@Composable
private fun SimpleInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}
