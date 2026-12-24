# تصميم تخصيص مدفوعات الموردين — Phase G3-F1.1

**نوع المرحلة:** تحقيق وتصميم معماري للقراءة فقط (`READ-ONLY ARCHITECTURAL INVESTIGATION`)  
**التاريخ:** 2026-12-24  
**المشكلة المستهدفة:** `G3E-001` (`BLOCKED` في `Phase G3-F1`)  
**القيود المطبقة:** لم يتم تعديل أي ملف برمجي أو اختبار أو Room/Schema؛ لم تُضف أي مكتبة؛ لم تبدأ `G3-F2` أو أي مرحلة تنفيذية؛ لا يُفترض أن معرف أمر الشراء (`po.id`) يعادل معرف الفاتورة (`invoiceEntry.id`).

---

## 1. الوضع الحالي المثبت بالأدلة

| السؤال | الإجابة الفعلية | الدليل المباشر |
|---|---|---|
| 1. العلاقة الفعلية بين `PO` و`GRN` و`Invoice` و`Payment` | • `PO → GRN`: `1 : N` عبر `SimGoodsReceipt.purchaseOrderId`.<br>• `PO → Invoice`: **`1 : 0..1`** (لا يوجد كيان `SimSupplierInvoice` مستقل؛ الفاتورة صف `SimFinancialEntry` بنوع `SUPPLIER_INVOICE`، معرفها المستقل `id` مثل `"fin_4"` و`referenceId = po.id`).<br>• `Invoice → Payment`: **لا توجد علاقة حالياً** (`SUPPLIER_PAYMENT_CASH` يكتب `referenceId = supplier.id` فقط). | `SimulationModels.kt:162-170, 277-287`<br>`SimulationReducer.kt:381-390`<br>`SimulationSeedData.kt:292`<br>`SimulationTradeHandlers.kt:451-460` |
| 2. هل يمكن أن ينتج أمر شراء واحد أكثر من فاتورة؟ | **عبر Reducer: لا حالياً**؛ `handleInvoicePo` يشترط `po.status == RECEIVED` ويحوله فوراً إلى `INVOICED`. **بنيوياً (invariants/tests): نعم ممكن**؛ إذ لا يتحقق `verifyInvariants` من فرادة `SUPPLIER_INVOICE` لنفس `po.id`. لذا **يجب عدم افتراض `po.id == invoiceEntry.id`**. | `SimulationReducer.kt:370-395`<br>`SimulationSelectors.kt:302-349` |
| 3. هل يستطيع الدفع الحالي تغطية أكثر من فاتورة؟ | **ضمنياً فقط على مستوى رصيد المورد العام** (طرح مجموع المدفوعات من مجموع الفواتير)، وليس عبر ربط أو توزيع صريح على فواتير محددة. | `SimulationSelectors.kt:129-137`<br>`SimulationAction.kt:125-130` |
| 4. هل توجد آلية تخصيص جزئي للدفعات؟ | **لا.** يتيح `SupplierPaymentDialog` (`25%` / `50%` / `كامل`) و`FinanceSupplierPayDialog` إدخال مبلغ جزئي ضد **إجمالي ذمة المورد** فقط دون تحديد أي فاتورة. | `PurchasingSheets.kt:640`<br>`FinanceSheetsAndSections.kt:236` |
| 5. كيف تُحسب مستحقات المورد حالياً؟ | `sum(SUPPLIER_INVOICE where supplierId) - sum(SUPPLIER_PAYMENT_CASH where supplierId)` مقيداً بـ `>= 0`. نفس المعادلة في `Analytics` (`SimulationR5Selectors`). | `SimulationSelectors.kt:129-140`<br>`SimulationR5Selectors.kt:569-584` |
| 6. أثر تغيير `referenceId` على التقارير والأنشطة والسجل المالي | • `SimulationR4Selectors.filterFinancialEntries` يبحث داخل `entry.referenceId`، ولا يبحث في `supplierId`.<br>• `SimulationR5Selectors.buildActivityLog` يعرض `reference = fe.referenceId` خاماً.<br>• `FinancialEntryPreviewSheet` يعرض `"مرجع العملية: ${entry.referenceId}"`.<br>• `SupplierLedgerEntryRow` يعرض `entry.note.ifBlank { entry.referenceId }`.<br>• حسابات الأرصدة وتقارير الفترات والوردية (`supplierOutstandingIqd`, `buildPeriodReport`, `shiftReport`) **لا تعتمد** على `referenceId`. | `SimulationR4Selectors.kt:111, 119-188`<br>`SimulationR5Selectors.kt:496`<br>`FinanceSheetsAndSections.kt:311`<br>`PurchasingVisualComponents.kt:551` |
| 7. كيف نتعامل مع البيانات التجريبية التاريخية التي بلا معرف فاتورة؟ | حالة `SimulationStore` **بالذاكرة فقط** (بلا Room/DataStore للبيانات التجارية). بيانات البداية `SimulationSeedData` تحوي فاتورة واحدة (`fin_4`) و**0 مدفوعات**. لكن `4` اختبارات محرك قائمة تستدعي `RecordSupplierPayment` دون معرف فاتورة (`PhaseR3EngineExtensionUnitTest:123`, `PhaseR4EngineUnitTest:158`, `PhaseR5EngineUnitTest:231`, `SimulationEngineUnitTest:291`). الحل يجب أن يُبقي الحقل اختيارياً (`null`) ويُصنّف الدفعات القديمة صراحةً كـ **"غير مخصصة على فاتورة"** بدلاً من نسبتها لفاتورة بالظن. | `SimulationStore.kt:19-21`<br>`SimulationSeedData.kt:288-293` |
| 8. أقل تصميم يحقق دقة سداد كل فاتورة دون محرك محاسبي إنتاجي؟ | **الخيار A:** إضافة حقل اختياري صريح `linkedInvoiceEntryId: String? = null` (يشير دائماً إلى `SimFinancialEntry.id` لفاتورة المورد، **وليس** `po.id`) في `RecordSupplierPayment` و`SimFinancialEntry`، مع إبقاء `referenceId` دون تغيير جذري. | القسم 4 و5 أدناه |

