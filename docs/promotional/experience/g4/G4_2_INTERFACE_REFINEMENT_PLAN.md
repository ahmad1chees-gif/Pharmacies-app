# Phase G4.2 — Workspace Navigation & Interface Refinement Plan
# خطة تحسين التنقل والواجهات — Pharmaceutical Ecosystem

> **نوع المهمة:** `READ-ONLY | DESIGN & AUDIT ONLY`  
> **الحالة:** بانتظار مراجعة المالك واعتماد قرارات التنفيذ — **لا يوجد أي تعديل برمجي في هذه المرحلة**  
> **خط الأساس المتحقق منه:** بعد إغلاق `Phase G4.1` (`189/189` اختباراً عبر `36` فئة، `lintDebug: 0 errors / 52 warnings`).  
> **الالتزام:** الحفاظ الكامل على جميع الوظائف الحالية، مسارات `WorkspaceModule` ومعرفاتها (`sec_01..sec_10`)، قاعدة `RTL`، الثيمين الفاتح والداكن، وهوية **Clinical Depth. Calm Precision.**

### مفتاح التصنيف المستخدم في التقرير
- **`[مؤكد من الشيفرة]`** — خلل أو فجوة مثبتة بقراءة الملف والسطر الفعلي.
- **`[تحسين مقترح]`** — تحسين تنظيمي عملي دون تغيير القواعد التشغيلية أو حذف أي ميزة.
- **`[يتطلب تحققاً بصرياً على جهاز فعلي]`** — جانب لم يختبر لمسياً أو بصرياً على جهاز Android حقيقي (البيئة الحالية بلا Emulator/`adb`).

---

## 1. ملخص تنفيذي للحالة الحالية (بعد G4.1)

بعد إغلاق `G4.1`، تحسّن داخل الأقسام الفردية بشكل ملموس (فصل `RxTab.QUEUE` عن `HISTORY`، عزل KPIs والتحذيرات وشرائط الحالات في التبويب الافتراضي، توحيد `BackHandler` في الأقسام الأربعة، وتثبيت `PharmaPageHeader` في `ADMIN`).

الفجوة الحقيقية الآن لم تعد داخل ترتيب البطاقات، بل في **الترابط بين الأقسام العشرة والقشرة العامة (`WorkspaceShell` + `WorkspaceOverlays`)**:
1. **البحث العام (`GlobalSearchSheet`)** يفهرس 5 أنواع كيانات فقط ويفوت 6 سجلات تشغيلية يومية (منها `GRN`, المرتجعات, الوصفات, الورديات, المصروفات, والمذكرات).
2. **التنقل السياقي بالكيانات (`WorkspaceNavRequest`)** مكتمل بين 4 أقسام فقط (`POS`, `MEDICINES`, `INVENTORY`, `PURCHASING`)، بينما 6 أقسام تفقد الكيان أو شريط العودة (`ContextualOriginBar`) — بما فيها مسار `PRESCRIPTIONS → POS` الحيوي، وروابط `DIGITAL_OFFICE` و`ANALYTICS` و`ADMIN (SHIFT_ALERTS)`، و`GlobalSearchSheet` و`NotificationsPanelSheet`.
3. **إشارات الحالة في القشرة:** زر `Reset Demo` لا يزال في الشريط العلوي (`>=840dp`) رغم قرار المالك المعتمد بحصره داخل `SimulationControlSheet`؛ شريحة الوردية العلوية غير قابلة للنقر؛ وزرّا «الأقسام» (الهاتف) و«الكل» (المتوسط) لا يعرضان مؤشراً عند وجود إجراءات معلّقة في الأقسام المخفية (`PURCHASING`, `PRESCRIPTIONS`).
4. **اختلالات صغيرة في اتساق الحالات:** `navigateTo` لا يصفّر `pendingNavRequest` غير المستهلك، و`SUPPLIER` لا يفتح لوحة المورد المحدد تلقائياً، وبعض الجداول في `ADMIN`/`DIGITAL_OFFICE` تفقد `referenceId` عند القفز.

---

## 2. خريطة التنقل الحالية للأقسام العشرة

