# التدقيق التفصيلي شاشةً بشاشة — Phase V4.1

يغطي هذا التقرير **جميع الأقسام الـ 12**: لوحة التحكم، الأقسام التشغيلية العشرة، والغلاف/المكونات المشتركة (`WorkspaceShell`). كل ملاحظة موسومة بـ `FACT` أو `INFERENCE` أو `RECOMMENDATION`.

---

## 1. الغلاف المشترك والمكونات العامة (`WorkspaceShell` & Shared Components)

- **الملفات:** `WorkspaceShell.kt` (`953` سطراً)، `WorkspaceOverlays.kt` (`485` سطراً)، `BusinessSurfaces.kt` (`396` سطراً)، `PharmaDataTable.kt` (`441` سطراً)، `PharmaControls.kt` (`631` سطراً)، `WorkspaceModule.kt` (`197` سطراً).
- **`FACT`:** `AnimatedContent` في `WorkspaceShell.kt:225` يبدّل بين الوحدات بدون `SaveableStateHolder` (`NONE` في كامل `ui/`). → **الأثر (`UX-001`):** ضياع البحث والفلاتر والتبويب والعنصر المحدد وموضع التمرير عند مغادرة أي قسم والعودة إليه.
- **`FACT`:** يوجد `BackHandler` واحد فقط في المشروع كله (`WorkspaceShell.kt:165`) ويعيد المستخدم دائماً إلى `WorkspaceModule.ADMIN`. → **الأثر (`UX-002`):** زر الرجوع لا يغلق لوحة التفاصيل أو يعيد التبويب الفرعي إلى الرئيسي.
- **`FACT`:** النقر على نتيجة في `GlobalSearchSheet` يستدعي `onSelectModule(item.targetModule)` فقط (`WorkspaceOverlays.kt:235`) دون تمرير معرّف الدواء/الدفعة/الطلب/الفاتورة. → **الأثر (`UX-003`):** تكرار البحث داخل القسم المستهدف.
- **`FACT`:** نقاط التوقف متباينة:
  - `WorkspaceShell.kt:214`: `isExpanded = maxWidth >= 840.dp` (شريط جانبي `244dp` مفتوح يترك `780dp` على عرض `1024dp`).
  - `BusinessSurfaces.kt:64`: `MasterDetailPane` يفصل القائمتين عند `maxWidth >= 840.dp` فقط (`UX-007`).
  - `PharmaDataTable.kt:304`: `useTableGrid = maxWidth >= 600.dp` (`UX-024`).
- **`FACT`:** زر `Reset Demo` يظهر في الشريط العلوي عند `Expanded` (`WorkspaceShell.kt:551`) وداخل نافذة التحكم التجريبي (`WorkspaceOverlays.kt:477`)؛ وعلى الهاتف/المتوسط داخل نافذة التحكم فقط (`UX-018`).
- **`FACT`:** ترتيب العرض (`navOrder`: `01 ADMIN, 02 POS, 03 MEDICINES, 04 INVENTORY...`) يختلف عن معرّفات الكود التاريخية (`sec_04`, `sec_02`, `sec_03`) (`UX-020`).
- **`RECOMMENDATION`:** إضافة `SaveableStateHolder`، وتفويض `BackHandler` محلي للوحات التفاصيل، وتوسيع عقد التنقل بـ `NavigationIntent(module, entityType, entityId)`، ومراجعة عتبة `MasterDetailPane` و`PharmaDataTable`.

---

## 2. لوحة التحكم الرئيسية (`WorkspaceDashboardScreen.kt` — `734` سطراً)

