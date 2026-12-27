# G4.2.2-V — Integration Verification & Closure Audit

**التاريخ:** 2026-12-26  
**النوع:** مراجعة تكاملية مستقلة للقراءة فقط (`READ-ONLY AUDIT`)  
**الدفعة محل التدقيق:** `G4.2.2 — Global Search & Notifications Integrity`  
**المرجع السابق:** `docs/promotional/experience/g4/G4_2_2_IMPLEMENTATION_REPORT.md`  
**القرار النهائي الموصى به:** **`ACCEPT WITH CONDITIONS`**

> **نطاق الالتزام:** لم يُعدَّل أي ملف برمجي أو اختباري أو إعدادي (`0` تعديلات على `src/` أو Gradle أو الموارد)، ولم يُضَف أي اختبار جديد، ولم يُصلَح أي خلل مكتشف أثناء هذا التدقيق. اقتُصِرت الكتابة على إنشاء ملف التقرير هذا فقط. لم يُشغَّل بناء أو اختبارات جديدة في هذه المهمة؛ جميع مراجع نتائج الاختبارات السابقة مستندة إلى تقرير `G4.2.2` (`JVM / Robolectric`، دون جهاز فعلي أو محاكي).

---

## 1. الملخص التنفيذي

أثبت التدقيق التكاملي أن تنفيذ `G4.2.2` يحقق أساساً متيناً لسلامة تحديد السجلات ومسار فتح المرتجعات (`SALE_RETURN`) ومنع الحلقات الذاتية (`sourceModule`) وتقييد استهلاك طلبات التنقل لمرة واحدة (`one-shot`). لم تُرصد أي عيوب حرجة (`P0`).

مع ذلك، كشفت المراجعة عن **خلل وظيفي واحد من الدرجة `P1`** يتعلق بدورة حياة رسائل الخطأ المضمّنة (`feedbackMessage`) عند وصول طلب تنقل جديد صالح بعد طلب فاشل سابق، بالإضافة إلى **أربع فجوات/تحسينات من الدرجة `P2`** أهمها خطأ في `testTag` داخل اختبار `G4.2.2` يجعل التحقق من غياب نافذة تفاصيل المرتجع يعطي نتيجة **خضراء زائفة (`false-green`)**.

| الفئة | العدد | الخلاصة |
|---|---|---|
| `P0` — حرج / مانع للإغلاق | `0` | لا توجد انهيارات أو طفرات غير مصرح بها أو تداخل بين أنواع السجلات |
| `P1` — مهم / يُوصى بمعالجته قبل أو ضمن `G4.2.3` | `1` | بقاء لافتة الخطأ المضمّنة (`feedbackMessage`) ظاهرة بعد نجاح طلب تنقل لاحق صالح في الشاشات الأربع الموصولة |
| `P2` — متوسط أو طفيف / تحصين وجودة اختبارات | `4` | خطأ `testTag` في اختبار المرتجع المفقود + فحص غير محصور لـ `returnNumber`، عدم مطابقة `target` مع `inferredType` في الإشعارات، عدم تماثل تجربة الخطأ بين البحث والإشعارات (+ غياب `dismiss` للـ `SnackBar`)، فجوات تغطية اختبارية |

**التوصية النهائية:** **`ACCEPT WITH CONDITIONS`** — يمكن اعتماد إغلاق `G4.2.2` **بشرط** إدراج إصلاح `P1` وإصلاحات `P2` المحددة (وخصوصاً تصحيح `testTag` الاختبار) في دفعة تصحيح صغيرة معتمدة أو كشرط دخول إلزامي لـ `G4.2.3`.

---

## 2. نتائج التدقيق حسب المحاور الأربعة

### المحور الأول: سلامة تحديد السجلات (`entityExistsInState` و `inferAlertEntityType` ومسارات الاستدعاء)

**الحكم:** **ناجح بنيوياً (`PASS`)** مع ملاحظتين `P2` لتحصين التكامل وتوحيد التجربة.

