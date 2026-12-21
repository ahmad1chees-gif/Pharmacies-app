# سجل القضايا المفتوحة والتعارضات والمخاطر (`OPEN_ISSUES_REGISTER.md`)

- **المرجع الأم:** [`EMS_OVERVIEW.md`](./EMS_OVERVIEW.md)
- **سجل القرارات المرتبط:** [`DECISION_REGISTER.md`](./DECISION_REGISTER.md)
- **سجل صلاحية قرارات المالك:** [`OWNER_DECISION_AUTHORITY_REGISTER.md`](./OWNER_DECISION_AUTHORITY_REGISTER.md)
- **سجل المسائل المفتوحة والشروط المعلّقة:** [`OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](./OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)
- **جرد التنفيذ المرتبط:** [`IMPLEMENTATION_BASELINE.md`](./IMPLEMENTATION_BASELINE.md)

---

## 1. التعارضات التاريخية الحرجة (تمنع `Schema Freeze`)

| المعرّف | التصنيف | الوصف الموثّق | لماذا يمنع التقدم؟ | الإجراء المطلوب |
|---|---|---|---|---|
| **OI-01 (`D09`)** | Conflict / `PENDING` | تعارض تاريخي غير محسوم؛ النصان المتنافسان مفقودان | حسمه بالتخمين يفسد المخطط أو قواعد العمل | استعادة النصين المتعارضين + قرار مالك مكتوب |
| **OI-02 (`D15`)** | Conflict / `PENDING` | تعارض تاريخي غير محسوم؛ النصان المتنافسان مفقودان | حسمه بالتخمين يخلق ترحيلات كاسرة لاحقاً | استعادة النصين المتعارضين + قرار مالك مكتوب |
| **OI-03 (`D10`, `D14`)** | `PENDING` | قراران معلّقان خارج عداد `24/28` بلا نصوص أصلية | لا يمكن تجميد المخطط مع قرارين مفتوحين | استعادة النصين أو إعادة بنائهما + اعتماد المالك |

---

## 2. الشروط والقيود التي لم تُستوفَ بعد

| المعرّف | البند | الوصف | الحالة الحالية |
|---|---|---|---|
| **OI-04 (`D06`)** | `HISTORICALLY_ACCEPTED` + `CONDITIONAL` (`APPROVED WITH EVIDENCE GATE`) | الموافقة التاريخية محفوظة (ضمن 24/28)؛ الشرط منفصل: نص الدليل المطلوب ومعايير القبول مفقودان | الشرط غير مستوفى (`NOT VERIFIED`) |
| **OI-05 (`D25`)** | `HISTORICALLY_ACCEPTED` + `CONDITIONAL` (`APPROVED WITH RESTRICTION`) | الموافقة التاريخية محفوظة (ضمن 24/28)؛ القيد منفصل: نص التقييد غير متوفر على القرص | القيد غير مستوفى (`NOT VERIFIED`) |
| **OI-06 (`B-1`)** | بوابة مخبرية على API 29 | لم يُسجّل ناتج `sqlite_version()` الفعلي مع `Room 2.7.0` على جهاز Android 10 (Samsung Galaxy A7 2018) | `NOT VERIFIED` |

---

## 3. بنود تصميمية مفقودة أو جزئية أو غير مغلقة

| المعرّف | البنود المشمولة | المشكلة الفعلية |
|---|---|---|
| **OI-07** | نصوص `D01–D28` الأصلية (`22` أخرى + تفاصيل `D23`, `D27`, `D28`) | توجد فقط الحالات التاريخية (وملخصات مواضيع `D23`/`D27`/`D28`) دون نصوص حرفية؛ يلزم إعادة بناء موثقة وموقَّعة قبل التطوير |
| **OI-08** | `T38` و`Migration B` | معتمدان تصميمياً (`T38`: `0/25/75/150 ms`) دون مواصفة كاملة ولا تنفيذ ولا اختبارات |
| **OI-09** | `CCF-01`, `CCF-04`, `CCF-08`, `CCF-10` | مفتوحة بالكامل بلا نصوص أصلية |
| **OI-10** | `C-52` و`C-54-R` | تفاصيلهما جزئية ومقتطعة — **لا تكفي لاعتماد مواصفة نهائية** |
| **OI-11** | `C-53` | المعرّف فقط موجود؛ صفر تفاصيل كافية |
| **OI-12** | `D-ADD-02`, `D-ADD-05` | ممنوع اعتماد تفاصيلهما قبل مطابقة مصادرهما الأصلية |
| **OI-13** | `OSF-01..OSF-10` | بنود توقيع المالك (`Phase 03`) مفقودة |
| **OI-14** | `C-39`, `C-46`, `C-47`, `COST_REVALUATION` | مفقودة النصوص؛ وبوجه خاص **`C-47`** (سياسة القطع/التقريب) تمنع أي DDL مالي أو كمّي |
| **OI-15** | `Wave 2` و`Wave 3` | `Wave 2` **غير مغلقة**، و`Wave 3` **لم تبدأ** |
| **OI-16** | `Canonical Table Registry #01–#55` | غير مغلق (خانة `#01` لـ `system_metadata` غير مؤكدة، `#32 cash_sessions` مرجع جزئي، `15 W1 + 4 W2` غير مؤكدة، `24` فجوة، `3` مؤجلة `#52–#54`) |
| **OI-17** | الاختبارات الـ`43` المقترحة | `PROPOSED` / غير منفذة ولا توجد قائمتها الكاملة على القرص |

---

## 4. سجل التناقضات الوثائقية (`DOC-01..DOC-04` — مُعالَجة في `Phase A.1` مع حفظ التاريخ)

| المعرّف | الحالة بعد `Phase A.1` | الوثيقة المتأثرة | التناقض التاريخي المكتشف | الحقيقة الموثقة والمعالجة المنفذة |
|---|---|---|---|---|
| **DOC-01** | **`RESOLVED` (وثائقياً)** | [`../ARCHITECTURE.md`](../ARCHITECTURE.md) (`L63`, `L77`)، [`../DATABASE_STRATEGY.md`](../DATABASE_STRATEGY.md) (`L18`)، [`../ROADMAP.md`](../ROADMAP.md) (`L12`, `L16`, `L18`, `L19`) | كانت تذكر أن `app/schemas/com.example.database.PharmaDatabase/1.json` **مفقود على القرص** | **الملف موجود فعلياً** (`1,283` بايت، `version: 1`, `identityHash: b50b27e67c69bd3fb0beb28890cc0f09`, جدول `system_metadata` فقط) — حُدّثت المراجع الثلاثة دون لمس ملف Schema |
| **DOC-02** | **`RESOLVED` (وثائقياً)** | [`../ENGINEERING_DECISIONS.md`](../ENGINEERING_DECISIONS.md) (`L71`, `L75`, `L76`) | لم تكن تذكر الملخصات الموضوعية لـ `D23` و`D27` و`D28` | أُضيفت الملخصات المتاحة (`D23`: `concurrency layers`، `D27`: `Model A` للدفعات المقدمة، `D28`: `SHA-256 canonical payload idempotency`) مع التوضيح الصريح بأنها **ليست نصوصاً تاريخية أصلية مستعادة** |
| **DOC-03** | **`RESOLVED` (وثائقياً)** | [`../ENGINEERING_DECISIONS.md`](../ENGINEERING_DECISIONS.md) (`L25–L37`) | تفاوت لفظي بين `Accepted` (`IMPL-01..08`) و`Accepted / Implemented` (`IMPL-09`) | فُصلت الأعمدة إلى `Design Status` (`Accepted`) و`Implementation Status` (`Implemented`) لكل صف `IMPL-01`–`IMPL-09` |
| **DOC-04** | **`RESOLVED` (وثائقياً)** — *قيد البيئة قائم* | [`../../AGENTS.md`](../../AGENTS.md)، [`../../COMMIT_GUIDELINES.md`](../../COMMIT_GUIDELINES.md) | حاجة للفصل الدقيق بين `Automatic Commit` و`Manual Push` وبيئات غياب Git | حُدِّثت الوثيقتان لتوضيح الحالات الثلاث دون تحويل السياسة إلى Commit يدوي (يبقى قيد عدم وجود `.git` في حاوية AI Studio قائماً عملياً) |

---

## 5. مخاطر وعيوب تأسيسية قائمة في الكود الحالي (تحتاج معالجة لاحقة)

| المعرّف | الخطورة | الموقع | المشكلة |
|---|---|---|---|
| **TECH-01** | عالية (للبيانات التجارية) | `AndroidManifest.xml:7` + `backup_rules.xml` + `data_extraction_rules.xml` | `allowBackup="true"` مع قواعد فارغة قد ينسخ لقطة SQLite/WAL غير متسقة أو يسرّب بيانات صيدلية |
| **TECH-02** | عالية | `SystemStatusRepositoryImpl.kt:88` | `catch (throwable: Throwable)` يبتلع `CancellationException` |
| **TECH-03** | عالية | `SystemStatusRepositoryImpl.kt:46-86` | `getByKey()` ثم `upsertAll()` خارج معاملة Room ذرية |
| **TECH-04** | متوسطة | `SystemMetadataDao.kt:21` | `OnConflictStrategy.REPLACE` (خطير إن نُقل لجداول علائقية بسبب `DELETE + INSERT`) |
| **TECH-05** | متوسطة | `HomeViewModel.kt:29` | `retry()` لا يلغي مهمة الجمع السابقة (من السجل المعماري السابق) |
| **TECH-06** | متوسطة | `SystemStatusRepositoryImpl.kt:36-37` | `isOfflineFirstOnly = true` و`commercialTablesCreated = false` قيمتان ثابتتان (`hardcoded`) |
| **TECH-07** | منخفضة/متوسطة | `app/build.gradle.kts:101` | `material-icons-extended` يضخم حجم APK/DEX رغم محدودية الأيقونات المستخدمة |
| **TECH-08** | متوسطة (أمن مستودع) | الجذر: `debug.keystore.base64` | موجود خارج `.gitignore`؛ يُفضّل عدم رفعه للمستودعات العامة |
| **TECH-09** | منخفضة | `navigation-compose:2.8.9` مع `lifecycle`/`compose` الأحدث | بند مراقبة توافق (لا انهيار بعد إصلاح `AppDestination`) |

---

## 6. المسائل المفتوحة والشروط المعلّقة المرتبطة بقرارات المالك (`Phase B1.11.8.2`)
- لتجنب التكرار والخلط، جُمعت المسائل التشغيلية والمحاسبية والقانونية المفتوحة وشروط التفعيل (`OOD-01` إلى `OOD-18` — وتشمل: `Cash Rounding ties`، التوزيع على المرتجعات الجزئية، `Goods in Transit`، `Shipment Loss`، `Landed Cost` بعد البيع وإغلاق الفترة، `Supplier Credit Note` متعدد الأغراض، `Supplier Set-off`، التعويضات المتنازع عليها، إغلاق الفترة والسنة المالية، الضرائب العراقية والتحقق القانوني و`1410`، اختبارات `API 29`، `D23`/`D28`، النصوص التاريخية المفقودة، مواءمة `CoA` و`4220`/`5220`، مواءمة مسودات `phase-b1/`، سيناريوهات `B1.11.7` الـ`20`، و`PENDING_VALUATION`) في الملف المستقل:
  - **[`OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](./OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)**
- يُرجَع إلى القرارات المختارة بتفويض المالك (ومحاور حالتها الخمسة المستقلة) في:
  - **[`OWNER_DECISION_AUTHORITY_REGISTER.md`](./OWNER_DECISION_AUTHORITY_REGISTER.md)**
- **تنبيه:** لا يُعدّ أي بند من `OOD-01..18` قراراً معتمداً؛ وحالة `Schema Freeze` تبقى **`BLOCKED`**.

