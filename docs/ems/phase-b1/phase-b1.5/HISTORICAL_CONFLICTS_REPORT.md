# تقرير التعارضات والتباينات التاريخية والوثائقية (`HISTORICAL_CONFLICTS_REPORT.md`)

- **المرحلة:** `Phase B1.5 — Historical Evidence Closure & Owner Decision Preparation`
- **المبدأ:** إبقاء كل تعارض مفتوحاً ومرئياً كما هو دون حسم بالتخمين أو الدمج الصامت.
- **المرجع المرتبط:** [`HISTORICAL_EVIDENCE_REGISTER.md`](./HISTORICAL_EVIDENCE_REGISTER.md)

---

## 1. التعارضات التاريخية والوثائقية المفتوحة (تمنع الإغلاق قبل حسم المالك)

### 1.1 `CONF-01` — `D09` (تعارض تاريخي غير محسوم — مفتوح)
- **الحالة:** `CONFLICTED / PENDING` (خارج عداد `24/28`).
- **الأدلة على القرص:** [`../../../ENGINEERING_DECISIONS.md`](../../../ENGINEERING_DECISIONS.md) (`L43`, `L57`, `L160`)، [`../../DECISION_REGISTER.md`](../../DECISION_REGISTER.md) (`L19`, `L38`)، [`../../OPEN_ISSUES_REGISTER.md`](../../OPEN_ISSUES_REGISTER.md) (`L13`).
- **طبيعة التعارض:** جميع السجلات تؤكد وجود تعارض تاريخي بين صياغتين، لكن **النصين المتنافسين مفقودان بالكامل** من القرص (`app/src/` = `0`، لا `.git`).
- **الخطر عند التخمين:** قد يُبنى قيد مخطط أو قاعدة ترحيل مالي مخالفة لنية المالك، مما يستدعي ترحيلاً كاسراً لاحقاً.
- **مسار الحل:** (1) بحث المالك في أي أرشيف محادثات خارجي، أو (2) فتح قرار بديل `RD-D09` موقَّع منه.

### 1.2 `CONF-02` — `D15` (تعارض تاريخي غير محسوم — مفتوح)
- **الحالة:** `CONFLICTED / PENDING` (خارج عداد `24/28`).
- **الأدلة على القرص:** [`../../../ENGINEERING_DECISIONS.md`](../../../ENGINEERING_DECISIONS.md) (`L43`, `L63`, `L160`)، [`../../DECISION_REGISTER.md`](../../DECISION_REGISTER.md) (`L19`, `L44`)، [`../../OPEN_ISSUES_REGISTER.md`](../../OPEN_ISSUES_REGISTER.md) (`L14`).
- **طبيعة التعارض:** نفس وضع `D09` — واقعة التعارض مؤكدة، والنصان المتنافسان غائبان تماماً.
- **الخطر عند التخمين:** كسر اتساق `Schema` أو منطق العمل في وحدة غير محددة بعد.
- **مسار الحل:** استعادة خارجية أو قرار بديل `RD-D15`.

### 1.3 `CONF-03` — `D25` (تباين وثائقي رئيسي بين `Phase 0/A` و`Phase B1` — مفتوح)
- **الحالة:** `CONFLICTED` (رغم حفظ الموافقة التاريخية المشروطة ضمن `24/28`).
- **الوصف الدقيق للتباين (موثّق بفحص نصي آلي):**
  - **في سجلات `Phase 0` و`Phase A` (خارج `phase-b1/`):** جميع الأسطر الـ `20` التي تذكر `D25` (في `ENGINEERING_DECISIONS.md:73`, `DECISION_REGISTER.md:54`, `OPEN_ISSUES_REGISTER.md:24` وغيرها) تقول فقط: `APPROVED WITH RESTRICTION` — ونص التقييد **مفقود كلياً**. **`0` من `20` سطراً** يذكر `GRN` أو `مفوتر` أو `unbilled`.
  - **في وثائق `Phase B1` (`14` ملفاً داخل `docs/ems/phase-b1/`):** يُسند إلى `D25` نص قيد محدد وهو: «**لا يُسمح بإرجاع `GRN` غير المفوتر**» (مثل [`../B1_DECISION_REGISTER.md`](../B1_DECISION_REGISTER.md) `L14`).
