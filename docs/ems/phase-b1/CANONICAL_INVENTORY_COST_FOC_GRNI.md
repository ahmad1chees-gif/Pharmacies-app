# المواصفة الموحّدة لتكلفة المخزون والبضائع المجانية والتكاليف الإضافية و`GRNI` (`CANONICAL_INVENTORY_COST_FOC_GRNI.md`)

- **المشروع:** Pharmaceutical Ecosystem
- **المرحلة:** `Phase B1.12.5` *(مصالحة مرجعية الحساب: `Phase B1.12.5.1 — Inventory Account Authority Reconciliation`)*
- **الإصدار:** `v1.1-canonical-draft` (`2026-12-20`)
- **النطاق:** `DOCUMENTATION-ONLY — NO CODE / NO DATABASE CHANGES`
- **المراجع الأعلى والمرجعية الموحّدة:**
  - [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md)
  - [`../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)
  - [`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md)
  - [`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./CANONICAL_POSTING_AND_EVENT_IDENTITY.md)
  - [`CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md`](./CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md)
  - [`CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md`](./CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md)
- **المواصفات النشطة المفحوصة:** [`COSTING_POLICY.md`](./COSTING_POLICY.md)، [`COST_REVALUATION_REMEDIATION.md`](./COST_REVALUATION_REMEDIATION.md)، [`FINANCIAL_DOMAIN_MODEL.md`](./FINANCIAL_DOMAIN_MODEL.md)، [`ACCOUNTING_POSTING_SPEC.md`](./ACCOUNTING_POSTING_SPEC.md)، [`FINANCIAL_EDGE_CASES.md`](./FINANCIAL_EDGE_CASES.md)، [`FINANCIAL_INVARIANTS.md`](./FINANCIAL_INVARIANTS.md)، [`FINANCIAL_SCENARIO_REPLAY.md`](./FINANCIAL_SCENARIO_REPLAY.md)، [`EDGE_CASE_TEST_MATRIX.md`](./EDGE_CASE_TEST_MATRIX.md)، [`phase-b1.5/OWNER_DECISION_CATALOG.md`](./phase-b1.5/OWNER_DECISION_CATALOG.md)، [`phase-b1.5/OWNER_DECISION_RECOMMENDATIONS.md`](./phase-b1.5/OWNER_DECISION_RECOMMENDATIONS.md)، [`phase-b1.5/HISTORICAL_EVIDENCE_REGISTER.md`](./phase-b1.5/HISTORICAL_EVIDENCE_REGISTER.md).
- **حالة `Schema Freeze`:** **`BLOCKED`** — هذه الوثيقة مفاهيمية توثيقية فقط؛ لا تنشئ جداول أو DDL أو SQL أو Room Entities أو Migrations.

---

## 1. Purpose and Scope (الهدف والنطاق)

تُنشئ هذه المواصفة المرجع الموحّد لحفظ وتتبّع **تكلفة المخزون** عبر الدورة الكاملة (`17` مفهوماً مترابطاً ومفصولاً):

1. `Commercial Agreement` (الاتفاق التجاري).
2. `Purchase Order` (أمر الشراء).
3. `Goods Receipt` (واقعة الاستلام المادي).
4. `GRN` (سند الاستلام المادي الموثق).
5. `Goods in Transit` (البضائع بالطريق وانتقال السيطرة).
6. `Supplier Invoice` (فاتورة المورد التجارية).
7. `GRNI` (`2120` — بضائع مستلمة غير مفوترة).
8. `Inventory Cost` (تكلفة المخزون المحاسبية ومجمّع الدفعة).
9. `FOC Allocation` (تخصيص تكلفة البضائع المجانية التجارية).
10. `Landed Costs` (التكاليف المباشرة الإضافية المؤهلة للرسملة).
11. `Cost Allocation` (خوارزميات التوزيع الحتمي بـ `BigInteger` و`Largest Remainder`).
12. `Cost Revaluation` (إعادة تقييم التكلفة عند التعديلات اللاحقة).
13. `Cost Revaluation Layers` (طبقات إعادة التقييم المستقلة).
14. `Inventory Returns` (مرتجعات المورد والعميل المفصولتان).
15. `COGS Adjustments` (`5115` مع ثبات `5110` التاريخي).
16. `Period Close Interaction` (التفاعل مع الفترات المغلقة والمفتوحة).
17. `Cost Conservation and Reconciliation` (حفظ التكلفة والمطابقة وإعادة التفسير).

**فصل محوري إلزامي:** يُفصل بين **الكمية الفعلية (`Physical Quantity`)** و**الكمية المتاحة للبيع (`Available-to-Sell`)**، كما يُفصل بين **التكلفة المحاسبية (`BatchCostPool`)** و**طريقة الصرف التشغيلي للدفعات (`FEFO`)**.

**فصل صلاحية حساب المخزون (`Phase B1.12.5.1`):** يُفصل بين **`Inventory Asset`** بوصفه **مفهوماً محاسبياً** وبين **رقم حساب الأستاذ العام (`GL Account Code`)**. تستخدم هذه الوثيقة المعرّف المفاهيمي المؤقت **`INVENTORY_ASSET_ACCOUNT`** في جميع المعادلات والقيود والثوابت التوضيحية؛ وذلك لأن الرمز `1210` الوارد في المسودات السابقة مصنَّف **`PROPOSED_NOT_APPROVED`** في [`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md) (`L52, L187`). **لم يُعتمَد `1210` ولم يُخترع أي رقم حساب بديل**؛ ويبقى اختيار رقم الحساب النهائي ضمن **`OPEN_OWNER_DECISION`** تحت **`OOD-14`**.

---

## 2. Authority & Historical Provenance (المرجعية ومستويات السلطة)

