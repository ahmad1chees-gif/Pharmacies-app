package com.example.ui.modules.admin

/**
 * STATIC_REFERENCE_ONLY — Display-only organizational seed for Module 01 (Pharmacy Admin).
 *
 * Architectural boundary:
 * - Strictly separated from mutable operational state in [com.example.simulation.engine.SimulationStore].
 * - Represents illustrative pharmacy profile, branches, and staff RBAC matrix ONLY.
 * - Zero authentication, zero account management, zero real personnel or license numbers.
 */
object AdminReferenceData {

    data class PharmacyProfileRef(
        val displayName: String,
        val tradeType: String,
        val cityRegion: String,
        val currencyLabel: String,
        val operatingHours: String,
        val demoLicenseTag: String,
        val operatingMode: String
    )

    data class BranchRef(
        val id: String,
        val code: String,
        val name: String,
        val district: String,
        val statusLabel: String,
        val shiftPattern: String
    )

    data class StaffRoleRef(
        val id: String,
        val fullName: String,
        val roleTitle: String,
        val branchCode: String,
        val accessSummary: String,
        val isActiveDemo: Boolean
    )

    data class PermissionMatrixRow(
        val moduleLabel: String,
        val owner: Boolean,
        val manager: Boolean,
        val pharmacist: Boolean,
        val storekeeper: Boolean,
        val accountant: Boolean
    )

    val pharmacyProfile = PharmacyProfileRef(
        displayName = "صيدلية النخيل النموذجية (افتراضي)",
        tradeType = "صيدلية مجتمعية متعددة الوحدات",
        cityRegion = "بغداد • العراق (سوق IQD)",
        currencyLabel = "الدينار العراقي (IQD)",
        operatingHours = "08:00 صباحاً – 12:00 منتصف الليل",
        demoLicenseTag = "مرجع عرض تجريبي — غير رسمي",
        operatingMode = "Offline-First • محاكاة محلية في الذاكرة"
    )

    val branches: List<BranchRef> = listOf(
        BranchRef("br_01", "BR-MN-01", "الفرع الرئيسي — المنصور", "بغداد • المنصور", "نشط (افتراضي)", "صباحية / مسائية"),
        BranchRef("br_02", "BR-KR-02", "فرع الكرخ التخصصي", "بغداد • الكرخ", "عرض تصوري", "وردية واحدة"),
        BranchRef("br_03", "BR-RS-03", "فرع الرصافة الحديث", "بغداد • الرصافة", "قيد التهيئة (تصوري)", "تخطيط مستقبلي")
    )

    val staffDirectory: List<StaffRoleRef> = listOf(
        StaffRoleRef("st_01", "د. أحمد سالم (افتراضي)", "مالك الصيدلية", "BR-MN-01", "صلاحيات إشرافية كاملة ومراجعة التقارير", true),
        StaffRoleRef("st_02", "د. نور الهدى كريم (افتراضي)", "صيدلي مدير", "BR-MN-01", "إدارة المخزون والمشتريات وإغلاق الورديات", true),
        StaffRoleRef("st_03", "د. علي حسن (افتراضي)", "صيدلي مبيعات", "BR-MN-01", "نقطة البيع POS وصرف الوصفات والمرتجع المقيد", true),
        StaffRoleRef("st_04", "مصطفى كامل (افتراضي)", "أمين مخزن", "BR-MN-01", "استلام GRN وفحص الصلاحية وعزل الدفعات", true),
        StaffRoleRef("st_05", "زينب طارق (افتراضي)", "محاسب", "BR-MN-01", "مطابقة الصندوق وفواتير الموردين والذمم", false)
    )

    val permissionMatrix: List<PermissionMatrixRow> = listOf(
        PermissionMatrixRow("إدارة الصيدلية والفروع", owner = true, manager = true, pharmacist = false, storekeeper = false, accountant = false),
        PermissionMatrixRow("الدليل الدوائي والأسعار", owner = true, manager = true, pharmacist = false, storekeeper = false, accountant = false),
        PermissionMatrixRow("استلام GRN وعزل الدفعات", owner = true, manager = true, pharmacist = false, storekeeper = true, accountant = false),
        PermissionMatrixRow("نقطة البيع POS", owner = true, manager = true, pharmacist = true, storekeeper = false, accountant = false),
        PermissionMatrixRow("المرتجعات المقيدة بالفاتورة", owner = true, manager = true, pharmacist = true, storekeeper = false, accountant = false),
        PermissionMatrixRow("فواتير وسداد الموردين", owner = true, manager = true, pharmacist = false, storekeeper = false, accountant = true),
        PermissionMatrixRow("إغلاق الوردية والجرد الأعمى", owner = true, manager = true, pharmacist = false, storekeeper = false, accountant = true)
    )
}
