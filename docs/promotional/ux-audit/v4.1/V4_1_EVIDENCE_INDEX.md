# فهرس الأدلة والتحقق — Phase V4.1 (`Evidence Index`)

> جميع المراجع في هذه الوثيقة تم التحقق منها مباشرةً في هذه الجلسة على الكود المصدري الحالي. لم يتم توليد أي لقطات شاشة مصطنعة أو أرقام توقيت افتراضية.

---

## 1. جرد ملفات طبقة الواجهة (`27` ملفاً — `12,799` سطراً)

| الملف | عدد الأسطر | الأدلة المستشهد بها |
|---|---:|---|
| `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt` | 953 | `line 165` (`BackHandler` الوحيد), `line 214–216` (`isExpanded >= 840dp`), `line 225` (`AnimatedContent` بلا `SaveableStateHolder`), `line 551` (`ws_topbar_reset_button`) |
| `app/src/main/java/com/example/ui/shell/WorkspaceOverlays.kt` | 485 | `line 235` (`onSelectModule(item.targetModule)`), `line 477` (`control_sheet_reset_demo_button`) |
| `app/src/main/java/com/example/ui/navigation/WorkspaceModule.kt` | 197 | `navOrder` مقابل `sec_02/03/04` |
| `app/src/main/java/com/example/ui/components/BusinessSurfaces.kt` | 396 | `line 64` (`MasterDetailPane >= 840.dp`), `line 74` (`AnimatedContent`) |
| `app/src/main/java/com/example/ui/components/PharmaDataTable.kt` | 441 | `line 304` (`useTableGrid = maxWidth >= 600.dp`) |
| `app/src/main/java/com/example/ui/components/PharmaControls.kt` | 631 | `line 402` (`wide >= 640dp`), `line 605, 610–611` (`PharmaResponsiveKpiGrid`) |
| `app/src/main/java/com/example/ui/components/PharmaCharts.kt` | 248 | الرسوم البيانية الموحدة |
| `app/src/main/java/com/example/ui/dashboard/WorkspaceDashboardScreen.kt` | 734 | `line 234` (`mediumColumns = 3`), `line 254` (`>= 840dp`), `line 492` (`>= 900dp`) |
| `app/src/main/java/com/example/ui/modules/admin/AdminWorkspaceScreen.kt` | 453 | `line 79` (`onRequestResetDemo` غير المستخدمة), `line 267` (صف RBAC غير الملتف) |
| `app/src/main/java/com/example/ui/modules/admin/AdminReferenceData.kt` | 83 | `line 4–10` (توثيق فصل البيانات المرجعية الثابتة) |
| `app/src/main/java/com/example/ui/modules/pos/PosWorkspaceScreen.kt` | 432 | `line 122–128` (تأكيد بيع مزدوج), `line 183` (`isWide = maxWidth >= 720.dp`) |
| `app/src/main/java/com/example/ui/modules/pos/PosCartCheckoutPanel.kt` | 484 | `line 84–93`, `320–325` (تهيئة `SPLIT` مرة واحدة فقط), `line 340, 409` (استجابة داخلية لحقول `SPLIT`) |
| `app/src/main/java/com/example/ui/modules/pos/PosInvoicesReturnsSection.kt` | 277 | `line 192` (`verticalScroll`) |
| `app/src/main/java/com/example/ui/modules/medicines/MedicinesWorkspaceScreen.kt` | 695 | `line 215` (`>= 600dp`), `line 371` (تبديل البديل), `line 429–444`, `457–477` (تزاحم `360dp`), `line 546` (`remember` للخطأ) |
| `app/src/main/java/com/example/ui/modules/inventory/InventoryWorkspaceScreen.kt` | 671 | `line 163–185` (4 KPIs ثابتة), `line 398–407`, `423–428` (تزاحم `360dp`), `line 488` (`remember` للخطأ), `line 556–565` (`FEFO` بلا بحث) |
| `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt` | 659 | `line 189–206` (شريط + 3 KPIs ثابتة), `line 460`, `line 486` (`ORDERED`/`PARTIALLY_RECEIVED`) |
| `app/src/main/java/com/example/ui/modules/purchasing/PurchasingSheets.kt` | 443 | `line 80–81` (`remember` لمسودة `PO`), `line 129–153`, `297–322` (3 حقول ضيقة), `line 159` (حساب `FOC`), `line 255, 271` (`remember` لمسودة `GRN`) |
| `app/src/main/java/com/example/ui/modules/prescriptions/PrescriptionsWorkspaceScreen.kt` | 523 | `line 112–118` (`RxTab.QUEUE` → `else -> true`), `line 207–228` (لافتة + 5 KPIs ثابتة) |
| `app/src/main/java/com/example/ui/modules/prescriptions/PrescriptionsSheets.kt` | 364 | `line 90` (`remember` لمسودة بنود الوصفة), `line 100` (`verticalScroll`) |
| `app/src/main/java/com/example/ui/modules/finance/FinanceWorkspaceScreen.kt` | 545 | `line 176–246` (لافتة + 6 KPIs ثابتة), `line 187` (`mediumColumns = 3`), `line 431–460` (ذمم عامة + تكرار الموردين) |
| `app/src/main/java/com/example/ui/modules/finance/FinanceSheetsAndSections.kt` | 325 | `line 92–325` (`AlertDialog` وأوراق المعاينة بلا `verticalScroll`) |
| `app/src/main/java/com/example/ui/modules/staffshifts/StaffShiftsWorkspaceScreen.kt` | 476 | `line 174–225` (لافتة + 4 KPIs), `line 185` (`mediumColumns = 4`), `line 399` (نص RBAC) |
| `app/src/main/java/com/example/ui/modules/staffshifts/StaffShiftsDialogs.kt` | 258 | `line 65–129` (جرد أعمى حقيقي), `line 79–257` (غياب `verticalScroll`) |
| `app/src/main/java/com/example/ui/modules/digitaloffice/DigitalOfficeWorkspaceScreen.kt` | 415 | `line 193–251` (شرائح غير تفاعلية + فرز مدمج), `line 334` (`.take(40)` صامت), `line 372–375` (فتح ملاحظة من `allDocuments`) |
| `app/src/main/java/com/example/ui/modules/digitaloffice/DigitalOfficeComponents.kt` | 281 | مكونات معاينة وبطاقات المكتب الرقمي |
| `app/src/main/java/com/example/ui/modules/analytics/AnalyticsWorkspaceScreen.kt` | 956 | `line 94` (`remember` لـ `activeMetricDetail`), `line 244, 438, 543, 719, 827` (`mediumColumns = 2`), `line 598` (`wideRow >= 460dp`) |
| `app/src/main/java/com/example/ui/modules/analytics/AnalyticsChartsAndSheets.kt` | 374 | `line 187, 268` (`verticalScroll`) |

