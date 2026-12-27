# Phase G4.2.2 — Global Search & Notifications Integrity Report

**الحالة:** مكتمل ومُحقّق عبر الاختبارات المحلية (JVM / Robolectric) وLint وبناء Debug APK — متوقف بانتظار مراجعة المالك واعتماده قبل بدء `G4.2.3`.
**التاريخ:** 2026-12-26
**النطاق:** الدفعة الثانية فقط (`G4.2.2`) وفق خطة `G4.2` المعتمدة. لم يُبدأ العمل على `G4.2.3` أو `G4.3` أو `G4.4`.

---

## 1. ملخص التعديلات المنفّذة

### الملفات المعدّلة (5 ملفات إنتاج)
1. `app/src/main/java/com/example/ui/navigation/WorkspaceNavTarget.kt`
   - إضافة 4 أنواع كيانات جديدة إلى `WorkspaceEntityType` مع مفاتيح `wireKey` مستقرة دون تغيير أي نوع سابق أو أي معرف/مسار في `WorkspaceModule`:
     - `PRESCRIPTION("rx")`
     - `EXPENSE("exp")`
     - `SHIFT("shf")`
     - `OFFICE_NOTE("note")`
   - حفظ واستعادة جميع الأنواع الـ11 يعمل تلقائياً عبر `WorkspaceNavRequestSaver` و`fromWireKey`.

2. `app/src/main/java/com/example/ui/shell/WorkspaceOverlays.kt`
   - توسيع `GlobalSearchSheet` لإدراج السجلات الستة الناقصة **بعد** الأنواع الخمسة الأصلية (مع الحفاظ التام على ترتيب `medicines → batches → suppliers → purchaseOrders → invoices` الذي تعتمد عليه اختبارات البحث السابقة):
     1. **GRN** (`state.goodsReceipts`): المعرّف `grn_${grn.id}` ← `WorkspaceModule.PURCHASING` (`GOODS_RECEIPT`).
     2. **Sale Returns** (`state.saleReturns`): المعرّف `ret_${ret.id}` ← `WorkspaceModule.POS` (`SALE_RETURN`).
     3. **Prescriptions** (`state.prescriptions`): المعرّف `rx_${rx.id}` ← `WorkspaceModule.PRESCRIPTIONS` (`PRESCRIPTION`).
     4. **Demo Expenses** (`state.demoExpenses`): المعرّف `exp_${exp.id}` ← `WorkspaceModule.FINANCE` (`EXPENSE`).
     5. **Shifts** (`state.shifts`): المعرّف `shf_${shift.id}` ← `WorkspaceModule.STAFF_SHIFTS` (`SHIFT`).
     6. **Office Notes** (`state.officeNotes`): المعرّف `note_${note.id}` ← `WorkspaceModule.DIGITAL_OFFICE` (`OFFICE_NOTE`).
   - تحديث النص الفرعي وتلميح حقل البحث ورسالة الحالة الفارغة ليعكس السجلات المضافة.

3. `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt`
   - إضافة دالة داخلية `inferAlertEntityType(refId: String?): WorkspaceEntityType?` تتعرف على البادئات السابقة والجديدة المطلوبة:
     - الجديدة: `rx_ → PRESCRIPTION`، `shf_ → SHIFT`، `shift_ → SHIFT`، `sup_ → SUPPLIER`.
     - السابقة المحفوظة: `bat_`, `po_`, `grn_`, `ret_`, `med_`, `inv_`.
     - الإرجاع الآمن `null` للقيم الفارغة أو غير المعروفة.
   - إضافة دالة داخلية `entityExistsInState(state, entityType, entityId)` للتحقق من وجود الكيان لجميع الأنواع الـ11 في `SimulationState`.
   - إصلاح تمرير `sourceModule` من **نتائج البحث** و**مركز الإشعارات** باستخدام `currentModule.takeIf { it != target }` لمنع حلقات الرجوع الذاتية (`sourceModule == target`).
   - معالجة السجلات غير الموجودة أو غير الصالحة بأمان:
     - للوحدات الأربع الموصّلة حالياً (`MEDICINES`, `INVENTORY`, `POS`, `PURCHASING`): يُمرَّر الطلب للوحدة لعرض شريط الخطأ العربي الخاص بها واستهلاك الطلب مرة واحدة.
     - للوحدات الأخرى غير الموصّلة بعد (`PRESCRIPTIONS`, `FINANCE`, `STAFF_SHIFTS`, `DIGITAL_OFFICE` — ضمن نطاق `G4.2.3`): يُعرض شريط إشعار عربي واضح `السجل المطلوب ($refId) غير موجود حالياً.` ويتم الانتقال الآمن للقسم دون تمرير `pendingNavRequest` مفقود أو انهيار التطبيق.

