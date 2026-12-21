# مواصفة التوزيع الحتمي (`DETERMINISTIC_ALLOCATION_SPEC.md`)

- **المعرّف:** `AUD-02` (`RT-03`, `RT-12`) | **المرحلة:** `Phase B1.4` | **الحالة:** **`PARTIALLY_CLOSED` (`PROPOSED` — ينتظر `UFD-01` و`C-47`)**
- **المراجع:** [`MONEY_PRECISION_POLICY.md`](./MONEY_PRECISION_POLICY.md) | [`B1_4_VALIDATION_REPORT.md`](./B1_4_VALIDATION_REPORT.md)

---

## 1. المشكلة الأصلية والسبب الجذري
- **المشكلة:** أثبت اختبار التبديلات في `Phase B1.3` أن كسر التعادل بـ `line_no` أو `entity_id` يصبح **غير حتمي** إذا تكررت `line_no` (`3` نتائج مختلفة من `6` تبديلات)، أو غابت/`NULL` (`3` نتائج مختلفة)، أو تكرر `entity_id` (`2` نتيجتان مختلفتان).
- **السبب الجذري:** افتراض فرادى `line_no` و`entity_id` دون **رفض صريح للمدخلات المكررة/المفقودة** ودون **مفتاح ثانوي ثابت غير قابل للتغيير بـ Collation صريحة**.

---

## 2. الحل التصميمي: مفتاح الترتيب الكلي الإلزامي (`Strict Total Ordering`)

### 2.1 متطلبات الإدخال الإلزامية (رفض قاطع عند أي مخالفة)
| الحقل | القاعدة الإلزامية | رمز الرفض عند المخالفة |
|---|---|---|
| `items` | قائمة غير فارغة (`n >= 1`) | `EMPTY_TARGETS` |
| `T` (المبلغ) | `T != Long.MIN_VALUE` | `MIN_LONG_FORBIDDEN` |
| **`line_uid`** | **`TEXT NOT NULL` فريد ثابت غير قابل للتغيير** داخل المستند/المجموعة (يُفضَّل UUIDv7/PK) | `MISSING_LINE_UID` / `DUPLICATE_LINE_UID` |
| **`line_no`** | **`INTEGER NOT NULL CHECK(line_no > 0)` وفريد** داخل المستند (`UNIQUE(doc_id, line_no)`) | `INVALID_OR_MISSING_LINE_NO` / `DUPLICATE_LINE_NO` |
| `weight` (`w_i`) | عدد صحيح `>= 0` (يُمنع `Boolean`/كسر/سالب) | `NEGATIVE_OR_INVALID_WEIGHT` |
| `W = SUM(w_i)` | إن كان `W == 0`: تحويل صريح إلى **`QTY_FALLBACK`** إذا كان `SUM(qty_i) > 0`؛ وإلا رفض يدوي | `ZERO_TOTAL_WEIGHT` |

> **حظر قاطع:** يُمنع استخدام **ترتيب الصفوف الافتراضي في قاعدة البيانات** (`rowid` بلا `ORDER BY`) أو **ترتيب الإدخال في القائمة/`HashMap`** كحل بديل في أي حالة.

### 2.2 الترتيب الكلي الحتمي والـ `Collation` الصريحة
بعد فصل الإشارة `sign = signum(T)` وحساب `q_i, r_i` عبر `BigInteger` على `abs(T)` وإقصاء العناصر ذات `w_i == 0` من سباق الباقي، تُرتَّب العناصر المؤهلة حصراً بـ:
```text
1) r_i       DESC                    (أكبر باقٍ أولاً)
2) line_no   ASC                     (رقم سطر صحيح موجب فريد)
3) line_uid  UTF-8 BINARY ASC        (COLLATE BINARY في SQLite — بايتات خام بلا Locale!)
```
- **لماذا `COLLATE BINARY`؟** لأن الترتيب النصي المعتمد على لغة الجهاز (`LOCALIZED`) قد يغيّر الترتيب بين جهاز عربي وإنجليزي أو يساوي `'b'` بـ `'B'`، بينما مقارن البايتات الخام (`'B' (0x42) < 'a' (0x61)`) يعطي **نفس النتيجة على كل نظام تشغيل ولغة**.
- **متى تُستخدَم `entity_id`؟** **لا تُستخدم أبداً** كبديل وحيد لأن `entity_id` (مثل `product_id` أو `batch_id`) قد تتكرر في سطرين من نفس الفاتورة؛ للكيانات بلا `line_no`، يُستخدم المفتاح الأساسي الفريد غير القابل للتغيير `record_uid` بـ `COLLATE BINARY ASC`.

---

## 3. نتائج الاختبار الفعلي (`PYTHON-SIM`)
- **`120` تبديلاً كاملاً** لـ `5` عناصر متعادلة بالكامل ومشتركة بنفس `entity_id = "SAME_ENT"` ومبلغ `T = 10,002`: **نتيجة وحيدة مطابقة بنسبة `100%`** ومجموع `== 10,002`.
- **حالات الرفض المختبرة (`7/7` ناجحة):** `DUPLICATE_LINE_NO`، `INVALID_OR_MISSING_LINE_NO` (`None` و`0`)، `DUPLICATE_LINE_UID`، `MISSING_LINE_UID`، `NEGATIVE_OR_INVALID_WEIGHT`، `MIN_LONG_FORBIDDEN`.
- **تماثل السالب والـ Collation:** `alloc(+10,000) + alloc(-10,000) == 0`، و`b"B" < b"a"`.

- **حالة الإغلاق:** **`PARTIALLY_CLOSED`** — الخوارزمية واختبارات `PYTHON-SIM` (`10/10`) ناجحة؛ يتبقى اعتماد المالك (`UFD-01`/`C-47`) وتطبيق القيود في تصميم Room/SQLite لاحقاً.
