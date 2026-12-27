# G4.2.3 — مراجعة إعادة ضبط النطاق للنسخة الترويجية (READ-ONLY)

**المشروع:** Pharmaceutical Ecosystem — Android Promotional Prototype (`Pharmacies-app`)  
**التاريخ:** 2026-12-26  
**النوع:** مراجعة قرار استراتيجي وخفض نطاق للقراءة فقط (`READ-ONLY`)  
**المرجع الأساسي:** `docs/promotional/experience/g4/G4_2_3_PHASE1_MAPPING_REPORT.md`  
**الحالة:** مكتمل — **صفر تعديلات على الكود أو الاختبارات أو Gradle — لم يبدأ Phase A أو Phase B.**

---

## 1. ملخص الوضع الفعلي قبل اتخاذ القرار

بعد التحقق من الشيفرة الحالية:
- `GlobalSearchSheet` (`WorkspaceOverlays.kt:197–248`) يعرض بالفعل نتائج `PRESCRIPTION`, `EXPENSE`, `SHIFT`, `OFFICE_NOTE`.
- `resolveEntityNavigation` (`WorkspaceShell.kt:725–779`) يمنع الانهيار وفتح سجل خاطئ بالفعل عبر `entityExistsInState` (`665–684`) ورسالة `Snackbar` (`764–767`) للوحدات غير الموصولة.
- زر `rx_send_to_pos_button` (`PrescriptionsWorkspaceScreen.kt:389–396`) ينفّذ `LoadPrescriptionToCart` ويفتح `POS` (`WorkspaceShell.kt:450`) فعلياً؛ ينقصه فقط تمرير `sourceModule = PRESCRIPTIONS` مع التأكد من فتح تبويب `SELL` داخل `PosWorkspaceScreen.kt:139–193`.
- **الفجوة الأوضح في التجربة الترويجية الآن:** عند الضغط على وصفة في البحث العام يُفتح تبويب الوصفات العام دون تحديد الوصفة أو عرض `rx_detail_panel`، وعند الضغط على «فتح القسم المصدر» في `DIGITAL_OFFICE` (`DigitalOfficeComponents.kt:168–176`) يُفتح القسم العام دون السجل الأصلي المحدد، وفي `ADMIN` (`AdminWorkspaceScreen.kt:404, 414` و`WorkspaceDashboardScreen.kt:414, 451`) تُسقط أزرار التنبيهات `alert.referenceId` و`sourceModule = ADMIN`.

---

## 2. إعادة تصنيف عناصر `G4.2.3` (`G1`–`G9`) وفق الأولوية الترويجية

