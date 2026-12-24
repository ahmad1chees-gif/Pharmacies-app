# خطة التوصيات والإصلاح المقترحة — Phase G3-E Remediation Plan

> **حالة التنفيذ:** خطة مقترحة فقط (**لم يتم تنفيذ أي تعديل برمجي** التزاماً بقيود القراءة فقط لمرحلة `Phase G3-E`).  
> يُوصى باعتمادها كمرحلة صغيرة محكمة (`Phase G3-F — Cross-Module Consistency Remediation`) قبل فتح `Phase G4`.

---

## الدفعة 1 — إصلاحات الدقة الدلالية والوظيفية (أولوية قصوى، جهد صغير، بدون تعديل المحرك)

1. **`G3E-001` — تصحيح مؤشر مرحلة السداد في `Purchasing`:**
   - استبدال شرط `any { supplierId == activePo.supplierId }` بفحص يعرض بدقة رصيد المورد (`supplierOutstandingIqd(state, supplierId) == 0` للسداد الكامل، وتمييز `"سداد جزئي على المورد"` مع عرض المبلغ المتبقي عند وجود دفعات دون تصفير الرصيد).
   - **الملفات:** `PurchasingWorkspaceScreen.kt`, `PurchasingVisualComponents.kt`.
2. **`G3E-002` — توحيد حساب `FEFO` في `Medicines`:**
   - استبدال الفلتر اليدوي في `MedicineDetailAndEditor.kt:94-98` بـ `SimulationCalculators.selectFefoEligibleBatches(state.batches, medicine.id).firstOrNull()?.id`.
   - **الأثر:** تطابق `100%` بين `Medicines` و`Inventory` و`POS` دون المساس بالمحرك.
3. **`G3E-005` & `G3E-006` — تنظيف نصوص المشتريات:**
   - تعريب `"ORDERED"` و`"PARTIALLY_RECEIVED"` في `PurchasingDetailPanels.kt:266`.
   - استبدال `linkedInvoice.id.takeLast(8).uppercase()` في `:152` برقم مرجعي واضح مستمد من `po.poNumber`.
4. **`G3E-007` & `G3E-008` — سلامة الحالة والتنقل الخلفي:**
   - تحويل `qtyMap` في `PosInvoicesReturnsSection.kt:298-302` إلى `rememberSaveable` بمُحفظ خريطة (`mapSaver`/`listSaver`).
   - إضافة `BackHandler` في `SuppliersSection` (`PurchasingDetailPanels.kt`) عند `selectedSupId != null`.
5. **`G3E-014` — حماية سطر السلة المفقود في `PosCartCheckoutPanel.kt:292`:**
   - عرض صف تنبيهي بزر حذف بدلاً من `return@forEach`.

---

## الدفعة 2 — إغلاق الروابط العميقة بين الأقسام الأربعة

1. **`G3E-003` — ربط ثنائي الاتجاه باستخدام `WorkspaceNavRequest` القائم:**
   - `Purchasing` (`GrnDocumentCard` و`PoDetailPanel`) → فتح الدفعة المستلمة مباشرةً في `Inventory` عبر `entityId = line.batchId, entityType = "bat"`.
   - `POS` (`saleReturns` table) → إضافة نقر/معاينة للانتقال للدفعة المعزولة `Q-*` في `Inventory`.
   - `POS` (`catalog` row) → إجراء ثانوي خفيف (أيقونة تفاصيل/دفعات) لفتح الصنف في `Medicines` أو دفعاته في `Inventory`.
   - `Inventory` (`BatchDetailPanel`) → أزرار ثانوية `"عرض الدواء"` (`Medicines`) و`"فتح للبيع"` (`POS`).
2. **`G3E-012` — ترقية رابط `Medicines → Inventory`:**
   - تصفية `BatchesSection` بـ `medicineId` الدقيق بدلاً من تمرير `tradeName` لنص البحث.

---

## الدفعة 3 — توحيد المكونات البصرية والانتقالات واللغة العربية

