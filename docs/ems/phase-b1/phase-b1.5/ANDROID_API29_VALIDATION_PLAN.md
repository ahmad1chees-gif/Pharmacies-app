# خطة التحقق المخبري على Android 10 / API 29 (`ANDROID_API29_VALIDATION_PLAN.md`)

- **المرحلة:** `Phase B1.5 — Historical Evidence Closure & Owner Decision Preparation`
- **الجهاز المستهدف:** **Samsung Galaxy A7 2018 (SM-A750F/FN — Android 10 / API 29)**
- **حالة التنفيذ الحالية:** **`UNEXECUTED / 0 OF 14 SUITES RUN`** — لا يوجد جهاز Android فعلي أو Emulator أو ADB في بيئة الحاوية الحالية.
- **الملاحظة الأساسية:** اختبارات `SQLITE-HOST` السابقة (`SQLite 3.40.1` على Linux) واختبار `AppStartupApi29RobolectricTest.kt` (يتحقق فقط من إطلاق الواجهة و`NavigationBar`/`NavigationRail` في `Robolectric`) **لا تُعدّ بديلاً** عن اختبار محرك SQLite الفعلي داخل `Android 10 / API 29` مع `Room 2.7.0`.

---

## 1. الأساس التقني المؤكَّد على القرص (قبل الاختبار)

| العنصر | الحالة الفعلية على القرص | المصدر |
|---|---|---|
| `Room` | `2.7.0` (`runtime`, `ktx`, `compiler` via KSP `2.3.14`) | `gradle/libs.versions.toml:15-17` |
| `Database` | `PharmaDatabase` (`DATABASE_NAME = "pharmaceutical_ecosystem.db"`, `version = 1`) | `DatabaseMigrations.kt:16-17` |
| الجداول الحالية | `system_metadata` فقط (`1.json`، `identityHash: b50b27e67c69bd3fb0beb28890cc0f09`) | `app/schemas/.../1.json` |
| وضع `SQLite` | `WRITE_AHEAD_LOGGING` + `PRAGMA foreign_keys = ON` | `DatabaseProvider.kt:35,45` |
| الترحيلات الحالية | `ALL_MIGRATIONS = emptyArray()` (لا يوجد `v1 -> v2`) | `DatabaseMigrations.kt:19` |
| الاختبارات الفعلية | `12` `@Test` محلياً (JVM/Robolectric `forkEvery = 1L`) + `ExampleInstrumentedTest.kt` (غير منفَّذ) | `app/src/test/` و`IMPLEMENTATION_BASELINE.md` |

---

## 2. بيئة وأدوات التنفيذ المطلوبة

1. **العتاد:** جهاز **Samsung Galaxy A7 2018** يعمل بـ `Android 10 (API 29)` مع تفعيل `USB Debugging` (وتسجيل رقم البنية الكامل `Build.DISPLAY` و`Build.FINGERPRINT`).
2. **الأدوات:** Android Studio أو Gradle CLI + `adb` + `androidx.test.runner.AndroidJUnitRunner` + `androidx.room:room-testing:2.7.0` (`MigrationTestHelper` — تُضاف لاحقاً **بعد** اعتماد المالك وبدء التنفيذ فقط، وليس في `Phase B1.5`).
3. **قاعدة بيانات اختبار معزولة:** جميع الاختبارات تستخدم ملف قاعدة اختبار مستقل (مثل `b1_api29_probe.db`) أو `Room.inMemoryDatabaseBuilder` (باستثناء اختبارات `WAL` والانهيار التي **تُلزم** بملف فعلي على `/data/data/.../databases/`).
4. **ممنوع:** استخدام `debug.keystore` معدَّل أو تشغيل اختبارات تكتب على قاعدة الإنتاج أو تعديل `1.json`.

---

## 3. أجنحة الاختبار الأربعة عشر المطلوبة (`T-API29-01`–`T-API29-14`)

> **جميع الأجنحة أدناه بحالة: `PLANNED / UNEXECUTED`.**

