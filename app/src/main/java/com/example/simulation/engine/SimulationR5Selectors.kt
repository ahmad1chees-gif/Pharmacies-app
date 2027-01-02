package com.example.simulation.engine

import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimExpenseCategory
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimPrescriptionStatus
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimShiftStatus
import com.example.simulation.model.SimulationState

// --- Module 09: Digital Office Document Projections ---

enum class SimDocumentType(val labelAr: String) {
    PURCHASE_ORDER("أمر شراء"),
    GOODS_RECEIPT("سند استلام GRN"),
    SALE_INVOICE("فاتورة بيع"),
    SALE_RETURN("إشعار مرتجع"),
    SHIFT_REPORT("تقرير وردية"),
    PRESCRIPTION("وصفة طبية"),
    DEMO_EXPENSE("مصروف تجريبي"),
    OFFICE_NOTE("مذكرة داخلية")
}

enum class SimDocumentStatus(val labelAr: String) {
    DRAFT("مسودة"),
    APPROVED("معتمد"),
    COMPLETED("مكتمل"),
    CANCELLED("ملغي")
}

enum class SimDocumentSort(val labelAr: String) {
    DATE_DESC("الأحدث أولاً"),
    NUMBER_ASC("الرقم تصاعدياً"),
    AMOUNT_DESC("القيمة الأعلى")
}

data class SimOfficeDocument(
    val id: String,
    val docNumber: String,
    val type: SimDocumentType,
    val title: String,
    val subtitle: String,
    val dateLabel: String,
    val status: SimDocumentStatus,
    val amountIqd: Int?,
    val relatedDocIds: List<String>,
    val sourceModuleId: String,
    val sourceEntityId: String,
    val stampText: String,
    val details: List<Pair<String, String>>
)

data class SimOfficeActivityItem(
    val id: String,
    val categoryLabel: String,
    val title: String,
    val reference: String,
    val detail: String,
    val orderKey: Int
)

data class SimDocumentStats(
    val totalCount: Int,
    val draftCount: Int,
    val approvedCount: Int,
    val completedCount: Int,
    val cancelledCount: Int
)

// --- Module 10: Analytics & Reports Derived Models ---

data class SimSalesComparison(
    val liveTodayNetSalesIqd: Int,
    val historicalBaselineDaysCount: Int,
    val historicalBaselineAvgIqd: Int,
    val varianceVsBaselineIqd: Int?,
    val hasSufficientComparison: Boolean,
    val noteAr: String
)

data class SimPaymentMixSlice(
    val labelAr: String,
    val amountIqd: Int
)

data class SimBatchStatusSlice(
    val status: SimBatchStatus,
    val batchCount: Int,
    val totalUnits: Int
)

data class SimLowStockItem(
    val medicineId: String,
    val tradeName: String,
    val sellablePacks: Int,
    val reorderLevelPacks: Int
)

data class SimSupplierPerformanceRow(
    val supplierId: String,
    val supplierName: String,
    val poCount: Int,
    val receivedPaidPacks: Int,
    val receivedFocPacks: Int,
    val invoicedTotalIqd: Int,
    val cashPaidTotalIqd: Int,
    val returnCreditsTotalIqd: Int,
    val netBalanceIqd: Int,
    val creditBalanceIqd: Int,
    val outstandingIqd: Int
) {
    /**
     * Backward-compatibility property matching the pre-Phase-0 definition
     * (cash payments + non-cash supplier return credits).
     */
    @Deprecated(
        message = "Use cashPaidTotalIqd for cash payments and returnCreditsTotalIqd for non-cash return credits."
    )
    val paidTotalIqd: Int
        get() = cashPaidTotalIqd + returnCreditsTotalIqd
}

data class SimExpenseCategorySlice(
    val category: SimExpenseCategory,
    val count: Int,
    val totalIqd: Int
)

data class SimRxTopMedicineRow(
    val medicineId: String,
    val tradeName: String,
    val prescribedCount: Int,
    val totalPacks: Int
)

