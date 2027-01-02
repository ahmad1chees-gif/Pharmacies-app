package com.example.simulation

import com.example.simulation.action.CreatePoLineRequest
import com.example.simulation.action.PrescriptionLineRequest
import com.example.simulation.action.ReceiveGrnLineRequest
import com.example.simulation.action.ReturnLineRequest
import com.example.simulation.action.SimulationAction
import com.example.simulation.engine.PermissionDecision
import com.example.simulation.engine.SimPermission
import com.example.simulation.engine.SimStaffRole
import com.example.simulation.engine.SimulationPermissionGuard
import com.example.simulation.engine.SimulationReducer
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.engine.SimulationStore
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimAuditOutcome
import com.example.simulation.model.SimErrorCode
import com.example.simulation.model.SimExpenseCategory
import com.example.simulation.model.SimExpensePaymentMethod
import com.example.simulation.model.SimMedicineCategory
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimStaffMember
import com.example.simulation.model.SimulationState
import com.example.simulation.seed.SimulationSeedData
import com.example.ui.modules.admin.AdminReferenceData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase O1 — Comprehensive RBAC engine enforcement, Deny-by-Default, and Audit Integrity unit tests.
 * Verifies every staff role against every guarded action directly inside the simulation engine
 * without relying on UI hiding.
 */
class PhaseO1RbacEngineUnitTest {

    private val roleStaffIds = mapOf(
        SimStaffRole.OWNER to "st_01",
        SimStaffRole.MANAGER to "st_02",
        SimStaffRole.SALES_PHARMACIST to "st_03",
        SimStaffRole.STOREKEEPER to "st_04",
        SimStaffRole.ACCOUNTANT to "st_05"
    )

    private fun stateAs(role: SimStaffRole): SimulationState =
        SimulationSeedData.createInitialState().copy(activeDemoUserId = roleStaffIds.getValue(role))

