# Phase G4.2.1 — Workspace Navigation & Interface Refinement (Batch 1 of 3)

**الحالة:** مكتمل ومُحقّق عبر الاختبارات المحلية (JVM / Robolectric) وبناء Debug APK — متوقف بانتظار مراجعة المالك واعتماده قبل بدء `G4.2.2`.
**التاريخ:** 2026-12-25
**النطاق:** الدفعة الأولى فقط (`G4.2.1`) وفق قرارات المالك المعتمدة. لم يُنفَّذ أي بند من `G4.2.2` أو `G4.2.3`.

---

## 1. قرارات المالك المطبّقة

1. تقسيم `G4.2` إلى ثلاث دفعات منفصلة (`G4.2.1` / `G4.2.2` / `G4.2.3`) مع التوقف للمراجعة بعد كل دفعة.
2. اعتماد **نقطة تنبيه هادئة بلا رقم** على زر «الأقسام» (`ws_bar_more`) في الهاتف وزر «الكل» (`ws_rail_more`) في الجهاز اللوحي المتوسط عند وجود إجراءات في أقسام مخفية، وإخفاؤها عند عدم وجودها.
3. الحفاظ الكامل على معرفات ومسارات `WorkspaceModule` دون أي تغيير (`sec_01`–`sec_10`)، وحصر إزالة `"01 • "` في نص العرض فقط.
4. إبقاء `invoiceCustomerRefs` خارج نطاق `G4.2`.
5. تثبيت القرار 3 بإزالة `ws_topbar_reset_button` من الشريط العلوي لجميع العروض وحصر إعادة الضبط داخل `SimulationControlSheet` مع نافذة تأكيد.

---

## 2. ملخص التعديلات المنفّذة

### الملفات المعدّلة (5 ملفات)
1. `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt`
   - إزالة استيراد `Icons.Filled.Refresh` غير المستخدم وإضافة `minimumInteractiveComponentSize`.
   - إزالة معامل `onRequestResetDemo` وحذف زر `ws_topbar_reset_button` من `WorkspaceTopUtilityBar` نهائياً على جميع أحجام الشاشات، مع إبقاء زر إعادة الضبط داخل `SimulationControlSheet` ونافذة التأكيد.
   - استخراج دالة `switchToModule(target, clearPendingRequest)`:
     - `navigateTo(target)` تستدعي `switchToModule(target, true)` لمسح أي `pendingNavRequest` قديم غير مستهلك.
     - `navigateWithEntity(...)` تستدعي `switchToModule(target, false)` عند وجود `entityId` غير فارغ (للحفاظ على الطلب الجديد فقط)، و`true` عند خلوّه.
     - منع إدراج تكرار متجاور داخل `moduleBackStack`.
   - إعادة كتابة `returnToSource(source)` لمسح `pendingNavRequest = null` والبحث عن `lastIndexOf(source.id)` في `moduleBackStack` وتقليص المكدس إلى `take(sourceIdx)` دون إنشاء حلقات تنقل، أو التحويل المباشر إلى `source.id` عند غيابه من المكدس.
   - إزالة البادئة العرضية `"${currentModule.navOrderLabel} • "` من العنوان الفرعي للشريط العلوي وإبقاء `currentModule.shortTitleAr` فقط.
   - جعل شريحة الوردية في الشريط العلوي (`Medium` و`Expanded`) قابلة للنقر (`ws_topbar_shift_chip`) مع هدف لمس `>= 48.dp` عبر `minimumInteractiveComponentSize()` للانتقال مباشرة إلى `WorkspaceModule.STAFF_SHIFTS`.
   - إضافة نقطة تنبيه هادئة بلا رقم `Badge(modifier = Modifier.testTag("ws_bar_more_dot"))` على `ws_bar_more` («الأقسام») عندما يكون لدى أي قسم خارج `compactPrimaryDestinations` قيمة `badgeCountFor(module) > 0`.
   - إضافة نقطة تنبيه هادئة بلا رقم `Badge(modifier = Modifier.testTag("ws_rail_more_dot"))` على `ws_rail_more` («الكل») عندما يكون لدى أي قسم خارج `mediumRailDestinations` قيمة `badgeCountFor(module) > 0`.

2. `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt`
   - إضافة `pendingSupplierId` عبر `rememberSaveable`.
   - معالجة `WorkspaceEntityType.SUPPLIER` داخل `LaunchedEffect(navRequest?.requestId)` مع التحقق من وجود المورد في `state.suppliers`؛ وفي حال غيابه يُعرض شريط خطأ عربي واضح دون فتح لوحة خاطئة.
   - تمرير `initialSelectedSupplierId = pendingSupplierId` و`onConsumeSupplierId = { pendingSupplierId = null }` إلى `SuppliersSection`.

