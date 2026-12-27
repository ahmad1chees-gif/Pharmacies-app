# G4.2.2-R — Navigation Feedback & Integrity Remediation Report

**التاريخ:** 2026-12-26  
**الحالة:** مكتمل ومُحقّق عبر الاختبارات المحلية (`JVM / Robolectric`) و`lintDebug` و`assembleDebug` — متوقف بانتظار مراجعة المالك واعتماد إغلاق `G4.2.2` قبل بدء `G4.2.3`.  
**المرجع:** `docs/promotional/experience/g4/G4_2_2_V_INTEGRATION_VERIFICATION.md`  
**توصية الإغلاق:** **`ACCEPT`**

---

## 1. ملخص معالجة الملاحظات (`F-01` إلى `F-05`)

| الملاحظة | الخطورة الأصلية | المعالجة المنفّذة | الحالة |
|---|---|---|---|
| **`F-01` (`R1`)** | `P1` | تصفير `feedbackMessage = null` و`feedbackIsError = false` داخل الفروع الناجحة لـ `LaunchedEffect(navRequest?.requestId)` بشرط `if (feedbackIsError)` فقط في الشاشات الأربع الموصولة (`PosWorkspaceScreen`, `MedicinesWorkspaceScreen`, `PurchasingWorkspaceScreen`, `InventoryWorkspaceScreen`). لا تُمسّ رسائل النجاح غير المرتبطة (`feedbackIsError == false`)، ولا تُمسح أي رسالة خطأ جديدة ناتجة عن الطلب نفسه. | **مُعالَج ومُختبَر** |
| **`F-02` (`R2`)** | `P2` | في `PhaseG422SearchAndNotificationsRobolectricTest.kt`: تصحيح `testTag` من `"pos_ret_detail_sheet"` إلى **`"pos_return_detail_sheet"`**، وفحص رسالة `ret_missing_404` داخل `pos_feedback_banner`؛ وفي اختبار البحث العام، التحقق من ظهور `pos_return_detail_sheet` وحصر فحص `ret.returnNumber` بـ `hasAnyAncestor(hasTestTag("pos_return_detail_sheet"))` والتأكد من اختفاء النافذة بعد `Back`. | **مُعالَج ومُختبَر** |
| **`F-03` (`R3`)** | `P2` | إضافة دالة صريحة `isEntityTypeCompatibleWithModule(module, entityType)` (تدعم العلاقات المتعددة مثل `MEDICINE` مع `MEDICINES` و`INVENTORY` و`POS`) وإضافة `EntityNavigationResolution` + `resolveEntityNavigation(...)` داخل `WorkspaceShell.kt` لمنع تمرير كيان غير متوافق إلى وحدة خاطئة وعرض رسالة عربية واضحة مع فتح القسم بأمان دون تحميل سجل خاطئ. | **مُعالَج ومُختبَر** |
| **`F-04` (`R4`)** | `P2` | توحيد مسار البحث العام ومركز الإشعارات عبر `openEntityTarget(...)` و`resolveEntityNavigation(...)` (نفس سلوك السجلات المفقودة في الوحدات الموصولة وغير الموصولة)، وإضافة `showReplacingSnackbar(...)` التي تستدعي `currentSnackbarData?.dismiss()` قبل `showSnackbar(...)` (شاملة `store.events`)، مع إغلاق أي `Snackbar` قديمة عند نجاح الانتقال (`OpenEntity` / `OpenModuleOnly` / `onSelectModule` / `onOpenModule`). | **مُعالَج ومُختبَر** |
| **`F-05` (`R5`)** | `P2` | إضافة 6 اختبارات مركّزة (الاختبارات الـ5 المطلوبة + اختبار مسح الخطأ في `MedicinesWorkspaceScreen`) ليرتفع عدد اختبارات `PhaseG422SearchAndNotificationsRobolectricTest` من `6` إلى **`12`** دون اختبارات شكلية أو مكررة. | **مُعالَج ومُختبَر** |

---

## 2. مصفوفة التوافق المعتمدة (`WorkspaceModule` × `WorkspaceEntityType`)

دالة التوافق الصريحة: `isEntityTypeCompatibleWithModule(module, entityType)` في `WorkspaceShell.kt`.