### السبب المباشر لظهور `G3E-001`
في `PurchasingWorkspaceScreen.kt:479-483`:
```kotlin
val supplierHasPayment = remember(state.financialEntries, activePo.supplierId) {
    state.financialEntries.any {
        it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH && it.supplierId == activePo.supplierId
    }
}
```
هذا الفحص يخلط بين **وجود دفعة للمورد** و**سداد الفاتورة المرتبطة بأمر الشراء الحالي**، ويمرر `Boolean` واحد إلى `PoStageStepper` (`PurchasingVisualComponents.kt:277`) مما يُظهر المرحلة الرابعة ("سداد") كمكتملة لجميع الأوامر المفوترة لنفس المورد حتى بعد دفعة جزئية قديمة أو دفعة تخص فاتورة أخرى.

---

## 2. مخطط العلاقات الحالي

```text
SimSupplier (id = "sup_03")
   ▲
   │ 1 : N  (supplierId)
SimPurchaseOrder (id = "po_099", status = INVOICED)
   │
   ├── 1 : N (purchaseOrderId) ──▶ SimGoodsReceipt (id = "grn_*")
   │                                  └── lines[].batchId ──▶ SimBatch
   │
   └── 1 : 0..1 (referenceId = po.id) ──▶ SimFinancialEntry (
                                              id = "fin_4",          <-- معرف الفاتورة الفعلي
                                              type = SUPPLIER_INVOICE,
                                              supplierId = "sup_03",
                                              referenceId = "po_099" <-- معرف PO
                                          )

SimFinancialEntry (
    id = "fin_x",
    type = SUPPLIER_PAYMENT_CASH,
    supplierId = "sup_03",
    referenceId = "sup_03"  <-- ❌ رابط على مستوى المورد فقط، لا رابط بـ "fin_4"
)
```

---

