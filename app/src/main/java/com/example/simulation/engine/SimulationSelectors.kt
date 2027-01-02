package com.example.simulation.engine

import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimAlert
import com.example.simulation.model.SimAlertSeverity
import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimCustomer
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimSaleLineBatchPick
import com.example.simulation.model.SimSupplierInvoicePaymentStatus
import com.example.simulation.model.SimulationState
import com.example.simulation.seed.SimulationSeedData

data class SimCustomerAccountSummary(
    val customer: SimCustomer,
    val totalCreditSalesIqd: Int,
    val totalCreditReturnsIqd: Int,
    val totalCollectedCashIqd: Int,
    val totalCollectedCardIqd: Int,
    val outstandingIqd: Int,
    val invoiceCount: Int
) {
    val totalCollectedIqd: Int get() = totalCollectedCashIqd + totalCollectedCardIqd
    val totalCreditsAppliedIqd: Int get() = totalCreditReturnsIqd + totalCollectedIqd
}

data class SimSupplierInvoicePaymentSummary(
    val invoiceEntryId: String,
    val poId: String,
    val supplierId: String,
    val invoiceAmountIqd: Int,
    val paidAmountIqd: Int,
    val remainingIqd: Int,
    val status: SimSupplierInvoicePaymentStatus
)

data class SimStockBuckets(
    val available: Int,
    val reserved: Int,
    val damaged: Int,
    val isolated: Int
) {
    val total: Int get() = available + reserved + damaged + isolated
}

data class SimCartTotals(
    val itemCount: Int,
    val subtotalIqd: Int,
    val discountIqd: Int,
    val netTotalIqd: Int
)

data class SimFinanceSummary(
    val grossSalesIqd: Int,
    val discountsIqd: Int,
    val returnsIqd: Int,
    val netSalesIqd: Int,
    val estimatedCogsIqd: Int,
    val estimatedGrossProfitIqd: Int,
    val cashSalesNetIqd: Int,
    val cardSalesNetIqd: Int,
    val customerReceivablesIqd: Int,
    val supplierPayablesIqd: Int,
    val activeShiftCashBoxIqd: Int,
    val customerCollectionsCashIqd: Int = 0,
    val customerCollectionsCardIqd: Int = 0,
    val operatingExpensesCashIqd: Int = 0,
    val operatingExpensesNonCashIqd: Int = 0,
    val operatingExpensesTotalIqd: Int = 0,
    val netOperatingProfitIqd: Int = estimatedGrossProfitIqd - operatingExpensesTotalIqd,
    val cashInTotalIqd: Int = 0,
    val cashDropTotalIqd: Int = 0
)

data class SimDailySalesPoint(
    val label: String,
    val netSalesIqd: Int,
    val isLiveToday: Boolean
)

data class SimMedicineMovementRank(
    val medicineId: String,
    val tradeName: String,
    val netSoldPacks: Int,
    val sellableStockPacks: Int
)

data class SimExpiryRiskBucket(
    val maxDays: Int,
    val batchCount: Int,
    val totalUnits: Int,
    val estimatedValueIqd: Int
)

data class SimAnalyticsSummary(
    val liveTodayNetSalesIqd: Int,
    val invoiceCount: Int,
    val averageInvoiceIqd: Int,
    val sellableInventoryValueIqd: Int,
    val dailySeries: List<SimDailySalesPoint>,
    val topMovers: List<SimMedicineMovementRank>,
    val expiryRiskBuckets: List<SimExpiryRiskBucket>
)

/**
 * Pure derived selectors over [SimulationState].
 * Every KPI, balance, alert, and chart point is computed dynamically from the actual entities
 * so headline numbers can never contradict table details.
 */
object SimulationSelectors {

    fun sellableStockFor(state: SimulationState, medicineId: String): Int =
        state.batches
            .filter { it.medicineId == medicineId && it.isDispenseEligible }
            .sumOf { it.availableQty }

    fun totalStockBuckets(state: SimulationState): SimStockBuckets = SimStockBuckets(
        available = state.batches.sumOf { if (it.isDispenseEligible) it.availableQty else 0 },
        reserved = state.batches.sumOf { it.reservedQty },
        damaged = state.batches.sumOf { it.damagedQty },
        isolated = state.batches.sumOf { it.isolatedQty }
    )

