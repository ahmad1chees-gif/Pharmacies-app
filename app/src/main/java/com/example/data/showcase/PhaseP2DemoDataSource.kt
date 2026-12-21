package com.example.data.showcase

import com.example.domain.model.AdminAlertItem
import com.example.domain.model.AdminAlertSeverity
import com.example.domain.model.AdminRoleItem
import com.example.domain.model.BatchStatus
import com.example.domain.model.DemoBatchItem
import com.example.domain.model.DemoMedicineItem
import com.example.domain.model.DemoPurchaseOrder
import com.example.domain.model.DemoSupplierItem
import com.example.domain.model.FocOfferExample
import com.example.domain.model.MedicineCategory
import com.example.domain.model.MedicineFormVisual
import com.example.domain.model.MedicineUnitSpec
import com.example.domain.model.PermissionLevel
import com.example.domain.model.PharmacyBranchItem
import com.example.domain.model.PurchaseOrderLine
import com.example.domain.model.PurchaseOrderStage
import com.example.domain.model.ShowcaseAccentTone

/**
 * Static, internally consistent local demo dataset for Phase P2 interactive showcases.
 * Zero network, zero real pharmacy/patient records, zero live financial operations.
 */
object PhaseP2DemoDataSource {

    // --- Section 01: Pharmacy Administration ---

    val adminAlerts: List<AdminAlertItem> = listOf(
        AdminAlertItem(
            id = "alt_01",
            title = "دفعات تقترب من انتهاء الصلاحية",
            description = "يوجد 96 دفعة توضيحية تحتاج مراجعة ترتيب الصرف FEFO خلال 90 يوماً.",
            timeLabel = "قبل 15 دقيقة",
            severity = AdminAlertSeverity.WARNING,
            relatedSectionId = "sec_03"
        ),
        AdminAlertItem(
            id = "alt_02",
            title = "دفعة محجورة بانتظار قرار الجودة",
            description = "دفعة تجريبية واحدة (B-2409-Q) معزولة عن البيع لحين التحقق.",
            timeLabel = "قبل ساعة",
            severity = AdminAlertSeverity.CRITICAL,
            relatedSectionId = "sec_03"
        ),
        AdminAlertItem(
            id = "alt_03",
            title = "طلب شراء جاهز لمطابقة الاستلام",
            description = "أمر الشراء التوضيحي PO-2026-104 بانتظار مراجعة كميات البونص FOC.",
            timeLabel = "قبل ساعتين",
            severity = AdminAlertSeverity.INFO,
            relatedSectionId = "sec_05"
        ),
        AdminAlertItem(
            id = "alt_04",
            title = "ملخص نشاط الأسبوع جاهز للعرض",
            description = "إجمالي النشاط التوضيحي بلغ 10.2M د.ع موزّعة على 7 أيام.",
            timeLabel = "اليوم • 08:30 ص",
            severity = AdminAlertSeverity.INFO,
            relatedSectionId = "sec_04"
        )
    )

    val adminPermissionDomains: List<Pair<String, String>> = listOf(
        "dashboard" to "لوحة القيادة",
        "pos" to "البيع والمرتجع",
        "inventory" to "الدفعات والمخزون",
        "purchasing" to "الشراء والموردون",
        "finance" to "المالية والتدقيق",
        "settings" to "الإعدادات والأدوار"
    )

