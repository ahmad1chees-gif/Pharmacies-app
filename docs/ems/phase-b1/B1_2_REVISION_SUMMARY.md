# ملخص مراجعة وإعادة صياغة المواصفات المالية (`B1_2_REVISION_SUMMARY.md`)

- **المرحلة:** `Phase B1.2 — Financial Specification Revision & Critical Defect Resolution`
- **الإصدار الناتج:** **`v1.1`** (جميع النسخ الأصلية **`v1.0`** محفوظة دون تعديل في [`./archive-v1/`](./archive-v1/))
- **المرجع النقدي:** [`RED_TEAM_REVIEW.md`](./RED_TEAM_REVIEW.md) | [`FINANCIAL_INVARIANTS.md`](./FINANCIAL_INVARIANTS.md) | [`EDGE_CASE_TEST_MATRIX.md`](./EDGE_CASE_TEST_MATRIX.md)
- **الحالة الكلية:** **`PROPOSED — Revised v1.1`** — لم يُحوَّل أي مقترح (`B1-P01`–`B1-P19`) أو رمز حساب جديد (`1115`, `1290`, `2115`, `4220`, `5115`, `5220`) إلى قرار معتمد. لم يبدأ `Schema Freeze`، ولم يُعدَّل أي ملف كود أو Gradle أو Manifest أو `1.json`.

---

## 1. جدول معالجة العيوب الحرجة والمتوسطة (`RT-01`–`RT-12`)

