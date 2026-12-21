# تحليل فجوات التنفيذ الحالي (`CURRENT_IMPLEMENTATION_GAP_ANALYSIS.md`)

- **المشروع:** Pharmaceutical Ecosystem — Interactive Product Simulation App
- **المرحلة:** `Phase P2.5 — Product Simulation Redesign & Architecture`
- **الإصدار:** `v1.0-architecture` (`2026-12-21`)
- **النطاق:** `DOCUMENTATION-ONLY` (مستند إلى فحص مباشر للقراءة فقط للملفات الفعلية داخل `app/src/` و`docs/promotional/`).
- **تصريح أمانة البيئة:** لا يوجد مجلد `.git` محلي في بيئة العمل (`HAS_GIT = False`)، لذا جرى فحص الملفات الفعلية على القرص دون التحقق من مستودع GitHub البعيد.

---

## 1. ملخص أوجه القصور الجوهرية في التنفيذ الحالي (`P1` / `P1.1` / `P2`)

رغم أن كود `P1` و`P1.1` و`P2` نظيف برمجياً ويحقق اختبارات `29/29` و`lintDebug` بصفر أخطاء، إلا أنه بُني وفق الرؤية القديمة (**كتالوج ترويجي**) وتظهر فيه **7 فجوات جوهرية** تمنع الصيدلي من الشعور بأنه داخل نظام متكامل:

| # | الفجوة | الدليل الفعلي من الكود المفحوص | الأثر على تجربة الصيدلي |
|---|---|---|---|
| **G-01** | **عزل كامل للحالة بين الأقسام (`Zero Cross-Module Reactivity`)** | تحتوي شاشات `P2` الخمس على **`23` موضع `rememberSaveable` و`28` موضع `mutableStateOf` محلية** دون أي `Store` أو `ViewModel` مشترك للعمليات. | استلام `PO-2026-104` في المشتريات لا يضيف أي كمية للمخزون؛ وإضافة أصناف للسلة في `POS` لا تحجز أو تخصم من الدفعات؛ ومراجعة تنبيه في الإدارة لا تزيل التنبيه عالمياً. |
| **G-02** | **غياب إطار النظام الموحد (`Workspace Shell`)** | `PharmaApp.kt` (`190` سطراً) + `AppDestination.kt` (`75` سطراً) يقدّمان 4 تبويبات تسويقية (`الرئيسية، استكشف، الفوائد، عن المشروع`) دون شريط علوي (`Top Bar`) أو بحث شامل أو جرس إشعارات أو قائمة أقسام عشرة ثابتة. | يبدو التطبيق ككتيّب استكشاف تسويقي، لا كنظام صيدلاني يعمل فيه المستخدم. |
| **G-03** | **الإفراط في البطاقات المتكررة (`Card Overload`)** | إحصاء استدعاءات `PharmaCard(` الفعلي في `presentation/showcase/`: `InventoryBatchesShowcaseScreen = 7`، `PosShowcaseScreen = 5`، `AboutScreen = 5`، `PurchasingSuppliersShowcaseScreen = 4`، `SectionPreviewScreen = 4`، `PharmacyAdminShowcaseScreen = 3` (بخلاف `Surface` الداخلية). | جميع الشاشات تبدو بصرياً كقائمة بطاقات مكدسة رأسياً داخل `LazyColumn` بدل جداول احترافية، وأعمدة `POS` مقسمة، وأسطح فواتير رسمية. |
| **G-04** | **تناقض الأرقام الكلية مع القوائم الفعلية** | `ShowcaseDemoDataSource.kt` يعرض `1,420 صنف` و`96 دفعة قريبة الانتهاء` و`18 مورداً` و`10.2M د.ع` (ومكتوبة أيضاً نصياً داخل `PharmacyAdminShowcaseScreen.kt:124–125` و`PhaseP2DemoDataSource.kt:33,57`)، بينما تحتوي `PhaseP2DemoDataSource.kt` فعلياً على **`10` أدوية و`8` دفعات (`2` قريبتان) و`4` موردين و`3` أوامر شراء**. | يفقد الصيدلي الإحساس بالواقعية عندما يقرأ تنبيهاً عن `96` دفعة ثم يفتح الجدول فيجد `2` فقط. |
| **G-05** | **الأقسام 6–10 ما زالت معاينات نصية** | `PharmaNavHost.kt:79–108` يوجّه `sec_06..sec_10` إلى `SectionPreviewScreen.kt` (`401` سطر) ذات `4` بطاقات سردية. | نصف النظام الموعود لا يمكن تجربته تفاعلياً بعد. |
| **G-06** | **تقييد عرض الشاشات الواسعة (`maxContentWidth = 840.dp`)** | `Spacing.kt:23` يفرض `maxContentWidth = 840.dp` وتُطبّقه الشاشات كافة. | يضيّق المساحة على الأجهزة اللوحية ويمنع عرض جداول متعددة الأعمدة أو واجهة `POS` مقسمة (`60% / 40%`) بشكل مريح. |
| **G-07** | **تضخّم أحجام عدة ملفات UI وغياب الطبقة الموحدة للمحاكاة** | 6 ملفات تجاوزت حاجز `500` سطر: `PromotionalHomeScreen.kt (587)`، `ShowcaseComponents.kt (586)`، `PosShowcaseScreen.kt (581)`، `MedicinesShowcaseScreen.kt (546)`، `PurchasingSuppliersShowcaseScreen.kt (536)`، `InventoryBatchesShowcaseScreen.kt (503)`. | تصعب الصيانة والتوسيع نحو 10 وحدات مترابطة دون تفكيك منطقي. |