data class SimRxAnalyticsSummary(
    val stats: SimPrescriptionStats,
    val dispensedRatePercent: Int,
    val topMedicines: List<SimRxTopMedicineRow>
)

data class SimShiftAnalyticsRow(
    val shiftId: String,
    val shiftCode: String,
    val labelAr: String,
    val pharmacistName: String,
    val status: SimShiftStatus,
    val expectedCashIqd: Int,
    val countedCashIqd: Int?,
    val varianceIqd: Int?,
    val invoiceCount: Int,
    val dispensedRxCount: Int
)

data class SimExecutiveAnalyticsBundle(
    val coreAnalytics: SimAnalyticsSummary,
    val finance: SimFinanceSummary,
    val stockBuckets: SimStockBuckets,
    val salesComparison: SimSalesComparison,
    val paymentMix: List<SimPaymentMixSlice>,
    val batchStatusBreakdown: List<SimBatchStatusSlice>,
    val expiredValuationIqd: Int,
    val lowStockItems: List<SimLowStockItem>,
    val supplierPerformance: List<SimSupplierPerformanceRow>,
    val demoExpensesTotalIqd: Int,
    val demoExpensesByCategory: List<SimExpenseCategorySlice>,
    val rxAnalytics: SimRxAnalyticsSummary,
    val shiftRows: List<SimShiftAnalyticsRow>,
    val totalShiftVarianceAbsIqd: Int,
    val dailyReport: SimPeriodReport,
    val cumulativeReport: SimPeriodReport
)

/**
 * Pure derived selectors for Phase R5 (Module 09 Digital Office & Module 10 Analytics).
 * Every document, activity item, metric, and chart slice reads strictly from [SimulationState]
 * and existing R1–R4 selectors — zero hardcoded results and zero parallel sources of truth.
 */
object SimulationR5Selectors {

