package com.example.domain.model

// --- Section 01: Pharmacy Administration ---

enum class AdminAlertSeverity {
    INFO,
    WARNING,
    CRITICAL
}

data class AdminAlertItem(
    val id: String,
    val title: String,
    val description: String,
    val timeLabel: String,
    val severity: AdminAlertSeverity,
    val relatedSectionId: String? = null
)

enum class PermissionLevel {
    FULL,
    LIMITED,
    NONE
}

data class AdminRoleItem(
    val id: String,
    val title: String,
    val summary: String,
    val memberCount: Int,
    val permissions: Map<String, PermissionLevel>
)

data class PharmacyBranchItem(
    val id: String,
    val name: String,
    val cityArea: String,
    val workingHours: String,
    val shiftStatus: String,
    val pharmacistLead: String,
    val isMain: Boolean = false
)

// --- Section 02: Medicine & Product Management ---

enum class MedicineCategory(val id: String, val labelAr: String) {
    ALL("all", "الكل"),
    PAIN_RELIEF("pain", "مسكنات"),
    ANTIBIOTICS("antibiotics", "مضادات"),
    CHRONIC("chronic", "أمراض مزمنة"),
    VITAMINS("vitamins", "فيتامينات"),
    CARE("care", "عناية")
}

enum class MedicineFormVisual {
    BOX,
    BOTTLE,
    SYRUP,
    DROPS,
    TUBE
}

data class MedicineUnitSpec(
    val packName: String,       // e.g. "علبة"
    val midUnitName: String,    // e.g. "شريط"
    val baseUnitName: String,   // e.g. "حبة"
    val midPerPack: Int,
    val basePerMid: Int
) {
    val basePerPack: Int get() = midPerPack * basePerMid
}

data class DemoMedicineItem(
    val id: String,
    val tradeName: String,
    val genericName: String,
    val strength: String,
    val manufacturer: String,
    val category: MedicineCategory,
    val formVisual: MedicineFormVisual,
    val formLabelAr: String,
    val priceIqd: Int,
    val requiresPrescription: Boolean,
    val storageNote: String,
    val usageSummary: String,
    val unitSpec: MedicineUnitSpec,
    val alternativeIds: List<String>,
    val accentTone: ShowcaseAccentTone,
    val demoStockPacks: Int
)

// --- Section 03: Inventory & Batch Management ---

enum class BatchStatus(val id: String, val labelAr: String) {
    AVAILABLE("available", "متاح سليم"),
    NEAR_EXPIRY("near_expiry", "قريب الانتهاء"),
    QUARANTINED("quarantined", "محجور"),
    EXPIRED("expired", "منتهي الصلاحية"),
    DAMAGED_ISOLATED("damaged_isolated", "تالف معزول")
}

data class DemoBatchItem(
    val id: String,
    val batchNumber: String,
    val medicineId: String,
    val medicineName: String,
    val expiryDateLabel: String,
    val daysToExpiry: Int,
    val status: BatchStatus,
    val availableQty: Int,
    val reservedQty: Int,
    val damagedQty: Int,
    val isolatedDamagedQty: Int,
    val unitLabel: String
) {
    val totalQty: Int get() = availableQty + reservedQty + damagedQty + isolatedDamagedQty
    val isDispenseEligible: Boolean
        get() = (status == BatchStatus.AVAILABLE || status == BatchStatus.NEAR_EXPIRY) &&
            availableQty > 0 && daysToExpiry > 0
}

// --- Section 04: Sales & POS ---

enum class PosPaymentMode(val id: String, val labelAr: String) {
    CASH("cash", "نقدي"),
    CARD("card", "بطاقة (توضيحي)"),
    SPLIT("split", "دفع مجزأ")
}

data class PosCartItem(
    val medicine: DemoMedicineItem,
    val quantity: Int
) {
    val lineTotalIqd: Int get() = medicine.priceIqd * quantity
}

data class SplitTenderAllocation(
    val cashIqd: Int,
    val cardIqd: Int
) {
    val totalIqd: Int get() = cashIqd + cardIqd
}

// --- Section 05: Purchasing & Suppliers ---

enum class PurchaseOrderStage(val stepIndex: Int, val labelAr: String) {
    ORDER_CREATED(0, "طلب شراء PO"),
    GOODS_RECEIVED(1, "استلام GRN"),
    INVOICED(2, "فاتورة مشتريات")
}

data class DemoSupplierItem(
    val id: String,
    val name: String,
    val city: String,
    val categoryFocus: String,
    val leadTimeDays: Int,
    val activeOffersCount: Int,
    val reliabilityLabel: String,
    val accentTone: ShowcaseAccentTone
)

data class PurchaseOrderLine(
    val medicineName: String,
    val orderedPacks: Int,
    val focBonusPacks: Int,
    val unitCostIqd: Int
) {
    val lineCostIqd: Int get() = orderedPacks * unitCostIqd
    val totalReceivedPacks: Int get() = orderedPacks + focBonusPacks
}

data class DemoPurchaseOrder(
    val id: String,
    val poNumber: String,
    val supplierId: String,
    val supplierName: String,
    val dateLabel: String,
    val initialStage: PurchaseOrderStage,
    val lines: List<PurchaseOrderLine>,
    val note: String
) {
    val totalCostIqd: Int get() = lines.sumOf { it.lineCostIqd }
    val totalPaidPacks: Int get() = lines.sumOf { it.orderedPacks }
    val totalFocPacks: Int get() = lines.sumOf { it.focBonusPacks }
}

data class FocOfferExample(
    val id: String,
    val title: String,
    val medicineName: String,
    val supplierName: String,
    val paidQty: Int,
    val focQty: Int,
    val nominalUnitCostIqd: Int
)
