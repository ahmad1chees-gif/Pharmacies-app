# الهوية الموحّدة للأحداث التجارية والعمليات ومجموعات الترحيل (`CANONICAL_POSTING_AND_EVENT_IDENTITY.md`)

- **المرحلة:** `Phase B1.12.2 — Canonical Posting & Event Identity`
- **النطاق:** `DOCUMENTATION-ONLY — NO CODE / NO DATABASE CHANGES` (لا DDL أو SQL أو Room Entities أو DAOs أو Migrations أو Kotlin).
- **تاريخ الإصدار:** `2026-12-20`
- **الإصدار:** `v1.0-canonical-draft` *(حالة `Schema Freeze`: **`BLOCKED`**)*
- **المراجع الأعلى:** [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md) | [`CANONICAL_CHART_OF_ACCOUNTS.md`](./CANONICAL_CHART_OF_ACCOUNTS.md) | [`../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](../OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)

> **تنبيه أمانة هندسية:** لم يُستعد النص التاريخي الأصلي الكامل لـ `D23` أو `D28` أو `D-ADD-02` أو `C-54-R`. لا ينسب هذا المستند أي تفصيل تصميمي جديد إلى قرار تاريخي أصلي، ولا يدّعي تحقق `exactly-once`، ولا يدّعي تنفيذ أو اجتياز أي اختبار برمجي.

---

## 1. Purpose and Scope (الغرض والنطاق)

إنشاء مرجع مفاهيمي وتوثيقي موحّد يفصل بدقة بين **ثمانية مفاهيم متمايزة** في **Pharmaceutical Ecosystem**:
`Business Event`، `Source Document`، `Posting Operation`، `Posting Group`، `Posting Entry`، `Reversal`، `Idempotency Identity`، و`External Operation / External Payment State`.

يسبق هذا المرجع تصميم قاعدة البيانات التجارية (`Room/SQLite`) ويمنع فرض قيود تفرّد تقنية خاطئة (مثل `UNIQUE(source_doc_type, source_doc_id)`) قبل استيعاب جميع الحالات التجارية المشروعة.

---

## 2. Authority and Historical Provenance (المرجعية ومستويات السلطة)

تُوسَم كل قاعدة في هذه الوثيقة بأحد التصنيفات الخمسة الدقيقة التالية (ولا يُخلط بينها):

| التصنيف | المعنى | أمثلة في هذه الوثيقة |
|---|---|---|
| **`HISTORICALLY_RECOVERED`** | نص تاريخي أصلي مستعاد ومتحقق حرفياً | **لا يوجد** أي بند من `D23`/`D28`/`D-ADD-02`/`C-54-R` بهذا المستوى على القرص |
| **`HISTORICALLY_PARTIAL`** | ملخص موضوعي أو قاعدة جزئية محفوظة بلا نص تاريخي كامل | `D23` (`concurrency layers`)، `D28` (`SHA-256 canonical payload idempotency`)، `C-54-R` (فصل SQLite عن الأثر الخارجي)، والمبدأ المعروف عن `D-ADD-02` (ربط حركة المخزون بمجموعة ترحيل واحدة فقط) |
| **`OWNER_SELECTED_BY_DELEGATED_AUTHORITY`** | قرار اختير بتفويض المالك وموثَّق في `OWNER_DECISION_AUTHORITY_REGISTER.md` | `UFD-01..12`، `RD-INV-01`، `B18-DEC-01..10` (شاملة فصل الحدث عن عملية الترحيل، الحالات السبع لـ `UFD-11`، الطوابع الزمنية الأربعة لـ `RD-INV-01`، ومنع إعادة الإرسال العشوائي) |
| **`PROPOSED_BY_ENGINEERING`** | توصية هندسية جديدة لتوضيح البنية أو سد فجوة (ليست قرار مالك بعد) | تفاصيل `canonical payload` المقترحة، هيكل `posting_seq` المفصول، جداول/سجلات `idempotency` المنفصلة، وحقول `root_posting_group_id` المقترحة |
| **`OPEN_OWNER_DECISION`** | مسألة لم تُحسم بعد وتمنع التثبيت النهائي أو `Schema Freeze` | تفاصيل `D28 canonicalization`، طبقات وقفل `D23`، سياسة `AccountingPeriod`، والقرار النهائي لتسمية قائمة `source_event_type` الرسمية |

**هرمية المرجعية:** `OWNER_DECISION_AUTHORITY_REGISTER.md` ← `CANONICAL_CHART_OF_ACCOUNTS.md` ← هذه الوثيقة ← `OPEN_OWNER_DECISIONS_AND_CONDITIONS.md` ← مسودات `phase-b1/` و`phase-b1.5/` ← الأرشيفات (`archive-v1/`, `archive-v1.1/` للقراءة فقط).

---

## 3. Canonical Terminology (المصطلحات الثمانية الموحّدة)

| # | المفهوم | التعريف الدقيق | ما **ليس** هو | مستوى السلطة |
|---|---|---|---|---|
| **1** | **`Business Event`** | واقعة تجارية ذات أثر أو معنى تشغيلي/محاسبي (مثل تأكيد دفع مورد أو ترحيل فاتورة أو استلام بضاعة) | ليس `posting_operation` (`POST`/`REVERSAL`/`ADJUSTMENT`) ولا `PostingGroup` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **2** | **`Source Document`** | السجل/المستند التجاري الذي يحمل بيانات الواقعة (`PurchaseInvoice`, `GRN`, `SalesInvoice`, `SupplierPayment`, إلخ) مع `(source_doc_type, source_doc_id)` | ليس قيداً محاسبياً وقد ينتج `0` أو `1` أو `N` مجموعة ترحيل | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **3** | **`Posting Operation`** | نوع العملية المحاسبية المنفَّذة على مستوى الترحيل: **`POST`**، **`REVERSAL`**، أو **`ADJUSTMENT`** | ليس اسم الحدث التجاري، ولا يُدمج معه في عمود واحد | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **4** | **`Posting Group`** | وحدة القيد المزدوج الذرية والمتوازنة (`Total Debit == Total Credit`)، تُعد وحدة عدم التعديل والعكس | ليس المستند المصدر ولا مفتاح `idempotency` ولا سطراً مفرداً | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **5** | **`Posting Entry`** | سطر واحد (`Debit` أو `Credit`) على حساب واحد داخل `Posting Group` محددة وبمبلغ موجب | ليس مجموعة ترحيل مستقلة ولا يقبل التعديل/الحذف بعد الترحيل | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **6** | **`Reversal`** | مجموعة ترحيل مستقلة (`posting_operation = REVERSAL`) تعكس الأثر المحاسبي الكامل لمجموعة ترحيل أصلية محددة مع الإشارة الصريحة إليها | ليس تعديلاً/حذفاً للمجموعة الأصلية، وليس `ADJUSTMENT` جزئياً تلقائياً | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **7** | **`Idempotency Identity`** | هوية طلب منطقي (`idempotency_key` + `payload_sha256` + نطاق الطلب) لمنع تكرار التنفيذ عند إعادة الإرسال | ليس بديلاً عن `posting_group_id` ولا يغني عن قيد التفرّد الدلالي | `HISTORICALLY_PARTIAL` (`D28`) + `PROPOSED_BY_ENGINEERING` |
| **8** | **`External Operation / External Payment State`** | دورة حياة الأثر الخارجي مع النقد/البنك/المحفظة (`Outbox` بالحالات السبع) | ليست حالة الفاتورة ولا `PostingGroup` ولا إغلاق الوردية/التطبيق/الفترة | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-11`) + `HISTORICALLY_PARTIAL` (`C-54-R`) |