| الوسم | المعنى | أمثلة ضمن هذه المواصفة |
|---|---|---|
| `HISTORICALLY_RECOVERED` | نص تاريخي أصلي كامل موجود على القرص | **لا يوجد** نص أصلي كامل لـ `COST_REVALUATION` أو `CCF-04` أو `C-47` أو `C-52` أو `C-54-R` أو `D25` أو `D23`/`D28` |
| `HISTORICALLY_PARTIAL` | ملخص جزئي أو معرّف فقط مع فقدان النص التاريخي | `C-52` (5 كميات + عدم استنتاج الكمية من الإشعار)، `C-54-R`، `D25`، `CCF-04` (عنوان/موضوع فقط)، `D23`/`D28` |
| `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` | قرار مختار بتفويض المالك في محادثات المشروع وموثّق في `OWNER_DECISION_AUTHORITY_REGISTER.md` أو توجيه المرحلة | `UFD-05` (`GRNI`/فرق الفاتورة)، `UFD-06` (طبقات `Revaluation` ومرتجع العميل)، `UFD-07` (`FOC`)، `UFD-09` (منع `5120`/`1290`/`2115`)، `UFD-12` (`D25`)، `RD-INV-01`، `B18-DEC-01/02/06/07/08` |
| `PROPOSED_BY_ENGINEERING` | توصية هندسية أو أسماء حقول مفاهيمية مقترحة | قائمة الحقول الثمانية المقترحة في §4، تفاصيل `Remainder Sweep` على الطبقات، `GrnInvoiceLink`، وقائمة `ICFG-INV-*` التفصيلية |
| `OPEN_OWNER_DECISION` | مسألة لم تُحسم بعد | `OOD-03`, `OOD-04`, `OOD-05`, `OOD-08`, `OOD-09`, `OOD-12`, `OOD-13`, `OOD-14` *(تشمل رقم `GL` النهائي لـ `INVENTORY_ASSET_ACCOUNT` — لا `1210` المعتمد!)*, `OOD-15`, `OOD-18` + الحالات الواردة في §13 |
| `LEGAL_OR_ACCOUNTANT_VERIFICATION_REQUIRED` | شرط قانوني/ضريبي/محاسبي عراقي مطلوب قبل الإنتاج | الضرائب العراقية ونطاق `1410` (`OOD-10`)، وانتقال السيطرة القانونية للبضائع بالطريق (`OOD-03`) |

> **ملاحظة حوكمة:** القرارات `B1.8` / `B1.9` / `B1.11.6` مسجّلة وموثّقة في [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md) ضمن `B18-DEC-01..10` (`UFD-05/06/07/09/12` و`RD-INV-01`). **لم يُنسب** أي تفصيل مستعاد جزئياً إلى نص تاريخي كامل. كما أن المجلد `docs/ems/phase-b1.8/` غير موجود على القرص فعلياً.

---

## 3. Document, Entity & Quantity Separation (الفصل الإلزامي)

يُحظر دمج أي طرفين من الأزواج الثمانية التالية:

| القاعدة | السبب المحاسبي والتشغيلي |
|---|---|
| **`Purchase Order ≠ Goods Receipt`** | أمر الشراء التزام/طلب تجاري (`0` حركة مخزون، `0` قيد `GL`)؛ الاستلام يثبت وصولاً مادياً فعلياً |
| **`Goods Receipt ≠ Supplier Invoice`** | الاستلام يثبت الكمية والتكلفة المقدرة (`2120 GRNI`)؛ الفاتورة تثبت الالتزام التجاري (`2110 AP`) |
| **`GRN ≠ Inventory Movement`** | `GRN` مستند استلام تجاري؛ وقد ينتج عن المستند الواحد `0..N` حركات مخزون (مثلاً رفض قبل القبول أو عدة دفعات) |
| **`Inventory Movement ≠ Cost Adjustment`** | حركة المخزون تغيّر الكمية (و/أو تصرف/تستلم تكلفة معها)؛ تعديل التكلفة (`Cost Revaluation`) يغيّر القيمة دون تحريك كمية مادية |
| **`Supplier Invoice ≠ GRNI`** | `2120 GRNI` حساب التزام وسيط يُفتح عند `GRN` ويُقفل عند وصول الفاتورة وإثبات `2110 AP` |
| **`FOC Goods ≠ Independent Samples`** | البضاعة المجانية المرتبطة بصفقة تجارية تشارك تكلفتها؛ العينات المستقلة لا تشارك تكلفة صفقة ولا تُخترع لها تكلفة |
| **`Physical Quantity ≠ Saleable Quantity`** | وفق `B18-DEC-07`: تفصل الست كميات (`Physical`، `Available-to-Sell`، `Reserved`، `Quarantined`، `Rejected`، `Expired`)؛ وتضاف حالة التقييم المعلّق **`PENDING_VALUATION`** تمنع البيع |
| **`FEFO ≠ Costing Method`** | `FEFO` سياسة **ترتيب صرف الدفعات تشغيلياً** حسب أقرب انتهاء صلاحية؛ أما التكلفة المحاسبية فتُدار عبر **`BatchCostPool`** وطبقات التكلفة المحددة للدفعة المصروفة |

**ملاحظة معمارية:** لا يُفترض أن كل مستند يجب أن ينتج قيداً محاسبياً أو حركة مخزون مباشرةً (مثلاً: `Commercial Agreement`، `PO`، `Receiving Rejection`، أو `GRN` بحالة `PENDING_VALUATION`).

---

## 4. `GRN Cost Provenance` (`B18-DEC-01` — `OWNER_SELECTED_BY_DELEGATED_AUTHORITY`)

1. **كل `GRN` يحتاج مصدر تكلفة موثقاً ومُصنّفاً.**
2. **ترتيب مصادر التكلفة المعتمد تصميمياً:**
   1. `Purchase Order` أو `Commercial Contract` (أمر الشراء أو العقد التجاري).
   2. `Confirmed Supplier Quote` (عرض سعر مورد مؤكد وموثق).
   3. `Supplier Confirmation` (تأكيد رسمي من المورد).
   4. `Authorized Manual Estimate` (تقدير يدوي مخوّل ومسبَّب وموقّع).
3. **حظر صريح:** **لا يُعتبر آخر سعر شراء (`last purchase price`) تكلفة مؤكدة تلقائياً.**
4. **حالة التكلفة المجهولة (`PENDING_VALUATION`):**
   - تُسجَّل البضاعة مادياً وفق مسار الاستلام وتظهر ضمن الكمية الفعلية (`Physical`).
   - تُوسَم بـ **`PENDING_VALUATION`**.
   - **لا تدخل المخزون القابل للبيع (`Available-to-Sell`) قبل اعتماد تقييمها** بمصدر موثق وموافقة مخوّلة (`B18-DEC-01` وشرط المرحلة الحالية؛ وتُبقى إمكانية أي استثناء مستقبلي مفتوحة للتأكيد ضمن **`OOD-18`**).
   - يجب حفظ مصدر التكلفة ومن أدخلها ومن اعتمدها وتاريخ الاعتماد وإصدار السياسة.

### الحقول التصميمية المقترحة (`PROPOSED_BY_ENGINEERING` — ليست مخطط DB معتمداً!)
- `estimated_unit_cost` (التكلفة المقدرة للوحدة بوحدة الأساس الصغرى `money_scale = 1000`)
- `cost_source_type` (أحد المصادر الأربعة أعلاه)
- `cost_source_reference` (رقم/مرجع المستند المؤيد)
- `source_currency` (العملة المصدر؛ الافتراضي `IQD`)
- `entered_by` (معرّف المستخدم المدخل)
- `approved_by` (معرّف المعتمد المخوّل)
- `approved_at` (وقت الاعتماد)
- `policy_version` (إصدار سياسة التكلفة المطبّقة)