    val adminRoles: List<AdminRoleItem> = listOf(
        AdminRoleItem(
            id = "role_owner",
            title = "مالك الصيدلية",
            summary = "إشراف كامل على التشغيل والرقابة المالية والصلاحيات والإعدادات.",
            memberCount = 1,
            permissions = mapOf(
                "dashboard" to PermissionLevel.FULL,
                "pos" to PermissionLevel.FULL,
                "inventory" to PermissionLevel.FULL,
                "purchasing" to PermissionLevel.FULL,
                "finance" to PermissionLevel.FULL,
                "settings" to PermissionLevel.FULL
            )
        ),
        AdminRoleItem(
            id = "role_pharmacist",
            title = "الصيدلي المناوب",
            summary = "البيع اليومي ومتابعة الوصفات والاطلاع على الدفعات القريبة الانتهاء.",
            memberCount = 3,
            permissions = mapOf(
                "dashboard" to PermissionLevel.LIMITED,
                "pos" to PermissionLevel.FULL,
                "inventory" to PermissionLevel.LIMITED,
                "purchasing" to PermissionLevel.NONE,
                "finance" to PermissionLevel.NONE,
                "settings" to PermissionLevel.NONE
            )
        ),
        AdminRoleItem(
            id = "role_inventory",
            title = "مسؤول المخزون والمشتريات",
            summary = "إدارة الدفعات والاستلام وطلبات الشراء ومطابقة عروض الموردين.",
            memberCount = 1,
            permissions = mapOf(
                "dashboard" to PermissionLevel.LIMITED,
                "pos" to PermissionLevel.NONE,
                "inventory" to PermissionLevel.FULL,
                "purchasing" to PermissionLevel.FULL,
                "finance" to PermissionLevel.LIMITED,
                "settings" to PermissionLevel.NONE
            )
        ),
        AdminRoleItem(
            id = "role_cashier",
            title = "أمين الصندوق",
            summary = "تنفيذ فواتير نقطة البيع ضمن حدود الصلاحية ودون تعديل الإعدادات.",
            memberCount = 2,
            permissions = mapOf(
                "dashboard" to PermissionLevel.NONE,
                "pos" to PermissionLevel.FULL,
                "inventory" to PermissionLevel.NONE,
                "purchasing" to PermissionLevel.NONE,
                "finance" to PermissionLevel.NONE,
                "settings" to PermissionLevel.NONE
            )
        )
    )

    val pharmacyBranches: List<PharmacyBranchItem> = listOf(
        PharmacyBranchItem(
            id = "br_main",
            name = "صيدلية النخيل النموذجية (مثال)",
            cityArea = "بغداد • المنصور — شارع 14 رمضان",
            workingHours = "08:00 ص – 12:00 منتصف الليل",
            shiftStatus = "الوردية الصباحية نشطة (توضيحي)",
            pharmacistLead = "د. أحمد سالم (اسم افتراضي)",
            isMain = true
        ),
        PharmacyBranchItem(
            id = "br_future",
            name = "فرع الكرادة (تصور مستقبلي)",
            cityArea = "بغداد • الكرادة الشرقية",
            workingHours = "09:00 ص – 11:00 م",
            shiftStatus = "جاهز للتخطيط المستقبلي",
            pharmacistLead = "يُعيّن عند التوسع",
            isMain = false
        )
    )

    // --- Section 02: Medicine & Product Management ---

