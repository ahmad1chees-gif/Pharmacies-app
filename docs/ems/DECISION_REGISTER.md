# سجل القرارات الهندسية الموحّد (`DECISION_REGISTER.md`)

- **المرجع الأم:** [`EMS_OVERVIEW.md`](./EMS_OVERVIEW.md)
- **المقارنة مع السجل السابق:** [`../ENGINEERING_DECISIONS.md`](../ENGINEERING_DECISIONS.md)
- **سجل صلاحية قرارات المالك (محادثات مفوَّضة):** [`OWNER_DECISION_AUTHORITY_REGISTER.md`](./OWNER_DECISION_AUTHORITY_REGISTER.md)
- **سجل المسائل المفتوحة والشروط المعلّقة:** [`OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](./OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)
- **حالة الإغلاق:** `DESIGN NOT CLOSED` (`Schema Freeze`: **`BLOCKED`**)
- **تنبيه الأمانة الهندسية:** لا يحتوي المستودع على النصوص التاريخية الأصلية (`Rev 2.0–2.10` / `Post Rev 2.10` / `Phase 03`). كل ما يظهر هنا يفصل بدقة بين:
  1. **ما نعرف حالته التاريخية أو ملخصه** (من توجيه المالك أو السجل السابق).
  2. **ما لا نملك نصه الأصلي** (ولا نعيد اختلاقه أو استنتاجه).
  3. **ما اختير لاحقاً بتفويض المالك في محادثات المشروع** (موثَّق مستقلّاً في [`OWNER_DECISION_AUTHORITY_REGISTER.md`](./OWNER_DECISION_AUTHORITY_REGISTER.md) دون الادعاء باستعادة الأصل التاريخي أو إتمام التنفيذ/الاختبار).

للاطلاع على معنى الحالات السبع راجع [`EMS_OVERVIEW.md`](./EMS_OVERVIEW.md#3-دليل-تصنيف-الحالات-موحّد-عبر-كل-ملفات-docsems).

---

## 1. ملخص حسابي لسجل `D01–D28`
- **إجمالي القرارات:** `28`
- **معتمدة تاريخياً بدون قيد/تعارض مسجّل (ملخص النص مفقود):** `22` قراراً (`D01–D05`, `D07–D08`, `D11–D13`, `D16–D24`, `D26–D28`) — تُصنَّف `HISTORICALLY_ACCEPTED` مع بقاء **3 فقط منها** لها عناوين/ملخصات موضوعية معروفة (`D23`, `D27`, `D28`).
- **معتمدة تاريخياً بشروط/قيود لم تُستوفَ بعد:** `2` قراران (`D06`: `HISTORICALLY_ACCEPTED` + `CONDITIONAL` [`APPROVED WITH EVIDENCE GATE`]، `D25`: `HISTORICALLY_ACCEPTED` + `CONDITIONAL` [`APPROVED WITH RESTRICTION`]) — **الموافقة التاريخية محفوظة ومنفصلة عن الشرط/القيد غير المستوفى ولا يُختزلان إلى قرار مقترح**.
- **المجموع التاريخي المعتمد (`HISTORICALLY_ACCEPTED` متضمناً المشروطين `D06` و`D25`):** `22 + 2 = 24 / 28`.
- **معلّقة / غير محسومة (`PENDING`):** `4` قرارات (`D09`, `D10`, `D14`, `D15`) — منها قراران بتعارض تاريخي غير محسوم (`D09`, `D15`).
- **المعاد بناؤها حديثاً (`RECONSTRUCTED`):** `0` حالياً (ستُملأ في مرحلة لاحقة بموافقة المالك).
- **المنفذة في الكود التجاري (`IMPLEMENTED`):** `0 / 28`.
- **المتحقق منها (`VERIFIED`):** `0 / 28`.

---

## 2. سجل القرارات الأساسي `D01–D28`

| ID | مستوى المعرفة المتوفرة | الملخص / الموضوع المعروف فقط | حالة التصميم | حالة التنفيذ | حالة التحقق | ملاحظة استعادة / قيد |
|---|---|---|---|---|---|---|
| D01 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D02 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D03 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D04 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D05 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| **D06** | الحالة التاريخية والشرط فقط (لا نص أصلي) | **`APPROVED WITH EVIDENCE GATE`** (ضمن 24/28) | **`HISTORICALLY_ACCEPTED`** + **`CONDITIONAL`** (شرط غير مستوفى) | NOT IMPLEMENTED | NOT VERIFIED | **الموافقة التاريخية محفوظة؛** الشرط (`EVIDENCE GATE`) منفصل ولم يُستوفَ بعد وتفاصيله مفقودة |
| D07 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D08 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| **D09** | تعارض تاريخي غير محسوم | غير متوفر | **`PENDING`** (Conflict) | NOT IMPLEMENTED | NOT VERIFIED | **يُمنع الحسم بالتخمين**؛ راجع [`OPEN_ISSUES_REGISTER.md`](./OPEN_ISSUES_REGISTER.md) |
| **D10** | معلّق (خارج 24/28) | غير متوفر | **`PENDING`** | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود وينتظر الحسم |
| D11 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D12 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D13 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| **D14** | معلّق (خارج 24/28) | غير متوفر | **`PENDING`** | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود وينتظر الحسم |
| **D15** | تعارض تاريخي غير محسوم | غير متوفر | **`PENDING`** (Conflict) | NOT IMPLEMENTED | NOT VERIFIED | **يُمنع الحسم بالتخمين**؛ راجع [`OPEN_ISSUES_REGISTER.md`](./OPEN_ISSUES_REGISTER.md) |
| D16 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D17 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D18 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D19 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D20 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D21 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| D22 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| **D23** | **ملخص موضوعي معروف** (بلا نص أصلي) | **`concurrency layers`** (طبقات التزامن) | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | لا يوجد `Mutex`/`Semaphore`/`withTransaction` في الكود؛ تفاصيل الطبقات تحتاج استعادة/إعادة بناء |
| D24 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| **D25** | الحالة التاريخية والقيد فقط (لا نص أصلي) | **`APPROVED WITH RESTRICTION`** (ضمن 24/28) | **`HISTORICALLY_ACCEPTED`** + **`CONDITIONAL`** (قيد غير مستوفى) | NOT IMPLEMENTED | NOT VERIFIED | **الموافقة التاريخية محفوظة؛** القيد (`RESTRICTION`) منفصل ولم يُستوفَ بعد ونصه مفقود |
| D26 | الحالة التاريخية فقط (لا نص أصلي) | غير متوفر | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | النص الأصلي مفقود؛ يحتاج استعادة أو إعادة بناء |
| **D27** | **ملخص موضوعي معروف** (بلا نص أصلي) | **`Model A` للدفعات المقدمة** (Advance Payments) | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | تفاصيل `Model A` والجداول والقيود المحاسبية غير موجودة على القرص وتحتاج استعادة/إعادة بناء |
| **D28** | **ملخص موضوعي معروف** (بلا نص أصلي) | **`SHA-256 canonical payload idempotency`** | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | صفر استخدام لـ `SHA-256`/`MessageDigest`/`idempotency` في `app/src/main/`؛ قواعد canonicalization مفقودة |

> **تحديث `Phase A.1`:** تمت مواءمة [`../ENGINEERING_DECISIONS.md`](../ENGINEERING_DECISIONS.md) لإدراج الملخصات المتاحة لـ `D23` و`D27` و`D28` (مع التوضيح الصريح بأنها ليست نصوصاً أصلية مستعادة)، وفصل الموافقة التاريخية عن الشرط/القيد في `D06` و`D25`، وتوحيد عمودي `IMPL-01`–`IMPL-09` (`DOC-02` و`DOC-03` معالَجان).

---

## 3. القرارات والعناصر المعروفة خارج `D01–D28`

| المعرّف / البند | المعلومة الهندسية المتاحة | حالة التصميم | حالة التنفيذ | حالة التحقق | مطابقة الواقع على القرص |
|---|---|---|---|---|---|
| **T38** | سياسة إعادة محاولة: **4 محاولات بفواصل `0 / 25 / 75 / 150 ms`** (النص الكامل مفقود) | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | لا يوجد أي محرك retry في `app/src/main/` |
| **Migration B** | معتمد تصميمياً فقط؛ لا تفاصيل كاملة على القرص | `HISTORICALLY_ACCEPTED` | NOT IMPLEMENTED | NOT VERIFIED | `DatabaseMigrations.ALL_MIGRATIONS = emptyArray()` |
| **الاختبارات الـ43** | مجموعة اختبارات مخططة/مقترحة (تفاصيل القائمة غير متوفرة) | `PROPOSED` | NOT IMPLEMENTED | NOT VERIFIED | غير منفذة؛ مختلفة كلياً عن الاختبارات الـ12 الفعلية |
| **الاختبارات الـ12** | اختبارات الأساس الهندسي الفعلية في `app/src/test/` | `HISTORICALLY_ACCEPTED` (أساس فعلي) | **`IMPLEMENTED`** | **`VERIFIED`** (JVM/Robolectric) | موثق 12 `@Test` على القرص؛ راجع [`IMPLEMENTATION_BASELINE.md`](./IMPLEMENTATION_BASELINE.md) |
| **Wave 2** | غير مغلقة (4 أسماء مرشحة غير مؤكدة: `purchase_invoices`, `purchase_invoice_items`, `goods_receipts`, `goods_receipt_items`) | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا توجد أي جداول W2 على القرص |
| **Wave 3** | لم تبدأ | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا جداول ولا تصميم مغلق |
| **CCF-01** | مفتوح — النص الأصلي مفقود | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر خارج `docs/` |
| **CCF-04** | مفتوح — النص الأصلي مفقود | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر خارج `docs/` |
| **CCF-08** | مفتوح — النص الأصلي مفقود | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر خارج `docs/` |
| **CCF-10** | مفتوح — النص الأصلي مفقود | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر خارج `docs/` |
| **C-52** | تفاصيل جزئية فقط (Rev 2.10: فصل `dispatched/accepted/rejected/physically_returned/pending` لمرتجعات الموردين) — **غير كافية لاعتماد مواصفة نهائية** | `PROPOSED` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر في الكود أو DB |
| **C-53** | لا تتوفر تفاصيل كافية عنه (المعرّف فقط) | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر في الكود أو DB |
| **C-54-R (`C-54`)** | تفاصيل جزئية فقط (Post Rev 2.10: فصل SQLite عن الدفع النقدي/البنكي الخارجي ومنع الازدواج بعد الانهيار) — **غير كافية لاعتماد مواصفة نهائية** | `PROPOSED` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر في الكود أو DB |
| **D-ADD-02** | لا تُعتمد تفاصيله قبل مطابقة مصدره الأصلي | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر خارج `docs/` |
| **D-ADD-05** | لا تُعتمد تفاصيله قبل مطابقة مصدره الأصلي | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر خارج `docs/` |
| **OSF-01..OSF-10** | بنود توقيع المالك (`Phase 03`) — النصوص مفقودة | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر خارج `docs/` |
| **C-39 / C-46** | مراجع تاريخية للـ cardinality — النصوص مفقودة | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر خارج `docs/` |
| **C-47** | مرجع تاريخي لسياسة القطع/التقريب — النص مفقود | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر خارج `docs/` |
| **COST_REVALUATION** | مرجع تاريخي لإعادة تقييم التكلفة/المرآة — النص مفقود | `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لا أثر خارج `docs/` |
| **B-1** | بوابة تحقق مخبرية (مرتبطة بـ `Room 2.7.0` و`sqlite_version()` على API 29) | `CONDITIONAL` / `PENDING` | NOT IMPLEMENTED | NOT VERIFIED | لم تُسجّل نتيجة `sqlite_version()` على جهاز Android 10 بعد |
| **Canonical Table Registry `#01–#55`** | سجل جزئي غير مغلق (`system_metadata` هوية مؤكدة/خانة `#01` غير مؤكدة؛ `#32 cash_sessions`؛ 15 W1 + 4 W2 غير مؤكدة؛ 24 فجوة؛ 3 مؤجلة `#52–#54`) | `PENDING` | NOT IMPLEMENTED (باستثناء `system_metadata`) | NOT VERIFIED | جدول تقني واحد فقط موجود على القرص |

---

## 4. قرارات التأسيس التقني المنفذة فعلياً (خارج النطاق التجاري)
للفصل الكامل عن قرارات `D01–D28` التجارية، توثق [`../ENGINEERING_DECISIONS.md`](../ENGINEERING_DECISIONS.md) البنود `IMPL-01`–`IMPL-09` على القرص (Kotlin/Compose/M3، Offline-First بلا `INTERNET`، Arabic RTL وخطوط محلية، WAL + `PRAGMA foreign_keys = ON`، `AppContainer`، `by lazy` في `AppDestination.topLevelDestinations`، `forkEvery = 1L`، `AGENTS.md`/`COMMIT_GUIDELINES.md`، وCI workflow بمفتاح مؤقت). **حالتها:** `IMPLEMENTED` و`VERIFIED` جزئياً كما هو مفصل بدقة في [`IMPLEMENTATION_BASELINE.md`](./IMPLEMENTATION_BASELINE.md).

---

## 5. قرارات المالك المفوَّضة في المحادثة (`Phase B1.11.8.2`)
- **المرجع الرسمي الوحيد لتفاصيل هذه القرارات (`23` قراراً):** [`OWNER_DECISION_AUTHORITY_REGISTER.md`](./OWNER_DECISION_AUTHORITY_REGISTER.md).
  - `UFD-01` إلى `UFD-12` (`12` قراراً) مع الاحتفاظ بهوية **`UFD-10` = `Blind Count`**.
  - **`RD-INV-01`** (`1` قرار مستقل تماماً عن `UFD-10`): `Negative Inventory & Backdated Receiving`.
  - **`B18-DEC-01` إلى `B18-DEC-10`** (`10` قرارات تصميمية لمراحل `B1.8` / `B1.9` / `B1.11`).
- **الفصل الإلزامي للحالات:** جميع القرارات الـ`23` تحمل `OWNER_AUTHORITY_STATUS = SELECTED_BY_DELEGATED_AUTHORITY`، و`IMPLEMENTATION_STATUS = NOT_STARTED`، و`TEST_STATUS = NOT_EXECUTED`؛ ولا يغيّر تسجيلها أي حالة تاريخية في الجداول `1–3` أعلاه (`HISTORICAL_STATUS` محفوظة كما هي).
- **البنود المفتوحة والمشروطة:** مسجَّلة مستقلةً في [`OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](./OPEN_OWNER_DECISIONS_AND_CONDITIONS.md) (`18` بنداً: `OOD-01` إلى `OOD-18`).
- **حالة `Schema Freeze`:** تبقى **`BLOCKED`**.

