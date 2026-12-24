# تقرير تنفيذ المرحلة V4.2 — معالجة المشكلات التشغيلية الحرجة في تجربة الاستخدام

**المشروع:** `Pharmaceutical Ecosystem` (نسخة محاكاة تفاعلية تعليمية — Offline-First، عربية RTL، دينار عراقي IQD)
**المرجع:** `docs/promotional/ux-audit/v4.2/V4_2_PRE_IMPLEMENTATION_REVIEW.md` وسجل التدقيق V4.1 (`UX-001` إلى `UX-026`)
**تاريخ التوثيق:** 2026-12-22
**البيئة المنفّذة:** JVM / Robolectric (`SDK 36` و`SDK 29` ضمن اختبارات بدء التشغيل) + Gradle (`testDebugUnitTest`، `lintDebug`، `assembleDebug`)

> **تنويه بيئي صريح:** لم تُنفّذ اختبارات على جهاز فعلي (`Samsung Galaxy A7 (2018) / API 29`) أو محاكي Android حقيقي، كما لم يتم التقاط لقطات شاشة حقيقية لعدم توفر محاكي أو `adb` في بيئة التنفيذ. كذلك لا توجد مستودعات Git مهيأة (`HAS_GIT=False`)، لذا لم يُنشأ أي Commit محلي أو Hash.

---

## 1. ملخص تنفيذي

تم تنفيذ جميع بنود النطاق الأول المعتمد للمرحلة **V4.2** دون أي تعديل على محرك المحاكاة (`11/11` مطابقة SHA-256)، أو قاعدة بيانات Room ومخططها (`7/7` مطابقة للملفات المحمية)، أو صلاحيات الشبكة (`HAS_INTERNET=False`)، أو إعدادات النسخ الاحتياطي والخطوط المحلية (`cairo.ttf`، `ibm_plex_sans_arabic.ttf`).

**أبرز نتائج التحقق الفعلية:**
- **الاختبارات الآلية (JVM / Robolectric):** `107/107` ناجح (`24` حزمة اختبار، `0` فشل، `0` أخطاء، `0` تخطٍ)، وتشمل **12 دالة اختبار جديدة** في `PhaseV42RemediationRobolectricTest` تغطي السيناريوهات التشغيلية الـ 14 المطلوبة.
- **التحليل الساكن (`lintDebug`):** `0` أخطاء، `52` تحذيراً (دون زيادة عن خط الأساس V3)، `0` معلومات.
- **البناء (`assembleDebug`):** نجح — `app-debug.apk` بحجم `22,821,368` بايت (`21.76 MiB`) وبصمة SHA-256 موثّقة أدناه.

---

## 2. المشكلات المعالَجة والسبب الجذري والإصلاح المنفَّذ