## 3. حالات الاستخدام التي يجب دعمها
1. فاتورة مورد مفوترة **غير مدفوعة** (`paidIqd == 0`, `status = UNPAID`).
2. فاتورة مورد **مدفوعة جزئياً** (`0 < paidIqd < invoiceAmountIqd`, `status = PARTIALLY_PAID`) مع عرض المتبقي بدقة.
3. فاتورة مورد **مدفوعة بالكامل** (`paidIqd == invoiceAmountIqd`, `status = PAID`).
4. **فاتورتان لنفس المورد:** سداد الأولى كلياً أو جزئياً لا يغيّر حالة الثانية مطلقاً.
5. **منع السداد الزائد على فاتورة:** رفض أي دفعة مخصصة تتجاوز المتبقي من الفاتورة المحددة **أو** تتجاوز إجمالي ذمة المورد (`NEGATIVE_RESULT_PREVENTED`).
6. **توافق خلفي مع الدفعات غير المخصصة (`linkedInvoiceEntryId == null`):** تستمر في خصم رصيد المورد الكلي (كما في اختبارات R3/R4/R5 القائمة) وتُعرض صراحةً كدفعة "على الحساب العام للمورد" دون تغيير حالة أي فاتورة مفردة.
7. **إتاحة السداد من كلٍ من `Purchasing` و`Finance`** بنفس العقد ودون ازدواجية منطق.

---

## 4. مقارنة الخيارات الهندسية

| معيار التقييم | الخيار A: ربط مباشر اختياري بفاتورة واحدة (`linkedInvoiceEntryId: String? = null`) | الخيار B: نموذج تخصيصات متعدد الفواتير (`allocations: List<...>`) | الخيار C: إبقاء مستوى المورد فقط (تعديل نصوص الواجهة أو FIFO في UI) |
|---|---|---|---|
| **صحة العلاقات** | **ممتازة** (كل دفعة مخصصة مرتبطة بـ `invoiceEntry.id` حقيقي؛ غير المخصصة تبقى صريحة بـ `null`). | **ممتازة** (يدعم تقسيم دفعة واحدة على عدة فواتير). | **ضعيفة / غير مكتملة** (FIFO يختلق قاعدة غير معتمدة؛ إعادة التسمية لا تحل فصل فاتورتين). |
| **تعقيد التنفيذ** | **منخفض** (حقل nullable واحد + دالة selector نقية واحدة + تحديث شاشة السداد و`PoStageStepper`). | **مرتفع** (نموذج بيانات جديد + منطق تقسيم وتقريب + تحقق مجموع التخصيصات + UI جدول تخصيصات). | **منخفض جداً** (لكن لا يحل المطلوب). |
| **التأثير على الشاشات الحالية** | **محدود ومنضبط**: إضافة اختيار فاتورة اختياري في حوار السداد، وتمرير حالة الفاتورة الحقيقية إلى `PoStageStepper` وتفاصيل `PO`. | **كبير**: إعادة بناء `SupplierPaymentDialog` و`FinanceSupplierPayDialog` وعرض تفاصيل التخصيص في `Finance`. | محدود. |
| **توافقه مع المحاكاة الترويجية** | **مثالي** (بسيط وواضح وسهل الفهم للصيدلي بدون تعقيد نظام محاسبي إنتاجي). | **مبالغ فيه** (لدينا 3 موردين وفاتورة واحدة في `SeedData`). | **مضلل** إذا بقي `PoStageStepper` يخلط بين الفواتير. |
| **الاختبارات المطلوبة** | مباشرة وحتمية (5-7 اختبارات محرك + 3-4 اختبارات UI). | كثيرة (حالات تقسيم/تخطي/خطأ مجموع/ترتيب/UI متعدد الصفوف). | لا يمكن كتابة اختبار فصل الفاتورتين. |
| **مخاطر التوافق مع البيانات والاختبارات الحالية** | **منخفضة جداً**: القيمة الافتراضية `null` تُبقي كل الاختبارات الـ 144 القائمة عاملة بلا كسر، و`referenceId` يبقى متوافقاً مع البحث وسجل الأنشطة. | **متوسطة**: تغيير بنية `RecordSupplierPayment` وحجم منطق `verifyInvariants`. | منخفضة فنياً لكنها تُبقي الخلل التجاري قائماً. |