| الترتيب (`navOrder`) | المعرّف الثابت (`id`) | المجموعة | الوصول (هاتف / متوسط / واسع) | التبويبات الداخلية الحالية | استقبال `navRequest` | تمرير `sourceModule` عند المغادرة | شارة العداد الحالية |
|---:|---|---|---|---|---|---|---|
| 1 | `sec_01` (`ADMIN`) | نظرة عامة | 1 / 1 / 1 | `DASHBOARD`, `PROFILE_BRANCHES`, `ROLES`, `SHIFT_ALERTS` | لا | لا | عدد التنبيهات النشطة |
| 2 | `sec_04` (`POS`) | العمليات اليومية | 1 / 1 / 1 | `SELL`, `INVOICES` | **نعم** (`INVOICE`, `MEDICINE`) | **نعم** | عدد أصناف السلة |
| 3 | `sec_02` (`MEDICINES`) | العمليات اليومية | 1 / 1 / 1 | بدون تبويبات (بحث + فلاتر + قائمة/تفاصيل) | **نعم** (`MEDICINE`) | **نعم** | لا |
| 4 | `sec_03` (`INVENTORY`) | العمليات اليومية | 1 / 1 / 1 | `BATCHES`, `FEFO`, `MOVEMENTS` | **نعم** (`BATCH`, `MEDICINE`) | **نعم** | لا |
| 5 | `sec_05` (`PURCHASING`) | التوريد والرعاية والمالية | 2 / 1 / 1 | `ORDERS`, `GRN`, `SUPPLIERS` | **نعم** (`PO`, `GRN`, `SUPPLIER`*) | **نعم** | `PO` المفتوحة |
| 6 | `sec_06` (`PRESCRIPTIONS`) | التوريد والرعاية والمالية | 2 / 1 / 1 | `QUEUE`, `HISTORY`, `SERVICES` | لا | **لا** (إلى `POS`) | الوصفات المنتظرة للإجراء |
| 7 | `sec_07` (`FINANCE`) | التوريد والرعاية والمالية | 2 / 2 / 1 | `OVERVIEW`, `LEDGER`, `EXPENSES`, `REPORTS` | لا | لا | لا |
| 8 | `sec_08` (`STAFF_SHIFTS`) | التوريد والرعاية والمالية | 2 / 2 / 1 | `ACTIVE`, `HISTORY`, `STAFF` | لا | لا | لا |
| 9 | `sec_09` (`DIGITAL_OFFICE`) | المكتب والتحليلات | 2 / 2 / 1 | `DOCUMENTS`, `ACTIVITY`, `NOTES` | لا | لا | لا |
| 10 | `sec_10` (`ANALYTICS`) | المكتب والتحليلات | 2 / 2 / 1 | `OVERVIEW`, `SALES`, `INVENTORY`, `FINANCE`, `SHIFTS_RX` | لا | لا | لا |

*\*في `PURCHASING`، وصول `SUPPLIER` يفتح تبويب `SUPPLIERS` فقط ولا يحدد المورد نفسه (`selectedSupId`).*

> **حماية المسارات:** يختلف `id` عن `navOrder` في `POS` (`sec_04` / `2`) و`MEDICINES` (`sec_02` / `3`) و`INVENTORY` (`sec_03` / `4`). تبقى **جميع المعرفات والمسارات ثابتة دون إعادة تسمية** التزاماً بقواعد المرحلة.

---

## 3. المشكلات المثبتة من الشيفرة (مع مراجع الملفات والأسطر)