    fun inventoryValuationIqd(state: SimulationState): Int =
        state.batches
            .filter { it.isDispenseEligible }
            .sumOf { it.availableQty * it.unitCostIqd }

    fun nearExpiryBatches(state: SimulationState): List<SimBatch> =
        state.batches
            .filter { it.daysToExpiry in 1..SimulationSeedData.NEAR_EXPIRY_THRESHOLD_DAYS && it.availableQty > 0 }
            .sortedBy { it.daysToExpiry }

    fun quarantinedBatches(state: SimulationState): List<SimBatch> =
        state.batches.filter { it.status == SimBatchStatus.QUARANTINED || (it.isolatedQty > 0 && it.status != SimBatchStatus.EXPIRED) }

    fun expiredBatches(state: SimulationState): List<SimBatch> =
        state.batches.filter { it.status == SimBatchStatus.EXPIRED || it.daysToExpiry <= 0 }

    fun damagedBatches(state: SimulationState): List<SimBatch> =
        state.batches.filter { it.damagedQty > 0 || it.status == SimBatchStatus.DAMAGED_ISOLATED }

    fun fefoPlan(state: SimulationState, medicineId: String, requestedQty: Int): Pair<List<SimSaleLineBatchPick>, Int> =
        SimulationCalculators.planFefoPick(state.batches, medicineId, requestedQty)

    fun cartTotals(state: SimulationState): SimCartTotals {
        val subtotal = state.activeCart.sumOf { line ->
            val price = state.medicines.firstOrNull { it.id == line.medicineId }?.salePriceIqd ?: 0
            price * line.quantity
        }
        val discount = SimulationCalculators.discountAmountIqd(subtotal, state.cartDiscountPercent)
        return SimCartTotals(
            itemCount = state.activeCart.sumOf { it.quantity },
            subtotalIqd = subtotal,
            discountIqd = discount,
            netTotalIqd = SimulationCalculators.netTotalIqd(subtotal, state.cartDiscountPercent)
        )
    }

    fun supplierInvoicedTotalIqd(state: SimulationState, supplierId: String): Int =
        state.financialEntries
            .filter { it.supplierId == supplierId && it.type == SimFinancialEntryType.SUPPLIER_INVOICE }
            .sumOf { it.amountIqd }

    fun supplierCashPaidIqd(state: SimulationState, supplierId: String): Int =
        state.financialEntries
            .filter { it.supplierId == supplierId && it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH }
            .sumOf { it.amountIqd }

    fun supplierReturnCreditsIqd(state: SimulationState, supplierId: String): Int =
        state.financialEntries
            .filter { it.supplierId == supplierId && it.type == SimFinancialEntryType.SUPPLIER_RETURN_CREDIT }
            .sumOf { it.amountIqd }

    /**
     * Signed supplier balance: positive = pharmacy owes supplier (AP);
     * negative = credit balance in favor of the pharmacy (e.g., return credits exceeding invoices).
     */
    fun supplierNetBalanceIqd(state: SimulationState, supplierId: String): Int =
        supplierInvoicedTotalIqd(state, supplierId) -
            supplierCashPaidIqd(state, supplierId) -
            supplierReturnCreditsIqd(state, supplierId)

    /**
     * Explicit credit balance in favor of the pharmacy when cash paid + return credits exceed invoiced total.
     */
    fun supplierCreditBalanceIqd(state: SimulationState, supplierId: String): Int =
        (-supplierNetBalanceIqd(state, supplierId)).coerceAtLeast(0)

    /**
     * Amount payable to the supplier (AP). Callers that need to display overpayments or return
     * credit balances must also read [supplierNetBalanceIqd] / [supplierCreditBalanceIqd].
     */
    fun supplierOutstandingIqd(state: SimulationState, supplierId: String): Int =
        supplierNetBalanceIqd(state, supplierId).coerceAtLeast(0)