| المعرّف | المجال | إجراء الاختبار الدقيق | النتيجة المتوقعة / معيار القبول | الارتباط |
|---|---|---|---|---|
| **`T-API29-01`** | **إصدار SQLite وإعداداته** | تنفيذ `SELECT sqlite_version();`, `PRAGMA compile_options;`, `PRAGMA journal_mode;`, `PRAGMA foreign_keys;`, `PRAGMA user_version;` على اتصال `Room 2.7.0` المفتوح فعلياً | تسجيل الإصدار الحرفي (المتوقع تاريخياً نحو `3.22.x` على API 29 — يُثبَت بالقياس لا بالتخمين)، والتأكد من `wal` و`foreign_keys = 1` | `B-1`, `RD-B1` |
| **`T-API29-02`** | **`SUM` / `TOTAL` والتعبيرات الحسابية** | تنفيذ: `SUM(MAX_I64, 1)`, `SUM(MAX_I64, 1.0)`, `TOTAL(10^16, 1)`, `10^15 * 10^6`, `MAX_I64 + 1`, `CAST(MAX_I64 + 1 AS INTEGER)`, `abs(MIN_I64)`, `-MIN_I64`, `-7/3`, `-10000 % 3` مع فحص `typeof()` | توثيق السلوك الفعلي لإصدار API 29 ومقارنته مع `SQLite 3.40.1` (`AUD-03`/`AUD-04`)؛ التأكد إن كان `SUM` يرمي استثناءً أو يرتقي إلى `REAL` | `B1-P02`, `AUD-03`, `AUD-04` |
| **`T-API29-03`** | **`INTEGER` Overflow و`typeof()` CHECK** | إنشاء جدول اختباري مع `CHECK(typeof(amount_minor) = 'integer' AND amount_minor >= 0 AND amount_minor <= 1000000000000000)` ثم محاولة إدخال `1000000000000001` و`12.5` و`'100'` و`NULL` و`Long.MIN_VALUE` | رفض كل القيم المخالفة بـ `SQLiteConstraintException` وقبول القيم الصحيحة فقط | `B1-P02`, `B1-P05` |
| **`T-API29-04`** | **`NOT NULL` و`UNIQUE` الدلالي** | اختبار مفتاح تفرّد مركب مع أعمدة `NOT NULL` (ومقارنته بتجربة عمود قابل للـ `NULL` لإثبات أن `NULL != NULL` يكسر التفرّد) | رفض التكرار مع `NOT NULL` ورفض القيم `NULL` الصريحة | `B1-P11`, `AUD-05` |
| **`T-API29-05`** | **`Foreign Keys` (`ON DELETE RESTRICT`)** | تفعيل `PRAGMA foreign_keys = ON` على اتصال `Room` وفتح اتصال ثانٍ للتحقق من بقائها فعّالة بعد `reopen` و`WAL`، ثم محاولة حذف أب له أبناء | رفض الحذف بـ `SQLiteConstraintException` وبقاء `foreign_keys = 1` عبر كل اتصال | `B1-P01`, `B1-P10` |
| **`T-API29-06`** | **`Triggers` ومنع التعديل/الحذف** | إنشاء Triggers `BEFORE UPDATE` و`BEFORE DELETE` ترفع `RAISE(ABORT, 'IMMUTABLE')` وTrigger يمنع `reversal_of_id` لسلسلة عكس العكس | رفض `UPDATE` و`DELETE` وعكس العكس بوضوح مع رسالة الخطأ المحددة | `B1-P12`, `AUD-05` |
| **`T-API29-07`** | **المعاملات الذرية و`Rollback`** | تنفيذ `withTransaction` تتضمن إدراج قيد + تحديث دفعة + إطلاق استثناء منتصف العملية؛ ثم إغلاق وإعادة فتح الملف | رجوع ذري كامل (`0` سطر متبقٍ، رصيد الدفعة كما كان قبل العملية) | `B1-P11`, `TECH-03` |
| **`T-API29-08`** | **سلوك `WAL` والقراءة/الكتابة المتزامنة** | تنفيذ كاتب واحد وقارئين متزامنين على ملف فعلي على API 29 مع مراقبة `busy_timeout` وحجم ملف `-wal` وتنفيذ `PRAGMA wal_checkpoint(PASSIVE)` | صفر فساد بيانات، استجابة نظيفة لـ `SQLITE_BUSY` وفق `T38` (`0/25/75/150 ms`) | `D23`, `T38` |
| **`T-API29-09`** | **الاسترداد بعد الانهيار (`Crash Recovery`)** | كتابة دفعة داخل معاملة على ملف فعلي، ثم محاكاة قتل العملية (`am force-stop` / `Process.killProcess`) قبل/بعد `commit`، ثم إعادة التشغيل وتشغيل `PRAGMA integrity_check;` | عودة `integrity_check = ok`؛ بقاء المعاملة المكتملة وغياب المعاملة غير المكتملة | `C-54-R`, `B-1` |
| **`T-API29-10`** | **عدم التكرار (`Idempotency` / `D28`)** | حساب `SHA-256` للحمولة القياسية وإدخال نفس `(idempotency_key, payload_hash)` مرتين، ثم نفس المفتاح مع `hash` مختلف | المرة الثانية تعيد النتيجة الأولى (`0` صف جديد)؛ واختلاف `hash` يُرفض بخطأ تعارض | `D28`, `B1-P11` |
| **`T-API29-11`** | **`Root Reversal` ومنع عكس العكس** | إدراج قيد `G1` ثم عكسه `G2` (`reversal_of_id=G1`)، ثم محاولة `G3 -> G1` (عكس مزدوج) و`G4 -> G2` (عكس العكس) | قبول `G2` ورفض `G3` و`G4` بقيود القاعدة وTriggers | `B1-P12`, `AUD-05` |
| **`T-API29-12`** | **`Superseding Documents`** | تنفيذ سلسلة `D1 -> D2 -> D3` صالحة، ثم محاولة استبدال `POSTED` نشط بلا عكس، تفرّع `D2b -> D1`، `root_doc_id` خاطئ، ودوران `D5 -> D5` | قبول السلسلة الخطية فقط ورفض الحالات الأربع الشاذة | `B1-P12`, `AUD-07` |
| **`T-API29-13`** | **حالة الدفع الخارجي `UNKNOWN_OUTCOME`** | محاكاة `PREPARED -> EXECUTING -> قتل العملية -> إعادة تشغيل` والتحقق من بقاء `UNKNOWN_OUTCOME` وعدم عمل `auto_retry` ورفض `CANCELLED` واختبار بوابة إغلاق الوردية | صمود الحالة عبر إعادة التشغيل ورفض الانتقالات غير الشرعية (`AUD-06`) | `C-54-R`, `UFD-11`, `B1-P19` |
| **`T-API29-14`** | **توافق ترحيلات `Room 2.7.0`** | فتح `app/schemas/com.example.database.PharmaDatabase/1.json` عبر `MigrationTestHelper` ثم ترقية تجريبية `v1 -> v2` (عند توفر `Schema Draft` لاحقاً) مع التحقق من حفظ `system_metadata` وبقاء `foreign_keys = ON` | نجاح `validateSchema` دون `IllegalStateException` أو تدمير بيانات `v1` | `Migration B`, `DOC-01` |

