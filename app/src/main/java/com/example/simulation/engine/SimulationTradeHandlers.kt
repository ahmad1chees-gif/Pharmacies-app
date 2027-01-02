package com.example.simulation.engine

import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimAlert
import com.example.simulation.model.SimAlertSeverity
import com.example.simulation.model.SimAuditOutcome
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimCartLine
import com.example.simulation.model.SimCollectionPaymentMethod
import com.example.simulation.model.SimCustomer
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimPrescriptionStatus
import com.example.simulation.model.SimReturnLine
import com.example.simulation.model.SimSaleInvoice
import com.example.simulation.model.SimSaleInvoiceStatus
import com.example.simulation.model.SimSaleLine
import com.example.simulation.model.SimSaleReturn
import com.example.simulation.model.SimShift
import com.example.simulation.model.SimShiftStatus
import com.example.simulation.model.SimStockMovement
import com.example.simulation.model.SimStockMovementType
import com.example.simulation.model.SimulationState

/**
 * Pure atomic handlers for POS cart, checkout (FEFO), returns (proportional + quarantine),
 * finance payments/collections, and shift blind cash count handover.
 */
internal object SimulationTradeHandlers {

    fun addToCart(state: SimulationState, action: SimulationAction.AddToCart): SimulationTransition {
        if (state.medicines.none { it.id == action.medicineId }) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الصنف غير موجود.")
        }
        if (action.quantity <= 0) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "الكمية المضافة يجب أن تكون موجبة.")
        }
        val existingQty = state.activeCart.firstOrNull { it.medicineId == action.medicineId }?.quantity ?: 0
        val newQty = existingQty + action.quantity
        val sellable = SimulationSelectors.sellableStockFor(state, action.medicineId)
        if (newQty > sellable) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INSUFFICIENT_SELLABLE_STOCK,
                "الرصيد الصالح للبيع ($sellable) لا يكفي للكمية المطلوبة ($newQty)."
            )
        }
        val updatedCart = if (existingQty == 0) {
            state.activeCart + SimCartLine(action.medicineId, newQty)
        } else {
            state.activeCart.map { if (it.medicineId == action.medicineId) it.copy(quantity = newQty) else it }
        }
        return SimulationReducer.accept(
            state.copy(activeCart = updatedCart, processedEventIds = state.processedEventIds + action.eventId),
            action.eventId,
            "AddToCart",
            "تم تحديث السلة بنجاح.",
            action.medicineId
        )
    }

    fun updateCartQuantity(state: SimulationState, action: SimulationAction.UpdateCartQuantity): SimulationTransition {
        if (state.activeCart.none { it.medicineId == action.medicineId }) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الصنف غير موجود في السلة.")
        }
        if (action.quantity < 0) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "الكمية لا يمكن أن تكون سالبة.")
        }
        if (action.quantity == 0) {
            return SimulationReducer.accept(
                state.copy(
                    activeCart = state.activeCart.filterNot { it.medicineId == action.medicineId },
                    processedEventIds = state.processedEventIds + action.eventId
                ),
                action.eventId,
                "UpdateCartQuantity",
                "تمت إزالة الصنف من السلة.",
                action.medicineId
            )
        }
        val sellable = SimulationSelectors.sellableStockFor(state, action.medicineId)
        if (action.quantity > sellable) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INSUFFICIENT_SELLABLE_STOCK,
                "الرصيد الصالح للبيع ($sellable) أقل من الكمية المطلوبة (${action.quantity})."
            )
        }
        return SimulationReducer.accept(
            state.copy(
                activeCart = state.activeCart.map {
                    if (it.medicineId == action.medicineId) it.copy(quantity = action.quantity) else it
                },
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "UpdateCartQuantity",
            "تم تعديل الكمية في السلة.",
            action.medicineId
        )
    }

    fun removeFromCart(state: SimulationState, action: SimulationAction.RemoveFromCart): SimulationTransition {
        return SimulationReducer.accept(
            state.copy(
                activeCart = state.activeCart.filterNot { it.medicineId == action.medicineId },
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "RemoveFromCart",
            "تم حذف الصنف من السلة.",
            action.medicineId
        )
    }

    fun clearCart(state: SimulationState, action: SimulationAction.ClearCart): SimulationTransition {
        return SimulationReducer.accept(
            state.copy(
                activeCart = emptyList(),
                cartDiscountPercent = 0,
                linkedPrescriptionId = null,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "ClearCart",
            "تم تفريغ السلة."
        )
    }

    fun setCartDiscount(state: SimulationState, action: SimulationAction.SetCartDiscount): SimulationTransition {
        if (action.discountPercent !in 0..50) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.INVALID_AMOUNT, "نسبة الخصم المسموحة في المحاكاة بين 0% و50%.")
        }
        return SimulationReducer.accept(
            state.copy(
                cartDiscountPercent = action.discountPercent,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "SetCartDiscount",
            "تم تحديث نسبة الخصم التوضيحي إلى ${action.discountPercent}%."
        )
    }

    fun completeSale(state: SimulationState, action: SimulationAction.CompleteSale): SimulationTransition {
        val activeShiftId = state.activeShiftId
            ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.NO_ACTIVE_SHIFT, "لا توجد وردية مفتوحة لإتمام البيع.")
        if (state.activeCart.isEmpty()) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.EMPTY_CART, "سلة المبيعات فارغة.")
        }

        val linkedRx = state.linkedPrescriptionId?.let { rxId ->
            state.prescriptions.firstOrNull {
                it.id == rxId && it.status == SimPrescriptionStatus.APPROVED
            }
        }

        val workingBatches = state.batches.associateBy { it.id }.toMutableMap()
        val saleLines = mutableListOf<SimSaleLine>()
        val movements = mutableListOf<SimStockMovement>()
        var seq = state.nextSequence
        val invNum = state.nextInvoiceNumber
        val invoiceId = "inv_$invNum"
        val invoiceNumber = "INV-DEMO-$invNum"

        for (cartLine in state.activeCart) {
            val med = state.medicines.firstOrNull { it.id == cartLine.medicineId }
                ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الصنف غير موجود.")
            if (med.requiresPrescription && (linkedRx == null || linkedRx.lines.none { it.medicineId == med.id })) {
                return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.INVALID_STATE_TRANSITION,
                    "الصنف ${med.tradeName} يتطلب وصفة طبية معتمدة. يرجى ربط وصفة معتمدة من وحدة الوصفات قبل إتمام البيع."
                )
            }

            val (picks, unfulfilled) = SimulationCalculators.planFefoPick(
                batches = workingBatches.values.toList(),
                medicineId = cartLine.medicineId,
                requestedQty = cartLine.quantity
            )
            if (unfulfilled > 0) {
                return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.INSUFFICIENT_SELLABLE_STOCK,
                    "لا يوجد رصيد كافٍ صالح للبيع للصنف ${med.tradeName} (نقص: $unfulfilled)."
                )
            }
            for (pick in picks) {
                val b = workingBatches.getValue(pick.batchId)
                workingBatches[pick.batchId] = b.copy(availableQty = b.availableQty - pick.quantity)
                movements.add(
                    SimStockMovement(
                        id = "mov_$seq",
                        eventId = action.eventId,
                        type = SimStockMovementType.SALE_OUT,
                        medicineId = cartLine.medicineId,
                        batchId = pick.batchId,
                        batchNumber = pick.batchNumber,
                        quantityDelta = -pick.quantity,
                        referenceId = invoiceId,
                        note = "صرف FEFO لفاتورة $invoiceNumber",
                        sequence = seq++
                    )
                )
            }
            saleLines.add(
                SimSaleLine(
                    medicineId = med.id,
                    medicineName = med.tradeName,
                    quantity = cartLine.quantity,
                    unitPriceIqd = med.salePriceIqd,
                    lineSubtotalIqd = med.salePriceIqd * cartLine.quantity,
                    batchPicks = picks
                )
            )
        }

        val subtotal = saleLines.sumOf { it.lineSubtotalIqd }
        val discountIqd = SimulationCalculators.discountAmountIqd(subtotal, state.cartDiscountPercent)
        val netTotal = SimulationCalculators.netTotalIqd(subtotal, state.cartDiscountPercent)

        val allocation = when (action.paymentMode) {
            SimPaymentMode.CASH -> SimPaymentAllocation(cashIqd = netTotal)
            SimPaymentMode.CARD -> SimPaymentAllocation(cardIqd = netTotal)
            SimPaymentMode.CREDIT -> SimPaymentAllocation(creditIqd = netTotal)
            SimPaymentMode.SPLIT -> {
                val custom = action.customAllocation
                    ?: return SimulationReducer.reject(
                        state,
                        action.eventId,
                        SimErrorCode.INVALID_PAYMENT_ALLOCATION,
                        "يجب تحديد توزيع الدفع المجزأ."
                    )
                if (!custom.isNonNegative || custom.totalIqd != netTotal) {
                    return SimulationReducer.reject(
                        state,
                        action.eventId,
                        SimErrorCode.INVALID_PAYMENT_ALLOCATION,
                        "مجموع الدفع المجزأ (${custom.totalIqd}) لا يساوي صافي الفاتورة ($netTotal)."
                    )
                }
                custom
            }
        }

        val linkedCustomer: SimCustomer? = if (action.customerId != null) {
            state.customers.firstOrNull { it.id == action.customerId }
                ?: return SimulationReducer.rejectWithAudit(
                    state = state,
                    eventId = action.eventId,
                    code = SimErrorCode.ENTITY_NOT_FOUND,
                    reasonAr = "حساب العميل المحدد غير موجود.",
                    categoryAr = "المبيعات POS",
                    titleAr = "رفض فاتورة بيع آجل",
                    detailAr = "تعذر العثور على حساب العميل المطلوب.",
                    outcome = SimAuditOutcome.FAILED
                )
        } else null

        if (allocation.creditIqd > 0) {
            if (linkedCustomer == null) {
                return SimulationReducer.rejectWithAudit(
                    state = state,
                    eventId = action.eventId,
                    code = SimErrorCode.INVALID_STATE_TRANSITION,
                    reasonAr = "يجب اختيار حساب عميل لإتمام البيع الآجل.",
                    categoryAr = "المبيعات POS",
                    titleAr = "رفض فاتورة بيع آجل",
                    detailAr = "محاولة إصدار فاتورة تحتوي على ذمة آجلة دون ربطها بحساب عميل.",
                    outcome = SimAuditOutcome.FAILED
                )
            }
            if (!linkedCustomer.isActive) {
                return SimulationReducer.rejectWithAudit(
                    state = state,
                    eventId = action.eventId,
                    code = SimErrorCode.INVALID_STATE_TRANSITION,
                    reasonAr = "حساب العميل (${linkedCustomer.fullName}) غير نشط حالياً.",
                    categoryAr = "المبيعات POS",
                    titleAr = "رفض فاتورة بيع آجل",
                    detailAr = "حساب العميل غير نشط ولا يقبل البيع الآجل.",
                    referenceId = linkedCustomer.code,
                    outcome = SimAuditOutcome.FAILED
                )
            }
        }

        val (actorName, actorRole) = SimulationV7Handlers.activeActor(state)
        val timeLabel = SimulationV7Handlers.currentTimeLabel()

        val newEntries = buildList {
            if (allocation.cashIqd > 0) add(
                SimFinancialEntry(
                    id = "fin_${seq++}",
                    eventId = action.eventId,
                    type = SimFinancialEntryType.SALE_CASH,
                    amountIqd = allocation.cashIqd,
                    referenceId = invoiceId,
                    shiftId = activeShiftId,
                    note = "بيع نقدي $invoiceNumber",
                    customerId = linkedCustomer?.id,
                    actorName = actorName,
                    actorRole = actorRole,
                    timestampLabel = timeLabel
                )
            )
            if (allocation.cardIqd > 0) add(
                SimFinancialEntry(
                    id = "fin_${seq++}",
                    eventId = action.eventId,
                    type = SimFinancialEntryType.SALE_CARD,
                    amountIqd = allocation.cardIqd,
                    referenceId = invoiceId,
                    shiftId = activeShiftId,
                    note = "بيع بطاقة $invoiceNumber",
                    customerId = linkedCustomer?.id,
                    actorName = actorName,
                    actorRole = actorRole,
                    timestampLabel = timeLabel
                )
            )
            if (allocation.creditIqd > 0) add(
                SimFinancialEntry(
                    id = "fin_${seq++}",
                    eventId = action.eventId,
                    type = SimFinancialEntryType.SALE_CREDIT,
                    amountIqd = allocation.creditIqd,
                    referenceId = invoiceId,
                    shiftId = activeShiftId,
                    note = "بيع آجل $invoiceNumber — ${linkedCustomer?.fullName.orEmpty()}",
                    customerId = linkedCustomer?.id,
                    actorName = actorName,
                    actorRole = actorRole,
                    timestampLabel = timeLabel
                )
            )
        }

        val invoice = SimSaleInvoice(
            id = invoiceId,
            invoiceNumber = invoiceNumber,
            shiftId = activeShiftId,
            dateLabel = state.currentDateLabel,
            isLiveToday = true,
            lines = saleLines,
            subtotalIqd = subtotal,
            discountPercent = state.cartDiscountPercent,
            discountIqd = discountIqd,
            netTotalIqd = netTotal,
            paymentMode = action.paymentMode,
            paymentAllocation = allocation,
            status = SimSaleInvoiceStatus.COMPLETED,
            eventId = action.eventId,
            linkedPrescriptionId = linkedRx?.id,
            linkedPrescriptionNumber = linkedRx?.rxNumber,
            customerId = linkedCustomer?.id
        )

        val updatedPrescriptions = if (linkedRx != null) {
            state.prescriptions.map { rx ->
                if (rx.id == linkedRx.id) {
                    rx.copy(
                        status = com.example.simulation.model.SimPrescriptionStatus.DISPENSED,
                        linkedInvoiceId = invoiceId,
                        linkedInvoiceNumber = invoiceNumber
                    )
                } else rx
            }
        } else state.prescriptions

        val summaryText = if (linkedRx != null) {
            "تم إصدار الفاتورة $invoiceNumber وصرف الوصفة ${linkedRx.rxNumber} بقيمة ${SimulationCalculators.formatIqd(netTotal)}."
        } else {
            "تم إصدار الفاتورة $invoiceNumber بقيمة ${SimulationCalculators.formatIqd(netTotal)}."
        }

        return SimulationReducer.accept(
            newState = state.copy(
                batches = state.batches.map { workingBatches.getValue(it.id) },
                stockMovements = state.stockMovements + movements,
                activeCart = emptyList(),
                cartDiscountPercent = 0,
                linkedPrescriptionId = null,
                prescriptions = updatedPrescriptions,
                invoices = listOf(invoice) + state.invoices,
                financialEntries = state.financialEntries + newEntries,
                nextInvoiceNumber = invNum + 1,
                nextSequence = seq,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "CompleteSale",
            summaryAr = summaryText,
            referenceId = invoiceId
        )
    }

    fun processReturn(state: SimulationState, action: SimulationAction.ProcessReturn): SimulationTransition {
        val activeShiftId = state.activeShiftId
            ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.NO_ACTIVE_SHIFT, "لا توجد وردية مفتوحة لتنفيذ المرتجع.")
        val invoice = state.invoices.firstOrNull { it.id == action.originalInvoiceId }
            ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الفاتورة الأصلية غير موجودة.")
        if (action.lines.isEmpty()) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "يجب اختيار صنف واحد على الأقل للمرتجع.")
        }

        val invoiceLineMap = invoice.lines.associateBy { it.medicineId }.toMutableMap()
        var seq = state.nextSequence
        var batchSeq = state.nextBatchNumber
        val retNum = state.nextReturnNumber
        val returnId = "ret_$retNum"
        val returnNumber = "RET-DEMO-$retNum"

        val addedQuarantineBatches = mutableListOf<SimBatch>()
        val newMovements = mutableListOf<SimStockMovement>()
        val returnLines = mutableListOf<SimReturnLine>()
        var grossRefundSum = 0L

        for (req in action.lines) {
            val invLine = invoiceLineMap[req.medicineId]
                ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الصنف غير موجود في الفاتورة الأصلية.")
            if (req.quantity <= 0) {
                return SimulationReducer.reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "الكمية المرتجعة يجب أن تكون موجبة.")
            }
            if (req.quantity > invLine.returnableQuantity) {
                return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.RETURN_EXCEEDS_SOLD,
                    "الكمية المرتجعة تتجاوز الكمية المتبقية القابلة للإرجاع."
                )
            }

            // Proportional line share against net total if discount was applied
            val lineNetRefund = if (invoice.subtotalIqd > 0) {
                val proportional = (invLine.unitPriceIqd.toLong() * req.quantity * invoice.netTotalIqd.toLong()) / invoice.subtotalIqd.toLong()
                proportional.toInt()
            } else 0
            grossRefundSum += lineNetRefund

            val allocatedPicks = SimulationCalculators.allocateReturnBatchPicks(
                batchPicks = invLine.batchPicks,
                alreadyReturnedQty = invLine.returnedQuantity,
                returnQty = req.quantity
            )
            val createdBatches = mutableListOf<SimBatch>()
            val baseBatchNumber = "Q-${returnNumber.takeLast(3)}-${req.medicineId.takeLast(2).uppercase()}"
            if (allocatedPicks.isEmpty()) {
                val qBatch = SimBatch(
                    id = "bat_${batchSeq++}",
                    batchNumber = baseBatchNumber,
                    medicineId = req.medicineId,
                    expiryDateLabel = state.currentDateLabel,
                    daysToExpiry = 90,
                    status = SimBatchStatus.QUARANTINED,
                    availableQty = 0,
                    reservedQty = 0,
                    damagedQty = 0,
                    isolatedQty = req.quantity,
                    unitCostIqd = 0,
                    sourceGrnId = returnId
                )
                createdBatches.add(qBatch)
                newMovements.add(
                    SimStockMovement(
                        id = "mov_$seq",
                        eventId = action.eventId,
                        type = SimStockMovementType.RETURN_TO_QUARANTINE,
                        medicineId = req.medicineId,
                        batchId = qBatch.id,
                        batchNumber = qBatch.batchNumber,
                        quantityDelta = req.quantity,
                        referenceId = returnId,
                        note = "مرتجع من ${invoice.invoiceNumber} — محول للمعزول",
                        sequence = seq++
                    )
                )
            } else {
                allocatedPicks.forEachIndexed { idx, pick ->
                    val origBatch = state.batches.firstOrNull { it.id == pick.batchId }
                    val qBatchNumber = if (allocatedPicks.size == 1) baseBatchNumber else "$baseBatchNumber-${idx + 1}"
                    val qBatch = SimBatch(
                        id = "bat_${batchSeq++}",
                        batchNumber = qBatchNumber,
                        medicineId = req.medicineId,
                        expiryDateLabel = origBatch?.expiryDateLabel ?: state.currentDateLabel,
                        daysToExpiry = origBatch?.daysToExpiry ?: 90,
                        status = SimBatchStatus.QUARANTINED,
                        availableQty = 0,
                        reservedQty = 0,
                        damagedQty = 0,
                        isolatedQty = pick.quantity,
                        unitCostIqd = pick.unitCostIqd,
                        sourceGrnId = returnId
                    )
                    createdBatches.add(qBatch)
                    newMovements.add(
                        SimStockMovement(
                            id = "mov_$seq",
                            eventId = action.eventId,
                            type = SimStockMovementType.RETURN_TO_QUARANTINE,
                            medicineId = req.medicineId,
                            batchId = qBatch.id,
                            batchNumber = qBatch.batchNumber,
                            quantityDelta = pick.quantity,
                            referenceId = returnId,
                            note = "مرتجع من ${invoice.invoiceNumber} (دفعة ${pick.batchNumber}) — محول للمعزول",
                            sequence = seq++
                        )
                    )
                }
            }
            addedQuarantineBatches.addAll(createdBatches)
            val returnedLineCost = allocatedPicks.sumOf { it.quantity * it.unitCostIqd }
            returnLines.add(
                SimReturnLine(
                    medicineId = req.medicineId,
                    quantity = req.quantity,
                    refundGrossIqd = lineNetRefund,
                    quarantineBatchId = createdBatches.first().id,
                    estimatedCostIqd = returnedLineCost,
                    quarantineBatchIds = createdBatches.map { it.id }
                )
            )
            invoiceLineMap[req.medicineId] = invLine.copy(returnedQuantity = invLine.returnedQuantity + req.quantity)
        }

        val updatedLines = invoice.lines.map { invoiceLineMap.getValue(it.medicineId) }
        val allReturned = updatedLines.all { it.returnableQuantity == 0 }
        val refundTotal = if (allReturned) invoice.remainingRefundableIqd else grossRefundSum.toInt().coerceAtMost(invoice.remainingRefundableIqd)
        if (refundTotal <= 0 || refundTotal > invoice.remainingRefundableIqd) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.RETURN_EXCEEDS_REFUNDABLE, "مبلغ المرتجع يتجاوز المتبقي من الفاتورة الأصلية.")
        }

        val refundAlloc = SimulationCalculators.allocateProportionalRefund(invoice.paymentAllocation, refundTotal)
        val (retActorName, retActorRole) = SimulationV7Handlers.activeActor(state)
        val retTimeLabel = SimulationV7Handlers.currentTimeLabel()
        val invoiceCustomerId = invoice.customerId
        val invoiceCustomerName = invoiceCustomerId?.let { cid ->
            state.customers.firstOrNull { it.id == cid }?.fullName
        }
        val finEntries = buildList {
            if (refundAlloc.cashIqd > 0) add(
                SimFinancialEntry(
                    id = "fin_${seq++}",
                    eventId = action.eventId,
                    type = SimFinancialEntryType.SALE_REFUND_CASH,
                    amountIqd = refundAlloc.cashIqd,
                    referenceId = returnId,
                    shiftId = activeShiftId,
                    note = "رد نقدي مرتجع $returnNumber",
                    customerId = invoiceCustomerId,
                    actorName = retActorName,
                    actorRole = retActorRole,
                    timestampLabel = retTimeLabel
                )
            )
            if (refundAlloc.cardIqd > 0) add(
                SimFinancialEntry(
                    id = "fin_${seq++}",
                    eventId = action.eventId,
                    type = SimFinancialEntryType.SALE_REFUND_CARD,
                    amountIqd = refundAlloc.cardIqd,
                    referenceId = returnId,
                    shiftId = activeShiftId,
                    note = "رد بطاقة مرتجع $returnNumber",
                    customerId = invoiceCustomerId,
                    actorName = retActorName,
                    actorRole = retActorRole,
                    timestampLabel = retTimeLabel
                )
            )
            if (refundAlloc.creditIqd > 0) add(
                SimFinancialEntry(
                    id = "fin_${seq++}",
                    eventId = action.eventId,
                    type = SimFinancialEntryType.SALE_REFUND_CREDIT,
                    amountIqd = refundAlloc.creditIqd,
                    referenceId = returnId,
                    shiftId = activeShiftId,
                    note = buildString {
                        append("تخفيض ذمة مرتجع $returnNumber")
                        if (!invoiceCustomerName.isNullOrBlank()) append(" — $invoiceCustomerName")
                    },
                    customerId = invoiceCustomerId,
                    actorName = retActorName,
                    actorRole = retActorRole,
                    timestampLabel = retTimeLabel
                )
            )
        }

        val updatedInvoice = invoice.copy(
            lines = updatedLines,
            refundedTotalIqd = invoice.refundedTotalIqd + refundTotal,
            status = if (allReturned) SimSaleInvoiceStatus.FULLY_RETURNED else SimSaleInvoiceStatus.PARTIALLY_RETURNED
        )
        val saleReturn = SimSaleReturn(
            id = returnId,
            returnNumber = returnNumber,
            originalInvoiceId = invoice.id,
            originalInvoiceNumber = invoice.invoiceNumber,
            shiftId = activeShiftId,
            dateLabel = state.currentDateLabel,
            isLiveToday = true,
            lines = returnLines,
            refundTotalIqd = refundTotal,
            refundAllocation = refundAlloc,
            reason = action.reason.ifBlank { "مرتجع مبيعات تجريبي" },
            eventId = action.eventId,
            customerId = invoiceCustomerId
        )

        return SimulationReducer.accept(
            newState = state.copy(
                batches = state.batches + addedQuarantineBatches,
                stockMovements = state.stockMovements + newMovements,
                invoices = state.invoices.map { if (it.id == invoice.id) updatedInvoice else it },
                saleReturns = listOf(saleReturn) + state.saleReturns,
                financialEntries = state.financialEntries + finEntries,
                nextReturnNumber = retNum + 1,
                nextBatchNumber = batchSeq,
                nextSequence = seq,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "ProcessReturn",
            summaryAr = "تم تنفيذ المرتجع $returnNumber للفاتورة ${invoice.invoiceNumber} وتحويل الكمية للمعزول.",
            referenceId = returnId
        )
    }

    fun recordSupplierPayment(state: SimulationState, action: SimulationAction.RecordSupplierPayment): SimulationTransition {
        val supplier = state.suppliers.firstOrNull { it.id == action.supplierId }
            ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "المورد غير موجود.")
        if (action.amountIqd <= 0) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.INVALID_AMOUNT, "مبلغ السداد يجب أن يكون موجباً.")
        }
        val outstanding = SimulationSelectors.supplierOutstandingIqd(state, supplier.id)

        val targetInvoiceId = action.targetInvoiceEntryId
        val resolvedLinkedInvoiceId: String?
        val summarySuffix: String
        val defaultNote: String

        if (targetInvoiceId != null) {
            val invoiceEntry = state.financialEntries.firstOrNull { it.id == targetInvoiceId }
                ?: return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.ENTITY_NOT_FOUND,
                    "فاتورة المورد المستهدفة غير موجودة."
                )
            if (invoiceEntry.type != SimFinancialEntryType.SUPPLIER_INVOICE) {
                return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.INVALID_STATE_TRANSITION,
                    "القيد المحدد ليس من نوع فاتورة مورد."
                )
            }
            if (invoiceEntry.supplierId != supplier.id) {
                return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.INVALID_PAYMENT_ALLOCATION,
                    "الفاتورة المحددة لا تتبع المورد ${supplier.name}."
                )
            }
            val invoiceSummary = SimulationSelectors.supplierInvoicePaymentSummary(state, invoiceEntry.id)
                ?: return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.ENTITY_NOT_FOUND,
                    "تعذر احتساب ملخص الفاتورة المحددة."
                )
            val maxAllowed = minOf(invoiceSummary.remainingIqd, outstanding)
            if (action.amountIqd > maxAllowed) {
                val reason = if (action.amountIqd > invoiceSummary.remainingIqd) {
                    "مبلغ السداد (${SimulationCalculators.formatIqd(action.amountIqd)}) يتجاوز المتبقي من الفاتورة (${SimulationCalculators.formatIqd(invoiceSummary.remainingIqd)})."
                } else {
                    "مبلغ السداد (${SimulationCalculators.formatIqd(action.amountIqd)}) يتجاوز إجمالي المستحق للمورد (${SimulationCalculators.formatIqd(outstanding)}) نظراً لوجود دفعات سابقة غير مخصصة."
                }
                return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.NEGATIVE_RESULT_PREVENTED,
                    reason
                )
            }
            val poRef = state.purchaseOrders.firstOrNull { it.id == invoiceEntry.referenceId }?.poNumber ?: "فاتورة مورد"
            resolvedLinkedInvoiceId = invoiceEntry.id
            summarySuffix = " (مخصصة للفاتورة $poRef)"
            defaultNote = "سداد نقدي للمورد ${supplier.name} — $poRef"
        } else {
            if (action.amountIqd > outstanding) {
                return SimulationReducer.reject(state, action.eventId, SimErrorCode.NEGATIVE_RESULT_PREVENTED, "مبلغ السداد يتجاوز المستحق للمورد ($outstanding).")
            }
            resolvedLinkedInvoiceId = null
            summarySuffix = " (دفعة عامة غير مخصصة)"
            defaultNote = "سداد نقدي للمورد ${supplier.name}"
        }

        val seq = state.nextSequence
        val entry = SimFinancialEntry(
            id = "fin_$seq",
            eventId = action.eventId,
            type = SimFinancialEntryType.SUPPLIER_PAYMENT_CASH,
            amountIqd = action.amountIqd,
            referenceId = supplier.id,
            supplierId = supplier.id,
            shiftId = state.activeShiftId,
            note = action.note.ifBlank { defaultNote },
            linkedInvoiceEntryId = resolvedLinkedInvoiceId
        )
        return SimulationReducer.accept(
            state.copy(
                financialEntries = state.financialEntries + entry,
                nextSequence = seq + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "RecordSupplierPayment",
            "تم تسجيل سداد ${SimulationCalculators.formatIqd(action.amountIqd)} للمورد ${supplier.name}$summarySuffix.",
            supplier.id
        )
    }

    fun collectCustomerDebt(state: SimulationState, action: SimulationAction.CollectCustomerDebt): SimulationTransition {
        if (action.amountIqd <= 0) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_AMOUNT,
                reasonAr = "مبلغ التحصيل يجب أن يكون موجباً.",
                categoryAr = "العملاء والذمم",
                titleAr = "رفض تحصيل ذمة عميل",
                detailAr = "تم رفض عملية تحصيل بمبلغ غير موجب.",
                outcome = SimAuditOutcome.FAILED
            )
        }
        val customerId = action.customerId
            ?: return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_STATE_TRANSITION,
                reasonAr = "يجب اختيار حساب العميل المطلوب التحصيل منه.",
                categoryAr = "العملاء والذمم",
                titleAr = "رفض تحصيل ذمة عميل",
                detailAr = "محاولة تحصيل ذمة دون ربطها بحساب عميل.",
                outcome = SimAuditOutcome.FAILED
            )
        val customer = state.customers.firstOrNull { it.id == customerId }
            ?: return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.ENTITY_NOT_FOUND,
                reasonAr = "حساب العميل غير موجود.",
                categoryAr = "العملاء والذمم",
                titleAr = "رفض تحصيل ذمة عميل",
                detailAr = "تعذر العثور على حساب العميل المطلوب.",
                outcome = SimAuditOutcome.FAILED
            )
        val customerOutstanding = SimulationSelectors.customerOutstandingIqd(state, customer.id)
        if (action.amountIqd > customerOutstanding) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.NEGATIVE_RESULT_PREVENTED,
                reasonAr = "مبلغ التحصيل (${SimulationCalculators.formatIqd(action.amountIqd)}) يتجاوز المتبقي على ${customer.fullName} (${SimulationCalculators.formatIqd(customerOutstanding)}).",
                categoryAr = "العملاء والذمم",
                titleAr = "رفض تحصيل ذمة عميل",
                detailAr = "تم منع تحصيل يتجاوز رصيد العميل ${customer.code} (${SimulationCalculators.formatIqd(customerOutstanding)}).",
                referenceId = customer.code,
                outcome = SimAuditOutcome.FAILED
            )
        }
        val (actorName, actorRole) = SimulationV7Handlers.activeActor(state)
        val timeLabel = SimulationV7Handlers.currentTimeLabel()
        val entryType = when (action.paymentMethod) {
            SimCollectionPaymentMethod.CASH -> SimFinancialEntryType.CUSTOMER_COLLECTION_CASH
            SimCollectionPaymentMethod.CARD -> SimFinancialEntryType.CUSTOMER_COLLECTION_CARD
        }
        val seq = state.nextSequence
        val entry = SimFinancialEntry(
            id = "fin_$seq",
            eventId = action.eventId,
            type = entryType,
            amountIqd = action.amountIqd,
            referenceId = customer.code,
            shiftId = state.activeShiftId,
            note = action.note.ifBlank { "تحصيل ${action.paymentMethod.labelAr} من حساب ${customer.fullName}" },
            customerId = customer.id,
            actorName = actorName,
            actorRole = actorRole,
            timestampLabel = timeLabel
        )
        return SimulationReducer.accept(
            state.copy(
                financialEntries = state.financialEntries + entry,
                nextSequence = seq + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "CollectCustomerDebt",
            summaryAr = "تم تحصيل ${SimulationCalculators.formatIqd(action.amountIqd)} (${action.paymentMethod.labelAr}) من حساب ${customer.fullName}.",
            referenceId = customer.id
        )
    }

    fun closeActiveShift(state: SimulationState, action: SimulationAction.CloseActiveShift): SimulationTransition {
        val activeShiftId = state.activeShiftId
            ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.NO_ACTIVE_SHIFT, "لا توجد وردية مفتوحة لإغلاقها.")
        if (action.countedCashIqd < 0) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.INVALID_AMOUNT, "المبلغ المعدود لا يمكن أن يكون سالباً.")
        }
        val shift = state.shifts.first { it.id == activeShiftId }
        val expected = SimulationSelectors.shiftExpectedCashIqd(state, activeShiftId)
        val variance = action.countedCashIqd - expected
        val closed = shift.copy(
            status = SimShiftStatus.CLOSED,
            countedCashIqd = action.countedCashIqd,
            expectedCashAtCloseIqd = expected,
            varianceIqd = variance,
            closingNote = action.closingNote
        )
        val alerts = if (variance != 0) {
            listOf(
                SimAlert(
                    id = "alt_shift_${shift.id}",
                    title = "فرق جرد في ${shift.labelAr} (${shift.shiftCode})",
                    description = "الفرق بين النقد المعدود والمتوقع: ${SimulationCalculators.formatIqd(variance)}.",
                    severity = SimAlertSeverity.WARNING,
                    relatedSectionId = "sec_08",
                    referenceId = shift.id
                )
            ) + state.customAlerts
        } else state.customAlerts

        return SimulationReducer.accept(
            state.copy(
                shifts = state.shifts.map { if (it.id == shift.id) closed else it },
                activeShiftId = null,
                customAlerts = alerts,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "CloseActiveShift",
            "تم إغلاق ${shift.shiftCode} (الفرق: ${SimulationCalculators.formatIqd(variance)}).",
            shift.id
        )
    }

    fun openShift(state: SimulationState, action: SimulationAction.OpenShift): SimulationTransition {
        if (state.activeShiftId != null) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.SHIFT_ALREADY_OPEN, "يوجد بالفعل وردية مفتوحة حالياً.")
        }
        if (action.openingCashIqd < 0) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.INVALID_AMOUNT, "الرصيد الافتتاحي لا يمكن أن يكون سالباً.")
        }
        val shiftNum = state.nextShiftNumber
        val shiftId = "sh_${shiftNum.toString().padStart(2, '0')}"
        val shiftCode = "SH-2026-${shiftNum.toString().padStart(2, '0')}"
        val seq = state.nextSequence
        val shift = SimShift(
            id = shiftId,
            shiftCode = shiftCode,
            labelAr = action.labelAr.ifBlank { "وردية جديدة" },
            pharmacistName = action.pharmacistName.ifBlank { "صيدلي مناوب (افتراضي)" },
            status = SimShiftStatus.OPEN,
            openingCashIqd = action.openingCashIqd
        )
        val entry = SimFinancialEntry(
            id = "fin_$seq",
            eventId = action.eventId,
            type = SimFinancialEntryType.OPENING_CASH,
            amountIqd = action.openingCashIqd,
            referenceId = shiftId,
            shiftId = shiftId,
            note = "رصيد افتتاحي $shiftCode"
        )
        return SimulationReducer.accept(
            state.copy(
                shifts = listOf(shift) + state.shifts,
                activeShiftId = shiftId,
                financialEntries = state.financialEntries + entry,
                nextShiftNumber = shiftNum + 1,
                nextSequence = seq + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "OpenShift",
            "تم فتح الوردية $shiftCode برصيد افتتاحي ${SimulationCalculators.formatIqd(action.openingCashIqd)}.",
            shiftId
        )
    }
}