3. `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt`
   - إضافة المعاملين الاختياريين `initialSelectedSupplierId: String? = null` و`onConsumeSupplierId: () -> Unit = {}` إلى `SuppliersSection`.
   - إضافة `LaunchedEffect(initialSelectedSupplierId)` لإعادة ضبط `balanceFilterKey` إلى `SupplierBalanceFilter.ALL.key` (حتى يظهر المورد لو كان مخفياً بمرشح سابق)، وفتح لوحة تفاصيل المورد المطلوب `selectedSupId = initialSelectedSupplierId`، ثم استدعاء `onConsumeSupplierId()`.

4. `app/src/test/java/com/example/ui/WorkspaceShellRobolectricTest.kt`
   - تحديث اختبار `dashboard reacts live to SimulationStore sale and Reset Demo restores baseline` ليفتح إعادة الضبط عبر `ws_demo_badge` ← `control_sheet_reset_demo_button` ← `ws_reset_confirm_button`.

5. `app/src/test/java/com/example/ui/PhaseV3PrecisionPolishRobolectricTest.kt`
   - تحديث اختبار التحقق ليؤكد غياب `ws_topbar_reset_button` (`assertCountEquals(0)`) ووجود زر إعادة الضبط داخل `demo_control_sheet`.

### الملفات المضافة (1 ملف اختبار + 1 ملف تقرير)
1. `app/src/test/java/com/example/ui/PhaseG421ShellAndSupplierRobolectricTest.kt` — **9 اختبارات** Robolectric تغطي جميع بنود `G4.2.1` السبعة:
   - غياب `ws_topbar_reset_button` عند `360dp` وعمل إعادة الضبط عبر `SimulationControlSheet` ونافذة التأكيد.
   - غياب `ws_topbar_reset_button` وفتح شريحة الوردية `ws_topbar_shift_chip` لقسم `STAFF_SHIFTS` عند `768dp`.
   - غياب `ws_topbar_reset_button` وفتح شريحة الوردية `ws_topbar_shift_chip` لقسم `STAFF_SHIFTS` عند `1024dp`.
   - إزالة بادئة `01 •` / `05 •` من العنوان الفرعي للشريط العلوي مع ثبات جميع معرفات ومسارات `WorkspaceModule`.
   - اختيار مورد من `GlobalSearchSheet` يفتح `PURCHASING` / `SUPPLIERS` ويعيد المرشح إلى `ALL` ويفتح `sup_detail_panel` للمورد المطلوب، وعدم إعادة فتحه عند المغادرة والعودة عبر التنقل المباشر.
   - عرض رسالة خطأ عربية واضحة عند استقبال `WorkspaceNavRequest` لمورد غير موجود دون فتح لوحة تفاصيل.
   - تقليص `moduleBackStack` داخل `returnToSource` عند العودة من `INVENTORY` إلى `PURCHASING` دون إنشاء حلقة عند الضغط على زر الرجوع.
   - إظهار `ws_bar_more_dot` بلا أي نص/رقم على `360dp` مع البيانات الافتراضية، واختفاؤها تماماً بعد تصفير طلبات الشراء المفتوحة والوصفات المعلّقة.
   - إخفاء `ws_rail_more_dot` على `768dp` عندما لا تملك الأقسام المخفية إجراءات (`badgeCountFor == 0`).
2. `docs/promotional/experience/g4/G4_2_1_IMPLEMENTATION_REPORT.md` (هذا التقرير).

---

## 3. نتائج الاختبارات والتحقق الفعلي

> أُجريت الاختبارات محلياً عبر **JVM / Robolectric** في أربع دفعات متتالية لتفادي مهلة دفق Gradle عند تشغيل الحزمة كاملة في أمر واحد. لم يُنفَّذ أي اختبار على جهاز Android حقيقي أو محاكي (`adb` غير متوفر في بيئة البناء).

| الدفعة | النطاق | الصفوف | الاختبارات | الفشل | الأخطاء | النتيجة |
|---|---|---|---|---|---|---|
| 1 | `com.example.simulation.*` + اختبارات الجذر | 16 | 59 | 0 | 0 | PASS |
| 2 | `com.example.ui.PhaseG*` (بما فيه `PhaseG421*` الجديد) | 12 | 86 | 0 | 0 | PASS |
| 3 | `com.example.ui.PhaseR*` + `com.example.ui.WorkspaceShell*` | 5 | 21 | 0 | 0 | PASS |
| 4 | `com.example.ui.PhaseV*` | 4 | 32 | 0 | 0 | PASS |
| **الإجمالي** | **جميع ملفات الاختبار على القرص (37/37)** | **37** | **198** | **0** | **0** | **PASS** |