| الأولوية | العنصر / الفجوة | التبرير (معيار الأسئلة الخمسة) | الملفات المعنية |
|---|---|---|---|
| **P0** | **فتح الوصفة من البحث العام وعرض تفاصيلها** (`G5` الوارد + ضم `PRESCRIPTIONS` إلى `isWiredModule` في `G2`) | يعالج فجوة مرئية مباشرة في المسار الصيدلاني الأول؛ يمنع إحباط المستخدم عند البحث عن وصفة دون فتحها؛ الحل صغير وبسيط دون لمس المحرك. | `WorkspaceShell.kt:447, 734`، `PrescriptionsWorkspaceScreen.kt:88–108, 217–246` |
| **P0** | **منع فتح سجل خاطئ أو الانهيار عند فقدان وصفة** | مفعّل حالياً بالـ `Snackbar`؛ وبعد ضم `PRESCRIPTIONS` يعرض الخطأ في `rx_feedback_banner` ويمسحه عند طلب لاحق صالح. | `PrescriptionsWorkspaceScreen.kt` (معامل `navRequest`) |
| **P1** | **إظهار شريط العودة في `PRESCRIPTIONS → POS`** (`G1` مصغّر + `tabHint = "SELL"`) | قيمة ترويجية عالية: الصيدلي يرى السلسلة متصلةً (وصفة ← صرف في `POS` ← عودة للوصفة). **ملاحظة فحص:** `PosWorkspaceScreen.kt:141` يضبط `originModuleId` أصلاً، لكن سطر `189` (`else -> Unit`) لا يفعّل تبويب `SELL` تلقائياً، فيحتاج سطراً واحداً فقط. | `WorkspaceShell.kt:214–231, 450`، `PosWorkspaceScreen.kt:189` |
| **P1** | **فتح السجل المصدر الدقيق من المكتب الرقمي + فتح المذكرة من البحث** (`G8` + ضم `DIGITAL_OFFICE` إلى `isWiredModule`) | يبرز أقوى فكرة بيعية للمكتب الرقمي («مستند واحد يربطك مباشرةً بالفاتورة/الوصفة/أمر الشراء الفعلي»)، مع إضافة `testTag("office_feedback_banner")` بسطر `185`. | `DigitalOfficeWorkspaceScreen.kt:82–105, 185, 330`، `DigitalOfficeComponents.kt:65, 168–176`، `WorkspaceShell.kt:460, 734` |
| **P1** | **ربط أزرار التنبيهات في `ADMIN` بـ `openEntityTarget`** (`G4`) | يحوّل تنبيهات لوحة التحكم إلى تنقل دقيق للدفعة/أمر الشراء بدلاً من فتح القسم العام، ويمرر `sourceModule = ADMIN` تلقائياً. *(لا يتطلب تعديل `ADMIN` كوحدة مستقبِلة).* | `AdminWorkspaceScreen.kt:404, 414`، `WorkspaceDashboardScreen.kt:414, 451`، `WorkspaceShell.kt:326` |
| **P1 (اختياري)** | **فتح الوردية المحددة من تنبيه فرق الجرد** (`G7` + ضم `STAFF_SHIFTS` إلى `isWiredModule`) | `alt_shift_${shift.id}` يولَّد فعلاً عند إغلاق وردية بفرق جرد (`SimulationTradeHandlers.kt:583`). مفيد فقط إن كان سيناريو إغلاق الوردية بفرق جرد ضمن العرض الترويجي المباشر. | `StaffShiftsWorkspaceScreen.kt:85–104, 160–175`، `WorkspaceShell.kt:456, 734` |
| **P2 (مؤجّل)** | فتح الفاتورة المرتبطة (`linkedInvoiceId`) من وصفة `DISPENSED` (`G5` الثانوي) | الفاتورة تظهر نصياً ويمكن الوصول إليها من `POS` أو البحث العام؛ لا يضر تأجيله بالعرض الأساسي. | — |
| **P2 (مؤجّل)** | استقبال `EXPENSE` في `FINANCE` + بناء معاينة/تمييز صف لجدول `EXPENSES` (`G6`) | جدول `EXPENSES` (`407–433`) بلا `onRowClick` أصلاً؛ بناؤه إضافة واجهة جديدة دون أثر ترويجي حاسم. *(يبقى محمياً بالـ `Snackbar` الموجود).* | — |
| **P2 (مؤجّل)** | زر «عرض في المشتريات» بجانب `fin_pay_sup_${sup.id}` (`FinanceWorkspaceScreen.kt:454–480`) | رابط ثانوي؛ لا يضيف وظيفة تشغيلية جديدة للمشترِ أو الصيدلي. | — |
| **P2 (مؤجّل)** | تمرير `activeShift.id` و`sourceModule` من `ws_topbar_shift_chip` (`G3`، `WorkspaceShell.kt:497`) | الشريحة تفتح `STAFF_SHIFTS` أصلاً على تبويب `ACTIVE` الذي يعرض الوردية النشطة مباشرةً. | — |
| **P2 (مؤجّل)** | تمرير `sourceModule = ANALYTICS` من الأزرار السبعة في `AnalyticsWorkspaceScreen.kt` (`G9`) | زر Back يعيد المستخدم لـ `ANALYTICS` أصلاً عبر `moduleBackStack` (`WorkspaceShell.kt:257–264`). | — |
| **P2 (مؤجّل)** | إضافة `onRowClick` لجداول `ANALYTICS`، وتوسعة الروابط المتبادلة بين كافة الوحدات الـ10، والاختبارات الثانوية المكرّرة | توسع هندسي بلا قيمة ترويجية تناسب تكلفته. | — |
| **P3 (مستبعد)** | أي تعديل على `SimulationStore.kt` أو `SimulationReducer.kt` أو Room/DataStore أو `WorkspaceNavTarget.kt` أو `ContextualOriginBar.kt` | البنية القائمة كافية تماماً ولا توجد ضرورة مثبتة لتغييرها. | — |
| **P3 (مستبعد)** | فصل `AdminReferenceData.permissionMatrix` (`StaffShiftsWorkspaceScreen.kt:399`) أو توسعة `FINANCE` لأنواع كيانات جديدة | خارج حاجة النسخة الترويجية ويعرّض الاستقرار لمخاطر بلا عائد. | — |
| **P3 (مستبعد)** | إعادة هيكلة `WorkspaceShell.kt` أو إعادة تصميم شاشات عاملة حالياً | يخالف قاعدة عدم إعادة تصميم الوظائف العاملة. | — |

