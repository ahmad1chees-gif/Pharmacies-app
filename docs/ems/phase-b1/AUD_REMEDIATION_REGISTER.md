# سجل معالجة ثغرات التدقيق (`AUD_REMEDIATION_REGISTER.md`)

- **المرحلة:** `Phase B1.4 — Critical Financial Defect Remediation`
- **الأرشيفات المحفوظة دون تعديل:**
  - `v1.0`: [`./archive-v1/`](./archive-v1/) (7 ملفات أصلية).
  - `v1.1`: [`./archive-v1.1/`](./archive-v1.1/) (7 ملفات قبل تعديلات `B1.4`).
- **حالة التصميم:** جميع المعالجات مقترحات هندسية **`PROPOSED`**. **لم يُعتمد أي `B1-P*` أو `UFD-*` نيابةً عن المالك، ولم يبدأ `Schema Freeze`.**
- **قاعدة إغلاق `Phase B1.4`:** لا تُوسَم أي ثغرة بأنها `CLOSED` بالكامل إلا إذا تحقق دليلها بالكامل في البيئة المستهدفة؛ وما يعتمد على **`Android 10 / API 29`** أو **توقيع المالك** أو **نص تاريخي مفقود** يوسَم **`PARTIALLY_CLOSED`** أو **`UNVERIFIED`** بصدق تام.

---

## 1. ملخص حالات الإغلاق (`AUD-01`–`AUD-07`)

| المعرّف | الوصف المختصر | الخطورة | الحالة | السبب الدقيق لعدم الإغلاق النهائي (إن لم تكن `CLOSED`) | المواصفة المفصّلة |
|---|---|---|---|---|---|
| **`AUD-01`** | `CostRevaluationLayer` residual + `Remainder Sweep` + `sale_line_id` | `HIGH` | **`PARTIALLY_CLOSED`** | الحل الرياضي والتصميمي مُثبت (`PYTHON-SIM` `6/6`)، لكن الاختيار بين الخيار A وB ينتظر توقيع المالك (`UFD-06`) ونص `CCF-04`/`COST_REVALUATION`. | [`COST_REVALUATION_REMEDIATION.md`](./COST_REVALUATION_REMEDIATION.md) |
| **`AUD-02`** | `Deterministic Allocation` (`line_uid`, `COLLATE BINARY`, Total Ordering) | `HIGH` | **`PARTIALLY_CLOSED`** | مُثبت عبر `120` تبديلاً و`7` حالات رفض (`PYTHON-SIM` `10/10`)، لكنه ينتظر اعتماد `UFD-01` (`C-47`) وتنفيذ قيود Schema لاحقاً. | [`DETERMINISTIC_ALLOCATION_SPEC.md`](./DETERMINISTIC_ALLOCATION_SPEC.md) |
| **`AUD-03`** | تصحيح توثيق سلوك `SQLite SUM(INTEGER)` / `TOTAL()` / `CAST` / `abs()` | `HIGH` | **`PARTIALLY_CLOSED`** | تم تصحيح `MONEY_PRECISION_POLICY.md` و`RED_TEAM_REVIEW.md` و`FINANCIAL_EDGE_CASES.md` وفق دليل **`SQLITE-HOST 3.40.1`** (`8/8`)، لكن سلوك **`Android API 29`** ما زال **`UNVERIFIED`**. | [`SQLITE_NUMERIC_SAFETY_SPEC.md`](./SQLITE_NUMERIC_SAFETY_SPEC.md) |
| **`AUD-04`** | حدود `MAX_SAFE_MINOR = 10^15` والوسائط الحسابية (`10^15 × 10^6`) | `HIGH` | **`PARTIALLY_CLOSED`** | التبرير الرياضي والحدود الأربع موثّقة ومُختبرة (`PYTHON-SIM` `6/6` + `SQLITE-HOST` `1/1`)؛ يبقى التحقق على Kotlin/Room وAPI 29 (`B-1`) **`UNVERIFIED`**. | [`SQLITE_NUMERIC_SAFETY_SPEC.md`](./SQLITE_NUMERIC_SAFETY_SPEC.md) |
| **`AUD-05`** | `Idempotency` + `NOT NULL` + `posting_seq` + Triggers عكس العكس | `HIGH` | **`PARTIALLY_CLOSED`** | مُثبت فعلياً على `SQLITE-HOST 3.40.1` (`7/7` قيود وTriggers)، لكنه ينتظر استعادة/اعتماد تفاصيل `D28` و`D-ADD-02` والتحقق من Triggers على API 29. | [`IDEMPOTENCY_REVERSAL_REMEDIATION.md`](./IDEMPOTENCY_REVERSAL_REMEDIATION.md) |
| **`AUD-06`** | دورة حياة الدفع الخارجي (`UNKNOWN_OUTCOME` / `NEEDS_RECONCILIATION` / Outbox) | `HIGH` | **`PARTIALLY_CLOSED`** | نموذج الحالات السبع والانتقالات الممنوعة مُثبت (`PYTHON-SIM` `8/8`)؛ لا يمكن ضمان `Exactly-Once` مع مزود خارجي لا يدعم `idempotency_key` (`Offline-First`)، وينتظر `UFD-11` ونص `C-54-R`. | [`EXTERNAL_PAYMENT_STATE_MACHINE.md`](./EXTERNAL_PAYMENT_STATE_MACHINE.md) |
| **`AUD-07`** | إعادة إصدار المستندات المعكوسة (`supersedes_doc_id` + `root_doc_id`) | `MEDIUM` | **`PARTIALLY_CLOSED`** | مُثبت فعلياً على `SQLITE-HOST 3.40.1` (`4/4` حالات رفض + سلسلة `D1→D2→D3` سليمة)، وينتظر التنفيذ على API 29 واعتماد المالك ضمن `B1-P12`. | [`SUPERSEDING_DOCUMENTS_SPEC.md`](./SUPERSEDING_DOCUMENTS_SPEC.md) |

