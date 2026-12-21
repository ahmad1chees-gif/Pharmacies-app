# المواصفة المرجعية الموحّدة لمرتجعات المبيعات والاسترداد وتوزيع وسائل الدفع (`CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md`)

- **المشروع:** Pharmaceutical Ecosystem
- **المرحلة:** `Phase B1.12.6 — Canonical Refunds, Returns & Split Tender Allocation`
- **الإصدار:** `v1.0-canonical-draft` (`2026-12-21`)
- **النطاق:** `DOCUMENTATION-ONLY — NO CODE / NO DATABASE CHANGES`
- **المراجع الأعلى والمرجعية الموحّدة:**
  - [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md)
  - [`../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)
  - [`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md)
  - [`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./CANONICAL_POSTING_AND_EVENT_IDENTITY.md)
  - [`CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md`](./CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md)
  - [`CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md`](./CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md)
  - [`CANONICAL_INVENTORY_COST_FOC_GRNI.md`](./CANONICAL_INVENTORY_COST_FOC_GRNI.md) *(`v1.1` — `INVENTORY_ASSET_ACCOUNT`)*
- **المواصفات النشطة المفحوصة:** [`FINANCIAL_EDGE_CASES.md`](./FINANCIAL_EDGE_CASES.md)، [`FINANCIAL_INVARIANTS.md`](./FINANCIAL_INVARIANTS.md)، [`EDGE_CASE_TEST_MATRIX.md`](./EDGE_CASE_TEST_MATRIX.md)، [`EXTERNAL_PAYMENT_STATE_MACHINE.md`](./EXTERNAL_PAYMENT_STATE_MACHINE.md).
- **حالة `Schema Freeze`:** **`BLOCKED`** — هذه الوثيقة مفاهيمية توثيقية فقط؛ لا تنشئ جداول أو DDL أو SQL أو Room Entities أو Migrations، ولا تعني جاهزية التنفيذ أو اعتماد الحسابات المفتوحة.

---

## 1. Purpose, Scope & Authority Separation (الهدف والنطاق وفصل السلطة)

تُنشئ هذه المواصفة المرجع المفاهيمي الموحّد لدورة: **مرتجع المبيعات من العميل (`Customer Return`)**، **رد الأموال (`Refund`)**، **الدفع المختلط (`Split Tender`)**، **التقريب النقدي الورقي (`Cash Rounding`)**، و**الاسترداد الإلكتروني ذي الأثر الخارجي (`External Refund Lifecycle`)**.

### 1.1 تصنيف المرجعيات (يُمنع الخلط بينها)

| التصنيف | الوصف | البنود ضمن هذه المواصفة |
|---|---|---|
| `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` *(اختير سابقاً في محادثة المشروع)* | مسجَّل في [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md)؛ لا يُعرض كقرار جديد | `UFD-01` (`HALF_EVEN`/`BigInteger`/`Largest Remainder`)، `UFD-03` (`Controlled AR` في `v1`)، `UFD-04` (`Cash Rounding` معطّل افتراضياً)، `UFD-06` (طبقات إعادة التقييم لمرتجع العميل)، `UFD-09` (حظر `2115`/`1290`/`5120`)، `UFD-11` (آلة الحالات السباعية وفصل الوردية/التطبيق/الدفع الخارجي)، `RD-INV-01` (عدم المساس بالفترات المغلقة و`accounting_date`)، `B18-DEC-04` (`Split Tender` وحفظ لقطة التقريب)، `B18-DEC-05` (المطابقة الخارجية ومنع `Blind Retry`)، `B18-DEC-07` (الكميات الست و`QUARANTINE`)، `B18-DEC-10` (التوزيع النسبي للـ `Refund` بـ `Largest Remainder`) |
| `HISTORICALLY_PARTIAL` *(موثّق جزئياً؛ النص الأصلي مفقود)* | لم يُستعد نصه الكامل؛ يُحفظ ملخصه فقط دون اختراع | `C-54-R` (فصل معاملة قاعدة البيانات عن الأثر الخارجي)، `C-47` (`NOT_RECOVERED`؛ مستبدَل بـ `UFD-01`)، `D23`/`D28` (التزامن و`canonical SHA-256`) |
| `PROPOSED_BY_ENGINEERING` *(مقترح هندسي توثيقي)* | توصية هيكلية غير معتمدة كقرار مالك نهائي | المعرّفات المفاهيمية المؤقتة للحسابات غير المعتمدة (§6)، ترتيب كسر التعادل المقترح لتوزيع `Refund` (§5.2)، قائمة `RRST-INV-01..14`، وسيناريوهات `T-RRST-01..16` |
| `OPEN_OWNER_DECISION` *(مفتوح — لا يُغلق بالتخمين)* | يمنع التفعيل أو `Schema Freeze` | `OOD-01`, `OOD-02`, `OOD-09`, `OOD-10`, `OOD-11`, `OOD-12`, `OOD-13`, `OOD-14`, `OOD-15`, `OOD-18` (التفصيل في §12) |

> **تصريح عدم الادعاء:** لم يُستعد النص الأصلي الكامل لـ `C-47` أو `C-54-R` أو `D23` أو `D28`، ولا توجد في هذا المشروع أي بوابة دفع إلكتروني حية أو تكامل بطاقة فعلي. كل الأمثلة الرقمية توضيحية لإثبات الآلية الحسابية فقط.

---

## 2. Entity & Operation Separation (فصل الكيانات والعمليات العشر)

يُحظر دمج أي كيانين أو عمليتين من القائمة التالية لمجرد ارتباطهما بالمعاملة التجارية نفسها:

| # | الكيان / العملية | الدور المحاسبي والتشغيلي المستقل | علاقته بغيره (لا دمج!) |
|---|---|---|---|
| 1 | **`Sales Invoice`** | يثبت التزام/استحقاق البيع التجاري ومبالغ السطور والضرائب والخصومات وقت البيع (غير قابل للتعديل بعد الترحيل) | **ليست دليلاً كافياً على تحصيل الأموال**؛ لا تُعدَّل بسبب مرتجع أو `Refund` |
| 2 | **`Payment`** | يثبت واقعة التحصيل الفعلي لأموال من العميل (نقد/إلكتروني/بنكي) في زمن ومرجع محددين | منفصل عن الفاتورة؛ وقد يكون غير مخصص جزئياً أو موزعاً على أكثر من فاتورة (`UFD-03`) |
| 3 | **`Tender`** | يمثل وسيلة الدفع الفردية داخل معاملة البيع أو التحصيل (مثلاً: نقدي، بطاقة إلكترونية، تحويل بنكي، أو ذمة آجلة `AR` كالتزام غير محصل) | وسيلة `AR` **ليست تحصيلاً نقدياً**؛ كل وسيلة تحتفظ بهويتها ومبلغها المتبقي |
| 4 | **`Tender Allocation`** | يربط مبلغاً محدداً من `Payment`/`Tender` بفاتورة بيع محددة (`SUM <= invoice_due` و`SUM <= tender_amount`) | يمنع الخلط بين المبلغ المستحق والمبلغ المحصّل والمبلغ المخصص لكل وسيلة |
| 5 | **`Customer Return`** | مستند تجاري مستقل يثبت قبول إرجاع أصناف/كميات مرتبطة بأسطر فاتورة البيع الأصلية | **منفصل** عن استلام البضاعة مادياً، وعن قرار `Refund`، وعن إشعار تخفيض `AR` |
| 6 | **`Refund`** | مستند مالي مستقل يثبت التزاماً/عملية رد أموال فعلية محصَّلة سابقاً للعميل | لا يُنشأ تلقائياً لكل مرتجع مقبول؛ **ممنوع** إن لم تُحصَّل أموال فعلاً |
| 7 | **`Refund Allocation`** | توزيع مبلغ `Refund` المعتمد على `Tender`s الأصلية المحصلة، مع تعقب الرصيد المتبقي القابل للاسترداد لكل وسيلة | مستقل عن `Tender Allocation` الأصلي (لا يحذفه ولا يعدّله) |
| 8 | **`Inventory Return Movement`** | حركة مخزون `append-only` تُدخل الكمية المرتجعة مادياً إلى **`QUARANTINE`** أولاً (`B18-DEC-07`) | **منفصلة** عن القبول التجاري للـ `Customer Return` وعن `Refund`؛ لا تعود تلقائياً إلى `Available-to-Sell` |
| 9 | **`Accounting Posting Group`** | مجموعة قيود مزدوجة متوازنة (`Dr == Cr`) مرتبطة بعملية ترحيل وحدث تجاري وفق [`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./CANONICAL_POSTING_AND_EVENT_IDENTITY.md) | قد ينتج عن معاملة البيع/المرتجع عدة `PostingGroup`s منفصلة (بيع، تكلفة، مرتجع، استرداد) |
| 10 | **`External Payment Operation`** | سجل النية الخارجية (`Outbox`) لإرسال أو استرداد دفع عبر مزود خارجي ضمن آلة الحالات السباعية (`UFD-11`) | مستقل عن `PostingGroup`؛ لا يولّد قيداً نهائياً قبل تأكيد `SUCCEEDED` |