    val demoMedicines: List<DemoMedicineItem> = listOf(
        DemoMedicineItem(
            id = "med_01",
            tradeName = "باراسيتامول إكسترا (تجريبي)",
            genericName = "Paracetamol",
            strength = "500 mg",
            manufacturer = "شركة الدواء العربية (افتراضي)",
            category = MedicineCategory.PAIN_RELIEF,
            formVisual = MedicineFormVisual.BOX,
            formLabelAr = "أقراص",
            priceIqd = 3000,
            requiresPrescription = false,
            storageNote = "يُحفظ في مكان جاف بدرجة أقل من 25°م",
            usageSummary = "مسكن ألم وخافض حرارة شائع الاستخدام اليومي.",
            unitSpec = MedicineUnitSpec("علبة", "شريط", "حبة", midPerPack = 3, basePerMid = 10),
            alternativeIds = listOf("med_02", "med_03"),
            accentTone = ShowcaseAccentTone.PRIMARY,
            demoStockPacks = 64
        ),
        DemoMedicineItem(
            id = "med_02",
            tradeName = "ريفانول مسكن سريع (تجريبي)",
            genericName = "Paracetamol Soluble",
            strength = "500 mg",
            manufacturer = "مختبرات الرافدين (افتراضي)",
            category = MedicineCategory.PAIN_RELIEF,
            formVisual = MedicineFormVisual.BOX,
            formLabelAr = "أقراص فوارة",
            priceIqd = 4500,
            requiresPrescription = false,
            storageNote = "يُحفظ مغلقاً بعيداً عن الرطوبة",
            usageSummary = "بديل توضيحي سريع الذوبان بنفس المادة الفعالة.",
            unitSpec = MedicineUnitSpec("علبة", "أنبوب", "قرص", midPerPack = 2, basePerMid = 10),
            alternativeIds = listOf("med_01"),
            accentTone = ShowcaseAccentTone.SECONDARY,
            demoStockPacks = 32
        ),
        DemoMedicineItem(
            id = "med_03",
            tradeName = "إيبوبروفين كير (تجريبي)",
            genericName = "Ibuprofen",
            strength = "400 mg",
            manufacturer = "الشركة المتحدة (افتراضي)",
            category = MedicineCategory.PAIN_RELIEF,
            formVisual = MedicineFormVisual.BOX,
            formLabelAr = "أقراص مغلفة",
            priceIqd = 5000,
            requiresPrescription = false,
            storageNote = "درجة حرارة الغرفة المعتدلة",
            usageSummary = "مضاد التهاب غير ستيرويدي ومسكن ألم.",
            unitSpec = MedicineUnitSpec("علبة", "شريط", "حبة", midPerPack = 2, basePerMid = 10),
            alternativeIds = listOf("med_01"),
            accentTone = ShowcaseAccentTone.INFO,
            demoStockPacks = 41
        ),
        DemoMedicineItem(
            id = "med_04",
            tradeName = "أموكسيبلس 500 (تجريبي)",
            genericName = "Amoxicillin",
            strength = "500 mg",
            manufacturer = "مختبرات الشفاء (افتراضي)",
            category = MedicineCategory.ANTIBIOTICS,
            formVisual = MedicineFormVisual.BOX,
            formLabelAr = "كبسولات",
            priceIqd = 7500,
            requiresPrescription = true,
            storageNote = "أقل من 25°م بعيداً عن متناول الأطفال",
            usageSummary = "مضاد حيوي يُصرف وفق وصفة طبية معتمدة.",
            unitSpec = MedicineUnitSpec("علبة", "شريط", "كبسولة", midPerPack = 2, basePerMid = 10),
            alternativeIds = listOf("med_05"),
            accentTone = ShowcaseAccentTone.WARNING,
            demoStockPacks = 55
        ),
        DemoMedicineItem(
            id = "med_05",
            tradeName = "أموكسيسيلين معلق (تجريبي)",
            genericName = "Amoxicillin Suspension",
            strength = "250 mg / 5 ml",
            manufacturer = "مختبرات النور (افتراضي)",
            category = MedicineCategory.ANTIBIOTICS,
            formVisual = MedicineFormVisual.SYRUP,
            formLabelAr = "شراب معلق",
            priceIqd = 6000,
            requiresPrescription = true,
            storageNote = "بعد التحضير يُحفظ مبرداً ويُستخدم خلال 7 أيام",
            usageSummary = "صيغة شراب للأطفال مع ملعقة قياس مدرجة.",
            unitSpec = MedicineUnitSpec("علبة", "عبوة", "مل", midPerPack = 1, basePerMid = 100),
            alternativeIds = listOf("med_04"),
            accentTone = ShowcaseAccentTone.WARNING,
            demoStockPacks = 28
        ),
        DemoMedicineItem(
            id = "med_06",
            tradeName = "أوميبرازول جارد (تجريبي)",
            genericName = "Omeprazole",
            strength = "20 mg",
            manufacturer = "دار الحكمة الدوائية (افتراضي)",
            category = MedicineCategory.CHRONIC,
            formVisual = MedicineFormVisual.BOTTLE,
            formLabelAr = "كبسولات",
            priceIqd = 9000,
            requiresPrescription = true,
            storageNote = "يُحفظ في عبوة محكمة بعيداً عن الضوء",
            usageSummary = "مثال لصنف عناية مستمرة بالمعدة ضمن قسم المزمنة.",
            unitSpec = MedicineUnitSpec("علبة", "شريط", "كبسولة", midPerPack = 2, basePerMid = 14),
            alternativeIds = listOf("med_07"),
            accentTone = ShowcaseAccentTone.INFO,
            demoStockPacks = 38
        ),
        DemoMedicineItem(
            id = "med_07",
            tradeName = "أملوديبين بالانس (تجريبي)",
            genericName = "Amlodipine",
            strength = "5 mg",
            manufacturer = "شركة الخليج الدوائية (افتراضي)",
            category = MedicineCategory.CHRONIC,
            formVisual = MedicineFormVisual.BOX,
            formLabelAr = "أقراص",
            priceIqd = 8500,
            requiresPrescription = true,
            storageNote = "مكان بارد وجاف أقل من 25°م",
            usageSummary = "مثال لصنف رعاية مزمنة يحتاج متابعة صلاحية دقيقة.",
            unitSpec = MedicineUnitSpec("علبة", "شريط", "حبة", midPerPack = 3, basePerMid = 10),
            alternativeIds = listOf("med_06"),
            accentTone = ShowcaseAccentTone.PRIMARY,
            demoStockPacks = 46
        ),
        DemoMedicineItem(
            id = "med_08",
            tradeName = "فيتامين D3 بلس (تجريبي)",
            genericName = "Cholecalciferol",
            strength = "5000 IU",
            manufacturer = "مختبرات فيتا (افتراضي)",
            category = MedicineCategory.VITAMINS,
            formVisual = MedicineFormVisual.BOTTLE,
            formLabelAr = "كبسولات جيلاتينية",
            priceIqd = 12000,
            requiresPrescription = false,
            storageNote = "يُحفظ بعيداً عن الحرارة المباشرة",
            usageSummary = "مكمل غذائي شائع ضمن قسم الفيتامينات اليومية.",
            unitSpec = MedicineUnitSpec("عبوة", "قسم داخلي", "كبسولة", midPerPack = 1, basePerMid = 30),
            alternativeIds = listOf("med_09"),
            accentTone = ShowcaseAccentTone.SECONDARY,
            demoStockPacks = 72
        ),
        DemoMedicineItem(
            id = "med_09",
            tradeName = "قطرة ترطيب العين (تجريبي)",
            genericName = "Sodium Hyaluronate",
            strength = "0.2%",
            manufacturer = "مختبرات أوبتيك (افتراضي)",
            category = MedicineCategory.CARE,
            formVisual = MedicineFormVisual.DROPS,
            formLabelAr = "قطرة عين",
            priceIqd = 10500,
            requiresPrescription = false,
            storageNote = "تُستخدم خلال 30 يوماً من فتح العبوة",
            usageSummary = "مثال لمستحضر عناية يومية مع تتبع تاريخ الفتح.",
            unitSpec = MedicineUnitSpec("علبة", "عبوة", "مل", midPerPack = 1, basePerMid = 10),
            alternativeIds = listOf("med_08"),
            accentTone = ShowcaseAccentTone.INFO,
            demoStockPacks = 24
        ),
        DemoMedicineItem(
            id = "med_10",
            tradeName = "كريم مهدئ للبشرة (تجريبي)",
            genericName = "Dexpanthenol",
            strength = "5%",
            manufacturer = "شركة ديرما كير (افتراضي)",
            category = MedicineCategory.CARE,
            formVisual = MedicineFormVisual.TUBE,
            formLabelAr = "كريم موضعي",
            priceIqd = 6500,
            requiresPrescription = false,
            storageNote = "يُحفظ في درجة حرارة الغرفة",
            usageSummary = "مثال لمنتج عناية جلدية موضعية ضمن الدليل.",
            unitSpec = MedicineUnitSpec("علبة", "أنبوب", "غم", midPerPack = 1, basePerMid = 30),
            alternativeIds = listOf("med_09"),
            accentTone = ShowcaseAccentTone.PRIMARY,
            demoStockPacks = 35
        )
    )

