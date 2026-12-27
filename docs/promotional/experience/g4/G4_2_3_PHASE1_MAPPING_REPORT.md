# G4.2.3 — Phase 1: Read-only Implementation Mapping Report

**المشروع:** Pharmaceutical Ecosystem — Android Promotional Prototype (`Pharmacies-app`)  
**التاريخ:** 2026-12-26  
**النوع:** فحص فعلي للشيفرة وخريطة تنفيذ للقراءة فقط (`READ-ONLY`)  
**الوحدات المفحوصة:** `ADMIN`, `PRESCRIPTIONS`, `FINANCE`, `STAFF_SHIFTS`, `DIGITAL_OFFICE`, `ANALYTICS`  
**الحالة:** مكتمل — **صفر تعديلات على الكود أو الاختبارات أو Gradle أو Manifest — لم يبدأ التنفيذ.**

---

## 1. الملفات الفعلية التي تم فحصها (مع نطاق الأسطر)

### البنية المشتركة والتنقل ومحرك البيانات
- `app/src/main/java/com/example/ui/navigation/WorkspaceNavTarget.kt` (`1–73`)
- `app/src/main/java/com/example/ui/components/ContextualOriginBar.kt` (`1–102`)
- `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt` (`1–1333`)
- `app/src/main/java/com/example/ui/shell/WorkspaceOverlays.kt` (`90–265`, `355–445`)
- `app/src/main/java/com/example/simulation/engine/SimulationStore.kt` (`1–57`)
- `app/src/main/java/com/example/simulation/engine/SimulationSelectors.kt` (`310–360`)
- `app/src/main/java/com/example/simulation/engine/SimulationReducer.kt` (`425–455`)
- `app/src/main/java/com/example/simulation/engine/SimulationTradeHandlers.kt` (`575–605`)
- `app/src/main/java/com/example/simulation/engine/SimulationR5Selectors.kt` (`170–440`)

### الوحدات الست المستهدفة + الملفات المرافقة
- **ADMIN:** `app/src/main/java/com/example/ui/modules/admin/AdminWorkspaceScreen.kt` (`1–479`) + `app/src/main/java/com/example/ui/dashboard/WorkspaceDashboardScreen.kt` (`385–470`)
- **PRESCRIPTIONS:** `app/src/main/java/com/example/ui/modules/prescriptions/PrescriptionsWorkspaceScreen.kt` (`1–583`)
- **FINANCE:** `app/src/main/java/com/example/ui/modules/finance/FinanceWorkspaceScreen.kt` (`1–584`) + `app/src/main/java/com/example/ui/modules/finance/FinanceSheetsAndSections.kt` (`350–419`)
- **STAFF_SHIFTS:** `app/src/main/java/com/example/ui/modules/staffshifts/StaffShiftsWorkspaceScreen.kt` (`1–490`) + `app/src/main/java/com/example/ui/modules/staffshifts/StaffShiftsDialogs.kt` (`195–259`)
- **DIGITAL_OFFICE:** `app/src/main/java/com/example/ui/modules/digitaloffice/DigitalOfficeWorkspaceScreen.kt` (`1–424`) + `app/src/main/java/com/example/ui/modules/digitaloffice/DigitalOfficeComponents.kt` (`1–282`)
- **ANALYTICS:** `app/src/main/java/com/example/ui/modules/analytics/AnalyticsWorkspaceScreen.kt` (`1–966`)
- **مرجع التموضع القياسي:** `app/src/main/java/com/example/ui/modules/pos/PosWorkspaceScreen.kt` (`280–320`)
- **اختبار مرجعي متأثر:** `app/src/test/java/com/example/ui/PhaseG422SearchAndNotificationsRobolectricTest.kt` (`180–260`, `435–480`)

---

## 2. مراجعة البنية المشتركة ومصادر البيانات الفعلية

### 2.1 `WorkspaceEntityType` و`WorkspaceNavRequest` (`WorkspaceNavTarget.kt:9–72`)
- `WorkspaceEntityType` (`9–26`): يضم الأنواع الـ`11` كاملةً، بما فيها للوحدات الست:
  - `PRESCRIPTION("rx")` (سطر `17`)
  - `EXPENSE("exp")` (سطر `18`)
  - `SHIFT("shf")` (سطر `19`)
  - `OFFICE_NOTE("note")` (سطر `20`)
  - ويوفّر `fromWireKey(key)` (سطر `23–24`).