    fun supplierInvoicePaymentSummary(
        state: SimulationState,
        invoiceEntryId: String
    ): SimSupplierInvoicePaymentSummary? {
        val invoice = state.financialEntries.firstOrNull {
            it.id == invoiceEntryId && it.type == SimFinancialEntryType.SUPPLIER_INVOICE
        } ?: return null
        val supId = invoice.supplierId ?: return null
        val paid = state.financialEntries
            .filter {
                it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH &&
                    it.linkedInvoiceEntryId == invoice.id &&
                    it.supplierId == supId
            }
            .sumOf { it.amountIqd }
        val remaining = (invoice.amountIqd - paid).coerceAtLeast(0)
        val status = when {
            paid <= 0 && invoice.amountIqd > 0 -> SimSupplierInvoicePaymentStatus.UNPAID
            paid >= invoice.amountIqd -> SimSupplierInvoicePaymentStatus.PAID
            else -> SimSupplierInvoicePaymentStatus.PARTIALLY_PAID
        }
        return SimSupplierInvoicePaymentSummary(
            invoiceEntryId = invoice.id,
            poId = invoice.referenceId,
            supplierId = supId,
            invoiceAmountIqd = invoice.amountIqd,
            paidAmountIqd = paid,
            remainingIqd = remaining,
            status = status
        )
    }

    fun supplierInvoicePaymentSummaries(
        state: SimulationState,
        supplierId: String
    ): List<SimSupplierInvoicePaymentSummary> =
        state.financialEntries
            .filter { it.type == SimFinancialEntryType.SUPPLIER_INVOICE && it.supplierId == supplierId }
            .mapNotNull { supplierInvoicePaymentSummary(state, it.id) }

    fun unallocatedSupplierPaymentsIqd(state: SimulationState, supplierId: String): Int =
        state.financialEntries
            .filter {
                it.supplierId == supplierId &&
                    it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH &&
                    it.linkedInvoiceEntryId == null
            }
            .sumOf { it.amountIqd }

    fun totalPayablesIqd(state: SimulationState): Int =
        state.suppliers.sumOf { supplierOutstandingIqd(state, it.id) }

    fun customerCreditSalesIqd(state: SimulationState, customerId: String): Int =
        state.financialEntries
            .filter { it.customerId == customerId && it.type == SimFinancialEntryType.SALE_CREDIT }
            .sumOf { it.amountIqd }

    fun customerCreditReturnsIqd(state: SimulationState, customerId: String): Int =
        state.financialEntries
            .filter { it.customerId == customerId && it.type == SimFinancialEntryType.SALE_REFUND_CREDIT }
            .sumOf { it.amountIqd }

    fun customerCollectedCashIqd(state: SimulationState, customerId: String): Int =
        state.financialEntries
            .filter { it.customerId == customerId && it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CASH }
            .sumOf { it.amountIqd }

    fun customerCollectedCardIqd(state: SimulationState, customerId: String): Int =
        state.financialEntries
            .filter { it.customerId == customerId && it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CARD }
            .sumOf { it.amountIqd }

    fun customerNetBalanceIqd(state: SimulationState, customerId: String): Int =
        customerCreditSalesIqd(state, customerId) -
            customerCreditReturnsIqd(state, customerId) -
            customerCollectedCashIqd(state, customerId) -
            customerCollectedCardIqd(state, customerId)

    fun customerOutstandingIqd(state: SimulationState, customerId: String): Int =
        customerNetBalanceIqd(state, customerId).coerceAtLeast(0)

    fun customerAccountSummary(state: SimulationState, customerId: String): SimCustomerAccountSummary? {
        val customer = state.customers.firstOrNull { it.id == customerId } ?: return null
        return SimCustomerAccountSummary(
            customer = customer,
            totalCreditSalesIqd = customerCreditSalesIqd(state, customerId),
            totalCreditReturnsIqd = customerCreditReturnsIqd(state, customerId),
            totalCollectedCashIqd = customerCollectedCashIqd(state, customerId),
            totalCollectedCardIqd = customerCollectedCardIqd(state, customerId),
            outstandingIqd = customerOutstandingIqd(state, customerId),
            invoiceCount = state.invoices.count { it.customerId == customerId }
        )
    }

    fun allCustomerSummaries(state: SimulationState): List<SimCustomerAccountSummary> =
        state.customers.mapNotNull { customerAccountSummary(state, it.id) }

    fun customerLedgerEntries(state: SimulationState, customerId: String): List<SimFinancialEntry> =
        state.financialEntries
            .filter {
                it.customerId == customerId && (
                    it.type == SimFinancialEntryType.SALE_CREDIT ||
                        it.type == SimFinancialEntryType.SALE_REFUND_CREDIT ||
                        it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CASH ||
                        it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CARD
                    )
            }
            .reversed()

