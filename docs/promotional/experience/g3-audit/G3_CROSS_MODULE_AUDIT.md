# تدقيق الاتساق والتجربة بين الأقسام التشغيلية الأربعة — Phase G3-E

**نوع المرحلة:** تدقيق هندسي وتجريبي للقراءة فقط (`READ-ONLY AUDIT`)  
**التاريخ:** 2026-12-23  
**الهوية المعتمدة:** *Clinical Depth. Calm Precision.*  
**النطاق:** `POS` — `Inventory` — `Medicines` — `Purchasing`  
**القيود المطبقة:** لم يتم تعديل أي ملف `.kt` أو `.xml` أو `.gradle.kts` أو اختبار؛ لم يتم بدء `Phase G4`؛ لم يتم تنفيذ أي refactoring؛ لم يُدَّعَ أي اختبار على جهاز فعلي أو محاكي.

---

## 1. الملخص التنفيذي

يمتلك مشروع **Pharmaceutical Ecosystem** نواة محاكاة متماسكة وحقيقية (`SimulationStore` / `SimulationSelectors` / `SimulationCalculators`) وخلوّاً كاملاً من أخطاء البناء و`Lint` (`0` Errors، `52` Warnings، `29/29` حزم اختبار، `139/139` اختباراً ناجحاً)، مع التزام واضح بالعمل `Offline-First` (`INTERNET: false`, `allowBackup: false`, `supportsRtl: true`) وثبات `19/19` بصمة `SHA-256` للملفات المحمية.

ومع ذلك، يكشف التدقيق المستقل عبر الأقسام الأربعة عن **فجوات حقيقية في الاتساق البصري والرابط التشغيلي والدقة الدلالية** لا تظهر عند مراجعة كل قسم بمعزل عن غيره:
1. مؤشر **السداد** في المشتريات (`PurchasingWorkspaceScreen.kt:479-483`) قد يظهر "مكتمل" خطأً لكل أوامر المورد بمجرد وجود أي دفعة سابقة للمورد.
2. تلميح **أولوية الصرف FEFO** في تفاصيل الدواء (`MedicineDetailAndEditor.kt:94-98`) لا يستدعي `isDispenseEligible` ولا يتحقق من `daysToExpiry > 0` خلافاً للمحرك والمخزون ونقطة البيع.
3. **انقطاع الروابط العميقة ثنائية الاتجاه** بين الأقسام الأربعة (خصوصاً `Purchasing -> Inventory batch`, `POS return -> Inventory quarantine batch`, `POS -> Inventory/Medicines`, `Inventory -> Medicines/POS`).
4. **ظهور أسماء `enum` إنجليزية خام** في واجهة عربية (`ORDERED`, `PARTIALLY_RECEIVED` في `PurchasingDetailPanels.kt:266`) ومعرّف داخلي مقصوص كرقم فاتورة (`linkedInvoice.id.takeLast(8)` في `:152`).
5. **تضخم ملفات الواجهة** (`12` من أصل `14` ملفاً تتجاوز `500` سطر؛ أكبرها `PosCartCheckoutPanel.kt` بـ `812` سطراً)، و**ازدواجية مكونات شارات الحالة** (`MedicineIconStatusPill` و`PurchasingIconStatusPill`)، وغياب اختبارات **`1440dp`** و**الوضع الداكن عند `360dp`/`1024dp`**.

---

## 2. تقييم السيناريوهات التشغيلية الخمسة