- `WorkspaceNavRequest` (`33–40`): يحمل الحقول الستة (`requestId`, `module`, `entityId?`, `entityType?`, `tabHint?`, `sourceModule?`).
- `WorkspaceNavRequestSaver` (`46–72`): يحفظ ويستعيد الحقول الستة كاملةً ضمن `ArrayList<String>` عبر تهيئة/تدوير الشاشة.

### 2.2 `ContextualOriginBar` (`ContextualOriginBar.kt:36–101`)
- المعاملات: `sourceModule: WorkspaceModule`, `onReturn: () -> Unit`, `onDismiss: () -> Unit`, `modifier: Modifier`.
- الوسوم (`testTag`): `contextual_origin_bar` (سطر `47`)، `ctx_return_button` (سطر `72`)، `ctx_return_dismiss` (سطر `90`).
- النص المعروض: `"تم الانتقال من: ${sourceModule.shortTitleAr}"` (سطر `60`).
- التموضع القياسي المرجعي (`PosWorkspaceScreen.kt:281–319`): مباشرةً أسفل `PharmaTabStrip` وأعلى `PharmaInlineBanner` (`feedbackMessage`) مع `Modifier.padding(horizontal = 16.dp, vertical = 4.dp)`.

### 2.3 `resolveEntityNavigation` و`isEntityTypeCompatibleWithModule` (`WorkspaceShell.kt:651–779`)
- `inferAlertEntityType` (`651–663`): يتعرّف على `bat_`, `po_`, `grn_`, `ret_`, `med_`, `inv_`, `sup_`, `rx_`, `shf_`, `shift_`.
- `entityExistsInState` (`665–684`): يفحص **كل نوع ضد قائمته الصحيحة في `SimulationState`**:
  - `PRESCRIPTION -> state.prescriptions` (`679`)
  - `EXPENSE -> state.demoExpenses` (`680`)
  - `SHIFT -> state.shifts` (`681`)
  - `OFFICE_NOTE -> state.officeNotes` (`682`)
- `isEntityTypeCompatibleWithModule` (`686–705`):
  - `PRESCRIPTIONS -> PRESCRIPTION` (`699`)
  - `FINANCE -> EXPENSE` (`700`)
  - `STAFF_SHIFTS -> SHIFT` (`701`)
  - `DIGITAL_OFFICE -> OFFICE_NOTE` (`702`)
  - `ADMIN`, `ANALYTICS -> false` (`703–704`)
- `resolveEntityNavigation` (`725–779`):
  - **فجوة حرجة (`734–737`):** `isWiredModule` يضم 4 وحدات فقط (`MEDICINES`, `INVENTORY`, `POS`, `PURCHASING`). لذا فإن **أي سجل مفقود** في `PRESCRIPTIONS`, `FINANCE`, `STAFF_SHIFTS`, `DIGITAL_OFFICE` يُرجع حالياً `OpenModuleWithMessage` (سطر `764–767`) في `Snackbar` ولا يصل كطلب `navRequest` داخل الوحدة.
  - **فجوة حرجة (`214–231`):** `navigateWithEntity` يشترط `!entityId.isNullOrBlank()` (سطر `216`) لإنشاء `pendingNavRequest`؛ وبذلك لا يمكن حمل `sourceModule` وحده في التنقل من `PRESCRIPTIONS → POS` أو من `ANALYTICS → أي وحدة` دون إضافة `navigateWithOrigin(target, sourceModule, tabHint)`.
  - **ملاحظة تمرير الطلب (`324`, `447–468`):** `activeRequest` يُحسب في `WorkspaceShell.kt:324` لكنه **لا يُمرَّر حالياً** لأي من الشاشات الست (`447–468`).
  - **ملاحظة شريحة الوردية العلوية (`497`, `853–885`):** `ws_topbar_shift_chip` تستدعي `onOpenShifts = { navigateTo(WorkspaceModule.STAFF_SHIFTS) }` وتُسقط `activeShift.id` و`sourceModule = currentModule`.
  - **حماية العودة (`233–245`, `254–264`):** `returnToSource` يصفر `pendingNavRequest` ويقتطع `moduleBackStack` حتى آخر ظهور للمصدر دون حلقات؛ و`BackHandler` يغلق الدرج ثم يفرّغ المكدس ثم يعود إلى `ADMIN`.

