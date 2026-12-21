# الثوابت المالية والمحاسبية الإلزامية (`FINANCIAL_INVARIANTS.md`)

- **المرحلة:** `Phase B1.1 — Financial Specification Red-Team Review`
- **الحالة:** **`PROPOSED` — مشتقة من مراجعة `RED_TEAM_REVIEW.md`؛ لا تُعد DDL ولا اعتماداً نهائياً.**
- **القاعدة:** كل ثابت أدناه يجب أن يكون **قابلاً للاختبار الآلي** (Unit Test / Property Test / Reconciliation Query / DB Constraint) ولا يجوز كسره بعد `POSTED`.

---

## 1. ثوابت المال والدقة (`Money & Arithmetic Invariants`)

| المعرّف | الثابت الرياضي / البرمجي | نوع الفرض | يمنع |
|---|---|---|---|
| **INV-M01** | كل مبلغ مخزن `amount_minor` من نوع `INTEGER (Long)`، بمقياس وحيد `money_scale = 1000` (`IQD`) | Runtime + Schema `CHECK` | `Float`/`Double`/`REAL` واختلاط المقاييس |
| **INV-M02** | `0 <= amount_minor <= MAX_SAFE_MINOR` (يوصى بـ `10^15` minor units ≈ `10^12 IQD`) لأسطر القيود والأسعار، مع رفض `Long.MIN_VALUE` | Runtime + `CHECK` | Overflow عند `negateExact` و`SUM()` |
| **INV-M03** | كل ضرب/قسمة/نسبة/توزيع يتم عبر `BigInteger` حصراً ويُحوَّل بـ `longValueExact()` | Code review + Unit test | Overflow وسيط وفقدان دقة |
| **INV-M04** | التجميعات التاريخية الضخمة عبر Kotlin `BigInteger` — **`SUM(INTEGER)`** ترمي `integer overflow` في SQLite `3.40.1` بينما **`TOTAL()`/`+`/`*`/`-MIN_I64`** تتحول صامتةً إلى `REAL` (`API 29` = `UNVERIFIED`) | Repository + Reconciliation | `AUD-03` / `AUD-04` |
| **INV-M05** | `allocate(T, w)` يضمن: `SUM(result) == T`؛ فصل الإشارة؛ `all(w_i >= 0)`؛ `W == 0` -> `QTY_FALLBACK` أو رفض؛ ترتيب كلي **`(-r_i DESC, line_no NOT NULL UNIQUE > 0 ASC, line_uid COLLATE BINARY ASC)`** | Property-based Test | `RT-03`, `RT-12`, `AUD-02` |
| **INV-M06** | أي عملية قابلة للعكس تستخدم دالة تقريب **متماثلة حول الصفر** (`calc(-x) == -calc(x)`) — يُحظر `FLOOR` في مسارات العكس | Unit test | `RT-04` |
| **INV-M07** | تقريب النقد الورقي (`250/500 IQD` إن فُعّل) ينطبق **حصراً** على المبلغ النقدي الورقي المستلَم، ولا يمس البنكي/الآجل، ويُعكس بنفس `cash_rounding_delta` عند الرد | Unit + Integration test | `RT-05` |

---

## 2. ثوابت المخزون والتكاليف (`Inventory & Costing Invariants`)

| المعرّف | الثابت الرياضي / البرمجي | نوع الفرض | يمنع |
|---|---|---|---|
| **INV-C01** | لكل دفعة: `remaining_qty >= 0` و`remaining_pool_minor >= 0` | Transaction + `CHECK` | المخزون السالب والمجمع السالب (`RT-02`) |
| **INV-C02** | لكل دفعة: `remaining_qty == 0  ⟺  remaining_pool_minor == 0` (شرط `Remainder Sweep`) | Transaction + `CHECK` + Test | الأرصدة اليتيمة في `1210` |
| **INV-C03** | `remaining_qty == SUM(IN qty) - SUM(OUT qty)` من دفتر `InventoryMovement` فقط | Reconciliation Query | انجراف الرصيد عن الحركات |
| **INV-C04** | `cogs_minor` في سطر البيع المرحَّل **غير قابل للتعديل**؛ أي تعديل تكلفة رجعي يذهب لحساب `5115 Retroactive COGS Adj` أو `5120 PPV` المنفصل | Domain + Immutability | `RT-02` |
| **INV-C05** | إعادة التقييم السالبة على مجمع متبقٍ تُقيَّد بـ `max_reduction = remaining_pool_minor`؛ أي فائض يذهب إلى `5115`/`5120` | Transaction + Test | `RT-02` (مجمع سالب) |
| **INV-C06** | عند `pending_qty == 0` في سطر مرتجع المورد (`C-52`) يجب أن يكون `pending_pool_minor == 0`؛ أي فرق عن قيمة الإشعار الدائن يُقفل في `5220`/`4220` | Transaction + Reconciliation | `RT-08` (رصيد عالق في `1290`) |
| **INV-C07** | في `C-52`: `accepted_qty + rejected_qty <= dispatched_qty` و`physically_returned_qty <= rejected_qty` و`dispatched_qty <= available_invoiced_qty` | Transaction + `CHECK` | ازدواج القبول/الرفض/الاستلام |
| **INV-C08** | **قيد `D25`:** يُمنع ترحيل `PurchaseReturn` على `GRN` غير مفوتر | Domain Guard + Test | خرق `D25` |

---

## 3. ثوابت المحاسبة والقيد المزدوج (`Accounting & Posting Invariants`)