---

## 3. Relationship Between Sale & Collection (العلاقة بين البيع والتحصيل)

1. **أنماط الفاتورة المدعومة تصميمياً (`UFD-03`):**
   - **نقدية كاملة (`Cash`)**، **إلكترونية كاملة (`Card/Electronic`)**، **مختلطة (`Split Tender`)**، **آجلة (`Controlled AR`)**، أو **مختلطة بين تحصيل فوري وذمة آجلة (`Partial Collection + AR`)**.
2. **الفاتورة ليست إثبات تحصيل:** `Sales Invoice` تثبت الإيراد/المستحق فقط؛ التحصيل لا يثبت إلا بكيان `Payment` + `Tender` + `Tender Allocation` مؤكد.
3. **الفصل الثلاثي الإلزامي لكل فاتورة:**
   - **المبلغ المستحق (`Amount Due`)**
   - **المبلغ المحصّل فعلياً (`Amount Collected`)**
   - **المبلغ المخصَّص لكل وسيلة دفع (`Allocated per Tender`)** (إضافةً إلى الرصيد المفتوح غير المحصَّل في `AR`).
4. **حظر استرداد غير المحصَّل:** لا يجوز إصدار `Refund` نقدي أو إلكتروني إلا في حدود المبلغ **المحصَّل فعلياً والقابل للاسترداد**.
5. **الجزء غير المحصَّل (`AR`):** عند إرجاع بضاعة من فاتورة آجلة أو مختلطة قبل السداد، يُعالَج الجزء غير المحصَّل عبر **مستند تخفيض ذمم مدينة / إشعار دائن مرتبط بالمصدر (`AR Credit Adjustment`)** منفصل تماماً عن `Refund` النقدي أو الإلكتروني.

---

## 4. Partial & Full Customer Returns (المرتجعات الجزئية والكاملة)

1. **الربط الإلزامي بالأصل:** كل سطر في `Customer Return` يرتبط صراحةً بـ:
   - مرجع فاتورة البيع الأصلية (`original_invoice_id`)
   - مرجع سطر البيع الأصلي (`original_sale_line_id`)
   - مرجع الدفعة الأصلية (`batch_id`) عند انطباق تتبع الدفعة وطبقات إعادة التقييم (`UFD-06` في [`CANONICAL_INVENTORY_COST_FOC_GRNI.md`](./CANONICAL_INVENTORY_COST_FOC_GRNI.md) §10–§11).
2. **حارس الكمية القابلة للإرجاع:**
   `returnable_qty = original_sold_qty - SUM(prior_accepted_returned_qty)`
   ويُرفض أي مرتجع يحقق `requested_return_qty > returnable_qty` أو `<= 0`.