### 2.4 `SimulationStore` ومصادر البيانات والتنبيهات والبحث
- `SimulationStore.kt:24–56`: مصدر الحقيقة الوحيد بالذاكرة عبر `StateFlow<SimulationState>` (سطر `29`) و`SharedFlow<SimulationEvent>(extraBufferCapacity = 32)` (سطر `31`). **لا يكتب في Room أو DataStore ولا يتصل بأي شبكة.**
- منتجو `SimAlert` الفعليون في الشيفرة:
  1. `SimulationSelectors.kt:317` — `alt_near_expiry` → `sec_03` (`INVENTORY`), `referenceId = nearExpiry.first().id` (`bat_`)
  2. `SimulationSelectors.kt:330` — `alt_quarantined` → `sec_03` (`INVENTORY`), `referenceId = quarantined.first().id` (`bat_`)
  3. `SimulationSelectors.kt:345` — `alt_open_po` → `sec_05` (`PURCHASING`), `referenceId = openPos.first().id` (`po_`)
  4. `SimulationReducer.kt:434` — `alt_q_$seq` → `sec_03` (`INVENTORY`), `referenceId = batch.id`
  5. `SimulationTradeHandlers.kt:583` — `alt_shift_${shift.id}` → `sec_08` (`STAFF_SHIFTS`), `referenceId = shift.id`
- `GlobalSearchSheet` (`WorkspaceOverlays.kt:92–253`): **مكتمل بالفعل كـمُرسِل upstream!** يبني نتائج لـ:
  - `PRESCRIPTION` (`197–209`)
  - `EXPENSE` (`210–222`)
  - `SHIFT` (`223–235`)
  - `OFFICE_NOTE` (`236–248`)
- `NotificationsPanelSheet` (`WorkspaceOverlays.kt:355–445`): يمرر `(target, refId)` إلى `onOpenAlertTarget` في `WorkspaceShell.kt:613–615` ثم `openEntityTarget` (`564–588`).

---

## 3. المصفوفة التفصيلية لكل وحدة (البنود السبعة المطلوبة)

### 3.1 `ADMIN` (`sec_01`) — `AdminWorkspaceScreen.kt` + `WorkspaceDashboardScreen.kt`

| البعد | الحالة الفعلية في الشيفرة (مع الأسطر) |
|---|---|
| **أنواع السجلات المدعومة** | لا تستقبل كيانات (`isEntityTypeCompatibleWithModule == false` في `WorkspaceShell.kt:703`). تقرأ `SimulationSelectors.activeAlerts(state)` (`AdminWorkspaceScreen.kt:318`) و`state.shifts` (`314`). بيانات `AdminReferenceData` ثابتة للعرض (`148, 193, 247, 275`). |
| **التبويب المستهدف** | `DASHBOARD` (`admin_tab_dashboard`، يضمّن `WorkspaceDashboardScreen` في `127–132`)، `PROFILE_BRANCHES` (`admin_tab_profile`)، `ROLES` (`admin_tab_roles`)، `SHIFT_ALERTS` (`admin_tab_shift_alerts`). |
| **آلية تحديد السجل** | لا توجد آلية تحديد سجل مفرد؛ الواجهة إدارية تجميعية. |
| **لوحة التفاصيل المتاحة** | لا توجد لوحة تفاصيل سجل مفرد ولا `feedbackMessage` داخل `AdminWorkspaceScreen`. |
| **مصدر التنقل** | الوارد: القائمة الجانبية/السفلية أو `BackHandler` الافتراضي (`WorkspaceShell.kt:262`). **الصادر (فجوة):** أزرار فتح التنبيهات في `AdminWorkspaceScreen.kt:404, 414` و`WorkspaceDashboardScreen.kt:414, 451` تستدعي `onOpenModule(WorkspaceModule.fromId(alert.relatedSectionId))` فتُسقط `alert.referenceId` و`sourceModule = ADMIN`. |
| **آلية العودة إلى المصدر** | لا تحتاج `ContextualOriginBar` كونها الشاشة الجذر. يجب في Phase 2 ربط أزرار التنبيهات بـ `openEntityTarget` حتى يصل `sourceModule = ADMIN` للوحدة الهدف. |
| **معالجة السجلات المفقودة** | إذا استُدعي `resolveEntityNavigation` بهدف `ADMIN` مع أي كيان، يُرجع `OpenModuleWithMessage` بعدم توافق نوع السجل (`WorkspaceShell.kt:740–745`). |

---

### 3.2 `PRESCRIPTIONS` (`sec_06`) — `PrescriptionsWorkspaceScreen.kt`