    fun buildOfficeDocuments(state: SimulationState): List<SimOfficeDocument> {
        val supplierById = state.suppliers.associateBy { it.id }
        val medById = state.medicines.associateBy { it.id }
        val poById = state.purchaseOrders.associateBy { it.id }
        val docs = mutableListOf<SimOfficeDocument>()

        // Purchase Orders
        state.purchaseOrders.forEach { po ->
            val supplierName = supplierById[po.supplierId]?.name ?: po.supplierId
            val grnLinks = state.goodsReceipts.filter { it.purchaseOrderId == po.id }.map { "doc_grn_${it.id}" }
            val docStatus = when (po.status) {
                SimPurchaseOrderStatus.DRAFT -> SimDocumentStatus.DRAFT
                SimPurchaseOrderStatus.ORDERED, SimPurchaseOrderStatus.PARTIALLY_RECEIVED -> SimDocumentStatus.APPROVED
                SimPurchaseOrderStatus.RECEIVED, SimPurchaseOrderStatus.INVOICED -> SimDocumentStatus.COMPLETED
                SimPurchaseOrderStatus.CANCELLED -> SimDocumentStatus.CANCELLED
            }
            docs.add(
                SimOfficeDocument(
                    id = "doc_po_${po.id}",
                    docNumber = po.poNumber,
                    type = SimDocumentType.PURCHASE_ORDER,
                    title = "أمر شراء — $supplierName",
                    subtitle = "${po.lines.size} أصناف • ${po.status.labelAr}",
                    dateLabel = po.dateLabel,
                    status = docStatus,
                    amountIqd = po.totalOrderedCostIqd,
                    relatedDocIds = grnLinks,
                    sourceModuleId = "sec_05",
                    sourceEntityId = po.id,
                    stampText = po.status.labelAr,
                    details = buildList {
                        add("المورد" to supplierName)
                        add("عدد العلب المدفوعة" to "${po.totalOrderedPaidPacks} علبة")
                        add("بونص مجاني (FOC)" to "${po.totalOrderedFocPacks} علبة")
                        add("إجمالي القيمة" to SimulationCalculators.formatIqd(po.totalOrderedCostIqd))
                        if (po.note.isNotBlank()) add("ملاحظة" to po.note)
                        po.lines.forEach { line ->
                            val mName = medById[line.medicineId]?.tradeName ?: line.medicineId
                            add(mName to "مطلوب ${line.orderedPaidPacks}+${line.orderedFocPacks} FOC • مستلم ${line.receivedPaidPacks}+${line.receivedFocPacks}")
                        }
                    }
                )
            )
        }

        // Goods Receipts (GRN)
        state.goodsReceipts.forEach { grn ->
            val supplierName = supplierById[grn.supplierId]?.name ?: grn.supplierId
            val poNumber = poById[grn.purchaseOrderId]?.poNumber ?: grn.purchaseOrderId
            val totalUnits = grn.lines.sumOf { it.totalReceivedPacks }
            val nominalValue = grn.lines.sumOf { it.receivedPaidPacks * it.nominalUnitCostIqd }
            docs.add(
                SimOfficeDocument(
                    id = "doc_grn_${grn.id}",
                    docNumber = grn.grnNumber,
                    type = SimDocumentType.GOODS_RECEIPT,
                    title = "سند استلام — $poNumber",
                    subtitle = "$supplierName • $totalUnits علبة مستلمة",
                    dateLabel = grn.dateLabel,
                    status = SimDocumentStatus.COMPLETED,
                    amountIqd = nominalValue,
                    relatedDocIds = listOf("doc_po_${grn.purchaseOrderId}"),
                    sourceModuleId = "sec_05",
                    sourceEntityId = grn.id,
                    stampText = "مستلم ومقيد",
                    details = buildList {
                        add("المورد" to supplierName)
                        add("أمر الشراء المرتبط" to poNumber)
                        add("إجمالي المستلم" to "$totalUnits علبة")
                        grn.lines.forEach { line ->
                            val mName = medById[line.medicineId]?.tradeName ?: line.medicineId
                            add(mName to "دفعة ${line.batchNumber} • فعلي ${SimulationCalculators.formatIqd(line.effectiveUnitCostIqd)}")
                        }
                    }
                )
            )
        }

        // Sale Invoices
        state.invoices.forEach { inv ->
            val related = buildList {
                inv.linkedPrescriptionId?.let { add("doc_rx_$it") }
                state.saleReturns.filter { it.originalInvoiceId == inv.id }.forEach { add("doc_ret_${it.id}") }
                add("doc_sh_${inv.shiftId}")
            }
            docs.add(
                SimOfficeDocument(
                    id = "doc_inv_${inv.id}",
                    docNumber = inv.invoiceNumber,
                    type = SimDocumentType.SALE_INVOICE,
                    title = "فاتورة بيع — ${inv.paymentMode.labelAr}",
                    subtitle = "${inv.lines.size} أصناف • ${inv.status.labelAr}",
                    dateLabel = inv.dateLabel,
                    status = SimDocumentStatus.COMPLETED,
                    amountIqd = inv.netTotalIqd,
                    relatedDocIds = related,
                    sourceModuleId = "sec_04",
                    sourceEntityId = inv.id,
                    stampText = inv.status.labelAr,
                    details = buildList {
                        add("طريقة الدفع" to inv.paymentMode.labelAr)
                        add("التوزيع" to "نقد ${SimulationCalculators.formatIqd(inv.paymentAllocation.cashIqd)} | بطاقة ${SimulationCalculators.formatIqd(inv.paymentAllocation.cardIqd)} | ذمم ${SimulationCalculators.formatIqd(inv.paymentAllocation.creditIqd)}")
                        add("الخصم (${inv.discountPercent}%)" to SimulationCalculators.formatIqd(inv.discountIqd))
                        add("الصافي" to SimulationCalculators.formatIqd(inv.netTotalIqd))
                        if (inv.refundedTotalIqd > 0) add("إجمالي المرتجع" to SimulationCalculators.formatIqd(inv.refundedTotalIqd))
                        inv.linkedPrescriptionNumber?.let { add("الوصفة المرتبطة" to it) }
                        inv.lines.forEach { l -> add(l.medicineName to "${l.quantity} × ${SimulationCalculators.formatIqd(l.unitPriceIqd)}") }
                    }
                )
            )
        }

        // Sale Returns
        state.saleReturns.forEach { ret ->
            docs.add(
                SimOfficeDocument(
                    id = "doc_ret_${ret.id}",
                    docNumber = ret.returnNumber,
                    type = SimDocumentType.SALE_RETURN,
                    title = "إشعار مرتجع — ${ret.originalInvoiceNumber}",
                    subtitle = "${ret.lines.sumOf { it.quantity }} علبة (محول للمعزول)",
                    dateLabel = ret.dateLabel,
                    status = SimDocumentStatus.COMPLETED,
                    amountIqd = ret.refundTotalIqd,
                    relatedDocIds = listOf("doc_inv_${ret.originalInvoiceId}", "doc_sh_${ret.shiftId}"),
                    sourceModuleId = "sec_04",
                    sourceEntityId = ret.id,
                    stampText = "محول للحجر الصحي",
                    details = buildList {
                        add("الفاتورة الأصلية" to ret.originalInvoiceNumber)
                        add("سبب المرتجع" to ret.reason)
                        add("قيمة الاسترداد" to SimulationCalculators.formatIqd(ret.refundTotalIqd))
                        add("توزيع الاسترداد" to "نقد ${SimulationCalculators.formatIqd(ret.refundAllocation.cashIqd)} | بطاقة ${SimulationCalculators.formatIqd(ret.refundAllocation.cardIqd)} | ذمم ${SimulationCalculators.formatIqd(ret.refundAllocation.creditIqd)}")
                    }
                )
            )
        }

        // Shift Reports
        state.shifts.forEach { shift ->
            val rep = SimulationR4Selectors.shiftReport(state, shift.id)
            val status = if (shift.status == SimShiftStatus.CLOSED) SimDocumentStatus.COMPLETED else SimDocumentStatus.APPROVED
            val linkedInvoices = state.invoices.filter { it.shiftId == shift.id }.map { "doc_inv_${it.id}" }
            docs.add(
                SimOfficeDocument(
                    id = "doc_sh_${shift.id}",
                    docNumber = shift.shiftCode,
                    type = SimDocumentType.SHIFT_REPORT,
                    title = "تقرير وردية — ${shift.labelAr}",
                    subtitle = "${shift.pharmacistName} • ${shift.status.labelAr}",
                    dateLabel = state.currentDateLabel,
                    status = status,
                    amountIqd = rep?.expectedCashIqd ?: shift.openingCashIqd,
                    relatedDocIds = linkedInvoices.take(5),
                    sourceModuleId = "sec_08",
                    sourceEntityId = shift.id,
                    stampText = shift.status.labelAr,
                    details = buildList {
                        add("الصيدلي" to shift.pharmacistName)
                        add("الرصيد الافتتاحي" to SimulationCalculators.formatIqd(shift.openingCashIqd))
                        rep?.let {
                            add("المبيعات النقدية" to SimulationCalculators.formatIqd(it.cashSalesIqd))
                            add("المرتجعات النقدية" to SimulationCalculators.formatIqd(it.cashRefundsIqd))
                            add("تحصيلات / سداد" to "${SimulationCalculators.formatIqd(it.customerCollectionsIqd)} / ${SimulationCalculators.formatIqd(it.supplierPaymentsIqd)}")
                            add("النقد المتوقع" to SimulationCalculators.formatIqd(it.expectedCashIqd))
                        }
                        shift.countedCashIqd?.let { add("المعدود (جرد أعمى)" to SimulationCalculators.formatIqd(it)) }
                        shift.varianceIqd?.let { add("الفرق (Variance)" to SimulationCalculators.formatIqd(it)) }
                        if (!shift.closingNote.isNullOrBlank()) add("ملاحظة الإغلاق" to shift.closingNote)
                    }
                )
            )
        }

        // Prescriptions
        state.prescriptions.forEach { rx ->
            val docStatus = when (rx.status) {
                SimPrescriptionStatus.NEW, SimPrescriptionStatus.UNDER_REVIEW -> SimDocumentStatus.DRAFT
                SimPrescriptionStatus.APPROVED -> SimDocumentStatus.APPROVED
                SimPrescriptionStatus.DISPENSED -> SimDocumentStatus.COMPLETED
                SimPrescriptionStatus.REJECTED -> SimDocumentStatus.CANCELLED
            }
            docs.add(
                SimOfficeDocument(
                    id = "doc_rx_${rx.id}",
                    docNumber = rx.rxNumber,
                    type = SimDocumentType.PRESCRIPTION,
                    title = "وصفة افتراضية — ${rx.patientAlias}",
                    subtitle = "${rx.doctorName} • ${rx.status.labelAr}",
                    dateLabel = rx.dateLabel,
                    status = docStatus,
                    amountIqd = rx.lines.sumOf { (medById[it.medicineId]?.salePriceIqd ?: 0) * it.quantityPacks },
                    relatedDocIds = listOfNotNull(rx.linkedInvoiceId?.let { "doc_inv_$it" }),
                    sourceModuleId = "sec_06",
                    sourceEntityId = rx.id,
                    stampText = rx.status.labelAr,
                    details = buildList {
                        add("المريض (افتراضي)" to "${rx.patientAlias} (${rx.patientAgeLabel})")
                        add("الطبيب / العيادة" to "${rx.doctorName} — ${rx.clinicName}")
                        rx.linkedInvoiceNumber?.let { add("الفاتورة المرتبطة" to it) }
                        if (rx.reviewNote.isNotBlank()) add("ملاحظة المراجعة" to rx.reviewNote)
                        rx.lines.forEach { l ->
                            add((medById[l.medicineId]?.tradeName ?: l.medicineId) to "${l.quantityPacks} علبة — ${l.dosageInstructions}")
                        }
                    }
                )
            )
        }

        // Demo Operating Expenses (clearly tagged as isolated demo records)
        state.demoExpenses.forEach { exp ->
            docs.add(
                SimOfficeDocument(
                    id = "doc_exp_${exp.id}",
                    docNumber = exp.expenseNumber,
                    type = SimDocumentType.DEMO_EXPENSE,
                    title = exp.title,
                    subtitle = "${exp.category.labelAr} • معزول عن المبيعات",
                    dateLabel = exp.dateLabel,
                    status = SimDocumentStatus.COMPLETED,
                    amountIqd = exp.amountIqd,
                    relatedDocIds = listOfNotNull(exp.shiftId?.let { "doc_sh_$it" }),
                    sourceModuleId = "sec_07",
                    sourceEntityId = exp.id,
                    stampText = "مصروف تجريبي معزول",
                    details = buildList {
                        add("التصنيف" to exp.category.labelAr)
                        add("المبلغ" to SimulationCalculators.formatIqd(exp.amountIqd))
                        add("ملاحظة" to exp.note.ifBlank { "بند توضيحي معزول عن صندوق البيع" })
                    }
                )
            )
        }

        // Virtual Operational Memos
        state.officeNotes.forEach { memo ->
            val docStatus = if (memo.status == "معتمد") SimDocumentStatus.APPROVED else SimDocumentStatus.COMPLETED
            val linkedDocId = memo.relatedDocRef?.let { ref ->
                docs.firstOrNull { it.docNumber.equals(ref, ignoreCase = true) }?.id
            }
            docs.add(
                SimOfficeDocument(
                    id = "doc_note_${memo.id}",
                    docNumber = memo.noteNumber,
                    type = SimDocumentType.OFFICE_NOTE,
                    title = memo.title,
                    subtitle = "${memo.categoryLabel} • مذكرة افتراضية",
                    dateLabel = memo.dateLabel,
                    status = docStatus,
                    amountIqd = null,
                    relatedDocIds = listOfNotNull(linkedDocId),
                    sourceModuleId = "sec_09",
                    sourceEntityId = memo.id,
                    stampText = "مراسلة داخلية تجريبية",
                    details = buildList {
                        add("التصنيف" to memo.categoryLabel)
                        memo.relatedDocRef?.let { add("مرجع مستند مرتبط" to it) }
                        add("المحتوى" to memo.body)
                    }
                )
            )
        }

        return docs
    }