    private fun sampleActions(): List<Pair<SimulationAction, SimPermission>> = listOf(
        SimulationAction.AddMedicine(
            eventId = "act_add_med",
            tradeName = "اختبار دواء جديد",
            genericName = "Test Generic",
            strength = "10 mg",
            category = SimMedicineCategory.CARE,
            salePriceIqd = 4_000,
            requiresPrescription = false
        ) to SimPermission.CATALOG_MANAGE,
        SimulationAction.UpdateMedicine(
            eventId = "act_upd_med",
            medicineId = "med_01",
            tradeName = "باراسيتامول إكسترا (تجريبي)",
            genericName = "Paracetamol",
            strength = "500 mg",
            category = SimMedicineCategory.PAIN_RELIEF,
            salePriceIqd = 3_500,
            requiresPrescription = false,
            reorderLevelPacks = 15
        ) to SimPermission.CATALOG_MANAGE,
        SimulationAction.CreatePurchaseOrder(
            eventId = "act_create_po",
            supplierId = "sup_01",
            lines = listOf(CreatePoLineRequest("med_01", 5, 0, 2_000))
        ) to SimPermission.PROCUREMENT_PO_MANAGE,
        SimulationAction.CancelPurchaseOrder(
            eventId = "act_cancel_po",
            purchaseOrderId = "po_105",
            reason = "اختبار صلاحية"
        ) to SimPermission.PROCUREMENT_PO_MANAGE,
        SimulationAction.AddSupplier(
            eventId = "act_add_sup",
            name = "مذخر اختبار الصلاحيات",
            city = "بغداد",
            leadTimeDays = 2,
            categoryFocus = "عامة"
        ) to SimPermission.PROCUREMENT_PO_MANAGE,
        SimulationAction.ReceiveGoods(
            eventId = "act_recv_grn",
            purchaseOrderId = "po_105",
            lines = listOf(ReceiveGrnLineRequest("med_07", 5, 0, "RBAC-B1", "2028-01-01", 360))
        ) to SimPermission.INVENTORY_RECEIVE_QUALITY,
        SimulationAction.QuarantineBatchQuantity(
            eventId = "act_quar",
            batchId = "bat_02",
            quantity = 1,
            reason = "اختبار عزل"
        ) to SimPermission.INVENTORY_RECEIVE_QUALITY,
        SimulationAction.MarkBatchDamaged(
            eventId = "act_dmg",
            batchId = "bat_02",
            quantity = 1,
            reason = "اختبار تلف"
        ) to SimPermission.INVENTORY_RECEIVE_QUALITY,
        SimulationAction.ReleaseBatchFromQuarantine(
            eventId = "act_rel",
            batchId = "bat_03",
            quantity = 1,
            note = "اختبار إفراج"
        ) to SimPermission.INVENTORY_RECEIVE_QUALITY,
        SimulationAction.CreateSupplierReturn(
            eventId = "act_sup_ret",
            supplierId = "sup_03",
            batchId = "bat_13",
            quantity = 1,
            fromIsolated = false,
            reason = "اختبار مرتجع مورد"
        ) to SimPermission.SUPPLIER_RETURN,
        SimulationAction.ApplyStocktakeAdjustment(
            eventId = "act_stocktake",
            batchId = "bat_02",
            countedAvailableQty = 28,
            reason = "اختبار تسوية جرد"
        ) to SimPermission.STOCKTAKE_ADJUST,
        SimulationAction.AddToCart(
            eventId = "act_cart_add",
            medicineId = "med_01",
            quantity = 1
        ) to SimPermission.POS_SELL,
        SimulationAction.UpdateCartQuantity(
            eventId = "act_cart_upd",
            medicineId = "med_01",
            quantity = 2
        ) to SimPermission.POS_SELL,
        SimulationAction.RemoveFromCart(
            eventId = "act_cart_rm",
            medicineId = "med_01"
        ) to SimPermission.POS_SELL,
        SimulationAction.ClearCart(
            eventId = "act_cart_clr"
        ) to SimPermission.POS_SELL,
        SimulationAction.CompleteSale(
            eventId = "act_sale",
            paymentMode = SimPaymentMode.CASH
        ) to SimPermission.POS_SELL,
        SimulationAction.SetCartDiscount(
            eventId = "act_disc",
            discountPercent = 5
        ) to SimPermission.POS_DISCOUNT,
        SimulationAction.ProcessReturn(
            eventId = "act_ret",
            originalInvoiceId = "inv_2041",
            lines = listOf(ReturnLineRequest("med_08", 1)),
            reason = "اختبار مرتجع مبيعات"
        ) to SimPermission.SALES_RETURN,
        SimulationAction.CreatePrescription(
            eventId = "act_rx_create",
            patientAlias = "مريض اختبار",
            patientAgeLabel = "30",
            doctorName = "د. اختبار",
            clinicName = "عيادة",
            lines = listOf(PrescriptionLineRequest("med_01", 1, "قرص"))
        ) to SimPermission.PRESCRIPTION_CLINICAL,
        SimulationAction.StartPrescriptionReview(
            eventId = "act_rx_rev",
            prescriptionId = "rx_501"
        ) to SimPermission.PRESCRIPTION_CLINICAL,
        SimulationAction.ApprovePrescription(
            eventId = "act_rx_app",
            prescriptionId = "rx_502"
        ) to SimPermission.PRESCRIPTION_CLINICAL,
        SimulationAction.RejectPrescription(
            eventId = "act_rx_rej",
            prescriptionId = "rx_501",
            reason = "سبب اختبار"
        ) to SimPermission.PRESCRIPTION_CLINICAL,
        SimulationAction.LoadPrescriptionToCart(
            eventId = "act_rx_load",
            prescriptionId = "rx_503"
        ) to SimPermission.PRESCRIPTION_CLINICAL,
        SimulationAction.InvoicePurchaseOrder(
            eventId = "act_inv_po",
            purchaseOrderId = "po_104"
        ) to SimPermission.FINANCE_SUPPLIER_INVOICE,
        SimulationAction.RecordSupplierPayment(
            eventId = "act_sup_pay",
            supplierId = "sup_03",
            amountIqd = 10_000
        ) to SimPermission.FINANCE_SUPPLIER_PAYMENT,
        SimulationAction.CollectCustomerDebt(
            eventId = "act_ar_col",
            amountIqd = 1_000
        ) to SimPermission.FINANCE_CUSTOMER_COLLECTION,
        SimulationAction.RecordDemoExpense(
            eventId = "act_exp",
            category = SimExpenseCategory.SUPPLIES,
            title = "اختبار مصروف",
            amountIqd = 5_000
        ) to SimPermission.FINANCE_EXPENSE_RECORD,
        SimulationAction.OpenShift(
            eventId = "act_shift_open",
            labelAr = "وردية اختبار",
            pharmacistName = "د. اختبار",
            openingCashIqd = 50_000
        ) to SimPermission.SHIFT_OPEN,
        SimulationAction.CloseActiveShift(
            eventId = "act_shift_close",
            countedCashIqd = 260_000
        ) to SimPermission.SHIFT_CLOSE,
        SimulationAction.ReviewAlert(
            eventId = "act_alert_rev",
            alertId = "alt_1"
        ) to SimPermission.OPERATIONS_ALERTS_NOTES,
        SimulationAction.UnreviewAlert(
            eventId = "act_alert_unrev",
            alertId = "alt_1"
        ) to SimPermission.OPERATIONS_ALERTS_NOTES,
        SimulationAction.AddOfficeNote(
            eventId = "act_note",
            title = "مذكرة اختبار",
            body = "محتوى اختبار",
            categoryLabel = "عام"
        ) to SimPermission.OPERATIONS_ALERTS_NOTES,
        SimulationAction.AddCustomer(
            eventId = "act_add_cust",
            fullName = "عميل اختبار صلاحيات"
        ) to SimPermission.CUSTOMER_MANAGE,
        SimulationAction.RecordOperatingExpense(
            eventId = "act_op_exp",
            category = SimExpenseCategory.UTILITIES,
            title = "مصروف فعلي اختبار",
            amountIqd = 5_000,
            paymentMethod = SimExpensePaymentMethod.CASH
        ) to SimPermission.FINANCE_EXPENSE_RECORD,
        SimulationAction.RecordCashIn(
            eventId = "act_cash_in",
            amountIqd = 10_000,
            reason = "إيداع اختبار صلاحيات"
        ) to SimPermission.CASH_DRAWER_MOVEMENT,
        SimulationAction.RecordCashDrop(
            eventId = "act_cash_drop",
            amountIqd = 5_000,
            reason = "سحب اختبار صلاحيات"
        ) to SimPermission.CASH_DRAWER_MOVEMENT
    )

