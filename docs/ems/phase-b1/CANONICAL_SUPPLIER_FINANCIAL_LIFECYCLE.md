# المواصفة الموحّدة للدورة المالية الكاملة للمورد (`CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md`)

- **المشروع:** Pharmaceutical Ecosystem
- **المرحلة:** `Phase B1.12.4 — Canonical Supplier Financial Lifecycle`
- **الإصدار:** `v1.0-canonical-draft` (`2026-12-20`)
- **النطاق:** `DOCUMENTATION-ONLY — NO CODE / NO DATABASE CHANGES`
- **المراجع الأعلى والمرجعية الموحّدة:**
  - [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md)
  - [`../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)
  - [`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md)
  - [`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./CANONICAL_POSTING_AND_EVENT_IDENTITY.md)
  - [`CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md`](./CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md)
- **المواصفات النشطة المفحوصة:** [`SUPPLIER_PAYMENT_SPEC.md`](./SUPPLIER_PAYMENT_SPEC.md) *(متطابقة بايت-ببايت مع `archive-v1.1`!)*، [`ACCOUNTING_POSTING_SPEC.md`](./ACCOUNTING_POSTING_SPEC.md)، [`FINANCIAL_DOMAIN_MODEL.md`](./FINANCIAL_DOMAIN_MODEL.md)، [`FINANCIAL_EDGE_CASES.md`](./FINANCIAL_EDGE_CASES.md)، [`COSTING_POLICY.md`](./COSTING_POLICY.md)، [`FINANCIAL_INVARIANTS.md`](./FINANCIAL_INVARIANTS.md)، [`FINANCIAL_SCENARIO_REPLAY.md`](./FINANCIAL_SCENARIO_REPLAY.md)، [`EDGE_CASE_TEST_MATRIX.md`](./EDGE_CASE_TEST_MATRIX.md)، [`EXTERNAL_PAYMENT_STATE_MACHINE.md`](./EXTERNAL_PAYMENT_STATE_MACHINE.md)، [`phase-b1.5/OWNER_DECISION_CATALOG.md`](./phase-b1.5/OWNER_DECISION_CATALOG.md)، [`phase-b1.5/HISTORICAL_EVIDENCE_REGISTER.md`](./phase-b1.5/HISTORICAL_EVIDENCE_REGISTER.md).
- **حالة `Schema Freeze`:** **`BLOCKED`** — هذه الوثيقة توثيقية مفاهيمية فقط، ولا تنشئ جداول أو DDL أو Room Entities أو Migrations.

---

## 1. Purpose and Scope (الهدف والنطاق)

توحّد هذه الوثيقة الدورة المالية الكاملة للمورد من نشوء الالتزام التجاري حتى إغلاق وتسوية جميع المستحقات والأرصدة، وتغطّي العناصر الـ **`15`** التالية ككيانات ومستندات وأحداث **منفصلة تماماً**:

1. `Purchase Order / Commercial Agreement` (أمر الشراء / الاتفاق التجاري).
2. `Goods Receipt Note (GRN)` (إذن الاستلام المادي).
3. `GRNI` (`2120` — بضائع مستلمة غير مفوترة).
4. `Supplier Invoice` (`PurchaseInvoice` — فاتورة المورد التجارية).
5. `Accounts Payable` (`2110` — الذمم الدائنة).
6. `Supplier Advance` (`1310` — دفعة مقدمة للمورد وفق `D27 Model A`).
7. `Supplier Payment` (عملية دفع نقدي/بنكي للمورد وفق `UFD-11`).
8. `Payment Allocation` (تخصيص دفع/سلفة/رصيد مؤهل على فاتورة).
9. `Supplier Credit Note` (إشعار دائن من المورد — يُصنَّف قبل الترحيل).
10. `Supplier Claim` (`1315` — مطالبة مستقلة مثبتة ومصنّفة فقط).
11. `Supplier Set-off` (مستند مقاصة صريح غير تلقائي لنفس المورد).
12. `Supplier Return` (إرجاع مادي لبضاعة مقبولة ومفوترة — منفصل عن `Receiving Rejection`).
13. `Reversal and Correction` (العكس المالي والتصحيح الموثق).
14. `Partial Settlement` (التسوية الجزئية على مستوى المستند والدفعة).
15. `Period Close Interaction` (التفاعل مع الفترات المحاسبية المغلقة والمفتوحة).

**قاعدة فصل إلزامية:** يُمنع دمج أي مستندين أو حدثين تجاريين مختلفين لمجرد أنهما يخصان المورد نفسه.
**معيار النجاح:** منع ازدواج الدفعات والتخصيصات والمطالبات والإشعارات الدائنة والمقاصات، والحفاظ على قابلية تحويل المواصفة لاحقاً إلى نموذج قاعدة بيانات متسق بلا تناقضات جوهرية.

---

## 2. Authority and Historical Provenance (فصل السلطة ومصادر الحقيقة)

تلتزم كل قاعدة في هذه المواصفة بالوسوم الستة التالية دون خلط:

| الوسم | المعنى | هل يُعدّ نصاً تاريخياً مستعاداً أو اعتماد تنفيذ نهائي؟ |
|---|---|---|
| `HISTORICALLY_RECOVERED` | نص تاريخي أصلي كامل موجود حرفياً على القرص | **لا يوجد** نص أصلي كامل لـ `D25` أو `D27` أو `D23` أو `D28` أو `C-52` أو `C-54-R` |
| `HISTORICALLY_PARTIAL` | ملخص جزئي أو عنوان تاريخي فقط مع فقدان النص الأصلي | لا — (`D27 Model A`, `D25` conflict, `C-52`, `C-54-R`, `D23`, `D28`) |
| `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` | قرار مختار بتفويض المالك (مسجّل في `OWNER_DECISION_AUTHORITY_REGISTER.md`) | نعم كمرجع تصميمي (`UFD-05/06/08/09/11/12`, `RD-INV-01`, `B18-DEC-03/07/08/09`) |
| `PROPOSED_BY_ENGINEERING` | توصية هندسية أو هيكل تفصيلي مقترح | **لا** — لا يتحول إلى قرار مالك إلا باعتماد صريح |
| `OPEN_OWNER_DECISION` | مسألة لم تُحسم بعد وتحتاج قرار مالك | **لا** — يُمنع حسمها بالتخمين |
| `LEGAL_OR_ACCOUNTANT_VERIFICATION_REQUIRED` | شرط قانوني/ضريبي/محاسبي عراقي مطلوب قبل الإنتاج | **لا** — (`OOD-07`, `OOD-10`, والضوابط القانونية للمقاصة والضرائب) |

**حقيقة مرجعية موثقة بالبصمة:** الملف النشط [`SUPPLIER_PAYMENT_SPEC.md`](./SUPPLIER_PAYMENT_SPEC.md) ما زال **متطابقاً بايت-ببايت مع الأرشيف `archive-v1.1/SUPPLIER_PAYMENT_SPEC.md`** (`sha256=e3ad12794177f2cd48e888aa52d1ccd1482ab7326e7d77629b0b03bc38ed1b1c`)، ويحتوي إحالات قديمة متجاوَزة إلى `2115` و`1290` و`PREPARED→CONFIRMED` فقط؛ لذا تُقرأ قواعد دورة المورد من **هذه المواصفة الموحّدة** والمراجع الموحّدة الثلاثة السابقة حتى تنفيذ `OOD-15`.

---

## 3. Mandatory Chart of Accounts Binding (الالتزام الحرفي بدليل الحسابات الموحّد)

> **حظر إنشاء أو إعادة تعريف حسابات:** لا تنشئ هذه المواصفة أي حساب جديد، ولا تعيد تعريف أي حساب في [`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md).

