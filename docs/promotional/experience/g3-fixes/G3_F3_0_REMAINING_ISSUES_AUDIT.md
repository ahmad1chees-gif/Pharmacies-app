# Phase G3-F3.0 — تدقيق المشكلات المتبقية بعد G3-F1.2.1 و G3-F2.1

**النوع:** READ-ONLY AUDIT — لا توجد أي تعديلات برمجية.
**النطاق:** إعادة فحص المشكلات الست عشرة (`G3E-001` إلى `G3E-016`) المسجلة في `docs/promotional/experience/g3-audit/` مقابل **الشيفرة الحالية الفعلية** بعد إغلاق:
- `G3-F1.2.1` — تصحيحات سداد الموردين و`FEFO` وتنظيف `lintDebug`.
- `G3-F2.1` — التنقل السياقي ثنائي الاتجاه بين الأقسام الأربعة.

**قاعدة التحقق:** لم يُعتمد على حالة المشكلة في الوثائق السابقة وحدها؛ تم التحقق من الملفات والدوال والاختبارات الحالية مباشرةً، دون تشغيل حزمة الاختبارات الكاملة ودون تعديل أي ملف Kotlin أو XML أو Gradle أو Test أو Room أو Simulation Engine أو SeedData.

---

## 1. ملخص تنفيذي

من أصل **16 مشكلة** مسجلة في تدقيق `G3-E`:

| التصنيف | العدد | المعرفات |
|---|---:|---|
| `FIXED` | **4** | `G3E-001`, `G3E-002`, `G3E-003`, `G3E-012` |
| `PARTIALLY FIXED` | **1** | `G3E-006` |
| `OPEN` | **11** | `G3E-004`, `G3E-005`, `G3E-007`, `G3E-008`, `G3E-009`, `G3E-010`, `G3E-011`, `G3E-013`, `G3E-014`, `G3E-015`, `G3E-016` |
| `INVALIDATED` | **0** | — |

توزيع القرارات الهندسية المقترحة:

| القرار | العدد | المعرفات |
|---|---:|---|
| `ACCEPT` (مغلقة ومثبتة) | **4** | `G3E-001`, `G3E-002`, `G3E-003`, `G3E-012` |
| `FIX` (تستحق المعالجة قبل G4) | **6** | `G3E-004`, `G3E-005`, `G3E-006`, `G3E-007`, `G3E-008`, `G3E-014` |
| `DEFER` (مؤجلة / تجميلية / بيئية) | **6** | `G3E-009`, `G3E-010`, `G3E-011`, `G3E-013`, `G3E-015`, `G3E-016` |

**الخلاصة العملية:**
المشكلات الأشد خطورةً في صحة البيانات والتنقل الأساسي (`G3E-001`، `G3E-002`، `G3E-003`، `G3E-012`) **مغلقة فعلياً ومثبتة بالاختبارات والشيفرة**. ما تبقى قبل الانتقال إلى `Phase G4` هو **حزمة إصلاح صغيرة ومنخفضة المخاطر** (مرحلتا `G3-F3.1` و`G3-F3.2`):
- **5 إصلاحات UI/حالة محدودة** (`G3E-005`، `G3E-006`، `G3E-007`، `G3E-008`، `G3E-014`) دون المساس بمحرك المحاكاة أو Room أو التبعيات.
- **توسيع تغطية اختبارات Robolectric** لمقاس `1440dp` والوضع الداكن عند `360dp` و`1024dp` للأقسام التشغيلية الأربعة (`G3E-004`).

أما التحسينات التجميلية أو المعمارية واسعة النطاق (`G3E-009`، `G3E-010`، `G3E-011`، `G3E-013`، `G3E-015`) فتؤجل لتفادي مخاطر الانحدار دون عائد تشغيلي مباشر، بينما يبقى قياس الأداء على جهاز فعلي (`G3E-016`) إجراءً يدوياً خارج بيئة السحابة.

---

## 2. الجدول الشامل لحالة المشكلات (`G3E-001` إلى `G3E-016`)