### أثر `PENDING_VALUATION` على الأبعاد الأربعة
| البعد | الأثر |
|---|---|
| **الكمية الفعلية (`Physical`)** | **تُحتسب** مادياً في الجرد الفعلي تحت بند مستقل (`Pending Valuation`) |
| **الكمية المتاحة للبيع (`Available-to-Sell`)** | **لا تدخل** (`0` كمية متاحة للبيع قبل اعتماد التقييم) |
| **القيود المالية (`GL`)** | **لا تُخترع تكلفة افتراضية**؛ يُعلَّق قيد التقييم/الترحيل إلى حين اعتماد مصدر تكلفة موثق (وتُفصّل المعاملة عند الإغلاق أدناه) |
| **الإغلاق المحاسبي (`APFC`)** | يجب جرد كل `GRN` في حالة `PENDING_VALUATION` ضمن قائمة التحقق **`CHK-A07`**؛ ويبقى أثره التفصيلي عند الإغلاق مفتوحاً في **`OOD-09` / `OOD-18`** |

---

## 5. Inventory Cost Conservation (`B18-DEC-08` — حفظ التكلفة)

تُفسَّر كل وحدة نقدية من تكلفة المخزون ومبيعاته عبر معادلة حفظ شاملة لا تسمح باختفاء أو تضخيم أو تكرار أي فلس:

```text
Total Recognized Qualified Cost
  = Original Receipt Cost (for recognized received units)
  + Qualified Landed Cost Allocation (received units only)
  + Supplier Invoice Variances (via UFD-05 / Cost Revaluation Layers)
  + Net Commercial FOC Allocation (zero added spend; reallocates deal cost across eligible units)
  - Supplier Return Carrying Cost (actual carrying cost of returned invoiced units)

Total Recognized Qualified Cost
  == Remaining Inventory Cost (INVENTORY_ASSET_ACCOUNT BatchCostPools, inc. remaining reval)
   + Historic COGS (5110, net of customer return reversals)
   + Retroactive COGS Adjustment (5115, net of customer return reversals)
   + Any Authorized Loss/Adjustment (only per approved CoA policy; NOT 5120/1290/2115!)
```

