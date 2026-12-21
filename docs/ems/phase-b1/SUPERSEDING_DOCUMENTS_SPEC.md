# مواصفة المستندات البديلة بعد العكس (`SUPERSEDING_DOCUMENTS_SPEC.md`)

- **المعرّف:** `AUD-07` (`RT-07`) | **المرحلة:** `Phase B1.4` | **الحالة:** **`PARTIALLY_CLOSED` (`SQLITE-HOST 3.40.1`: `4/4` حالات رفض + سلسلة `D1→D2→D3` سليمة — `API 29` `UNVERIFIED`)**
- **المراجع:** [`IDEMPOTENCY_REVERSAL_REMEDIATION.md`](./IDEMPOTENCY_REVERSAL_REMEDIATION.md) | [`ACCOUNTING_POSTING_SPEC.md`](./ACCOUNTING_POSTING_SPEC.md)

---

## 1. المشكلة الأصلية والسبب الجذري
- تمنع قاعدة `AUD-05` عكس القيد العكسي (`REVERSAL_OF_REVERSAL_FORBIDDEN`) وتوجّه المستخدم عند الخطأ لإنشاء **مستند تجاري جديد `D2`** بعد عكس `D1`.
- **الثغرة:** بلا رابط صريح **`supersedes_doc_id`** وقيد **منع التفرّع والدوران** وقيد **التحقق أن السابق `REVERSED`**، يمكن إنشاء `D2` مع بقاء `D1` نشطاً (مضاعفة الإيراد/المشتريات!) أو إنشاء بديلين `D2a` و`D2b` لنفس `D1` أو فقدان أثر التدقيق إلى المستند الأصلي `D1`.

---

## 2. الحل التصميمي (`PROPOSED`)

### 2.1 الحقول المفاهيمية الإلزامية على كل مستند تجاري قابل للترحيل
| الحقل | القيد المقترح | الغرض |
|---|---|---|
| `id` | `TEXT PK NOT NULL` | معرّف المستند الفريد |
| `status` | `CHECK(status IN ('DRAFT','POSTED','REVERSED'))` | حالة حياة المستند |
| **`supersedes_doc_id`** | **`TEXT NULL UNIQUE REFERENCES docs(id)`** | يشير إلى المستند السابق المباشر الذي يحل محله؛ **`UNIQUE`** يمنع **التفرّع (`Fork`)**! |
| **`root_doc_id`** | **`TEXT NOT NULL REFERENCES docs(id)`** | للمستند الأصلي: `root_doc_id == id`؛ ولكل بديل لاحق: يساوي `root_doc_id` للمستند السابق (**حفظ أصل السلسلة مهما طالت!**). |
| `CHECK` ذاتي | `supersedes_doc_id IS NULL OR supersedes_doc_id != id` | يمنع الدوران الذاتي (`D1 → D1`). |

### 2.2 الـ `Trigger` الإلزامي عند إدراج/ربط مستند بديل
- **`trg_supersede_requires_reversed`** (`BEFORE INSERT WHEN NEW.supersedes_doc_id IS NOT NULL`):
  1. **التحقق أن المستند السابق حالته `REVERSED`:** وإلا **`RAISE(ABORT, 'SUPERSEDE_TARGET_NOT_REVERSED')`** (يمنع إعادة إصدار مستند `DRAFT` أو `POSTED` نشط!).
  2. **التحقق من تطابق `root_doc_id`:** يجب أن يساوي `root_doc_id` للمستند السابق، وإلا **`RAISE(ABORT, 'SUPERSEDE_ROOT_MISMATCH')`** (يمنع سلاسل متناقضة أو تقطّع مسار التدقيق).
  3. **ملاحظة معمارية إضافية عند التنفيذ:** يُضاف `BEFORE UPDATE OF supersedes_doc_id, root_doc_id` لمنع تغيير السلسلة أو إنشاء دورة `A → B → A` بعد الإدراج (`IMMUTABLE_LINEAGE`)، كما يُمنع إلغاء حالة `REVERSED` لمستند له بديل لاحق!

### 2.3 قاعدة سلاسل إعادة الإصدار المتكررة (`D1 → D2 → D3`)
- `D1`: `status = REVERSED`, `supersedes_doc_id = NULL`, `root_doc_id = D1`.
- `D2`: `status = REVERSED`, `supersedes_doc_id = D1`, `root_doc_id = D1`.
- `D3`: `status = POSTED`,   `supersedes_doc_id = D2`, `root_doc_id = D1`.
- **النتيجة التدقيقية:** **مستند واحد فقط نشط (`POSTED`) في كل سلسلة `root_doc_id`** (`D3`)، ولا توجد فروع أو دورات!

---

## 3. نتائج الاختبار الفعلي (`SQLITE-HOST 3.40.1` — `5/5` ناجحة)
| الاختبار | النتيجة الفعلية |
|---|---|
| محاولة استبدال مستند `POSTED` نشط (`D2 → D1`) | **مرفوض** (`SUPERSEDE_TARGET_NOT_REVERSED`) |
| استبدال `D1` بعد عكسه (`D2 → D1`) ثم تفرّع ثانٍ (`D2b → D1`) | **`D2` مقبول / `D2b` مرفوض** (`UNIQUE(supersedes_doc_id)`) |
| سلسلة متكررة سليمة (`D1 → D2 → D3` بنفس `root_doc_id = D1`) | **مقبولة** |
| بديل بـ `root_doc_id` غير مطابق (`D4 → D3`, `root=D4`) | **مرفوض** (`SUPERSEDE_ROOT_MISMATCH`) |
| دوران ذاتي (`D5 → D5`) | **مرفوض** (`CHECK constraint`) |

- **حالة الإغلاق:** **`PARTIALLY_CLOSED`** — مُثبت على `SQLITE-HOST 3.40.1` (`4/4` حالات رفض مسجَّلة + سلسلة `D1→D2→D3` سليمة)؛ يبقى التحقق من `Triggers` على **Android 10 / API 29** (`UNVERIFIED`) وإضافة `Trigger` عدم تعديل `supersedes_doc_id` لاحقاً عند تصميم Room/SQLite.