### 3.1 الحسابات المسموحة في دورة المورد

| الحساب | الاسم والوظيفة الحصرية | الطبيعة | حالة السلطة | القيود الحاكمة |
|---|---|---|---|---|
| **`1310`** | `Supplier Advances` (سلف نقدية/بنكية مدفوعة مقدماً للمورد فقط) | مدين (أصل) | `ACTIVE_DESIGN_DEFINED` (`UFD-08`, `UFD-09`, `B18-DEC-09`) | **ممنوع** استخدامه للإشعارات الدائنة أو المطالبات أو `Set-off` التلقائي |
| **`1315`** | `Supplier Claims` (مطالبات مستقلة **مثبتة ومصنّفة فقط** تجاه المورد) | مدين (أصل) | `ACTIVE_DESIGN_DEFINED` (`UFD-09`, `B18-DEC-09`) | **ممنوع** جعله مستودعاً عاماً للإشعارات الدائنة أو المطالبات المتنازع عليها (`OOD-08`) |
| **`2110`** | `Accounts Payable` (الذمم الدائنة التجارية للموردين) | دائن (التزام) | `ACTIVE_DESIGN_DEFINED` (`UFD-09`, `B18-DEC-09`) | **ممنوع** إخفاء دفعات مقدمة كرصيد دائن سالب فيه، أو خلطه بـ `2120` |
| **`2120`** | `GRNI` (بضائع مستلمة غير مفوترة) | دائن (التزام وسيط) | `ACTIVE_DESIGN_DEFINED` (`UFD-05`, `UFD-09`, `UFD-12`) | وسيط بين `GRN` والفاتورة فقط؛ **ممنوع** دفع `SupplierPayment` عليه مباشرة |
| **`1410`** | `Recoverable Taxes` (ضرائب قابلة للاسترداد) | مدين (أصل ضريبي مشروط) | `CONDITIONAL_DESIGN_DEFINED` (`UFD-02`, `OOD-10`) | **ممنوع التفعيل** قبل التحقق الضريبي العراقي وحسم العلاقة مع `1250` المقترح سابقاً (`OOD-14`) |
| **`5110`** | `Historic COGS` (تكلفة البضاعة المباعة الأصلية) | مدين (مصروف) | `ACTIVE_DESIGN_DEFINED` (`UFD-06`, `UFD-09`) | **ثابت تاريخياً** لحظة البيع؛ لا يُعدَّل رجعياً بسبب فاتورة متأخرة أو مرتجع مورد |
| **`5115`** | `Retroactive COGS Adjustment` (تعديل تكلفة المبيعات اللاحق) | مدين/دائن | `ACTIVE_DESIGN_DEFINED` (`UFD-05`, `UFD-06`, `UFD-09`) | لحصة الكمية المباعة من فروق تكلفة/إعادة تقييم لاحقة أو فائض تخفيض يتجاوز مجمع `1210` |

### 3.2 الحسابات الممنوعة أو المحجوزة (`is_postable = false`)

| الحساب | الحالة في المرجع الموحّد | القيد الملزم |
|---|---|---|
| **`2115`** | **`RETIRED_RESERVED`** (ملغى ومحجوز) | يُمنع استخدامه كـ `Contra-AP` أو لتسجيل فوائض الإشعارات الدائنة أو المطالبات |
| **`1290`** | **`PROHIBITED_IN_GL`** (ممنوع في `GL`) | يُمنع ترحيل أي مرتجع مورد عبر `1290` في دفتر الأستاذ العام |
| **`5120`** | **`RESERVED_DISABLED`** (محجوز ومعطّل للترحيل) | يُمنع استخدامه لتجاوز توزيع فروق التكلفة بين `1210` و`5115` |

> **إشارة مرجعية:** الحسابات المساعدة `1110` (الصندوق)، `1120` (البنك/القنوات الإلكترونية)، و`1210` (المخزون) ما زالت بصفة `PROPOSED_NOT_APPROVED` ضمن مراجعة `CoA` الشاملة (`OOD-14`)، وتُذكر في القيود التوضيحية أدناه بوصفها الحسابات التوضيحية للطرف المقابل دون إقرارها نهائياً خارج `CANONICAL_CHART_OF_ACCOUNTS.md`. كما تبقى `4220`/`5220` غير محسومتين (`OOD-14`).

---

## 4. Separation of Documents & Commercial Events (فصل المستندات والأحداث)

| # | الكيان / المستند | أثر مخزني؟ | أثر على `GL`؟ | ملاحظة فصل إلزامية |
|---|---|---|---|---|
| 1 | `PO / Commercial Agreement` | لا | لا (`0` قيد) | التزام/اتفاق تجاري فقط؛ ليس `GRN` ولا فاتورة ولا ذمة دائنة |
| 2 | `Receiving Rejection` | لا يدخل المتاح للبيع | لا (`0` قيد) | رفض **قبل القبول** في `GRN`؛ ليس `Supplier Return` (`UFD-12`) |
| 3 | `GRN` (مقبول) | **نعم (`+`)** في `BatchCostPool` | `Dr 1210 / Cr 2120 GRNI` *(عند غياب الفاتورة)* | `GRN ≠ PurchaseInvoice ≠ SupplierPayment` |
| 4 | `Supplier Invoice` | لا (يُربط بـ `GrnInvoiceLink`) | `Dr 2120 GRNI` (+ `1410` مشروط + فرق `1210`/`5115`) `/ Cr 2110 AP` | تثبت الذمة التجارية فقط؛ ليست سداداً نقدياً |
| 5 | `Supplier Payment` | لا | عند `SUCCEEDED` فقط (`UFD-11`): يخفض `1110/1120` مقابل `2110` أو `1310` | يمر بحالات الدفع السبع؛ ليس `PaymentAllocation` |
| 6 | `Payment Allocation` | لا | إذا خصّص سلفة `1310`: `Dr 2110 / Cr 1310`؛ وإلا ربط تشغيلي `append-only` | لا يُخرج نقداً ولا يُحذف؛ يُعكس بصف عكسي صريح |
| 7 | `Supplier Advance` | لا | رصيد أصل مستقل في `1310` | لا يتحول تلقائياً إلى `Claim` أو `Credit Note` أو رصيد `AP` سالب |
| 8 | `Supplier Credit Note` | لا (لا تُستنتج كمية من القيمة!) | يتوقف على **التصنيف الإلزامي** (§8) | غير الموثق/غير المصنف = `0` قيد نهائي! |
| 9 | `Supplier Claim` | لا | يدخل `1315` **فقط** إذا كان مطالبة مستقلة مثبتة ومصنّفة | المتنازع عليه لا يُرحَّل تلقائياً إلى `1315` (`OOD-08`) |
| 10 | `Supplier Set-off` | لا | يصفّي `2110` مقابل أرصدة مؤهلة موثّقة لنفس المورد | **ليس تلقائياً**؛ مشروط بالتحقق القانوني العراقي (`OOD-07`) |
| 11 | `Supplier Return` | **نعم (`-`)** من دفعة مفوترة مقبولة | بقيمة دفترية فعلية وفق طبقات التكلفة (**بلا `1290`!**) | محظور على `GRN` مقبول غير مفوتر (`D25`/`UFD-12`)؛ **لا يُنشئ `CN` تلقائياً** |

---

## 5. Supplier Advances — `1310` (`D27 Model A`)

