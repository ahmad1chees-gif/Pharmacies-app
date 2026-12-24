# سجل المشكلات الموحد — Phase G3-E Cross-Module Issue Register

جميع المشكلات مرتّبة حسب الأولوية (`CRITICAL` ← `HIGH` ← `MEDIUM` ← `LOW`) مع التمييز الصريح بين **`CONFIRMED`** (مثبتة بدليل مباشر في الكود/التقرير) و**`POTENTIAL`** (مخاطرة محتملة لم تُثبت في التشغيل الفعلي بعد).

---

## ملخص العدّ
| الأولوية | مؤكد (`CONFIRMED`) | محتمل (`POTENTIAL`) | الإجمالي |
|---|---:|---:|---:|
| `CRITICAL` | 0 | 0 | 0 |
| `HIGH` | 4 | 0 | 4 |
| `MEDIUM` | 7 | 1 | 8 |
| `LOW` | 3 | 1 | 4 |
| **الإجمالي** | **14** | **2** | **16** |

---

## 1. أولوية عالية (`HIGH`)

### `G3E-001` — مؤشر مرحلة "سداد" مضلل لجميع أوامر المورد
- **القسم المتأثر:** `Purchasing`
- **الحالة:** `CONFIRMED`
- **الأولوية:** `HIGH`
- **الدليل:** `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt:479-483` و`PurchasingVisualComponents.kt:277`.
  ```kotlin
  val supplierHasPayment = remember(state.financialEntries, activePo.supplierId) {
      state.financialEntries.any {
          it.type == SimFinancialEntryType.SUPPLIER_PAYMENT_CASH && it.supplierId == activePo.supplierId
      }
  }
  ```
- **الوصف:** يتم فحص ما إذا كان المورد قد تلقى **أي دفعة نقدية في تاريخه** دون ربطها بالأمر أو الفاتورة الحالية أو التحقق من تصفية الرصيد المستحق.
- **الأثر على الصيدلي:** عند سداد مبلغ جزئي قديم أو فاتورة سابقة لنفس المورد، تظهر **كل** أوامر الشراء المفوترة لنفس المورد كأنها وصلت للمرحلة النهائية ("سداد")، مما يضلّل المستخدم حول الالتزامات المالية المفتوحة.
- **الإصلاح المقترح:** تعديل العرض إلى حالة أدق (مثلاً `مسدد كلياً` فقط عندما `supplierOutstandingIqd(state, supplierId) == 0`، أو `يوجد سداد جزئي على حساب المورد` مع عرض المتبقي الفعلي للمورد) دون تغيير المحرك.

### `G3E-002` — انحراف حساب الدفعة التالية `FEFO` في تفاصيل الدواء عن المحرك
- **القسم المتأثر:** `Medicines` (مقارنةً بـ `Inventory` و`POS`)
- **الحالة:** `CONFIRMED`
- **الأولوية:** `HIGH`
- **الدليل:**
  - `app/src/main/java/com/example/ui/modules/medicines/MedicineDetailAndEditor.kt:94-98`:
    `it.availableQty > 0 && (it.status == SimBatchStatus.AVAILABLE || it.status == SimBatchStatus.NEAR_EXPIRY)`
  - `app/src/main/java/com/example/simulation/model/SimulationModels.kt:81-84`:
    `isDispenseEligible` يشترط أيضاً `daysToExpiry > 0`.
  - `app/src/main/java/com/example/simulation/calc/SimulationCalculators.kt:32-35`:
    `selectFefoEligibleBatches` يرتب بـ `daysToExpiry` ثم `batchNumber` ثم `id` ويعتمد `isDispenseEligible`.
- **الوصف:** شاشة الأدوية تعيد تنفيذ شرط `FEFO` يدوياً وتُغفل شرط `daysToExpiry > 0` والترتيب الحتمي الثانوي (`batchNumber`, `id`).
- **الأثر على الصيدلي:** لو وُجدت دفعة بحالة لم تُحدَّث بعد و`daysToExpiry <= 0`، فستضع عليها شاشة الأدوية شارة **"أولوية FEFO"** بينما يمنع `POS` و`Inventory` صرفها فعلياً.
- **الإصلاح المقترح:** استبدال المنطق المحلي باستدعاء `SimulationCalculators.selectFefoEligibleBatches(state.batches, medicine.id).firstOrNull()?.id`.

