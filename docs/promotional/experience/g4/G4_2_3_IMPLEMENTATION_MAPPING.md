# G4.2.3 — Phase 1: Read-only Implementation Mapping Report

**التاريخ:** 2026-12-26  
**النوع:** خريطة تنفيذ للقراءة فقط (`READ-ONLY IMPLEMENTATION MAPPING`)  
**الحالة:** مكتمل — **صفر تعديلات على الكود أو الاختبارات أو Gradle أو الملفات الأخرى** — متوقف بانتظار موافقة المالك قبل بدء التنفيذ البرمجي.  
**الأساس المعتمد:** بعد إغلاق `G4.2.2` و`G4.2.2-R` نهائياً بقرار `ACCEPT`.

---

## 1. الملخص التنفيذي

بعد إغلاق `G4.2.2`، أصبحت 4 وحدات (`POS`, `MEDICINES`, `INVENTORY`, `PURCHASING`) موصولة بالكامل بنموذج التنقل السياقي (`WorkspaceNavRequest` + `ContextualOriginBar`)، مع وجود بنية التحقق والتوافق الموحدة داخل `WorkspaceShell.kt` (`inferAlertEntityType`, `entityExistsInState`, `isEntityTypeCompatibleWithModule`, `resolveEntityNavigation`, `showReplacingSnackbar`).

الهدف من `G4.2.3` هو استكمال التوصيل السياقي للوحدات الست المتبقية (`PRESCRIPTIONS`, `FINANCE`, `STAFF_SHIFTS`, `DIGITAL_OFFICE`, `ADMIN`, `ANALYTICS`) دون المساس بـ `SimulationStore` أو `Room` أو `WorkspaceModule` أو قرار `G4.3` (فصل ملكية `AdminReferenceData`).

**ثلاثة اكتشافات معمارية حاسمة قبل التنفيذ:**
1. **`WorkspaceShell.kt:214–231` (`navigateWithEntity`):** يشترط حالياً `!entityId.isNullOrBlank()` لتوليد `pendingNavRequest`. مسارات الانتقال بدون كيان محدد — مثل `PRESCRIPTIONS → POS` (بعد `LoadPrescriptionToCart`) و`ANALYTICS → أي قسم` — تتطلب إضافة دالة خفيفة `navigateWithOrigin(target, sourceModule, tabHint)` (أو السماح بـ `sourceModule` عند فراغ `entityId`) دون تمرير معرّف كيان وهمي أو إظهار خطأ سجل مفقود.
2. **`WorkspaceShell.kt:717–720` (`isWiredModule`):** يضم حالياً 4 وحدات فقط (`MEDICINES`, `INVENTORY`, `POS`, `PURCHASING`). عند توصيل `PRESCRIPTIONS`, `FINANCE`, `STAFF_SHIFTS`, `DIGITAL_OFFICE` في `G4.2.3` يجب تحديث الشرط ليشمل **الوحدات الـ8 الموصولة** (ويبقى `ADMIN` و`ANALYTICS` للعرض الإجمالي فقط). كما يستوجب ذلك تحديث اختبار #8 في `PhaseG422SearchAndNotificationsRobolectricTest.kt` قصداً ليواكب انتقال `PRESCRIPTIONS` إلى قائمة الوحدات الموصولة.
3. **جاهزية مصادر البيانات القائمة:** جميع المعرّفات المرجعية مطلوبة التوصيل موجودة مسبقاً في نماذج المحاكاة (`SimPrescription.linkedInvoiceId`, `SimOfficeDocument.sourceModuleId` و`sourceEntityId`, `SimAlert.referenceId`, `state.activeShiftId`)؛ لذا لا يلزم أي تعديل على `simulation/` أو `data/local/` أو `WorkspaceModule.kt`.

---

## 2. مراجعة البنية المشتركة (`WorkspaceNavRequest` و`ContextualOriginBar` ومصادر البيانات)

