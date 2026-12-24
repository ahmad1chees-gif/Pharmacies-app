# تقرير تنفيذ المرحلة Phase G3-F1 — Critical Correctness Fixes

**النطاق:** معالجة `G3E-001` و`G3E-002` فقط ضمن حدود صارمة (دون تعديل المحرك أو Room أو البيانات المرجعية أو إعادة تصميم الواجهات).  
**التاريخ:** 2026-12-24  
**الحالة الإجمالية:** **`PARTIAL / BLOCKED`** — تم إصلاح والتحقق من **`G3E-002` بالكامل (`PASS`)**، بينما تم **إيقاف `G3E-001` (`BLOCKED`)** تنفيذاً لشرط التوقف الصريح لأن نموذج البيانات الحالي في المحرك لا يربط مدفوعات المورد بفاتورة أو أمر شراء محدد.

---

## 1. ملخص الحالتين والأسباب الفعلية

### أ) `G3E-001` — حالة سداد أوامر الشراء (`Supplier Payment Status`) — **`BLOCKED`**
- **الموضع الفعلي:** `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt:479-483` و`PurchasingVisualComponents.kt:277`.
- **السبب الجذري (تم التحقق مباشرة من المحرك):**
  1. عند فوترة أمر شراء (`SimulationReducer.kt:381-390`) يُنشأ قيد `SimFinancialEntryType.SUPPLIER_INVOICE` وفيه **`referenceId = po.id`** و`supplierId = po.supplierId`.
  2. لكن أمر السداد `SimulationAction.RecordSupplierPayment` (`SimulationAction.kt:125-130`) لا يحتوي أي حقل لمعرف أمر الشراء أو الفاتورة (`eventId, supplierId, amountIqd, note` فقط).
  3. ومنفِّذ السداد `SimulationTradeHandlers.recordSupplierPayment` (`SimulationTradeHandlers.kt:451-460`) يكتب قيد `SUPPLIER_PAYMENT_CASH` وفيه **`referenceId = supplier.id`** (وليس `po.id` أو معرف الفاتورة).
  4. كلا مستدعي السداد (`PurchasingDetailPanels.kt:447` و`FinanceWorkspaceScreen.kt:508`) يسجلان الدفعة على مستوى **رصيد المورد الكلي** فقط.
  5. دالتا الحساب `SimulationSelectors.supplierOutstandingIqd` (`SimulationSelectors.kt:129-137`) و`SimulationR5Selectors.kt:570-573` تجمعان الفواتير والمدفوعات على مستوى `supplierId` إجمالاً.
- **لماذا تم التوقف عن التنفيذ؟**
  - يستحيل حساب حالة السداد على مستوى **كل فاتورة على حدة** (`غير مدفوع` / `مدفوع جزئياً` / `مدفوع بالكامل`) وتمرير اختبار: *"وجود فاتورتين مختلفتين للمورد نفسه، وسداد إحداهما لا يغير حالة الأخرى"* دون **اختراع قاعدة توزيع غير موجودة في المحرك** (مثل FIFO داخل الواجهة) أو **تعديل ملفات المحرك المحمية** (`SimulationAction.kt`، `SimulationTradeHandlers.kt`، `SimulationSelectors.kt`).
  - التزاماً بالقيود الصريحة في القسمين 4 و8، **لم يتم تعديل المحرك ولم يُختلق ربط زائف في الواجهة**.
- **الأثر الحالي:** ما يزال `PoStageStepper` قد يعرض المرحلة الرابعة ("سداد") كمكتملة لأكثر من أمر شراء مفوتر لنفس المورد بمجرد وجود أي دفعة سابقة في سجل ذلك المورد.
- **الخيارات الهندسية المقترحة (لاختيار المالك قبل التنفيذ):**
  1. **الخيار A (الموصى به محاسبياً):** توسيع `RecordSupplierPayment` بمعامل اختياري `targetPurchaseOrderId: String? = null` (أو `targetInvoiceEntryId: String? = null`) وحفظه في `SimFinancialEntry.referenceId` مع إبقاء التوافق الخلفي مع السداد على الحساب العام؛ وتحديث `SupplierPaymentDialog` و`FinanceSupplierPayDialog` و`PoStageStepper` و`SimulationSelectors`.
  2. **الخيار B (توزيع متعدد الفواتير):** إضافة جدول تخصيصات (`allocations: List<InvoicePaymentAllocation>`) لدعم سداد دفعة واحدة مقسمة على عدة فواتير بدقة تامة.
  3. **الخيار C (بدون تعديل المحرك — تسوية على مستوى المورد فقط):** تغيير النص والمؤشر في الواجهة ليعكس **حالة حساب المورد ككل** (`مسدد للمورد` / `متبقٍ على المورد` / `سداد جزئي على حساب المورد`) مع التنويه صراحةً بأن الدفعات لا تُربط بفاتورة مفردة — لكنه **لا يحقق** اختبار فصل فاتورتين لنفس المورد.

