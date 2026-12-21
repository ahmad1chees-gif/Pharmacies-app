# مصفوفة اعتماد `Phase B1` (`B1_APPROVAL_MATRIX.md`)

- **المرحلة:** `Phase B1.3 — Final Financial Acceptance Audit`
- **قاعدة الاعتماد الصارمة:** **لا يُعتمد أي بند دون توقيع المالك.** جميع `B1-P01`–`B1-P19` تبقى **`PROPOSED`**، وجميع `UFD-01`–`UFD-12` تبقى **`OWNER_DECISION_REQUIRED`**.
- **رموز الحالة:**
  - `PROPOSED — READY_FOR_OWNER`: جاهز لتوقيع المالك دون عيوب تصميمية مفتوحة مكتشفة في `B1.3`.
  - `PROPOSED — CONDITIONAL`: جاهز مبدئياً لكنه ينتظر معالجة بند تدقيق `AUD-*` أو قرار `UFD-*` أو نص تاريخي.
  - `PROPOSED — BLOCKED`: محجوب بعيب/نقص جوهري أو تعارض غير محسوم.
  - `OWNER_DECISION_REQUIRED`: قرار تجاري/محاسبي لم يُحسم بعد.

---

## 1. مصفوفة المقترحات الهندسية (`B1-P01`–`B1-P19`)

