# Phase G3-F3.2 — تقرير التحقق من الاستجابة والوضعين الداكن والفاتح

**النوع:** TEST-FOCUSED | CONTROLLED IMPLEMENTATION
**الحالة:** مكتملة وجاهزة للمراجعة والاعتماد. **لم تبدأ مرحلة `G4` أو أي إعادة تصميم شاملة بانتظار المراجعة.**

---

## 1. مصفوفة الأحجام والأوضاع التي جرى التحقق منها

تغطي المصفوفة المشتركة بين الاختبارات القائمة سابقاً والاختبار الجديد **`PhaseG3F32ResponsiveThemeRobolectricTest`** جميع نقاط العرض المطلوبة للأقسام التشغيلية الأربعة (`POS`, `Inventory`, `Medicines`, `Purchasing`):

| العرض | فاتح (`Light`) | داكن (`Dark`) | طبيعة التحقق |
|---|---|---|---|
| **`360dp`** (هاتف صغير) | مغطى سابقاً (`PhaseG3A–D`, `G3-F3.1`) | **مغطى حديثاً (`G3-F3.2`: 4 اختبارات)** | وضع `Compact` أحادي اللوحة، شريط السلة السفلي، الدفع المجزأ داخل `ModalBottomSheet`، تفاصيل الدفعة/الدواء/البدائل/الطلب/المورد، حدود العرض `[0..360]dp`، أهداف لمس `>= 48dp`، وعدم التداخل |
| **`768dp`** (جهاز متوسط) | **مغطى حديثاً (`G3-F3.2`: اختبار `POS` انتقالي)** | مغطى سابقاً (`PhaseG3A–D`) | التحول إلى `Split` عند `>= 720dp` مع إبقاء صفوف الجدول مدمجة داخل اللوحة الفرعية (`< 600dp`) دون تداخل |
| **`1024dp`** (جهاز لوحي) | مغطى سابقاً (`PhaseG3A–D`, `G3-F1/F1.2/F2/F3.1`) | **مغطى حديثاً (`G3-F3.2`: 4 اختبارات)** | `MasterDetailPane` جنباً إلى جنب، `POS` المنقسم مع الدفع المجزأ، وعدم قص أو تداخل |
| **`1440dp`** (شاشة واسعة) | **مغطى حديثاً (`G3-F3.2`: 4 اختبارات)** | **مغطى حديثاً (`G3-F3.2`: 4 اختبارات)** | احترام `maxWorkspaceWidth = 1440.dp`، تفعيل شبكة الأعمدة الكاملة في `PharmaDataTable` (`>= 600dp` للحاوية الفرعية)، وتحول حقول الدفع المجزأ إلى صف أفقي (`>= 520dp`) |

*(إضافةً إلى اختبار مباشر لنسب تباين WCAG AA لرموز الألوان في الوضعين الفاتح والداكن = **18 اختباراً جديداً**.)*

---

## 2. الأقسام والمكونات التي جرى التحقق منها

### نقاط التحول التصميمية (`BoxWithConstraints`)
- **`PharmaDataTable` (`>= 600dp` للحاوية الفعلية):**
  - في `POS` (`masterWeight = 0.56f`): عند `768dp` و`1024dp` يبقى عرض لوحة الكتالوج `< 600dp` فتُعرض صفوف مدمجة غير مزاحمة؛ وعند `1440dp` يتجاوز العرض `600dp` فتظهر ترويسة الأعمدة الكاملة (`السعر` وغيرها).
  - في `Inventory` (`masterWeight = 0.58f`): تتبع نفس القاعدة (`الدفعة / الصنف` تظهر فقط عند `>= 600dp` للوحة الفرعية، أي عند `1440dp`).
- **`MasterDetailPane` و`PosWorkspaceScreen` (`>= 720dp`):** الانتقال الصحيح من لوحة واحدة (`360dp`) إلى عرض منقسم (`768dp`, `1024dp`, `1440dp`) دون تداخل بين لوحة القائمة ولوحة التفاصيل/السلة.
- **`PosCartCheckoutPanel` لحقول الدفع المجزأ (`>= 520dp`):** عمود متراص عند `360dp`/`768dp`/`1024dp` وصف أفقي عند `1440dp`.
- **اتجاه العرض والألوان:** التحقق البرمجي من `LocalLayoutDirection == LayoutDirection.Rtl`، ومن انخفاض سطوع سطح الوضع الداكن (`luminance < 0.05`) وارتفاع سطوع النص الأساسي (`> 0.70`) وعكس ذلك في الوضع الفاتح (`surface > 0.85`, `onSurface < 0.05`). كما تأكد خلو جميع الأقسام الأربعة ومكوّنات `ui/components/` من أي ألوان `Color(0x...)` أو `Color.White/Black/Gray` مكتوبة يدوياً.

