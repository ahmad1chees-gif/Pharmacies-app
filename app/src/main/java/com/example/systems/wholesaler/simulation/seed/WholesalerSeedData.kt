package com.example.systems.wholesaler.simulation.seed

import com.example.systems.wholesaler.simulation.model.WholesalerBatch
import com.example.systems.wholesaler.simulation.model.WholesalerBatchAllocation
import com.example.systems.wholesaler.simulation.model.WholesalerBatchStatus
import com.example.systems.wholesaler.simulation.model.WholesalerCustomer
import com.example.systems.wholesaler.simulation.model.WholesalerCustomerStatus
import com.example.systems.wholesaler.simulation.model.WholesalerInvoice
import com.example.systems.wholesaler.simulation.model.WholesalerOrder
import com.example.systems.wholesaler.simulation.model.WholesalerOrderLine
import com.example.systems.wholesaler.simulation.model.WholesalerOrderStatus
import com.example.systems.wholesaler.simulation.model.WholesalerProduct
import com.example.systems.wholesaler.simulation.model.WholesalerState

/**
 * Deterministic, mathematically balanced local seed dataset for the Wholesaler system (Phase 3).
 *
 * Completely independent from Pharmacy's SimulationSeedData.
 * All records are illustrative demo data with `wh_` prefixed identifiers.
 */
object WholesalerSeedData {

    const val INITIAL_DATE_LABEL = "2026-12-21"

