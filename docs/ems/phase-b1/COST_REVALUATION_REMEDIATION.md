# معالجة بواقي إعادة التقييم ومرتجع العميل (`COST_REVALUATION_REMEDIATION.md`)

- **المعرّف:** `AUD-01` (`RT-02`) | **المرحلة:** `Phase B1.4` | **الحالة:** **`PARTIALLY_CLOSED` (`PROPOSED` — ينتظر `UFD-06` و`CCF-04`)**
- **المراجع:** [`COSTING_POLICY.md`](./COSTING_POLICY.md) | [`FINAL_FINANCIAL_ACCEPTANCE_AUDIT.md`](./FINAL_FINANCIAL_ACCEPTANCE_AUDIT.md) | [`B1_4_VALIDATION_REPORT.md`](./B1_4_VALIDATION_REPORT.md)

---

## 1. وصف المشكلة الأصلية والسبب الجذري
- **المشكلة:** عند وصول فاتورة شراء متأخرة أو إشعار دائن رجعي بعد بيع جزء من الدفعة، يوزَّع فرق التكلفة بين `1210 Inventory` و`5115 Retroactive COGS Adjustment`. عند إرجاع العميل لبضاعة بيعت قبل إعادة التقييم، **تواجه `v1.1` مشكلتين:**
  1. إذا كان `delta_cogs_adj` غير قابل للقسمة بالتساوي على `qty_sold` (مثلاً `2,000,001` فلس على `4` علب)، فإن حساب الحصة الثابتة لكل علبة (`500,000`) يترك **`1` فلس يتيم** عالقاً في `5115` بعد إرجاع كل الـ `4` علب!
  2. عدم ربط مرتجع العميل صراحةً بـ `sale_line_id` وطبقات إعادة التقييم التي أثّرت على ذلك السطر يسمح بقراءة مجمع الدفعة الحالي (وقد يكون فارغاً أو بتكلفة مختلفة من دفعة/طبقة أخرى).
- **السبب الجذري:** غياب حقول تتبع الرصيد المتبقي من `delta_cogs_adj` داخل **`CostRevaluationLayer`** وغياب قاعدة **`Remainder Sweep`** عليه كما في `BatchCostPool`.

---

## 2. الحل التصميمي (`PROPOSED` — بلا DDL)

### 2.1 الحقول المفاهيمية الإلزامية على `CostRevaluationLayer`
| الحقل | النوع المفاهيمي | الغرض |
|---|---|---|
| `reval_layer_id` | `TEXT PK` | معرّف فريد للطبقة |
| `batch_id` | `TEXT NOT NULL` | الدفعة المتأثرة |
| `reval_seq` | `INTEGER NOT NULL` | تسلسل إعادة التقييم داخل الدفعة (`UNIQUE(batch_id, reval_seq)`) |
| `qty_rem_at_reval` / `qty_sold_at_reval` | `INTEGER >= 0` | لقطة لحظة إعادة التقييم |
| `delta_inv_minor` | `INTEGER` | الجزء المضاف/المخصوم من `1210 Inventory` |
| `delta_cogs_adj_minor` | `INTEGER` | الجزء الأصلي المضاف/المخصوم من `5115` |
| **`remaining_reval_cogs_qty`** | `INTEGER >= 0` | **عدد الوحدات المباعة المتبقية التي لم تُرجَع بعد من هذه الطبقة** (يبدأ بـ `qty_sold_at_reval`) |
| **`remaining_reval_cogs_pool_minor`** | `INTEGER` | **المبلغ المتبقي القابل للعكس من `5115` لهذه الطبقة** (يبدأ بـ `delta_cogs_adj_minor`) |