3. **عدم قابلية تعديل الفاتورة الأصلية:** تبقى `Sales Invoice` الأصلية وقيودها وتقريبها وتفاصيل وسائل دفعها ثابتة (`Immutable`). يُسجَّل كل مرتجع كمستند مستقل جديد.
4. **الفصل الزمني والعملياتي لثلاث خطوات مستقلة:**
   1. **القبول التجاري (`Commercial Acceptance`):** موافقة الصيدلية على إرجاع الصنف والكمية وفق السياسة.
   2. **الاستلام المادي (`Physical Receipt`):** تسجيل `Inventory Return Movement` في حالة **`QUARANTINE`** أولاً (`B18-DEC-07`). **لا تصبح البضاعة `Available-to-Sell` تلقائياً** قبل الفحص والقبول المخزني.
   3. **التسوية المالية (`Financial Settlement / Refund`):** لا يُفترض أن كل مرتجع مقبول يستلزم `Refund` فورياً؛ فقد يُسوّى بتخفيض `AR`، أو رصيد عميل معتمد مستقبلاً (إن أُقرّت سياسته)، أو `Refund` مستقل لاحقاً، أو رفض ردّ نقدي مع استلام تالف حسب السياسة.

---

## 5. Proportional Refund Allocation on Split Tenders (`B18-DEC-10`)

### 5.1 القواعد المختارة سابقاً بتفويض المالك (`OWNER_SELECTED_BY_DELEGATED_AUTHORITY`)
1. يُوزَّع مبلغ `Refund` المعتمد **نسبياً** على وسائل الدفع الأصلية المحصلة (`Collected Tenders`) لتلك الفاتورة.
2. تُستخدم خوارزمية **`Largest Remainder`** مع حسابات وسيطة بـ **`BigInteger`** حصراً (ممنوع `Float` أو `Double`؛ `UFD-01`, `B18-DEC-10`).
3. **سقف التخصيص لكل وسيلة:** `refund_alloc_i <= remaining_refundable_i`، حيث:
   `remaining_refundable_i = confirmed_collected_i - SUM(prior_confirmed_or_reserved_refund_alloc_i)`.
4. **التوازن التام:** `SUM(refund_alloc_i) == approved_refund_amount`.
5. **السقف الإجمالي التراكمي:** `SUM(prior_refunds) + current_refund <= total_confirmed_collected_refundable`.
6. **تعدد الاستردادات الجزئية:** يُحسب كل استرداد لاحق ضد **الرصيد المتبقي الفعلي القابل للاسترداد لكل وسيلة (`remaining_refundable_i`)** مع منع إعادة استخدام أي رصيد مسترد سابقاً أو محجوز لعملية استرداد قيد الانتظار (`PREPARED`/`EXECUTING`/`UNKNOWN_OUTCOME`/`NEEDS_RECONCILIATION`).

### 5.2 الخوارزمية الحتمية وترتيب كسر التعادل (`PROPOSED_BY_ENGINEERING` متوافق مع `INV-M05`)
عند توزيع مبلغ `R > 0` (بوحدة الأساس الصغرى `money_scale = 1000`، `BigInteger`) على وسائل الدفع المؤهلة ذوات الأرصدة المتبقية `w_i = remaining_refundable_i >= 0` ومجموع `W = SUM(w_i)`:

1. تحقق: `0 < R <= W` وجميع `w_i >= 0` (الوسائل ذات `w_i == 0` تحصل على `0` دائماً).
2. إذا كان `R == W` (`Remainder Sweep`): يُخصَّص لكل وسيلة كامل رصيدها المتبقي `alloc_i = w_i` (بلا باقٍ).
3. وإلا، لكل وسيلة بوزن `w_i > 0`:
   - `exact_num_i = R * w_i` (`BigInteger`)
   - `q_i = exact_num_i / W` (قسمة صحيحة نحو الصفر)
   - `r_i = exact_num_i % W` (الباقي الموجب)
4. المتبقي للتوزيع: `rem = R - SUM(q_i)`.
5. يُفرَز المرشحون (`w_i > 0`) بترتيب كلي حتمي ومستقر (**لا يعتمد على ترتيب الذاكرة أو Hash**):
   **`(r_i DESC, tender_seq ASC, tender_uid COLLATE BINARY ASC)`**
   حيث `tender_seq` ترتيب تسجيل وسيلة الدفع الأصلية في الفاتورة، و`tender_uid` المعرّف النصي الفريد غير القابل للتغيير.
6. تُضاف `+1` وحدة صغرى لأول `rem` وسائل وفق هذا الترتيب، مع التحقق من عدم تجاوز `alloc_i <= w_i` (إن وصلت وسيلة لسقفها تُستثنى وتُرحَّل الوحدة للتالية).
7. التحقق النهائي: `SUM(alloc_i) == R` و`0 <= alloc_i <= w_i` لكل وسيلة.

### 5.3 المثال المرجعي (`IQD` — `money_scale = 1000`)

- **فاتورة بيع أصلية بقيمة `100,000 IQD`** (`100,000,000` وحدة صغرى):
  - `Cash Tender`: **`60,000 IQD`** (`60%`)
  - `Card Tender`: **`40,000 IQD`** (`40%`)
- **عملية `Refund` معتمدة بقيمة `25,000 IQD`** (`25,000,000` وحدة صغرى):
  - حصة `Cash`: `25,000 × 60,000 / 100,000 =` **`15,000 IQD`** (`rem = 0`).
  - حصة `Card`: `25,000 × 40,000 / 100,000 =` **`10,000 IQD`** (`rem = 0`).
- **التحقق:** `15,000 + 10,000 == 25,000 IQD`.
- **الأرصدة المتبقية القابلة للاسترداد بعد هذا الاسترداد:**
  - `Cash remaining`: `60,000 - 15,000 =` **`45,000 IQD`**.
  - `Card remaining`: `40,000 - 10,000 =` **`30,000 IQD`**.
  - الإجمالي المتبقي القابل للاسترداد: **`75,000 IQD`** (`45,000 + 30,000`).

> **تنبيه إلزامي:** هذا المثال يثبت **آلية التوزيع الحسابي فقط**، و**لا يثبت وجود تكامل دفع إلكتروني فعلي أو بطاقة حية في التطبيق الحالي**.

---