### أ. `WorkspaceNavTarget.kt` (`1–73`)
- يدعم `WorkspaceEntityType` بالفعل جميع الأنواع الـ`11` المطلوبة لـ `G4.2.3`:
  - `PRESCRIPTION("rx")`, `EXPENSE("exp")`, `SHIFT("shf")`, `OFFICE_NOTE("note")` (بالإضافة للأنواع الـ7 السابقة).
- `WorkspaceNavRequest` (`33–40`) يحمل: `requestId`, `module`, `entityId?`, `entityType?`, `tabHint?`, `sourceModule?`.
- `WorkspaceNavRequestSaver` (`46–72`) يحفظ ويستعيد جميع الحقول بما فيها `entityId = null` و`entityType = null` و`sourceModule` بشكل آمن عبر `ArrayList<String>`.

### ب. `ContextualOriginBar.kt` (`36–101`) ونمط التموضع القياسي
- النمط المعتمد في الوحدات الأربع الموصولة (مثال `PosWorkspaceScreen.kt:294–304`):
  - يُعرَض مباشرةً **أسفل `PharmaTabStrip` وأعلى شريط `feedbackMessage`**، بحاشية `Modifier.padding(horizontal = 16.dp, vertical = 4.dp)`.
  - `onReturn`: يصفّر `originModuleId = null` ويستدعي `onReturnToModule(originModule)`.
  - `onDismiss`: يصفّر `originModuleId = null` فقط.
  - يستخدم `testTag`: `contextual_origin_bar`, `ctx_return_button`, `ctx_return_dismiss`.

### ج. قواعد `WorkspaceShell.kt` المؤثرة في `G4.2.3`
- **`openEntityTarget` (`563–587`)** و**`resolveEntityNavigation` (`708–762`)**: مصدر الحقيقة الوحيد لتوجيه البحث والإشعارات مع التحقق من التوافق وإغلاق الـ `Snackbar` القديمة.
- **`onOpenShifts` (`497`)**: يستدعي حالياً `navigateTo(WorkspaceModule.STAFF_SHIFTS)` متجاهلاً `activeShift?.id` و`sourceModule = currentModule`.
- **توقيعات `when (activeModule)` (`326–468`)**: الوحدات الست (`ADMIN:326`, `PRESCRIPTIONS:447`, `FINANCE:452`, `STAFF_SHIFTS:456`, `DIGITAL_OFFICE:460`, `ANALYTICS:465`) لا تستلم بعد `navRequest`, `onConsumeNavRequest`, `onReturnToModule`, أو `openEntityTarget`.

### د. مصادر البيانات للوحدات الست
| الوحدة | مصدر السجلات في `SimulationState` / Selectors | المعرّفات المرجعية المتاحة للربط |
|---|---|---|
| `PRESCRIPTIONS` | `state.prescriptions`, `SimulationR4Selectors.prescriptionStats(state)` | `rx.id`, `rx.status`, `rx.linkedInvoiceId`, `rx.linkedInvoiceNumber` (`SimulationModels.kt:427–440`) |
| `FINANCE` | `state.demoExpenses`, `state.financialEntries`, `state.suppliers`, `SimulationSelectors`, `SimulationR4Selectors` | `exp.id`, `sup.id`, `entry.referenceId`, `entry.supplierId` (`SimulationModels.kt:453–463`) |
| `STAFF_SHIFTS` | `state.shifts`, `state.activeShiftId`, `state.staffMembers`, `SimulationR4Selectors.shiftReport` | `shift.id`, `shift.status`, `state.activeShiftId` |
| `DIGITAL_OFFICE` | `state.officeNotes`, `SimulationR5Selectors.buildOfficeDocuments(state)` | `doc.id = "doc_note_${note.id}"`, `doc.sourceModuleId`, `doc.sourceEntityId` (`SimulationR5Selectors.kt:38–52, 176–430`) |
| `ADMIN` | `SimulationSelectors.activeAlerts(state)`, `state.reviewedAlertIds`, `state.activeShiftId` | `alert.relatedSectionId`, `alert.referenceId` |
| `ANALYTICS` | `SimulationR5Selectors.buildAnalyticsBundle(state)` | جميع الروابط السريعة للموديولات المصدر (`OverviewTabBody`, `SalesTabBody`, `InventoryAndPurchasingTabBody`, `FinanceAndExpensesTabBody`, `ShiftsAndRxTabBody`) |

