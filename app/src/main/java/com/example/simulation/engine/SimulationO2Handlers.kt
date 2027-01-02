package com.example.simulation.engine

import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimAuditOutcome
import com.example.simulation.model.SimCustomer
import com.example.simulation.model.SimDemoExpense
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimExpensePaymentMethod
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimulationState

/**
 * Pure atomic handlers for Phase O2:
 * - Individual customer accounts ([SimCustomer]).
 * - Actual operating expenses (CASH reduces active shift drawer; CARD / BANK_TRANSFER do not).
 * - Shift cash drawer movements (Cash In / Cash Drop with strict overdraft prevention).
 */
internal object SimulationO2Handlers {

    fun addCustomer(
        state: SimulationState,
        action: SimulationAction.AddCustomer
    ): SimulationTransition {
        val fullName = action.fullName.trim()
        if (fullName.isEmpty()) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_STATE_TRANSITION,
                reasonAr = "اسم العميل مطلوب لإنشاء الحساب.",
                categoryAr = "العملاء والذمم",
                titleAr = "رفض إضافة عميل",
                detailAr = "تم رفض إنشاء حساب عميل لأن الاسم فارغ.",
                outcome = SimAuditOutcome.FAILED
            )
        }
        if (action.creditLimitIqd < 0) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_AMOUNT,
                reasonAr = "سقف الذمة لا يمكن أن يكون سالباً.",
                categoryAr = "العملاء والذمم",
                titleAr = "رفض إضافة عميل",
                detailAr = "سقف الذمة المدخل سالب للعميل ($fullName).",
                outcome = SimAuditOutcome.FAILED
            )
        }
        if (state.customers.any { it.fullName.equals(fullName, ignoreCase = true) }) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_STATE_TRANSITION,
                reasonAr = "يوجد حساب عميل مسجل مسبقاً بنفس الاسم.",
                categoryAr = "العملاء والذمم",
                titleAr = "رفض إضافة عميل",
                detailAr = "اسم العميل ($fullName) مكرر في دفتر العملاء.",
                outcome = SimAuditOutcome.FAILED
            )
        }

        val num = state.nextCustomerNumber
        val id = "cust_${num.toString().padStart(2, '0')}"
        val code = "CUST-${num.toString().padStart(3, '0')}"
        val customer = SimCustomer(
            id = id,
            code = code,
            fullName = fullName,
            phone = action.phone.trim(),
            creditLimitIqd = action.creditLimitIqd,
            note = action.note.trim(),
            isActive = true
        )
        return SimulationReducer.accept(
            newState = state.copy(
                customers = state.customers + customer,
                nextCustomerNumber = num + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "AddCustomer",
            summaryAr = "تم إنشاء حساب عميل جديد ($code).",
            referenceId = id
        )
    }

    fun recordOperatingExpense(
        state: SimulationState,
        action: SimulationAction.RecordOperatingExpense
    ): SimulationTransition {
        val title = action.title.trim()
        if (title.isEmpty()) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_STATE_TRANSITION,
                reasonAr = "وصف المصروف مطلوب.",
                categoryAr = "المالية والذمم",
                titleAr = "رفض مصروف تشغيلي",
                detailAr = "تم رفض تسجيل المصروف لأن الوصف فارغ.",
                outcome = SimAuditOutcome.FAILED
            )
        }
        if (action.amountIqd <= 0) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_AMOUNT,
                reasonAr = "مبلغ المصروف يجب أن يكون أكبر من صفر.",
                categoryAr = "المالية والذمم",
                titleAr = "رفض مصروف تشغيلي",
                detailAr = "المبلغ غير صالح للمصروف ($title).",
                outcome = SimAuditOutcome.FAILED
            )
        }

        val activeShiftId = state.activeShiftId
        if (action.paymentMethod == SimExpensePaymentMethod.CASH) {
            if (activeShiftId == null) {
                return SimulationReducer.rejectWithAudit(
                    state = state,
                    eventId = action.eventId,
                    code = SimErrorCode.NO_ACTIVE_SHIFT,
                    reasonAr = "لا توجد وردية مفتوحة لخصم مصروف نقدي من الصندوق.",
                    categoryAr = "المالية والذمم",
                    titleAr = "رفض مصروف نقدي",
                    detailAr = "محاولة تسجيل مصروف نقدي ($title) دون وردية نشطة.",
                    outcome = SimAuditOutcome.FAILED
                )
            }
            val expectedCash = SimulationSelectors.shiftExpectedCashIqd(state, activeShiftId)
            if (action.amountIqd > expectedCash) {
                return SimulationReducer.rejectWithAudit(
                    state = state,
                    eventId = action.eventId,
                    code = SimErrorCode.NEGATIVE_RESULT_PREVENTED,
                    reasonAr = "مبلغ المصروف النقدي (${SimulationCalculators.formatIqd(action.amountIqd)}) يتجاوز النقد المتاح في الصندوق (${SimulationCalculators.formatIqd(expectedCash)}).",
                    categoryAr = "المالية والذمم",
                    titleAr = "رفض مصروف نقدي",
                    detailAr = "محاولة خصم مصروف ($title) أكبر من النقد المتاح في الصندوق.",
                    outcome = SimAuditOutcome.FAILED
                )
            }
        }

        val (actorName, actorRole) = SimulationV7Handlers.activeActor(state)
        val timeLabel = SimulationV7Handlers.currentTimeLabel()
        val expNum = state.nextExpenseNumber
        val expId = "exp_$expNum"
        val expNumber = "EXP-OP-$expNum"
        val seq = state.nextSequence
        val entryType = if (action.paymentMethod.affectsCashDrawer) {
            SimFinancialEntryType.OPERATING_EXPENSE_CASH
        } else {
            SimFinancialEntryType.OPERATING_EXPENSE_NON_CASH
        }
        val cleanNote = action.note.trim()

        val expense = SimDemoExpense(
            id = expId,
            expenseNumber = expNumber,
            category = action.category,
            title = title,
            amountIqd = action.amountIqd,
            dateLabel = state.currentDateLabel,
            shiftId = activeShiftId,
            note = cleanNote,
            eventId = action.eventId,
            paymentMethod = action.paymentMethod,
            actorName = actorName,
            actorRole = actorRole,
            timestampLabel = timeLabel,
            isActualExpense = true
        )
        val finEntry = SimFinancialEntry(
            id = "fin_$seq",
            eventId = action.eventId,
            type = entryType,
            amountIqd = action.amountIqd,
            referenceId = expId,
            shiftId = activeShiftId,
            isLiveToday = true,
            note = buildString {
                append("${action.category.labelAr}: $title (${action.paymentMethod.labelAr})")
                if (cleanNote.isNotEmpty()) append(" — $cleanNote")
            },
            actorName = actorName,
            actorRole = actorRole,
            timestampLabel = timeLabel
        )
        val impactLabel = if (action.paymentMethod.affectsCashDrawer) {
            "وخُصم من نقد الصندوق"
        } else {
            "دون التأثير على نقد الصندوق"
        }
        return SimulationReducer.accept(
            newState = state.copy(
                demoExpenses = listOf(expense) + state.demoExpenses,
                financialEntries = state.financialEntries + finEntry,
                nextExpenseNumber = expNum + 1,
                nextSequence = seq + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "RecordOperatingExpense",
            summaryAr = "تم تسجيل المصروف الفعلي $expNumber (${SimulationCalculators.formatIqd(action.amountIqd)} — ${action.paymentMethod.labelAr}) $impactLabel.",
            referenceId = expId
        )
    }

    fun recordCashIn(
        state: SimulationState,
        action: SimulationAction.RecordCashIn
    ): SimulationTransition {
        val activeShiftId = state.activeShiftId
            ?: return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.NO_ACTIVE_SHIFT,
                reasonAr = "لا توجد وردية مفتوحة لتسجيل إيداع نقدي.",
                categoryAr = "الورديات والصندوق",
                titleAr = "رفض إيداع نقدي (Cash In)",
                detailAr = "محاولة إيداع نقدي دون وردية نشطة.",
                outcome = SimAuditOutcome.FAILED
            )
        if (action.amountIqd <= 0) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_AMOUNT,
                reasonAr = "مبلغ الإيداع النقدي يجب أن يكون أكبر من صفر.",
                categoryAr = "الورديات والصندوق",
                titleAr = "رفض إيداع نقدي (Cash In)",
                detailAr = "مبلغ غير صالح للإيداع النقدي.",
                outcome = SimAuditOutcome.FAILED
            )
        }
        val reason = action.reason.trim()
        if (reason.isEmpty()) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_STATE_TRANSITION,
                reasonAr = "يجب توضيح سبب الإيداع النقدي.",
                categoryAr = "الورديات والصندوق",
                titleAr = "رفض إيداع نقدي (Cash In)",
                detailAr = "تم رفض الإيداع لعدم إدخال السبب.",
                outcome = SimAuditOutcome.FAILED
            )
        }

        val (actorName, actorRole) = SimulationV7Handlers.activeActor(state)
        val timeLabel = SimulationV7Handlers.currentTimeLabel()
        val seq = state.nextSequence
        val finId = "fin_$seq"
        val entry = SimFinancialEntry(
            id = finId,
            eventId = action.eventId,
            type = SimFinancialEntryType.CASH_IN,
            amountIqd = action.amountIqd,
            referenceId = activeShiftId,
            shiftId = activeShiftId,
            isLiveToday = true,
            note = "إيداع نقدي (Cash In): $reason",
            actorName = actorName,
            actorRole = actorRole,
            timestampLabel = timeLabel
        )
        return SimulationReducer.accept(
            newState = state.copy(
                financialEntries = state.financialEntries + entry,
                nextSequence = seq + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "RecordCashIn",
            summaryAr = "تم إيداع ${SimulationCalculators.formatIqd(action.amountIqd)} في صندوق الوردية — السبب: $reason.",
            referenceId = finId
        )
    }

    fun recordCashDrop(
        state: SimulationState,
        action: SimulationAction.RecordCashDrop
    ): SimulationTransition {
        val activeShiftId = state.activeShiftId
            ?: return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.NO_ACTIVE_SHIFT,
                reasonAr = "لا توجد وردية مفتوحة لتسجيل سحب نقدي.",
                categoryAr = "الورديات والصندوق",
                titleAr = "رفض سحب نقدي (Cash Drop)",
                detailAr = "محاولة سحب نقدي دون وردية نشطة.",
                outcome = SimAuditOutcome.FAILED
            )
        if (action.amountIqd <= 0) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_AMOUNT,
                reasonAr = "مبلغ السحب النقدي يجب أن يكون أكبر من صفر.",
                categoryAr = "الورديات والصندوق",
                titleAr = "رفض سحب نقدي (Cash Drop)",
                detailAr = "مبلغ غير صالح للسحب النقدي.",
                outcome = SimAuditOutcome.FAILED
            )
        }
        val reason = action.reason.trim()
        if (reason.isEmpty()) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.INVALID_STATE_TRANSITION,
                reasonAr = "يجب توضيح سبب السحب النقدي.",
                categoryAr = "الورديات والصندوق",
                titleAr = "رفض سحب نقدي (Cash Drop)",
                detailAr = "تم رفض السحب لعدم إدخال السبب.",
                outcome = SimAuditOutcome.FAILED
            )
        }

        val expectedCash = SimulationSelectors.shiftExpectedCashIqd(state, activeShiftId)
        if (action.amountIqd > expectedCash) {
            return SimulationReducer.rejectWithAudit(
                state = state,
                eventId = action.eventId,
                code = SimErrorCode.NEGATIVE_RESULT_PREVENTED,
                reasonAr = "مبلغ السحب (${SimulationCalculators.formatIqd(action.amountIqd)}) يتجاوز النقد المتاح في الصندوق (${SimulationCalculators.formatIqd(expectedCash)}).",
                categoryAr = "الورديات والصندوق",
                titleAr = "رفض سحب نقدي (Cash Drop)",
                detailAr = "تم منع سحب يتجاوز النقد المتاح بالصندوق (${SimulationCalculators.formatIqd(expectedCash)}).",
                outcome = SimAuditOutcome.FAILED
            )
        }

        val (actorName, actorRole) = SimulationV7Handlers.activeActor(state)
        val timeLabel = SimulationV7Handlers.currentTimeLabel()
        val seq = state.nextSequence
        val finId = "fin_$seq"
        val entry = SimFinancialEntry(
            id = finId,
            eventId = action.eventId,
            type = SimFinancialEntryType.CASH_DROP,
            amountIqd = action.amountIqd,
            referenceId = activeShiftId,
            shiftId = activeShiftId,
            isLiveToday = true,
            note = "سحب نقدي (Cash Drop): $reason",
            actorName = actorName,
            actorRole = actorRole,
            timestampLabel = timeLabel
        )
        return SimulationReducer.accept(
            newState = state.copy(
                financialEntries = state.financialEntries + entry,
                nextSequence = seq + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            eventId = action.eventId,
            actionName = "RecordCashDrop",
            summaryAr = "تم سحب ${SimulationCalculators.formatIqd(action.amountIqd)} من صندوق الوردية — السبب: $reason.",
            referenceId = finId
        )
    }
}
