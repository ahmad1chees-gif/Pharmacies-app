package com.example.simulation.engine

import com.example.simulation.action.SimulationAction
import com.example.simulation.model.SimStaffMember
import com.example.simulation.model.SimulationState

/**
 * Strongly typed pharmacy staff roles used as the single source of truth for RBAC enforcement
 * inside the simulation engine and UI permission matrices.
 */
enum class SimStaffRole(val labelAr: String) {
    OWNER("مالك الصيدلية"),
    MANAGER("صيدلي مدير"),
    SALES_PHARMACIST("صيدلي مبيعات"),
    STOREKEEPER("أمين مخزن"),
    ACCOUNTANT("محاسب")
}

/**
 * Explicit capability permissions enforced by [SimulationPermissionGuard].
 * Deny by Default: any role not explicitly listed in [allowedRoles] is rejected.
 */
enum class SimPermission(
    val labelAr: String,
    val scopeNoteAr: String,
    val allowedRoles: Set<SimStaffRole>,
    val isPlannedOnly: Boolean = false
) {
    CATALOG_MANAGE(
        labelAr = "الدليل الدوائي والأسعار",
        scopeNoteAr = "إضافة الأدوية وتعديل بياناتها وأسعار البيع وحد الطلب",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER)
    ),
    PROCUREMENT_PO_MANAGE(
        labelAr = "إدارة طلبات الشراء والموردين",
        scopeNoteAr = "إنشاء وإلغاء طلبات الشراء الداخلية وإضافة الموردين",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER)
    ),
    INVENTORY_RECEIVE_QUALITY(
        labelAr = "استلام GRN وجودة الدفعات",
        scopeNoteAr = "استلام بضاعة وعزل دفعات وتسجيل التلف والإفراج عن الجودة",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER, SimStaffRole.STOREKEEPER)
    ),
    SUPPLIER_RETURN(
        labelAr = "مرتجعات الموردين",
        scopeNoteAr = "إرجاع دفعات للمورد وتسجيل إشعار دائن",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER, SimStaffRole.STOREKEEPER)
    ),
    STOCKTAKE_ADJUST(
        labelAr = "تسوية الجرد الفعلي",
        scopeNoteAr = "اعتماد فروقات الجرد وتعديل الرصيد المتاح للدفعة",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER)
    ),
    POS_SELL(
        labelAr = "نقطة البيع POS",
        scopeNoteAr = "إدارة السلة وإتمام عمليات البيع",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER, SimStaffRole.SALES_PHARMACIST)
    ),
    POS_DISCOUNT(
        labelAr = "خصومات نقطة البيع",
        scopeNoteAr = "تعديل نسبة الخصم على الفاتورة الحالية",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER)
    ),
    SALES_RETURN(
        labelAr = "المرتجعات المقيدة بالفاتورة",
        scopeNoteAr = "معالجة مرتجع عميل مرتبط بفاتورة أصلية",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER, SimStaffRole.SALES_PHARMACIST)
    ),
    PRESCRIPTION_CLINICAL(
        labelAr = "الوصفات الطبية والمراجعة السريرية",
        scopeNoteAr = "تسجيل ومراجعة واعتماد ورفض الوصفة وتحميلها إلى POS",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER, SimStaffRole.SALES_PHARMACIST)
    ),
    FINANCE_SUPPLIER_INVOICE(
        labelAr = "فوترة طلبات الشراء",
        scopeNoteAr = "تسجيل فاتورة المورد للطلبات المستلمة بالكامل",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER, SimStaffRole.ACCOUNTANT)
    ),
    FINANCE_SUPPLIER_PAYMENT(
        labelAr = "سداد الموردين",
        scopeNoteAr = "تسجيل دفعات نقدية للموردين وتخصيصها للفواتير",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER, SimStaffRole.ACCOUNTANT)
    ),
    FINANCE_CUSTOMER_COLLECTION(
        labelAr = "تحصيل ذمم العملاء",
        scopeNoteAr = "تسجيل تحصيل نقدي أو بالبطاقة مرتبط بحساب العميل",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER, SimStaffRole.ACCOUNTANT)
    ),
    CUSTOMER_MANAGE(
        labelAr = "إدارة حسابات العملاء",
        scopeNoteAr = "إنشاء حسابات عملاء الذمم الفردية",
        allowedRoles = setOf(
            SimStaffRole.OWNER,
            SimStaffRole.MANAGER,
            SimStaffRole.SALES_PHARMACIST,
            SimStaffRole.ACCOUNTANT
        )
    ),
    FINANCE_EXPENSE_RECORD(
        labelAr = "تسجيل المصروفات التشغيلية",
        scopeNoteAr = "إدخال مصروف تشغيلي فعلي نقدي أو غير نقدي",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER, SimStaffRole.ACCOUNTANT)
    ),
    CASH_DRAWER_MOVEMENT(
        labelAr = "الإيداع والسحب النقدي (Cash In/Drop)",
        scopeNoteAr = "إيداع أو سحب نقد من الصندوق أثناء الوردية النشطة",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER, SimStaffRole.ACCOUNTANT)
    ),
    SHIFT_OPEN(
        labelAr = "فتح الوردية",
        scopeNoteAr = "بدء وردية جديدة برصيد افتتاحي للصندوق",
        allowedRoles = setOf(
            SimStaffRole.OWNER,
            SimStaffRole.MANAGER,
            SimStaffRole.SALES_PHARMACIST,
            SimStaffRole.ACCOUNTANT
        )
    ),
    SHIFT_CLOSE(
        labelAr = "إغلاق الوردية والجرد الأعمى",
        scopeNoteAr = "تسجيل النقد المعدود وإغلاق الوردية وحساب الفرق",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER, SimStaffRole.ACCOUNTANT)
    ),
    OPERATIONS_ALERTS_NOTES(
        labelAr = "التنبيهات والمذكرات التشغيلية",
        scopeNoteAr = "مراجعة التنبيهات وإضافة مذكرات داخلية للمكتب الرقمي",
        allowedRoles = setOf(
            SimStaffRole.OWNER,
            SimStaffRole.MANAGER,
            SimStaffRole.SALES_PHARMACIST,
            SimStaffRole.STOREKEEPER,
            SimStaffRole.ACCOUNTANT
        )
    ),
    STAFF_MANAGEMENT(
        labelAr = "إدارة الموظفين والأدوار",
        scopeNoteAr = "إضافة وتعديل وتعطيل الموظفين (تُفعَّل أوامرها في O5)",
        allowedRoles = setOf(SimStaffRole.OWNER, SimStaffRole.MANAGER),
        isPlannedOnly = true
    );

    fun isAllowedFor(role: SimStaffRole?): Boolean =
        role != null && role in allowedRoles
}