    fun createInitialState(): WholesalerState {
        val products = listOf(
            WholesalerProduct("wh_prod_01", "WH-SKU-101", "باراسيتامول 500 ملغ", "Paracetamol", "علبة 20 حبة", 2_500, minOrderPacks = 10),
            WholesalerProduct("wh_prod_02", "WH-SKU-102", "أموكسيسيلين/كلافولانات 1 غم", "Co-Amoxiclav", "علبة 14 حبة", 5_000, minOrderPacks = 10),
            WholesalerProduct("wh_prod_03", "WH-SKU-103", "أيبوبروفين 400 ملغ", "Ibuprofen", "علبة 30 حبة", 3_200, minOrderPacks = 5),
            WholesalerProduct("wh_prod_04", "WH-SKU-104", "أوميبرازول 20 ملغ", "Omeprazole", "علبة 28 كبسولة", 4_500, minOrderPacks = 5),
            WholesalerProduct("wh_prod_05", "WH-SKU-105", "فيتامين د3 5000 وحدة", "Cholecalciferol", "علبة 30 كبسولة", 6_000, minOrderPacks = 5),
            WholesalerProduct("wh_prod_06", "WH-SKU-106", "محلول ملحي معقم 15 مل", "Sodium Chloride", "قطرة عين", 3_800, minOrderPacks = 5)
        )

        val batches = listOf(
            // wh_prod_01: 66 reserved matches wh_ord_04 allocation
            WholesalerBatch("wh_bat_01", "WD-2601-A", "wh_prod_01", "A-01", "2027-03-15", 84, WholesalerBatchStatus.NEAR_EXPIRY, 180, 66, 0, 0, 1_900),
            WholesalerBatch("wh_bat_02", "WD-2609-B", "wh_prod_01", "A-02", "2028-04-20", 486, WholesalerBatchStatus.AVAILABLE, 420, 0, 0, 0, 1_950),
            // wh_prod_02: includes 1 EXPIRED batch (never pick eligible)
            WholesalerBatch("wh_bat_03", "WD-2607-A", "wh_prod_02", "B-01", "2027-11-30", 344, WholesalerBatchStatus.AVAILABLE, 260, 0, 0, 0, 4_100),
            WholesalerBatch("wh_bat_04", "WD-2501-X", "wh_prod_02", "Q-01", "2026-12-03", -18, WholesalerBatchStatus.EXPIRED, 0, 0, 0, 35, 4_100),
            // wh_prod_03: 40 reserved matches wh_ord_04 allocation
            WholesalerBatch("wh_bat_05", "WD-2605-A", "wh_prod_03", "A-04", "2027-10-05", 288, WholesalerBatchStatus.AVAILABLE, 310, 40, 0, 0, 2_500),
            // wh_prod_04: includes 1 QUARANTINED batch
            WholesalerBatch("wh_bat_06", "WD-2608-A", "wh_prod_04", "B-03", "2028-01-12", 387, WholesalerBatchStatus.AVAILABLE, 190, 0, 0, 0, 3_600),
            WholesalerBatch("wh_bat_07", "WD-2602-Q", "wh_prod_04", "Q-02", "2027-02-23", 64, WholesalerBatchStatus.QUARANTINED, 0, 0, 0, 20, 3_600),
            // wh_prod_05 & wh_prod_06
            WholesalerBatch("wh_bat_08", "WD-2610-A", "wh_prod_05", "C-01", "2028-06-15", 542, WholesalerBatchStatus.AVAILABLE, 145, 0, 5, 0, 4_900),
            WholesalerBatch("wh_bat_09", "WD-2611-A", "wh_prod_06", "C-04", "2027-12-20", 364, WholesalerBatchStatus.AVAILABLE, 120, 0, 0, 0, 3_000)
        )

        // Receivable balances strictly match unpaid/remaining invoice totals:
        // wh_cust_01 -> wh_inv_01 remaining (1,500,000)
        // wh_cust_02 -> wh_inv_02 remaining (1,200,000)
        val customers = listOf(
            WholesalerCustomer("wh_cust_01", "PH-C-01", "صيدلية الرشيد النموذجية (افتراضي)", "بغداد • المنصور", 5_000_000, 1_500_000, 30, WholesalerCustomerStatus.ACTIVE),
            WholesalerCustomer("wh_cust_02", "PH-C-02", "صيدلية دجلة الحديثة (افتراضي)", "بغداد • الكرادة", 4_000_000, 1_200_000, 30, WholesalerCustomerStatus.ACTIVE),
            WholesalerCustomer("wh_cust_03", "PH-C-03", "صيدلية الكرخ التخصصية (افتراضي)", "بغداد • الكرخ", 2_500_000, 0, 15, WholesalerCustomerStatus.ACTIVE),
            WholesalerCustomer("wh_cust_04", "PH-C-04", "صيدلية البصرة العصرية (افتراضي)", "البصرة • العشار", 2_000_000, 0, 30, WholesalerCustomerStatus.CREDIT_HOLD)
        )

        val orders = listOf(
            WholesalerOrder(
                id = "wh_ord_01",
                orderNumber = "WHO-2026-101",
                customerId = "wh_cust_03",
                dateLabel = INITIAL_DATE_LABEL,
                status = WholesalerOrderStatus.INCOMING,
                lines = listOf(
                    WholesalerOrderLine("wh_prod_02", requestedPaidPacks = 50, bonusFocPacks = 5, unitWholesalePriceIqd = 5_000),
                    WholesalerOrderLine("wh_prod_04", requestedPaidPacks = 40, bonusFocPacks = 0, unitWholesalePriceIqd = 4_500)
                ),
                note = "طلب توريد أسبوعي تجريبي"
            ),
            WholesalerOrder(
                id = "wh_ord_02",
                orderNumber = "WHO-2026-102",
                customerId = "wh_cust_01",
                dateLabel = INITIAL_DATE_LABEL,
                status = WholesalerOrderStatus.INCOMING,
                lines = listOf(
                    WholesalerOrderLine("wh_prod_05", requestedPaidPacks = 30, bonusFocPacks = 0, unitWholesalePriceIqd = 6_000),
                    WholesalerOrderLine("wh_prod_06", requestedPaidPacks = 25, bonusFocPacks = 0, unitWholesalePriceIqd = 3_800)
                ),
                note = "أولوية تجهيز صباحي"
            ),
            WholesalerOrder(
                id = "wh_ord_03",
                orderNumber = "WHO-2026-099",
                customerId = "wh_cust_01",
                dateLabel = "2026-12-19",
                status = WholesalerOrderStatus.INVOICED,
                lines = listOf(
                    WholesalerOrderLine("wh_prod_01", requestedPaidPacks = 200, bonusFocPacks = 20, unitWholesalePriceIqd = 2_500),
                    WholesalerOrderLine("wh_prod_02", requestedPaidPacks = 200, bonusFocPacks = 0, unitWholesalePriceIqd = 5_000)
                ),
                linkedInvoiceId = "wh_inv_01",
                note = "مفوتر بالكامل وبانتظار التحصيل"
            ),
            WholesalerOrder(
                id = "wh_ord_04",
                orderNumber = "WHO-2026-100",
                customerId = "wh_cust_02",
                dateLabel = "2026-12-20",
                status = WholesalerOrderStatus.APPROVED_RESERVED,
                lines = listOf(
                    WholesalerOrderLine("wh_prod_01", requestedPaidPacks = 60, bonusFocPacks = 6, unitWholesalePriceIqd = 2_500),
                    WholesalerOrderLine("wh_prod_03", requestedPaidPacks = 40, bonusFocPacks = 0, unitWholesalePriceIqd = 3_200)
                ),
                allocations = listOf(
                    WholesalerBatchAllocation("wh_prod_01", "wh_bat_01", "WD-2601-A", 66),
                    WholesalerBatchAllocation("wh_prod_03", "wh_bat_05", "WD-2605-A", 40)
                ),
                note = "محجوز مخزونياً وفق FEFO"
            )
        )

        val invoices = listOf(
            WholesalerInvoice(
                id = "wh_inv_01",
                invoiceNumber = "WHINV-9001",
                orderId = "wh_ord_03",
                customerId = "wh_cust_01",
                dateLabel = "2026-12-19",
                totalIqd = 1_500_000,
                collectedIqd = 0,
                isCreditSale = true
            ),
            WholesalerInvoice(
                id = "wh_inv_02",
                invoiceNumber = "WHINV-9002",
                orderId = "wh_ord_prev",
                customerId = "wh_cust_02",
                dateLabel = "2026-12-14",
                totalIqd = 1_800_000,
                collectedIqd = 600_000,
                isCreditSale = true
            )
        )

        return WholesalerState(
            wholesalerName = "مذخر دجلة التخصصي للتوزيع الدوائي (افتراضي)",
            currentDateLabel = INITIAL_DATE_LABEL,
            products = products,
            batches = batches,
            customers = customers,
            orders = orders,
            invoices = invoices,
            processedEventIds = emptySet(),
            nextInvoiceNumber = 9003
        )
    }
}
