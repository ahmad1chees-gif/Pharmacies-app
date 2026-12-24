# تقرير تنفيذ Phase G3-F2.1 — التنقل السياقي (Contextual Navigation)

**التاريخ:** 2026-12-24  
**الحالة:** مكتمل ومُتحقق منه محلياً (Robolectric JVM + Lint + AssembleDebug)  
**المرجع التصميمي المعتمد:** `docs/promotional/experience/g3-fixes/G3_F2_CONTEXTUAL_NAVIGATION_DESIGN.md`  
**القيود:** دون Navigation Compose، ودون مكتبات جديدة، ودون أي تعديل على محرك المحاكاة أو Room أو Schema أو SeedData أو قواعد FEFO/المبيعات/المرتجعات.

---

## 1. ملخص التنفيذ وعقد التنقل

تم تطوير عقد التنقل السياقي داخل طبقة الواجهة فقط:

- إضافة `WorkspaceEntityType` (`MEDICINE`, `BATCH`, `PURCHASE_ORDER`, `SUPPLIER`, `GOODS_RECEIPT`, `INVOICE`, `SALE_RETURN`) مع `fromWireKey` للحفاظ على توافق المفاتيح الحالية.
- تطوير `WorkspaceNavRequest` بحقلَي `entityType: WorkspaceEntityType?` و`sourceModule: WorkspaceModule?` مع الحفاظ على الاستهلاك مرة واحدة لكل `requestId`.
- حفظ واستعادة `pendingNavRequest` عبر `WorkspaceNavRequestSaver` داخل `WorkspaceShell` باستخدام `rememberSaveable` وبصيغة `ArrayList<String>` آمنة للـ Bundle (مطابقة لسلوك `listSaver`).
- إضافة شريط العودة السياقي القابل للإخفاء `ContextualOriginBar` (`contextual_origin_bar`, `ctx_return_button`, `ctx_return_dismiss`) واستخدام `returnToSource` في `WorkspaceShell` لتجنب حلقات الذهاب والإياب (Ping-Pong) مع الحفاظ على ترتيب `BackHandler` وسلوك `SaveableStateHolder`.
- التعامل الآمن مع الكيانات غير الموجودة: إظهار شريط تنبيه واضح واستهلاك `requestId` مرة واحدة دون تعليق التنقل.

---

## 2. المسارات الستة المنفذة

| # | المسار | السلوك المنفّذ | حفظ السياق والعودة |
|---|---|---|---|
| 1 | `PO → GRN → Received Batch` | عرض مستندات `GRN` المرتبطة داخل `PoDetailPanel` (`po_open_grn_{grnId}`)، ثم تمييز المستند في تبويب `GRN` مع رابط كل دفعة (`grn_open_batch_{batchId}`) يفتح الدفعة الدقيقة في `Inventory` | شريط `ContextualOriginBar` للعودة إلى `Purchasing` مع حفظ التحديد |
| 2 | `Customer Return → Quarantined Batch` | تحويل صفوف `state.saleReturns` في `PosInvoicesReturnsSection` إلى صفوف قابلة للنقر (`pos_ret_row_{returnNumber}`) تفتح ورقة تفاصيل المرتجع (`pos_return_detail_sheet`) وبها رابط الدفعة المعزولة الدقيقة (`pos_ret_open_batch_{quarantineBatchId}`) مع إعادة `statusFilter` إلى `ALL` | شريط `ContextualOriginBar` للعودة إلى `POS`، مع عرض ملاحظة عدم أهلية الصرف FEFO للدفعة المعزولة |
| 3 | `POS ↔ Medicines` | روابط معلومات الدواء (`pos_med_info_{medId}`, `pos_cart_med_{medId}`, `pos_inv_open_med_{medId}`)، وفي المقابل زر `"عرض في نقطة البيع"` (`med_open_in_pos_button`) يركّز الدواء (`focusedMedicineId`) عبر `pos_focused_med_chip` دون إضافته للسلة | لا يتم مسح بحث `POS` المحفوظ، ويبقى `onQuickAddToPos` إجراءً صريحاً منفصلاً |
| 4 | `POS ↔ Inventory` | روابط الدفعات في الكتالوج والسلة والفواتير (`pos_med_inv_{medId}`, `pos_cart_inv_{medId}`, `pos_inv_open_batch_{batchId}`)؛ وزر `"نقطة البيع"` داخل `BatchDetailPanel` (`inv_open_pos_button`) | **إصلاح `G3E-012`:** التصفية الدقيقة حسب `filterMedicineId == batch.medicineId` عبر شريحة `inv_med_filter_chip` بدلاً من المطابقة الجزئية لـ `tradeName` |
| 5 | `Inventory → Medicine Details` | زر `"تفاصيل الدواء"` داخل `BatchDetailPanel` (`inv_open_medicine_button`) يفتح الدواء الدقيق في قسم الأدوية مع تنبيه `med_hidden_by_filter_banner` إذا كان مخفياً بالتصفية الحالية | شريط `ContextualOriginBar` للعودة إلى `Inventory` مع حفظ الدفعة والتصفية |
| 6 | `Medicine Details → POS` | زر `"عرض في نقطة البيع"` (`med_open_in_pos_button`) مفعّل دائماً حتى عند رصيد بيع `0` ولا ينفذ أي عملية إضافة للسلة أو تعديل للمخزون | يركّز الدواء في `POS` مع شريط العودة إلى `Medicines` |