**ضوابط الحفظ المطلقة:**
1. لا تختفي تكلفة ولا تتكرر ولا تُنسب إلى كمية غير مستلمة (دون أساس انتقال سيطرة موثق).
2. تبقى كل عملية تعديل قابلة للتتبع والربط بمستندها ومصدرها وإصدار سياستها لإعادة التفسير لاحقاً.
3. **حسابات ممنوعة في هذه المعادلة:** يُحظر استخدام **`5120`** (`RESERVED_DISABLED`) أو **`1290`** (`PROHIBITED_IN_GL`) أو **`2115`** (`RETIRED_RESERVED`) وفق [`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md). كما لا يُعامل `1210` (`PROPOSED_NOT_APPROVED`) كحساب معتمد في دليل الحسابات (`OOD-14`).

---

## 6. `FOC` — Free of Charge Goods (`UFD-07`, `B18-DEC-06`)

### 6.1 التصنيف الثلاثي الإلزامي (`OWNER_SELECTED_BY_DELEGATED_AUTHORITY`)

1. **`Attached Commercial FOC` (بضائع مجانية مرتبطة بالصفقة التجارية):**
   - تشارك التكلفة الإجمالية المؤهلة للصفقة مع الوحدات المدفوعة **المماثلة والمؤهلة** لنفس الصفقة.
   - **ممنوع** تسجيلها بصفر تكلفة لمجرد أن سعرها في الفاتورة صفر.
   - **ممنوع** تجميع منتجات مختلفة طبيعةً أو قيمةً بصورة عشوائية؛ عند اختلاف المنتجات يلزم أساس توزيع موثق ومبرَّر (انظر §13).
2. **`Independent FOC Samples` (عينات مجانية مستقلة):**
   - منفصلة تماماً عن `Attached Commercial FOC`.
   - تخضع لسياسة مستقلة؛ **ولا يُخترع لها تكلفة غير موجودة**.
3. **`Compensation Goods` (بضائع تعويضية عن ضرر أو نقص):**
   - تُصنَّف مستقلة عن `FOC` التجاري.
   - **لا تتحول تلقائياً** إلى تخفيض في تكلفة المشتريات أو إلى `FOC` مشارك للتكلفة (ترتبط بـ `OOD-04` و`OOD-08`).

### 6.2 السيناريو المرجعي الرسمي لـ `FOC` (استلام جزئي متجانس)

- **الصفقة التجارية:** `10` وحدات مدفوعة + `2` وحدة مجانية (`FOC`) = **`12` وحدة متجانسة مؤهلة**، بإجمالي تكلفة صفقة = **`100,000 IQD`** (`100,000,000` فلس).
- **الاستلام الفعلي:** `8` وحدات مدفوعة + `1` وحدة مجانية = **`9` وحدات مستلمة** (يبقى `2` مدفوعة + `1` مجانية = **`3` وحدات غير مستلمة**).
- **التوزيع بالتساوي للوحدات المتجانسة (`BigInteger`):**
  - نسبة المستلم: `9 / 12 = 3 / 4`.
  - **تكلفة الوحدات المستلمة (`9` وحدات):** `100,000 × 9 / 12 =` **`75,000 IQD`** (`75,000,000` فلس — **باقي = `0`**!).
  - **تكلفة الكمية غير المستلمة (`3` وحدات):** `100,000 × 3 / 12 =` **`25,000 IQD`** (`25,000,000` فلس) — **تبقى معلقة وفق طبيعة الالتزام وانتقال السيطرة على البضائع**.
- **تحقق الحفظ:** `75,000 + 25,000 == 100,000 IQD`.
- **حظر افتراض الملكية:** لا يُفترض أن الـ `3` وحدات غير المستلمة أصبحت مخزوناً مملوكاً للصيدلية قبل استيفاء أدلة انتقال السيطرة أو الاستلام الفعلي.

> **تنبيه عدم خلط:** هذا السيناريو (`10 + 2 = 100,000`، استلام `8 + 1`) مختلف عن سيناريو إرجاع `FOC` الوارد في `COSTING_POLICY.md:L143-150` (`10@6M + 2 = 60M`). كلاهما لا يُجيز الترحيل عبر `1290` أو التفعيل التلقائي لـ `4220`/`5220` قبل `OOD-14` (`UFD-07`).

---

## 7. `Landed Costs` (`B18-DEC-02` — `OWNER_SELECTED_BY_DELEGATED_AUTHORITY`)

### 7.1 أهلية الرسملة

| الفئة | البنود | المعالجة |
|---|---|---|
| **مؤهلة للرسملة (مباشرة)** | `Freight` (أجور النقل)، `Shipping` (الشحن)، `Transit Insurance` (تأمين الطريق)، `Customs` (الرسوم الجمركية)، `Clearance` (التخليص)، `Necessary Handling` (المناولة الضرورية للإيصال لموقع الاستلام) | تُرسمل على الوحدات المستلمة المؤهلة فقط (بعد استبعاد الضريبة المستردة إن ثُبتت في `OOD-10`) |
| **غير مؤهلة للرسملة** | `Routine Post-arrival Storage` (التخزين الروتيني بعد الوصول)، `Fines` (الغرامات)، `Penalties` (الجزاءات)، `Customer Delivery` (توصيل العملاء)، `General Operating Expenses` (المصاريف التشغيلية والإدارية العامة) | **لا تدخل تكلفة المخزون أبداً** (مصروف تشغيلي مستقل وفق سياسة `CoA` المعتمدة) |

> **قاعدة:** لا يُعدّ كل مصروف شحن مؤهلاً للرسملة تلقائياً (مثل شحن لعميل أو غرامات تأخير تخليص).

### 7.2 أساس التوزيع والاستلام الجزئي والتكاليف المتأخرة
- **أساس التوزيع يعكس سبب التكلفة (`Cost Driver`):** الوزن، الحجم، القيمة، التوزيع الثابت عند تبريره، أو أساس آخر موثق يتناسب مع طبيعة النفقة. **لا يُستخدم التوزيع المتساوي تلقائياً لكل النفقات.**
- **الاستلام الجزئي:** إذا خصّت تكلفة شحن شحنةً مستقبلية لم تُستلم جميع وحداتها، **لا تُحمَّل حصة الجزء غير المستلم على الوحدات المستلمة دون مبرر**؛ وتبقى الحصة غير المخصصة معلقة وفق طبيعة السيطرة والالتزام.
- **التكاليف الإضافية المتأخرة (بعد بيع جزء من البضاعة):**
  - حصة المخزون المتبقي ← **`INVENTORY_ASSET_ACCOUNT`** *(معرّف مفاهيمي مؤقت؛ رقم `GL` النهائي مفتوح في `OOD-14`)*.
  - حصة الوحدات المباعة ← **`5115 Retroactive COGS Adjustment`** عبر **`Cost Revaluation Layer`** (دون تعديل **`5110`** الأصلي!).
  - الربط بالمستند الأصلي، واحترام الفترة المحاسبية المغلقة (`CANONICAL_APFC` §7–§8).
  - *التفاصيل الحدية للاستلام الجزئي وبعد إغلاق الفترة مفتوحة في **`OOD-05`**.*

---

## 8. `Goods in Transit` & Transfer of Control (`OOD-03`, `OOD-04`)

يجب الفصل الصريح بين خمس مراحل مستقلة:

1. **`Shipment Dispatch`** (شحن البضاعة من المورد / مغادرتها).
2. **`Physical Receipt`** (الاستلام المادي في الصيدلية عبر `GRN`).
3. **`Legal / Commercial Control Transfer`** (انتقال السيطرة القانونية والتجارية وفق العقد والواقع التجاري).
4. **`Accounting Recognition`** (الاعتراف المحاسبي بالأصل والالتزام).
5. **`Inventory Availability`** (الإتاحة الفعلية للبيع — لا تحدث إلا بعد الاستلام والفحص واعتماد التقييم!).

**قواعد الحوكمة والتحفظ القانوني (`OPEN_OWNER_DECISION` + `LEGAL_OR_ACCOUNTANT_VERIFICATION_REQUIRED`):**
- لا يُفترض أن الشحنة أصبحت ملكاً للصيدلية بمجرد شحنها (`Shipment Dispatch`).
- لا يُفترض أن البضاعة بالطريق قابلة للبيع (`Available-to-Sell = 0`).
- **لا توضع قاعدة قانونية عراقية لانتقال السيطرة دون مصدر موثوق** (`OOD-03`).
- **الفقد أو التلف قبل الاستلام (`Shipment Loss` — `OOD-04`):** مسار مستقل؛ **لا يُنشأ مخزون وهمي للبضاعة المفقودة**، و**لا تُسجَّل مطالبة مالية تلقائياً في `1315`** ما لم تتوفر أدلة ومصدر استحقاق مثبت (`CANONICAL_SFL` §9، `OOD-08`).

---

## 9. `GRNI` (`2120`) & Supplier Invoice Variance (`UFD-05`)

عند استلام البضاعة قبل وصول الفاتورة، يجب فصل: (1) قيمة الاستلام المقدرة، (2) رصيد `2120 GRNI`، (3) تكلفة الفاتورة الفعلية، و(4) فرق التكلفة القابل للإسناد.

### 9.1 السيناريو المرجعي الرسمي لـ `UFD-05`
- **1. استلام `10` وحدات بتكلفة مقدرة إجمالية `100,000 IQD`** (`10,000 IQD`/وحدة):
  - `Dr INVENTORY_ASSET_ACCOUNT (Inventory Asset)  100,000`
  - `Cr 2120 GRNI                                   100,000`
- **2. بيع `4` وحدات** (يتبقى `6` وحدات بمجمع `60,000 IQD`):
  - `Dr 5110 Historic COGS                           40,000`
  - `Cr INVENTORY_ASSET_ACCOUNT (Inventory Asset)   40,000`
- **3. وصول فاتورة المورد بقيمة `120,000 IQD`** (الفرق `+20,000 IQD` منسوب بالكامل لتكلفة البضاعة):
  - حصة المخزون المتبقي (`6/10 × 20,000`) = **`12,000 IQD`**.
  - حصة البضاعة المباعة (`4/10 × 20,000`) = **`8,000 IQD`**.
  - **القيد المتوازن:**
    - `Dr 2120 GRNI                                 100,000`
    - `Dr INVENTORY_ASSET_ACCOUNT (Inventory Asset)   12,000`
    - `Dr 5115 Retroactive COGS Adjustment           8,000`
    - `Cr 2110 Accounts Payable                     120,000`
- **التحقق الحسابي وحفظ التكلفة:**
  - `Dr == Cr == 120,000`.
  - `2120 GRNI = 0`.
  - `INVENTORY_ASSET_ACCOUNT = 60,000 + 12,000 = 72,000` (`6 × 12,000`).
  - `5110 Historic COGS = 40,000` (ثابت لم يتغيّر!).
  - `5115 Retroactive COGS Adj = 8,000` (إجمالي تكلفة الـ `4` وحدات المباعة = `48,000` = `4 × 12,000`).
  - **المجموع الكلي:** `72,000 + 40,000 + 8,000 == 120,000 == AP` (فرق **`0`**! — التوازن الحسابي لا يتأثر باستبدال `1210` بالمعرّف المفاهيمي `INVENTORY_ASSET_ACCOUNT`).

**حظر قاطع:** لا يُستخدم **`5120`** لتجاوز فروق التكلفة القابلة للإسناد إلى المخزون أو `COGS`، ولا يُستخدم **`1290`** ولا **`2115`**.
*(الضرائب القابلة للاسترداد تُفصل في `1410` بعد تحقق `OOD-10`؛ أما غير القابلة للاسترداد والمؤهلة فتدخل في التكلفة — `UFD-05`.)*

---

## 10. `Cost Revaluation Layers` & Deterministic Math (`UFD-06` — `Model A`)

### 10.1 حقول طبقة إعادة التقييم (`CostRevaluationLayer`)
تُفصل التكلفة الأصلية تماماً عن طبقات إعادة التقييم اللاحقة. كل طبقة ترتبط بـ الاستلام/الدفعة والمستند والحدث المسبب للتعديل، وتتيح تحديد القيم الثماني التالية:

1. `original_cost_minor` (التكلفة الأصلية قبل الطبقة).
2. `revaluation_amount_minor` (مبلغ التعديل — موجب أو سالب).
3. `revalued_qty` (الكمية التي شملتها إعادة التقييم).
4. `remaining_qty` / `remaining_reval_cogs_qty` (الكمية المتبقية في المخزون / المتبقية المباعة غير المرتجعة).
5. `remaining_cost_adjustment_minor` / `remaining_reval_cogs_pool_minor` (التعديل المتبقي القابل للعكس في `5115` بدون فلس يتيم!).
6. `sold_qty` (الكمية المباعة التي أثّرت عليها الطبقة).
7. `returned_qty` (الكمية المرتجعة من تلك الطبقة).
8. `reversal_amount_minor` (المبلغ المعكوس فعلياً عند المرتجعات/العكوسات).

*(تُحفظ إعادة التقييمات المتعددة كطبقات مستقلة متسلسلة `reval_seq` ولا يُمحى أي تعديل سابق.)*

### 10.2 السيناريو المرجعي الحصري لـ `UFD-06` (يُمنع خلطه ببيع `8` وحدات!)

- **1. استلام `10` وحدات بتكلفة إجمالية `50M`** (`5M`/وحدة): `Inv = 50M` (`GRNI = 50M`).
- **2. بيع `4` وحدات:** `5110 = 20M`، `Inv = 30M` (`6` وحدات متبقية).
- **3. وصول فاتورة المورد بتكلفة إجمالية `55M`** (فرق `+5M`):
  - `+3M` إلى `INVENTORY_ASSET_ACCOUNT` (`Inv = 33M` للـ `6` وحدات المتبقية).
  - `+2M` إلى `5115` (`remaining_reval_cogs_qty = 4`, `remaining_reval_cogs_pool_minor = 2M`).
  - `5110` يبقى ثابتاً عند `20M`.
- **4. مرتجع عميل لـ `2` وحدة** (مرتبط بسطر البيع الأصلي، يدخل `QUARANTINE` أولاً):
  - عكس حصة `5110`: `2/4 × 20M = 10M` (`Dr INVENTORY_ASSET_ACCOUNT 10M / Cr 5110 10M`).
  - عكس حصة `5115`: `2/4 × 2M = 1M` (`Dr INVENTORY_ASSET_ACCOUNT 1M / Cr 5115 1M`).
- **النتيجة النهائية المعتمدة:**
  - **`INVENTORY_ASSET_ACCOUNT (Inventory Asset) = 44M`** (`33M + 10M + 1M` لـ `8` وحدات = `5.5M`/وحدة).
  - **`Net 5110 = 10M`** (لـ `2` وحدة بقيت مباعة).
  - **`Net 5115 = 1M`** (لـ `2` وحدة بقيت مباعة).
  - **التحقق:** `44M + 10M + 1M == 55M == AP` (**فرق `0`!** — التوازن محفوظ اصطلاحياً وحسابياً).

> **حظر الخلط العددي:** هذا السيناريو (**بيع `4`، إرجاع `2`**) هو السيناريو المرجعي الحصري لـ `UFD-06` في `OWNER_DECISION_AUTHORITY_REGISTER.md:L210-211`. أما سيناريو **بيع `8`، إرجاع `8`** الموجود في `phase-b1.5/` فهو سيناريو **منفصل** تشير فيه `44M` لمبلغ المرتجع الكامل وليس لرصيد المخزون النهائي (`55M`).

### 10.3 `Remaining Pool-Proportional` + `Remainder Sweep` + `BigInteger`
- **ممنوع تماماً استخدام `Float` أو `Double`** في أي حساب تكلفة أو توزيع أو نسبة.
- **الحسابات الوسيطة:** `BigInteger` مع فصل الإشارة (`signum`) عند التعامل مع مبالغ سالبة (`truncDiv` نحو الصفر).
- **`Remainder Sweep` الحتمي:**
  - عند استنفاد آخر وحدات الدفعة (`q_out == remaining_qty`) أو آخر وحدات الطبقة (`q_ret == remaining_reval_cogs_qty`): يُسحب **كامل الرصيد المتبقي** (`remaining_pool_minor` أو `remaining_reval_cogs_pool_minor`) بحيث يتحقق دائماً:
    `remaining_qty == 0 ⟺ remaining_pool_minor == 0`
    `remaining_reval_cogs_qty == 0 ⟺ remaining_reval_cogs_pool_minor == 0`.
- **توزيع التكاليف المشتركة (`Largest Remainder`):** حتمي بترتيب كلي ثابت لكسر التعادل (`(-r_i DESC, line_no ASC, line_uid ASC)` وفق المقترح الهندسي في `FINANCIAL_INVARIANTS.md`، مع انتظار إغلاق `C-47`/`UFD-01` للتقريب خارج التوزيعات التناسبية).
- **حارس المجمع السالب:** في إعادة التقييم السالبة على مجمع متبقٍ، أقصى تخفيض في `INVENTORY_ASSET_ACCOUNT` هو `remaining_pool_minor`؛ وأي فائض يُرحّل عبر `5115` (لا `5120`!).

---

## 11. `Supplier Returns` vs `Customer Returns`

| البعد | `Supplier Return` (مرتجع للمورد) | `Customer Return` (مرتجع من العميل) |
|---|---|---|
| **الربط الإلزامي** | بالدفعة الأصلية (`batch_id`) والفاتورة المرتبطة (`UFD-12`) | بسطر البيع الأصلي (`original_sale_line_id`) وطبقات `Revaluation` |
| **سقف الكمية** | الكمية المتبقية في الدفعة والمفوترة (وقيود `C-52` الجزئية) | `sold_qty - prior_returned_qty` لسطر البيع الأصلي |
| **مصير الكمية** | تخرج من الدفعة بعد الفوترة؛ **يُحظر** إرجاع `GRN` مقبول غير مفوتر (`D25`/`UFD-12`) | **تدخل الحجر والفحص (`QUARANTINE`) أولاً**؛ ولا تعود `Available-to-Sell` قبل القبول (`B18-DEC-07`) |
| **التكلفة المستخدمة** | **القيمة الدفترية الفعلية (`actual carrying cost`)** مع مراعاة طبقات إعادة التقييم (**لا `1290` في `GL`!**) | عكس `5110` التاريخي + حصة **`5115`** وفق `UFD-06` + `Remainder Sweep` |
| **مستند دائن تلقائي؟** | **لا** — لا يُنشئ `Supplier Credit Note` تلقائياً! | يعكس البيع وفق مستند المرتجع |
| **الفترة المغلقة** | لا إعادة فتح تلقائية؛ يُرحَّل في فترة `OPEN` (`CANONICAL_APFC` §8) | لا إعادة فتح تلقائية؛ يُرحَّل في فترة `OPEN` دون تعديل `5110` الأصلي |

> **فصل صارم:** لا تُدمج تكلفة مرتجع المورد مع تكلفة مرتجع العميل في معادلة أو سجل واحد.

---

## 12. `Cost Conservation Invariants` (`ICFG-INV-01..14`)

| ID | الثابت | مستوى السلطة |
|---|---|---|
| **`ICFG-INV-01`** | لا تُرسمل أي تكلفة غير مؤهلة (تخزين روتيني بعد الوصول، غرامات، جزاءات، توصيل عملاء، مصاريف تشغيل عامة) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-02`) |
| **`ICFG-INV-02`** | لا يُعترف بمخزون غير مستلم دون أساس انتقال سيطرة موثق (`OOD-03`)، ولا بمخزون وهمي لبضاعة مفقودة (`OOD-04`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-08`) |
| **`ICFG-INV-03`** | لا يُحتسب `FOC` مرتين؛ ولا تُسجَّل بضاعة `Attached Commercial FOC` خارج توزيع تكلفة الصفقة المؤهلة (لا صفر تلقائي) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-07`, `B18-DEC-06`) |
| **`ICFG-INV-04`** | لا تُخترع تكلفة لـ `Independent FOC Samples`، ولا تُدمج `Compensation Goods` تلقائياً كـ `FOC` تجاري | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-07`, `B18-DEC-06`) |
| **`ICFG-INV-05`** | لا تُوزَّع `Landed Cost` على وحدات غير مشمولة أو غير مستلمة دون أساس موثق | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-02`, `B18-DEC-08`) |
| **`ICFG-INV-06`** | لا يُكرَّر فرق تكلفة فاتورة المورد، ولا يُفقد رصيد `2120 GRNI` بعد إتمام الفوترة | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-05`) |
| **`ICFG-INV-07`** | لا تتكرر عملية `Cost Revaluation` لنفس الحدث (`Idempotency` + طبقات مستقلة `reval_seq`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-06`, `CANONICAL_PID`) |
| **`ICFG-INV-08`** | لا تُرجَع تكلفة أكبر من القيمة المتاحة في الدفعة أو في `remaining_reval_cogs_pool_minor` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-06`) + `PROPOSED_BY_ENGINEERING` |
| **`ICFG-INV-09`** | لا يُفقد المتبقي الحسابي (`Remainder Sweep`): `qty == 0 ⟺ pool == 0` للمخزون ولطبقة `5115` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-06`, `B18-DEC-08`) |
| **`ICFG-INV-10`** | لا تُعدَّل تكلفة أو تواريخ القيود المغلقة أو `5110` الأصلي بأثر رجعي | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`RD-INV-01`, `UFD-05/06`) |
| **`ICFG-INV-11`** | تتطابق تكلفة أصل المخزون الدفترية (`INVENTORY_ASSET_ACCOUNT` — رقم `GL` النهائي معلّق في `OOD-14`) مع مجموع `BatchCostPools` وحركات المخزون وطبقات التعديل | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-08`) + `OPEN_OWNER_DECISION` (`OOD-14` لرقم الحساب) |
| **`ICFG-INV-12`** | تتسق التكلفة المتبقية وتكلفة المبيعات (`5110`+`5115`) والمرتجعات مع إجمالي التكاليف المؤهلة المعترف بها | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-08`) |
| **`ICFG-INV-13`** | تُمنع `Float` و`Double`؛ تُستخدم `BigInteger` + `Largest Remainder` (وأرصدة `>= 0` للدفعة والمجمع) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-05`, `RD-INV-01`) |
| **`ICFG-INV-14`** | صفر ترحيل على `2115` (`RETIRED_RESERVED`)، `1290` (`PROHIBITED_IN_GL`)، `5120` (`RESERVED_DISABLED`)؛ و`PENDING_VALUATION` لا تدخل `Available-to-Sell` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-09`, `B18-DEC-01`) |