### 2.2 خوارزمية الربط بـ `sale_line_id` و`Remainder Sweep` الحتمي
1. **الربط الإلزامي:** كل سطر مرتجع عميل (`sales_return_line`) يحمل **`original_sale_line_id`**.
2. **التوزيع على الطبقات الفعّالة:** لكل طبقة `CostRevaluationLayer` (بترتيب `reval_seq ASC`) شملت ذلك `sale_line_id` ولم تُستنفد (`remaining_reval_cogs_qty > 0`):
   - `q_ret` يجب أن يحقق `0 < q_ret <= remaining_reval_cogs_qty` (وإلا **رفض `INVALID_RETURN_QTY`**).
   - **إن كانت `q_ret == remaining_reval_cogs_qty` (`Remainder Sweep`):**
     `adj_reversal = remaining_reval_cogs_pool_minor` *(يعمل للموجب والسالب معاً!)*.
   - **وإلا (صرف جزئي — فصل الإشارة بـ `BigInteger`):**
     `sign = signum(remaining_reval_cogs_pool_minor)`،
     `adj_reversal = sign * (|remaining_reval_cogs_pool_minor| * q_ret) / remaining_reval_cogs_qty` (`longValueExact()`).
   - التحديث الذري:
     `remaining_reval_cogs_qty -= q_ret`؛
     `remaining_reval_cogs_pool_minor -= adj_reversal`.
3. **الثابت المحاسبي المضمون:**
   `remaining_reval_cogs_qty == 0  ⟺  remaining_reval_cogs_pool_minor == 0` (**صفر فلس يتيم في `5115`**).
4. **أثره على الحسابات:**
   - **`5110 COGS` التاريخي:** لا يُعدَّل أبداً؛ يُعكس بحصته الأصلية المسجلة على `original_sale_line_id`.
   - **`5115 Retroactive COGS Adj`:** يُعكس بمقدار `adj_reversal` (للموجب `Dr 1210 / Cr 5115`؛ وللسالب `Dr 5115 / Cr 1210`!).
   - **`1210 Inventory`:** يستلم التكلفة الكاملة المحدَّثة (`original_cogs + adj_reversal`) بشرط عدم خلق رصيد سالب في المجمع.

---

## 3. تحليل المرتجع الجزئي والكامل + غير القابل للقسمة (`PYTHON-SIM`)
- **حالة موجبة غير منقسمة (`+2,000,001` على `4` علب مباعة، إرجاع علبة × `4`):**
  - بدون `Remainder Sweep`: `[500,000, 500,000, 500,000, 500,000]` → **يبقى `1` فلس يتيم**!
  - مع `Remainder Sweep`: **`[500,000, 500,000, 500,000, 500,001]`** → المجموع **`2,000,001`**، المتبقي **`0`**.
- **حالة سالبة غير منقسمة (`-2,000,001` على `4` علب):**
  - النتيجة: **`[-500,000, -500,000, -500,000, -500,001]`** → المجموع **`-2,000,001`**، المتبقي **`0`** (تماثل تام!).
- **حالة `T < qty` (`+1` فلس على `3` علب مباعة):**
  - النتيجة: **`[0, 0, 1]`** → المتبقي **`0`**.

---

## 4. مقارنة الخيارين A وB (دون اعتماد بالنيابة عن المالك — **`UFD-06`**)

| البعد | **الخيار A (الموصى به هندسياً)** | **الخيار B** |
|---|---|---|
| عند إرجاع `2` من `4` (فرق `+500k`/علبة) | `1210 = 44M`، `5110 = 10M`، `5115 = 1M` | `1210 = 43M`، `5110 = 10M`، `5115 = 2M` |
| عند إرجاع كل الـ `4` علب | `1210 = 55M`، `5110 = 0`، **`5115 = 0`** | `1210 = 53M`، `5110 = 0`، **`5115 = 2M` عالق مع `0` علب مباعة!** |
| التعقيد التنفيذي | أعلى قليلاً (يتطلب حقلي `remaining_reval_cogs_*` وتخصيص لكل طبقة) | أبسط برمجياً |
| دقة الميزانية والربح | عالية جداً (لا يشوّه تكلفة المخزون ولا يضخّم `5115`) | يشوّه تكلفة المخزون والربح عند المرتجعات |

- **حالة الإغلاق:** **`PARTIALLY_CLOSED`** — التصميم الرياضي والاختبارات (`PYTHON-SIM: 6/6`) ناجحة؛ ينتظر توقيع المالك على `UFD-06` ونص `CCF-04`/`COST_REVALUATION`.