**فجوات ثانوية إضافية:**
- `ShowcaseDemoDataSource.kt` (`roadmapPhases`) ما زال يوسم `P1` بأنها `isCurrent = true`.
- لا توجد أرقام مجدولة (`fontFeatureSettings = "tnum"`) في `Type.kt` لمحاذاة الأرقام المالية والكميات داخل الجداول.
- لا يوجد `ModalBottomSheet` أو نموذج إضافة/تحرير إلا في شاشة الأدوية (`MedicinesShowcaseScreen.kt` — `BottomSheet=2`).
- لا يوجد زر `إعادة ضبط بيانات المحاكاة` (الموجود في `AboutScreen` يعيد فقط سجل الأقسام المزورة `exploredSectionIds`، ولا يعيد أي حالة تشغيلية).

---

## 2. تصنيف جميع مكونات المشروع الحالي (`A / B / C / D`)

### الفئة (A): مكونات جيدة يُعاد استخدامها كما هي (أو بتوسعة طفيفة)

| المسار / المكوّن | سبب الاحتفاظ وإعادة الاستخدام |
|---|---|
| `designsystem/theme/Color.kt`, `Shape.kt`, `Theme.kt` | هوية بصرية صيدلانية ممتازة (`#0F5132`، وضع داكن كامل، `RTL` إجباري، تباين واضح، ألوان حالة دلالية). |
| `res/font/cairo.ttf`, `res/font/ibm_plex_sans_arabic.ttf` | خطوط عربية محلية 100% دون إنترنت، خالية من الاعتماد الخارجي. |
| `domain/showcase/ShowcaseDemoCalculators.kt` (`151` سطراً) | **أفضل قطعة منطق في `P2`:** دوال نقية حتمية (`convertPacks`, `selectFefoEligibleBatches`, `simulateFefoPick`, `allocateSplitTender`, `allocateProportionalRefund` بـ `BigInteger` Largest Remainder، `effectiveUnitCostAfterFoc`, `formatIqd`). تُنقل/تُوسّع مباشرةً داخل محرك المحاكاة الجديد! |
| `data/showcase/DataStoreShowcasePreferencesRepository.kt` (`83` سطراً) | معزول ونظيف ويخزّن تفضيلات الواجهة الخفيفة فقط (`pharma_showcase_prefs`). **يُحتفظ به دون تغيير** ليبقى التخزين المحلي منفصلاً عن بيانات المحاكاة. |
| `AndroidManifest.xml` + `res/xml/backup_rules.xml` + `res/xml/data_extraction_rules.xml` | مخرجات **Phase P1.1**: `allowBackup="false"` وقواعد `exclude-all` لـ Android 6–11 و12+، وخلو تام من `INTERNET`. **تُحمى بالكامل دون مساس.** |
| `app/build.gradle.kts` & `gradle/libs.versions.toml` | التبعيات الحالية (`Compose`, `Navigation Compose`, `DataStore`, `Coroutines`, `Robolectric`) كافية تماماً للنسخة الجديدة؛ **لا حاجة لأي مكتبة جديدة!** |
| `database/*` + `app/schemas/.../1.json` | قاعدة `PharmaDatabase` (`system_metadata` فقط). **تبقى مجمّدة كما هي** التزاماً بقاعدة عدم تحويل `Room` لقاعدة تشغيلية. |
| `core/components/StatusBadge.kt`, `PharmaCard.kt`, `FoundationRows.kt`, `SectionHeader.kt` | مكونات ذرّية نظيفة تُستخدم **عند الحاجة فقط** (مثل مؤشرات `KPI` وشارات الحالة)، وليس لترصيص كل شاشة. |
| `presentation/showcase/modules/ModuleShowcaseChrome.kt` (`MedicinePackageBadge` فقط) | رسوم `Canvas` للعبوات الدوائية (`BOX/BOTTLE/SYRUP/DROPS/TUBE`) خفيفة وجميلة وتُثري دليل الأدوية و`POS` دون تضخيم APK. |
| `core/components/ShowcaseComponents.kt` (جزئياً: `sectionIconFor`, `showcaseToneColors`, `DemoDataBanner`) | أيقونات الأقسام العشرة وتنسيق الألوان الدلالية وشارة `DEMO` قابلة لإعادة الاستخدام المباشر بعد فصلها عن مكونات البطاقات التسويقية. |
| `LocalBackupAndPersistenceRobolectricTest.kt`, `AppStartupApi29RobolectricTest.kt`, `AppStartupApi36RobolectricTest.kt`, `PhaseP2CalculatorsUnitTest.kt` | اختبارات قوية تحمي `P1.1` والتوافق مع `API 29` و`API 36` ومنطق الحسابات النقي؛ تُحفظ وتُبنى عليها اختبارات المحاكاة الجديدة. |