    @Test
    fun allFiveRoles_enforcedPositivelyAndNegatively_acrossAllGuardedActions() {
        val actions = sampleActions()
        // Verify we covered every single non-exempt action.
        assertEquals(36, actions.size)

        for (role in SimStaffRole.entries) {
            for ((action, expectedPerm) in actions) {
                val baseState = stateAs(role)
                val shouldAllow = expectedPerm.isAllowedFor(role)

                val decision = SimulationPermissionGuard.evaluate(baseState, action)
                val transition = SimulationReducer.reduce(baseState, action)

                if (shouldAllow) {
                    assertTrue(
                        "Expected $role to be ALLOWED for ${action::class.simpleName} ($expectedPerm)",
                        decision is PermissionDecision.Allowed
                    )
                    // Ensure authorized call did NOT fail with PERMISSION_DENIED (may fail business rule like no active shift/empty cart, which is expected).
                    if (transition.result is SimActionResult.Rejected) {
                        assertTrue(
                            "Authorized $role received PERMISSION_DENIED on ${action::class.simpleName}",
                            transition.result.code != SimErrorCode.PERMISSION_DENIED
                        )
                    }
                } else {
                    assertTrue(
                        "Expected $role to be DENIED for ${action::class.simpleName} ($expectedPerm)",
                        decision is PermissionDecision.Denied
                    )
                    assertTrue(
                        "Expected PERMISSION_DENIED rejection for $role on ${action::class.simpleName}",
                        transition.result is SimActionResult.Rejected &&
                            transition.result.code == SimErrorCode.PERMISSION_DENIED
                    )
                    assertTrue("Denied RBAC action must set auditOnlyOnReject=true", transition.auditOnlyOnReject)
                    assertNull("Denied action must emit zero success events", transition.event)

                    // Strictly verify ZERO business state mutation on denied attempt.
                    val newState = transition.newState
                    assertEquals(baseState.medicines, newState.medicines)
                    assertEquals(baseState.batches, newState.batches)
                    assertEquals(baseState.purchaseOrders, newState.purchaseOrders)
                    assertEquals(baseState.suppliers, newState.suppliers)
                    assertEquals(baseState.activeCart, newState.activeCart)
                    assertEquals(baseState.cartDiscountPercent, newState.cartDiscountPercent)
                    assertEquals(baseState.invoices, newState.invoices)
                    assertEquals(baseState.saleReturns, newState.saleReturns)
                    assertEquals(baseState.financialEntries, newState.financialEntries)
                    assertEquals(baseState.shifts, newState.shifts)
                    assertEquals(baseState.prescriptions, newState.prescriptions)
                    assertEquals(baseState.demoExpenses, newState.demoExpenses)
                    assertEquals(baseState.customers, newState.customers)
                    assertEquals(baseState.officeNotes, newState.officeNotes)
                    assertEquals(baseState.processedEventIds, newState.processedEventIds)
                    assertEquals(baseState.auditEntries.size + 1, newState.auditEntries.size)

                    val latestAudit = newState.auditEntries.first()
                    assertEquals(SimAuditOutcome.DENIED, latestAudit.outcome)
                    assertEquals(role.labelAr, latestAudit.actorRole)
                    assertEquals("الصلاحيات والأمن", latestAudit.categoryAr)
                    assertTrue(latestAudit.timestampLabel.matches(Regex("\\d{2}:\\d{2}:\\d{2}")))
                }
            }
        }
    }