| # | النوع | الملف والأسطر | الوصف الدقيق |
|---|---|---|---|
| **G42-01** | `[مؤكد من الشيفرة]` | `WorkspaceShell.kt:731-742` | زر `ws_topbar_reset_button` ما زال معروضاً في الشريط العلوي للشاشات الواسعة (`>=840dp`) رغم اعتماد المالك (القرار 3) لحصره داخل `SimulationControlSheet` (`WorkspaceOverlays.kt:528-543`). |
| **G42-02** | `[مؤكد من الشيفرة]` | `WorkspaceOverlays.kt:102-175` | `GlobalSearchSheet` يبحث فقط في `medicines`, `batches`, `suppliers`, `purchaseOrders`, `invoices` ويفتقد `goodsReceipts`, `saleReturns`, `prescriptions`, `demoExpenses`, `shifts`, `officeNotes`. كما يعرض `all.take(12)` عند الفراغ دون تنويع أو ترشيح سريع. |
| **G42-03** | `[مؤكد من الشيفرة]` | `WorkspaceShell.kt:550-552` و`562-574` | استدعاء `navigateWithEntity` من `GlobalSearchSheet` و`NotificationsPanelSheet` يمرر `sourceModule = null` دائماً، فلا يظهر شريط العودة السياقي (`ContextualOriginBar`) للعودة إلى القسم الذي كان الصيدلي يعمل فيه. |
| **G42-04** | `[مؤكد من الشيفرة]` | `WorkspaceShell.kt:563-572` | استنتاج `WorkspaceEntityType` من بادئة `refId` داخل `NotificationsPanelSheet` يفتقد الوصفات (`rx_`) والورديات (`shf_` / `shift_`) والموردين (`sup_`) والمصروفات، فتصل تلك التنبيهات بلا `entityType`. |
| **G42-05** | `[مؤكد من الشيفرة]` | `WorkspaceShell.kt:306-449` | 6 أقسام (`ADMIN`, `PRESCRIPTIONS`, `FINANCE`, `STAFF_SHIFTS`, `DIGITAL_OFFICE`, `ANALYTICS`) لا تستقبل `navRequest` ولا `onConsumeNavRequest` ولا `onReturnToModule`، مع أن `NotificationsPanelSheet` و`GlobalSearchSheet` يستهدفانها. |
| **G42-06** | `[مؤكد من الشيفرة]` | `PrescriptionsWorkspaceScreen.kt:389-396` و`WorkspaceShell.kt:431` | الضغط على `rx_send_to_pos_button` ينادي `onOpenPosWithCart()` المربوط بـ `navigateTo(POS)` دون تمرير `sourceModule = PRESCRIPTIONS` أو طلب سياقي، فيفقد المستخدم رابط العودة السريع للوصفات بعد الصرف. |
| **G42-07** | `[مؤكد من الشيفرة]` | `PurchasingWorkspaceScreen.kt:139-141` و`PurchasingDetailPanels.kt:478` | استقبال `WorkspaceEntityType.SUPPLIER` في `Purchasing` يبدّل التبويب إلى `SUPPLIERS` فقط، ولا يمرّر `entityId` لتحديد `selectedSupId` وفتح تفاصيل المورد. |
| **G42-08** | `[مؤكد من الشيفرة]` | `AdminWorkspaceScreen.kt:360-367`, `404`, `414` | صفوف التنبيهات في `SHIFT_ALERTS` تستدعي `onOpenModule(WorkspaceModule.fromId(alert.relatedSectionId))` متجاهلةً `alert.referenceId`، على عكس `NotificationsPanelSheet` التي تمرره. |
| **G42-09** | `[مؤكد من الشيفرة]` | `DigitalOfficeWorkspaceScreen.kt:330` و`AnalyticsWorkspaceScreen.kt` | روابط فتح القسم المصدر تمرر `WorkspaceModule` فقط دون `entityId` أو `sourceModule`، فتهبط بالمستخدم في بداية القسم لا عند السجل المحدد. |
| **G42-10** | `[مؤكد من الشيفرة]` | `WorkspaceShell.kt:192-200` | `navigateTo` يبدّل `selectedModuleId` دون تصفير `pendingNavRequest` إذا كان هناك طلب قديم غير مستهلك لقسم آخر. |
| **G42-11** | `[مؤكد من الشيفرة]` | `WorkspaceShell.kt:219-226` | `returnToSource(source)` يسحب من المكدس فقط إذا كان `source` هو آخر عنصر؛ وإلا يستدعي `navigateTo(source)` فيُكدّس القسم مجدداً وقد يولّد حلقات في `moduleBackStack` عند التنقل غير المباشر. |
| **G42-12** | `[مؤكد من الشيفرة]` | `WorkspaceShell.kt:674-702` | شريحة الوردية النشطة في الشريط العلوي (`Medium` و`Expanded`) هي `Surface` غير قابلة للنقر ولا تفتح `STAFF_SHIFTS`. |
| **G42-13** | `[مؤكد من الشيفرة]` | `WorkspaceShell.kt:665-671` | السطر الثاني في الشريط العلوي يعرض `${currentModule.navOrderLabel} • ${currentModule.shortTitleAr}` (مثل `02 • نقطة البيع`)، ما يقتطع مساحة عرض على الهاتف (`360dp`) دون قيمة تشغيلية. |
| **G42-14** | `[مؤكد من الشيفرة]` | `WorkspaceShell.kt:804-817` و`874-880` | زر «الأقسام» في `WorkspaceBottomBar` وزر «الكل» في `WorkspaceMediumRail` لا يعرضان أي شارة/نقطة تنبيه عند وجود عناصر معلّقة داخل الأقسام المخفية (`PURCHASING` أو `PRESCRIPTIONS`). |
| **G42-15** | `[مؤكد من الشيفرة]` | `WorkspaceShell.kt:165` و`598` | `invoiceCustomerRefs` ما زال مخزّناً كـ `rememberSaveable` داخل `WorkspaceShell` خارج `SimulationStore` (خارج نطاق التعديل في `G4.2` حفاظاً على المحرك؛ يُوثّق كقيد معماري معروف). |
| **G42-16** | `[مؤكد من الشيفرة]` | `WorkspaceShell.kt:734` + ملفا اختبار | إزالة `ws_topbar_reset_button` (القرار 3) ستتطلب تحديث اختبارين يعتمدان على الوسم مباشرةً: `WorkspaceShellRobolectricTest.kt:127` و`PhaseV3PrecisionPolishRobolectricTest.kt:153`. |

---

## 4. المشكلات مرتبة حسب الأولوية والأثر