---

## 4. بروتوكول توثيق النتائج (Result Evidence Protocol)

عند تنفيذ الاختبارات فعلياً على جهاز Samsung Galaxy A7 2018، يُحفظ ملف نتيجة مستقل (مثل `docs/ems/phase-b1/phase-b1.5/results/API29_RUN_YYYYMMDD.md` + مخرجات JSON الخام) يتضمن:
1. **بيانات الجهاز والبيئة:** الموديل (`SM-A750*`)، إصدار Android (`10 / API 29`)، `Build.FINGERPRINT`، `sqlite_version()` الفعلي، `PRAGMA compile_options` الكاملة، إصدار `Room` (`2.7.0`)، و`SHA-256` للـ APK المختبَر.
2. **لكل اختبار `T-API29-01`–`T-API29-14`:** الحالة (`PASS` / `FAIL` / `BLOCKED`)، القيمة الفعلية المعادة حرفياً (لا تلخيص)، زمن التنفيذ بالميلي ثانية، وأي مقتطف `logcat` ذي صلة.
3. **قاعدة مقارنة الفروق مع `SQLite 3.40.1`:** أي اختلاف في `SUM`/`TOTAL`/`CAST`/`abs`/Triggers بين `API 29` و`Linux 3.40.1` يُسجَّل فوراً كبند `AUD-API29-*` ويوقف `Schema Freeze` حتى يُعالج.
4. **تحذير الأمانة:** **لا يُسجَّل أي اختبار `PASS` بدون مخرجات حقيقية من جهاز API 29.**
