package com.example.simulation.seed

import com.example.simulation.model.SimBatch
import com.example.simulation.model.SimBatchStatus
import com.example.simulation.model.SimCustomer
import com.example.simulation.model.SimFinancialEntry
import com.example.simulation.model.SimFinancialEntryType
import com.example.simulation.model.SimHistoricalDaySales
import com.example.simulation.model.SimMedicine
import com.example.simulation.model.SimMedicineCategory
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimPurchaseOrder
import com.example.simulation.model.SimPurchaseOrderLine
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.simulation.model.SimSaleInvoice
import com.example.simulation.model.SimSaleInvoiceStatus
import com.example.simulation.model.SimSaleLine
import com.example.simulation.model.SimSaleLineBatchPick
import com.example.simulation.model.SimShift
import com.example.simulation.model.SimShiftStatus
import com.example.simulation.model.SimStockMovement
import com.example.simulation.model.SimStockMovementType
import com.example.simulation.model.SimSupplier
import com.example.simulation.model.SimUnitSpec
import com.example.simulation.model.SimulationState

/**
 * Deterministic, internally consistent initial snapshot for the Unified Simulation Engine.
 *
 * All headline KPIs are computed directly from these concrete lists via [SimulationSelectors];
 * zero contradictory macro numbers are stored here.
 */
object SimulationSeedData {

    const val INITIAL_DATE_LABEL = "2026-12-21"
    const val REF_SPLIT_INVOICE_ID = "inv_2041"
    const val REF_SPLIT_INVOICE_NUMBER = "INV-DEMO-2041"
    const val INITIAL_SHIFT_ID = "sh_01"
    const val INITIAL_OPENING_CASH_IQD = 200_000
    const val NEAR_EXPIRY_THRESHOLD_DAYS = 90