4. `app/src/main/java/com/example/ui/modules/pos/PosWorkspaceScreen.kt`
   - إضافة حالة `pendingReturnId` عبر `rememberSaveable`.
   - معالجة `WorkspaceEntityType.SALE_RETURN` داخل `LaunchedEffect(navRequest?.requestId)` للتبديل إلى تبويب `PosTab.INVOICES` والتحقق من وجود المرتجع؛ وعند غيابه تظهر رسالة الخطأ العربية `المرتجع المطلوب (${targetId.orEmpty()}) غير موجود حالياً.`.
   - تمرير `initialSelectedReturnId` و`onConsumeSelectedReturn` إلى `PosInvoicesReturnsSection`.

5. `app/src/main/java/com/example/ui/modules/pos/PosInvoicesReturnsSection.kt`
   - إضافة المعاملين الاختياريين `initialSelectedReturnId: String? = null` و`onConsumeSelectedReturn: () -> Unit = {}` مع `LaunchedEffect` لفتح نافذة تفاصيل المرتجع المستهدف `ReturnDetailSheetContent` مباشرة دون كسر أي مستدعٍ سابق.

### الملفات المضافة (1 ملف اختبار + 1 ملف تقرير)
1. `app/src/test/java/com/example/ui/PhaseG422SearchAndNotificationsRobolectricTest.kt` — **6 اختبارات** مركّزة وفق سياسة Lean Testing.
2. `docs/promotional/experience/g4/G4_2_2_IMPLEMENTATION_REPORT.md` (هذا التقرير).

---

## 2. الاختبارات المضافة ونتائجها (Lean Testing)

| # | اسم الاختبار | التغطية | النتيجة |
|---|---|---|---|
| 1 | `inferAlertEntityType recognizes rx_ shf_ shift_ sup_ and existing prefixes safely` | التحقق من استنتاج `rx_`, `shf_`, `shift_`, `sup_` وجميع البادئات الست السابقة، والإرجاع الآمن `null` للمدخلات الفارغة/غير المعروفة. | PASS |
| 2 | `entityExistsInState and saver support all 11 entity types cleanly` | التحقق من وجود/غياب السجلات لجميع الأنواع الـ11، وحفظ واستعادة الأنواع الـ4 الجديدة عبر `WorkspaceNavRequestSaver`. | PASS |
| 3 | `global search finds all 6 new record types and routes each to its target module` | البحث عن وفتح الأنواع الستة الجديدة (`GRN` ← `PURCHASING` + `grn_doc_`، `SaleReturn` ← `POS` + ورقة تفاصيل المرتجع، `Prescription` ← `PRESCRIPTIONS`، `DemoExpense` ← `FINANCE`، `Shift` ← `STAFF_SHIFTS`، `OfficeNote` ← `DIGITAL_OFFICE`) مع التأكد من استهلاك طلب `GRN` مرة واحدة وعدم إعادة تشغيله عند العودة المباشرة. | PASS |
| 4 | `search and notifications pass sourceModule without self-loop and return cleanly` | تمرير `sourceModule = INVENTORY` من البحث إلى `PURCHASING`، وتمرير `sourceModule = POS` من الإشعارات إلى `INVENTORY` مع العودة بـ `ctx_return_button`، ومنع حلقة الذات عند فتح تنبيه `bat_` أثناء التواجد داخل `INVENTORY`. | PASS |
| 5 | `missing sale return request displays arabic error banner and consumes request once` | إرسال `WorkspaceNavRequest(SALE_RETURN, "ret_missing_404")` إلى `PosWorkspaceScreen`: استهلاك الطلب مرة واحدة، وعرض رسالة الخطأ العربية دون فتح نافذة مرتجع خاطئة. | PASS |
| 6 | `notifications panel dispatches rx_ shf_ shift_ and sup_ prefixes to expected modules` | تمرير 4 تنبيهات اصطناعية ببادئات `rx_`, `shf_`, `shift_`, `sup_` عبر `NotificationsPanelSheet` والتحقق من توجيه كل واحد للقسم الصحيح ونوع الكيان المستنتج. | PASS |

---

## 3. نتائج التحقق الفعلي (JVM / Robolectric)

> أُجريت الاختبارات محلياً عبر **JVM / Robolectric** في أربع دفعات متتالية لتفادي مهلة دفق Gradle. لا يوجد جهاز Android فعلي أو محاكي في بيئة البناء.