| البعد | الحالة الفعلية في الشيفرة (مع الأسطر) |
|---|---|
| **أنواع السجلات المدعومة** | `WorkspaceEntityType.PRESCRIPTION` ← `state.prescriptions` (`WorkspaceShell.kt:679, 699`). |
| **التبويب المستهدف** | `QUEUE` (`rx_tab_queue`) للحالات `NEW`/`UNDER_REVIEW`/`APPROVED` (`119–125, 144`)، و`HISTORY` (`rx_tab_history`) للحالات `DISPENSED`/`REJECTED` (`126–131, 145`). تبويب ثالث `SERVICES` (`rx_tab_services`). |
| **آلية تحديد السجل** | المتغير `selectedRxId` (`103`). **تنبيه مهم:** `onSelectTab` (`217–234`) يصفّر `selectedRxId` إن لم توافق حالة الوصفة التبويب الجديد؛ لذا يجب ضبط `selectedTabName` وفق حالة الوصفة عند استقبال `navRequest`. حالياً **لا يوجد معامل `navRequest`** (`88–93`). |
| **لوحة التفاصيل المتاحة** | `PrescriptionDetailPanel` داخل `MasterDetailPane` بوسم `rx_detail_panel` (`310–399, 445–574`). شريط الأخطاء/النتائج: `rx_feedback_banner` (`237–246`). |
| **مصدر التنقل** | الوارد المهيّأ: `GlobalSearchSheet` (`WorkspaceOverlays.kt:197–209`) و`inferAlertEntityType("rx_")` (`WorkspaceShell.kt:660`) ومستندات `DIGITAL_OFFICE` (`SimulationR5Selectors.kt:362–363`). **الصادر (فجوتان):** (1) `rx_send_to_pos_button` (`389–396`) ينفّذ `LoadPrescriptionToCart` ثم `onOpenPosWithCart()` → `navigateTo(POS)` (`WorkspaceShell.kt:450`) دون `sourceModule`. (2) `rx.linkedInvoiceNumber` (`479–484`) يظهر نصياً فقط دون زر يفتح `rx.linkedInvoiceId` في `POS`. |
| **آلية العودة إلى المصدر** | غير موجودة حالياً (لا `originModule` ولا `ContextualOriginBar` ولا `onReturnToModule`). في Phase 2: وضع `ContextualOriginBar` أسفل `PharmaTabStrip` (`235`) وأعلى `rx_feedback_banner` (`237`). |
| **معالجة السجلات المفقودة** | حالياً لأن `PRESCRIPTIONS` ليست في `isWiredModule` (`WorkspaceShell.kt:734–737`)، يُرجع `resolveEntityNavigation` رسالة `Snackbar` موحدة (`764–767`). بعد ضمها في Phase 2 يجب أن تعرض `rx_feedback_banner` بالرسالة وتمسح الخطأ القديم عند نجاح طلب صالح لاحق. |

---

### 3.3 `FINANCE` (`sec_07`) — `FinanceWorkspaceScreen.kt` + `FinanceSheetsAndSections.kt`

| البعد | الحالة الفعلية في الشيفرة (مع الأسطر) |
|---|---|
| **أنواع السجلات المدعومة** | `WorkspaceEntityType.EXPENSE` ← `state.demoExpenses` (`WorkspaceShell.kt:680, 700`). *(قيود `state.financialEntries` معروضة في `LEDGER` لكنها ليست ضمن `WorkspaceEntityType` حالياً).* |
| **التبويب المستهدف** | `EXPENSES` (`fin_tab_expenses`، أسطر `390–435`) للمصروفات التجريبية. التبويبات الأخرى: `OVERVIEW` (`fin_tab_overview`), `LEDGER` (`fin_tab_ledger`), `REPORTS` (`fin_tab_reports`). |
| **آلية تحديد السجل** | جدول `EXPENSES` (`407–433`) **لا يحتوي حالياً على `onRowClick` أو حالة `selectedExpenseId`** (بعكس `LEDGER` التي تحوي `previewEntryId` في `106, 346`). ولا يوجد معامل `navRequest` (`88–92`). |
| **لوحة التفاصيل المتاحة** | في `LEDGER` فقط: `FinancialEntryPreviewSheet` (`FinanceSheetsAndSections.kt:364–418`) بوسم `fin_entry_preview_sheet` (`381`). في `EXPENSES`: **لا توجد لوحة أو نافذة تفاصيل بعد** (يحتاج إبراز صف + شريط/نافذة معاينة في Phase 2). شريط التنبيهات: `fin_feedback_banner` (`165–174`). |
| **مصدر التنقل** | الوارد المهيّأ: `GlobalSearchSheet` (`WorkspaceOverlays.kt:210–222`) ومستندات `DIGITAL_OFFICE` (`SimulationR5Selectors.kt:391–392`). **الصادر:** صفوف الموردين في `REPORTS` (`454–480`) تحتوي زر `fin_pay_sup_${sup.id}` فقط دون زر اختياري «عرض في المشتريات» → `(PURCHASING, sup.id, SUPPLIER, source=FINANCE)`. |
| **آلية العودة إلى المصدر** | غير موجودة حالياً. في Phase 2: إضافة `ContextualOriginBar` أسفل `PharmaTabStrip` (`163`) وأعلى `fin_feedback_banner` (`165`). |
| **معالجة السجلات المفقودة** | حالياً لأن `FINANCE` خارج `isWiredModule` (`WorkspaceShell.kt:734–737`)، يُرجع `resolveEntityNavigation` رسالة `Snackbar` موحدة (`764–767`). بعد ضمها في Phase 2 تُعرض رسالة السجل المفقود عبر `fin_feedback_banner`. |