| # | السيناريو التشغيلي | الحالة الهندسية | تقييم التجربة المترابطة | أبرز الملاحظات والأدلة |
|---|---|---|---|---|
| 1 | دورة المشتريات: `PO → GRN (مع FOC) → Inventory → Finance` | قوي في المحرك | **جزئي (فجوة تتبع بصري + مؤشر سداد مضلل)** | `SimulationTradeHandlers`/`SimulationSelectors` يحسبان الذمم والدفعات والتكلفة الفعالة بدقة. لكن زر `"فتح المخزون"` (`PurchasingDetailPanels.kt:228`, `WorkspaceShell.kt:336`) يفتح جذر المخزون دون تصفية على الدفعة المستلمة رغم وجود `batchId` في `SimGoodsReceiptLine` (`SimulationModels.kt:150`)، كما أن `supplierHasPayment` (`PurchasingWorkspaceScreen.kt:479-483`) يضلّل المستخدم. |
| 2 | صرف البيع `POS` ← خصم `FEFO` ← تحديث `Inventory` و`Medicines` | متماسك في المحرك | **جيد مع انحراف دلالي بسيط** | `SimulationTradeHandlers.completeSale` (`:148-306`) يستدعي `planFefoPick` ويُحدث الدفعات وسجل الحركات ذرياً. لكن شاشة `MedicineDetailAndEditor.kt:94-98` تعيد حساب `fefoNextBatchId` يدوياً بدون `daysToExpiry > 0` (`G3E-002`). كذلك لا يوجد رابط مباشر من صف الصنف في `POS` إلى دفعاته في `Inventory`. |
| 3 | المرتجع `POS Return` ← استرداد نسبي ← عزل تلقائي `QUARANTINED` | متماسك في المحرك | **جزئي (فجوة رابط + فقدان حالة عند التدوير)** | `processReturn` (`SimulationTradeHandlers.kt:308-438`) ينشئ دفعة `QUARANTINED` (`Q-*`) ويعيد توزيع الاسترداد نسبياً. لكن جدول المرتجعات (`PosInvoicesReturnsSection.kt:235-255`) غير قابل للنقر لفتح الدفعة المعزولة في المخزون، وكميات المرتجع المختارة داخل `InvoiceReturnSheetContent` (`:298-302`) تستخدم `mutableStateMapOf` بدون `rememberSaveable` (`G3E-007`). |
| 4 | الربط بين `Medicines ↔ Inventory ↔ POS` | مدعوم جزئياً | **أحادي الاتجاه في معظمه** | `Medicines` يملك `"المخزون"` و`"للبيع"` (`WorkspaceShell.kt:303-315`)، لكن رابط `"المخزون"` يتحول إلى بحث نصي بالاسم (`InventoryWorkspaceScreen.kt:141-145`) بدلاً من `medicineId` الدقيق (`G3E-012`). بالمقابل لا يملك `Inventory` زر رجوع للدواء أو البيع، ولا يملك `POS` رابطاً للدواء أو دفعاته. |
| 5 | الاتساق البصري والـ `State` عبر الأقسام الأربعة في `Light/Dark` و`AUTO/REDUCED` | قوي نسبياً | **متوسط-جيد (فروقات توحيد واضحة)** | نظام الألوان والخطوط (`cairo.ttf`, `ibm_plex_sans_arabic.ttf`) والغلاف الزمردي الهادئ (`ambientGlow`) موحدة. لكن `POS`/`Inventory` ما زالا يعتمدان شارات نصية فقط بدون أيقونات، و`POS`/`Inventory` يفتقدان `AnimatedContent` عند تبديل التبويبات، و`SuppliersSection` يفتقد `BackHandler` (`G3E-008`). |

---

## 3. قائمة تدقيق التجربة الموحدة (12 محوراً)

| المحور | POS | Inventory | Medicines | Purchasing | الحكم |
|---|---|---|---|---|---|
| 1. `PharmaPageHeader` موحد | شارة `"تجريبي • بدون دفع حقيقي"` | شارة `"${size} دفعة"` | زر `"إضافة دواء"` دون شارة | زر `"إنشاء طلب شراء"` | **غير موحد بالكامل** (`G3E-011`) |
| 2. التبويبات وانتقالها | `PharmaTabStrip` + `when` مباشر | `PharmaTabStrip` + `when` مباشر | بلا تبويبات (كتالوج مباشر) | `PharmaTabStrip` + `AnimatedContent` | **تباين انتقالي** (`G3E-011`) |
| 3. شارات الحالة (أيقونة + لون + نص) | نص + لون غالباً (`BusinessStatusChip`) | نص + لون غالباً (`BatchExpiryBadge`) | `MedicineIconStatusPill` (أيقونة+لون+نص) | `PurchasingIconStatusPill` (أيقونة+لون+نص) | **ازدواجية وعدم توحيد** (`G3E-009`) |
| 4. عرض الكميات والوحدات | عريض: رقم مجرد؛ مدمج: نص `"متاح للبيع: X"` | `"متاح: X"` / `"X / Y"` | `"X علبة"` / `"نفذ (0)"` | `"X مدفوع + Y FOC"` | **تفاوت صياغة** (`G3E-011`) |
| 5. حالات الفراغ (`EmptyState`) | موحدة بالعربية | موحدة بالعربية | موحدة بالعربية | تتضمن `ORDERED` و`PARTIALLY_RECEIVED` | **تسريب enum إنجليزي** (`G3E-005`) |
| 6. البحث والتصفية والفرز | بحث + تصنيف فقط (بلا فرز) | بحث + حالة + فرز | بحث + تصنيف + Rx + فرز | تبويب طلبات: حالة فقط؛ موردون: رصيد | **مقبول لكنه غير متماثل** |
| 7. `Master-Detail` والرجوع `BackHandler` | سلة منفصلة / ورقة سفلية + `BackHandler` | مدعوم + `BackHandler` للتبويب والدفعة | مدعوم + `BackHandler` للدواء | `PO`: مدعوم؛ **`Suppliers`: بلا `BackHandler`** | **نقص في الموردين** (`G3E-008`) |
| 8. حفظ الحالة (`rememberSaveable`) | السلة محفوظة؛ **كميات المرتجع غير محفوظة** | محفوظة | محفوظة | محفوظة (بما فيها `GRN` draft) | **فجوة في المرتجع** (`G3E-007`) |
| 9. دعم `AUTO / REDUCED` | مدعوم عبر `PharmaTheme.reducedMotion` | مدعوم | مدعوم | مدعوم | **ممتاز** |
| 10. دعم `RTL` وخطوط محلية | سليم؛ `AutoMirrored` مستخدم | سليم | سليم | سليم | **ممتاز** |
| 11. أمان اللمس `>= 48.dp` | `heightIn(min = 48.dp)` وأزرار `IconButton` قياسية | سليم | سليم | سليم | **ممتاز** |
| 12. حجم الملفات والقابلية للصيانة | `3/4` ملفات > 500 سطر (أقصاها `812`) | `1/3` ملف > 500 سطر (`706`) | `3/3` ملفات > 500 سطر | `4/4` ملفات > 500 سطر | **يحتاج تفكيكاً** (`G3E-010`) |