1. **مطابقة النوع ومصدر البيانات الصحيح (`PASS`):**
   - `WorkspaceShell.kt:654–673`: الدالة `entityExistsInState(state, entityType, entityId)` ترفض فوراً `entityType == null` أو `entityId.isNullOrBlank()` (السطر `659`)، ثم تستخدم `when (entityType)` شاملة لجميع الأنواع الـ `11`، بحيث يُفحص كل نوع ضد قائمته المخصصة حصراً:
     - `MEDICINE -> state.medicines` (`661`)
     - `BATCH -> state.batches` (`662`)
     - `PURCHASE_ORDER -> state.purchaseOrders` (`663`)
     - `SUPPLIER -> state.suppliers` (`664`)
     - `GOODS_RECEIPT -> state.goodsReceipts` (`665`)
     - `INVOICE -> state.invoices` (`666`)
     - `SALE_RETURN -> state.saleReturns` (`667`)
     - `PRESCRIPTION -> state.prescriptions` (`668`)
     - `EXPENSE -> state.demoExpenses` (`669`)
     - `SHIFT -> state.shifts` (`670`)
     - `OFFICE_NOTE -> state.officeNotes` (`671`)
2. **الأمان ضد تصادم المعرّفات (`ID Collision`) (`PASS`):**
   - لأن الفحص مقيّد بنوع `entityType` ولا يمسح جميع القوائم، فإن وجود نفس المعرّف النصي (مثلاً `"x_01"`) في كلٍّ من `state.medicines` و`state.batches` لا يؤدي إلى قبول سجل غير مطابق عند الاستعلام بالنوع المقصود.
   - `inferAlertEntityType` (`WorkspaceShell.kt:640–652`) يفرّق بين البادئات (`bat_`, `po_`, `grn_`, `ret_`, `med_`, `inv_`, `sup_`, `rx_`, `shf_`/`shift_`) ويعيد `null` بأمان لأي بادئة غير معروفة أو فارغة.
3. **التعامل مع السجلات المفقودة والموجودة (`PASS`):**
   - مسار البحث العام (`WorkspaceShell.kt:569–579`): إذا لم يوجد السجل أو كان المعرّف فارغاً، يعرض `SnackBar` عربية واضحة (`"السجل المطلوب (...) غير موجود حالياً."`) وينفّذ `navigateTo(target)` دون انهيار.
   - مسار الإشعارات (`WorkspaceShell.kt:589–604`): يتحقق من `entityExistsInState(simState, inferredType, refId)`؛ للوحدات غير الموصولة (`!isWiredModule`) يعرض `SnackBar` وينتقل بـ `navigateTo(target)`؛ أما للوحدات الأربع الموصولة (`MEDICINES`, `INVENTORY`, `POS`, `PURCHASING`) فيمرر الطلب ليُعالَج داخل الشاشة ويعرض لافتة الخطأ المضمّنة.
4. **ملاحظات `P2` المرصودة:**
   - **غياب التحقق من توافق `target` مع `inferredType` (`WorkspaceShell.kt:589–604`):** إذا حمل إشعار `relatedSectionId = "sec_04"` (`POS`) مع `referenceId = "bat_03"` (`BATCH`)، فستُمرَّر `BATCH` إلى `PosWorkspaceScreen` الذي يصل إلى `else -> Unit` (`PosWorkspaceScreen.kt:177`) ويستهلك الطلب بصمت دون فتح الدفعة أو إظهار رسالة خطأ.
   - **عدم تماثل تجربة الخطأ (`WorkspaceShell.kt:571–578` مقابل `596–603`):** البحث يعرض `SnackBar` دائماً حتى للوحدات الموصولة، بينما الإشعارات تستخدم لافتة مضمّنة للوحدات الموصولة و`SnackBar` لغير الموصولة. كلا المسارين آمن لكن التجربة غير موحدة.
   - **ملاحظة معلوماتية حول `exp_` و `note_` (`WorkspaceShell.kt:640–652`):** لا تحتوي `inferAlertEntityType` على بادئتَي `exp_` و`note_` لأن نطاق `G4.2.2` طلب `rx_`, `shf_`, `shift_`, `sup_` فقط، ولا يوجد حالياً أي مُولِّد `SimAlert` في المحاكاة ينتج `exp_` أو `note_`.

---

### المحور الثاني: مسار فتح المرتجعات (`SALE_RETURN`)

**الحكم:** **ناجح وظيفياً (`PASS`)** مع ملاحظة اختبارية `P2` (مفصلة في المحور الرابع).

