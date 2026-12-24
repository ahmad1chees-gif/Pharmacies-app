# تصميم التنقل السياقي بين الأقسام التشغيلية — Phase G3-F2.0

**نوع المرحلة:** تدقيق وتصميم معماري للقراءة فقط (`READ-ONLY AUDIT`)  
**التاريخ:** 2026-12-24  
**النطاق:** ربط الأقسام التشغيلية الأربعة (`POS`, `Inventory`, `Medicines`, `Purchasing`) عبر تنقل سياقي خفيف وآمن، مع معالجة `G3E-003` (`HIGH`) و`G3E-012` (`MEDIUM`).  
**القيود المطبقة:** لم يُعدَّل أي ملف برمجي أو اختبار أو Room/Schema أو Gradle؛ لم تُضف أي مكتبة خارجية أو أصول؛ لم تبدأ `G3-F2.1` أو `G3-G` أو `G4`.

---

## 1. ملخص الوضع الحالي بالأدلة

تعتمد المنظومة بالفعل على نواة تنقل سياقي خفيفة داخل طبقة الواجهة فقط:
- **عقد الطلب:** `WorkspaceNavRequest` في `app/src/main/java/com/example/ui/navigation/WorkspaceNavTarget.kt:7-13` بالحقول (`requestId`, `module`, `entityId`, `entityType`, `tabHint`).
- **المنسّق المركزي:** `WorkspaceShell` في `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt:162-230` يملك `moduleBackStack` (بحد أقصى 12)، `navRequestSeq`، `pendingNavRequest`، و`saveableStateHolder` (`WorkspaceShell.kt:167, 289`).

### الفجوات الفعلية المثبتة

| # | الفجوة | الدليل (`file:line`) | الأثر |
|---|---|---|---|
| 1 | `entityType` نصوص خام غير محمية نوعياً (`"med"`, `"bat"`, `"po"`, `"sup"`, `"inv"`)، وحقل `tabHint` غير مستخدم في أي شاشة | `WorkspaceNavTarget.kt:11-12` | قابلية أخطاء إملائية وغياب عقد واضح للكيانات الجديدة مثل `grn` و`ret` |
| 2 | لا يوجد `sourceModule` في `WorkspaceNavRequest` | `WorkspaceNavTarget.kt:7-13` | لا يمكن إظهار سياق مصدر الانتقال أو زر عودة سياقي مباشر |
| 3 | `pendingNavRequest` محفوظ بـ `remember` وليس `rememberSaveable` | `WorkspaceShell.kt:165` | احتمال ضياع طلب التنقل غير المستهلك عند إعادة إنشاء الواجهة |
| 4 | **`G3E-012`:** انتقال `Medicines → Inventory` يمرر `medId` لكن `InventoryWorkspaceScreen` يحوله إلى بحث نصي بـ `tradeName` | `InventoryWorkspaceScreen.kt:141-145` | احتمال ظهور دفعات صنف آخر يشترك بالاسم، ويمحو بحث المستخدم النصي `query` |
| 5 | `Purchasing` يملك زر `"فتح المخزون"` مجرداً بلا معرف دفعة أو `GRN`، ولا يعرض قائمة `GRN` المرتبطة بـ `PO`، كما أن `GrnDocumentCard` يعرض `batchNumber` كنص غير قابل للنقر، ولا يعالج `entityType == "grn"` | `PurchasingWorkspaceScreen.kt:90, 107-120`، `PurchasingDetailPanels.kt:323-332, 352-377`، `PurchasingVisualComponents.kt:457-538` | انقطاع المسار 1 (`PO → GRN → Batch`) |
| 6 | جدول المرتجعات في `POS` غير قابل للنقر ولا يعرض `quarantineBatchId` المرتبط بكل سطر مرتجع | `PosInvoicesReturnsSection.kt:217-257` | انقطاع المسار 2 (`Return → Quarantined Batch`) |
| 7 | `POS` لا يحتوي أي رابط خروج إلى `Medicines` أو `Inventory`، ولا يعالج `entityType == "med"`، وسطور الفاتورة لا تعرض روابط `batchPicks` | `PosWorkspaceScreen.kt:125-131, 282-383`، `PosCartCheckoutPanel.kt:291-408`، `PosInvoicesReturnsSection.kt:348-358` | انقطاع المسارين 3 و4 من جهة `POS` |
| 8 | `Inventory` لا يحتوي أي رابط خروج إلى `Medicines` أو `POS` داخل `BatchDetailPanel` أو `StockMovementsSection` | `InventoryWorkspaceScreen.kt:474-479, 509-610`، `InventoryFefoAndMovements.kt:302-307` | انقطاع المسارين 4 و5 من جهة `Inventory` |
| 9 | **`Medicines → POS` ينفذ عملية تجارية تلقائياً!** زر `"للبيع"` يستدعي `SimulationAction.AddToCart(..., 1)` فوراً قبل الانتقال، ويُعطَّل عند نفاد الرصيد | `WorkspaceShell.kt:303-310`، `MedicineDetailAndEditor.kt:180-191` | يخالف مبدأ منع التنفيذ التجاري التلقائي عند الانتقال السياقي |
| 10 | عند فقدان الكيان المستهدف (`firstOrNull == null`)، `Medicines` يستهلك الطلب بصمت دون إشعار؛ و`Purchasing` يتجاهل `entityId` عند `entityType == "sup"` | `MedicinesWorkspaceScreen.kt:132-136`، `PurchasingWorkspaceScreen.kt:114-116` | غياب تغذية راجعة واضحة للكيانات غير الموجودة |