- **التفسير النزيه للمصدر:** هذا التفصيل دخل عبر **توجيه مرحلة `Phase B1` من المالك** ولم يُوثَّق من ملف تاريخي أصلي على القرص، ولم يُزامَن إلى `ENGINEERING_DECISIONS.md` أو `OPEN_ISSUES_REGISTER.md`.
- **الخطر:** إذا افترض مطوّر لاحق أن عبارة `GRN غير المفوتر` هي النص التاريخي الكامل لـ `D25` فقد يفقد شروطاً أو استثناءات أخرى كانت في النص الأصلي.
- **مسار الحل:** **عدم تعديل نص الأرشيفات.** يُعرض البند على المالك ليؤكد صراحةً: هل قيد `D25` هو فعلاً حظر إرجاع `GRN` غير المفوتر فقط (وما مصير التالف عبر `UFD-12`)، أم توجد شروط إضافية؟

### 1.4 `CONF-04` — `CCF-04` (تباين وثائقي بين `Phase 0/A` و`Phase B1` — مفتوح)
- **الحالة:** `CONFLICTED` / غير مكتمل.
- **الوصف الدقيق للتباين (موثّق بفحص نصي آلي):**
  - **في سجلات `Phase 0` و`Phase A` (خارج `phase-b1/`):** جميع الأسطر الـ `3` التي تذكر `CCF-04` (`ENGINEERING_DECISIONS.md:144`, `DECISION_REGISTER.md:74`, `OPEN_ISSUES_REGISTER.md:35`) تذكر **المعرّف فقط بلا أي موضوع**. **`0` من `3` أسطر** يحتوي `GRNI` أو `PPV` أو `ضرائب` أو `tax`.
  - **في وثائق `Phase B1` (`15` ملفاً داخل `docs/ems/phase-b1/`):** يُرفق بـ `CCF-04` وسم موضوعي محدد: `GRNI، PPV، الكميات المتبقية والمباعة، والضرائب` (مثل [`../B1_DECISION_REGISTER.md`](../B1_DECISION_REGISTER.md) `L25`).
- **التفسير النزيه:** مصدر الوسم هو توجيه `Phase B1`، وليس ملفاً تاريخياً على القرص. ومع ذلك، فإنه يبقى مجرد موضوع عام وليس مواصفة مكتملة.
- **الخطر:** الخلط بين وسم موضوعي غير كامل وبين مواصفة محاسبية معتمدة لتوزيع `PPV` والضريبة.
- **مسار الحل:** إبقاء `CCF-04` مفتوحاً حتى اعتماد المالك لخيار `UFD-05` (+ `UFD-02` للضريبة) أو تقديم النص التاريخي الأصلي.

### 1.5 `CONF-05` — غياب المرجعيات التاريخية الأصلية وغياب `.git` (قيد بيئي قائم)
- **الواقع الموثّق:** لا وجود لملفات `Rev 2.0–2.10` أو `Post Rev 2.10` أو `Phase 03` داخل المستودع؛ كما أن **`.git` غير موجود** (`HAS_GIT = False`) في حاوية AI Studio، مما يمنع أي استرجاع عبر `git log` أو التحقق من `commit` قديم.
- **الأثر:** لا يمكن تأكيد أي نص أصلي لـ `D01–D28` أو `C-*` أو `CCF-*` من البيئة وحدها.

---

## 2. التعارضات الوثائقية والتقنية المُعالَجة سابقاً (محفوظة للتتبع التاريخي)

