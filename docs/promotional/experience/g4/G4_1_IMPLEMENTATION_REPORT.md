# Phase G4.1 — UI Integrity, Tab Isolation & Back Consistency Report
# تقرير تنفيذ المرحلة G4.1 — سلامة القوائم، عزل المؤشرات، واتساق الرجوع والترويسة

> **الحالة:** مكتملة ومُتحقق منها — **متوقفة بانتظار مراجعة المالك واعتماده قبل G4.2**  
> **النطاق:** `G4.1` فقط (لم يبدأ تنفيذ `G4.2` أو `G4.3` أو `G4.4`).  
> **التاريخ المرجعي:** 2026-12-25

---

## 1. قرارات المالك المعتمدة والمرجعية للمراحل القادمة

| القرار | المضمون المعتمد | حالة التنفيذ |
|---|---|---|
| **القرار 1 — G4.1** | الموافقة على بدء تنفيذ `G4.1` وفق نطاق `G4.0`. | **مُنفَّذ بالكامل في هذه المرحلة** |
| **القرار 2 — ملكية `AdminReferenceData`** | الفصل الوظيفي: `ADMIN` لإعدادات المنشأة والفروع ومصفوفة الصلاحيات (`RBAC`)، و`STAFF_SHIFTS` لدليل الموظفين والورديات والعمليات التشغيلية اليومية، مع روابط/ملخصات سياقية متبادلة بدون تكرار مصدر البيانات أو واجهات الإدارة الكاملة. | **معتمد للمرحلة `G4.3` (لم يُنفَّذ في `G4.1`)** |
| **القرار 3 — زر `Reset Demo`** | إزالة الزر من الشريط العلوي للشاشات الواسعة (`>=840dp`) وحصره داخل `SimulationControlSheet` مع الإبقاء على نافذة التأكيد. | **معتمد للمرحلة `G4.2` (لم يُنفَّذ في `G4.1`)** |
| **القرار 4 — مقارنة `MedOne`** | عدم تأجيل `G4.1` انتظاراً لتسجيل `MedOne`؛ يمكن إلحاق `G4.0.1` لاحقاً عند توفره. | **مُلتزَم به** |

---

## 2. التغييرات المنفّذة (`G4.1` فقط)

### 2.1 معالجة خلل `RxTab.QUEUE` (`IA-01`)
- **الملف:** `app/src/main/java/com/example/ui/modules/prescriptions/PrescriptionsWorkspaceScreen.kt`
- فصل قائمة الانتظار عن السجل:
  - `RxTab.QUEUE` يعرض الآن الحالات النشطة/المعلّقة فقط (`NEW`, `UNDER_REVIEW`, `APPROVED`).
  - `RxTab.HISTORY` يعرض الحالات المنتهية فقط (`DISPENSED`, `REJECTED`).
- تحديث شارات عدد التبويبات لتطابق محتوى كل تبويب فعلياً (`activeQueueCount` لـ`QUEUE`، و`historyCount` لـ`HISTORY`).
- حصر خيارات مرشح الحالة (`filterOptions`) لكل تبويب على الحالات الملائمة له، مع تصفير `statusFilter` إلى `"ALL"` وتصفير `selectedRxId` إذا لم يعُد العنصر المختار ينتمي للتبويب الجديد.
- تحديث رسائل الفراغ (`emptyTitle` / `emptyMessage`) حسب التبويب.

