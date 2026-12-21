# معالجة عدم التكرار وسلامة العكس (`IDEMPOTENCY_REVERSAL_REMEDIATION.md`)

- **المعرّف:** `AUD-05` (`RT-07`) | **المرحلة:** `Phase B1.4` | **الحالة:** **`PARTIALLY_CLOSED` (`SQLITE-HOST 3.40.1` منفَّذ `7/7` — `API 29` `UNVERIFIED` وينتظر `D28`/`D-ADD-02`)**
- **المراجع:** [`ACCOUNTING_POSTING_SPEC.md`](./ACCOUNTING_POSTING_SPEC.md) | [`SUPERSEDING_DOCUMENTS_SPEC.md`](./SUPERSEDING_DOCUMENTS_SPEC.md) | [`B1_4_VALIDATION_REPORT.md`](./B1_4_VALIDATION_REPORT.md)

---

## 1. المشكلة الأصلية والسبب الجذري
- أثبت اختبار `SQLite 3.40.1` في `Phase B1.3` قبول **`6` صفوف متعارضة** في جدول يحاكي قيد `v1.1` بسبب ثلاث ثغرات:
  1. السماح بـ **`posting_seq = NULL`** داخل `UNIQUE(source_doc_type, source_doc_id, event_type, posting_seq)` (في SQLite كل `NULL != NULL`!).
  2. السماح للمستدعي بتمرير `posting_seq` (مثل `1` ثم `2`) فيتجاوز التفرّد الدلالي رغم تطابق المصدر والحدث!
  3. الاعتماد على `UNIQUE(reversal_of_id)` وحده لا يمنع **عكس القيد المعكوس** (`G4 → G2 → G1`) ولا السلاسل متعددة المستويات!

---

## 2. الحل التصميمي — فصل حماية التطبيق عن حماية قاعدة البيانات (`PROPOSED`)

| الطبقة | ما تحميه تحديداً | ماذا يحدث لو فشلت الطبقة الأخرى؟ |
|---|---|---|
| **حماية التطبيق (`AccountingPostingEngine`)** | حساب `SHA-256 canonical payload` (`D28`)، اشتقاق **`posting_seq` داخلياً** (لا يُقبل من المستدعي!)، التحقق من صلاحية المستند والمصدر متعدد الأشكال، وحظر إعادة المحاولة التلقائية للـ `C-54-R`. | تمنع الأخطاء المنطقية قبل الوصول إلى القاعدة وتعيد النتيجة السابقة عند `retry` بنفس المفتاح والحمولة. |
| **حماية قاعدة البيانات (`Constraints` + `Triggers`)** | `NOT NULL`، `CHECK`، `UNIQUE`، و`BEFORE INSERT/UPDATE/DELETE Triggers` تفرض عدم التكرار وعدم عكس العكس وعدم التعديل **حتى لو استدعى مبرمج مستقبلي DAO مباشرةً متجاوزاً المحرك!** | **خط الدفاع الأخير** غير القابل للالتفاف. |

### 2.1 قاعدة `Root Reversal` (`PROPOSED`)
- لا يجوز عكس إلا **`Root Posting`** (أي قيد `reversal_of_id IS NULL` وحالته `POSTED`).
- يُمنع منعاً باتاً **العكس المباشر أو غير المباشر** لأي قيد `reversal_of_id IS NOT NULL` (`REVERSAL_OF_REVERSAL_FORBIDDEN`).
- إذا أُلغي قيد `G1` بـ `G2` ثم تبيّن أن الإلغاء نفسه خطأ: **لا يُعكس `G2`**؛ بل يُنشأ **مستند تجاري جديد `D2`** يشير عبر `supersedes_doc_id = D1` ([`SUPERSEDING_DOCUMENTS_SPEC.md`](./SUPERSEDING_DOCUMENTS_SPEC.md)).