| المعرّف | الوصف المختصر | السبب الجذري | الإصلاح المنفَّذ |
|---|---|---|---|
| `UX-005` | عدم تزامن الدفع المجزأ عند تغيّر إجمالي السلة أو الخصم، وإمكانية إرسال توزيع غير متوازن أو تعليق زر التوازن التلقائي عند تجاوز النقد للإجمالي | قيم `splitCashText` / `splitCardText` / `splitCreditText` كانت ثابتة ولا تتحدث عند تغيّر `netTotalIqd`؛ كما افتقر النموذج إلى شريط فرق صريح وحماية ضد الفائض | إضافة `LaunchedEffect(paymentMode, cartTotals.netTotalIqd)` يوازن التوزيع تلقائياً عند تغيّر الصافي دون المساس بالتعديل اليدوي طالما الإجمالي ثابت؛ إضافة شريط `pos_split_diff_banner` (متبقٍ/زائد/متوازن)، تلميح تعطيل `pos_checkout_validation_hint`، وتقييد آمن (`coerceIn`) لزر `pos_split_autobalance_button` |
| `UX-006` | غياب مرجع العميل في البيع الآجل | عقد محرك المحاكاة `CompleteSale` لا يتضمن حقل عميل وتُدار الذمم تجميعياً (`PhaseR4EngineUnitTest.kt:143`) | **احترام عقد المحرك 100%** دون تعديله أو اختلاق عملاء وهميين: فرض إدخال مرجع عميل غير فارغ (`pos_credit_customer_input`) في واجهة POS عند `CREDIT` أو `SPLIT` مع `splitCredit > 0`، وعرضه في الإيصال (`pos_receipt_customer_ref`)، وفي قائمة الفواتير على الهاتف (**compact rows**) **واللوحي (wide table)** ونافذة معاينة/إرجاع الفاتورة عبر خريطة جلسة آمنة بالـ Bundle (`listSaver`) تُمسح عند `Reset Demo` |
| `UX-001` / `UX-003` / `UX-019` | ضياع سياق البحث والتبويب والتمرير عند التنقل، وعدم تمرير الكيان من البحث الشامل والتنبيهات وبطاقة الدواء إلى المخزون | `AnimatedContent` كان يتخلص من حالة الوحدات عند التبديل، ومكالمات التنقل كانت تنقل `WorkspaceModule` فقط دون معرّف الكيان | إحاطة المحتوى داخل `WorkspaceShell` بـ `SaveableStateHolder` (`saveableStateHolder.SaveableStateProvider(activeModule.id)`) مع حفظ سلة المحاكاة في `SimulationStore`؛ إنشاء `WorkspaceNavRequest(seq, entityId, entityType)` لتوجيه نتائج `GlobalSearchSheet` و`NotificationsPanelSheet` ورابط `الأدوية → المخزون` إلى الكيان المطلوب مباشرة |
| `UX-002` | غياب تسلسل منطقي لزر الرجوع (`BackHandler`) قبل العودة للشاشة الرئيسية أو الخروج | معالجة الرجوع كانت تقفز للوحدة الرئيسية أو تتجاهل اللوحات المفتوحة والتبويبات الثانوية | تطبيق التسلسل الهرمي: حوار/نافذة/قائمة جانبية → لوحة تفاصيل مفتوحة → تبويب ثانوي → `moduleBackStack` → `ADMIN` في `WorkspaceShell` و`Medicines` و`Inventory` و`POS` و`Purchasing` و`Prescriptions` و`DigitalOffice` |
| `UX-007` | عدم ظهور القائمة والتفاصيل جنباً إلى جنب على الأجهزة اللوحية `1024dp` مع فتح القائمة الجانبية (`244dp`) | عرض المحتوى المتبقي (`~747dp`) كان أقل من حد القطع السابق `840.dp` في `MasterDetailPane` | خفض نقطة القطع في `MasterDetailPane` (`BusinessSurfaces.kt`) من `840.dp` إلى `720.dp` ليتوافق مع `PosWorkspaceScreen` |
| `UX-026` | فقدان مسودات أوامر الشراء والاستلام والوصفات عند تدوير الشاشة أو استعادة الحالة | استخدام `remember` غير القابل للحفظ في نماذج `CreatePoSheet` و`ReceiveGrnSheet` و`CreatePrescriptionSheet` | تحويل حالة المسودات إلى `rememberSaveable` عبر `listSaver<List<T>, String>` مسطّح وآمن مع `Bundle` عبر API 29–36، وتحديثات قائمة غير قابلة للتغيير (immutable)، ومسح تلقائي عند الإلغاء/الإغلاق دون تحويل المسودة إلى عملية معتمدة |

---

## 3. الملفات المضافة والمعدَّلة

### ملفات جديدة
- `app/src/main/java/com/example/ui/navigation/WorkspaceNavTarget.kt`
- `app/src/test/java/com/example/ui/PhaseV42RemediationRobolectricTest.kt`
- `docs/promotional/ux-audit/v4.2/V4_2_PRE_IMPLEMENTATION_REVIEW.md`
- `docs/promotional/ux-audit/v4.2/V4_2_IMPLEMENTATION_REPORT.md`