---

## 5. التصميم الموصى به (الخيار A — Minimal Direct Invoice Link)

### 5.1 التعديل المقترح على نماذج البيانات والعقد (عند اعتماد التنفيذ لاحقاً)
1. **`SimulationModels.kt`** — إضافة enum نقي للعرض والحساب + حقل nullable واحد على `SimFinancialEntry`:
   ```kotlin
   enum class SimSupplierInvoicePaymentStatus(val labelAr: String) {
       UNPAID("غير مدفوعة"),
       PARTIALLY_PAID("مدفوعة جزئياً"),
       PAID("مدفوعة بالكامل")
   }

   data class SimFinancialEntry(
       val id: String,
       val eventId: String,
       val type: SimFinancialEntryType,
       val amountIqd: Int,
       val referenceId: String,
       val supplierId: String? = null,
       val shiftId: String? = null,
       val isLiveToday: Boolean = true,
       val note: String = "",
       val linkedInvoiceEntryId: String? = null // null للدفعات غير المخصصة/التاريخية
   )
   ```
   *(إبقاء `referenceId` على `supplier.id` للدفعات غير المخصصة، ويمكن إبقاؤه `supplier.id` أو `linkedInvoiceEntryId` — **التوصية:** إبقاؤه `linkedInvoiceEntryId ?: supplier.id` مع بحث `SimulationR4Selectors` في `supplierId` أيضاً، أو إبقاء `referenceId = supplier.id` لتقليل أثر التوافق مع سجل الأنشطة والبحث.)*
2. **`SimulationAction.kt`** — توسيع `RecordSupplierPayment` بحقل اختياري متوافق خلفياً:
   ```kotlin
   data class RecordSupplierPayment(
       override val eventId: String,
       val supplierId: String,
       val amountIqd: Int,
       val note: String = "",
       val targetInvoiceEntryId: String? = null
   ) : SimulationAction
   ```
3. **التحقق الذري في `SimulationTradeHandlers.recordSupplierPayment`:**
   - إذا كان `targetInvoiceEntryId != null`:
     - التحقق من وجود `SimFinancialEntry` بنفس `id` ونوع `SUPPLIER_INVOICE` ونفس `supplierId` (وإلا رفض بـ `ENTITY_NOT_FOUND`).
     - حساب المتبقي على تلك الفاتورة (`invoiceSummary.remainingIqd`).
     - التحقق من أن `amountIqd <= invoiceSummary.remainingIqd` **و** `amountIqd <= supplierOutstandingIqd` (وإلا رفض بـ `NEGATIVE_RESULT_PREVENTED` مع رسالة عربية دقيقة).
     - حفظ `linkedInvoiceEntryId = invoice.id`.
   - إذا كان `targetInvoiceEntryId == null`:
     - نفس السلوك الحالي تماماً (`linkedInvoiceEntryId = null`)، مع التحقق من `amountIqd <= supplierOutstandingIqd`.
4. **Selectors نقية في `SimulationSelectors.kt`:**
   - `supplierInvoicePaymentSummary(state: SimulationState, invoiceEntryId: String): SimSupplierInvoicePaymentSummary?`
     تحسب `invoiceAmountIqd`, `paidAmountIqd`, `remainingIqd`, `status` من قيود `SUPPLIER_PAYMENT_CASH` حيث `linkedInvoiceEntryId == invoiceEntryId` فقط.
   - `unallocatedSupplierPaymentsIqd(state: SimulationState, supplierId: String): Int`
     تجمع `SUPPLIER_PAYMENT_CASH` لنفس المورد حيث `linkedInvoiceEntryId == null` (لتُعرض بشفافية في بطاقة المورد).
   - `verifyInvariants(state)`:
     تتحقق من أن كل `linkedInvoiceEntryId` يشير إلى قيد `SUPPLIER_INVOICE` موجود ولنفس المورد، وأن مجموع الدفعات المخصصة لا يتجاوز قيمة الفاتورة.