- **المرجعية:** `D27` (`HISTORICALLY_PARTIAL` — ملخص موضوعي `Model A` فقط) + `UFD-08` و`B18-DEC-09` (`OWNER_SELECTED_BY_DELEGATED_AUTHORITY`).
- **القواعد الملزِمة:**
  1. أي دفعة مقدمة أو دفعة زائدة مقبولة من المالك تُسجَّل حصراً كأصل في **`1310 Supplier Advances`** (معرف المورد إلزامي!).
  2. **لا تُسجَّل تلقائياً** كرصيد دائن/سالب داخل `2110 Accounts Payable`.
  3. **لا تتحول تلقائياً** إلى `Supplier Claim` (`1315`) أو إلى `Supplier Credit Note`.
  4. **الرصيد المتاح للتخصيص أو الاسترداد:**
     `advance_unallocated_minor = confirmed_advance_minor - SUM(active_allocations_minor) - SUM(active_setoffs_minor) - SUM(confirmed_refunds_minor)`.
     *(يُحظر أن يكون `< 0`؛ وكل صف يُنشأ بالربط مع `supplier_id` و`source_doc_id` و`payment_id`.)*

### 5.1 المثال المرجعي القياسي + تنبيه تصحيح اتجاه المدين/الدائن

> **تنبيه محاسبي جوهري (تصحيح اتجاه قيد التخصيص في نص المهمة):**
> ورد في نص الطلب السطران `Dr Supplier Advances 2,000,000 / Cr Accounts Payable 2,000,000` عند **تخصيص** دفعة مقدمة لفاتورة لاحقة. هذا الاتجاه **معكوس محاسبياً**: لأن `1310 Supplier Advances` حساب **أصل طبيعته مدين (`Dr`)** و`2110 Accounts Payable` حساب **التزام طبيعته دائن (`Cr`)**. لتخفيض الالتزام وتخفيض رصيد الدفعة المقدمة عند التخصيص يجب جعل **`2110` مديناً و`1310` دائناً** (وإلا تضاعفت الدفعة المقدمة إلى `4M` وزادت الذمم الدائنة إلى `5M`!). وهذا يتطابق مع `SUPPLIER_PAYMENT_SPEC.md:L50-52` و`FINANCIAL_SCENARIO_REPLAY.md:L101`.

**القيود المتوازنة الصحيحة (`IQD` — مع التحقق الكمي للأرصدة):**

1. **استلام فاتورة بقيمة `5,000,000 IQD`:** (مثلاً إقفال `GRNI` أو إثبات شراء) → `2110 AP = 5,000,000 Cr`.
2. **دفع `7,000,000 IQD` (`SUCCEEDED` بدليل موثق):**
   - `Dr 2110 Accounts Payable       5,000,000`
   - `Dr 1310 Supplier Advances      2,000,000`
   - `Cr 1110/1120 Cash/Bank         7,000,000`
   - *الأرصدة:* `2110 = 0`، **`1310 = 2,000,000 Dr`**.
3. **وصول فاتورة لاحقة بقيمة `3,000,000 IQD`:**
   - `Dr 1210/2120 Inventory/GRNI    3,000,000`
   - `Cr 2110 Accounts Payable       3,000,000`
   - *الأرصدة:* `2110 = 3,000,000 Cr`، `1310 = 2,000,000 Dr`.
4. **تخصيص `2,000,000 IQD` من الدفعة المقدمة لتسوية الفاتورة اللاحقة (`PaymentAllocation`):**
   - **`Dr 2110 Accounts Payable     2,000,000`** *(يخفض الالتزام)*
   - **`Cr 1310 Supplier Advances    2,000,000`** *(يخفض أصل الدفعة المقدمة)*
   - *الأرصدة:* `1310 = 0`، **`2110 = 1,000,000 Cr`**. *(صفر حركة نقدية جديدة!)*
5. **في المسار البديل — استرداد الدفعة المقدمة بقيمة `2,000,000 IQD` (بدلاً من تخصيصها):**
   - `Dr 1110/1120 Cash/Bank         2,000,000`
   - `Cr 1310 Supplier Advances      2,000,000`
   - *سقف الاسترداد:* `refund_minor <= advance_unallocated_minor`. *يُحظر استرداد جزء مخصّص بالفعل قبل عكس التخصيص صراحةً!*

### 5.2 الضوابط الإلزامية للدفعات المقدمة
- **هوية المورد:** يجب أن يطابق `supplier_id` في الدفعة المقدمة `supplier_id` في الفاتورة أو الاسترداد أو المقاصة (`CROSS_SUPPLIER_ALLOCATION_FORBIDDEN`).
- **مرجع المصدر:** ربط كل دفعة مقدمة بـ `payment_id` ودليل `proof_ref` (والفاتورة/أمر الشراء إن توفر).
- **العكس والاسترداد:** عكس تخصيص سلفة لا يحذف الدفعة الأصلية ولا الفاتورة؛ بل ينشئ حركة عكس تخصيص تعيد الرصيد المتاح في `1310` وتفتح المتبقي المستحق في `2110` مع مراعاة الفترة المحاسبية (§12).
- **التزامن (`D23` — `HISTORICALLY_PARTIAL` + `PROPOSED_BY_ENGINEERING`):** قراءة الرصيد المتاح والتحقق `amount <= advance_unallocated_minor` وإدراج التخصيص/الاسترداد/المقاصة يجب أن تتم داخل **معاملة كتابة ذرية واحدة** بقفل كاتب وحيد (`BEGIN IMMEDIATE` مقترح؛ التفاصيل الكاملة معلّقة في `OOD-12` واختبار API 29 في `OOD-11`).

---

## 6. Accounts Payable (`2110`) & `GRNI` (`2120`)

**مبدأ الفصل المطلق (`OWNER_SELECTED_BY_DELEGATED_AUTHORITY`):**
`PurchaseInvoice ≠ GRN ≠ SupplierPayment ≠ PaymentAllocation`.

### 6.1 دورة `GRNI` (`2120`) و`AP` (`2110`)

- **ربط سطر-بسطر عبر `GrnInvoiceLink` (`PROPOSED_BY_ENGINEERING`):**
  - `SUM(linked_invoiced_qty FOR grn_line_id) <= grn_line.accepted_received_qty`.
  - `SUM(linked_invoiced_qty FOR invoice_line_id) <= invoice_line.billed_qty`.
  - **لا تُستبدل `2120` بـ `2110` ولا يُسجَّل نقد على `2120`.**

### 6.2 تحليل الحالات السبع لدورة الاستلام والفوترة

