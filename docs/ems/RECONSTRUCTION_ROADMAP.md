# خارطة طريق إعادة البناء الهندسي (`RECONSTRUCTION_ROADMAP.md`)

- **المرجع الأم:** [`EMS_OVERVIEW.md`](./EMS_OVERVIEW.md)
- **سجل القرارات المرتبط:** [`DECISION_REGISTER.md`](./DECISION_REGISTER.md)
- **سجل صلاحية قرارات المالك:** [`OWNER_DECISION_AUTHORITY_REGISTER.md`](./OWNER_DECISION_AUTHORITY_REGISTER.md)
- **سجل المسائل المفتوحة والشروط المعلّقة:** [`OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](./OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)
- **جرد التنفيذ المرتبط:** [`IMPLEMENTATION_BASELINE.md`](./IMPLEMENTATION_BASELINE.md)
- **القضايا المفتوحة المرتبطة:** [`OPEN_ISSUES_REGISTER.md`](./OPEN_ISSUES_REGISTER.md)
- **المقارنة بالخارطة السابقة:** [`../ROADMAP.md`](../ROADMAP.md)

> **قاعدة التنفيذ:** الترتيب التالي مرتّب حسب الاعتماديات الهندسية الصارمة. لا يُسمح بإنشاء DDL تجاري أو `Migrations` أو إعلان `Schema Freeze` قبل استيفاء البوابات المانعة في المراحل `A → B → C`.

---

## Phase A — Engineering Baseline & Decision Reconstruction *(الحالة الحالية — مكتملة التوثيق المبدئي)*
- **المخرجات:** الملفات الخمسة داخل `docs/ems/` (`EMS_OVERVIEW`, `DECISION_REGISTER`, `IMPLEMENTATION_BASELINE`, `OPEN_ISSUES_REGISTER`, `RECONSTRUCTION_ROADMAP`).
- **ما تحقق:** حصر القرارات المعروفة والناقصة، جرد فعلي للكود وSchema v1 والاختبارات الـ12، كشف تناقض `1.json` في الوثائق السابقة، وعزل كامل بين حالات التصميم والتنفيذ والتحقق.
- **معيار الانتقال:** مراجعة المالك وتثبيت الأولويات في Phase B.

## Phase A.1 — EMS Documentation Reconciliation *(مكتملة)*
- **ما تحقق:** معالجة **`DOC-01`** (`1.json` موثق الوجود في `ARCHITECTURE.md` و`DATABASE_STRATEGY.md` و`ROADMAP.md`)، **`DOC-02`** (إضافة ملخصات `D23`/`D27`/`D28` المتاحة في `ENGINEERING_DECISIONS.md` دون اختلاق أصول)، **`DOC-03`** (فصل عمودي `Design Status` و`Implementation Status` لـ `IMPL-01..09`)، **`DOC-04`** (توضيح حالات Git الثلاث في `AGENTS.md` و`COMMIT_GUIDELINES.md` دون تغيير سياسة `Automatic Commit — Manual Push`)، وفصل الموافقة التاريخية عن الشرط/القيد في `D06` و`D25`.

## Phase B1.11.8.2 — Owner Decisions Formalization & Authority Registry *(مكتملة التوثيق — `Schema Freeze` لا يزال `BLOCKED`)*
- **ما تحقق:** إنشاء [`OWNER_DECISION_AUTHORITY_REGISTER.md`](./OWNER_DECISION_AUTHORITY_REGISTER.md) (`23` قراراً مفوَّضاً: `UFD-01..12`، **`RD-INV-01`** منفصل عن `UFD-10`، و`B18-DEC-01..10`) بخمس حالات مستقلة، وإنشاء [`OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](./OPEN_OWNER_DECISIONS_AND_CONDITIONS.md) (`18` بنداً مفتوحاً: `OOD-01..18`)، وتحديث السجلات المرجعية الثلاثة دون تعديل الأرشيفات أو الكود أو `1.json`.
- **الخطوة التالية الموصى بها (توثيق فقط):** مواءمة مسودات `docs/ems/phase-b1/` و`phase-b1.5/` مع سجل الصلاحية (`OOD-15`)، واستكمال المواصفات المفتوحة (`OOD-01..14`, `OOD-16`, `OOD-18`).

## Phase B — Source Recovery & Formal Decision Reconstruction *(الخطوة التالية الموصى بها)*
- **الأولوية 1 (مانعات `Schema Freeze`):**
  1. محاولة استعادة النصوص الأصلية من أرشيف المالك الخارجي وإيداعها في المستودع (`docs/archive/`).
  2. حسم تعارضي **`D09`** و**`D15`** وإغلاق المعلّقين **`D10`** و**`D14`**.
  3. تثبيت معايير **`D06`** (`APPROVED WITH EVIDENCE GATE`) ونص تقييد **`D25`** (`APPROVED WITH RESTRICTION`) — مع حفظ موافقتهما التاريخية منفصلة عن الشرط/القيد.
  4. استعادة أو إعادة بناء مواصفة **`RECONSTRUCTED`** (توقيع المالك إلزامي) لـ: **`D23`** (`concurrency layers`)، **`D27`** (`Model A` للدفعات المقدمة)، **`D28`** (`SHA-256 canonical payload idempotency`)، **`T38`** (`0/25/75/150 ms`)، **`Migration B`**، وبقية `D01–D28`.
- **الأولوية 2 (سلامة المخطط والمحاسبة):**
  5. إغلاق **`C-47`** (سياسة التقريب/القطع ودقة الأرقام) و**`COST_REVALUATION`** و**`CCF-01/04/08/10`**.
  6. إكمال **`C-52`** و**`C-53`** و**`C-54-R`** (لا تُعتمد تفاصيلها الجزئية الحالية).
  7. مطابقة **`D-ADD-02`** و**`D-ADD-05`** و**`OSF-01..10`** و**`C-39`/`C-46`** مع مصادرها.