### 2.2 القيود والـ `Triggers` المفاهيمية (تصميم مرجعي — ليس DDL منفذاً بعد!)
1. **إلزام `NOT NULL` لكل أعمدة التفرّد الدلالي:**
   - `source_doc_type TEXT NOT NULL CHECK(length(source_doc_type) > 0)`
   - `source_doc_id TEXT NOT NULL CHECK(length(source_doc_id) > 0)`
   - `event_type TEXT NOT NULL CHECK(event_type IN ('POST','REVERSAL','ADJUSTMENT'))`
   - `posting_seq INTEGER NOT NULL CHECK(posting_seq >= 1)`
   - `idempotency_key TEXT NOT NULL UNIQUE`
   - `UNIQUE(source_doc_type, source_doc_id, event_type, posting_seq)`
2. **التحكم بـ `posting_seq`:**
   - `CHECK(event_type != 'POST' OR posting_seq = 1)`
   - `CHECK((event_type = 'REVERSAL' AND reversal_of_id IS NOT NULL AND posting_seq = 1) OR (event_type != 'REVERSAL' AND reversal_of_id IS NULL))`
   - `reversal_of_id TEXT NULL UNIQUE REFERENCES pg_hard(id)`
   - للأحداث المتكررة المشروعة (`ADJUSTMENT` مثل دفعات إعادة تقييم متعددة): المحرك وحده يشتق `posting_seq = MAX(seq) + 1` داخل `BEGIN IMMEDIATE`.
3. **الـ `Triggers` الإلزامية:**
   - **`trg_no_reversal_of_reversal`** (`BEFORE INSERT WHEN NEW.reversal_of_id IS NOT NULL`): يرمي `RAISE(ABORT, 'REVERSAL_OF_REVERSAL_FORBIDDEN')` إذا كان الصف الهدف يملك `reversal_of_id IS NOT NULL`.
   - **`trg_pg_immutable_update`** / **`trg_pg_immutable_delete`**: يمنعان أي `UPDATE` أو `DELETE` على القيود المرحَّلة (`POSTING_GROUP_IMMUTABLE`).

---

## 3. نتائج الاختبار الفعلي (`SQLITE-HOST 3.40.1` — `7/7` ناجحة)
| الاختبار | النتيجة الفعلية |
|---|---|
| تكرار `POST` بنفس المصدر وبمفتاح `idempotency_key` مختلف (`K1` ثم `K2`) | **مرفوض** (`IntegrityError`) |
| تمرير `posting_seq = 2` لحدث `POST` | **مرفوض** (`CHECK constraint`) |
| تمرير `posting_seq = NULL` | **مرفوض** (`NOT NULL constraint`) |
| عكس مزدوج `G3 → G1` بعد `G2 → G1` | **مرفوض** (`UNIQUE(reversal_of_id)`) |
| عكس العكس `G4 → G2` (سلسلة متعددة المستويات) | **مرفوض** (`REVERSAL_OF_REVERSAL_FORBIDDEN`) |
| محاولة `UPDATE` على قيد مرحَّل | **مرفوض** (`POSTING_GROUP_IMMUTABLE`) |
| محاولة `DELETE` على قيد مرحَّل | **مرفوض** (`POSTING_GROUP_IMMUTABLE`) |

- **إعادة المحاولة بعد الانهيار:** داخل SQLite ذرية `BEGIN IMMEDIATE`؛ إذا انهار التطبيق قبل `COMMIT` لا يوجد أي أثر، وإذا انهار بعد `COMMIT` تعيد `D28` النتيجة السابقة (بنفس المفتاح والحمولة) أو يمنع القيد الدلالي `POST` المكرر (بمفتاح جديد!).
- **القيود المتبقية:** قواعد `canonical payload` لـ `D28` ونص `D-ADD-02` غير مستعادة، ودعم `Triggers` عبر `Room 2.7.0` على **Android 10 / API 29** لم يُختبر بعد (`UNVERIFIED`).
