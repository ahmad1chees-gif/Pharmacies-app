package com.example.simulation.engine

import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimAuditEntry
import com.example.simulation.model.SimAuditOutcome
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimStockMovement
import com.example.simulation.model.SimStockMovementType
import com.example.simulation.model.SimSupplier
import com.example.simulation.model.SimulationState
import com.example.simulation.seed.SimulationSeedData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure atomic handlers for V7 Customer-Facing Prototype Alignment.
 * Strictly in-memory demo actions — zero production auth, cloud sync, or permanent persistence.
 */
internal object SimulationV7Handlers {

    const val DEMO_PIN_HINT = "1234"

    fun currentTimeLabel(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    /**
     * Resolves the active session actor STRICTLY by matching [SimulationState.activeDemoUserId].
     * Never falls back to OWNER or the first staff member so missing/corrupt IDs cannot escalate privileges.
     */
    fun activeActor(state: SimulationState): Pair<String, String> {
        val member = SimulationPermissionGuard.resolveStaffMemberStrict(state)
        return if (member != null) {
            member.fullName to member.roleTitle
        } else {
            "مستخدم غير معروف" to "غير مصنف"
        }
    }

    fun appendAudit(
        state: SimulationState,
        eventId: String,
        categoryAr: String,
        titleAr: String,
        detailAr: String,
        referenceId: String? = null,
        outcome: SimAuditOutcome = SimAuditOutcome.ALLOWED,
        actorOverride: Pair<String, String>? = null
    ): SimulationState {
        val (actorName, actorRole) = actorOverride ?: activeActor(state)
        val seq = state.nextSequence
        val entry = SimAuditEntry(
            id = "aud_$seq",
            eventId = eventId,
            sequence = seq,
            dateLabel = state.currentDateLabel,
            actorName = actorName,
            actorRole = actorRole,
            categoryAr = categoryAr,
            titleAr = titleAr,
            detailAr = detailAr,
            referenceId = referenceId,
            outcome = outcome,
            timestampLabel = currentTimeLabel()
        )
        return state.copy(
            auditEntries = listOf(entry) + state.auditEntries.take(199),
            nextSequence = seq + 1
        )
    }

    fun switchDemoUser(
        state: SimulationState,
        action: SimulationAction.SwitchDemoUser
    ): SimulationTransition {
        val target = state.staffMembers.firstOrNull { it.id == action.staffId }
            ?: return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.ENTITY_NOT_FOUND,
                reasonAr = "الموظف المختار غير موجود في دليل الجلسة.",
                categoryAr = "الدخول والأدوار",
                titleAr = "محاولة تبديل لمستخدم غير موجود",
                detailAr = "تم رفض تبديل الجلسة لعدم تطابق المعرّف المطلوب مع دليل الموظفين.",
                outcome = SimAuditOutcome.FAILED
            )
        val trimmedPin = action.demoPin.trim()
        if (trimmedPin.isEmpty()) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_STATE_TRANSITION,
                reasonAr = "رمز PIN التجريبي مطلوب لتبديل الجلسة.",
                categoryAr = "الدخول والأدوار",
                titleAr = "رفض تبديل المستخدم التجريبي",
                detailAr = "تم رفض محاولة التبديل إلى (${target.roleTitle}) لعدم إدخال رمز PIN التجريبي.",
                referenceId = target.code,
                outcome = SimAuditOutcome.DENIED
            )
        }
        if (trimmedPin != DEMO_PIN_HINT) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_STATE_TRANSITION,
                reasonAr = "رمز PIN التجريبي غير صحيح.",
                categoryAr = "الدخول والأدوار",
                titleAr = "رفض تبديل المستخدم التجريبي",
                detailAr = "تم رفض محاولة التبديل إلى (${target.roleTitle}) بسبب رمز تحقق غير صالح.",
                referenceId = target.code,
                outcome = SimAuditOutcome.DENIED
            )
        }
        val previousActor = activeActor(state)
        val nextState = state.copy(
            activeDemoUserId = target.id,
            processedEventIds = state.processedEventIds + action.eventId
        )
        val audited = appendAudit(
            state = nextState,
            eventId = action.eventId,
            categoryAr = "الدخول والأدوار",
            titleAr = "تبديل المستخدم التجريبي",
            detailAr = "تم التبديل من ${previousActor.first.substringBefore(" (")} (${previousActor.second}) إلى ${target.fullName} (${target.roleTitle})",
            referenceId = target.code,
            outcome = SimAuditOutcome.ALLOWED,
            actorOverride = previousActor
        )
        return SimulationReducer.accept(
            newState = audited,
            eventId = action.eventId,
            actionName = "SwitchDemoUser",
            summaryAr = "تم تفعيل الجلسة التجريبية باسم ${target.fullName} (${target.roleTitle}).",
            referenceId = target.id
        )
    }

    fun applyStocktakeAdjustment(
        state: SimulationState,
        action: SimulationAction.ApplyStocktakeAdjustment
    ): SimulationTransition {
        val batch = state.batches.firstOrNull { it.id == action.batchId }
            ?: return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.ENTITY_NOT_FOUND,
                "الدفعة المحددة غير موجودة."
            )
        if (action.countedAvailableQty < 0) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_QUANTITY,
                "الكمية الفعلية المعدودة لا يمكن أن تكون سالبة."
            )
        }
        val delta = action.countedAvailableQty - batch.availableQty
        if (delta == 0) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "الكمية المعدودة مطابقة تماماً للرصيد المسجل — لا حاجة لتسوية."
            )
        }
        val newStatus = when {
            batch.status == SimBatchStatus.EXPIRED -> SimBatchStatus.EXPIRED
            action.countedAvailableQty > 0 && batch.daysToExpiry > 0 -> {
                if (batch.daysToExpiry <= SimulationSeedData.NEAR_EXPIRY_THRESHOLD_DAYS) {
                    SimBatchStatus.NEAR_EXPIRY
                } else {
                    SimBatchStatus.AVAILABLE
                }
            }
            else -> batch.status
        }
        val reasonText = action.reason.trim().ifEmpty { "تسوية جرد رفوف تجريبي" }
        val seq = state.nextSequence
        val updatedBatch = batch.copy(
            availableQty = action.countedAvailableQty,
            status = newStatus
        )
        val movement = SimStockMovement(
            id = "mov_$seq",
            eventId = action.eventId,
            type = SimStockMovementType.STOCKTAKE_ADJUST,
            medicineId = batch.medicineId,
            batchId = batch.id,
            batchNumber = batch.batchNumber,
            quantityDelta = delta,
            referenceId = batch.batchNumber,
            note = "$reasonText (قبل: ${batch.availableQty} ← بعد: ${action.countedAvailableQty})",
            sequence = seq
        )
        val nextState = state.copy(
            batches = state.batches.map { if (it.id == batch.id) updatedBatch else it },
            stockMovements = state.stockMovements + movement,
            nextSequence = seq + 1,
            processedEventIds = state.processedEventIds + action.eventId
        )
        val signed = if (delta > 0) "+$delta" else delta.toString()
        val audited = appendAudit(
            state = nextState,
            eventId = action.eventId,
            categoryAr = "جرد المخزون",
            titleAr = "تسوية جرد الدفعة ${batch.batchNumber}",
            detailAr = "الرصيد المتاح: ${batch.availableQty} ← ${action.countedAvailableQty} (الفرق: $signed) — $reasonText",
            referenceId = batch.batchNumber
        )
        return SimulationReducer.accept(
            newState = audited,
            eventId = action.eventId,
            actionName = "ApplyStocktakeAdjustment",
            summaryAr = "تمت تسوية جرد الدفعة ${batch.batchNumber} (الفرق: $signed علبة).",
            referenceId = batch.id
        )
    }

    fun addSupplier(
        state: SimulationState,
        action: SimulationAction.AddSupplier
    ): SimulationTransition {
        val name = action.name.trim()
        val city = action.city.trim().ifEmpty { "بغداد" }
        val focus = action.categoryFocus.trim().ifEmpty { "أدوية ومستلزمات عامة" }
        if (name.isEmpty()) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "اسم المورد أو المذخر مطلوب."
            )
        }
        if (action.leadTimeDays !in 1..30) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_QUANTITY,
                "مدة التوريد يجب أن تكون بين 1 و30 يوماً."
            )
        }
        if (state.suppliers.any { it.name.equals(name, ignoreCase = true) }) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "يوجد مورد مسجل مسبقاً بنفس الاسم."
            )
        }
        val supNum = state.nextSupplierNumber
        val supId = "sup_${supNum.toString().padStart(2, '0')}"
        val newSup = SimSupplier(
            id = supId,
            name = name,
            city = city,
            leadTimeDays = action.leadTimeDays,
            categoryFocus = focus
        )
        val nextState = state.copy(
            suppliers = state.suppliers + newSup,
            nextSupplierNumber = supNum + 1,
            processedEventIds = state.processedEventIds + action.eventId
        )
        val audited = appendAudit(
            state = nextState,
            eventId = action.eventId,
            categoryAr = "المشتريات والموردون",
            titleAr = "إضافة مورد تجريبي",
            detailAr = "$name — $city (توريد ${action.leadTimeDays} يوم)",
            referenceId = name
        )
        return SimulationReducer.accept(
            newState = audited,
            eventId = action.eventId,
            actionName = "AddSupplier",
            summaryAr = "تمت إضافة المورد التجريبي $name.",
            referenceId = supId
        )
    }

    fun createSupplierReturn(
        state: SimulationState,
        action: SimulationAction.CreateSupplierReturn
    ): SimulationTransition {
        val supplier = state.suppliers.firstOrNull { it.id == action.supplierId }
            ?: return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.ENTITY_NOT_FOUND,
                "المورد المحدد غير موجود."
            )
        val batch = state.batches.firstOrNull { it.id == action.batchId }
            ?: return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.ENTITY_NOT_FOUND,
                "الدفعة المحددة غير موجودة."
            )
        if (action.quantity <= 0) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_QUANTITY,
                "كمية الإرجاع للمورد يجب أن تكون موجبة."
            )
        }
        val bucketQty = if (action.fromIsolated) batch.isolatedQty else batch.availableQty
        if (action.quantity > bucketQty) {
            val label = if (action.fromIsolated) "المعزول" else "المتاح"
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INSUFFICIENT_SELLABLE_STOCK,
                "كمية الإرجاع تتجاوز الرصيد $label المتوفر في الدفعة ($bucketQty)."
            )
        }
        val reason = action.reason.trim().ifEmpty { "إرجاع دفعة للمورد" }
        val updatedBatch = if (action.fromIsolated) {
            batch.copy(isolatedQty = batch.isolatedQty - action.quantity)
        } else {
            batch.copy(availableQty = batch.availableQty - action.quantity)
        }
        val creditValue = action.quantity * batch.unitCostIqd
        val seq = state.nextSequence
        val mov = SimStockMovement(
            id = "mov_$seq",
            eventId = action.eventId,
            type = SimStockMovementType.SUPPLIER_RETURN_OUT,
            medicineId = batch.medicineId,
            batchId = batch.id,
            batchNumber = batch.batchNumber,
            quantityDelta = -action.quantity,
            referenceId = supplier.name,
            note = "مرتجع إلى ${supplier.name} — $reason",
            sequence = seq
        )
        val fin = SimFinancialEntry(
            id = "fin_${seq + 1}",
            eventId = action.eventId,
            type = SimFinancialEntryType.SUPPLIER_RETURN_CREDIT,
            amountIqd = creditValue,
            referenceId = batch.batchNumber,
            supplierId = supplier.id,
            shiftId = state.activeShiftId,
            isLiveToday = true,
            note = "إشعار دائن مرتجع دفعة ${batch.batchNumber} إلى ${supplier.name} — $reason"
        )
        val nextState = state.copy(
            batches = state.batches.map { if (it.id == batch.id) updatedBatch else it },
            stockMovements = state.stockMovements + mov,
            financialEntries = state.financialEntries + fin,
            nextSequence = seq + 2,
            processedEventIds = state.processedEventIds + action.eventId
        )
        val audited = appendAudit(
            state = nextState,
            eventId = action.eventId,
            categoryAr = "مرتجعات الموردين",
            titleAr = "مرتجع دفعة ${batch.batchNumber} إلى مورد",
            detailAr = "المورد: ${supplier.name} • الكمية: ${action.quantity} • قيمة الإشعار الدائن: ${SimulationCalculators.formatIqd(creditValue)}",
            referenceId = batch.batchNumber
        )
        return SimulationReducer.accept(
            newState = audited,
            eventId = action.eventId,
            actionName = "CreateSupplierReturn",
            summaryAr = "تم تسجيل مرتجع ${action.quantity} علبة إلى ${supplier.name} بقيمة دائن ${SimulationCalculators.formatIqd(creditValue)}.",
            referenceId = fin.id
        )
    }
}
