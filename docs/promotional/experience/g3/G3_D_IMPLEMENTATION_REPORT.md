# تقرير تنفيذ المرحلة — Phase G3-D: Premium Purchasing Experience

> **المشروع:** Pharmaceutical Ecosystem (Android / Kotlin / Jetpack Compose / Offline-First / RTL)  
> **الهوية المعتمدة:** *Clinical Depth. Calm Precision.*  
> **النطاق الحصري:** قسم المشتريات والموردين (`app/src/main/java/com/example/ui/modules/purchasing/`) + إصلاح تحذيري `ModifierParameter` في `MedicinesVisualComponents.kt` + اختبارات وتوثيق G3-D فقط.  
> **الحالة:** مكتملة ومحققة — **جاهزة للمراجعة والاعتماد (توقف قبل Phase G4)**.

---

## 1. ملخص ما تم تنفيذه

1. **إصلاح تحذيري `ModifierParameter` في G3-C دون تغيير السلوك:**
   - إعادة ترتيب المعامل `modifier: Modifier = Modifier` ليكون أول معامل اختياري في `MedicineRxStatusChip` و`MedicineStockBadge` داخل `MedicinesVisualComponents.kt` (جميع الاستدعاءات تستخدم named arguments). انخفض إجمالي تحذيرات Lint من `54` إلى **`52`** مع **`0` ملاحظات** في كلٍ من `medicines/` و`purchasing/`.
2. **عرض دورة الشراء ومراحلها (`PurchasingOverviewCard` + `PoStageStepper`):**
   - إضافة توهج زمردي علوي خفيف (`180.dp` بدون صور أو أصول نقطية)، وتثبيت الترويسة (`po_create_button`) وشريط التبويبات (`po_tab_orders`، `po_tab_grn`، `po_tab_suppliers`) وشريط التنبيهات (`po_feedback_banner`) خارج `LazyColumn`.
   - إنشاء `PurchasingOverviewCard` (`po_overview_card`) بـ `4` أعمدة على التابلت (`mediumColumns = 4`, `expandedColumns = 4`) وعمودين على الهاتف، مع شريط توزيع حالات الطلبات الحي (`po_status_distribution_bar`).
   - إضافة مخطط مراحل حي `PoStageStepper` (`po_stage_stepper`) داخل `PoDetailPanel` يعكس حالة الطلب الفعلية عبر `PO → GRN → فاتورة → سداد`.
   - ترقية بنود أمر الشراء عبر `PoLineProgressCard` مع شريط تقدم الاستلام والتكلفة الفعالة بعد `FOC`.
3. **إنشاء أوامر الشراء ومراجعتها (`CreatePoSheet`):**
   - استبدال `LazyRow` بـ `FlowRow` لاختيار المورد والأصناف (`po_pick_med_${med.id}`)، ومعاينة فورية للتكلفة الفعالة بعد `FOC`، وبطاقة **ملخص المراجعة** (`po_review_summary_card`) للكميات المدفوعة والبونص والإجمالي، ورسائل تحقق عبر `PharmaInlineBanner` مع الحفاظ الكامل على `DraftPoLinesSaver`.
4. **نماذج الاستلام الجزئي والكامل (`ReceiveGrnSheet`):**
   - تغليف كل بند ببطاقة منظمة توضح المتبقي للاستلام، وإضافة أزرار تعبئة سريعة (`كامل المتبقي` / `تصفير`)، وشارة صلاحية حية (`BatchExpiryBadge`) مرتبطة بحقل أيام الصلاحية، ومعاينة التكلفة الفعالة للدفعة مع الحفاظ على `DraftReceiveLinesSaver`.
5. **معاينة مستندات الشراء والفواتير (`GrnDocumentCard` + `po_invoice_preview_card`):**
   - ترقية بطاقات `GRN` (`grn_doc_${grn.grnNumber}`) لعرض رقم أمر الشراء المرتبط، ملخص الكميات المدفوعة و`FOC`، القيمة الاسمية للمستند، وشارة صلاحية كل دفعة.
   - إضافة بطاقة معاينة فاتورة المورد الحية (`po_invoice_preview_card`) داخل `PoDetailPanel` بمجرد إصدار الفاتورة من `state.financialEntries`.
6. **واجهة الموردين والمدفوعات والأرصدة (`SuppliersSection` + `SupplierDetailPanel` + `SupplierPaymentDialog`):**
   - إضافة مرشحات رصيد المورد (`sup_filter_all`، `sup_filter_due`، `sup_filter_settled`) وتمييز الصف المحدد (`selectedKey`).
   - عرض ملخص الذمم والفواتير والمدفوعات، روابط سريعة لطلبات الشراء المرتبطة، وسجل القيود المالية الحية (`SUPPLIER_INVOICE` و`SUPPLIER_PAYMENT_CASH`) عبر `SupplierLedgerEntryRow`.
   - ترقية `SupplierPaymentDialog` بأزرار نسب سريعة (`25%`، `50%`، `كامل`) ومعاينة المتبقي بعد السداد.
