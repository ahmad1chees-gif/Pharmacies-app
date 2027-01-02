package com.example.simulation.engine

import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimAlert
import com.example.simulation.model.SimAlertSeverity
import com.example.simulation.model.SimAuditOutcome
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimGoodsReceipt
import com.example.simulation.model.SimGoodsReceiptLine
import com.example.simulation.model.SimMedicine
import com.example.simulation.model.SimOfficeNote
import com.example.simulation.model.SimPurchaseOrder
import com.example.simulation.model.SimPurchaseOrderLine
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimStockMovement
import com.example.simulation.model.SimStockMovementType
import com.example.simulation.model.SimUnitSpec
import com.example.simulation.model.SimulationEvent
import com.example.simulation.model.SimulationState
import com.example.simulation.seed.SimulationSeedData

data class SimulationTransition(
    val newState: SimulationState,
    val result: SimActionResult,
    val event: SimulationEvent? = null,
    val auditOnlyOnReject: Boolean = false
)

/**
 * Pure, atomic reducer for the Unified Simulation Engine.
 *
 * Guarantees:
 * - Idempotency: duplicate [SimulationAction.eventId] values are rejected without side effects.
 * - Atomicity: any failed validation returns the exact input [state] untouched.
 * - Zero negative quantities and strict separation of sellable vs reserved/damaged/isolated buckets.
 */
object SimulationReducer {

