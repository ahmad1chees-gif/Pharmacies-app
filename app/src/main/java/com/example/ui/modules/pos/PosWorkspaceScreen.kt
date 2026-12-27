package com.example.ui.modules.pos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameNanos
import com.example.designsystem.theme.PharmaMotion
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
import com.example.ui.components.ContextualOriginBar
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.PharmaCountPill
import com.example.ui.components.PharmaDataTable
import com.example.ui.components.PharmaEmoji
import com.example.ui.components.PharmaEmojiGlyph
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaTabItem
import com.example.ui.components.PharmaTabStrip
import com.example.ui.components.PharmaTableColumn
import com.example.ui.components.TableToolbar
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest

private enum class PosTab(val labelAr: String, val testTag: String) {
    SELL("نقطة البيع (POS)", "pos_tab_sell"),
    INVOICES("الفواتير والمرتجعات", "pos_tab_invoices")
}

/**
 * Operational Module 04 (Sales & Point of Sale) — upgraded in Phase G3-A.
 * - Wide (>= 720.dp): True split catalog + persistent checkout dock side-by-side.
 * - Compact / Medium: Catalog with elevated persistent bottom cart summary bar opening the cart sheet.
 * Zero real payment processing; strictly in-memory via [SimulationAction].
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PosWorkspaceScreen(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    modifier: Modifier = Modifier,
    invoiceCustomerRefs: Map<String, String> = emptyMap(),
    onAssignInvoiceCustomer: (String, String) -> Unit = { _, _ -> },
    navRequest: WorkspaceNavRequest? = null,
    onConsumeNavRequest: (Long) -> Unit = {},
    onOpenMedicine: (String) -> Unit = {},
    onOpenInventoryForMedicine: (String) -> Unit = {},
    onOpenInventoryBatch: (String) -> Unit = {},
    onReturnToModule: (WorkspaceModule) -> Unit = {}
) {
    val spacing = PharmaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion

    var selectedTabName by rememberSaveable { mutableStateOf(PosTab.SELL.name) }
    val selectedTab = PosTab.entries.firstOrNull { it.name == selectedTabName } ?: PosTab.SELL

    var query by rememberSaveable { mutableStateOf("") }
    var categoryKey by rememberSaveable { mutableStateOf("ALL") }
    var focusedMedicineId by rememberSaveable { mutableStateOf<String?>(null) }
    var originModuleId by rememberSaveable { mutableStateOf<String?>(null) }
    var showMobileCartSheet by rememberSaveable { mutableStateOf(false) }
    var issuedInvoiceId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingInvoiceId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingReturnId by rememberSaveable { mutableStateOf<String?>(null) }

    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var feedbackIsError by rememberSaveable { mutableStateOf(false) }

    var barcodeFieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    val barcodeCoordinator = remember { BarcodeScanCoordinator() }
    val barcodeFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var wasReceiptOpen by remember { mutableStateOf(false) }
    var suppressSoftKeyboardOnAutoFocus by remember { mutableStateOf(false) }

    val isSellContextActive = selectedTab == PosTab.SELL && !showMobileCartSheet && issuedInvoiceId == null

    LaunchedEffect(selectedTab) {
        if (selectedTab == PosTab.SELL && !showMobileCartSheet && issuedInvoiceId == null) {
            suppressSoftKeyboardOnAutoFocus = true
            withFrameNanos { }
            runCatching { barcodeFocusRequester.requestFocus() }
            keyboardController?.hide()
            withFrameNanos { }
            suppressSoftKeyboardOnAutoFocus = false
        }
    }

    LaunchedEffect(issuedInvoiceId, selectedTab, showMobileCartSheet) {
        if (issuedInvoiceId != null) {
            wasReceiptOpen = true
        } else if (wasReceiptOpen && isSellContextActive) {
            wasReceiptOpen = false
            suppressSoftKeyboardOnAutoFocus = true
            withFrameNanos { }
            runCatching { barcodeFocusRequester.requestFocus() }
            keyboardController?.hide()
            withFrameNanos { }
            suppressSoftKeyboardOnAutoFocus = false
        }
    }

    LaunchedEffect(navRequest?.requestId) {
        if (navRequest != null) {
            originModuleId = navRequest.sourceModule?.id
            when (navRequest.entityType) {
                WorkspaceEntityType.INVOICE -> {
                    selectedTabName = PosTab.INVOICES.name
                    val targetId = navRequest.entityId
                    if (!targetId.isNullOrBlank() && state.invoices.any { it.id == targetId }) {
                        if (feedbackIsError) {
                            feedbackMessage = null
                            feedbackIsError = false
                        }
                        pendingInvoiceId = targetId
                    } else {
                        feedbackMessage = "الفاتورة المطلوبة (${targetId.orEmpty()}) غير موجودة حالياً."
                        feedbackIsError = true
                    }
                }
                WorkspaceEntityType.MEDICINE -> {
                    selectedTabName = PosTab.SELL.name
                    val targetId = navRequest.entityId
                    val targetMed = targetId?.let { id -> state.medicines.firstOrNull { it.id == id } }
                    if (targetMed != null) {
                        if (feedbackIsError) {
                            feedbackMessage = null
                            feedbackIsError = false
                        }
                        focusedMedicineId = targetMed.id
                        if (categoryKey != "ALL" && targetMed.category.name != categoryKey) {
                            categoryKey = "ALL"
                        }
                    } else {
                        feedbackMessage = "الدواء المطلوب (${targetId.orEmpty()}) غير موجود حالياً."
                        feedbackIsError = true
                    }
                }
                WorkspaceEntityType.SALE_RETURN -> {
                    selectedTabName = PosTab.INVOICES.name
                    val targetId = navRequest.entityId
                    if (!targetId.isNullOrBlank() && state.saleReturns.any { it.id == targetId }) {
                        if (feedbackIsError) {
                            feedbackMessage = null
                            feedbackIsError = false
                        }
                        pendingReturnId = targetId
                    } else {
                        feedbackMessage = "المرتجع المطلوب (${targetId.orEmpty()}) غير موجود حالياً."
                        feedbackIsError = true
                    }
                }
                else -> {
                    if (navRequest.tabHint == "SELL") {
                        selectedTabName = PosTab.SELL.name
                        if (feedbackIsError) {
                            feedbackMessage = null
                            feedbackIsError = false
                        }
                    }
                }
            }
            onConsumeNavRequest(navRequest.requestId)
        }
    }

    val originModule = remember(originModuleId) {
        originModuleId?.let { id -> WorkspaceModule.entries.firstOrNull { it.id == id } }
    }
    val focusedMedicine = remember(state.medicines, focusedMedicineId) {
        focusedMedicineId?.let { id -> state.medicines.firstOrNull { it.id == id } }
    }

    BackHandler(enabled = selectedTab != PosTab.SELL && !showMobileCartSheet && issuedInvoiceId == null) {
        selectedTabName = PosTab.SELL.name
    }

    val activeShift = remember(state.shifts, state.activeShiftId) {
        state.activeShiftId?.let { id -> state.shifts.firstOrNull { it.id == id } }
    }
    val cartTotals = remember(state.activeCart, state.medicines, state.cartDiscountPercent) {
        SimulationSelectors.cartTotals(state)
    }
    val cartQtyByMed = remember(state.activeCart) {
        state.activeCart.associate { it.medicineId to it.quantity }
    }
    val stockByMed = remember(state.medicines, state.batches) {
        state.medicines.associate { it.id to SimulationSelectors.sellableStockFor(state, it.id) }
    }
    val filteredProducts = remember(state.medicines, query, categoryKey, focusedMedicineId) {
        if (focusedMedicineId != null) {
            val focused = state.medicines.firstOrNull { it.id == focusedMedicineId }
            if (focused != null) listOf(focused) else emptyList()
        } else {
            val q = query.trim().lowercase()
            state.medicines.filter { med ->
                val barcode = DemoBarcodeCatalog.barcodeFor(med.id)?.lowercase().orEmpty()
                val matchQuery = q.isEmpty() ||
                    med.tradeName.lowercase().contains(q) ||
                    med.genericName.lowercase().contains(q) ||
                    med.strength.lowercase().contains(q) ||
                    barcode.contains(q)
                val matchCat = categoryKey == "ALL" || med.category.name == categoryKey
                matchQuery && matchCat
            }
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

    val processBarcode: (String) -> Unit = { rawCode ->
        val code = DemoBarcodeCatalog.normalize(rawCode)
        if (code.isNotEmpty()) {
            val matchedMedicineId = DemoBarcodeCatalog.medicineIdFor(code)
            val matchedMedicine = matchedMedicineId?.let { id ->
                state.medicines.firstOrNull { it.id == id }
            }
            if (matchedMedicine == null) {
                feedbackMessage = "الباركود غير معروف ($code) — لم يُضف أي صنف تلقائياً."
                feedbackIsError = true
            } else {
                val result = dispatchWithFeedback(
                    SimulationAction.AddToCart(
                        eventId = "ui_barcode_${matchedMedicine.id}_${System.nanoTime()}",
                        medicineId = matchedMedicine.id,
                        quantity = 1
                    )
                )
                if (result is SimActionResult.Accepted) {
                    feedbackMessage = "تمت إضافة ${matchedMedicine.tradeName} عبر الباركود ($code)."
                    feedbackIsError = false
                }
            }
        }
    }

    val ambientWash = remember(extended) {
        Brush.verticalGradient(
            colors = listOf(extended.ambientGlow, Color.Transparent)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("workspace_module_sec_04")
    ) {
        // Subtle ambient emerald depth wash consistent with Dashboard (zero bitmaps)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(ambientWash)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            PharmaPageHeader(
                title = "نقطة البيع والفواتير",
                subtitle = "صرف سريع من الدفعات المؤهلة FEFO مع سلة مستمرة وإدارة المرتجعات",
                leadingEmoji = WorkspaceModule.POS.emoji,
                statusBadge = { BusinessStatusChip("تجريبي • بدون دفع حقيقي", BusinessStatusTone.WARNING) }
            )

            PharmaTabStrip(
                tabs = PosTab.entries.map { tab ->
                    PharmaTabItem(
                        id = tab.name,
                        label = tab.labelAr,
                        testTag = tab.testTag,
                        count = if (tab == PosTab.INVOICES) state.invoices.size else null
                    )
                },
                selectedTabId = selectedTab.name,
                onSelectTab = { selectedTabName = it }
            )

            if (originModule != null) {
                ContextualOriginBar(
                    sourceModule = originModule,
                    onReturn = {
                        originModuleId = null
                        onReturnToModule(originModule)
                    },
                    onDismiss = { originModuleId = null },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            AnimatedVisibility(
                visible = feedbackMessage != null,
                enter = fadeIn(tween(if (reducedMotion) 0 else PharmaMotion.FAST_MS)),
                exit = fadeOut(tween(if (reducedMotion) 0 else PharmaMotion.ALERT_EXIT_MS))
            ) {
                PharmaInlineBanner(
                    message = feedbackMessage.orEmpty(),
                    tone = if (feedbackIsError) BusinessStatusTone.CRITICAL else BusinessStatusTone.SUCCESS,
                    onDismiss = { feedbackMessage = null },
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("pos_feedback_banner")
                )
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
                            Column(modifier = mod) {
                                Surface(
                                    shape = PharmaTheme.shapes.medium,
                                    color = extended.cardSurface,
                                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                                    tonalElevation = PharmaTheme.elevation.card,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp)
                                        .testTag("pos_barcode_bar")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = barcodeFieldValue,
                                            onValueChange = { rawValue ->
                                                val submitted = barcodeCoordinator.onTextChanged(rawValue.text)
                                                if (submitted != null) {
                                                    barcodeFieldValue = TextFieldValue("", TextRange.Zero)
                                                    processBarcode(submitted)
                                                } else {
                                                    barcodeFieldValue = rawValue
                                                }
                                            },
                                            label = {
                                                Text(
                                                    "باركود (ماسح USB/BT أو إدخال يدوي)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            placeholder = {
                                                Text(
                                                    "مثال: 6281000000014",
                                                    style = PharmaNumericStyles.tableCell,
                                                    color = extended.textTertiary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            trailingIcon = {
                                                if (barcodeFieldValue.text.isNotEmpty()) {
                                                    IconButton(
                                                        onClick = {
                                                            barcodeCoordinator.clear()
                                                            barcodeFieldValue = TextFieldValue("", TextRange.Zero)
                                                        }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Close,
                                                            contentDescription = "مسح الباركود",
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            },
                                            singleLine = true,
                                            textStyle = PharmaNumericStyles.tableCell,
                                            shape = PharmaTheme.shapes.small,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Number,
                                                imeAction = ImeAction.Done
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = {
                                                    val submitted = barcodeCoordinator.consumeForSubmit()
                                                    barcodeFieldValue = TextFieldValue("", TextRange.Zero)
                                                    if (submitted != null) {
                                                        processBarcode(submitted)
                                                    }
                                                }
                                            ),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = scheme.primary,
                                                unfocusedBorderColor = extended.divider,
                                                focusedContainerColor = extended.cardSurface,
                                                unfocusedContainerColor = extended.subtleSurface.copy(alpha = 0.45f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .focusRequester(barcodeFocusRequester)
                                                .onFocusChanged { focusState ->
                                                    if (focusState.isFocused && suppressSoftKeyboardOnAutoFocus) {
                                                        keyboardController?.hide()
                                                        suppressSoftKeyboardOnAutoFocus = false
                                                    }
                                                }
                                                .onPreviewKeyEvent { keyEvent ->
                                                    val isEnter = keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter
                                                    val isTab = keyEvent.key == Key.Tab
                                                    if (!isEnter && !isTab) return@onPreviewKeyEvent false
                                                    val nativeCode = keyEvent.nativeKeyEvent.keyCode
                                                    when (keyEvent.type) {
                                                        KeyEventType.KeyDown -> {
                                                            val hasPending = barcodeCoordinator.currentBuffer.isNotBlank()
                                                            if (isTab && !hasPending) return@onPreviewKeyEvent false
                                                            val isRepeat = keyEvent.nativeKeyEvent.repeatCount > 0
                                                            val submitted = barcodeCoordinator.consumeForSubmit(
                                                                isKeyRepeat = isRepeat,
                                                                keyCode = nativeCode
                                                            )
                                                            barcodeFieldValue = TextFieldValue("", TextRange.Zero)
                                                            if (submitted != null) {
                                                                processBarcode(submitted)
                                                            }
                                                            true
                                                        }
                                                        KeyEventType.KeyUp -> {
                                                            barcodeCoordinator.shouldConsumeKeyUp(nativeCode)
                                                        }
                                                        else -> false
                                                    }
                                                }
                                                .testTag("pos_barcode_input")
                                        )
                                        Button(
                                            onClick = {
                                                val submitted = barcodeCoordinator.consumeForSubmit()
                                                barcodeFieldValue = TextFieldValue("", TextRange.Zero)
                                                if (submitted != null) {
                                                    processBarcode(submitted)
                                                }
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("pos_barcode_submit_button")
                                        ) {
                                            Text("إضافة")
                                        }
                                    }
                                }
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .testTag("pos_catalog_list"),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    item(key = "pos_shift_strip") {
                                        PosShiftStatusStrip(
                                            activeShift = activeShift,
                                            invoiceCount = state.invoices.size,
                                            cartItemCount = cartTotals.itemCount
                                        )
                                    }
                                    item(key = "pos_toolbar") {
                                    Surface(
                                        shape = PharmaTheme.shapes.medium,
                                        color = extended.cardSurface,
                                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                                        tonalElevation = PharmaTheme.elevation.focal
                                    ) {
                                        TableToolbar(
                                            searchQuery = query,
                                            onSearchChange = {
                                                query = it
                                                if (focusedMedicineId != null) focusedMedicineId = null
                                            },
                                            searchPlaceholder = "بحث عن دواء للإضافة للسلة...",
                                            resultCountText = "${filteredProducts.size} صنف",
                                            filterOptions = listOf("ALL" to "الكل") + SimMedicineCategory.entries.map { it.name to it.labelAr },
                                            selectedFilterKey = categoryKey,
                                            onSelectFilter = {
                                                categoryKey = it
                                                if (focusedMedicineId != null) focusedMedicineId = null
                                            },
                                            searchTag = "pos_search_input"
                                        )
                                    }
                                }
                                if (focusedMedicine != null) {
                                    item(key = "pos_focused_med_banner") {
                                        val focusedAvail = stockByMed[focusedMedicine.id] ?: 0
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilterChip(
                                                selected = true,
                                                onClick = { focusedMedicineId = null },
                                                label = {
                                                    Text(
                                                        text = "التركيز على: ${focusedMedicine.tradeName} (متاح: $focusedAvail)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                trailingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "إزالة التركيز",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = scheme.primaryContainer,
                                                    selectedLabelColor = scheme.primary,
                                                    selectedTrailingIconColor = scheme.primary
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("pos_focused_med_chip")
                                            )
                                        }
                                    }
                                }
                                item(key = "pos_catalog_table") {
                                    PharmaDataTable(
                                        items = filteredProducts,
                                        keyOf = { it.id },
                                        selectedKey = focusedMedicineId,
                                        columns = listOf(
                                            PharmaTableColumn("المنتج", weight = 1.9f) { med ->
                                                val inCart = cartQtyByMed[med.id] ?: 0
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            med.tradeName,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        if (inCart > 0) {
                                                            PharmaCountPill(text = "×$inCart", selected = true)
                                                        }
                                                    }
                                                    Text(
                                                        "${med.genericName} • ${med.strength}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = scheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    DemoBarcodeCatalog.barcodeFor(med.id)?.let { demoCode ->
                                                        Text(
                                                            "باركود: $demoCode",
                                                            style = PharmaNumericStyles.tableCell,
                                                            color = extended.textTertiary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        IconButton(
                                                            onClick = { onOpenMedicine(med.id) },
                                                            modifier = Modifier.testTag("pos_med_info_${med.id}")
                                                        ) {
                                                            PharmaEmojiGlyph(
                                                                emoji = PharmaEmoji.MODULE_MEDICINES,
                                                                size = PharmaEmoji.Size.Nav,
                                                                contentDescription = "تفاصيل الدواء ${med.tradeName}"
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = { onOpenInventoryForMedicine(med.id) },
                                                            modifier = Modifier.testTag("pos_med_inv_${med.id}")
                                                        ) {
                                                            PharmaEmojiGlyph(
                                                                emoji = PharmaEmoji.MODULE_INVENTORY,
                                                                size = PharmaEmoji.Size.Nav,
                                                                contentDescription = "دفعات المخزون لـ ${med.tradeName}"
                                                            )
                                                        }
                                                    }
                                                }
                                            },
                                            PharmaTableColumn("السعر", weight = 0.9f, alignEnd = true) { med ->
                                                Text(SimulationCalculators.formatIqd(med.salePriceIqd), style = PharmaNumericStyles.tableAmount)
                                            },
                                            PharmaTableColumn("متاح", weight = 0.75f, alignEnd = true) { med ->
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
                                            PharmaTableColumn("إضافة", weight = 0.95f, alignEnd = true) { med ->
                                                val avail = stockByMed[med.id] ?: 0
                                                val inCart = cartQtyByMed[med.id] ?: 0
                                                PosAddButton(
                                                    medicineName = med.tradeName,
                                                    availableStock = avail,
                                                    inCartQuantity = inCart,
                                                    showLabel = false,
                                                    testTag = "pos_add_${med.id}",
                                                    onClick = {
                                                        dispatchWithFeedback(
                                                            SimulationAction.AddToCart("ui_pos_add_${med.id}_${System.nanoTime()}", med.id, 1)
                                                        )
                                                    }
                                                )
                                            }
                                        ),
                                        compactRowContent = { med ->
                                            val avail = stockByMed[med.id] ?: 0
                                            val inCart = cartQtyByMed[med.id] ?: 0
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        med.tradeName,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        "${med.genericName} • ${med.strength}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = scheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        "${SimulationCalculators.formatIqd(med.salePriceIqd)} • متاح للبيع: $avail",
                                                        style = PharmaNumericStyles.tableCell,
                                                        color = if (avail > 0) scheme.primary else extended.critical
                                                    )
                                                    DemoBarcodeCatalog.barcodeFor(med.id)?.let { demoCode ->
                                                        Text(
                                                            "باركود: $demoCode",
                                                            style = PharmaNumericStyles.tableCell,
                                                            color = extended.textTertiary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        IconButton(
                                                            onClick = { onOpenMedicine(med.id) },
                                                            modifier = Modifier.testTag("pos_med_info_${med.id}")
                                                        ) {
                                                            PharmaEmojiGlyph(
                                                                emoji = PharmaEmoji.MODULE_MEDICINES,
                                                                size = PharmaEmoji.Size.Nav,
                                                                contentDescription = "تفاصيل الدواء ${med.tradeName}"
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = { onOpenInventoryForMedicine(med.id) },
                                                            modifier = Modifier.testTag("pos_med_inv_${med.id}")
                                                        ) {
                                                            PharmaEmojiGlyph(
                                                                emoji = PharmaEmoji.MODULE_INVENTORY,
                                                                size = PharmaEmoji.Size.Nav,
                                                                contentDescription = "دفعات المخزون لـ ${med.tradeName}"
                                                            )
                                                        }
                                                    }
                                                }
                                                PosAddButton(
                                                    medicineName = med.tradeName,
                                                    availableStock = avail,
                                                    inCartQuantity = inCart,
                                                    showLabel = true,
                                                    testTag = "pos_add_${med.id}",
                                                    onClick = {
                                                        dispatchWithFeedback(
                                                            SimulationAction.AddToCart("ui_pos_add_${med.id}_${System.nanoTime()}", med.id, 1)
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        }

                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                catalogContent(Modifier.weight(0.56f).fillMaxSize())
                                VerticalDivider(
                                    modifier = Modifier.fillMaxHeight(),
                                    thickness = PharmaTheme.elevation.hairlineWidth,
                                    color = extended.divider
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(0.44f)
                                        .fillMaxSize()
                                        .background(extended.subtleSurface.copy(alpha = 0.45f))
                                        .padding(14.dp)
                                ) {
                                    PosCartCheckoutPanel(
                                        state = state,
                                        onDispatch = dispatchWithFeedback,
                                        modifier = Modifier.fillMaxSize(),
                                        onAssignInvoiceCustomer = onAssignInvoiceCustomer,
                                        onOpenMedicine = onOpenMedicine,
                                        onOpenInventoryForMedicine = onOpenInventoryForMedicine
                                    )
                                }
                            }
                        } else {
                            val mobileBtnInteraction = remember { MutableInteractionSource() }
                            val mobileBtnPressed by mobileBtnInteraction.collectIsPressedAsState()
                            val mobileBtnScale by animateFloatAsState(
                                targetValue = if (mobileBtnPressed && !reducedMotion) PharmaMotion.PRESS_SCALE else 1f,
                                animationSpec = tween(durationMillis = if (reducedMotion) 0 else PharmaMotion.PRESS_MS),
                                label = "pos_mobile_cart_btn_scale"
                            )
                            Column(modifier = Modifier.fillMaxSize()) {
                                catalogContent(Modifier.weight(1f).fillMaxWidth())
                                // Elevated persistent mobile cart summary bar
                                Surface(
                                    color = extended.elevatedSurface,
                                    tonalElevation = PharmaTheme.elevation.focal,
                                    shadowElevation = PharmaTheme.elevation.floating,
                                    border = BorderStroke(
                                        PharmaTheme.elevation.hairlineWidth,
                                        if (cartTotals.itemCount > 0) scheme.primary.copy(alpha = 0.28f) else extended.divider
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pos_mobile_cart_bar")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (cartTotals.itemCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(2.dp)
                                                    .background(scheme.primary)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("السلة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                    PharmaCountPill(
                                                        text = "${cartTotals.itemCount} أصناف",
                                                        selected = cartTotals.itemCount > 0
                                                    )
                                                }
                                                Text(
                                                    SimulationCalculators.formatIqd(cartTotals.netTotalIqd),
                                                    style = PharmaNumericStyles.kpiValue,
                                                    color = scheme.primary
                                                )
                                            }
                                            Button(
                                                onClick = { showMobileCartSheet = true },
                                                interactionSource = mobileBtnInteraction,
                                                shape = PharmaTheme.shapes.small,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .graphicsLayer {
                                                        scaleX = mobileBtnScale
                                                        scaleY = mobileBtnScale
                                                    }
                                                    .testTag("pos_open_cart_button")
                                            ) {
                                                PharmaEmojiGlyph(
                                                    emoji = PharmaEmoji.MODULE_POS,
                                                    size = PharmaEmoji.Size.Button
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("عرض السلة والدفع", fontWeight = FontWeight.Bold)
                                            }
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
                            .align(Alignment.CenterHorizontally),
                        invoiceCustomerRefs = invoiceCustomerRefs,
                        initialSelectedInvoiceId = pendingInvoiceId,
                        onConsumeSelectedInvoice = { pendingInvoiceId = null },
                        initialSelectedReturnId = pendingReturnId,
                        onConsumeSelectedReturn = { pendingReturnId = null },
                        onOpenInventoryBatch = onOpenInventoryBatch,
                        onOpenMedicine = onOpenMedicine
                    )
                }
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
                    modifier = Modifier.fillMaxWidth(),
                    onAssignInvoiceCustomer = onAssignInvoiceCustomer,
                    onOpenMedicine = onOpenMedicine,
                    onOpenInventoryForMedicine = onOpenInventoryForMedicine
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PosReceiptHeaderSuccess(
                        invoiceNumber = issuedInvoice.invoiceNumber,
                        paymentLabel = issuedInvoice.paymentMode.labelAr,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { issuedInvoiceId = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }
                DocumentPreviewSurface(
                    documentType = "فاتورة بيع افتراضية",
                    documentNumber = issuedInvoice.invoiceNumber,
                    dateLabel = issuedInvoice.dateLabel,
                    headerSubtitle = "صيدلية النخيل النموذجية (محاكاة)"
                ) {
                    issuedInvoice.lines.forEach { line ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${line.medicineName} × ${line.quantity}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(SimulationCalculators.formatIqd(line.lineSubtotalIqd), style = PharmaNumericStyles.tableAmount)
                        }
                    }
                    HorizontalDivider(color = extended.divider)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الخصم (${issuedInvoice.discountPercent}%)", style = MaterialTheme.typography.bodySmall)
                        Text(SimulationCalculators.formatIqd(issuedInvoice.discountIqd), style = PharmaNumericStyles.tableCell)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("صافي الفاتورة (${issuedInvoice.paymentMode.labelAr})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(SimulationCalculators.formatIqd(issuedInvoice.netTotalIqd), style = PharmaNumericStyles.kpiValue, color = scheme.primary)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BusinessStatusChip("نقد: ${SimulationCalculators.formatIqd(issuedInvoice.paymentAllocation.cashIqd)}", BusinessStatusTone.SUCCESS)
                        BusinessStatusChip("بطاقة: ${SimulationCalculators.formatIqd(issuedInvoice.paymentAllocation.cardIqd)}", BusinessStatusTone.INFO)
                        BusinessStatusChip("ذمم: ${SimulationCalculators.formatIqd(issuedInvoice.paymentAllocation.creditIqd)}", BusinessStatusTone.WARNING)
                    }
                    val issuedCustomerRef = invoiceCustomerRefs[issuedInvoice.id]
                    if (!issuedCustomerRef.isNullOrBlank()) {
                        Text(
                            "العميل / مرجع الذمة: $issuedCustomerRef",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary,
                            modifier = Modifier.testTag("pos_receipt_customer_ref")
                        )
                    }
                    if (issuedInvoice.linkedPrescriptionNumber != null) {
                        PharmaInlineBanner(
                            message = "صرف مرتبط بالوصفة: ${issuedInvoice.linkedPrescriptionNumber}",
                            tone = BusinessStatusTone.SUCCESS
                        )
                    }
                }
                OutlinedButton(
                    onClick = { issuedInvoiceId = null },
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pos_receipt_new_sale_button")
                ) {
                    Text("إصدار فاتورة جديدة", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
