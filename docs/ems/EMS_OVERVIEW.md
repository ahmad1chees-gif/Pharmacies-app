# Pharmaceutical Ecosystem — Engineering Master Specification (EMS)
## نظرة عامة على المواصفة الهندسية الرئيسية (`EMS_OVERVIEW.md`)

- **المرحلة الحالية:** `Phase A.1 — EMS Documentation Reconciliation` (مُحدَّثة بعد `Phase A`)
- **حالة التصميم الكلية:** `DESIGN NOT CLOSED` — **لا يُعلن `Schema Freeze` في هذه المرحلة**
- **تاريخ الفحص والمواءمة على القرص:** `2026-12-20`
- **نطاق المهمة:** مراجعة `READ-ONLY` للكود والوثائق، وبناء مرجع هندسي موثوق داخل `docs/ems/` فقط (دون تعديل Kotlin أو Gradle أو Manifest أو قاعدة البيانات أو الاختبارات أو الوثائق السابقة، ودون Commit/Push).

---

## 1. الغرض والحدود
يُعد مجلد `docs/ems/` المرجع الهندسي الرسمي لإعادة بناء مواصفات مشروع **Pharmaceutical Ecosystem** (تطبيق Android أصلي، `Offline-First`، عربي `RTL`، صيدلية واحدة وجهاز واحد) قبل أي توسع تجاري أو إنشاء جداول/ترحيلات قاعدة بيانات.

### القواعد الصارمة المعتمدة
1. **عدم اختلاق المصادر:** لا توجد النصوص التاريخية الأصلية (`Rev 2.0–2.10`، `Post Rev 2.10`، `Phase 03 Master Documentation Package`) داخل المستودع، ولا يدّعي هذا المرجع امتلاكها.
2. **فصل صارم بين الحالات:** لكل قرار أو متطلب ثلاث حالات منفصلة: **حالة التصميم**، **حالة التنفيذ**، و**حالة التحقق**. لا تعني الموافقة التصميمية وجود كود منفذ، ولا يعني وجود ملف أو اسم صنف اكتمال وظيفة تجارية.
3. **عدم المساس بالوثائق السابقة:** تبقى ملفات `docs/*.md` الستة قائمة دون حذف أو تعديل؛ وأي فجوة أو تعارض مكتشف معها يُسجَّل صراحةً في [`OPEN_ISSUES_REGISTER.md`](./OPEN_ISSUES_REGISTER.md).
4. **الحفاظ على السياسات الدائمة:** الالتزام الكامل بـ [`AGENTS.md`](../../AGENTS.md) و[`COMMIT_GUIDELINES.md`](../../COMMIT_GUIDELINES.md) (مع ملاحظة عدم وجود مجلد `.git` في بيئة الحاوية الحالية).

---

## 2. هيكل وثائق `docs/ems/` والمراجع المتقاطعة

| الملف | المسؤولية | يجيب عن سؤال النجاح |
|---|---|---|
| [`EMS_OVERVIEW.md`](./EMS_OVERVIEW.md) | الميثاق، دليل الحالات السبع، الإجابات التنفيذية السريعة، وفهرس المراجع | نظرة شاملة وربط متقاطع |
| [`DECISION_REGISTER.md`](./DECISION_REGISTER.md) | سجل القرارات `D01–D28` والبنود المعروفة خارجها (`T38`, `Migration B`, `Wave 2/3`, `CCF-*`, `C-52..54-R`, `D-ADD-*`, `OSF-01..10`, `C-39/46/47`, `COST_REVALUATION`, `B-1`, `#01–#55`) | (1) ما القرارات التي نعرفها فعلاً؟ (2) ما القرارات التي تحتاج إعادة بناء؟ |
| [`IMPLEMENTATION_BASELINE.md`](./IMPLEMENTATION_BASELINE.md) | جرد فعلي للكود وRoom وSchema v1 وMigrations والاختبارات الـ12 والعيوب الموثقة | (3) ما الذي نُفّذ فعلياً؟ (4) ما الذي لم يُنفّذ؟ |
| [`OPEN_ISSUES_REGISTER.md`](./OPEN_ISSUES_REGISTER.md) | التعارضات المفتوحة (`D09`, `D15`)، البنود غير المغلقة، سجل التناقضات الوثائقية المعالجة (`DOC-01..04`)، والمخاطر | (5) ما التعارضات والمخاطر المفتوحة؟ |
| [`RECONSTRUCTION_ROADMAP.md`](./RECONSTRUCTION_ROADMAP.md) | الترتيب الهندسي الصحيح للاستكمال وبوابات ما قبل `Schema Freeze` والمراحل اللاحقة | (6) ما الترتيب الهندسي الصحيح لاستكمال المشروع؟ |