| العيب | الخطورة | الخلل في `v1.0` (`archive-v1/`) | إعادة الصياغة الفعلية في `v1.1` | الملفات المعدّلة | المتبقي للاعتماد |
|---|---|---|---|---|---|
| **`RT-01`** | `CRITICAL` | استخدام `1290` و`2115` في `FINANCIAL_EDGE_CASES.md` مع غيابهما عن دليل الحسابات، وخلط فوائض الإشعارات الدائنة داخل `1310 Supplier Advances`. | توحيد دليل الحسابات المقترح بإضافة **`1115`, `1290`, `2115`, `4220`, `5115`, `5220`** مع بيان طبيعة كل حساب وممنوعات الخلط؛ حصر **`1310`** للنقد/البنك المدفوع مقدماً و**`2115`** (`Contra-AP`) لفوائض الإشعارات الدائنة؛ تحديث معادلة `Net Payable = AP(2110) - Adv(1310) - CN(2115)`. | `ACCOUNTING_POSTING_SPEC.md`، `SUPPLIER_PAYMENT_SPEC.md`، `FINANCIAL_EDGE_CASES.md`، `FINANCIAL_DOMAIN_MODEL.md` | اعتماد المالك لأرقام الحسابات الجديدة |
| **`RT-02`** | `CRITICAL` | دمج `PPV` و`COGS Adjustment` في `5120`؛ غياب سقف يمنع المجمع السالب عند إشعار سالب؛ غياب طبقة لتتبع إعادة التقييم المتكررة؛ وعدم معالجة مرتجع العميل بعد إعادة التقييم. | فصل **`5110 COGS` التاريخي (ثابت)** عن **`5115 Retroactive COGS Adj`** عن **`5120 PPV`**؛ إضافة **`CostRevaluationLayer`**؛ فرض سقف `|delta_inv| <= remaining_pool_minor`؛ معالجة `qty_remaining == 0`؛ إضافة خياري مرتجع العميل بعد إعادة التقييم (`44M` مقابل `43M` في المثال 4) ومثال الإشعار السالب (مثال 5). | `COSTING_POLICY.md`، `FINANCIAL_DOMAIN_MODEL.md`، `FINANCIAL_EDGE_CASES.md`، `ACCOUNTING_POSTING_SPEC.md` | قرار المالك حول `CCF-04` وخيار مرتجع العميل بعد إعادة التقييم |
| **`RT-03`** | `HIGH` | `Largest Remainder` غير محصَّنة ضد `T < 0` (خطأ `%` في Kotlin/Java)، ولا ترفض `w < 0`، ولا تعالج `W == 0`. | إعادة كتابة الخوارزمية: فصل الإشارة `sign = signum(T)` وحساب `BigInteger` على `abs(T)`، رفض `w_i < 0` و`Long.MIN_VALUE` و`n == 0`، استبدال `W == 0` بـ **`QTY_FALLBACK`** أو رفض يدوي، إقصاء العناصر ذات `w_i == 0` من سباق الباقي، ضمان `alloc(T) + alloc(-T) == 0`. | `MONEY_PRECISION_POLICY.md` | اعتماد المالك للسياسة النهائية ومطابقة `C-47` |
| **`RT-04`** | `HIGH` | حسم غير مفوَّض للتقريب وغياب تحليل `HALF_EVEN` مقابل `HALF_UP` مقابل `TRUNCATE` مقابل `FLOOR`؛ غياب حدود `Long` الآمنة وتحذير `SQLite SUM()`. | إدراج جدول مقارنة البدائل دون اختيار نهائي؛ توصية بحظر `FLOOR` في العكس؛ تحديد `MAX_SAFE_MINOR = 10^15`، رفض `Long.MIN_VALUE`، إلزام **`longValueExact()`**، والتحذير من تحول `SQLite SUM()` الصامت إلى `REAL`. | `MONEY_PRECISION_POLICY.md` | اختيار المالك بين `HALF_EVEN` و`HALF_UP` ومطابقة `C-47` |
| **`RT-05`** | `HIGH` | غياب حقل مبلغ الاسترداد عند إلغاء فاتورة مقرَّبة نقدياً، وغياب استبعاد البطاقة/البنك/AR والدفع المقسّم. | تفصيل حقول التقريب النقدي الخمسة (`invoice_total`, `cash_payable_after_rounding`, `cash_tendered_received`, `cash_rounding_delta`, `refund_amount`)؛ إثبات قيد الرد الكامل (`7,250,000` نقد + عكس `83,000` على `5490`)؛ واستبعاد القنوات الإلكترونية والآجل والجزء غير النقدي من الدفع المقسّم. | `MONEY_PRECISION_POLICY.md`، `ACCOUNTING_POSTING_SPEC.md` | قرار المالك حول تفعيل تقريب `250/500 IQD` |
| **`RT-06`** | `HIGH` | غياب قفل تزامن `D23`، وحارس التخصيص الزائد بعد الإشعار الدائن، وسقف استرداد السلفة، وحالة الدفع قبل `GRN`. | إلزام قفل **`D23` + معاملة ذرية**، فرض **`UNALLOCATION_REVERSAL`** عند هبوط صافي الفاتورة تحت التخصيصات الفعّالة، سقف `refund <= unallocated_minor`، وحصر الدفع قبل `GRN` في **`1310`**. | `SUPPLIER_PAYMENT_SPEC.md`، `FINANCIAL_EDGE_CASES.md` | استعادة تفاصيل `D23` و`D27` وقرار فائض الدفع |
| **`RT-07`** | `HIGH` | الاعتماد على `UNIQUE(idempotency_key)` وحده مع عدم سدّ تكرار المستند بمفتاح مختلف أو عكس العكس (`G3→G2→G1`) أو اليتامى متعددة الأشكال. | بناء **5 طبقات حماية**: (1) `D28`، (2) **`UNIQUE(source_doc_type, source_doc_id, event_type, posting_seq)`**، (3) `UNIQUE(reversal_of_id)` + **`REVERSAL_OF_REVERSAL_FORBIDDEN`**، (4) تحقق وجود المصدر + `orphan_audit_query`، (5) `T38 + C-54-R`. | `ACCOUNTING_POSTING_SPEC.md`، `FINANCIAL_EDGE_CASES.md` | اعتماد قواعد `canonical payload` لـ `D28` ومراجعة `D-ADD-02` |
| **`RT-08`** | `MEDIUM-HIGH` | بقاء رصيد عالق في **`1290 Pending Supplier Return`** عند اختلاف مبلغ الإشعار الدائن عن التكلفة الدفترية (مثل رسوم إعادة التخزين). | إضافة **`pending_pool_minor`** + `Remainder Sweep` لتفريغ `1290` دائماً بـ **`carrying_cost`** وتوجيه الفرق إلى **`5220 Return Fee/Loss`** أو **`4220 Return Gain`** (`pending_qty==0 ⟺ pending_pool==0`). | `FINANCIAL_EDGE_CASES.md`، `ACCOUNTING_POSTING_SPEC.md` | اعتماد رمزي `1290`, `5220`, `4220` |
| **`RT-09`** | `MEDIUM` | عدم تحديد أثر إرجاع بضاعة البونص `FOC` عند إصدار إشعار بـ `0` أو بسعر مدفوع، أو عند وصول `FOC` في `GRN` لاحق منفصل. | إضافة مثال `FOC` (`10+2`، إرجاع `2` بتكلفة دفترية `10M`): معالجة الإشعار `0` (`5220: 10M`) والإشعار `12M` (`4220: 2M`)؛ وقاعدة `FOC GRN` اللاحق المرتبط بفاتورة (`+qty, +0`) مقابل العينات المستقلة `FOC_SAMPLE`. | `COSTING_POLICY.md`، `FINANCIAL_EDGE_CASES.md` | قرار المالك: `5220/4220` أم تعديل مجمع المتبقي |
| **`RT-10`** | `MEDIUM` | دمج `Cash Drop` مع المصروفات التشغيلية في `CashSession`؛ غياب الجرد الأعمى وحظر الترحيل على وردية مغلقة. | فصل **`cash_drops_to_safe_minor`** (`Dr 1115 / Cr 1110`) عن **`cash_operating_expenses_minor`**؛ إضافة ضابط الجرد الأعمى (`Blind Count`)، حظر **`SESSION_CLOSED`**، وقرار التصعيد الصريح للعمليات `PREPARED` عند الإغلاق. | `ACCOUNTING_POSTING_SPEC.md`، `FINANCIAL_DOMAIN_MODEL.md` | قرار المالك حول إلزام الجرد الأعمى واعتماد `1115` |
| **`RT-11`** | `MEDIUM` | غياب كيان ربط كمّي صريح بين `GRN` و`PurchaseInvoice` لمنع الفوترة الزائدة أو المزدوجة. | إضافة الكيان المفاهيمي **`GrnInvoiceLink`** مع ثابت `SUM(linked_invoiced_qty) <= accepted_received_qty` و`<= billed_qty` وتغطية `1:N` و`N:1` وفاتورة قبل `GRN`. | `SUPPLIER_PAYMENT_SPEC.md`، `FINANCIAL_DOMAIN_MODEL.md`، `FINANCIAL_EDGE_CASES.md` | اعتماد المالك ضمن مراجعة `B1-P15` |
| **`RT-12`** | `MEDIUM` | غموض كاسر التعادل (`line_no OR entity_id`) وغياب قاعدة تفكيك `Tax-Inclusive` مقابل `Tax-Exclusive`. | تحديد **`line_no ASC`** ككاسر تعادل وحيد (و`entity_id ASC` فقط عند غياب `line_no`)؛ وإضافة قاعدة `Tax-Inclusive` (`tax = gross - net` بالضبط، والتوزيع بـ `Largest Remainder` للفاتورة متعددة السطور). | `MONEY_PRECISION_POLICY.md`، `COSTING_POLICY.md` | قرار المالك حول نظام الضريبة العراقية المعتمد |