- **`FACT`:** تعرض ملخصاً تنفيذياً للعمليات والتنبيهات والمبيعات والطلبات المفتوحة مع فواصل استجابة عند `maxWidth >= 840.dp` (`line 254`) و`maxWidth >= 900.dp` (`line 492`) و`mediumColumns = 3` (`line 234`).
- **`FACT`:** تكرّر عرض بعض مؤشرات الوردية النشطة والنقد المتوقع الموجودة أصلاً في الشريط العلوي لـ `WorkspaceShell` و`Finance` و`StaffShifts` (`UX-011`).
- **`FACT`:** لا توجد حالة تحميل/خطأ معزولة (`Loading/Error Boundary`)؛ البيانات تُقرأ تزامنياً من الذاكرة (`SimulationStore`) (`UX-021`).
- **`INFERENCE`:** لوحة التحكم مناسبة بصرياً كنقطة هبوط تنفيذية، لكن بعض الروابط السريعة لا تحفظ سياق التنبيه/الطلب عند الفتح (`UX-019`).
- **`RECOMMENDATION`:** الإبقاء على دورها التنفيذي المقتضب، وربط عناصر الطلبات المفتوحة والتنبيهات بالكيان المحدد مباشرة عند الانتقال.

---

## 3. القسم 01 — إدارة الصيدلية والتهيئة (`AdminWorkspaceScreen.kt` — `453` سطراً + `AdminReferenceData.kt` — `83` سطراً)

- **`FACT`:** `AdminReferenceData.kt:4–10` يوثق بوضوح أن البيانات مرجعية ثابتة للعرض فقط ومنفصلة عن `SimulationStore`.
- **`FACT`:** تبويب الصلاحيات/الموظفين (`ROLES`) يعرض صفاً غير ملتف (`Row`) يحوي حتى 5 شرائح `BusinessStatusChip` على شاشات `360dp` (`AdminWorkspaceScreen.kt:267`) (`UX-013`).
- **`FACT`:** دليل الموظفين وصلاحيات RBAC مكرر بين `Admin` و`StaffShifts` (`STAFF` tab) بعرض غير متسق (شرائح في `Admin` مقابل نص في `StaffShifts`) (`UX-011`).
- **`FACT`:** المعلمة `onRequestResetDemo` (`AdminWorkspaceScreen.kt:79`) ما زالت ممررة في التوقيع لكنها غير مستخدمة بعد إزالة التكرار في `Phase V3` (`UX-017`).
- **`RECOMMENDATION`:** تحويل صف شرائح RBAC إلى `FlowRow` أو تخطيط بطاقات مكدّس على `< 480dp`، وتوحيد مصدر عرض الموظفين، وحذف المعلمة المهجورة.

---

## 4. القسم 02 — نقطة البيع (`PosWorkspaceScreen.kt` — `432` سطراً، `PosCartCheckoutPanel.kt` — `484` سطراً، `PosInvoicesReturnsSection.kt` — `277` سطراً)

- **`FACT`:** تقسيم الكتالوج والسلة يبدأ عند `isWide = maxWidth >= 720.dp` (`PosWorkspaceScreen.kt:183`). على لوحي `768dp` مع شريط جانبي `80dp` (`688dp`) يظهر النمط المحمول؛ وعلى `1024dp` مع شريط `244dp` (`780dp`) يظهر التقسيم (`UX-007`).
- **`FACT`:** لا يوجد حقل إدخال كمية رقمي مباشر في السلة، كما لا تعرض صفوف الكتالوج شارة بالكمية المضافة مسبقاً إلى السلة (`UX-004`).
- **`FACT`:** في `PosCartCheckoutPanel.kt:320–325` لا يتم تهيئة `splitCashText/splitCardText/splitCreditText` إلا لحظة النقر على شريحة `SPLIT`. إذا تغيرت عناصر السلة أو الخصم بعد ذلك تظل القيم قديمة ويتعطل زر إتمام البيع بصمت (`splitValid == false`) حتى ينقر المستخدم «توازن تلقائي» (`UX-005`).
- **`FACT`:** وضع الدفع الآجل (`CREDIT`) لا يطلب أو يسجل اسم عميل/حساب ذمم/ملاحظة؛ تُجمع جميع الذمم في رصيد واحد مجهول داخل `Finance` (`UX-006`).
- **`FACT`:** إتمام البيع يظهر تأكيدين في آنٍ واحد: شريط `pos_feedback_banner` ونافذة الإيصال `pos_issued_receipt_sheet` (`UX-016`).
- **`FACT` (إيجابي):** استجابة حقول `SPLIT` داخل لوحة السلة ممتازة (`< 520.dp` عمودي / `>= 520.dp` أفقي، وزر التوازن `< 380.dp`).
- **`RECOMMENDATION`:** أولوية قصوى لتحسين سرعة البيع: إدخال رقمي مباشر للكمية، شارة «في السلة: N» بالكتالوج، إعادة موازنة أو تنبيه صريح عند تغير إجمالي `SPLIT`، إضافة حقل عميل اختياري/مرجعي للـ `CREDIT`، وتوحيد تأكيد البيع.