1. **`G3E-009` — توحيد شارة الحالة الأيقونية:**
   - إضافة `icon: ImageVector? = null` إلى `BusinessStatusChip` في `PharmaDataTable.kt:63`.
   - حذف `MedicineIconStatusPill` و`PurchasingIconStatusPill` بعد الترحيل إليها.
   - إضافة أيقونات دلالية خفيفة لشارات `POS` و`Inventory` (`BatchExpiryBadge`).
2. **`G3E-011` — توحيد الانتقالات والترويسات ووحدة الكمية:**
   - إضافة `AnimatedContent` (محترماً `reducedMotion`) عند تبديل التبويبات في `POS` و`Inventory` لتطابق `Purchasing`.
   - توحيد موضع/وجود شارة الحالة التجريبية أو العدّاد في `PharmaPageHeader` عبر الأقسام الأربعة.
   - إضافة وحدة `"علبة"` / شارة متسقة لرصيد `POS` في الوضعين العريض والمدمج.
3. **`G3E-013` — توحيد المصطلحات:**
   - استبدال `"(IQD)"` بـ `"د.ع"` في تسميات حقول الإدخال (`POS`, `Medicines`, `Purchasing`).
   - تقليل تكرار الاختصارات (`PO/GRN`) حيث يكفي الوصف العربي في عناوين الجداول والشارات، وتوطين القيمة الافتراضية لـ `DemoDataIndicator` (`PharmaDataTable.kt:98`).

---

## الدفعة 4 — تفكيك الملفات الكبرى وتوسيع مصفوفة الاختبار

1. **`G3E-010` — تفكيك الملفات التي تتجاوز `500` سطر (بدون تغيير السلوك):**
   - `PosCartCheckoutPanel.kt` (812) ← `PosCartLinesCard.kt` + `PosPaymentPanel.kt` + `PosReceiptSheet.kt`.
   - `InventoryWorkspaceScreen.kt` (706) ← `InventoryBatchesSection.kt` + `InventoryBatchDialogs.kt`.
   - `PurchasingSheets.kt` (698) ← `CreatePoSheet.kt` + `ReceiveGrnSheet.kt` + `SupplierPaymentSheet.kt`.
   - `PurchasingDetailPanels.kt` (601) ← `PoDetailPanel.kt` + `SuppliersSection.kt`.
2. **`G3E-015` — ترقية قائمة `GRN` إلى `items(key = ...)` داخل `LazyColumn`.**
3. **`G3E-004` — سد فجوات الاختبار الآلي:**
   - إضافة اختبار `1440dp` للأقسام الأربعة.
   - إضافة اختبارات `darkTheme = true` و`MotionPreference.REDUCED` عند `360dp` و`1024dp`.
   - إضافة اختبار تكامل UI حقيقي يمرّ عبر `WorkspaceShell` (`Purchasing → Inventory batch`, `Medicines → Inventory exact med`, `POS return → Inventory quarantine batch`).
   - اختبار حالة `daysToExpiry <= 0` مع `AVAILABLE` في `Medicines`.
   - اختبار `BackHandler` في `SuppliersSection` وحفظ كميات المرتجع عند التدوير.
4. **`G3E-016` — التحقق اليدوي المستهدف:**
   - تشغيل نسخة `debug` على جهاز `Samsung Galaxy A7 (2018) / Android 10 / API 29` لقياس سلاسة التمرير، وضوح `RTL`، `IME Insets`، وتكبير الخطوط.

---

## معايير الخروج المقترحة قبل بدء `Phase G4`
- إغلاق جميع بنود **`HIGH`** (`G3E-001`..`G3E-004`) وبنود **`MEDIUM`** الوظيفية (`G3E-005`..`G3E-009`, `G3E-011`, `G3E-012`).
- بقاء `0` أخطاء `Lint` و`0` تحذيرات داخل الأقسام الأربعة.
- بقاء `19/19` ملفاً محمياً مطابقاً لبصمة `SHA-256`.
- نجاح `:app:testDebugUnitTest` و`:app:lintDebug` و`:app:assembleDebug` بعد التعديلات مع توسيع الاختبارات على `1440dp` والوضع الداكن.
