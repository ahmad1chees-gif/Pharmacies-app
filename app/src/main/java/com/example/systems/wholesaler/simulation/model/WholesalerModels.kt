package com.example.systems.wholesaler.simulation.model

/**
 * Core immutable data models for the Pharmaceutical Wholesaler Management System (Phase 3).
 *
 * Strict isolation guarantee:
 * - Zero imports from Pharmacy's `com.example.simulation.*`.
 * - Every entity uses `wh_` prefixed identifiers.
 * - Available vs reserved vs damaged vs isolated stock buckets are tracked explicitly.
 * - Issued wholesale invoices NEVER automatically count as collected cash.
 */

enum class WholesalerBatchStatus(val labelAr: String) {
    AVAILABLE("متاح للتجهيز"),
    NEAR_EXPIRY("قريب الانتهاء"),
    QUARANTINED("محجور"),
    EXPIRED("منتهي الصلاحية"),
    DAMAGED("تالف معزول")
}

data class WholesalerProduct(
    val id: String,
    val skuCode: String,
    val tradeName: String,
    val genericName: String,
    val packLabel: String,
    val wholesalePriceIqd: Int,
    val minOrderPacks: Int = 5
)

data class WholesalerBatch(
    val id: String,
    val batchNumber: String,
    val productId: String,
    val storageLocation: String,
    val expiryDateLabel: String,
    val daysToExpiry: Int,
    val status: WholesalerBatchStatus,
    val availableQty: Int,
    val reservedQty: Int,
    val damagedQty: Int,
    val isolatedQty: Int,
    val unitCostIqd: Int
) {
    val totalQty: Int get() = availableQty + reservedQty + damagedQty + isolatedQty

    /**
     * Only non-expired AVAILABLE or NEAR_EXPIRY batches with positive available stock
     * are eligible for order reservation and picking (FEFO).
     */
    val isPickEligible: Boolean
        get() = (status == WholesalerBatchStatus.AVAILABLE || status == WholesalerBatchStatus.NEAR_EXPIRY) &&
            daysToExpiry > 0 &&
            availableQty > 0
}

enum class WholesalerCustomerStatus(val labelAr: String) {
    ACTIVE("نشط"),
    CREDIT_HOLD("موقوف ائتمانياً")
}

data class WholesalerCustomer(
    val id: String,
    val customerCode: String,
    val pharmacyName: String,
    val cityTerritory: String,
    val creditLimitIqd: Int,
    val receivableBalanceIqd: Int,
    val paymentTermsDays: Int,
    val accountStatus: WholesalerCustomerStatus
) {
    val availableCreditIqd: Int get() = (creditLimitIqd - receivableBalanceIqd).coerceAtLeast(0)
}

enum class WholesalerOrderStatus(val labelAr: String) {
    INCOMING("وارد بانتظار المراجعة"),
    APPROVED_RESERVED("معتمد ومحجوز"),
    PICKING("قيد التجهيز"),
    INVOICED("مفوتر"),
    CANCELLED("ملغى")
}

data class WholesalerOrderLine(
    val productId: String,
    val requestedPaidPacks: Int,
    val bonusFocPacks: Int = 0,
    val unitWholesalePriceIqd: Int
) {
    val totalPacksToReserve: Int get() = requestedPaidPacks + bonusFocPacks
    val lineAmountIqd: Int get() = requestedPaidPacks * unitWholesalePriceIqd
}

data class WholesalerBatchAllocation(
    val productId: String,
    val batchId: String,
    val batchNumber: String,
    val quantity: Int
)

data class WholesalerOrder(
    val id: String,
    val orderNumber: String,
    val customerId: String,
    val dateLabel: String,
    val status: WholesalerOrderStatus,
    val lines: List<WholesalerOrderLine>,
    val allocations: List<WholesalerBatchAllocation> = emptyList(),
    val linkedInvoiceId: String? = null,
    val note: String = ""
) {
    val totalAmountIqd: Int get() = lines.sumOf { it.lineAmountIqd }
    val totalPacksRequested: Int get() = lines.sumOf { it.totalPacksToReserve }
}

enum class WholesalerInvoicePaymentStatus(val labelAr: String) {
    UNPAID("غير محصّلة"),
    PARTIALLY_PAID("محصّلة جزئياً"),
    PAID("محصّلة بالكامل")
}

/**
 * Wholesale invoice representing issued B2B revenue & customer receivable.
 * Issuing an invoice ALWAYS starts with [collectedIqd] = 0 ([UNPAID]); cash collection
 * must be recorded separately so revenue is never confused with collected liquidity.
 */
data class WholesalerInvoice(
    val id: String,
    val invoiceNumber: String,
    val orderId: String,
    val customerId: String,
    val dateLabel: String,
    val totalIqd: Int,
    val collectedIqd: Int,
    val isCreditSale: Boolean = true
) {
    val remainingIqd: Int get() = (totalIqd - collectedIqd).coerceAtLeast(0)

    val paymentStatus: WholesalerInvoicePaymentStatus
        get() = when {
            collectedIqd <= 0 -> WholesalerInvoicePaymentStatus.UNPAID
            collectedIqd >= totalIqd -> WholesalerInvoicePaymentStatus.PAID
            else -> WholesalerInvoicePaymentStatus.PARTIALLY_PAID
        }
}

enum class WholesalerErrorCode {
    DUPLICATE_EVENT,
    ENTITY_NOT_FOUND,
    INVALID_QUANTITY,
    INVALID_STATE_TRANSITION,
    INSUFFICIENT_AVAILABLE_STOCK,
    EXPIRED_BATCH_NOT_ALLOWED,
    CREDIT_LIMIT_EXCEEDED,
    CUSTOMER_ON_CREDIT_HOLD
}

sealed interface WholesalerActionResult {
    data class Accepted(
        val eventId: String,
        val summaryAr: String,
        val referenceId: String? = null
    ) : WholesalerActionResult

    data class Rejected(
        val eventId: String,
        val code: WholesalerErrorCode,
        val reasonAr: String
    ) : WholesalerActionResult
}

data class WholesalerEvent(
    val eventId: String,
    val actionName: String,
    val summaryAr: String,
    val referenceId: String? = null
)

data class WholesalerState(
    val wholesalerName: String,
    val currentDateLabel: String,
    val products: List<WholesalerProduct>,
    val batches: List<WholesalerBatch>,
    val customers: List<WholesalerCustomer>,
    val orders: List<WholesalerOrder>,
    val invoices: List<WholesalerInvoice>,
    val processedEventIds: Set<String> = emptySet(),
    val nextInvoiceNumber: Int = 9003
)