### الأقسام الأربعة
- **`POS`:** البحث، شريط السلة المدمج/المنقسم، فتح السلة، `pos_pay_SPLIT`، حقول النقد/البطاقة/الذمم (`>= 48dp`، داخل الحدود، بدون تداخل)، زر التوازن التلقائي، وزر إتمام البيع.
- **`Inventory`:** جدول/صفوف الدفعات، فتح تفاصيل الدفعة، أزرار الحجر/التالف وروابط الدواء و`POS` (`>= 48dp`، داخل الحدود، بدون تداخل).
- **`Medicines`:** البحث، زر الإضافة، فتح تفاصيل الدواء ذي البدائل، أزرار التعديل والمخزون وفتح في `POS` والإضافة السريعة (`>= 48dp`، بدون تداخل)، وقسم `"البدائل الدوائية"`.
- **`Purchasing`:** زر إنشاء الطلب، فتح `PO-2026-099` ومعاينة الفاتورة، تبويب `GRN`، تبويب الموردين، فتح `sup_03` وزر السداد (`>= 48dp`، داخل الحدود، بدون تداخل).

---

## 3. المشكلات المكتشفة والإصلاحات المنفذة

### أ) إصلاح صغير مُنفّذ
- **فجوة `testTag` في وضع الجدول العريض للمخزون (`InventoryWorkspaceScreen.kt:491`):** عند التحقق عند `1440dp` تبيّن أن `inv_batch_row_<batchNumber>` موجود على `compactRowContent` فقط وغائب عن العمود الأول (`الدفعة / الصنف`) في وضع الجدول العريض (`>= 600dp`)، بخلاف بقية الأقسام (`Purchasing`, `Suppliers`, `Medicines`).
  - **الإصلاح:** إضافة `modifier = Modifier.testTag("inv_batch_row_${b.batchNumber}")` فقط على `Column` في العمود الأول (`InventoryWorkspaceScreen.kt:491`) دون أي تغيير بصري أو منطقي.

### ب) ملاحظات تباين ألوان موثقة (لم تُعدّل عالمياً — توصية مستقلة للمراجعة)
أظهر الفحص الحسابي المباشر لـ `Color.kt`:
- **الوضع الداكن:** **15/15** من أزواج الألوان الأساسية والدلالية تحقق **WCAG AA (`>= 4.5:1`)** — بما فيها `Dark textTertiary` (`5.06:1` على السطح و`4.55:1` على `subtleSurface`).
- **الوضع الفاتح:** **12/15** تحقق **WCAG AA (`>= 4.5:1`)**، بينما توجد **3 أزواج سابقة** ضمن نطاق `AA-Large` (`3.0:1–4.49:1`):
  1. `WarningOrange (#B86207)` على `PureWhite (#FFFFFF)`: **`4.39:1`** (قريب جداً من `4.5:1`).
  2. `TextTertiaryLight (#6F807A)` على `PureWhite (#FFFFFF)`: **`4.16:1`**.
  3. `TextTertiaryLight (#6F807A)` على `LightGraySurface (#ECF1EF)`: **`3.65:1`**.
  - **القرار:** لم تُعدّل رموز الهوية اللونية العالمية في هذه المرحلة المحدودة النطاق؛ تُسجل كتوصية اختيارية مستقلة لمراجعة المالك قبل أي تعديل بصري عام (مثلاً تغميق طفيف لـ `TextTertiaryLight` و`WarningOrange` في الوضع الفاتح).

### ج) ملاحظة تغطية غير مكررة
لم تُضف اختبارات مكررة لـ `360dp Light` أو `768dp Dark` أو `1024dp Light` لأنها مغطاة بالفعل في `PhaseG3A/B/C/D` و`G3-F1/F2/F3.1`.

---

## 4. الملفات المعدّلة والمضافة

- **معدّل (1 ملف إنتاجي):** `app/src/main/java/com/example/ui/modules/inventory/InventoryWorkspaceScreen.kt` (إضافة `testTag` واحد في العمود الأول لوضع الجدول العريض).
- **مضاف (1 ملف اختبار):** `app/src/test/java/com/example/ui/PhaseG3F32ResponsiveThemeRobolectricTest.kt` (18 اختباراً تغطي `360dp Dark`, `768dp Light`, `1024dp Dark`, `1440dp Light/Dark` ونسب التباين).
- **مضاف (1 تقرير):** `docs/promotional/experience/g3-fixes/G3_F3_2_RESPONSIVE_THEME_VALIDATION_REPORT.md`.