*(إضافةً إلى `MainActivity.kt:25` — `enableEdgeToEdge()` و`line 34–40` — اختيار الثيم المحلي من `DataStore`.)*

---

## 2. بصمات الحماية (SHA-256 أول 16 خانة) — إثبات عدم المساس

### أ. الملفات المحمية (`7/7` متطابقة)
- `e802d495784d83e4` — `app/src/main/AndroidManifest.xml`
- `2cf73b9d841ca9c6` — `app/src/main/java/com/example/database/DatabaseProvider.kt`
- `e4955b8970449628` — `app/src/main/java/com/example/database/PharmaDatabase.kt`
- `e961f887e89184df` — `app/src/main/java/com/example/database/migration/DatabaseMigrations.kt`
- `cd0fb6d821ee11b5` — `app/src/main/res/xml/backup_rules.xml`
- `367afee69b0f71a4` — `app/src/main/res/xml/data_extraction_rules.xml`
- `5af15cf0d282a12c` — `app/schemas/com.example.database.PharmaDatabase/1.json`

### ب. ملفات محرك المحاكاة (`11/11` متطابقة)
- `6310e6b7f1788b8e` — `SimulationAction.kt`
- `8a52c54bdd62913c` — `SimulationCalculators.kt`
- `e72828ce91b04604` — `SimulationClinicalFinanceHandlers.kt`
- `aeb149b070c71c9a` — `SimulationR4Selectors.kt`
- `eae29ad5ef8ceddc` — `SimulationR5Selectors.kt`
- `80bdd039cefd54f4` — `SimulationReducer.kt`
- `342a691123c3327b` — `SimulationSelectors.kt`
- `39a62463aaed53e3` — `SimulationStore.kt`
- `0c96d02a384093c1` — `SimulationTradeHandlers.kt`
- `34706cb69998e8b3` — `SimulationModels.kt`
- `663fec1c50ed7dda` — `SimulationSeedData.kt`

