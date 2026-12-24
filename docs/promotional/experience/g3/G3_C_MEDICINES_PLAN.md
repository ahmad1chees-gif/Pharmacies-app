# خطة التنفيذ — Phase G3-C: Premium Medicines Experience

> **المشروع:** Pharmaceutical Ecosystem (Android / Kotlin / Jetpack Compose / Offline-First / RTL)  
> **الهوية المعتمدة:** *Clinical Depth. Calm Precision.*  
> **النطاق الحصري:** قسم إدارة الأدوية (`app/src/main/java/com/example/ui/modules/medicines/`) واختباراته وتوثيقه فقط.  
> **الحالة:** قيد التنفيذ (بعد إغلاق G2 و G3-A و G3-B).

---

## 1. الأهداف

1. الارتقاء البصري والتشغيلي بكتالوج الأدوية مع سهولة استعراض عدد كبير من الأصناف.
2. تحسين البحث الفوري، وتصفية التصنيفات وحالة الصرف/المخزون (`Rx / OTC / منخفض`)، والفرز عبر شرائح واضحة دون إخفاء الخيارات خارج الشاشة.
3. تطوير لوحة تفاصيل الدواء بنمط **Master-Detail** متناسق بصرياً مع **POS (G3-A)** و**Inventory (G3-B)** مع تمييز الصف المحدد (`selectedKey`).
4. تحويل هيكل التعبئة والوحدات (`SimUnitSpec`) إلى بطاقة هرمية مرئية من 3 مستويات (`الكبرى → الوسطى → الصغرى`) دون تعديل أي قاعدة تسعير أو حساب.
5. عرض الدفعات الحية والصلاحية (بإعادة استخدام `BatchExpiryBadge` و`batchStatusTone` من وحدة المخزون) والبدائل الدوائية من البيانات الحية (`SimulationState` / `SimulationSelectors`) حصراً.
6. احترام إعداد الحركة `AUTO / REDUCED` (`PharmaTheme.reducedMotion`) مع انتقالات دقيقة وهادئة.
7. إقران **الأيقونة + اللون + التسمية النصية** معاً لتمييز الحالات والتصنيفات (عدم الاعتماد على اللون وحده).

---

## 2. حدود الأمان الصارمة (ممنوع المساس بها)

- عدم تعديل `SimulationStore` أو `SimulationReducer` أو `SimulationSelectors` أو `SimulationCalculators` أو `SimulationModels` أو `SimulationAction`.
- عدم تعديل Room أو المخطط أو الترحيلات أو `AndroidManifest.xml` أو `backup_rules.xml` أو `data_extraction_rules.xml`.
- عدم تعديل `app/build.gradle.kts` أو `gradle/libs.versions.toml` وعدم إضافة أي مكتبات خارجية أو أصول بصرية/صوتية جديدة.
- عدم حذف أي وظيفة قائمة أو أي `testTag` مستخدم في الاختبارات السابقة.
- عدم البدء في **Phase G3-D** قبل تسليم تقرير G3-C للمراجعة والاعتماد.

---

## 3. الملفات المستهدفة

| الملف | الدور |
|---|---|
| `app/src/main/java/com/example/ui/modules/medicines/MedicinesVisualComponents.kt` | مكونات العرض المرئية: شريط المؤشرات + شريط صحة المخزون الحي، شارات الحالة بأيقونة+لون+نص، بطاقة هرمية الوحدات، بطاقات الدفعات الحية والبدائل |
| `app/src/main/java/com/example/ui/modules/medicines/MedicineDetailAndEditor.kt` | لوحة تفاصيل الدواء المطورة (`MedicineDetailPanel`) ونموذج الإضافة/التعديل المطور (`MedicineEditorSheet`) |
| `app/src/main/java/com/example/ui/modules/medicines/MedicinesWorkspaceScreen.kt` | الشاشة الرئيسية بتوهج زمردي علوي خفيف، شريط تنبيهات مثبت، أدوات بحث وتصفية وفرز، و`MasterDetailPane` متجاوب |
| `app/src/test/java/com/example/ui/PhaseG3CMedicinesRobolectricTest.kt` | اختبارات Robolectric لأحجام الهاتف والتابلت والمظهر الداكن/الفاتح وإعداد الحركة `AUTO / REDUCED` وتكامل البيانات الحية |

---

## 4. معرّفات `testTag` المحفوظة والمضافة

- **محفوظة بالكامل:** `workspace_module_sec_02`، `med_add_button`، `med_feedback_banner`، `med_search_input`، `med_row_${med.id}`، `med_detail_panel`، `med_edit_button`، `med_add_to_pos_button`، `med_editor_sheet`، `med_input_trade_name`، `med_input_generic_name`، `med_input_strength`، `med_input_price`، `med_save_button`.
- **مضافة لتسهيل التحقق:** `med_overview_card`، `med_stock_health_bar`، `med_unit_hierarchy_card`، `med_filter_${key}`، `med_sort_${key}`، `med_reset_filters_button`، `med_alt_${altId}`، `med_unit_preview_card`.

---

## 5. خطة التحقق

1. تشغيل `:app:testDebugUnitTest` (الحزمة الكاملة — المستهدف `28` مجموعة، `0` إخفاق).
2. تشغيل `:app:lintDebug` (المستهدف `0` أخطاء).
3. تشغيل `:app:assembleDebug` وحساب حجم الـ APK وSHA-256 ومقارنته مع G3-B.
4. التحقق من مطابقة بصمات SHA-256 للملفات المحمية وملفات المحرك والبناء (`19/19`).
5. توثيق النتائج الفعلية والقيود (غياب محاكي فعلي وغياب مستودع Git) في `G3_C_IMPLEMENTATION_REPORT.md`.