### ما هو سليم ويجب إبقاؤه دون تغيير
- تسلسل `BackHandler` داخل الوحدات ثم `moduleBackStack` ثم `ADMIN` (`WorkspaceShell.kt:219-230`، ومثبت في `PhaseV42RemediationRobolectricTest.kt:296-337`).
- حفظ حالة كل وحدة تلقائياً عبر `saveableStateHolder` (`WorkspaceShell.kt:167, 289`) — يحافظ على نصوص البحث والتبويب والتصفية (مثبت في `PhaseV42RemediationRobolectricTest.kt:231-262`).
- `SimulationStore` مصدر حقيقة وحيد (`Single Source of Truth`) للسلة والمخزون والفواتير والمرتجعات وأوامر الشراء و`GRN`.

---

## 2. خريطة المسارات الستة المطلوبة

| # | المسار | المصدر → الوجهة | المعرف الممرَّر فقط | السياق المحفوظ | العودة | الكيان غير الموجود / غير المؤهل | منع التنفيذ التلقائي |
|---|---|---|---|---|---|---|---|
| 1 | `PO → GRN → Received Batch` | (أ) `PoDetailPanel` ← تبويب `GRN` داخل `Purchasing`<br>(ب) `GrnDocumentCard` ← `Inventory` (`BatchDetailPanel`) | (أ) `grn.id` (`SimGoodsReceipt.id`)<br>(ب) `line.batchId` (`SimBatch.id`) | (أ) `selectedPoId`, `statusFilter`, `sourcePoId` مؤقتاً داخل `Purchasing`<br>(ب) تبويب `GRN` ومعرف `grn.id` عبر `saveableStateHolder` | (أ) `BackHandler` يعود من `GRN` إلى `ORDERS` مع بقاء `PO` محدداً<br>(ب) إغلاق الدفعة ثم `Back` يعود إلى `Purchasing/GRN` + شارة عودة سياقية اختيارية | إن لم توجد `GRN` للطلب (`DRAFT`/`ORDERED`/`CANCELLED`): إظهار رسالة توضيحية وعدم عرض رابط معطّل. إن غاب `batchId`: شريط تحذير في `Inventory` والبقاء بجدول الدفعات. الدفعة المستلمة المنتهية (`EXPIRED`) تفتح لأن `statusFilter` يُصفَّر إلى `ALL` | لا يُنفَّذ استلام (`ReceiveGoods`) أو فوترة (`InvoicePurchaseOrder`) أو إفراج جودة أبداً |
| 2 | `Customer Return → Quarantined Batch` | صف/بطاقة مرتجع في `PosInvoicesReturnsSection` ← `Inventory` (`BatchDetailPanel`) | `returnLine.quarantineBatchId` (`SimBatch.id`) | `PosTab.INVOICES`, `statusFilterKey`, `activeCart`, ومرفقات البحث في `POS` | إغلاق تفاصيل الدفعة ثم `Back` يعود إلى `POS/INVOICES` (أو عبر زر العودة السياقية) | إن غاب `quarantineBatchId` من `state.batches`: شريط تحذير وعدم انهيار. إن تغيرت حالة الدفعة لاحقاً (مثلاً أُفرج عنها وأصبحت `AVAILABLE`): تُعرض حالتها الحية الحالية من `SimulationStore` | لا يُنفَّذ إفراج (`ReleaseBatchFromQuarantine`) أو تلف أو عزل عند الفتح |
| 3 | `POS ↔ Medicines` | **POS → Medicines:** زر أيقونة معلومات بصف الكتالوج أو سطر السلة ← `MedicineDetailPanel`<br>**Medicines → POS:** زر `"عرض في نقطة البيع"` ← `POS` (`PosTab.SELL`) | `medicineId` (`SimMedicine.id`) | في `POS`: `query`, `categoryKey`, `activeCart`, خصم السلة، حقول الدفع المجزأ/الآجل.<br>في `Medicines`: `query`, `categoryKey`, `rxFilterKey`, `sortKey` | `Back` يغلق لوحة التفاصيل ثم يعود للقسم السابق عبر `moduleBackStack` | إذا كان الرصيد المتاح للبيع `0`: يفتح الصنف في `POS` مع إظهار شارة نفاد وتعطيل زر الإضافة فقط.<br>إذا أُخفي الدواء في جدول `Medicines` بفعل فلتر قديم: تبقى لوحة التفاصيل ظاهرة لأنها تُقرأ من `state.medicines` مع تلميح "مخفي بسبب التصفية الحالية" | **حرج:** `POS → Medicines` و`Medicines → POS` لا يستدعيان `AddToCart` إطلاقاً. الإضافة السريعة القائمة (`onQuickAddToPos`) تُفصل وتُسمّى صراحةً كإجراء ("إضافة سريعة للسلة") |
| 4 | `POS ↔ Inventory` | **POS → Inventory:** (أ) من الكتالوج/السلة ← تصفية دفعات `Inventory` بـ `medicineId`<br>(ب) من `batchPicks` في تفاصيل الفاتورة ← فتح `batchId` المحدد<br>**Inventory → POS:** زر `"عرض في نقطة البيع"` في `BatchDetailPanel` ← `POS` (`PosTab.SELL`) | (أ) `medicineId`<br>(ب) `pick.batchId`<br>(ج) `batch.medicineId` | حفظ سلة ومرشحات `POS`؛ وعدم مسح `query` في `Inventory` (يستخدم `filterMedicineId` مستقل) | نفس سياسة `BackHandler` + شارة عودة سياقية | إن لم توجد دفعات للصنف: تعرض `Inventory` حالة فارغة نظيفة مع بقاء شريحة الفلتر القابلة للمسح. إن كانت الدفعة معزولة/منتهية: يفتح الصنف في `POS` مع ملاحظة أن البيع يتبع `FEFO` فقط | لا إضافة للسلة تلقائياً، ولا تجاوز لقواعد `FEFO` (لا اختيار يدوي لدفعة للبيع) |
| 5 | `Inventory → Medicine Details` | `BatchDetailPanel` (وعند الرغبة صف `StockMovementsSection`) ← `MedicineDetailPanel` | `batch.medicineId` (`SimMedicine.id`) | `selectedBatchId`, `query`, `statusFilter`, `sortKey`, `filterMedicineId` في `Inventory` | `Back` يغلق تفاصيل الدواء ويعود إلى `Inventory` بنفس الدفعة المحددة | إن غاب الدواء من `state.medicines`: شريط تحذير في `Medicines` وإبقاء المستخدم بالكتالوج دون انهيار | قراءة وعرض فقط؛ لا تعديل على بيانات الدواء أو الدفعات |
| 6 | `Medicine Details → POS` | زر `"عرض في نقطة البيع"` في `MedicineDetailPanel` ← `POS` (`PosTab.SELL`) | `activeMed.id` (`SimMedicine.id`) | حفظ `activeCart` والخصم والوصفة المرتبطة وحقول الدفع في `POS`، وعدم فقدان اختيار/بحث `Medicines` | `Back` يعود إلى `MedicineDetailPanel` بنفس الدواء | **يعمل حتى عند `sellable == 0`** ليتمكن الصيدلي من التحقق من الصنف داخل `POS` مع ظهور زر الإضافة معطّلاً وشارة نفاد واضحة | لا يستدعي `AddToCart` تلقائياً؛ الإجراء التجاري لا يقع إلا بنقر صريح من الصيدلي داخل `POS` أو عبر زر الإضافة السريعة المنفصل |