| Issue ID | الوصف | الحالة | دليل الحالة | الأثر | القرار | السبب |
|---|---|---|---|---|---|---|
| `G3E-001` | خطأ تحديد حالة سداد أوامر الشراء بالاعتماد على أي دفعة تاريخية لنفس المورد | `FIXED` | `PurchasingWorkspaceScreen.kt:531,545` (`invoicePaymentSummary`)؛ `PurchasingDetailPanels.kt:101,112-114,136,287-323` (`PoStageStepper` عبر `invoicePaymentStatus`)؛ `PurchasingVisualComponents.kt:593-660` (`SupplierLedgerEntryRow`)؛ `PhaseG3F12SupplierPaymentUnitTest` (5 اختبارات) و`PhaseG3F12SupplierPaymentRobolectricTest` (3 اختبارات) | Critical | `ACCEPT` | أُصلح جذرياً عبر ربط الدفعات بـ `linkedInvoiceEntryId` وغياب أي أثر لـ `supplierHasPayment`. ملاحظة ثانوية: تحذير Kotlin بسيط `onPayInvoice?.invoke()` عند `PurchasingDetailPanels.kt:384` غير مؤثر وظيفياً. |
| `G3E-002` | خطأ تحديد الدفعة التالية في حساب `FEFO` داخل تفاصيل الدواء | `FIXED` | `MedicineDetailAndEditor.kt:96-97` (تفويض مباشر إلى `SimulationCalculators.selectFefoEligibleBatches(state.batches, medicine.id).firstOrNull()?.id`) والسطر `:259` (`isFefoNext`)؛ `PhaseG3F1FefoRobolectricTest` (5/5 اختبارات) | Critical | `ACCEPT` | الحساب أصبح مطابقاً تماماً لمصدر الحقيقة الوحيد في المحرك، مع استبعاد المنتهي والمحجور والتالف ومطابقة قاعدة كسر التعادل بـ `batchNumber`. |
| `G3E-003` | انقطاع الروابط السياقية ثنائية الاتجاه بين الأقسام الأربعة | `FIXED` | `WorkspaceShell.kt:202,219,337,353,362,382,400,417`؛ `ContextualOriginBar.kt` (101 سطر)؛ `PurchasingWorkspaceScreen.kt:139`؛ `PosWorkspaceScreen.kt:508-510`؛ `PosInvoicesReturnsSection.kt` (`pos_ret_row_`, `pos_ret_open_batch_`, `pos_inv_open_batch_`, `pos_inv_open_med_`)؛ `InventoryWorkspaceScreen.kt` (`inv_open_medicine_button`, `inv_open_pos_button`)؛ `MedicineDetailAndEditor.kt` (`med_open_in_pos_button`, `med_add_to_pos_button`)؛ `PhaseG3F2ContextualNavigationRobolectricTest` (7/7 اختبارات) | High | `ACCEPT` | المسارات الأساسية الستة منفّذة ومثبتة. المسارات الثانوية الـ 4 المؤجلة صراحةً من `G3-F2.0` (تحديد المورد تلقائياً، `sourceGrnId` العكسي، `GRN`/`Return` في البحث العام، وروابط `StockMovementsSection`) تبقى مؤجلة لما بعد `G3-F3`/`G4`. |
| `G3E-004` | فجوات تغطية اختبارات المقاس الواسع `1440dp` والوضع الداكن عند `360dp` و`1024dp` | `OPEN` | فحص `app/src/test/java/com/example/ui/`: `1440dp` = **0** تطابقات؛ `darkTheme = true` في `PhaseG3A/B/C/D` موجود فقط عند `768dp` (`PhaseG3APos:202`, `PhaseG3BInventory:183`, `PhaseG3CMedicines:274`, `PhaseG3DPurchasing:221`)؛ `PhaseV1DesignSystemRobolectricTest:112-114` و`PhaseG2DashboardRobolectricTest:256,298` يغطيان الغلاف ولوحة القيادة فقط وليس الأقسام التشغيلية الأربعة؛ `360dp` داكن = **0** اختبارات | Medium | `FIX` | أُعيد تقييم الأثر من `High` إلى `Medium` بعد توفر اختبارات التكامل الوظيفية، لكن إضافة اختبارات `1440dp` والوضع الداكن `360dp`/`1024dp` للأقسام الأربعة تكلفة منخفضة وقيمة وقائية عالية قبل `G4`. |
| `G3E-005` | تسريب أسماء `enum` إنجليزية خام في رسالة حالة فراغ عربية | `OPEN` | `PurchasingDetailPanels.kt:447`: `"افتح طلب شراء بحالة ORDERED أو PARTIALLY_RECEIVED واضغط استلام بضاعة."` | Medium | `FIX` | خطأ نصي واضح يربك المستخدم العربي؛ إصلاحه سطر واحد فقط داخل نفس الملف دون أي مخاطرة. |
| `G3E-006` | عرض المعرّف الداخلي بدلاً من رقم فاتورة مورد تجاري | `PARTIALLY FIXED` | `PurchasingDetailPanels.kt:247` تغيّر من `takeLast(8)` إلى `linkedInvoice.id.uppercase()` الكامل (أزال الاقتطاع لكنه ما زال يعرض معرّفاً داخلياً مثل `FIN_4`)؛ السطر `:249` يعرض `po.poNumber` كسطر فرعي؛ `PurchasingVisualComponents.kt:614,635` يعرض `(${entry.id})`؛ `FinanceSheetsAndSections.kt:390` يستخدم `entry.id.uppercase()`؛ `SimulationModels.kt:283-294` لا يحتوي حقل `invoiceNumber` | Medium | `FIX` | لا يزال رقم المستند الرئيسي يعرض معرّفاً تقنياً داخلياً؛ يمكن تنسيق مرجع تجاري مشتق من `po.poNumber` (مثل `INV-${po.poNumber}`) على طبقة العرض فقط مع إبقاء المعرّف الداخلي مرجعاً ثانوياً هادئاً إن لزم لتمييز تعدد الفواتير، دون تغيير المحرك. |
| `G3E-007` | فقدان كميات المرتجع المختارة عند تدوير الشاشة أو إعادة إنشاء النشاط | `OPEN` | `PosInvoicesReturnsSection.kt:478`: `val qtyMap = remember(invoice.id)` مقابل `reason` في `:483` الذي يستخدم `rememberSaveable(invoice.id)`؛ بينما يوجد نمط جاهز ومثبت في `PurchasingSheets.kt:87,386` (`DraftReceiveLinesSaver`) | Medium | `FIX` | فقدان حقيقي لحالة المستخدم أثناء تجهيز مرتجع متعدد الأصناف؛ إصلاحه مباشر عبر `rememberSaveable` + `listSaver` واختبار `StateRestorationTester`. |
| `G3E-008` | غياب `BackHandler` في `SuppliersSection` لإغلاق تفاصيل المورد على الشاشة المدمجة | `OPEN` | `PurchasingDetailPanels.kt:468` (`fun SuppliersSection`): **0** استخدامات لـ `BackHandler`، في حين أن `PurchasingWorkspaceScreen.kt:152,397` و`InventoryWorkspaceScreen.kt:174,352` و`MedicinesWorkspaceScreen.kt:154` و`PosWorkspaceScreen.kt:179` جميعها تملك `BackHandler` | Medium | `FIX` | الضغط على زر الرجوع داخل تفاصيل مورد يعيد المستخدم إلى تبويب `ORDERS` بدلاً من إغلاق البطاقة التفصيلية؛ إصلاح صغير يوحّد سلوك التنقل. |
| `G3E-009` | ازدواجية `IconStatusPill` وغياب الأيقونات في شارات `POS` و`Inventory` | `OPEN` | `MedicinesVisualComponents.kt:81` (`MedicineIconStatusPill`) و`PurchasingVisualComponents.kt:86` (`PurchasingIconStatusPill`)؛ `PharmaDataTable.kt:63-67` (`BusinessStatusChip` بلا معامل `icon`)؛ `InventoryVisualComponents.kt:199-210` و`PosWorkspaceScreen.kt:450-457` و`PosInvoicesReturnsSection.kt:204,225,281,522-524,642` | Medium | `DEFER` | تحسين اتساق بصري وإمكانية وصول (تمييز لوني مدعوم بأيقونة)، لكنه لا يعطل مهمة ولا ينتج بيانات مضللة؛ يؤجل إلى مرحلة تلميع اختيارية (`G3-F4`) أو بالتوازي مع `G4`. |
| `G3E-010` | تضخم ملفات الواجهة فوق حد `500` سطر | `OPEN` | قياس `wc -l` الحالي: **12 من 14 ملفاً** فوق `500` سطر بإجمالي `9,149` سطراً (+ `101` سطر لـ `ContextualOriginBar.kt` = `9,250` سطراً) مقارنةً بـ 11/14 (`7,980` سطراً) سابقاً — أكبرها `PosCartCheckoutPanel.kt` (`840`) و`InventoryWorkspaceScreen.kt` (`836`) و`PurchasingDetailPanels.kt` (`833`) | Low | `DEFER` | عبء صيانة برمجي فقط بلا أثر على تجربة الصيدلي؛ إعادة تقسيم 12 ملفاً الآن ترفع خطر الانحدار بلا مبرر قبل `G4`. يُقسم كل ملف موضعياً عند تعديله مستقبلاً. |
| `G3E-011` | عدم اتساق انتقالات التبويبات وترويسات الصفحات وعرض وحدة الكمية في `POS` | `OPEN` | `PurchasingWorkspaceScreen.kt:302` يستخدم `AnimatedContent` مقابل `when (selectedTab)` المباشر في `PosWorkspaceScreen.kt:298` و`InventoryWorkspaceScreen.kt:278`؛ تباين `statusBadge`/`actions` في `PharmaPageHeader` (`PosWorkspaceScreen.kt:255`, `InventoryWorkspaceScreen.kt:204`, `MedicinesWorkspaceScreen.kt:232-244`, `PurchasingWorkspaceScreen.kt:208-219`)؛ جدول `POS` العريض `PosWorkspaceScreen.kt:450-457` يعرض `avail.toString()` بدون `"علبة"` | Low | `DEFER` | تلميع بصري وتجانس طفيف لا يؤثر على دقة الأرقام أو إتمام المهام؛ يمكن ضم `"علبة"` و`AnimatedContent` إلى مرحلة تلميع اختيارية إن رغب المالك. |
| `G3E-012` | اعتماد رابط `Medicines → Inventory` على مطابقة نصية لاسم الدواء | `FIXED` | `InventoryWorkspaceScreen.kt:140,162,284-285,330,339,345,358,362,436-448` (`pendingMedicineIdFilter` / `filterMedicineId` بمطابقة `batch.medicineId == filterMedicineId` و`FilterChip` قابل للإزالة `inv_med_filter_chip`)؛ `PhaseG3F2ContextualNavigationRobolectricTest` (`Amox` مقابل `Amox Forte` → عرض `EXACT-012` فقط و`COLLIDE-012` = `0`) | High | `ACCEPT` | أُصلح جذرياً بمطابقة المعرّف الدقيق مع اختبار يثبت منع تصادم الأسماء الجزئية. |
| `G3E-013` | اختلاط اختصارات إنجليزية (`PO`, `GRN`, `FOC`, `FEFO`, `Rx`, `OTC`, `IQD`, `DEMO MODE`) | `OPEN` | `PosCartCheckoutPanel.kt:546,556,566`؛ `MedicineDetailAndEditor.kt:395`؛ `PurchasingSheets.kt:754` (`IQD`)؛ `PharmaDataTable.kt:98` (`DEMO MODE`)؛ `SimulationModels.kt:90,112,114` (`FEFO`/`PO`/`GRN` ضمن طبقة محمية) | Low | `DEFER` | المصطلحات الدوائية والتجارية (`PO`/`GRN`/`FOC`/`FEFO`/`Rx`/`OTC`) مقبولة مهنياً في الصيدليات العراقية ولا يجب تعديل `SimulationModels.kt`. فقط استبدال `"(IQD)"` و`"DEMO MODE"` مؤجل كتحسين نصي اختياري. |
| `G3E-014` | تجاهل صامت لصنف سلة مفقود في `PosCartCheckoutPanel` | `OPEN` | `PosCartCheckoutPanel.kt:296`: `val med = state.medicines.firstOrNull { it.id == line.medicineId } ?: return@forEach` | Low | `FIX` | حالة دفاعية نادرة لكنها خطرة إن وقعت لأنها قد تُظهر إجمالي سلة لا يطابق الصفوف المرئية. إضافة صف تحذيري بسيط مع زر إزالة (حوالي 5 أسطر) إصلاح دفاعي نظيف ضمن `G3-F3.1`. |
| `G3E-015` | عرض مستندات `GRN` داخل `Column` غير افتراضي | `OPEN` | `PurchasingDetailPanels.kt:451-462` (`goodsReceipts.forEach { GrnDocumentCard(...) }` داخل `Column`) | Low | `DEFER` | مجموعة بيانات المحاكاة الحالية محدودة ولا ينتج عنها بطء فعلي؛ يُعاد النظر فيها فقط عند تضخم عدد مستندات `GRN` لعشرات أو مئات. |
| `G3E-016` | غياب قياس أداء فعلي للإطارات والذاكرة على `Galaxy A7 (2018) / API 29` | `OPEN` | قيد بيئي: لا يوجد جهاز فعلي أو محاكي أو `adb` في بيئة التنفيذ السحابية | Low | `DEFER` | يتطلب فحصاً يدوياً من المالك/فريق الجودة على جهاز `Galaxy A7 (2018) / API 29` (4GB RAM، وضع الحركة `AUTO`) قبل العروض الخارجية. |