data class SimPermissionMatrixEntry(
    val permission: SimPermission,
    val labelAr: String,
    val scopeNoteAr: String,
    val owner: Boolean,
    val manager: Boolean,
    val salesPharmacist: Boolean,
    val storekeeper: Boolean,
    val accountant: Boolean,
    val isPlannedOnly: Boolean
)

sealed interface PermissionDecision {
    data object Allowed : PermissionDecision

    data class Denied(
        val requiredPermissionLabelAr: String,
        val actorName: String,
        val actorRoleLabelAr: String,
        val actionTitleAr: String,
        val categoryAr: String,
        val reasonAr: String
    ) : PermissionDecision
}

/**
 * Pure RBAC guard enforced inside [SimulationReducer.reduce] BEFORE any entity lookup or state mutation.
 *
 * Security invariants:
 * - Deny by Default: unknown user IDs, unrecognized role titles, or missing grants are strictly denied.
 * - Zero privilege fallback: never falls back to OWNER or the first staff member.
 * - Exhaustive action mapping: every [SimulationAction] must be classified explicitly at compile time.
 */
object SimulationPermissionGuard {

    fun resolveStaffMemberStrict(state: SimulationState): SimStaffMember? =
        state.staffMembers.firstOrNull { it.id == state.activeDemoUserId }

    fun resolveRole(roleTitle: String?): SimStaffRole? {
        val normalized = roleTitle?.trim().orEmpty()
        return when (normalized) {
            SimStaffRole.OWNER.labelAr -> SimStaffRole.OWNER
            SimStaffRole.MANAGER.labelAr -> SimStaffRole.MANAGER
            SimStaffRole.SALES_PHARMACIST.labelAr -> SimStaffRole.SALES_PHARMACIST
            SimStaffRole.STOREKEEPER.labelAr -> SimStaffRole.STOREKEEPER
            SimStaffRole.ACCOUNTANT.labelAr -> SimStaffRole.ACCOUNTANT
            else -> null
        }
    }

    fun resolveActiveRole(state: SimulationState): SimStaffRole? =
        resolveRole(resolveStaffMemberStrict(state)?.roleTitle)

    fun isSessionOrSandboxExempt(action: SimulationAction): Boolean = when (action) {
        is SimulationAction.SwitchDemoUser -> true
        is SimulationAction.ResetDemo -> true
        else -> false
    }

