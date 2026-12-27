# Phase G4.2.1-T — Navigation Integrity Test Hardening Report

**الحالة:** مكتمل ومُحقّق عبر الاختبارات المحلية (JVM / Robolectric) وLint وبناء Debug APK — متوقف بانتظار اعتماد المالك قبل بدء `G4.2.2`.
**التاريخ:** 2026-12-26
**النطاق:** إضافة اختبارات مركّزة لسد فجوات التغطية الاختبارية في `moduleBackStack` و`returnToSource` و`pendingNavRequest` دون أي تعديل على شيفرة الإنتاج أو قواعد المحاكاة أو معرفات/مسارات الوحدات. لم يُبدأ العمل على `G4.2.2`.

---

## 1. ملخص الملفات المضافة والمعدّلة

### الملفات المضافة (ملف اختبار واحد + ملف التقرير)
1. `app/src/test/java/com/example/ui/PhaseG421TNavigationIntegrityRobolectricTest.kt` — **5 اختبارات** Robolectric مركّزة على `WorkspaceShell` الحقيقي.
2. `docs/promotional/experience/g4/G4_2_1_T_NAVIGATION_TEST_REPORT.md` (هذا التقرير).

### ملفات الإنتاج المعدّلة
- **لا يوجد أي تعديل.** تم التحقق من جميع ملفات `app/src/main/**/*` (`128/128` ملفاً؛ `modified_since_new_test = 0`). لم تُكشف أي عيوب في منطق التنقل الحالي تستدعي تعديلاً برمجياً.

---

## 2. الاختبارات المضافة والسيناريوهات المغطاة

الملف: `app/src/test/java/com/example/ui/PhaseG421TNavigationIntegrityRobolectricTest.kt`

| # | اسم الاختبار | السيناريو ومعايير القبول المُختبرة | النتيجة |
|---|---|---|---|
| 1 | `scenario1 A to B to C then returnToSource A removes intermediates and avoids loop` | تنفيذ `ADMIN → MEDICINES (A) → POS (C, origin = MEDICINES) → INVENTORY (B) → POS (C)` بحيث يكون المكدس `[ADMIN, A, C, B]`، ثم النقر على `ctx_return_button` (`returnToSource(A)`): يعود فوراً إلى `MEDICINES`، ويغلق Back الأول لوحة التفاصيل، ويقفز Back الثاني مباشرة إلى `ADMIN` دون المرور بـ `INVENTORY` أو `POS` ودون إنشاء حلقة. | PASS |
| 2 | `scenario2 A to B returnToSource A then reenter B clears origin and keeps clean backstack` | تنفيذ `ADMIN → MEDICINES (A) → POS (B, origin = MEDICINES)` ثم `ctx_return_button` (`returnToSource(A)`) ثم إعادة الدخول المباشر إلى `POS (B)`: يفتح `POS` بنجاح دون استعادة `contextual_origin_bar` (`assertCountEquals(0)`)، ويتحرك زر Back بالترتيب الصحيح `POS → MEDICINES → (إغلاق تفاصيل الدواء) → ADMIN` دون تكرار أو حلقة. | PASS |
| 3 | `scenario3a unconsumed pendingNavRequest is cleared by direct navigateTo and never runs later` | فتح `GlobalSearchSheet` وإيقاف `mainClock.autoAdvance = false`، ثم إطلاق طلب `SUPPLIER → PURCHASING` غير مستهلك عبر `performSemanticsAction(SemanticsActions.OnClick)`، والتأكد إيجابياً من عدم رسم `sup_detail_panel` بعد، ثم إطلاق `navigateTo(INVENTORY)` (`ws_nav_sec_03`) مباشرةً قبل تقدم الإطارات، ثم استئناف الساعة: يفتح `INVENTORY`، وعند زيارة `PURCHASING` لاحقاً لا يُنفَّذ الطلب القديم ولا يُفتح `sup_detail_panel`. | PASS |
| 4 | `scenario3b unconsumed pendingNavRequest is overwritten by new navigateWithEntity request` | عرض عنصرين متجاورين داخل `GlobalSearchSheet` عبر البحث بالرمز `•` (`bat_15` و`sup_01`)، ثم إيقاف `mainClock.autoAdvance = false` وإطلاق طلب #1 (`sup_01 → PURCHASING`) والتأكد من عدم تركيب `workspace_module_sec_05` وعدم رسم `sup_detail_panel` بعد (صفر إطارات بين الطلبين)، ثم إطلاق طلب #2 (`bat_15 → INVENTORY`) فوراً، ثم استئناف الساعة: يُنفَّذ الطلب الجديد #2 ويفتح `inv_batch_detail_panel` للدفعة `CR-2612-A`، وعند زيارة `PURCHASING` لاحقاً لا يُنفَّذ الطلب القديم المُستبدَل. | PASS |
| 5 | `scenario3c valid new navigateWithEntity preserves entityId until consumed once in target module` | التحقق من مسارين صالحين عبر `WorkspaceShell`: (أ) `MEDICINES → POS` بمعرّف دواء صالح (يظهر `pos_focused_med_chip` و`contextual_origin_bar` ولا يُعاد تنفيذهما بعد الإغلاق والمغادرة والعودة المباشرة)، و(ب) `GlobalSearchSheet: BATCH → INVENTORY` بمعرّف دفعة صالح (يظهر `inv_batch_detail_panel` للدفعة المطلوبة ولا يُعاد فتحه بعد الإغلاق والمغادرة والعودة المباشرة). | PASS |

