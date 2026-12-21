# النموذج المالي والمحاسبي للمجال (`FINANCIAL_DOMAIN_MODEL.md`)

- **المرحلة:** `Phase B1.4 — Critical Financial Defect Remediation` (**الإصدار `v1.2`** — النسخ السابقة محفوظة في [`./archive-v1/FINANCIAL_DOMAIN_MODEL.md`](./archive-v1/FINANCIAL_DOMAIN_MODEL.md) و[`./archive-v1.1/FINANCIAL_DOMAIN_MODEL.md`](./archive-v1.1/FINANCIAL_DOMAIN_MODEL.md))
- **السياق التشغيلي:** صيدلية تجارية مستقلة في العراق، عملة واحدة في الإصدار الحالي (`IQD`، `money_scale = 1000`)، تعمل بنمط `Offline-First` على جهاز واحد.
- **حالة التصميم:** **مواصفة مقترحة لإعادة البناء (`PROPOSED`)** — لم يُعتمد أي قرار جديد، ولا تمثّل DDL ولا جداول منفذة ولا `Schema Freeze`.
- **المراجع المتقاطعة:**
  - [`../EMS_OVERVIEW.md`](../EMS_OVERVIEW.md) | [`../DECISION_REGISTER.md`](../DECISION_REGISTER.md) | [`../OPEN_ISSUES_REGISTER.md`](../OPEN_ISSUES_REGISTER.md)
  - [`MONEY_PRECISION_POLICY.md`](./MONEY_PRECISION_POLICY.md) | [`COSTING_POLICY.md`](./COSTING_POLICY.md) | [`ACCOUNTING_POSTING_SPEC.md`](./ACCOUNTING_POSTING_SPEC.md)
  - [`SUPPLIER_PAYMENT_SPEC.md`](./SUPPLIER_PAYMENT_SPEC.md) | [`FINANCIAL_EDGE_CASES.md`](./FINANCIAL_EDGE_CASES.md) | [`B1_DECISION_REGISTER.md`](./B1_DECISION_REGISTER.md)

---

## 1. فصل القرارات التاريخية المعروفة عن المقترحات الجديدة

| المرجع | ما نعرفه فعلياً (دون اختلاق) | الحالة |
|---|---|---|
| **D25** | قيد معروف من المالك: **لا يُسمح بإرجاع `GRN` غير المفوتر** إلى حين استعادة النص الأصلي وتفاصيل قيده | `HISTORICALLY_ACCEPTED` + `CONDITIONAL` (القيد مفعّل في المواصفة) |
| **D27** | ملخص معروف: **`Model A`** للدفعات المقدمة (`Advance Payments`) | `HISTORICALLY_ACCEPTED` (التفاصيل هنا مقترحة لإعادة الاعتماد) |
| **D28** | ملخص معروف: **`SHA-256 canonical payload idempotency`** | `HISTORICALLY_ACCEPTED` (قواعد canonicalization مقترحة) |
| **D23** | ملخص معروف: **`concurrency layers`** | `HISTORICALLY_ACCEPTED` (التفاصيل غير مستعادة) |
| **T38** | سياسة إعادة محاولة: `4` محاولات بفواصل `0 / 25 / 75 / 150 ms` | `HISTORICALLY_ACCEPTED` (`NOT IMPLEMENTED`) |
| **C-52** | ملخص جزئي (Rev 2.10): فصل `dispatched_qty`, `accepted_qty`, `rejected_qty`, `physically_returned_qty`, `pending_qty` وعدم استنتاج الكمية من الإشعار الدائن | `PROPOSED` / جزئي |
| **C-54-R** | ملخص جزئي (Post Rev 2.10): فصل معاملة SQLite عن التنفيذ النقدي/البنكي الخارجي ومنع ازدواج الدفع بعد الانهيار | `PROPOSED` / جزئي |
| **C-47 / COST_REVALUATION / D-ADD-02** | معرّفات وعناوين عامة فقط؛ **النصوص الأصلية مفقودة** | `PENDING` |
| **CCF-01 / CCF-08 / CCF-10** | معرّفات فقط؛ **لا يُخترع لها محتوى** | `PENDING` |
| **CCF-04** | موضوع معروف فقط: `GRNI`، `PPV`، الكميات المتبقية والمباعة، والضرائب — **ليس مواصفة مكتملة** | `PENDING` |

---

## 2. المحاور الثلاثة المفصولة معمارياً

لتجنّب التشابك المحاسبي والمخزني، يفصل النظام بين **ثلاث طبقات مستقلة تماماً** (`B1-P01` — `PROPOSED`):