### أ) الاختبارات المستهدفة
- التشغيل الأول (`PhaseG422*`, `WorkspaceShellRobolectricTest`, `PhaseG421T*`, `PhaseG421*`): **`26/27 PASS`** (فشل واحد في الاختبار #6 بسبب `performScrollTo()` على العنصر الرابع داخل `LazyColumn` في `NotificationsPanelSheet`؛ استُبدِل بـ `performScrollToIndex(idx)` مع إزالة `?.` غير الضرورية في `PhaseG422SearchAndNotificationsRobolectricTest.kt`).
- إعادة تشغيل `PhaseG422*`: **`6/6 PASS`** في `22s`.

### ب) حزمة الاختبارات الكاملة (39/39 صفاً)

| الدفعة | النطاق | الصفوف | الاختبارات | الفشل | الأخطاء | النتيجة |
|---|---|---|---|---|---|---|
| 1 | `com.example.simulation.*` + اختبارات الجذر | 16 | 59 | 0 | 0 | PASS |
| 2 | `com.example.ui.PhaseG*` (بما فيه `PhaseG422*` الجديد) | 14 | 97 | 0 | 0 | PASS |
| 3 | `com.example.ui.PhaseR*` + `com.example.ui.WorkspaceShell*` | 5 | 21 | 0 | 0 | PASS |
| 4 | `com.example.ui.PhaseV*` | 4 | 32 | 0 | 0 | PASS |
| **الإجمالي** | **جميع ملفات الاختبار على القرص (39/39)** | **39** | **209** | **0** | **0** | **PASS** |

- **مقارنة بخط الأساس (`G4.2.1-T`):** ارتفع العدد من `203/203` (38 صفاً) إلى **`209/209` (39 صفاً)** بإضافة 6 اختبارات جديدة دون أي تراجع.

### ج) Lint وبناء Debug APK
- **الأمر:** `./gradlew :app:lintDebug :app:assembleDebug --console=plain` — `BUILD SUCCESSFUL in 2m 15s`.
- **Lint (`app/build/reports/lint-results-debug.xml`):** **`0 errors / 52 warnings`** (`0` أخطاء أو تحذيرات في جميع الملفات الستة المعدّلة/المضافة في `G4.2.2`).
- **Debug APK (`app/build/outputs/apk/debug/app-debug.apk`):**
  - الحجم: `23,191,982` بايت (`22.12 MiB`)
  - `SHA-256`: `4c91e4df88f514c44b0814a61bda0908b997dbc9e68c3205129989e548471db5`

---

## 4. التحقق من الملفات المحمية وحدود النطاق

تم فحص **24 ملفاً محمياً** (`modified_since_edit = 0`):
- `app/build.gradle.kts`, `build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/example/ui/navigation/WorkspaceModule.kt` (ثبات المعرفات والمسارات)
- جميع ملفات `app/src/main/java/com/example/simulation/**/*.kt`
- جميع ملفات `app/src/main/java/com/example/data/local/**/*.kt`
- شاشات `G4.2.3` الست (`PrescriptionsWorkspaceScreen`, `FinanceWorkspaceScreen`, `StaffShiftsWorkspaceScreen`, `DigitalOfficeWorkspaceScreen`, `AdminWorkspaceScreen`, `AnalyticsWorkspaceScreen`).

لم يُضف أي اتصال شبكي أو Backend أو مكتبة جديدة، ولم يُعدّل Room أو SQLite أو Schema v1.

---

## 5. القيود والمشكلات المتبقية (بما فيها حد التسليم إلى G4.2.3)

1. **حد التسليم إلى `G4.2.3`:** عند فتح نتيجة بحث أو إشعار لكيان داخل الأقسام غير الموصّلة بعد بـ `navRequest` (`PRESCRIPTIONS`, `FINANCE`, `STAFF_SHIFTS`, `DIGITAL_OFFICE`)، يتم الآن الانتقال إلى القسم الصحيح وتمرير `WorkspaceNavRequest` و`sourceModule` من `WorkspaceShell` بشكل سليم، كما تُعالج المعرّفات المفقودة برسالة SnackBar واضحة؛ لكن **تحديد السجل التفصيلي داخل تلك الشاشات الأربع وعرض `ContextualOriginBar` فيها** مؤجّل عمداً إلى دفعة `G4.2.3` التزاماً بحدود النطاق.
2. **الأجهزة الحقيقية:** التحقق تم عبر **JVM / Robolectric** فقط؛ لم تُختبر نافذة البحث والإشعارات بصرياً على جهاز Android فعلي (مثلاً قراءة النص الفرعي المحدّث في `GlobalSearchSheet` على عرض `360dp`).
3. **Git:** لا يوجد مستودع `.git` في بيئة العمل (`HAS_GIT=False`)، لذا **لم يُنشأ أي commit ولم يُجرَ أي push**. الرسالة المقترحة وفق Conventional Commits:
   - `feat(ui): expand global search, alert prefix routing, and sourceModule propagation (G4.2.2)`
4. **التوقف:** متوقف الآن بانتظار مراجعة المالك واعتماده قبل بدء `G4.2.3`.