7. **الانتقالات و`RTL` وإمكانية الوصول:**
   - انتقالات `AnimatedContent` و`AnimatedVisibility` تحترم `PharmaTheme.reducedMotion` (`AUTO / REDUCED`)، وأيقونات `AutoMirrored`، وإقران **الأيقونة + اللون + التسمية النصية** دائماً، وأهداف لمس `>= 48.dp`.

---

## 2. الملفات المضافة والمعدلة

| الحالة | الملف | الأسطر |
|---|---|---:|
| معدل | `app/src/main/java/com/example/ui/modules/medicines/MedicinesVisualComponents.kt` | 598 |
| مضاف | `docs/promotional/experience/g3/G3_D_PURCHASING_PLAN.md` | — |
| مضاف | `app/src/main/java/com/example/ui/modules/purchasing/PurchasingVisualComponents.kt` | 565 |
| مضاف | `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt` | 601 |
| معدل | `app/src/main/java/com/example/ui/modules/purchasing/PurchasingSheets.kt` | 698 |
| معدل | `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt` | 537 |
| مضاف | `app/src/test/java/com/example/ui/PhaseG3DPurchasingRobolectricTest.kt` | 238 |
| مضاف | `docs/promotional/experience/g3/G3_D_IMPLEMENTATION_REPORT.md` | — |

---

## 3. نتائج التحقق الفعلية

### أ. حزمة الاختبارات الكاملة (`./gradlew :app:testDebugUnitTest`)
- **الحالة:** `BUILD SUCCESSFUL`
- **الإجمالي:** `29` مجموعة، `139` اختباراً، **`0` إخفاق، `0` خطأ، `0` متخطى**.
- **اختبارات G3-D الجديدة (`PhaseG3DPurchasingRobolectricTest`):** `5` اختبارات، **`0` إخفاق** (`18.334s`)، وتغطي:
  1. عرض التابلت العريض `1024dp` (`po_overview_card`، شريط الحالات، مرشحات الحالة، `po_detail_panel`، `po_stage_stepper` بدون تداخل أو اقتطاع).
  2. نموذج إنشاء `PO` وملخص المراجعة وتثبيت `po_feedback_banner`.
  3. دورة الشراء الكاملة (`PO ← استلام GRN ← زيادة المخزون الحي ← معاينة الفاتورة ← بطاقة مستند GRN ← سداد جزئي للمورد وتحديث الذمة`).
  4. الهاتف `360dp` بنظام `Android 10 / API 29` والمظهر الفاتح وحركة `AUTO`.
  5. التابلت العمودي `768dp` والمظهر الداكن وحركة `REDUCED`.

### ب. تحليل Lint (`./gradlew :app:lintDebug`)
- **الحالة:** `BUILD SUCCESSFUL`
- **النتائج:** `LINT_FATAL=0`، `LINT_ERRORS=0`، **`LINT_WARNINGS=52`**، **`MED_ISSUES=0`**، **`PUR_ISSUES=0`**.
- **تحذيرات مترجم Kotlin:** `0`.

### ج. بناء الحزمة (`./gradlew :app:assembleDebug`)
- **الحالة:** `BUILD SUCCESSFUL` (9s)
- **حجم APK:** `23,169,461` بايت (`22.10 MiB`)
- **الفرق عن G3-C (`23,169,566`):** `-105` بايت
- **الفرق عن G3-B (`23,665,401`):** `-495,940` بايت
- **الفرق عن G2 (`23,153,923`):** `+15,538` بايت
- **SHA-256:** `c2d719d56559c1f471d6e8ccf2e4d4a3e9af4060ae4c13a61140990ac8620ad5`

### د. سلامة الملفات المحمية والمحرك وOffline وRTL والخطوط
- **بصمات SHA-256 للملفات الـ 19 المحمية:** **`19/19` مطابقة تماماً** (`0` اختلاف).
- **`AndroidManifest.xml`:** `INTERNET` غير موجود (`False`)، `allowBackup="false"` (`True`)، `supportsRtl="true"` (`True`).
- **الخطوط المحلية:** `cairo.ttf` (`33,672` بايت) و`ibm_plex_sans_arabic.ttf` (`54,780` بايت) دون تغيير.
- **التبعيات الخارجية:** `0` مكتبات جديدة (`app/build.gradle.kts` و`gradle/libs.versions.toml` دون تغيير).

---

## 4. الملاحظات والقيود

- **الاختبارات على جهاز فعلي/محاكي:** غير متاحة في هذه البيئة؛ جميع الاختبارات المنفذة هي اختبارات **Robolectric على JVM المحلي**.
- **Git:** لا يوجد مستودع Git مهيأ (`.git` غير موجود)، لذا **لم يتم إنشاء commit أو تنفيذ push**. رسالة Commit المقترحة:
  `feat(purchasing): implement Phase G3-D clinical depth purchasing lifecycle`
- **بانتظار الاعتماد:** لم يتم البدء في **Phase G4** التزاماً بنطاق المهمة.