### ملفات إنتاج معدَّلة
- `app/src/main/java/com/example/ui/components/BusinessSurfaces.kt`
- `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt`
- `app/src/main/java/com/example/ui/shell/WorkspaceOverlays.kt`
- `app/src/main/java/com/example/ui/modules/pos/PosCartCheckoutPanel.kt`
- `app/src/main/java/com/example/ui/modules/pos/PosInvoicesReturnsSection.kt` (يشمل إصلاح عمود عرض مرجع العميل في الجدول العريض للأجهزة اللوحية بعد التقاطه أثناء التحقق)
- `app/src/main/java/com/example/ui/modules/pos/PosWorkspaceScreen.kt`
- `app/src/main/java/com/example/ui/modules/medicines/MedicinesWorkspaceScreen.kt`
- `app/src/main/java/com/example/ui/modules/inventory/InventoryWorkspaceScreen.kt`
- `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt`
- `app/src/main/java/com/example/ui/modules/purchasing/PurchasingSheets.kt`
- `app/src/main/java/com/example/ui/modules/prescriptions/PrescriptionsWorkspaceScreen.kt`
- `app/src/main/java/com/example/ui/modules/prescriptions/PrescriptionsSheets.kt`
- `app/src/main/java/com/example/ui/modules/digitaloffice/DigitalOfficeWorkspaceScreen.kt`

### ملفات اختبار حالية محدَّثة للتوافق مع `UX-007` (عرض Master-Detail جنباً إلى جنب على `1024dp`)
- `app/src/test/java/com/example/ui/PhaseR4ModulesIntegrationRobolectricTest.kt` (مطابقة `substring = true` لنص صف الدمج `RX-2026-503 • ...` داخل عمود القائمة المدمج)
- `app/src/test/java/com/example/ui/PhaseR5ModulesIntegrationRobolectricTest.kt` (مطابقة `substring = true` لنص صف الدمج `PO-2026-105 • ...` داخل عمود القائمة المدمج)

---

## 4. نتائج الاختبارات والتحقق الفعلي

### أ. اختبارات الوحدة وRobolectric (`./gradlew :app:testDebugUnitTest`)
- **الإجمالي:** `24` حزمة اختبار | `107` اختباراً | `0` فشل | `0` أخطاء | `0` تخطٍ
- **التمييز البيئي:** جميع الاختبارات نُفِّذت على **JVM / Robolectric** (`SDK 36`، مع `SDK 29` لاختبارات بدء التشغيل)؛ **لم تُنفَّذ** اختبارات جهاز فعلي (`Galaxy A7 2018 / Android 10`) أو محاكي Android.

**حزمة `PhaseV42RemediationRobolectricTest` (12 دالة تغطي السيناريوهات الـ 14):**
- تحديث الدفع المجزأ تلقائياً عند زيادة إجمالي السلة.
- تحديث الدفع المجزأ تلقائياً عند تطبيق خصم `10%`.
- منع البيع عند عدم توازن الدفع المجزأ (حالة متبقٍ وحالة مبلغ زائد) والتعافي الآمن عبر زر التوازن التلقائي.
- إلزامية مرجع العميل في البيع الآجل وعرضه في الإيصال وتبويب الفواتير.
- الحفاظ على نص البحث في الأدوية وعناصر سلة المحاكاة عند التنقل بين الأقسام.
- فتح تفاصيل الدواء والدفعة مباشرة من نتائج البحث الشامل.
- التزام `BackHandler` بالتبويب الثانوي وسجل الوحدات ولوحة التفاصيل قبل العودة إلى `ADMIN`.
- عرض القائمة والتفاصيل جنباً إلى جنب على عرض `1024dp` مع بقاء القائمة الجانبية مفتوحة.
- بقاء مسودات إنشاء أمر الشراء (`CreatePoSheet`) واستلام البضاعة (`ReceiveGrnSheet`) وإنشاء الوصفة (`CreatePrescriptionSheet`) بعد `StateRestorationTester.emulateSavedInstanceStateRestore()` دون إنشاء سجلات معتمدة.
- بقاء عقد المحرك ونتائج البيع الآجل المباشر (`CompleteSale(CREDIT)`) دون أي تغيير.