---

### الفئة (B): مكونات تحتاج إلى تعديل أو إعادة تصميم

| المسار / المكوّن | نوع التعديل المطلوب |
|---|---|
| `designsystem/theme/Spacing.kt` & `Type.kt` | إضافة `maxWorkspaceWidth = 1440.dp` (بدل حبس الكل في `840.dp`)، وتفعيل `fontFeatureSettings = "tnum"` للأرقام المجدولة في الجداول والفواتير. |
| `core/di/AppContainer.kt` (`48` سطراً) | إضافة مثيل **`simulationStore: SimulationStore`** (حقن يدوي بسيط بالتصميم نفسه؛ لا حاجة لـ `Hilt`). |
| `navigation/AppDestination.kt` & `PharmaNavHost.kt` | استبدال الوجهات التسويقية الـ `4` بالوجهات التشغيلية للأقسام العشرة + مسار ثانوي `guide` لصفحتي الفوائد وعن المشروع. |
| `presentation/PharmaApp.kt` (`190` سطراً) | ترقيتها إلى **`WorkspaceShell`** تضيف الشريط العلوي الموحد (`TopUtilityBar`)، درج الأقسام العشرة (`Compact`)، `NavigationRail` (`Medium`)، و`Persistent Collapsible Sidebar` (`Expanded`). |
| `domain/model/PhaseP2Models.kt` (`197` سطراً) | توسيعه إلى نماذج `SimulationState` موحدة تضيف `stockMovements`, `invoices`, `saleReturns`, `prescriptions`, `financialEntries`, `shifts`, `archivedDocuments`, `officeTasks`. |
| `data/showcase/PhaseP2DemoDataSource.kt` (`590` سطراً) | تحويله إلى `SimulationSeedData` متسق الأرقام (كل `KPI` يُشتق من القوائم الفعلية بدلاً من أرقام كبرى غير متطابقة) مع توسيعه ليغطي الأقسام `6–10`. |
| `presentation/showcase/ShowcaseViewModel.kt` (`105` سطور) | الإبقاء على مسؤوليته في `DataStore` (المظهر، التقدم، إعادة الجولة) وربط شاشة الإعدادات بـ `SimulationViewModel` (أو `SimulationStore`). |
| الشاشات الخمس في `presentation/showcase/modules/*` | **إعادة بناء هيكلي** مع الحفاظ على أفكارها الجيدة (مصفوفة الأدوار، `FEFO`، `POS` مجزأ، مرتجع نسبي، `FOC`) ولكن عبر: (1) الربط بـ `SimulationStore`، (2) استبدال تكرار البطاقات بجداول احترافية وأسطح فواتير و`Master-Detail` ونماذج إدخال، (3) تقسيم كل شاشة لأجزاء أصغر من `350` سطراً. |
| `presentation/showcase/benefits/BenefitsScreen.kt` & `about/AboutScreen.kt` | دمجهما أو نقلهما كوجهتين ثانويتين تحت **`دليل النظام والقيمة`** تُفتحان من قائمة `DEMO` / تذييل الشريط الجانبي دون مزاحمة التنقل الرئيسي. |
| `ShowcaseRobolectricTest.kt` & `PhaseP2ShowcaseRobolectricTest.kt` | تحديثهما لمطابقة الهيكل التشغيلي الجديد (`WorkspaceShell` + `SimulationStore`) واختبار الترابط الحقيقي بين الأقسام. |