| الأولوية | البنود | الأثر التشغيلي |
|---|---|---|
| **P0 — عالية (قرار معتمد + عائد فوري)** | `G42-01` (+ `G42-16`), `G42-06`, `G42-07`, `G42-03` | تطبيق القرار 3 المعتمد للمالك، وإغلاق أكبر ثغرتَي تنقل سياقي يشعر بهما الصيدلي يومياً (`PRESCRIPTIONS → POS` والعودة، و`Search → SUPPLIER` مباشرةً، وإعادة السياق من البحث والتنبيهات). |
| **P1 — مهمة (اكتمال الترابط العابر للأقسام)** | `G42-02`, `G42-04`, `G42-05`, `G42-08`, `G42-09` | جعل البحث العام والتنبيهات والمكتب الرقمي والتحليلات توصل فعلاً إلى **السجل المستهدف** لا إلى الصفحة العامة فقط. |
| **P2 — تحسين تجربة وتنظيف القشرة** | `G42-10`, `G42-11`, `G42-12`, `G42-13`, `G42-14` | تقليل النقرات، إزالة ضوضاء الترقيم في الهواتف، تنبيه هادئ للإجراءات المخفية داخل الدرج، ومنع تراكم طلبات/حلقات المكدس. |
| **P3 — خارج نطاق `G4.2` (تُؤجَّل)** | `G42-15` (نقل `invoiceCustomerRefs`) + فصل ملكية `AdminReferenceData` (`G4.3`) | تجنّب خلط تغييرات المحرك أو إعادة هيكلة `G4.3` داخل `G4.2`. |

---

## 5. التصميم المقترح لكل قسم (تبويبات، قوائم، تفاصيل، إجراءات)

> التسلسل المعتمد: **القسم ← التبويب ← القائمة/مساحة العمل ← التفاصيل ← الإجراء.**  
> **لا يُحذف أي قسم أو تبويب أو وظيفة موجودة.**

1. **`ADMIN` (لوحة التحكم والإدارة)**
   - *التبويبات:* `لوحة التحكم` ← `ملف الصيدلية والفروع` ← `المستخدمون والأدوار` ← `الوردية والتنبيهات` *(تبقى كما هي في `G4.2`؛ وتُنفّذ إعادة توزيع ملكية `AdminReferenceData` في `G4.3` وفق القرار 2).*
   - *تحسين `G4.2`:* صفوف التنبيهات في `SHIFT_ALERTS` وبطاقات `DASHBOARD` تستعمل `navigateWithEntity` بـ`alert.referenceId` و`sourceModule = ADMIN` بدلاً من `onOpenModule` الأعمى (`G42-08`).
   - *التمثيل:* KPIs + رسم اتجاه المبيعات في `DASHBOARD`؛ جدول قابل للتمرير في `SHIFT_ALERTS`؛ إجراءات مراجعة/فتح الكيان في نفس الصف.

2. **`POS` (نقطة البيع والفواتير)**
   - *التبويبات:* `نقطة البيع (SELL)` ← `الفواتير والمرتجعات (INVOICES)`.
   - *تحسين `G4.2`:* عرض `ContextualOriginBar` عند الوصول من `PRESCRIPTIONS` (مع زر عودة واضح بعد إتمام البيع أو قبله)، والحفاظ التام على عدم إضافة أي دواء للسلة تلقائياً عند الانتقال من `MEDICINES`، وبقاء `LoadPrescriptionToCart` الصريح للوصفات.
   - *التمثيل:* Split-pane في `>=720dp` وBottomSheet للسلة على الهاتف؛ معاينة إيصال ومرتجع مرتبط بالدفعة المحجورة.

3. **`MEDICINES` (الأدوية والمنتجات)**
   - *البنية:* بحث + فلاتر (`الكل` / `Rx` / `OTC` / `ناقص الرصيد`) + جدول/قائمة `Master-Detail`.
   - *تحسين `G4.2`:* الإبقاء على التصميم النظيف الحالي؛ عند فتحه من `GlobalSearchSheet` أو `INVENTORY` أو `POS`، يظهر `ContextualOriginBar` متسق ورابطا الانتقال الصريحان («عرض في المخزون» / «عرض في نقطة البيع»).

4. **`INVENTORY` (المخزون والدفعات)**
   - *التبويبات:* `جدول الدفعات (BATCHES)` ← `معاينة FEFO` ← `سجل الحركات (MOVEMENTS)`.
   - *تحسين `G4.2`:* الحفاظ على `Master-Detail` وأوعية الكميات الأربعة؛ التأكد من إمكانية الوصول للدفعة مباشرة من `GRN`، ومن المرتجع (`POS`)، ومن تنبيهات `ADMIN`/`NotificationsPanelSheet` مع `sourceModule`.
   - *التمثيل:* جدول الدفعات + لوحة تفاصيل بإجراءات (`عزل`, `تلف`, `إفراج`) + رابط `الدواء`.

5. **`PURCHASING` (المشتريات والموردون)**
   - *التبويبات:* `طلبات الشراء (ORDERS)` ← `مستندات الاستلام (GRN)` ← `الموردون والذمم (SUPPLIERS)`.
   - *تحسين `G4.2` (`G42-07`):* تمرير `pendingSupplierId` إلى `SuppliersSection` ليُحدَّد `selectedSupId` تلقائياً عند وصول `WorkspaceEntityType.SUPPLIER` مع `entityId` (من البحث العام أو من `FINANCE`)، وإضافة `BackHandler` سليم داخل التفاصيل.
   - *التمثيل:* `PO` مع `PoStageStepper` ← `GRN` ← روابط الدفعات المستلمة + كشف المورد وسداد الفاتورة المخصصة.