---

## 5. القسم 03 — الدليل الدوائي (`MedicinesWorkspaceScreen.kt` — `695` سطراً)

- **`FACT`:** ترويسة لوحة التفاصيل (`line 429–444`) تضع شريحتي حالة + زر إغلاق داخل صف واحد غير ملتف، وصف الأزرار الثلاثة (`تعديل`، `المخزون`، `للبيع` عند `line 457–477`) يعطي ~`94dp` لكل زر على `360dp` (`UX-013`).
- **`FACT`:** النقر على دواء بديل يستبدل `selectedMedId` مباشرة دون مكدس رجوع (`breadcrumb`/تاريخ) للعودة إلى الدواء الأصلي (`UX-015`).
- **`FACT`:** زر «فتح المخزون» ينتقل إلى جذر قسم المخزون دون تمرير `medicineId` (`UX-019`).
- **`FACT`:** متغير `validationError` يُحفظ عبر `remember` لا `rememberSaveable` (`line 546`) (`UX-026`).
- **`RECOMMENDATION`:** جعل صف الإجراءات مرناً (`FlowRow` أو قائمة منسدلة للإجراءات الثانوية على الهاتف)، وإضافة سجل تصفح محلي للبدائل، وتمرير `medicineId` لـ `Inventory`.

---

## 6. القسم 04 — المخزون والدفعات وFEFO (`InventoryWorkspaceScreen.kt` — `671` سطراً)

- **`FACT`:** 4 بطاقات KPI تبقى مثبتة أعلى جميع التبويبات (`BATCHES`, `FEFO`, `MOVEMENTS`) (`line 163–185`) (`UX-009`).
- **`FACT`:** لوحة تفاصيل الدفعة على `360dp` تكدس 4 خلايا `KpiStripCell` في صف واحد (~`70dp` للخلية) وتجمع شريحتي حالة مع زر إغلاق بلا التفاف (`line 398–407`, `423–428`) (`UX-013`).
- **`FACT`:** مخطط `FEFO` يستخدم قائمة شرائح أفقية للأصناف دون شريط بحث (`line 556–565`) (`UX-014`).
- **`FACT`:** متغير `error` في نافذة التسوية عبر `remember` لا `rememberSaveable` (`line 488`) (`UX-026`).
- **`RECOMMENDATION`:** إبقاء KPIs الكاملة في تبويب الدفعات فقط أو تلخيصها بسطر مضغوط على الهاتف، تحويل صف الـ 4 خلايا إلى شبكة `2×2` على `< 480dp`، وإضافة بحث لـ `FEFO`.

---

## 7. القسم 05 — المشتريات والموردون والاستلام (`PurchasingWorkspaceScreen.kt` — `659` سطراً + `PurchasingSheets.kt` — `443` سطراً)

