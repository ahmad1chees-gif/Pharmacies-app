# مراجعة ما قبل التنفيذ — Phase V4.2 (`Pre-Implementation Review`)

- **المشروع:** Pharmaceutical Ecosystem — Interactive Product Simulation App
- **المرجع:** جميع وثائق `docs/promotional/ux-audit/v4.1/` (`V4_1_ISSUE_REGISTER.md`, `V4_1_OPERATIONAL_TASK_AUDIT.md`, `V4_1_UX_RECOMMENDATIONS.md`, والوثائق الأربع الأخرى)
- **الحالة:** مكتملة قبل تعديل أي سطر كود

---

## 1. جدول التحقق الشامل للمشكلات (`UX-001` إلى `UX-026`)

| المعرف | الملف / الدالة الفعلية | السبب الجذري مقابل العَرَض | يتطلب تعديل محرك المحاكاة؟ | قرار `V4.2` |
|---|---|---|---|---|
| `UX-001` | `WorkspaceShell.kt:225` (`AnimatedContent`) | **جذري:** غياب `rememberSaveableStateHolder` يدمّر الذاكرة المحلية للوحدات عند التبديل. **عَرَض:** ضياع البحث والفلتر والتبويب والتمرير. | **لا** | **تنفيذ في V4.2** |
| `UX-002` | `WorkspaceShell.kt:165` (`BackHandler`) | **جذري:** معالج رجوع جذري واحد يقفز دائماً لـ `ADMIN` دون مكدس وحدات أو تفويض للتفاصيل/التبويبات. **عَرَض:** إغلاق مفاجئ لتفصيل أو تبويب فرعي. | **لا** | **تنفيذ في V4.2** |
| `UX-003` | `WorkspaceOverlays.kt:235` (`GlobalSearchSheet`) | **جذري:** عقد الانتقال يمرر `WorkspaceModule` فقط دون `(entityId, entityType)`. **عَرَض:** إعادة البحث بعد النقر على النتيجة. | **لا** | **تنفيذ في V4.2** |
| `UX-004` | `PosCartCheckoutPanel.kt` | **جذري:** غياب حقل إدخال كمية رقمي مباشر وشارة السلة بالكتالوج. | لا | مؤجل لـ `V4.3` (خارج نطاق المجموعة الأولى) |
| `UX-005` | `PosCartCheckoutPanel.kt:84–93, 320–325, 416–419` | **جذري:** تهيئة `SPLIT` تحدث مرة واحدة فقط عند النقر على الشريحة، وزر «توازن تلقائي» لا يعالج حالة `splitCash > netTotal`. **عَرَض:** تعطّل صامت لزر «إتمام البيع». | **لا** (التحقق والجمع العددي داخل `SimulationTradeHandlers.kt:226` سليم 100%) | **تنفيذ في V4.2** |
| `UX-006` | `PosCartCheckoutPanel.kt`, `PosWorkspaceScreen.kt`, `PosInvoicesReturnsSection.kt` | **جذري:** **`SimulationAction.CompleteSale` و`SimSaleInvoice` لا يحتويان على حقل عميل.** *(انظر القسم 2: توثيق التعارض والقرار الهندسي.)* | **لا** (نلتزم بعدم تعديل المحرك أو قواعد الذمم `AR`) | **تنفيذ سياق عرض وتحقق UI في V4.2** |
| `UX-007` | `WorkspaceShell.kt:214`, `BusinessSurfaces.kt:64`, `PosWorkspaceScreen.kt:183` | **جذري:** الشريط الجانبي المفتوح (`244dp`) على `1024dp` يترك `779dp` (`747dp` بعد الحواشي) وهو أقل من عتبة `MasterDetailPane` (`840dp`). **عَرَض:** عرض متراكب على تابلت `1024dp`. | **لا** | **تنفيذ في V4.2** |
| `UX-008` | `PrescriptionsWorkspaceScreen.kt:115–118` | **جذري:** فرع `else -> true` في `RxTab.QUEUE`. | لا | مؤجل لـ `V4.3` (خارج النطاق) |
| `UX-009` | `Finance`, `Inventory`, `Rx`, `StaffShifts`, `Purchasing` | **جذري:** KPIs ثابتة فوق التبويبات + `mediumColumns = 4` في `StaffShifts:185`. | لا | مؤجل لـ `V4.3` |
| `UX-010` | `PurchasingWorkspaceScreen.kt:486` | **جذري:** نص ثابت يحوي `ORDERED`/`PARTIALLY_RECEIVED`. | لا | مؤجل لـ `V4.3` |
| `UX-011` | `Admin` / `StaffShifts` / `Finance` / `Purchasing` | تكرار عرض الموظفين/الموردين. | لا | مؤجل لـ `V4.4` |
| `UX-012` | `DigitalOfficeWorkspaceScreen.kt:193–251, 334` | شرائح عرض ثابتة و`.take(40)` صامت. | لا | مؤجل لـ `V4.4` |
| `UX-013` | `Inventory:398–428`, `Medicines:429–477`, `Admin:267` | صفوف غير ملتفة على `360dp`. | لا | مؤجل لـ `V4.3` |
| `UX-014` | `InventoryWorkspaceScreen.kt:556–565` | شرائح `FEFO` بلا بحث. | لا | مؤجل لـ `V4.4` |
| `UX-015` | `MedicinesWorkspaceScreen.kt:371` | تبديل البديل يسقط الأصل. | لا | مؤجل لـ `V4.4` |
| `UX-016` | `PosWorkspaceScreen.kt:122–128` | تأكيد بيع مزدوج (شريط + إيصال). | لا | مؤجل لـ `V4.4` |
| `UX-017` | `AdminWorkspaceScreen.kt:79` | معلمة `onRequestResetDemo` مهجورة. | لا | مؤجل لـ `V4.4` |
| `UX-018` | `WorkspaceShell.kt:551`, `WorkspaceOverlays.kt:477` | تباين موضع `Reset Demo` (هاتف vs لوحي). | لا | توثيق فقط (`V4.4`) |
| `UX-019` | `Medicines:244`, `Purchasing:265`, `NotificationsPanelSheet` | روابط التنقل بين الوحدات تسقط المعرّف. | **لا** | **تنفيذ مع `UX-003` في V4.2** |
| `UX-020` | `WorkspaceModule.kt:42–171` | تباين `navOrder` مع `sec_02/03/04`. | لا | توثيق فقط |
| `UX-021` | `WorkspaceDashboardScreen.kt` | لا توجد حدود `Loading/Error` (القراءة تزامنية من الذاكرة). | لا | لا تغيير مطلوب |
| `UX-022` | `AnalyticsWorkspaceScreen.kt` (`956`), `WorkspaceShell.kt` (`953`) | تجاوز 500 سطر. | لا | مؤجل لـ `V4.4` |
| `UX-023` | `DigitalOfficeWorkspaceScreen.kt:372–375` | فتح ملاحظة من `allDocuments` قد لا يظهر في القائمة المفلترة. | لا | مؤجل لـ `V4.4` |
| `UX-024` | `PharmaDataTable.kt:304` | `useTableGrid = maxWidth >= 600.dp` داخل `MasterDetailPane`. | لا | يُراجع ضمن `UX-007` *(ملاحظة: في `~410–520dp` يفضّل إبقاء `compactRowContent` منعاً لضغط 5 أعمدة).* |
| `UX-025` | `WorkspaceShell` + `PharmaPageHeader` | تآكل الارتفاع على `360×640dp`. | لا | مؤجل لـ `V4.3` |
| `UX-026` | `PurchasingSheets.kt:80, 255`, `PrescriptionsSheets.kt:90` | **جذري:** استخدام `remember` بدل `rememberSaveable` (مع `listSaver` مسطح وآمن لـ `Bundle`) لمسودات `PO` و`GRN` و`Rx`. **عَرَض:** مسح جميع البنود المدخلة عند تدوير الجهاز. | **لا** | **تنفيذ حفظ المسودات (PO, GRN, Rx) في V4.2** |