---

## 3. المصفوفة التفصيلية لمسارات التنقل السياقي للوحدات الست

### أ. مصفوفة الاستقبال والتصدير (`Inbound` / `Outbound`)

| الوحدة (`id`) | الحالة الحالية | مسار الاستقبال (`Inbound navRequest`) | السلوك المستهدف عند الوصول | `ContextualOriginBar` ومسح الخطأ | المسارات الصادرة (`Outbound`) | قيود / حماية |
|---|---|---|---|---|---|---|
| **`PRESCRIPTIONS`** (`sec_06`) | غير موصولة بـ `navRequest` | `PRESCRIPTION` (من البحث العام، الإشعارات `rx_`, المكتب الرقمي) | اختيار التبويب تلقائياً حسب `rx.status`: **`RxTab.QUEUE`** (`NEW`, `UNDER_REVIEW`, `APPROVED`) أو **`RxTab.HISTORY`** (`DISPENSED`, `REJECTED`) ← مسح `statusFilter`/`query` إن حجبا الصف ← تعيين `selectedRxId = rx.id`. عند غياب السجل: رسالة خطأ في `rx_feedback_banner` | نعم، أسفل `PharmaTabStrip` وأعلى `rx_feedback_banner` (`PrescriptionsWorkspaceScreen.kt:235–246`) + تصفير `feedbackMessage` عند نجاح `navRequest` إذا كان `feedbackIsError` | (1) `rx_send_to_pos_button` (`389–396`): الإبقاء على `LoadPrescriptionToCart` ثم `navigateWithOrigin(POS, PRESCRIPTIONS, "SELL")`. (2) `DISPENSED` (`479–484`): زر «فتح الفاتورة» عبر `rx.linkedInvoiceId` → `(POS, INVOICE, source=PRESCRIPTIONS)` | الانتباه إلى `onSelectTab` (`225–233`) الذي يصفّر `selectedRxId` إن تعارضت الحالة مع التبويب — يجب تبديل التبويب أولاً. اختبار محمي: `PhaseG41UiIntegrityRobolectricTest.kt:118` |
| **`FINANCE`** (`sec_07`) | غير موصولة بـ `navRequest` | `EXPENSE` *(مؤكّد حالياً في المصفوفة؛ انظر القرار 1 حول توسعة `SUPPLIER`/`INVOICE`/`PO`)* | التبديل إلى **`FinanceTab.EXPENSES`** ← إبراز/تحديد المصروف `exp.id` (حالياً جدول `EXPENSES` في `406–434` بلا `onRowClick` أو حالة اختيار). عند غياب السجل: رسالة خطأ في `fin_feedback_banner` | نعم، أسفل `PharmaTabStrip` وأعلى `fin_feedback_banner` (`159–174`) + تصفير `feedbackMessage` عند نجاح `navRequest` إذا كان `feedbackIsError` | في `FinanceTab.REPORTS` (`454–480`): زر «عرض في المشتريات» بجانب `fin_pay_sup_${sup.id}` → `(PURCHASING, sup.id, SUPPLIER, source=FINANCE)` دون المساس بزر «سداد» | اختبارات محمية: `PhaseG41UiIntegrityRobolectricTest.kt:180`, `PhaseG3F12SupplierPaymentRobolectricTest.kt:170` |
| **`STAFF_SHIFTS`** (`sec_08`) | غير موصولة بـ `navRequest` | `SHIFT` (من البحث العام، الإشعارات `shf_`/`shift_`, المكتب الرقمي، شريحة الوردية العلوية) | إذا كان `shift.id == state.activeShiftId` (`OPEN`): التبديل إلى **`ShiftTab.ACTIVE`**. إذا كانت `CLOSED` (أو وردية سابقة): التبديل إلى **`ShiftTab.HISTORY`** + تعيين `reportShiftId = shift.id` لإعادة استخدام `ShiftReportPreviewSheet` (`470–478`) دون إنشاء نافذة جديدة. عند الغياب: خطأ في `shift_feedback_banner` | نعم، أسفل `PharmaTabStrip` وأعلى `shift_feedback_banner` (`160–175`) + تصفير `feedbackMessage` عند نجاح `navRequest` إذا كان `feedbackIsError` | لا يلزم رابط صادر إضافي في `G4.2.3` | **ممنوع** نقل أو فصل `AdminReferenceData.permissionMatrix` (`399`) — مؤجل لـ `G4.3` (القرار 2). اختبار محمي: `PhaseG41UiIntegrityRobolectricTest.kt:217` |
| **`DIGITAL_OFFICE`** (`sec_09`) | غير موصولة بـ `navRequest` | `OFFICE_NOTE` (من البحث العام) | تحويل `entityId = note.id` إلى `doc_note_${note.id}` (`SimulationR5Selectors.kt:411`) ← التبديل إلى **`DigitalOfficeTab.DOCUMENTS`** ← مسح `typeFilter`/`statusFilter`/`query` إن حجبت المستند ← تعيين `selectedDocId = "doc_note_${note.id}"` (يطابق نقر صف `NOTES` في `380–383`). عند الغياب: خطأ في `office_feedback_banner` | نعم، أسفل `PharmaTabStrip` وأعلى `PharmaInlineBanner` (`163–187`) + **إضافة `testTag("office_feedback_banner")`** المفقود حالياً بالسطر `185` + تصفير الخطأ القديم | استبدال `onOpenSourceModule(sourceModuleId)` (`DigitalOfficeComponents.kt:65, 170` و`DigitalOfficeWorkspaceScreen.kt:330`) بفتح السجل المصدر `(sourceModuleId, sourceEntityId, mappedType, source=DIGITAL_OFFICE)` للأنواع الـ7 غير الذاتية | اختبار محمي: `PhaseG41UiIntegrityRobolectricTest.kt:263` |
| **`ADMIN`** (`sec_01`) | `onOpenModule` فقط (تُسقط `referenceId`) | لا يوجد (`isEntityTypeCompatibleWithModule(ADMIN, *) == false`) | تبقى لوحة تحكم وإدارة عامة ووجهة عودة آمنة لـ `ContextualOriginBar` | لا يوجد `feedbackMessage` ولا يتطلب شريط عودة وارد | توجيه أزرار فتح التنبيهات في **موقعين** عبر `openEntityTarget` الموحد بـ `alert.referenceId` و`sourceModule = ADMIN`: (1) `AdminWorkspaceScreen.kt:404, 414` (`ShiftAndAlertsTab`)، (2) `WorkspaceDashboardScreen.kt:414, 451` (`DASHBOARD`). أزرار `361, 365` تبقى `onOpenModule` | `AdminReferenceData` خارج نطاق `G4.2.3`. اختبار محمي: `PhaseG41UiIntegrityRobolectricTest.kt:320` |
| **`ANALYTICS`** (`sec_10`) | `onOpenModule` فقط (تُسقط `sourceModule`) | لا يوجد (`isEntityTypeCompatibleWithModule(ANALYTICS, *) == false`) | تبقى شاشة تقارير ومؤشرات إجمالية | لا يوجد `feedbackMessage` ولا يتطلب شريط عودة وارد | تمرير `sourceModule = ANALYTICS` عبر `navigateWithOrigin` في جميع أزرار الانتقال القائمة: `OverviewTabBody` (`409–427`)، `SalesTabBody` (`528`)، `InventoryAndPurchasingTabBody` (`653, 688`)، `FinanceAndExpensesTabBody` (`813`)، `ShiftsAndRxTabBody` (`893, 944`) | إبقاء جميع النصوص والأرقام المشتقة من `bundle` دون تغيير. اختبار محمي: `PhaseG41UiIntegrityRobolectricTest.kt:292` |