6. **`PRESCRIPTIONS` (الوصفات والخدمات الصيدلانية)**
   - *التبويبات (بعد إصلاح `G4.1`):* `قائمة الوصفات (QUEUE — المعلّقة فقط)` ← `السجل والمصروفة (HISTORY)` ← `الخدمات الصيدلانية (SERVICES)`.
   - *تحسين `G4.2` (`G42-05`, `G42-06`):*
     - استقبال `navRequest` من نوع `PRESCRIPTION` لفتح الوصفة المحددة (في `QUEUE` أو `HISTORY` تلقائياً حسب حالتها!).
     - عند الضغط على «إرسال إلى نقطة البيع» (`rx_send_to_pos_button`)، الانتقال عبر `navigateWithEntity(POS, rx.id, ..., sourceModule = PRESCRIPTIONS)` (أو تمرير `sourceModule` دون كسر ربط السلة الحالي) ليظهر `ContextualOriginBar` داخل `POS`.
     - عرض رابط سياقي للفاتورة المرتبطة (`linkedInvoiceId`) عند عرض وصفة `DISPENSED` في `HISTORY`! *(ميزة رابط عرض موجودة بياناتها فعلياً في النموذج، وليست ميزة جديدة.)*

7. **`FINANCE` (الإدارة المالية)**
   - *التبويبات (مع عزل KPIs من `G4.1`):* `لوحة المالية (OVERVIEW)` ← `الحركات والقيود (LEDGER)` ← `المصروفات التجريبية (EXPENSES)` ← `الذمم والتقارير (REPORTS)`.
   - *تحسين `G4.2`:*
     - استقبال `navRequest` (`EXPENSE` / `INVOICE` / `PURCHASE_ORDER` / `SUPPLIER`) مع اختيار التبويب المناسب (`REPORTS` أو `LEDGER` أو `EXPENSES`).
     - `[تحسين مقترح]`: إضافة زر «فتح في المشتريات» داخل صف المورد في `REPORTS` بجانب «سداد» ليُفتح المورد المحدد مباشرةً (`SUPPLIER`, `sup.id`, `sourceModule = FINANCE`) دون حذف زر السداد الحالي.

8. **`STAFF_SHIFTS` (الموظفون والورديات)**
   - *التبويبات (مع عزل KPIs من `G4.1`):* `الوردية النشطة والصندوق (ACTIVE)` ← `سجل الورديات (HISTORY)` ← `دليل الموظفين والأدوار (STAFF)` *(نقل/تخصيص RBAC مؤجّل لـ `G4.3` وفق القرار 2).*
   - *تحسين `G4.2`:* استقبال `navRequest` (`SHIFT`) لفتح `HISTORY` أو `ACTIVE` عند النقر على شريحة الوردية في الشريط العلوي (`G42-12`) أو نتيجة بحث عن وردية أو تنبيه فارق صندوق، مع `ContextualOriginBar`.

9. **`DIGITAL_OFFICE` (المكتب الرقمي)**
   - *التبويبات (مع عزل شريط الحالات من `G4.1`):* `مستعرض المستندات (DOCUMENTS)` ← `سجل النشاط (ACTIVITY)` ← `المراسلات والملاحظات (NOTES)`.
   - *تحسين `G4.2` (`G42-09`):*
     - تحويل `onOpenSourceModule` ليُرسل `(module, entityId, entityType, sourceModule = DIGITAL_OFFICE)` عندما يتوفر مرجع السجل الأصلي داخل `OfficeDocumentDetailPanel` (مثل `PO`, `GRN`, `Invoice`, `Rx`, `Shift`).
     - استقبال `navRequest` لنتائج البحث عن مذكرات المكتب الرقمي (`NOTES` / `DOCUMENTS`).

10. **`ANALYTICS` (التحليلات والتقارير)**
    - *التبويبات:* `نظرة عامة` ← `المبيعات والأصناف` ← `المخزون والمشتريات` ← `المالية والمصروفات` ← `الورديات والوصفات`.
    - *تحسين `G4.2` (`G42-09`):* تمرير `sourceModule = ANALYTICS` في جميع أزرار «فتح القسم» (`onOpenModule`) داخل تبويبات التحليلات، حتى يعود المدير/الصيدلي إلى التحليلات بنقرة واحدة عبر `ContextualOriginBar`.

---

## 6. تدفقات العمليات العابرة للأقسام (End-to-End Flows)