| الوحدة (`WorkspaceModule`) | المعرّف | الأنواع المتوافقة | ملاحظة |
|---|---|---|---|
| `MEDICINES` | `sec_02` | `MEDICINE` | علاقة متعددة لـ `MEDICINE` مع 3 وحدات |
| `INVENTORY` | `sec_03` | `BATCH`, `MEDICINE` | يدعم الدفعات وتصفية الدواء |
| `POS` | `sec_04` | `INVOICE`, `MEDICINE`, `SALE_RETURN` | يدعم الفواتير والمرتجعات وتركيز الدواء |
| `PURCHASING` | `sec_05` | `PURCHASE_ORDER`, `GOODS_RECEIPT`, `SUPPLIER` | يدعم طلبات الشراء و`GRN` والموردين |
| `PRESCRIPTIONS` | `sec_06` | `PRESCRIPTION` | توصيل التفاصيل التفصيلية في `G4.2.3` |
| `FINANCE` | `sec_07` | `EXPENSE` | توصيل التفاصيل التفصيلية في `G4.2.3` |
| `STAFF_SHIFTS` | `sec_08` | `SHIFT` | يدعم بادئتي `shf_` و`shift_`؛ التفاصيل في `G4.2.3` |
| `DIGITAL_OFFICE` | `sec_09` | `OFFICE_NOTE` | توصيل التفاصيل التفصيلية في `G4.2.3` |
| `ADMIN` | `sec_01` | لا يوجد (`emptySet`) | إشعارات القسم بلا معرّف كيان تفتح بأمان (`OpenModuleOnly`) |
| `ANALYTICS` | `sec_10` | لا يوجد (`emptySet`) | تقارير إجمالية؛ إشعارات القسم تفتح بأمان (`OpenModuleOnly`) |

**قواعد معالجة الحالات الحدية في `resolveEntityNavigation`:**
- إذا كان `entityId` غير فارغ و`entityType != null` **ولكن غير متوافق** مع `target` ← `OpenModuleWithMessage` برسالة عربية واضحة (`"تنبيه: نوع السجل ($entityId) غير متوافق مع قسم ${target.shortTitleAr}. تم فتح القسم دون تحميل سجل خاطئ."`) دون تمرير `pendingNavRequest`.
- إذا كان المصدر **إشعاراً (`isAlert = true`)** مع `entityId` فارغ أو `entityType == null` (بادئة غير معروفة أو إشعار عام للقسم) ← `OpenModuleOnly(target)` دون خطأ كاذب.
- إذا كان السجل مفقوداً في **وحدة موصولة** ← `OpenEntity` (موحد بين البحث والإشعارات) لعرض شريط الخطأ العربي داخل الوحدة واستهلاك الطلب مرة واحدة.
- إذا كان السجل مفقوداً في **وحدة غير موصولة** ← `OpenModuleWithMessage` (موحد بين البحث والإشعارات) برسالة `"السجل المطلوب ($entityId) غير موجود حالياً."`.

---

## 3. الملفات المعدّلة والمضافة

### ملفات الإنتاج المعدّلة (5 ملفات)
1. `app/src/main/java/com/example/ui/modules/pos/PosWorkspaceScreen.kt`
   - تصفير `feedbackMessage` عند نجاح فروع `INVOICE` و`MEDICINE` و`SALE_RETURN` إذا كان `feedbackIsError == true`.
2. `app/src/main/java/com/example/ui/modules/medicines/MedicinesWorkspaceScreen.kt`
   - تصفير `feedbackMessage` عند نجاح فرع `MEDICINE` إذا كان `feedbackIsError == true`.
3. `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt`
   - تصفير `feedbackMessage` عند نجاح فروع `PURCHASE_ORDER` و`GOODS_RECEIPT` و`SUPPLIER` إذا كان `feedbackIsError == true`.
4. `app/src/main/java/com/example/ui/modules/inventory/InventoryWorkspaceScreen.kt`
   - تصفير `feedbackMessage` عند نجاح فروع `BATCH` و`MEDICINE` إذا كان `feedbackIsError == true`.