    fun reduce(state: SimulationState, action: SimulationAction): SimulationTransition {
        if (action.eventId.isBlank()) {
            return reject(state, action.eventId, SimErrorCode.INVALID_STATE_TRANSITION, "معرّف الحدث فارغ.")
        }

        // ResetDemo is always allowed with a fresh eventId; idempotency still blocks replaying the same eventId.
        if (action.eventId in state.processedEventIds) {
            return reject(
                state,
                action.eventId,
                SimErrorCode.DUPLICATE_EVENT,
                "تم تنفيذ هذا الحدث مسبقاً وتم منع تكرار أثره."
            )
        }

        // RBAC enforcement with Deny by Default BEFORE entity lookups or state mutation.
        when (val decision = SimulationPermissionGuard.evaluate(state, action)) {
            is PermissionDecision.Allowed -> Unit
            is PermissionDecision.Denied -> {
                return rejectWithAudit(
                    state = state,
                    eventId = action.eventId,
                    code = SimErrorCode.PERMISSION_DENIED,
                    reasonAr = decision.reasonAr,
                    categoryAr = decision.categoryAr,
                    titleAr = "رفض صلاحية: ${decision.actionTitleAr}",
                    detailAr = "المطلوب: ${decision.requiredPermissionLabelAr} • الدور الحالي: ${decision.actorRoleLabelAr} • النتيجة: مرفوض.",
                    outcome = SimAuditOutcome.DENIED,
                    actorOverride = decision.actorName to decision.actorRoleLabelAr
                )
            }
        }

        return when (action) {
            is SimulationAction.CreatePurchaseOrder -> handleCreatePo(state, action)
            is SimulationAction.CancelPurchaseOrder -> handleCancelPo(state, action)
            is SimulationAction.ReceiveGoods -> handleReceiveGoods(state, action)
            is SimulationAction.InvoicePurchaseOrder -> handleInvoicePo(state, action)
            is SimulationAction.QuarantineBatchQuantity -> handleQuarantineBatch(state, action)
            is SimulationAction.MarkBatchDamaged -> handleMarkDamaged(state, action)
            is SimulationAction.ReleaseBatchFromQuarantine -> handleReleaseBatch(state, action)
            is SimulationAction.AddToCart -> SimulationTradeHandlers.addToCart(state, action)
            is SimulationAction.UpdateCartQuantity -> SimulationTradeHandlers.updateCartQuantity(state, action)
            is SimulationAction.RemoveFromCart -> SimulationTradeHandlers.removeFromCart(state, action)
            is SimulationAction.ClearCart -> SimulationTradeHandlers.clearCart(state, action)
            is SimulationAction.SetCartDiscount -> SimulationTradeHandlers.setCartDiscount(state, action)
            is SimulationAction.CompleteSale -> SimulationTradeHandlers.completeSale(state, action)
            is SimulationAction.ProcessReturn -> SimulationTradeHandlers.processReturn(state, action)
            is SimulationAction.RecordSupplierPayment -> SimulationTradeHandlers.recordSupplierPayment(state, action)
            is SimulationAction.CollectCustomerDebt -> SimulationTradeHandlers.collectCustomerDebt(state, action)
            is SimulationAction.CloseActiveShift -> SimulationTradeHandlers.closeActiveShift(state, action)
            is SimulationAction.OpenShift -> SimulationTradeHandlers.openShift(state, action)
            is SimulationAction.ReviewAlert -> accept(
                state.copy(
                    reviewedAlertIds = state.reviewedAlertIds + action.alertId,
                    processedEventIds = state.processedEventIds + action.eventId
                ),
                action.eventId,
                "ReviewAlert",
                "تمت مراجعة التنبيه.",
                action.alertId
            )
            is SimulationAction.UnreviewAlert -> accept(
                state.copy(
                    reviewedAlertIds = state.reviewedAlertIds - action.alertId,
                    processedEventIds = state.processedEventIds + action.eventId
                ),
                action.eventId,
                "UnreviewAlert",
                "تمت استعادة التنبيه للمراجعة.",
                action.alertId
            )
            is SimulationAction.AddMedicine -> handleAddMedicine(state, action)
            is SimulationAction.UpdateMedicine -> handleUpdateMedicine(state, action)
            is SimulationAction.CreatePrescription -> SimulationClinicalFinanceHandlers.createPrescription(state, action)
            is SimulationAction.StartPrescriptionReview -> SimulationClinicalFinanceHandlers.startReview(state, action)
            is SimulationAction.ApprovePrescription -> SimulationClinicalFinanceHandlers.approvePrescription(state, action)
            is SimulationAction.RejectPrescription -> SimulationClinicalFinanceHandlers.rejectPrescription(state, action)
            is SimulationAction.LoadPrescriptionToCart -> SimulationClinicalFinanceHandlers.loadPrescriptionToCart(state, action)
            is SimulationAction.RecordDemoExpense -> SimulationClinicalFinanceHandlers.recordDemoExpense(state, action)
            is SimulationAction.AddOfficeNote -> handleAddOfficeNote(state, action)
            is SimulationAction.SwitchDemoUser -> SimulationV7Handlers.switchDemoUser(state, action)
            is SimulationAction.ApplyStocktakeAdjustment -> SimulationV7Handlers.applyStocktakeAdjustment(state, action)
            is SimulationAction.AddSupplier -> SimulationV7Handlers.addSupplier(state, action)
            is SimulationAction.CreateSupplierReturn -> SimulationV7Handlers.createSupplierReturn(state, action)
            is SimulationAction.AddCustomer -> SimulationO2Handlers.addCustomer(state, action)
            is SimulationAction.RecordOperatingExpense -> SimulationO2Handlers.recordOperatingExpense(state, action)
            is SimulationAction.RecordCashIn -> SimulationO2Handlers.recordCashIn(state, action)
            is SimulationAction.RecordCashDrop -> SimulationO2Handlers.recordCashDrop(state, action)
            is SimulationAction.ResetDemo -> {
                val previousActor = SimulationV7Handlers.activeActor(state)
                val fresh = SimulationSeedData.createInitialState().copy(
                    processedEventIds = setOf(action.eventId)
                )
                accept(
                    newState = fresh,
                    eventId = action.eventId,
                    actionName = "ResetDemo",
                    summaryAr = "تمت إعادة ضبط بيانات المحاكاة إلى البداية.",
                    actorOverride = previousActor
                )
            }
        }
    }