### 5.2 مخطط العلاقات المقترح

```text
SimSupplier (id = "sup_03")
   ▲
   │ 1 : N  (supplierId)
SimPurchaseOrder (id = "po_099", status = INVOICED)
   │
   └── 1 : N (referenceId = po.id) ──▶ SimFinancialEntry (
                                          id = "fin_4",
                                          type = SUPPLIER_INVOICE,
                                          supplierId = "sup_03",
                                          referenceId = "po_099"
                                       )
                                          ▲
                                          │ 0..N (linkedInvoiceEntryId = "fin_4")
                                          │
                                       SimFinancialEntry (
                                          id = "fin_10",
                                          type = SUPPLIER_PAYMENT_CASH,
                                          supplierId = "sup_03",
                                          referenceId = "sup_03",  // ثابت للتوافق
                                          linkedInvoiceEntryId = "fin_4"
                                       )

[Legacy / Account-Level Payment]
SimFinancialEntry (
   id = "fin_old",
   type = SUPPLIER_PAYMENT_CASH,
   supplierId = "sup_03",
   referenceId = "sup_03",
   linkedInvoiceEntryId = null  ──▶ "سداد غير مخصص على الحساب العام للمورد"
)
```

---

## 6. قائمة الملفات التي ستتغير لاحقاً (بعد اعتماد التصميم فقط)
1. `app/src/main/java/com/example/simulation/model/SimulationModels.kt` — إضافة `SimSupplierInvoicePaymentStatus` و`linkedInvoiceEntryId: String? = null`.
2. `app/src/main/java/com/example/simulation/action/SimulationAction.kt` — إضافة `targetInvoiceEntryId: String? = null` لـ `RecordSupplierPayment`.
3. `app/src/main/java/com/example/simulation/engine/SimulationTradeHandlers.kt` — التحقق من الفاتورة وعدم تجاوز متبقيها وحفظ `linkedInvoiceEntryId`.
4. `app/src/main/java/com/example/simulation/engine/SimulationSelectors.kt` — إضافة `supplierInvoicePaymentSummary` + `unallocatedSupplierPaymentsIqd` + invariant التحقق.
5. `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt` — استبدال `supplierHasPayment` (boolean) بتمرير `SimSupplierInvoicePaymentSummary?` للـ `linkedInvoice`.
6. `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt` — تمرير ملخص سداد الفاتورة لـ `PoDetailPanel` وإتاحة اختيار الفاتورة عند الدفع + عرض السداد غير المخصص في بطاقة المورد.
7. `app/src/main/java/com/example/ui/modules/purchasing/PurchasingVisualComponents.kt` — ترقية `PoStageStepper` لتمييز: **غير مدفوعة** / **مدفوعة جزئياً** / **مدفوعة بالكامل** (وإزالة الاعتماد على `supplierHasPayment: Boolean`)، وتحديث `SupplierLedgerEntryRow` لإظهار شارة الربط/عدم التخصيص.
8. `app/src/main/java/com/example/ui/modules/purchasing/PurchasingSheets.kt` — إضافة قائمة اختيار الفاتورة المستهدفة (مع خيار الحساب العام الاختياري) في `SupplierPaymentDialog`.
9. `app/src/main/java/com/example/ui/modules/finance/FinanceWorkspaceScreen.kt` و`FinanceSheetsAndSections.kt` — تمرير الفواتير المفتوحة لـ `FinanceSupplierPayDialog` وعرض `linkedInvoiceEntryId` في `FinancialEntryPreviewSheet`.
10. اختبارات جديدة: `PhaseG3F1SupplierPaymentUnitTest.kt` و`PhaseG3F1SupplierPaymentRobolectricTest.kt`.

*(ملاحظة: لا يتطلب التصميم أي تغيير في `Room` أو `Schema` أو `Migrations` أو `AndroidManifest.xml` أو `build.gradle.kts` أو `SimulationSeedData.kt`.)*

---