### ب. مصفوفة ربط `SimOfficeDocument` ← الوجهة والكيان (داخل `DIGITAL_OFFICE`)
مستخرجة من `SimulationR5Selectors.kt:176–430`:

| `SimDocumentType` | معرّف المستند | `sourceModuleId` | `sourceEntityId` | `WorkspaceEntityType` الهدف |
|---|---|---|---|---|
| `PURCHASE_ORDER` | `doc_po_${po.id}` | `sec_05` (`PURCHASING`) | `po.id` | `PURCHASE_ORDER` |
| `GOODS_RECEIPT` | `doc_grn_${grn.id}` | `sec_05` (`PURCHASING`) | `grn.id` | `GOODS_RECEIPT` |
| `SALE_INVOICE` | `doc_inv_${inv.id}` | `sec_04` (`POS`) | `inv.id` | `INVOICE` |
| `SALE_RETURN` | `doc_ret_${ret.id}` | `sec_04` (`POS`) | `ret.id` | `SALE_RETURN` |
| `SHIFT_REPORT` | `doc_sh_${shift.id}` | `sec_08` (`STAFF_SHIFTS`) | `shift.id` | `SHIFT` |
| `PRESCRIPTION` | `doc_rx_${rx.id}` | `sec_06` (`PRESCRIPTIONS`) | `rx.id` | `PRESCRIPTION` |
| `DEMO_EXPENSE` | `doc_exp_${exp.id}` | `sec_07` (`FINANCE`) | `exp.id` | `EXPENSE` |
| `OFFICE_NOTE` | `doc_note_${memo.id}` | `sec_09` (`DIGITAL_OFFICE`) | `memo.id` | *(الزر مخفي أصلاً في `DigitalOfficeComponents.kt:168`)* |