    internal fun accept(
        newState: SimulationState,
        eventId: String,
        actionName: String,
        summaryAr: String,
        referenceId: String? = null,
        actorOverride: Pair<String, String>? = null
    ): SimulationTransition {
        val skipAutoAudit = actionName in setOf(
            "AddToCart",
            "UpdateCartQuantity",
            "RemoveFromCart",
            "ClearCart",
            "SwitchDemoUser",
            "ApplyStocktakeAdjustment",
            "AddSupplier",
            "CreateSupplierReturn"
        )
        val finalState = if (skipAutoAudit) {
            newState
        } else {
            SimulationV7Handlers.appendAudit(
                state = newState,
                eventId = eventId,
                categoryAr = when (actionName) {
                    "CompleteSale", "ProcessReturn", "SetCartDiscount" -> "المبيعات POS"
                    "CreatePurchaseOrder", "CancelPurchaseOrder", "ReceiveGoods", "InvoicePurchaseOrder" -> "المشتريات"
                    "QuarantineBatchQuantity", "MarkBatchDamaged", "ReleaseBatchFromQuarantine" -> "المخزون والجودة"
                    "RecordSupplierPayment", "CollectCustomerDebt", "RecordDemoExpense", "RecordOperatingExpense" -> "المالية والذمم"
                    "AddCustomer" -> "العملاء والذمم"
                    "OpenShift", "CloseActiveShift", "RecordCashIn", "RecordCashDrop" -> "الورديات والصندوق"
                    "AddMedicine", "UpdateMedicine" -> "الدليل الدوائي"
                    "CreatePrescription", "StartPrescriptionReview", "ApprovePrescription", "RejectPrescription", "LoadPrescriptionToCart" -> "الوصفات الطبية"
                    "ReviewAlert", "UnreviewAlert" -> "التنبيهات"
                    "AddOfficeNote" -> "المكتب الرقمي"
                    else -> "النظام التجريبي"
                },
                titleAr = when (actionName) {
                    "CompleteSale" -> "إتمام فاتورة بيع"
                    "ProcessReturn" -> "معالجة مرتجع مبيعات"
                    "SetCartDiscount" -> "تعديل خصم نقطة البيع"
                    "CreatePurchaseOrder" -> "إنشاء طلب شراء"
                    "CancelPurchaseOrder" -> "إلغاء طلب شراء"
                    "ReceiveGoods" -> "استلام بضاعة GRN"
                    "InvoicePurchaseOrder" -> "فوترة طلب شراء"
                    "QuarantineBatchQuantity" -> "عزل جودة دفعة"
                    "MarkBatchDamaged" -> "تسجيل تلف دفعة"
                    "ReleaseBatchFromQuarantine" -> "إفراج جودة إلى المتاح"
                    "RecordSupplierPayment" -> "سداد لمورد"
                    "CollectCustomerDebt" -> "تحصيل ذمم عملاء"
                    "AddCustomer" -> "إضافة حساب عميل"
                    "RecordDemoExpense" -> "تسجيل مصروف تجريبي"
                    "RecordOperatingExpense" -> "تسجيل مصروف تشغيلي فعلي"
                    "RecordCashIn" -> "إيداع نقدي (Cash In)"
                    "RecordCashDrop" -> "سحب نقدي (Cash Drop)"
                    "OpenShift" -> "فتح وردية"
                    "CloseActiveShift" -> "إغلاق وردية وجرد أعمى"
                    "AddMedicine" -> "إضافة دواء"
                    "UpdateMedicine" -> "تعديل بيانات دواء"
                    "CreatePrescription" -> "إنشاء وصفة"
                    "StartPrescriptionReview" -> "مراجعة وصفة"
                    "ApprovePrescription" -> "اعتماد وصفة"
                    "RejectPrescription" -> "رفض وصفة"
                    "LoadPrescriptionToCart" -> "تحميل وصفة إلى POS"
                    "ReviewAlert" -> "مراجعة تنبيه"
                    "UnreviewAlert" -> "استعادة تنبيه"
                    "AddOfficeNote" -> "إضافة مذكرة داخلية"
                    "ResetDemo" -> "إعادة ضبط الجلسة التجريبية"
                    else -> actionName
                },
                detailAr = summaryAr,
                referenceId = referenceId,
                outcome = SimAuditOutcome.ALLOWED,
                actorOverride = actorOverride
            )
        }
        return SimulationTransition(
            newState = finalState,
            result = SimActionResult.Accepted(eventId = eventId, summaryAr = summaryAr, referenceId = referenceId),
            event = SimulationEvent(eventId = eventId, actionName = actionName, summaryAr = summaryAr, referenceId = referenceId)
        )
    }

    internal fun reject(
        state: SimulationState,
        eventId: String,
        code: SimErrorCode,
        reasonAr: String
    ): SimulationTransition = SimulationTransition(
        newState = state,
        result = SimActionResult.Rejected(eventId = eventId, code = code, reasonAr = reasonAr),
        event = null
    )

    internal fun rejectWithAudit(
        state: SimulationState,
        eventId: String,
        code: SimErrorCode,
        reasonAr: String,
        categoryAr: String,
        titleAr: String,
        detailAr: String,
        referenceId: String? = null,
        outcome: SimAuditOutcome = SimAuditOutcome.DENIED,
        actorOverride: Pair<String, String>? = null
    ): SimulationTransition {
        // Strictly append to auditEntries & advance nextSequence only; zero business state mutations.
        val audited = SimulationV7Handlers.appendAudit(
            state = state,
            eventId = eventId,
            categoryAr = categoryAr,
            titleAr = titleAr,
            detailAr = detailAr,
            referenceId = referenceId,
            outcome = outcome,
            actorOverride = actorOverride
        )
        return SimulationTransition(
            newState = audited,
            result = SimActionResult.Rejected(eventId = eventId, code = code, reasonAr = reasonAr),
            event = null,
            auditOnlyOnReject = true
        )
    }

