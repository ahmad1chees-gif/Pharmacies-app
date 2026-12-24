# تقرير تنفيذ المرحلة — Phase G3-C: Premium Medicines Experience

> **المشروع:** Pharmaceutical Ecosystem (Android / Kotlin / Jetpack Compose / Offline-First / RTL)  
> **الهوية المعتمدة:** *Clinical Depth. Calm Precision.*  
> **النطاق الحصري:** قسم إدارة الأدوية (`app/src/main/java/com/example/ui/modules/medicines/`) واختباراته وتوثيقه فقط.  
> **الحالة:** مكتملة ومحققة — **جاهزة للمراجعة والاعتماد (توقف قبل Phase G3-D)**.

---

## 1. ملخص ما تم تنفيذه

1. **كتالوج الأدوية والهوية البصرية:**
   - إضافة توهج زمردي علوي خفيف (`180.dp` بدون صور أو أصول نقطية) متناسق مع لوحة القيادة وPOS والمخزون.
   - تثبيت ترويسة الصفحة (`PharmaPageHeader`) مع زر الإضافة (`med_add_button`) وتثبيت شريط التنبيهات (`med_feedback_banner`) داخل `AnimatedVisibility` خارج `LazyColumn` ليظل مرئياً دائماً.
   - إنشاء `MedicinesKpiOverview` (`med_overview_card`) بـ `4` أعمدة على الشاشات المتوسطة والواسعة (`mediumColumns = 4`, `expandedColumns = 4`) وعمودين على الهاتف، مرفقاً بشريط **صحة التوفر الحي** (`med_stock_health_bar`) المحسوب مباشرة من `stockByMed` (توفر صحي / منخفض / نفذ).
2. **البحث والتصفية والفرز والاستجابة الفورية:**
   - الإبقاء على `TableToolbar` (`med_search_input`) مع عداد النتائج الحي وشرائح التصنيفات.
   - تنظيم مرشحات `Rx / OTC / منخفض المخزون` (`med_filter_*`) وخيارات الفرز (`med_sort_*`) داخل `FlowRow` مرن دون إخفاء الخيارات خارج الشاشة، مع أيقونات واضحة وزر مسح سريع للفلاتر (`med_reset_filters_button`) يظهر عند تفعيل أي فلتر أو بحث.
3. **لوحة تفاصيل الدواء بنمط Master-Detail:**
   - تمرير `selectedKey = selectedMedId` إلى `PharmaDataTable` لتمييز الصنف المحدد، وإضافة انتقال `AnimatedContent` هادئ يحترم `PharmaTheme.reducedMotion`.
   - استخراج `MedicineDetailPanel` (`med_detail_panel`) وإضافة **بطاقة هرم التعبئة والوحدات** (`med_unit_hierarchy_card`) من 3 مستويات (`1 كبرى → وسطى → صغرى`) من `SimUnitSpec` مباشرةً دون تغيير أي حساب.
   - ترقية **الدفعات المرتبطة** عبر `MedicineLinkedBatchCard` مع إعادة استخدام `BatchExpiryBadge` و`batchStatusTone` من وحدة المخزون، وإبراز الدفعة التالية وفق أولوية `FEFO`.
   - ترقية **البدائل الدوائية** عبر `MedicineAlternativeCard` (`med_alt_${alt.id}`) التفاعلية بلمس `>= 48.dp` مع أيقونة التصنيف والسعر وشارة `Rx` وحالة التوفر الحية.
4. **نموذج الإضافة والتعديل (`MedicineEditorSheet`):**
   - استبدال `LazyRow` بـ `FlowRow` لإظهار التصنيفات الخمسة مع أيقوناتها في آنٍ واحد.
   - إضافة بطاقة تبديل وصفة `Rx` واضحة، ومعاينة فورية لتحويل الوحدات (`med_unit_preview_card`)، ورسالة تحقق عبر `PharmaInlineBanner`.
5. **إمكانية الوصول (الأيقونة + اللون + التسمية النصية):**
   - إقران **الأيقونة + اللون + النص العربي** في `MedicineIconStatusPill` و`MedicineRxStatusChip` و`MedicineStockBadge` وبطاقات الدفعات والبدائل وشرائح التصنيف.
   - الحفاظ على `RTL` وأهداف لمس `>= 48.dp` وأيقونات `Icons.AutoMirrored.Filled.Assignment` و`ArrowForward` و`Sort`.

---

## 2. الملفات المضافة والمعدلة