---

## 3. الروابط البيانية الحقيقية في المحرك (مرجع التحقق)

```text
SimPurchaseOrder.id
   ▲── SimGoodsReceipt.purchaseOrderId              (SimulationModels.kt:165, 1:N)
          └── lines[].batchId ──▶ SimBatch.id       (SimulationModels.kt:150, SimulationReducer.kt:293,313)
                                  └── sourceGrnId   (grn_* أو ret_* — SimulationReducer.kt:293, SimulationTradeHandlers.kt:366)

SimSaleInvoice.id
   ├── lines[].medicineId ──▶ SimMedicine.id        (SimulationModels.kt:201)
   ├── lines[].batchPicks[].batchId ──▶ SimBatch.id (SimulationModels.kt:194)
   ▲── SimSaleReturn.originalInvoiceId              (SimulationModels.kt:252)
          └── lines[].quarantineBatchId ──▶ SimBatch.id (SimulationModels.kt:246, SimulationTradeHandlers.kt:383)

SimCartLine.medicineId ──▶ SimMedicine.id           (SimulationModels.kt:173)
SimBatch.medicineId    ──▶ SimMedicine.id           (SimulationModels.kt:68)
```

---

## 4. عقود التنقل المقترحة (طبقة UI فقط — أقل تغيير)