| الحالة | المعالجة المعتمدة / المقترحة | السلطة / القيد المفتوح |
|---|---|---|
| **1. الاستلام الجزئي** | كل `GRN` مقبول يضيف دفعة مستقلة (`BatchCostPool`) ويثبّت `Dr 1210 / Cr 2120` للكمية المقبولة فعلياً فقط | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **2. الفوترة الجزئية** | ربط الفواتير المتتابعة بـ `GRN` عبر `GrnInvoiceLink`؛ يبقى الجزء غير المفوتر رصيداً مفتوحاً في `2120 GRNI` | `PROPOSED_BY_ENGINEERING` |
| **3. الاستلام دون فاتورة** | `Dr 1210 / Cr 2120` بتكلفة الاستلام المعتمدة؛ **وإذا غابت التكلفة الموثقة تدخل `PENDING_VALUATION`** (سياسة البيع أثناءها مفتوحة في **`OOD-18`**!) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` + `OOD-18` |
| **4. الفاتورة دون استلام** | **لا تُضاف كمية للمخزون** قبل وصول `GRN` فعلي؛ وإن دُفع مبلغ قبل `GRN` يُقيّد في **`1310 Supplier Advances`**. *(معالجة `Goods in Transit` وانتقال السيطرة مفتوحة في **`OOD-03`**!)* | `UFD-08` + **`OOD-03`** |
| **5. الفروق بين تكلفة الاستلام والفاتورة** | توزيع وفق `UFD-05`: نسبة الكمية المتبقية إلى **`1210`** ونسبة الكمية المباعة إلى **`5115`** مع إبقاء **`5110` ثابتاً** وعدم استخدام **`5120`**! | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-05`, `UFD-09`) |
| **6. الفواتير المتأخرة (بعد إغلاق الفترة)** | لا إعادة فتح تلقائية للفترة المغلقة؛ تُرحَّل في فترة `OPEN` مع `occurred_at` الأصلي و`original_period_id` وربط `GRN` (`CANONICAL_APFC` §7) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-05`, `OOD-09`) |
| **7. المرتجعات قبل الفوترة وبعدها** | **قبل الفوترة (بعد قبول `GRN`):** **محظور** وفق `D25` و`UFD-12` (مع فصل **رفض الاستلام قبل قبوله** كمسار مسموح لا يُعدّ مرتجعاً). **بعد الفوترة:** مسموح بقيود الكميات والتكلفة (§11). | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-12`) + `D25` (`HISTORICALLY_PARTIAL`) |

> **مسائل مفتوحة دون اختلاق:**
> - **رفض الفاتورة التجارية (`Invoice Rejection`) ونزاع الاستلام/نقص الشحنة (`Receipt Dispute / Shipment Loss`):** لم تُحسم قواعدها التفصيلية بعد وتُبقى **`OPEN_OWNER_DECISION`** (`OOD-04`, `OOD-08`).
> - **`Landed Cost` المتأخر بعد البيع الجزئي وإغلاق الفترة:** مفتوح في **`OOD-05`**.

---

## 7. Supplier Payments & Payment Allocations

### 7.1 الفصل الإلزامي بين المفاهيم الخمسة
`SupplierPayment` ≠ `PaymentAllocation` ≠ `SupplierAdvance` ≠ `SupplierCreditNote` ≠ `SupplierSet-off`.

### 7.2 البيانات الإلزامية لكل `SupplierPayment`
كل دفعة تحمل: `payment_id` (هوية فريدة)، `supplier_id`، `source_channel` (نقد/بنك/محفظة/بطاقة)، `amount_minor` (`> 0`)، `currency` (`IQD` ومقياس `money_scale = 1000`)، `status` (ضمن الحالات السبع المعتمدة في **`UFD-11`**: `PREPARED`، `EXECUTING`، `SUCCEEDED`، `FAILED`، `UNKNOWN_OUTCOME`، `NEEDS_RECONCILIATION`، `CANCELLED`)، `proof_ref` / `external_tx_id` عند `SUCCEEDED`، والطوابع الزمنية الأربعة (`occurred_at`, `recorded_at`, `posted_at`, `accounting_date`).

> **قاعدة `UFD-11` الملزِمة:** لا يُنشأ `PostingGroup` ولا يتغير `1110/1120/1310/2110` إلا عند وصول الدفع إلى **`SUCCEEDED`** بدليل موثق. ويُحظر `auto-retry` و`CANCELLED` من `UNKNOWN_OUTCOME`/`NEEDS_RECONCILIATION`، ولا يُدَّعى `exactly-once` دون دعم مزوّد الدفع.

### 7.3 الأنماط المسموحة والمحظورة في `PaymentAllocation`

- **مسموح:**
  1. دفعة واحدة مخصصة لعدة فواتير (`1 → N`).
  2. عدة دفعات (أو دفعة + سلفة + مقاصة) مخصصة لفاتورة واحدة (`N → 1`).
  3. دفعات جزئية (`PARTIALLY_PAID`).
  4. دفعات غير مخصصة مؤقتاً (تبقى في `1310` وفق `D27 Model A` إن كانت قبل/فوق فاتورة).
  5. تخصيص دفعة مقدمة (`1310`) لفاتورة لاحقة.
  6. عكس تخصيص صريح دون حذف الدفعة أو الفاتورة الأصلية.
- **ممنوع قطعياً:**
  1. التخصيص بأكثر من الرصيد المتاح للدفعة/السلفة/الإشعار/المطالبة.
  2. تخصيص دفعة أو سلفة لمورد مختلف (`supplier_id` mismatch).
  3. استهلاك الرصيد نفسه مرتين (عبر تخصيص مزدوج أو تخصيص + استرداد أو تخصيص + مقاصة).
  4. تجاوز الرصيد المفتوح للفاتورة دون معالجة مستقلة موثقة (مثل تحويل الفائض صراحةً إلى `1310` بموافقة سياسة المالك `UFD-08`).
- **التزامن والمعاملات الذرية:** كل تخصيص/عكس تخصيص/استرداد يُفحص رصيده ويُكتب داخل معاملة ذرية واحدة (`BEGIN IMMEDIATE` مقترح — `D23` `HISTORICALLY_PARTIAL`، `OOD-12`، `OOD-11`). كما يحمل كل أمر `Idempotency Identity` منفصلة (`D28` `HISTORICALLY_PARTIAL`، `CANONICAL_PID` §10).

---

## 8. Supplier Credit Notes (`B18-DEC-03`)

- **المرجعية:** `B18-DEC-03` و`UFD-09` و`B18-DEC-09` (`OWNER_SELECTED_BY_DELEGATED_AUTHORITY`) + `C-52` (`HISTORICALLY_PARTIAL`).
- **التصنيف الإلزامي قبل أي ترحيل:**

| التصنيف | الوصف | الحساب / المسار المحاسبي | هل يدخل `1315`؟ |
|---|---|---|---|
| **1. `Purchase Price Reduction`** | تخفيض سعر شراء مرتبط بفاتورة/استلام/بضاعة | يُربط بالفاتورة أو `GRN` أو المخزون (`1210`) أو `5115` (للمباع) وفق سبب التخفيض وتكلفة الدفعة (**بلا `5120` وبلا تعديل `5110`!**) | **لا** |
| **2. `Damage / Missing Goods Compensation`** | تعويض تلف أو نقص بضاعة مرتبط بشحنة/مرتجع/اتفاق | يُقيَّم وفق ارتباطه بالشحنة والمخزون والذمة وبانتظار حسم **`OOD-04`** (فقدان الشحن) و**`OOD-08`** (المتنازع عليه) | **لا تلقائياً** (فقط لو تحقق كـ مطالبة مستقلة مثبتة) |
| **3. `Independent Confirmed Claim`** | تعويض/مطالبة مستقلة **مثبتة بدليل موثّق** لا تمثل تخفيض سعر | يمكن إدراجه في **`1315`** **فقط** عند استيفاء شروط الإثبات الكاملة في §9 | **نعم — مشروطاً بالإثبات والتصنيف** |
| **4. `Unknown / Unverified Credit`** | إشعار غير موثق أو غير واضح السبب أو قيد نزاع | **يُحظر ترحيل أي قيد نهائي!** يُحفظ كمسودة/حالة معلقة بانتظار التصنيف والتحقق | **لا مطلقاً** |