---

## 4. Business Event Model (`source_event_type`)

- يصف `source_event_type` **الحدث التجاري الذي وقع فعلياً** في المجال.
- **أمثلة توضيحية (للتدقيق قبل التثبيت النهائي — `PROPOSED_BY_ENGINEERING`):**
  - `GOODS_RECEIVED` *(عند قبول `GRN` بتكلفة مؤيدة؛ لا يُولّد قيداً في حالة `PENDING_VALUATION` حتى تتحدد سياستها في `OOD-18`)*
  - `PURCHASE_INVOICE_CONFIRMED` *(المسودة القديمة `ACCOUNTING_POSTING_SPEC.md:66` تستخدم `PURCHASE_INVOICE_POST` — يجب توحيد التسمية ضمن `OOD-15`)*
  - `SUPPLIER_PAYMENT_CONFIRMED` *(بعد تحقق `SUCCEEDED` بدليل خارجي فقط؛ يظهر بالاسم نفسه في `ACCOUNTING_POSTING_SPEC.md:66`)*
  - `SUPPLIER_PAYMENT_ALLOCATED` / `SUPPLIER_ADVANCE_REFUNDED`
  - `SALES_INVOICE_POSTED`
  - `CUSTOMER_REFUND_CONFIRMED`
  - `SALES_RETURN_INSPECTED` *(بعد الفحص من الحجر وفق `UFD-06`)*
  - `COST_REVALUATION_RECORDED` *(تعديل تكلفة لاحق عبر طبقة مستقلة — `UFD-05`/`UFD-06`)*
  - `SUPPLIER_CREDIT_NOTE_CLASSIFIED` / `SUPPLIER_CREDIT_NOTE_ALLOCATED`
- **قاعدة صارمة:** **لا** توضع القيم `POST` أو `REVERSAL` أو `ADJUSTMENT` داخل `source_event_type`، و**لا** تُستخدم قيمة واحدة لتعبئة `source_event_type` و`posting_operation` معاً.
- **الحالة:** قائمة القيم النهائية لـ `source_event_type` وتغطيتها لكل حدث تجاري = `OPEN_OWNER_DECISION` (تُثبَّت عند مراجعة مواصفات كل وحدة تجارية).

---

## 5. Source Document Identity

- يُعرَّف كل مستند مصدر بزوج `(source_doc_type, source_doc_id)` غير فارغين وغير قابلين للـ `NULL`.
- **العلاقة بين المستند المصدر ومجموعات الترحيل (`OWNER_SELECTED_BY_DELEGATED_AUTHORITY`):**
  - **مسموح:** ارتباط المستند الواحد بـ **`0` مجموعة ترحيل** (مثل مسودة `DRAFT`، أو `PREPARED`/`UNKNOWN_OUTCOME`، أو `GRN` بحالة `PENDING_VALUATION`).
  - **مسموح:** ارتباط المستند الواحد بـ **`1` أو `N` مجموعة ترحيل** متى وُجد سبب تجاري ومحاسبي مشروع (مثل: ترحيل `POST` ثم `REVERSAL`، أو عدة أحداث تجارية منفصلة على المستند نفسه كدفعات/تخصيصات/تعديلات إعادة تقييم متعددة `ADJUSTMENT`).
  - **ممنوع:** فرض **`UNIQUE(source_doc_type, source_doc_id)`** لأنه يكسر العمليات المشروعة (`REVERSAL` و`ADJUSTMENT` والأحداث المتعددة على المستند نفسه).
- **بديل المستند بعد العكس (`SUPERSEDING_DOCUMENTS_SPEC.md` — `PROPOSED_BY_ENGINEERING`):** الروابط `supersedes_doc_id` و`root_doc_id` تنتمي إلى **هوية سلسلة المستندات** (`Source Document Lineage`) وليس إلى `root_posting_group_id`! يُمنع الخلط بين `root_doc_id` و`root_posting_group_id`.

---

## 6. Posting Operation Model (`posting_operation`)

القيم الموحّدة المسموحة (مفصولة كلياً عن `source_event_type`):