### 4.1 الخيار المعتمد: تطوير `WorkspaceNavRequest` ليكون مُنمّطاً نوعياً (`Typed`) مع `sourceModule`
لا نضيف `androidx.navigation.compose` ولا أي مكتبة خارجية؛ نبقي المعمارية الحالية خفيفة ومستقرة:

```kotlin
// app/src/main/java/com/example/ui/navigation/WorkspaceNavTarget.kt
package com.example.ui.navigation

enum class WorkspaceEntityType(val wireKey: String) {
    MEDICINE("med"),
    BATCH("bat"),
    PURCHASE_ORDER("po"),
    SUPPLIER("sup"),
    GOODS_RECEIPT("grn"),
    INVOICE("inv"),
    SALE_RETURN("ret");

    companion object {
        fun fromWireKey(key: String?): WorkspaceEntityType? =
            entries.firstOrNull { it.wireKey == key }
    }
}

/**
 * عقد تنقل سياقي خفيف في طبقة الواجهة فقط:
 * يمرر المعرفات والمصدر دون نسخ بيانات الكيانات أو تنفيذ أي عملية تجارية.
 */
data class WorkspaceNavRequest(
    val requestId: Long,
    val module: WorkspaceModule,
    val entityId: String? = null,
    val entityType: WorkspaceEntityType? = null,
    val tabHint: String? = null,
    val sourceModule: WorkspaceModule? = null
)
```

### 4.2 قواعد حفظ واستهلاك الطلب
1. **حفظ `pendingNavRequest` عبر `listSaver` (`rememberSaveable`)** في `WorkspaceShell.kt` لمنع ضياع الطلب قبل استهلاكه عند تدوير الشاشة.
2. **استهلاك الطلب مرة واحدة فقط** داخل `LaunchedEffect(navRequest?.requestId)` مع استدعاء `onConsumeNavRequest(navRequest.requestId)` في كل الحالات (نجاح أو فشل/كيان غير موجود) لمنع إعادة التشغيل أو الدوران غير المقصود.
3. **منع الحلقات اللانهائية:** الإبقاء على شرط `if (target.id != selectedModuleId)` عند الدفع إلى `moduleBackStack` (`WorkspaceShell.kt:189`).
4. **معرفات فقط:** لا يُمرَّر أبداً كائن `SimMedicine` أو `SimBatch` أو `SimGoodsReceipt` أو `SimSaleReturn`؛ كل شاشة وجهة تقرأ الحالة الحية من `SimulationState`.

### 4.3 لماذا رُفض الانتقال إلى `Navigation Compose`؟
- يكلف إعادة هيكلة واسعة لـ `WorkspaceShell` والوحدات الـ 10 و`saveableStateHolder` و32 حزمة اختبار قائمة.
- لا يضيف قيمة فعلية هنا طالما أن لدينا `WorkspaceModule` و`BackHandler` مختبرين بالفعل.

---

## 5. سياسة حفظ السياق واستعادته والعودة