---

## 4. جودة الهندسة والتحقق الفعلي

### 4.1 أحجام ملفات الأقسام الأربعة
| القسم | عدد الملفات | إجمالي الأسطر | ملفات > 500 سطر | أكبر ملف |
|---|---:|---:|---:|---|
| `POS` | 4 | 2,382 | 3 (`PosCartCheckoutPanel.kt`: 812، `PosWorkspaceScreen.kt`: 626، `PosVisualComponents.kt`: 516) | `PosCartCheckoutPanel.kt` (812) |
| `Inventory` | 3 | 1,442 | 1 (`InventoryWorkspaceScreen.kt`: 706) | `InventoryWorkspaceScreen.kt` (706) |
| `Medicines` | 3 | 1,755 | 3 (`MedicinesWorkspaceScreen.kt`: 597، `MedicinesVisualComponents.kt`: 597، `MedicineDetailAndEditor.kt`: 561) | 597 |
| `Purchasing` | 4 | 2,401 | 4 (`PurchasingSheets.kt`: 698، `PurchasingDetailPanels.kt`: 601، `PurchasingVisualComponents.kt`: 565، `PurchasingWorkspaceScreen.kt`: 537) | `PurchasingSheets.kt` (698) |
| **الإجمالي** | **14** | **7,980** | **11 ملفاً تتجاوز 500 سطر** | — |

### 4.2 نتائج إعادة التشغيل الفعلية (دون تعديل كود)
> ملاحظة شفافية: لأن ملفات الكود لم تتغير منذ إغلاق `Phase G3-D`، أعاد Gradle بعض المهام بحالة `UP-TO-DATE` (`testDebugUnitTest` و`assembleDebug` و`lintAnalyzeDebug`) مع قراءة ملفات تقارير XML وAPK الحالية على القرص.

- **`:app:testDebugUnitTest`:** `BUILD SUCCESSFUL` (`1s`، `32 up-to-date`) — تقارير XML: **`29` حزمة، `139` اختباراً، `0` فشل، `0` أخطاء، `0` متخطى**.
- **`:app:lintDebug`:** `BUILD SUCCESSFUL` (`1s`، `1 executed, 29 up-to-date`) — تقرير XML: **`0` أخطاء، `52` تحذيراً** (`0` تحذيرات داخل الأقسام الأربعة `pos`/`inventory`/`medicines`/`purchasing`). توزيع التحذيرات: `GradleDependency` (23)، `UnusedResources` (10)، `NewerVersionAvailable` (9)، `IconLauncherShape` (5)، `AndroidGradlePluginVersion` (2)، `IconLocation` (2)، `RedundantLabel` (1).
- **`:app:assembleDebug`:** `BUILD SUCCESSFUL` (`1s`، `38 up-to-date`) — حجم APK: **`23,169,461` بايت (`22.10 MiB`)**، `SHA-256`: `c2d719d56559c1f471d6e8ccf2e4d4a3e9af4060ae4c13a61140990ac8620ad5`.
- **الملفات المحمية (19 ملفاً):** **`19/19` مطابقة** لبصمة `SHA-256` المعتمدة.
- **الإعدادات الحرجة:** `INTERNET = false`، `allowBackup = false`، `supportsRtl = true`، الخطوط المحلية `cairo.ttf` (`33,672` بايت) و`ibm_plex_sans_arabic.ttf` (`54,780` بايت)، `GIT_EXISTS = false`.