## 7. خطة الاختبارات عند التنفيذ
### اختبارات المحرك (Unit)
1. فاتورة غير مدفوعة ← `UNPAID`، `paid = 0`، `remaining = amount`.
2. فاتورة مدفوعة جزئياً ← `PARTIALLY_PAID`، `paid < amount`، `remaining = amount - paid`.
3. دفعتان جزئيتان تكملان قيمة الفاتورة ← `PAID`، `remaining = 0`.
4. **فاتورتان لنفس المورد:** سداد الأولى كلياً أو جزئياً لا يغيّر حالة الثانية إطلاقاً (`remaining` للثانية يبقى كاملاً).
5. رفض دفعة مخصصة تتجاوز المتبقي من الفاتورة المحددة (حتى لو كان إجمالي رصيد المورد أكبر من الدفعة).
6. رفض `targetInvoiceEntryId` غير موجود أو يعود لمورد آخر أو لقيد ليس من نوع `SUPPLIER_INVOICE`.
7. دفعة قديمة/عامة (`targetInvoiceEntryId = null`) تخفض `supplierOutstandingIqd` وتظهر ضمن `unallocatedSupplierPaymentsIqd` دون تغيير حالة الفواتير المفردة.
8. `SimulationSelectors.verifyInvariants(state)` يعيد قائمة فارغة في جميع السيناريوهات.

### اختبارات الواجهة (Robolectric)
1. `PoStageStepper` يعرض بوضوح الحالات الثلاث (`غير مدفوعة` / `مدفوعة جزئياً` / `مدفوعة بالكامل`) بالربط مع الفاتورة الصحيحة.
2. اختيار فاتورة في `SupplierPaymentDialog` ودفعها لا يغير مؤشر أمر الشراء الآخر لنفس المورد.
3. ظهور تنبيه شفاف في بطاقة المورد عند وجود دفعات غير مخصصة (`linkedInvoiceEntryId == null`).

---

## 8. المخاطر والقرارات التي تتطلب اعتماد المالك
1. **اعتماد تعديل ملفات المحرك المحمية:** يتطلب الخيار A تعديل 4 ملفات محمية (`SimulationModels.kt`, `SimulationAction.kt`, `SimulationTradeHandlers.kt`, `SimulationSelectors.kt`) مع تحديث بصمات `SHA-256` المعتمدة بعد الإغلاق.
2. **قرار `referenceId` للدفعات المخصصة:** نوصي بـ **إبقاء `referenceId = supplier.id`** للدفعات المخصصة وغير المخصصة وإضافة `linkedInvoiceEntryId` مستقل لتفادي أي أثر جانبي على `buildActivityLog` والبحث، مع توضيح `linkedInvoiceEntryId` في معاينة القيد وسجل المورد.
3. **قرار الحد الأقصى للدفعات المخصصة:** عند وجود دفعات غير مخصصة سابقة للمورد (`unallocated > 0`) بحيث يصبح `supplierOutstandingIqd < invoice.remainingIqd`، نوصي بتقييد الدفعة المخصصة بـ `min(invoice.remainingIqd, supplierOutstandingIqd)` للحفاظ على عدم سالبية ذمة المورد الكلية.
4. **قرار الفواتير المتعددة لنفس PO مستقبلاً:** رغم أن `handleInvoicePo` يتيح فاتورة واحدة لكل `PO` اليوم، فإن استخدام `linkedInvoiceEntryId` (`fin_x`) بدلاً من `po.id` يضمن جاهزية التصميم تلقائياً لو تغيرت القاعدة مستقبلاً.

---

## التوصية الهندسية الواحدة النهائية
**اعتماد الخيار A (`linkedInvoiceEntryId: String? = null` مع إبقاء `referenceId = supplier.id` وإضافة `supplierInvoicePaymentSummary` + `unallocatedSupplierPaymentsIqd`)** لتنفيذه كمرحلة محكمة (`Phase G3-F1.2`) بعد موافقة المالك الصريحة على تعديل ملفات المحرك الأربعة المحددة أعلاه.