    fun customerReceivablesIqd(state: SimulationState): Int {
        val creditSales = state.financialEntries.filter { it.type == SimFinancialEntryType.SALE_CREDIT }.sumOf { it.amountIqd }
        val creditRefunds = state.financialEntries.filter { it.type == SimFinancialEntryType.SALE_REFUND_CREDIT }.sumOf { it.amountIqd }
        val collected = state.financialEntries.filter {
            it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CASH ||
                it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CARD
        }.sumOf { it.amountIqd }
        return (creditSales - creditRefunds - collected).coerceAtLeast(0)
    }

    fun shiftCashMovements(state: SimulationState, shiftId: String): List<SimFinancialEntry> =
        state.financialEntries
            .filter {
                it.shiftId == shiftId && (
                    it.type == SimFinancialEntryType.OPENING_CASH ||
                        it.type == SimFinancialEntryType.SALE_CASH ||
                        it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CASH ||
                        it.type == SimFinancialEntryType.CASH_IN ||
                        it.type == SimFinancialEntryType.SALE_REFUND_CASH ||
                        it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH ||
                        it.type == SimFinancialEntryType.OPERATING_EXPENSE_CASH ||
                        it.type == SimFinancialEntryType.CASH_DROP
                    )
            }
            .reversed()

    fun shiftExpectedCashIqd(state: SimulationState, shiftId: String): Int {
        val entries = state.financialEntries.filter { it.shiftId == shiftId }
        val inflows = entries
            .filter {
                it.type == SimFinancialEntryType.OPENING_CASH ||
                    it.type == SimFinancialEntryType.SALE_CASH ||
                    it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CASH ||
                    it.type == SimFinancialEntryType.CASH_IN
            }
            .sumOf { it.amountIqd }
        val outflows = entries
            .filter {
                it.type == SimFinancialEntryType.SALE_REFUND_CASH ||
                    it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH ||
                    it.type == SimFinancialEntryType.OPERATING_EXPENSE_CASH ||
                    it.type == SimFinancialEntryType.CASH_DROP
            }
            .sumOf { it.amountIqd }
        return inflows - outflows
    }

    fun financeSummary(state: SimulationState): SimFinanceSummary {
        val grossSales = state.invoices.sumOf { it.subtotalIqd }
        val discounts = state.invoices.sumOf { it.discountIqd }
        val returns = state.saleReturns.sumOf { it.refundTotalIqd }
        val netSales = (grossSales - discounts - returns).coerceAtLeast(0)

        // Subtract returned units' actual cost derived from the returned FEFO batch picks
        val soldCogs = state.invoices.sumOf { it.estimatedCogsIqd }
        val returnedCogs = state.saleReturns.sumOf { ret ->
            val inv = state.invoices.firstOrNull { it.id == ret.originalInvoiceId }
            ret.lines.sumOf { rl ->
                val origLine = inv?.lines?.firstOrNull { it.medicineId == rl.medicineId }
                SimulationCalculators.returnedLineCostIqd(origLine, rl)
            }
        }
        val netCogs = (soldCogs - returnedCogs).coerceAtLeast(0)
        val grossProfit = netSales - netCogs

        val cashSales = state.financialEntries.filter { it.type == SimFinancialEntryType.SALE_CASH }.sumOf { it.amountIqd }
        val cashRefunds = state.financialEntries.filter { it.type == SimFinancialEntryType.SALE_REFUND_CASH }.sumOf { it.amountIqd }
        val cardSales = state.financialEntries.filter { it.type == SimFinancialEntryType.SALE_CARD }.sumOf { it.amountIqd }
        val cardRefunds = state.financialEntries.filter { it.type == SimFinancialEntryType.SALE_REFUND_CARD }.sumOf { it.amountIqd }
        val cashCollections = state.financialEntries.filter { it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CASH }.sumOf { it.amountIqd }
        val cardCollections = state.financialEntries.filter { it.type == SimFinancialEntryType.CUSTOMER_COLLECTION_CARD }.sumOf { it.amountIqd }
        // Single source of truth for expenses: state.demoExpenses (no double counting with financialEntries)
        val cashExpenses = state.demoExpenses.filter { it.paymentMethod.affectsCashDrawer }.sumOf { it.amountIqd }
        val nonCashExpenses = state.demoExpenses.filterNot { it.paymentMethod.affectsCashDrawer }.sumOf { it.amountIqd }
        val totalExpenses = cashExpenses + nonCashExpenses
        val cashInTotal = state.financialEntries.filter { it.type == SimFinancialEntryType.CASH_IN }.sumOf { it.amountIqd }
        val cashDropTotal = state.financialEntries.filter { it.type == SimFinancialEntryType.CASH_DROP }.sumOf { it.amountIqd }

        val activeBox = state.activeShiftId?.let { shiftExpectedCashIqd(state, it) } ?: 0

        return SimFinanceSummary(
            grossSalesIqd = grossSales,
            discountsIqd = discounts,
            returnsIqd = returns,
            netSalesIqd = netSales,
            estimatedCogsIqd = netCogs,
            estimatedGrossProfitIqd = grossProfit,
            cashSalesNetIqd = (cashSales - cashRefunds).coerceAtLeast(0),
            cardSalesNetIqd = (cardSales - cardRefunds).coerceAtLeast(0),
            customerReceivablesIqd = customerReceivablesIqd(state),
            supplierPayablesIqd = totalPayablesIqd(state),
            activeShiftCashBoxIqd = activeBox,
            customerCollectionsCashIqd = cashCollections,
            customerCollectionsCardIqd = cardCollections,
            operatingExpensesCashIqd = cashExpenses,
            operatingExpensesNonCashIqd = nonCashExpenses,
            operatingExpensesTotalIqd = totalExpenses,
            netOperatingProfitIqd = grossProfit - totalExpenses,
            cashInTotalIqd = cashInTotal,
            cashDropTotalIqd = cashDropTotal
        )
    }