    @Test
    fun denyByDefault_unknownUserId_unknownRole_andEmptyStaff_neverEscalateToOwner() {
        val base = SimulationSeedData.createInitialState()
        val sensitiveAction = SimulationAction.UpdateMedicine(
            eventId = "unauth_upd_price",
            medicineId = "med_01",
            tradeName = "باراسيتامول",
            genericName = "Paracetamol",
            strength = "500 mg",
            category = SimMedicineCategory.PAIN_RELIEF,
            salePriceIqd = 99_000,
            requiresPrescription = false,
            reorderLevelPacks = 5
        )

        val unknownUserState = base.copy(activeDemoUserId = "ghost_user_999")
        val unknownRes = SimulationReducer.reduce(unknownUserState, sensitiveAction)
        assertEquals(SimErrorCode.PERMISSION_DENIED, (unknownRes.result as SimActionResult.Rejected).code)
        assertEquals(3_000, unknownRes.newState.medicines.first { it.id == "med_01" }.salePriceIqd)
        assertEquals("غير مصنف", unknownRes.newState.auditEntries.first().actorRole)
        assertEquals(SimAuditOutcome.DENIED, unknownRes.newState.auditEntries.first().outcome)

        val unknownRoleMember = SimStaffMember(
            id = "st_custom",
            code = "EMP-99",
            fullName = "مستخدم غير مصنف",
            roleTitle = "متدرب خارجي",
            branchLabel = "المنصور",
            scheduledShiftLabel = "مؤقت",
            accessSummary = "لا يوجد",
            isOnRoster = false
        )
        val unknownRoleState = base.copy(
            staffMembers = base.staffMembers + unknownRoleMember,
            activeDemoUserId = "st_custom"
        )
        val customRes = SimulationReducer.reduce(unknownRoleState, sensitiveAction)
        assertEquals(SimErrorCode.PERMISSION_DENIED, (customRes.result as SimActionResult.Rejected).code)
        assertEquals(3_000, customRes.newState.medicines.first { it.id == "med_01" }.salePriceIqd)
        assertTrue(SimulationPermissionGuard.permissionsForRoleTitle("متدرب خارجي").none { it.second })

        val emptyStaffState = base.copy(staffMembers = emptyList(), activeDemoUserId = "st_01")
        val emptyRes = SimulationReducer.reduce(emptyStaffState, sensitiveAction)
        assertEquals(SimErrorCode.PERMISSION_DENIED, (emptyRes.result as SimActionResult.Rejected).code)
    }