    // --- Section 03: Inventory & Batch Management ---

    val demoBatches: List<DemoBatchItem> = listOf(
        DemoBatchItem(
            id = "bat_01",
            batchNumber = "B-2601-A",
            medicineId = "med_01",
            medicineName = "باراسيتامول إكسترا (تجريبي)",
            expiryDateLabel = "2027-02-10",
            daysToExpiry = 51,
            status = BatchStatus.NEAR_EXPIRY,
            availableQty = 12,
            reservedQty = 4,
            damagedQty = 0,
            isolatedDamagedQty = 0,
            unitLabel = "علبة"
        ),
        DemoBatchItem(
            id = "bat_02",
            batchNumber = "B-2605-C",
            medicineId = "med_01",
            medicineName = "باراسيتامول إكسترا (تجريبي)",
            expiryDateLabel = "2027-09-20",
            daysToExpiry = 273,
            status = BatchStatus.AVAILABLE,
            availableQty = 30,
            reservedQty = 2,
            damagedQty = 0,
            isolatedDamagedQty = 0,
            unitLabel = "علبة"
        ),
        DemoBatchItem(
            id = "bat_03",
            batchNumber = "B-2609-F",
            medicineId = "med_01",
            medicineName = "باراسيتامول إكسترا (تجريبي)",
            expiryDateLabel = "2028-04-15",
            daysToExpiry = 481,
            status = BatchStatus.AVAILABLE,
            availableQty = 22,
            reservedQty = 0,
            damagedQty = 1,
            isolatedDamagedQty = 1,
            unitLabel = "علبة"
        ),
        DemoBatchItem(
            id = "bat_04",
            batchNumber = "B-2409-Q",
            medicineId = "med_01",
            medicineName = "باراسيتامول إكسترا (تجريبي)",
            expiryDateLabel = "2027-01-18",
            daysToExpiry = 28,
            status = BatchStatus.QUARANTINED,
            availableQty = 0,
            reservedQty = 0,
            damagedQty = 0,
            isolatedDamagedQty = 8,
            unitLabel = "علبة"
        ),
        DemoBatchItem(
            id = "bat_05",
            batchNumber = "B-2401-X",
            medicineId = "med_01",
            medicineName = "باراسيتامول إكسترا (تجريبي)",
            expiryDateLabel = "2026-11-05",
            daysToExpiry = -46,
            status = BatchStatus.EXPIRED,
            availableQty = 0,
            reservedQty = 0,
            damagedQty = 0,
            isolatedDamagedQty = 5,
            unitLabel = "علبة"
        ),
        DemoBatchItem(
            id = "bat_06",
            batchNumber = "AM-2603-B",
            medicineId = "med_04",
            medicineName = "أموكسيبلس 500 (تجريبي)",
            expiryDateLabel = "2027-03-04",
            daysToExpiry = 73,
            status = BatchStatus.NEAR_EXPIRY,
            availableQty = 18,
            reservedQty = 3,
            damagedQty = 0,
            isolatedDamagedQty = 0,
            unitLabel = "علبة"
        ),
        DemoBatchItem(
            id = "bat_07",
            batchNumber = "AM-2611-D",
            medicineId = "med_04",
            medicineName = "أموكسيبلس 500 (تجريبي)",
            expiryDateLabel = "2028-06-30",
            daysToExpiry = 557,
            status = BatchStatus.AVAILABLE,
            availableQty = 37,
            reservedQty = 5,
            damagedQty = 0,
            isolatedDamagedQty = 0,
            unitLabel = "علبة"
        ),
        DemoBatchItem(
            id = "bat_08",
            batchNumber = "DM-2607-R",
            medicineId = "med_09",
            medicineName = "قطرة ترطيب العين (تجريبي)",
            expiryDateLabel = "2027-05-12",
            daysToExpiry = 142,
            status = BatchStatus.DAMAGED_ISOLATED,
            availableQty = 0,
            reservedQty = 0,
            damagedQty = 3,
            isolatedDamagedQty = 3,
            unitLabel = "عبوة"
        )
    )