- **`FACT`:** `PharmaLifecycleStrip` + 3 بطاقات KPI تظل فوق جميع التبويبات (`ORDERS`, `GRN`, `SUPPLIERS`) (`line 189–206`) (`UX-009`).
- **`FACT`:** الحالة الفارغة لتبويب الاستلام تسرّب أسماء Enum إنجليزية داخل رسالة عربية: `"افتح طلب شراء بحالة ORDERED أو PARTIALLY_RECEIVED واضغط استلام بضاعة."` (`PurchasingWorkspaceScreen.kt:486`) (`UX-010`).
- **`FACT`:** في `CreatePoSheet` (`PurchasingSheets.kt:80`) و`ReceiveGrnSheet` (`line 255`) تُحفظ مسودات البنود والكميات عبر `remember` فقط وليس `rememberSaveable`؛ تدوير الجهاز يمسح كل البنود المدخلة! (`UX-026`).
- **`FACT`:** صفوف الـ 3 حقول في `CreatePoSheet` (`line 129–153`) و`ReceiveGrnSheet` (`line 297–322`) تمنح كل حقل ~`105dp` فقط على عرض `360dp`.
- **`FACT`:** قائمة الموردين المستحقين والسداد متكررة بين `Purchasing` (`SUPPLIERS`) و`Finance` (`REPORTS`) (`UX-011`).
- **`FACT`:** زر «فتح المخزون» بعد الاستلام ينتقل لجذر المخزون بلا تمرير `batchId`/`poNumber` (`UX-019`).
- **`RECOMMENDATION`:** استبدال أسماء Enum بترجمتها العربية فوراً، توسيع حقول الإدخال على `< 480dp`، تأمين مسودات PO/GRN، وربط الاستلام بفلتر الدفعات المستلمة.

---

## 8. القسم 06 — الوصفات والخدمات الصيدلانية (`PrescriptionsWorkspaceScreen.kt` — `523` سطراً + `PrescriptionsSheets.kt` — `364` سطراً)

- **`FACT`:** تبويب `RxTab.QUEUE` يستخدم الفرع `else -> true` (`PrescriptionsWorkspaceScreen.kt:115–118`) فيعرض الوصفات المصروفة (`DISPENSED`) والمرفوضة (`REJECTED`) مع قائمة الانتظار النشطة، مكرراً محتوى `RxTab.HISTORY` (`UX-008`).
- **`FACT`:** لافتة التحذير + 5 بطاقات KPI تبقى فوق جميع التبويبات الثلاثة (`line 207–228`) (`UX-009`).
- **`FACT`:** مسودة بنود وصفة جديدة (`PrescriptionsSheets.kt:90`) محفوظة بـ `remember` فقط فتضيع عند التدوير (`UX-026`).
- **`RECOMMENDATION`:** حصر `QUEUE` في الحالات النشطة (`NEW`, `UNDER_REVIEW`, `APPROVED`) أو إضافة فلتر صريح «إظهار المؤرشف»، ونقل ملخص الإحصاءات إلى شريط مضغوط أثناء التصفح.

---

## 9. القسم 07 — الإدارة المالية (`FinanceWorkspaceScreen.kt` — `545` سطراً + `FinanceSheetsAndSections.kt` — `325` سطراً)

- **`FACT`:** لافتة إخلاء المسؤولية + 6 بطاقات KPI تظل مثبتة أعلى جميع التبويبات الأربعة (`OVERVIEW`, `LEDGER`, `EXPENSES`, `REPORTS`) (`line 176–246`) (`UX-009`).
- **`FACT`:** ذمم العملاء مجمّعة في رقم واحد بلا أسماء عملاء أو سجل فردي، انعكاساً لغياب هوية العميل في بيع `CREDIT` بـ `POS` (`UX-006`).
- **`FACT`:** قائمة سداد الموردين متكررة مع قسم المشتريات (`UX-011`).
- **`FACT`:** حوارات `RecordDemoExpenseDialog` و`CollectCustomerDebtDialog` و`FinanceSupplierPayDialog` وورقة `FinancialEntryPreviewSheet` لا تحتوي على `verticalScroll` (`FinanceSheetsAndSections.kt`) (`UX-026`).
- **`RECOMMENDATION`:** حصر الـ 6 KPIs داخل تبويب `OVERVIEW` فقط، وإضافة `verticalScroll` لجميع الحوارات وأوراق المعاينة، وتوحيد ربط الموردين والذمم.

---

## 10. القسم 08 — الموظفون والورديات (`StaffShiftsWorkspaceScreen.kt` — `476` سطراً + `StaffShiftsDialogs.kt` — `258` سطراً)

