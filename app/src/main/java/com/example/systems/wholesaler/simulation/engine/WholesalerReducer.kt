package com.example.systems.wholesaler.simulation.engine

import com.example.systems.wholesaler.simulation.action.WholesalerAction
import com.example.systems.wholesaler.simulation.model.WholesalerActionResult
import com.example.systems.wholesaler.simulation.model.WholesalerBatchAllocation
import com.example.systems.wholesaler.simulation.model.WholesalerBatchStatus
import com.example.systems.wholesaler.simulation.model.WholesalerCustomerStatus
import com.example.systems.wholesaler.simulation.model.WholesalerErrorCode
import com.example.systems.wholesaler.simulation.model.WholesalerEvent
import com.example.systems.wholesaler.simulation.model.WholesalerInvoice
import com.example.systems.wholesaler.simulation.model.WholesalerOrderStatus
import com.example.systems.wholesaler.simulation.model.WholesalerState
import com.example.systems.wholesaler.simulation.seed.WholesalerSeedData

data class WholesalerTransition(
    val newState: WholesalerState,
    val result: WholesalerActionResult,
    val event: WholesalerEvent? = null
)

/**
 * Pure, atomic reducer for the Pharmaceutical Wholesaler foundation (Phase 3).
 *
 * Guarantees:
 * - Idempotency via [WholesalerState.processedEventIds].
 * - Never reserves expired, quarantined, or damaged batches.
 * - Never reserves more than available quantity.
 * - Enforces customer credit hold & credit limit before approval.
 * - Issuing an invoice starts with collectedIqd = 0 (unpaid receivable — NOT cash collection).
 * - Cancelling a reserved/picking order releases reserved stock back to available stock.
 */
object WholesalerReducer {

    fun reduce(state: WholesalerState, action: WholesalerAction): WholesalerTransition {
        if (action.eventId.isBlank()) {
            return reject(state, action.eventId, WholesalerErrorCode.INVALID_STATE_TRANSITION, "معرّف الحدث فارغ.")
        }
        if (action.eventId in state.processedEventIds) {
            return reject(state, action.eventId, WholesalerErrorCode.DUPLICATE_EVENT, "تم تنفيذ هذا الحدث مسبقاً.")
        }

        return when (action) {
            is WholesalerAction.ApproveAndReserveOrder -> approveAndReserve(state, action)
            is WholesalerAction.StartOrderPicking -> startPicking(state, action)
            is WholesalerAction.IssueWholesaleInvoice -> issueInvoice(state, action)
            is WholesalerAction.CancelOrder -> cancelOrder(state, action)
            is WholesalerAction.ReserveBatchQuantity -> reserveBatchQuantity(state, action)
            is WholesalerAction.ResetDemo -> {
                val fresh = WholesalerSeedData.createInitialState().copy(
                    processedEventIds = setOf(action.eventId)
                )
                accept(fresh, action.eventId, "ResetDemo", "تمت إعادة ضبط بيانات المذخر التجريبية.")
            }
        }
    }