---

## 2. توثيق التعارض الهندسي والقرار المبرر (`UX-006`)

- **التحقق من الكود الفعلي:**
  - `SimulationAction.CompleteSale` (`SimulationAction.kt:110–114`) يحتوي فقط على `(eventId, paymentMode, customAllocation)`.
  - `SimulationTradeHandlers.completeSale` (`SimulationTradeHandlers.kt:217, 241`) يقبل `CREDIT` دون أي اسم/معرّف عميل، ويضيف قيد `SALE_CREDIT` إلى رصيد ذمم تجميعي.
  - `PhaseR4EngineUnitTest.kt:143` يختبر صراحةً: `store.dispatch(SimulationAction.CompleteSale("cr_sale", SimPaymentMode.CREDIT)) is SimActionResult.Accepted`.
- **التعارض:** تقرير `V4.1` أشار إلى غياب هوية العميل في البيع الآجل (`UX-006`)، لكن تعديل `SimulationModels` / `SimulationAction` / `SimulationTradeHandlers` قد يغيّر عقد المحرك ويخالف ضابط عدم تعديل المحرك دون ضرورة مثبتة أو اختراع عملاء افتراضيين.
- **القرار الهندسي المبرر:**
  - **صفر تعديل** على `SimulationStore` / `SimulationReducer` / `SimulationCalculators` / `SimulationModels` / `SimulationAction` / قواعد الذمم (`AR`).
  - على مستوى واجهة **`POS`** فقط: عند اختيار `CREDIT` أو وجود مبلغ ذمم موجب في `SPLIT` (`splitCredit > 0`)، يُعرض حقل `pos_credit_customer_input` لإدخال اسم العميل أو مرجع الذمة (مطلوب قبل إتمام البيع الآجل في الواجهة مع رسالة تحقق واضحة)، دون اختراع قائمة عملاء وهمية.
  - تُحفظ خريطة العرض `invoiceCustomerRefs: Map<String, String>` مؤقتاً داخل جلسة الواجهة في `WorkspaceShell` (`rememberSaveable` بمفتاح `invoiceId` وتُصفّر عند `Reset Demo`)، وتُعرض بوضوح في إيصال البيع (`pos_issued_receipt_sheet`) وفي صف الفاتورة ونافذة المرتجع (`PosInvoicesReturnsSection`).