---

## 2. سجل التعديلات على المواصفات الأصلية (`v1.1` → `v1.2`)
*(جميع النسخ قبل التعديل محفوظة كما هي في [`./archive-v1.1/`](./archive-v1.1/))*

| الملف المعدّل | القسم / السطر | التغيير المنفّذ في `v1.2` | السبب (`AUD-*`) |
|---|---|---|---|
| `MONEY_PRECISION_POLICY.md` | الرأس + §2 + §5 | تصحيح وصف `SQLite SUM(INTEGER)` وإضافة جدول الحدود الأربع وإحالة لـ `SQLITE_NUMERIC_SAFETY_SPEC.md`؛ تحديث §5 لإلزام `line_uid COLLATE BINARY` ورفض التكرار/`NULL`. | `AUD-02`, `AUD-03`, `AUD-04` |
| `RED_TEAM_REVIEW.md` | `RT-04` (بند 3) | تصحيح عبارة `SUM(amount_minor)` غير الدقيقة مع الإبقاء على رقم الاكتشاف وإشارة صريحة لتصحيح `B1.4` (`SQLITE-HOST 3.40.1`). | `AUD-03` |
| `COSTING_POLICY.md` | الرأس + §4 (مثال 4) | إضافة مرجع `remaining_reval_cogs_qty`/`remaining_reval_cogs_pool_minor` + `Remainder Sweep` + `sale_line_id` وإحالة لـ `COST_REVALUATION_REMEDIATION.md`. | `AUD-01` |
| `ACCOUNTING_POSTING_SPEC.md` | الرأس + §1 + §4 + §8 | فرض `NOT NULL` + `posting_seq` من المحرك + DB Trigger لمنع عكس العكس + `Root Reversal` (`AUD-05`)، `supersedes_doc_id` (`AUD-07`)، ودورة `EXTERNAL_PAYMENT_STATE_MACHINE` (`AUD-06`). | `AUD-05`, `AUD-06`, `AUD-07` |
| `FINANCIAL_EDGE_CASES.md` | الرأس + §5 (المصفوفة) | تصحيح وصف `SQLite SUM()` غير الدقيقة، وإضافة إشارة لحالة `UNKNOWN_OUTCOME` و`supersedes_doc_id` و`line_uid`. | `AUD-02`, `AUD-03`, `AUD-06`, `AUD-07` |
| `FINANCIAL_DOMAIN_MODEL.md` | الرأس + §4 | تحديث الإصدار إلى `v1.2` وإضافة حقول/مسؤوليات `remaining_reval_cogs_*`, `line_uid`, `supersedes_doc_id`/`root_doc_id`, و`UNKNOWN_OUTCOME`. | `AUD-01`–`AUD-07` |
| `FINANCIAL_INVARIANTS.md` | `INV-M04`, `INV-M05`, `INV-A05`, `INV-A06`, `INV-P07` | مواءمة نص الثوابت مع `AUD-02`/`AUD-03`/`AUD-05`/`AUD-06`. | `AUD-02`, `AUD-03`, `AUD-05`, `AUD-06` |
| `B1_DECISION_REGISTER.md` | الرأس + جدول `B1-P01..P19` | تحديث الإصدار إلى `v1.2` وربط `archive-v1.1/` والوثائق الثماني الجديدة مع إبقاء **جميع `B1-P01`–`B1-P19` بحالة `PROPOSED`**. | توحيد المرجعية |

---

## 3. لماذا تبقى `Phase B1.4` بحالة `PARTIALLY_CLOSED` (لا `CLOSED` بالكامل)؟
1. لم يتم التحقق بعد على **`Android 10 / API 29`** (`B-1`) — جميع اختبارات SQLite نفّذت على `host SQLite 3.40.1` فقط.
2. لا توجد أي موافقة مالك بعد على `UFD-01`–`UFD-12` أو `B1-P01`–`B1-P19`.
3. المعرّفات التاريخية المفقودة لم تُستعد ولم يُخترع لها نص (`D09/D10/D14/D15`, `D06`, `D25`, `D23/D27/D28`, `C-47`, `COST_REVALUATION`, `CCF-01/04/08/10`, `D-ADD-02`, `C-52/C-53/C-54-R`).
4. انظر التفاصيل الكاملة للنتائج والاختبارات في [`B1_4_VALIDATION_REPORT.md`](./B1_4_VALIDATION_REPORT.md).
