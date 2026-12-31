package com.example.systems.wholesaler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.systems.wholesaler.navigation.WholesalerModule
import com.example.systems.wholesaler.simulation.action.WholesalerAction
import com.example.systems.wholesaler.simulation.engine.WholesalerSelectors
import com.example.systems.wholesaler.simulation.model.WholesalerActionResult
import com.example.systems.wholesaler.simulation.model.WholesalerBatch
import com.example.systems.wholesaler.simulation.model.WholesalerBatchStatus
import com.example.systems.wholesaler.simulation.model.WholesalerCustomer
import com.example.systems.wholesaler.simulation.model.WholesalerCustomerStatus
import com.example.systems.wholesaler.simulation.model.WholesalerInvoice
import com.example.systems.wholesaler.simulation.model.WholesalerInvoicePaymentStatus
import com.example.systems.wholesaler.simulation.model.WholesalerOrder
import com.example.systems.wholesaler.simulation.model.WholesalerOrderStatus
import com.example.systems.wholesaler.simulation.model.WholesalerState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.EmptyState
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaTableColumn

/**
 * 01 — Wholesaler Executive Dashboard (wh_01)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WholesalerDashboardScreen(
    state: WholesalerState,
    feedbackBanner: Pair<String, BusinessStatusTone>?,
    onDismissBanner: () -> Unit,
    onDispatch: (WholesalerAction) -> WholesalerActionResult,
    onNavigate: (WholesalerModule) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = remember(state) { WholesalerSelectors.dashboardSummary(state) }
    val customersById = remember(state.customers) { state.customers.associateBy { it.id } }
    val incomingOrders = remember(state.orders) {
        state.orders.filter { it.status == WholesalerOrderStatus.INCOMING }
    }
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("wh_module_01"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "wh_dash_header") {
            PharmaPageHeader(
                title = WholesalerModule.DASHBOARD.titleAr,
                subtitle = "${state.wholesalerName} • ${state.currentDateLabel}",
                icon = Icons.Outlined.Warehouse,
                statusBadge = {
                    BusinessStatusChip(
                        label = "المرحلة 3 • نواة مستقلة",
                        tone = BusinessStatusTone.INFO
                    )
                },
                modifier = Modifier.testTag("wh_dash_header")
            )
        }

        if (feedbackBanner != null) {
            item(key = "wh_dash_feedback") {
                PharmaInlineBanner(
                    message = feedbackBanner.first,
                    tone = feedbackBanner.second,
                    onDismiss = onDismissBanner,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .testTag("wh_feedback_banner")
                )
            }
        }

        // B2B KPI Strip
        item(key = "wh_dash_kpis") {
            BoxWithConstraints(modifier = Modifier.padding(horizontal = 16.dp)) {
                val wide = maxWidth >= 680.dp
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiStripCell(
                            label = "الطلبات الواردة",
                            value = summary.incomingOrdersCount.toString(),
                            supportingText = "${summary.preparingOrdersCount} قيد التجهيز والحجز",
                            accentColor = scheme.tertiary,
                            icon = Icons.Outlined.LocalShipping,
                            onClick = { onNavigate(WholesalerModule.ORDERS) },
                            modifier = Modifier.weight(1f)
                        )
                        KpiStripCell(
                            label = "مبيعات الفواتير الصادرة",
                            value = WholesalerSelectors.formatIqd(summary.issuedSalesIqd),
                            supportingText = "${summary.invoicedOrdersCount} طلب مفوتر (ليست نقداً)",
                            accentColor = extended.info,
                            icon = Icons.Outlined.ReceiptLong,
                            onClick = { onNavigate(WholesalerModule.INVOICES) },
                            modifier = Modifier.weight(1f)
                        )
                        KpiStripCell(
                            label = "التحصيل النقدي الفعلي",
                            value = WholesalerSelectors.formatIqd(summary.collectedCashIqd),
                            supportingText = "مستقل عن إصدار الفواتير",
                            accentColor = extended.success,
                            icon = Icons.Outlined.Payments,
                            onClick = { onNavigate(WholesalerModule.INVOICES) },
                            modifier = Modifier.weight(1f)
                        )
                        KpiStripCell(
                            label = "الذمم المدينة القائمة",
                            value = WholesalerSelectors.formatIqd(summary.totalReceivablesIqd),
                            supportingText = "${summary.customerCount} صيدلية مسجّلة",
                            accentColor = extended.warning,
                            icon = Icons.Outlined.Groups,
                            onClick = { onNavigate(WholesalerModule.CUSTOMERS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiStripCell(
                                label = "الطلبات الواردة",
                                value = summary.incomingOrdersCount.toString(),
                                supportingText = "${summary.preparingOrdersCount} قيد التجهيز",
                                accentColor = scheme.tertiary,
                                icon = Icons.Outlined.LocalShipping,
                                onClick = { onNavigate(WholesalerModule.ORDERS) },
                                modifier = Modifier.weight(1f)
                            )
                            KpiStripCell(
                                label = "الصيدليات",
                                value = summary.customerCount.toString(),
                                supportingText = "${state.customers.count { it.accountStatus == WholesalerCustomerStatus.CREDIT_HOLD }} موقوف ائتمانياً",
                                accentColor = extended.info,
                                icon = Icons.Outlined.Groups,
                                onClick = { onNavigate(WholesalerModule.CUSTOMERS) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiStripCell(
                                label = "الفواتير الصادرة",
                                value = WholesalerSelectors.formatIqd(summary.issuedSalesIqd),
                                supportingText = "محصّل: ${WholesalerSelectors.formatIqd(summary.collectedCashIqd)}",
                                accentColor = extended.success,
                                icon = Icons.Outlined.ReceiptLong,
                                onClick = { onNavigate(WholesalerModule.INVOICES) },
                                modifier = Modifier.weight(1f)
                            )
                            KpiStripCell(
                                label = "الذمم المستحقة",
                                value = WholesalerSelectors.formatIqd(summary.totalReceivablesIqd),
                                supportingText = "آجل غير محصّل",
                                accentColor = extended.warning,
                                icon = Icons.Outlined.Payments,
                                onClick = { onNavigate(WholesalerModule.INVOICES) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Warehouse stock buckets overview
        item(key = "wh_dash_buckets") {
            val buckets = summary.stockBuckets
            Surface(
                shape = PharmaTheme.shapes.medium,
                color = extended.cardSurface,
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                tonalElevation = PharmaTheme.elevation.card,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("wh_stock_buckets_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "أوعية المخزون المستودعي",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "فصل صارم بين المتاح والمحجوز والتالف والمعزول",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onNavigate(WholesalerModule.PRODUCTS_STOCK) },
                            shape = PharmaTheme.shapes.small,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("عرض الدفعات", maxLines = 1)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BusinessStatusChip(
                            label = "متاح: ${buckets.availableUnits} عبوة",
                            tone = BusinessStatusTone.SUCCESS
                        )
                        BusinessStatusChip(
                            label = "محجوز لطلبات: ${buckets.reservedUnits} عبوة",
                            tone = BusinessStatusTone.INFO
                        )
                        BusinessStatusChip(
                            label = "تالف: ${buckets.damagedUnits} عبوة",
                            tone = BusinessStatusTone.WARNING
                        )
                        BusinessStatusChip(
                            label = "معزول: ${buckets.isolatedUnits} عبوة",
                            tone = BusinessStatusTone.CRITICAL
                        )
                    }

                    if (buckets.expiredBatchCount > 0 || buckets.quarantinedBatchCount > 0) {
                        PharmaInlineBanner(
                            title = "ضوابط السلامة المستودعية فعّالة",
                            message = "تم رصد ${buckets.expiredBatchCount} دفعة منتهية الصلاحية و${buckets.quarantinedBatchCount} دفعة محجورة. جميعها مستبعدة تلقائياً من الحجز والتجهيز.",
                            tone = BusinessStatusTone.WARNING
                        )
                    }
                }
            }
        }

        // Quick navigation actions
        item(key = "wh_dash_quick_nav") {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WholesalerModule.navigationOrder
                    .filter { it != WholesalerModule.DASHBOARD }
                    .forEach { mod ->
                        OutlinedButton(
                            onClick = { onNavigate(mod) },
                            shape = PharmaTheme.shapes.small,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wh_quick_nav_${mod.id}")
                        ) {
                            Icon(mod.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(mod.shortTitleAr, maxLines = 1)
                        }
                    }
            }
        }

        // Incoming orders preview with real actions
        item(key = "wh_dash_incoming_title") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "طلبات واردة تتطلب مراجعة (${incomingOrders.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                OutlinedButton(
                    onClick = { onNavigate(WholesalerModule.ORDERS) },
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إدارة الطلبات", maxLines = 1)
                }
            }
        }

        if (incomingOrders.isEmpty()) {
            item(key = "wh_dash_no_incoming") {
                EmptyState(
                    title = "لا توجد طلبات واردة جديدة",
                    message = "تمت مراجعة جميع الطلبات الواردة حالياً. يمكنك متابعة الطلبات المحجوزة أو الفواتير من قسم الطلبات.",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        } else {
            items(incomingOrders, key = { it.id }) { order ->
                WholesalerOrderCard(
                    order = order,
                    customer = customersById[order.customerId],
                    state = state,
                    onDispatch = onDispatch,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        item(key = "wh_dash_isolation_note") {
            PharmaInlineBanner(
                title = "عزل تشغيلي كامل عن نظام الصيدليات",
                message = "يعمل هذا النظام عبر مخزن مستقل (WholesalerStore) دون أي ربط تلقائي بمخزون أو مبيعات أو صندوق وردية الصيدلية. سيتم تنفيذ وساطة التبادل B2B لاحقاً في مرحلة مستقلة.",
                tone = BusinessStatusTone.NEUTRAL,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

/**
 * 02 — Products & Warehouse Stock (wh_02)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WholesalerProductsStockScreen(
    state: WholesalerState,
    feedbackBanner: Pair<String, BusinessStatusTone>?,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buckets = remember(state) { WholesalerSelectors.stockBuckets(state) }
    val productsById = remember(state.products) { state.products.associateBy { it.id } }
    var showOnlyIneligible by rememberSaveable { mutableStateOf(false) }

    val filteredBatches = remember(state.batches, showOnlyIneligible) {
        if (showOnlyIneligible) {
            state.batches.filter { !it.isPickEligible }
        } else {
            state.batches.sortedBy { it.daysToExpiry }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("wh_module_02"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "wh_stock_header") {
            PharmaPageHeader(
                title = WholesalerModule.PRODUCTS_STOCK.titleAr,
                subtitle = "إجمالي الأصناف: ${state.products.size} • إجمالي الدفعات: ${state.batches.size}",
                icon = Icons.Outlined.Inventory2
            )
        }

        if (feedbackBanner != null) {
            item(key = "wh_stock_feedback") {
                PharmaInlineBanner(
                    message = feedbackBanner.first,
                    tone = feedbackBanner.second,
                    onDismiss = onDismissBanner,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        item(key = "wh_stock_summary_chips") {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showOnlyIneligible,
                    onClick = { showOnlyIneligible = false },
                    label = { Text("جميع الدفعات (${state.batches.size})") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("wh_batch_filter_all")
                )
                FilterChip(
                    selected = showOnlyIneligible,
                    onClick = { showOnlyIneligible = true },
                    label = { Text("المنتهية والمعزولة (${state.batches.count { !it.isPickEligible }})") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("wh_batch_filter_ineligible")
                )
                BusinessStatusChip("متاح: ${buckets.availableUnits}", BusinessStatusTone.SUCCESS)
                BusinessStatusChip("محجوز: ${buckets.reservedUnits}", BusinessStatusTone.INFO)
                BusinessStatusChip("معزول/تالف: ${buckets.isolatedUnits + buckets.damagedUnits}", BusinessStatusTone.CRITICAL)
            }
        }

        item(key = "wh_batches_table") {
            val columns = remember(productsById) {
                listOf(
                    PharmaTableColumn<WholesalerBatch>("الدفعة / الصنف", weight = 2.0f) { b ->
                        val p = productsById[b.productId]
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = b.batchNumber,
                                style = PharmaNumericStyles.tableCell,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = p?.tradeName ?: b.productId,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    PharmaTableColumn<WholesalerBatch>("الموقع / الصلاحية", weight = 1.4f) { b ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(b.storageLocation, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            Text(
                                text = "${b.expiryDateLabel} (${b.daysToExpiry}ي)",
                                style = PharmaNumericStyles.tableCell,
                                color = if (b.daysToExpiry <= 0) PharmaTheme.extendedColors.critical
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    },
                    PharmaTableColumn<WholesalerBatch>("متاح / محجوز", weight = 1.1f, alignEnd = true) { b ->
                        Text(
                            text = "${b.availableQty} / ${b.reservedQty}",
                            style = PharmaNumericStyles.tableCell,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    },
                    PharmaTableColumn<WholesalerBatch>("تالف / معزول", weight = 1.0f, alignEnd = true) { b ->
                        Text(
                            text = "${b.damagedQty} / ${b.isolatedQty}",
                            style = PharmaNumericStyles.tableCell,
                            color = if (b.damagedQty + b.isolatedQty > 0) PharmaTheme.extendedColors.critical
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    },
                    PharmaTableColumn<WholesalerBatch>("أهلية التجهيز", weight = 1.3f) { b ->
                        BusinessStatusChip(
                            label = if (b.isPickEligible) "مؤهل للتجهيز" else b.status.labelAr,
                            tone = batchStatusTone(b)
                        )
                    }
                )
            }

            PharmaDataTable(
                items = filteredBatches,
                columns = columns,
                keyOf = { it.id },
                compactRowContent = { b ->
                    val p = productsById[b.productId]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${b.batchNumber} • ${p?.tradeName ?: b.productId}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${b.storageLocation} • انتهاء ${b.expiryDateLabel} (${b.daysToExpiry} يوم)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BusinessStatusChip(
                                label = if (b.isPickEligible) "مؤهل" else b.status.labelAr,
                                tone = batchStatusTone(b)
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("متاح: ${b.availableQty}", style = PharmaNumericStyles.tableCell, fontWeight = FontWeight.Bold)
                            Text("محجوز: ${b.reservedQty}", style = PharmaNumericStyles.tableCell)
                            Text("تالف: ${b.damagedQty}", style = PharmaNumericStyles.tableCell)
                            Text("معزول: ${b.isolatedQty}", style = PharmaNumericStyles.tableCell)
                        }
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item(key = "wh_products_heading") {
            Text(
                text = "كتالوج الأصناف بالجملة (${state.products.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        items(state.products, key = { it.id }) { prod ->
            val eligibleStock = WholesalerSelectors.eligibleStockFor(state, prod.id)
            val extended = PharmaTheme.extendedColors
            Surface(
                shape = PharmaTheme.shapes.medium,
                color = extended.cardSurface,
                border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = prod.tradeName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${prod.skuCode} • ${prod.genericName} • ${prod.packLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = WholesalerSelectors.formatIqd(prod.wholesalePriceIqd),
                            style = PharmaNumericStyles.tableCell,
                            fontWeight = FontWeight.Bold
                        )
                        BusinessStatusChip(
                            label = "مؤهل: $eligibleStock",
                            tone = if (eligibleStock > 0) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                        )
                    }
                }
            }
        }
    }
}

/**
 * 03 — Incoming Pharmacy Orders (wh_03)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WholesalerOrdersScreen(
    state: WholesalerState,
    feedbackBanner: Pair<String, BusinessStatusTone>?,
    onDismissBanner: () -> Unit,
    onDispatch: (WholesalerAction) -> WholesalerActionResult,
    modifier: Modifier = Modifier
) {
    var selectedStatusName by rememberSaveable { mutableStateOf("ALL") }
    val customersById = remember(state.customers) { state.customers.associateBy { it.id } }

    val filteredOrders = remember(state.orders, selectedStatusName) {
        if (selectedStatusName == "ALL") state.orders
        else state.orders.filter { it.status.name == selectedStatusName }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("wh_module_03"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "wh_orders_header") {
            PharmaPageHeader(
                title = WholesalerModule.ORDERS.titleAr,
                subtitle = "إدارة دورة الطلب: مراجعة → حجز FEFO → تجهيز → إصدار فاتورة غير محصّلة",
                icon = Icons.Outlined.LocalShipping
            )
        }

        if (feedbackBanner != null) {
            item(key = "wh_orders_feedback") {
                PharmaInlineBanner(
                    message = feedbackBanner.first,
                    tone = feedbackBanner.second,
                    onDismiss = onDismissBanner,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .testTag("wh_orders_feedback_banner")
                )
            }
        }

        item(key = "wh_orders_filters") {
            val scheme = MaterialTheme.colorScheme
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedStatusName == "ALL",
                    onClick = { selectedStatusName = "ALL" },
                    label = { Text("الكل (${state.orders.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = scheme.tertiaryContainer,
                        selectedLabelColor = scheme.onTertiaryContainer
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                WholesalerOrderStatus.entries.forEach { status ->
                    val count = state.orders.count { it.status == status }
                    FilterChip(
                        selected = selectedStatusName == status.name,
                        onClick = { selectedStatusName = status.name },
                        label = { Text("${status.labelAr} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scheme.tertiaryContainer,
                            selectedLabelColor = scheme.onTertiaryContainer
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            item(key = "wh_orders_empty") {
                EmptyState(
                    title = "لا توجد طلبات ضمن هذه الحالة",
                    message = "اختر مرشحاً آخر لعرض بقية الطلبات المسجّلة.",
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                WholesalerOrderCard(
                    order = order,
                    customer = customersById[order.customerId],
                    state = state,
                    onDispatch = onDispatch,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WholesalerOrderCard(
    order: WholesalerOrder,
    customer: WholesalerCustomer?,
    state: WholesalerState,
    onDispatch: (WholesalerAction) -> WholesalerActionResult,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val productsById = remember(state.products) { state.products.associateBy { it.id } }

    Surface(
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        tonalElevation = PharmaTheme.elevation.card,
        modifier = modifier
            .fillMaxWidth()
            .testTag("wh_order_card_${order.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${order.orderNumber} • ${customer?.pharmacyName ?: order.customerId}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${order.dateLabel} • ${order.totalPacksRequested} عبوة • ${WholesalerSelectors.formatIqd(order.totalAmountIqd)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                BusinessStatusChip(
                    label = order.status.labelAr,
                    tone = orderStatusTone(order.status)
                )
            }

            if (customer?.accountStatus == WholesalerCustomerStatus.CREDIT_HOLD) {
                PharmaInlineBanner(
                    message = "حساب الصيدلية موقوف ائتمانياً — سيرفض النظام اعتماد الطلب تلقائياً.",
                    tone = BusinessStatusTone.CRITICAL
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                order.lines.forEach { line ->
                    val name = productsById[line.productId]?.tradeName ?: line.productId
                    val bonusSuffix = if (line.bonusFocPacks > 0) " + ${line.bonusFocPacks} بونص" else ""
                    Text(
                        text = "• $name — ${line.requestedPaidPacks} عبوة$bonusSuffix (${WholesalerSelectors.formatIqd(line.lineAmountIqd)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            if (order.allocations.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    order.allocations.forEach { alloc ->
                        BusinessStatusChip(
                            label = "حجز ${alloc.batchNumber}: ${alloc.quantity}",
                            tone = BusinessStatusTone.INFO
                        )
                    }
                }
            }

            if (order.note.isNotBlank()) {
                Text(
                    text = order.note,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }

            if (order.status != WholesalerOrderStatus.INVOICED && order.status != WholesalerOrderStatus.CANCELLED) {
                HorizontalDivider(color = extended.divider)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (order.status) {
                        WholesalerOrderStatus.INCOMING -> {
                            Button(
                                onClick = {
                                    onDispatch(
                                        WholesalerAction.ApproveAndReserveOrder(
                                            eventId = "wh_approve_${order.id}_${System.nanoTime()}",
                                            orderId = order.id
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.tertiary,
                                    contentColor = scheme.onTertiary
                                ),
                                shape = PharmaTheme.shapes.small,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("wh_approve_order_${order.id}")
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اعتماد وحجز FEFO")
                            }
                        }

                        WholesalerOrderStatus.APPROVED_RESERVED -> {
                            Button(
                                onClick = {
                                    onDispatch(
                                        WholesalerAction.StartOrderPicking(
                                            eventId = "wh_pick_${order.id}_${System.nanoTime()}",
                                            orderId = order.id
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.tertiary,
                                    contentColor = scheme.onTertiary
                                ),
                                shape = PharmaTheme.shapes.small,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("wh_pick_order_${order.id}")
                            ) {
                                Text("بدء التجهيز")
                            }
                        }

                        WholesalerOrderStatus.PICKING -> {
                            Button(
                                onClick = {
                                    onDispatch(
                                        WholesalerAction.IssueWholesaleInvoice(
                                            eventId = "wh_inv_${order.id}_${System.nanoTime()}",
                                            orderId = order.id
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.tertiary,
                                    contentColor = scheme.onTertiary
                                ),
                                shape = PharmaTheme.shapes.small,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("wh_invoice_order_${order.id}")
                            ) {
                                Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إصدار فاتورة (ذمة آجلة)")
                            }
                        }

                        else -> Unit
                    }

                    OutlinedButton(
                        onClick = {
                            onDispatch(
                                WholesalerAction.CancelOrder(
                                    eventId = "wh_cancel_${order.id}_${System.nanoTime()}",
                                    orderId = order.id,
                                    reason = "إلغاء يدوي من المذخر"
                                )
                            )
                        },
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wh_cancel_order_${order.id}")
                    ) {
                        Text("إلغاء وتحرير الحجز")
                    }
                }
            }
        }
    }
}

/**
 * 04 — Customers & Credit Limits (wh_04)
 */