---

## 3. إثبات التحقق للمشكلات المغلقة سابقاً

### 3.1 `G3E-001` — حالة سداد أوامر الشراء (`FIXED`)
- **التحقق في الشيفرة:** اختفى أي استخدام لـ `supplierHasPayment`، واستُبدل بحساب مستقل لكل فاتورة مرتبطة عبر `invoicePaymentSummary` (`PurchasingWorkspaceScreen.kt:531,545`) و`invoicePaymentStatus` داخل `PoStageStepper` (`PurchasingDetailPanels.kt:101,112-114,136,287-323`).
- **التحقق بالاختبارات (المسجلة في تقريري `G3-F1.2` و`G3-F2.1`):**
  - `PhaseG3F12SupplierPaymentUnitTest` (5 اختبارات): استقلال فاتورتين لنفس المورد، بقاء الدفعة العامة غير مخصصة، رفض الدفع الزائد، رفض المورد المختلف، و`idempotency`.
  - `PhaseG3F12SupplierPaymentRobolectricTest` (3 اختبارات): تحديث مؤشر الفاتورة المدفوعة فقط، بقاء دفعة المالية عامة، وعرض تنبيه الدفعة غير المخصصة في تبويب الموردين.

### 3.2 `G3E-002` — حساب الدفعة التالية `FEFO` (`FIXED`)
- **التحقق في الشيفرة:** يعتمد `MedicineDetailAndEditor.kt:96-97` حصرياً على `SimulationCalculators.selectFefoEligibleBatches(state.batches, medicine.id).firstOrNull()?.id`، ويستخدم النتيجة في السطر `:259` لإظهار شارة `isFefoNext`.
- **التحقق بالاختبارات:** `PhaseG3F1FefoRobolectricTest` (5/5 اختبارات) تغطي استبعاد المنتهي والمحجور والتالف المعزول وترتيب `FEFO` مع كسر التعادل بـ `batchNumber` وإخفاء الشارة عند غياب دفعة صالحة.

