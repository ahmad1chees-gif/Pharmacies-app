package com.example.simulation.model

/**
 * Core immutable data models for the Phase R1 Unified In-Memory Simulation Engine.
 *
 * Boundaries:
 * - Strictly representational demo entities (zero real patient, pharmacy, or financial records).
 * - Never persisted in Room or DataStore; lives strictly in memory inside [SimulationStore].
 */

enum class SimMedicineCategory(val labelAr: String) {
    PAIN_RELIEF("مسكنات"),
    ANTIBIOTICS("مضادات"),
    CHRONIC("أمراض مزمنة"),
    VITAMINS("فيتامينات"),
    CARE("عناية")
}

data class SimUnitSpec(
    val packName: String,
    val midUnitName: String,
    val baseUnitName: String,
    val midPerPack: Int,
    val basePerMid: Int
) {
    val basePerPack: Int get() = midPerPack * basePerMid
}

data class SimMedicine(
    val id: String,
    val tradeName: String,
    val genericName: String,
    val strength: String,
    val category: SimMedicineCategory,
    val salePriceIqd: Int,
    val requiresPrescription: Boolean,
    val unitSpec: SimUnitSpec,
    val alternativeIds: List<String> = emptyList(),
    val reorderLevelPacks: Int = 10
)

data class SimSupplier(
    val id: String,
    val name: String,
    val city: String,
    val leadTimeDays: Int,
    val categoryFocus: String
)

enum class SimBatchStatus(val labelAr: String) {
    AVAILABLE("متاح سليم"),
    NEAR_EXPIRY("قريب الانتهاء"),
    QUARANTINED("محجور"),
    EXPIRED("منتهي الصلاحية"),
    DAMAGED_ISOLATED("تالف معزول")
}

/**
 * Tracks the four explicit stock buckets separately:
 * - [availableQty]: eligible for FEFO sale ONLY when status is AVAILABLE or NEAR_EXPIRY and daysToExpiry > 0.
 * - [reservedQty]: reserved conceptually and excluded from free sellable stock.
 * - [damagedQty]: damaged stock awaiting disposal/review, never sellable.
 * - [isolatedQty]: quarantined/expired/isolated stock, never sellable.
 */
data class SimBatch(
    val id: String,
    val batchNumber: String,
    val medicineId: String,
    val expiryDateLabel: String,
    val daysToExpiry: Int,
    val status: SimBatchStatus,
    val availableQty: Int,
    val reservedQty: Int,
    val damagedQty: Int,
    val isolatedQty: Int,
    val unitCostIqd: Int,
    val sourceGrnId: String? = null
) {
    val totalQty: Int get() = availableQty + reservedQty + damagedQty + isolatedQty

    val isDispenseEligible: Boolean
        get() = (status == SimBatchStatus.AVAILABLE || status == SimBatchStatus.NEAR_EXPIRY) &&
            daysToExpiry > 0 &&
            availableQty > 0
}

enum class SimStockMovementType(val labelAr: String) {
    OPENING("رصيد افتتاحي"),
    GRN_IN("استلام مشتريات"),
    SALE_OUT("صرف بيع FEFO"),
    RETURN_TO_QUARANTINE("مرتجع إلى المعزول"),
    QUARANTINE_MOVE("عزل جودة"),
    DAMAGE_MOVE("تسجيل تلف"),
    RELEASE_TO_AVAILABLE("إفراج جودة إلى المتاح"),
    STOCKTAKE_ADJUST("تسوية جرد رفوف"),
    SUPPLIER_RETURN_OUT("مرتجع إلى مورد")
}

data class SimStockMovement(
    val id: String,
    val eventId: String,
    val type: SimStockMovementType,
    val medicineId: String,
    val batchId: String,
    val batchNumber: String,
    val quantityDelta: Int,
    val referenceId: String,
    val note: String,
    val sequence: Int
)

enum class SimPurchaseOrderStatus(val labelAr: String) {
    DRAFT("مسودة"),
    ORDERED("طلب شراء PO"),
    PARTIALLY_RECEIVED("استلام جزئي"),
    RECEIVED("مستلم بالكامل GRN"),
    INVOICED("مفوتر"),
    CANCELLED("ملغى")
}