---

## 3. الوظائف الضرورية مقابل المؤجلة والمستبعدة (ملخص تنفيذي)

1. **الضرورية فعلياً للنسخة الترويجية (P0 + P1 عالي القيمة):**
   - فتح الوصفة المحددة من البحث العام وعرض `rx_detail_panel` + معالجة السجل المفقود عبر `rx_feedback_banner`.
   - `PRESCRIPTIONS → POS` مع إظهار `ContextualOriginBar` وفتح تبويب `SELL` تلقائياً.
   - `DIGITAL_OFFICE`: فتح المستند/المذكرة المحددة من البحث + تمرير `sourceEntityId` لزر «فتح القسم المصدر» (يربط المستند بالسجل الأصلي بدلاً من القسم العام).
   - `ADMIN`: تمرير `alert.referenceId` و`sourceModule = ADMIN` عند فتح التنبيه من لوحة التحكم.
2. **يمكن تأجيلها دون أثر مهم (P2):**
   - زر فتح الفاتورة من وصفة مصروفة، `FINANCE/EXPENSE` المحدد، زر المورد في `FINANCE`، شريحة الوردية العلوية (`G3`)، `ANALYTICS` origin (`G9`)، وروابط الجداول الإضافية.
3. **ينبغي استبعادها (P3):**
   - أي تغيير على محرك المحاكاة/التخزين/التصاميم العاملة، أو توسيع نطاق `FINANCE`، أو فصل `AdminReferenceData`.

---

## 4. أصغر نطاق تنفيذ يحقق تجربة مترابطة ومقنعة

### الخيار الموصى به: **دفعة مصغّرة واحدة (`G4.2.3-MIN`) — P0 + P1 عالي القيمة**
- **الملفات المعدَّلة (7 إنتاج + 1–2 اختبار فقط، بدلاً من 9 إنتاج + اختبارات موسعة):**
  1. `WorkspaceShell.kt` (إضافة `navigateWithOrigin`، ضم `PRESCRIPTIONS` و`DIGITAL_OFFICE` فقط إلى `isWiredModule`، تمرير `activeRequest` لهما، وربط `ADMIN` بـ `openEntityTarget`).
  2. `PrescriptionsWorkspaceScreen.kt` (استقبال `PRESCRIPTION` + `ContextualOriginBar` + `navigateWithOrigin(POS, PRESCRIPTIONS, "SELL")`).
  3. `PosWorkspaceScreen.kt` (سطر واحد لمعالجة `tabHint == "SELL"` داخل `LaunchedEffect(navRequest?.requestId)` بسطر `189`).
  4. `DigitalOfficeWorkspaceScreen.kt` + `DigitalOfficeComponents.kt` (استقبال `OFFICE_NOTE` → `doc_note_${id}` + `office_feedback_banner` + `ContextualOriginBar` + تمرير `sourceEntityId`).
  5. `AdminWorkspaceScreen.kt` + `WorkspaceDashboardScreen.kt` (ربط أزرار التنبيهات بـ `onOpenAlertTarget` مع قيم افتراضية تحفظ التوافق الخلفي).
- **الاختبارات المركّزة فقط:**
  - تعديل الموضعين `440–448` و`452–478` في `PhaseG422SearchAndNotificationsRobolectricTest.kt` لاستخدام `WorkspaceModule.FINANCE` (التي تبقى غير موصولة عمداً في هذا النطاق) كحالة مرجعية للوحدة غير الموصولة.
  - اختبار واحد مركّز يغطي فقط: (أ) بحث وصفة → `rx_detail_panel` → إرسال إلى `POS` (`SELL`) → عودة، (ب) بحث وصفة مفقودة → `rx_feedback_banner`، (ج) فتح سجل من `DIGITAL_OFFICE`، (د) فتح تنبيه من `ADMIN` إلى السجل الدقيق.
- **ملاحظة:** إن أراد المالك ضم **الورديات من تنبيه فرق الجرد (`G7`)** فيضاف `StaffShiftsWorkspaceScreen.kt` فقط (+1 ساعة). *(وإذا رغب بنطاق P0 المطلق فقط فتُزال ملفات المكتب الرقمي و`ADMIN` لتصبح 3 ملفات إنتاج فقط).*