---

## 5. نتائج الاختبارات و`lintDebug` و`assembleDebug`

### أ) الاختبار المستهدف الجديد (`PhaseG3F32ResponsiveThemeRobolectricTest`)
- النتيجة: **`18/18 PASSED`** (21s) — `0` فشل، `0` أخطاء، `0` متخطاة.

### ب) مجموعة الاختبارات الكاملة الحالية (`:app:testDebugUnitTest` — 4 دفعات متصلة)

| الدفعة | الأصناف | الاختبارات | فشل | أخطاء | متخطاة | الحالة |
|---|---:|---:|---:|---:|---:|---|
| الدفعة 1 (Unit + non-UI Robolectric) | 16 | 59 | 0 | 0 | 0 | `PASSED` |
| الدفعة 2 (`PhaseG2`, `G3A–G3D`) | 5 | 32 | 0 | 0 | 0 | `PASSED` |
| الدفعة 3 (`G3-F1/F2/F3.1/F3.2`, `R3–R5`) | 8 | 51 | 0 | 0 | 0 | `PASSED` |
| الدفعة 4 (`V1–V4.2`, `WorkspaceShell`) | 6 | 40 | 0 | 0 | 0 | `PASSED` |
| **الإجمالي الكلي** | **35** | **182** | **0** | **0** | **0** | **`PASSED`** |

*(الزيادة عن `G3-F3.1` هي `+1` صنف و`+18` اختباراً: `164 + 18 = 182`.)*

### ج) `:app:lintDebug`
- النتيجة: **`BUILD SUCCESSFUL`**.
- الأخطاء: **`0 errors`**.
- التحذيرات: **`52 warnings`** (دون زيادة).
- ملاحظات Lint على الملفين المعدّل/المضاف (`InventoryWorkspaceScreen.kt`, `PhaseG3F32ResponsiveThemeRobolectricTest.kt`): **`0` (`TOUCHED_FILE_LINT_HITS: []`)**.

### د) `:app:assembleDebug`
- النتيجة: **`BUILD SUCCESSFUL`**.
- مسار الحزمة: `app/build/outputs/apk/debug/app-debug.apk`.
- الحجم: **`23,560,815` بايت (`22.47 MiB`)**.
- بصمة **SHA-256**: `7f90bc4d155fbc71a9bb8696cacc2f801f89f8e4e75663b4223c6e8bd703e9b5`.

---

## 6. إثبات عدم تغيير الملفات المحمية (SHA-256)

تطابقت بصمات SHA-256 لجميع الملفات المحمية الـ **20/20** بنسبة 100%:

| الملف | SHA-256 | الحالة |
|---|---|---|
| `app/src/main/AndroidManifest.xml` | `e802d495784d83e4d6686782bee10b06407781524bc486098549314a2a39b183` | لم يتغير |
| `app/build.gradle.kts` | `2622999ccf19940f4a6fa1ac5526f95e6c20d3d91a967b8f6afa153d3e3aa1e4` | لم يتغير |
| `gradle/libs.versions.toml` | `18b622cd99b207e60c1289b3884e906a0e038c700cde9fa089047cea72bf50b6` | لم يتغير |
| `app/schemas/com.example.database.PharmaDatabase/1.json` | `5af15cf0d282a12c9c292af1a199d773c3ef5b4242209a1c276ea30b7fa4d443` | لم يتغير |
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

## 7. حدود التحقق وحالة Git

- **Robolectric ليس بديلاً عن الجهاز الفعلي:** لا يتوفر جهاز Android فعلي أو محاكي أو `adb` في هذه البيئة السحابية؛ اختبارات Robolectric تثبت القياسات، عدم التداخل، الحدود، RTL، نقاط التحول، وعقود الألوان برمجياً على JVM، لكنها **لا تقيس** سلاسة الإطارات، أو الخطوط الفعلية، أو القص البصري الناتج عن إعدادات تكبير خط النظام، أو الذاكرة على أجهزة مثل `Galaxy A7 (2018) / API 29` (`G3E-016`).
- **حالة Git:** مجلد `.git` غير موجود في بيئة العمل الحالية؛ لم يُنشأ Commit محلي ولم يُنفَّذ أي Push.
- **رسالة Commit المقترحة:** `test(ui): add G3-F3.2 responsive and theme validation matrix`

---

## 8. الخطوة التالية

هذا التقرير جاهز للمراجعة والاعتماد. **لم تبدأ مرحلة `G4` أو أي إعادة تصميم شاملة بانتظار موافقتك.**