data class SimPurchaseOrderLine(
    val medicineId: String,
    val orderedPaidPacks: Int,
    val orderedFocPacks: Int,
    val unitCostIqd: Int,
    val receivedPaidPacks: Int = 0,
    val receivedFocPacks: Int = 0
) {
    val remainingPaidPacks: Int get() = (orderedPaidPacks - receivedPaidPacks).coerceAtLeast(0)
    val remainingFocPacks: Int get() = (orderedFocPacks - receivedFocPacks).coerceAtLeast(0)
    val orderedCostIqd: Int get() = orderedPaidPacks * unitCostIqd
}

data class SimPurchaseOrder(
    val id: String,
    val poNumber: String,
    val supplierId: String,
    val dateLabel: String,
    val status: SimPurchaseOrderStatus,
    val lines: List<SimPurchaseOrderLine>,
    val note: String = ""
) {
    val totalOrderedCostIqd: Int get() = lines.sumOf { it.orderedCostIqd }
    val totalOrderedPaidPacks: Int get() = lines.sumOf { it.orderedPaidPacks }
    val totalOrderedFocPacks: Int get() = lines.sumOf { it.orderedFocPacks }
    val isFullyReceived: Boolean
        get() = lines.isNotEmpty() && lines.all { it.remainingPaidPacks == 0 && it.remainingFocPacks == 0 }
}

data class SimGoodsReceiptLine(
    val medicineId: String,
    val batchId: String,
    val batchNumber: String,
    val expiryDateLabel: String,
    val daysToExpiry: Int,
    val receivedPaidPacks: Int,
    val receivedFocPacks: Int,
    val nominalUnitCostIqd: Int,
    val effectiveUnitCostIqd: Int
) {
    val totalReceivedPacks: Int get() = receivedPaidPacks + receivedFocPacks
}

data class SimGoodsReceipt(
    val id: String,
    val grnNumber: String,
    val purchaseOrderId: String,
    val supplierId: String,
    val dateLabel: String,
    val lines: List<SimGoodsReceiptLine>,
    val eventId: String
)

data class SimCartLine(
    val medicineId: String,
    val quantity: Int
)

enum class SimPaymentMode(val labelAr: String) {
    CASH("نقدي"),
    CARD("بطاقة (توضيحي)"),
    SPLIT("دفع مجزأ"),
    CREDIT("ذمم عميل (تجريبي)")
}

data class SimPaymentAllocation(
    val cashIqd: Int = 0,
    val cardIqd: Int = 0,
    val creditIqd: Int = 0
) {
    val totalIqd: Int get() = cashIqd + cardIqd + creditIqd
    val isNonNegative: Boolean get() = cashIqd >= 0 && cardIqd >= 0 && creditIqd >= 0
}

data class SimSaleLineBatchPick(
    val batchId: String,
    val batchNumber: String,
    val quantity: Int,
    val unitCostIqd: Int
)

data class SimSaleLine(
    val medicineId: String,
    val medicineName: String,
    val quantity: Int,
    val unitPriceIqd: Int,
    val lineSubtotalIqd: Int,
    val batchPicks: List<SimSaleLineBatchPick>,
    val returnedQuantity: Int = 0
) {
    val returnableQuantity: Int get() = (quantity - returnedQuantity).coerceAtLeast(0)
    val lineEstimatedCostIqd: Int get() = batchPicks.sumOf { it.quantity * it.unitCostIqd }
}

enum class SimSaleInvoiceStatus(val labelAr: String) {
    COMPLETED("مكتملة"),
    PARTIALLY_RETURNED("مرتجع جزئي"),
    FULLY_RETURNED("مرتجع كلي")
}