### 3.3 `G3E-003` — التنقل السياقي بين الأقسام الأربعة (`FIXED`)
- **التحقق في الشيفرة:** عقد `WorkspaceNavRequest` محفوظ عبر `listSaver` داخل `WorkspaceShell.kt` (`:202`, `:219` والأسطر `:337,353,362,382,400,417`) مع `ContextualOriginBar.kt` (101 سطر) وتنفيذ المسارات الستة المطلوبة دون إضافة الدواء تلقائياً للسلة عند الفتح من `Medicines → POS`.
- **التحقق بالاختبارات:** `PhaseG3F2ContextualNavigationRobolectricTest` (7/7 اختبارات) تغطي `PO → GRN → Batch`، و`Customer Return → Quarantined Batch`، و`Medicines → POS` (بما فيها مخزون صفري دون إضافة تلقائية)، ومطابقة `medicineId` الدقيقة، وشريط العودة السياقي، والتنبيه عند غياب الكيان الهدف، ومسار الشاشة المدمجة `412dp`.

### 3.4 `G3E-012` — فلترة `Inventory` بمعرّف الدواء الدقيق (`FIXED`)
- **التحقق في الشيفرة:** `InventoryWorkspaceScreen.kt:140,162,284-285,330,339,345,358,362,436-448` يطبّق `batch.medicineId == filterMedicineId` مع شريحة فلترة قابلة للإزالة (`inv_med_filter_chip`).
- **التحقق بالاختبارات:** اختبار `inventory exact medicineId filter excludes substring tradeName collisions G3E-012` ضمن `PhaseG3F2ContextualNavigationRobolectricTest` يثبت استبعاد `Amox Forte` (`COLLIDE-012`) عند تصفية `Amox` (`EXACT-012`).