### ج. مسارات التنقل العابرة الإضافية ضمن القشرة
- **`WorkspaceShell.kt:497` (`onOpenShifts` من `ws_topbar_shift_chip`):**
  - عند وجود وردية مفتوحة: إرسال `(STAFF_SHIFTS, activeShift.id, SHIFT, sourceModule = currentModule)` (إذا لم تكن الشاشة الحالية `STAFF_SHIFTS`).
  - عند غياب وردية مفتوحة: `navigateWithOrigin(STAFF_SHIFTS, currentModule)`.
- **`PosWorkspaceScreen.kt:139–181` عند الوصول من `PRESCRIPTIONS` (`entityId == null`, `entityType == null`, `sourceModule == PRESCRIPTIONS`):**
  - `originModuleId = navRequest.sourceModule?.id` يُعيَّن قبل `when (navRequest.entityType)`، والفرع `else -> Unit` يستهلك الطلب بهدوء دون خطأ! مع خيار `tabHint == "SELL"` يضمن فتح تبويب `PosTab.SELL` بعد `LoadPrescriptionToCart`.

---

## 4. الملفات التي ستحتاج إلى تعديل لاحقاً (لم يُعدَّل أي منها الآن)

### ملفات الإنتاج (9 ملفات)
1. `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt`
   - إضافة `navigateWithOrigin(target, sourceModule, tabHint)` للانتقال مع حفظ `sourceModule` بلا `entityId` وهمي.
   - تحديث `isWiredModule` في `resolveEntityNavigation` ليشمل الوحدات الـ8 الموصولة.
   - ربط معاملات `navRequest`, `onConsumeNavRequest`, `onReturnToModule` والروابط الجديدة في `ADMIN`, `PRESCRIPTIONS`, `FINANCE`, `STAFF_SHIFTS`, `DIGITAL_OFFICE`, `ANALYTICS` و`onOpenShifts`.
2. `app/src/main/java/com/example/ui/modules/prescriptions/PrescriptionsWorkspaceScreen.kt`
3. `app/src/main/java/com/example/ui/modules/finance/FinanceWorkspaceScreen.kt`
4. `app/src/main/java/com/example/ui/modules/staffshifts/StaffShiftsWorkspaceScreen.kt`
5. `app/src/main/java/com/example/ui/modules/digitaloffice/DigitalOfficeWorkspaceScreen.kt`
6. `app/src/main/java/com/example/ui/modules/digitaloffice/DigitalOfficeComponents.kt`
7. `app/src/main/java/com/example/ui/modules/admin/AdminWorkspaceScreen.kt`
8. `app/src/main/java/com/example/ui/dashboard/WorkspaceDashboardScreen.kt`
9. `app/src/main/java/com/example/ui/modules/analytics/AnalyticsWorkspaceScreen.kt`