data class SimSaleInvoice(
    val id: String,
    val invoiceNumber: String,
    val shiftId: String,
    val dateLabel: String,
    val isLiveToday: Boolean,
    val lines: List<SimSaleLine>,
    val subtotalIqd: Int,
    val discountPercent: Int,
    val discountIqd: Int,
    val netTotalIqd: Int,
    val paymentMode: SimPaymentMode,
    val paymentAllocation: SimPaymentAllocation,
    val status: SimSaleInvoiceStatus,
    val refundedTotalIqd: Int = 0,
    val eventId: String,
    val linkedPrescriptionId: String? = null,
    val linkedPrescriptionNumber: String? = null,
    val customerId: String? = null
) {
    val remainingRefundableIqd: Int get() = (netTotalIqd - refundedTotalIqd).coerceAtLeast(0)
    val estimatedCogsIqd: Int get() = lines.sumOf { it.lineEstimatedCostIqd }
}

data class SimReturnLine(
    val medicineId: String,
    val quantity: Int,
    val refundGrossIqd: Int,
    val quarantineBatchId: String,
    val estimatedCostIqd: Int? = null,
    val quarantineBatchIds: List<String> = emptyList()
) {
    val allQuarantineBatchIds: List<String>
        get() = if (quarantineBatchIds.isNotEmpty()) quarantineBatchIds else listOf(quarantineBatchId)
}

data class SimSaleReturn(
    val id: String,
    val returnNumber: String,
    val originalInvoiceId: String,
    val originalInvoiceNumber: String,
    val shiftId: String,
    val dateLabel: String,
    val isLiveToday: Boolean,
    val lines: List<SimReturnLine>,
    val refundTotalIqd: Int,
    val refundAllocation: SimPaymentAllocation,
    val reason: String,
    val eventId: String,
    val customerId: String? = null
)

enum class SimCollectionPaymentMethod(val labelAr: String) {
    CASH("نقدي (الصندوق)"),
    CARD("بطاقة / تحويل إلكتروني")
}

enum class SimExpensePaymentMethod(val labelAr: String) {
    CASH("نقدي من الصندوق"),
    CARD("بطاقة إلكترونية"),
    BANK_TRANSFER("تحويل خارج الصندوق");

    val affectsCashDrawer: Boolean get() = this == CASH
}

enum class SimFinancialEntryType(val labelAr: String) {
    OPENING_CASH("رصيد افتتاحي للصندوق"),
    SALE_CASH("مبيعات نقدية"),
    SALE_CARD("مبيعات بطاقة (توضيحية)"),
    SALE_CREDIT("ذمم مبيعات آجلة"),
    SALE_REFUND_CASH("رد نقدي لمرتجع"),
    SALE_REFUND_CARD("رد بطاقة لمرتجع"),
    SALE_REFUND_CREDIT("تخفيض ذمة لمرتجع"),
    SUPPLIER_INVOICE("فاتورة مورد (ذمة دائنة)"),
    SUPPLIER_PAYMENT_CASH("سداد نقدي لمورد"),
    SUPPLIER_RETURN_CREDIT("إشعار دائن لمرتجع مورد"),
    CUSTOMER_COLLECTION_CASH("تحصيل نقدي من ذمة عميل"),
    CUSTOMER_COLLECTION_CARD("تحصيل بطاقة من ذمة عميل"),
    OPERATING_EXPENSE_CASH("مصروف تشغيلي نقدي"),
    OPERATING_EXPENSE_NON_CASH("مصروف تشغيلي غير نقدي"),
    CASH_IN("إيداع نقدي (Cash In)"),
    CASH_DROP("سحب نقدي (Cash Drop)")
}

enum class SimSupplierInvoicePaymentStatus(val labelAr: String) {
    UNPAID("غير مدفوعة"),
    PARTIALLY_PAID("مدفوعة جزئياً"),
    PAID("مدفوعة بالكامل")
}

data class SimFinancialEntry(
    val id: String,
    val eventId: String,
    val type: SimFinancialEntryType,
    val amountIqd: Int,
    val referenceId: String,
    val supplierId: String? = null,
    val shiftId: String? = null,
    val isLiveToday: Boolean = true,
    val note: String = "",
    val linkedInvoiceEntryId: String? = null,
    val customerId: String? = null,
    val actorName: String = "",
    val actorRole: String = "",
    val timestampLabel: String = ""
)