## 6. Accounting Treatment & Chart of Accounts Compliance (الحسابات والقيود)

### 6.1 الالتزام بدليل الحسابات الموحد (`CANONICAL_CHART_OF_ACCOUNTS.md`)
- **ممنوع اختراع أرقام حسابات جديدة.**
- **ممنوع استخدام `1210` بوصفه حساب مخزون معتمداً** (`PROPOSED_NOT_APPROVED` في `CANONICAL_CHART_OF_ACCOUNTS.md` `L52, L187` ومصالحة `Phase B1.12.5.1`).
- **ممنوع استخدام الحسابات الملغاة/المعطلة:** `2115` (`RETIRED_RESERVED`)، `1290` (`PROHIBITED_IN_GL`)، `5120` (`RESERVED_DISABLED`).
- **الحسابات المعتمدة تصميمياً ذات الصلة المباشرة فقط:** `5110` (`Historic COGS`)، `5115` (`Retroactive COGS Adjustment`) *(مع بقاء `1410` مشروطاً بـ `OOD-10`، و`4120`/`4130` غير محسومتين بـ `OOD-14`)*.

### 6.2 المعرّفات المفاهيمية المؤقتة (`PROPOSED_BY_ENGINEERING` — ليست أرقام `GL` معتمدة!)

| المعرّف المفاهيمي المؤقت | الغرض المحاسبي | حالة رقم `GL` في `CANONICAL_CHART_OF_ACCOUNTS.md` |
|---|---|---|
| **`INVENTORY_ASSET_ACCOUNT`** | أصل المخزون المرتجع (`QUARANTINE`/مقبول) | `PROPOSED_NOT_APPROVED` (`1210` غير معتمد) — **`OOD-14`** |
| **`SALES_RETURN_OR_REVENUE_ACCOUNT`** | عكس/تخفيض إيراد المبيعات (`Sales Returns` / `Contra-Revenue`) | `UNRESOLVED` (`4120` غير معتمد؛ `4110` `PROPOSED_NOT_APPROVED`) — **`OOD-14`** |
| **`CASH_ACCOUNT`** | الصندوق النقدي عند الدفع/الاسترداد النقدي المؤكد | `PROPOSED_NOT_APPROVED` (`1110` غير معتمد) — **`OOD-14`** |
| **`CARD_BANK_ACCOUNT`** | البنك/القناة الإلكترونية عند التأكيد الخارجي | `PROPOSED_NOT_APPROVED` (`1120` غير معتمد) — **`OOD-14`** |
| **`AR_CONTROL_ACCOUNT`** | ذمم العملاء المدينة المضبوطة (`UFD-03`) | `PROPOSED_NOT_APPROVED` (`1150` غير معتمد) — **`OOD-14`** |
| **`CUSTOMER_REFUND_CLEARING_ACCOUNT`** | التزام ردّ مؤقت عند فصل قبول المرتجع عن ردّ الأموال الفوري *(إن اعتُمد مسار الفصل المحاسبي)* | **غير محدد في `CoA` — `OPEN_OWNER_DECISION` (`OOD-14`)** |
| **`CASH_ROUNDING_DELTA_ACCOUNT`** | حساب فرق التقريب النقدي الورقي (`UFD-04`) | `PROPOSED_NOT_APPROVED` (`4490`/`5490` غير معتمدتين) — **`OOD-01`/`OOD-02`/`OOD-14`** |

### 6.3 الفصل المحاسبي بين أثر المرتجع وأثر رد الأموال
1. **قيد أثر المرتجع التجاري والتكلفة (عند القبول/المستند المعتمد):**
   - جانب الإيراد/الاستحقاق: `Dr SALES_RETURN_OR_REVENUE_ACCOUNT` (+ ضريبة عكسية مشروطة بـ `OOD-10` إن انطبقت) `/ Cr AR_CONTROL_ACCOUNT` *(للجزء الآجل غير المحصل)* أو `/ Cr CUSTOMER_REFUND_CLEARING_ACCOUNT` *(للجزء المحصل المنتظر رده — مفتوح في `OOD-14` حتى اعتماد رقم حسابه وموقعه!)*.
   - جانب التكلفة (`UFD-06` وفق [`CANONICAL_INVENTORY_COST_FOC_GRNI.md`](./CANONICAL_INVENTORY_COST_FOC_GRNI.md) §10–§11):
     - `Dr INVENTORY_ASSET_ACCOUNT / Cr 5110 Historic COGS` (الحصة الأصلية للسطر).
     - `Dr INVENTORY_ASSET_ACCOUNT / Cr 5115 Retroactive COGS Adjustment` (حصة طبقة إعادة التقييم مع `Remainder Sweep` إن وُجدت).
2. **قيد رد الأموال (`Refund`) — لا يُرحَّل نهائياً إلا عند التأكيد الفعلي:**
   - للاسترداد النقدي المؤكد: `Dr CUSTOMER_REFUND_CLEARING_ACCOUNT` (أو الطرف المقابل المعتمد في `OOD-14`) `/ Cr CASH_ACCOUNT`.
   - للاسترداد الإلكتروني: **لا يُنشأ قيد نهائي** في حالات `PREPARED`/`EXECUTING`/`UNKNOWN_OUTCOME`/`NEEDS_RECONCILIATION`/`FAILED`/`CANCELLED`. يُرحَّل **فقط** عند وصول دليل مؤكد **`SUCCEEDED`**: `Dr CUSTOMER_REFUND_CLEARING_ACCOUNT / Cr CARD_BANK_ACCOUNT`.
3. **حراس القيد:** كل `PostingGroup` متوازن (`SUM(Dr) == SUM(Cr)`). لا يُعدَّل أو يُحذف أي قيد مرحَّل (`Append-Only`).

> **تنبيه السياسة المفتوحة:** إذا تداخل مرتجع جزئي مع خصم سطر غير محفوظ أو ضريبة غير محسومة (`OOD-10`) أو فرق تقريب (`OOD-02`) أو حساب لم يُحسم رقمه (`OOD-14`)، **يُعرَض القيد التفصيلي كقرار مفتوح (§12) ولا يُخترع حل محاسبي نهائي**.