| الجانب | السياسة المعتمدة |
|---|---|
| **البحث الحر (`query`)** | **لا يُمحى عند التنقل السياقي** في `Inventory` أو `POS`. تُستخدم شريحة تصفية/تركيز مستقلة وقابلة للإزالة: `filterMedicineId` في `Inventory` (يحل `G3E-012`) و`focusedMedicineId` في `POS`. |
| **التصفية حسب الحالة (`statusFilter`)** | عند فتح معرف كيان محدد (`batchId` / `poId` / `invoiceId` / `grnId`) يُصفَّر `statusFilter` إلى `ALL` فقط لكي لا يختفي الكيان المعزول أو المنتهي أو الملغى. |
| **تحديد العنصر (`selected*Id`)** | محفوظ عبر `rememberSaveable` داخل `saveableStateHolder` لكل وحدة؛ عند العودة من الوجهة يجد الصيدلي نفس العنصر والتبويب مفتوحين. |
| **الكمية والسلة ومسودات الدفع** | محفوظة بالكامل في `SimulationStore` (`activeCart`, `cartDiscountPercent`, `linkedPrescriptionId`) + `rememberSaveable` (`paymentModeName`, `split*Text`, `creditCustomerName`, `qtyMap` للمرتجعات). |
| **تسلسل زر الرجوع (`BackHandler`)** | **دون أي تغيير:** نافذة/حوار ← لوحة تفاصيل ← تبويب ثانوي ← `moduleBackStack` ← `ADMIN`. هذا يحفظ توافق اختبار `PhaseV42RemediationRobolectricTest.kt:296`. |
| **شارة العودة السياقية (خفيفة)** | عند وجود `sourceModule != null`، تعرض الشاشة الوجهة شريطاً صغيراً قابلاً للإزالة مثل: `"تم الانتقال من: المشتريات • عودة"` بنقر واحد يعيد المستخدم مباشرة للمصدر (مراعاة `48.dp` كهدف لمس). |
| **RTL / Light & Dark / `AUTO`/`REDUCED`** | استخدام `Icons.AutoMirrored.*`، ألوان `PharmaTheme.extendedColors` فقط، احترام `PharmaTheme.reducedMotion` في ظهور/اختفاء شرائح التركيز، وإضافة `testTag` بصيغة `snake_case` لكل رابط جديد. |

---

## 6. الملفات المتوقع تعديلها في `G3-F2.1`

### ضروري ومباشر (`Must-Have` — بدون أي تعديل للمحرك أو Room أو Gradle)
1. `app/src/main/java/com/example/ui/navigation/WorkspaceNavTarget.kt` — إضافة `WorkspaceEntityType` و`sourceModule`.
2. `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt` — تحديث `navigateWithEntity` وحفظ `pendingNavRequest` بـ `listSaver` وتوصيل callbacks بين `POS` و`Medicines` و`Inventory` و`Purchasing`.
3. `app/src/main/java/com/example/ui/shell/WorkspaceOverlays.kt` — تمرير `WorkspaceEntityType` المُنَمّط من `GlobalSearchSheet`.
4. `app/src/main/java/com/example/ui/modules/inventory/InventoryWorkspaceScreen.kt` — استبدال فلتر `tradeName` (`G3E-012`) بـ `filterMedicineId` دقيق مع شريحة إزالة + شريط تحذير للكيان غير الموجود + أزرار `"تفاصيل الدواء"` و`"عرض في نقطة البيع"` في `BatchDetailPanel`.
5. `app/src/main/java/com/example/ui/modules/medicines/MedicinesWorkspaceScreen.kt` و`MedicineDetailAndEditor.kt` — إضافة رابط `"عرض في نقطة البيع"` غير المُغيّر للحالة (`onOpenPosForMedicine`)، تمييز زر الإضافة السريعة (`onQuickAddToPos`) كإجراء صريح، ومعالجة الكيان غير الموجود بشريط تحذير.
6. `app/src/main/java/com/example/ui/modules/pos/PosWorkspaceScreen.kt` و`PosCartCheckoutPanel.kt` و`PosInvoicesReturnsSection.kt` — استقبال `WorkspaceEntityType.MEDICINE` بتركيز غير مُغيّر للسلة (`focusedMedicineId`)، إضافة روابط `POS → Medicines` (الكتالوج والسلة)، `POS → Inventory` (الكتالوج/السلة بـ `medicineId`، `batchPicks` في الفاتورة بـ `batchId`، وشاشة/بطاقة تفاصيل المرتجع بـ `quarantineBatchId`).
7. `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt` و`PurchasingDetailPanels.kt` و`PurchasingVisualComponents.kt` — إضافة قسم `GRN` المرتبطة داخل `PoDetailPanel`، استقبال `WorkspaceEntityType.GOODS_RECEIPT` في تبويب `GRN` مع تحديد البطاقة المستهدفة، وإضافة شريحة/رابط `batchId` قابلة للنقر في `GrnDocumentCard`.