    /**
     * Compile-time exhaustive mapping from every [SimulationAction] to its required [SimPermission].
     * Returns null ONLY for explicitly exempt session/sandbox actions verified in [isSessionOrSandboxExempt].
     */
    fun requiredPermissionFor(action: SimulationAction): SimPermission? = when (action) {
        is SimulationAction.AddMedicine,
        is SimulationAction.UpdateMedicine -> SimPermission.CATALOG_MANAGE

        is SimulationAction.CreatePurchaseOrder,
        is SimulationAction.CancelPurchaseOrder,
        is SimulationAction.AddSupplier -> SimPermission.PROCUREMENT_PO_MANAGE

        is SimulationAction.ReceiveGoods,
        is SimulationAction.QuarantineBatchQuantity,
        is SimulationAction.MarkBatchDamaged,
        is SimulationAction.ReleaseBatchFromQuarantine -> SimPermission.INVENTORY_RECEIVE_QUALITY

        is SimulationAction.CreateSupplierReturn -> SimPermission.SUPPLIER_RETURN

        is SimulationAction.ApplyStocktakeAdjustment -> SimPermission.STOCKTAKE_ADJUST

        is SimulationAction.AddToCart,
        is SimulationAction.UpdateCartQuantity,
        is SimulationAction.RemoveFromCart,
        is SimulationAction.ClearCart,
        is SimulationAction.CompleteSale -> SimPermission.POS_SELL

        is SimulationAction.SetCartDiscount -> SimPermission.POS_DISCOUNT

        is SimulationAction.ProcessReturn -> SimPermission.SALES_RETURN

        is SimulationAction.CreatePrescription,
        is SimulationAction.StartPrescriptionReview,
        is SimulationAction.ApprovePrescription,
        is SimulationAction.RejectPrescription,
        is SimulationAction.LoadPrescriptionToCart -> SimPermission.PRESCRIPTION_CLINICAL

        is SimulationAction.InvoicePurchaseOrder -> SimPermission.FINANCE_SUPPLIER_INVOICE

        is SimulationAction.RecordSupplierPayment -> SimPermission.FINANCE_SUPPLIER_PAYMENT

        is SimulationAction.CollectCustomerDebt -> SimPermission.FINANCE_CUSTOMER_COLLECTION

        is SimulationAction.AddCustomer -> SimPermission.CUSTOMER_MANAGE

        is SimulationAction.RecordOperatingExpense,
        is SimulationAction.RecordDemoExpense -> SimPermission.FINANCE_EXPENSE_RECORD

        is SimulationAction.RecordCashIn,
        is SimulationAction.RecordCashDrop -> SimPermission.CASH_DRAWER_MOVEMENT

        is SimulationAction.OpenShift -> SimPermission.SHIFT_OPEN

        is SimulationAction.CloseActiveShift -> SimPermission.SHIFT_CLOSE

        is SimulationAction.ReviewAlert,
        is SimulationAction.UnreviewAlert,
        is SimulationAction.AddOfficeNote -> SimPermission.OPERATIONS_ALERTS_NOTES

        is SimulationAction.SwitchDemoUser,
        is SimulationAction.ResetDemo -> null
    }

    fun actionTitleAr(action: SimulationAction): String = when (action) {
        is SimulationAction.CreatePurchaseOrder -> "إنشاء طلب شراء"
        is SimulationAction.CancelPurchaseOrder -> "إلغاء طلب شراء"
        is SimulationAction.ReceiveGoods -> "استلام بضاعة GRN"
        is SimulationAction.InvoicePurchaseOrder -> "فوترة طلب شراء"
        is SimulationAction.QuarantineBatchQuantity -> "عزل جودة دفعة"
        is SimulationAction.MarkBatchDamaged -> "تسجيل تلف دفعة"
        is SimulationAction.ReleaseBatchFromQuarantine -> "إفراج جودة إلى المتاح"
        is SimulationAction.AddToCart -> "إضافة صنف إلى السلة"
        is SimulationAction.UpdateCartQuantity -> "تعديل كمية السلة"
        is SimulationAction.RemoveFromCart -> "حذف صنف من السلة"
        is SimulationAction.ClearCart -> "تفريغ السلة"
        is SimulationAction.SetCartDiscount -> "تعديل خصم نقطة البيع"
        is SimulationAction.CompleteSale -> "إتمام فاتورة بيع"
        is SimulationAction.ProcessReturn -> "معالجة مرتجع مبيعات"
        is SimulationAction.RecordSupplierPayment -> "سداد لمورد"
        is SimulationAction.CollectCustomerDebt -> "تحصيل ذمم عملاء"
        is SimulationAction.CloseActiveShift -> "إغلاق وردية وجرد أعمى"
        is SimulationAction.OpenShift -> "فتح وردية"
        is SimulationAction.ReviewAlert -> "مراجعة تنبيه"
        is SimulationAction.UnreviewAlert -> "استعادة تنبيه"
        is SimulationAction.AddMedicine -> "إضافة دواء"
        is SimulationAction.UpdateMedicine -> "تعديل بيانات دواء"
        is SimulationAction.CreatePrescription -> "إنشاء وصفة"
        is SimulationAction.StartPrescriptionReview -> "مراجعة وصفة"
        is SimulationAction.ApprovePrescription -> "اعتماد وصفة"
        is SimulationAction.RejectPrescription -> "رفض وصفة"
        is SimulationAction.LoadPrescriptionToCart -> "تحميل وصفة إلى POS"
        is SimulationAction.RecordDemoExpense -> "تسجيل مصروف تشغيلي"
        is SimulationAction.AddOfficeNote -> "إضافة مذكرة داخلية"
        is SimulationAction.SwitchDemoUser -> "تبديل المستخدم التجريبي"
        is SimulationAction.ApplyStocktakeAdjustment -> "تسوية جرد مخزون"
        is SimulationAction.AddSupplier -> "إضافة مورد"
        is SimulationAction.CreateSupplierReturn -> "مرتجع دفعة إلى مورد"
        is SimulationAction.AddCustomer -> "إضافة حساب عميل"
        is SimulationAction.RecordOperatingExpense -> "تسجيل مصروف تشغيلي فعلي"
        is SimulationAction.RecordCashIn -> "إيداع نقدي في الصندوق"
        is SimulationAction.RecordCashDrop -> "سحب نقدي من الصندوق"
        is SimulationAction.ResetDemo -> "إعادة ضبط الجلسة التجريبية"
    }