- **مقارنة بخط الأساس (`G4.1`):** ارتفع العدد من `189/189` (36 صفاً) إلى `198/198` (37 صفاً) بإضافة 9 اختبارات جديدة دون أي تراجع.
- **ملاحظة تنفيذية:** فشلت 3 تأكيدات في التشغيل الأول للاختبارات المستهدفة فقط بسبب: (أ) استخدام `performScrollTo()` على زر داخل `Column` غير قابلة للتمرير في `SimulationControlSheet`، و(ب) تطابق نص `"لوحة التحكم"` بين الشريط العلوي والقائمة الجانبية فتم تقييده داخل `ws_top_bar`. تم تصحيح الاختبارات وإعادة تشغيلها بنجاح كامل (`26/26`).
- **تنبيه مترجم Kotlin قديم (خارج نطاق التعديل):** تحذير واحد غير مؤثر في `PurchasingDetailPanels.kt:385` (`Unnecessary safe call on a non-null receiver`) تُرك كما هو حفاظاً على نطاق التعديل.

### Lint وبناء APK
- **الأمر:** `./gradlew :app:lintDebug :app:assembleDebug --console=plain` — `BUILD SUCCESSFUL in 2m 21s`.
- **Lint (`app/build/reports/lint-results-debug.xml`):** `0 errors / 52 warnings` (`0` تحذيرات أو أخطاء داخل أي من الملفات الستة المعدّلة/المضافة في `G4.2.1`).
- **Debug APK (`app/build/outputs/apk/debug/app-debug.apk`):**
  - الحجم: `23,697,661` بايت (`22.60 MiB`)
  - `SHA-256`: `b18f21de9bb31cc006479e78d89f98551dcb3072eb7fadef0dd36d86d49a10a2`

---

## 4. التحقق من الملفات المحمية وخارج النطاق

تم فحص **20 ملفاً محمياً** عبر مقارنة وقت التعديل (`modified_since_edit = 0`):
- `app/build.gradle.kts`, `build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/example/ui/navigation/WorkspaceModule.kt` (ثبات المعرفات والمسارات)
- `app/src/main/java/com/example/ui/navigation/WorkspaceNavTarget.kt`
- `app/src/main/java/com/example/ui/shell/WorkspaceOverlays.kt`
- جميع ملفات `app/src/main/java/com/example/simulation/**/*.kt`
- جميع ملفات `app/src/main/java/com/example/data/local/**/*.kt`

لم يُعدَّل `invoiceCustomerRefs`، ولم تُضف أي مكتبات أو موارد أو أصول جديدة.

---

## 5. القيود والمخاطر المتبقية وحالة Git

- **Git:** لا يوجد مستودع `.git` مهيأ في بيئة العمل (`HAS_GIT=False`)، لذا **لم يُنشأ أي commit ولم يُجرَ أي push**، ولا يوجد hash لتسجيله. الرسالة المقترحة وفق Conventional Commits عند التهيئة لاحقاً:
  - `feat(ui): refine workspace top bar, backstack, supplier deep-link, and hidden-action dots (G4.2.1)`
- **الأجهزة الحقيقية:** لا يتوفر جهاز Android فعلي أو محاكي في هذه البيئة؛ لذا فإن التفاعلات البصرية الدقيقة (تأثير النقطة الهادئة في الوضع الداكن/الفاتح، مساحة هدف اللمس لشريحة الوردية على شاشة `768dp` مع نص عربي طويل) لم تُختبر بصرياً على جهاز فعلي رغم نجاحها في Robolectric.
- **ملاحظة خاصة بنقطة `ws_rail_more_dot`:** في العرض المتوسط (`768dp`)، الأقسام المخفية حالياً هي `FINANCE` و`STAFF_SHIFTS` و`DIGITAL_OFFICE` و`ANALYTICS`، وجميعها تُعيد `badgeCountFor == 0` حالياً؛ لذا لن تظهر النقطة على `ws_rail_more` إلا إذا أُضيفت لاحقاً عدادات إجراءات حقيقية لأي من هذه الأقسام ضمن مرحلة معتمدة.
- **التوقف:** لم يُبدأ العمل على `G4.2.2` أو `G4.2.3` بانتظار مراجعة المالك واعتماده.
