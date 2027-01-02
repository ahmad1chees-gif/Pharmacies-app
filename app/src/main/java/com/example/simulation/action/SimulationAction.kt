package com.example.simulation.action

import com.example.simulation.model.SimCollectionPaymentMethod
import com.example.simulation.model.SimExpenseCategory
import com.example.simulation.model.SimExpensePaymentMethod
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimPaymentMode

/**
 * Strongly typed actions handled atomically by [com.example.simulation.engine.SimulationReducer].
 * Every mutating action carries an explicit [eventId] so duplicate dispatches are safely ignored
 * without repeating side effects (idempotency).
 */

data class CreatePoLineRequest(
    val medicineId: String,
    val orderedPaidPacks: Int,
    val orderedFocPacks: Int = 0,
    val unitCostIqd: Int
)

data class ReceiveGrnLineRequest(
    val medicineId: String,
    val receivedPaidPacks: Int,
    val receivedFocPacks: Int = 0,
    val batchNumber: String,
    val expiryDateLabel: String,
    val daysToExpiry: Int
)

data class ReturnLineRequest(
    val medicineId: String,
    val quantity: Int
)

sealed interface SimulationAction {
    val eventId: String

    // --- Purchasing & Receiving (PO -> GRN -> Invoice) ---
    data class CreatePurchaseOrder(
        override val eventId: String,
        val supplierId: String,
        val lines: List<CreatePoLineRequest>,
        val note: String = ""
    ) : SimulationAction

    data class CancelPurchaseOrder(
        override val eventId: String,
        val purchaseOrderId: String,
        val reason: String = ""
    ) : SimulationAction

    data class ReceiveGoods(
        override val eventId: String,
        val purchaseOrderId: String,
        val lines: List<ReceiveGrnLineRequest>
    ) : SimulationAction

    data class InvoicePurchaseOrder(
        override val eventId: String,
        val purchaseOrderId: String
    ) : SimulationAction

    // --- Inventory Buckets & Quality Controls ---
    data class QuarantineBatchQuantity(
        override val eventId: String,
        val batchId: String,
        val quantity: Int,
        val reason: String
    ) : SimulationAction

    data class MarkBatchDamaged(
        override val eventId: String,
        val batchId: String,
        val quantity: Int,
        val reason: String
    ) : SimulationAction

    data class ReleaseBatchFromQuarantine(
        override val eventId: String,
        val batchId: String,
        val quantity: Int,
        val note: String = ""
    ) : SimulationAction

    // --- POS Cart & Checkout ---
    data class AddToCart(
        override val eventId: String,
        val medicineId: String,
        val quantity: Int = 1
    ) : SimulationAction

    data class UpdateCartQuantity(
        override val eventId: String,
        val medicineId: String,
        val quantity: Int
    ) : SimulationAction

    data class RemoveFromCart(
        override val eventId: String,
        val medicineId: String
    ) : SimulationAction

    data class ClearCart(
        override val eventId: String
    ) : SimulationAction

    data class SetCartDiscount(
        override val eventId: String,
        val discountPercent: Int
    ) : SimulationAction

    data class CompleteSale(
        override val eventId: String,
        val paymentMode: SimPaymentMode,
        val customAllocation: SimPaymentAllocation? = null,
        val customerId: String? = null
    ) : SimulationAction

    // --- Returns (strictly linked to original invoice, routed to Quarantine) ---
    data class ProcessReturn(
        override val eventId: String,
        val originalInvoiceId: String,
        val lines: List<ReturnLineRequest>,
        val reason: String
    ) : SimulationAction

    // --- Finance (Supplier Payments & Customer Debt Collections) ---
    data class RecordSupplierPayment(
        override val eventId: String,
        val supplierId: String,
        val amountIqd: Int,
        val note: String = "",
        val targetInvoiceEntryId: String? = null
    ) : SimulationAction

    data class CollectCustomerDebt(
        override val eventId: String,
        val amountIqd: Int,
        val note: String = "",
        val customerId: String? = null,
        val paymentMethod: SimCollectionPaymentMethod = SimCollectionPaymentMethod.CASH
    ) : SimulationAction

    // --- Shifts (Blind Cash Count & Handover) ---
    data class CloseActiveShift(
        override val eventId: String,
        val countedCashIqd: Int,
        val closingNote: String = ""
    ) : SimulationAction

    data class OpenShift(
        override val eventId: String,
        val labelAr: String,
        val pharmacistName: String,
        val openingCashIqd: Int
    ) : SimulationAction