    fun documentStats(docs: List<SimOfficeDocument>): SimDocumentStats = SimDocumentStats(
        totalCount = docs.size,
        draftCount = docs.count { it.status == SimDocumentStatus.DRAFT },
        approvedCount = docs.count { it.status == SimDocumentStatus.APPROVED },
        completedCount = docs.count { it.status == SimDocumentStatus.COMPLETED },
        cancelledCount = docs.count { it.status == SimDocumentStatus.CANCELLED }
    )

    fun filterOfficeDocuments(
        docs: List<SimOfficeDocument>,
        typeFilter: String,
        statusFilter: String,
        query: String,
        sort: SimDocumentSort
    ): List<SimOfficeDocument> {
        val q = query.trim().lowercase()
        val filtered = docs.filter { doc ->
            val matchType = typeFilter == "ALL" || doc.type.name == typeFilter
            val matchStatus = statusFilter == "ALL" || doc.status.name == statusFilter
            val matchQuery = q.isEmpty() ||
                doc.docNumber.lowercase().contains(q) ||
                doc.title.lowercase().contains(q) ||
                doc.subtitle.lowercase().contains(q) ||
                doc.type.labelAr.lowercase().contains(q)
            matchType && matchStatus && matchQuery
        }
        return when (sort) {
            SimDocumentSort.DATE_DESC -> filtered.sortedWith(compareByDescending<SimOfficeDocument> { it.dateLabel }.thenByDescending { it.docNumber })
            SimDocumentSort.NUMBER_ASC -> filtered.sortedBy { it.docNumber }
            SimDocumentSort.AMOUNT_DESC -> filtered.sortedWith(compareByDescending<SimOfficeDocument> { it.amountIqd ?: -1 }.thenBy { it.docNumber })
        }
    }