### مراجع الوثائق السابقة (غير المعدَّلة)
- [`../PROJECT_VISION.md`](../PROJECT_VISION.md)
- [`../ARCHITECTURE.md`](../ARCHITECTURE.md)
- [`../ENGINEERING_DECISIONS.md`](../ENGINEERING_DECISIONS.md)
- [`../DOMAIN_MODEL.md`](../DOMAIN_MODEL.md)
- [`../DATABASE_STRATEGY.md`](../DATABASE_STRATEGY.md)
- [`../ROADMAP.md`](../ROADMAP.md)

---

## 3. دليل تصنيف الحالات (موحّد عبر كل ملفات `docs/ems/`)

تُستخدم الحالات السبع المعتمدة في هذه المرحلة مع الفصل الكامل بين **التصميم** و**التنفيذ** و**التحقق**:

| الحالة | المعنى الدقيق | المحور |
|---|---|---|
| `HISTORICALLY_ACCEPTED` | موافقة تاريخية معروفة (دون امتلاك النص الأصلي الحرفي بالضرورة) | التصميم |
| `RECONSTRUCTED` | مواصفة هندسية أُعيد بناؤها حديثاً لتعويض نص مفقود (لم تُعتمد ما لم يوقّع المالك) | التصميم |
| `PROPOSED` | مقترح قيد المراجعة لم يُعتمد بعد | التصميم |
| `CONDITIONAL` | موافقة مشروطة ببوابة أدلة أو تقييد لم يُستوفَ بعد (`D06`, `D25`) | التصميم |
| `PENDING` | ينتظر نصاً أصلياً أو حسم تعارض أو اعتماد المالك | التصميم / الحوكمة |
| `IMPLEMENTED` | موجود فعلياً في الكود على القرص (لا يعني بالضرورة أنه مختبر) | التنفيذ |
| `VERIFIED` | تم اختباره والتحقق من عمله فعلياً بأدلة تشغيلية موثقة | التحقق |

وللعناصر التي لم تُنفّذ أو لم تُختبر بعد، يُستخدم وصف صريح (`NOT IMPLEMENTED` / `NOT VERIFIED`) دون خلطها بأي حالة اعتماد تصميمي.

---

## 4. الإجابات التنفيذية الدقيقة عن الأسئلة الستة

1. **ما القرارات التي نعرفها فعلاً؟**
   - تاريخياً: `24` من `28` ضمن `D01–D28` معتمدة تاريخياً (`D06`: `HISTORICALLY_ACCEPTED` + شرط غير مستوفى `CONDITIONAL` [`APPROVED WITH EVIDENCE GATE`]؛ `D25`: `HISTORICALLY_ACCEPTED` + تقييد غير مستوفى `CONDITIONAL` [`APPROVED WITH RESTRICTION`])، مع ملخصات متاحة (غير أصلية) لثلاثة منها فقط من توجيه المالك: `D23` (`concurrency layers`)، `D27` (`Model A` للدفعات المقدمة)، و`D28` (`SHA-256 canonical payload idempotency`).
   - خارج `D01–D28`: `T38` (4 محاولات بفواصل `0 / 25 / 75 / 150 ms`)، `Migration B` (معتمد تصميمياً فقط)، والاختبارات الـ12 الفعلية الموجودة في `app/src/test/`.
   - **لكن لا يوجد لدينا نص أصلي حرفي لأي قرار تاريخي داخل المستودع.**

2. **ما القرارات التي تحتاج إعادة بناء أو استعادة؟**
   - جميع نصوص `D01–D28` الكاملة، مع أولوية قصوى لـ `D06`، `D25`، `D09`، `D10`، `D14`، `D15`، وتفاصيل `D23`، `D27`، `D28`.
   - مواصفات `T38` و`Migration B` التفصيلية، `CCF-01/04/08/10`، `C-52`، `C-53`، `C-54-R`، `D-ADD-02`، `D-ADD-05`، `OSF-01..10`، `C-39`، `C-46`، `C-47`، `COST_REVALUATION`، `B-1`، والسجل الكامل `Canonical Table Registry #01–#55`.