    fun analyticsSummary(state: SimulationState): SimAnalyticsSummary {
        val todayGross = state.invoices.filter { it.isLiveToday }.sumOf { it.netTotalIqd }
        val todayReturns = state.saleReturns.filter { it.isLiveToday }.sumOf { it.refundTotalIqd }
        val todayNet = (todayGross - todayReturns).coerceAtLeast(0)

        val invoiceCount = state.invoices.size
        val averageInvoice = if (invoiceCount > 0) state.invoices.sumOf { it.netTotalIqd } / invoiceCount else 0

        val series = state.historicalBaselineDays.map {
            SimDailySalesPoint(label = it.dayLabel, netSalesIqd = it.netSalesThousandsIqd * 1_000, isLiveToday = false)
        } + SimDailySalesPoint(label = "اليوم", netSalesIqd = todayNet, isLiveToday = true)

        val movers = state.medicines.map { med ->
            val netSold = state.invoices.sumOf { inv ->
                inv.lines.filter { it.medicineId == med.id }.sumOf { it.returnableQuantity }
            }
            SimMedicineMovementRank(
                medicineId = med.id,
                tradeName = med.tradeName,
                netSoldPacks = netSold,
                sellableStockPacks = sellableStockFor(state, med.id)
            )
        }.sortedByDescending { it.netSoldPacks }

        val buckets = listOf(30, 60, 90).map { maxDays ->
            val matches = state.batches.filter { it.isDispenseEligible && it.daysToExpiry in 1..maxDays }
            SimExpiryRiskBucket(
                maxDays = maxDays,
                batchCount = matches.size,
                totalUnits = matches.sumOf { it.availableQty },
                estimatedValueIqd = matches.sumOf { it.availableQty * it.unitCostIqd }
            )
        }

        return SimAnalyticsSummary(
            liveTodayNetSalesIqd = todayNet,
            invoiceCount = invoiceCount,
            averageInvoiceIqd = averageInvoice,
            sellableInventoryValueIqd = inventoryValuationIqd(state),
            dailySeries = series,
            topMovers = movers,
            expiryRiskBuckets = buckets
        )
    }