### `G3E-003` — انقطاع الروابط العميقة ثنائية الاتجاه بين الأقسام الأربعة
- **الأقسام المتأثرة:** `Purchasing` ↔ `Inventory` ↔ `Medicines` ↔ `POS`
- **الحالة:** `CONFIRMED`
- **الأولوية:** `HIGH`
- **الأدلة:**
  - `PurchasingDetailPanels.kt:228` و`WorkspaceShell.kt:336`: زر `"فتح المخزون"` يستدعي `navigateTo(WorkspaceModule.INVENTORY)` بلا `WorkspaceNavRequest` لرقم الدفعة (`SimGoodsReceiptLine.batchId` موجود في `SimulationModels.kt:150`).
  - `PosInvoicesReturnsSection.kt:235-255`: جدول المرتجعات يعرض الصفوف بلا نقر وبلا انتقال للدفعة المعزولة `QUARANTINED` في `Inventory`.
  - `PosWorkspaceScreen.kt:278-384`: صفوف الكتالوج في `POS` لا توفر إجراءً ثانوياً لفتح تفاصيل الدواء أو دفعاته.
  - `InventoryWorkspaceScreen.kt:509-610`: `BatchDetailPanel` لا يوفر زر انتقال مباشر إلى `Medicines` أو `POS`.
- **الأثر على الصيدلي:** يضطر المستخدم للانتقال اليدوي وإعادة البحث بالاسم أو رقم الدفعة لتتبع استلام `GRN` أو التحقق من دفعة مرتجع معزولة أو معاينة بديل دواء أثناء البيع.
- **الإصلاح المقترح:** تمرير `WorkspaceNavRequest` بالمعرف الحقيقي (`bat`/`med`) عبر `WorkspaceShell` وإضافة إجراءات ثانوية خفيفة في `BatchDetailPanel` و`GrnDocumentCard` وجدول المرتجعات.

### `G3E-004` — فجوات تغطية اختبارات المقاسات والسمات والتكامل بين الأقسام
- **الأقسام المتأثرة:** جميع الأقسام الأربعة (`Test Suite`)
- **الحالة:** `CONFIRMED`
- **الأولوية:** `HIGH`
- **الأدلة:** فحص جميع ملفات الاختبار في `app/src/test/java/com/example/ui/*.kt`:
  - `1440dp`: **0 اختبارات** في كافة الملفات (`1440=False` للكل).
  - `darkTheme = true`: مختبر فقط على **`768dp`** في `PhaseG3A/B/C/D`؛ لا يوجد اختبار داكن عند `360dp` أو `1024dp` للأقسام الأربعة.
  - `PhaseR3ModulesIntegrationRobolectricTest.kt` (السيناريو المتكامل `PO → GRN → Inventory → POS SPLIT → Return`): يغطي `412dp`/`1024dp` في `light` + `AUTO` فقط.
  - لا يوجد أي اختبار على جهاز فعلي أو محاكي (`adb`/emulator غير متوفر).
- **الأثر على الصيدلي:** احتمالية حدوث التفاف نصوص أو ازدحام أعمدة غير مرصود على الشاشات العريضة (`1440dp`) أو ضعف تباين في الوضع الداكن على الهواتف الصغيرة (`360dp`).
- **الإصلاح المقترح:** إضافة اختبار `1440dp` واختبارات داكن/`REDUCED` عند `360dp` و`1024dp`، واختبار تنقل UI مترابط فعلي عبر `WorkspaceShell`، وجولة فحص يدوي على `Galaxy A7 (2018) / API 29`.

---

## 2. أولوية متوسطة (`MEDIUM`)

### `G3E-005` — تسريب أسماء `enum` إنجليزية خام داخل رسالة حالة فراغ عربية
- **القسم المتأثر:** `Purchasing`
- **الحالة:** `CONFIRMED`
- **الأولوية:** `MEDIUM`
- **الدليل:** `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt:266`:
  `message = "افتح طلب شراء بحالة ORDERED أو PARTIALLY_RECEIVED واضغط استلام بضاعة."`