@Composable
fun WholesalerCustomersScreen(
    state: WholesalerState,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val totalReceivables = remember(state.customers) { state.customers.sumOf { it.receivableBalanceIqd } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("wh_module_04"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "wh_cust_header") {
            PharmaPageHeader(
                title = WholesalerModule.CUSTOMERS.titleAr,
                subtitle = "${state.customers.size} صيدلية متعاقدة • إجمالي الذمم: ${WholesalerSelectors.formatIqd(totalReceivables)}",
                icon = Icons.Outlined.Groups
            )
        }

        items(state.customers, key = { it.id }) { cust ->
            CustomerCreditCard(cust, extended.cardSurface, extended.divider)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerCreditCard(
    customer: WholesalerCustomer,
    cardColor: androidx.compose.ui.graphics.Color,
    dividerColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = PharmaTheme.shapes.medium,
        color = cardColor,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, dividerColor),
        tonalElevation = PharmaTheme.elevation.card,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("wh_customer_card_${customer.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = customer.pharmacyName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${customer.customerCode} • ${customer.cityTerritory} • أجل ${customer.paymentTermsDays} يوم",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BusinessStatusChip(
                    label = customer.accountStatus.labelAr,
                    tone = if (customer.accountStatus == WholesalerCustomerStatus.ACTIVE) BusinessStatusTone.SUCCESS
                    else BusinessStatusTone.CRITICAL
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BusinessStatusChip(
                    label = "السقف: ${WholesalerSelectors.formatIqd(customer.creditLimitIqd)}",
                    tone = BusinessStatusTone.NEUTRAL
                )
                BusinessStatusChip(
                    label = "المستحق: ${WholesalerSelectors.formatIqd(customer.receivableBalanceIqd)}",
                    tone = if (customer.receivableBalanceIqd > 0) BusinessStatusTone.WARNING else BusinessStatusTone.SUCCESS
                )
                BusinessStatusChip(
                    label = "المتاح ائتمانياً: ${WholesalerSelectors.formatIqd(customer.availableCreditIqd)}",
                    tone = BusinessStatusTone.INFO
                )
            }
        }
    }
}

/**
 * 05 — Wholesale Invoices & Receivables (wh_05)
 */
@Composable
fun WholesalerInvoicesScreen(
    state: WholesalerState,
    modifier: Modifier = Modifier
) {
    val summary = remember(state) { WholesalerSelectors.dashboardSummary(state) }
    val customersById = remember(state.customers) { state.customers.associateBy { it.id } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("wh_module_05"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "wh_inv_header") {
            PharmaPageHeader(
                title = WholesalerModule.INVOICES.titleAr,
                subtitle = "صادرة: ${WholesalerSelectors.formatIqd(summary.issuedSalesIqd)} • محصّلة: ${WholesalerSelectors.formatIqd(summary.collectedCashIqd)}",
                icon = Icons.Outlined.ReceiptLong
            )
        }

        item(key = "wh_inv_rule_banner") {
            PharmaInlineBanner(
                title = "قاعدة مالية صارمة: الفاتورة ≠ تحصيل نقدي",
                message = "إصدار فاتورة الجملة ينشئ مبيعات صادرة وذمة مدينة على العميل بقيمة محصّلة 0 د.ع (غير محصّلة). لا يُحسب النقد إلا عبر قيد تحصيل فعلي مستقل.",
                tone = BusinessStatusTone.INFO,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (state.invoices.isEmpty()) {
            item(key = "wh_inv_empty") {
                EmptyState(
                    title = "لا توجد فواتير صادرة بعد",
                    message = "اعتمد وجهّز طلباً من قسم الطلبات لإصدار فاتورة جملة.",
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            items(state.invoices, key = { it.id }) { inv ->
                WholesaleInvoiceCard(inv, customersById[inv.customerId])
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WholesaleInvoiceCard(
    invoice: WholesalerInvoice,
    customer: WholesalerCustomer?
) {
    val extended = PharmaTheme.extendedColors
    val tone = when (invoice.paymentStatus) {
        WholesalerInvoicePaymentStatus.UNPAID -> BusinessStatusTone.WARNING
        WholesalerInvoicePaymentStatus.PARTIALLY_PAID -> BusinessStatusTone.INFO
        WholesalerInvoicePaymentStatus.PAID -> BusinessStatusTone.SUCCESS
    }
    Surface(
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        tonalElevation = PharmaTheme.elevation.card,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("wh_invoice_card_${invoice.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${invoice.invoiceNumber} • ${customer?.pharmacyName ?: invoice.customerId}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "التاريخ: ${invoice.dateLabel} • مرجع الطلب: ${invoice.orderId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BusinessStatusChip(
                    label = invoice.paymentStatus.labelAr,
                    tone = tone
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BusinessStatusChip(
                    label = "الإجمالي: ${WholesalerSelectors.formatIqd(invoice.totalIqd)}",
                    tone = BusinessStatusTone.NEUTRAL
                )
                BusinessStatusChip(
                    label = "المحصّل: ${WholesalerSelectors.formatIqd(invoice.collectedIqd)}",
                    tone = if (invoice.collectedIqd > 0) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                )
                BusinessStatusChip(
                    label = "المتبقي ذمة: ${WholesalerSelectors.formatIqd(invoice.remainingIqd)}",
                    tone = if (invoice.remainingIqd > 0) BusinessStatusTone.WARNING else BusinessStatusTone.SUCCESS
                )
            }
        }
    }
}

private fun batchStatusTone(batch: WholesalerBatch): BusinessStatusTone = when {
    batch.status == WholesalerBatchStatus.EXPIRED || batch.daysToExpiry <= 0 -> BusinessStatusTone.CRITICAL
    batch.status == WholesalerBatchStatus.QUARANTINED -> BusinessStatusTone.CRITICAL
    batch.status == WholesalerBatchStatus.DAMAGED -> BusinessStatusTone.WARNING
    batch.status == WholesalerBatchStatus.NEAR_EXPIRY -> BusinessStatusTone.WARNING
    else -> BusinessStatusTone.SUCCESS
}

private fun orderStatusTone(status: WholesalerOrderStatus): BusinessStatusTone = when (status) {
    WholesalerOrderStatus.INCOMING -> BusinessStatusTone.INFO
    WholesalerOrderStatus.APPROVED_RESERVED -> BusinessStatusTone.WARNING
    WholesalerOrderStatus.PICKING -> BusinessStatusTone.WARNING
    WholesalerOrderStatus.INVOICED -> BusinessStatusTone.SUCCESS
    WholesalerOrderStatus.CANCELLED -> BusinessStatusTone.CRITICAL
}