---

### ب) `G3E-002` — تحديد الدفعة التالية في `FEFO` داخل تفاصيل الدواء — **`PASS`**
- **الموضع الفعلي:** `app/src/main/java/com/example/ui/modules/medicines/MedicineDetailAndEditor.kt:94-98`.
- **السبب الجذري:** كان `fefoNextBatchId` يُحسب محلياً بشرط:
  ```kotlin
  it.availableQty > 0 && (it.status == SimBatchStatus.AVAILABLE || it.status == SimBatchStatus.NEAR_EXPIRY)
  ```
  وهذا يُغفل شرط **`daysToExpiry > 0`** الموجود في `SimBatch.isDispenseEligible` (`SimulationModels.kt:81-84`) ويُغفل الترتيب المرجعي الثانوي (`batchNumber` ثم `id`) في `SimulationCalculators.selectFefoEligibleBatches` (`SimulationCalculators.kt:32-35`).
- **الحل المعتمد (أصغر تغيير صحيح ممكن، دون تعديل المحرك):**
  - استبدال الحساب اليدوي باستدعاء الدالة المرجعية للمحرك مباشرةً:
    ```kotlin
    val fefoNextBatchId = remember(state.batches, medicine.id) {
        SimulationCalculators.selectFefoEligibleBatches(state.batches, medicine.id).firstOrNull()?.id
    }
    ```
  - إزالة الاستيراد غير المستخدم `com.example.simulation.model.SimBatchStatus` من `MedicineDetailAndEditor.kt:61`.
- **المبررات:** يضمن تطابقاً `100%` بين بطاقة تفاصيل الدواء (`Medicines`) وكل من `Inventory` و`POS`، ويمنع تمييز أي دفعة منتهية (`daysToExpiry <= 0`) أو معزولة (`QUARANTINED`) أو تالفة (`DAMAGED_ISOLATED`) أو فارغة (`availableQty == 0`) بشارة `"أولوية FEFO"`.

---

## 2. الملفات التي تغيرت
1. **معدَّل:** `app/src/main/java/com/example/ui/modules/medicines/MedicineDetailAndEditor.kt` (إزالة استيراد غير مستخدم + سطران لتفويض `fefoNextBatchId` إلى `SimulationCalculators.selectFefoEligibleBatches`).
2. **مُضاف (اختبار):** `app/src/test/java/com/example/ui/PhaseG3F1FefoRobolectricTest.kt` (5 اختبارات Robolectric تتحقق من جميع حالات `G3E-002`).
3. **مُضاف (توثيق):** `docs/promotional/experience/g3-fixes/G3_F1_IMPLEMENTATION_REPORT.md` (هذا التقرير).

**لم يتم تعديل:** `PurchasingWorkspaceScreen.kt` (متوقف بسبب `G3E-001`)، أي ملف داخل `simulation/`، Room/Schema، `AndroidManifest.xml`، `build.gradle.kts`، `libs.versions.toml`، أو أي اختبار قديم.

---

## 3. نتائج الاختبارات الجديدة (`PhaseG3F1FefoRobolectricTest` — Robolectric JVM)
- `excludes expired batch even when status is AVAILABLE and daysToExpiry is zero or negative` — **`PASS`**
- `excludes quarantined batch with earlier expiry and picks valid batch` — **`PASS`**
- `excludes damaged isolated batch with earlier expiry and picks valid batch` — **`PASS`**
- `multiple eligible batches follow authoritative FEFO ordering including batchNumber tie breaker` — **`PASS`**
- `renders no FEFO priority badge when no batch is dispense eligible` — **`PASS`**

> **تحقق بصري/مكاني في الاختبار:** تم التحقق عبر `boundsInRoot` بعد التمرير (`performScrollTo`) من أن شارة `"أولوية FEFO"` تظهر مرة واحدة فقط ومُحاذية رأسياً للدفعة الصحيحة المطابقة لـ `SimulationCalculators.selectFefoEligibleBatches(...)` ولا تُحاذي أي دفعة أخرى.

*(ملاحظة بيئية: بعد إعادة تشغيل الحاوية تم استعادة symlink لحزمة `16-robolectric-13921718-i7` تحت `/root/.m2/repository/org/robolectric/android-all-instrumented/` نحو الكاش المحلي `/home/appuser/.m2/...`.)*