---

## 7. `Cash Rounding` & `Split Tender` (`UFD-04`, `B18-DEC-04`)

- **الحالة الافتراضية:** التقريب النقدي الورقي **معطّل افتراضياً** (`OFF`).
- **نطاق التطبيق عند التفعيل المستقبلي فقط:** ينطبق حصراً على **الجزء النقدي الورقي (`Cash Tender`)**. **ممنوع** تطبيقه على `Card` أو `Bank` أو `AR`.
- **اللقطة التاريخية الإلزامية المحفوظة مع الفاتورة (`Immutable Snapshot`):**
  1. `Original Cash Amount` (المبلغ النقدي قبل التقريب)
  2. `Rounded Cash Amount` (المبلغ النقدي بعد التقريب)
  3. `Rounding Difference` (فرق التقريب الفعلي)
  4. `Rounding Increment` (وحدة التقريب، مثلاً `250` أو `500 IQD` كخيار تصميمي فقط)
  5. `Rounding Rule` (القاعدة المطبقة عند البيع)
  6. `Policy Version` (إصدار سياسة التقريب وقت البيع)
- **عدم الرجعية:** **لا يُعاد حساب التقريب التاريخي** عند المرتجع أو عند تغيير إعدادات النظام الحالية، و**لا تتغير قيمة الفاتورة الأصلية** بسبب `Refund` جزئي.

> **بوابات تمنع التفعيل (`OPEN_OWNER_DECISION`):**
> - **`OOD-01`:** قاعدة كسر التعادل للتقريب النقدي (`Cash Rounding ties` مثل منتصف `125` أو `250 IQD`) **غير محسومة**.
> - **`OOD-02`:** كيفية توزيع فرق التقريب النقدي على **المرتجعات الجزئية** **غير محسومة**.
> **يُحظر** اعتماد توزيع تناسبي لفرق التقريب أو قاعدة تقريب جديدة دون قرار مالك صريح مكتوب.

---

## 8. External Electronic Refunds — 7-State Machine (`UFD-11`, `B18-DEC-05`, `C-54-R`)

تحافظ هذه المواصفة على آلة الحالات السباعية المعتمدة تصميمياً في [`EXTERNAL_PAYMENT_STATE_MACHINE.md`](./EXTERNAL_PAYMENT_STATE_MACHINE.md) و[`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./CANONICAL_POSTING_AND_EVENT_IDENTITY.md) §12:

| الحالة | المعنى بالنسبة للـ `Refund` الخارجي | قيد `GL` نهائي؟ | إعادة إرسال تلقائية؟ | الانتقالات المسموحة |
|---|---|---|---|---|
| **`PREPARED`** | نية `Refund` محفوظة محلياً ذرياً مع `idempotency_key` قبل أي تفاعل خارجي (وتحجز الرصيد القابل للاسترداد مؤقتاً لمنع الصرف المزدوج!) | **لا** | **ممنوع** | `EXECUTING`, `CANCELLED` |
| **`EXECUTING`** | سُجّلت قبل إرسال طلب الاسترداد إلى المزود/تسليم النقد فعلياً | **لا** | **ممنوع** | `SUCCEEDED`, `FAILED`, `UNKNOWN_OUTCOME` |
| **`UNKNOWN_OUTCOME`** | انهار التطبيق، انقطع الاتصال، أو انتهت المهلة بعد الإرسال دون نتيجة مؤكدة | **لا** | **ممنوع قطعياً (`No Blind Retry`)** | `NEEDS_RECONCILIATION`, `SUCCEEDED`, `FAILED` |
| **`NEEDS_RECONCILIATION`** | بانتظار مطابقة يدوية أو استعلام مزود موثق عند تعذّر الإثبات الفوري | **لا** | **ممنوع قطعياً** | `SUCCEEDED`, `FAILED` *(بدليل وموافقة موثقة فقط)* |
| **`SUCCEEDED`** *(نهائية)* | وصل دليل نجاح مؤكد (`external_tx_id` / `proof_ref`) ورُحِّل قيد الاسترداد ذرياً | **نعم (ذرياً)** | **ممنوع** | لا يوجد |
| **`FAILED`** | ثبت بدليل قاطع عدم تنفيذ أي ردّ خارجي (يُحرَّر الحجز المؤقت للرصيد) | **لا** | **لا** *(يلزم إنشاء `PREPARED` جديد بإرادة صريحة)* | — |
| **`CANCELLED`** *(نهائية)* | أُلغي الطلب **قبل** الإرسال الخارجي فقط (`PREPARED → CANCELLED`) | **لا** | **ممنوع** | لا يوجد |

**قيود الأمان والخصوصية والنزاهة:**
1. **حراس الانتقال:** ممنوع `EXECUTING → CANCELLED` أو `UNKNOWN_OUTCOME → CANCELLED` أو `NEEDS_RECONCILIATION → CANCELLED`.
2. **فصل المسارات الثلاثة (`UFD-11`):** إغلاق الوردية (`Shift Close`) ≠ إغلاق/انهيار التطبيق (`App Close`) ≠ دورة الاسترداد الخارجية (`External Refund Lifecycle`). يُمنع إغلاق الوردية بصمت فوق عملية `UNKNOWN_OUTCOME`.
3. **حد الضمان:** لا يُدَّعى **`Exactly-Once`** دون دعم فعلي من مزود الدفع؛ الحد العملي هو **`At-Most-Once Auto-Execution`** + مطابقة موثقة.
4. **الأسرار والبيانات الحساسة:** يُحظر تخزين أرقام البطاقات الكاملة، `CVV`، رموز `PIN`، أو أسرار مزود الدفع محلياً.
5. **حد النسخة الترويجية:** **لا يُنفَّذ أي تكامل دفع أو استرداد إلكتروني حي ضمن النسخة الترويجية (`Phase P0+`).**

---

## 9. Cancellation, Reversal & Audit Trail (الإلغاء والعكس والتدقيق)

1. المستندات والقيود المؤكدة غير قابلة للحذف أو التعديل (`Append-Only`).
2. كل عكس محاسبي يرتبط بمرجع صريح للعملية الأصلية (`reversal_of_posting_group_id`) ويُحظر عكس العملية نفسها مرتين (`UNIQUE(reversal_of_id)` / منع `ALREADY_REVERSED` ومنع `REVERSAL_OF_REVERSAL_FORBIDDEN` وفق [`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./CANONICAL_POSTING_AND_EVENT_IDENTITY.md) §9).
3. **حظر محو الأثر الخارجي:** إذا وصل `Refund` إلى حالة **`SUCCEEDED`** خارجياً، **يُمنع** عكسه بطريقة توحي بأنه لم يخرج مال؛ أي استعادة لاحقة (مثل تحصيل عكسي من العميل أو تصحيح خطأ خارجي) تُسجَّل **كعملية مالية جديدة مستقلة** مؤيدة بأدلتها الخارجية.
4. **التمييز الصريح:**
   - **إلغاء قبل الإرسال (`CANCELLED`):** لم يبدأ أي أثر خارجي؛ صفر قيد `GL`.
   - **فشل المزود (`FAILED`):** بدأ الطلب وثبت عدم التنفيذ؛ صفر قيد `GL`.
   - **استرداد مؤكد (`SUCCEEDED`):** أثر خارجي مثبت وقيد `GL` مرحّل؛ لا يُحذف ولا يُلغى صامتاً.