| المعرّف | الوصف الموجز | الحالة الحالية | مبرر الحالة / العوائق المتبقية | يعتمد على |
|---|---|---|---|---|
| **`B1-P01`** | الفصل إلى 3 طبقات + `CostRevaluationLayer` و`GrnInvoiceLink` | `PROPOSED — CONDITIONAL` | يلزم إضافة حقول `remaining_reval_cogs_*` + `supersedes_doc_id` (`AUD-01`, `AUD-07`) | `AUD-01`, `AUD-07` |
| **`B1-P02`** | عملة `IQD` (`money_scale=1000`) + `MAX_SAFE_MINOR=10^15` + `BigInteger` | `PROPOSED — CONDITIONAL` | يجب تصحيح عبارة `SQLite SUM()` في `MONEY_PRECISION_POLICY.md` (`AUD-03`)، توثيق سقف `10^15×10^6` (`AUD-04`)، والتحقق على API 29 (`B-1`) | `AUD-03`, `AUD-04`, `B-1` |
| **`B1-P03`** | سياسة التقريب + `Largest Remainder` الحتمي + `Tax-Inclusive/Exclusive` | `PROPOSED — BLOCKED` | ينتظر قرار `UFD-01` (`C-47`) + `UFD-02` + فرض `(line_no NOT NULL UNIQUE, line_uid BINARY)` (`AUD-02`) | `UFD-01`, `UFD-02`, `AUD-02`, `C-47` |
| **`B1-P04`** | تقريب النقد الورقي (`250/500 IQD`) بـ 5 حقول واستبعاد القنوات الإلكترونية | `PROPOSED — CONDITIONAL` | تصميمياً متماسك بعد `RT-05`؛ ينتظر قرار التفعيل من المالك | `UFD-04` |
| **`B1-P05`** | اتفاقية الإشارات غير السالبة مع `DEBIT/CREDIT` ومنع الأسعار السالبة | `PROPOSED — READY_FOR_OWNER` | لم تُكتشف ثغرة مستقلة؛ جاهز لمراجعة واعتماد المالك | — |
| **`B1-P06`** | `FEFO` + `Specific Batch Cost Pool` + `Remainder Sweep` | `PROPOSED — READY_FOR_OWNER` | مثبَت عددياً (`0` فرق فلس، `0` رصيد يتيم)؛ ينتظر `B-1` فقط عند التنفيذ | — |
| **`B1-P07`** | مكونات تكلفة الشراء (`Purchase + Landed Cost`) والضريبة | `PROPOSED — BLOCKED` | معالجة الضريبة المستردة مقابل المرسملة و`Tax-Inclusive` غير محسومة | `UFD-02` |
| **`B1-P08`** | فصل `1210/5115/5120` وإبقاء `5110` ثابتاً + سقف الإشعار السالب + مرتجع بعد إعادة التقييم | `PROPOSED — BLOCKED` | ينتظر `UFD-05` (`CCF-04`) + `UFD-06` + `Remainder Sweep` على الطبقة (`AUD-01`) + نص `COST_REVALUATION` | `UFD-05`, `UFD-06`, `AUD-01`, `CCF-04` |
| **`B1-P09`** | معالجة البونص `FOC` وتباين إرجاعه و`FOC GRN` اللاحق | `PROPOSED — CONDITIONAL` | ينتظر قرار المالك بين `5220/4220` وتعديل مجمع المتبقي | `UFD-07` |
| **`B1-P10`** | قواعد القيد المزدوج + دليل الحسابات الموحَّد شاملاً `1115/1290/2115/4220/5115/5220` | `PROPOSED — CONDITIONAL` | ينتظر اعتماد المالك لأرقام الحسابات الجديدة و`CCF-01/08/10` | `UFD-09`, `CCF-01/08/10` |
| **`B1-P11`** | محرك ترحيل وحيد + 5 طبقات حماية (`D28` + قيد دلالي + منع اليتامى) | `PROPOSED — CONDITIONAL` | يجب فرض `NOT NULL` على أعمدة القيد الدلالي + ضبط `posting_seq` من المحرك (`AUD-05`) ومطابقة `D-ADD-02` و`D28` | `AUD-05`, `D-ADD-02`, `D28` |
| **`B1-P12`** | العكس المماثل + `UNIQUE(reversal_of_id)` + منع عكس العكس | `PROPOSED — CONDITIONAL` | يلزم إضافة DB Trigger لمنع سلسلة العكس (`AUD-05`) وربط `supersedes_doc_id` عند إعادة الإصدار (`AUD-07`) | `AUD-05`, `AUD-07` |
| **`B1-P13`** | نطاق ذمم العملاء (`1150 AR`) في v1 | `PROPOSED — BLOCKED` | قرار نطاق منتج مفتوح بالكامل | `UFD-03` |
| **`B1-P14`** | `CashSession`: فصل `1115` + جرد أعمى + `SESSION_CLOSED` + `PREPARED` | `PROPOSED — CONDITIONAL` | ينتظر قراري الجرد الأعمى وتصعيد `PREPARED`/`UNKNOWN_OUTCOME` | `UFD-10`, `UFD-11`, `AUD-06` |
| **`B1-P15`** | فصل المستندات الستة + جدول `GrnInvoiceLink` | `PROPOSED — READY_FOR_OWNER` | متماسك تصميمياً بعد `RT-11`؛ جاهز لمراجعة المالك | — |
| **`B1-P16`** | `D27 Model A` + فصل `1310` عن `2115` + قفل `D23` + سقف الاسترداد | `PROPOSED — CONDITIONAL` | يحتاج استعادة/إعادة اعتماد التفاصيل الكاملة لـ `D23` و`D27` | `D23`, `D27` |
| **`B1-P17`** | `PaymentAllocation` + عكس التخصيص + فائض الدفع | `PROPOSED — CONDITIONAL` | ينتظر قرار المالك بشأن فائض الدفع (منع أم `1310`) | `UFD-08` |
| **`B1-P18`** | قيد `D25` + `QUARANTINE` + `pending_pool_minor` + تسوية `1290` (`5220/4220`) | `PROPOSED — CONDITIONAL` | ينتظر قرار `UFD-12` ونص `D25` و`C-52` الكاملين واعتماد `1290/5220/4220` | `UFD-12`, `UFD-09`, `D25`, `C-52` |
| **`B1-P19`** | مصفوفة الحماية الحدية المربوطة بـ `INV-*` + حالات `C-54-R` | `PROPOSED — CONDITIONAL` | يجب تحديثها لتشمل `AUD-01`–`AUD-07` وخاصة حالة `UNKNOWN_OUTCOME` (`AUD-06`) | `AUD-01`–`AUD-07`, `C-54-R` |

*إحصاء `B1-P01`–`B1-P19`: `3` `READY_FOR_OWNER`، `12` `CONDITIONAL`، `4` `BLOCKED`، `0` `APPROVED`.*

---