### مؤجّل خارج النطاق الأدنى (`Deferred — ليس ضرورياً الآن`)
- معالجة اختيار المورد تلقائياً عند `entityType == SUPPLIER` (`PurchasingWorkspaceScreen.kt:114-116`).
- روابط عكسية من `BatchDetailPanel.sourceGrnId` (`grn_*` ← `Purchasing/GRN`، `ret_*` ← `POS/Returns`).
- فهرسة `GRN` و`SaleReturn` داخل `GlobalSearchSheet`.
- تنظيف تحذير المترجم غير المؤثر `onPayInvoice?.invoke()` في `PurchasingDetailPanels.kt:311`.
- ربط `StockMovementsSection` بـ `Medicines` (يمكن الاكتفاء بـ `BatchDetailPanel` أولاً وتأجيل الجدول إن زاد الازدحام البصري).

### ملفات محمية لا تُلمَس إطلاقاً
- كل ملفات `app/src/main/java/com/example/simulation/` (المحرك، Reducers، Selectors، Calculators، SeedData).
- كل ملفات `Room` و`Schema` و`Migrations` و`AndroidManifest.xml` و`build.gradle.kts` و`libs.versions.toml`.

---

## 7. المخاطر والتخفيف

| الخطر | الاحتمال | التخفيف المعتمد |
|---|---|---|
| **تصادم أسماء الأدوية في `Inventory` (`G3E-012`)** | مؤكد حالياً | التصفية الصارمة بـ `batch.medicineId == filterMedicineId` بدلاً من `tradeName`. |
| **تنفيذ تجاري غير مقصود (`AddToCart`) عند فتح `POS` من `Medicines`** | مؤكد حالياً | فصل `"عرض في نقطة البيع"` (تنقل فقط) عن `"إضافة سريعة للسلة"` (إجراء صريح). |
| **ازدحام صفوف الكتالوج في شاشات الهاتف الضيقة (`360–412dp`)** | متوسط | استخدام `IconButton` مدمج `48.dp` لأيقونة التفاصيل/المخزون دون تغيير شكل الصف أو تقليص هدف اللمس؛ ونقل الروابط المتعددة إلى لوحات التفاصيل حيث المساحة أوفر. |
| **إخفاء الكيان الهدف بسبب فلتر قديم** | متوسط | تصفير `statusFilter` إلى `ALL` عند طلب `batchId`/`poId`/`invId`/`grnId`؛ وإظهار تلميح "مخفي بسبب التصفية الحالية" عند عدم ظهور الصف في القائمة. |
| **تشتيت `BackHandler` أو حلقات ارتداد (`ping-pong`)** | منخفض | إبقاء ترتيب `BackHandler` الحالي دون تغيير، ومنع دفع نفس الوحدة مرتين في `moduleBackStack`، واستهلاك `requestId` مرة واحدة فقط. |
| **كسر الاختبارات القائمة (152 اختباراً)** | منخفض | إبقاء معاملات `callbacks` الجديدة بقيم افتراضية (`= {}`) وإبقاء `testTag` القديمة (`med_add_to_pos_button`, `pos_add_*`, إلخ) دون تغيير. |

---

## 8. خطة التنفيذ المختصرة (عند الاعتماد)

1. **خطوة 1 (`Contract + Shell`):** ترقية `WorkspaceNavTarget.kt` (`WorkspaceEntityType` + `sourceModule`)، حفظ `pendingNavRequest` بـ `listSaver` في `WorkspaceShell.kt`، وتحديث `WorkspaceOverlays.kt`.
2. **خطوة 2 (`Inventory + Medicines` + إصلاح `G3E-012`):** إضافة `filterMedicineId` في `Inventory`، روابط الخروج من `BatchDetailPanel` إلى `Medicines`/`POS`، وفصل `"عرض في نقطة البيع"` عن `onQuickAddToPos` في `Medicines`.
3. **خطوة 3 (`Purchasing + POS`):** إضافة روابط `PO → GRN → Batch` في `Purchasing`، وروابط `Return → Quarantined Batch` و`POS → Medicines/Inventory` واستقبال `MEDICINE` (`focusedMedicineId`) في `POS`.
4. **خطوة 4 (`Focused Verification`):** إضافة ملف اختبار Robolectric مركز واحد، ثم تشغيل `:app:testDebugUnitTest` و`:app:lintDebug` و`:app:assembleDebug` وتوثيق النتائج.