---

## 10. Accounting Period Interaction (`CANONICAL_APFC`)

1. لا تُعدَّل أي فترة محاسبية مغلقة (`CLOSED`)، ولا تُعاد فتحها تلقائياً بسبب مرتجع أو `Refund` متأخر (`RD-INV-01`).
2. تُسجَّل المرتجعات والاستردادات المتأخرة في **فترة محاسبية مفتوحة (`OPEN`)** مع حفظ أربعة تواريخ/مراجع مستقلة:
   - `original_event_date` / `original_invoice_date` (تاريخ البيع الأصلي)
   - `recorded_at` (وقت تسجيل المستند فعلياً)
   - `posting_date` / `accounting_date` (تاريخ الترحيل المحاسبي الفعلي)
   - `accounting_period_id` (الفترة المفتوحة التي استوعبت القيد)
3. لا يُعدَّل `5110` المسجّل في الفترة المغلقة بأثر رجعي؛ يعكس المرتجع في الفترة المفتوحة وفق `UFD-06`.

---

## 11. Invariants & Analytical Test Scenarios (`PROPOSED_NOT_EXECUTED`)

### 11.1 الثوابت المفاهيمية (`RRST-INV-01..14`)

| ID | الثابت | المرجع / الصلاحية |
|---|---|---|
| **`RRST-INV-01`** | لا يُردّ أبداً مبلغ يتجاوز إجمالي المبالغ المحصّلة فعلياً والقابلة للاسترداد | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-10`) |
| **`RRST-INV-02`** | لكل وسيلة دفع: `SUM(confirmed_refund_alloc) + SUM(reserved_pending_refund_alloc) <= confirmed_collected_tender` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-10`, `UFD-11`) |
| **`RRST-INV-03`** | لكل `Refund`: `SUM(refund_allocations) == approved_refund_amount` (بـ `BigInteger` + `Largest Remainder`؛ لا `Float`/`Double`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-01`, `B18-DEC-10`) |
| **`RRST-INV-04`** | لكل سطر بيع أصلي: `SUM(accepted_return_qty) <= original_sold_qty` ولا يُقبل `<= 0` | `PROPOSED_BY_ENGINEERING` + `B18-DEC-07` |
| **`RRST-INV-05`** | لا يُعاد استخدام أي رصيد مسترد سابقاً أو محجوز لعملية `Refund` معلّقة | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-10`, `UFD-11`) |
| **`RRST-INV-06`** | لا يُحوَّل جزء `AR` غير المحصل إلى `Refund` نقدي أو إلكتروني؛ يُعالَج بتخفيض `AR` مستقل | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-03`) |
| **`RRST-INV-07`** | لا يُعتبر طلب الاسترداد الخارجي ناجحاً ولا يُرحَّل له قيد نهائي قبل دليل `SUCCEEDED` مؤكد | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-11`, `B18-DEC-05`) |
| **`RRST-INV-08`** | لا يُرحَّل أي `PostingGroup` غير متوازن (`SUM(Dr) != SUM(Cr)`) أو برقم حساب غير معتمد أو محظور (`2115`/`1290`/`5120`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-09`) |
| **`RRST-INV-09`** | الفاتورة الأصلية وقيودها وتخصيصات الدفع الأصلية غير قابلة للتعديل أو الحذف (`Append-Only`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-03`, `RD-INV-01`) |
| **`RRST-INV-10`** | تُحفَظ لقطة التقريب النقدي الأصلية الستية كاملةً ولا يُعاد تقريب فاتورة تاريخية ولا يُمسّ `Card`/`Bank`/`AR` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-04`, `B18-DEC-04`) |
| **`RRST-INV-11`** | كل كمية مرتجعة من عميل تدخل `QUARANTINE` أولاً ولا تدخل `Available-to-Sell` تلقائياً | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`B18-DEC-07`) |
| **`RRST-INV-12`** | ممنوع `Blind Retry` أو `CANCELLED` بعد `EXECUTING`/`UNKNOWN_OUTCOME`/`NEEDS_RECONCILIATION` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-11`, `B18-DEC-05`) |
| **`RRST-INV-13`** | لا يُعكس نفس المستند مرتين، ولا يُمحى الأثر الخارجي لـ `Refund` بحالة `SUCCEEDED` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`CANONICAL_PID`, `UFD-11`) |
| **`RRST-INV-14`** | لا تُعدَّل فترة محاسبية مغلقة ولا يُعاد فتحها تلقائياً؛ وتُحفظ `original_event_date`/`recorded_at`/`posting_date`/`period` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`RD-INV-01`, `CANONICAL_APFC`) |

### 11.2 سيناريوهات الاختبار التحليلية (`T-RRST-01..16` — جميعها **`PROPOSED_NOT_EXECUTED`**)

