# سجل قرارات ومقترحات `Phase B1` (`B1_DECISION_REGISTER.md`)

- **المرحلة:** `Phase B1.4 — Critical Financial Defect Remediation` (**الإصدار `v1.2`** — النسخ السابقة محفوظة في [`./archive-v1/`](./archive-v1/) و[`./archive-v1.1/`](./archive-v1.1/))
- **المرجع الأعلى الحالي (`Phase B1.11.8.2` / `B1.12.1`–`B1.12.6`):** [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md) | [`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md) | [`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./CANONICAL_POSTING_AND_EVENT_IDENTITY.md) | [`CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md`](./CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md) | [`CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md`](./CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md) | [`CANONICAL_INVENTORY_COST_FOC_GRNI.md`](./CANONICAL_INVENTORY_COST_FOC_GRNI.md) | **[`CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md`](./CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md)** | [`../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)
- **الحالة الكلية:** ملف سجل تاريخي للمقترحات `B1-P01..P19` — أي مقترح هنا يتعارض مع سجل صلاحية المالك أو المراجع الموحّدة الستة (`CoA`، `PID`، `APFC`، `SFL`، `ICFG`، `RRST`) (خصوصاً `event_type` المدمج، `reversal_of_id`، `PREPARED→CONFIRMED`، دمج الوردية مع الفترة، خلط سيناريو بيع `4` ببيع `8`، و`2115`/`1290`/`5120`/`1315`/`1410`/`3900`/`4220`/`5220`/`1250`/`1210`) **متجاوَز** ويخضع لـ `OOD-15`. **`Schema Freeze` لا يزال `BLOCKED`.**
- **مخرجات `Phase B1.4`:** [`AUD_REMEDIATION_REGISTER.md`](./AUD_REMEDIATION_REGISTER.md) | [`COST_REVALUATION_REMEDIATION.md`](./COST_REVALUATION_REMEDIATION.md) | [`DETERMINISTIC_ALLOCATION_SPEC.md`](./DETERMINISTIC_ALLOCATION_SPEC.md) | [`SQLITE_NUMERIC_SAFETY_SPEC.md`](./SQLITE_NUMERIC_SAFETY_SPEC.md) | [`IDEMPOTENCY_REVERSAL_REMEDIATION.md`](./IDEMPOTENCY_REVERSAL_REMEDIATION.md) | [`EXTERNAL_PAYMENT_STATE_MACHINE.md`](./EXTERNAL_PAYMENT_STATE_MACHINE.md) | [`SUPERSEDING_DOCUMENTS_SPEC.md`](./SUPERSEDING_DOCUMENTS_SPEC.md) | [`B1_4_VALIDATION_REPORT.md`](./B1_4_VALIDATION_REPORT.md)
- **مخرجات `Phase B1.2` / `B1.3`:** [`B1_2_REVISION_SUMMARY.md`](./B1_2_REVISION_SUMMARY.md) | [`UNRESOLVED_FINANCIAL_DECISIONS.md`](./UNRESOLVED_FINANCIAL_DECISIONS.md) | [`FINANCIAL_SCENARIO_REPLAY.md`](./FINANCIAL_SCENARIO_REPLAY.md) | [`FINAL_FINANCIAL_ACCEPTANCE_AUDIT.md`](./FINAL_FINANCIAL_ACCEPTANCE_AUDIT.md) | [`OWNER_DECISION_BRIEF.md`](./OWNER_DECISION_BRIEF.md) | [`B1_APPROVAL_MATRIX.md`](./B1_APPROVAL_MATRIX.md)

---

## 1. القسم الأول: القرارات والقيود التاريخية المعروفة (مفصولة عن المقترحات الجديدة)

| المعرّف | ما نعرفه فعلياً (دون اختلاق) | حالة التصميم | حالة التنفيذ | الأثر على `Phase B1` |
|---|---|---|---|---|
| **D25** | موافقة تاريخية مع قيد: **`APPROVED WITH RESTRICTION`** — **لا يُسمح بإرجاع `GRN` غير المفوتر** إلى حين استعادة النص الأصلي وتفاصيل قيده | `HISTORICALLY_ACCEPTED` + `CONDITIONAL` | NOT IMPLEMENTED | محظور صراحةً في [`FINANCIAL_EDGE_CASES.md`](./FINANCIAL_EDGE_CASES.md#1-إرجاع-البضاعة-قبل-الفوترة-unbilled-grn--قيد-d25) |
| **D27** | ملخص معروف: **`Model A` للدفعات المقدمة** (`Advance Payments`) | `HISTORICALLY_ACCEPTED` (لا نص أصلي) | NOT IMPLEMENTED | استُخدم كأساس لمقترح `B1-P16` في [`SUPPLIER_PAYMENT_SPEC.md`](./SUPPLIER_PAYMENT_SPEC.md) |
| **D28** | ملخص معروف: **`SHA-256 canonical payload idempotency`** | `HISTORICALLY_ACCEPTED` (لا نص أصلي) | NOT IMPLEMENTED | مُعتمد كمبدأ عدم تكرار؛ قواعد canonicalization تحتاج مواصفة واعتماد |
| **D23** | ملخص معروف: **`concurrency layers`** | `HISTORICALLY_ACCEPTED` (لا نص أصلي) | NOT IMPLEMENTED | مطلوب لتنفيذ معاملات الترحيل المالي بأمان |
| **T38** | سياسة إعادة محاولة: `4` محاولات بفواصل `0 / 25 / 75 / 150 ms` | `HISTORICALLY_ACCEPTED` (لا نص أصلي) | NOT IMPLEMENTED | مطلوب مع `idempotency` لمنع ازدواج الأثر عند إعادة المحاولة |
| **Migration B** | معتمد تصميمياً فقط | `HISTORICALLY_ACCEPTED` (لا نص أصلي) | NOT IMPLEMENTED | مؤجل لبعد `Schema Freeze` |
| **C-52** | ملخص جزئي (Rev 2.10): 5 كميات منفصلة لمرتجع المورد + عدم استنتاج الكمية من الإشعار الدائن | `PROPOSED` / جزئي | NOT IMPLEMENTED | مدرج في [`FINANCIAL_EDGE_CASES.md`](./FINANCIAL_EDGE_CASES.md) مع إقرار بنقص النص |
| **C-54-R** | ملخص جزئي (Post Rev 2.10): فصل معاملة SQLite عن التنفيذ النقدي/البنكي الخارجي ومنع ازدواج الدفع | `PROPOSED` / جزئي | NOT IMPLEMENTED | مدرج في [`ACCOUNTING_POSTING_SPEC.md`](./ACCOUNTING_POSTING_SPEC.md) و[`SUPPLIER_PAYMENT_SPEC.md`](./SUPPLIER_PAYMENT_SPEC.md) |
| **C-47** | موضوع تاريخي: القطع مقابل التقريب للأدنى — **النص مفقود** | `PENDING` | NOT IMPLEMENTED | **لم يُخترع نصه**؛ استُبدل بمقترح مستقل `B1-P03` |
| **COST_REVALUATION** | موضوع تاريخي: إعادة تقييم التكلفة/المرآة — **النص مفقود** | `PENDING` | NOT IMPLEMENTED | **لم يُخترع نصه**؛ مقترح مستقل `B1-P08` |
| **D-ADD-02** | معرّف فقط — **النص مفقود** | `PENDING` | NOT IMPLEMENTED | **لم يُخترع نصه**؛ مقترح مستقل `B1-P11` |
| **CCF-04** | موضوع معروف فقط: `GRNI`، `PPV`، الكميات المتبقية والمباعة، والضرائب — **ليس مواصفة مكتملة** | `PENDING` | NOT IMPLEMENTED | لم يُعتبر مكتمل المواصفة؛ خياراته مقترحة ضمن `B1-P08` |
| **CCF-01 / CCF-08 / CCF-10** | معرّفات فقط — **لا محتوى متوفر** | `PENDING` | NOT IMPLEMENTED | **لم يُخترع لها محتوى**؛ بوابات مانعة قبل `Schema Freeze` |

---

## 2. القسم الثاني: المقترحات الهندسية الجديدة في `Phase B1` (جميعها `PROPOSED`)

| المعرّف المؤقت | العنوان الموجز (`v1.1`) | الوثيقة | الإصلاحات المرتبطة | الحالة | يحتاج اعتماد المالك؟ |
|---|---|---|---|---|---|
| **B1-P01** | الفصل المعماري إلى 3 طبقات + كياني `CostRevaluationLayer` و`GrnInvoiceLink` | `FINANCIAL_DOMAIN_MODEL.md` | `RT-01`, `RT-02`, `RT-11` | `PROPOSED — Revised v1.1` | نعم |
| **B1-P02** | عملة `IQD` (`money_scale=1000`) + الحدود الأربع (`10^15` / `10^16` / `BigInteger`) + تصحيح سلوك `SQLite SUM`/`TOTAL`/`CAST`/`abs` (`AUD-03`/`04`) | `MONEY_PRECISION_POLICY.md` | `RT-04`, `AUD-03`, `AUD-04` | `PROPOSED — Revised v1.2` | نعم |
| **B1-P03** | بدائل التقريب (`HALF_EVEN` مقابل `HALF_UP` مقابل `TRUNCATE` دون اختيار نهائي) + `Largest Remainder` مفصول الإشارة و`W=0` وكاسر تعادل `line_no ASC` + `Tax-Inclusive/Exclusive` | `MONEY_PRECISION_POLICY.md` | `RT-03`, `RT-04`, `RT-12` | `PROPOSED — Revised v1.1` | نعم (ومطابقة `C-47`) |
| **B1-P04** | تقريب النقد الورقي (`250/500 IQD`) بـ 4 حقول + مبلغ الاسترداد وعكس فرق التقريب + استبعاد البطاقة/البنك/AR/Split | `MONEY_PRECISION_POLICY.md` | `RT-05` | `PROPOSED — Revised v1.1` | نعم (تفعيل أم لا) |
| **B1-P05** | اتفاقية الإشارات: مبالغ غير سالبة + اتجاه صريح (`DEBIT`/`CREDIT`)، منع الأسعار السالبة، وأرصدة مشتقة | `MONEY_PRECISION_POLICY.md` | `RT-04` | `PROPOSED — Revised v1.1` | نعم |
| **B1-P06** | فصل `FEFO` عن `Specific Batch Cost Pool` + `Remaining Pool-Proportional` + `Remainder Sweep` | `COSTING_POLICY.md` | `RT-02` | `PROPOSED — Revised v1.1` | نعم |
| **B1-P07** | مكونات تكلفة الشراء (`Purchase Cost` + `Landed Cost`) والضريبة المستردة مقابل غير المستردة | `COSTING_POLICY.md` | `RT-12` | `PROPOSED — Revised v1.1` | نعم (قرار الضريبة!) |
| **B1-P08** | فصل `1210` / `5115` / `5120` وإبقاء `5110` ثابتاً + سقف إعادة التقييم السالبة + `CostRevaluationLayer` + خيارا مرتجع العميل بعد إعادة التقييم | `COSTING_POLICY.md` | `RT-02` | `PROPOSED — Revised v1.1` | نعم (حرج لـ `CCF-04`) |
| **B1-P09** | بونص `FOC` + تباين إرجاع `FOC` (`5220/4220` مقابل تعديل المجمع) + `FOC GRN` المتأخر | `COSTING_POLICY.md` | `RT-09` | `PROPOSED — Revised v1.1` | نعم |
| **B1-P10** | القيد المزدوج + دليل الحسابات الموحد شاملاً `1115`, `1290`, `2115`, `4220`, `5115`, `5220` (جميعها `PROPOSED`!) | `ACCOUNTING_POSTING_SPEC.md` | `RT-01` | `PROPOSED — Revised v1.1` | نعم (اعتماد الأرقام!) |
| **B1-P11** | محرك ترحيل وحيد + 5 طبقات حماية (`D28` + قيد تفرّد دلالي + منع عكس العكس + فحص اليتامى + `T38/C-54-R`) | `ACCOUNTING_POSTING_SPEC.md` | `RT-07` | `PROPOSED — Revised v1.1` | نعم (ومطابقة `D-ADD-02`) |
| **B1-P12** | العكس المالي المماثل + `UNIQUE(reversal_of_id)` + حظر `REVERSAL_OF_REVERSAL_FORBIDDEN` | `ACCOUNTING_POSTING_SPEC.md` | `RT-07` | `PROPOSED — Revised v1.1` | نعم |
| **B1-P13** | قرار نطاق ذمم العملاء (`1150 AR`): معطّلة أم مفعّلة للبيع الآجل في v1 | `ACCOUNTING_POSTING_SPEC.md` | — | `PROPOSED — Revised v1.1` | نعم (قرار نطاق!) |
| **B1-P14** | `CashSession`: فصل `cash_drops_to_safe_minor` (`1115`) عن المصروفات + الجرد الأعمى + حظر `SESSION_CLOSED` و`PREPARED` | `ACCOUNTING_POSTING_SPEC.md` | `RT-10` | `PROPOSED — Revised v1.1` | نعم |
| **B1-P15** | فصل مستندات الشراء الستة + جدول الربط الكمي **`GrnInvoiceLink`** (`SUM(invoiced) <= received`) | `SUPPLIER_PAYMENT_SPEC.md` | `RT-11` | `PROPOSED — Revised v1.1` | نعم |
| **B1-P16** | `D27 Model A` مع فصل **`1310 Advances`** عن **`2115 Credit Note Balance`** + قفل `D23` + سقف الاسترداد + الدفع قبل `GRN` | `SUPPLIER_PAYMENT_SPEC.md` | `RT-01`, `RT-06` | `PROPOSED — Revised v1.1` | نعم (إعادة اعتماد `D27`) |
| **B1-P17** | `PaymentAllocation` مع عكس تخصيص صريح عند `CN Over-Allocation` وإلغاء التخصيص بسطر عكسي | `SUPPLIER_PAYMENT_SPEC.md` | `RT-06` | `PROPOSED — Revised v1.1` | نعم |
| **B1-P18** | حظر `D25` + `pending_pool_minor` + `Remainder Sweep` لتفريغ `1290` + تسوية رسوم/مكاسب `5220/4220` | `FINANCIAL_EDGE_CASES.md` | `RT-08`, `RT-09` | `PROPOSED — Revised v1.1` | نعم |
| **B1-P19** | مصفوفة الحماية الحدية المحدّثة والمربوطة بثوابت `INV-*` | `FINANCIAL_EDGE_CASES.md` | `RT-01`..`RT-12` | `PROPOSED — Revised v1.1` | نعم |

---

## 3. المسائل الحرجة التي تتطلب قراراً صريحاً من المالك (Owner Sign-Off Queue)

> **القائمة التفصيلية الموحّدة مع الخيارات والأثر والمخاطر:** راجع **[`UNRESOLVED_FINANCIAL_DECISIONS.md`](./UNRESOLVED_FINANCIAL_DECISIONS.md)** (تضم كل البنود أدناه + قرارات `B1.2` الجديدة: مرتجع العميل بعد إعادة التقييم، `FOC` return variance، الجرد الأعمى، واعتماد رموز الحسابات الجديدة).

1. **السياسة الضريبية في العراق (`B1-P07` / `RT-12`):** `Tax-Exclusive` أم `Tax-Inclusive`؟ وضريبة قابلة للاسترداد (`1250`/`2150`) أم مرسملة؟
2. **نطاق ذمم العملاء في v1 (`B1-P13`):** نقدي/بنكي فقط أم يشمل البيع الآجل (`1150`)؟
3. **التقريب النقدي الورقي (`B1-P04` / `RT-05`):** تفعيل `250/500 IQD` (نقد فقط) أم مطابقة دقيقة؟
4. **معالجة `PPV` / `CCF-04` (`B1-P08` / `RT-02`):** توزيع تناسبي (`1210` + `5115`) أم كامل الفرق في `5120 PPV`؟
5. **القطع مقابل التقريب (`B1-P03` مقابل `C-47` / `RT-04`):** `HALF_EVEN` أم `Symmetric HALF_UP` للفواتير/الضريبة (مع `TRUNCATE + Sweep` للـ `COGS`)؟
6. **مرتجع العميل بعد إعادة التقييم (`RT-02`):** الخيار أ (`1210` + عكس `5115`) أم الخيار ب (عكس `5110` فقط)؟
7. **فائض دفع المورد (`B1-P17`) + الدفع قبل `GRN` (`RT-06`):** منع الفائض أم تحويله إلى `1310`؟
8. **معالجة `FOC` وتباين إرجاعه (`B1-P09` / `RT-09`):** دمج `FOC` في المجمع؟ وعند إرجاع `FOC`: `5220/4220` أم تعديل مجمع المتبقي؟
9. **الجرد الأعمى (`B1-P14` / `RT-10`) + اعتماد رموز الحسابات المقترحة (`1115, 1290, 2115, 4220, 5115, 5220` — `RT-01`)**.
10. **تحديد مصير المعرّفات المفقودة:** استعادة أو إعادة بناء `CCF-01`, `CCF-08`, `CCF-10`, `D-ADD-02`, `C-53`, `C-47`, `COST_REVALUATION`, ونص `C-52`/`C-54-R` الكامل، وحسم `D09/D10/D14/D15` وشرط `D06` وقيد `D25`.

---

## 4. المخاطر المحاسبية التي لم تُحسم بعد
- **عالية — غياب نصوص `CCF-01`, `CCF-04`, `CCF-08`, `CCF-10`:** قد تحتوي قيوداً تقاطعـية تغيّر تصميم الحسابات الوسيطة (`2120 GRNI`، `1290 Pending Return`، `PPV`).
- **عالية — تعارضا `D09` و`D15` والمعلّقان `D10`/`D14`:** قد تؤثر مباشرة على نطاق المخطط وقيود القبول.
- **عالية — عدم تحديد `C-47`:** اختلاف `TRUNCATE` عن `HALF_UP` أو `FLOOR` في الفواتير والضريبة يغيّر المبالغ الناتجة بمقدار `1` فلس ويفسد تطابق الاختبارات المرجعية.
- **متوسطة/عالية — عدم اكتمال `C-52` و`C-54-R`:** خطر فقد حالات حدية لتوزيع فروق الضريبة في المرتجعات أو قبول إثبات الدفع البنكي.
- **متوسطة — عدم تحديد قواعد `canonical payload` لـ `D28`:** أي اختلاف في ترتيب الحقول أو ترميز الأرقام أو المنطقة الزمنية يُفشل `SHA-256 idempotency`.
- **متوسطة — التحقق المخبري على API 29 (`B-1`):** لم يُتحقق بعد من سلوك `INTEGER` overflow/`CHECK` و`PRAGMA foreign_keys` و`sqlite_version()` على جهاز Android 10 مع `Room 2.7.0`.

---

## 5. تنبيه مواءمة `Phase B1.12.1`–`B1.12.6` — المراجع الموحّدة
- المقترحات `B1-P08`، `B1-P09`، `B1-P10`، `B1-P16`، و`B1-P18` أعلاه **تحتفظ بنصها التاريخي كما ورد في `v1.1/v1.2`**، لكن أجزاءها المتعلقة بـ `2115` و`1290` و`5120` و`4220` و`5220` **خاضعة الآن** لمرجع **[`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md)** (`2115` ملغى ومحجوز، `1290` ممنوع في `GL`، `5120` محجوز ومعطّل للترحيل، `4220`/`5220` غير محسومتين، `1410` و`3900` مشروطتان).
- المقترحات `B1-P11`، `B1-P12`، `B1-P14`، و`B1-P19` المتعلقة بهوية الترحيل، و`event_type`، و`reversal_of_id`، و`D23`/`D28`/`D-ADD-02`، و`UNKNOWN_OUTCOME` **خاضعة الآن** لمرجع **[`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./CANONICAL_POSTING_AND_EVENT_IDENTITY.md)** (فصل `source_event_type` عن `posting_operation`، عدم فرض `UNIQUE(source_doc_type, source_doc_id)`، وفصل `Idempotency Identity` عن `PostingGroup`).
- ضوابط الفترات المحاسبية، وحالات `OPEN`/`CLOSING`/`CLOSED`/`REOPENED`، والعمليات المتأخرة، والفصل بين أنواع الإغلاق الخمسة، وإعادة الفتح الاستثنائية، وحدود `D23`/`T38` (مع تنبيه أن ملخص `T38` في السطر `19` أعلاه ثانوي غير موثّق بنصه الأصلي) **خاضعة الآن** لمرجع **[`CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md`](./CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md)**.
- المقترحات `B1-P15`–`B1-P18` الخاصة بدورة المورد، و`D27 Model A` (`1310`)، والمطالبات المثبتة (`1315`)، و`Supplier Credit Note`، و`Supplier Set-off`، و`D25`/`UFD-12` (علماً بأن `SUPPLIER_PAYMENT_SPEC.md` النشطة متطابقة بايت-ببايت مع `archive-v1.1`) **خاضعة الآن** لمرجع **[`CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md`](./CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md)**.
- المقترحات `B1-P06`–`B1-P09` الخاصة بتكلفة المخزون، و`GRN Cost Provenance`، و`PENDING_VALUATION`، و`FOC`، و`Landed Costs`، و`Goods in Transit`، و`GRNI` (`UFD-05`)، و`Cost Revaluation Layers` والسيناريو الحصري لـ `UFD-06` **خاضعة الآن** لمرجع **[`CANONICAL_INVENTORY_COST_FOC_GRNI.md`](./CANONICAL_INVENTORY_COST_FOC_GRNI.md)** *(مصالحة `Phase B1.12.5.1`: أصل المخزون يُشار إليه بـ `INVENTORY_ASSET_ACCOUNT` ولا يُعدّ `1210` حساباً معتمداً — يبقى `PROPOSED_NOT_APPROVED` ضمن `OOD-14`)*.
- المقترحات `B1-P04` و`B1-P13` المتعلقة بمرتجعات المبيعات، و`Refund`، و`Split Tender`، و`Cash Rounding` (معطّل افتراضياً؛ `OOD-01`/`OOD-02` مفتوحتان)، وآلة الحالات السباعية للاسترداد الإلكتروني (`UFD-11`) **خاضعة الآن** لمرجع **[`CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md`](./CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md)**.