---

### 3.4 `STAFF_SHIFTS` (`sec_08`) — `StaffShiftsWorkspaceScreen.kt` + `StaffShiftsDialogs.kt`

| البعد | الحالة الفعلية في الشيفرة (مع الأسطر) |
|---|---|
| **أنواع السجلات المدعومة** | `WorkspaceEntityType.SHIFT` ← `state.shifts` + `state.activeShiftId` (`WorkspaceShell.kt:681, 701`). |
| **التبويب المستهدف** | `ACTIVE` (`shift_tab_active`) إذا كانت الوردية مفتوحة (`OPEN` / `id == state.activeShiftId`)، أو `HISTORY` (`shift_tab_history`) إذا كانت مغلقة (`CLOSED`). التبويب الثالث: `STAFF` (`shift_tab_staff`). |
| **آلية تحديد السجل** | الوردية النشطة عبر `state.activeShiftId` (`117–119`)؛ سجل الورديات يفتح عبر `reportShiftId` (`99, 292`). **لا يوجد معامل `navRequest`** (`85–89`). |
| **لوحة التفاصيل المتاحة** | `ACTIVE`: بطاقة تفاصيل الوردية النشطة (`244–267`). `HISTORY`: `ShiftReportPreviewSheet` (`StaffShiftsDialogs.kt:203–258`) بوسم `shift_report_preview_sheet` (`219`). `STAFF`: `MasterDetailPane` بـ `selectedStaffId` (`340–391`). شريط التنبيهات: `shift_feedback_banner` (`166–175`). |
| **مصدر التنقل** | الوارد المهيّأ: `GlobalSearchSheet` (`WorkspaceOverlays.kt:223–235`)، وتنبيهات فرق الجرد (`SimulationTradeHandlers.kt:583–590` + `inferAlertEntityType("shf_"/"shift_")` في `WorkspaceShell.kt:661`)، ومستندات `DIGITAL_OFFICE` (`SimulationR5Selectors.kt:323–324`). **فجوة إضافية:** `ws_topbar_shift_chip` (`WorkspaceShell.kt:497, 853–885`) تنادي `navigateTo(STAFF_SHIFTS)` دون `activeShift.id` أو `sourceModule`. |
| **آلية العودة إلى المصدر** | غير موجودة حالياً. في Phase 2: إضافة `ContextualOriginBar` أسفل `PharmaTabStrip` (`164`) وأعلى `shift_feedback_banner` (`166`). *(ملاحظة نطاق: `AdminReferenceData.permissionMatrix` بالسطر `399` يبقى مؤجلاً إلى `G4.3`).* |
| **معالجة السجلات المفقودة** | حالياً لأن `STAFF_SHIFTS` خارج `isWiredModule` (`WorkspaceShell.kt:734–737`)، يُرجع `resolveEntityNavigation` رسالة `Snackbar` موحدة (`764–767`). بعد ضمها في Phase 2 تُعرض رسالة الخطأ عبر `shift_feedback_banner` مع مسح الأخطاء القديمة عند نجاح طلب جديد. |

---

### 3.5 `DIGITAL_OFFICE` (`sec_09`) — `DigitalOfficeWorkspaceScreen.kt` + `DigitalOfficeComponents.kt`