| Test ID | السيناريو | النتيجة التحليلية المتوقعة | الثابت | الحالة |
|---|---|---|---|---|
| **`T-RRST-01`** | فاتورة `Cash` فقط (`50,000`) و`Refund` `20,000` | كامل الاسترداد (`20,000`) على `Cash Tender`؛ المتبقي `30,000` | `RRST-INV-01..03` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-02`** | فاتورة `Card` فقط (`40,000`) و`Refund` `15,000` | ينشئ `External Payment Operation` (`PREPARED` أولاً)؛ لا قيد نهائي قبل `SUCCEEDED` | `RRST-INV-07` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-03`** | `Split Tender`: `100,000` (`Cash 60k` + `Card 40k`) و`Refund 25,000` | `Cash 15,000` + `Card 10,000`؛ المتبقي `45k`/`30k` (لا يثبت وجود تكامل حي) | `RRST-INV-03` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-04`** | `Refund` جزئي متكرر مع كسر غير قابل للقسمة (مثلاً `10,000` ثلاث مرات على `2:1`) | `Largest Remainder` بترتيب كسر التعادل الحتمي دون تجاوز سقف أي وسيلة ودون إعادة استخدام الرصيد | `RRST-INV-02,03,05` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-05`** | `Refund` كامل لجميع الوسائل بعد استرداد جزئي سابق | `Remainder Sweep`: يُسترد الرصيد المتبقي بدقة بحيث يصبح المتبقي `0` لكل وسيلة | `RRST-INV-02,03` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-06`** | فاتورة مختلطة: `100,000` (`Cash 30k` محصّل + `AR 70k` غير محصل)، مرتجع `80,000` | أقصى `Refund` نقدي مسموح = `30,000` فقط (أو وفق سياسة ترتيب التخفيض)؛ **`AR` غير المحصل يُخفَّض بمستند `AR` ولا يُصرف كنقد** | `RRST-INV-01,06` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-07`** | مرتجع عميل مقبول ومستلم مادياً دون `Refund` فوري | تدخل الكمية `QUARANTINE`؛ لا يُنشأ قيد خروج نقدي تلقائياً؛ تبقى التسوية المالية مستقلة | `RRST-INV-11` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-08`** | فشل استرداد إلكتروني مؤكد (`FAILED`) من المزود | صفر قيد `GL`؛ يُحرَّر حجز الرصيد؛ أي محاولة لاحقة تكون `PREPARED` جديدة | `RRST-INV-07,12` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-09`** | انهيار التطبيق أو `Timeout` بعد الإرسال (`UNKNOWN_OUTCOME`) | تتحول إلى `UNKNOWN_OUTCOME` ثم `NEEDS_RECONCILIATION`؛ ممنوع `Blind Retry` أو `CANCELLED` أو إغلاق الوردية بصمت | `RRST-INV-07,12` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-10`** | تكرار نفس طلب الـ `Refund` بنفس المفتاح أو مفتاح مختلف | يُرفض التكرار ولا يُضاعف التخصيص أو الأثر المالي (`Idempotency` + قفل الرصيد) | `RRST-INV-05,13` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-11`** | محاولة `Refund` يتجاوز المبلغ المحصل أو المتبقي لوسيلة | رفض فوري قبل إنشاء `PREPARED` أو أي قيد | `RRST-INV-01,02` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-12`** | محاولة إرجاع كمية تتجاوز `sold_qty - prior_returned_qty` | رفض فوري دون تعديل الفاتورة أو إنشاء حركة مخزون | `RRST-INV-04,09` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-13`** | فاتورة ذات تقريب نقدي (افتراضياً معطّل؛ اختبار تفعيل مستقبلي بعد `OOD-01`) | يحفظ الحقول الستة للتقريب على `Cash` فقط؛ لا يُمسّ `Card`/`Bank`/`AR` | `RRST-INV-10` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-14`** | مرتجع جزئي على فاتورة لها تقريب نقدي سابق | **محظور الحسم الحسابي قبل إغلاق `OOD-02`**؛ يُختبر حفظ اللقطة التاريخية دون تعديل الفاتورة الأصلية | `RRST-INV-09,10` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-15`** | مرتجع أو `Refund` متأخر يخص فاتورة في فترة محاسبية `CLOSED` | يُرفض تعديل الفترة المغلقة؛ يُسجَّل المستند في فترة `OPEN` بحفظ التواريخ الأربعة | `RRST-INV-14` | `PROPOSED_NOT_EXECUTED` |
| **`T-RRST-16`** | محاولة عكس `Refund` خارجي بحالة `SUCCEEDED` أو عكس مرتجع معكوس مسبقاً | يُرفض العكس المزدوج؛ ولا يُمحى الأثر الخارجي بل يُوثَّق كعملية مقابلة جديدة بأدلتها | `RRST-INV-13` | `PROPOSED_NOT_EXECUTED` |

> **تصريح صريح:** جميع السيناريوهات أعلاه (`16/16`) لم تُنفَّذ في Kotlin أو Robolectric أو `API 29` (`PROPOSED_NOT_EXECUTED`).

---

## 12. Open Decisions Register (سجل القرارات المفتوحة الخاصة بهذه المواصفة)