- **الأولوية 3 (توحيد الوثائق):**
  8. ~~تحديث الوثائق القديمة لحل `DOC-01` و`DOC-02` و`DOC-03`~~ *(مكتمل في `Phase A.1`؛ يُستكمل تحديث بقية القرارات بعد استعادة نصوصها)*.
- **مخرج Phase B:** تحويل القرارات الحرجة إلى مواصفات نهائية موقعة من المالك (`ACCEPTED` بمصدر واضح).

## Phase C — Foundation Hardening & Lab Verification (`B-1`)
- **معالجة العيوب التقنية الموثقة (قبل إضافة أي جداول تجارية):**
  - إصلاح `CancellationException` في `SystemStatusRepositoryImpl.kt:88`.
  - تغليف التهيئة داخل `withTransaction` وتطوير `TransactionRunner` + محرك إعادة محاولة وفق **`T38`** (`0/25/75/150 ms`) وطبقات **`D23`**.
  - إزالة القيم الثابتة (`hardcoded`) في `SystemStatusRepositoryImpl.kt:36-37`.
  - تقييد `allowBackup` / قواعد الاستثناء في `AndroidManifest.xml` وملفات XML.
  - إضافة معالجة إلغاء مهمة `retry()` السابقة والتحقق من `modelClass` في `ViewModel.Factory`، ومراجعة `debug.keystore.base64` و`material-icons-extended`.
- **التحقق المخبري (`B-1` / `D06`):**
  - تسجيل `sqlite_version()` الفعلي وسلوك `PRAGMA foreign_keys = ON` على جهاز **Android 10 (API 29)** مع `Room 2.7.0`.
  - تحويل الاختبارات الـ`43` المقترحة إلى خطة تنفيذية واضحة ومعتمدة وإضافة `MigrationTestHelper` عند التجهيز للترحيلات.

## Phase D — Canonical Table Registry & `Schema Freeze` Gate
- **الهدف:** تثبيت **`Canonical Table Registry #01–#55`** بالكامل (شاملاً تأكيد خانة `#01 system_metadata` و`#32 cash_sessions`)، إغلاق **`Wave 2`**، وتحديد نطاق **`Wave 3`**.
- **لا يُعلَن `Schema Freeze` إلا عند تحقق الكل:**
  - `0` تعارضات مفتوحة (`D09`/`D15`).
  - `0` قرارات معلّقة مؤثرة على DDL (`D10`/`D14`/`C-47`/`C-52..54-R`/`CCF-*`).
  - استيفاء `D06 Evidence Gate` وتقييد `D25` وبوابة `B-1`.
  - توقيع المالك الصريح على `Canonical DDL` و`Migration B`.

## Phase E — Commercial Implementation Waves (بعد `Schema Freeze` فقط)
يتطابق التسلسل الوظيفي مع المراحل `1–7` في [`../ROADMAP.md`](../ROADMAP.md):
1. **النواة الأمنية والإعدادات والتدقيق (`W1 Core`):** إعدادات الصيدلية، التسلسل الرقمي، RBAC، الموظفون، الورديات، `audit_logs` غير القابل للتعديل، وأنواع `Money`/الكميات الدقيقة + `D28` (`SHA-256 canonical payload idempotency`).
2. **دليل الأدوية والمنتجات:** التصنيفات، الشركات، الوحدات، التحويلات، المنتجات، والباركود.
3. **المخزون والدفعات والحركات و`FEFO`:** دفتر حركات append-only ومنع المخزون السالب وتثبيت التكلفة والصلاحية.
4. **المشتريات والموردون والاستلام المخزني (`Wave 2`):** فواتير الشراء المفصولة عن سندات الاستلام (`GRN`).
5. **المبيعات ونقطة البيع والمدفوعات (`D27 Model A` + `C-54-R`):** البيع بـ `FEFO` وتخصيص المدفوعات والدفعات المقدمة وحماية حالات الدفع الخارجي بعد الانهيار.
6. **المرتجعات والعكوسات (`C-52` + `C-53`):** فصل الكميات الخمس، الحفاظ على التكلفة والصلاحية، والعكوسات المحاسبية.
7. **الإدارة المالية والوصفات والمكتب الرقمي والتحليلات:** تسويات الورديات، تقارير الأرباح من التكلفة المثبتة، الوصفات مع الخصوصية الصارمة، وفحوص سلامة البيانات والأداء على أجهزة متوسطة (Galaxy A7 2018).

---

## ملخص المرجعية المتقاطعة
- للتعريفات وقواعد الحالات: [`EMS_OVERVIEW.md`](./EMS_OVERVIEW.md)
- لقرارات المالك المفوَّضة (`23` قراراً): [`OWNER_DECISION_AUTHORITY_REGISTER.md`](./OWNER_DECISION_AUTHORITY_REGISTER.md)
- للمسائل المفتوحة والشروط المعلّقة (`18` بنداً): [`OPEN_OWNER_DECISIONS_AND_CONDITIONS.md`](./OPEN_OWNER_DECISIONS_AND_CONDITIONS.md)
- لموقف كل قرار وبند تاريخي: [`DECISION_REGISTER.md`](./DECISION_REGISTER.md)
- للواقع الفعلي على القرص: [`IMPLEMENTATION_BASELINE.md`](./IMPLEMENTATION_BASELINE.md)
- للتعارضات والعيوب المانعة: [`OPEN_ISSUES_REGISTER.md`](./OPEN_ISSUES_REGISTER.md)