    fun activeAlerts(state: SimulationState): List<SimAlert> {
        val derived = mutableListOf<SimAlert>()
        val nearExpiry = nearExpiryBatches(state)
        if (nearExpiry.isNotEmpty()) {
            derived.add(
                SimAlert(
                    id = "alt_near_expiry",
                    title = "دفعات تقترب من انتهاء الصلاحية",
                    description = "يوجد ${nearExpiry.size} دفعة صالحة تحتاج أولوية صرف FEFO خلال 90 يوماً.",
                    severity = SimAlertSeverity.WARNING,
                    relatedSectionId = "sec_03",
                    referenceId = nearExpiry.first().id
                )
            )
        }
        val quarantined = quarantinedBatches(state)
        if (quarantined.isNotEmpty()) {
            derived.add(
                SimAlert(
                    id = "alt_quarantined",
                    title = "دفعات محجورة عن البيع",
                    description = "يوجد ${quarantined.size} دفعة معزولة للمراجعة ومستبعدة من نقاط البيع.",
                    severity = SimAlertSeverity.CRITICAL,
                    relatedSectionId = "sec_03",
                    referenceId = quarantined.first().id
                )
            )
        }
        val openPos = state.purchaseOrders.filter {
            it.status == SimPurchaseOrderStatus.ORDERED || it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
        }
        if (openPos.isNotEmpty()) {
            derived.add(
                SimAlert(
                    id = "alt_open_po",
                    title = "طلبات شراء بانتظار الاستلام",
                    description = "يوجد ${openPos.size} طلب شراء مفتوح جاهز لتسجيل الاستلام GRN.",
                    severity = SimAlertSeverity.INFO,
                    relatedSectionId = "sec_05",
                    referenceId = openPos.first().id
                )
            )
        }
        return (state.customAlerts + derived).filterNot { it.id in state.reviewedAlertIds }
    }