    val fefoScenarioMedicineId: String = "med_01"

    // --- Section 04: Sales & POS ---

    val initialPosCatalogIds: List<String> = listOf(
        "med_01", "med_04", "med_06", "med_08", "med_09", "med_10"
    )

    // Reference split-tender invoice matching the conceptual return example
    const val RETURN_DEMO_INVOICE_NUMBER = "INV-DEMO-2041"
    const val RETURN_DEMO_CASH_IQD = 60_000
    const val RETURN_DEMO_CARD_IQD = 40_000
    const val RETURN_DEMO_TOTAL_IQD = 100_000
    const val RETURN_DEMO_PRESET_REFUND_IQD = 25_000

    // --- Section 05: Purchasing & Suppliers ---

    val demoSuppliers: List<DemoSupplierItem> = listOf(
        DemoSupplierItem(
            id = "sup_01",
            name = "مذخر دجلة للدواء (افتراضي)",
            city = "بغداد • الكرخ",
            categoryFocus = "أدوية يومية ومضادات",
            leadTimeDays = 1,
            activeOffersCount = 4,
            reliabilityLabel = "تسليم منتظم (تجريبي)",
            accentTone = ShowcaseAccentTone.PRIMARY
        ),
        DemoSupplierItem(
            id = "sup_02",
            name = "شركة الرافدين للتوريد الطبي (افتراضي)",
            city = "بغداد • الرصافة",
            categoryFocus = "أمراض مزمنة ومكملات",
            leadTimeDays = 2,
            activeOffersCount = 3,
            reliabilityLabel = "دعم عروض FOC",
            accentTone = ShowcaseAccentTone.SECONDARY
        ),
        DemoSupplierItem(
            id = "sup_03",
            name = "مذخر البصرة الحديث (افتراضي)",
            city = "البصرة • العشار",
            categoryFocus = "عناية شخصية وقطرات",
            leadTimeDays = 3,
            activeOffersCount = 2,
            reliabilityLabel = "تغطية إقليمية",
            accentTone = ShowcaseAccentTone.INFO
        ),
        DemoSupplierItem(
            id = "sup_04",
            name = "موزّع الشرق للأدوية (افتراضي)",
            city = "أربيل • المركز",
            categoryFocus = "فيتامينات ومستحضرات خاصة",
            leadTimeDays = 2,
            activeOffersCount = 5,
            reliabilityLabel = "عروض موسمية",
            accentTone = ShowcaseAccentTone.WARNING
        )
    )