    fun findRelatedDocuments(allDocs: List<SimOfficeDocument>, target: SimOfficeDocument): List<SimOfficeDocument> {
        val byId = allDocs.associateBy { it.id }
        val direct = target.relatedDocIds.mapNotNull { byId[it] }
        val reverse = allDocs.filter { it.id != target.id && target.id in it.relatedDocIds }
        return (direct + reverse).distinctBy { it.id }
    }

    fun buildActivityLog(state: SimulationState): List<SimOfficeActivityItem> {
        val items = mutableListOf<SimOfficeActivityItem>()
        state.stockMovements.forEach { m ->
            items.add(
                SimOfficeActivityItem(
                    id = "act_mov_${m.id}",
                    categoryLabel = "حركة مخزون",
                    title = "${m.type.labelAr} (${m.batchNumber})",
                    reference = m.referenceId,
                    detail = "التغير: ${if (m.quantityDelta > 0) "+${m.quantityDelta}" else m.quantityDelta.toString()} — ${m.note}",
                    orderKey = m.sequence
                )
            )
        }
        state.financialEntries.forEachIndexed { idx, fe ->
            val seqNum = fe.id.removePrefix("fin_").toIntOrNull() ?: (idx + 1)
            items.add(
                SimOfficeActivityItem(
                    id = "act_fin_${fe.id}",
                    categoryLabel = "قيد مالي",
                    title = fe.type.labelAr,
                    reference = fe.referenceId,
                    detail = "${SimulationCalculators.formatIqd(fe.amountIqd)} — ${fe.note}",
                    orderKey = seqNum
                )
            )
        }
        val noteBaseOrder = maxOf(state.nextSequence, 1000)
        state.officeNotes.forEachIndexed { idx, n ->
            items.add(
                SimOfficeActivityItem(
                    id = "act_note_${n.id}",
                    categoryLabel = "مذكرة مكتب",
                    title = n.title,
                    reference = n.noteNumber,
                    detail = n.relatedDocRef?.let { "مرتبطة بـ $it" } ?: n.categoryLabel,
                    orderKey = noteBaseOrder + (state.officeNotes.size - idx)
                )
            )
        }
        return items.sortedByDescending { it.orderKey }
    }