| التدفق | المسار المستهدف بعد `G4.2` | حفظ السياق والعودة |
|---|---|---|
| **المشتريات ← الاستلام ← المخزون** | `PURCHASING (PO)` → `GRN` → `Batch` → `INVENTORY (BATCHES)` | `ContextualOriginBar` يعيد مباشرةً إلى `PURCHASING` دون إعادة إدخال. |
| **الأدوية ↔ المخزون ↔ نقطة البيع** | `MEDICINES` ↔ `INVENTORY` ↔ `POS` | الانتقال من `MEDICINES` إلى `POS` يركّز الدواء فقط ولا يضيفه تلقائياً للسلة. |
| **الوصفات ← الصرف ← الفواتير** | `PRESCRIPTIONS (QUEUE)` → `LoadPrescriptionToCart` → `POS (SELL)` → فاتورة → `HISTORY` (مع رابط الفاتورة المرتبطة) | `sourceModule = PRESCRIPTIONS` يتيح العودة السريعة لطابور الوصفات. |
| **المبيعات ← المرتجعات ← المالية** | `POS (INVOICES)` → مرتجع → الدفعة المحجورة في `INVENTORY` / القيد المالي في `FINANCE` | كل انتقال يحمل `entityId` و`sourceModule`. |
| **الموظفون ← الورديات ← التقارير** | `TopBar` شريحة الوردية (نقر) → `STAFF_SHIFTS (ACTIVE)` → إغلاق بجرد أعمى → تقرير → `ANALYTICS (SHIFTS_RX)` | العودة للمكان السابق عبر `ContextualOriginBar` أو `BackHandler`. |
| **البحث العام / التنبيهات ← السجل** | `GlobalSearchSheet` / `NotificationsPanelSheet` → أي سجل من الأنواع الـ10+ | يمرر `sourceModule = currentModule` عند القفز من البحث أو التنبيهات. |

---

## 7. الفروق المطلوبة بين الهاتف (`Compact`) والمتوسط (`Medium`) والتابلت (`Expanded`)

| البُعد | الهاتف (`<600dp`) | المتوسط (`600–839dp`) | التابلت / الشاشات الواسعة (`>=840dp`) |
|---|---|---|---|
| **الشريط العلوي** | إزالة `01 •` لتوفير عرض للاسم العربي (`G42-13`). إبقاء البحث + التنبيهات + شارة `DEMO`. | إزالة `01 •` + **جعل شريحة الوردية قابلة للنقر** لفتح `STAFF_SHIFTS` (`G42-12`). | إزالة `01 •` + **إزالة `ws_topbar_reset_button`** (القرار 3) + شريحة وردية قابلة للنقر + شارة `DEMO MODE`. |
| **التنقل الرئيسي** | `BottomBar` (4 أقسام أساسية) + «الأقسام» مع **نقطة/شارة مجمّعة هادئة** لعدد الإجراءات في الأقسام المخفية (`G42-14`). | `NavigationRail` (6 أقسام) + «الكل» مع **نقطة/شارة مجمّعة** للأقسام المخفية. | شريط جانبي دائم قابل للطي يعرض الـ10 أقسام وشاراتها مباشرة. |
| **التفاصيل والعودة** | `MasterDetailPane` يعرض القائمة أو التفاصيل بالتبادل مع `BackHandler` و`ContextualOriginBar`. | تحوّل تكيّفي حسب العرض الداخلي المتاح. | `List-Detail` متجاور (في `POS`, `MEDICINES`, `PURCHASING`, `PRESCRIPTIONS`, `DIGITAL_OFFICE`) مع `ContextualOriginBar` مضغوط. |
| **الثيمين وRTL** | جميع العناصر تستخدم `MaterialTheme.colorScheme` و`PharmaTheme.extendedColors` دون ألوان ثابتة، مع `ar-rIQ-ldrtl`. | نفس القواعد. | نفس القواعد + مراعاة التباين في الوضع الفاتح والداكن. |

**نقاط `[يتطلب تحققاً بصرياً على جهاز فعلي]`:**
- سهولة الوصول الإبهامي لزر «الأقسام» وشريحة الوردية على هاتف `360dp` بيد واحدة.
- سلاسة انيميشن `AnimatedContent` عند التبديل السريع بين الأقسام مع `ContextualOriginBar`.
- قراءة شرائط التبويب الأفقية وتباين النصوص العربية في الوضع الفاتح (`WarningOrange` / `TextTertiaryLight` المسجل سابقاً في `G3-F3.2`).
- إيماءة الرجوع النظامية (Predictive Back) على Android 14+.

---

## 8. الملفات المتوقع تعديلها في التنفيذ (`G4.2` فقط)

> **لم يُعدّل أي ملف من هذه القائمة في هذه المهمة.**