---

## 5. التقييم التنفيذي (بالمقاييس من 10)

| المحور | الدرجة | التبرير |
|---|---:|---|
| 1. سلامة المحرك والقواعد التجارية | **9.3 / 10** | دقة حسابات `FEFO` والمرتجع النسبي و`FOC` و`0` انتهاكات في `verifyInvariants`. |
| 2. الهوية البصرية (*Clinical Depth. Calm Precision.*) | **8.4 / 10** | مظهر زمردي هادئ ومقروء ومنضبط؛ ينقصه توحيد الأيقونات داخل شارات `POS`/`Inventory`. |
| 3. الاتساق والترابط بين الأقسام الأربعة | **6.8 / 10** | انقطاع الروابط العميقة ثنائية الاتجاه، ومؤشر سداد مضلل في المشتريات، وانحراف `fefoNextBatchId`. |
| 4. جودة اللغة العربية وخلوها من المصطلحات الخام | **7.0 / 10** | تسريب `ORDERED`/`PARTIALLY_RECEIVED` في `EmptyState` وكثرة `PO/GRN/FOC/FEFO/Rx/OTC/IQD`. |
| 5. هندسة الكود وقابلية الصيانة | **7.0 / 10** | `0` تحذيرات `Lint` داخل الأقسام، لكن `11/14` ملفاً فوق `500` سطر وازدواجية `IconStatusPill`. |
| 6. شمولية الاختبارات الآلية | **7.6 / 10** | `139` اختبار JVM ناجحاً على `360/768/1024dp` وAPI 29/36؛ ينقصها `1440dp`، داكن `360/1024`، وأي اختبار جهاز فعلي. |
| **التقييم العام** | **7.7 / 10** | **مستوى جيد جداً كنموذج محاكاة تفاعلي، يحتاج جولة توحيد وتصحيح محدودة قبل الانتقال إلى `Phase G4`.** |

**مستوى الثقة في النتائج:** **مرتفع (High)** للأخطاء البرمجية والمنطقية والاختبارات (مستند إلى قراءة مباشرة للكود وتقارير XML الفعلية)؛ **منخفض (Low)** للحكم البصري والأدائي الفعلي على جهاز `Samsung Galaxy A7 (2018) / API 29` لغياب المحاكي والجهاز الحقيقي في بيئة التدقيق.

---

## 6. عدد المشكلات حسب الأولوية
- **`CRITICAL`:** `0`
- **`HIGH`:** `4` (`G3E-001` .. `G3E-004`)
- **`MEDIUM`:** `8` (`G3E-005` .. `G3E-012`)
- **`LOW`:** `4` (`G3E-013` .. `G3E-016`)
- **الإجمالي:** **`16` مشكلة** (`14 CONFIRMED` + `2 POTENTIAL`)

## 7. أهم 5 مشكلات يجب معالجتها أولاً
1. **`G3E-001` (`HIGH`):** إصلاح مؤشر السداد في `PoStageStepper` حتى لا يُظهر جميع أوامر المورد مسددة بمجرد دفع جزئي سابق.
2. **`G3E-002` (`HIGH`):** توحيد منطق `fefoNextBatchId` في `Medicines` ليستخدم `isDispenseEligible` / `SimulationCalculators.selectFefoEligibleBatches`.
3. **`G3E-003` (`HIGH`):** إغلاق حلقة الروابط العميقة بين الأقسام (`PO/GRN → batch`, `POS return → quarantined batch`, `POS ↔ Inventory/Medicines`).
4. **`G3E-005` + `G3E-006` (`MEDIUM`):** إزالة أسماء `enum` الإنجليزية الخام (`ORDERED`/`PARTIALLY_RECEIVED`) واستبدال `linkedInvoice.id.takeLast(8)` برقم مستند واضح.
5. **`G3E-007` + `G3E-008` (`MEDIUM`):** حفظ كميات المرتجع بـ `rememberSaveable` وإضافة `BackHandler` لقسم الموردين، وإضافة اختبارات `1440dp` والوضع الداكن على `360dp`/`1024dp` (`G3E-004`).

## 8. قرار الجاهزية (Readiness Verdict)
**جاهز بشروط (CONDITIONAL GO — ليس جاهزاً مباشرةً لـ Phase G4 قبل جولة إصلاحات سريعة).**  
يُنصح بتنفيذ حزمة إصلاح مركزة (`Phase G3-F — Cross-Module Consistency Remediation`) تغلق مشكلات `HIGH` و`MEDIUM` الوظيفية أولاً، ثم مراجعتها قبل فتح `Phase G4`.