    private fun approveAndReserve(
        state: WholesalerState,
        action: WholesalerAction.ApproveAndReserveOrder
    ): WholesalerTransition {
        val order = state.orders.firstOrNull { it.id == action.orderId }
            ?: return reject(state, action.eventId, WholesalerErrorCode.ENTITY_NOT_FOUND, "الطلب غير موجود.")
        if (order.status != WholesalerOrderStatus.INCOMING) {
            return reject(state, action.eventId, WholesalerErrorCode.INVALID_STATE_TRANSITION, "يمكن اعتماد الطلبات الواردة فقط.")
        }
        val customer = state.customers.firstOrNull { it.id == order.customerId }
            ?: return reject(state, action.eventId, WholesalerErrorCode.ENTITY_NOT_FOUND, "العميل غير موجود.")
        if (customer.accountStatus == WholesalerCustomerStatus.CREDIT_HOLD) {
            return reject(state, action.eventId, WholesalerErrorCode.CUSTOMER_ON_CREDIT_HOLD, "حساب الصيدلية موقوف ائتمانياً.")
        }
        if (order.totalAmountIqd > customer.availableCreditIqd) {
            return reject(state, action.eventId, WholesalerErrorCode.CREDIT_LIMIT_EXCEEDED, "قيمة الطلب تتجاوز سقف الائتمان المتاح للعميل.")
        }

        // Reserve FEFO across non-expired eligible batches only
        val mutableBatches = state.batches.toMutableList()
        val allocations = mutableListOf<WholesalerBatchAllocation>()

        for (line in order.lines) {
            var remaining = line.totalPacksToReserve
            if (remaining <= 0) {
                return reject(state, action.eventId, WholesalerErrorCode.INVALID_QUANTITY, "كمية الطلب غير صالحة.")
            }
            val eligibleIndices = mutableBatches.indices
                .filter { idx ->
                    val b = mutableBatches[idx]
                    b.productId == line.productId && b.isPickEligible
                }
                .sortedBy { mutableBatches[it].daysToExpiry }

            val totalEligibleAvailable = eligibleIndices.sumOf { mutableBatches[it].availableQty }
            if (totalEligibleAvailable < remaining) {
                return reject(
                    state,
                    action.eventId,
                    WholesalerErrorCode.INSUFFICIENT_AVAILABLE_STOCK,
                    "الرصيد الصالح المتاح غير كافٍ لحجز الصنف المطلوب (الدفعات المنتهية أو المحجورة مستبعدة)."
                )
            }

            for (idx in eligibleIndices) {
                if (remaining <= 0) break
                val batch = mutableBatches[idx]
                val take = minOf(remaining, batch.availableQty)
                mutableBatches[idx] = batch.copy(
                    availableQty = batch.availableQty - take,
                    reservedQty = batch.reservedQty + take
                )
                allocations.add(
                    WholesalerBatchAllocation(
                        productId = line.productId,
                        batchId = batch.id,
                        batchNumber = batch.batchNumber,
                        quantity = take
                    )
                )
                remaining -= take
            }
        }

        val updatedOrders = state.orders.map {
            if (it.id == order.id) {
                it.copy(
                    status = WholesalerOrderStatus.APPROVED_RESERVED,
                    allocations = allocations
                )
            } else it
        }
        return accept(
            state.copy(
                batches = mutableBatches,
                orders = updatedOrders,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "ApproveAndReserveOrder",
            "تم اعتماد الطلب ${order.orderNumber} وحجز الكميات وفق FEFO.",
            order.id
        )
    }

    private fun startPicking(
        state: WholesalerState,
        action: WholesalerAction.StartOrderPicking
    ): WholesalerTransition {
        val order = state.orders.firstOrNull { it.id == action.orderId }
            ?: return reject(state, action.eventId, WholesalerErrorCode.ENTITY_NOT_FOUND, "الطلب غير موجود.")
        if (order.status != WholesalerOrderStatus.APPROVED_RESERVED) {
            return reject(state, action.eventId, WholesalerErrorCode.INVALID_STATE_TRANSITION, "يجب اعتماد وحجز الطلب قبل بدء التجهيز.")
        }
        val updatedOrders = state.orders.map {
            if (it.id == order.id) it.copy(status = WholesalerOrderStatus.PICKING) else it
        }
        return accept(
            state.copy(
                orders = updatedOrders,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "StartOrderPicking",
            "بدأ تجهيز الطلب ${order.orderNumber}.",
            order.id
        )
    }

    private fun issueInvoice(
        state: WholesalerState,
        action: WholesalerAction.IssueWholesaleInvoice
    ): WholesalerTransition {
        val order = state.orders.firstOrNull { it.id == action.orderId }
            ?: return reject(state, action.eventId, WholesalerErrorCode.ENTITY_NOT_FOUND, "الطلب غير موجود.")
        if (order.status != WholesalerOrderStatus.APPROVED_RESERVED && order.status != WholesalerOrderStatus.PICKING) {
            return reject(state, action.eventId, WholesalerErrorCode.INVALID_STATE_TRANSITION, "يمكن إصدار الفاتورة للطلبات المعتمدة أو قيد التجهيز فقط.")
        }
        val customer = state.customers.firstOrNull { it.id == order.customerId }
            ?: return reject(state, action.eventId, WholesalerErrorCode.ENTITY_NOT_FOUND, "العميل غير موجود.")

        val invoiceId = "wh_inv_${state.nextInvoiceNumber}"
        val invoiceNumber = "WHINV-${state.nextInvoiceNumber}"
        // Strictly unpaid on issuance: issuing an invoice creates a receivable, NOT cash collection.
        val invoice = WholesalerInvoice(
            id = invoiceId,
            invoiceNumber = invoiceNumber,
            orderId = order.id,
            customerId = customer.id,
            dateLabel = state.currentDateLabel,
            totalIqd = order.totalAmountIqd,
            collectedIqd = 0,
            isCreditSale = true
        )

        // Deduct reserved allocation upon invoicing (stock leaves warehouse reservation)
        val releasedByBatch = order.allocations.groupBy { it.batchId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
        val updatedBatches = state.batches.map { batch ->
            val takeReserved = releasedByBatch[batch.id] ?: 0
            if (takeReserved > 0) {
                batch.copy(reservedQty = (batch.reservedQty - takeReserved).coerceAtLeast(0))
            } else batch
        }

        val updatedCustomers = state.customers.map {
            if (it.id == customer.id) {
                it.copy(receivableBalanceIqd = it.receivableBalanceIqd + invoice.totalIqd)
            } else it
        }
        val updatedOrders = state.orders.map {
            if (it.id == order.id) {
                it.copy(
                    status = WholesalerOrderStatus.INVOICED,
                    linkedInvoiceId = invoiceId
                )
            } else it
        }

        return accept(
            state.copy(
                batches = updatedBatches,
                customers = updatedCustomers,
                orders = updatedOrders,
                invoices = listOf(invoice) + state.invoices,
                nextInvoiceNumber = state.nextInvoiceNumber + 1,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "IssueWholesaleInvoice",
            "أُصدرت الفاتورة $invoiceNumber كذمة آجلة غير محصّلة.",
            invoiceId
        )
    }

    private fun cancelOrder(
        state: WholesalerState,
        action: WholesalerAction.CancelOrder
    ): WholesalerTransition {
        val order = state.orders.firstOrNull { it.id == action.orderId }
            ?: return reject(state, action.eventId, WholesalerErrorCode.ENTITY_NOT_FOUND, "الطلب غير موجود.")
        if (order.status == WholesalerOrderStatus.INVOICED || order.status == WholesalerOrderStatus.CANCELLED) {
            return reject(state, action.eventId, WholesalerErrorCode.INVALID_STATE_TRANSITION, "لا يمكن إلغاء طلب مفوتر أو ملغى مسبقاً.")
        }

        // Release any reserved quantities back to available stock
        val releaseByBatch = order.allocations.groupBy { it.batchId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
        val updatedBatches = state.batches.map { batch ->
            val releaseQty = releaseByBatch[batch.id] ?: 0
            if (releaseQty > 0) {
                batch.copy(
                    availableQty = batch.availableQty + releaseQty,
                    reservedQty = (batch.reservedQty - releaseQty).coerceAtLeast(0)
                )
            } else batch
        }

        val updatedOrders = state.orders.map {
            if (it.id == order.id) {
                it.copy(
                    status = WholesalerOrderStatus.CANCELLED,
                    allocations = emptyList()
                )
            } else it
        }

        return accept(
            state.copy(
                batches = updatedBatches,
                orders = updatedOrders,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "CancelOrder",
            "تم إلغاء الطلب ${order.orderNumber} وتحرير أي كميات محجوزة.",
            order.id
        )
    }

    private fun reserveBatchQuantity(
        state: WholesalerState,
        action: WholesalerAction.ReserveBatchQuantity
    ): WholesalerTransition {
        if (action.quantity <= 0) {
            return reject(state, action.eventId, WholesalerErrorCode.INVALID_QUANTITY, "الكمية المطلوب حجزها يجب أن تكون موجبة.")
        }
        val batch = state.batches.firstOrNull { it.id == action.batchId }
            ?: return reject(state, action.eventId, WholesalerErrorCode.ENTITY_NOT_FOUND, "الدفعة غير موجودة.")
        if (batch.status == WholesalerBatchStatus.EXPIRED || batch.daysToExpiry <= 0) {
            return reject(state, action.eventId, WholesalerErrorCode.EXPIRED_BATCH_NOT_ALLOWED, "لا يمكن حجز دفعة منتهية الصلاحية.")
        }
        if (!batch.isPickEligible) {
            return reject(state, action.eventId, WholesalerErrorCode.INVALID_STATE_TRANSITION, "الدفعة غير مؤهلة للحجز (محجورة أو تالفة).")
        }
        if (action.quantity > batch.availableQty) {
            return reject(state, action.eventId, WholesalerErrorCode.INSUFFICIENT_AVAILABLE_STOCK, "الكمية المطلوبة أكبر من المتاح في الدفعة.")
        }

        val updatedBatches = state.batches.map {
            if (it.id == batch.id) {
                it.copy(
                    availableQty = it.availableQty - action.quantity,
                    reservedQty = it.reservedQty + action.quantity
                )
            } else it
        }

        return accept(
            state.copy(
                batches = updatedBatches,
                processedEventIds = state.processedEventIds + action.eventId
            ),
            action.eventId,
            "ReserveBatchQuantity",
            "تم حجز ${action.quantity} وحدة من الدفعة ${batch.batchNumber}.",
            batch.id
        )
    }

    private fun accept(
        newState: WholesalerState,
        eventId: String,
        actionName: String,
        summaryAr: String,
        referenceId: String? = null
    ): WholesalerTransition = WholesalerTransition(
        newState = newState,
        result = WholesalerActionResult.Accepted(eventId, summaryAr, referenceId),
        event = WholesalerEvent(eventId, actionName, summaryAr, referenceId)
    )

    private fun reject(
        state: WholesalerState,
        eventId: String,
        code: WholesalerErrorCode,
        reasonAr: String
    ): WholesalerTransition = WholesalerTransition(
        newState = state,
        result = WholesalerActionResult.Rejected(eventId, code, reasonAr),
        event = null
    )
}