تم تتبّع السلسلة الكاملة لقراءة فقط من مصدر البحث حتى واجهة تفاصيل المرتجع:

1. **إنشاء نتيجة البحث (`WorkspaceOverlays.kt:184–196`):**
   - `GlobalSearchResult` يُنشأ بمعرّف `"ret_${ret.id}"`، العنوان `ret.returnNumber`، الوجهة `WorkspaceModule.POS`، `entityId = ret.id`، والنوع `WorkspaceEntityType.SALE_RETURN`.
2. **التحقق والتوجيه مع حفظ المصدر (`WorkspaceShell.kt:569–578`):**
   - يتحقق عبر `entityExistsInState(simState, WorkspaceEntityType.SALE_RETURN, ret.id)`، ويحسب `sourceModule = currentModule.takeIf { it != target }` (مانع للحلقة الذاتية).
3. **معالجة الطلب داخل نقطة البيع (`PosWorkspaceScreen.kt:167–180`):**
   - ينتقل إلى التبويب `PosTab.INVOICES.name` (`168`).
   - إذا كان `targetId` موجوداً في `state.saleReturns` يعيّن `pendingReturnId = targetId` (`170–171`).
   - إذا كان مفقوداً يعيّن رسالة خطأ عربية واضحة: `"المرتجع المطلوب (${targetId.orEmpty()}) غير موجود حالياً."` مع `feedbackIsError = true` (`172–175`).
   - يستهلك الطلب لمرة واحدة عبر `onConsumeNavRequest(navRequest.requestId)` (`179`).
4. **استهلاك `initialSelectedReturnId` (`PosInvoicesReturnsSection.kt:108–115`):**
   - يتحقق مجدداً من `state.saleReturns.any { it.id == initialSelectedReturnId }` قبل تعيين `selectedReturnId = initialSelectedReturnId`، ثم يستدعي `onConsumeSelectedReturn()`.
5. **عرض تفاصيل المرتجع (`PosInvoicesReturnsSection.kt:344–360`, `379–470`):**
   - يعرض `ModalBottomSheet` بداخلها `ReturnDetailSheetContent` موسومة بـ **`Modifier.testTag("pos_return_detail_sheet")`** (`379`).
   - تعرض رقم المرتجع (`saleReturn.returnNumber`)، رقم الفاتورة الأصلية (`saleReturn.originalInvoiceNumber`)، السبب (`saleReturn.reason`)، إجمالي الاسترداد (`saleReturn.refundTotalIqd`)، وروابط الدفعات المعزولة (`pos_ret_open_batch_${line.quarantineBatchId}`، السطر `442`).
6. **انعدام الطفرات (`Zero Mutations`):**
   - لا يستدعي هذا المسار `onDispatch` إطلاقاً، وتظل حالة `SimulationState` دون أي تغيير عند فتح المرتجع أو إغلاق اللوحة.
   - بالنسبة لمسار الإشعارات: الدالة `inferAlertEntityType` تتعرف على `ret_` (`WorkspaceShell.kt:645`) رغم عدم وجود مُولِّد إشعارات حالي يُنتج `ret_`.

---

### المحور الثالث: دورة حياة رسائل الخطأ (`feedbackMessage` و `SnackbarHost`)

**الحكم:** **ملاحظة `P1` حقيقية** + ملاحظة `P2` طفيفة.

1. **العزل بين الأقسام (`PASS`):**
   - `feedbackMessage` و`feedbackIsError` معرّفتان بـ `rememberSaveable` داخل كل شاشة وحدة على حدة (`PosWorkspaceScreen.kt:136–137`، `MedicinesWorkspaceScreen.kt:133–134`)، ولا تتسرب رسائل خطأ وحدة إلى وحدة أخرى.
2. **عدم التكرار عند إعادة التركيب (`PASS`):**
   - تُعالج طلبات التنقل داخل `LaunchedEffect(navRequest?.requestId)` مع استدعاء `onConsumeNavRequest(navRequest.requestId)`.
   - تُستدعى `snackbarHostState.showSnackbar(...)` فقط داخل `onSelectResult` (`WorkspaceShell.kt:574–576`) و`onOpenAlertTarget` (`597–599`) أو داخل `LaunchedEffect(store)` (`183–190`).