3. **ما الذي نُفّذ في التطبيق فعلياً؟**
   - هيكل تأسيسي أصلي (`Phase 1 Native Foundation` فقط): `35` ملف Kotlin رئيسي (`2,758` سطراً)، واجهة عربية `RTL` بثلاث شاشات تأسيسية، Room `2.7.0` بوضع `WAL` و`PRAGMA foreign_keys = ON`، جدول تقني واحد فقط (`system_metadata`)، ملف Schema فعلي [`1.json`](../../app/schemas/com.example.database.PharmaDatabase/1.json) (`version = 1`, `identityHash = b50b27e67c69bd3fb0beb28890cc0f09`)، إصلاح `AppDestination.topLevelDestinations` بـ `by lazy`، عزل JVM للاختبارات (`forkEvery = 1L`)، و`12` اختبار وحدة/Robolectric.

4. **ما الذي لم يُنفَّذ؟**
   - **0%** من الوظائف التجارية، **0** جداول تجارية، **0** ترحيلات (`ALL_MIGRATIONS = emptyArray()`), **0** معاملات ذرية (`withTransaction`/`@Transaction`), **0** `idempotency` أو `SHA-256`، **0** حركات مخزون أو قيود مالية أو سجل تدقيق `audit_logs`، **0** محرك `Money` دقيق، **0** محرك `Retry (T38)`، و**0** من الاختبارات الـ43 المقترحة.

5. **ما التعارضات والمخاطر المفتوحة؟**
   - تعارضا `D09` و`D15` غير محسومين، وقرارا `D10` و`D14` معلّقان، وشروط `D06` وقيود `D25` غير مستوفاة (مع حفظ الموافقة التاريخية لكل منهما منفصلة عن الشرط/القيد)، و`Wave 2` غير مغلقة و`Wave 3` لم تبدأ.
   - تمت معالجة التناقضات الوثائقية `DOC-01` (`1.json`) و`DOC-02` (`D23`/`D27`/`D28`) و`DOC-03` (`IMPL-01..09`) و`DOC-04` (فصل حالات Git) في `Phase A.1` مع إبقاء سجلها التاريخي محفوظاً.
   - عيوب تأسيسية قائمة في الكود (`CancellationException` مبتلعة، قراءة-ثم-كتابة بلا معاملة، `OnConflictStrategy.REPLACE`، `allowBackup="true"`، `retry()` بلا إلغاء المهمة السابقة، تضخم `material-icons-extended`). التفصيل في [`OPEN_ISSUES_REGISTER.md`](./OPEN_ISSUES_REGISTER.md).

6. **ما الترتيب الهندسي الصحيح لاستكمال المشروع؟**
   - تفصيله في [`RECONSTRUCTION_ROADMAP.md`](./RECONSTRUCTION_ROADMAP.md): بدءاً من استعادة/إعادة بناء المواصفات الحرجة وحسم التعارضات وتقوية الأساس التقني والتحقق المخبري على API 29، قبل إغلاق `Schema Freeze` والانتقال إلى DDL التجاري.

---

## 5. سجل التغييرات (`Phase A.1 Reconciliation Log`)
- **`DOC-01` (معالج في `docs/` و`docs/ems/`):** تصحيح المراجع القديمة في `ARCHITECTURE.md` و`DATABASE_STRATEGY.md` و`ROADMAP.md` لتوثيق الوجود الفعلي لملف `app/schemas/com.example.database.PharmaDatabase/1.json` (`version = 1`, `identityHash = b50b27e67c69bd3fb0beb28890cc0f09`, جدول `system_metadata` فقط).
- **`DOC-02` (معالج في `ENGINEERING_DECISIONS.md` و`docs/ems/`):** إضافة ملخصات `D23` و`D27` و`D28` مع النص الصريح على أنها ملخصات متاحة وليست نصوصاً تاريخية أصلية مستعادة.
- **`DOC-03` (معالج في `ENGINEERING_DECISIONS.md`):** فصل وتوحيد عمودي `Design Status` و`Implementation Status` لكل صف من `IMPL-01` إلى `IMPL-09`.
- **`DOC-04` (معالج في `AGENTS.md` و`COMMIT_GUIDELINES.md`):** توضيح الفصل بين Commit تلقائي عند توفر بيئة Git صالحة، وPush يدوي بموافقة المالك فقط، وعدم الادعاء بتنفيذ Commit عند غياب Git (دون تحويل السياسة إلى يدوية).
- **`D06` و`D25` (موضَّح في `ENGINEERING_DECISIONS.md` و`DECISION_REGISTER.md`):** فصل الموافقة التاريخية (`HISTORICALLY_ACCEPTED`) عن الشرط/القيد غير المستوفى (`CONDITIONAL`) دون اختزالهما إلى مقترح.