*(إضافة اختيارية محدودة حسب القرار 1 أدناه: تعديل `isEntityTypeCompatibleWithModule` في `WorkspaceShell.kt` فقط إن أراد المالك قبول `SUPPLIER`/`INVOICE`/`PO` داخل `FINANCE`.)*

### ملفات الاختبارات
1. `app/src/test/java/com/example/ui/PhaseG422SearchAndNotificationsRobolectricTest.kt` — تحديث اختبار #8 فقط ليتوافق مع انتقال `PRESCRIPTIONS` إلى `isWiredModule`.
2. `app/src/test/java/com/example/ui/PhaseG423ContextualWiringRobolectricTest.kt` *(ملف جديد)* — تغطية مركّزة للمسارات الستة والعودة السياقية والحالات الحدية (`QUEUE`/`HISTORY`, `linkedInvoiceId`, `OFFICE_NOTE` → `doc_note_`, `ADMIN` alerts → السجل المستهدف، `ANALYTICS` origin، `TopBar` shift chip، والسجلات المفقودة).

### ملفات محمية تبقى خارج نطاق التعديل تماماً
- `app/src/main/java/com/example/ui/navigation/WorkspaceModule.kt`
- جميع ملفات `app/src/main/java/com/example/simulation/**/*.kt`
- جميع ملفات `app/src/main/java/com/example/data/local/**/*.kt`
- `build.gradle.kts`, `app/build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `AndroidManifest.xml`
- فصل `AdminReferenceData` (مؤجل إلى `G4.3`).

---

## 5. قرارات مطلوبة من المالك قبل بدء التنفيذ البرمجي

1. **نطاق `FINANCE` الوارد:** الاكتفاء بـ `EXPENSE` فقط في `G4.2.3` (الموصى به لعدم توسيع مصفوفة التوافق دون ضرورة)، أم توسعة `FINANCE` لقبول `SUPPLIER` (`REPORTS`) و`INVOICE`/`PURCHASE_ORDER` (`LEDGER`)؟
2. **طريقة عرض `EXPENSE` عند فتحه سياقياً في `FINANCE`:** إبراز/تمييز الصف مع شريط تفاصيل مختصر فوق جدول `EXPENSES`، أم فتح نافذة معاينة مستقلة؟
3. **روابط صفوف الجداول في `ANALYTICS`:** الاكتفاء بتمرير `sourceModule = ANALYTICS` في جميع أزرار الانتقال القائمة (الموصى به)، أم إضافة `onRowClick` على صفوف `lowStockItems` / `supplierPerformance` / `shiftRows` / `topMedicines`؟
4. **تقسيم التنفيذ:** تنفيذ `G4.2.3` كدفعة واحدة محكمة، أم على دفعتين (`A`: `PRESCRIPTIONS` + `DIGITAL_OFFICE` + `ADMIN`، و`B`: `FINANCE` + `STAFF_SHIFTS` + `ANALYTICS`)؟

---

## 6. الالتزام بالقيود وحالة Git

- **الملف المضاف:** `docs/promotional/experience/g4/G4_2_3_IMPLEMENTATION_MAPPING.md` (هذا التقرير فقط).
- **الملفات البرمجية/الاختبارية/الإعدادية المعدّلة أو المحذوفة:** لا يوجد (`0`).
- **البناء والاختبارات:** لم تُشغَّل (`READ-ONLY`).
- **Git:** لا يوجد مستودع `.git` مهيّأ (`HAS_GIT=False`)، ولم يُنشأ أي commit أو يُنفَّذ أي push.
- **حالة التوقف:** متوقف تماماً بانتظار مراجعة المالك واعتماد القرارات قبل بدء أي تعديل برمجي في `G4.2.3`.