    val demoPurchaseOrders: List<DemoPurchaseOrder> = listOf(
        DemoPurchaseOrder(
            id = "po_01",
            poNumber = "PO-2026-104",
            supplierId = "sup_01",
            supplierName = "مذخر دجلة للدواء (افتراضي)",
            dateLabel = "2026-12-20",
            initialStage = PurchaseOrderStage.GOODS_RECEIVED,
            lines = listOf(
                PurchaseOrderLine("باراسيتامول إكسترا (تجريبي)", orderedPacks = 20, focBonusPacks = 4, unitCostIqd = 2100),
                PurchaseOrderLine("أموكسيبلس 500 (تجريبي)", orderedPacks = 10, focBonusPacks = 2, unitCostIqd = 5400)
            ),
            note = "مثال توضيحي لعرض بونص مجاني FOC مع مطابقة الكمية المستلمة قبل الفوترة."
        ),
        DemoPurchaseOrder(
            id = "po_02",
            poNumber = "PO-2026-105",
            supplierId = "sup_02",
            supplierName = "شركة الرافدين للتوريد الطبي (افتراضي)",
            dateLabel = "2026-12-21",
            initialStage = PurchaseOrderStage.ORDER_CREATED,
            lines = listOf(
                PurchaseOrderLine("أملوديبين بالانس (تجريبي)", orderedPacks = 15, focBonusPacks = 0, unitCostIqd = 6200),
                PurchaseOrderLine("فيتامين D3 بلس (تجريبي)", orderedPacks = 10, focBonusPacks = 2, unitCostIqd = 8800)
            ),
            note = "مسودة طلب شراء تجريبية بانتظار انتقالها لمرحلة الاستلام."
        ),
        DemoPurchaseOrder(
            id = "po_03",
            poNumber = "PO-2026-099",
            supplierId = "sup_03",
            supplierName = "مذخر البصرة الحديث (افتراضي)",
            dateLabel = "2026-12-16",
            initialStage = PurchaseOrderStage.INVOICED,
            lines = listOf(
                PurchaseOrderLine("قطرة ترطيب العين (تجريبي)", orderedPacks = 12, focBonusPacks = 2, unitCostIqd = 7500),
                PurchaseOrderLine("كريم مهدئ للبشرة (تجريبي)", orderedPacks = 10, focBonusPacks = 1, unitCostIqd = 4500)
            ),
            note = "دورة مكتملة توضيحياً: طلب ← استلام دفعة ← مطابقة فاتورة مورد."
        )
    )

    val focOffers: List<FocOfferExample> = listOf(
        FocOfferExample(
            id = "foc_01",
            title = "عرض 10 + 2 مجاناً",
            medicineName = "باراسيتامول إكسترا (تجريبي)",
            supplierName = "مذخر دجلة للدواء (افتراضي)",
            paidQty = 10,
            focQty = 2,
            nominalUnitCostIqd = 2400
        ),
        FocOfferExample(
            id = "foc_02",
            title = "عرض 20 + 5 مجاناً",
            medicineName = "فيتامين D3 بلس (تجريبي)",
            supplierName = "موزّع الشرق للأدوية (افتراضي)",
            paidQty = 20,
            focQty = 5,
            nominalUnitCostIqd = 9000
        ),
        FocOfferExample(
            id = "foc_03",
            title = "عرض 5 + 1 مجاناً",
            medicineName = "أموكسيبلس 500 (تجريبي)",
            supplierName = "شركة الرافدين للتوريد الطبي (افتراضي)",
            paidQty = 5,
            focQty = 1,
            nominalUnitCostIqd = 5400
        )
    )

    fun findMedicineById(id: String): DemoMedicineItem? =
        demoMedicines.firstOrNull { it.id == id }
}