5. `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt`
   - إضافة `isEntityTypeCompatibleWithModule`, `EntityNavigationResolution`, `resolveEntityNavigation`, `showReplacingSnackbar`.
   - توحيد `GlobalSearchSheet.onSelectResult` و`NotificationsPanelSheet.onOpenAlertTarget` عبر `openEntityTarget`.
   - استخدام `showReplacingSnackbar` داخل مستمع `store.events` وإغلاق `currentSnackbarData` عند التنقل الناجح.

### ملفات الاختبار والتقرير
- **معدّل:** `app/src/test/java/com/example/ui/PhaseG422SearchAndNotificationsRobolectricTest.kt` (`6` ← `12` اختباراً).
- **مضاف:** `docs/promotional/experience/g4/G4_2_2_R_REMEDIATION_REPORT.md` (هذا التقرير).

---

## 4. الاختبارات الجديدة والمعدّلة (`PhaseG422SearchAndNotificationsRobolectricTest.kt`)

### تعديلات `R2`
- `global search finds all 6 new record types and routes each to its target module`: فحص صريح لظهور `pos_return_detail_sheet` وحصر نص `ret.returnNumber` داخله، والتحقق من اختفاء اللوحة بعد `Back`.
- `missing sale return request displays arabic error banner and consumes request once`: تصحيح `"pos_ret_detail_sheet"` ← **`"pos_return_detail_sheet"`**، وحصر فحص `ret_missing_404` داخل `pos_feedback_banner`.

### الاختبارات الجديدة (`R5`)
| # | اسم الاختبار | ما يُثبته | النتيجة |
|---|---|---|---|
| 7 | `entityExistsInState and resolver isolate identical IDs across different entity types` | تصادم معرّف مطابق (`dup_shared_01`) بين `MEDICINE` و`BATCH` لا يُقبَل كنوع آخر (`SUPPLIER`, `INVOICE`, `PRESCRIPTION`). | PASS |
| 8 | `missing record in unwired module produces unified message while section alerts open cleanly` | تطابق نتيجة البحث والإشعارات للسجل المفقود في الوحدات غير الموصولة (`rx_missing_404` → `OpenModuleWithMessage`) والموصولة (`ret_missing_404` → `OpenEntity`)، وفتح إشعارات القسم العامة/غير المعروفة البادئة عبر `OpenModuleOnly`. | PASS |
| 9 | `compatibility matrix permits valid cross-module types and blocks genuine conflicts safely` | التحقق من صحة جميع العلاقات المتعددة والأساسية، ومنع التعارضات الحقيقية (`POS`+`BATCH`, `PURCHASING`+`PRESCRIPTION`, `MEDICINES`+`SUPPLIER`, `ADMIN`/`ANALYTICS`) مع رسالة عربية واضحة. | PASS |
| 10 | `valid navRequest clears stale error banner but preserves unrelated success banner` | في `PosWorkspaceScreen`: خطأ `ret_missing_404` يُمسَح عند وصول `SALE_RETURN` صالح وتُفتح اللوحة الصحيحة، بينما تبقى رسالة نجاح `AddToCart` غير المرتبطة ظاهرة بعد وصول `INVOICE` صالح. | PASS |
| 11 | `showReplacingSnackbar dismisses previous snackbar immediately without overlap` | داخل `SnackbarHost` فعلي: استبدال `"رسالة خطأ أولى"` بـ `"رسالة بديلة ثانية"` فوراً مع `assertCountEquals(0)` للأولى. | PASS |
| 12 | `valid navRequest clears stale error banner in MedicinesWorkspaceScreen` | في `MedicinesWorkspaceScreen`: خطأ `med_missing_404` يُمسَح عند وصول `MEDICINE` صالح. | PASS |

---

## 5. نتائج التحقق الفعلية

### أ) الاختبارات المستهدفة
- `./gradlew :app:testDebugUnitTest --tests 'com.example.ui.PhaseG422SearchAndNotificationsRobolectricTest' --tests 'com.example.ui.WorkspaceShellRobolectricTest' --console=plain`
  - **النتيجة:** **`19/19 PASS`** (`PhaseG422*: 12/12`, `WorkspaceShell*: 7/7`, `BUILD SUCCESSFUL in 57s`).
  - *(ملاحظة: التشغيل الأول فشل في ترجمة الاختبار الجديد لعدم تمرير معامِلي `onOpenInventory` و`onQuickAddToPos` إلى `MedicinesWorkspaceScreen`؛ أُضيفا وأُعيد التشغيل فنجح من المرة الأولى.)*