---

## 5. تقدير ساعات التنفيذ الواقعي

| النطاق | عدد ملفات الإنتاج | التقدير الواقعي (تشمل التحقق والاختبار) |
|---|---|---|
| **P0 فقط** (الوصفات + `PRESCRIPTIONS → POS` + `SELL`) | 3 ملفات | **1.5 – 2.0 ساعة** |
| **P0 + P1 الموصى به (`G4.2.3-MIN`)** (+ `DIGITAL_OFFICE` + تنبيهات `ADMIN`) | 7 ملفات | **3.0 – 4.0 ساعات** |
| إضافة اختيارية: **`G7`** (تقرير الوردية من تنبيه فرق الجرد) | +1 ملف | **+0.75 – 1.0 ساعة** |
| *(للمقارنة — الخطة السابقة الكاملة A + B)* | *9 ملفات + توسعة* | *6.5 – 8.0 ساعات* |

---

## 6. المخاطر التشغيلية الناتجة عن تأجيل الوظائف

| الوظيفة المؤجلة | الخطر التشغيلي الفعلي | التقييم وطريقة الاحتواء الحالية |
|---|---|---|
| `FINANCE` / `EXPENSE` المحدد (`G6`) | عند البحث عن مصروف تجريبي يُفتح تبويب `FINANCE` العام بدلاً من الصف المحدد. | **منخفض** — جدول `EXPENSES` موجود ومتاح بنقرة واحدة، والسجل المفقود يعرض `Snackbar` واضحاً بلا انهيار. |
| `STAFF_SHIFTS` (`G7` إن أُجّل) | تنبيه فرق الجرد يفتح شاشة الورديات دون فتح `ShiftReportPreviewSheet` تلقائياً. | **منخفض–متوسط** — السجل ظاهر في تبويب `HISTORY` والنقر عليه يفتح التقرير فوراً. *(يُعالج بسهولة لاحقاً إن تكرّر بالعرض الترويجي).* |
| زر الفاتورة داخل الوصفة `DISPENSED` (`G5` الثانوي) | الصيدلي يحتاج فتح الفاتورة عبر `POS` أو البحث العام بدلاً من نقرة مباشرة داخل الوصفة. | **منخفض** — رقم الفاتورة معروض نصياً للتحقق البصري والبحث يعمل عليها مباشرةً. |
| `ws_topbar_shift_chip` (`G3`) | فتح الورديات من الشريط العلوي لا يظهر شريط العودة `ContextualOriginBar`. | **ضئيل** — زر الرجوع `Back` في النظام يعود للقسم السابق مباشرةً عبر `moduleBackStack`. |
| `ANALYTICS` origin (`G9`) | الأزرار السبعة لا تعرض `ContextualOriginBar`. | **ضئيل** — زر الرجوع `Back` يعود لـ `ANALYTICS` مباشرةً عبر `moduleBackStack`. |
| `isWiredModule` غير الموصول للوحدات المؤجلة | تبقى `FINANCE` (و`STAFF_SHIFTS` إن أُجّلت) على سلوك `Snackbar` للرسائل عند فقدان السجل. | **آمن** — يمنع أي انهيار أو فتح سجل خاطئ، ويبقي اختبارات الحماية واضحة. |

---

## 7. الالتزام بالقيود والقرار المطلوب

- **READ-ONLY:** لم يُعدَّل أي ملف برمجي أو اختباري أو إعدادي (`0` تعديلات، ولم يُشغَّل بناء أو اختبارات، ولم يبدأ `Phase A` أو `Phase B`).
- **التقرير المحفوظ:** `docs/promotional/experience/g4/G4_2_3_SCOPE_REDUCTION_REVIEW.md`.
- **Git:** لا يوجد مستودع `.git` (`HAS_GIT=False`)؛ لم يُنشأ commit ولم يُنفَّذ push.
- **قرار المالك المطلوب للانتقال للتنفيذ:** اختيار أحد الخيارات التالية:
  1. **`G4.2.3-MIN` (الموصى به — 3–4 ساعات):** `P0` + `DIGITAL_OFFICE` + تنبيهات `ADMIN`.
  2. **`G4.2.3-P0` (الأضيق — 1.5–2 ساعة):** الوصفات + `PRESCRIPTIONS → POS` فقط.
  3. **`G4.2.3-MIN + G7` (4–5 ساعات):** إضافة فتح تقرير الوردية المغلقة من تنبيه فرق الجرد.