> **حالة الاختبار:** جميع الثوابت أعلاه مصمَّمة لتكون قابلة للاختبار لاحقاً (**`PROPOSED_NOT_EXECUTED`** — لم يُنفَّذ أي اختبار فعلي في هذه المرحلة).

---

## 13. Open Questions & Legal Conditions (المسائل المفتوحة والشروط)

| المسألة المفتوحة | الارتباط بـ `OOD-*` | التصنيف |
|---|---|---|
| إلغاء شحنة بعد استلام جزئي | `OOD-03`, `OOD-04` | `OPEN_OWNER_DECISION` |
| فقدان شحنة قبل الاستلام ونزاع الاستلام | `OOD-04`, `OOD-08` | `OPEN_OWNER_DECISION` |
| شحنة مختلطة تحتوي منتجات مختلفة (`FOC` أو `Landed Cost`) | `OOD-05`, `UFD-07` | `OPEN_OWNER_DECISION` |
| تكلفة إضافية (`Landed Cost`) متأخرة بعد بيع **كل** الكمية | `OOD-05` | `OPEN_OWNER_DECISION` |
| تكلفة إضافية (`Landed Cost`) بعد إغلاق الفترة | `OOD-05`, `OOD-09` | `OPEN_OWNER_DECISION` |
| `FOC` يصل في `GRN` لاحق بعد بيع كامل الكمية المدفوعة | `OOD-05`, `UFD-07` | `OPEN_OWNER_DECISION` |
| انتقال السيطرة القانونية على البضائع بالطريق | `OOD-03` | `OPEN_OWNER_DECISION` + `LEGAL_OR_ACCOUNTANT_VERIFICATION_REQUIRED` |
| رفض الفاتورة أو النزاع على التكلفة | `OOD-04`, `OOD-08` | `OPEN_OWNER_DECISION` |
| حالة `PENDING_VALUATION` عند إغلاق الفترة وأي استثناء بيع | `OOD-09`, `OOD-18` | `OPEN_OWNER_DECISION` |
| التحقق الضريبي العراقي ونطاق `1410` (مقابل `1250`) | `OOD-10`, `OOD-14` | `LEGAL_OR_ACCOUNTANT_VERIFICATION_REQUIRED` |
| التوزيع بين المخزون و`COGS` عند اختلاف المنتجات | `OOD-05` | `OPEN_OWNER_DECISION` |
| سياسة التكلفة عند عدم وجود أساس موثوق للتوزيع | `OOD-05`, `OOD-18` | `OPEN_OWNER_DECISION` |
| استعادة/إعادة بناء النصوص التاريخية المفقودة (`CCF-04`, `COST_REVALUATION`, `C-47`, `C-52`, `C-54-R`, `D23`, `D28`, `D25`) | `OOD-12`, `OOD-13` | `OPEN_OWNER_DECISION` |
| تعريف `4220`/`5220` والمسار النهائي لمرتجع المورد بعد إلغاء `1290` | `OOD-14` | `OPEN_OWNER_DECISION` |
| تحديد رقم حساب الأستاذ العام النهائي لمفهوم `INVENTORY_ASSET_ACCOUNT` (عدم اعتماد `1210` تلقائياً وعدم اختراع رقم بديل؛ مراجعة شاملة لـ `CoA`) | `OOD-14` | `OPEN_OWNER_DECISION` |
| مواءمة التعارضات `C-ICFG-01..15` في مسودات `phase-b1/` و`phase-b1.5/` | `OOD-15` | `OPEN_OWNER_DECISION` |