## 2. مصفوفة قرارات المالك (`UFD-01`–`UFD-12`)

| المعرّف | القرار | الحالة | المبرر / أثر التأجيل |
|---|---|---|---|
| **`UFD-01`** | سياسة التقريب (`HALF_EVEN` / `HALF_UP` / `C-47`) | `OWNER_DECISION_REQUIRED` | يحدد مبالغ الفواتير والضرائب والاختبارات المرجعية |
| **`UFD-02`** | نظام الضريبة العراقية و`Tax-Inclusive/Exclusive` | `OWNER_DECISION_REQUIRED` | يغيّر هيكل `PurchaseInvoice` وتكلفة `BatchCostPool` |
| **`UFD-03`** | نطاق ذمم العملاء `1150 AR` في v1 | `OWNER_DECISION_REQUIRED` | يحدد جداول العملاء والتحصيل والائتمان في v1 |
| **`UFD-04`** | تفعيل تقريب النقد الورقي `250/500 IQD` | `OWNER_DECISION_REQUIRED` | يؤثر على شاشة POS و`4490/5490` و`CashSession` |
| **`UFD-05`** | توزيع فروق `CCF-04` (`1210+5115` أم `5120 PPV`) | `OWNER_DECISION_REQUIRED` | يؤثر على تقييم المخزون وربح `COGS` |
| **`UFD-06`** | مرتجع العميل بعد إعادة التقييم (الخيار A أم B) | `OWNER_DECISION_REQUIRED` | الخيار B يترك `2M` عالقاً عند إرجاع الكل؛ التوصية الهندسية: A مع `AUD-01` |
| **`UFD-07`** | تباين إرجاع `FOC` (`5220/4220` أم تعديل المجمع) | `OWNER_DECISION_REQUIRED` | يغيّر أثر البونص التالف على الربح والمخزون |
| **`UFD-08`** | فائض دفع المورد (رفض أم `1310`) | `OWNER_DECISION_REQUIRED` | يضبط تجربة الإدخال ومنع الأرصدة غير المقصودة |
| **`UFD-09`** | اعتماد رموز الحسابات الجديدة (`1115/1290/2115/4220/5115/5220`) | `OWNER_DECISION_REQUIRED` | شرط قبل تثبيت `CoA` أو أي قيد في القاعدة |
| **`UFD-10`** | الجرد الأعمى للصندوق (`Blind Count`) | `OWNER_DECISION_REQUIRED` | مستوى الرقابة الداخلية عند إغلاق الوردية |
| **`UFD-11`** | مصير `PREPARED` / `UNKNOWN_OUTCOME` عند إغلاق الوردية | `OWNER_DECISION_REQUIRED` | يمنع عجز/زيادة الصندوق الزائفة (`C-54-R`) |
| **`UFD-12`** | بديل `D25` المؤقت (`انتظار فاتورة` أم `QUARANTINE`) | `OWNER_DECISION_REQUIRED` | يحمي الامتثال لقيد `D25` دون بيع دواء تالف |

*إحصاء `UFD-01`–`UFD-12`: `12` `OWNER_DECISION_REQUIRED`، `0` `APPROVED`.*

---

## 3. بوابات الحجب الخارجية عن `UFD` / `B1-P` (كلها `OPEN / UNVERIFIED`)
- **تعارضات/نصوص تاريخية:** `D09`, `D10`, `D14`, `D15`, `D06`, `D25`, `D23`, `D27`, `D28`, `C-47`, `COST_REVALUATION`, `CCF-01/04/08/10`, `D-ADD-02`, `C-52`, `C-53`, `C-54-R`.
- **تحقق تقني لم يُنفَّذ:** `B-1` على Android 10 / API 29، والاختبارات الـ `43` التاريخية + `48` `ET-*`.
- **تصحيح وثائقي معلّق:** تحديث عبارة `SQLite SUM(INTEGER)` في `MONEY_PRECISION_POLICY.md` §2 و`RED_TEAM_REVIEW.md` وفق دليل `AUD-03` عند أول دورة تحرير قادمة (لم تُعدَّل ملفات `v1.1` في `B1.3` حفظاً لأثر التدقيق).