3. **خلل `P1` — بقاء لافتة الخطأ القديمة بعد طلب تنقل جديد صالح:**
   - في `PosWorkspaceScreen.kt:139–181`، عند نجاح طلب تنقل لاحق (`INVOICE` في `146–147`، `MEDICINE` في `157–161`، `SALE_RETURN` في `170–171`) **لا يتم تصفير `feedbackMessage = null`**.
   - النتيجة: إذا ظهر خطأ سابق (مثل مرتجع مفقود)، ثم فتح المستخدم فاتورة أو دواءً أو مرتجعاً **صالحاً** عبر التنقل السياقي، تبقى لافتة الخطأ الحمراء (`pos_feedback_banner`، `PosWorkspaceScreen.kt:299–306`) ظاهرة فوق السجل الصالح حتى يُغلقها المستخدم يدوياً (`onDismiss = { feedbackMessage = null }`، `302`) أو ينفّذ `SimulationAction` عبر `dispatchWithFeedback` (`223–240`).
   - نفس النمط مؤكد في الشاشات الثلاث الموصولة الأخرى:
     - `MedicinesWorkspaceScreen.kt:143–144`
     - `PurchasingWorkspaceScreen.kt:123–124`, `133–134`, `145–146`
     - `InventoryWorkspaceScreen.kt:151–152`, `161–162`
4. **تفاعل `SnackBar` مع اللافتة المضمّنة (`P2` طفيف):**
   - لا يظهر الاثنان معاً لنفس خطأ الإشعارات لأن شرط `!isWiredModule` (`WorkspaceShell.kt:596`) يستثني الوحدات الأربع التي تعرض لافتات مضمّنة.
   - يمكن نظرياً ظهور `SnackBar` من `store.events` (`WorkspaceShell.kt:185–188`) أسفل الشاشة بالتزامن مع بقاء لافتة مضمّنة أعلى الشاشة (دون تداخل بصري أو انهيار).
   - استدعاءات `snackbarHostState.showSnackbar(...)` في `WorkspaceShell.kt:574–576` و`597–599` لا تستدعي `snackbarHostState.currentSnackbarData?.dismiss()` مسبقاً، مما قد يُكدّس عدة إشعارات `SnackBar` عند النقر السريع المتتالي على سجلات مفقودة.

---

### المحور الرابع: مراجعة اختبارات الانحدار (`PhaseG422SearchAndNotificationsRobolectricTest.kt`)

**الحكم:** **مقبول جزئياً مع فجوة دقة `P2` حرجة نسبياً (اختبار `false-green`).**

| # | الاختبار (الأسطر) | ما يُثبته فعلياً | التقييم والفجوات |
|---|---|---|---|
| 1 | `inferAlertEntityType recognizes rx_ shf_ shift_ sup_ and existing prefixes safely` (`147–162`) | جميع البادئات الـ `10` المقصودة وحالات `null`/فارغ/مسافات/بادئة مجهولة | **قوي** |
| 2 | `entityExistsInState and saver support all 11 entity types cleanly` (`165–204`) | الوجود والغياب والأنواع الـ `11` وحفظ/استعادة `WorkspaceNavRequestSaver` | **جيد** — **فجوة `P2`:** لا يختبر تصادم نفس المعرّف النصي بين قائمتين مختلفتين |
| 3 | `global search finds all 6 new record types and routes each to its target module` (`207–256`) | العثور على الأنواع الـ `6` وتوجيهها، وفتح مستند `GRN` وإثبات عدم إعادة تشغيل الطلب المستهلك | **فجوة `P2`:** في حالة `SaleReturn` (`234–239`) يتحقق من `onNodeWithText(ret.returnNumber, substring = true)` عالمياً بدل حصره داخل `hasAnyAncestor(hasTestTag("pos_return_detail_sheet"))`؛ مع أن `ret.returnNumber` يظهر أيضاً في جدول المرتجعات بالخلفية |
| 4 | `search and notifications pass sourceModule without self-loop and return cleanly` (`259–310`) | تمرير `sourceModule` من البحث والإشعارات والعودة وحارس الحلقة الذاتية | **قوي** |
| 5 | `missing sale return request displays arabic error banner and consumes request once` (`313–341`) | استهلاك `requestId = 777L` وعرض `ret_missing_404` | **خلل `P2` (`false-green`):** السطر `340` يفحص **`"pos_ret_detail_sheet"`** بينما الـ `testTag` الفعلي في `PosInvoicesReturnsSection.kt:379` هو **`"pos_return_detail_sheet"`** — الفحص سيمر دائماً حتى لو فُتحت النافذة بالخطأ! |
| 6 | `notifications panel dispatches rx_ shf_ shift_ and sup_ prefixes to expected modules` (`344–399`) | إرسال الـ callbacks من `NotificationsPanelSheet` معزولة لكل من `rx_`, `shf_`, `shift_`, `sup_` | **جيد جزئياً** — **فجوة `P2`:** لا يختبر المسار المتكامل داخل `WorkspaceShell` لإشعار بمرجع مفقود في وحدة غير موصولة (مثل `rx_missing_404` → `SnackBar` + انتقال آمن)، ولا يختبر عدم توافق `target` مع `inferredType` |