- **الأثر على الصيدلي:** مربك وغير احترافي لمستخدم صيدلية ناطق بالعربية.
- **الإصلاح المقترح:** استبدالها بـ `"افتح طلب شراء بحالة (مُرسل) أو (استلام جزئي) ثم اضغط استلام بضاعة."`.

### `G3E-006` — استخدام جزء مقصوص من المعرف الداخلي كرقم فاتورة مورد
- **القسم المتأثر:** `Purchasing`
- **الحالة:** `CONFIRMED`
- **الأولوية:** `MEDIUM`
- **الدليل:** `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt:152`:
  `documentNumber = linkedInvoice.id.takeLast(8).uppercase()`
- **الأثر على الصيدلي:** يظهر للمستخدم معرف قاعدة/حالة مثل `FIN_12` بدلاً من رقم مستند تجاري متسق مثل `INV-SUP-${po.poNumber}`.
- **الإصلاح المقترح:** تنسيق رقم العرض التجريبي اعتماداً على `po.poNumber` دون تعديل معرفات المحرك.

### `G3E-007` — فقدان كميات المرتجع المختارة عند تدوير الشاشة أو إعادة الإنشاء
- **القسم المتأثر:** `POS`
- **الحالة:** `CONFIRMED`
- **الأولوية:** `MEDIUM`
- **الدليل:** `app/src/main/java/com/example/ui/modules/pos/PosInvoicesReturnsSection.kt:298-302`:
  `val qtyMap = remember(invoice.id) { mutableStateMapOf<String, Int>().apply { ... } }` (بينما `reason` يستخدم `rememberSaveable` في `:303`).
- **الأثر على الصيدلي:** إذا دار الجهاز أو استُعيدت الحالة أثناء تجهيز مرتجع متعدد الأصناف، تُصفَّر الكميات المختارة بينما يبقى السبب.
- **الإصلاح المقترح:** استبدالها بـ `rememberSaveable(invoice.id, stateSaver = ...)` على غرار `DraftReceiveLinesSaver` في `PurchasingSheets.kt:384`.

### `G3E-008` — غياب `BackHandler` عند فتح تفاصيل المورد على الهواتف الصغيرة
- **القسم المتأثر:** `Purchasing` (`SuppliersSection`)
- **الحالة:** `CONFIRMED`
- **الأولوية:** `MEDIUM`
- **الدليل:** `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt:285-340` — لا يوجد `BackHandler` مرتبط بـ `selectedSupId != null` (بخلاف `PoSection` في `PurchasingWorkspaceScreen.kt:345` و`InventoryWorkspaceScreen.kt:302` و`MedicinesWorkspaceScreen.kt:140`).
- **الأثر على الصيدلي:** الضغط على زر الرجوع يخرجه من تبويب الموردين إلى `ORDERS` أو خارج قسم المشتريات بدلاً من إغلاق بطاقة المورد.
- **الإصلاح المقترح:** إضافة `BackHandler(enabled = selectedSupId != null && payingSupplierId == null) { selectedSupId = null }`.

### `G3E-009` — ازدواجية مكون `IconStatusPill` وتفاوت أسلوب الشارات بين الأقسام
- **الأقسام المتأثرة:** جميع الأقسام الأربعة + `ui/components`
- **الحالة:** `CONFIRMED`
- **الأولوية:** `MEDIUM`
- **الأدلة:**
  - `MedicinesVisualComponents.kt:81` (`MedicineIconStatusPill`) و`PurchasingVisualComponents.kt:81` (`PurchasingIconStatusPill`) نسخ متطابقة تقريباً (~45 سطراً لكل منهما).
  - `PharmaDataTable.kt:63` (`BusinessStatusChip`) لا يقبل `icon: ImageVector? = null`.
  - `POS` (`PosWorkspaceScreen.kt:315-322`, `PosInvoicesReturnsSection.kt:189,210`) و`Inventory` (`InventoryVisualComponents.kt:199-209` `BatchExpiryBadge`) ما زالا يعتمدان لون + نص بدون أيقونة.