---

## 4. المشكلات المتبقية فعلياً (مفتوحة أو مصلحة جزئياً)

### 4.1 تستحق المعالجة قبل `G4` (`FIX` — 6 مشكلات)
1. **`G3E-007` (`OPEN` — `Medium`):** فقدان كميات المرتجع المختارة عند إعادة الإنشاء (`PosInvoicesReturnsSection.kt:478`).
2. **`G3E-008` (`OPEN` — `Medium`):** غياب `BackHandler` في `SuppliersSection` (`PurchasingDetailPanels.kt:468`).
3. **`G3E-005` (`OPEN` — `Medium`):** ظهور `ORDERED` و`PARTIALLY_RECEIVED` خاماً في رسالة عربية (`PurchasingDetailPanels.kt:447`).
4. **`G3E-006` (`PARTIALLY FIXED` — `Medium`):** عرض `linkedInvoice.id.uppercase()` الداخلي كرقم مستند تجاري (`PurchasingDetailPanels.kt:247`؛ مع توحيد موضعي اختياري في `PurchasingVisualComponents.kt:614,635` و`FinanceSheetsAndSections.kt:390`).
5. **`G3E-014` (`OPEN` — `Low`):** تجاهل صامت لصنف سلة مفقود (`PosCartCheckoutPanel.kt:296`).
6. **`G3E-004` (`OPEN` — `Medium`):** غياب اختبارات `1440dp` و`360dp` داكن و`1024dp` داكن للأقسام التشغيلية الأربعة.