| البعد | الحالة الفعلية في الشيفرة (مع الأسطر) |
|---|---|
| **أنواع السجلات المدعومة** | `WorkspaceEntityType.OFFICE_NOTE` ← `state.officeNotes` (`WorkspaceShell.kt:682, 702`). وتُعرض كل مذكرة داخل `DOCUMENTS` بمعرّف مُسقَط **`"doc_note_${memo.id}"`** (`SimulationR5Selectors.kt:411`). |
| **التبويب المستهدف** | `DOCUMENTS` (`office_tab_docs`) هو التبويب الذي يحمل `MasterDetailPane` لمعاينة المستند/المذكرة (كما يفعل `NOTES` عند النقر في `380–383`). التبويبان الآخران: `ACTIVITY` (`office_tab_activity`) و`NOTES` (`office_tab_notes`). |
| **آلية تحديد السجل** | المتغير `selectedDocId` (`101`). لفتح مذكرة `note.id` يجب تعيين `selectedTabName = DOCUMENTS.name` و`selectedDocId = "doc_note_${note.id}"` (وهذا يتوافق مع `onRowClick` في `380–383`). **لا يوجد معامل `navRequest`** (`82–87`). |
| **لوحة التفاصيل المتاحة** | `OfficeDocumentDetailPanel` (`DigitalOfficeComponents.kt:61–186`) بوسم `office_document_detail_panel` (`75`). **فجوة `testTag`:** `PharmaInlineBanner` (`DigitalOfficeWorkspaceScreen.kt:180–187`) **يفتقد `testTag("office_feedback_banner")`**. |
| **مصدر التنقل** | الوارد المهيّأ: `GlobalSearchSheet` (`WorkspaceOverlays.kt:236–248`). **الصادر (فجوة):** زر «فتح القسم المصدر» في `OfficeDocumentDetailPanel` (`DigitalOfficeComponents.kt:168–176`) يمرّر `document.sourceModuleId` فقط إلى `onOpenSourceModule` (`DigitalOfficeWorkspaceScreen.kt:330`) ويُسقط `document.sourceEntityId` للأنواع الـ`7` المرتبطة بسجلات (الجدول `3.7` أدناه). |
| **آلية العودة إلى المصدر** | غير موجودة حالياً. في Phase 2: إضافة `ContextualOriginBar` أسفل `PharmaTabStrip` (`178`) وأعلى `office_feedback_banner` (`180`). |
| **معالجة السجلات المفقودة** | حالياً لأن `DIGITAL_OFFICE` خارج `isWiredModule` (`WorkspaceShell.kt:734–737`)، يُرجع `resolveEntityNavigation` رسالة `Snackbar` موحدة (`764–767`). بعد ضمها في Phase 2 تُعرض رسالة السجل المفقود عبر `office_feedback_banner`. |

---

### 3.6 `ANALYTICS` (`sec_10`) — `AnalyticsWorkspaceScreen.kt`

| البعد | الحالة الفعلية في الشيفرة (مع الأسطر) |
|---|---|
| **أنواع السجلات المدعومة** | لا تستقبل كيانات (`isEntityTypeCompatibleWithModule == false` في `WorkspaceShell.kt:704`). تقرأ `SimulationR5Selectors.buildAnalyticsBundle(state)` (`106`). |
| **التبويب المستهدف** | `OVERVIEW` (`ana_tab_overview`)، `SALES` (`ana_tab_sales`)، `INVENTORY` (`ana_tab_inventory`)، `FINANCE` (`ana_tab_finance`)، `SHIFTS_RX` (`ana_tab_shifts_rx`). |
| **آلية تحديد السجل** | لا توجد آلية تحديد سجل مفرد؛ شاشة مؤشرات وتقارير إجمالية. |
| **لوحة التفاصيل المتاحة** | `MetricDetailDialog` (`219–224`) و`PeriodReportPreviewDialog` (`226–236`). |
| **مصدر التنقل** | الوارد: القائمة الجانبية/السفلية. **الصادر (فجوة):** جميع أزرار فتح الأقسام تنادي `onOpenModule(mod)` وتُسقط `sourceModule = ANALYTICS`: `OverviewTabBody` (`418`), `SalesTabBody` (`528`), `InventoryAndPurchasingTabBody` (`653, 688`), `FinanceAndExpensesTabBody` (`813`), `ShiftsAndRxTabBody` (`893, 944`). |
| **آلية العودة إلى المصدر** | لا تستقبل `ContextualOriginBar`؛ في Phase 2 يجب أن ترسل أزرارها عبر `navigateWithOrigin(target, ANALYTICS, tabHint)` ليظهر شريط العودة إلى `ANALYTICS` في الوجهة. |
| **معالجة السجلات المفقودة** | إذا استُدعي `resolveEntityNavigation` بهدف `ANALYTICS` مع أي كيان، يُرجع `OpenModuleWithMessage` بعدم توافق نوع السجل (`WorkspaceShell.kt:740–745`). |

---

### 3.7 خريطة ربط `SimOfficeDocument` الصادرة الكاملة (`SimulationR5Selectors.kt:176–430`)