    // --- Alerts ---
    data class ReviewAlert(
        override val eventId: String,
        val alertId: String
    ) : SimulationAction

    data class UnreviewAlert(
        override val eventId: String,
        val alertId: String
    ) : SimulationAction

    // --- Medicines Catalog (R3) ---
    data class AddMedicine(
        override val eventId: String,
        val tradeName: String,
        val genericName: String,
        val strength: String,
        val category: com.example.simulation.model.SimMedicineCategory,
        val salePriceIqd: Int,
        val requiresPrescription: Boolean,
        val packName: String = "علبة",
        val midUnitName: String = "شريط",
        val baseUnitName: String = "حبة",
        val midPerPack: Int = 2,
        val basePerMid: Int = 10,
        val reorderLevelPacks: Int = 10
    ) : SimulationAction

    data class UpdateMedicine(
        override val eventId: String,
        val medicineId: String,
        val tradeName: String,
        val genericName: String,
        val strength: String,
        val category: com.example.simulation.model.SimMedicineCategory,
        val salePriceIqd: Int,
        val requiresPrescription: Boolean,
        val reorderLevelPacks: Int
    ) : SimulationAction

    // --- Prescriptions & Clinical Workflow (R4) ---
    data class CreatePrescription(
        override val eventId: String,
        val patientAlias: String,
        val patientAgeLabel: String,
        val doctorName: String,
        val clinicName: String,
        val lines: List<PrescriptionLineRequest>,
        val note: String = ""
    ) : SimulationAction

    data class StartPrescriptionReview(
        override val eventId: String,
        val prescriptionId: String
    ) : SimulationAction

    data class ApprovePrescription(
        override val eventId: String,
        val prescriptionId: String,
        val reviewNote: String = ""
    ) : SimulationAction

    data class RejectPrescription(
        override val eventId: String,
        val prescriptionId: String,
        val reason: String
    ) : SimulationAction

    data class LoadPrescriptionToCart(
        override val eventId: String,
        val prescriptionId: String
    ) : SimulationAction

    // --- Demo Operating Expenses (R4 — isolated from sales/AP/AR core ledger) ---
    data class RecordDemoExpense(
        override val eventId: String,
        val category: com.example.simulation.model.SimExpenseCategory,
        val title: String,
        val amountIqd: Int,
        val note: String = ""
    ) : SimulationAction

    // --- Digital Office Virtual Notes (R5 — in-memory demo only) ---
    data class AddOfficeNote(
        override val eventId: String,
        val title: String,
        val body: String,
        val categoryLabel: String,
        val relatedDocRef: String? = null
    ) : SimulationAction

    // --- Phase V7: Customer-Facing Prototype Alignment (strictly in-memory demo) ---
    data class SwitchDemoUser(
        override val eventId: String,
        val staffId: String,
        val demoPin: String = ""
    ) : SimulationAction

    data class ApplyStocktakeAdjustment(
        override val eventId: String,
        val batchId: String,
        val countedAvailableQty: Int,
        val reason: String
    ) : SimulationAction

    data class AddSupplier(
        override val eventId: String,
        val name: String,
        val city: String,
        val leadTimeDays: Int,
        val categoryFocus: String
    ) : SimulationAction

    data class CreateSupplierReturn(
        override val eventId: String,
        val supplierId: String,
        val batchId: String,
        val quantity: Int,
        val fromIsolated: Boolean,
        val reason: String
    ) : SimulationAction

    // --- Phase O2: Customer Ledger, Actual Expenses & Cash Drawer Movements ---
    data class AddCustomer(
        override val eventId: String,
        val fullName: String,
        val phone: String = "",
        val creditLimitIqd: Int = 0,
        val note: String = ""
    ) : SimulationAction

    data class RecordOperatingExpense(
        override val eventId: String,
        val category: SimExpenseCategory,
        val title: String,
        val amountIqd: Int,
        val paymentMethod: SimExpensePaymentMethod,
        val note: String = ""
    ) : SimulationAction

    data class RecordCashIn(
        override val eventId: String,
        val amountIqd: Int,
        val reason: String
    ) : SimulationAction

    data class RecordCashDrop(
        override val eventId: String,
        val amountIqd: Int,
        val reason: String
    ) : SimulationAction

    // --- Sandbox Reset ---
    data class ResetDemo(
        override val eventId: String
    ) : SimulationAction
}

data class PrescriptionLineRequest(
    val medicineId: String,
    val quantityPacks: Int,
    val dosageInstructions: String
)