| المعرّف | الوصف | الحالة الحالية | المصدر الموثّق |
|---|---|---|---|
| **`DOC-01`** | ادّعاء قديم بأن `app/schemas/com.example.database.PharmaDatabase/1.json` مفقود | **`RESOLVED` (وثائقياً في `Phase A.1`)** — الملف موجود (`1,283` بايت، `version: 1`, `identityHash: b50b27e67c69bd3fb0beb28890cc0f09`, `SHA-256: 5af15cf0d282a12c9c292af1a199d773c3ef5b4242209a1c276ea30b7fa4d443`) | [`../../OPEN_ISSUES_REGISTER.md`](../../OPEN_ISSUES_REGISTER.md) `L51` |
| **`DOC-02`** | غياب ملخصات `D23` و`D27` و`D28` في `ENGINEERING_DECISIONS.md` | **`RESOLVED` (وثائقياً في `Phase A.1`)** — أُضيفت كملخصات ثانوية صريحة غير أصلية | [`../../OPEN_ISSUES_REGISTER.md`](../../OPEN_ISSUES_REGISTER.md) `L52` |
| **`DOC-03`** | تفاوت لفظي بين `Accepted` و`Accepted / Implemented` في `IMPL-01..09` | **`RESOLVED` (وثائقياً في `Phase A.1`)** — فُصل عمود التصميم عن التنفيذ | [`../../OPEN_ISSUES_REGISTER.md`](../../OPEN_ISSUES_REGISTER.md) `L53` |
| **`DOC-04`** | مواءمة سياسة `AGENTS.md` (`Automatic Commit — Manual Push`) مع غياب `.git` | **`RESOLVED` (وثائقياً)** — *قيد غياب `.git` في الحاوية قائم عملياً* | [`../../OPEN_ISSUES_REGISTER.md`](../../OPEN_ISSUES_REGISTER.md) `L54` |
| **`AUD-03`** | خطأ في مسودة `Phase B1 v1.1` يدّعي أن `SQLite SUM(INTEGER)` يتحول صامتاً إلى `REAL` عند Overflow | **`RESOLVED` في `v1.2` (`SQLite 3.40.1` على Linux)** — ثبت عملياً أنه يرمي `OperationalError: integer overflow`، **لكن لا يزال `UNVERIFIED` على `Android 10 / API 29`** | [`../B1_4_VALIDATION_REPORT.md`](../B1_4_VALIDATION_REPORT.md) `L30`, `L40` |

---

## 3. تعارضات/عيوب تنفيذية قائمة على القرص يجب عدم نسيانها عند الانتقال للكود

> موثّقة في [`../../OPEN_ISSUES_REGISTER.md`](../../OPEN_ISSUES_REGISTER.md) §5 (لم يُعدَّل أي كود في `Phase B1.5`):

| المعرّف | الخطورة | الموقع | التعارض مع المبادئ الهندسية |
|---|---|---|---|
| **`TECH-01`** | عالية | `AndroidManifest.xml:7` + `backup_rules.xml` + `data_extraction_rules.xml` | `allowBackup="true"` مع قواعد فارغة يعارض سلامة لقطات `SQLite/WAL` وخصوصية بيانات الصيدلية |
| **`TECH-02`** | عالية | `SystemStatusRepositoryImpl.kt:88` | `catch (throwable: Throwable)` يبتلع `CancellationException` |
| **`TECH-03`** | عالية | `SystemStatusRepositoryImpl.kt:46-86` | `getByKey()` ثم `upsertAll()` خارج معاملة Room ذرية |
| **`TECH-04`** | متوسطة | `SystemMetadataDao.kt:21` | `OnConflictStrategy.REPLACE` خطر إذا نُسخ للجداول العلائقية التجارية (`DELETE + INSERT`) |

---

## 4. خلاصة الحماية من الدمج الصامت
- **لا يُعدّل** `D09` أو `D15` أو `D25` أو `CCF-04` بالتخمين.
- **لا يُنسب** نص `GRN غير المفوتر` (`D25`) أو وسم `GRNI/PPV/Taxes` (`CCF-04`) إلى أرشيف قرص غير موجود؛ يُعرضان بوضوح كمدخلات توجيه `Phase B1` تتطلب تأكيد المالك.
- **لا تُعدَّل** ملفات `archive-v1/` أو `archive-v1.1/`.