---

## 3. الاختبارات الآلية الموجودة (`23` ملف اختبار — آخر تشغيل موثق في Phase V3: `95/95` نجاح)

- لم يُعد تشغيل اختبارات جديدة في `V4.1` لأن المرحلة للقراءة والتوثيق فقط ولم يُمسّ أي سطر كود.
- القائمة الكاملة لملفات الاختبار تحت `app/src/test/`:
  - `AppDestinationUnitTest.kt`
  - `AppStartupApi29RobolectricTest.kt`
  - `AppStartupApi36RobolectricTest.kt`
  - `ExampleRobolectricTest.kt`
  - `ExampleUnitTest.kt`
  - `FoundationRobolectricTest.kt`
  - `LocalBackupAndPersistenceRobolectricTest.kt`
  - `PhaseP2CalculatorsUnitTest.kt`
  - `PhaseP2ShowcaseRobolectricTest.kt`
  - `ShowcaseRobolectricTest.kt`
  - `simulation/PhaseR3EngineExtensionUnitTest.kt`
  - `simulation/PhaseR4EngineUnitTest.kt`
  - `simulation/PhaseR5EngineUnitTest.kt`
  - `simulation/SimulationAppContainerRobolectricTest.kt`
  - `simulation/SimulationEngineUnitTest.kt`
  - `ui/PhaseR3ModulesIntegrationRobolectricTest.kt`
  - `ui/PhaseR4ModulesIntegrationRobolectricTest.kt`
  - `ui/PhaseR5ModulesIntegrationRobolectricTest.kt`
  - `ui/PhaseV1DesignSystemRobolectricTest.kt`
  - `ui/PhaseV2InformationArchitectureRobolectricTest.kt`
  - `ui/PhaseV3PrecisionPolishRobolectricTest.kt`
  - `ui/WorkspaceShellApi29RobolectricTest.kt`
  - `ui/WorkspaceShellRobolectricTest.kt`

---

## 4. الأدلة البصرية والأدوات غير المتوفرة في البيئة (`FACT`)

- **لقطات الشاشة الحقيقية:** **غير متوفرة (`0` صور)**. لا يوجد محاكي أو جهاز Android متصل في بيئة التنفيذ، وممنوع استخدام `adb` أو توليد صور مصطنعة بديلة عن التطبيق.
- **قياس الزمن الفعلي للمهام (`Stopwatch`):** **غير مقاس فعلياً**؛ جرى فقط عدّ الخطوات والنقرات والحوارات من الكود المصدري.
- **الاختبار على جهاز `Samsung Galaxy A7 (2018) / Android 10 (API 29)` الفعلي:** **غير منفذ**.
- **حالة Git:** **`HAS_GIT=False`** — لا يوجد مستودع Git مهيّأ، لذا لم يتم إنشاء Commit أو Hash.
