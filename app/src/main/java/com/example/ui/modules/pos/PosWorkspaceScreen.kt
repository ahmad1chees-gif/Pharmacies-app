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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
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
import com.example.simulation.model.SimMedicine
import com.example.simulation.model.SimMedicineCategory
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ContextualOriginBar
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.EmptyState
import com.example.ui.components.PharmaCountPill
import com.example.ui.components.PharmaEmoji
import com.example.ui.components.PharmaEmojiGlyph
import com.example.ui.components.PharmaInlineBanner
import com.example.ui.components.PharmaModalBottomSheet
import com.example.ui.components.PharmaPageHeader
import com.example.ui.components.PharmaTabItem
import com.example.ui.components.PharmaTabStrip
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest

private enum class PosTab(val labelAr: String, val testTag: String) {
    SELL("نقطة البيع (POS)", "pos_tab_sell"),
    INVOICES("الفواتير والمرتجعات", "pos_tab_invoices")
}

/**
 * Operational Module 04 (Sales & Point of Sale) — reorganized in Phase 2.
 * - Wide (>= 840.dp): True split catalog + persistent checkout dock (>= 360.dp panel).
 * - Compact / Medium (< 840.dp): Catalog with elevated persistent bottom cart summary bar opening the cart sheet.
 * - Hoisted [PosPaymentDraft] survives layout flips, sheet toggles, module roundtrips, and rejected sales.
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
    onOpenPrescriptions: () -> Unit = {},
    onOpenShifts: () -> Unit = {},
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

    // Phase 2 (P1-3 Part A): Hoisted payment draft state kept above layout branch switches and sheets.
    var paymentModeName by rememberSaveable { mutableStateOf(SimPaymentMode.CASH.name) }
    var splitCashText by rememberSaveable { mutableStateOf("") }
    var splitCardText by rememberSaveable { mutableStateOf("") }
    var splitCreditText by rememberSaveable { mutableStateOf("0") }
    var lastSplitNetTotal by rememberSaveable { mutableIntStateOf(0) }
    var creditCustomerName by rememberSaveable { mutableStateOf("") }
    var cashReceivedDraft by rememberSaveable { mutableStateOf("") }
    var cartCheckoutStepName by rememberSaveable { mutableStateOf("CART") }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }
    var hadCartItems by rememberSaveable { mutableStateOf(state.activeCart.isNotEmpty()) }

    val activePaymentDraft = PosPaymentDraft(
        paymentModeName = paymentModeName,
        splitCashText = splitCashText,
        splitCardText = splitCardText,
        splitCreditText = splitCreditText,
        lastSplitNetTotal = lastSplitNetTotal,
        creditCustomerName = creditCustomerName,
        cashReceivedDraft = cashReceivedDraft,
        cartCheckoutStepName = cartCheckoutStepName
    )
    val updatePaymentDraft: (PosPaymentDraft) -> Unit = { next ->
        paymentModeName = next.paymentModeName
        splitCashText = next.splitCashText
        splitCardText = next.splitCardText
        splitCreditText = next.splitCreditText
        lastSplitNetTotal = next.lastSplitNetTotal
        creditCustomerName = next.creditCustomerName
        cashReceivedDraft = next.cashReceivedDraft
        cartCheckoutStepName = next.cartCheckoutStepName
    }
    val resetPaymentDraft: () -> Unit = {
        paymentModeName = SimPaymentMode.CASH.name
        splitCashText = ""
        splitCardText = ""
        splitCreditText = "0"
        lastSplitNetTotal = 0
        creditCustomerName = ""
        cashReceivedDraft = ""
        cartCheckoutStepName = "CART"
        showClearConfirm = false
    }

    val cartAttemptKey = remember(state.activeCart, state.linkedPrescriptionId, state.activeShiftId) {
        "${state.activeShiftId}|${state.linkedPrescriptionId}|${state.activeCart.joinToString(",") { "${it.medicineId}:${it.quantity}" }}"
    }
    val saleAttemptEventId = rememberSaveable(cartAttemptKey) {
        "ui_pos_sale_${System.nanoTime()}"
    }

    var barcodeFieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    val barcodeCoordinator = remember { BarcodeScanCoordinator() }
    val barcodeFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var wasReceiptOpen by remember { mutableStateOf(false) }
    var suppressSoftKeyboardOnAutoFocus by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var isBarcodeFocused by remember { mutableStateOf(false) }

    val isSellContextActive = selectedTab == PosTab.SELL && !showMobileCartSheet && issuedInvoiceId == null

    LaunchedEffect(selectedTab) {
        if (selectedTab == PosTab.SELL && !showMobileCartSheet && issuedInvoiceId == null && !isSearchFocused) {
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
        } else if (wasReceiptOpen && isSellContextActive && !isSearchFocused) {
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
    val nearExpiryMedIds = remember(state.batches) {
        SimulationSelectors.nearExpiryBatches(state).mapTo(mutableSetOf()) { it.medicineId }
    }

    // Unified cart-empty reset: covers ClearCart, decrementing last item to 0, removing last item, and external clears.
    LaunchedEffect(state.activeCart.isEmpty()) {
        if (state.activeCart.isEmpty()) {
            if (hadCartItems) {
                resetPaymentDraft()
                hadCartItems = false
            }
        } else {
            hadCartItems = true
        }
    }

    // Hoisted SPLIT allocation auto-sync (runs once at screen scope so sheet/layout flips preserve manual edits).
    LaunchedEffect(paymentModeName, cartTotals.netTotalIqd) {
        if (paymentModeName != SimPaymentMode.SPLIT.name) return@LaunchedEffect
        val newTotal = cartTotals.netTotalIqd
        if (newTotal <= 0) {
            splitCashText = "0"
            splitCardText = "0"
            splitCreditText = "0"
            lastSplitNetTotal = 0
            return@LaunchedEffect
        }
        if (lastSplitNetTotal != newTotal) {
            val prevCash = splitCashText.toIntOrNull() ?: 0
            val prevCard = splitCardText.toIntOrNull() ?: 0
            val prevCredit = splitCreditText.toIntOrNull() ?: 0
            val prevSum = prevCash + prevCard + prevCredit
            val wasUninitialized = splitCashText.isEmpty() && splitCardText.isEmpty()
            val wasBalanced = lastSplitNetTotal > 0 && prevSum == lastSplitNetTotal
            if (wasUninitialized || wasBalanced) {
                if (!wasUninitialized && prevCash + prevCredit <= newTotal) {
                    val nextCard = newTotal - prevCash - prevCredit
                    splitCashText = prevCash.toString()
                    splitCardText = nextCard.toString()
                    splitCreditText = prevCredit.toString()
                } else {
                    val half = newTotal / 2
                    splitCashText = half.toString()
                    splitCardText = (newTotal - half).toString()
                    splitCreditText = "0"
                }
            }
            lastSplitNetTotal = newTotal
        }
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
                    resetPaymentDraft()
                    hadCartItems = false
                    issuedInvoiceId = result.referenceId
                    showMobileCartSheet = false
                } else if (action is SimulationAction.ClearCart) {
                    resetPaymentDraft()
                    hadCartItems = false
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
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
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
                        val isWide = maxWidth >= 840.dp
                        val cartDockWidth = (maxWidth * 0.40f).coerceIn(384.dp, 440.dp)

                        LaunchedEffect(isWide) {
                            if (isWide && showMobileCartSheet) {
                                showMobileCartSheet = false
                            }
                        }

                        val filterOptions = remember {
                            listOf("ALL" to "الكل") + SimMedicineCategory.entries.map { it.name to it.labelAr }
                        }

                        val barcodeFieldCard: @Composable (Modifier) -> Unit = { cardModifier ->
                            val barcodeInteraction = remember { MutableInteractionSource() }
                            val barcodeColors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = scheme.primary,
                                unfocusedBorderColor = extended.divider,
                                focusedContainerColor = extended.cardSurface,
                                unfocusedContainerColor = extended.subtleSurface.copy(alpha = 0.45f),
                                focusedTextColor = scheme.onSurface,
                                unfocusedTextColor = scheme.onSurface,
                                cursorColor = scheme.primary
                            )
                            Surface(
                                shape = PharmaTheme.shapes.medium,
                                color = if (isBarcodeFocused) scheme.primaryContainer.copy(alpha = 0.22f) else extended.cardSurface,
                                border = BorderStroke(
                                    if (isBarcodeFocused) 1.5.dp else PharmaTheme.elevation.hairlineWidth,
                                    if (isBarcodeFocused) scheme.primary.copy(alpha = 0.72f) else extended.divider
                                ),
                                tonalElevation = PharmaTheme.elevation.card,
                                modifier = cardModifier.testTag("pos_barcode_bar")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BasicTextField(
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
                                        singleLine = true,
                                        textStyle = PharmaNumericStyles.tableCell.copy(color = scheme.onSurface),
                                        cursorBrush = SolidColor(scheme.primary),
                                        interactionSource = barcodeInteraction,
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
                                        decorationBox = { innerTextField ->
                                            OutlinedTextFieldDefaults.DecorationBox(
                                                value = barcodeFieldValue.text,
                                                innerTextField = innerTextField,
                                                enabled = true,
                                                singleLine = true,
                                                visualTransformation = VisualTransformation.None,
                                                interactionSource = barcodeInteraction,
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Outlined.QrCodeScanner,
                                                        contentDescription = null,
                                                        tint = if (isBarcodeFocused) scheme.primary else scheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                placeholder = {
                                                    Text(
                                                        "باركود USB/BT أو يدوي",
                                                        style = MaterialTheme.typography.bodySmall,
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
                                                colors = barcodeColors,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                container = {
                                                    OutlinedTextFieldDefaults.Container(
                                                        enabled = true,
                                                        isError = false,
                                                        interactionSource = barcodeInteraction,
                                                        colors = barcodeColors,
                                                        shape = PharmaTheme.shapes.small
                                                    )
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .semantics { contentDescription = "باركود (ماسح USB/BT أو إدخال يدوي)" }
                                            .focusRequester(barcodeFocusRequester)
                                            .onFocusChanged { focusState ->
                                                isBarcodeFocused = focusState.isFocused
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
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        shape = PharmaTheme.shapes.small,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pos_barcode_submit_button")
                                    ) {
                                        Text("إضافة", maxLines = 1)
                                    }
                                }
                            }
                        }

                        val searchFieldCard: @Composable (Modifier) -> Unit = { cardModifier ->
                            val searchInteraction = remember { MutableInteractionSource() }
                            val searchColors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = scheme.primary,
                                unfocusedBorderColor = extended.divider,
                                focusedContainerColor = extended.cardSurface,
                                unfocusedContainerColor = extended.subtleSurface.copy(alpha = 0.45f),
                                focusedTextColor = scheme.onSurface,
                                unfocusedTextColor = scheme.onSurface,
                                cursorColor = scheme.primary
                            )
                            Surface(
                                shape = PharmaTheme.shapes.medium,
                                color = if (isSearchFocused) extended.cardSurface else extended.subtleSurface.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    if (isSearchFocused) 1.5.dp else PharmaTheme.elevation.hairlineWidth,
                                    if (isSearchFocused) scheme.primary.copy(alpha = 0.72f) else extended.divider
                                ),
                                tonalElevation = PharmaTheme.elevation.focal,
                                modifier = cardModifier
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BasicTextField(
                                        value = query,
                                        onValueChange = {
                                            query = it
                                            if (focusedMedicineId != null) focusedMedicineId = null
                                        },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(color = scheme.onSurface),
                                        cursorBrush = SolidColor(scheme.primary),
                                        interactionSource = searchInteraction,
                                        decorationBox = { innerTextField ->
                                            OutlinedTextFieldDefaults.DecorationBox(
                                                value = query,
                                                innerTextField = innerTextField,
                                                enabled = true,
                                                singleLine = true,
                                                visualTransformation = VisualTransformation.None,
                                                interactionSource = searchInteraction,
                                                placeholder = {
                                                    Text(
                                                        "بحث عن دواء للسلة...",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = extended.textTertiary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Search,
                                                        contentDescription = null,
                                                        tint = if (isSearchFocused) scheme.primary else scheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                trailingIcon = {
                                                    if (query.isNotEmpty()) {
                                                        IconButton(onClick = { query = "" }) {
                                                            Icon(
                                                                Icons.Filled.Close,
                                                                contentDescription = "مسح البحث",
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                colors = searchColors,
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                container = {
                                                    OutlinedTextFieldDefaults.Container(
                                                        enabled = true,
                                                        isError = false,
                                                        interactionSource = searchInteraction,
                                                        colors = searchColors,
                                                        shape = PharmaTheme.shapes.small
                                                    )
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .semantics { contentDescription = "بحث عن دواء للإضافة للسلة" }
                                            .onFocusChanged { isSearchFocused = it.isFocused }
                                            .testTag("pos_search_input")
                                    )
                                    PharmaCountPill(text = "${filteredProducts.size} صنف")
                                }
                            }
                        }

                        val catalogContent: @Composable (Modifier) -> Unit = { mod ->
                            BoxWithConstraints(modifier = mod) {
                                val catalogWidth = maxWidth
                                val innerCatalogWidth = catalogWidth - 24.dp
                                val useTableGrid = innerCatalogWidth >= 600.dp
                                val sideBySideControls = catalogWidth >= 640.dp

                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Pinned controls block (outside LazyColumn so barcode, search, and categories stay visible while scrolling).
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 2.dp)
                                            .testTag("pos_pinned_controls"),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (sideBySideControls) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                barcodeFieldCard(Modifier.weight(1f))
                                                searchFieldCard(Modifier.weight(1f))
                                            }
                                        } else {
                                            barcodeFieldCard(Modifier.fillMaxWidth())
                                            searchFieldCard(Modifier.fillMaxWidth())
                                        }
                                        val categoryListState = rememberLazyListState()
                                        LaunchedEffect(categoryKey) {
                                            val activeIndex = filterOptions.indexOfFirst { it.first == categoryKey }
                                            if (activeIndex >= 0) {
                                                categoryListState.animateScrollToItem(activeIndex)
                                            }
                                        }
                                        LazyRow(
                                            state = categoryListState,
                                            contentPadding = PaddingValues(horizontal = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("pos_category_chips")
                                        ) {
                                            items(filterOptions, key = { it.first }) { (key, label) ->
                                                val selected = key == categoryKey
                                                val categoryEmoji = remember(key) {
                                                    if (key == "ALL") null
                                                    else SimMedicineCategory.entries
                                                        .firstOrNull { it.name == key }
                                                        ?.let { PharmaEmoji.forMedicineCategory(it) }
                                                }
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = {
                                                        categoryKey = key
                                                        if (focusedMedicineId != null) focusedMedicineId = null
                                                    },
                                                    leadingIcon = if (categoryEmoji != null) {
                                                        {
                                                            PharmaEmojiGlyph(
                                                                emoji = categoryEmoji,
                                                                size = PharmaEmoji.Size.Inline
                                                            )
                                                        }
                                                    } else null,
                                                    label = {
                                                        Text(
                                                            label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                            maxLines = 1
                                                        )
                                                    },
                                                    shape = PharmaTheme.shapes.small,
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = scheme.primaryContainer,
                                                        selectedLabelColor = scheme.primary,
                                                        containerColor = extended.subtleSurface.copy(alpha = 0.6f),
                                                        labelColor = scheme.onSurfaceVariant
                                                    ),
                                                    border = FilterChipDefaults.filterChipBorder(
                                                        enabled = true,
                                                        selected = selected,
                                                        borderColor = extended.divider,
                                                        selectedBorderColor = scheme.primary.copy(alpha = 0.4f)
                                                    ),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("pos_cat_chip_$key")
                                                )
                                            }
                                        }
                                    }

                                    LazyColumn(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .testTag("pos_catalog_list"),
                                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(if (useTableGrid) 0.dp else 8.dp)
                                    ) {
                                        item(key = "pos_shift_strip") {
                                            PosShiftStatusStrip(
                                                activeShift = activeShift,
                                                invoiceCount = state.invoices.size,
                                                cartItemCount = cartTotals.itemCount,
                                                modifier = Modifier.padding(bottom = if (useTableGrid) 8.dp else 2.dp)
                                            )
                                        }
                                        if (focusedMedicine != null) {
                                            item(key = "pos_focused_med_banner") {
                                                val focusedAvail = stockByMed[focusedMedicine.id] ?: 0
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(bottom = if (useTableGrid) 8.dp else 0.dp),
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
                                        if (filteredProducts.isEmpty()) {
                                            item(key = "pos_catalog_empty") {
                                                val hasActiveFilter = query.isNotBlank() || categoryKey != "ALL" || focusedMedicineId != null
                                                EmptyState(
                                                    title = "لا توجد أصناف مطابقة",
                                                    message = "جرّب تعديل نص البحث أو اختيار تصنيف آخر.",
                                                    icon = Icons.Outlined.Search,
                                                    actionLabel = if (hasActiveFilter) "عرض جميع الأصناف" else null,
                                                    onAction = if (hasActiveFilter) {
                                                        {
                                                            query = ""
                                                            categoryKey = "ALL"
                                                            focusedMedicineId = null
                                                        }
                                                    } else null,
                                                    modifier = Modifier
                                                        .padding(vertical = 28.dp)
                                                        .testTag("pos_catalog_empty_state")
                                                )
                                            }
                                        } else {
                                            if (useTableGrid) {
                                                item(key = "pos_table_header") {
                                                    Surface(
                                                        color = extended.subtleSurface,
                                                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                                                        shape = PharmaTheme.shapes.small,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Text(
                                                                text = "المنتج",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = scheme.onSurfaceVariant,
                                                                modifier = Modifier.weight(1.9f)
                                                            )
                                                            Text(
                                                                text = "السعر",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = scheme.onSurfaceVariant,
                                                                textAlign = TextAlign.End,
                                                                modifier = Modifier.weight(0.9f)
                                                            )
                                                            Text(
                                                                text = "متاح",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = scheme.onSurfaceVariant,
                                                                textAlign = TextAlign.End,
                                                                modifier = Modifier.weight(0.75f)
                                                            )
                                                            Text(
                                                                text = "إضافة",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = scheme.onSurfaceVariant,
                                                                textAlign = TextAlign.End,
                                                                modifier = Modifier.weight(0.95f)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            itemsIndexed(
                                                items = filteredProducts,
                                                key = { _, med -> med.id }
                                            ) { index, med ->
                                                val avail = stockByMed[med.id] ?: 0
                                                val inCart = cartQtyByMed[med.id] ?: 0
                                                val isNearExpiry = med.id in nearExpiryMedIds
                                                val isSelected = med.id == focusedMedicineId
                                                val rowBg = when {
                                                    isSelected -> scheme.primaryContainer.copy(alpha = 0.55f)
                                                    useTableGrid && index % 2 == 1 -> extended.subtleSurface.copy(alpha = 0.25f)
                                                    else -> extended.cardSurface
                                                }

                                                Surface(
                                                    color = rowBg,
                                                    shape = if (useTableGrid) androidx.compose.ui.graphics.RectangleShape else PharmaTheme.shapes.small,
                                                    border = if (useTableGrid) null else BorderStroke(
                                                        PharmaTheme.elevation.hairlineWidth,
                                                        if (isSelected) scheme.primary.copy(alpha = 0.45f) else extended.divider
                                                    ),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.fillMaxWidth()) {
                                                        if (useTableGrid) {
                                                            PosCatalogWideRow(
                                                                med = med,
                                                                avail = avail,
                                                                inCart = inCart,
                                                                isNearExpiry = isNearExpiry,
                                                                onOpenMedicine = onOpenMedicine,
                                                                onOpenInventoryForMedicine = onOpenInventoryForMedicine,
                                                                onAdd = {
                                                                    dispatchWithFeedback(
                                                                        SimulationAction.AddToCart("ui_pos_add_${med.id}_${System.nanoTime()}", med.id, 1)
                                                                    )
                                                                }
                                                            )
                                                            HorizontalDivider(
                                                                thickness = PharmaTheme.elevation.hairlineWidth,
                                                                color = extended.divider
                                                            )
                                                        } else {
                                                            PosCatalogCompactRow(
                                                                med = med,
                                                                avail = avail,
                                                                inCart = inCart,
                                                                isNearExpiry = isNearExpiry,
                                                                onOpenMedicine = onOpenMedicine,
                                                                onOpenInventoryForMedicine = onOpenInventoryForMedicine,
                                                                onAdd = {
                                                                    dispatchWithFeedback(
                                                                        SimulationAction.AddToCart("ui_pos_add_${med.id}_${System.nanoTime()}", med.id, 1)
                                                                    )
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                catalogContent(Modifier.weight(1f).fillMaxHeight())
                                VerticalDivider(
                                    modifier = Modifier.fillMaxHeight(),
                                    thickness = PharmaTheme.elevation.hairlineWidth,
                                    color = extended.divider
                                )
                                Box(
                                    modifier = Modifier
                                        .width(cartDockWidth)
                                        .fillMaxHeight()
                                        .background(extended.subtleSurface.copy(alpha = 0.45f))
                                        .padding(12.dp)
                                ) {
                                    PosCartCheckoutPanel(
                                        state = state,
                                        onDispatch = dispatchWithFeedback,
                                        modifier = Modifier.fillMaxSize(),
                                        onAssignInvoiceCustomer = onAssignInvoiceCustomer,
                                        onOpenMedicine = onOpenMedicine,
                                        onOpenInventoryForMedicine = onOpenInventoryForMedicine,
                                        onOpenPrescriptions = onOpenPrescriptions,
                                        onOpenShifts = onOpenShifts,
                                        draft = activePaymentDraft,
                                        onDraftChange = updatePaymentDraft,
                                        onResetDraft = resetPaymentDraft,
                                        saleAttemptEventIdOverride = saleAttemptEventId,
                                        showClearConfirmOverride = showClearConfirm,
                                        onShowClearConfirmChange = { showClearConfirm = it }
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
                                            val distinctCount = state.activeCart.size
                                            val totalUnits = cartTotals.itemCount
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                    itemVerticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("السلة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                    PharmaCountPill(
                                                        text = "الأصناف: $distinctCount",
                                                        selected = distinctCount > 0,
                                                        modifier = Modifier.testTag("pos_mobile_distinct_count")
                                                    )
                                                    PharmaCountPill(
                                                        text = "$totalUnits عبوة",
                                                        selected = totalUnits > 0,
                                                        tone = BusinessStatusTone.INFO,
                                                        modifier = Modifier.testTag("pos_mobile_total_units")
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
                                                Icon(
                                                    imageVector = Icons.Outlined.ShoppingCart,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = if (cartTotals.itemCount > 0) "مراجعة السلة والدفع" else "عرض السلة",
                                                    fontWeight = FontWeight.Bold
                                                )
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
                        onOpenMedicine = onOpenMedicine,
                        onOpenPosSell = { selectedTabName = PosTab.SELL.name }
                    )
                }
            }
        }
    }

    if (showMobileCartSheet) {
        PharmaModalBottomSheet(
            onDismissRequest = { showMobileCartSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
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
                    onOpenInventoryForMedicine = onOpenInventoryForMedicine,
                    onOpenPrescriptions = {
                        showMobileCartSheet = false
                        onOpenPrescriptions()
                    },
                    onOpenShifts = {
                        showMobileCartSheet = false
                        onOpenShifts()
                    },
                    draft = activePaymentDraft,
                    onDraftChange = updatePaymentDraft,
                    onResetDraft = resetPaymentDraft,
                    saleAttemptEventIdOverride = saleAttemptEventId,
                    showClearConfirmOverride = showClearConfirm,
                    onShowClearConfirmChange = { showClearConfirm = it }
                )
            }
        }
    }

    val issuedInvoice = remember(state.invoices, issuedInvoiceId) {
        issuedInvoiceId?.let { id -> state.invoices.firstOrNull { it.id == id } }
    }
    if (issuedInvoice != null) {
        PharmaModalBottomSheet(
            onDismissRequest = { issuedInvoiceId = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "${line.medicineName} × ${line.quantity}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = SimulationCalculators.formatIqd(line.lineSubtotalIqd),
                                    style = PharmaNumericStyles.tableAmount,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("pos_receipt_line_total_${line.medicineId}")
                                )
                            }
                            Text(
                                text = "سعر الوحدة: ${SimulationCalculators.formatIqd(line.unitPriceIqd)}",
                                style = PharmaNumericStyles.tableCell,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.testTag("pos_receipt_unit_price_${line.medicineId}")
                            )
                            if (line.batchPicks.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    line.batchPicks.forEach { pick ->
                                        BusinessStatusChip(
                                            label = "دفعة ${pick.batchNumber} (×${pick.quantity})",
                                            tone = BusinessStatusTone.NEUTRAL,
                                            modifier = Modifier.testTag("pos_receipt_batch_${pick.batchId}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = extended.divider)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("المجموع الفرعي", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        Text(
                            text = SimulationCalculators.formatIqd(issuedInvoice.subtotalIqd),
                            style = PharmaNumericStyles.tableAmount,
                            modifier = Modifier.testTag("pos_receipt_subtotal")
                        )
                    }
                    if (issuedInvoice.discountIqd > 0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("الخصم (${issuedInvoice.discountPercent}%)", style = MaterialTheme.typography.bodySmall, color = extended.warning)
                            Text(
                                text = "-${SimulationCalculators.formatIqd(issuedInvoice.discountIqd)}",
                                style = PharmaNumericStyles.tableCell,
                                color = extended.warning,
                                modifier = Modifier.testTag("pos_receipt_discount")
                            )
                        }
                    }
                    HorizontalDivider(color = extended.divider)
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = scheme.primaryContainer.copy(alpha = 0.42f),
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, scheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "الإجمالي النهائي (${issuedInvoice.paymentMode.labelAr})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = SimulationCalculators.formatIqd(issuedInvoice.netTotalIqd),
                                style = PharmaNumericStyles.kpiHero,
                                color = scheme.primary,
                                modifier = Modifier.testTag("pos_receipt_net_total")
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BusinessStatusChip(
                            "نقد: ${SimulationCalculators.formatIqd(issuedInvoice.paymentAllocation.cashIqd)}",
                            if (issuedInvoice.paymentAllocation.cashIqd > 0) BusinessStatusTone.SUCCESS else BusinessStatusTone.NEUTRAL
                        )
                        BusinessStatusChip(
                            "بطاقة: ${SimulationCalculators.formatIqd(issuedInvoice.paymentAllocation.cardIqd)}",
                            if (issuedInvoice.paymentAllocation.cardIqd > 0) BusinessStatusTone.INFO else BusinessStatusTone.NEUTRAL
                        )
                        BusinessStatusChip(
                            "ذمم: ${SimulationCalculators.formatIqd(issuedInvoice.paymentAllocation.creditIqd)}",
                            if (issuedInvoice.paymentAllocation.creditIqd > 0) BusinessStatusTone.WARNING else BusinessStatusTone.NEUTRAL
                        )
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
                            tone = BusinessStatusTone.SUCCESS,
                            modifier = Modifier.testTag("pos_receipt_rx_banner")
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
