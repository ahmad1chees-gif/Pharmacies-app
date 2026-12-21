# سجل القرارات المالية غير المحسومة وبوابات المالك (`UNRESOLVED_FINANCIAL_DECISIONS.md`)

- **المرحلة:** `Phase B1.2 — Financial Specification Revision` *(مُرفَق الآن بتنبيه مواءمة `Phase B1.11.8.2` / `B1.12.1`–`B1.12.6`)*
- **المرجع الرسمي الأعلى الحالي:** [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md) | [`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md) | [`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./CANONICAL_POSTING_AND_EVENT_IDENTITY.md) | [`CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md`](./CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md) | [`CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md`](./CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md) | [`CANONICAL_INVENTORY_COST_FOC_GRNI.md`](./CANONICAL_INVENTORY_COST_FOC_GRNI.md) | **[`CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md`](./CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md)** | [`../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)
- **الغرض التاريخي:** تجميع **جميع القرارات التجارية والمحاسبية المعلّقة** و**المعرّفات التاريخية غير المستعادة** كما عُرضت في `Phase B1.2` قبل صدور سجل صلاحية قرارات المالك.
- **قاعدة الأمانة:** لم يُحسم أي قرار بالنيابة عن المالك، ولم يُخترع نص لأي معرّف تاريخي مفقود. تُقرأ حالات `UFD-01..12` المعتمدة بتفويض المالك من `OWNER_DECISION_AUTHORITY_REGISTER.md`، وحالات الحسابات من `CANONICAL_CHART_OF_ACCOUNTS.md`، وقواعد هوية الأحداث والترحيل والعكس من `CANONICAL_POSTING_AND_EVENT_IDENTITY.md`، وقواعد الفترات المحاسبية والإغلاق المالي من `CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md`، والدورة المالية للمورد من `CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md`، وقواعد تكلفة المخزون و`FOC` و`Landed Costs` و`GRNI` من `CANONICAL_INVENTORY_COST_FOC_GRNI.md`، وقواعد مرتجعات المبيعات والاسترداد وتوزيع `Split Tender` والتقريب النقدي من `CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md`.

---

## 1. قرارات العمل والسياسة المحاسبية المفتوحة لاعتماد المالك (`UFD-01`–`UFD-12`)

| المعرّف | القرار المطلوب | الخيارات المطروحة | الأثر المالي / الهندسي | المرجع |
|---|---|---|---|---|
| **`UFD-01`** | **سياسة التقريب النهائية** (`C-47` مفقود) | **(أ)** `HALF_EVEN` للفواتير/الضريبة + `TRUNCATE`+`Sweep` للـ `COGS`؛ **(ب)** `Symmetric HALF_UP` + `TRUNCATE`+`Sweep`؛ **(ج)** انتظار/إعادة بناء `C-47`. | `HALF_UP` ينحاز `+500` فلس لكل `1,000` نصف مقابل `0.0` في `HALF_EVEN`. **`FLOOR` موصى بحظره** في العكس. | `MONEY_PRECISION_POLICY.md` §3 (`RT-04`) |
| **`UFD-02`** | **نمط الضريبة في العراق** | **(أ)** ضريبة غير مستردة مرسملة في تكلفة المخزون؛ **(ب)** ضريبة قيمة مضافة مستردة (`1250`/`2150`). و**`Tax-Exclusive`** أم **`Tax-Inclusive`**؟ | يغيّر هيكل `PurchaseInvoice` وتكلفة `BatchCostPool` وقواعد المرتجع والإشعار الدائن. | `MONEY_PRECISION_POLICY.md` §3، `COSTING_POLICY.md` §2 (`RT-12`) |
| **`UFD-03`** | **نطاق ذمم العملاء (`1150 AR`) في v1** | **(أ)** بيع نقدي/بنكي فقط (تعطيل `1150`)؛ **(ب)** تفعيل البيع الآجل والدفعات المقدمة للعملاء (`1150`/`2160`). | يحدد الحاجة لكيانات `CustomerAccount` وحد الائتمان و`CustomerPaymentAllocation` في v1. | `ACCOUNTING_POSTING_SPEC.md` §6 (`B1-P13`) |
| **`UFD-04`** | **تقريب النقد الورقي (`250/500 IQD`)** | **(أ)** معطَّل (مطابقة دقيقة بالـ `IQD`/فلس)؛ **(ب)** مفعَّل **للجزء النقدي الورقي فقط** بحسابي `4490/5490` مع عكس كامل عند الاسترداد. | لا يطبق أبداً على البطاقة/البنك/AR؛ يؤثر على شاشة POS وإغلاق `CashSession`. | `MONEY_PRECISION_POLICY.md` §7 (`RT-05`) |
| **`UFD-05`** | **توزيع فرق الفاتورة المتأخرة (`CCF-04` / `PPV`)** | **(أ)** نسبي بين `1210` (المتبقي) و`5115` (المباع) مع إبقاء `5110` ثابتاً؛ **(ب)** كامل الفرق في `5120 PPV`. | يغيّر تقييم المخزون المالي وصافي ربح الـ `COGS` عند وصول الفاتورة بعد البيع. | `COSTING_POLICY.md` §4 (`RT-02`) |
| **`UFD-06`** | **مرتجع العميل بعد `CostRevaluation`** | **(أ)** إعادة `cogs_minor` (`5110`) + حصة التعديل الرجعي (`5115`) للمخزون (`44M` لـ 8 علب)؛ **(ب)** عكس `5110` فقط وترك `1M` في `5115` (`43M`). | الخيار (أ) يمنع تشوّه متوسط تكلفة المخزون لكنه يتطلب تتبّع `CostRevaluationLayer`. | `COSTING_POLICY.md` مثال 4 (`RT-02`) |
| **`UFD-07`** | **تباين إرجاع بضاعة البونص (`FOC`)** | **(أ)** تسجيل الفرق في `5220 Return Loss` / `4220 Return Gain` (الموصى به للوضوح)؛ **(ب)** تعديل مجمع الكميات المتبقية عبر `COST_REVALUATION`. | يؤثر على قيمة المخزون المتبقي وقائمة الدخل عند إرجاع `FOC` بإشعار `0` أو بسعر مدفوع. | `COSTING_POLICY.md` §6 (`RT-09`) |
| **`UFD-08`** | **فائض دفع المورد (`Overpayment`)** | **(أ)** رفض الفائض عند الإدخال؛ **(ب)** ترحيل الفائض صراحةً إلى `1310 Supplier Advances` (`D27 Model A`). | يؤثر على تجربة إدخال المدفوعات ومنع الأرصدة غير المقصودة. | `SUPPLIER_PAYMENT_SPEC.md` §3 (`B1-P17`) |
| **`UFD-09`** | **اعتماد رموز دليل الحسابات الجديدة المقترحة** | قبول أو تعديل الرموز المقترحة: **`1115`** (`Main Safe`), **`1290`** (`Pending Supplier Return`), **`2115`** (`Supplier CN Balance`), **`4220`** (`Return Gain`), **`5115`** (`Retroactive COGS Adj`), **`5220`** (`Return Fee/Loss`). | **لا يُثبَّت أي رمز في `COA` أو قاعدة البيانات قبل اعتماد المالك.** | `ACCOUNTING_POSTING_SPEC.md` §2 (`RT-01`) |
| **`UFD-10`** | **الجرد الأعمى للصندوق (`Blind Count`)** | **(أ)** إلزامي (إخفاء `expected_cash_minor` حتى إدخال `counted`)؛ **(ب)** اختياري/للمدير فقط. | يرفع الرقابة الداخلية ويمنع تكييف الجرد على المتوقع. | `ACCOUNTING_POSTING_SPEC.md` §7 (`RT-10`) |
| **`UFD-11`** | **مصير العمليات النقدية `PREPARED` عند إغلاق الوردية** | **(أ)** حظر الإغلاق حتى `CONFIRMED`/`CANCELLED`؛ **(ب)** السماح بالتصعيد للوردية التالية بموافقة مدير صريحة وتدقيق. | يمنع عجز/زيادة الصندوق الزائفة بسبب دفعات غير محسومة (`C-54-R`). | `ACCOUNTING_POSTING_SPEC.md` §7 (`RT-10`) |
| **`UFD-12`** | **بديل `D25` المؤقت لـ `GRN` غير مفوتر تالف** | **(أ)** انتظار الفاتورة ثم إرجاع `C-52`؛ **(ب)** حجز الكمية في **`QUARANTINE`** (ممنوعة من البيع بلا قيد مالي) لحين الفوترة أو قرار المالك. | يحفظ الامتثال لقيد `D25` دون بيع دواء تالف أو إفساد `GRNI`. | `FINANCIAL_EDGE_CASES.md` §1 (`D25`) |

---

## 2. المعرّفات والقيود التاريخية غير المستعادة (تحتاج نصاً أصلياً أو إعادة اعتماد رسمية)

| المعرّف | الحالة التاريخية الموثقة | ما هو مفقود / غير متحقق | هل يمنع `Schema Freeze`؟ |
|---|---|---|---|
| **`D09`, `D10`, `D14`, `D15`** | `PENDING` (تعارضات تاريخية غير محسومة) | النصوص الأصلية وحسم التعارضين في `D09` و`D15` | **نعم** |
| **`D06`** | `APPROVED WITH EVIDENCE GATE` (`HISTORICALLY_ACCEPTED` + `CONDITIONAL`) | بوابة الأدلة المطلوبة لم تُغلق بعد | **نعم** |
| **`D25`** | `APPROVED WITH RESTRICTION` (`HISTORICALLY_ACCEPTED` + `CONDITIONAL`) | النص الأصلي وتفاصيل قيد منع إرجاع `GRN` غير المفوتر | **نعم** |
| **`D23`, `D27`, `D28`** | `HISTORICALLY_ACCEPTED` بملخص موضوعي فقط | النصوص الحرفية الكاملة (طبقات التزامن، حالات `Model A`، قواعد `canonical SHA-256`) | **نعم (للتفاصيل التنفيذية)** |
| **`C-47`** | `PENDING` | النص الأصلي لقاعدة القطع مقابل التقريب للأدنى | **نعم** |
| **`COST_REVALUATION`** | `PENDING` | النص الأصلي لمواصفة إعادة التقييم/المرآة | **نعم** |
| **`CCF-01`, `CCF-04`, `CCF-08`, `CCF-10`** | `PENDING` | نصوص كاملة غير موجودة (`CCF-04` معروف موضوعه فقط؛ الثلاثة الباقية بلا محتوى!) | **نعم — بوابة حرجة** |
| **`D-ADD-02`** | `PENDING` | النص الأصلي مفقود | **نعم** |
| **`C-52`, `C-53`, `C-54-R`** | جزئي / `PENDING` | `C-53` بلا نص متاح؛ `C-52` و`C-54-R` بملخصات جزئية فقط | **نعم** |
| **`B-1` (تحقق SQLite على API 29)** | غير منفَّذ | التحقق الفعلي من `sqlite_version()` وسلوك `INTEGER overflow` و`CHECK` و`PRAGMA foreign_keys` على جهاز `Android 10` (`Room 2.7.0`) | **نعم (قبل الإطلاق المالي)** |
| **43 اختباراً تاريخياً مقترحاً** | `PROPOSED / UNEXECUTED` | لم تُنفَّذ؛ وتُضاف إليها 48 حالة `ET-*` من `EDGE_CASE_TEST_MATRIX.md` | **لاحقاً بعد `Schema Freeze`** |

---

## 3. توصية التسلسل قبل الانتقال لأي مرحلة تنفيذية
1. مراجعة واعتماد **`UFD-01`–`UFD-12`** من المالك (خاصة `UFD-01`, `UFD-02`, `UFD-05`, `UFD-06`, `UFD-09`).
2. البتّ في مصير **`CCF-01/04/08/10`** و**`D09/D10/D14/D15`** و**`D06/D25`** (إما إحضار النصوص الأصلية إن وُجدت خارج المستودع أو إقرار إعادة البناء الرسمي).
3. الانتقال بعدها فقط إلى تصميم **Schema Draft** (قبل `Schema Freeze`) ثم اختبارات `B-1` على API 29.

---

## 4. تنبيه تحديث المرجعية (`Phase B1.12.1`–`B1.12.6`)
- صف `UFD-09` في الجدول أعلاه يعكس نص `Phase B1.2` التاريخي فقط (**متجاوَز** الآن بقرار المالك الموحَّد في **[`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md)**).
- صف `UFD-11` في الجدول أعلاه يخص `PREPARED` عند إغلاق الوردية فقط تاريخياً؛ أما التفصيل المعتمد بتفويض المالك للفصل بين إغلاق الوردية والتطبيق ودورة الدفع الخارجية وقواعد هوية الترحيل والعكس و`Idempotency` فيُقرأ من `OWNER_DECISION_AUTHORITY_REGISTER.md` و**[`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./CANONICAL_POSTING_AND_EVENT_IDENTITY.md)**.
- حالات الفترة المحاسبية (`OPEN`/`CLOSING`/`CLOSED`/`REOPENED`) والعمليات المتأخرة وإعادة الفتح الاستثنائية والفصل بين أنواع الإغلاق الخمسة وشروط `Fiscal Year` المفتوحة تُقرأ من **[`CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md`](./CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md)**.
- قواعد دورة المورد الموحّدة (`1310`/`1315`/`2110`/`2120`، تصنيف `Credit Note`، `Supplier Set-off` الصريح، و`D25`/`UFD-12`) تُقرأ من **[`CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md`](./CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md)**.
- قواعد تكلفة المخزون، و`GRN Cost Provenance` (`PENDING_VALUATION`)، و`FOC`، و`Landed Costs`، و`Goods in Transit`، و`GRNI` (`UFD-05`)، والسيناريو الحصري لـ `UFD-06` تُقرأ من **[`CANONICAL_INVENTORY_COST_FOC_GRNI.md`](./CANONICAL_INVENTORY_COST_FOC_GRNI.md)** *(مصالحة `Phase B1.12.5.1`: يستخدم `INVENTORY_ASSET_ACCOUNT` مؤقتاً، ويبقى رقم `1210` بحالة `PROPOSED_NOT_APPROVED` دون اعتماد تلقائي ضمن `OOD-14`)*.
- قواعد مرتجعات المبيعات، و`Refund`، وتوزيع `Split Tender` (`B18-DEC-10`)، والتقريب النقدي (`UFD-04` مع بقاء `OOD-01`/`OOD-02` مفتوحتين)، والاسترداد الإلكتروني السباعي (`UFD-11`) تُقرأ من **[`CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md`](./CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md)**.
- لمتابعة البنود التي لا تزال مفتوحة ومشروطة فعلياً (`OOD-01..18`)، راجع **[`../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)**.