enum class SimShiftStatus(val labelAr: String) {
    OPEN("مفتوحة"),
    CLOSED("مغلقة")
}

data class SimShift(
    val id: String,
    val shiftCode: String,
    val labelAr: String,
    val pharmacistName: String,
    val status: SimShiftStatus,
    val openingCashIqd: Int,
    val countedCashIqd: Int? = null,
    val expectedCashAtCloseIqd: Int? = null,
    val varianceIqd: Int? = null,
    val closingNote: String? = null
)

enum class SimAlertSeverity {
    INFO,
    WARNING,
    CRITICAL
}

data class SimAlert(
    val id: String,
    val title: String,
    val description: String,
    val severity: SimAlertSeverity,
    val relatedSectionId: String,
    val referenceId: String
)

data class SimHistoricalDaySales(
    val dayLabel: String,
    val netSalesThousandsIqd: Int
)

enum class SimErrorCode {
    DUPLICATE_EVENT,
    ENTITY_NOT_FOUND,
    INVALID_QUANTITY,
    INVALID_AMOUNT,
    INVALID_STATE_TRANSITION,
    OVER_RECEIVE_NOT_ALLOWED,
    INSUFFICIENT_SELLABLE_STOCK,
    EMPTY_CART,
    INVALID_PAYMENT_ALLOCATION,
    RETURN_EXCEEDS_SOLD,
    RETURN_EXCEEDS_REFUNDABLE,
    NO_ACTIVE_SHIFT,
    SHIFT_ALREADY_OPEN,
    NEGATIVE_RESULT_PREVENTED,
    PERMISSION_DENIED
}

sealed interface SimActionResult {
    data class Accepted(
        val eventId: String,
        val summaryAr: String,
        val referenceId: String? = null
    ) : SimActionResult

    data class Rejected(
        val eventId: String,
        val code: SimErrorCode,
        val reasonAr: String
    ) : SimActionResult
}

data class SimulationEvent(
    val eventId: String,
    val actionName: String,
    val summaryAr: String,
    val referenceId: String? = null
)

data class SimulationState(
    val medicines: List<SimMedicine>,
    val suppliers: List<SimSupplier>,
    val batches: List<SimBatch>,
    val stockMovements: List<SimStockMovement>,
    val purchaseOrders: List<SimPurchaseOrder>,
    val goodsReceipts: List<SimGoodsReceipt>,
    val activeCart: List<SimCartLine>,
    val cartDiscountPercent: Int,
    val invoices: List<SimSaleInvoice>,
    val saleReturns: List<SimSaleReturn>,
    val financialEntries: List<SimFinancialEntry>,
    val shifts: List<SimShift>,
    val activeShiftId: String?,
    val historicalBaselineDays: List<SimHistoricalDaySales>,
    val reviewedAlertIds: Set<String>,
    val processedEventIds: Set<String>,
    val customAlerts: List<SimAlert>,
    val nextSequence: Int,
    val nextPoNumber: Int,
    val nextGrnNumber: Int,
    val nextInvoiceNumber: Int,
    val nextReturnNumber: Int,
    val nextBatchNumber: Int,
    val nextShiftNumber: Int,
    val nextMedicineNumber: Int = 11,
    val currentDateLabel: String = "2026-12-21",
    // --- Phase R4: Prescriptions, Demo Expenses & Virtual Staff ---
    val prescriptions: List<SimPrescription> = emptyList(),
    val demoExpenses: List<SimDemoExpense> = emptyList(),
    val staffMembers: List<SimStaffMember> = emptyList(),
    val linkedPrescriptionId: String? = null,
    val nextPrescriptionNumber: Int = 505,
    val nextExpenseNumber: Int = 601,
    // --- Phase R5: Digital Office virtual operational notes ---
    val officeNotes: List<SimOfficeNote> = emptyList(),
    val nextOfficeNoteNumber: Int = 701,
    // --- Phase V7: Demo session user, in-memory audit log, and supplier counter ---
    val activeDemoUserId: String = "st_01",
    val auditEntries: List<SimAuditEntry> = emptyList(),
    val nextSupplierNumber: Int = 5,
    // --- Phase O2: Customer Ledger accounts ---
    val customers: List<SimCustomer> = emptyList(),
    val nextCustomerNumber: Int = 4
)