### ب. ملاحظة تصحيحية أثناء التحقق
أثناء تشغيل الاختبار الشامل تم اكتشاف وإصلاح نقطتين واقعيتين:
1. في `PosInvoicesReturnsSection.kt` كان مرجع العميل (`customerRef`) معروضاً في صفوف الهاتف (`compactRowContent`) وورقة المعاينة، لكنه غاب عن عمود `طريقة الدفع` في الجدول العريض للأجهزة اللوحية (`columns`). أُضيف عرضه تحت `paymentMode.labelAr` وتم إعادة تشغيل كامل حزمة الـ `107` اختبارات بنجاح.
2. في `PhaseV42RemediationRobolectricTest` كانت نقرة `pos_pay_SPLIT` / `pos_pay_CREDIT` تقع أسفل حد `768px` الرأسي داخل `verticalScroll` في اللوحة الجانبية (لأن `LazyRow` يلتقط `performScrollTo()` أفقياً فقط)، كما احتاجت `pos_split_diff_banner` إلى مطابقة النص داخل العقدة الفرعية و`med_row_` إلى `useUnmergedTree = true`.

### ج. التحليل الساكن (`./gradlew :app:lintDebug`)
- **الأخطاء (Errors/Fatal):** `0`
- **التحذيرات (Warnings):** `52` (دون تغيير عن خط الأساس V3)
- **المعلومات (Infos):** `0`

### د. البناء (`./gradlew :app:assembleDebug`)
- **الحالة:** `BUILD SUCCESSFUL`
- **الملف الناتج:** `app/build/outputs/apk/debug/app-debug.apk`
- **الحجم:** `22,821,368` بايت (`21.76 MiB`)
- **SHA-256:** `b72e5db1065be321ff4d5db354268dd68a92fbae3adf58aa0dafb7d0d3365258`

---

## 5. التحقق من الثوابت المحمية وحالة المحرك والتخزين

| الفحص | النتيجة |
|---|---|
| ملفات محرك المحاكاة (`11/11`) | مطابقة تامة (`ENGINE_MATCH=True`) — صفر تعديلات |
| الملفات المحمية — Manifest / Room / Migrations / Backup / Schema (`7/7`) | مطابقة تامة (`PROTECTED_MATCH=True`) — صفر تعديلات |
| صلاحية الإنترنت (`HAS_INTERNET`) | `False` (`Offline-First` بالكامل) |
| النسخ الاحتياطي (`android:allowBackup="false"`) | `True` |
| دعم الاتجاه (`android:supportsRtl="true"`) | `True` |
| الخطوط المحلية | `cairo.ttf` و`ibm_plex_sans_arabic.ttf` محفوظتان |
| حالة Git (`HAS_GIT`) | `False` — لا يوجد مستودع Git مهيأ، ولم يُنشأ أي Commit أو Push |

---

## 6. المشكلات المؤجلة (للمراحل V4.3 / V4.4)

بقيت المشكلات الأقل خطورة (`UX-004`، `UX-008` إلى `UX-018`، `UX-020` إلى `UX-025`) خارج نطاق المعالجة الحرجة في **V4.2** لتفادي تضخم النطاق والحفاظ على استقرار الإصلاحات الأساسية:
- **تحسينات مرونة التمرير والكثافة (V4.3):** استبدال `LazyRow` في شرائح الخصم وطريقة الدفع داخل `PosCartCheckoutPanel` بـ `FlowRow` (عند اعتمادها تصميمياً) لإلغاء التمرير المتداخل على اللوحات الجانبية الضيقة، وضبط كثافة ترويسات الجداول واللوحات الثانوية.
- **التلميع البصري المتقدم واختبارات الجهاز الفعلي (V4.4):** التحقق الميداني على `Samsung Galaxy A7 (2018) / Android 10 (API 29)`، التقاط لقطات شاشة حقيقية لعروض `360dp / 412dp / 768dp / 1024dp`، ومراجعة التحذيرات الـ 52 غير الحرجة في Lint.

---

## 7. حالة Git والالتزام بالسياسة

- **نتيجة الفحص:** `HAS_GIT=False` — البيئة الحالية لا تحتوي على مستودع Git مهيأ، لذا لم يُنشأ أي Commit محلي ولم يُخترع أي Commit Hash، ولم يتم تنفيذ أي Push.
- **رسالة Commit مقترحة عند تهيئة المستودع (وفق Conventional Commits):**
  `fix(ux): remediate critical V4.2 operational issues across POS, nav, and drafts`