    fun createInitialState(): SimulationState {
        val medicines = listOf(
            SimMedicine(
                id = "med_01",
                tradeName = "باراسيتامول إكسترا (تجريبي)",
                genericName = "Paracetamol",
                strength = "500 mg",
                category = SimMedicineCategory.PAIN_RELIEF,
                salePriceIqd = 3_000,
                requiresPrescription = false,
                unitSpec = SimUnitSpec("علبة", "شريط", "حبة", midPerPack = 3, basePerMid = 10),
                alternativeIds = listOf("med_02", "med_03"),
                reorderLevelPacks = 15
            ),
            SimMedicine(
                id = "med_02",
                tradeName = "ريفانول مسكن سريع (تجريبي)",
                genericName = "Paracetamol Soluble",
                strength = "500 mg",
                category = SimMedicineCategory.PAIN_RELIEF,
                salePriceIqd = 4_500,
                requiresPrescription = false,
                unitSpec = SimUnitSpec("علبة", "أنبوب", "قرص", midPerPack = 2, basePerMid = 10),
                alternativeIds = listOf("med_01"),
                reorderLevelPacks = 10
            ),
            SimMedicine(
                id = "med_03",
                tradeName = "إيبوبروفين كير (تجريبي)",
                genericName = "Ibuprofen",
                strength = "400 mg",
                category = SimMedicineCategory.PAIN_RELIEF,
                salePriceIqd = 5_000,
                requiresPrescription = false,
                unitSpec = SimUnitSpec("علبة", "شريط", "حبة", midPerPack = 2, basePerMid = 10),
                alternativeIds = listOf("med_01"),
                reorderLevelPacks = 10
            ),
            SimMedicine(
                id = "med_04",
                tradeName = "أموكسيبلس 500 (تجريبي)",
                genericName = "Amoxicillin",
                strength = "500 mg",
                category = SimMedicineCategory.ANTIBIOTICS,
                salePriceIqd = 7_500,
                requiresPrescription = true,
                unitSpec = SimUnitSpec("علبة", "شريط", "كبسولة", midPerPack = 2, basePerMid = 10),
                alternativeIds = listOf("med_05"),
                reorderLevelPacks = 12
            ),
            SimMedicine(
                id = "med_05",
                tradeName = "أموكسيسيلين معلق (تجريبي)",
                genericName = "Amoxicillin Suspension",
                strength = "250 mg / 5 ml",
                category = SimMedicineCategory.ANTIBIOTICS,
                salePriceIqd = 6_000,
                requiresPrescription = true,
                unitSpec = SimUnitSpec("علبة", "عبوة", "مل", midPerPack = 1, basePerMid = 100),
                alternativeIds = listOf("med_04"),
                reorderLevelPacks = 8
            ),
            SimMedicine(
                id = "med_06",
                tradeName = "أوميبرازول جارد (تجريبي)",
                genericName = "Omeprazole",
                strength = "20 mg",
                category = SimMedicineCategory.CHRONIC,
                salePriceIqd = 9_000,
                requiresPrescription = true,
                unitSpec = SimUnitSpec("علبة", "شريط", "كبسولة", midPerPack = 2, basePerMid = 14),
                alternativeIds = listOf("med_07"),
                reorderLevelPacks = 10
            ),
            SimMedicine(
                id = "med_07",
                tradeName = "أملوديبين بالانس (تجريبي)",
                genericName = "Amlodipine",
                strength = "5 mg",
                category = SimMedicineCategory.CHRONIC,
                salePriceIqd = 8_500,
                requiresPrescription = true,
                unitSpec = SimUnitSpec("علبة", "شريط", "حبة", midPerPack = 3, basePerMid = 10),
                alternativeIds = listOf("med_06"),
                reorderLevelPacks = 10
            ),
            SimMedicine(
                id = "med_08",
                tradeName = "فيتامين D3 بلس (تجريبي)",
                genericName = "Cholecalciferol",
                strength = "5000 IU",
                category = SimMedicineCategory.VITAMINS,
                salePriceIqd = 12_000,
                requiresPrescription = false,
                unitSpec = SimUnitSpec("عبوة", "قسم داخلي", "كبسولة", midPerPack = 1, basePerMid = 30),
                alternativeIds = listOf("med_09"),
                reorderLevelPacks = 10
            ),
            SimMedicine(
                id = "med_09",
                tradeName = "قطرة ترطيب العين (تجريبي)",
                genericName = "Sodium Hyaluronate",
                strength = "0.2%",
                category = SimMedicineCategory.CARE,
                salePriceIqd = 10_500,
                requiresPrescription = false,
                unitSpec = SimUnitSpec("علبة", "عبوة", "مل", midPerPack = 1, basePerMid = 10),
                alternativeIds = listOf("med_08"),
                reorderLevelPacks = 8
            ),
            SimMedicine(
                id = "med_10",
                tradeName = "كريم مهدئ للبشرة (تجريبي)",
                genericName = "Dexpanthenol",
                strength = "5%",
                category = SimMedicineCategory.CARE,
                salePriceIqd = 6_500,
                requiresPrescription = false,
                unitSpec = SimUnitSpec("علبة", "أنبوب", "غم", midPerPack = 1, basePerMid = 30),
                alternativeIds = listOf("med_09"),
                reorderLevelPacks = 8
            )
        )

        val suppliers = listOf(
            SimSupplier("sup_01", "مذخر دجلة للدواء (افتراضي)", "بغداد • الكرخ", 1, "أدوية يومية ومضادات"),
            SimSupplier("sup_02", "شركة الرافدين للتوريد الطبي (افتراضي)", "بغداد • الرصافة", 2, "أمراض مزمنة ومكملات"),
            SimSupplier("sup_03", "مذخر البصرة الحديث (افتراضي)", "البصرة • العشار", 3, "عناية شخصية وقطرات"),
            SimSupplier("sup_04", "موزّع الشرق للأدوية (افتراضي)", "أربيل • المركز", 2, "فيتامينات ومستحضرات خاصة")
        )

        val batches = listOf(
            // med_01: 2 eligible (1 near-expiry, 1 available), 1 quarantined, 1 expired
            SimBatch("bat_01", "B-2601-A", "med_01", "2027-02-10", 51, SimBatchStatus.NEAR_EXPIRY, 12, 4, 0, 0, 2_000),
            SimBatch("bat_02", "B-2605-C", "med_01", "2027-09-20", 273, SimBatchStatus.AVAILABLE, 30, 2, 0, 0, 2_000),
            SimBatch("bat_03", "B-2409-Q", "med_01", "2027-01-18", 28, SimBatchStatus.QUARANTINED, 0, 0, 0, 8, 2_000),
            SimBatch("bat_04", "B-2401-X", "med_01", "2026-11-05", -46, SimBatchStatus.EXPIRED, 0, 0, 0, 5, 2_000),
            // med_02..med_03
            SimBatch("bat_05", "RV-2608-A", "med_02", "2027-10-15", 298, SimBatchStatus.AVAILABLE, 20, 0, 0, 0, 3_100),
            SimBatch("bat_06", "IB-2604-B", "med_03", "2027-08-30", 252, SimBatchStatus.AVAILABLE, 25, 0, 0, 0, 3_500),
            // med_04: 1 near-expiry, 1 available
            SimBatch("bat_07", "AM-2603-B", "med_04", "2027-03-04", 73, SimBatchStatus.NEAR_EXPIRY, 18, 3, 0, 0, 5_400),
            SimBatch("bat_08", "AM-2611-D", "med_04", "2028-06-30", 557, SimBatchStatus.AVAILABLE, 32, 2, 0, 0, 5_400),
            // med_05..med_08
            SimBatch("bat_09", "AS-2607-A", "med_05", "2027-06-20", 181, SimBatchStatus.AVAILABLE, 16, 0, 0, 0, 4_200),
            SimBatch("bat_10", "OM-2610-A", "med_06", "2028-02-15", 421, SimBatchStatus.AVAILABLE, 24, 0, 0, 0, 6_400),
            SimBatch("bat_11", "AL-2609-A", "med_07", "2028-01-25", 400, SimBatchStatus.AVAILABLE, 28, 0, 0, 0, 6_100),
            SimBatch("bat_12", "VD-2606-A", "med_08", "2027-12-01", 345, SimBatchStatus.AVAILABLE, 35, 0, 0, 0, 8_600),
            // med_09: 1 available, 1 damaged isolated
            SimBatch("bat_13", "EY-2608-A", "med_09", "2027-11-10", 324, SimBatchStatus.AVAILABLE, 18, 0, 0, 0, 7_500),
            SimBatch("bat_14", "DM-2607-R", "med_09", "2027-05-12", 142, SimBatchStatus.DAMAGED_ISOLATED, 0, 0, 3, 3, 7_500),
            // med_10
            SimBatch("bat_15", "CR-2612-A", "med_10", "2028-03-10", 445, SimBatchStatus.AVAILABLE, 22, 0, 0, 0, 4_500)
        )

        val openingMovements = listOf(
            SimStockMovement("mov_1", "seed", SimStockMovementType.OPENING, "med_01", "bat_01", "B-2601-A", 12, "SEED", "رصيد افتتاحي متاح", 1),
            SimStockMovement("mov_2", "seed", SimStockMovementType.OPENING, "med_01", "bat_02", "B-2605-C", 30, "SEED", "رصيد افتتاحي متاح", 2),
            SimStockMovement("mov_3", "seed", SimStockMovementType.OPENING, "med_04", "bat_07", "AM-2603-B", 18, "SEED", "رصيد افتتاحي متاح", 3)
        )

        val purchaseOrders = listOf(
            SimPurchaseOrder(
                id = "po_105",
                poNumber = "PO-2026-105",
                supplierId = "sup_02",
                dateLabel = INITIAL_DATE_LABEL,
                status = SimPurchaseOrderStatus.ORDERED,
                lines = listOf(
                    SimPurchaseOrderLine("med_07", orderedPaidPacks = 15, orderedFocPacks = 0, unitCostIqd = 6_100),
                    SimPurchaseOrderLine("med_08", orderedPaidPacks = 10, orderedFocPacks = 2, unitCostIqd = 8_600)
                ),
                note = "طلب شراء جاهز لتجربة الاستلام الجزئي أو الكلي مع بونص FOC."
            ),
            SimPurchaseOrder(
                id = "po_104",
                poNumber = "PO-2026-104",
                supplierId = "sup_01",
                dateLabel = "2026-12-20",
                status = SimPurchaseOrderStatus.RECEIVED,
                lines = listOf(
                    SimPurchaseOrderLine("med_01", orderedPaidPacks = 20, orderedFocPacks = 4, unitCostIqd = 2_400, receivedPaidPacks = 20, receivedFocPacks = 4),
                    SimPurchaseOrderLine("med_04", orderedPaidPacks = 10, orderedFocPacks = 2, unitCostIqd = 5_400, receivedPaidPacks = 10, receivedFocPacks = 2)
                ),
                note = "تم استلام الدفعات ومطابقتها — جاهز لتحويله إلى فاتورة مورد."
            ),
            SimPurchaseOrder(
                id = "po_099",
                poNumber = "PO-2026-099",
                supplierId = "sup_03",
                dateLabel = "2026-12-16",
                status = SimPurchaseOrderStatus.INVOICED,
                lines = listOf(
                    SimPurchaseOrderLine("med_09", orderedPaidPacks = 12, orderedFocPacks = 2, unitCostIqd = 7_500, receivedPaidPacks = 12, receivedFocPacks = 2),
                    SimPurchaseOrderLine("med_10", orderedPaidPacks = 10, orderedFocPacks = 1, unitCostIqd = 4_500, receivedPaidPacks = 10, receivedFocPacks = 1)
                ),
                note = "دورة مشتريات مكتملة ومفوترة."
            )
        )

        val activeShift = SimShift(
            id = INITIAL_SHIFT_ID,
            shiftCode = "SH-2026-01",
            labelAr = "الوردية الصباحية",
            pharmacistName = "د. أحمد سالم (افتراضي)",
            status = SimShiftStatus.OPEN,
            openingCashIqd = INITIAL_OPENING_CASH_IQD
        )

        // Reference split-tender invoice: 100,000 IQD = 60,000 Cash + 40,000 Card
        val refInvoice = SimSaleInvoice(
            id = REF_SPLIT_INVOICE_ID,
            invoiceNumber = REF_SPLIT_INVOICE_NUMBER,
            shiftId = INITIAL_SHIFT_ID,
            dateLabel = INITIAL_DATE_LABEL,
            isLiveToday = true,
            lines = listOf(
                SimSaleLine(
                    medicineId = "med_08",
                    medicineName = "فيتامين D3 بلس (تجريبي)",
                    quantity = 5,
                    unitPriceIqd = 12_000,
                    lineSubtotalIqd = 60_000,
                    batchPicks = listOf(SimSaleLineBatchPick("bat_12", "VD-2606-A", 5, 8_600))
                ),
                SimSaleLine(
                    medicineId = "med_03",
                    medicineName = "إيبوبروفين كير (تجريبي)",
                    quantity = 8,
                    unitPriceIqd = 5_000,
                    lineSubtotalIqd = 40_000,
                    batchPicks = listOf(SimSaleLineBatchPick("bat_06", "IB-2604-B", 8, 3_500))
                )
            ),
            subtotalIqd = 100_000,
            discountPercent = 0,
            discountIqd = 0,
            netTotalIqd = 100_000,
            paymentMode = SimPaymentMode.SPLIT,
            paymentAllocation = SimPaymentAllocation(cashIqd = 60_000, cardIqd = 40_000, creditIqd = 0),
            status = SimSaleInvoiceStatus.COMPLETED,
            eventId = "seed_inv_2041"
        )

        val po099InvoiceTotal = purchaseOrders.first { it.id == "po_099" }.totalOrderedCostIqd // 135,000 IQD

        val financialEntries = listOf(
            SimFinancialEntry("fin_1", "seed", SimFinancialEntryType.OPENING_CASH, INITIAL_OPENING_CASH_IQD, INITIAL_SHIFT_ID, shiftId = INITIAL_SHIFT_ID, isLiveToday = true, note = "رصيد افتتاحي للوردية الصباحية"),
            SimFinancialEntry("fin_2", "seed_inv_2041", SimFinancialEntryType.SALE_CASH, 60_000, REF_SPLIT_INVOICE_ID, shiftId = INITIAL_SHIFT_ID, isLiveToday = true, note = "تحصيل نقدي لفاتورة مرجعية"),
            SimFinancialEntry("fin_3", "seed_inv_2041", SimFinancialEntryType.SALE_CARD, 40_000, REF_SPLIT_INVOICE_ID, shiftId = INITIAL_SHIFT_ID, isLiveToday = true, note = "تحصيل بطاقة توضيحي لفاتورة مرجعية"),
            SimFinancialEntry("fin_4", "seed_po_099", SimFinancialEntryType.SUPPLIER_INVOICE, po099InvoiceTotal, "po_099", supplierId = "sup_03", isLiveToday = false, note = "ذمة فاتورة PO-2026-099")
        )

        // Clearly labeled historical baseline days for comparative chart (separate from live today!)
        val historicalBaselineDays = listOf(
            SimHistoricalDaySales("السبت", 85),
            SimHistoricalDaySales("الأحد", 112),
            SimHistoricalDaySales("الاثنين", 96),
            SimHistoricalDaySales("الثلاثاء", 128),
            SimHistoricalDaySales("الأربعاء", 119),
            SimHistoricalDaySales("الخميس", 142)
        )

        val previousClosedShift = SimShift(
            id = "sh_00",
            shiftCode = "SH-2026-00",
            labelAr = "الوردية المسائية السابقة",
            pharmacistName = "د. نور الهدى كريم (افتراضي)",
            status = SimShiftStatus.CLOSED,
            openingCashIqd = 150_000,
            countedCashIqd = 150_000,
            expectedCashAtCloseIqd = 150_000,
            varianceIqd = 0,
            closingNote = "مطابقة تامة — مرجع تاريخي للعرض التجريبي."
        )

        val prescriptions = listOf(
            com.example.simulation.model.SimPrescription(
                id = "rx_501",
                rxNumber = "RX-2026-501",
                patientAlias = "مريض افتراضي (ع. م.)",
                patientAgeLabel = "42 سنة",
                doctorName = "د. سامر العلي (افتراضي)",
                clinicName = "عيادة الباطنية التخصصية",
                dateLabel = INITIAL_DATE_LABEL,
                status = com.example.simulation.model.SimPrescriptionStatus.NEW,
                lines = listOf(
                    com.example.simulation.model.SimPrescriptionLine("med_06", 1, "كبسولة واحدة قبل الفطور يومياً"),
                    com.example.simulation.model.SimPrescriptionLine("med_01", 1, "قرص عند اللزوم كل 8 ساعات")
                ),
                reviewNote = "بانتظار بدء مراجعة الصيدلي."
            ),
            com.example.simulation.model.SimPrescription(
                id = "rx_502",
                rxNumber = "RX-2026-502",
                patientAlias = "مريضة افتراضية (س. ك.)",
                patientAgeLabel = "29 سنة",
                doctorName = "د. ريم الخالدي (افتراضي)",
                clinicName = "عيادة الأطفال والأسرة",
                dateLabel = INITIAL_DATE_LABEL,
                status = com.example.simulation.model.SimPrescriptionStatus.UNDER_REVIEW,
                lines = listOf(
                    com.example.simulation.model.SimPrescriptionLine("med_05", 1, "5 مل كل 8 ساعات لمدة 7 أيام"),
                    com.example.simulation.model.SimPrescriptionLine("med_08", 1, "كبسولة واحدة أسبوعياً بعد الغداء")
                ),
                reviewNote = "جارٍ التحقق من الجرعة والرصيد المتاح."
            ),
            com.example.simulation.model.SimPrescription(
                id = "rx_503",
                rxNumber = "RX-2026-503",
                patientAlias = "مريض افتراضي (م. ح.)",
                patientAgeLabel = "55 سنة",
                doctorName = "د. خالد النعيمي (افتراضي)",
                clinicName = "عيادة القلب والضغط",
                dateLabel = INITIAL_DATE_LABEL,
                status = com.example.simulation.model.SimPrescriptionStatus.APPROVED,
                lines = listOf(
                    com.example.simulation.model.SimPrescriptionLine("med_07", 1, "قرص واحد مساءً يومياً"),
                    com.example.simulation.model.SimPrescriptionLine("med_04", 1, "كبسولة كل 8 ساعات بعد الأكل")
                ),
                reviewNote = "تمت المراجعة والاعتماد — جاهزة للإرسال إلى POS (لم يُخصم المخزون بعد)."
            ),
            com.example.simulation.model.SimPrescription(
                id = "rx_504",
                rxNumber = "RX-2026-504",
                patientAlias = "مريض افتراضي (ح. ع.)",
                patientAgeLabel = "34 سنة",
                doctorName = "د. ليث الربيعي (افتراضي)",
                clinicName = "العيادة الخارجية",
                dateLabel = "2026-12-20",
                status = com.example.simulation.model.SimPrescriptionStatus.REJECTED,
                lines = listOf(
                    com.example.simulation.model.SimPrescriptionLine("med_04", 2, "جرعة غير مكتملة التوضيح")
                ),
                reviewNote = "وصفة تجريبية مرفوضة لعدم وضوح مدة العلاج — يرجى مراجعة الطبيب."
            )
        )

        val demoExpenses = listOf(
            com.example.simulation.model.SimDemoExpense(
                id = "exp_599",
                expenseNumber = "EXP-DEMO-599",
                category = com.example.simulation.model.SimExpenseCategory.UTILITIES,
                title = "اشتراك مولدة وكهرباء (تقديري)",
                amountIqd = 25_000,
                dateLabel = "2026-12-20",
                shiftId = "sh_00",
                note = "مصروف تشغيلي توضيحي مفصول عن المبيعات.",
                eventId = "seed_exp_599"
            ),
            com.example.simulation.model.SimDemoExpense(
                id = "exp_600",
                expenseNumber = "EXP-DEMO-600",
                category = com.example.simulation.model.SimExpenseCategory.SUPPLIES,
                title = "مستلزمات تغليف وأكياس صيدلية (تقديري)",
                amountIqd = 15_000,
                dateLabel = INITIAL_DATE_LABEL,
                shiftId = INITIAL_SHIFT_ID,
                note = "مصروف تجريبي للعرض التحليلي فقط.",
                eventId = "seed_exp_600"
            )
        )

        val staffMembers = listOf(
            com.example.simulation.model.SimStaffMember("st_01", "EMP-01", "د. أحمد سالم (افتراضي)", "مالك الصيدلية", "الفرع الرئيسي — المنصور", "صباحية (08:00 – 16:00)", "صلاحيات إشرافية كاملة ومراجعة التقارير المالية", true),
            com.example.simulation.model.SimStaffMember("st_02", "EMP-02", "د. نور الهدى كريم (افتراضي)", "صيدلي مدير", "الفرع الرئيسي — المنصور", "مسائية (16:00 – 00:00)", "إدارة المخزون والمشتريات وإغلاق الورديات", true),
            com.example.simulation.model.SimStaffMember("st_03", "EMP-03", "د. علي حسن (افتراضي)", "صيدلي مبيعات", "الفرع الرئيسي — المنصور", "صباحية (08:00 – 16:00)", "نقطة البيع POS وصرف الوصفات والمرتجع المقيد", true),
            com.example.simulation.model.SimStaffMember("st_04", "EMP-04", "مصطفى كامل (افتراضي)", "أمين مخزن", "الفرع الرئيسي — المنصور", "صباحية (08:00 – 16:00)", "استلام GRN وفحص الصلاحية وعزل الدفعات", true),
            com.example.simulation.model.SimStaffMember("st_05", "EMP-05", "زينب طارق (افتراضي)", "محاسب", "الفرع الرئيسي — المنصور", "مرن (مراجعة مالية)", "مطابقة الصندوق وفواتير الموردين والذمم", false)
        )

        val officeNotes = listOf(
            com.example.simulation.model.SimOfficeNote(
                id = "note_700",
                noteNumber = "MEMO-DEMO-700",
                title = "تذكير مراجعة دفعات قريبة الانتهاء",
                body = "مذكرة تشغيلية افتراضية لمتابعة أولوية صرف الدفعات القريبة من انتهاء الصلاحية وفق FEFO خلال الوردية الصباحية.",
                categoryLabel = "تنسيق يومي",
                relatedDocRef = "PO-2026-105",
                dateLabel = INITIAL_DATE_LABEL,
                status = "معتمد"
            )
        )

        val customers = listOf(
            SimCustomer(
                id = "cust_01",
                code = "CUST-001",
                fullName = "أحمد كريم (عميل افتراضي)",
                phone = "0770-000-0101",
                creditLimitIqd = 250_000,
                note = "حساب ذمم شهري — منطقة المنصور"
            ),
            SimCustomer(
                id = "cust_02",
                code = "CUST-002",
                fullName = "أم مصطفى العلي (عميل افتراضي)",
                phone = "0780-000-0202",
                creditLimitIqd = 150_000,
                note = "أدوية مزمنة شهرية"
            ),
            SimCustomer(
                id = "cust_03",
                code = "CUST-003",
                fullName = "عيادة النور التخصصية (افتراضي)",
                phone = "0771-000-0303",
                creditLimitIqd = 500_000,
                note = "حساب تجهيز عيادة آجل"
            )
        )

        return SimulationState(
            medicines = medicines,
            suppliers = suppliers,
            batches = batches,
            stockMovements = openingMovements,
            purchaseOrders = purchaseOrders,
            goodsReceipts = emptyList(),
            activeCart = emptyList(),
            cartDiscountPercent = 0,
            invoices = listOf(refInvoice),
            saleReturns = emptyList(),
            financialEntries = financialEntries,
            shifts = listOf(activeShift, previousClosedShift),
            activeShiftId = INITIAL_SHIFT_ID,
            historicalBaselineDays = historicalBaselineDays,
            reviewedAlertIds = emptySet(),
            processedEventIds = emptySet(),
            customAlerts = emptyList(),
            nextSequence = 10,
            nextPoNumber = 106,
            nextGrnNumber = 201,
            nextInvoiceNumber = 2042,
            nextReturnNumber = 301,
            nextBatchNumber = 501,
            nextShiftNumber = 2,
            currentDateLabel = INITIAL_DATE_LABEL,
            prescriptions = prescriptions,
            demoExpenses = demoExpenses,
            staffMembers = staffMembers,
            linkedPrescriptionId = null,
            nextPrescriptionNumber = 505,
            nextExpenseNumber = 601,
            officeNotes = officeNotes,
            nextOfficeNoteNumber = 701,
            customers = customers,
            nextCustomerNumber = 4
        )
    }
}