- **الأثر على الصيدلي:** تفاوت بصري بين `G3-A/B` و`G3-C/D` وتراجع إمكانية الوصول لضعاف تمييز الألوان في `POS`/`Inventory`.
- **الإصلاح المقترح:** إضافة معامل اختياري `icon: ImageVector? = null` إلى `BusinessStatusChip` المشترك، وحذف النسختين المكررتين تدريجياً، وإضافة أيقونات دلالية لشارات `POS` و`Inventory`.

### `G3E-010` — تضخم ملفات الواجهة فوق حد 500 سطر
- **الأقسام المتأثرة:** جميع الأقسام الأربعة
- **الحالة:** `CONFIRMED`
- **الأولوية:** `MEDIUM`
- **الأدلة:** `11` من `14` ملفاً تتجاوز `500` سطر:
  - `PosCartCheckoutPanel.kt` (**812**)، `InventoryWorkspaceScreen.kt` (**706**)، `PurchasingSheets.kt` (**698**)، `PosWorkspaceScreen.kt` (**626**)، `PurchasingDetailPanels.kt` (**601**)، `MedicinesWorkspaceScreen.kt` (**597**)، `MedicinesVisualComponents.kt` (**597**)، `PurchasingVisualComponents.kt` (**565**)، `MedicineDetailAndEditor.kt` (**561**)، `PurchasingWorkspaceScreen.kt` (**537**)، `PosVisualComponents.kt` (**516**).
- **الأثر على الفريق:** صعوبة المراجعة وارتفاع كلفة التعديل واحتمال تكرار الأنماط عند توسعة `Phase G4`.
- **الإصلاح المقترح:** تفكيك الملفات الكبرى حسب المسؤولية (مثلاً فصل `PosCartLinesList` / `PosPaymentModeSection` / `ReceiveGrnSheet` / `SupplierPaymentSheet`).

### `G3E-011` — عدم اتساق انتقالات التبويبات وترويسات الصفحات وعرض الكمية
- **الأقسام المتأثرة:** `POS` — `Inventory` — `Medicines` — `Purchasing`
- **الحالة:** `CONFIRMED`
- **الأولوية:** `MEDIUM`
- **الأدلة:**
  - انتقال التبويبات: `PurchasingWorkspaceScreen.kt:260` يستخدم `AnimatedContent`، بينما `PosWorkspaceScreen.kt:235` و`InventoryWorkspaceScreen.kt:234` يستخدمان `when (selectedTab)` مباشر.
  - الترويسة (`PharmaPageHeader`): `POS` يعرض شارة تحذيرية `"تجريبي • بدون دفع حقيقي"`، و`Inventory` يعرض `"${size} دفعة"`، بينما `Medicines` و`Purchasing` يعرضان زر إجراء رئيسي دون شارة.
  - وحدة الكمية: جدول `POS` العريض (`:315`) يعرض الرقم فقط بدون `"علبة"`، والصف المدمج (`:365`) نص ملون عادي `"متاح للبيع: X"`، مقارنةً بـ `Medicines` الذي يعرض شارة أيقونية `"X علبة"`.
- **الأثر على الصيدلي:** إحساس بأن الشاشات الأربعة طُوّرت في أوقات مختلفة رغم وحدة الألوان والخطوط.
- **الإصلاح المقترح:** توحيد نمط الانتقال بين التبويبات بـ `AnimatedContent` (مع احترام `reducedMotion`)، وتوحيد مكان شارة الحالة التجريبية، وإضافة لاحقة `"علبة"` / شارة متسقة في `POS`.

### `G3E-012` — اعتماد رابط `Medicines → Inventory` على مطابقة نصية لاسم الدواء
- **الأقسام المتأثرة:** `Medicines` → `Inventory`
- **الحالة:** `POTENTIAL`
- **الأولوية:** `MEDIUM`
- **الدليل:** `InventoryWorkspaceScreen.kt:141-145` يحوّل `navRequest.entityId` (الذي هو `medId`) إلى `pendingQuery = medName` ثم يمرره لحقل البحث النصي.
- **الأثر على الصيدلي:** في حال وجود دوائين متشابهين في البادئة أو الاسم التجاري قد تظهر دفعات غير مطلوبة عند الانتقال من بطاقة دواء محدد.
- **الإصلاح المقترح:** إضافة تصفية اختيارية حسب `medicineId` الدقيق أو شريحة مرشح قابلة للإزالة في `BatchesSection`.