| القيمة | الغرض المحاسبي | علاقتها بالأصل | المرجع |
|---|---|---|---|
| **`POST`** | الترحيل الأصلي الأول لحدث تجاري محدد على مستند مصدر | تنشئ جذراً جديداً (`reversal_of_group_id = NULL`؛ `root_posting_group_id = posting_group_id`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **`REVERSAL`** | عكس الأثر المحاسبي الكامل لمجموعة ترحيل أصلية واحدة | تشترط `reversal_of_group_id` يشير إلى مجموعة `POST` أو `ADJUSTMENT` أصلية لم تُعكس من قبل | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **`ADJUSTMENT`** | ترحيل تعديل محاسبي مستقل (مثل فرق إعادة تقييم تكلفة أو تصحيح مصرح به بمستند) | **ليس** `REVERSAL` جزئياً تلقائياً؛ يمكن أن يرتبط بمرجع مستند/طبقة/حدث مستقل دون تعديل الأصل | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |

> **منع الدمج:** قد يكون لكل `source_event_type` عملية `POST` أو `REVERSAL` أو `ADJUSTMENT` بحسب السياق المحاسبي؛ لذا لا يُستنتج أحدهما من الآخر بالتخمين.

---

## 7. Posting Group Identity (مفاهيم الهوية الـ `12` وتقييمها)

> **تحفظ معماري:** القائمة أدناه **تقييم مفاهيمي فقط** — لا يُفترض أن جميع العناصر الـ `12` ستصبح أعمدة مستقلة في جدول واحد قبل دراسة العلاقات والأداء والتطبيع عند تصميم قاعدة البيانات.

| المفهوم / الحقل المرشح | الدور المفاهيمي | ضروري في التصميم المفاهيمي؟ | ملاحظات / مستوى السلطة |
|---|---|---|---|
| `posting_group_id` | المعرّف الفريد غير القابل للتعديل لمجموعة الترحيل | نعم (أساسي) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| `source_doc_type` | نوع المستند المصدر | نعم (مع التحقق في المحرك لأن FK متعدد الأشكال غير متاح مباشرة في SQLite) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| `source_doc_id` | معرّف المستند المصدر | نعم (غير فارغ و`NOT NULL`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| `source_event_type` | نوع الحدث التجاري الذي أدى للترحيل | نعم (مفصول عن `posting_operation`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| `posting_operation` | نوع العملية المحاسبية (`POST`/`REVERSAL`/`ADJUSTMENT`) | نعم (مفصول عن `source_event_type`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| `posting_seq` | تسلسل التمييز بين عدة مجموعات ترحيل مشروعة للمركّب الدلالي نفسه | نعم (يشتقه المحرك داخلياً) | `PROPOSED_BY_ENGINEERING` (انظر §8) |
| `root_posting_group_id` | جذر سلسلة الترحيل (يساوي `posting_group_id` للأصل وللعكس يساوي جذر الأصل) | مفيد للتدقيق ومنع سلاسل العكس | `PROPOSED_BY_ENGINEERING` (منفصل عن `root_doc_id`) |
| `reversal_of_group_id` | إشارة صريحة للمجموعة الأصلية التي تعكسها مجموعة `REVERSAL` (و`NULL` لغيرها) | نعم (يحل محل التسمية القديمة `reversal_of_id`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (الاسم الموحّد) |
| `occurred_at` | وقت وقوع الحدث التجاري فعلياً في الواقع | نعم — مفصول عن باقي الطوابع (`RD-INV-01`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| `recorded_at` | وقت إدخال/تسجيل السجل في التطبيق | نعم — مفصول (`RD-INV-01`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| `posted_at` | وقت اعتماد وترحيل مجموعة القيد فعلياً في الدفتر | نعم — مفصول (`RD-INV-01`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| `accounting_date` | التاريخ المحاسبي/الفترة التي يُقيَّد فيها الأثر المالي | نعم — قد يختلف عن `occurred_at` عند التأخر أو إغلاق الفترة (`UFD-06`, `RD-INV-01`) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (سياسة الفترات `OOD-09`) |

---

## 8. Posting Sequence (`posting_seq`) ومنع التكرار الدلالي

- **المبدأ (`PROPOSED_BY_ENGINEERING`):** المفتاح الدلالي الموحّد للترحيل **ليس** `(source_doc_type, source_doc_id)` بل المرشّح الرباعي/الخماسي:
  `(source_doc_type, source_doc_id, source_event_type, posting_operation, posting_seq)` مع فرض `NOT NULL` على كل مكوّناته *(تُستثنى أي حقول اختيارية من مفاتيح `UNIQUE` لتفادي سلوك SQLite `NULL != NULL`)*.
- **سلوك `posting_seq` (يشتقه محرك الترحيل داخلياً — لا يُقبل من المستدعي):**
  - لـ `POST`: **`posting_seq = 1`** للحدث التجاري الواحد (`source_event_type`) على المستند الواحد.
    - *تأكيد مهم:* إذا وقع **حدث تجاري ثانٍ مشروع** مختلف (`source_event_type` آخر) على المستند نفسه، يكون له قيده الخاص (`posting_seq = 1` لذلك الحدث) دون تعارض!
  - لـ `REVERSAL`: **`posting_seq = 1`** لكل `reversal_of_group_id` (مجموعة أصلية تُعكس مرة واحدة فقط).
  - لـ `ADJUSTMENT`: **`posting_seq = MAX(seq) + 1`** داخل معاملة تسلسلية (`D23`) لكل تعديل مستقل مشروع على نفس `(source_doc_type, source_doc_id, source_event_type, 'ADJUSTMENT')`.
- **الحالة:** الآلية المحددة لاشتقاق `posting_seq` وقفل `BEGIN IMMEDIATE` هي **`PROPOSED_BY_ENGINEERING`** (تُراجع عند إغلاق `D23`/`OOD-12` واختبارات `API 29`).

---

## 9. Reversal Model (قواعد العكس المحاسبي)

القواعد الحاكمة (`OWNER_SELECTED_BY_DELEGATED_AUTHORITY` + `PROPOSED_BY_ENGINEERING` للتفصيل الهيكلي):

1. **العكس لمجموعة ترحيل أصلية فقط:** يجوز عكس مجموعة `POST` أو `ADJUSTMENT` أصلية حالتها `POSTED` و`reversal_of_group_id IS NULL`.
2. **الإشارة الصريحة:** تحمل مجموعة العكس `posting_operation = REVERSAL` و`reversal_of_group_id = <id_of_original_group>`.
3. **منع تعديل الأصل:** تبقى المجموعة الأصلية وقيودها `append-only` بلا أي `UPDATE` أو `DELETE`.
4. **منع العكس المزدوج:** لا تُعكس نفس المجموعة الأصلية مرتين (`UNIQUE(reversal_of_group_id)` كمفهوم تصميمي).
5. **منع عكس العكس:** يُحظر عكس مجموعة `REVERSAL` (`reversal_of_group_id IS NOT NULL`) باعتباره عملية عكس عادية (`REVERSAL_OF_REVERSAL_FORBIDDEN`). إن كان الإلغاء نفسه خطأً، يُنشأ **مستند/تعديل تصحيحي مستقل** (`SUPERSEDING_DOCUMENTS_SPEC.md` — `PROPOSED_BY_ENGINEERING`)، ولا يُلغى القيد العكسي مباشرة.
6. **علاقة `root_posting_group_id`:**
   - للمجموعة الأصلية (`G1`): `G1.reversal_of_group_id = NULL`، `G1.root_posting_group_id = G1.posting_group_id`.
   - لمجموعة العكس (`G2`): `G2.reversal_of_group_id = G1.posting_group_id`، `G2.root_posting_group_id = G1.root_posting_group_id`.
   - يُمنع ربط عكس بجذر غير مطابق لأصله.
7. **التوازن الكامل:** تعكس `G2` جميع سطور `G1` بقلب `DEBIT ↔ CREDIT` بحيث `Total Debit == Total Credit`، ويكون صافي الأثر على كل حساب `0`.
8. **حفظ المصدر والمرجع التاريخي:** تحتفظ `G2` بربط واضح بمصدر العملية الأصلية (`source_doc_type`, `source_doc_id`, والحدث الأصلي/حدث العكس، وسبب العكس والمنفّذ).
9. **الفترات المالية المغلقة:** لا تُعاد فتح فترة مغلقة تلقائياً. يُرحَّل العكس في **فترة مالية مفتوحة** بـ `accounting_date` تابع للفترة المفتوحة مع مرجع صريح للمجموعة والفترة الأصليتين (`UFD-06`؛ تفاصيل الفترات مفتوحة في `OOD-09`).
10. **الفصل عن `ADJUSTMENT`:** لا يُفترض أن كل `ADJUSTMENT` هو `REVERSAL` جزئي، ولا يُدمج المفهومان.

---

## 10. Idempotency Model (مراجعة `D28` وقواعد منع التكرار)

- **المرجع التاريخي (`HISTORICALLY_PARTIAL`):** الملخص المتاح لـ `D28` هو فقط: **`SHA-256 canonical payload idempotency`**. جميع قواعد `canonicalization` والاحتفاظ والرد أدناه هي **`PROPOSED_BY_ENGINEERING` / `OPEN_OWNER_DECISION`** وليست منسوبة لنص `D28` الأصلي.

| السؤال المطلوب توثيقه | التوجيه المقترح (`PROPOSED_BY_ENGINEERING` ما لم يُذكر غير ذلك) | الحالة |
|---|---|---|
| **ما هو نطاق `idempotency`؟** | يُقيَّد بمجموعة `(tenant/pharmacy_scope [جهاز واحد], operation_name, idempotency_key)` مع حفظ السجل **مستقلاً عن `PostingGroup`** حتى يشمل العمليات التي تنتج `0` قيد (`PREPARED`/`FAILED`/`CANCELLED`). | `PROPOSED_BY_ENGINEERING` |
| **كيف تُحدَّد العملية المنطقية نفسها؟** | عبر اقتران **`idempotency_key`** (للإعادة التقنية لنفس الطلب) + **المفتاح الدلالي** `(source_doc_type, source_doc_id, source_event_type, posting_operation, posting_seq)` (لمنع تكرار العملية بمفتاحين مختلفين!). | `PROPOSED_BY_ENGINEERING` |
| **كيف يُنشأ `canonical payload`؟** | تمثيل نصي حتمي بترميز `UTF-8` مع إصدار صيغة (`canonical_schema_version`) يحسب منه `SHA-256`. **التفاصيل الدقيقة غير مستعادة من `D28`.** | `OPEN_OWNER_DECISION` (`OOD-12`) |
| **اختلاف ترتيب الحقول؟** | ترتيب المفاتيح تصاعدياً (`lexicographical UTF-8 key ordering`) وإزالة المسافات الزائدة؛ مع قواعد صريحة لترتيب القوائم/الأسطر (مثل `line_no ASC` أو معرّف مستقر). | `PROPOSED_BY_ENGINEERING` |
| **القيم `null` والحقول الاختيارية؟** | تمييز حتمي: إما تضمين كل مفتاح اختياري بقيمته `null` أو استبعاد كل مفتاح غائب — **بإصدار ثابت واحد** لا يتغير داخل نفس النسخة؛ وتوثيق قاعدة `schema_version` عند إضافة حقول جديدة. | `OPEN_OWNER_DECISION` (`OOD-12`) |
| **تمثيل `IQD` والمبالغ؟** | أعداد صحيحة دقيقة بوحدة الفلس (`minor units`, `money_scale = 1000`) ممثلة كنص عشري قياسي بلا فواصل آلاف ولا أصفار عشرية ولا `Float`/`Double` (`UFD-01`). | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (الدقة) + `PROPOSED_BY_ENGINEERING` (التمثيل النصي) |
| **اختلاف التوقيت والتواريخ؟** | استبعاد الطوابع المتولدة لحظة المحاولة (`recorded_at`/`posted_at`/وقت إعادة الإرسال) من حمولة البصمة أو تثبيتها حسب `occurred_at` و`accounting_date` بصيغة `ISO-8601 UTC` / `YYYY-MM-DD` ثابتة. | `OPEN_OWNER_DECISION` (`OOD-12`) |
| **إعادة الطلب نفسه (نفس المفتاح + نفس `payload_sha256`)؟** | يُعاد **نفس النتيجة الأصلية المسجّلة** (`idempotent replay`) دون إنشاء `PostingGroup` أو `InventoryMovement` أو أثر خارجي جديد. | `PROPOSED_BY_ENGINEERING` |
| **نفس المفتاح + `payload` مختلف؟** | **رفض صارم** (`IDEMPOTENCY_PAYLOAD_MISMATCH`) وتسجيل مخالفة تدقيقية دون تعديل النتيجة الأصلية. | `PROPOSED_BY_ENGINEERING` |
| **منع تكرار `Posting Group` بمفتاحين مختلفين؟** | عبر قيد التفرّد الدلالي على `(source_doc_type, source_doc_id, source_event_type, posting_operation, posting_seq)` داخل معاملة ذرية واحدة مع إدراج سجل `idempotency`. | `PROPOSED_BY_ENGINEERING` |
| **التفاعل مع `REVERSAL` و`ADJUSTMENT`؟** | كل عملية `REVERSAL` أو `ADJUSTMENT` تحمل **`idempotency_key` مستقل** خاصاً بها (لا تعيد استخدام مفتاح `POST` الأصلي!). | `PROPOSED_BY_ENGINEERING` |
| **العمليات المتزامنة بالمفتاح نفسه؟** | حجز المفتاح ذرياً في بداية المعاملة (`D23` / `SQLite BEGIN IMMEDIATE` أو قيد `UNIQUE`)؛ إحدى المحاولتين تفوز وتنفذ، والأخرى تنتظر ثم تقرأ النتيجة نفسها (أو تفشل بـ `MISMATCH` إن اختلف `payload`). | `HISTORICALLY_PARTIAL` (`D23`) + `PROPOSED_BY_ENGINEERING` + `OOD-11`/`OOD-12` |

> **تحذير:** مجرد استخدام `SHA-256` **لا يحل** ترتيب الحقول، ولا تضمين `null`، ولا تطبيع النصوص (`Unicode NFC`)، ولا الطوابع الزمنية، ولا التزامن، ولا التوافق عند ترقية الإصدار، ولا سياسة الاحتفاظ بالمفاتيح.

---

## 11. Inventory Movement Relationship (`D-ADD-02`)

- **الأمانة التاريخية:** النص التاريخي الكامل لقرار **`D-ADD-02`** غير مستعاد (`HISTORICALLY_PARTIAL` / `NOT_RECOVERED` للنص الأصلي).
- **التوجيه التصميمي المعروف والمحفوظ (`OWNER_SELECTED_BY_DELEGATED_AUTHORITY`):**
  - **مجموعة الترحيل الواحدة (`PostingGroup`) يمكن أن ترتبط بـ `0..N` حركات مخزون (`InventoryMovement`).**
  - **كل حركة مخزون (`InventoryMovement`) ترتبط بمجموعة ترحيل واحدة فقط (`1` — لا `0` للحركات ذات الأثر المالي ولا `>1`).**
- **أمثلة تحليلية (دون اختراع علاقات إضافية):**
  - **حالات `0` حركة مخزون (`0`):** سداد دفعة/سلفة مورد، تخصيص دفعة لفاتورة، إقفال فرق تقريب أو عجز صندوق، إشعار دائن سعري فقط بلا حركة كمية، أو إعادة تقييم تكلفة صافية على رصيد.
  - **حالات `1..N` حركة مخزون (`N`):** فاتورة بيع تحتوي عدة أصناف/دفعات `FEFO`، استلام `GRN` متعدد الأسطر، مرتجع عميل يعيد أصنافاً متعددة إلى الحجر، أو تحويل كميات موثق بين حالات المخزون (`B18-DEC-07`).
- **قابلية التتبع:** كل `InventoryMovement` تحمل مرجعاً لمستند مصدرها (`source_doc_type`, `source_doc_id` / السطر) ومجموعة ترحيلها (`posting_group_id`). *ملاحظة: حالة حركة الكمية الفيزيائية غير المالية قبل التقييم (`PENDING_VALUATION`) مرتبطة بالسياسة المفتوحة `OOD-18`.*

---

## 12. External Payment Interaction (`UFD-11` & `C-54-R`)

**الفصل الإلزامي بين 6 دورات حياة مستقلة (لا تُدمج أبداً):**
1. **دورة حياة الدفع الخارجي (`External Payment Outbox`)** — الحالات السبع أدناه.
2. **دورة حياة الفاتورة** (`DRAFT`, `POSTED`, `REVERSED`, حالة السداد المشتقة من التخصيصات).
3. **دورة حياة مجموعة الترحيل** (لا توجد قبل التأكيد؛ `POSTED` ثم غير قابلة للتعديل، وعند الإلغاء `REVERSAL` مستقل).
4. **إغلاق الوردية (`Shift Close`)** — يمنع الإغلاق الصامت فوق عملية `PREPARED`/`UNKNOWN_OUTCOME`/`NEEDS_RECONCILIATION` (أو تصعيد موقّع وفق السياسة).
5. **إغلاق التطبيق أو انهياره (`App Close / Crash`)** — عند الاستئناف: تبقى `PREPARED` قابلة للاستئناف أو الإلغاء الصريح، وتتحول كل `EXECUTING` غير مكتملة فوراً إلى `UNKNOWN_OUTCOME`.
6. **إغلاق الفترة المحاسبية (`Accounting Period Close`)** — مستقل كلياً (`OOD-09`).

**الحالات السبع المختارة (`OWNER_SELECTED_BY_DELEGATED_AUTHORITY` — `UFD-11`):**
- `PREPARED` ← محفوظة محلياً قبل أي أثر خارجي (`0` قيد GL؛ يمكن استئنافها أو إلغاؤها صراحةً `CANCELLED`).
- `EXECUTING` ← بدأ الإرسال/التسليم الخارجي (`0` قيد GL؛ عند الانهيار أو الغموض تتحول إلى `UNKNOWN_OUTCOME`).
- `SUCCEEDED` ← تأكّد التنفيذ بدليل خارجي موثق (`proof_ref` + `external_tx_id`) ← عندها فقط يُنشأ `PostingGroup` ذرياً.
- `FAILED` ← تأكّد بدليل قاطع عدم وقوع خصم خارجي (`0` قيد GL؛ **أي محاولة جديدة تكون نية `PREPARED` جديدة بـ `intent_id` و`idempotency_key` جديدين** للحفاظ على `append-only`!).
- `UNKNOWN_OUTCOME` ← نتيجة غير واضحة (**ليست فشلاً مؤكداً ولا نجاحاً مؤكداً**؛ يُحظر `auto-retry` ويُحظر `CANCELLED`).
- `NEEDS_RECONCILIATION` ← معلّقة بانتظار استعلام/مطابقة كشف أو إيصال (`0` قيد GL؛ يُحظر الإرسال العشوائي أو الإلغاء الصامت).
- `CANCELLED` ← ملغاة صراحةً من `PREPARED` فقط **قبل** بدء التنفيذ الخارجي.

**قيود عدم الادعاء:** يُمنع الترحيل لمجرد إرسال الطلب، ويُمنع إعادة الإرسال العشوائي، و**لا يُدَّعى ضمان `exactly-once`** في غياب دعم صريح من مزود الدفع الخارجي.

---

## 13. Accounting Period Interaction (التفاعل مع الفترة المحاسبية)

- يُفصل `accounting_date` عن `occurred_at` و`recorded_at` و`posted_at` (`RD-INV-01`).
- **فترة مفتوحة:** يُقبل الترحيل إذا كان `accounting_date` داخل فترة محاسبية مفتوحة (ومع `CashSession` مفتوحة للعمليات النقدية في الدرج فقط — **الوردية ≠ الفترة المحاسبية!**).
- **فترة مغلقة:** يُمنع الترحيل أو تعديل أي تاريخ في فترة مغلقة، و**لا تُعاد فتح الفترة تلقائياً**. يُرحَّل أي `REVERSAL` أو `ADJUSTMENT` متأخر في **فترة مفتوحة** بـ `accounting_date` جديد مع مرجع صريح للأصل والفترة الأصلية (`UFD-06`).
- **فجوة قائمة (`OPEN_OWNER_DECISION`):** لا توجد مواصفة كاملة في المستودع لـ `AccountingPeriod` / `FiscalPeriod` بعد (**`OOD-09`**).

---

## 14. Invariants (الثوابت المفاهيمية الموحّدة)

| ID | الثابت | مستوى السلطة |
|---|---|---|
| **`PID-INV-01`** | لا يُخلط `source_event_type` مع `posting_operation` (`POST`/`REVERSAL`/`ADJUSTMENT`) في حقل واحد أو قيمة واحدة | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **`PID-INV-02`** | لكل `PostingGroup` مرحَّلة: `Total Debit == Total Credit`، وكل سطر `Posting Entry` بمبلغ موجب `> 0` وحساب مسموح به في `CANONICAL_CHART_OF_ACCOUNTS.md` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **`PID-INV-03`** | القيود والمجموعات المرحَّلة `append-only` (ممنوع `UPDATE`/`DELETE` المباشر) | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **`PID-INV-04`** | لا يُفرض `UNIQUE(source_doc_type, source_doc_id)` على مستوى المستند المصدر؛ التفرّد يكون على العملية الدلالية والـ `posting_seq` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **`PID-INV-05`** | مجموعة `REVERSAL` تعكس مجموعة أصلية واحدة فقط (`reversal_of_group_id IS NOT NULL`)، ولا تُعكس مجموعة مرتين، ولا يُعكس قيد عكسي كعكس عادي | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` + `PROPOSED_BY_ENGINEERING` |
| **`PID-INV-06`** | كل `InventoryMovement` ذات أثر مالي مرتبطة بـ `PostingGroup` واحدة فقط؛ وكل `PostingGroup` ترتبط بـ `0..N` حركات مخزون (`D-ADD-02` المبدأ المعروف) | `HISTORICALLY_PARTIAL` / `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` |
| **`PID-INV-07`** | `Idempotency Identity` منفصلة عن `PostingGroup`؛ إعادة نفس المفتاح بنفس البصمة تُعيد النتيجة الأصلية، ومع بصمة مختلفة تُرفض (`IDEMPOTENCY_PAYLOAD_MISMATCH`) | `HISTORICALLY_PARTIAL` (`D28`) + `PROPOSED_BY_ENGINEERING` |
| **`PID-INV-08`** | لا يُنشأ `PostingGroup` لعملية دفع خارجية قبل وصولها إلى `SUCCEEDED` بدليل موثق؛ ويُحظر `auto-retry` و`CANCELLED` من `UNKNOWN_OUTCOME`/`NEEDS_RECONCILIATION` | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-11`) |
| **`PID-INV-09`** | لا `PostingGroup` بتاريخ `accounting_date` في فترة مغلقة، ولا إعادة فتح تلقائية للفترة | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`UFD-06`, `OOD-09`) |
| **`PID-INV-10`** | الطوابع `occurred_at` و`recorded_at` و`posted_at` و`accounting_date` مفصولة الدلالة ولا يُعدَّل تاريخ حركة مرحلة لتصحيح خطأ | `OWNER_SELECTED_BY_DELEGATED_AUTHORITY` (`RD-INV-01`) |

---

## 15. Failure, Recovery Scenarios & 12 Analytical Test Scenarios (`PROPOSED_NOT_EXECUTED`)

> **تنبيه أمانة:** جميع السيناريوهات الـ `12` أدناه **مواصفات تحقق تحليلية مقترحة فقط — لم تُنفَّذ ولم يُدَّعَ اجتيازها.**

| # | السيناريو المقترح | السلوك المتوقع تصميمياً | الحالة |
|---|---|---|---|
| **T-PID-01** | **إعادة `POST` لنفس العملية** (نفس `idempotency_key` + نفس `payload_sha256`) | إعادة النتيجة الأصلية نفسها؛ `0` مجموعة ترحيل إضافية و`0` حركة مخزون إضافية | `PROPOSED_NOT_EXECUTED` |
| **T-PID-02** | **`POST` بمفتاح `idempotency` نفسه و`payload` مختلف** | رفض صريح (`IDEMPOTENCY_PAYLOAD_MISMATCH`) وبقاء السجل الأصلي سليماً | `PROPOSED_NOT_EXECUTED` |
| **T-PID-03** | **عمليتان مشروعتان على المستند المصدر نفسه** (مثال: `POST` أصلي ثم `ADJUSTMENT` أو حدث تجاري ثانٍ مختلف) | قبول كلتيهما دون تعارض لأن `UNIQUE(source_doc_type, source_doc_id)` غير مفروض | `PROPOSED_NOT_EXECUTED` |
| **T-PID-04** | **محاولتا `POST` متزامنتان للعملية نفسها** (بنفس المفتاح أو بمفتاحين مختلفين) | نجاح واحدة فقط؛ الثانية إما تعيد نفس النتيجة (نفس المفتاح) أو تُرفض بالقيد الدلالي (مفتاح مختلف) (`D23`/`API 29`) | `PROPOSED_NOT_EXECUTED` |
| **T-PID-05** | **عكس مجموعة مرتين** (`G2 → G1` ثم `G3 → G1`) | قبول `G2` المتوازنة ورفض `G3` (`ALREADY_REVERSED` / تفرّد `reversal_of_group_id`) | `PROPOSED_NOT_EXECUTED` |
| **T-PID-06** | **محاولة عكس مجموعة عكسية** (`G4 → G2` حيث `G2` تعكس `G1`) | رفض صريح (`REVERSAL_OF_REVERSAL_FORBIDDEN`) مع التوجيه لمستند/تعديل تصحيحي مستقل | `PROPOSED_NOT_EXECUTED` |
| **T-PID-07** | **`ADJUSTMENT` مستقل** (مثل فرق فاتورة متأخرة أو تعديل إعادة تقييم ثانٍ) | إنشاء مجموعة `posting_operation = ADJUSTMENT` بـ `posting_seq` متسلسل من المحرك و`reversal_of_group_id = NULL` دون لمس `POST` الأصلية | `PROPOSED_NOT_EXECUTED` |
| **T-PID-08** | **عملية بلا `Inventory Movements`** (`0` حركة — مثل سلفة `1310` أو تخصيص `2110`) | إنشاء `PostingGroup` متوازنة ومرتبطة بـ `0` حركة مخزون | `PROPOSED_NOT_EXECUTED` |
| **T-PID-09** | **عملية ذات عدة `Inventory Movements`** (`N` حركات — مثل بيع متعدد الدفعات `FEFO`) | إنشاء `PostingGroup` واحدة متوازنة؛ وكل حركة مخزون تحمل `posting_group_id` نفسه وتُتتبع لمصدرها | `PROPOSED_NOT_EXECUTED` |
| **T-PID-10** | **انهيار التطبيق بعد إرسال طلب الدفع وقبل حفظ النتيجة** | ترقية `EXECUTING → UNKNOWN_OUTCOME` عند الإقلاع؛ `0` قيد GL؛ `0` `auto-retry`؛ حظر الإلغاء | `PROPOSED_NOT_EXECUTED` |
| **T-PID-11** | **`UNKNOWN_OUTCOME` مع نتيجة غير قابلة للتحقق فوراً** | الانتقال إلى `NEEDS_RECONCILIATION`؛ منع الإغلاق الصامت للوردية؛ `0` إعادة إرسال عشوائية حتى توفر الدليل | `PROPOSED_NOT_EXECUTED` |
| **T-PID-12** | **عملية متأخرة (`REVERSAL` أو `ADJUSTMENT`) بعد إغلاق الفترة** | رفض أي ترحيل بـ `accounting_date` في الفترة المغلقة؛ الترحيل في فترة مفتوحة بمرجع الأصل دون إعادة فتح تلقائية | `PROPOSED_NOT_EXECUTED` |

---

## 16. Conflict Audit Table (تدقيق التعارضات في المواصفات النشطة)

| # | الملف | السطر / الموضع | المشكلة المكتشفة (الفئات 1–10) | التوصية | الحالة |
|---|---|---|---|---|---|
| **C-PID-01** | `IDEMPOTENCY_REVERSAL_REMEDIATION.md` | `L32, L37–L38, L40` | **(1+2)** يقيّد `event_type` بالقيم `('POST','REVERSAL','ADJUSTMENT')` (عمليات ترحيل لا أحداث تجارية) | فصل `source_event_type` عن `posting_operation` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **C-PID-02** | `ACCOUNTING_POSTING_SPEC.md` | `L22, L66` | **(1+2)** يستخدم `event_type` لمزيج من الأحداث (`PURCHASE_INVOICE_POST`, `SUPPLIER_PAYMENT_CONFIRMED`) والعملية (`REVERSAL`) | توحيد `source_event_type` (مثلاً `PURCHASE_INVOICE_CONFIRMED`) وفصل `posting_operation` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **C-PID-03** | `FINANCIAL_INVARIANTS.md` & `EDGE_CASE_TEST_MATRIX.md` | `INV-A05 (L46)`، `ET-A05 (L55)` | **(1+3)** يفترض قيد `UNIQUE(source_doc_type, source_doc_id, event_type, posting_seq)` بحقل `event_type` مدمج | تحديث الصيغة للفصل بين `source_event_type` و`posting_operation` وعدم فرض تفرّد المستند المصدر | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **C-PID-04** | `IDEMPOTENCY_REVERSAL_REMEDIATION.md` | `L34` | **(6)** يضع `idempotency_key UNIQUE` مباشرة داخل كيان `PostingGroup` (`pg_hard`) | فصل `Idempotency Identity` عن `PostingGroup` لدعم عمليات `0` قيد وإعادة الطلبات | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **C-PID-05** | `ACCOUNTING_POSTING_SPEC.md`، `IDEMPOTENCY_REVERSAL_REMEDIATION.md`، `FINANCIAL_INVARIANTS.md`، `FINANCIAL_SCENARIO_REPLAY.md`، `FINANCIAL_EDGE_CASES.md`، `phase-b1.5/OWNER_DECISION_CATALOG.md` | `L23,74,76` / `L38,39,42` / `L47` / `L114` / `L127` / `L163` | **(4+5)** استخدام `reversal_of_id` بدلاً من `reversal_of_group_id` وغياب `root_posting_group_id` (مقابل `root_doc_id`) | توحيد `reversal_of_group_id` وإضافة مفهوم `root_posting_group_id` منفصلاً عن `root_doc_id` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **C-PID-06** | `SUPPLIER_PAYMENT_SPEC.md` *(نسخة `v1.1` قديمة)* | `L93` | **(7)** يذكر دورة دفع `PREPARED → CONFIRMED` فقط ويغفل الحالات السبع (`UNKNOWN_OUTCOME`...) | تحديث المواصفة وفق `UFD-11` و§12 | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **C-PID-07** | `ACCOUNTING_POSTING_SPEC.md`، `FINANCIAL_INVARIANTS.md`، `EDGE_CASE_TEST_MATRIX.md` | `L116` / `INV-P05 (L61)` / `ET-A10,A12 (L60,62)` | **(7)** حصر شرط إغلاق الوردية والانهيار في `PREPARED` دون `EXECUTING`/`UNKNOWN_OUTCOME`/`NEEDS_RECONCILIATION` | مواءمة النصوص مع آلة الحالات السبع وقرار `UFD-11` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **C-PID-08** | `EXTERNAL_PAYMENT_STATE_MACHINE.md` | `L23, L49` | **(7+8)** جدول الانتقالات يعرض `FAILED → PREPARED` دون التنصيص الصريح على سجل نية جديد (`new intent_id` + `new idempotency_key`)، والسطر `49` ما زال ينتظر `UFD-11` | توضيح أن الإعادة بعد `FAILED` تُنشئ سجل نية جديدة وتحديث إشارة `UFD-11` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **C-PID-09** | `FINANCIAL_DOMAIN_MODEL.md` | `L66, L77, L90` | **(7+9)** يخلط `POSTED / CONFIRMED` في خط حياة واحد (`L90`)، ولا يوثّق صراحةً `1 → 0..N` بين `PostingGroup` و`InventoryMovement` (`D-ADD-02`) | فصل دورات الحياة الست وتوثيق علاقة `D-ADD-02` مع إقرار فقدان النص الكامل | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |
| **C-PID-10** | `ACCOUNTING_POSTING_SPEC.md` | `L67` | **(8)** عبارة "فترة/وردية مفتوحة" تخلط بين `CashSession` و`AccountingPeriod` بلا مواصفة للفترات | الفصل التام وإبقاء مواصفة الفترات مفتوحة في `OOD-09` | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-09`, `OOD-15`) |
| **C-PID-11** | `IDEMPOTENCY_REVERSAL_REMEDIATION.md`، `FINANCIAL_SCENARIO_REPLAY.md` | `L20, L58` / `L101` | **(10)** الإشارة إلى تفاصيل `D23` (`BEGIN IMMEDIATE` قفل ذري) و`D28` دون وسمها `PROPOSED_BY_ENGINEERING` مع فقدان النص التاريخي | فصل الملخص التاريخي (`HISTORICALLY_PARTIAL`) عن المقترح الهندسي | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-12`, `OOD-15`) |
| **C-PID-12** | `phase-b1.5/OWNER_DECISION_CATALOG.md` | `L148–L158` (`B1-P11`)، `L186–L196` (`B1-P14`)، `L254–L260` (`B1-P19`) | **(1+7+10)** يجمع `B1-P11` بين `D28`/`D-ADD-02`/`T38` دون تفصيل علاقة `1→0..N` أو فصل `source_event_type`/`posting_operation`؛ كما يحيل لـ `UFD-11` كخيار غير معتمد | تحديثه في مرحلة توحيد `phase-b1.5/` (`OOD-15`) | `DOCUMENTED_OPEN_FOR_SPEC_SYNC` (`OOD-15`) |

---

## 17. Open Decisions, Conditions & Implementation Constraints

**قرارات مفتوحة / أدلة تاريخية مطلوبة (لا تُغلق بتوصية هندسية):**
- **`OOD-09`:** مواصفة `AccountingPeriod / FiscalPeriod Close` وتفاعلها مع `accounting_date`.
- **`OOD-11`:** التحقق الفعلي على جهاز **Android 10 / API 29** (بما يشمل `UNIQUE`، `Triggers`، `BEGIN IMMEDIATE`، وسلوك الاسترداد بعد الانهيار).
- **`OOD-12`:** قواعد **`D28` canonicalization** الدقيقة (الترتيب، `null`، `Unicode`، الطوابع الزمنية، الاحتفاظ، ترقية الإصدار) وتفاصيل طبقات التزامن **`D23`** و`T38`.
- **`OOD-13`:** النص التاريخي الكامل لـ `D23`، `D28`، `D-ADD-02`، و`C-54-R`.
- **`OOD-15`:** تنفيذ التحديث الفعلي لنصوص مسودات `phase-b1/` و`phase-b1.5/` لمعالجة التعارضات `C-PID-01..12`.
- **`OPEN_OWNER_DECISION`:** تثبيت القائمة النهائية لقيم `source_event_type` لكل وحدة تجارية، وقرار تعدد المجموعات ضمن الحدث نفسه إن استدعته حالة مستقبلية، واعتماد `root_posting_group_id` وإلزامية `posting_seq`.

**قيود التنفيذ:**
- يُمنع تعديل Kotlin أو Gradle أو Manifest أو Room Entities أو DAOs أو Schema JSON أو إنشاء SQL/DDL/Migrations في هذه المرحلة.
- يُمنع تعديل الأرشيفات التاريخية (`archive-v1/`, `archive-v1.1/`).
- **حالة `Schema Freeze`:** تبقى **`BLOCKED`**.

---

## 18. Versioning and Change Control (الإصدارات وضبط التغيير)

- **الإصدار الحالي:** `v1.0-canonical-draft` (`2026-12-20`).
- **قاعدة التغيير:** أي تعديل على فصل `source_event_type` عن `posting_operation`، أو قيود `Reversal`، أو `Idempotency`، أو علاقة `InventoryMovement` يتطلب:
  1. موافقة/تسجيلاً في [`../OWNER_DECISION_AUTHORITY_REGISTER.md`](../OWNER_DECISION_AUTHORITY_REGISTER.md) (مع التمييز الصريح بين `PROPOSED_BY_ENGINEERING` و`OWNER_SELECTED_BY_DELEGATED_AUTHORITY`).
  2. تحديث رقم الإصدار هنا وفحص الروابط والاتساق مع `CANONICAL_CHART_OF_ACCOUNTS.md`.
  3. **عدم تعديل الأرشيفات التاريخية** مطلقاً.