| الحالة | الملف | الأسطر |
|---|---|---:|
| مضاف | `docs/promotional/experience/g3/G3_C_MEDICINES_PLAN.md` | — |
| مضاف | `app/src/main/java/com/example/ui/modules/medicines/MedicinesVisualComponents.kt` | 597 |
| مضاف | `app/src/main/java/com/example/ui/modules/medicines/MedicineDetailAndEditor.kt` | 561 |
| معدل | `app/src/main/java/com/example/ui/modules/medicines/MedicinesWorkspaceScreen.kt` | 597 |
| مضاف | `app/src/test/java/com/example/ui/PhaseG3CMedicinesRobolectricTest.kt` | 291 |
| مضاف | `docs/promotional/experience/g3/G3_C_IMPLEMENTATION_REPORT.md` | — |

---

## 3. نتائج التحقق الفعلية

### أ. حزمة الاختبارات الكاملة (`./gradlew :app:testDebugUnitTest`)
- **الحالة:** `BUILD SUCCESSFUL`
- **الإجمالي:** `28` مجموعة، `134` اختباراً، **`0` إخفاق، `0` خطأ، `0` متخطى**.
- **اختبارات G3-C الجديدة (`PhaseG3CMedicinesRobolectricTest`):** `7` اختبارات، **`0` إخفاق** (`19.307s`)، وتغطي:
  1. عرض التابلت العريض `1024dp` (`Master-Detail` بدون تداخل أو اقتطاع أفقي، شريط صحة التوفر، هرم الوحدات).
  2. البحث الفوري، مرشح `Rx`، الفرز، وزر مسح الفلاتر.
  3. التنقل الحي إلى بديل دوائي وتحديث `med_detail_panel`.
  4. نموذج الإضافة ومعاينة تحويل الوحدات وتثبيت `med_feedback_banner`.
  5. مزامنة الرصيد الحي الصالح للبيع مباشرة بعد عملية عزل حقيقية (`QuarantineBatchQuantity`).
  6. الهاتف `360dp` بنظام `Android 10 / API 29` والمظهر الفاتح وحركة `AUTO`.
  7. التابلت العمودي `768dp` والمظهر الداكن وحركة `REDUCED`.

### ب. تحليل Lint (`./gradlew :app:lintDebug`)
- **الحالة:** `BUILD SUCCESSFUL`
- **النتائج:** `LINT_FATAL=0`، `LINT_ERRORS=0`، `LINT_WARNINGS=54` (زيادة تحذيرين من نوع `ModifierParameter` فقط في `MedicinesVisualComponents.kt` عن خط الأساس `52`).
- **تحذيرات مترجم Kotlin في الكود المعدل/المضاف:** `0`.

### ج. بناء الحزمة (`./gradlew :app:assembleDebug`)
- **الحالة:** `BUILD SUCCESSFUL` (13s)
- **حجم APK:** `23,169,566` بايت (`22.10 MiB`)
- **الفرق عن G3-B (`23,665,401`):** `-495,835` بايت
- **الفرق عن G2 (`23,153,923`):** `+15,643` بايت
- **SHA-256:** `c08299468accbe3451d24a951c0ee52c6780cf8e6cb0ccf9a23262b5f17e2d55`

### د. سلامة الملفات المحمية والمحرك وOffline وRTL والخطوط
- **بصمات SHA-256 للملفات الـ 19 المحمية:** **`19/19` مطابقة تماماً** (`0` اختلاف).
- **`AndroidManifest.xml`:** `INTERNET` غير موجود (`False`)، `allowBackup="false"` (`True`)، `supportsRtl="true"` (`True`).
- **الخطوط المحلية:** `cairo.ttf` (`33,672` بايت) و`ibm_plex_sans_arabic.ttf` (`54,780` بايت) دون تغيير.
- **التبعيات الخارجية:** `0` مكتبات جديدة (`app/build.gradle.kts` و`gradle/libs.versions.toml` دون تغيير).

---

## 4. الملاحظات والقيود

- **الاختبارات على جهاز فعلي/محاكي:** غير متاحة في هذه البيئة؛ جميع الاختبارات المنفذة هي اختبارات **Robolectric على JVM المحلي** (تشمل محاكاة `API 29` و`360dp` و`768dp` و`1024dp`).
- **Git:** لا يوجد مستودع Git مهيأ (`.git` غير موجود)، لذا **لم يتم إنشاء commit أو تنفيذ push**. رسالة Commit المقترحة:
  `feat(medicines): implement Phase G3-C clinical depth medicines experience`
- **ملاحظة Lint غير معطلة:** يوجد تحذيرا `ModifierParameter` اختياريان في `MedicinesVisualComponents.kt` (`0` أخطاء).
- **بانتظار الاعتماد:** لم يتم البدء في **Phase G3-D** التزاماً بنطاق المهمة.