- **`FACT`:** `mediumColumns = 4` (`StaffShiftsWorkspaceScreen.kt:185`) يقسم عرض `600dp` (بعد طرح الشريط الجانبي/الحواشي) إلى 4 بطاقات ضيقة (~`116dp` للبطاقة أو أقل)؛ وتظل اللافتة و4 KPIs أعلى كل التبويبات (`UX-009`).
- **`FACT`:** تبويب `STAFF` يكرر دليل الموظفين وصلاحيات RBAC من `AdminWorkspaceScreen` بصياغة نصية مختلفة (`UX-011`).
- **`FACT`:** `BlindCountCloseShiftDialog` (`StaffShiftsDialogs.kt:69–129`) يطبق **جرداً أعمى حقيقياً** (ممتاز وظيفياً).
- **`FACT`:** حوارات `BlindCountCloseShiftDialog` و`OpenShiftDialog` وورقة `ShiftReportPreviewSheet` لا تتضمن `verticalScroll` (`UX-026`).
- **`RECOMMENDATION`:** خفض `mediumColumns` من `4` إلى `2`، وإضافة `verticalScroll`، وإزالة التكرار مع `Admin` عبر مكون مشترك واحد أو ربط مباشر.

---

## 11. القسم 09 — المكتب الرقمي (`DigitalOfficeWorkspaceScreen.kt` — `415` سطراً + `DigitalOfficeComponents.kt` — `281` سطراً)

- **`FACT`:** شريط شرائح الحالة العلوي (`الكل`, `مكتمل`, `معتمد`, `مسودة`, `ملغي`) مرسوم كـ `BusinessStatusChip` للعرض فقط وغير قابل للنقر للتصفية (`line 193–251`) (`UX-012`).
- **`FACT`:** شرائح التصفية حسب الحالة وشرائح الفرز مدمجة في صف `LazyRow` واحد طويل (`UX-012`).
- **`FACT`:** سجل الأنشطة يقتطع بصمت عند `.take(40)` (`line 334`) دون إشعار للمستخدم بوجود سجلات أقدم (`UX-012`).
- **`FACT`:** النقر على ملاحظة يفتح `doc_note_${note.id}` من `allDocuments` حتى لو كانت الفلاتر الحالية تخفيه من القائمة الجانبية (`line 372–375`) (`UX-023`).
- **`RECOMMENDATION`:** جعل شرائح الحالة العلوية تفاعلية، وفصل الفرز في زر/قائمة مدمجة، وإظهار رسالة «يعرض أحدث 40 نشاطاً من أصل N»، ومزامنة الفلتر أو إظهار تنبيه لطيف عند فتح مستند مخفي.

---

## 12. القسم 10 — التحليلات والتقارير (`AnalyticsWorkspaceScreen.kt` — `956` سطراً + `AnalyticsChartsAndSheets.kt` — `374` سطراً)

- **`FACT`:** الملف هو الأكبر في طبقة الواجهة (`956` سطراً)، متجاوزاً معيار `500` سطر للصيانة (`UX-022`).
- **`FACT`:** يستخدم `mediumColumns = 2` بشكل سليم (تحسن واضح بعد `Phase V3`).
- **`FACT`:** `activeMetricDetail` محفوظ عبر `remember` لا `rememberSaveable` (`line 94`) فيغلق عند تدوير الشاشة (`UX-026`).
- **`INFERENCE`:** عمق المحتوى التحليلي عالٍ لكن تقسيمه بين تبويبات ثابتة (`PharmaTabStrip`) خفف التكدس مقارنة بالمرحلة السابقة؛ تبقى فرصة توسيع المقارنات الزمنية أو التصدير المحلي خارج نطاق V4.1 (لا توصية بإضافة ميزات جديدة).
- **`RECOMMENDATION`:** تفكيك `AnalyticsWorkspaceScreen.kt` إلى ملفات فرعية حسب التبويب (صيانة `P3`) وتحويل حالة الحوار إلى مفتاح `rememberSaveable`.