    @Test
    fun switchDemoUser_changesEffectivePermissionsImmediately_andAuditsWrongPinWithoutLeakingPin() {
        val store = SimulationStore()

        // 1. Owner starts able to update price.
        val ownerUpdate = store.dispatch(
            SimulationAction.UpdateMedicine(
                eventId = "sw_upd_1",
                medicineId = "med_01",
                tradeName = "باراسيتامول إكسترا (تجريبي)",
                genericName = "Paracetamol",
                strength = "500 mg",
                category = SimMedicineCategory.PAIN_RELIEF,
                salePriceIqd = 3_250,
                requiresPrescription = false,
                reorderLevelPacks = 15
            )
        )
        assertTrue(ownerUpdate is SimActionResult.Accepted)

        // 2a. Blank PIN is rejected, identity unchanged, denied attempt logged, expected PIN never leaked.
        val blankPin = store.dispatch(SimulationAction.SwitchDemoUser("sw_blank_pin", "st_03", ""))
        assertTrue(blankPin is SimActionResult.Rejected)
        val blankReason = (blankPin as SimActionResult.Rejected).reasonAr
        assertFalse("Error message must never leak expected PIN", blankReason.contains("1234"))
        val blankAudit = store.state.value.auditEntries.first()
        assertEquals(SimAuditOutcome.DENIED, blankAudit.outcome)
        assertEquals("د. أحمد سالم (افتراضي)", blankAudit.actorName)
        assertEquals(SimStaffRole.OWNER.labelAr, blankAudit.actorRole)
        assertFalse("Audit log must never leak expected PIN", blankAudit.detailAr.contains("1234"))
        assertEquals("st_01", store.state.value.activeDemoUserId)

        // 2b. Whitespace-only PIN is rejected, identity unchanged, denied attempt logged.
        val spacePin = store.dispatch(SimulationAction.SwitchDemoUser("sw_space_pin", "st_03", "   "))
        assertTrue(spacePin is SimActionResult.Rejected)
        val spaceReason = (spacePin as SimActionResult.Rejected).reasonAr
        assertFalse("Error message must never leak expected PIN", spaceReason.contains("1234"))
        assertEquals(SimAuditOutcome.DENIED, store.state.value.auditEntries.first().outcome)
        assertEquals("st_01", store.state.value.activeDemoUserId)

        // 2c. Wrong PIN is rejected, logged as DENIED, and neither submitted nor expected PIN is leaked.
        val secretPin = "9876"
        val badPin = store.dispatch(SimulationAction.SwitchDemoUser("sw_bad_pin", "st_03", secretPin))
        assertTrue(badPin is SimActionResult.Rejected)
        val badReason = (badPin as SimActionResult.Rejected).reasonAr
        assertFalse("Error message must never leak submitted PIN", badReason.contains(secretPin))
        assertFalse("Error message must never leak expected PIN", badReason.contains("1234"))
        val badPinAudit = store.state.value.auditEntries.first()
        assertEquals(SimAuditOutcome.DENIED, badPinAudit.outcome)
        assertEquals("د. أحمد سالم (افتراضي)", badPinAudit.actorName)
        assertEquals(SimStaffRole.OWNER.labelAr, badPinAudit.actorRole)
        assertFalse("Audit log must never leak submitted PIN", badPinAudit.detailAr.contains(secretPin))
        assertFalse("Audit log must never leak submitted PIN", badPinAudit.titleAr.contains(secretPin))
        assertFalse("Audit log must never leak expected PIN", badPinAudit.detailAr.contains("1234"))
        assertEquals("st_01", store.state.value.activeDemoUserId)

        // 3. Switch to Sales Pharmacist (st_03) with valid PIN:
        //    audit entry must be attributed to PREVIOUS actor (Owner), while active session becomes target (Sales).
        assertTrue(store.dispatch(SimulationAction.SwitchDemoUser("sw_to_sales", "st_03", "1234")) is SimActionResult.Accepted)
        assertEquals("st_03", store.state.value.activeDemoUserId)
        val switchAudit = store.state.value.auditEntries.first()
        assertEquals(SimAuditOutcome.ALLOWED, switchAudit.outcome)
        assertEquals("تبديل المستخدم التجريبي", switchAudit.titleAr)
        assertEquals("د. أحمد سالم (افتراضي)", switchAudit.actorName)
        assertEquals(SimStaffRole.OWNER.labelAr, switchAudit.actorRole)

        // Subsequent operations execute under the NEW user's (Sales Pharmacist) permissions.
        assertTrue(store.dispatch(SimulationAction.AddToCart("sales_add", "med_01", 1)) is SimActionResult.Accepted)
        assertEquals(
            SimErrorCode.PERMISSION_DENIED,
            (store.dispatch(SimulationAction.SetCartDiscount("sales_disc", 10)) as SimActionResult.Rejected).code
        )
        assertEquals(
            SimErrorCode.PERMISSION_DENIED,
            (store.dispatch(SimulationAction.CloseActiveShift("sales_close", 260_000)) as SimActionResult.Rejected).code
        )
        assertEquals(
            SimErrorCode.PERMISSION_DENIED,
            (store.dispatch(SimulationAction.RecordSupplierPayment("sales_pay", "sup_03", 5_000)) as SimActionResult.Rejected).code
        )

        // 4. Switch to Storekeeper (st_04): can quarantine batch, CANNOT sell, CANNOT adjust stocktake.
        assertTrue(store.dispatch(SimulationAction.SwitchDemoUser("sw_to_store", "st_04", "1234")) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.QuarantineBatchQuantity("store_q", "bat_02", 1, "فحص جودة")) is SimActionResult.Accepted)
        assertEquals(
            SimErrorCode.PERMISSION_DENIED,
            (store.dispatch(SimulationAction.CompleteSale("store_sale", SimPaymentMode.CASH)) as SimActionResult.Rejected).code
        )
        assertEquals(
            SimErrorCode.PERMISSION_DENIED,
            (store.dispatch(SimulationAction.ApplyStocktakeAdjustment("store_stk", "bat_02", 20, "جرد")) as SimActionResult.Rejected).code
        )