    fun evaluate(state: SimulationState, action: SimulationAction): PermissionDecision {
        if (isSessionOrSandboxExempt(action)) {
            return PermissionDecision.Allowed
        }

        val member = resolveStaffMemberStrict(state)
        val actorName = member?.fullName ?: "مستخدم غير معروف"
        val rawRoleLabel = member?.roleTitle?.trim()?.ifEmpty { "غير مصنف" } ?: "غير مصنف"
        val role = resolveRole(member?.roleTitle)
        val title = actionTitleAr(action)
        val required = requiredPermissionFor(action)
            ?: return PermissionDecision.Denied(
                requiredPermissionLabelAr = "صلاحية غير معرّفة",
                actorName = actorName,
                actorRoleLabelAr = rawRoleLabel,
                actionTitleAr = title,
                categoryAr = "الصلاحيات والأمن",
                reasonAr = "تم رفض العملية ($title) لأن الصلاحية المطلوبة غير معرّفة صراحةً."
            )

        if (member == null || role == null) {
            return PermissionDecision.Denied(
                requiredPermissionLabelAr = required.labelAr,
                actorName = actorName,
                actorRoleLabelAr = rawRoleLabel,
                actionTitleAr = title,
                categoryAr = "الصلاحيات والأمن",
                reasonAr = "تم رفض العملية ($title) لعدم التعرف على هوية المستخدم أو دوره الصالح."
            )
        }

        if (!required.isAllowedFor(role)) {
            return PermissionDecision.Denied(
                requiredPermissionLabelAr = required.labelAr,
                actorName = actorName,
                actorRoleLabelAr = role.labelAr,
                actionTitleAr = title,
                categoryAr = "الصلاحيات والأمن",
                reasonAr = "غير مصرح لدور (${role.labelAr}) بتنفيذ ($title). الصلاحية المطلوبة: ${required.labelAr}."
            )
        }

        return PermissionDecision.Allowed
    }

    fun matrixRows(): List<SimPermissionMatrixEntry> = SimPermission.entries.map { perm ->
        SimPermissionMatrixEntry(
            permission = perm,
            labelAr = perm.labelAr,
            scopeNoteAr = perm.scopeNoteAr,
            owner = perm.isAllowedFor(SimStaffRole.OWNER),
            manager = perm.isAllowedFor(SimStaffRole.MANAGER),
            salesPharmacist = perm.isAllowedFor(SimStaffRole.SALES_PHARMACIST),
            storekeeper = perm.isAllowedFor(SimStaffRole.STOREKEEPER),
            accountant = perm.isAllowedFor(SimStaffRole.ACCOUNTANT),
            isPlannedOnly = perm.isPlannedOnly
        )
    }

    /**
     * Returns allowed/denied capability pairs for a given role title using strict Deny by Default.
     */
    fun permissionsForRoleTitle(roleTitle: String?): List<Pair<String, Boolean>> {
        val role = resolveRole(roleTitle)
        return SimPermission.entries.map { perm -> perm.labelAr to perm.isAllowedFor(role) }
    }
}