1. **طبقة الحدث الفيزيائي المخزني (Physical / Inventory Layer):**
   - `Goods Receipt (GRN)` (استلام فعلي للبضاعة)، صرف بيع (`Sale Dispatch`)، استلام مرتجع عميل، إرسال/استلام مرتجع مورد، تسوية جردية.
   - تُثبَت في دفتر حركات كميات `append-only` مرتبط بالدفعة (`Batch`) ووحدة الأساس (`Base Unit`).
2. **طبقة الالتزام التجاري/المالي (Commercial / Accrual Layer):**
   - `Purchase Invoice`، `Sales Invoice`، `Supplier Credit Note`، `Customer Credit Note`.
   - تُثبِت الالتزام/الإيراد والضريبة والتكلفة في **قيود محاسبية مزدوجة (`Posting Groups`)** غير قابلة للتعديل.
3. **طبقة التسوية النقدية/البنكية (Settlement / Cash-Bank Layer):**
   - `Supplier Payment`، `Customer Payment`، `Payment Allocation`، `Refund`، `Cash Session`.
   - منفصلة زمنياً ومخاطرياً عن طبقتي المخزون والفوترة، وتخضع لآلية فصل الحالة المحضَّرة عن الحالة المؤكدة خارجياً (`C-54-R`).

> **قاعدة ذهبية (`B1-P01` — `PROPOSED`):** أي مستند تجاري (فاتورة، استلام، دفعة، مرتجع) لا يجوز أن يكتب **مباشرةً** فوق رصيد قابل للتعديل (`mutable balance`). كل رصيد (مخزون، ذمة مورد، ذمة عميل، صندوق) هو **نتيجة مشتقة** (أو لقطة مُطابَقة) لدفتر حركات/قيود `append-only`.

---

## 3. حدود النطاق في السوق العراقية (`IQD` — الإصدار الأول)