        // 5. Switch to Accountant (st_05): can pay supplier and close shift, CANNOT quarantine or sell.
        assertTrue(store.dispatch(SimulationAction.SwitchDemoUser("sw_to_acc", "st_05", "1234")) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.RecordSupplierPayment("acc_pay", "sup_03", 10_000)) is SimActionResult.Accepted)
        assertEquals(
            SimErrorCode.PERMISSION_DENIED,
            (store.dispatch(SimulationAction.QuarantineBatchQuantity("acc_q", "bat_02", 1, "ممنوع")) as SimActionResult.Rejected).code
        )
        assertEquals(
            SimErrorCode.PERMISSION_DENIED,
            (store.dispatch(SimulationAction.AddToCart("acc_cart", "med_01", 1)) as SimActionResult.Rejected).code
        )
        val expectedCash = SimulationSelectors.shiftExpectedCashIqd(store.state.value, SimulationSeedData.INITIAL_SHIFT_ID)
        assertTrue(store.dispatch(SimulationAction.CloseActiveShift("acc_close", expectedCash)) is SimActionResult.Accepted)

        // 6. Verify SetCartDiscount is audited when accepted by Manager (st_02).
        assertTrue(store.dispatch(SimulationAction.SwitchDemoUser("sw_to_mgr", "st_02", "1234")) is SimActionResult.Accepted)
        assertTrue(store.dispatch(SimulationAction.SetCartDiscount("mgr_disc", 5)) is SimActionResult.Accepted)
        assertTrue(
            store.state.value.auditEntries.any {
                it.titleAr == "تعديل خصم نقطة البيع" &&
                    it.outcome == SimAuditOutcome.ALLOWED &&
                    it.actorRole == SimStaffRole.MANAGER.labelAr
            }
        )

        // 7. Verify ResetDemo records the previous actor (st_02 Manager).
        assertTrue(store.resetDemo("sw_reset") is SimActionResult.Accepted)
        val resetAudit = store.state.value.auditEntries.first()
        assertEquals("إعادة ضبط الجلسة التجريبية", resetAudit.titleAr)
        assertEquals(SimStaffRole.MANAGER.labelAr, resetAudit.actorRole)

        assertTrue(SimulationSelectors.verifyInvariants(store.state.value).isEmpty())
    }

    @Test
    fun uiReferenceMatrix_staysStrictlySyncedWithEnginePermissionGuard() {
        val engineRows = SimulationPermissionGuard.matrixRows()
        val uiRows = AdminReferenceData.permissionMatrix
        assertEquals(engineRows.size, uiRows.size)
        engineRows.zip(uiRows).forEach { (eng, ui) ->
            assertEquals(eng.labelAr, ui.moduleLabel)
            assertEquals(eng.owner, ui.owner)
            assertEquals(eng.manager, ui.manager)
            assertEquals(eng.salesPharmacist, ui.pharmacist)
            assertEquals(eng.storekeeper, ui.storekeeper)
            assertEquals(eng.accountant, ui.accountant)
        }
        assertNotNull(SimulationPermissionGuard.resolveRole("مالك الصيدلية"))
        assertNull(SimulationPermissionGuard.resolveRole("مدير غير معروف"))
    }
}