| المعرّف | الثابت الرياضي / البرمجي | نوع الفرض | يمنع |
|---|---|---|---|
| **INV-A01** | لكل `PostingGroup` مرحَّل: `SUM(DEBIT) == SUM(CREDIT)`، `line_count >= 2`، وكل سطر `amount_minor > 0` | Transaction + Test | قيود غير متوازنة |
| **INV-A02** | كل حساب مستخدَم في أي قيد يجب أن يوجد في دليل الحسابات الرسمي (`CoA`) النشط (شاملاً `1290`, `2115`, `5115`, `5220`, `1115` عند اعتمادها) | FK / Validation | `RT-01` |
| **INV-A03** | **لا يوجد `PostingGroup` لـ `DRAFT` أو `PREPARED` (`C-54-R`)**؛ الترحيل فقط عند `POSTED`/`CONFIRMED` | Engine Guard | ترحيل أموال لم تخرج فعلياً |
| **INV-A04** | كل `JournalEntry` ينتمي إلى `PostingGroup` قائم، وكل `PostingGroup` يرتبط بـ `(source_doc_type, source_doc_id)` موجود فعلياً (فحص مرجعي + تدقيق دوري لأن FK متعدد الأشكال غير متاح في SQLite) | Engine + Audit Query | `RT-07` (قيود يتيمة) |
| **INV-A05** | **عدم التكرار الدلالي:** `UNIQUE(source_doc_type, source_doc_id, event_type, posting_seq)` مع **`NOT NULL` لكل الأعمدة** + اشتقاق `posting_seq` من المحرك (`= 1` لـ `POST`/`REVERSAL`) | Schema `UNIQUE` + `CHECK` + Test | `RT-07`, `AUD-05` |
| **INV-A06** | **سلامة العكس وإعادة الإصدار:** قاعدة **`Root Reversal`** + `UNIQUE(reversal_of_id)` + **DB Trigger** منع عكس العكس + `supersedes_doc_id`/`root_doc_id` بشرط `REVERSED` | Engine + `UNIQUE` + Trigger + Test | `RT-07`, `AUD-05`, `AUD-07` |
| **INV-A07** | لا `UPDATE` ولا `DELETE` على `PostingGroup` أو `JournalEntry` أو `InventoryMovement` أو `audit_logs` بعد الترحيل | DB Trigger / DAO Policy | تزوير السجل التاريخي |
| **INV-A08** | رصيد أي مورد/عميل/صندوق مشتق حصراً من دفتر `JournalEntry` (`SUM(Dr) - SUM(Cr)` أو العكس) ويساوي تجميع الحسابات الفرعية | Reconciliation Query | انجراف الرصيد |

---

## 4. ثوابت المدفوعات والموردين وجلسات الصندوق (`Payments, D27 & Cash Session Invariants`)

| المعرّف | الثابت الرياضي / البرمجي | نوع الفرض | يمنع |
|---|---|---|---|
| **INV-P01** | `1310 Supplier Advances` مخصَّص **حصراً** لدفعات نقدية/بنكية مدفوعة مقدماً (`D27 Model A`)؛ فوائض الإشعارات الدائنة تذهب لحساب مستقل (`2115` / `1315`) | CoA + Engine Guard | `RT-01` |
| **INV-P02** | لكل دفعة/سلفة: `SUM(active_allocations) + SUM(confirmed_refunds) <= confirmed_payment_amount` | Transaction + `D23` lock | `RT-06` (تخصيص/استرداد زائد) |
| **INV-P03** | لكل فاتورة شراء: `SUM(active_allocations) <= invoice_net_payable` (بعد خصم الإشعارات الدائنة المرتبطة) | Transaction + `D23` lock | `RT-06` (فاتورة مفرطة التخصيص) |
| **INV-P04** | لكل سطر `GRN`: `SUM(linked_invoiced_qty) <= accepted_received_qty` | Transaction + `CHECK` | `RT-11` (مضاعفة الاستلام/الفوترة) |
| **INV-P05** | لا تُغلق `CashSession` مع وجود عمليات نقدية بحالة `PREPARED` (`C-54-R`) معلّقة، ولا يُرحَّل أي قيد بتاريخ/مرجع وردية مغلقة | Engine Guard + Test | `RT-10` |
| **INV-P06** | تحويل نقد من الدرج للخزنة الرئيسية (`Cash Drop`) يُسجَّل `Dr 1115 / Cr 1110` (حركة أصل↔أصل)، منفصلاً تماماً عن المصروفات التشغيلية | CoA + Posting Rule | `RT-10` |
| **INV-P07** | لا يُعاد تنفيذ أي عملية `PREPARED`/`EXECUTING`/`UNKNOWN_OUTCOME`/`NEEDS_RECONCILIATION` تلقائياً بعد انهيار/تأخر/ضياع استجابة؛ ويُمنع إلغاء `UNKNOWN_OUTCOME` صامتاً (`AUD-06`) | Recovery Flow + Test | ازدواج الدفع أو إخفاء صرف |

---

## 5. فحص السلامة الكلي للنظام (Daily Audit Check)
1. `SUM(all DEBIT) == SUM(all CREDIT)` عبر كل قيود الدفتر العام.
2. `GL Balance(1210) == SUM(BatchCostPool.remaining_pool_minor)`.
3. `GL Balance(1290) == SUM(PurchaseReturnLine.pending_pool_minor)`.
4. `GL Balance(2110) == SUM(Supplier AP subledger)`.
5. `GL Balance(1310) == SUM(Unallocated D27 Model A Advances)`.
6. `0` قيود يتيمة أو `remaining_qty == 0 AND remaining_pool_minor != 0` أو `pending_qty == 0 AND pending_pool_minor != 0`.