| الملف | الغرض |
|---|---|
| `app/src/main/java/com/example/ui/navigation/WorkspaceNavTarget.kt` | إضافة أنواع الكيانات المطلوبة فعلياً (`PRESCRIPTION`, `SHIFT`, `EXPENSE`, `OFFICE_NOTE`) مع الحفاظ على `listSaver` والتوافق الخلفي. |
| `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt` | إزالة `ws_topbar_reset_button` (القرار 3)، إزالة `navOrderLabel` من الشريط العلوي، جعل شريحة الوردية قابلة للنقر، إضافة شارة الإجراءات المخفية على «الأقسام»/«الكل»، تصفير `pendingNavRequest` في `navigateTo`، تحسين `returnToSource` لمنع الحلقات، تمرير `sourceModule = currentModule` من البحث/التنبيهات، واستكمال ربط `navRequest` للأقسام المتبقية. |
| `app/src/main/java/com/example/ui/shell/WorkspaceOverlays.kt` | توسيع `GlobalSearchSheet` ليشمل `goodsReceipts`, `saleReturns`, `prescriptions`, `demoExpenses`, `shifts`, `officeNotes` (مع تحديث نص التلميح)، وتنظيم نتائج الحالة الفارغة بتوازن بين الأنواع. |
| `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt` + `PurchasingDetailPanels.kt` | تمرير `pendingSupplierId` لتحديد `selectedSupId` تلقائياً عند وصول `SUPPLIER` بـ`entityId`. |
| `app/src/main/java/com/example/ui/modules/prescriptions/PrescriptionsWorkspaceScreen.kt` | استقبال `navRequest` (`PRESCRIPTION` مع اختيار `QUEUE`/`HISTORY` تلقائياً)، تمرير `sourceModule = PRESCRIPTIONS` عند الإرسال لـ`POS`، وإظهار رابط الفاتورة المرتبطة (`linkedInvoiceId`) عند الصرف. |
| `app/src/main/java/com/example/ui/modules/finance/FinanceWorkspaceScreen.kt` | استقبال `navRequest` (`EXPENSE`, `SUPPLIER`, `INVOICE`, `PO`) + زر سياقي «عرض في المشتريات» بجانب «سداد». |
| `app/src/main/java/com/example/ui/modules/staffshifts/StaffShiftsWorkspaceScreen.kt` | استقبال `navRequest` (`SHIFT`) مع `ContextualOriginBar`. |
| `app/src/main/java/com/example/ui/modules/digitaloffice/DigitalOfficeWorkspaceScreen.kt` + `analytics/AnalyticsWorkspaceScreen.kt` + `admin/AdminWorkspaceScreen.kt` | تمرير `(module, entityId, entityType, sourceModule)` عند القفز للسجلات، واستقبال `navRequest` في `DIGITAL_OFFICE`. |
| `app/src/test/java/com/example/ui/WorkspaceShellRobolectricTest.kt` + `PhaseV3PrecisionPolishRobolectricTest.kt` | تحديث اختباري `ws_topbar_reset_button` ليتحققا من `SimulationControlSheet` (`control_sheet_reset_demo_button`) وفق القرار 3. |
| `app/src/test/java/com/example/ui/PhaseG42NavigationRobolectricTest.kt` | *(جديد)* اختبارات قبول `G4.2`. |

---

## 9. خطة تنفيذ مرحلية صغيرة قابلة للمراجعة

لتقليل المخاطرة وتسهيل المراجعة، تُقسَّم `G4.2` إلى **3 دفعات تنفيذ صغيرة ومتتابعة**:

- **G4.2.1 — تنظيف القشرة وقرار `Reset Demo` وإصلاح `BackStack`/`SUPPLIER`:**
  - `G42-01` (+ تحديث اختباري `G42-16`)، `G42-07` (`SUPPLIER`)، `G42-10`، `G42-11`، `G42-12`، `G42-13`، `G42-14`.
  - *حجم منخفض (3–4 ملفات UI + تحديث اختبارين) ومخاطرة منخفضة جداً.*
- **G4.2.2 — توسيع البحث العام والتنبيهات وتوحيد `sourceModule`:**
  - `G42-02`، `G42-03`، `G42-04`، إضافة أنواع `WorkspaceEntityType` المطلوبة في `WorkspaceNavTarget.kt`.
  - *مخاطرة منخفضة–متوسطة (ملفان أساسيان + اختبارات بحث وتنبيهات).*
- **G4.2.3 — توصيل الأقسام الستة المتبقية وتدفقات العودة السياقية:**
  - `G42-05`، `G42-06` (`PRESCRIPTIONS ↔ POS` + رابط الفاتورة للوصفات المصروفة)، `G42-08` (`ADMIN`)، `G42-09` (`DIGITAL_OFFICE` و`ANALYTICS`)، `FINANCE` و`STAFF_SHIFTS`.
  - *مخاطرة متوسطة بسبب تعدد توقيعات الدوال (تبقى جميع المعاملات الجديدة بقيم افتراضية للمحافظة على التوافق الكامل مع الاختبارات القائمة).*

---

## 10. معايير القبول والاختبارات لكل دفعة