---

## 4. نتائج التحقق الشامل (الأمر + النتيجة الفعلية)
- **`:app:testDebugUnitTest`:** `BUILD SUCCESSFUL` (`5m 26s`) — **`30` حزمة، `144` اختباراً، `0` فشل، `0` أخطاء، `0` متخطى**.
- **`:app:lintDebug`:** `BUILD SUCCESSFUL` (`1m 54s`) — **`0` أخطاء، `52` تحذيراً** (`0` تحذيرات داخل `MedicineDetailAndEditor.kt` و`PhaseG3F1FefoRobolectricTest.kt`).
- **`:app:assembleDebug`:** `BUILD SUCCESSFUL` (`4s`، `38 up-to-date` بعد ترجمة Kotlin).
- **تحذير ترجمة اختياري في الاختبار الجديد:** `createComposeRule` مهمل لصالح `androidx.compose.ui.test.junit4.v2.createComposeRule` (متسق مع باقي اختبارات المشروع، بدون خطأ).
- **حجم APK:** **`22,852,987` بايت (`21.79 MiB`)**  
- **بصمة `SHA-256` للـ APK:** `71474b1358094308811afc28eed9dbd5aa25a28856e068ca748a50218861339a`
- **إعدادات الأمان والـ RTL:** `INTERNET = false`، `allowBackup = false`، `supportsRtl = true`.
- **الملفات المحمية (`19` ملفاً):** **`19/19` سليمة وغير معدَّلة** (`AndroidManifest.xml`, `DatabaseProvider.kt`, `PharmaDatabase.kt`, `DatabaseMigrations.kt`, `backup_rules.xml`, `data_extraction_rules.xml`, `1.json`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, وكافة ملفات `simulation/` العشرة).

---

## 5. جدول معايير القبول (`PASS / FAIL / BLOCKED`)
| # | المعيار | الحالة | الدليل |
|---|---|---|---|
| 1a | نجاح اختبارات `G3E-001` (ربط سداد الفاتورة) | **`BLOCKED`** | يتطلب تعديل عقد `RecordSupplierPayment` و`SimFinancialEntry` في المحرك المحمي. |
| 1b | نجاح اختبارات `G3E-002` (تحديد `FEFO`) | **`PASS`** | `PhaseG3F1FefoRobolectricTest`: `5/5 PASS`. |
| 2 | عدم تغيير العمليات التجارية غير المرتبطة | **`PASS`** | لم يُعدَّل أي ملف في المحرك أو المشتريات أو `POS` أو المخزون. |
| 3 | نجاح `:app:testDebugUnitTest` الكاملة | **`PASS`** | `30` حزمة، `144` اختباراً، `0` فشل، `0` أخطاء. |
| 4 | نجاح `:app:lintDebug` | **`PASS`** | `BUILD SUCCESSFUL`، `0` أخطاء، `52` تحذيراً. |
| 5 | نجاح `:app:assembleDebug` | **`PASS`** | `BUILD SUCCESSFUL` (`app-debug.apk`). |
| 6 | عدم وجود أخطاء `Lint` جديدة | **`PASS`** | `0` أخطاء، و`0` تحذيرات في الملفات المتغيرة. |
| 7 | بقاء `INTERNET=false`, `allowBackup=false`, `supportsRtl=true` | **`PASS`** | تم الفحص من `app/src/main/AndroidManifest.xml`. |
| 8 | عدم تغيير ملفات Room أو Schema | **`PASS`** | `4/4` بصمات Room/Schema مطابقة. |
| 9 | سلامة الملفات المحمية وبصماتها | **`PASS`** | `19/19` غير معدّلة. |
| 10 | تسجيل حجم APK وبصمة `SHA-256` | **`PASS`** | `22,852,987` بايت (`21.79 MiB`) / `71474b1358094308811afc28eed9dbd5aa25a28856e068ca748a50218861339a`. |

---

## 6. القيود والمخاطر المتبقية
1. **`G3E-001` مفتوحة (`BLOCKED`)** بانتظار قرار المالك باعتماد أحد الخيارات (A أو B أو C) لتحديد ما إذا كان مسموحاً بتعديل عقد `RecordSupplierPayment` داخل المحرك.
2. لا يتوفر جهاز فعلي (`Galaxy A7 2018 / API 29`) أو محاكي Android؛ التحقق تم عبر `Robolectric` على JVM فقط.
3. بيئة العمل لا تحتوي مستودع Git مهيأ (`.git` غير موجود)، لذا لم يُنشأ أي commit أو push.