    fun buildAnalyticsBundle(state: SimulationState): SimExecutiveAnalyticsBundle {
        val core = SimulationSelectors.analyticsSummary(state)
        val finance = SimulationSelectors.financeSummary(state)
        val buckets = SimulationSelectors.totalStockBuckets(state)
        val dailyReport = SimulationR4Selectors.buildPeriodReport(state, onlyToday = true)
        val cumulativeReport = SimulationR4Selectors.buildPeriodReport(state, onlyToday = false)

        // Honest historical baseline vs live today comparison
        val histDays = state.historicalBaselineDays
        val hasEnoughHistory = histDays.size >= 3
        val histAvgIqd = if (histDays.isNotEmpty()) {
            (histDays.sumOf { it.netSalesThousandsIqd } * 1_000) / histDays.size
        } else 0
        val salesComparison = SimSalesComparison(
            liveTodayNetSalesIqd = core.liveTodayNetSalesIqd,
            historicalBaselineDaysCount = histDays.size,
            historicalBaselineAvgIqd = histAvgIqd,
            varianceVsBaselineIqd = if (hasEnoughHistory) core.liveTodayNetSalesIqd - histAvgIqd else null,
            hasSufficientComparison = hasEnoughHistory,
            noteAr = if (hasEnoughHistory) {
                "مقارنة اليوم الحي (${SimulationCalculators.formatIqd(core.liveTodayNetSalesIqd)}) مع متوسط ${histDays.size} أيام مرجعية سابقة (بيانات منفصلة عن اليوم)."
            } else {
                "لا توجد بيانات مرجعية كافية للمقارنة حالياً."
            }
        )

        val creditSales = state.financialEntries.filter { it.type == SimFinancialEntryType.SALE_CREDIT }.sumOf { it.amountIqd }
        val creditRefunds = state.financialEntries.filter { it.type == SimFinancialEntryType.SALE_REFUND_CREDIT }.sumOf { it.amountIqd }
        val paymentMix = listOf(
            SimPaymentMixSlice("نقدي (صافي)", finance.cashSalesNetIqd),
            SimPaymentMixSlice("بطاقة (توضيحي)", finance.cardSalesNetIqd),
            SimPaymentMixSlice("آجل / ذمم", (creditSales - creditRefunds).coerceAtLeast(0))
        )

        val batchBreakdown = SimBatchStatus.entries.map { st ->
            val matches = state.batches.filter { it.status == st }
            SimBatchStatusSlice(
                status = st,
                batchCount = matches.size,
                totalUnits = matches.sumOf { it.totalQty }
            )
        }
        val expiredVal = SimulationSelectors.expiredBatches(state).sumOf { it.isolatedQty * it.unitCostIqd }
        val lowStock = state.medicines.mapNotNull { med ->
            val avail = SimulationSelectors.sellableStockFor(state, med.id)
            if (avail <= med.reorderLevelPacks) {
                SimLowStockItem(med.id, med.tradeName, avail, med.reorderLevelPacks)
            } else null
        }.sortedBy { it.sellablePacks }

        val supplierPerf = state.suppliers.map { sup ->
            val pos = state.purchaseOrders.filter { it.supplierId == sup.id }
            val invoiced = SimulationSelectors.supplierInvoicedTotalIqd(state, sup.id)
            val cashPaid = SimulationSelectors.supplierCashPaidIqd(state, sup.id)
            val returnCredits = SimulationSelectors.supplierReturnCreditsIqd(state, sup.id)
            val netBalance = SimulationSelectors.supplierNetBalanceIqd(state, sup.id)
            val creditBalance = SimulationSelectors.supplierCreditBalanceIqd(state, sup.id)
            SimSupplierPerformanceRow(
                supplierId = sup.id,
                supplierName = sup.name,
                poCount = pos.size,
                receivedPaidPacks = pos.sumOf { po -> po.lines.sumOf { it.receivedPaidPacks } },
                receivedFocPacks = pos.sumOf { po -> po.lines.sumOf { it.receivedFocPacks } },
                invoicedTotalIqd = invoiced,
                cashPaidTotalIqd = cashPaid,
                returnCreditsTotalIqd = returnCredits,
                netBalanceIqd = netBalance,
                creditBalanceIqd = creditBalance,
                outstandingIqd = SimulationSelectors.supplierOutstandingIqd(state, sup.id)
            )
        }.sortedByDescending { it.invoicedTotalIqd }

        val expensesByCat = SimExpenseCategory.entries.map { cat ->
            val matches = state.demoExpenses.filter { it.category == cat }
            SimExpenseCategorySlice(cat, matches.size, matches.sumOf { it.amountIqd })
        }.filter { it.count > 0 }

        val rxStats = SimulationR4Selectors.prescriptionStats(state)
        val dispensedRate = if (rxStats.totalCount > 0) (rxStats.dispensedCount * 100) / rxStats.totalCount else 0
        val medNameById = state.medicines.associate { it.id to it.tradeName }
        val rxMedAgg = mutableMapOf<String, Pair<Int, Int>>()
        state.prescriptions.forEach { rx ->
            rx.lines.forEach { line ->
                val cur = rxMedAgg[line.medicineId] ?: (0 to 0)
                rxMedAgg[line.medicineId] = (cur.first + 1) to (cur.second + line.quantityPacks)
            }
        }
        val topRxMeds = rxMedAgg.entries.map { (medId, pair) ->
            SimRxTopMedicineRow(medId, medNameById[medId] ?: medId, pair.first, pair.second)
        }.sortedByDescending { it.totalPacks }.take(5)

        val shiftRows = state.shifts.map { sh ->
            val rep = SimulationR4Selectors.shiftReport(state, sh.id)
            SimShiftAnalyticsRow(
                shiftId = sh.id,
                shiftCode = sh.shiftCode,
                labelAr = sh.labelAr,
                pharmacistName = sh.pharmacistName,
                status = sh.status,
                expectedCashIqd = rep?.expectedCashIqd ?: sh.openingCashIqd,
                countedCashIqd = sh.countedCashIqd,
                varianceIqd = sh.varianceIqd,
                invoiceCount = rep?.invoiceCount ?: 0,
                dispensedRxCount = rep?.dispensedRxCount ?: 0
            )
        }
        val totalVarianceAbs = state.shifts.sumOf { kotlin.math.abs(it.varianceIqd ?: 0) }

        return SimExecutiveAnalyticsBundle(
            coreAnalytics = core,
            finance = finance,
            stockBuckets = buckets,
            salesComparison = salesComparison,
            paymentMix = paymentMix,
            batchStatusBreakdown = batchBreakdown,
            expiredValuationIqd = expiredVal,
            lowStockItems = lowStock,
            supplierPerformance = supplierPerf,
            demoExpensesTotalIqd = SimulationR4Selectors.totalDemoExpensesIqd(state),
            demoExpensesByCategory = expensesByCat,
            rxAnalytics = SimRxAnalyticsSummary(rxStats, dispensedRate, topRxMeds),
            shiftRows = shiftRows,
            totalShiftVarianceAbsIqd = totalVarianceAbs,
            dailyReport = dailyReport,
            cumulativeReport = cumulativeReport
        )
    }
}