---

## 3. الملفات المضافة والمعدلة

### ملفات مضافة
- `app/src/main/java/com/example/ui/components/ContextualOriginBar.kt`
- `app/src/test/java/com/example/ui/PhaseG3F2ContextualNavigationRobolectricTest.kt`
- `docs/promotional/experience/g3-fixes/G3_F2_1_IMPLEMENTATION_REPORT.md`

### ملفات معدلة
- `app/src/main/java/com/example/ui/navigation/WorkspaceNavTarget.kt`
- `app/src/main/java/com/example/ui/shell/WorkspaceOverlays.kt`
- `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt`
- `app/src/main/java/com/example/ui/modules/inventory/InventoryWorkspaceScreen.kt`
- `app/src/main/java/com/example/ui/modules/medicines/MedicinesWorkspaceScreen.kt`
- `app/src/main/java/com/example/ui/modules/medicines/MedicineDetailAndEditor.kt`
- `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt`
- `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt`
- `app/src/main/java/com/example/ui/modules/purchasing/PurchasingVisualComponents.kt`
- `app/src/main/java/com/example/ui/modules/pos/PosWorkspaceScreen.kt`
- `app/src/main/java/com/example/ui/modules/pos/PosCartCheckoutPanel.kt`
- `app/src/main/java/com/example/ui/modules/pos/PosInvoicesReturnsSection.kt`

---

## 4. نتائج التحقق الفعلي (الاختبارات وLint والبناء)

### أ) الاختبارات المحلية (Unit + Robolectric JVM)
بسبب مهلة البث (~6 دقائق) عند تشغيل الحزمة الكاملة دفعة واحدة، تم تشغيل جميع فئات الاختبار الـ 33 على 4 دفعات متتالية:

| الدفعة | النطاق | الفئات | الاختبارات | فشل | أخطاء | متخطى |
|---|---|---|---|---|---|---|
| الدفعة 1 | `PhaseG3A/B/C/D`, `PhaseG3F1`, `PhaseG3F12`, `PhaseG3F2` | 7 | 37 | 0 | 0 | 0 |
| الدفعة 2 | `PhaseV42`, `PhaseR3/R4/R5`, `WorkspaceShell`, `WorkspaceShellApi29` | 6 | 33 | 0 | 0 | 0 |
| الدفعة 3 | `simulation.*`, `AppDestination`, `ExampleUnit`, `PhaseP2Calc`, `PhaseG2`, `PhaseV1/V2/V3` | 13 | 68 | 0 | 0 | 0 |
| الدفعة 4 | `AppStartupApi29/36`, `ExampleRobolectric`, `Foundation`, `LocalBackup`, `PhaseP2Showcase`, `Showcase` | 7 | 21 | 0 | 0 | 0 |
| **الإجمالي** | **جميع فئات الاختبار في المشروع** | **33** | **159** | **0** | **0** | **0** |

> ملاحظة: بعد إصلاح 4 أخطاء Lint داخل ملف الاختبار الجديد `PhaseG3F2ContextualNavigationRobolectricTest.kt` (`remember` و`collectAsState`)، أُعيد تشغيل الفئة نفسها ونجحت بالكامل (`7/7` في 30 ثانية). كما نُقل شريط `pos_return_quarantine_banner` أعلى ورقة المرتجع في `PosInvoicesReturnsSection.kt` ليبقى ظاهراً فوراً دون تمرير فوق روابط الدفعات.

### ب) فحص Android Lint (`:app:lintDebug`)
- النتيجة: **`BUILD SUCCESSFUL`** (8 ثوانٍ)
- الأخطاء: **`0 errors`**
- التحذيرات: **`52 warnings`** (صفر تحذيرات أو أخطاء في الملفات الـ 13 الإنتاجية المعدّلة).

### ج) بناء الحزمة (`:app:assembleDebug`)
- النتيجة: **`BUILD SUCCESSFUL`** (UP-TO-DATE من آخر ترجمة بعد تعديل `PosInvoicesReturnsSection.kt`)
- المسار: `app/build/outputs/apk/debug/app-debug.apk`
- الحجم: **`23,566,714` بايت (`22.47 MiB`)**
- بصمة SHA-256: `98b1fd70d20e2ef6e1474f3bfa8bbe2a27d15dfac9167fa2039f139c9c673721`

---

## 5. إثبات عدم تغيير المحرك وRoom وSeedData وGradle (SHA-256)

تمت مقارنة بصمات SHA-256 لجميع الملفات المحمية الـ 20 قبل التعديل وبعده:

| الملف | SHA-256 | الحالة |
|---|---|---|
| `app/src/main/AndroidManifest.xml` | `e802d495784d83e4d6686782bee10b06407781524bc486098549314a2a39b183` | لم يتغير |
| `app/build.gradle.kts` | `2622999ccf19940f4a6fa1ac5526f95e6c20d3d91a967b8f6afa153d3e3aa1e4` | لم يتغير |
| `gradle/libs.versions.toml` | `18b622cd99b207e60c1289b3884e906a0e038c700cde9fa089047cea72bf50b6` | لم يتغير |
| `app/schemas/com.example.database.PharmaDatabase/1.json` | `5af15cf0d282a12c9c292af1a199d773c3ef5b4242209a1c276ea30b7fa4d443` | لم يتغير (طابع زمني سابق `09:25:30`) |
| `app/src/main/java/com/example/simulation/model/SimulationModels.kt` | `8e0afd08e98f3c68bef56d94fe75622ba5edb51b6c2e849f51665dc8cfb8445d` | لم يتغير |
| `app/src/main/java/com/example/simulation/action/SimulationAction.kt` | `ed09d29e8da6fee8705562591adacd62ae4e7986f9ad75c03e64966e33146e47` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationStore.kt` | `39a62463aaed53e3635099028d9115053a3a108906ba0b648e68f7b618d539cb` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationReducer.kt` | `80bdd039cefd54f4386deed3b736030c9292ea37a484e8bfc403783e7cefb660` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationTradeHandlers.kt` | `9659039a4d5c53aeaefc58eb55f0196101bdbfebe851b039cb077c7c78484892` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationClinicalFinanceHandlers.kt` | `e72828ce91b046046bdbb7ac98e7364a96d63ba610d62040b7f99ed740831565` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationSelectors.kt` | `1fce94933da51833c2a90eecb8eef7e3ede1c2a3384a3c1d0cf70fdc8584a5f7` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationR4Selectors.kt` | `aeb149b070c71c9a22895d8efd17fe6521a1e7e77431f8eaf91dc2b5736670c3` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationR5Selectors.kt` | `eae29ad5ef8ceddc3ee76cd656f6e61ff3e20012e1b41049bfa549ba1fac65b4` | لم يتغير |
| `app/src/main/java/com/example/simulation/calc/SimulationCalculators.kt` | `8a52c54bdd62913c946bc0b024e1b5b8cd2479f340e034f03ade6530a8b12bda` | لم يتغير |
| `app/src/main/java/com/example/simulation/seed/SimulationSeedData.kt` | `663fec1c50ed7dda3179744edb51df0c2d715e7eb3ce631649715e3b930183b1` | لم يتغير |
| `app/src/main/java/com/example/database/DatabaseProvider.kt` | `2cf73b9d841ca9c6985fb71782e98c46d73cb2c6142f5e8e9e26077b4a5e4a7b` | لم يتغير |
| `app/src/main/java/com/example/database/PharmaDatabase.kt` | `e4955b8970449628dad2eebbfb4a90ac0b4c485f61423d4fc214c3d855a71aa8` | لم يتغير |
| `app/src/main/java/com/example/database/migration/DatabaseMigrations.kt` | `e961f887e89184df12eee5ef811ba42d8905f233fba25a51688892abd909f3a7` | لم يتغير |
| `app/src/main/res/xml/backup_rules.xml` | `cd0fb6d821ee11b5d124c4d04c8cc20a201d60a6fc1980825406e31f6c8b4e35` | لم يتغير |
| `app/src/main/res/xml/data_extraction_rules.xml` | `367afee69b0f71a491c31ddaa51b9dd15bb54f79d0311c00b0d1e9f9728f8f82` | لم يتغير |

---

## 6. القيود البيئية والعناصر المؤجلة

- **البيئة:** لا يتوفر جهاز Android فعلي أو محاكي أو `adb`؛ جميع التحققات أُجريت عبر اختبارات JVM / Robolectric المحلية فقط.
- **Git:** لا يوجد مستودع Git مهيأ (`.git` غير موجود)؛ لم يُنشأ أي commit محلي ولم يُنفّذ أي push.
- **تحذير سابق غير مرتبط:** تحذير Kotlin في `PurchasingDetailPanels.kt:384` (`Unnecessary safe call` على `onPayInvoice`) سابق من `G3-F1.2` وتُرك كما هو التزاماً بنطاق التغيير.
- **عناصر مؤجلة وفق `G3-F2.0` (لم تُنفذ هنا):** تحديد مورد تلقائياً عند `entityType == SUPPLIER`، روابط `sourceGrnId` العكسية من الدفعة إلى `GRN`، إدراج `GRN`/`Return` في البحث الشامل، روابط الأدوية في `StockMovementsSection`.

---

## 7. رسالة Commit المقترحة (غير منفذة لعدم توفر مستودع Git)

`feat(ui): implement contextual cross-module navigation for G3-F2.1`