- **قواعد منع التكرار والخلط:**
  - **لا يُحوَّل كل `Credit Note` تلقائياً إلى `1315`** ولا إلى **`2115` الملغى**.
  - **منع الاستهلاك المزدوج أو التخصيص الزائد:** `SUM(active_allocations + active_setoffs + confirmed_refunds FOR credit_note) <= credit_note.verified_available_amount_minor`.
  - **الكمية ≠ القيمة (`C-52` الجزئي):** لا تُستنتج الكميات المخزنية المرتجعة أبداً من قيمة الإشعار الدائن.
  - **لا يُخلط `Credit Note` مع `Supplier Claim` أو `Supplier Payment` أو `Supplier Advance` أو `Supplier Set-off`.**
- **مسألة مفتوحة (`OOD-06` — `OPEN_OWNER_DECISION`):** **إشعار دائن واحد يحتوي على عدة أغراض أو تصنيفات.** لا يُفترض قبول التقسيم التلقائي قبل اعتماد قواعد التفكيك والتصنيف لكل سطر.

---

## 9. Supplier Claims — `1315`

- **الوظيفة الحصرية:** المطالبات المستقلة **المثبتة والمصنّفة** تجاه المورد فقط (`UFD-09`, `B18-DEC-09`).
- **البيانات الإلزامية التسع لكل `SupplierClaim`:**
  1. `claim_source` (مصدر المطالبة والحدث المنشئ).
  2. `supporting_doc_ref` (المستند الداعم وإثبات إقرار المورد/الجهة المختصة).
  3. `supplier_id` (هوية المورد).
  4. `amount_minor` (`> 0`).
  5. `currency` (`IQD`, `money_scale = 1000`).
  6. `proven_at` (تاريخ الإثبات الفعلي — منفصل عن `occurred_at`/`accounting_date`).
  7. `approval_status` (حالة الاعتماد: مثبَتة ومعتمدة مقابل معلّقة/متنازع عليها).
  8. `settlement_status` (حالة التحصيل أو المقاصة: غير مسدَّدة، مسدَّدة جزئياً، مسدَّدة كلياً).
  9. `remaining_unused_minor` (الرصيد غير المستخدم المشتق — يمنع تجاوزه!).
- **المحظورات القاطعة:**
  - **لا تُسجَّل المطالبات المتنازع عليها أو غير المثبتة تلقائياً في `1315`** (`OOD-08` مفتوح!).
  - **لا تتحول الدفعات المقدمة (`1310`) إلى مطالبات (`1315`).**
  - **لا تتحول الإشعارات الدائنة إلى مطالبات مستقلة دون تصنيف وأدلة موثقة.**
  - **لا يُسمح باستهلاك المطالبة مرتين** (تحصيل + مقاصة أو مقاصتان متزامنتان).

---

## 10. Supplier Set-off (المقاصة الصريحة مع المورد)

- **المرجعية:** `B18-DEC-03` و`B18-DEC-09` (`OWNER_SELECTED_BY_DELEGATED_AUTHORITY`) + `OOD-07` (`LEGAL_OR_ACCOUNTANT_VERIFICATION_REQUIRED`).
- **القواعد التصميمية الملزِمة:**
  1. **المقاصة ليست تلقائية أبداً** (يُمنع أي تصفير تلقائي بين `2110` و`1310` أو `1315`).
  2. يجب إنشاء **`Supplier Set-off Document`** صريح وموقّع/معتمد.
  3. **نفس المورد فقط** وفق السياسة الحالية (`supplier_id` موحّد على كل أطراف المقاصة).
  4. يجب تحديد **مصادر الالتزامات** (فواتير `2110` المحددة) و**مصادر الأرصدة المقابلة** (دفعة مقدمة `1310` محددة، أو مطالبة مثبتة `1315` محددة، أو إشعار دائن مصنّف مؤهل).
  5. يجب تحديد **المبلغ المستخدم من كل مصدر** على حدة (`SUM(sources) == SUM(targets)`).
  6. **منع التجاوز والازدواج:** داخل معاملة ذرية واحدة (`D23`), يُتحقق أن المبلغ المستخدم من كل مصدر `<=` رصيده غير المستخدم، ولا يُسمح باستخدام المبلغ نفسه في مقاصة أخرى أو تخصيص أو استرداد.
  7. **دعم العكس الموثق:** عكس مستند المقاصة ينشئ `REVERSAL` مستقلاً يعيد الأرصدة لأصولها دون حذف مستند المقاصة الأصلي.
- **شرط قانوني ومحاسبي مفتوح (`OOD-07` — `LEGAL_OR_ACCOUNTANT_VERIFICATION_REQUIRED`):** لا تفترض هذه المواصفة أن كل مستند يسمح قانونياً بالمقاصة؛ يجب التحقق القانوني والمحاسبي العراقي قبل الإنتاج، خصوصاً في المطالبات المتنازع عليها (`OOD-08`) والإشعارات متعددة الأغراض (`OOD-06`) أو حالات تعثّر/إعسار المورد.

---

## 11. Supplier Returns (مرتجعات الموردين)

- **الفصل الإلزامي:** `SupplierReturn` ≠ `GoodsReceipt (GRN)` ≠ `Receiving Rejection` ≠ `SupplierCreditNote` ≠ `SupplierClaim`.
- **تحليل الحالات الست:**

| الحالة | السلوك التصميمي | السلطة |
|---|---|---|
| **1. رفض البضائع قبل قبول الاستلام (`Receiving Rejection`)** | عملية منفصلة قبل إدخال البضاعة للمخزون؛ **ليست `Supplier Return`** ولا تدخل `BatchCostPool` ولا تولّد قيد `1290` أو `2110` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-12`) |
| **2. المرتجع بعد قبول `GRN` وقبل الفوترة** | **محظور حالياً** وفق قيد **`D25`** وبديله المختار **`UFD-12`** (`UNBILLED_GRN_RETURN_BLOCKED_BY_D25`)؛ يُحجز التالف في `QUARANTINE` لحين الفوترة أو قرار مالك | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-12`) + `D25` (`HISTORICALLY_PARTIAL`) |
| **3. المرتجع بعد الفوترة** | مسموح ضمن كميات الدفعة المرتبطة بالفاتورة وقيود `C-52` الجزئية؛ تُعكس **القيمة الدفترية الفعلية** للدفعة (ولا يُستخدم **`1290` في `GL`!**) | `UFD-09`, `B18-DEC-08` *(التوجيه المقابل في `GL` عند تعليق الاستلام بانتظار قرار `OOD-14`/مراجعة `CoA` — `OPEN_OWNER_DECISION`!)* |
| **4. المرتجع الجزئي** | يُحسب بتناسب الدفعة (`Remaining Pool-Proportional` + `Remainder Sweep`) دون تجاوز `remaining_qty` للدفعة أو الكمية المفوترة | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-08`) + `PROPOSED_BY_ENGINEERING` |
| **5. المرتجع بعد إعادة تقييم التكلفة** | يستخدم **القيمة الدفترية الفعلية المحدّثة** وفق طبقات `CostRevaluationLayer` دون تعديل قيود تاريخية أو `5110` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-06`, `B18-DEC-08`) |
| **6. المرتجع بعد إغلاق الفترة** | **لا يعيد فتح الفترة الأصلية تلقائياً**؛ يُرحّل في فترة `OPEN` بمرجع المستند والفترة الأصلية (`CANONICAL_APFC` §8) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`OOD-09`) |

- **قاعدة حاسمة:** **لا يُنشئ المرتجع إشعاراً دائناً تلقائياً.** يصل `SupplierCreditNote` كمستند مستقل يُصنَّف وفق §8.
- **ملاحظة حول فروق قيمة المرتجع و`FOC`:** استخدام `4220`/`5220` لتباين إرجاع `FOC` (`UFD-07`) ما زال مشروطاً بتعريفهما الوظيفي ضمن `OOD-14` (`CANONICAL_CHART_OF_ACCOUNTS.md`).

