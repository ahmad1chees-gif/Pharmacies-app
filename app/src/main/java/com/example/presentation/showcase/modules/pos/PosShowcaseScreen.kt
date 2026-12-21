package com.example.presentation.showcase.modules.pos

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.components.BadgeTone
import com.example.core.components.PharmaCard
import com.example.core.components.SectionHeader
import com.example.core.components.StatusBadge
import com.example.data.showcase.PhaseP2DemoDataSource
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.PosCartItem
import com.example.domain.model.PosPaymentMode
import com.example.domain.showcase.ShowcaseDemoCalculators
import com.example.presentation.showcase.modules.MedicinePackageBadge
import com.example.presentation.showcase.modules.ModuleShowcaseTopHeader
import com.example.presentation.showcase.modules.ModuleTabStrip
import kotlin.math.roundToInt

@Composable
fun PosShowcaseScreen(
    onMarkVisited: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onMarkVisited("sec_04") }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var discountPercent by rememberSaveable { mutableIntStateOf(0) }
    var paymentModeKey by rememberSaveable { mutableStateOf(PosPaymentMode.SPLIT.id) }
    var splitCashPercent by rememberSaveable { mutableIntStateOf(60) }
    var refundAmountIqd by rememberSaveable {
        mutableIntStateOf(PhaseP2DemoDataSource.RETURN_DEMO_PRESET_REFUND_IQD)
    }

    val cartQuantities = remember {
        mutableStateMapOf<String, Int>().apply {
            put("med_01", 2)
            put("med_04", 1)
        }
    }

    val catalog = PhaseP2DemoDataSource.initialPosCatalogIds.mapNotNull {
        PhaseP2DemoDataSource.findMedicineById(it)
    }
    val cartItems = catalog.mapNotNull { med ->
        val qty = cartQuantities[med.id] ?: 0
        if (qty > 0) PosCartItem(med, qty) else null
    }
    val totalCartCount = cartItems.sumOf { it.quantity }
    val subtotalIqd = ShowcaseDemoCalculators.cartSubtotalIqd(cartItems)
    val discountIqd = ShowcaseDemoCalculators.discountAmountIqd(subtotalIqd, discountPercent)
    val netTotalIqd = ShowcaseDemoCalculators.netTotalIqd(subtotalIqd, discountPercent)

    val paymentMode = PosPaymentMode.entries.firstOrNull { it.id == paymentModeKey }
        ?: PosPaymentMode.SPLIT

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
                .testTag("pos_showcase_list"),
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                ModuleShowcaseTopHeader(
                    sectionNumber = "04",
                    title = "المبيعات ونقطة البيع",
                    subtitle = "سلة تفاعلية، فاتورة تجريبية، دفع مجزأ، وسيناريو إرجاع توضيحي",
                    demoBadgeText = "تجربة تصورية فقط • لا توجد مبيعات أو مدفوعات حقيقية",
                    onBack = onBack
                )
            }

            item {
                ModuleTabStrip(
                    tabs = listOf("السلة والمنتجات", "الفاتورة والدفع", "سيناريو المرتجع"),
                    selectedIndex = selectedTab,
                    onSelectTab = { selectedTab = it },
                    tabTagPrefix = "pos_tab",
                    badgeCounts = if (totalCartCount > 0) mapOf(0 to totalCartCount, 1 to totalCartCount) else emptyMap()
                )
            }

            when (selectedTab) {
                0 -> {
                    // Live Cart Summary Header
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pos_cart_summary_bar"),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.primary,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ShoppingCart,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Column {
                                        Text(
                                            text = "السلة التجريبية ($totalCartCount قطع)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Text(
                                            text = ShowcaseDemoCalculators.formatIqd(netTotalIqd),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.testTag("pos_cart_total_text")
                                        )
                                    }
                                }
                                Button(
                                    onClick = { selectedTab = 1 },
                                    shape = MaterialTheme.shapes.small,
                                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.onPrimary,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("pos_open_invoice_button")
                                ) {
                                    Text("معاينة الفاتورة")
                                }
                            }
                        }
                    }

                    // Active Cart Items
                    if (cartItems.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "الأصناف المضافة في السلة",
                                icon = Icons.Filled.ShoppingCart,
                                trailing = {
                                    TextButton(
                                        onClick = { cartQuantities.clear() },
                                        modifier = Modifier.testTag("pos_clear_cart_button")
                                    ) {
                                        Text("تفريغ")
                                    }
                                }
                            )
                        }
                        items(cartItems, key = { "cart_${it.medicine.id}" }) { item ->
                            PharmaCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pos_cart_item_${item.medicine.id}"),
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.medicine.tradeName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${ShowcaseDemoCalculators.formatIqd(item.medicine.priceIqd)} × ${item.quantity} = ${ShowcaseDemoCalculators.formatIqd(item.lineTotalIqd)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                val next = item.quantity - 1
                                                if (next <= 0) cartQuantities.remove(item.medicine.id)
                                                else cartQuantities[item.medicine.id] = next
                                            },
                                            modifier = Modifier.testTag("pos_dec_${item.medicine.id}")
                                        ) {
                                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص")
                                        }
                                        Text(
                                            text = item.quantity.toString(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(
                                            onClick = { cartQuantities[item.medicine.id] = item.quantity + 1 },
                                            modifier = Modifier.testTag("pos_inc_${item.medicine.id}")
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "زيادة")
                                        }
                                        IconButton(
                                            onClick = { cartQuantities.remove(item.medicine.id) },
                                            modifier = Modifier.testTag("pos_remove_${item.medicine.id}")
                                        ) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "إزالة",
                                                tint = PharmaTheme.extendedColors.critical
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Catalog quick add
                    item {
                        SectionHeader(
                            title = "أضف منتجات تجريبية إلى السلة",
                            subtitle = "اضغط على أي صنف لإضافته وتحديث الفاتورة فوراً",
                            icon = Icons.Filled.AddShoppingCart
                        )
                    }

                    items(catalog, key = { "cat_${it.id}" }) { med ->
                        PharmaCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MedicinePackageBadge(
                                    formVisual = med.formVisual,
                                    accentTone = med.accentTone,
                                    size = 46.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = med.tradeName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ShowcaseDemoCalculators.formatIqd(med.priceIqd),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { cartQuantities[med.id] = (cartQuantities[med.id] ?: 0) + 1 },
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.testTag("pos_add_${med.id}")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("إضافة")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Live Invoice Preview
                    item {
                        PharmaCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pos_invoice_card")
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
                                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("فاتورة تجريبية #DEMO-108", style = MaterialTheme.typography.titleMedium)
                                }
                                StatusBadge("غير قانونية • للعرض", BadgeTone.WARNING)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = PharmaTheme.extendedColors.divider)
                            Spacer(modifier = Modifier.height(10.dp))

                            if (cartItems.isEmpty()) {
                                Text(
                                    text = "السلة فارغة حالياً — أضف منتجات من التبويب الأول لتحديث الفاتورة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    cartItems.forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${item.medicine.tradeName} × ${item.quantity}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = ShowcaseDemoCalculators.formatIqd(item.lineTotalIqd),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = PharmaTheme.extendedColors.divider)
                                Spacer(modifier = Modifier.height(8.dp))

                                // Optional illustrative discount selector
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("خصم توضيحي:", style = MaterialTheme.typography.labelMedium)
                                    listOf(0, 5, 10).forEach { pct ->
                                        FilterChip(
                                            selected = discountPercent == pct,
                                            onClick = { discountPercent = pct },
                                            label = { Text("$pct%") },
                                            modifier = Modifier.testTag("pos_discount_$pct")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                InvoiceSummaryRow("المجموع الفرعي", ShowcaseDemoCalculators.formatIqd(subtotalIqd))
                                if (discountIqd > 0) {
                                    InvoiceSummaryRow("الخصم ($discountPercent%)", "- ${ShowcaseDemoCalculators.formatIqd(discountIqd)}")
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("الإجمالي التجريبي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = ShowcaseDemoCalculators.formatIqd(netTotalIqd),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("pos_invoice_net_total")
                                    )
                                }
                            }
                        }
                    }

                    // Payment Modes & Split Tender Visualizer
                    item {
                        PharmaCard(modifier = Modifier.fillMaxWidth()) {
                            Text("توضيح طرق الدفع والدفع المجزأ", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "استعراض بصري فقط — لا توجد بوابات دفع إلكترونية متصلة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PosPaymentMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = paymentMode == mode,
                                        onClick = { paymentModeKey = mode.id },
                                        label = { Text(mode.labelAr, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PharmaTheme.extendedColors.successContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pos_payment_${mode.id}")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            when (paymentMode) {
                                PosPaymentMode.CASH -> {
                                    InvoiceSummaryRow("المبلغ نقداً (توضيحي)", ShowcaseDemoCalculators.formatIqd(netTotalIqd))
                                }
                                PosPaymentMode.CARD -> {
                                    InvoiceSummaryRow("عبر البطاقة (تصوري فقط)", ShowcaseDemoCalculators.formatIqd(netTotalIqd))
                                }
                                PosPaymentMode.SPLIT -> {
                                    val split = ShowcaseDemoCalculators.allocateSplitTender(netTotalIqd, splitCashPercent)
                                    Text(
                                        text = "نسبة النقد: $splitCashPercent%  |  البطاقة (توضيحية): ${100 - splitCashPercent}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Slider(
                                        value = splitCashPercent.toFloat(),
                                        onValueChange = { splitCashPercent = it.roundToInt().coerceIn(0, 100) },
                                        valueRange = 0f..100f
                                    )
                                    InvoiceSummaryRow("حصة النقد", ShowcaseDemoCalculators.formatIqd(split.cashIqd))
                                    InvoiceSummaryRow("حصة البطاقة (توضيحية)", ShowcaseDemoCalculators.formatIqd(split.cardIqd))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val refundAlloc = ShowcaseDemoCalculators.allocateProportionalRefund(
                        originalCashIqd = PhaseP2DemoDataSource.RETURN_DEMO_CASH_IQD,
                        originalCardIqd = PhaseP2DemoDataSource.RETURN_DEMO_CARD_IQD,
                        refundTotalIqd = refundAmountIqd
                    )
                    item {
                        PharmaCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pos_return_scenario_card")
                        ) {
                            SectionHeader(
                                title = "سيناريو توضيحي لإرجاع منتج",
                                subtitle = "فاتورة مرجعية ${PhaseP2DemoDataSource.RETURN_DEMO_INVOICE_NUMBER} (دفع مجزأ)",
                                icon = Icons.AutoMirrored.Filled.AssignmentReturn
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            InvoiceSummaryRow("إجمالي الفاتورة الأصلية", ShowcaseDemoCalculators.formatIqd(PhaseP2DemoDataSource.RETURN_DEMO_TOTAL_IQD))
                            InvoiceSummaryRow("نقداً (60%)", ShowcaseDemoCalculators.formatIqd(PhaseP2DemoDataSource.RETURN_DEMO_CASH_IQD))
                            InvoiceSummaryRow("بطاقة توضيحية (40%)", ShowcaseDemoCalculators.formatIqd(PhaseP2DemoDataSource.RETURN_DEMO_CARD_IQD))
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = PharmaTheme.extendedColors.divider)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("اختر مبلغ المرتجع التوضيحي:", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(10_000, 25_000, 50_000).forEach { amt ->
                                    FilterChip(
                                        selected = refundAmountIqd == amt,
                                        onClick = { refundAmountIqd = amt },
                                        label = { Text(ShowcaseDemoCalculators.formatIqd(amt), style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pos_refund_preset_$amt")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = PharmaTheme.extendedColors.successContainer.copy(alpha = 0.65f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("توزيع الاسترداد النسبي (توضيحي)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    InvoiceSummaryRow("رد نقدي", ShowcaseDemoCalculators.formatIqd(refundAlloc.cashIqd))
                                    InvoiceSummaryRow("رد إلى البطاقة (تصوري)", ShowcaseDemoCalculators.formatIqd(refundAlloc.cardIqd))
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = PharmaTheme.extendedColors.warningContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, PharmaTheme.extendedColors.warning.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "مسار البضاعة المرتجعة (تصوري): تدخل الكمية المرتجعة أولاً إلى منطقة الحجر (Quarantine) للفحص قبل أي قرار بإعادتها للبيع، ولا يحدث أي استرداد مالي تلقائي.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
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
private fun InvoiceSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
    }
}