### ملاحظات فنية مرصودة أثناء التحقق (دون تعديل إنتاج)
- **تصحيح توقيت في الاختبار #4 فقط:** في أول تشغيل مستهدف، فشل `scenario3b` عند السطر `263` بسبب استدعاء `mainClock.advanceTimeByFrame()` بين الطلب #1 والطلب #2 لإعادة فتح `GlobalSearchSheet`؛ ما سمح لـ `PurchasingWorkspaceScreen` باستهلاك الطلب #1 داخل `LaunchedEffect` وحفظ `pendingSupplierId` قبل إطلاق الطلب #2. بعد تعديل الاختبار ليطلق الطلبين المتجاورين (`bat_15` و`sup_01`) دون أي تقدم إطار بينهما ومع التأكيد الصريح على عدم تركيب `workspace_module_sec_05` قبل الطلب #2، نجحت الاختبارات `5/5` مباشرة.
- **ملاحظة سلوكية للمالك (خارج نطاق التعديل):** في السيناريو 2 (`A → B → returnToSource(A) → B`) يُمسَح `contextual_origin_bar` (`originModuleId = null`) عند النقر على `ctx_return_button` ولا يعود في الزيارة الثانية؛ أما مرشّح الدواء `focusedMedicineId` في `PosWorkspaceScreen` فيبقى محفوظاً داخل `saveableStateHolder` كشريحة قابلة للإزالة من المستخدم (وليس كطلب تنقل قديم). لم يُعدَّل هذا السلوك لأن الطلب قيّد التعديلات بوجود خلل يُثبت فشلاً.

---

## 3. نتائج الاختبارات والتحقق الفعلي

### أ) الاختبارات المستهدفة (التشغيل الأول)
- الأمر: `./gradlew :app:testDebugUnitTest --tests "com.example.ui.PhaseG421T*" --tests "com.example.ui.PhaseG421*" --tests "com.example.ui.PhaseG3F2*" --tests "com.example.ui.PhaseV42*" --console=plain`
- النتيجة: `32/33 PASS` (فشل واحد سببه توقيت إعادة فتح نافذة البحث في `scenario3b` الموضّح أعلاه).
- إعادة تشغيل `PhaseG421T*` بعد تصحيح توقيت الاختبار: **`5/5 PASS`** في `23s`.

### ب) حزمة الاختبارات الكاملة (JVM / Robolectric — 4 دفعات متتالية)

| الدفعة | النطاق | الصفوف | الاختبارات | الفشل | الأخطاء | النتيجة |
|---|---|---|---|---|---|---|
| 1 | `com.example.simulation.*` + اختبارات الجذر | 16 | 59 | 0 | 0 | PASS |
| 2 | `com.example.ui.PhaseG*` (بما فيه `PhaseG421T*` الجديد) | 13 | 91 | 0 | 0 | PASS |
| 3 | `com.example.ui.PhaseR*` + `com.example.ui.WorkspaceShell*` | 5 | 21 | 0 | 0 | PASS |
| 4 | `com.example.ui.PhaseV*` | 4 | 32 | 0 | 0 | PASS |
| **الإجمالي** | **جميع ملفات الاختبار على القرص (38/38)** | **38** | **203** | **0** | **0** | **PASS** |

- **مقارنة بخط الأساس (`G4.2.1`):** ارتفع العدد من `198/198` (37 صفاً) إلى `203/203` (38 صفاً) بإضافة 5 اختبارات جديدة دون أي تراجع.
- **ملاحظة:** تحذير إهمال مترجم قديم واحد في اختبار آخر خارج نطاق التعديل (`PhaseG3F1FefoRobolectricTest.kt:40` حول `createComposeRule`).

### ج) Lint وبناء Debug APK
- **الأمر:** `./gradlew :app:lintDebug :app:assembleDebug --console=plain` — `BUILD SUCCESSFUL in 2m 6s`.
- **Lint (`app/build/reports/lint-results-debug.xml`):** `0 errors / 52 warnings` (`0` تحذيرات أو أخطاء داخل `PhaseG421TNavigationIntegrityRobolectricTest.kt`).
- **Debug APK (`app/build/outputs/apk/debug/app-debug.apk`):**
  - الحالة: `UP-TO-DATE`
  - الحجم: `23,000,443` بايت (`21.93 MiB`)
  - `SHA-256`: `bd32cd68c589b45a21c89010f04e8acfe8366473010c2ba1d08e7990c518e7b1`

---

## 4. التحقق من نطاق التعديلات والقيود

- ملفات `app/src/main/**/*`: **`128/128` دون أي تعديل** (`modified_since_new_test = 0`).
- لم تتغيّر قواعد المحاكاة أو بيانات البذور أو معرفات ومسارات `WorkspaceModule` أو ملفات Gradle أو `AndroidManifest.xml`.
- لم يُبدأ العمل على `G4.2.2`.

---

## 5. القيود البيئية وحالة Git

- **الأجهزة الحقيقية والمحاكيات:** جميع النتائج أعلاه ناتجة عن اختبارات محلية (**JVM / Robolectric**). لا يتوفر جهاز Android فعلي أو محاكي أو `adb` في هذه البيئة.
- **Git:** لا يوجد مستودع `.git` مهيأ في بيئة العمل (`HAS_GIT=False`)، لذا **لم يُنشأ أي commit ولم يُجرَ أي push**، ولا يوجد commit hash. الرسالة المقترحة وفق Conventional Commits عند توفر Git:
  - `test(ui): add G4.2.1-T navigation backstack and pendingNavRequest integrity tests`
- **التوقف:** متوقف الآن بانتظار اعتماد المالك قبل بدء `G4.2.2`.