/**
 * In-memory session audit trail entry for V7 customer-facing exploration.
 * Explicitly demo-scoped — not tamper-evident production or cloud auditing.
 */
enum class SimAuditOutcome(val labelAr: String) {
    ALLOWED("مقبول"),
    DENIED("مرفوض — صلاحية"),
    FAILED("مرفوض")
}

data class SimAuditEntry(
    val id: String,
    val eventId: String,
    val sequence: Int,
    val dateLabel: String,
    val actorName: String,
    val actorRole: String,
    val categoryAr: String,
    val titleAr: String,
    val detailAr: String,
    val referenceId: String? = null,
    val outcome: SimAuditOutcome = SimAuditOutcome.ALLOWED,
    val timestampLabel: String = ""
)

// --- Phase R4 Domain Models (strictly fictional/demo in-memory records) ---

enum class SimPrescriptionStatus(val labelAr: String) {
    NEW("جديدة"),
    UNDER_REVIEW("قيد المراجعة"),
    APPROVED("معتمدة"),
    DISPENSED("مصروفة"),
    REJECTED("مرفوضة")
}

data class SimPrescriptionLine(
    val medicineId: String,
    val quantityPacks: Int,
    val dosageInstructions: String
)

data class SimPrescription(
    val id: String,
    val rxNumber: String,
    val patientAlias: String,
    val patientAgeLabel: String,
    val doctorName: String,
    val clinicName: String,
    val dateLabel: String,
    val status: SimPrescriptionStatus,
    val lines: List<SimPrescriptionLine>,
    val reviewNote: String = "",
    val linkedInvoiceId: String? = null,
    val linkedInvoiceNumber: String? = null
)

enum class SimExpenseCategory(val labelAr: String) {
    RENT("إيجار تجريبي"),
    UTILITIES("كهرباء ومرافق"),
    SALARY_DEMO("أجور تقديرية"),
    MAINTENANCE("صيانة"),
    SUPPLIES("مستلزمات تشغيل")
}

/**
 * Operating expense record. Legacy R4 estimates keep [isActualExpense] = false and non-cash method;
 * O2 actual operating expenses set [isActualExpense] = true and post a single matching financial entry.
 */
data class SimDemoExpense(
    val id: String,
    val expenseNumber: String,
    val category: SimExpenseCategory,
    val title: String,
    val amountIqd: Int,
    val dateLabel: String,
    val shiftId: String?,
    val note: String = "",
    val eventId: String,
    val paymentMethod: SimExpensePaymentMethod = SimExpensePaymentMethod.BANK_TRANSFER,
    val actorName: String = "",
    val actorRole: String = "",
    val timestampLabel: String = "",
    val isActualExpense: Boolean = false
)

/**
 * Independent customer account for O2 Customer Ledger & Accounts Receivable (in-memory only).
 */
data class SimCustomer(
    val id: String,
    val code: String,
    val fullName: String,
    val phone: String = "",
    val creditLimitIqd: Int = 0,
    val note: String = "",
    val isActive: Boolean = true
)

/**
 * Virtual staff member directory item for Module 08 (no real auth/attendance/payroll).
 */
data class SimStaffMember(
    val id: String,
    val code: String,
    val fullName: String,
    val roleTitle: String,
    val branchLabel: String,
    val scheduledShiftLabel: String,
    val accessSummary: String,
    val isOnRoster: Boolean
)

/**
 * Virtual internal memo / operational note for Module 09 Digital Office.
 * Strictly in-memory demo correspondence (zero cloud archiving, email, or e-signature).
 */
data class SimOfficeNote(
    val id: String,
    val noteNumber: String,
    val title: String,
    val body: String,
    val categoryLabel: String,
    val relatedDocRef: String? = null,
    val dateLabel: String,
    val status: String = "مكتمل"
)

