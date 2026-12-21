package com.example.simulation.engine

import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimCartLine
import com.example.simulation.model.SimDemoExpense
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimPrescription
import com.example.simulation.model.SimPrescriptionLine
import com.example.simulation.model.SimPrescriptionStatus
import com.example.simulation.model.SimulationState

/**
 * Pure atomic handlers for Phase R4:
 * - Prescriptions lifecycle (NEW -> UNDER_REVIEW -> APPROVED -> DISPENSED via POS, or REJECTED).
 * - Approving a prescription NEVER deducts inventory directly; stock is reduced only by POS sale.
 * - Demo operating expenses stored separately in [SimulationState.demoExpenses].
 */
internal object SimulationClinicalFinanceHandlers {

    fun createPrescription(
        state: SimulationState,
        action: SimulationAction.CreatePrescription
    ): SimulationTransition {
        val patient = action.patientAlias.trim()
        val doctor = action.doctorName.trim()
        if (patient.isEmpty() || doctor.isEmpty()) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "اسم المريض الافتراضي واسم الطبيب مطلوبان."
            )
        }
        if (action.lines.isEmpty()) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_QUANTITY,
                "يجب إضافة دواء واحد على الأقل إلى الوصفة."
            )
        }

        val rxLines = mutableListOf<SimPrescriptionLine>()
        for (req in action.lines) {
            if (state.medicines.none { it.id == req.medicineId }) {
                return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.ENTITY_NOT_FOUND,
                    "الصنف غير موجود في الدليل الدوائي: ${req.medicineId}"
                )
            }
            if (req.quantityPacks <= 0) {
                return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.INVALID_QUANTITY,
                    "كمية الدواء الموصوف يجب أن تكون أكبر من صفر."
                )
            }
            if (rxLines.any { it.medicineId == req.medicineId }) {
                return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.INVALID_STATE_TRANSITION,
                    "لا يمكن تكرار نفس الصنف داخل الوصفة."
                )
            }
            rxLines.add(
                SimPrescriptionLine(
                    medicineId = req.medicineId,
                    quantityPacks = req.quantityPacks,
                    dosageInstructions = req.dosageInstructions.trim().ifEmpty { "حسب إرشادات الطبيب الافتراضية" }
                )
            )
        }

        val num = state.nextPrescriptionNumber
        val rxId = "rx_$num"
        val rxNumber = "RX-2026-$num"
        val rx = SimPrescription(
            id = rxId,
            rxNumber = rxNumber,
            patientAlias = patient,
            patientAgeLabel = action.patientAgeLabel.trim().ifEmpty { "غير محدد" },
            doctorName = doctor,
            clinicName = action.clinicName.trim().ifEmpty { "عيادة افتراضية" },
            dateLabel = state.currentDateLabel,
            status = SimPrescriptionStatus.NEW,
            lines = rxLines,
            reviewNote = action.note.trim()
        )
        return SimulationReducer.accept(
            newState = state.copy(
                prescriptions = listOf(rx) + state.prescriptions,
                nextPrescriptionNumber = num + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "CreatePrescription",
            summaryAr = "تم تسجيل الوصفة الافتراضية $rxNumber بحالة جديدة.",
            referenceId = rxId
        )
    }

    fun startReview(
        state: SimulationState,
        action: SimulationAction.StartPrescriptionReview
    ): SimulationTransition {
        val rx = state.prescriptions.firstOrNull { it.id == action.prescriptionId }
            ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الوصفة غير موجودة.")
        if (rx.status != SimPrescriptionStatus.NEW) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "يمكن بدء المراجعة للوصفات الجديدة فقط (الحالة الحالية: ${rx.status.labelAr})."
            )
        }
        val updated = rx.copy(status = SimPrescriptionStatus.UNDER_REVIEW)
        return SimulationReducer.accept(
            newState = state.copy(
                prescriptions = state.prescriptions.map { if (it.id == rx.id) updated else it },
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "StartPrescriptionReview",
            summaryAr = "تم نقل الوصفة ${rx.rxNumber} إلى قيد المراجعة.",
            referenceId = rx.id
        )
    }

    fun approvePrescription(
        state: SimulationState,
        action: SimulationAction.ApprovePrescription
    ): SimulationTransition {
        val rx = state.prescriptions.firstOrNull { it.id == action.prescriptionId }
            ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الوصفة غير موجودة.")
        if (rx.status != SimPrescriptionStatus.NEW && rx.status != SimPrescriptionStatus.UNDER_REVIEW) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "لا يمكن اعتماد وصفة في حالة ${rx.status.labelAr}."
            )
        }
        if (rx.lines.isEmpty()) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.INVALID_QUANTITY, "الوصفة لا تحتوي على أدوية.")
        }
        // Strictly does NOT deduct inventory; stock is reduced only during official POS sale.
        val updated = rx.copy(
            status = SimPrescriptionStatus.APPROVED,
            reviewNote = action.reviewNote.trim().ifEmpty { rx.reviewNote.ifEmpty { "تمت المراجعة والموافقة التجريبية — جاهزة للصرف في POS." } }
        )
        return SimulationReducer.accept(
            newState = state.copy(
                prescriptions = state.prescriptions.map { if (it.id == rx.id) updated else it },
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "ApprovePrescription",
            summaryAr = "تم اعتماد الوصفة ${rx.rxNumber} دون خصم مخزون (الصرف عبر POS).",
            referenceId = rx.id
        )
    }

    fun rejectPrescription(
        state: SimulationState,
        action: SimulationAction.RejectPrescription
    ): SimulationTransition {
        val rx = state.prescriptions.firstOrNull { it.id == action.prescriptionId }
            ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الوصفة غير موجودة.")
        if (rx.status == SimPrescriptionStatus.DISPENSED || rx.status == SimPrescriptionStatus.REJECTED) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "لا يمكن رفض وصفة في حالة ${rx.status.labelAr}."
            )
        }
        val reason = action.reason.trim()
        if (reason.isEmpty()) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "يرجى إدخال سبب رفض الوصفة."
            )
        }
        val updated = rx.copy(status = SimPrescriptionStatus.REJECTED, reviewNote = reason)
        val newLinkedId = if (state.linkedPrescriptionId == rx.id) null else state.linkedPrescriptionId
        return SimulationReducer.accept(
            newState = state.copy(
                prescriptions = state.prescriptions.map { if (it.id == rx.id) updated else it },
                linkedPrescriptionId = newLinkedId,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "RejectPrescription",
            summaryAr = "تم رفض الوصفة ${rx.rxNumber}: $reason",
            referenceId = rx.id
        )
    }

    fun loadPrescriptionToCart(
        state: SimulationState,
        action: SimulationAction.LoadPrescriptionToCart
    ): SimulationTransition {
        val rx = state.prescriptions.firstOrNull { it.id == action.prescriptionId }
            ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "الوصفة غير موجودة.")
        if (rx.status != SimPrescriptionStatus.APPROVED) {
            return SimulationReducer.reject(
                state,
                action.eventId,
                SimErrorCode.INVALID_STATE_TRANSITION,
                "يمكن إرسال الوصفات المعتمدة فقط إلى نقطة البيع POS."
            )
        }
        val cartLines = mutableListOf<SimCartLine>()
        for (line in rx.lines) {
            val med = state.medicines.firstOrNull { it.id == line.medicineId }
                ?: return SimulationReducer.reject(state, action.eventId, SimErrorCode.ENTITY_NOT_FOUND, "أحد أدوية الوصفة غير موجود.")
            val sellable = SimulationSelectors.sellableStockFor(state, med.id)
            if (line.quantityPacks > sellable) {
                return SimulationReducer.reject(
                    state,
                    action.eventId,
                    SimErrorCode.INSUFFICIENT_SELLABLE_STOCK,
                    "الرصيد الصالح للبيع للصنف ${med.tradeName} ($sellable) لا يكفي لصرف الوصفة (${line.quantityPacks})."
                )
            }
            cartLines.add(SimCartLine(medicineId = med.id, quantity = line.quantityPacks))
        }
        return SimulationReducer.accept(
            newState = state.copy(
                activeCart = cartLines,
                cartDiscountPercent = 0,
                linkedPrescriptionId = rx.id,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "LoadPrescriptionToCart",
            summaryAr = "تم تحميل أدوية الوصفة ${rx.rxNumber} إلى سلة نقطة البيع POS.",
            referenceId = rx.id
        )
    }

    fun recordDemoExpense(
        state: SimulationState,
        action: SimulationAction.RecordDemoExpense
    ): SimulationTransition {
        val title = action.title.trim()
        if (title.isEmpty()) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.INVALID_STATE_TRANSITION, "وصف المصروف التجريبي مطلوب.")
        }
        if (action.amountIqd <= 0) {
            return SimulationReducer.reject(state, action.eventId, SimErrorCode.INVALID_AMOUNT, "مبلغ المصروف يجب أن يكون أكبر من صفر.")
        }
        val num = state.nextExpenseNumber
        val expId = "exp_$num"
        val expNumber = "EXP-DEMO-$num"
        val expense = SimDemoExpense(
            id = expId,
            expenseNumber = expNumber,
            category = action.category,
            title = title,
            amountIqd = action.amountIqd,
            dateLabel = state.currentDateLabel,
            shiftId = state.activeShiftId,
            note = action.note.trim(),
            eventId = action.eventId
        )
        return SimulationReducer.accept(
            newState = state.copy(
                demoExpenses = listOf(expense) + state.demoExpenses,
                nextExpenseNumber = num + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "RecordDemoExpense",
            summaryAr = "تم تسجيل مصروف تشغيلي تجريبي $expNumber (${SimulationCalculators.formatIqd(action.amountIqd)}).",
            referenceId = expId
        )
    }
}