---

### الفئة (C): مكونات يمكن الاستغناء عنها أو إرجاؤها خارج المسار الرئيسي

| المسار / المكوّن | القرار والتبرير |
|---|---|
| `presentation/showcase/explorer/SectionPreviewScreen.kt` (`401` سطر) | **يُستغنى عنها** بمجرد بناء الشاشات التفاعلية للأقسام `6–10`؛ لم يعد هناك مبرر لصفحة سردية ساكنة. |
| `presentation/showcase/explorer/SystemExplorerScreen.kt` (`213` سطراً) | **يُستعاض عنها** بقائمة التنقل التشغيلية للأقسام العشرة (الدرج/الشريط الجانبي) وبشاشة «كل الأقسام» الخفيفة على الهاتف إن لزم، مع الاحتفاظ بمؤشر التقدم كعنصر ثانوي في `دليل المحاكاة`. |
| `presentation/showcase/home/PromotionalHomeScreen.kt` (`587` سطراً) | **تُستبدل** كشاشة بداية بـ **`AdminDashboardScreen` (`sec_01`)** التشغيلية الحية (يمكن نقل فكرة `Hero` المختصر كبطاقة ترحيب قابلة للإغلاق لأول زيارة فقط). |
| `data/showcase/ShowcaseDemoDataSource.kt` (الأرقام الكلية الصلبة `1,420`/`96`/`48.6M`) | **تُزال الأرقام الصلبة المتناقضة** ويُحتفظ فقط بالنصوص المرجعية لفوائد النظام والجمهور المستهدف داخل `GuideDataSource` (ويُحدَّث `roadmapPhases` إن أُبقيت). |
| `core/components/ShowcaseComponents.kt` (`SectionExplorerCard`, `ShowcaseHighlightChip`) | تُستبدل بأنماط عناصر القائمة التشغيلية؛ ويبقى تفكيك الملف لتخفيض حجمه عن `586` سطراً. |
| `presentation/home/HomeScreen.kt`, `system/SystemInfoScreen.kt`, `identity/DesignIdentityScreen.kt` | **شاشات تأسيسية قديمة غير مرتبطة بمسار التنقل الحالي:** تبقى محفوظة دون تعديل أو حذف في المرحلة الحالية (مذكورة في اختبارات التأسيس `FoundationRobolectricTest`) حتى يقرر المالك إزالتها أو إتاحة `SystemInfoScreen` كمرجع تقني مخفي. |