**فجوة اختبارية إضافية مرتبطة بالمحور الثالث:** لا يوجد أي اختبار يتحقق من مسح لافتة الخطأ (`feedbackMessage`) عند وصول طلب تنقل جديد صالح.

---

## 3. الأدلة البرمجية (المسارات والأسطر الدقيقة)

### أ. `entityExistsInState` و `inferAlertEntityType` ومسارات البحث والإشعارات
- `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt:569–579` — `GlobalSearchSheet.onSelectResult`
- `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt:589–604` — `NotificationsPanelSheet.onOpenAlertTarget`
- `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt:640–652` — `inferAlertEntityType`
- `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt:654–673` — `entityExistsInState`
- `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt:183–190` — مستمع `store.events` للـ `SnackBar`

### ب. مسار `SALE_RETURN`
- `app/src/main/java/com/example/ui/shell/WorkspaceOverlays.kt:184–196` — إنشاء نتيجة بحث `SALE_RETURN`
- `app/src/main/java/com/example/ui/modules/pos/PosWorkspaceScreen.kt:167–180` — معالجة `SALE_RETURN` واستهلاك الطلب
- `app/src/main/java/com/example/ui/modules/pos/PosInvoicesReturnsSection.kt:108–115` — التقاط `initialSelectedReturnId`
- `app/src/main/java/com/example/ui/modules/pos/PosInvoicesReturnsSection.kt:344–360`, `379–470` — عرض `ModalBottomSheet` و`ReturnDetailSheetContent` (`testTag("pos_return_detail_sheet")`)

### ج. بقاء `feedbackMessage` عبر طلبات التنقل الصالحة (`P1`)
- `app/src/main/java/com/example/ui/modules/pos/PosWorkspaceScreen.kt:136–181`, `223–240`, `294–307`
- `app/src/main/java/com/example/ui/modules/medicines/MedicinesWorkspaceScreen.kt:133–152`
- `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt:116–157`
- `app/src/main/java/com/example/ui/modules/inventory/InventoryWorkspaceScreen.kt:143–172`

### د. خطأ `testTag` وفجوات الاختبارات
- `app/src/test/java/com/example/ui/PhaseG422SearchAndNotificationsRobolectricTest.kt:234–239` (فحص `returnNumber` غير محصور)
- `app/src/test/java/com/example/ui/PhaseG422SearchAndNotificationsRobolectricTest.kt:340` (`"pos_ret_detail_sheet"` مقابل `"pos_return_detail_sheet"` في `PosInvoicesReturnsSection.kt:379`)

---

## 4. سجل العيوب والفجوات وتصنيف الخطورة (`P0` / `P1` / `P2`)