    /**
     * Checks core structural invariants across the entire simulation snapshot.
     * Returns empty list when completely consistent.
     */
    fun verifyInvariants(state: SimulationState): List<String> {
        val violations = mutableListOf<String>()
        for (b in state.batches) {
            if (b.availableQty < 0 || b.reservedQty < 0 || b.damagedQty < 0 || b.isolatedQty < 0) {
                violations.add("Negative bucket in batch ${b.batchNumber}")
            }
            if ((b.status == SimBatchStatus.QUARANTINED || b.status == SimBatchStatus.EXPIRED || b.status == SimBatchStatus.DAMAGED_ISOLATED) && b.isDispenseEligible) {
                violations.add("Non-sellable batch ${b.batchNumber} marked dispense-eligible")
            }
        }
        for (inv in state.invoices) {
            if (inv.paymentAllocation.totalIqd != inv.netTotalIqd) {
                violations.add("Invoice ${inv.invoiceNumber} payment allocation mismatch")
            }
            if (inv.refundedTotalIqd > inv.netTotalIqd) {
                violations.add("Invoice ${inv.invoiceNumber} refunded exceeds net total")
            }
        }
        for (ret in state.saleReturns) {
            if (ret.refundAllocation.totalIqd != ret.refundTotalIqd) {
                violations.add("Return ${ret.returnNumber} refund allocation mismatch")
            }
            if (state.invoices.none { it.id == ret.originalInvoiceId }) {
                violations.add("Return ${ret.returnNumber} missing original invoice ${ret.originalInvoiceId}")
            }
        }
        for (po in state.purchaseOrders) {
            for (line in po.lines) {
                if (line.receivedPaidPacks > line.orderedPaidPacks || line.receivedFocPacks > line.orderedFocPacks) {
                    violations.add("PO ${po.poNumber} line ${line.medicineId} over-received")
                }
            }
        }
        for (rx in state.prescriptions) {
            if (rx.status == com.example.simulation.model.SimPrescriptionStatus.DISPENSED) {
                if (rx.linkedInvoiceId == null || state.invoices.none { it.id == rx.linkedInvoiceId }) {
                    violations.add("Dispensed prescription ${rx.rxNumber} missing valid invoice link")
                }
            }
        }
        state.linkedPrescriptionId?.let { rxId ->
            val linked = state.prescriptions.firstOrNull { it.id == rxId }
            if (linked == null || linked.status != com.example.simulation.model.SimPrescriptionStatus.APPROVED) {
                violations.add("Cart linkedPrescriptionId $rxId does not reference an APPROVED prescription")
            }
        }
        val finById = state.financialEntries.associateBy { it.id }
        for (entry in state.financialEntries) {
            val linkedId = entry.linkedInvoiceEntryId
            if (linkedId != null) {
                if (entry.type != SimFinancialEntryType.SUPPLIER_PAYMENT_CASH) {
                    violations.add("Financial entry ${entry.id} has linkedInvoiceEntryId but is not SUPPLIER_PAYMENT_CASH")
                } else {
                    val target = finById[linkedId]
                    when {
                        target == null ->
                            violations.add("Supplier payment ${entry.id} references missing invoice entry $linkedId")
                        target.type != SimFinancialEntryType.SUPPLIER_INVOICE ->
                            violations.add("Supplier payment ${entry.id} references non-invoice entry $linkedId")
                        target.supplierId != entry.supplierId ->
                            violations.add("Supplier payment ${entry.id} supplierId mismatch with invoice $linkedId")
                    }
                }
            }
            if (entry.type == SimFinancialEntryType.SUPPLIER_INVOICE) {
                val allocatedPaid = state.financialEntries
                    .filter {
                        it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH &&
                            it.linkedInvoiceEntryId == entry.id
                    }
                    .sumOf { it.amountIqd }
                if (allocatedPaid > entry.amountIqd) {
                    violations.add("Supplier invoice ${entry.id} allocated payments ($allocatedPaid) exceed invoice amount (${entry.amountIqd})")
                }
            }
        }
        for (sup in state.suppliers) {
            val invoiced = supplierInvoicedTotalIqd(state, sup.id)
            val cashPaid = supplierCashPaidIqd(state, sup.id)
            if (cashPaid > invoiced) {
                violations.add("Supplier ${sup.id} total cash payments ($cashPaid) exceed total invoiced amount ($invoiced)")
            }
        }

        // --- Phase O2 Invariants: Customer Ledger, Actual Expenses, Cash Drawer ---
        val customerIds = state.customers.mapTo(mutableSetOf()) { it.id }
        for (entry in state.financialEntries) {
            when (entry.type) {
                SimFinancialEntryType.SALE_CREDIT,
                SimFinancialEntryType.CUSTOMER_COLLECTION_CASH,
                SimFinancialEntryType.CUSTOMER_COLLECTION_CARD -> {
                    val cid = entry.customerId
                    if (cid == null || cid !in customerIds) {
                        violations.add("AR entry ${entry.id} (${entry.type}) missing valid customerId")
                    }
                }
                SimFinancialEntryType.CASH_IN,
                SimFinancialEntryType.CASH_DROP -> {
                    if (entry.amountIqd <= 0) {
                        violations.add("Cash drawer entry ${entry.id} (${entry.type}) must be positive")
                    }
                    if (entry.shiftId == null || state.shifts.none { it.id == entry.shiftId }) {
                        violations.add("Cash drawer entry ${entry.id} (${entry.type}) missing valid shiftId")
                    }
                }
                SimFinancialEntryType.OPERATING_EXPENSE_CASH,
                SimFinancialEntryType.OPERATING_EXPENSE_NON_CASH -> {
                    val matchCount = state.demoExpenses.count { it.id == entry.referenceId && it.isActualExpense }
                    if (matchCount != 1) {
                        violations.add("Operating expense entry ${entry.id} matched $matchCount actual expense records")
                    }
                }
                else -> Unit
            }
        }
        for (c in state.customers) {
            val net = customerNetBalanceIqd(state, c.id)
            if (net < 0) {
                violations.add("Customer ${c.id} has negative AR net balance ($net)")
            }
        }
        val sumCustomerBalances = state.customers.sumOf { customerOutstandingIqd(state, it.id) }
        val totalAr = customerReceivablesIqd(state)
        if (sumCustomerBalances != totalAr) {
            violations.add("Sum of customer balances ($sumCustomerBalances) != total AR ($totalAr)")
        }
        for (exp in state.demoExpenses.filter { it.isActualExpense }) {
            val expectedType = if (exp.paymentMethod.affectsCashDrawer) {
                SimFinancialEntryType.OPERATING_EXPENSE_CASH
            } else {
                SimFinancialEntryType.OPERATING_EXPENSE_NON_CASH
            }
            val matchingEntries = state.financialEntries.filter {
                it.referenceId == exp.id && it.type == expectedType
            }
            if (matchingEntries.size != 1 || matchingEntries.first().amountIqd != exp.amountIqd) {
                violations.add("Actual expense ${exp.expenseNumber} ledger mismatch (entries=${matchingEntries.size})")
            }
        }
        return violations
    }
}
