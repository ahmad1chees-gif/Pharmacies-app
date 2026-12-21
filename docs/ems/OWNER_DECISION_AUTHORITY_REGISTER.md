# سجل صلاحية واعتماد قرارات المالك الموحّد (`OWNER_DECISION_AUTHORITY_REGISTER.md`)

- **المشروع:** Pharmaceutical Ecosystem
- **النطاق:** `DOCUMENTATION-ONLY` — المرجع الرسمي للقرارات المختارة بتفويض المالك في محادثات المشروع.
- **تاريخ التسجيل في هذا السجل:** `2026-12-20`
  - *تنبيه تاريخي مهم:* تاريخ `2026-12-20` هو **تاريخ توثيق وتسجيل** القرارات في المستودع فقط. الاختيار الفعلي لكل قرار حدث في **محادثة سابقة للمشروع** بتفويض المالك، ولا يتوفر تاريخ اختيار أصلي موثوق محفوظ على القرص.
- **المرجع الأم:** [`EMS_OVERVIEW.md`](./EMS_OVERVIEW.md)
- **دليل الحسابات الموحّد:** [`phase-b1/CANONICAL_CHART_OF_ACCOUNTS.md`](./phase-b1/CANONICAL_CHART_OF_ACCOUNTS.md)
- **مرجع هوية الأحداث والترحيل والعكس:** [`phase-b1/CANONICAL_POSTING_AND_EVENT_IDENTITY.md`](./phase-b1/CANONICAL_POSTING_AND_EVENT_IDENTITY.md)
- **مرجع الفترات المحاسبية والإغلاق المالي:** [`phase-b1/CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md`](./phase-b1/CANONICAL_ACCOUNTING_PERIOD_AND_FINANCIAL_CLOSE.md)
- **مرجع الدورة المالية الكاملة للمورد:** [`phase-b1/CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md`](./phase-b1/CANONICAL_SUPPLIER_FINANCIAL_LIFECYCLE.md)
- **مرجع تكلفة المخزون و`FOC` و`GRNI`:** [`phase-b1/CANONICAL_INVENTORY_COST_FOC_GRNI.md`](./phase-b1/CANONICAL_INVENTORY_COST_FOC_GRNI.md) *(`v1.1` / `Phase B1.12.5.1`: يستخدم `INVENTORY_ASSET_ACCOUNT`؛ الرمز `1210` يبقى `PROPOSED_NOT_APPROVED` ضمن `OOD-14`)*
- **مرجع مرتجعات المبيعات والاسترداد وتوزيع `Split Tender`:** [`phase-b1/CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md`](./phase-b1/CANONICAL_REFUNDS_RETURNS_AND_SPLIT_TENDER.md) *(`v1.0` / `Phase B1.12.6`: يبقي `OOD-01`/`OOD-02`/`OOD-14` مفتوحة ويستخدم `INVENTORY_ASSET_ACCOUNT`)*
- **سجل المسائل المفتوحة والشروط المعلّقة:** [`OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](./OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)
- **سجل القرارات التاريخية والهندسية:** [`DECISION_REGISTER.md`](./DECISION_REGISTER.md)
- **سجل القضايا والتعارضات:** [`OPEN_ISSUES_REGISTER.md`](./OPEN_ISSUES_REGISTER.md)
- **خارطة إعادة البناء:** [`RECONSTRUCTION_ROADMAP.md`](./RECONSTRUCTION_ROADMAP.md)
- **حالة `Schema Freeze`:** **`BLOCKED`** (هذا السجل لا يصرّح بـ DDL أو Room Entities أو Migrations أو `Schema Freeze`).

---

## 1. قواعد الحالات المستقلة الخمس (مُلزِمة — يُمنع دمجها)

يُتتبَّع كل قرار بخمس حالات مستقلة تماماً:

| محور الحالة | المعنى | القيم المستخدمة في هذا السجل |
|---|---|---|
| **`HISTORICAL_STATUS`** | وضع النص التاريخي الأصلي على القرص (لا يُخترع ولا يُعدَّل) | `NOT_RECOVERED` / `RECOVERED_PARTIAL` / `CONFLICTED` / `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` |
| **`OWNER_AUTHORITY_STATUS`** | وضع الاختيار بتفويض المالك في محادثات المشروع | `SELECTED_BY_DELEGATED_AUTHORITY` |
| **`DOCUMENTATION_STATUS`** | وضع التوثيق والمواءمة داخل المستودع | `FORMALIZED_PENDING_SPEC_SYNC` / `FORMALIZED_WITH_OPEN_CONDITIONS` |
| **`IMPLEMENTATION_STATUS`** | وضع التنفيذ الفعلي داخل الكود أو SQLite/Room | `NOT_STARTED` |
| **`TEST_STATUS`** | وضع التنفيذ الفعلي للاختبارات (بما فيها API 29) | `NOT_EXECUTED` |

> **مبدأ أمانة هندسية:** اختيار القرار بتفويض المالك (`SELECTED_BY_DELEGATED_AUTHORITY`) **لا يعني** أن النص التاريخي الأصلي قد استُعيد، و**لا يعني** أن المواصفات التفصيلية في `docs/ems/phase-b1/` قد حُدّثت تلقائياً، و**لا يعني** أن القرار نُفّذ في الكود أو اختُبر فعلياً.

---

## 2. فهرس إجمالي القرارات المسجَّلة (`23` قراراً)

- **المجموعة أ — قرارات `UFD-01` إلى `UFD-12` (`12` قراراً):** محتفظة بمعرّفاتها وعناوينها الأصلية دون تغيير دلالة أي معرّف.
- **المجموعة ب — القرار المستقل `RD-INV-01` (`1` قرار):** منفصل كلياً عن `UFD-10` (`Blind Count`).
- **المجموعة ج — قرارات المراحل `B1.8 / B1.9 / B1.11` (`10` قرارات: `B18-DEC-01` إلى `B18-DEC-10`).**
- **الإجمالي:** `12 + 1 + 10 = 23` قراراً فريداً (بلا تكرار).

| Decision ID | العنوان المختصر | `HISTORICAL_STATUS` | `OWNER_AUTHORITY_STATUS` | `DOCUMENTATION_STATUS` | `IMPLEMENTATION_STATUS` | `TEST_STATUS` |
|---|---|---|---|---|---|---|
| `UFD-01` | Arithmetic Rounding Policy | `NOT_RECOVERED` (`C-47`) | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_PENDING_SPEC_SYNC` | `NOT_STARTED` | `NOT_EXECUTED` |
| `UFD-02` | Iraqi Tax Policy | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `UFD-03` | Controlled Accounts Receivable | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_PENDING_SPEC_SYNC` | `NOT_STARTED` | `NOT_EXECUTED` |
| `UFD-04` | Cash Rounding | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `UFD-05` | GRNI / Late Invoice Cost Variance | `CONFLICTED` (`CCF-04`) | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `UFD-06` | Customer Return After Cost Revaluation | `NOT_RECOVERED` (`COST_REVALUATION`) | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `UFD-07` | FOC Eligibility | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_PENDING_SPEC_SYNC` | `NOT_STARTED` | `NOT_EXECUTED` |
| `UFD-08` | Supplier Overpayment | `RECOVERED_PARTIAL` (`D27 Model A`) | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_PENDING_SPEC_SYNC` | `NOT_STARTED` | `NOT_EXECUTED` |
| `UFD-09` | Chart of Accounts Reconciliation | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `UFD-10` | Blind Count | `NOT_RECOVERED` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_PENDING_SPEC_SYNC` | `NOT_STARTED` | `NOT_EXECUTED` |
| `UFD-11` | PREPARED / UNKNOWN_OUTCOME | `RECOVERED_PARTIAL` (`C-54-R`) | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `UFD-12` | Unbilled GRN Return Restriction | `CONFLICTED` (`D25`) | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_PENDING_SPEC_SYNC` | `NOT_STARTED` | `NOT_EXECUTED` |
| `RD-INV-01` | Negative Inventory & Backdated Receiving | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `B18-DEC-01` | GRN Cost Provenance | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_PENDING_SPEC_SYNC` | `NOT_STARTED` | `NOT_EXECUTED` |
| `B18-DEC-02` | Landed Costs | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `B18-DEC-03` | Supplier Credit Notes | `RECOVERED_PARTIAL` (`C-52`) | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `B18-DEC-04` | Split Tender & Cash Rounding | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `B18-DEC-05` | External Payment Reconciliation | `RECOVERED_PARTIAL` (`C-54-R`) | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `B18-DEC-06` | FOC Cost Eligibility | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_PENDING_SPEC_SYNC` | `NOT_STARTED` | `NOT_EXECUTED` |
| `B18-DEC-07` | Unified Inventory Quantity Model | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_PENDING_SPEC_SYNC` | `NOT_STARTED` | `NOT_EXECUTED` |
| `B18-DEC-08` | Cost Conservation | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_PENDING_SPEC_SYNC` | `NOT_STARTED` | `NOT_EXECUTED` |
| `B18-DEC-09` | Supplier Advances & Claims | `RECOVERED_PARTIAL` (`D27 Model A`) | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |
| `B18-DEC-10` | Refund Allocation | `NEW_DECISION_NO_HISTORICAL_EQUIVALENT` | `SELECTED_BY_DELEGATED_AUTHORITY` | `FORMALIZED_WITH_OPEN_CONDITIONS` | `NOT_STARTED` | `NOT_EXECUTED` |

---

## 3. التفاصيل الرسمية للمجموعة أ (`UFD-01` إلى `UFD-12`)

### `UFD-01` — Arithmetic Rounding Policy
- **Decision ID:** `UFD-01`
- **العنوان:** Arithmetic Rounding Policy (سياسة التقريب الحسابي)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - `HALF_EVEN` هي سياسة التقريب الحسابي العامة للنظام.
  - استخدام `BigInteger` لجميع الحسابات الوسيطة الحساسة.
  - عدم التقريب المبكر أثناء العمليات الوسيطة.
  - استخدام `Largest Remainder` للتوزيعات التي تتطلب مجموعاً دقيقاً.
  - التقريب النقدي (`UFD-04`) منفصل تماماً عن التقريب الحسابي.
  - عدم إعادة حساب المستندات التاريخية المرحلة عند تغيير السياسة مستقبلاً.
  - `FLOOR` **ليس** السياسة العامة.
  - قرار `C-47` التاريخي لم يُستعد؛ هذا القرار بديل جديد مختار بتفويض المالك.
- **القيود والاستثناءات:** لا ينطبق على التقريب النقدي الورقي المحكوم بـ `UFD-04`. يُحظر `Float`/`Double` والتحويل غير الآمن من `BigInteger`.
- **القرارات التاريخية المرتبطة به:** `C-47` (`NOT_RECOVERED` — راجع [`phase-b1/phase-b1.5/HISTORICAL_EVIDENCE_REGISTER.md`](./phase-b1/phase-b1.5/HISTORICAL_EVIDENCE_REGISTER.md)).
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/MONEY_PRECISION_POLICY.md`، `docs/ems/phase-b1/DETERMINISTIC_ALLOCATION_SPEC.md`، `docs/ems/phase-b1/UNRESOLVED_FINANCIAL_DECISIONS.md`، `docs/ems/phase-b1/B1_APPROVAL_MATRIX.md`، `docs/ems/phase-b1/phase-b1.5/OWNER_DECISION_CATALOG.md`.
- **`HISTORICAL_STATUS`:** `NOT_RECOVERED` (`C-47` لم يُستعد)
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_PENDING_SPEC_SYNC`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** يجب توثيق قواعد `TIE-BREAK` الحتمية عند تساوي البواقي في `Largest Remainder` واختبارها لاحقاً على API 29 (`OOD-11`).

### `UFD-02` — Iraqi Tax Policy
- **Decision ID:** `UFD-02`
- **العنوان:** Iraqi Tax Policy (سياسة الضرائب العراقية)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - تصميم محرك ضرائب مرن متعدد المكونات.
  - لا يُفعَّل `VAT` عام افتراضياً دون أساس قانوني نافذ.
  - الضرائب الانتقائية أو الخاصة لا تُفعَّل إلا بمرجع قانوني موثق.
  - ضريبة الدخل ليست ضريبة تُحسب على كل فاتورة بيع.
  - الرسوم الجمركية تُعامل وفق مستندات التخليص الفعلية.
  - الضريبة غير القابلة للاسترداد والمؤهلة تُضم إلى التكلفة.
  - الضريبة القابلة للاسترداد تُسجل منفصلة عند ثبوت حق الاسترداد (الحساب المخصص وفق `UFD-09`: `1410`).
  - الضرائب المحصلة لحساب الحكومة تُعد التزاماً وليست إيراداً للصيدلية.
  - يجب دعم: النوع، النسبة، الاختصاص، تاريخ النفاذ، الاسترداد، الشمول (`Inclusive/Exclusive`)، الإعفاء، الإصدار، والمرجع القانوني.
- **القيود والاستثناءات:** يُمنع اختراع أو افتراض أي نسب ضريبية عراقية داخل الوثائق أو الكود أو البذور الافتراضية.
- **القرارات التاريخية المرتبطة به:** مرتبط وظيفياً بـ `UFD-05` و`UFD-09` (`1410`) و`CCF-04` (`CONFLICTED` / لم يُستعد أصله).
- **الوثائق التي يجب تحديثها لاحقاً:** مواصفة ضرائب مستقلة + `docs/ems/phase-b1/FINANCIAL_DOMAIN_MODEL.md`، `docs/ems/phase-b1/ACCOUNTING_POSTING_SPEC.md`، `docs/ems/phase-b1/COSTING_POLICY.md`، `docs/ems/phase-b1/UNRESOLVED_FINANCIAL_DECISIONS.md`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** **إلزامي قبل الإنتاج:** يلزم تحقق خطي من محاسب/مختص ضريبي عراقي مرخّص بشأن الأساس القانوني والنطاق والضرائب القابلة للاسترداد (`OOD-10`).

### `UFD-03` — Controlled Accounts Receivable
- **Decision ID:** `UFD-03`
- **العنوان:** Controlled Accounts Receivable (نطاق ذمم العملاء المضبوط في v1)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - اعتماد نطاق ذمم عملاء مضبوط في الإصدار الأول (`v1`).
  - يشمل العملاء والجهات المدينة المعتمدة.
  - حدود الائتمان وشروطه اختيارية.
  - يدعم مبيعات آجلة، وتحصيلات جزئية ومتعددة الفواتير.
  - يدعم دفعات مقدمة وغير مخصصة.
  - يدعم كشوف حساب وأعمار ديون.
  - يدعم مرتجعات وإشعارات دائنة مرتبطة بالمصدر.
  - تأجيل التمويل والفوائد والتحصيل القانوني المعقد لما بعد `v1`.
  - منع حذف الذمم أو المقبوضات المرحلة.
  - فصل كيان/حدث `Payment` عن `Payment Allocation`.
- **القيود والاستثناءات:** لا يشمل التمويل أو الفوائد أو الإجراءات القانونية المعقدة في `v1`. يجب منع التخصيص بما يتجاوز الرصيد المفتوح أو المبلغ المقبوض.
- **القرارات التاريخية المرتبطة به:** لا يوجد معرّف تاريخي مستعاد؛ ينعكس على `B1-P13` المقترح سابقاً.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/FINANCIAL_DOMAIN_MODEL.md`، `docs/ems/phase-b1/ACCOUNTING_POSTING_SPEC.md`، `docs/ems/phase-b1/UNRESOLVED_FINANCIAL_DECISIONS.md`، ومواصفة ذمم العملاء (`AR`) النهائية.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_PENDING_SPEC_SYNC`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** يجب توثيق أثر `UFD-03` على دليل الحسابات (`1150 AR` / `2160` إن اعتُمدا ضمن مراجعة `UFD-09` الشاملة) قبل تجميد `CoA`؛ لا تُستحدث أرقام حسابات إضافية هنا.

### `UFD-04` — Cash Rounding
- **Decision ID:** `UFD-04`
- **العنوان:** Cash Rounding (سياسة التقريب النقدي الورقي)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - التقريب النقدي **معطّل افتراضياً**.
  - لا تقريب لمدفوعات البطاقة أو البنك أو الذمم.
  - عند تفعيله مستقبلاً، يمكن دعم أقرب `250` أو `500` دينار عراقي كخيارات تصميمية.
  - حفظ: قيمة الفاتورة الأصلية، المبلغ النقدي قبل التقريب، المبلغ النقدي بعد التقريب، فرق التقريب، القاعدة المطبقة، وإصدارها.
  - عكس فرق التقريب الأصلي عند الاسترداد، وعدم استخدام الإعدادات الحالية لإعادة تقريب فاتورة قديمة.
- **القيود والاستثناءات:** قاعدة منتصف التقريب النقدي (`Cash Rounding ties`) وتوزيع فرق التقريب على المرتجعات الجزئية **غير محسومتين**؛ **يُحظر تفعيل الميزة** قبل إغلاق البندين (`OOD-01`، `OOD-02`).
- **القرارات التاريخية المرتبطة به:** مرتبط بـ `UFD-01` (فصل التقريب النقدي عن الحسابي) وبقرار `B18-DEC-04` و`B18-DEC-10`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/MONEY_PRECISION_POLICY.md`، `docs/ems/phase-b1/ACCOUNTING_POSTING_SPEC.md`، `docs/ems/phase-b1/UNRESOLVED_FINANCIAL_DECISIONS.md`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** مشروط بإغلاق `OOD-01` و`OOD-02` وتعريف حسابات فرق التقريب ضمن مراجعة `CoA` الشاملة قبل أي تفعيل.

### `UFD-05` — GRNI / Late Invoice Cost Variance
- **Decision ID:** `UFD-05`
- **العنوان:** GRNI / Late Invoice Cost Variance (توزيع فروق تكلفة الفاتورة المتأخرة)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - توزيع فرق الفاتورة المتأخرة بين المخزون المتبقي والبضاعة المباعة المؤهلة.
  - التوزيع يتم حسب وحدات الاستلام المؤهلة ومصدر التكلفة، **وليس** بطريقة كمية عمياء على أصناف غير متجانسة.
  - استخدام `BigInteger` و`Largest Remainder`.
  - الضرائب القابلة للاسترداد منفصلة.
  - الضرائب غير القابلة للاسترداد والمؤهلة تدخل في التكلفة.
  - لكل من `Landed Costs` و`FX` سياسات مستقلة عند الحاجة.
  - نص `CCF-04` الأصلي لم يُستعد؛ هذا قرار بديل مختار بتفويض المالك.
- **القيود والاستثناءات:** لا يُستخدم `5120` للترحيل (`UFD-09`: `5120` محجوز وغير مفعّل). لا يُعدّل `5110` التاريخي، وتُرحّل تعديلات التكلفة اللاحقة على `5115`.
- **القرارات التاريخية المرتبطة به:** `CCF-04` (`CONFLICTED` / النص الأصلي مفقود)، `COST_REVALUATION` (`NOT_RECOVERED`)، مرتبط بـ `UFD-02` و`UFD-06` و`UFD-09` و`B18-DEC-02` و`B18-DEC-08`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/COSTING_POLICY.md`، `docs/ems/phase-b1/ACCOUNTING_POSTING_SPEC.md`، `docs/ems/phase-b1/COST_REVALUATION_REMEDIATION.md`، `docs/ems/phase-b1/UNRESOLVED_FINANCIAL_DECISIONS.md`، `docs/ems/phase-b1/phase-b1.5/OWNER_DECISION_CATALOG.md`.
- **`HISTORICAL_STATUS`:** `CONFLICTED` (`CCF-04` لم يُستعد نصه الأصلي)
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** تفاصيل `Landed Cost` بعد البيع الجزئي وبعد إغلاق الفترة (`OOD-05`)، والضرائب العراقية (`OOD-10`)، وإغلاق الفترة (`OOD-09`) ما زالت مفتوحة.

### `UFD-06` — Customer Return After Cost Revaluation
- **Decision ID:** `UFD-06`
- **العنوان:** Customer Return After Cost Revaluation (مرتجع العميل بعد إعادة تقييم التكلفة)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - اعتماد **Model A المحسّن** باستخدام طبقات `Cost Revaluation` لكل سطر بيع ولكل حدث إعادة تقييم.
  - ربط المرتجع بسطر البيع الأصلي.
  - عكس حصة إعادة التقييم المرتبطة بالوحدات المرتجعة.
  - تطبيق `Remainder Sweep` عند استنفاد الطبقة لمنع بقاء فلس يتيم في `5115`.
  - حفظ إعادة التقييمات المتعددة كطبقات مستقلة.
  - منع تجاوز المرتجعات للكمية المباعة ناقص المرتجعات السابقة.
  - المرتجع يدخل **الحجر والفحص** قبل إعادته للمخزون القابل للبيع (`B18-DEC-07`).
  - العكس بعد إغلاق الفترة يُرحّل في فترة مفتوحة مع مرجع الأصل.
  - **السيناريو المرجعي الحصري:** `10` وحدات بتكلفة `50M`، بيع `4` (`5110 = 20M`)، فاتورة `55M` (`+3M` للمخزون، `+2M` إلى `5115`)، مرتجع `2` وحدة ← النتيجة: **`Inventory = 44M`، صافي `5110 = 10M`، صافي `5115 = 1M`**.
  - **حظر الخلط العددي:** يُمنع خلط هذا السيناريو مع سيناريو `بيع 8 وإرجاع 8` الوارد في مسودات `phase-b1.5/` (حيث `44M` هناك تشير لمبلغ المرتجع وليس لرصيد المخزون النهائي `55M`).
- **القيود والاستثناءات:** لا يُعدَّل قيد `5110` الأصلي ولا تُعدَّل حركة مرحلة بعد إغلاق الفترة.
- **القرارات التاريخية المرتبطة به:** `COST_REVALUATION` (`NOT_RECOVERED`)، مرتبط بـ `UFD-05` و`UFD-09` و`B18-DEC-07` و`B18-DEC-08`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/COSTING_POLICY.md`، `docs/ems/phase-b1/COST_REVALUATION_REMEDIATION.md`، `docs/ems/phase-b1/FINANCIAL_SCENARIO_REPLAY.md` (تشمل تصحيح خطأ السطر `41`: `40M+10M+2M=52M≠55M`)، `docs/ems/phase-b1/phase-b1.5/OWNER_DECISION_CATALOG.md` (تشمل تصحيح السطر `277`)، `docs/ems/phase-b1/phase-b1.5/OWNER_DECISION_RECOMMENDATIONS.md` (تشمل تصحيح السطر `56`).
- **`HISTORICAL_STATUS`:** `NOT_RECOVERED` (`COST_REVALUATION` لم يُستعد)
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** يتوقف الترحيل بعد إغلاق الفترة على اعتماد مواصفة إغلاق الفترة والسنة المالية (`OOD-09`).

### `UFD-07` — FOC Eligibility
- **Decision ID:** `UFD-07`
- **العنوان:** FOC Eligibility (أهلية وتوزيع تكلفة بضاعة البونص المجانية)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - بضاعة `FOC` ضمن الصفقة التجارية نفسها تشارك التكلفة الإجمالية على الوحدات المؤهلة والمتجانسة أو ذات أساس توزيع مبرر.
  - العينات المستقلة تُفصل ولا تُخترع لها تكلفة.
  - السلع التعويضية ليست تلقائياً `FOC` تجارياً.
  - المرتجعات تُقاس بتكلفة الحمل الفعلية (`actual carrying cost`).
  - لا يُفترض وجود إشعار دائن أو ربح تلقائي عند الإرجاع أو الاستلام.
- **القيود والاستثناءات:** لا يُفعَّل استخدام حسابي `4220`/`5220` تلقائياً لمعالجة فروق الإرجاع قبل تعريفهما الوظيفي الصريح (`UFD-09`).
- **القرارات التاريخية المرتبطة به:** مرتبط بـ `UFD-09` و`B18-DEC-06` و`B18-DEC-08`؛ ومُعالج لبديل `B1-P09`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/COSTING_POLICY.md`، `docs/ems/phase-b1/FINANCIAL_EDGE_CASES.md`، `docs/ems/phase-b1/UNRESOLVED_FINANCIAL_DECISIONS.md`، `docs/ems/phase-b1/phase-b1.5/OWNER_DECISION_CATALOG.md`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_PENDING_SPEC_SYNC`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** معالجة تباين التعويضات المتنازع عليها مع الموردين (`OOD-08`) وحسابات `4220`/`5220` لا تزال غير مغلقة وظيفياً.

### `UFD-08` — Supplier Overpayment
- **Decision ID:** `UFD-08`
- **العنوان:** Supplier Overpayment (معالجة فوائض الدفع وسلف الموردين)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - تسجيل السلف النقدية للموردين في حساب `1310`.
  - المبالغ الزائدة لا تُسجَّل تلقائياً كرصيد مقابل للذمم الدائنة (`2110`).
  - فصل السلفة (`1310`) عن المطالبة المثبتة (`1315`) وعن الإشعار الدائن.
  - فرض تخصيصات موثقة ومنع تجاوز الرصيد غير المخصّص.
  - استرداد السلفة أو استخدامها يتم فقط بمستند مرتبط بالمورد.
  - هذا القرار مرتبط بـ **`D27 Model A`** وفق الملخص المتاح، دون ادعاء استعادة نص `D27` الأصلي.
- **القيود والاستثناءات:** يُمنع استخدام `2115` كحساب مقابل للذمم (`UFD-09`).
- **القرارات التاريخية المرتبطة به:** `D27` (`RECOVERED_PARTIAL` — ملخص `Model A` فقط)، مرتبط بـ `UFD-09` و`B18-DEC-03` و`B18-DEC-09`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/SUPPLIER_PAYMENT_SPEC.md` (لا تزال نسخة `v1.1` متطابقة مع الأرشيف!)، `docs/ems/phase-b1/ACCOUNTING_POSTING_SPEC.md`، `docs/ems/phase-b1/FINANCIAL_EDGE_CASES.md`.
- **`HISTORICAL_STATUS`:** `RECOVERED_PARTIAL` (`D27 Model A` — ملخص موضوعي فقط)
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_PENDING_SPEC_SYNC`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** المقاصة بين الذمم والمطالبات/السلف تخضع لشروط `Supplier Set-off` القانونية المفتوحة (`OOD-07`).

### `UFD-09` — Chart of Accounts Reconciliation
- **Decision ID:** `UFD-09`
- **العنوان:** Chart of Accounts Reconciliation (مواءمة قرارات دليل الحسابات)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - `1310`: للسلف النقدية للموردين فقط.
  - `1315`: للمطالبات **المثبتة** على الموردين، **وليس** حساباً عاماً لكل إشعار دائن.
  - `2110`: للذمم الدائنة (`Accounts Payable`).
  - `2115`: **ملغى ومحجوز**، ولا يُستخدم كحساب مقابل للذمم.
  - `2120`: لحساب `GRNI` (بضاعة مستلمة غير مفوترة).
  - `1290`: **لا يُستخدم في دفتر الأستاذ العام (`GL`)**.
  - `5110`: تكلفة المبيعات الأصلية (غير قابلة للتعديل التاريخي).
  - `5115`: تعديلات تكلفة المبيعات اللاحقة.
  - `5120`: **محجوز وغير مفعّل للترحيل**.
  - `3900`: حساب انتقالي للأرصدة الافتتاحية فقط مع ضوابط تصفية وإقفال.
  - `1410`: حساب ضرائب قابلة للاسترداد، ويجب توثيق نطاقه وضوابط الاعتراف به.
  - الحسابان `4220` و`5220`: **لا يُستخدمان تلقائياً** دون تعريف وظيفي محدد.
  - يُمنع إنشاء `CoA` نهائي أو اختراع أرقام حسابات إضافية دون مراجعة شاملة.
- **القيود والاستثناءات:** **تعارض صريح قائم على القرص** يحتاج مواءمة في مرحلة تحديث مواصفات `phase-b1/`: معظم ملفات `phase-b1/` ما زالت تدرج `2115` و`1290` و`5120` كحسابات مقترحة نشطة، ولم تكن تضم `1410` ولا `3900`.
- **القرارات التاريخية المرتبطة به:** مرتبط بـ `UFD-02` و`UFD-03` و`UFD-05` و`UFD-06` و`UFD-07` و`UFD-08` و`B18-DEC-09`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/ACCOUNTING_POSTING_SPEC.md`، `docs/ems/phase-b1/FINANCIAL_INVARIANTS.md`، `docs/ems/phase-b1/FINANCIAL_DOMAIN_MODEL.md`، `docs/ems/phase-b1/SUPPLIER_PAYMENT_SPEC.md`، `docs/ems/phase-b1/FINANCIAL_EDGE_CASES.md`، `docs/ems/phase-b1/B1_APPROVAL_MATRIX.md`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** يجب استكمال نطاق وضوابط `1410` (`OOD-10`)، والتعريف الوظيفي لـ `4220`/`5220` (`OOD-14`)، وضوابط تصفير `3900`، والمراجعة الشاملة لـ `CoA` (بما فيها أثر `UFD-03` و`UFD-04`) قبل التثبيت.

### `UFD-10` — Blind Count
- **Decision ID:** `UFD-10`
- **العنوان:** Blind Count (الجرد الأعمى للصندوق)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - الاحتفاظ بالهوية التاريخية الموجودة في المستودع لهذا المعرّف: **`Blind Count`**.
  - **عدم دمجه** بأي حال مع **`Negative Inventory`** أو **`Backdated Receiving`** (تلك مفصولة تماماً تحت **`RD-INV-01`**).
  - عدم ادّعاء استعادة نصه التاريخي الأصلي بالكامل.
- **القيود والاستثناءات:** لا يُستخدم المعرّف `UFD-10` للإشارة إلى سياسات المخزون السالب أو الاستلام المؤرخ سابقاً.
- **القرارات التاريخية المرتبطة به:** مرتبط بمقترح `B1-P14` في `docs/ems/phase-b1/UNRESOLVED_FINANCIAL_DECISIONS.md` و`docs/ems/phase-b1/B1_APPROVAL_MATRIX.md` و`docs/ems/phase-b1/phase-b1.5/OWNER_DECISION_CATALOG.md`.
- **الوثائق التي يجب تحديثها لاحقاً:** مواصفة إغلاق الوردية والجرد الأعمى + `docs/ems/phase-b1/UNRESOLVED_FINANCIAL_DECISIONS.md`.
- **`HISTORICAL_STATUS`:** `NOT_RECOVERED` (العنوان فقط محفوظ على القرص؛ النص التفصيلي غير مستعاد)
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_PENDING_SPEC_SYNC`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** يجب توثيق قاعدة صلاحيات المدير وعرض تقرير الفرق بعد تثبيت المعدود فقط عند بناء مواصفة الوردية.

### `UFD-11` — PREPARED / UNKNOWN_OUTCOME
- **Decision ID:** `UFD-11`
- **العنوان:** حالات `PREPARED` / `UNKNOWN_OUTCOME` عند الإغلاق
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - الاحتفاظ بالعنوان التاريخي المتاح: حالات `PREPARED` / `UNKNOWN_OUTCOME` عند الإغلاق، مع عدم ادعاء استعادة التفاصيل التاريخية الكاملة.
  - **الفصل الإلزامي بين ثلاثة مسارات مستقلة:**
    1. **إغلاق الوردية (`Shift Close`)**.
    2. **إغلاق التطبيق (`App Close` / Crash)**.
    3. **دورة الدفع الخارجية (`External Payment Lifecycle`)**.
  - آلة حالات الدفع الخارجية تشمل: `PREPARED`، `EXECUTING`، `SUCCEEDED`، `FAILED`، `UNKNOWN_OUTCOME`، `NEEDS_RECONCILIATION`، `CANCELLED`.
  - حالة `PREPARED` عند الإغلاق تبقى محفوظة ويمكن استئنافها أو إلغاؤها صراحةً.
  - حالة `EXECUTING` عند الانهيار أو عدم وضوح النتيجة تتحول إلى `UNKNOWN_OUTCOME`.
  - منع إعادة الإرسال العمياء (`No blind retries`).
  - منع إعلان الدفع ناجحاً بمجرد إرسال الطلب.
  - الاستعلام والمطابقة أولاً، ثم المعالجة بناءً على الدليل.
  - عدم ادعاء `Exactly-Once` دون دعم مزود الدفع الفعلي.
- **القيود والاستثناءات:** لا يجوز دمج إغلاق التطبيق في قاعدة إغلاق الوردية، ولا يجوز إغلاق الوردية بصمت فوق دفع `UNKNOWN_OUTCOME`.
- **القرارات التاريخية المرتبطة به:** `C-54-R` (`RECOVERED_PARTIAL`)، مرتبط بـ `B18-DEC-05` و`D23`/`D28`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/EXTERNAL_PAYMENT_STATE_MACHINE.md`، `docs/ems/phase-b1/ACCOUNTING_POSTING_SPEC.md` (تفتقد حالياً `UNKNOWN_OUTCOME` في السطر `116`)، `docs/ems/phase-b1/SUPPLIER_PAYMENT_SPEC.md` (نسخة `v1.1` قديمة).
- **`HISTORICAL_STATUS`:** `RECOVERED_PARTIAL` (`C-54-R` — ملخص جزئي فقط)
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** يتوقف التزامن الموثوق والـ idempotency عند الانهيار على حسم مواصفة `D23`/`D28` (`OOD-12`) واختبارات Android API 29 (`OOD-11`).

### `UFD-12` — Unbilled GRN Return Restriction
- **Decision ID:** `UFD-12`
- **العنوان:** Unbilled GRN Return Restriction (قيد إرجاع `GRN` غير المفوتر)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - منع إرجاع `GRN` مقبول وغير مفوتر وغير مرتبط بفاتورة مورد، وفق السياسة المختارة.
  - رفض الاستلام **قبل قبوله** عملية منفصلة ومسموحة.
  - السماح بإرجاع الكميات المقبولة المرتبطة بفواتير المورد وفق قيود الكميات.
  - لا يُنشأ إشعار دائن تلقائياً من المرتجع.
  - نص `D25` التاريخي الأصلي لم يُستعد كاملاً؛ هذا القرار بديل مختار بتفويض المالك.
- **القيود والاستثناءات:** لا يمسّ الكميات المحجورة أو المرفوضة قبل القبول. يخضع فصل كميات المرتجع للالتزام المستفاد من `C-52` الجزئي وموافقته اللاحقة.
- **القرارات التاريخية المرتبطة به:** `D25` (`CONFLICTED` / النص الأصلي غير مستعاد)، `C-52` (`RECOVERED_PARTIAL`).
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/FINANCIAL_EDGE_CASES.md`، `docs/ems/phase-b1/phase-b1.5/HISTORICAL_EVIDENCE_REGISTER.md`، `docs/ems/phase-b1/phase-b1.5/OWNER_DECISION_CATALOG.md`.
- **`HISTORICAL_STATUS`:** `CONFLICTED` (`D25` لم يُستعد نصه الأصلي كاملاً)
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_PENDING_SPEC_SYNC`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** يجب توثيق معالجة البضاعة التالفة داخل `GRN` مقبول غير مفوتر وفق مسار الحجر (`QUARANTINE`) دون مخالفة القيد.

---

## 4. المجموعة ب — القرار المستقل `RD-INV-01`

### `RD-INV-01` — Negative Inventory & Backdated Receiving
- **Decision ID:** `RD-INV-01`
- **العنوان:** Negative Inventory & Backdated Receiving (منع المخزون السالب والاستلام المؤرخ سابقاً)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(تم الاختيار في محادثة سابقة للمشروع؛ تاريخ الاختيار الأصلي غير محفوظ على القرص)*
- **وصف القرار:**
  - **قرار مستقل تماماً عن `UFD-10` (`Blind Count`)**.
  - المخزون السالب (`Negative Inventory`) **معطّل بالتصميم في `v1`**.
  - يُحظر أي بيع يتجاوز الكمية المتاحة للبيع (`Available-to-Sell`).
  - الكميات المحجوزة (`Reserved`) أو المحجورة (`Quarantined`) أو المنتهية (`Expired`) لا تدخل في المتاح للبيع.
  - لا يوجد تجاوز يدوي للمخزون السالب في `v1`.
  - الفصل الإلزامي بين أربعة طوابع زمنية: `occurred_at` و`recorded_at` و`posted_at` و`accounting_date`.
  - يُحظر استخدام استلام مؤرخ سابقاً (`Backdated Receiving`) لتبرير بيع رُفض سابقاً.
  - التصحيح يتم بمستند وحركة موثقين، لا بتعديل تاريخ حركة مرحلة.
  - ربط كل استلام بالدفعة والفحص والتكلفة.
- **القيود والاستثناءات:** يتطلب إغلاق ضوابط الفترة المحاسبية (`OOD-09`) للتحقق من صلاحية `accounting_date`.
- **القرارات التاريخية المرتبطة به:** لا يوجد معرّف تاريخي مطابق؛ مستقل تماماً عن `UFD-10`.
- **الوثائق التي يجب تحديثها لاحقاً:** مواصفة مستقلة لسياسة المخزون السالب والاستلام المؤرخ سابقاً + `docs/ems/phase-b1/COSTING_POLICY.md`، `docs/ems/phase-b1/FINANCIAL_DOMAIN_MODEL.md`، `docs/ems/phase-b1/FINANCIAL_INVARIANTS.md`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** يجب توثيق تزامن عمليات البيع المتنافسة (`D23` / `OOD-12`) واختبار سلوك المعاملة على API 29 (`OOD-11`) لضمان استحالة البيع السالب.

---

## 5. المجموعة ج — قرارات المراحل `B1.8` و`B1.9` و`B1.11` (`10` قرارات تصميمية)

### `B18-DEC-01` — GRN Cost Provenance
- **Decision ID:** `B18-DEC-01`
- **العنوان:** GRN Cost Provenance (مصدر تكلفة سند الاستلام)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(اختيار تصميمي من محادثة سابقة للمشروع؛ التاريخ الأصلي غير محفوظ على القرص)*
- **وصف القرار:** توثيق مصدر التكلفة لكل `GRN`؛ يُمنع الاستخدام التلقائي لآخر سعر شراء بوصفه سعراً مؤكداً؛ وتُسجَّل الحالة `PENDING_VALUATION` عند غياب تكلفة معتمدة.
- **القيود والاستثناءات:** لا يُحوَّل `PENDING_VALUATION` إلى تكلفة نهائية دون مستند مؤيد (فاتورة/اتفاق/إقرار مخوّل).
- **القرارات التاريخية المرتبطة به:** مرتبط بـ `UFD-05` و`CCF-04` (`CONFLICTED`).
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/COSTING_POLICY.md`، `docs/ems/phase-b1/FINANCIAL_DOMAIN_MODEL.md`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_PENDING_SPEC_SYNC`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** يجب تحديد قاعدة السماح أو منع البيع أثناء حالة `PENDING_VALUATION` ضمن المواصفة التفصيلية اللاحقة.

### `B18-DEC-02` — Landed Costs
- **Decision ID:** `B18-DEC-02`
- **العنوان:** Landed Costs (رسملة التكاليف المباشرة المؤهلة)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(اختيار تصميمي من محادثة سابقة للمشروع؛ التاريخ الأصلي غير محفوظ على القرص)*
- **وصف القرار:** رسملة التكاليف المباشرة المؤهلة فقط، وتوزيعها على أساس يعكس سبب التكلفة (القيمة/الوزن/الحجم/العبوات وفق طبيعة المصروف).
- **القيود والاستثناءات:** لا تدخل المصاريف الإدارية أو العمومية غير المباشرة ضمن التكلفة المرسملة.
- **القرارات التاريخية المرتبطة به:** مرتبط بـ `UFD-05` و`UFD-02` (`Customs`) و`B18-DEC-08`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/COSTING_POLICY.md`، مواصفة مستقلة لـ `Landed Costs`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** معالجة `Landed Cost` بعد البيع الجزئي وبعد إغلاق الفترة ما زالت مفتوحة (`OOD-05`).

### `B18-DEC-03` — Supplier Credit Notes
- **Decision ID:** `B18-DEC-03`
- **العنوان:** Supplier Credit Notes (إشعارات الموردين الدائنة)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(اختيار تصميمي من محادثة سابقة للمشروع؛ التاريخ الأصلي غير محفوظ على القرص)*
- **وصف القرار:** تصنيف الإشعار الدائن قبل الترحيل، منع المقاصة التلقائية، ومنع استهلاك الإشعار الدائن مرتين (`single-use / allocation cap`).
- **القيود والاستثناءات:** لا يُحوّل كل إشعار دائن تلقائياً إلى `1315` أو `2115` (`UFD-09`).
- **القرارات التاريخية المرتبطة به:** `C-52` (`RECOVERED_PARTIAL`)، `UFD-08`، `UFD-09`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/FINANCIAL_EDGE_CASES.md`، `docs/ems/phase-b1/SUPPLIER_PAYMENT_SPEC.md`، `docs/ems/phase-b1/ACCOUNTING_POSTING_SPEC.md`.
- **`HISTORICAL_STATUS`:** `RECOVERED_PARTIAL` (`C-52` — جزئي فقط)
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** الإشعار الدائن متعدد الأغراض (`OOD-06`) وشروط `Supplier Set-off` القانونية (`OOD-07`) ما زالا مفتوحين.

### `B18-DEC-04` — Split Tender & Cash Rounding
- **Decision ID:** `B18-DEC-04`
- **العنوان:** Split Tender & Cash Rounding (الدفع المختلط والتقريب النقدي)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(اختيار تصميمي من محادثة سابقة للمشروع؛ التاريخ الأصلي غير محفوظ على القرص)*
- **وصف القرار:** التقريب النقدي معطّل افتراضياً، والتوزيع الأصلي لوسائل الدفع المختلطة محفوظ كما وقع، وقاعدة الاسترداد الجزئي تحتاج إكمالاً قبل التفعيل.
- **القيود والاستثناءات:** لا يُطبَّق التقريب النقدي على حصة البطاقة أو البنك أو الذمم.
- **القرارات التاريخية المرتبطة به:** مرتبط بـ `UFD-04` و`B18-DEC-10`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/MONEY_PRECISION_POLICY.md`، `docs/ems/phase-b1/ACCOUNTING_POSTING_SPEC.md`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** مشروط بإغلاق `OOD-01` (`Cash Rounding ties`) و`OOD-02` (التوزيع على المرتجعات الجزئية).

### `B18-DEC-05` — External Payment Reconciliation
- **Decision ID:** `B18-DEC-05`
- **العنوان:** External Payment Reconciliation (مطابقة المدفوعات الخارجية)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(اختيار تصميمي من محادثة سابقة للمشروع؛ التاريخ الأصلي غير محفوظ على القرص)*
- **وصف القرار:** حفظ العملية محلياً قبل أي أثر خارجي، دعم الحالات مجهولة النتيجة (`UNKNOWN_OUTCOME` / `NEEDS_RECONCILIATION`)، ومنع إعادة المحاولة العمياء.
- **القيود والاستثناءات:** لا `Exactly-Once` دون دعم صريح من مزود الدفع الخارجي.
- **القرارات التاريخية المرتبطة به:** `C-54-R` (`RECOVERED_PARTIAL`)، `UFD-11`، `D28`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/EXTERNAL_PAYMENT_STATE_MACHINE.md`، `docs/ems/phase-b1/SUPPLIER_PAYMENT_SPEC.md`.
- **`HISTORICAL_STATUS`:** `RECOVERED_PARTIAL` (`C-54-R` — جزئي فقط)
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** متطلبات `D23`/`D28` (`OOD-12`) والتحقق من سلوك المعاملات على API 29 (`OOD-11`) غير مغلقة.

### `B18-DEC-06` — FOC Cost Eligibility
- **Decision ID:** `B18-DEC-06`
- **العنوان:** FOC Cost Eligibility (أهلية تكلفة بضاعة `FOC`)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(اختيار تصميمي من محادثة سابقة للمشروع؛ التاريخ الأصلي غير محفوظ على القرص)*
- **وصف القرار:** توزيع التكلفة فقط على وحدات الصفقة التجارية المؤهلة (لا على العينات المستقلة ولا السلع التعويضية التلقائية).
- **القيود والاستثناءات:** متسق تماماً مع `UFD-07`.
- **القرارات التاريخية المرتبطة به:** مرتبط بـ `UFD-07` و`B18-DEC-08`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/COSTING_POLICY.md`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_PENDING_SPEC_SYNC`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** لا يُفترض أي إشعار دائن أو ربح تلقائي من `FOC` أو مرتجعاتها.

### `B18-DEC-07` — Unified Inventory Quantity Model
- **Decision ID:** `B18-DEC-07`
- **العنوان:** Unified Inventory Quantity Model (نموذج كميات المخزون الموحّد)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(اختيار تصميمي من محادثة سابقة للمشروع؛ التاريخ الأصلي غير محفوظ على القرص)*
- **وصف القرار:** فصل الكميات الست صراحةً: المادية (`Physical`)، المتاحة للبيع (`Available`)، المحجوزة (`Reserved`)، المحجورة (`Quarantined`)، المرفوضة (`Rejected`)، والمنتهية (`Expired`)، مع دفتر حركات (`Ledger`) `append-only`.
- **القيود والاستثناءات:** المتاحة للبيع لا تشمل المحجوزة أو المحجورة أو المرفوضة أو المنتهية (`RD-INV-01`).
- **القرارات التاريخية المرتبطة به:** مرتبط بـ `RD-INV-01` و`UFD-06` و`UFD-12` و`C-52`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/FINANCIAL_DOMAIN_MODEL.md`، `docs/ems/phase-b1/COSTING_POLICY.md`، `docs/ems/phase-b1/FINANCIAL_INVARIANTS.md`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_PENDING_SPEC_SYNC`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** لا يوجد عائق محاسبي مستقل؛ يخضع لضوابط التزامن (`D23`) ومنع المخزون السالب (`RD-INV-01`).

### `B18-DEC-08` — Cost Conservation
- **Decision ID:** `B18-DEC-08`
- **العنوان:** Cost Conservation (مبدأ حفظ التكلفة)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(اختيار تصميمي من محادثة سابقة للمشروع؛ التاريخ الأصلي غير محفوظ على القرص)*
- **وصف القرار:** حفظ جميع مصادر التكلفة (الشراء، `FOC`، الشحن/`Landed Costs`، التعديلات اللاحقة) ومنع التكرار أو الفقدان أو الأرصدة اليتيمة عبر تتبع الطبقات و`Remainder Sweep`.
- **القيود والاستثناءات:** يشمل حماية `5110` الأصلي وعدم دمج مصادر غير متجانسة دون طبقة موثقة.
- **القرارات التاريخية المرتبطة به:** مرتبط بـ `UFD-05` و`UFD-06` و`UFD-07` و`B18-DEC-02` و`B18-DEC-06`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/FINANCIAL_INVARIANTS.md`، `docs/ems/phase-b1/COSTING_POLICY.md`، `docs/ems/phase-b1/COST_REVALUATION_REMEDIATION.md`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_PENDING_SPEC_SYNC`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** تتكامل معادلة الحفظ الكلية بعد حسم `Goods in Transit` (`OOD-03`) و`Shipment Loss` (`OOD-04`) و`Landed Cost` بعد البيع (`OOD-05`).

### `B18-DEC-09` — Supplier Advances & Claims
- **Decision ID:** `B18-DEC-09`
- **العنوان:** Supplier Advances & Claims (فصل سلف ومطالبات وذمم الموردين)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(اختيار تصميمي من محادثة سابقة للمشروع؛ التاريخ الأصلي غير محفوظ على القرص)*
- **وصف القرار:** فصل صريح بين `1310` (السلف النقدية)، `1315` (المطالبات المثبتة فقط)، `2110` (الذمم الدائنة)، و`2120` (`GRNI`)، وعدم إجراء مقاصة إلا بمستند مقاصة صريح.
- **القيود والاستثناءات:** `2115` ملغى ومحجوز ولا يُستخدم (`UFD-09`).
- **القرارات التاريخية المرتبطة به:** `D27` (`RECOVERED_PARTIAL`)، `UFD-08`، `UFD-09`، `B18-DEC-03`.
- **الوثائق التي يجب تحديثها لاحقاً:** `docs/ems/phase-b1/SUPPLIER_PAYMENT_SPEC.md`، `docs/ems/phase-b1/ACCOUNTING_POSTING_SPEC.md`، `docs/ems/phase-b1/FINANCIAL_INVARIANTS.md`.
- **`HISTORICAL_STATUS`:** `RECOVERED_PARTIAL` (`D27 Model A` — ملخص موضوعي فقط)
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** شروط المقاصة القانونية (`OOD-07`) والتعويضات المتنازع عليها (`OOD-08`) ما زالت مفتوحة.

### `B18-DEC-10` — Refund Allocation
- **Decision ID:** `B18-DEC-10`
- **العنوان:** Refund Allocation (تخصيص الاسترداد على وسائل التحصيل الأصلية)
- **مصدر القرار:** `OWNER_DELEGATED_CHAT_DECISION`
- **الحالة (`OWNER_AUTHORITY_STATUS`):** `SELECTED_BY_DELEGATED_AUTHORITY`
- **تاريخ التسجيل في السجل:** `2026-12-20` *(اختيار تصميمي من محادثة سابقة للمشروع؛ التاريخ الأصلي غير محفوظ على القرص)*
- **وصف القرار:** توزيع الاسترداد نسبياً على وسائل التحصيل الأصلية باستخدام `Largest Remainder` ضمن حدود التحصيل الفعلي لكل وسيلة، مع إبقاء تفاصيل التقريب الجزئي مفتوحة.
- **القيود والاستثناءات:** لا يُردّ مبلغ يتجاوز ما حُصّل فعلياً على كل وسيلة.
- **القرارات التاريخية المرتبطة به:** مرتبط بـ `UFD-01` و`UFD-04` و`B18-DEC-04`.
- **الوثائق التي يجب تحديثها لاحقاً:** مواصفة مستقلة لـ `Refund Allocation` + `docs/ems/phase-b1/MONEY_PRECISION_POLICY.md`، `docs/ems/phase-b1/ACCOUNTING_POSTING_SPEC.md`.
- **`HISTORICAL_STATUS`:** `NEW_DECISION_NO_HISTORICAL_EQUIVALENT`
- **`OWNER_AUTHORITY_STATUS`:** `SELECTED_BY_DELEGATED_AUTHORITY`
- **`DOCUMENTATION_STATUS`:** `FORMALIZED_WITH_OPEN_CONDITIONS`
- **`IMPLEMENTATION_STATUS`:** `NOT_STARTED`
- **`TEST_STATUS`:** `NOT_EXECUTED`
- **التحفظ القانوني أو المحاسبي:** توزيع فرق التقريب النقدي على المرتجعات الجزئية (`OOD-02`) غير محسوم بعد.

---

## 6. قيود حاكمة قبل تحديث مواصفات `phase-b1/` أو إعلان `Schema Freeze`

1. هذا السجل يُثبّت صلاحية القرارات المختارة بتفويض المالك ولا يحذف أو يعيد كتابة الأرشيفات (`docs/ems/phase-b1/archive-v1/` و`archive-v1.1/`).
2. لم يُعدَّل بعد نص مواصفات `docs/ems/phase-b1/` أو `phase-b1.5/` في هذه المهمة؛ ستُواءَم في مرحلة التحديث التفصيلي اللاحقة لإزالة التعارضات الموثقة (مثل `2115`/`1290`/`5120` و`SUPPLIER_PAYMENT_SPEC.md` و`event_type` وأمثلة `44M/43M/40M`).
3. **حالة `Schema Freeze`:** تبقى **`BLOCKED`** حتى إغلاق [`OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](./OPEN_OWNER_DECISIONS_AND_CONDITIONS.md) وتنفيذ `T-API29-01..14` على جهاز Android 10 (API 29) الفعلي.