---

## 12. Reversals and Corrections (العكس والتصحيح)

بالتوافق التام مع [`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./CANONICAL_POSTING_AND_EVENT_IDENTITY.md) و[`CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md`](./CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md):

1. **لا حذف ولا تعديل مباشر:** يُمنع `UPDATE`/`DELETE` على أي دفعة أو تخصيص أو مقاصة أو إشعار دائن أو مطالبة أو قيد `GL` مرحَّل (`append-only`).
2. **`Reversal` ≠ `Adjustment`:** العكس (`REVERSAL`) يلغي أثر `PostingGroup` أصلية كاملةً بقلب كل `Dr`/`Cr` وربط `reversal_of_group_id`؛ أما التعديل الجزئي أو السعري فينشئ مستند تسوية/تعديل مستقل (`ADJUSTMENT` أو `Credit Note` مصنّف).
3. **منع العكس المزدوج وعكس العكس:** `reversal_of_group_id` فريد، ويُحظر عكس قيد عكسي (`PID-INV-05`).
4. **الحفاظ على المرجع والمورد:** كل عكس يحتفظ بـ `supplier_id` و`source_doc_id` و`root_doc_id` و`root_posting_group_id`.
5. **احترام الفترة المحاسبية المغلقة:** إن وقع الخطأ في فترة `CLOSED`، يُرحّل العكس في فترة `OPEN` بـ `accounting_date` جديد ومرجع الأصل والفترة الأصلية — **دون إعادة فتح تلقائية**.
6. **تحقّق الرصيد المتاح بعد العكس:** عند عكس تخصيص أو مقاصة، لا يُعاد استخدام المبلغ الذي حُرّر في عملية جديدة إلا بعد إتمام العكس ذرياً والتحقق من الرصيد المتاح الفعلي (ومنع استخدام نفس المبلغ إذا كانت الدفعة الأصلية نفسها قد استُردّت أو عُكست!).

---

## 13. Reference Financial Scenarios (`A–H` — `PROPOSED_NOT_EXECUTED`)

> **تنبيه أمانة:** جميع السيناريوهات الثمانية أدناه هي **حالات تحليل ومواصفة فقط (`PROPOSED_NOT_EXECUTED`)** — **لم يُدَّعَ تنفيذها** في كود أو اختبارات.

### السيناريو A — دفعة زائدة (`D27 Model A` + تصحيح اتجاه قيد التخصيص)
- المعطيات: فاتورة `5,000,000 IQD` (`2110 Cr`)، دفع `7,000,000 IQD` (`SUCCEEDED`)، ثم فاتورة ثانية `3,000,000 IQD` وتخصيص `2,000,000 IQD`.
- القيود المتوازنة:
  1. الدفع: `Dr 2110 5,000,000` + `Dr 1310 2,000,000` / `Cr 1110/1120 7,000,000` (`Dr == Cr == 7M`). → `2110 = 0`، `1310 = 2M Dr`.
  2. الفاتورة الثانية: `Dr 1210/2120 3,000,000` / `Cr 2110 3,000,000`. → `2110 = 3M Cr`، `1310 = 2M Dr`.
  3. **التخصيص الصحيح (تصحيح اتجاه نص المهمة!):** **`Dr 2110 2,000,000` / `Cr 1310 2,000,000`** → **`1310 = 0`، `2110 = 1,000,000 Cr`**.

### السيناريو B — تخصيص متزامن لدفعة مقدمة (`Concurrency / D23`)
- المعطيات: رصيد متاح في `1310` = `1,000,000 IQD`. محاولتان متزامنتان لتخصيص `700,000 IQD` لكل منهما على فاتورتين لنفس المورد.
- القاعدة: قفل ذري ومعاملة كتابة واحدة؛ تفحص المعاملة الأولى المتاح (`1,000k >= 700k`) فتنجح ويصبح المتبقي **`300,000 IQD`**. تفحص الثانية المتاح (`300k < 700k`) فتُرفض بـ **`INSUFFICIENT_ADVANCE_BALANCE`**. **لا ينجح التخصيصان معاً.**

### السيناريو C — إشعار دائن مزدوج (`Credit Note Cap`)
- المعطيات: `SupplierCreditNote` مصنّف ومثبّت بقيمة متاحة `300,000 IQD`. محاولتا تخصيص: `200,000` ثم `150,000`.
- القاعدة: ينجح تخصيص `200,000` ويصبح `remaining_available = 100,000`. تُرفض محاولة `150,000` (`100k < 150k` → **`CREDIT_NOTE_BALANCE_EXCEEDED`**).

### السيناريو D — مقاصة صريحة (`Supplier Set-off` — مشروطة قانونياً بـ `OOD-07`)
- المعطيات (نفس المورد): دفعة مقدمة `1310 = 2,000,000 Dr` + مطالبة مثبتة `1315 = 500,000 Dr` + ذمم دائنة `2110 = 3,000,000 Cr`. يتم إنشاء `Supplier Set-off Document` صريح ومعتمد بقيمة `2,500,000` (بشرط جواز طبيعة المستندات قانونياً وفق `OOD-07`!).
- القيد المتوازن عند استيفاء `OOD-07`:
  - `Dr 2110 Accounts Payable   2,500,000`
  - `Cr 1310 Supplier Advances  2,000,000`
  - `Cr 1315 Supplier Claims      500,000`
  - *الأرصدة النهائية:* `1310 = 0`، `1315 = 0`، **`2110 = 500,000 Cr`**. (`Dr == Cr == 2,500,000`.)

### السيناريو E — مطالبة مستقلة مثبتة (`1315`)
- المعطيات: تعويض مستقل مثبت بدليل مكتوب من المورد لا يمثل تخفيض سعر شراء (مثلاً `400,000 IQD` تعويض تأخير/تلف منفصل مستوفي شروط §9 التسع).
- التقييم: يدخل `1315` مديناً (`Dr 1315 Supplier Claims 400,000`) **فقط بعد تحقق الإثبات والتصنيف**. أما الطرف الدائن فيتوقف على السبب/التعريف المحاسبي المعتمد (**لا يُفترض حساب إيراد/مكسب غير معتمد مثل `4220` قبل حسم `OOD-08`/`OOD-14`!**). وإن كانت المطالبة متنازعاً عليها: **`0` قيد في `1315`**.

### السيناريو F — إشعار دائن غير موثق أو غير مصنّف
- المعطيات: وصول `Credit Note` بقيمة `600,000 IQD` دون سبب واضح أو إثبات.
- المعالجة: التصنيف = **`Unknown / Unverified Credit`** ← **`0` قيد `GL` نهائي**، لا يخفض `2110`، لا يدخل `1315` ولا `1310` ولا `2115`؛ يبقى معلّقاً حتى استكمال الأدلة والتصنيف (`B18-DEC-03`).

### السيناريو G — دفعة أو فاتورة متأخرة بعد إغلاق الفترة
- المعطيات: فترة الشهر السابق `CLOSED`. تصل فاتورة متأخرة أو تتأكد دفعة خارجية `SUCCEEDED` (`UFD-11`) كانت `UNKNOWN_OUTCOME` تخص تلك الفترة.
- المعالجة: **لا إعادة فتح تلقائية ولا تعديل لقيود الفترة المغلقة.** تُرحّل العملية في فترة `OPEN` بـ `accounting_date` جديد، مع الاحتفاظ بـ `occurred_at` الأصلي و`original_doc_id` و`original_period_id` (`CANONICAL_APFC` §7).

### السيناريو H — عكس تخصيص سابق (`Unallocation Reversal`)
- المعطيات: سبق تخصيص `2,000,000 IQD` من دفعة مقدمة (`1310`) على فاتورة (`2110`) بقيد `Dr 2110 2M / Cr 1310 2M` (مجموعة أصلية `G_orig`). تبيّن أن التخصيص رُبط بالفاتورة الخطأ.
- المعالجة (بلا حذف الدفعة أو الفاتورة أو `G_orig`): إنشاء مجموعة `REVERSAL` (`G_rev`) تشير إلى `reversal_of_group_id = G_orig`:
  - **`Dr 1310 Supplier Advances  2,000,000`**
  - **`Cr 2110 Accounts Payable   2,000,000`**
  - *النتيجة:* عودة `2,000,000` للرصيد غير المخصّص في `1310`، وعودة الفاتورة `2110` مفتوحة بـ `2,000,000` (ويُرحَّل `G_rev` في فترة `OPEN` إن كانت فترة `G_orig` مغلقة!).

---

## 14. Invariants (الثوابت المفاهيمية لدورة المورد — `SFL-INV-01..14`)

| ID | الثابت | مستوى السلطة |
|---|---|---|
| **`SFL-INV-01`** | لا دمج بين `PO`, `GRN`, `ReceivingRejection`, `PurchaseInvoice`, `SupplierPayment`, `PaymentAllocation`, `SupplierAdvance`, `SupplierCreditNote`, `SupplierClaim`, `SupplierSetOff`, `SupplierReturn` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **`SFL-INV-02`** | `1310` مخصص حصراً للسلف النقدية/البنكية (`D27 Model A`)، `1315` للمطالبات المستقلة المثبتة فقط، `2110` للذمم الدائنة، `2120` لـ `GRNI` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-08`, `UFD-09`, `B18-DEC-09`) |
| **`SFL-INV-03`** | صفر قيود `GL` على **`2115`** (`RETIRED_RESERVED`) أو **`1290`** (`PROHIBITED_IN_GL`) أو **`5120`** (`RESERVED_DISABLED`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-09`) |
| **`SFL-INV-04`** | لكل سلفة/دفعة/مطالبة/إشعار: مجموع التخصيصات النشطة + المقاصات النشطة + الاستردادات المؤكدة `<=` الرصيد المؤكد المتاح | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-08`, `B18-DEC-03`) |
| **`SFL-INV-05`** | كل تخصيص أو مقاصة أو استرداد يشترط تطابق `supplier_id` عبر جميع الأطراف | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **`SFL-INV-06`** | لا `PostingGroup` لـ `SupplierPayment` قبل وصوله إلى `SUCCEEDED` بدليل موثق (`UFD-11`)؛ ولا `auto-retry` على `UNKNOWN_OUTCOME` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-11`) |
| **`SFL-INV-07`** | لا ترحيل نهائي لـ `SupplierCreditNote` غير موثق أو غير مصنّف (`Unknown / Unverified`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-03`) |
| **`SFL-INV-08`** | لا إدراج تلقائي لمطالبة متنازع عليها أو غير مثبتة في `1315` (`OOD-08`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-09`, `B18-DEC-09`) |
| **`SFL-INV-09`** | لا مقاصة تلقائية؛ كل مقاصة تتطلب `Supplier Set-off Document` صريحاً (وشروط `OOD-07` قبل الإنتاج) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-03`, `B18-DEC-09`) |
| **`SFL-INV-10`** | يُحظر إرجاع `GRN` مقبول وغير مفوتر (`D25`/`UFD-12`)؛ و`Receiving Rejection` منفصل تماماً عن `Supplier Return` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-12`) |
| **`SFL-INV-11`** | لا يُنشأ `SupplierCreditNote` تلقائياً لمجرد وقوع `SupplierReturn`؛ ولا تُستنتج كميات مخزنية من قيمة `Credit Note` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-12`) + `HISTORICALLY_PARTIAL` (`C-52`) |
| **`SFL-INV-12`** | لكل سطر `GRN`: `SUM(linked_invoiced_qty) <= accepted_received_qty` (`GrnInvoiceLink`) | `PROPOSED_BY_ENGINEERING` |
| **`SFL-INV-13`** | الدفعات والتخصيصات والمقاصات والقيود المرحَّلة `append-only`؛ العكس يتم بمجموعة `REVERSAL` مستقلة بلا حذف أو عكس مزدوج | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`CANONICAL_PID`) |
| **`SFL-INV-14`** | أي مستند متأخر أو عكس أو مرتجع بعد إغلاق الفترة يُرحَّل في فترة `OPEN` بمرجع الأصل دون إعادة فتح تلقائية | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`CANONICAL_APFC`) |