### 4.2 مؤجلة (`DEFER` — 6 مشكلات)
- `G3E-009` (توحيد `IconStatusPill` وإضافة أيقونة لـ `BusinessStatusChip`).
- `G3E-011` (انتقال `AnimatedContent` في `POS`/`Inventory` وتناسق ترويسات `PharmaPageHeader` ووحدة `"علبة"`).
- `G3E-013` (قبول المصطلحات المهنية `PO`/`GRN`/`FOC`/`FEFO`/`Rx`/`OTC` وتأجيل `"(IQD)"` و`"DEMO MODE"`).
- `G3E-010` (تقسيم 12 ملفاً فوق 500 سطر — إجمالي تفصيلي أدناه).
- `G3E-015` (تحويل `GrnSection` إلى قائمة افتراضية).
- `G3E-016` (فحص الأداء على جهاز `Galaxy A7 (2018) / API 29` فعلي).

### 4.3 تفاصيل أحجام ملفات الأقسام الحالية (`G3E-010`)

| الملف | عدد الأسطر الحالي |
|---|---:|
| `PosCartCheckoutPanel.kt` | 840 |
| `InventoryWorkspaceScreen.kt` | 836 |
| `PurchasingDetailPanels.kt` | 833 |
| `PurchasingSheets.kt` | 809 |
| `PosWorkspaceScreen.kt` | 794 |
| `PurchasingVisualComponents.kt` | 660 |
| `PurchasingWorkspaceScreen.kt` | 652 |
| `PosInvoicesReturnsSection.kt` | 651 |
| `MedicinesWorkspaceScreen.kt` | 635 |
| `MedicinesVisualComponents.kt` | 597 |
| `MedicineDetailAndEditor.kt` | 590 |
| `PosVisualComponents.kt` | 516 |
| `InventoryVisualComponents.kt` | 384 |
| `InventoryFefoAndMovements.kt` | 352 |
| `ContextualOriginBar.kt` (مشترك جديد) | 101 |
| **الإجمالي** | **9,250** (`9,149` للأقسام + `101` للمكوّن المشترك) |