---

## 14. Conflict Audit Table (تدقيق التعارضات في المواصفات النشطة)

| # | الملف | السطر / الموضع | المشكلة / التعارض المكتشف | التوصية | الحالة |
|---|---|---|---|---|---|
| **`C-ICFG-01`** | `COSTING_POLICY.md` | `L91, L97, L108` | يعرض **`5120 PPV`** كبديل ترحيل نشط عن `5115` ويدخله في معادلة الحفظ | تعطيل `5120` (`RESERVED_DISABLED`) وحصر تعديل التكلفة المباعة في `5115` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-ICFG-02`** | `COSTING_POLICY.md` | `L146–L151` | يرحّل مرتجع `FOC` عبر **`1290`** (`PROHIBITED_IN_GL`) و`4220`/`5220` غير المحسومتين (`OOD-14`) | إزالة `1290` وتقييد `4220`/`5220` بقرار `OOD-14`/`UFD-07` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-14`, `OOD-15`) |
| **`C-ICFG-03`** | `COSTING_POLICY.md` | `L29–L33, L152–L153` | لا يفصل بوضوح التكاليف غير المؤهلة للرسملة (`B18-DEC-02`) ولا يميز `Independent Samples`/`Compensation Goods` (`UFD-07`)، ويغفل `GRN Cost Provenance` و`PENDING_VALUATION` (`B18-DEC-01`) | تحديثه ليشير لهذه المواصفة (§4, §6, §7) | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-ICFG-04`** | `COST_REVALUATION_REMEDIATION.md` | `L3, L66, L71` | ما زال يوسَم `UFD-06` كـ "ينتظر توقيع المالك" و`CCF-04` كـ "ينتظر" (متجاوَز بتفويض المالك مع بقاء `HISTORICALLY_PARTIAL`) | تحديث حالة المرجعية دون ادعاء استعادة نص `CCF-04` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-13`, `OOD-15`) |
| **`C-ICFG-05`** | `FINANCIAL_SCENARIO_REPLAY.md` | **`L41`** | **خطأ حسابي ومرجعي:** `v1.0` يذكر `5120 PPV` وينتج `40M + 10M + 2M = 52M ≠ 55M` (نقص `3M`)! | تصحيح الحساب وتوضيح إلغاء `5120` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-ICFG-06`** | `FINANCIAL_SCENARIO_REPLAY.md` | `L83–L94, L98–L108` | يرحّل مرتجعات `C-52`/`FOC` عبر **`1290`** وفوائض الإشعارات عبر **`2115`** | تحديث السيناريوهات لإزالة `1290`/`2115` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-14`, `OOD-15`) |
| **`C-ICFG-07`** | `ACCOUNTING_POSTING_SPEC.md` | `L40, L41, L44, L55` | يدرج **`1250`** (دون حسم العلاقة مع **`1410`**)، و**`1290`**، و**`2115`**، و**`5120`** كحسابات مقترحة نشطة | مواءمته مع `CANONICAL_COA` و`OOD-10`/`OOD-14` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-10`, `OOD-14`, `OOD-15`) |
| **`C-ICFG-08`** | `FINANCIAL_DOMAIN_MODEL.md` | `L22–L26, L67–L71` | يذكر `PPV`/`1290`/`2115` ويغفل `GoodsInTransit` و`PENDING_VALUATION` وفصل `FOC` المستقل و`Compensation Goods` و`CostSourceProvenance` | إضافتها في جولة توحيد النماذج (`OOD-15`) | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-ICFG-09`** | `FINANCIAL_INVARIANTS.md` | `L30–L32, L43, L70` | `INV-C04`/`INV-C05` تشير لـ `5120`؛ `INV-A02`/`INV-R03` تشير لـ `1290`/`2115` | إسقاط الحسابات المحظورة وإضافة `ICFG-INV-*` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-ICFG-10`** | `FINANCIAL_EDGE_CASES.md` | `L5, L40–L80, L90–L100` | يبني مرتجع المورد على **`1290`** والإشعارات الدائنة على **`2115`**؛ ويغفل `PENDING_VALUATION` و`Goods in Transit` | مواءمة الحالات الحدية مع §4 و§6–§8 و§11 | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-03`, `OOD-04`, `OOD-15`) |
| **`C-ICFG-11`** | `EDGE_CASE_TEST_MATRIX.md` | `L35, L37, L40, L41, L60, L62, L75, L80` | يفترض `5120`/`1290`/`2115` في حالات `ET-C03/05/08/09`, `ET-P10`؛ وحالات `C-54-R` (`ET-A10/A12`) تقتصر على `PREPARED` دون `UNKNOWN_OUTCOME` | تحديث المصفوفة وتوسيع اختبارات `FOC`/`Landed`/`PENDING_VALUATION` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-ICFG-12`** | `phase-b1.5/OWNER_DECISION_CATALOG.md` | **`L117, L276–L280`** | **خلط عددي بين سيناريو بيع `4` وحدات وبيع `8` وحدات (`L277`)**، وإدراج `5120`/`1290`/`2115` كخيارات نشطة (`L276, L280`) | فصل السيناريوهين وتحديث الإشارات وفق `OWNER_DECISION_AUTHORITY_REGISTER.md` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-ICFG-13`** | `phase-b1.5/OWNER_DECISION_RECOMMENDATIONS.md` | **`L17, L48–L56`** | يعرض سيناريو **بيع `8` / إرجاع `8`** بوصفه «السيناريو المرجعي» ويخلط أرقام `44M`/`43M`/`40M` مع سيناريو `UFD-06` (**بيع `4` / إرجاع `2`**) | توضيح الفصل العددي وتثبيت `بيع 4 / إرجاع 2` مرجعاً حصرياً لـ `UFD-06` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-ICFG-14`** | `FINANCIAL_DOMAIN_MODEL.md` و`COSTING_POLICY.md` و`FINANCIAL_EDGE_CASES.md` | `FDM L22–23`, `FEC L110–121` | إحالات **`C-52`** (تخصيص كميات المرتجعات الخمس) و**`C-54-R`** (سلامة الأثر الخارجي) تحتاج تثبيت وسم `HISTORICALLY_PARTIAL` وربط `C-54-R` بـ `UFD-11` | وسم `HISTORICALLY_PARTIAL` والربط بـ `CANONICAL_PID` و`CANONICAL_SFL` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-13`, `OOD-15`) |
| **`C-ICFG-15`** | `19` مسودة نشطة في `phase-b1/` و`phase-b1.5/` + إحالات توضيحية في `APFC` (`4` أسطر؛ تنبيه `L347`) و`SFL` (`12` سطراً؛ تنبيه `L84`/`L404`) | راجع تقرير فحص `Phase B1.12.5.1` (`22` ملفاً نشطاً آخر يرد فيها الرمز `1210`، بما فيها `CANONICAL_CHART_OF_ACCOUNTS.md` المرجعي) | استخدام الرمز **`1210`** كحساب مخزون افتراضي بينما يصنّفه `CANONICAL_CHART_OF_ACCOUNTS.md` (`L52, L187`) ضمن **`PROPOSED_NOT_APPROVED`** (لا يُعتمَد تلقائياً ولا يُخترع له بديل) | استبدال `1210` اصطلاحياً بالمعرّف المفاهيمي `INVENTORY_ASSET_ACCOUNT` في المسودات النشطة عند المواءمة، وإبقاء رقم `GL` النهائي مفتوحاً في `OOD-14` دون تعديل `CANONICAL_CHART_OF_ACCOUNTS.md` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-14`, `OOD-15`) |

> **ملاحظة:** تم التوفيق بين هذه الوثيقة و[`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md) في **`Phase B1.12.5.1`** دون تعديل دليل الحسابات الموحّد ودون ترقية `1210`؛ أما الإحالات التوضيحية في `APFC` و`SFL` فتحمل أصلاً تنبيه `PROPOSED_NOT_APPROVED` (`APFC L347`، `SFL L84/L404`) وهي مسجلة ضمن `C-ICFG-15` للتنظيف الاصطلاحي الاختياري لاحقاً تحت `OOD-15`. ولم تُعدَّل المسودات القديمة ولا الأرشيفات (`archive-v1/`, `archive-v1.1/`).