---

## 3. المخاطر والاعتماديات وضوابط السلامة

1. **`SaveableStateHolder` (`UX-001`):** لا تُنقل حالة السلة (`activeCart`) إلى Compose؛ تبقى حصراً في `SimulationStore`.
2. **`SPLIT` Auto-Sync (`UX-005`):** لا تُستبدل القيم التي أدخلها المستخدم يدوياً طالما لم يتغير `netTotalIqd` (هذا يحمي أيضاً اختبار `PhaseV3PrecisionPolishRobolectricTest.kt:184` الذي يُدخل `1250000` يدوياً للتحقق من العرض وعدم القص). إعادة التوزيع التلقائية تعمل فقط عندما يتغير `cartTotals.netTotalIqd` وكان التوزيع السابق متوازناً أو لم يهيّأ بعد.
3. **`BackHandler` (`UX-002`):** يجب أن تحترم معالجة الرجوع هذا الترتيب الصارم: `Dialog/Sheet/Drawer` ← لوحة التفاصيل المفتوحة ← التبويب الفرعي ← مكدس الوحدات السابقة ← `ADMIN`.
4. **`MasterDetailPane` (`UX-007`):** خفض العتبة من `840.dp` إلى `720.dp` يطابق `PosWorkspaceScreen.kt:183`، ويضمن عمل العرض الجانبي على `1024dp` حتى مع بقاء الشريط الجانبي مفتوحاً (`747dp >= 720dp`). تبقى الجداول داخل اللوحة الرئيسية بعرض `~410–520dp` في وضع `compactRowContent` الآمن بصرياً.
5. **المسودات (`UX-026`):** استخدام `listSaver<List<T>, String>` مسطح (سلاسل نصية فقط، بلا `Parcelable` معقد) يضمن الأمان التام على `API 29` (`Samsung Galaxy A7 2018`) و`API 36`، ولا يحوّل أي مسودة إلى عملية تجارية معتمدة.
6. **ثبات الاختبارات السابقة:** جميع اختبارات `Phase R3 / R4 / R5 / V1 / V2 / V3` (`95/95`) يجب أن تبقى خضراء دون إضعاف أي assertion.

---

## 4. خطة التنفيذ المرحلي (مجموعات صغيرة مترابطة)

1. **المجموعة 1 (`UX-005` + `UX-006`):** `PosCartCheckoutPanel.kt`, `PosWorkspaceScreen.kt`, `PosInvoicesReturnsSection.kt`.
2. **المجموعة 2 (`UX-001` + `UX-002` + `UX-003` + `UX-019`):** `WorkspaceNavTarget.kt`, `WorkspaceShell.kt`, `WorkspaceOverlays.kt`, والوحدات المستقبلة (`Medicines`, `Inventory`, `Purchasing`, `Prescriptions`, `DigitalOffice`, `Pos`).
3. **المجموعة 3 (`UX-007`):** `BusinessSurfaces.kt` (`MasterDetailPane` عند `720.dp`) + مراجعة استجابة `1024dp`.
4. **المجموعة 4 (`UX-026`):** `PurchasingSheets.kt` (`CreatePoSheet`, `ReceiveGrnSheet`) و`PrescriptionsSheets.kt` (`CreatePrescriptionSheet`).
5. **المجموعة 5:** حزمة اختبارات `PhaseV42RemediationRobolectricTest.kt` التي تغطي جميع البنود الـ `14` المطلوبة + تشغيل الاختبارات الكاملة + `lintDebug` + `assembleDebug` + التحقق من البصمات وكتابة التقرير النهائي.