    private fun handleCreatePo(state: SimulationState, action: SimulationAction.CreatePurchaseOrder): SimulationTransition {
        val supplier = state.suppliers.firstOrNull { it.id == action.supplierId }
            ?: return reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "المورد غير موجود.")

        if (action.lines.isEmpty()) {
            return reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "يجب إضافة صنف واحد على الأقل لطلب الشراء.")
        }

        val poLines = mutableListOf<SimPurchaseOrderLine>()
        for (req in action.lines) {
            if (state.medicines.none { it.id == req.medicineId }) {
                return reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "أحد الأصناف المختارة غير موجود.")
            }
            if (req.orderedPaidPacks <= 0 || req.orderedFocPacks < 0) {
                return reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "الكمية المطلوبة يجب أن تكون موجبة والبونص غير سالب.")
            }
            if (req.unitCostIqd <= 0) {
                return reject(state, action.eventId, SimErrorCode.INVALID_AMOUNT, "تكلفة الوحدة يجب أن تكون موجبة.")
            }
            if (poLines.any { it.medicineId == req.medicineId }) {
                return reject(state, action.eventId, SimErrorCode.INVALID_STATE_TRANSITION, "تم تكرار الصنف نفسه داخل طلب الشراء.")
            }
            poLines.add(
                SimPurchaseOrderLine(
                    medicineId = req.medicineId,
                    orderedPaidPacks = req.orderedPaidPacks,
                    orderedFocPacks = req.orderedFocPacks,
                    unitCostIqd = req.unitCostIqd
                )
            )
        }

        val poNum = state.nextPoNumber
        val poId = "po_$poNum"
        val poNumber = "PO-2026-$poNum"
        val newPo = SimPurchaseOrder(
            id = poId,
            poNumber = poNumber,
            supplierId = supplier.id,
            dateLabel = state.currentDateLabel,
            status = SimPurchaseOrderStatus.ORDERED,
            lines = poLines,
            note = action.note
        )
        return accept(
            newState = state.copy(
                purchaseOrders = listOf(newPo) + state.purchaseOrders,
                nextPoNumber = poNum + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "CreatePurchaseOrder",
            summaryAr = "تم إنشاء طلب الشراء $poNumber لدى ${supplier.name}.",
            referenceId = poId
        )
    }

    private fun handleCancelPo(state: SimulationState, action: SimulationAction.CancelPurchaseOrder): SimulationTransition {
        val po = state.purchaseOrders.firstOrNull { it.id == action.purchaseOrderId }
            ?: return reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "طلب الشراء غير موجود.")

        if (po.status != SimPurchaseOrderStatus.DRAFT && po.status != SimPurchaseOrderStatus.ORDERED) {
            return reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "لا يمكن إلغاء طلب شراء في حالة ${po.status.labelAr}."
            )
        }

        val updated = state.purchaseOrders.map {
            if (it.id == po.id) it.copy(status = SimPurchaseOrderStatus.CANCELLED) else it
        }
        return accept(
            newState = state.copy(
                purchaseOrders = updated,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "CancelPurchaseOrder",
            summaryAr = "تم إلغاء طلب الشراء ${po.poNumber}.",
            referenceId = po.id
        )
    }

    private fun handleReceiveGoods(state: SimulationState, action: SimulationAction.ReceiveGoods): SimulationTransition {
        val po = state.purchaseOrders.firstOrNull { it.id == action.purchaseOrderId }
            ?: return reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "طلب الشراء غير موجود.")

        if (po.status != SimPurchaseOrderStatus.ORDERED && po.status != SimPurchaseOrderStatus.PARTIALLY_RECEIVED) {
            return reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "لا يمكن استلام بضاعة لطلب شراء بحالة ${po.status.labelAr}."
            )
        }
        if (action.lines.isEmpty()) {
            return reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "يجب تحديد سطر واحد على الأقل للاستلام.")
        }

        val grnNum = state.nextGrnNumber
        val grnId = "grn_$grnNum"
        val grnNumber = "GRN-2026-$grnNum"
        var batchSeq = state.nextBatchNumber
        var seq = state.nextSequence

        val poLineMap = po.lines.associateBy { it.medicineId }.toMutableMap()
        val newBatches = mutableListOf<SimBatch>()
        val newMovements = mutableListOf<SimStockMovement>()
        val grnLines = mutableListOf<SimGoodsReceiptLine>()

        for (req in action.lines) {
            val poLine = poLineMap[req.medicineId]
                ?: return reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "أحد الأصناف غير موجود ضمن طلب الشراء.")

            if (req.receivedPaidPacks < 0 || req.receivedFocPacks < 0 || (req.receivedPaidPacks + req.receivedFocPacks) <= 0) {
                return reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "الكمية المستلمة يجب أن تكون موجبة.")
            }
            if (req.receivedPaidPacks > poLine.remainingPaidPacks || req.receivedFocPacks > poLine.remainingFocPacks) {
                return reject(
                    state,
                    action.eventId,
                    SimErrorCode.OVER_RECEIVE_NOT_ALLOWED,
                    "الكمية المستلمة تتجاوز الكمية المتبقية في ${po.poNumber}."
                )
            }
            if (req.batchNumber.isBlank()) {
                return reject(state, action.eventId, SimErrorCode.INVALID_STATE_TRANSITION, "رقم الدفعة مطلوب عند الاستلام.")
            }

            val totalQty = req.receivedPaidPacks + req.receivedFocPacks
            val effectiveCost = SimulationCalculators.effectiveUnitCostAfterFoc(
                paidQty = req.receivedPaidPacks,
                focQty = req.receivedFocPacks,
                nominalUnitCostIqd = poLine.unitCostIqd
            )
            val status = when {
                req.daysToExpiry <= 0 -> SimBatchStatus.EXPIRED
                req.daysToExpiry <= SimulationSeedData.NEAR_EXPIRY_THRESHOLD_DAYS -> SimBatchStatus.NEAR_EXPIRY
                else -> SimBatchStatus.AVAILABLE
            }
            val batchId = "bat_${batchSeq++}"
            val batch = SimBatch(
                id = batchId,
                batchNumber = req.batchNumber.trim(),
                medicineId = req.medicineId,
                expiryDateLabel = req.expiryDateLabel,
                daysToExpiry = req.daysToExpiry,
                status = status,
                availableQty = if (status == SimBatchStatus.EXPIRED) 0 else totalQty,
                reservedQty = 0,
                damagedQty = 0,
                isolatedQty = if (status == SimBatchStatus.EXPIRED) totalQty else 0,
                unitCostIqd = effectiveCost,
                sourceGrnId = grnId
            )
            newBatches.add(batch)
            newMovements.add(
                SimStockMovement(
                    id = "mov_$seq",
                    eventId = action.eventId,
                    type = SimStockMovementType.GRN_IN,
                    medicineId = req.medicineId,
                    batchId = batch.id,
                    batchNumber = batch.batchNumber,
                    quantityDelta = totalQty,
                    referenceId = grnId,
                    note = "استلام $grnNumber (مدفوع ${req.receivedPaidPacks} + بونص ${req.receivedFocPacks})",
                    sequence = seq++
                )
            )
            grnLines.add(
                SimGoodsReceiptLine(
                    medicineId = req.medicineId,
                    batchId = batch.id,
                    batchNumber = batch.batchNumber,
                    expiryDateLabel = req.expiryDateLabel,
                    daysToExpiry = req.daysToExpiry,
                    receivedPaidPacks = req.receivedPaidPacks,
                    receivedFocPacks = req.receivedFocPacks,
                    nominalUnitCostIqd = poLine.unitCostIqd,
                    effectiveUnitCostIqd = effectiveCost
                )
            )
            poLineMap[req.medicineId] = poLine.copy(
                receivedPaidPacks = poLine.receivedPaidPacks + req.receivedPaidPacks,
                receivedFocPacks = poLine.receivedFocPacks + req.receivedFocPacks
            )
        }

        val updatedLines = po.lines.map { poLineMap.getValue(it.medicineId) }
        val updatedPo = po.copy(
            lines = updatedLines,
            status = if (updatedLines.all { it.remainingPaidPacks == 0 && it.remainingFocPacks == 0 }) {
                SimPurchaseOrderStatus.RECEIVED
            } else {
                SimPurchaseOrderStatus.PARTIALLY_RECEIVED
            }
        )
        val grn = SimGoodsReceipt(
            id = grnId,
            grnNumber = grnNumber,
            purchaseOrderId = po.id,
            supplierId = po.supplierId,
            dateLabel = state.currentDateLabel,
            lines = grnLines,
            eventId = action.eventId
        )

        return accept(
            newState = state.copy(
                batches = state.batches + newBatches,
                stockMovements = state.stockMovements + newMovements,
                purchaseOrders = state.purchaseOrders.map { if (it.id == po.id) updatedPo else it },
                goodsReceipts = listOf(grn) + state.goodsReceipts,
                nextGrnNumber = grnNum + 1,
                nextBatchNumber = batchSeq,
                nextSequence = seq,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "ReceiveGoods",
            summaryAr = "تم استلام $grnNumber للطلب ${po.poNumber} وإضافة ${grnLines.sumOf { it.totalReceivedPacks }} علبة للمخزون.",
            referenceId = grnId
        )
    }

    private fun handleInvoicePo(state: SimulationState, action: SimulationAction.InvoicePurchaseOrder): SimulationTransition {
        val po = state.purchaseOrders.firstOrNull { it.id == action.purchaseOrderId }
            ?: return reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "طلب الشراء غير موجود.")

        if (po.status != SimPurchaseOrderStatus.RECEIVED) {
            return reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "يمكن فوترة طلب الشراء المستلم بالكامل فقط."
            )
        }

        val amount = po.totalOrderedCostIqd
        val seq = state.nextSequence
        val entry = SimFinancialEntry(
            id = "fin_$seq",
            eventId = action.eventId,
            type = SimFinancialEntryType.SUPPLIER_INVOICE,
            amountIqd = amount,
            referenceId = po.id,
            supplierId = po.supplierId,
            isLiveToday = true,
            note = "فاتورة مورد لطلب ${po.poNumber}"
        )
        return accept(
            newState = state.copy(
                purchaseOrders = state.purchaseOrders.map {
                    if (it.id == po.id) it.copy(status = SimPurchaseOrderStatus.INVOICED) else it
                },
                financialEntries = state.financialEntries + entry,
                nextSequence = seq + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "InvoicePurchaseOrder",
            summaryAr = "تم تسجيل فاتورة المورد للطلب ${po.poNumber} بقيمة ${SimulationCalculators.formatIqd(amount)}.",
            referenceId = po.id
        )
    }

    private fun handleQuarantineBatch(state: SimulationState, action: SimulationAction.QuarantineBatchQuantity): SimulationTransition {
        val batch = state.batches.firstOrNull { it.id == action.batchId }
            ?: return reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الدفعة غير موجودة.")
        if (action.quantity <= 0) {
            return reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "كمية العزل يجب أن تكون موجبة.")
        }
        if (action.quantity > batch.availableQty) {
            return reject(state, action.eventId, SimErrorCode.INSUFFICIENT_SELLABLE_STOCK, "الكمية المطلوب عزلها تتجاوز المتاح في الدفعة.")
        }

        val newAvail = batch.availableQty - action.quantity
        val newIsolated = batch.isolatedQty + action.quantity
        val newStatus = if (newAvail == 0 && batch.reservedQty == 0) SimBatchStatus.QUARANTINED else batch.status
        val seq = state.nextSequence
        val updatedBatch = batch.copy(availableQty = newAvail, isolatedQty = newIsolated, status = newStatus)
        val movement = SimStockMovement(
            id = "mov_$seq",
            eventId = action.eventId,
            type = SimStockMovementType.QUARANTINE_MOVE,
            medicineId = batch.medicineId,
            batchId = batch.id,
            batchNumber = batch.batchNumber,
            quantityDelta = -action.quantity,
            referenceId = batch.id,
            note = action.reason.ifBlank { "عزل جودة يدوي" },
            sequence = seq
        )
        val alert = SimAlert(
            id = "alt_q_$seq",
            title = "عزل كمية من الدفعة ${batch.batchNumber}",
            description = "تم عزل ${action.quantity} وحدة إلى المحجور — السبب: ${action.reason.ifBlank { "مراجعة جودة" }}.",
            severity = SimAlertSeverity.WARNING,
            relatedSectionId = "sec_03",
            referenceId = batch.id
        )
        return accept(
            newState = state.copy(
                batches = state.batches.map { if (it.id == batch.id) updatedBatch else it },
                stockMovements = state.stockMovements + movement,
                customAlerts = listOf(alert) + state.customAlerts,
                nextSequence = seq + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "QuarantineBatchQuantity",
            summaryAr = "تم عزل ${action.quantity} من الدفعة ${batch.batchNumber}.",
            referenceId = batch.id
        )
    }

    private fun handleMarkDamaged(state: SimulationState, action: SimulationAction.MarkBatchDamaged): SimulationTransition {
        val batch = state.batches.firstOrNull { it.id == action.batchId }
            ?: return reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الدفعة غير موجودة.")
        if (action.quantity <= 0) {
            return reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "الكمية التالفة يجب أن تكون موجبة.")
        }
        if (action.quantity > batch.availableQty) {
            return reject(state, action.eventId, SimErrorCode.INSUFFICIENT_SELLABLE_STOCK, "الكمية التالفة تتجاوز المتاح في الدفعة.")
        }

        val newAvail = batch.availableQty - action.quantity
        val newDamaged = batch.damagedQty + action.quantity
        val newStatus = if (newAvail == 0 && batch.reservedQty == 0) SimBatchStatus.DAMAGED_ISOLATED else batch.status
        val seq = state.nextSequence
        val updatedBatch = batch.copy(availableQty = newAvail, damagedQty = newDamaged, status = newStatus)
        val movement = SimStockMovement(
            id = "mov_$seq",
            eventId = action.eventId,
            type = SimStockMovementType.DAMAGE_MOVE,
            medicineId = batch.medicineId,
            batchId = batch.id,
            batchNumber = batch.batchNumber,
            quantityDelta = -action.quantity,
            referenceId = batch.id,
            note = action.reason.ifBlank { "تسجيل تلف" },
            sequence = seq
        )
        return accept(
            newState = state.copy(
                batches = state.batches.map { if (it.id == batch.id) updatedBatch else it },
                stockMovements = state.stockMovements + movement,
                nextSequence = seq + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "MarkBatchDamaged",
            summaryAr = "تم تسجيل تلف ${action.quantity} من الدفعة ${batch.batchNumber}.",
            referenceId = batch.id
        )
    }

    private fun handleReleaseBatch(state: SimulationState, action: SimulationAction.ReleaseBatchFromQuarantine): SimulationTransition {
        val batch = state.batches.firstOrNull { it.id == action.batchId }
            ?: return reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الدفعة غير موجودة.")
        if (batch.daysToExpiry <= 0 || batch.status == SimBatchStatus.EXPIRED) {
            return reject(state, action.eventId, SimErrorCode.INVALID_STATE_TRANSITION, "لا يمكن إفراج دفعة منتهية الصلاحية إلى المتاح.")
        }
        if (action.quantity <= 0) {
            return reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "الكمية المطلوب إفراجها يجب أن تكون موجبة.")
        }
        if (action.quantity > batch.isolatedQty) {
            return reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "الكمية تتجاوز الرصيد المعزول في الدفعة.")
        }

        val restoredStatus = if (batch.daysToExpiry <= SimulationSeedData.NEAR_EXPIRY_THRESHOLD_DAYS) {
            SimBatchStatus.NEAR_EXPIRY
        } else {
            SimBatchStatus.AVAILABLE
        }
        val seq = state.nextSequence
        val updatedBatch = batch.copy(
            availableQty = batch.availableQty + action.quantity,
            isolatedQty = batch.isolatedQty - action.quantity,
            status = restoredStatus
        )
        val movement = SimStockMovement(
            id = "mov_$seq",
            eventId = action.eventId,
            type = SimStockMovementType.RELEASE_TO_AVAILABLE,
            medicineId = batch.medicineId,
            batchId = batch.id,
            batchNumber = batch.batchNumber,
            quantityDelta = action.quantity,
            referenceId = batch.id,
            note = action.note.ifBlank { "إفراج جودة إلى المتاح" },
            sequence = seq
        )
        return accept(
            newState = state.copy(
                batches = state.batches.map { if (it.id == batch.id) updatedBatch else it },
                stockMovements = state.stockMovements + movement,
                nextSequence = seq + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "ReleaseBatchFromQuarantine",
            summaryAr = "تم إفراج ${action.quantity} من الدفعة ${batch.batchNumber} إلى المتاح.",
            referenceId = batch.id
        )
    }

    private fun handleAddMedicine(state: SimulationState, action: SimulationAction.AddMedicine): SimulationTransition {
        val trade = action.tradeName.trim()
        val generic = action.genericName.trim()
        val strength = action.strength.trim()
        if (trade.isEmpty() || generic.isEmpty() || strength.isEmpty()) {
            return reject(state, action.eventId, SimErrorCode.INVALID_STATE_TRANSITION, "الاسم التجاري والعلمي والتركيز حقول مطلوبة.")
        }
        if (action.salePriceIqd <= 0) {
            return reject(state, action.eventId, SimErrorCode.INVALID_AMOUNT, "سعر البيع يجب أن يكون أكبر من صفر.")
        }
        if (action.midPerPack <= 0 || action.basePerMid <= 0) {
            return reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "معاملات التعبئة يجب أن تكون موجبة.")
        }
        if (action.reorderLevelPacks < 0) {
            return reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "حد إعادة الطلب لا يمكن أن يكون سالباً.")
        }
        if (state.medicines.any { it.tradeName.equals(trade, ignoreCase = true) }) {
            return reject(state, action.eventId, SimErrorCode.INVALID_STATE_TRANSITION, "يوجد صنف مسجل مسبقاً بنفس الاسم التجاري.")
        }

        val num = state.nextMedicineNumber
        val medId = "med_${num.toString().padStart(2, '0')}"
        val newMed = SimMedicine(
            id = medId,
            tradeName = trade,
            genericName = generic,
            strength = strength,
            category = action.category,
            salePriceIqd = action.salePriceIqd,
            requiresPrescription = action.requiresPrescription,
            unitSpec = SimUnitSpec(
                packName = action.packName.trim().ifEmpty { "علبة" },
                midUnitName = action.midUnitName.trim().ifEmpty { "شريط" },
                baseUnitName = action.baseUnitName.trim().ifEmpty { "حبة" },
                midPerPack = action.midPerPack,
                basePerMid = action.basePerMid
            ),
            alternativeIds = emptyList(),
            reorderLevelPacks = action.reorderLevelPacks
        )
        return accept(
            newState = state.copy(
                medicines = listOf(newMed) + state.medicines,
                nextMedicineNumber = num + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "AddMedicine",
            summaryAr = "تمت إضافة الصنف التجريبي $trade إلى الدليل الدوائي.",
            referenceId = medId
        )
    }

    private fun handleUpdateMedicine(state: SimulationState, action: SimulationAction.UpdateMedicine): SimulationTransition {
        val existing = state.medicines.firstOrNull { it.id == action.medicineId }
            ?: return reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الصنف غير موجود.")
        val trade = action.tradeName.trim()
        val generic = action.genericName.trim()
        val strength = action.strength.trim()
        if (trade.isEmpty() || generic.isEmpty() || strength.isEmpty()) {
            return reject(state, action.eventId, SimErrorCode.INVALID_STATE_TRANSITION, "الاسم التجاري والعلمي والتركيز حقول مطلوبة.")
        }
        if (action.salePriceIqd <= 0) {
            return reject(state, action.eventId, SimErrorCode.INVALID_AMOUNT, "سعر البيع يجب أن يكون أكبر من صفر.")
        }
        if (action.reorderLevelPacks < 0) {
            return reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "حد إعادة الطلب لا يمكن أن يكون سالباً.")
        }
        if (state.medicines.any { it.id != existing.id && it.tradeName.equals(trade, ignoreCase = true) }) {
            return reject(state, action.eventId, SimErrorCode.INVALID_STATE_TRANSITION, "الاسم التجاري مستخدم لصنف آخر بالفعل.")
        }

        val updated = existing.copy(
            tradeName = trade,
            genericName = generic,
            strength = strength,
            category = action.category,
            salePriceIqd = action.salePriceIqd,
            requiresPrescription = action.requiresPrescription,
            reorderLevelPacks = action.reorderLevelPacks
        )
        return accept(
            newState = state.copy(
                medicines = state.medicines.map { if (it.id == existing.id) updated else it },
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "UpdateMedicine",
            summaryAr = "تم تحديث بيانات الصنف $trade.",
            referenceId = updated.id
        )
    }

    private fun handleAddOfficeNote(state: SimulationState, action: SimulationAction.AddOfficeNote): SimulationTransition {
        val title = action.title.trim()
        val body = action.body.trim()
        if (title.isEmpty() || body.isEmpty()) {
            return reject(state, action.eventId, SimErrorCode.INVALID_STATE_TRANSITION, "عنوان الملاحظة ومحتواها مطلوبان.")
        }
        val num = state.nextOfficeNoteNumber
        val noteId = "note_$num"
        val noteNumber = "MEMO-DEMO-$num"
        val note = SimOfficeNote(
            id = noteId,
            noteNumber = noteNumber,
            title = title,
            body = body,
            categoryLabel = action.categoryLabel.trim().ifEmpty { "مذكرة تشغيلية" },
            relatedDocRef = action.relatedDocRef?.trim()?.ifEmpty { null },
            dateLabel = state.currentDateLabel,
            status = "مكتمل"
        )
        return accept(
            newState = state.copy(
                officeNotes = listOf(note) + state.officeNotes,
                nextOfficeNoteNumber = num + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "AddOfficeNote",
            summaryAr = "تمت إضافة المذكرة التشغيلية $noteNumber.",
            referenceId = noteId
        )
    }
}