### ب) مجموعة الاختبارات الكاملة (`39/39` صفاً)

| الدفعة | النطاق | الصفوف | الاختبارات | الفشل | الأخطاء | النتيجة |
|---|---|---|---|---|---|---|
| 1 | `com.example.simulation.*` + `ExampleUnitTest` + `ExampleRobolectricTest` | 8 | 32 | 0 | 0 | PASS |
| 1B | اختبارات الجذر الثمانية المتبقية | 8 | 27 | 0 | 0 | PASS |
| 2 | `com.example.ui.PhaseG*` (شاملة `PhaseG422*` الـ12) | 14 | 103 | 0 | 0 | PASS |
| 3 | `com.example.ui.PhaseR*` + `com.example.ui.WorkspaceShell*` | 5 | 21 | 0 | 0 | PASS |
| 4 | `com.example.ui.PhaseV*` | 4 | 32 | 0 | 0 | PASS |
| **الإجمالي** | **جميع ملفات الاختبار (39/39)** | **39** | **215** | **0** | **0** | **PASS** |

- **مقارنة بخط الأساس (`G4.2.2`):** ارتفع العدد من `209/209` إلى **`215/215` (`+6` اختبارات)** دون أي فشل أو تراجع.

### ج) `lintDebug` و`assembleDebug`
- **الأمر:** `./gradlew :app:lintDebug :app:assembleDebug --console=plain` — **`BUILD SUCCESSFUL in 2m 21s`**.
- **Lint (`app/build/reports/lint-results-debug.xml`):** **`0 errors / 52 warnings`** (`0` تحذيرات جديدة، و`0` ملاحظات في جميع الملفات الستة المعدّلة).
- **Debug APK (`app/build/outputs/apk/debug/app-debug.apk`):**
  - الحجم: `23,191,982` بايت (`22.12 MiB`)
  - `SHA-256`: `a5c2b7c340afd6509991ad8642bdcd753055267864dfebdd2e873d2ef1495cd5`

### د) الملفات المحمية (`24/24`)
- تمت مقارنة `SHA-256` قبل التعديل وبعده لـ **24 ملفاً محمياً** (`build.gradle.kts`, `settings.gradle.kts`, `libs.versions.toml`, `AndroidManifest.xml`, `WorkspaceModule.kt`, جميع ملفات `simulation/`, جميع ملفات `data/local/`, وشاشات `G4.2.3` الست): **`changed = 0`**.

---

## 6. الملاحظات غير المحلولة وقيود البيئة

1. **ملاحظة معلوماتية (خارج العيوب):** لا تزال بادئتا `exp_` و`note_` خارج `inferAlertEntityType` لعدم وجود أي مُولِّد إشعارات لهما حالياً، ولم يُطلب إضافتهما في `G4.2.2-R`.
2. **حد التسليم إلى `G4.2.3`:** توصيل تفاصيل السجلات داخل `PRESCRIPTIONS`, `FINANCE`, `STAFF_SHIFTS`, `DIGITAL_OFFICE` يظل مؤجلاً إلى `G4.2.3`.
3. **الأجهزة الفعلية:** التحقق تم عبر **JVM / Robolectric** فقط؛ لا يوجد جهاز Android فعلي أو محاكي أو `adb` في هذه البيئة.
4. **Git:** لا يوجد مستودع `.git` مهيّأ (`HAS_GIT=False`)، لذا لم يُنشأ أي commit ولم يُجرَ أي push.
   - الرسالة المقترحة وفق Conventional Commits:
     - `fix(ui): clear stale nav errors, enforce entity compatibility, and unify snackbars (G4.2.2-R)`

---

## 7. توصية الإغلاق

**`ACCEPT`** — أُغلقت جميع الملاحظات `F-01` إلى `F-05` بأقل تعديل ممكن ودون المساس بالملفات المحمية أو قواعد المحاكاة، مع اجتياز **`215/215`** اختباراً و`0` أخطاء Lint ونجاح بناء `Debug APK`.

**متوقف تماماً بانتظار مراجعة المالك واعتماد إغلاق `G4.2.2` قبل بدء `G4.2.3`.**