| المعرّف | الخطورة | الموقع | السبب الجذري | الأثر | الإصلاح المقترح (لم يُنفَّذ) |
|---|---|---|---|---|---|
| `F-01` | **`P1`** | `PosWorkspaceScreen.kt:139–181`, `MedicinesWorkspaceScreen.kt:136–152`, `PurchasingWorkspaceScreen.kt:116–157`, `InventoryWorkspaceScreen.kt:143–172` | الفروع الناجحة داخل `LaunchedEffect(navRequest?.requestId)` لا تصفّر `feedbackMessage = null` | بقاء لافتة خطأ قديمة معروضة فوق سجل جديد صالح حتى الإغلاق اليدوي أو تنفيذ إجراء محاكاة | تصفير `feedbackMessage = null` (و`feedbackIsError = false`) عند نجاح كل فرع صالح في `navRequest` في الشاشات الأربع + إضافة اختبار انحدار |
| `F-02` | **`P2`** | `PhaseG422SearchAndNotificationsRobolectricTest.kt:236`, `340` | خطأ إملائي في اسم الوسم (`pos_ret_detail_sheet` بدل `pos_return_detail_sheet`) وفحص نصي غير محصور داخل اللوحة | الاختبار #5 يعطي أخضر زائفاً في تأكيد غياب نافذة تفاصيل المرتجع؛ الاختبار #3 يعتمد بصورة غير مباشرة على زر Back | تصحيح الوسم إلى `"pos_return_detail_sheet"` وحصر تأكيد `ret.returnNumber` بـ `hasAnyAncestor(hasTestTag("pos_return_detail_sheet"))` |
| `F-03` | **`P2`** | `WorkspaceShell.kt:589–604` | غياب التحقق من مطابقة `target` مع `inferredType` | في حال ورود إشعار يربط `relatedSectionId` غير متوافق مع بادئة `referenceId`، يُستهلك الطلب بصمت دون فتح السجل أو إظهار خطأ | إضافة دالة تحقق توافق (`isEntityTypeSupportedInModule(target, inferredType)`) مع رسالة واضحة أو توجيه آمن عند عدم التطابق |
| `F-04` | **`P2`** | `WorkspaceShell.kt:571–578`, `596–603` | اختلاف سلوك عرض خطأ السجل المفقود بين البحث والإشعارات وعدم استدعاء `currentSnackbarData?.dismiss()` | تفاوت طفيف في تجربة المستخدم وإمكانية تراكم رسائل `SnackBar` عند النقر السريع | استدعاء `snackbarHostState.currentSnackbarData?.dismiss()` قبل `showSnackbar` وتوحيد سياسة الخطأ لاحقاً |
| `F-05` | **`P2`** | `PhaseG422SearchAndNotificationsRobolectricTest.kt` | نقص تغطية: تصادم المعرّفات بين نوعين، إشعار مرجع مفقود في وحدة غير موصولة داخل `WorkspaceShell`، ومسح لافتة الخطأ عند `navRequest` صالح | فجوة اختبارية في الحالات الحدية المذكورة | إضافة هذه الحالات عند تنفيذ دفعة التصحيح المعتمدة |

*(ملاحظة معلوماتية خارج تصنيف العيوب: غياب `exp_` و`note_` من `inferAlertEntityType` مقصود ضمن نطاق `G4.2.2` لعدم وجود مُولِّد إشعارات لهما حالياً.)*

---

## 5. التوصية النهائية وقيود البيئة

- **القرار النهائي الموصى به:** **`ACCEPT WITH CONDITIONS`**
  - **لا توجد عيوب `P0`.**
  - **الشرط الأساسي قبل أو مع بداية `G4.2.3`:** الحصول على موافقة المالك لمعالجة `F-01` (`P1`) وتصحيح `F-02` (`P2`) وإضافة تغطية `F-05`، مع اختيار قرار بشأن `F-03` و`F-04`.
- **قيود البيئة والتحقق:**
  - هذه المهمة `READ-ONLY` بالكامل؛ لم يُشغَّل بناء Gradle أو اختبارات جديدة.
  - آخر تحقق فعلي موثق في تقرير `G4.2.2` كان عبر `JVM / Robolectric` فقط (`209/209` اختباراً)، ولا يوجد جهاز Android فعلي أو محاكي أو `adb` في هذه البيئة.
  - **حالة Git:** لا يوجد مستودع `.git` مهيّأ في هذه البيئة (`HAS_GIT=False`)، لذا لم يُنشأ أي commit ولم يُختلق أي hash، ولم يُنفَّذ أي `push`.
- **الملفات المضافة/المعدّلة/المحذوفة في هذه المهمة:**
  - **مضاف:** `docs/promotional/experience/g4/G4_2_2_V_INTEGRATION_VERIFICATION.md`
  - **معدّل:** لا يوجد (`0`)
  - **محذوف:** لا يوجد (`0`)