- **العملة (`B1-P02` — `PROPOSED`):** الدينار العراقي (`IQD`) فقط في الإصدار الحالي؛ لا عملات أجنبية أو فروق صرف في v1. أي دعم مستقبلي لـ `USD/EUR` يتطلب قراراً معمارياً منفصلاً يضيف `currency_code`, `exchange_rate_scaled`, وقيود فروق الصرف.
- **الدفع الآجل والذمم:**
  - **ذمم الموردين (`AP`) والدفع المقدم (`D27 Model A`):** أساسي داخل النطاق (شائع جداً في مكاتب ومذاخر الأدوية في العراق).
  - **ذمم العملاء (`AR`):** مقترحة كقدرة **مُصمَّمة من اليوم الأول لكنها مقيّدة بالصلاحيات وموسومة اختيارياً** (`B1-P13` — `PROPOSED`) — انظر [`ACCOUNTING_POSTING_SPEC.md`](./ACCOUNTING_POSTING_SPEC.md#6-ذمم-العملاء-customer-receivables--نطاق-مقترح).
- **بضاعة البونص (`FOC / Free-of-Charge`):** شائعة في مشتريات الأدوية العراقية (مثل: اشترِ `10` واحصل على `2` مجاناً)؛ تُعالَج في [`COSTING_POLICY.md`](./COSTING_POLICY.md#6-بضاعة-البونص-foc--شائعة-في-سوق-الدواء-العراقي) (`B1-P09` — `PROPOSED`).
- **الفئة النقدية الفعلية في السوق:** الدفاتر المحاسبية دقيقة حتى `1` فلس (`money_scale = 1000`) بينما الدفع الورقي الفعلي في العراق يتم بفئات (`250`, `500`, `1000` د.ع…)؛ يُفصل تقريب النقد الفعلي عن قيمة الفاتورة في [`MONEY_PRECISION_POLICY.md`](./MONEY_PRECISION_POLICY.md#7-تقريب-النقد-الورقي-في-السوق-العراقية) (`B1-P04` — `PROPOSED`).
- **قنوات الدفع غير النقدية:** تحويل مصرفي، بطاقة/نقطة بيع (`POS/QiCard`)، محفظة إلكترونية (`ZainCash` أو مشابه). في الوضع `Offline-First` تُسجَّل يدوياً كقنوات خارجية مع مرجع إثبات (`proof_ref`) وفق `C-54-R` دون أي ربط API حي.

---

## 4. الكيانات المالية المفاهيمية (دون DDL)

| الكيان المفاهيمي | الدور المالي | الأثر المحاسبي عند الاعتماد (`POSTED`) |
|---|---|---|
| `Batch` / `BatchCostPool` | دفعة دوائية فعلية برقم تشغيلة وتاريخ صلاحية وتجمع تكلفة (`remaining_qty`, `remaining_pool_minor`) | يُحدَّث ذرياً؛ الصفر كمية يفرض `remaining_pool_minor == 0` ولا يُسمح بالمجمع السالب (`RT-02`) |
| `CostRevaluationLayer` | طبقة موثقة لكل حدث إعادة تقييم + `remaining_reval_cogs_qty` + `remaining_reval_cogs_pool_minor` | يمنع فقدان أثر إعادة التقييم المتكررة أو الفلس اليتيم في `5115` (`AUD-01`) |
| `InventoryMovement` | حركة كمية `append-only` مرتبطة بمصدرها ودفعتها | يحدد الكمية الداخلة/الخارجة وأساس احتساب `COGS` |
| `GoodsReceipt (GRN)` | إثبات استلام مادي مستقل عن الفوترة (`line_uid` فريد + `line_no > 0`) | يزيد المخزون؛ يثبّت حساب وسيط `GRNI` إن لم تُفوتر بعد (انظر `CCF-04` المعلق) |
| `GrnInvoiceLink` | ربط كمّي صريح سطر-بسطر بين `GRN` و`PurchaseInvoice` (`RT-11`) | يمنع مضاعفة الاستلام أو تجاوز `SUM(linked_invoiced_qty) <= accepted_received_qty` |
| `PurchaseInvoice` | التزام مالي تجاه المورد (`supersedes_doc_id`, `root_doc_id` عند إعادة الإصدار) | يثبّت الذمة الدائنة `2110 AP` ويقفل `2120 GRNI` ويعالج الفروق في `1210`/`5115`/`5120` |
| `PurchaseReturn` | مستند إرجاع بضاعة للمورد بكميات `C-52` الخمس + `pending_pool_minor` | يخفض المخزون لحساب معلق `1290` المقترح (محظور على `GRN` غير مفوتر بموجب **`D25`**) |
| `SupplierCreditNote` | إشعار دائن مالي من المورد (تعديل سعر، كمية، أو ضريبة) | يخفض `2110 AP` والفائض يذهب حصراً إلى **`2115 Supplier Credit Note Balance`** (وليس `1310`!) |
| `SupplierPayment` | دفعة نقدية/بنكية عبر `Outbox` (`PREPARED..UNKNOWN_OUTCOME..SUCCEEDED`, `AUD-06`) | يخفض `1110/1120` عند `SUCCEEDED` فقط؛ السلفة تذهب حصراً إلى **`1310 Supplier Advances`** (`RT-01`) |
| `PaymentAllocation` | ربط مالي `append-only` بين دفعة/سلفة/إشعار دائن وفاتورة | يعيد تصنيف/تخصيص المبالغ ذرياً بقفل `D23` دون تعديل أصل الدفعة أو الفاتورة (`RT-06`) |
| `SalesInvoice` | بيع للعميل بـ `FEFO` (`supersedes_doc_id`, `root_doc_id`, `line_uid` ثابت) | يثبّت الإيراد والضريبة و`5110 COGS` التاريخي (غير قابل للتعديل صامتاً) |
| `SalesReturn` / `CustomerCreditNote` | مرتجع مبيعات مرتبط بـ **`original_sale_line_id`** (`AUD-01`) | يعكس الإيراد والتكلفة وتقريب النقد (`RT-05`) وحصة طبقة إعادة التقييم (`UFD-06`) |
| `CashSession` | وردية صندوق لموظف (`opening_float`, `expected`, `counted`, `variance`) | تفصل `Cash Drop` (`1115`) عن المصروفات؛ تمنع الإغلاق مع `PREPARED`/`UNKNOWN_OUTCOME` (`RT-10`) |
| `PostingGroup` / `JournalEntry` | تجميعة قيد مزدوج (`NOT NULL` دلالي + `posting_seq` من المحرك + DB Triggers) | محمي بـ `D28` + قيد تفرّد دلالي + `Root Reversal` + عدم تعديل (`AUD-05`) |

---

## 5. دورة حياة المستندات التجارية (مقترح `B1-P01`)

```text
مسودة (DRAFT)
   │  [تحقق من القيود والصلاحيات والـ idempotency key]
   ▼
محضَّر محلياً (PREPARED)  ◄── خاص بالعمليات الخارجية (C-54-R: نقد/بنك)
   │  [تنفيذ معاملة SQLite الذرية + قيد Dr = Cr]
   ▼
مُرحَّل / مؤكد (POSTED / CONFIRMED)  ◄── غير قابل للتعديل أو الحذف
   │
   └── [تصحيح عبر مستند عكسي / إشعار فقط] ──► مُعكوس (REVERSED) أو مُسوّى جزئياً
```

- **منع التعديل بعد `POSTED`:** لا يُعدَّل أي مبلغ أو كمية أو تاريخ أو حساب في مستند مرحَّل. أي تصحيح يكون بقيد عكسي كامل أو مستند تصحيح/إشعار مرتبط (`reference_id`) مع سبب إلزامي وسجل تدقيق.