### 2.2 عزل مؤشرات KPI ولافتات التحذير وشرائط الحالات في التبويب المناسب (`IA-03`)
- **`PrescriptionsWorkspaceScreen.kt`:** نقل لافتة إخلاء المسؤولية (`rx_disclaimer_banner`) وشبكة KPI (`rx_kpi_grid`) داخل `RxTab.QUEUE` فقط (إخفاؤهما من `HISTORY` و`SERVICES`).
- **`FinanceWorkspaceScreen.kt`:** نقل لافتة إخلاء المسؤولية (`fin_disclaimer_banner`) وشبكة KPI (`fin_kpi_*`) داخل `FinanceTab.OVERVIEW` فقط (إخفاؤهما من `LEDGER` و`EXPENSES` و`REPORTS`).
- **`StaffShiftsWorkspaceScreen.kt`:** نقل لافتة حدود المحاكاة (`shift_boundary_banner`) وشبكة KPI (`shift_kpi_*`) داخل `ShiftTab.ACTIVE` فقط (إخفاؤهما من `HISTORY` و`STAFF`).
- **`DigitalOfficeWorkspaceScreen.kt`:** نقل شريط توزيع حالات المستندات (`office_status_strip`) داخل `DigitalOfficeTab.DOCUMENTS` فقط (إخفاؤه من `ACTIVITY` و`NOTES`).

### 2.3 توحيد `BackHandler` في الأقسام الأربعة (`IA-04`)
- **`AdminWorkspaceScreen.kt`:** العودة من أي تبويب فرعي إلى `AdminTab.DASHBOARD`.
- **`FinanceWorkspaceScreen.kt`:** العودة من أي تبويب فرعي إلى `FinanceTab.OVERVIEW` (مع تعطيله عند فتح `previewEntryId` أو أي حوار إدخال/تحصيل/سداد).
- **`StaffShiftsWorkspaceScreen.kt`:** أولوية إغلاق لوحة تفاصيل الموظف عند `ShiftTab.STAFF && selectedStaffId != null` ثم العودة من أي تبويب فرعي إلى `ShiftTab.ACTIVE` (مع تعطيله عند فتح الحوارات أو معاينة التقرير).
- **`AnalyticsWorkspaceScreen.kt`:** العودة من أي تبويب فرعي إلى `AnalyticsTab.OVERVIEW` (مع تعطيله عند فتح `activeMetricDetail` أو `activeReportMode`).

### 2.4 توحيد ترتيب `PharmaPageHeader` و`PharmaTabStrip` في `ADMIN` (`IA-05`)
- **`AdminWorkspaceScreen.kt`:** تثبيت `PharmaPageHeader` (`admin_pinned_page_header` بعنوان `"صيدلية النخيل النموذجية"` وشارة حالة الوردية) **فوق** `PharmaTabStrip` (`admin_pinned_tab_strip`) بنفس نمط الأقسام التسعة الأخرى، وتمرير `showHeader = false` إلى `WorkspaceDashboardScreen`.
- **`WorkspaceDashboardScreen.kt`:** إضافة معامل اختياري `showHeader: Boolean = true` (للحفاظ على التوافق مع أي استدعاء مستقل) لإخفاء الترويسة الداخلية المكررة عند تضمينه داخل `AdminWorkspaceScreen` مع الإبقاء على أزرار الوصول السريع (`dash_quick_pos`, `dash_quick_inventory`, `dash_quick_purchasing`).

---

## 3. الملفات المعدّلة والمضافة

### ملفات الواجهة المعدّلة (7 ملفات)
1. `app/src/main/java/com/example/ui/modules/prescriptions/PrescriptionsWorkspaceScreen.kt`
2. `app/src/main/java/com/example/ui/modules/finance/FinanceWorkspaceScreen.kt`
3. `app/src/main/java/com/example/ui/modules/staffshifts/StaffShiftsWorkspaceScreen.kt`
4. `app/src/main/java/com/example/ui/modules/digitaloffice/DigitalOfficeWorkspaceScreen.kt`
5. `app/src/main/java/com/example/ui/modules/analytics/AnalyticsWorkspaceScreen.kt`
6. `app/src/main/java/com/example/ui/modules/admin/AdminWorkspaceScreen.kt`
7. `app/src/main/java/com/example/ui/dashboard/WorkspaceDashboardScreen.kt`