---

## 15. Conflict Audit Table (تدقيق التعارضات في المواصفات النشطة)

| # | الملف | السطر / الموضع | المشكلة / التعارض المكتشف | التوصية | الحالة |
|---|---|---|---|---|---|
| **`C-SFL-01`** | `SUPPLIER_PAYMENT_SPEC.md` | **كامل الملف** (`sha256` مطابق لـ `archive-v1.1`) | الملف النشط `v1.1` **متطابق بايت-ببايت مع `archive-v1.1/SUPPLIER_PAYMENT_SPEC.md`** (`e3ad1279...`) ولم يُحدَّث في `B1.4` ولا بعد قرارات `UFD-08/09/11/12` | إعادة مواءمته ضمن `OOD-15` استناداً لهذه المواصفة | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-SFL-02`** | `SUPPLIER_PAYMENT_SPEC.md` | `L5, L21, L61, L63, L65, L71, L90, L107, L108` | يوجّه فوائض `SupplierCreditNote` إلى **`2115`** (`Contra-AP`) الملغى والمحجوز (`RETIRED_RESERVED`) | حذف `2115` ومواءمة §8–§9 (تصنيف `CN` و`1315` المثبت فقط) | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-SFL-03`** | `SUPPLIER_PAYMENT_SPEC.md` | `L5, L20` | يرحّل `PurchaseReturn` عبر **`1290 Pending Return`** الممنوع في `GL` (`PROHIBITED_IN_GL`) | إزالة `1290` ومراجعة مسار الترحيل البديل ضمن `OOD-14`/`OOD-15` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-14`, `OOD-15`) |
| **`C-SFL-04`** | `SUPPLIER_PAYMENT_SPEC.md` | `L17, L68, L93` | `L17` يذكر `5120`/`1250` و`CCF-04`؛ `L93` يذكر `PREPARED → CONFIRMED` فقط؛ `L68` يستند إلى `D23` بلا وسم `HISTORICALLY_PARTIAL` | تحديثه بـ `UFD-05` (`5115` بلا `5120`) و`UFD-11` (7 حالات) و`OOD-10`/`OOD-12` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-10`, `OOD-12`, `OOD-15`) |
| **`C-SFL-05`** | `SUPPLIER_PAYMENT_SPEC.md` | `L69–L71` | يفترض إنشاء `UNALLOCATION_REVERSAL` لإرجاع فائض `CN` إلى `2115` تلقائياً، دون فصل `Set-off` صريح أو تصنيف `CN` قبل الترحيل | مواءمة مع `B18-DEC-03` (التصنيف أولاً + منع المقاصة التلقائية) | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-06`, `OOD-07`, `OOD-15`) |
| **`C-SFL-06`** | `ACCOUNTING_POSTING_SPEC.md` | `L31, L40, L41, L42, L44, L55, L87` | يدرج `2115`, `1290`, `5120`, `1250` كحسابات مقترحة نشطة داخل `Net Payable` | إزالة المحظورات وتحديث `Net Payable` وعدم خلط `1250` مع `1410` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-14`, `OOD-15`) |
| **`C-SFL-07`** | `FINANCIAL_INVARIANTS.md` | `L43` (`INV-A02`), `L57` (`INV-P01`), `L70` | `INV-A02` يقبل `1290`/`2115`؛ `INV-P01` يوجّه فوائض `CN` إلى **`2115 / 1315`** (مخالف لـ `UFD-09` في شقّيه!)؛ `L70` يفحص `1290` | تحديث الثوابت لإسقاط `2115`/`1290` ومنع جعل `1315` مستودعاً عاماً لـ `CN` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-SFL-08`** | `FINANCIAL_DOMAIN_MODEL.md` | `L69–L73` | يذكر `PPV`/`1290`/`2115` ويغفل كيانات `SupplierClaim` و`SupplierSetOff` و`ReceivingRejection` و`PurchaseOrder` | إضافتها ككيانات مستقلة في جولة توحيد النماذج (`OOD-15`) | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-SFL-09`** | `FINANCIAL_EDGE_CASES.md` | `L5, L40–L80, L90–L100, L113, L115` | يبني مرتجع المورد على `1290` وفوائض الإشعارات الدائنة على `2115`، ويغفل `OOD-06`/`OOD-07`/`OOD-08` | إعادة صياغة §3–§4 بعد حسم `OOD-06`/`OOD-07`/`OOD-08` وتوحيد `GL` دون `1290`/`2115` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-06`, `OOD-07`, `OOD-08`, `OOD-15`) |
| **`C-SFL-10`** | `FINANCIAL_SCENARIO_REPLAY.md` | `L41, L83–L94, L98–L108` | يستخدم `5120` (`L41`) و`1290` (`L83–94`) و`2115` (`L98–108`) و`D23` بلا وسم فقدان النص (`L101`) | تحديث السيناريوهات في `OOD-15` لتعكس `1310`/`1315`/`2110`/`2120`/`5115` فقط | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-12`, `OOD-15`) |
| **`C-SFL-11`** | `COSTING_POLICY.md` | `L91, L97, L108, L146–L150` | يعرض `5120` كبديل نشط عن `5115` ويرحّل مرتجع `FOC` عبر `1290` و`4220`/`5220` غير المحسومتين | تعطيل `5120` وإزالة `1290` وربط `4220`/`5220` بـ `OOD-14` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-14`, `OOD-15`) |
| **`C-SFL-12`** | `EDGE_CASE_TEST_MATRIX.md` | `L35, L37, L40–L41, L80` | يفترض `5120`, `1290`, `2115` في حالات اختبار نشطة (`ET-C03/05/08/09`, `ET-P10`) | تحديث المصفوفة لتطابق المراجع الموحّدة الأربعة | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-SFL-13`** | `phase-b1.5/OWNER_DECISION_CATALOG.md` | `L137, L142, L212–L221, L234–L248, L280` | يدرج `2115` و`1290` كحسابات نشطة مقترحة ويصف `UFD-08`/`B1-P16` دون `1315` أو `SupplierSetOff` | مواءمة الكتالوج في `OOD-15` مع `OWNER_DECISION_AUTHORITY_REGISTER.md` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-SFL-14`** | `phase-b1.5/HISTORICAL_EVIDENCE_REGISTER.md` | `L100–L127` | يوثّق بحق أن `D25` متباين (`CONFLICTED`) و`D23`/`D27`/`D28` جزئية (`RECOVERED_PARTIAL`) — وهو **مرجع أدلة متسق** لكن يحتاج تنبيهاً بأن `2115` في `L125` أُلغي لاحقاً بـ `UFD-09` | إضافة هامش مرجعي دون إعادة كتابة التاريخ | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-13`, `OOD-15`) |

