package com.example.ui.modules.pos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimMedicineCategory
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.TableToolbar

private enum class PosTab(val labelAr: String, val testTag: String) {
    SELL("نقطة البيع (POS)", "pos_tab_sell"),
    INVOICES("الفواتير والمرتجعات", "pos_tab_invoices")
}

/**
 * Operational Module 04 (Sales & Point of Sale) for Phase R3.
 * - Expanded (>= 840.dp): True split catalog + persistent cart & checkout panel side-by-side.
 * - Compact / Medium: Catalog with persistent bottom cart summary bar opening the cart sheet.
 * Zero real payment processing; strictly in-memory via [SimulationAction].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosWorkspaceScreen(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    var selectedTabName by rememberSaveable { mutableStateOf(PosTab.SELL.name) }
    val selectedTab = PosTab.entries.firstOrNull { it.name == selectedTabName } ?: PosTab.SELL

    var query by rememberSaveable { mutableStateOf("") }
    var categoryKey by rememberSaveable { mutableStateOf("ALL") }
    var showMobileCartSheet by rememberSaveable { mutableStateOf(false) }
    var issuedInvoiceId by rememberSaveable { mutableStateOf<String?>(null) }

    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    val cartTotals = remember(state.activeCart, state.medicines, state.cartDiscountPercent) {
        SimulationSelectors.cartTotals(state)
    }
    val stockByMed = remember(state.medicines, state.batches) {
        state.medicines.associate { it.id to SimulationSelectors.sellableStockFor(state, it.id) }
    }
    val filteredProducts = remember(state.medicines, query, categoryKey) {
        val q = query.trim().lowercase()
        state.medicines.filter { med ->
            val matchQuery = q.isEmpty() ||
                med.tradeName.lowercase().contains(q) ||
                med.genericName.lowercase().contains(q) ||
                med.strength.lowercase().contains(q)
            val matchCat = categoryKey == "ALL" || med.category.name == categoryKey
            matchQuery && matchCat
        }
    }

    val dispatchWithFeedback: (SimulationAction) -> SimActionResult = { action ->
        val result = onDispatch(action)
        when (result) {
            is SimActionResult.Accepted -> {
                feedbackMessage = result.summaryAr
                feedbackIsError = false
                if (action is SimulationAction.CompleteSale && result.referenceId != null) {
                    issuedInvoiceId = result.referenceId
                    showMobileCartSheet = false
                }
            }
            is SimActionResult.Rejected -> {
                feedbackMessage = result.reasonAr
                feedbackIsError = true
            }
        }
        result
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_04")
    ) {
        // Tab bar
        Surface(color = extended.cardSurface, tonalElevation = 0.dp) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PosTab.entries.forEach { tab ->
                        FilterChip(
                            selected = tab == selectedTab,
                            onClick = { selectedTabName = tab.name },
                            label = {
                                Text(
                                    if (tab == PosTab.INVOICES) "${tab.labelAr} (${state.invoices.size})" else tab.labelAr,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = extended.successContainer,
                                selectedLabelColor = scheme.primary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag(tab.testTag)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    BusinessStatusChip("تجريبي • بدون دفع حقيقي", BusinessStatusTone.WARNING)
                }
                HorizontalDivider(color = extended.divider)
            }
        }

        if (feedbackMessage != null) {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = if (feedbackIsError) extended.criticalContainer else extended.successContainer,
                modifier = Modifier.fillMaxWidth().testTag("pos_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = feedbackMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (feedbackIsError) extended.onCriticalContainer else extended.onSuccessContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { feedbackMessage = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        when (selectedTab) {
            PosTab.SELL -> {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = spacing.maxWorkspaceWidth)
                        .align(Alignment.CenterHorizontally)
                ) {
                    val isWide = maxWidth >= 720.dp
                    val catalogContent: @Composable (Modifier) -> Unit = { mod ->
                        LazyColumn(
                            modifier = mod,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = extended.cardSurface,
                                    border = BorderStroke(1.dp, extended.divider),
                                    tonalElevation = 0.dp
                                ) {
                                    TableToolbar(
                                        searchQuery = query,
                                        onSearchChange = { query = it },
                                        searchPlaceholder = "بحث عن دواء للإضافة للسلة...",
                                        resultCountText = "${filteredProducts.size} صنف",
                                        filterOptions = listOf("ALL" to "الكل") + SimMedicineCategory.entries.map { it.name to it.labelAr },
                                        selectedFilterKey = categoryKey,
                                        onSelectFilter = { categoryKey = it },
                                        searchTag = "pos_search_input"
                                    )
                                }
                            }
                            item {
                                PharmaDataTable(
                                    items = filteredProducts,
                                    keyOf = { it.id },
                                    columns = listOf(
                                        PharmaTableColumn("المنتج", weight = 1.9f) { med ->
                                            Column {
                                                Text(med.tradeName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${med.genericName} • ${med.strength}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                                            }
                                        },
                                        PharmaTableColumn("السعر", weight = 0.9f, alignEnd = true) { med ->
                                            Text(SimulationCalculators.formatIqd(med.salePriceIqd), style = PharmaNumericStyles.tableAmount)
                                        },
                                        PharmaTableColumn("متاح", weight = 0.8f, alignEnd = true) { med ->
                                            val avail = stockByMed[med.id] ?: 0
                                            BusinessStatusChip(
                                                avail.toString(),
                                                when {
                                                    avail == 0 -> BusinessStatusTone.CRITICAL
                                                    avail <= med.reorderLevelPacks -> BusinessStatusTone.WARNING
                                                    else -> BusinessStatusTone.SUCCESS
                                                }
                                            )
                                        },
                                        PharmaTableColumn("إضافة", weight = 0.9f, alignEnd = true) { med ->
                                            val avail = stockByMed[med.id] ?: 0
                                            Button(
                                                onClick = {
                                                    dispatchWithFeedback(
                                                        SimulationAction.AddToCart("ui_pos_add_${med.id}_${System.nanoTime()}", med.id, 1)
                                                    )
                                                },
                                                enabled = avail > 0,
                                                contentPadding = PaddingValues(horizontal = 10.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("pos_add_${med.id}")
                                            ) {
                                                Icon(Icons.Filled.AddShoppingCart, contentDescription = "إضافة ${med.tradeName}", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    ),
                                    compactRowContent = { med ->
                                        val avail = stockByMed[med.id] ?: 0
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(med.tradeName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${SimulationCalculators.formatIqd(med.salePriceIqd)} • متاح للبيع: $avail", style = PharmaNumericStyles.tableCell, color = if (avail > 0) scheme.onSurfaceVariant else extended.critical)
                                            }
                                            Button(
                                                onClick = {
                                                    dispatchWithFeedback(
                                                        SimulationAction.AddToCart("ui_pos_add_${med.id}_${System.nanoTime()}", med.id, 1)
                                                    )
                                                },
                                                enabled = avail > 0,
                                                contentPadding = PaddingValues(horizontal = 12.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("pos_add_${med.id}")
                                            ) {
                                                Icon(Icons.Filled.AddShoppingCart, contentDescription = "إضافة ${med.tradeName}", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("أضف")
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            catalogContent(Modifier.weight(0.56f).fillMaxSize())
                            Box(
                                modifier = Modifier
                                    .weight(0.44f)
                                    .fillMaxSize()
                                    .background(extended.subtleSurface.copy(alpha = 0.45f))
                                    .padding(12.dp)
                            ) {
                                PosCartCheckoutPanel(
                                    state = state,
                                    onDispatch = dispatchWithFeedback,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            catalogContent(Modifier.weight(1f).fillMaxWidth())
                            // Persistent mobile cart summary bar so cart is never lost
                            Surface(
                                color = extended.cardSurface,
                                tonalElevation = 0.dp,
                                border = BorderStroke(1.dp, extended.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pos_mobile_cart_bar")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("السلة: ${cartTotals.itemCount} أصناف", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Text(SimulationCalculators.formatIqd(cartTotals.netTotalIqd), style = PharmaNumericStyles.kpiValue, color = scheme.primary)
                                    }
                                    Button(
                                        onClick = { showMobileCartSheet = true },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("pos_open_cart_button")
                                    ) {
                                        Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("عرض السلة والدفع")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            PosTab.INVOICES -> {
                PosInvoicesReturnsSection(
                    state = state,
                    onDispatch = dispatchWithFeedback,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = spacing.maxWorkspaceWidth)
                        .align(Alignment.CenterHorizontally)
                )
            }
        }
    }

    if (showMobileCartSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMobileCartSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = extended.cardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
                    .testTag("pos_cart_sheet_container")
            ) {
                PosCartCheckoutPanel(
                    state = state,
                    onDispatch = dispatchWithFeedback,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    val issuedInvoice = remember(state.invoices, issuedInvoiceId) {
        issuedInvoiceId?.let { id -> state.invoices.firstOrNull { it.id == id } }
    }
    if (issuedInvoice != null) {
        ModalBottomSheet(
            onDismissRequest = { issuedInvoiceId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = extended.cardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
                    .testTag("pos_issued_receipt_sheet"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("إيصال البيع التجريبي", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { issuedInvoiceId = null }) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
                }
                DocumentPreviewSurface(
                    documentType = "فاتورة بيع افتراضية",
                    documentNumber = issuedInvoice.invoiceNumber,
                    dateLabel = issuedInvoice.dateLabel,
                    headerSubtitle = "صيدلية النخيل النموذجية (محاكاة)"
                ) {
                    issuedInvoice.lines.forEach { line ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${line.medicineName} × ${line.quantity}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(SimulationCalculators.formatIqd(line.lineSubtotalIqd), style = PharmaNumericStyles.tableAmount)
                        }
                    }
                    HorizontalDivider(color = extended.divider)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الخصم (${issuedInvoice.discountPercent}%)", style = MaterialTheme.typography.bodySmall)
                        Text(SimulationCalculators.formatIqd(issuedInvoice.discountIqd), style = PharmaNumericStyles.tableCell)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("صافي الفاتورة (${issuedInvoice.paymentMode.labelAr})", style = MaterialTheme.typography.titleSmall)
                        Text(SimulationCalculators.formatIqd(issuedInvoice.netTotalIqd), style = PharmaNumericStyles.kpiValue, color = scheme.primary)
                    }
                    Text(
                        "التوزيع: نقد ${SimulationCalculators.formatIqd(issuedInvoice.paymentAllocation.cashIqd)} • بطاقة ${SimulationCalculators.formatIqd(issuedInvoice.paymentAllocation.cardIqd)} • ذمم ${SimulationCalculators.formatIqd(issuedInvoice.paymentAllocation.creditIqd)}",
                        style = PharmaNumericStyles.tableCell,
                        color = scheme.onSurfaceVariant
                    )
                    if (issuedInvoice.linkedPrescriptionNumber != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = extended.successContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "صرف مرتبط بالوصفة: ${issuedInvoice.linkedPrescriptionNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.onSuccessContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