---

## 5. ترتيب الأولويات والمنطق الهندسي

الترتيب يعتمد معيار: **سلامة النتائج ← منع فقدان حالة المستخدم وعوائق التنقل ← وضوح اللغة العربية ← تغطية الاختبارات ← التلميع البصري**.

1. **منع التباين الصامت في السلة (`G3E-014`) + حماية حالة المرتجع (`G3E-007`):** يمنعان فقدان عمل المستخدم أو ظهور إجمالي سلة غير متطابق مع الصفوف الظاهرة.
2. **اتساق زر الرجوع في الموردين (`G3E-008`):** يزيل عائق تنقل متكرر على الشاشات المدمجة.
3. **وضوح الهوية التجارية والعربية في المشتريات (`G3E-005` و`G3E-006`):** يزيلان النصوص التقنية الخام من شاشة المستندات وحالة الفراغ.
4. **سد فجوة مصفوفة الاختبارات (`G3E-004`):** يؤكد عدم وجود انحدارات بصرية/هيكلية عند `1440dp` والوضع الداكن (`360dp`/`1024dp`) قبل الانتقال إلى `G4`.
5. **تأجيل التلميع والتقسيم المعماري (`G3E-009`, `G3E-010`, `G3E-011`, `G3E-013`, `G3E-015`):** لا يرفع أمان البيانات ويجب عدم مزجه مع إصلاحات السلوك.

---

## 6. المراحل التنفيذية الصغيرة المقترحة

### المرحلة `G3-F3.1` — سلامة التشغيل وحفظ الحالة ووضوح العربية (موصى بها)
- **المشكلات المشمولة:** `G3E-007`، `G3E-008`، `G3E-005`، `G3E-006`، `G3E-014` *(+ تنظيف سطري اختياري لتحذير `onPayInvoice?.invoke()` عند `PurchasingDetailPanels.kt:384`)*.
- **الملفات المتوقع تعديلها:**
  - `app/src/main/java/com/example/ui/pos/PosInvoicesReturnsSection.kt` (`rememberSaveable` + `listSaver` لـ `qtyMap`).
  - `app/src/main/java/com/example/ui/pos/PosCartCheckoutPanel.kt` (صف تحذيري قابل للإزالة عند غياب دواء السلة).
  - `app/src/main/java/com/example/ui/purchasing/PurchasingDetailPanels.kt` (`BackHandler` في `SuppliersSection`، نص عربي للحالة الفارغة، تنسيق مرجع الفاتورة التجاري من `po.poNumber` مع بقاء المعرّف الداخلي ثانوياً عند تعدد الفواتير، وتنظيف `onPayInvoice` الاختياري).
  - *اختياري ضمن نفس النطاق إن رُغب بالتوحيد التام:* `PurchasingVisualComponents.kt` (`SupplierLedgerEntryRow`) و`FinanceSheetsAndSections.kt:390`.
- **المخاطر:** منخفضة جداً (لا تعديل في المحرك أو Room أو التبعيات أو التنقل العام). يجب الحرص على بقاء تمييز الفاتورتين لنفس أمر الشراء واضحاً إن وُجدت أكثر من فاتورة، وألا يؤثر `listSaver` على إعادة التهيئة عند تبديل `invoice.id`.
- **الاختبارات المناسبة:**
  - اختبار `StateRestorationTester` لكميات المرتجع بعد إعادة الإنشاء (`G3E-007`).
  - اختبار `BackHandler` داخل `SuppliersSection` على عرض مدمج `360dp` (`G3E-008`).
  - تأكيد خلو حالة الفراغ من `ORDERED`/`PARTIALLY_RECEIVED` وتأكيد عرض مرجع فاتورة مشتق من `po.poNumber` (`G3E-005`, `G3E-006`).
  - اختبار صف تحذير وإزالة لصنف سلة مفقود (`G3E-014`).
  - تشغيل الاختبارات المتأثرة + `:app:assembleDebug` + فحص `:app:lintDebug` عند الحاجة.