| `SimDocumentType` | معرّف المستند | `sourceModuleId` | `sourceEntityId` | `WorkspaceEntityType` المستهدف |
|---|---|---|---|---|
| `PURCHASE_ORDER` (`186`) | `doc_po_${po.id}` | `sec_05` (`PURCHASING`) | `po.id` | `PURCHASE_ORDER` |
| `GOODS_RECEIPT` (`221`) | `doc_grn_${grn.id}` | `sec_05` (`PURCHASING`) | `grn.id` | `GOODS_RECEIPT` |
| `SALE_INVOICE` (`255`) | `doc_inv_${inv.id}` | `sec_04` (`POS`) | `inv.id` | `INVOICE` |
| `SALE_RETURN` (`284`) | `doc_ret_${ret.id}` | `sec_04` (`POS`) | `ret.id` | `SALE_RETURN` |
| `SHIFT_REPORT` (`313`) | `doc_sh_${shift.id}` | `sec_08` (`STAFF_SHIFTS`) | `shift.id` | `SHIFT` |
| `PRESCRIPTION` (`352`) | `doc_rx_${rx.id}` | `sec_06` (`PRESCRIPTIONS`) | `rx.id` | `PRESCRIPTION` |
| `DEMO_EXPENSE` (`381`) | `doc_exp_${exp.id}` | `sec_07` (`FINANCE`) | `exp.id` | `EXPENSE` |
| `OFFICE_NOTE` (`410`) | `doc_note_${memo.id}` | `sec_09` (`DIGITAL_OFFICE`) | `memo.id` | *(الزر مخفي في `DigitalOfficeComponents.kt:168`)* |

---

## 4. مصفوفة الفجوات والملفات المطلوب تعديلها في المراحل اللاحقة

| # | الفجوة المرصودة | الملف والأسطر | التعديل المقترح في Phase 2 |
|---|---|---|---|
| **G1** | `navigateWithEntity` يشترط `!entityId.isNullOrBlank()` | `WorkspaceShell.kt:214–231` | إضافة `navigateWithOrigin(target, sourceModule, tabHint)` لحمل `sourceModule` دون كيان وهمي |
| **G2** | `isWiredModule` يضم 4 وحدات فقط بدل 8 | `WorkspaceShell.kt:734–737` | ضم `PRESCRIPTIONS`, `FINANCE`, `STAFF_SHIFTS`, `DIGITAL_OFFICE` + تحديث **موضعي الاختبار** في `PhaseG422SearchAndNotificationsRobolectricTest.kt:440–448` و`452–478` |
| **G3** | `onOpenShifts` (`ws_topbar_shift_chip`) لا يمرر `activeShift.id` أو `sourceModule` | `WorkspaceShell.kt:497, 853–885` | تمرير `SHIFT` بالمعرّف النشط عند وجود وردية مفتوحة، أو `navigateWithOrigin` عند غيابها |
| **G4** | `ADMIN` يُسقط `alert.referenceId` و`sourceModule = ADMIN` | `AdminWorkspaceScreen.kt:404, 414` + `WorkspaceDashboardScreen.kt:414, 451` | تمرير `onOpenAlertTarget` المربوط بـ `openEntityTarget` الموحد |
| **G5** | `PRESCRIPTIONS` لا يستقبل `navRequest`، ولا يمرر `sourceModule` لـ `POS`، ولا يربط `linkedInvoiceId` | `PrescriptionsWorkspaceScreen.kt:88–108, 217–234, 389–396, 479–484` | استقبال `PRESCRIPTION` (`QUEUE`/`HISTORY` تلقائياً + `ContextualOriginBar` + مسح الخطأ القديم)، `navigateWithOrigin(POS, PRESCRIPTIONS, "SELL")`, وزر «فتح الفاتورة» |
| **G6** | `FINANCE` لا يستقبل `EXPENSE` ولا يبرز الصف ولا يربط المورد بـ `PURCHASING` | `FinanceWorkspaceScreen.kt:88–112, 159–174, 407–433, 454–480` | استقبال `EXPENSE` (`EXPENSES` + تمييز/معاينة + `ContextualOriginBar` + مسح الخطأ)، وزر «عرض في المشتريات» بجانب `fin_pay_sup_${sup.id}` |
| **G7** | `STAFF_SHIFTS` لا يستقبل `SHIFT` | `StaffShiftsWorkspaceScreen.kt:85–104, 160–175` | استقبال `SHIFT` (`ACTIVE` للمفتوحة و`HISTORY` + `reportShiftId` / `shift_report_preview_sheet` للمغلقة + `ContextualOriginBar` + مسح الخطأ) |
| **G8** | `DIGITAL_OFFICE` لا يستقبل `OFFICE_NOTE`، ويفتقد `testTag("office_feedback_banner")`، ويُسقط `sourceEntityId` | `DigitalOfficeWorkspaceScreen.kt:82–105, 180–187, 330` + `DigitalOfficeComponents.kt:65, 168–176` | استقبال `OFFICE_NOTE` → `DOCUMENTS` + `selectedDocId = "doc_note_${note.id}"` + `ContextualOriginBar` + `office_feedback_banner` + فتح السجل المصدر الدقيق للأنواع الـ`7` |
| **G9** | `ANALYTICS` تُسقط `sourceModule = ANALYTICS` في جميع أزرارها القائمة | `AnalyticsWorkspaceScreen.kt:418, 528, 653, 688, 813, 893, 944` | تمرير `sourceModule = ANALYTICS` عبر `navigateWithOrigin` |