---

## 15. Analytical Verification Checklist (`PROPOSED_NOT_EXECUTED`)

- مطابقة **`FOC` (`10 + 2 = 100,000`، استلام `8 + 1 = 9/12`):** `75,000 + 25,000 == 100,000` ✅ (مراجعة حسابية فقط — لم يُنفَّذ اختبار كود).
- مطابقة **`GRNI` (`UFD-05`):** `100,000 + 12,000 + 8,000 == 120,000 == AP`؛ `Inv(72k) + 5110(40k) + 5115(8k) == 120,000` ✅.
- مطابقة **`UFD-06` الحصري (بيع `4`، مرتجع `2`):** `Inv(44M) + Net 5110(10M) + Net 5115(1M) == 55M == AP` ✅ (مفصول تماماً عن بيع `8`).
- **لا يُدَّعى** تنفيذ أي اختبار JVM أو Robolectric أو `API 29` (`OOD-11`).

---

## 16. Prohibited Actions & `Schema Freeze`

- ممنوع تعديل Kotlin/Gradle/Manifest/Room/Schema JSON أو إنشاء DDL/SQL/Migrations أو تعديل الأرشيفات.
- ممنوع إنشاء حسابات جديدة، أو **اعتماد `1210` تلقائياً أو اختراع رقم حساب بديل لـ `INVENTORY_ASSET_ACCOUNT`**، أو استخدام `2115`/`1290`/`5120`، أو افتراض انتقال السيطرة بمجرد الشحن، أو رسملة تكاليف غير مؤهلة، أو اختراع تكلفة لـ `FOC` المستقل.
- **حالة `Schema Freeze`:** تبقى **`BLOCKED`** لحين إغلاق البوابات المفتوحة (`OOD-03..05`, `OOD-08..15`, `OOD-18`).

---

## 17. Versioning and Change Control

- **الإصدار الحالي:** `v1.1-canonical-draft` (`2026-12-20` — `Phase B1.12.5.1`: مصالحة صلاحية حساب المخزون باستبدال `1210` بالمعرّف المفاهيمي المؤقت `INVENTORY_ASSET_ACCOUNT` وإضافة `C-ICFG-15` وإبقاء رقم `GL` النهائي مفتوحاً في `OOD-14` دون تعديل `CANONICAL_CHART_OF_ACCOUNTS.md`).
- **الإصدار السابق:** `v1.0-canonical-draft` (`2026-12-20` — `Phase B1.12.5`).
- **قاعدة التغيير:** أي تعديل على `GRN Cost Provenance` أو `FOC` أو `Landed Costs` أو `GRNI` أو `Cost Revaluation Layers` أو تعيين رقم `GL` لحساب `INVENTORY_ASSET_ACCOUNT` يتطلب تسجيلاً في [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md) واعتماداً مستقلاً لدليل الحسابات ومواءمة المراجع الموحّدة الخمسة دون تعديل الأرشيفات التاريخية مطلقاً.