---

## 2. جرد الملفات المتأثرة داخل `docs/ems/phase-b1/`
- **النسخ المؤرشفة (`v1.0` دون أي تعديل):** `archive-v1/` (7 ملفات أصلية مطابقة حرفياً لما قبل `B1.2`).
- **المواصفات المعاد صياغتها (`v1.1`):**
  1. `FINANCIAL_DOMAIN_MODEL.md`
  2. `MONEY_PRECISION_POLICY.md`
  3. `COSTING_POLICY.md`
  4. `ACCOUNTING_POSTING_SPEC.md`
  5. `SUPPLIER_PAYMENT_SPEC.md`
  6. `FINANCIAL_EDGE_CASES.md`
  7. `B1_DECISION_REGISTER.md`
- **المخرجات الجديدة في `Phase B1.2`:**
  1. `B1_2_REVISION_SUMMARY.md` *(هذا الملف)*
  2. `UNRESOLVED_FINANCIAL_DECISIONS.md`
  3. `FINANCIAL_SCENARIO_REPLAY.md`
- **ملفات `Phase B1.1` المحفوظة دون تعديل:** `RED_TEAM_REVIEW.md`، `FINANCIAL_INVARIANTS.md`، `EDGE_CASE_TEST_MATRIX.md`، `B1_REVISION_REGISTER.md`.

---

## 3. حدود الإغلاق (ما لم تغلقه `Phase B1.2`)
1. لا تزال جميع المقترحات `B1-P01`–`B1-P19` بحالة **`PROPOSED`**.
2. لم يُستعد أي نص تاريخي مفقود (`D06/D25/D09/D10/D14/D15`, `C-47`, `COST_REVALUATION`, `CCF-01/04/08/10`, `D-ADD-02`, `C-52`, `C-53`, `C-54-R`, `B-1`).
3. نجاح محاكاة Python الرقمية **لا يثبت اكتمال المواصفة المحاسبية** ولا يغني عن اعتماد المالك ولا عن اختبارات `Room/SQLite` الفعلية على `API 29` لاحقاً.
4. **لا يبدأ `Schema Freeze` أو تنفيذ DDL/Migrations بعد.**
