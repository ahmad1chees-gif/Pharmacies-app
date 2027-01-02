package com.example.ui.modules.pos

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimPrescriptionStatus
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyState
import com.example.ui.components.PharmaCountPill
import com.example.ui.components.PharmaInlineBanner

/**
 * Hoisted payment draft state for POS checkout (Phase 2 — P1-3 Part A).
 * Kept in [PosWorkspaceScreen] via `rememberSaveable` so draft inputs survive
 * bottom-sheet close/reopen, responsive `isWide` flips, sidebar toggles,
 * module roundtrips, and rejected sales.
 */
data class PosPaymentDraft(
    val paymentModeName: String = SimPaymentMode.CASH.name,
    val splitCashText: String = "",
    val splitCardText: String = "",
    val splitCreditText: String = "0",
    val lastSplitNetTotal: Int = 0,
    val creditCustomerName: String = "",
    val cashReceivedDraft: String = "",
    val cartCheckoutStepName: String = "CART"
)

/**
 * Persistent cart, discount, tender selection (CASH/CARD/SPLIT/CREDIT), and checkout panel
 * shared between Expanded split POS view and Compact/Medium bottom sheet.
 * All discount and payment options use FlowRow so cashiers see every option without horizontal scrolling.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosCartCheckoutPanel(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    modifier: Modifier = Modifier,
    onAssignInvoiceCustomer: (String, String) -> Unit = { _, _ -> },
    onOpenMedicine: (String) -> Unit = {},
    onOpenInventoryForMedicine: (String) -> Unit = {},
    onOpenPrescriptions: () -> Unit = {},
    onOpenShifts: () -> Unit = {},
    draft: PosPaymentDraft? = null,
    onDraftChange: ((PosPaymentDraft) -> Unit)? = null,
    onResetDraft: (() -> Unit)? = null,
    saleAttemptEventIdOverride: String? = null,
    showClearConfirmOverride: Boolean? = null,
    onShowClearConfirmChange: ((Boolean) -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val reducedMotion = PharmaTheme.reducedMotion

    val cartTotals = remember(state.activeCart, state.medicines, state.cartDiscountPercent) {
        SimulationSelectors.cartTotals(state)
    }

    // Subtle pulse on the cart counter pill when items are added or changed
    val badgeScale = remember { Animatable(1f) }
    LaunchedEffect(cartTotals.itemCount, reducedMotion) {
        if (reducedMotion || cartTotals.itemCount == 0) {
            badgeScale.snapTo(1f)
        } else {
            badgeScale.snapTo(1.18f)
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = PharmaMotion.SPRING_STIFFNESS_MED_LOW
                )
            )
        }
    }

    var localPaymentModeName by rememberSaveable { mutableStateOf(SimPaymentMode.CASH.name) }
    var localSplitCashText by rememberSaveable { mutableStateOf("") }
    var localSplitCardText by rememberSaveable { mutableStateOf("") }
    var localSplitCreditText by rememberSaveable { mutableStateOf("0") }
    var localLastSplitNetTotal by rememberSaveable { mutableIntStateOf(0) }
    var localCreditCustomerName by rememberSaveable { mutableStateOf("") }
    var localCashReceivedDraft by rememberSaveable { mutableStateOf("") }
    var localCartCheckoutStepName by rememberSaveable { mutableStateOf("CART") }
    var localShowClearConfirm by rememberSaveable { mutableStateOf(false) }

    val isDraftHoisted = draft != null && onDraftChange != null
    val activeDraft = draft ?: PosPaymentDraft(
        paymentModeName = localPaymentModeName,
        splitCashText = localSplitCashText,
        splitCardText = localSplitCardText,
        splitCreditText = localSplitCreditText,
        lastSplitNetTotal = localLastSplitNetTotal,
        creditCustomerName = localCreditCustomerName,
        cashReceivedDraft = localCashReceivedDraft,
        cartCheckoutStepName = localCartCheckoutStepName
    )
    val updateDraft: (PosPaymentDraft) -> Unit = { next ->
        if (isDraftHoisted) {
            onDraftChange.invoke(next)
        } else {
            localPaymentModeName = next.paymentModeName
            localSplitCashText = next.splitCashText
            localSplitCardText = next.splitCardText
            localSplitCreditText = next.splitCreditText
            localLastSplitNetTotal = next.lastSplitNetTotal
            localCreditCustomerName = next.creditCustomerName
            localCashReceivedDraft = next.cashReceivedDraft
            localCartCheckoutStepName = next.cartCheckoutStepName
        }
    }
    val resetActiveDraft: () -> Unit = {
        if (onResetDraft != null) {
            onResetDraft()
        } else {
            updateDraft(PosPaymentDraft())
        }
    }

    val paymentModeName = activeDraft.paymentModeName
    val splitCashText = activeDraft.splitCashText
    val splitCardText = activeDraft.splitCardText
    val splitCreditText = activeDraft.splitCreditText
    val lastSplitNetTotal = activeDraft.lastSplitNetTotal
    val creditCustomerName = activeDraft.creditCustomerName
    val cashReceivedDraft = activeDraft.cashReceivedDraft
    val checkoutStep = if (activeDraft.cartCheckoutStepName == "CHECKOUT" && state.activeCart.isNotEmpty()) {
        "CHECKOUT"
    } else {
        "CART"
    }
    val showClearConfirm = showClearConfirmOverride ?: localShowClearConfirm
    val setShowClearConfirm: (Boolean) -> Unit = { visible ->
        if (onShowClearConfirmChange != null) {
            onShowClearConfirmChange(visible)
        } else {
            localShowClearConfirm = visible
        }
    }

    val paymentMode = SimPaymentMode.entries.firstOrNull { it.name == paymentModeName } ?: SimPaymentMode.CASH

    val splitCash = splitCashText.toIntOrNull() ?: 0
    val splitCard = splitCardText.toIntOrNull() ?: 0
    val splitCredit = splitCreditText.toIntOrNull() ?: 0
    val splitSum = splitCash + splitCard + splitCredit
    val splitDiff = cartTotals.netTotalIqd - splitSum
    val splitValid = paymentMode != SimPaymentMode.SPLIT || (splitDiff == 0 && cartTotals.netTotalIqd > 0)

    // Standalone fallback split sync (when hoisted into PosWorkspaceScreen, PosWorkspaceScreen owns syncing).
    LaunchedEffect(isDraftHoisted, paymentMode, cartTotals.netTotalIqd) {
        if (isDraftHoisted || paymentMode != SimPaymentMode.SPLIT) return@LaunchedEffect
        val newTotal = cartTotals.netTotalIqd
        if (newTotal <= 0) {
            updateDraft(
                activeDraft.copy(
                    splitCashText = "0",
                    splitCardText = "0",
                    splitCreditText = "0",
                    lastSplitNetTotal = 0
                )
            )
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
                    updateDraft(
                        activeDraft.copy(
                            splitCashText = prevCash.toString(),
                            splitCardText = nextCard.toString(),
                            splitCreditText = prevCredit.toString(),
                            lastSplitNetTotal = newTotal
                        )
                    )
                } else {
                    val half = newTotal / 2
                    updateDraft(
                        activeDraft.copy(
                            splitCashText = half.toString(),
                            splitCardText = (newTotal - half).toString(),
                            splitCreditText = "0",
                            lastSplitNetTotal = newTotal
                        )
                    )
                }
            } else {
                updateDraft(activeDraft.copy(lastSplitNetTotal = newTotal))
            }
        }
    }

    val missingMedicineIds = remember(state.activeCart, state.medicines) {
        val medIds = state.medicines.mapTo(mutableSetOf()) { it.id }
        state.activeCart.mapNotNull { line -> line.medicineId.takeIf { it !in medIds } }
    }
    val hasMissingCartItem = missingMedicineIds.isNotEmpty()
    val linkedRx = remember(state.prescriptions, state.linkedPrescriptionId) {
        state.linkedPrescriptionId?.let { id ->
            state.prescriptions.firstOrNull {
                it.id == id && it.status == SimPrescriptionStatus.APPROVED
            }
        }
    }
    val unlinkedRxMeds = remember(state.activeCart, state.medicines, linkedRx) {
        val coveredIds = linkedRx?.lines?.mapTo(mutableSetOf()) { it.medicineId }.orEmpty()
        state.activeCart.mapNotNull { line ->
            state.medicines.firstOrNull { it.id == line.medicineId && it.requiresPrescription && it.id !in coveredIds }
        }
    }
    val hasUnlinkedRxItem = unlinkedRxMeds.isNotEmpty()
    val cartAttemptKey = remember(state.activeCart, state.linkedPrescriptionId, state.activeShiftId) {
        "${state.activeShiftId}|${state.linkedPrescriptionId}|${state.activeCart.joinToString(",") { "${it.medicineId}:${it.quantity}" }}"
    }
    val localSaleAttemptEventId = rememberSaveable(cartAttemptKey) {
        "ui_pos_sale_${System.nanoTime()}"
    }
    val saleAttemptEventId = saleAttemptEventIdOverride?.takeIf { it.isNotBlank() } ?: localSaleAttemptEventId
    val requiresCustomerContext = paymentMode == SimPaymentMode.CREDIT ||
        (paymentMode == SimPaymentMode.SPLIT && splitCredit > 0)
    val trimmedCustomerName = creditCustomerName.trim()
    val customerContextValid = !requiresCustomerContext || trimmedCustomerName.isNotEmpty()
    val canCompleteSale = state.activeCart.isNotEmpty() &&
        !hasMissingCartItem &&
        !hasUnlinkedRxItem &&
        splitValid &&
        customerContextValid &&
        state.activeShiftId != null

    val ctaInteraction = remember { MutableInteractionSource() }
    val ctaPressed by ctaInteraction.collectIsPressedAsState()
    val ctaScale by animateFloatAsState(
        targetValue = if (ctaPressed && canCompleteSale && !reducedMotion) PharmaMotion.PRESS_SCALE else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else PharmaMotion.PRESS_MS),
        label = "pos_cta_press_scale"
    )

    Surface(
        modifier = modifier.testTag("pos_cart_panel"),
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        tonalElevation = PharmaTheme.elevation.focal,
        shadowElevation = PharmaTheme.elevation.focal
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle emerald top accent strip framing the checkout terminal dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(scheme.primary)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .then(
                        if (reducedMotion) Modifier
                        else Modifier.animateContentSize(tween(PharmaMotion.STANDARD_MS))
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Header
                val distinctMedicinesCount = state.activeCart.size
                val totalUnitsCount = cartTotals.itemCount
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(PharmaTheme.shapes.small)
                                    .background(scheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ShoppingCart,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                "سلة المبيعات",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PharmaCountPill(
                                text = "الأصناف: $distinctMedicinesCount",
                                selected = distinctMedicinesCount > 0,
                                modifier = Modifier.testTag("pos_cart_distinct_count")
                            )
                            PharmaCountPill(
                                text = "الكمية الإجمالية: $totalUnitsCount عبوة",
                                selected = totalUnitsCount > 0,
                                tone = BusinessStatusTone.INFO,
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = badgeScale.value
                                        scaleY = badgeScale.value
                                    }
                                    .testTag("pos_cart_total_units")
                            )
                        }
                    }
                    if (state.activeCart.isNotEmpty()) {
                        TextButton(
                            onClick = { setShowClearConfirm(true) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("تفريغ السلة", color = extended.critical)
                        }
                    }
                }
                HorizontalDivider(color = extended.divider)

                if (state.activeCart.isNotEmpty()) {
                    PosCheckoutStepBar(
                        activeStep = checkoutStep,
                        cartEnabled = state.activeCart.isNotEmpty(),
                        onSelectStep = { nextStep ->
                            if (nextStep != checkoutStep) {
                                updateDraft(activeDraft.copy(cartCheckoutStepName = nextStep))
                            }
                        }
                    )
                }

                if (linkedRx != null) {
                    PharmaInlineBanner(
                        message = "مرتبطة بالوصفة ${linkedRx.rxNumber} — ستتحول إلى مصروفة عند إتمام البيع",
                        tone = BusinessStatusTone.SUCCESS,
                        modifier = Modifier.testTag("pos_linked_rx_banner")
                    )
                }
                if (hasUnlinkedRxItem) {
                    val rxNames = unlinkedRxMeds.joinToString("، ") { it.tradeName }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PharmaInlineBanner(
                            message = "يتطلب وصفة طبية معتمدة: $rxNames. يرجى ربط وصفة معتمدة من وحدة الوصفات قبل إتمام البيع.",
                            tone = BusinessStatusTone.CRITICAL,
                            modifier = Modifier.testTag("pos_rx_required_banner")
                        )
                        OutlinedButton(
                            onClick = onOpenPrescriptions,
                            shape = PharmaTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("pos_open_prescriptions_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("الانتقال إلى الوصفات", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (state.activeCart.isNotEmpty() && state.activeShiftId == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PharmaInlineBanner(
                            message = "لا توجد وردية مفتوحة حالياً. يمكنك تجهيز السلة ومسودة الدفع ثم فتح وردية لإتمام البيع.",
                            tone = BusinessStatusTone.WARNING,
                            modifier = Modifier.testTag("pos_shift_required_banner")
                        )
                        OutlinedButton(
                            onClick = onOpenShifts,
                            shape = PharmaTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("pos_open_shifts_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("الانتقال إلى الورديات", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (state.activeCart.isEmpty()) {
                    EmptyState(
                        title = "السلة فارغة",
                        message = "أضف أدوية من القائمة لبدء عملية بيع تجريبية.",
                        icon = Icons.Outlined.ShoppingCart,
                        modifier = Modifier.padding(vertical = 22.dp)
                    )
                } else if (checkoutStep == "CART") {
                    // STEP 1 — CART: Full item review, quantity controls, discount selector, totals, proceed CTA
                    state.activeCart.forEach { line ->
                        val med = state.medicines.firstOrNull { it.id == line.medicineId }
                        if (med == null) {
                            Surface(
                                shape = PharmaTheme.shapes.small,
                                color = extended.criticalContainer.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    PharmaTheme.elevation.hairlineWidth,
                                    extended.critical.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pos_cart_missing_line_${line.medicineId}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = extended.critical,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "صنف مفقود غير متاح (${line.medicineId})",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = extended.onCriticalContainer
                                        )
                                        Text(
                                            text = "الكمية المسجلة: ${line.quantity} • أزل هذا الصنف قبل إتمام البيع.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.onCriticalContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onDispatch(
                                                SimulationAction.RemoveFromCart(
                                                    eventId = "ui_pos_rm_missing_${line.medicineId}_${System.nanoTime()}",
                                                    medicineId = line.medicineId
                                                )
                                            )
                                        },
                                        modifier = Modifier.testTag("pos_cart_rm_missing_${line.medicineId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "إزالة الصنف المفقود من السلة",
                                            tint = extended.critical,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            return@forEach
                        }
                        val sellable = SimulationSelectors.sellableStockFor(state, med.id)
                        val packName = med.unitSpec.packName
                        val unitPriceText = SimulationCalculators.formatIqd(med.salePriceIqd)
                        val lineTotalText = SimulationCalculators.formatIqd(med.salePriceIqd * line.quantity)
                        Surface(
                            shape = PharmaTheme.shapes.small,
                            color = extended.subtleSurface.copy(alpha = 0.50f),
                            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pos_cart_line_${med.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .fillMaxHeight()
                                        .background(scheme.primary.copy(alpha = 0.72f))
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    // Row 1: Trade name + pack info & available stock
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = med.tradeName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "$packName • متاح $sellable",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                sellable == 0 -> extended.critical
                                                sellable <= med.reorderLevelPacks -> extended.warning
                                                else -> scheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                    }

                                    // Row 2: Explicit unit price × qty = independent line total (wraps cleanly on narrow phones)
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        itemVerticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(end = 6.dp)
                                        ) {
                                            Text(
                                                text = "سعر الوحدة: $unitPriceText / $packName",
                                                style = PharmaNumericStyles.tableCell,
                                                color = scheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("pos_cart_unit_price_${med.id}")
                                            )
                                            Text(
                                                text = "× ${line.quantity}",
                                                style = PharmaNumericStyles.tableCell,
                                                fontWeight = FontWeight.Bold,
                                                color = scheme.onSurface,
                                                modifier = Modifier.testTag("pos_cart_qty_${med.id}")
                                            )
                                        }
                                        Text(
                                            text = "الإجمالي: $lineTotalText",
                                            style = PharmaNumericStyles.tableAmount,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.primary,
                                            modifier = Modifier.testTag("pos_cart_line_total_${med.id}")
                                        )
                                    }

                                    // Row 3: Quantity stepper & item actions on dedicated non-crowded row (all targets >= 48dp)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        CartStepperGroup(
                                            medId = med.id,
                                            quantity = line.quantity,
                                            reducedMotion = reducedMotion,
                                            onDec = {
                                                onDispatch(SimulationAction.UpdateCartQuantity("ui_pos_dec_${med.id}_${System.nanoTime()}", med.id, line.quantity - 1))
                                            },
                                            onInc = {
                                                onDispatch(SimulationAction.UpdateCartQuantity("ui_pos_inc_${med.id}_${System.nanoTime()}", med.id, line.quantity + 1))
                                            }
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        IconButton(
                                            onClick = { onOpenMedicine(med.id) },
                                            modifier = Modifier.testTag("pos_cart_med_${med.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Medication,
                                                contentDescription = "تفاصيل الدواء",
                                                tint = scheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onOpenInventoryForMedicine(med.id) },
                                            modifier = Modifier.testTag("pos_cart_inv_${med.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Inventory2,
                                                contentDescription = "دفعات المخزون",
                                                tint = scheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onDispatch(SimulationAction.RemoveFromCart("ui_pos_rm_${med.id}_${System.nanoTime()}", med.id))
                                            },
                                            modifier = Modifier.testTag("pos_cart_rm_${med.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "حذف من السلة",
                                                tint = extended.critical,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Discount selector — quiet framed container keeps all 5 percentages visible without competing with net total
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = extended.subtleSurface.copy(alpha = 0.45f),
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocalOffer,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "الخصم التجريبي (%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 5, 10, 15, 20).forEach { pct ->
                                    val selected = state.cartDiscountPercent == pct
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onDispatch(SimulationAction.SetCartDiscount("ui_pos_disc_${pct}_${System.nanoTime()}", pct))
                                        },
                                        label = {
                                            Text(
                                                "$pct%",
                                                style = PharmaNumericStyles.badge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = scheme.primaryContainer,
                                            selectedLabelColor = scheme.primary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = extended.divider,
                                            selectedBorderColor = scheme.primary.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Totals summary box
                    PosCartSummaryTotalBox(
                        subtotalIqd = cartTotals.subtotalIqd,
                        discountPercent = state.cartDiscountPercent,
                        discountIqd = cartTotals.discountIqd,
                        netTotalIqd = cartTotals.netTotalIqd,
                        distinctItemsCount = state.activeCart.size,
                        totalUnitsCount = cartTotals.itemCount
                    )

                    Spacer(Modifier.size(2.dp))
                    Button(
                        onClick = {
                            updateDraft(activeDraft.copy(cartCheckoutStepName = "CHECKOUT"))
                        },
                        enabled = state.activeCart.isNotEmpty(),
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("pos_proceed_to_checkout_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "متابعة إلى الدفع (${SimulationCalculators.formatIqd(cartTotals.netTotalIqd)})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    // STEP 2 — CHECKOUT: Compact summary only (no duplicated cart lines) + tender-specific controls
                    OutlinedButton(
                        onClick = {
                            updateDraft(activeDraft.copy(cartCheckoutStepName = "CART"))
                        },
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pos_back_to_cart_button")
                    ) {
                        Text("العودة إلى السلة", fontWeight = FontWeight.SemiBold)
                    }

                    PosCheckoutSummaryStrip(
                        distinctItemsCount = state.activeCart.size,
                        totalUnitsCount = cartTotals.itemCount,
                        subtotalIqd = cartTotals.subtotalIqd,
                        discountPercent = state.cartDiscountPercent,
                        discountIqd = cartTotals.discountIqd,
                        netTotalIqd = cartTotals.netTotalIqd
                    )

                    // Payment mode selector — FlowRow keeps all 4 tender modes visible at once with semantic icons
                    HorizontalDivider(color = extended.divider)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Payments,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("طريقة الدفع (توضيحية)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SimPaymentMode.entries.forEach { mode ->
                            val selected = paymentMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (mode == SimPaymentMode.SPLIT &&
                                        activeDraft.splitCashText.isEmpty() &&
                                        activeDraft.splitCardText.isEmpty()
                                    ) {
                                        val half = cartTotals.netTotalIqd / 2
                                        updateDraft(
                                            activeDraft.copy(
                                                paymentModeName = mode.name,
                                                splitCashText = half.toString(),
                                                splitCardText = (cartTotals.netTotalIqd - half).toString(),
                                                splitCreditText = "0",
                                                lastSplitNetTotal = cartTotals.netTotalIqd
                                            )
                                        )
                                    } else {
                                        updateDraft(activeDraft.copy(paymentModeName = mode.name))
                                    }
                                },
                                leadingIcon = {
                                    val modeIcon = when (mode) {
                                        SimPaymentMode.CASH -> Icons.Outlined.Payments
                                        SimPaymentMode.CARD -> Icons.Outlined.CreditCard
                                        SimPaymentMode.SPLIT -> Icons.Outlined.CallSplit
                                        SimPaymentMode.CREDIT -> Icons.Outlined.AccountBalanceWallet
                                    }
                                    Icon(
                                        imageVector = modeIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        mode.labelAr,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = extended.successContainer,
                                    selectedLabelColor = scheme.primary,
                                    selectedLeadingIconColor = scheme.primary,
                                    containerColor = extended.cardSurface,
                                    labelColor = scheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = extended.divider,
                                    selectedBorderColor = scheme.primary.copy(alpha = 0.65f),
                                    selectedBorderWidth = 1.5.dp
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pos_pay_${mode.name}")
                            )
                        }
                    }

                    when (paymentMode) {
                        SimPaymentMode.CASH -> {
                            PosCashTenderPreviewCard(
                                netTotalIqd = cartTotals.netTotalIqd,
                                cashReceivedDraft = cashReceivedDraft,
                                onCashReceivedChange = { next ->
                                    updateDraft(activeDraft.copy(cashReceivedDraft = next))
                                }
                            )
                        }
                        SimPaymentMode.CARD -> {
                            PharmaInlineBanner(
                                message = "سيتم تسجيل كامل المبلغ (${SimulationCalculators.formatIqd(cartTotals.netTotalIqd)}) كدفع بالبطاقة في وضع المحاكاة دون معالجة بنكية حقيقية.",
                                tone = BusinessStatusTone.INFO,
                                modifier = Modifier.testTag("pos_card_info_banner")
                            )
                        }
                        SimPaymentMode.CREDIT -> {
                            PharmaInlineBanner(
                                message = "سيتم تسجيل كامل المبلغ (${SimulationCalculators.formatIqd(cartTotals.netTotalIqd)}) كبيع آجل (ذمم). أدخل مرجع العميل لإتمام العملية.",
                                tone = BusinessStatusTone.WARNING,
                                modifier = Modifier.testTag("pos_credit_info_banner")
                            )
                        }
                        SimPaymentMode.SPLIT -> Unit
                    }

                    AnimatedVisibility(
                        visible = paymentMode == SimPaymentMode.SPLIT,
                        enter = fadeIn(tween(if (reducedMotion) 0 else PharmaMotion.FAST_MS)),
                        exit = fadeOut(tween(if (reducedMotion) 0 else PharmaMotion.PRESS_MS))
                    ) {
                        Surface(
                            shape = PharmaTheme.shapes.medium,
                            color = extended.subtleSurface.copy(alpha = 0.50f),
                            border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                            // Live visual proportion bar for Cash / Card / Credit
                            if (cartTotals.netTotalIqd > 0) {
                                PosSplitAllocationBar(
                                    netTotalIqd = cartTotals.netTotalIqd,
                                    cashIqd = splitCash,
                                    cardIqd = splitCard,
                                    creditIqd = splitCredit
                                )
                            }
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                if (maxWidth < 520.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = splitCashText,
                                            onValueChange = { updateDraft(activeDraft.copy(splitCashText = it.filter(Char::isDigit))) },
                                            label = { Text("نقدي (IQD)") },
                                            supportingText = { Text(SimulationCalculators.formatIqd(splitCash), style = PharmaNumericStyles.badge) },
                                            singleLine = true,
                                            textStyle = PharmaNumericStyles.tableAmount,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.fillMaxWidth().testTag("pos_split_cash_input")
                                        )
                                        OutlinedTextField(
                                            value = splitCardText,
                                            onValueChange = { updateDraft(activeDraft.copy(splitCardText = it.filter(Char::isDigit))) },
                                            label = { Text("بطاقة (IQD)") },
                                            supportingText = { Text(SimulationCalculators.formatIqd(splitCard), style = PharmaNumericStyles.badge) },
                                            singleLine = true,
                                            textStyle = PharmaNumericStyles.tableAmount,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.fillMaxWidth().testTag("pos_split_card_input")
                                        )
                                        OutlinedTextField(
                                            value = splitCreditText,
                                            onValueChange = { updateDraft(activeDraft.copy(splitCreditText = it.filter(Char::isDigit))) },
                                            label = { Text("ذمم (IQD)") },
                                            supportingText = { Text(SimulationCalculators.formatIqd(splitCredit), style = PharmaNumericStyles.badge) },
                                            singleLine = true,
                                            textStyle = PharmaNumericStyles.tableAmount,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.fillMaxWidth().testTag("pos_split_credit_input")
                                        )
                                    }
                                } else {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = splitCashText,
                                            onValueChange = { updateDraft(activeDraft.copy(splitCashText = it.filter(Char::isDigit))) },
                                            label = { Text("نقدي") },
                                            supportingText = { Text(SimulationCalculators.formatIqd(splitCash), style = PharmaNumericStyles.badge, maxLines = 1) },
                                            singleLine = true,
                                            textStyle = PharmaNumericStyles.tableAmount,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f).testTag("pos_split_cash_input")
                                        )
                                        OutlinedTextField(
                                            value = splitCardText,
                                            onValueChange = { updateDraft(activeDraft.copy(splitCardText = it.filter(Char::isDigit))) },
                                            label = { Text("بطاقة") },
                                            supportingText = { Text(SimulationCalculators.formatIqd(splitCard), style = PharmaNumericStyles.badge, maxLines = 1) },
                                            singleLine = true,
                                            textStyle = PharmaNumericStyles.tableAmount,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f).testTag("pos_split_card_input")
                                        )
                                        OutlinedTextField(
                                            value = splitCreditText,
                                            onValueChange = { updateDraft(activeDraft.copy(splitCreditText = it.filter(Char::isDigit))) },
                                            label = { Text("ذمم") },
                                            supportingText = { Text(SimulationCalculators.formatIqd(splitCredit), style = PharmaNumericStyles.badge, maxLines = 1) },
                                            singleLine = true,
                                            textStyle = PharmaNumericStyles.tableAmount,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f).testTag("pos_split_credit_input")
                                        )
                                    }
                                }
                            }
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                if (maxWidth < 380.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BusinessStatusChip(
                                            label = "المجموع: ${SimulationCalculators.formatIqd(splitSum)}",
                                            tone = if (splitValid) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val safeCash = splitCash.coerceIn(0, cartTotals.netTotalIqd)
                                                val safeCredit = splitCredit.coerceIn(0, cartTotals.netTotalIqd - safeCash)
                                                val safeCard = (cartTotals.netTotalIqd - safeCash - safeCredit).coerceAtLeast(0)
                                                updateDraft(
                                                    activeDraft.copy(
                                                        splitCashText = safeCash.toString(),
                                                        splitCreditText = safeCredit.toString(),
                                                        splitCardText = safeCard.toString(),
                                                        lastSplitNetTotal = cartTotals.netTotalIqd
                                                    )
                                                )
                                            },
                                            shape = PharmaTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pos_split_autobalance_button")
                                        ) { Text("توازن تلقائي") }
                                    }
                                } else {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        BusinessStatusChip(
                                            label = "المجموع: ${SimulationCalculators.formatIqd(splitSum)}",
                                            tone = if (splitValid) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val safeCash = splitCash.coerceIn(0, cartTotals.netTotalIqd)
                                                val safeCredit = splitCredit.coerceIn(0, cartTotals.netTotalIqd - safeCash)
                                                val safeCard = (cartTotals.netTotalIqd - safeCash - safeCredit).coerceAtLeast(0)
                                                updateDraft(
                                                    activeDraft.copy(
                                                        splitCashText = safeCash.toString(),
                                                        splitCreditText = safeCredit.toString(),
                                                        splitCardText = safeCard.toString(),
                                                        lastSplitNetTotal = cartTotals.netTotalIqd
                                                    )
                                                )
                                            },
                                            shape = PharmaTheme.shapes.small,
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("pos_split_autobalance_button")
                                        ) { Text("توازن تلقائي") }
                                    }
                                }
                            }
                            if (cartTotals.netTotalIqd > 0) {
                                val diffMessage = when {
                                    splitDiff > 0 -> "المتبقي للتوزيع: ${SimulationCalculators.formatIqd(splitDiff)} — يجب موازنة الإجمالي قبل البيع."
                                    splitDiff < 0 -> "مبلغ زائد عن الصافي: ${SimulationCalculators.formatIqd(-splitDiff)} — عدّل القيم أو اضغط توازن تلقائي."
                                    else -> "التوزيع متوازن ومطابق لصافي الفاتورة."
                                }
                                val diffTone = when {
                                    splitDiff > 0 -> BusinessStatusTone.WARNING
                                    splitDiff < 0 -> BusinessStatusTone.CRITICAL
                                    else -> BusinessStatusTone.SUCCESS
                                }
                                PharmaInlineBanner(
                                    message = diffMessage,
                                    tone = diffTone,
                                    modifier = Modifier.testTag("pos_split_diff_banner")
                                )
                            }
                            }
                        }
                    }

                    if (requiresCustomerContext) {
                        val activeCustomers = remember(state.customers) {
                            state.customers.filter { it.isActive }
                        }
                        Surface(
                            shape = PharmaTheme.shapes.medium,
                            color = if (trimmedCustomerName.isEmpty()) {
                                extended.warningContainer.copy(alpha = 0.25f)
                            } else {
                                extended.subtleSurface.copy(alpha = 0.50f)
                            },
                            border = BorderStroke(
                                PharmaTheme.elevation.hairlineWidth,
                                if (trimmedCustomerName.isEmpty()) extended.warning.copy(alpha = 0.45f) else extended.divider
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (activeCustomers.isNotEmpty()) {
                                    Text(
                                        text = "اختر عميلاً مسجلاً أو أدخل اسماً جديداً:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        activeCustomers.forEach { customer ->
                                            val isSelected = trimmedCustomerName.equals(customer.fullName, ignoreCase = true)
                                            val bal = SimulationSelectors.customerOutstandingIqd(state, customer.id)
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    updateDraft(activeDraft.copy(creditCustomerName = customer.fullName))
                                                },
                                                label = {
                                                    Text(
                                                        text = if (bal > 0) "${customer.fullName} (${SimulationCalculators.formatIqd(bal)})" else customer.fullName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = scheme.primaryContainer,
                                                    selectedLabelColor = scheme.primary
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("pos_credit_customer_chip_${customer.id}")
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = creditCustomerName,
                                    onValueChange = { updateDraft(activeDraft.copy(creditCustomerName = it)) },
                                    label = { Text("اسم العميل أو مرجع الذمة (مطلوب)") },
                                    placeholder = { Text("مثال: صيدلية الشفاء / حساب ذمم 1") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = null,
                                            tint = scheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    supportingText = {
                                        Text(
                                            if (trimmedCustomerName.isEmpty()) {
                                                "مطلوب لربط البيع الآجل بحساب عميل مستقل داخل دفتر الذمم."
                                            } else {
                                                val matched = activeCustomers.firstOrNull { it.fullName.equals(trimmedCustomerName, ignoreCase = true) }
                                                if (matched != null) {
                                                    "مربوط بالحساب: ${matched.code} • ${matched.fullName}"
                                                } else {
                                                    "سيتم إنشاء حساب عميل جديد وربط الفاتورة به تلقائياً."
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    isError = trimmedCustomerName.isEmpty(),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pos_credit_customer_input")
                                )
                                if (trimmedCustomerName.isEmpty()) {
                                    PharmaInlineBanner(
                                        message = "يرجى اختيار عميل أو إدخال اسم العميل قبل إتمام البيع الآجل.",
                                        tone = BusinessStatusTone.WARNING,
                                        modifier = Modifier.testTag("pos_credit_customer_error")
                                    )
                                }
                            }
                        }
                    }

                    if (!canCompleteSale && state.activeCart.isNotEmpty() && state.activeShiftId != null) {
                        val hint = when {
                            hasMissingCartItem -> "لا يمكن إتمام البيع: توجد أصناف مفقودة في السلة يجب إزالتها أولاً."
                            hasUnlinkedRxItem -> "لا يمكن إتمام البيع: توجد أدوية تتطلب وصفة طبية معتمدة من وحدة الوصفات."
                            !splitValid && splitDiff > 0 -> "لا يمكن إتمام البيع: متبقٍ ${SimulationCalculators.formatIqd(splitDiff)} غير موزّع."
                            !splitValid && splitDiff < 0 -> "لا يمكن إتمام البيع: التوزيع يتجاوز الصافي بمقدار ${SimulationCalculators.formatIqd(-splitDiff)}."
                            !customerContextValid -> "لا يمكن إتمام البيع الآجل قبل إدخال اسم العميل أو مرجع الذمة."
                            else -> "تحقق من بيانات الدفع قبل الإتمام."
                        }
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.critical,
                            modifier = Modifier.testTag("pos_checkout_validation_hint")
                        )
                    }

                    Spacer(Modifier.size(2.dp))
                    Button(
                        onClick = {
                            val alloc = if (paymentMode == SimPaymentMode.SPLIT) {
                                SimPaymentAllocation(cashIqd = splitCash, cardIqd = splitCard, creditIqd = splitCredit)
                            } else null
                            val customerRefSnapshot = if (requiresCustomerContext) trimmedCustomerName else ""
                            var resolvedCustomerId: String? = null
                            if (requiresCustomerContext && customerRefSnapshot.isNotEmpty()) {
                                val existing = state.customers.firstOrNull {
                                    it.fullName.equals(customerRefSnapshot, ignoreCase = true)
                                }
                                if (existing != null) {
                                    resolvedCustomerId = existing.id
                                } else {
                                    val createRes = onDispatch(
                                        SimulationAction.AddCustomer(
                                            eventId = "ui_pos_auto_cust_${System.nanoTime()}",
                                            fullName = customerRefSnapshot
                                        )
                                    )
                                    if (createRes is SimActionResult.Accepted) {
                                        resolvedCustomerId = createRes.referenceId
                                    } else {
                                        return@Button
                                    }
                                }
                            }
                            val res = onDispatch(
                                SimulationAction.CompleteSale(
                                    eventId = saleAttemptEventId,
                                    paymentMode = paymentMode,
                                    customAllocation = alloc,
                                    customerId = resolvedCustomerId
                                )
                            )
                            if (res is SimActionResult.Accepted) {
                                if (customerRefSnapshot.isNotEmpty() && res.referenceId != null) {
                                    onAssignInvoiceCustomer(res.referenceId, customerRefSnapshot)
                                }
                                resetActiveDraft()
                            }
                        },
                        enabled = canCompleteSale,
                        interactionSource = ctaInteraction,
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .graphicsLayer {
                                scaleX = ctaScale
                                scaleY = ctaScale
                            }
                            .testTag("pos_complete_sale_button")
                    ) {
                        Icon(
                            imageVector = if (state.activeShiftId == null) Icons.Outlined.Lock else Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.activeShiftId == null) "افتح وردية أولاً لإتمام البيع"
                            else "إتمام البيع التجريبي (${SimulationCalculators.formatIqd(cartTotals.netTotalIqd)})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmationDialog(
            title = "تفريغ سلة المبيعات؟",
            message = "سيتم حذف جميع الأصناف وإعادة الخصم إلى 0%.",
            confirmLabel = "تفريغ",
            isDestructive = true,
            onConfirm = {
                setShowClearConfirm(false)
                val res = onDispatch(SimulationAction.ClearCart("ui_pos_clear_${System.nanoTime()}"))
                if (res is SimActionResult.Accepted) {
                    resetActiveDraft()
                }
            },
            onDismiss = { setShowClearConfirm(false) }
        )
    }
}

@Composable
private fun CartStepperGroup(
    medId: String,
    quantity: Int,
    reducedMotion: Boolean,
    onDec: () -> Unit,
    onInc: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    Surface(
        shape = PharmaTheme.shapes.small,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        tonalElevation = PharmaTheme.elevation.flat
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDec,
                modifier = Modifier.testTag("pos_cart_dec_$medId")
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "إنقاص الكمية", modifier = Modifier.size(18.dp))
            }
            if (!reducedMotion) {
                AnimatedContent(
                    targetState = quantity,
                    transitionSpec = {
                        fadeIn(tween(PharmaMotion.FAST_MS)) togetherWith fadeOut(tween(PharmaMotion.PRESS_MS))
                    },
                    label = "cart_qty_anim"
                ) { qty ->
                    Text(
                        text = qty.toString(),
                        style = PharmaNumericStyles.tableAmount,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            } else {
                Text(
                    text = quantity.toString(),
                    style = PharmaNumericStyles.tableAmount,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            IconButton(
                onClick = onInc,
                modifier = Modifier.testTag("pos_cart_inc_$medId")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "زيادة الكمية", modifier = Modifier.size(18.dp))
            }
        }
    }
}