---

## 3. أولوية منخفضة (`LOW`)

### `G3E-013` — اختلاط اختصارات إنجليزية (`PO`, `GRN`, `FOC`, `FEFO`, `Rx`, `OTC`, `IQD`, `DEMO MODE`) في النصوص العربية
- **الأقسام المتأثرة:** جميع الأقسام الأربعة + `PharmaDataTable`
- **الحالة:** `CONFIRMED`
- **الأولوية:** `LOW`
- **الأدلة:** `SimulationModels.kt:112,114` (`"طلب شراء PO"`, `"مستلم بالكامل GRN"`), `PosCartCheckoutPanel.kt:518,528,538` (`(IQD)`), `MedicineDetailAndEditor.kt:366` (`(IQD)`), `PurchasingSheets.kt:652` (`(IQD)`), `PharmaDataTable.kt:98` (`"DEMO MODE"`).
- **الأثر على الصيدلي:** مقبول مهنياً للاختصارات الصيدلانية الشائعة، لكنه يخلّ بتجانس `"د.ع"` مع `"(IQD)"` ويكرر الإشارة الإنجليزية بغير داعٍ.
- **الإصلاح المقترح:** توحيد العملة إلى `"د.ع"` في حقول الإدخال، وتخفيف تكرار الاختصارات حيث يكفي المعنى العربي.

### `G3E-014` — تجاهل صامت لصنف سلة مفقود في `PosCartCheckoutPanel`
- **القسم المتأثر:** `POS`
- **الحالة:** `CONFIRMED`
- **الأولوية:** `LOW`
- **الدليل:** `app/src/main/java/com/example/ui/modules/pos/PosCartCheckoutPanel.kt:292`:
  `val med = state.medicines.firstOrNull { it.id == line.medicineId } ?: return@forEach`
- **الأثر على الصيدلي:** لن يحدث غالباً مع محرك متسق، لكن إذا حدث عدم تطابق فسيختفي السطر بصمت بينما يُحتسب في الإجمالي/العداد.
- **الإصلاح المقترح:** إظهار سطر تنبيهي واضح بزر حذف للصنف المفقود بدلاً من التجاهل الصامت.

### `G3E-015` — عرض مستندات `GRN` داخل `Column` غير افتراضي
- **القسم المتأثر:** `Purchasing`
- **الحالة:** `CONFIRMED`
- **الأولوية:** `LOW`
- **الدليل:** `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt:270-279`.
- **الأثر على الصيدلي:** سريع في بيانات المحاكاة الحالية، لكنه لن يتحجّم بنفس كفاءة `LazyColumn` مع عشرات أو مئات مستندات الاستلام.
- **الإصلاح المقترح:** تحويل القائمة إلى عناصر `items(key = ...)` داخل `LazyColumn` عند توسعة بيانات المحاكاة.

### `G3E-016` — غياب قياس أداء فعلي للإطارات والذاكرة على `Galaxy A7 (2018) / API 29`
- **الأقسام المتأثرة:** جميع الأقسام الأربعة
- **الحالة:** `POTENTIAL`
- **الأولوية:** `LOW`
- **الدليل:** بيئة التدقيق لا تحتوي على جهاز فعلي أو محاكي؛ `Robolectric` يختبر التركيب والحدود لا زمن الإطار (Frame Time) أو انخفاض معدل التحديث (`jank`).
- **الأثر على الصيدلي:** احتمال بطء طفيف أثناء الانتقالات أو القوائم الكثيفة على معالج اقتصادي/قديم بذاكرة `4GB` عند تفعيل الحركة الكاملة `AUTO`.
- **الإصلاح المقترح:** تشغيل `Macrobenchmark`/فحص بصري يدوي على `Galaxy A7 (2018)` في وضعي `AUTO` و`REDUCED`.