| # | المسألة المفتوحة | الربط بـ `OOD-*` | لماذا لا تُغلق بالتخمين؟ |
|---|---|---|---|
| 1 | **توزيع فرق التقريب النقدي على المرتجعات الجزئية** | **`OOD-02`** | خطر رد مبلغ مخالف للمقبوض فعلياً أو بقاء فرق دائم؛ ممنوع فرض توزيع تناسبي بلا قرار صريح |
| 2 | **قاعدة كسر التعادل للتقريب النقدي (`Cash Rounding ties`)** | **`OOD-01`** | منتصف `125` أو `250 IQD` غير محسوم ويمنع تفعيل التقريب النقدي (`UFD-04`) |
| 3 | **معالجة الضرائب والخصومات للمرتجعات عند غياب تفاصيل السطر الأصلي** (أو عند خصم إجمالي على الفاتورة) | **`OOD-10`**, **`OOD-14`**, **`OOD-15`** | يتوقف على التحقق الضريبي العراقي وسياسة توزيع الخصم الإجمالي ومنع افتراض نسب ضريبية |
| 4 | **القيود المقابلة للحالات بلا حسابات معتمدة** (`INVENTORY_ASSET_ACCOUNT` بدلاً من `1210`، `4120`/`4130`، `CUSTOMER_REFUND_CLEARING_ACCOUNT`، `1110`/`1120`/`1150`، `4490`/`5490`) | **`OOD-14`** | `CANONICAL_CHART_OF_ACCOUNTS.md` يمنع الترقية التلقائية أو اختراع أرقام حسابات |
| 5 | **الاختلافات التشغيلية والمحاسبية بين الاسترداد النقدي المباشر، الإلكتروني، والمقاصة مع `AR` أو رصيد العميل** (بما يشمل أولوية التخفيض في فاتورة مختلطة `Cash + AR`!) | **`OOD-03`**, **`OOD-14`**, **`UFD-03`** | لا يوجد قرار مالك يحدد إن كان المرتجع في فاتورة مختلطة يخفض `AR` أولاً أم يتوزع نسبياً مع النقد المحصل |
| 6 | **معالجة فشل أو تعذّر إثبات استرداد خارجي بعد الإرسال** (سقوف زمنية، صلاحيات الشطب/المصالحة اليدوية، وتوثيق المطابقة) | **`OOD-09`**, **`OOD-12`**, **`OOD-13`** | مرتبط باستكمال `C-54-R` و`D23`/`D28` وسياسة إغلاق الوردية والفترة |
| 7 | **تحديد مصير بضاعة مرتجع العميل بعد `QUARANTINE`** (الفحص، إعادة الإدخال إلى `Available`، الإتلاف، أو التحويل لتعويض مورد) وسياسة `PENDING_VALUATION` | **`OOD-18`**, **`OOD-14`** | يحتاج حسم ضوابط الفحص وحسابات التلف دون استخدام `1290`/`5120` |

---

## 13. Conflict Audit Table (`C-RRST-01..10`)

| # | الملف النشط | الموضع | التعارض المرصود | الحالة |
|---|---|---|---|---|
| **`C-RRST-01`** | `ACCOUNTING_POSTING_SPEC.md` | `L50, L143` | يدرج `4120` (`Sales Returns`) كحساب مقترح نشط بينما هو `UNRESOLVED_DEFINITION` في `CoA` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-14`, `OOD-15`) |
| **`C-RRST-02`** | `ACCOUNTING_POSTING_SPEC.md` | `L116` | يفتقد حالة **`UNKNOWN_OUTCOME`** في مسار إغلاق الوردية والدفع الخارجي (`UFD-11`) | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-RRST-03`** | `FINANCIAL_INVARIANTS.md` | `L19` (`INV-M07`) | يفترض حسم عكس `cash_rounding_delta` عند الرد دون التمييز بين الرد الكامل والجزئي المفتوح في `OOD-02` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-02`, `OOD-15`) |
| **`C-RRST-04`** | `FINANCIAL_INVARIANTS.md` | `L28, L43, L57, L69, L70` | يشير إلى `1210`, `1290`, `2115`, `5120`, `1115` غير المعتمدة/المحظورة؛ وإلى `1315` كبديل عام لفوائض `CN` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-14`, `OOD-15`) |
| **`C-RRST-05`** | `EDGE_CASE_TEST_MATRIX.md` | `L24` (`ET-M12`) | يمزج بين التقريب النقدي والرد الكامل والمقسّم دون وسم `OOD-01`/`OOD-02` كبوابات مانعة للجزئي | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-01`, `OOD-02`, `OOD-15`) |
| **`C-RRST-06`** | `EDGE_CASE_TEST_MATRIX.md` | `L60, L62` (`ET-A10, A12`) | يختبر `PREPARED` فقط دون **`UNKNOWN_OUTCOME`** / **`NEEDS_RECONCILIATION`** للردود الخارجية | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-RRST-07`** | `FINANCIAL_EDGE_CASES.md` | `L126–L129` | مثال عكس البيع يقتصر على `1110 Cash` و`4110` و`1210` (جميعها `PROPOSED_NOT_APPROVED`) دون `Split Tender` أو `AR` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-14`, `OOD-15`) |
| **`C-RRST-08`** | `FINANCIAL_EDGE_CASES.md` | `L90–L100` | يعرض `Refund` للمورد عبر `2115` الملغى (`UFD-09`) ويحتاج عدم خلطه بـ `Customer Refund` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **`C-RRST-09`** | `CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md` & `CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md` | `APFC L171,198,252`؛ `SFL L74,82,94–306` | استخدام اختصاري لـ `1210` مع وجود تنبيه `PROPOSED_NOT_APPROVED`؛ مسجّل أصلاً ضمن `C-ICFG-15` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-14`, `OOD-15`) |
| **`C-RRST-10`** | `FINANCIAL_SCENARIO_REPLAY.md` | `L74, L78` | يدرج `4120` كحساب معتمد في سيناريوهات مرتجع المبيعات | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-14`, `OOD-15`) |

---

## 14. Schema Freeze Status & Change Control

- **حالة `Schema Freeze`:** تبقى **`BLOCKED`** لحين إغلاق البنود المفتوحة (`OOD-01`–`OOD-16`, `OOD-18`) والموافقة المستقلة على دليل الحسابات (`OOD-14`) وإتمام اختبارات `API 29` (`OOD-11`).
- **الإصدار الحالي:** `v1.0-canonical-draft` (`2026-12-21` — `Phase B1.12.6`).
- **قاعدة التغيير:** أي تعديل على قواعد `Split Tender` أو `Refund Allocation` أو `Cash Rounding` أو آلة الحالات السباعية أو ربط معرّفات الحسابات المفاهيمية بأرقام `GL` يتطلب تسجيلاً موثقاً في [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md) دون تعديل الأرشيفات التاريخية مطلقاً.