### قائمة الملفات المرشحة للتعديل في Phase 2
- **الإنتاج (9 ملفات):**
  1. `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt`
  2. `app/src/main/java/com/example/ui/modules/prescriptions/PrescriptionsWorkspaceScreen.kt`
  3. `app/src/main/java/com/example/ui/modules/finance/FinanceWorkspaceScreen.kt`
  4. `app/src/main/java/com/example/ui/modules/staffshifts/StaffShiftsWorkspaceScreen.kt`
  5. `app/src/main/java/com/example/ui/modules/digitaloffice/DigitalOfficeWorkspaceScreen.kt`
  6. `app/src/main/java/com/example/ui/modules/digitaloffice/DigitalOfficeComponents.kt`
  7. `app/src/main/java/com/example/ui/modules/admin/AdminWorkspaceScreen.kt`
  8. `app/src/main/java/com/example/ui/dashboard/WorkspaceDashboardScreen.kt`
  9. `app/src/main/java/com/example/ui/modules/analytics/AnalyticsWorkspaceScreen.kt`
- **الاختبارات (ملفان):**
  1. تحديث الموضعين `440–448` و`452–478` في `app/src/test/java/com/example/ui/PhaseG422SearchAndNotificationsRobolectricTest.kt` بعد ضم الوحدات الأربع إلى `isWiredModule`.
  2. إنشاء `app/src/test/java/com/example/ui/PhaseG423ContextualWiringRobolectricTest.kt`.
- **الملفات التي تبقى بلا تعديل:** `SimulationStore.kt` وجميع ملفات `simulation/` و`data/local/` و`WorkspaceOverlays.kt` و`WorkspaceNavTarget.kt` و`ContextualOriginBar.kt` و`WorkspaceModule.kt` وGradle و`AndroidManifest.xml` و`AdminReferenceData` (مؤجّل إلى `G4.3`).
- **التوافق الخلفي:** جميع المعاملات الجديدة المضافة لتواقيع الشاشات الست يجب أن تحمل قيماً افتراضية حتى لا تنكسر الاختبارات القائمة.

---

## 5. قرارات مطلوبة من المالك قبل بدء Phase 2

1. **نطاق `FINANCE` الوارد:** الاكتفاء بـ `EXPENSE` فقط (الموصى به) أم توسعة `isEntityTypeCompatibleWithModule(FINANCE, ...)` لقبول `SUPPLIER`/`INVOICE`/`PURCHASE_ORDER`؟
2. **عرض `EXPENSE` عند وصوله سياقياً:** تمييز الصف وشريط تفاصيل مختصر في `EXPENSES` أم فتح نافذة معاينة مستقلة؟
3. **روابط `ANALYTICS`:** الاكتفاء بالأزرار القائمة مع `sourceModule = ANALYTICS` (الموصى به) أم إضافة `onRowClick` للجداول؟
4. **تقسيم التنفيذ:** دفعة واحدة أم دفعتان (`A`: `PRESCRIPTIONS` + `DIGITAL_OFFICE` + `ADMIN`، `B`: `FINANCE` + `STAFF_SHIFTS` + `ANALYTICS`)؟

---

## 6. الالتزام بالقيود

- **READ-ONLY:** لم يُعدَّل أي ملف برمجي أو اختباري أو إعدادي (`0` تعديلات، ولم يُشغَّل بناء أو اختبارات).
- **التقرير المحفوظ:** `docs/promotional/experience/g4/G4_2_3_PHASE1_MAPPING_REPORT.md`.
- **Git:** لا يوجد مستودع `.git` (`HAS_GIT=False`)، ولم يُنشأ commit أو يُنفَّذ push.
- **التوقف:** متوقف تماماً بانتظار موافقة المالك وقراراته قبل بدء Phase 2.