---

### الفئة (D): مكونات جديدة يجب بناؤها من الصفر

| المجموعة | المكونات المطلوبة |
|---|---|
| **محرك المحاكاة (`simulation/engine/`)** | `SimulationState`, `SimulationStore`, `SimulationReducer`, `SimulationSelectors` (حسابات مشتقة فورية: الأرصدة، `COGS`، الصندوق المتوقع، ذمم الموردين، التنبيهات الحية، البحث الشامل، والتحليلات). |
| **إطار النظام (`ui/shell/`)** | `WorkspaceShell`, `TopUtilityBar`, `WorkspaceSidebar` (مجموعات الأقسام العشرة + طي/توسيع)، `CompactModulesDrawer`, `GlobalCommandSearchSheet`, `NotificationsCenterPanel`, `SimulationControlSheet` (`Reset Demo` + المظهر + الجولة الإرشادية + عن المحاكاة), `GuidedTourRibbon`. |
| **مكونات برامج الأعمال (`ui/components/`)** | `PharmaDataTable` (رأس ثابت + فرز + تخطيط متجاوب `Expanded Table / Compact Dense Row`)، `TableToolbar` (بحث + مرشحات + فرز + زر إجراء أساسي)، `MasterDetailSplit`, `DocumentPreviewSurface` (للفاتورة/المرتجع/PO/GRN/الوصفة/المحاضر مع ختم تجريبي)، `CompactKpiStrip`, `InteractiveCanvasCharts` (أعمدة مع `Tooltip` + `Donut` + خط اتجاه)، `WorkflowStepper`، و`StructuredFormDialog`. |
| **نماذج العمليات التفاعلية** | `CreateMedicineDialog`, `CreatePurchaseOrderDialog`, `ReceiveGrnDialog`, `BatchQuarantineDialog`, `StockAdjustmentDialog`, `PosCheckoutSheet`, `CreatePrescriptionDialog`, `RecordServiceDialog`, `BlindCashCountDialog`, `RecordPaymentDialog`, `TemplateDocDialog`. |
| **الأقسام الخمسة الجديدة (`6–10`)** | `PrescriptionsWorkspaceScreen`, `FinanceWorkspaceScreen`, `StaffShiftsWorkspaceScreen`, `DigitalOfficeWorkspaceScreen`, `AnalyticsWorkspaceScreen`. |
| **دليل المحاكاة الثانوي** | `SimulationGuideScreen` (تضم بإيجاز: فوائد النظام + حدود الوضع التجريبي + إعدادات المظهر + إعادة الجولة). |

---

## 3. ملخص الموازنة الهندسية
- **نسبة إعادة الاستخدام الفعلي:** ~**40%** من البنية التحتية (الهوية البصرية، الخطوط المحلية، `ShowcaseDemoCalculators`، `DataStore`، قواعد النسخ الاحتياطي `P1.1`، `Room` المجمّد، أشكال العبوات `Canvas`، والاختبارات التأسيسية).
- **الاستثمار الجديد الأساسي:** بناء `SimulationStore` + `WorkspaceShell` + مكتبة مكونات الأعمال (`DataTable` / `MasterDetail` / `DocumentPreview`) + إكمال الأقسام `6–10`، مع **صفر مكتبات خارجية جديدة** وصفر مخاطرة على الأذونات أو النسخ الاحتياطي.