| الدفعة | معايير القبول والاختبارات المطلوبة |
|---|---|
| **G4.2.1** | (1) `ws_topbar_reset_button` غير موجود في `Expanded`، وإعادة الضبط تعمل بالكامل من `SimulationControlSheet` مع حوار التأكيد. (2) النقر على شريحة الوردية في `Medium`/`Expanded` يفتح `STAFF_SHIFTS`. (3) العنوان العلوي لا يحتوي `01 •` على `360dp`. (4) زر «الأقسام»/«الكل» يُظهر شارة عند وجود إجراءات في `PURCHASING` أو `PRESCRIPTIONS`. (5) `GlobalSearch → SUPPLIER` يفتح تفاصيل المورد المحدد مباشرة. (6) التنقل المباشر يصفّر `pendingNavRequest` القديم ولا ينتج حلقات في `moduleBackStack`. |
| **G4.2.2** | (1) `GlobalSearchSheet` يعثر على `GRN`, `saleReturn`, `prescription`, `expense`, `shift`, `officeNote` بجانب الكيانات الـ5 السابقة. (2) القفز من البحث أو التنبيهات يحفظ `sourceModule` ويعرض `ContextualOriginBar` ويعيد القسم السابق بنقرة. (3) `NotificationsPanelSheet` يستنتج أنواع `rx_`, `shf_`, `sup_` بدقة. |
| **G4.2.3** | (1) `PRESCRIPTIONS → POS` يعرض `ContextualOriginBar` داخل `POS` ويعيد للوصفات. (2) الوصفة `DISPENSED` تعرض رابط فتح فاتورتها المرتبطة في `POS`. (3) فتح `PRESCRIPTION` من البحث يختار `QUEUE` أو `HISTORY` تلقائياً حسب حالتها. (4) تنبيهات `ADMIN (SHIFT_ALERTS)` تفتح السجل المستهدف لا القسم فقط. (5) روابط `DIGITAL_OFFICE` و`ANALYTICS` و`FINANCE → المشتريات` تمرر `entityId` و`sourceModule`. (6) مرور كامل الاختبارات (`189`+ الجديدة)، `lintDebug: 0 errors`، و`assembleDebug` ناجح. |

---

## 11. المخاطر والوظائف التي يجب حمايتها

| الخطر | الوظائف المحمية / طريقة التخفيف |
|---|---|
| كسر توافق الاستدعاءات في الاختبارات المستقلة | جميع معاملات `navRequest`, `onConsumeNavRequest`, `onReturnToModule` المضافة للشاشات تأخذ قيماً افتراضية (`= null`, `= {}`). |
| تغيير سلوك إضافة الدواء من `MEDICINES` إلى `POS` | **قاعدة صارمة:** الانتقال السياقي من `MEDICINES → POS` يركّز الدواء فقط ولا يضيفه إلى السلة. يبقى `LoadPrescriptionToCart` من `PRESCRIPTIONS` صريحاً فقط عند نقر زر الإرسال. |
| المساس بـ`WorkspaceModule.id` أو المسارات أو `SimulationStore` | عدم إعادة تسمية أي `id`/`route`، وعدم تعديل `simulation/`, `data/local/`, Gradle، أو `SeedData`. |
| كسر اختبارَي `ws_topbar_reset_button` | تحديثهما في نفس الدفعة (`G4.2.1`) ليتحققا من المسار المعتمد عبر `SimulationControlSheet`. |
| تكرار حلقات الرجوع أو تجمّد `ContextualOriginBar` | اختبار المسارات المركبة (`A → B → C → return`) والتأكد من عدم ظهور `originModule == currentModule` وتصفير `pendingNavRequest` عند `navigateTo`. |
| ازدحام الشريط العلوي على `360dp` | إزالة `navOrderLabel` تساعد فعلياً؛ والتحقق باختبار `360dp` من عدم قص العنوان أو تداخل الأيقونات (مع تأكيد بصري لاحق على جهاز فعلي). |

---

## 12. القرارات المطلوبة من المالك قبل بدء تنفيذ G4.2.1

1. **اعتماد تسلسل الدفعات:** هل تعتمد تنفيذ `G4.2` على ثلاث دفعات صغيرة (`G4.2.1` → `G4.2.2` → `G4.2.3`) مع التوقف والمراجعة بعد كل دفعة؟
2. **شارة «الأقسام» / «الكل» (`G42-14`):** هل تفضّل عرض **مجموع عدادات** الأقسام المخفية (مثلاً `3`) أم **نقطة تنبيه صغيرة** بدون رقم لتبقى أكثر هدوءاً بصرياً؟
3. **إصلاح `WorkspaceModule` أو الإبقاء:** تأكيد عدم تغيير أي `id` أو `route` (مع الاكتفاء بإزالة البادئة `01 •` من الشريط العلوي فقط).
4. **تأجيل `G42-15` (`invoiceCustomerRefs`):** تأكيد إبقائه خارج `G4.2` لعدم المساس بـ`SimulationStore`.

*(ملاحظة: قرار `Reset Demo` — القرار 3 — وقرار فصل `AdminReferenceData` للمرحلة `G4.3` — القرار 2 — معتمدان مسبقاً ولا يُعاد طلبهما.)*

---

*تم إعداد هذا التقرير بصيغة `READ-ONLY` دون أي تعديل برمجي أو تشغيل بناء/اختبارات.*