> **ملاحظة:** لا يوجد أي تعارض مع المراجع الموحّدة الثلاثة (`CANONICAL_CHART_OF_ACCOUNTS.md`, `CANONICAL_POSTING_AND_EVENT_IDENTITY.md`, `CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md`). ولم تُعدَّل المسودات القديمة على نطاق واسع ولا الأرشيفات (`archive-v1/`, `archive-v1.1/`).

---

## 16. Open Decisions, Legal Conditions & `Schema Freeze`

### 16.1 البنود المفتوحة والشروط القانونية والمحاسبية
- **`OOD-03`:** `Goods in Transit` وشروط انتقال السيطرة (فاتورة دون استلام).
- **`OOD-04`:** `Shipment Loss` والمسؤولية والتعويض ونزاع الاستلام.
- **`OOD-05`:** `Landed Cost` بعد البيع الجزئي وبعد إغلاق الفترة.
- **`OOD-06`:** `Supplier Credit Note` متعدد الأغراض (قواعد التفكيك — لا تقسيم تلقائي!).
- **`OOD-07` (`LEGAL_OR_ACCOUNTANT_VERIFICATION_REQUIRED`):** شروط `Supplier Set-off` القانونية والمحاسبية في العراق.
- **`OOD-08`:** المطالبات والتعويضات المتنازع عليها مع الموردين (`1315` للمثبت فقط).
- **`OOD-09`:** مدة الفترة التشغيلية، الإقفال السنوي، وبعض استثناءات ما بعد الإغلاق.
- **`OOD-10` (`LEGAL_OR_ACCOUNTANT_VERIFICATION_REQUIRED`):** الضرائب العراقية ونطاق وضوابط `1410` (وعلاقتها بـ `1250`).
- **`OOD-11` (`TEST_NOT_EXECUTED`):** التحقق الفعلي على **Android 10 / API 29** (`T-API29-01..14`).
- **`OOD-12`:** قواعد `D28` canonicalization وطبقات التزامن `D23` وسياسة `T38`.
- **`OOD-13`:** النصوص التاريخية المفقودة (`D25`, `D27`, `D23`, `D28`, `C-52`, `C-54-R`).
- **`OOD-14`:** اعتماد `1110/1115/1120/1210/...` وتعريف `4220`/`5220` والمسار المحاسبي النهائي لمرتجع المورد بعد إلغاء `1290`.
- **`OOD-15`:** تنفيذ المواءمة النصية للتعارضات `C-SFL-01..14` (إلى جانب `CoA` و`C-PID-01..12` و`C-APFC-01..12`).
- **`OOD-18`:** سياسة البيع أثناء حالة `PENDING_VALUATION`.

### 16.2 حالة `Schema Freeze`
- **`Schema Freeze`:** تبقى **`BLOCKED`**. تُشكّل هذه الوثيقة مع المراجع الثلاثة السابقة أساساً مفاهيمياً متماسكاً لدورة المورد، لكن لا يُصرَّح بـ DDL أو Room Entities أو Migrations قبل إغلاق البوابات المفتوحة (`OOD-03..15`, `OOD-18`).

---

## 17. Versioning and Change Control

- **الإصدار الحالي:** `v1.0-canonical-draft` (`2026-12-20`).
- **قاعدة التغيير:** أي تعديل على قواعد `1310`/`1315`/`2110`/`2120` أو تصنيف `Credit Note` أو `Set-off` أو `D25`/`UFD-12` يتطلب توثيقاً في [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md) ومواءمة المراجع الموحّدة الأربعة مع بقاء الأرشيفات غير معدّلة مطلقاً.