### المرحلة `G3-F3.2` — سد فجوة اختبارات `1440dp` والوضع الداكن (موصى بها)
- **المشكلات المشمولة:** `G3E-004` فقط (بلا تعديل في شيفرة الإنتاج).
- **الملفات المتوقع إضافتها:**
  - ملف اختبار Robolectric جديد ومحدود: `app/src/test/java/com/example/ui/PhaseG3F3ResponsiveDarkRobolectricTest.kt` يغطي `1440dp` (فاتح) و`360dp`/`1024dp` (`darkTheme = true`) للأقسام الأربعة (`POS`, `Inventory`, `Medicines`, `Purchasing`).
- **المخاطر:** شبه معدومة على المنتج (اختبارات فقط)؛ قد تكشف عيوب تباين أو قص نصوص عند `1440dp` أو `360dp` داكن تُعالج كإصلاح موضعي منفصل فقط إذا ظهرت.
- **الاختبارات المناسبة:** تشغيل الملف الجديد فقط ثم `:app:testDebugUnitTest` عند الحاجة قبل إغلاق `G3`.

### مرحلة اختيارية مؤجلة `G3-F4` (أو ضمن `G4` Backlog)
- `G3E-009` (أيقونات شارات `BusinessStatusChip` وتقاعد `IconStatusPill` المكررة).
- `G3E-011` (`AnimatedContent` في `POS`/`Inventory` وتناسق ترويسات `PharmaPageHeader` ووحدة `"علبة"`).
- `G3E-013` (تنقيح `"(IQD)" → "د.ع"` و`"DEMO MODE"` في الواجهة فقط، دون المساس بـ `SimulationModels.kt`).
- `G3E-010` و`G3E-015` (تقسيم ملفات وتحويل قائمة `GRN` عند الحاجة الفعلية فقط).
- المسارات الثانوية الـ 4 المؤجلة من `G3-F2.0`.

---

## 7. ملاحظات البيئة والتحقق

- **آخر مرجع اختبارات وبناء مسجل:** تقرير `G3-F2.1` (`docs/promotional/experience/g3-fixes/G3_F2_1_IMPLEMENTATION_REPORT.md`) سجّل نجاح **159/159 اختباراً** عبر 33 صنفاً (في 4 دفعات)، و`lintDebug` (**0 أخطاء / 52 تحذيراً**)، وبناء `assembleDebug` لحزمة بحجم `23,566,714` بايت (`22.47 MiB`) وبصمة SHA-256 `98b1fd70d20e2ef6e1474f3bfa8bbe2a27d15dfac9167fa2039f139c9c673721`، مع بقاء 20/20 ملفاً محمياً دون تغيير.
- **الحالة اللحظية على القرص:** لم تُعد تشغيل الاختبارات في هذه المرحلة التزاماً بقيود `READ-ONLY`؛ ملف APK وتقارير XML للاختبارات غير موجودة حالياً على القرص في هذا المسار (`app/build/outputs/apk/debug/app-debug.apk` و`app/build/test-results/testDebugUnitTest/`).
- **الاختبار البصري الفعلي:** لم يُنفّذ أي اختبار بصري أو قياس أداء على جهاز حقيقي أو محاكي (`adb`/emulator غير متاح في بيئة السحابة)، وتبقى `G3E-016` مفتوحة للفحص اليدوي على `Galaxy A7 (2018) / API 29`.
- **Git:** لا يوجد مستودع Git مهيأ (`.git` غير موجود) في بيئة العمل الحالية، لذا لا يمكن إنشاء Commit محلي أو استخراج Hash.

---

## 8. الخطوة التالية

هذا التقرير جاهز لمراجعة المالك واعتماد النطاق. **لم يبدأ أي تنفيذ لـ `G3-F3.1` أو أي مرحلة أخرى** بانتظار الموافقة الصريحة.
