# تقرير التحقق والأدلة (`B1_4_VALIDATION_REPORT.md`)

- **المرحلة:** `Phase B1.4 — Critical Financial Defect Remediation`
- **المبدأ الصارم:** لا يُوصَف أي اختبار بأنه ناجح ما لم يُنفَّذ فعلياً في هذه الجلسة. نتائج `SQLite 3.40.1` على Linux **لا** تُعمَّم على `Android 10 / API 29`.

---

## 1. ملخص أعداد الاختبارات الفعلية حسب الفئة

| الفئة | المنفَّذة (`Executed`) | الناجحة (`Passed`) | الفاشلة (`Failed`) | غير المنفَّذة (`Unexecuted`) | البيئة الفعلية |
|---|---:|---:|---:|---:|---|
| **`PYTHON-SIM`** | **`30`** | **`30`** | `0` | `0` | `Python 3.11.2` (Linux container) |
| **`SQLITE-HOST`** | **`20`** | **`20`** | `0` | `0` | `SQLite 3.40.1` عبر Python `sqlite3` (Linux) |
| **`STATIC-ANALYSIS`** | **`3`** | **`3`** | `0` | `0` | فحص SHA-256 لـ `1.json` + عدّ ملفات الأرشيفين |
| **`DOC-AUDIT`** | *(يُنفَّذ ختاماً)* | *(انظر أدناه)* | `0` | `0` | فحص الروابط النسبية + حضور جميع الوثائق + `AUD-01`–`AUD-07` |
| **`ANDROID-SQLITE`** | **`0`** | **`0`** | `0` | **`ALL` (`UNVERIFIED`)** | لا يوجد Android Emulator أو ADB في البيئة |
| **الإجمالي المنفَّذ فعلياً (قبل `DOC-AUDIT`)** | **`53`** | **`53`** | **`0`** | `Android API 29 + 43 تاريخية + 48 ET-*` | — |

---

## 2. تفصيل الاختبارات المنفَّذة فعلياً

### 2.1 `PYTHON-SIM` (`30/30` ناجحة)
- **`AUD-01` (`6/6`):** مرتجع جزئي `2` من `4` (خيار A)، المرتجع المتبقي `2` بـ `Remainder Sweep` (`pool=0`)، فرق موجب غير منقسم `+2,000,001` (`[500000, 500000, 500000, 500001]`, `0` يتيم)، فرق سالب غير منقسم `-2,000,001` (تماثل تام)، رفض فرط الإرجاع (`INVALID_RETURN_QTY`)، و`+1` فلس على `3` وحدات (`[0, 0, 1]`).
- **`AUD-02` (`10/10`):** حتمية `120` تبديلاً لـ `5` عناصر متعادلة ومشتركة في `entity_id`؛ رفض `DUPLICATE_LINE_NO`، `line_no=None`، `line_no=0`، `DUPLICATE_LINE_UID`، `MISSING_LINE_UID`، `NEGATIVE_OR_INVALID_WEIGHT`، `MIN_LONG_FORBIDDEN`؛ تماثل `alloc(+T)+alloc(-T)=0`؛ والتحقق من `b"B" < b"a"`.
- **`AUD-04` (`6/6`):** هامش `MAX_I64 / 10^15 == 9,223`؛ تجاوز `10^15 × 10^6` لـ `Long.MAX_VALUE`؛ تجاوز `10 × 10^15` لـ `2^53`؛ تحويل `BigInteger` دقيق عبر `longValueExact()` (`150,000,000,000,000`)؛ رفض `MAX_I64+1` في `longValueExact()`؛ ورفض `MAX_SAFE_LINE+1`.
- **`AUD-06` (`8/8`):** مسار `PREPARED → EXECUTING → UNKNOWN_OUTCOME`؛ مسار `UNKNOWN_OUTCOME → NEEDS_RECONCILIATION → SUCCEEDED`؛ رفض `5` انتقالات غير شرعية (`UNKNOWN_OUTCOME→CANCELLED`، `NEEDS_RECONCILIATION→CANCELLED`، `EXECUTING→CANCELLED`، `SUCCEEDED→FAILED`، `CANCELLED→EXECUTING`)؛ ومنع `auto_retry` على حالات عدم اليقين.

### 2.2 `SQLITE-HOST` (`20/20` ناجحة على `SQLite 3.40.1`)
- **`AUD-03` (`8/8`) + `AUD-04` (`1/1`):** `SUM(MAX_I64, 1)` يرمي `integer overflow`؛ `SUM(MAX_I64, 1.0)` يعيد `real`؛ `TOTAL(10^16, 1)` يعيد `real` ويفقد `1` فلس؛ `10^15 * 10^6` يتحول إلى `real`؛ `MAX_I64 + 1` يتحول إلى `real`؛ `CAST(MAX_I64 + 1 AS INTEGER)` يُثبَّت صامتةً عند `MAX_I64`؛ `abs(MIN_I64)` يرمي `integer overflow`؛ `-MIN_I64` يتحول إلى `real`؛ `-7/3 == -2` و`-10000 % 3 == -1`.
- **`AUD-05` (`7/7`):** رفض مفتاح مختلف لنفس `POST`؛ رفض `posting_seq=2` على `POST`؛ رفض `posting_seq=NULL`؛ رفض العكس المزدوج `G3→G1`؛ رفض عكس العكس `G4→G2` عبر Trigger؛ رفض `UPDATE` و`DELETE` على قيد مرحَّل.
- **`AUD-07` (`4/4` حالات رفض مسجَّلة + تنفيذ سلسلة `D1→D2→D3` سليمة):** رفض استبدال مستند `POSTED` نشط؛ رفض تفرّع `D2b→D1`؛ رفض `root_doc_id` غير مطابق؛ ورفض الدوران الذاتي `D5→D5`.

### 2.3 `STATIC-ANALYSIS` (`3/3` ناجحة)
- `app/schemas/com.example.database.PharmaDatabase/1.json` لم يتغير (`SHA-256 = 5af15cf0d282a12c9c292af1a199d773c3ef5b4242209a1c276ea30b7fa4d443`).
- `docs/ems/phase-b1/archive-v1/` يحوي `7` ملفات `v1.0` سليمة.
- `docs/ems/phase-b1/archive-v1.1/` يحوي `7` ملفات `v1.1` سليمة.

### 2.4 `ANDROID-SQLITE` (`UNVERIFIED`)
- **غير منفَّذ:** لم يتوفر جهاز Android 10 / API 29 أو محاكي/ADB في بيئة الحاوية؛ لذلك تبقى اختبارات `B-1` (إصدار `sqlite_version()` الفعلي، `CHECK(typeof(col)='integer')`، سلوك `SUM`/`abs`/`CAST`، و`Triggers` عبر `Room 2.7.0`) بحالة **`UNVERIFIED`**.

---

## 3. حدود النتيجة والحكم النهائي
- **نتائج المعالجة:** جميع `AUD-01`–`AUD-07` بحالة **`PARTIALLY_CLOSED`** (لا ثغرة حرجة مفتوحة تصميمياً، لكن الإغلاق النهائي يتطلب: توقيع المالك على `UFD-01`–`UFD-12` و`B1-P01`–`B1-P19`، مصير النصوص التاريخية المفقودة، وتنفيذ **`B-1` على API 29**).
- **الحكم النهائي لـ `Phase B1.4`:** **`BLOCKED` (لـ `Schema Freeze`) / `PARTIALLY_CLOSED` (تصميمياً).**