---

## 9. خطة اختبارات القبول المركزة (`Lean Testing`)

### اختبارات قائمة يُعاد استخدامها دون تكرار
- `PhaseV42RemediationRobolectricTest.kt` (حفظ البحث والسلة عند التبديل، البحث الشامل يفتح الدواء/الدفعة، ترتيب `BackHandler`).
- `PhaseR3ModulesIntegrationRobolectricTest.kt` (دورة `PO → GRN → Inventory → POS SPLIT → Return`).
- `PhaseG3APosRobolectricTest.kt` / `PhaseG3BInventoryRobolectricTest.kt` / `PhaseG3CMedicinesRobolectricTest.kt` / `PhaseG3DPurchasingRobolectricTest.kt`.

### ملف اختبار جديد واحد فقط: `PhaseG3F2ContextualNavigationRobolectricTest.kt` (6–7 اختبارات مركزة)
1. **`po_to_grn_to_received_batch_preserves_state_without_mutation`:** فتح `PO` مستلم ← النقر على `GRN` مرتبطة ← النقر على الدفعة المستلمة ← التحقق من فتح `BatchDetailPanel` للـ `batchId` المطابق وبقاء المخزون و`PO` دون تغيير.
2. **`customer_return_to_quarantined_batch_resets_status_filter`:** ضبط فلتر `Inventory` على `AVAILABLE` مسبقاً، ثم تنفيذ/فتح مرتجع في `POS` والنقر على `"عرض الدفعة المعزولة"` ← التحقق من فتح `quarantineBatchId` المطابق دون أي إفراج تلقائي.
3. **`medicine_to_pos_navigation_does_not_mutate_cart_including_zero_stock`:** النقر على `"عرض في نقطة البيع"` لصنف رصيده `0` وصنف متوفر ← التحقق من تركيز الصنف في `POS` وبقاء `activeCart` دون أي تغيير (`0` عناصر مضافة).
4. **`inventory_medicine_filter_uses_exact_medicine_id_fixing_g3e012`:** حالتان بدواءين متشابهين بالاسم التجاري؛ الانتقال من `Medicines` أو `POS` إلى `Inventory` ← تظهر دفعات `medicineId` المطابق فقط، مع بقاء `query` الحر وسلة `POS` محفوظين.
5. **`inventory_batch_to_medicine_details_and_back`:** النقر على `"تفاصيل الدواء"` في `BatchDetailPanel` ← فتح `MedicineDetailPanel` للمعرف المطابق، ثم الرجوع يعود إلى `Inventory`.
6. **`missing_entity_nav_request_shows_warning_and_consumes_once`:** إرسال `WorkspaceNavRequest` بمعرف غير موجود ← لا انهيار، استهلاك الطلب مرة واحدة، ظهور تنبيه مناسب، وبقاء `verifyInvariants` فارغاً.
7. **`contextual_journey_smoke_compact_rtl` (اختبار تكامل تمثيلي واحد):** مسار `Purchasing → GRN → Batch → Medicine → POS` على مقاس هاتف `412x915` `ar-rIQ-ldrtl` للتحقق من وضوح الروابط وأهداف اللمس وعدم كسر ثوابت المحرك.

---

## 10. التوصية الهندسية الواحدة

**التوصية:** اعتماد تطوير `WorkspaceNavRequest` القائم (`WorkspaceEntityType` + `sourceModule` + `listSaver` في `WorkspaceShell`) لتنفيذ **المسارات الستة الضرورية وإصلاح `G3E-012` وفصل تنقل `Medicines → POS` غير المُغيّر للسلة عن زر الإضافة السريعة** ضمن مرحلة `G3-F2.1` واحدة محدودة النطاق، مع **تأجيل** الروابط العكسية الاختيارية (`sourceGrnId`، تحديد `SUPPLIER` من البحث، وفهرسة `GRN`/`Return` في البحث الشامل) وتجنب أي هجرة نحو `Navigation Compose` أو تعديل للمحرك أو `Room`.

*الخطوة التالية تتطلب موافقة المالك الصريحة قبل بدء `Phase G3-F2.1`.*