### ملفات الاختبارات (1 مضاف + 1 محدّث)
- **مضاف:** `app/src/test/java/com/example/ui/PhaseG41UiIntegrityRobolectricTest.kt` (7 اختبارات جديدة تغطي فصل `RxTab.QUEUE`/`HISTORY`، عزل KPIs/التحذيرات/شريط الحالات، `BackHandler` في الأقسام الأربعة + تفاصيل الموظف، وتثبيت ترويسة `ADMIN` فوق التبويبات دون تكرار، مع تغطية `360dp` و`1024dp`).
- **معدّل:** `app/src/test/java/com/example/ui/PhaseG3F12SupplierPaymentRobolectricTest.kt` (السطر `180`: استبدال `performScrollToIndex(3)` الهش بـ `performScrollToNode(hasText("ذمم الموردين (AP) وذمم العملاء (AR)"))` بعد إزالة عنصري التحذير والـKPI من أعلى `FinanceTab.REPORTS`).

### ملفات التوثيق (1 مضاف)
- `docs/promotional/experience/g4/G4_1_IMPLEMENTATION_REPORT.md`

---

## 4. نتائج التحقق والاختبارات والبناء

### 4.1 الاختبارات (Local JVM / Robolectric)
> شُغّلت جميع الفئات الـ36 على 4 دفعات متتالية لتجنب مهلة بث Gradle:

| الدفعة | النطاق | الفئات | النتيجة |
|---|---|---:|---|
| 1 | `com.example.simulation.*` + اختبارات الجذر | 16 | **`59 / 59` ✅** |
| 2 | `com.example.ui.PhaseG*` (تشمل `PhaseG3F12` و`PhaseG41`) | 11 | **`77 / 77` ✅** |
| 3 | `com.example.ui.PhaseR*` + `com.example.ui.WorkspaceShell*` | 5 | **`21 / 21` ✅** |
| 4 | `com.example.ui.PhaseV*` | 4 | **`32 / 32` ✅** |
| **الإجمالي** | **جميع اختبارات المشروع** | **36** | **`189 / 189` ✅ (`0` فشل / `0` خطأ)** |

*(الزيادة عن خط الأساس `182` في `G3-F3.2` هي الاختبارات الـ`7` الجديدة في `PhaseG41UiIntegrityRobolectricTest`.)*

### 4.2 Lint والبناء (`assembleDebug`)
- **`:app:lintDebug`:** ناجح — **`0` أخطاء / `52` تحذيراً** (نفس خط الأساس تماماً، **`0` تحذيرات أو أخطاء داخل الملفات الـ7 المعدّلة**).
- **`:app:assembleDebug`:** ناجح.
- **حجم `app/build/outputs/apk/debug/app-debug.apk`:** **`23,697,661` بايت (`22.60 MiB`)**.
- **بصمة SHA-256:** `806a70bb4b5222a5b92dd13ba03a3fa2fecaee5ed1bed27a6a92d781e1841283`.

### 4.3 سلامة الملفات المحمية وحدود النطاق
- **`simulation/`, `data/local/`, `build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `AndroidManifest.xml`:** **`17 / 17` دون أي تعديل (`0` ملفات معدّلة)**.
- **ملفات `G4.2` (`WorkspaceShell.kt`, `WorkspaceOverlays.kt`, `WorkspaceNavTarget.kt`):** **`0` تعديلات**.
- لم تُضف أي مكتبات أو أذونات جديدة.

---

## 5. القيود والمخاطر المتبقية
- جميع الاختبارات نُفّذت على **JVM / Robolectric**؛ لا يتوفر جهاز Android فعلي أو محاكي / `adb` في هذه البيئة للتحقق البصري واللمسي المباشر (بما في ذلك إيماءة الرجوع النظامية باللمس/التنبؤي).
- لا يحتوي المستودع على بيئة **Git مهيأة (`.git`)**؛ لذا تعذّر إنشاء commit محلي، ولم يُنفَّذ أي push.
- تبقى قرارات `G4.2` (توسيع البحث العالمي، توصيل `navRequest`، نقل `Reset Demo`) و`G4.3` (الفصل الوظيفي لـ`AdminReferenceData`) معلّقة بانتظار اعتمادك لبدء `G4.2`.

---

*توقّف التنفيذ بعد إغلاق `G4.1` بانتظار مراجعة المالك واعتماده قبل الانتقال إلى `G4.2`.*
