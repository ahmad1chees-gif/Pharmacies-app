# سجل قرارات ومقترحات `Phase B1` (`B1_DECISION_REGISTER.md`)

- **المرحلة:** `Phase B1 — Financial & Accounting Rules Reconstruction`
- **الحالة الكلية:** **`PROPOSED` — لم يُعتمد أي قرار جديد نيابةً عن مالك المشروع، ولا يبدأ `Schema Freeze`.**
- **المراجع:** [`../DECISION_REGISTER.md`](../DECISION_REGISTER.md) | [`../OPEN_ISSUES_REGISTER.md`](../OPEN_ISSUES_REGISTER.md) | جميع ملفات `docs/ems/phase-b1/`

---

## 1. القسم الأول: القرارات والقيود التاريخية المعروفة (مفصولة عن المقترحات الجديدة)

| المعرّف | ما نعرفه فعلياً (دون اختلاق) | حالة التصميم | حالة التنفيذ | الأثر على `Phase B1` |
|---|---|---|---|---|
| **D25** | موافقة تاريخية مع قيد: **`APPROVED WITH RESTRICTION`** — **لا يُسمح بإرجاع `GRN` غير المفوتر** إلى حين استعادة النص الأصلي وتفاصيل قيده | `HISTORICALLY_ACCEPTED` + `CONDITIONAL` | NOT IMPLEMENTED | محظور صراحةً في [`FINANCIAL_EDGE_CASES.md`](./FINANCIAL_EDGE_CASES.md#1-إرجاع-البضاعة-قبل-الفوترة-unbilled-grn--قيد-d25) |
| **D27** | ملخص معروف: **`Model A` للدفعات المقدمة** (`Advance Payments`) | `HISTORICALLY_ACCEPTED` (لا نص أصلي) | NOT IMPLEMENTED | استُخدم كأساس لمقترح `B1-P16` في [`SUPPLIER_PAYMENT_SPEC.md`](./SUPPLIER_PAYMENT_SPEC.md) |
| **D28** | ملخص معروف: **`SHA-256 canonical payload idempotency`** | `HISTORICALLY_ACCEPTED` (لا نص أصلي) | NOT IMPLEMENTED | مُعتمد كمبدأ عدم تكرار؛ قواعد canonicalization تحتاج مواصفة واعتماد |
| **D23** | ملخص معروف: **`concurrency layers`** | `HISTORICALLY_ACCEPTED` (لا نص أصلي) | NOT IMPLEMENTED | مطلوب لتنفيذ معاملات الترحيل المالي بأمان |
| **T38** | سياسة إعادة محاولة: `4` محاولات بفواصل `0 / 25 / 75 / 150 ms` | `HISTORICALLY_ACCEPTED` (لا نص أصلي) | NOT IMPLEMENTED | مطلوب مع `idempotency` لمنع ازدواج الأثر عند إعادة المحاولة |
| **Migration B** | معتمد تصميمياً فقط | `HISTORICALLY_ACCEPTED` (لا نص أصلي) | NOT IMPLEMENTED | مؤجل لبعد `Schema Freeze` |
| **C-52** | ملخص جزئي (Rev 2.10): 5 كميات منفصلة لمرتجع المورد + عدم استنتاج الكمية من الإشعار الدائن | `PROPOSED` / جزئي | NOT IMPLEMENTED | مدرج في [`FINANCIAL_EDGE_CASES.md`](./FINANCIAL_EDGE_CASES.md) مع إقرار بنقص النص |
| **C-54-R** | ملخص جزئي (Post Rev 2.10): فصل معاملة SQLite عن التنفيذ النقدي/البنكي الخارجي ومنع ازدواج الدفع | `PROPOSED` / جزئي | NOT IMPLEMENTED | مدرج في [`ACCOUNTING_POSTING_SPEC.md`](./ACCOUNTING_POSTING_SPEC.md) و[`SUPPLIER_PAYMENT_SPEC.md`](./SUPPLIER_PAYMENT_SPEC.md) |
| **C-47** | موضوع تاريخي: القطع مقابل التقريب للأدنى — **النص مفقود** | `PENDING` | NOT IMPLEMENTED | **لم يُخترع نصه**؛ استُبدل بمقترح مستقل `B1-P03` |
| **COST_REVALUATION** | موضوع تاريخي: إعادة تقييم التكلفة/المرآة — **النص مفقود** | `PENDING` | NOT IMPLEMENTED | **لم يُخترع نصه**؛ مقترح مستقل `B1-P08` |
| **D-ADD-02** | معرّف فقط — **النص مفقود** | `PENDING` | NOT IMPLEMENTED | **لم يُخترع نصه**؛ مقترح مستقل `B1-P11` |
| **CCF-04** | موضوع معروف فقط: `GRNI`، `PPV`، الكميات المتبقية والمباعة، والضرائب — **ليس مواصفة مكتملة** | `PENDING` | NOT IMPLEMENTED | لم يُعتبر مكتمل المواصفة؛ خياراته مقترحة ضمن `B1-P08` |
| **CCF-01 / CCF-08 / CCF-10** | معرّفات فقط — **لا محتوى متوفر** | `PENDING` | NOT IMPLEMENTED | **لم يُخترع لها محتوى**؛ بوابات مانعة قبل `Schema Freeze` |

---

## 2. القسم الثاني: المقترحات الهندسية الجديدة في `Phase B1` (جميعها `PROPOSED`)

| المعرّف المؤقت | العنوان الموجز | الوثيقة | الحالة | يحتاج اعتماد المالك؟ |
|---|---|---|---|---|
| **B1-P01** | الفصل المعماري إلى 3 طبقات (`Physical` / `Commercial Accrual` / `Settlement`) ومنع تعديل الأرصدة مباشرةً | `FINANCIAL_DOMAIN_MODEL.md` | `PROPOSED` | نعم |
| **B1-P02** | عملة `IQD` فقط في v1، `money_scale = 1000` (`Long` تخزيناً + `BigInteger` للحسابات الوسيطة)، وحظر `Float`/`Double` | `MONEY_PRECISION_POLICY.md` | `PROPOSED` | نعم |
| **B1-P03** | سياسة تقريب/قطع صريحة مستقلة عن `C-47`: `Symmetric HALF_UP` للفواتير/الضريبة، `TRUNCATE`+`Remainder Sweep` للـ `COGS`، `Largest Remainder` حتمي لتوزيع الشحن/الخصم | `MONEY_PRECISION_POLICY.md` | `PROPOSED` | نعم (ومطابقة `C-47`) |
| **B1-P04** | فصل تقريب النقد الورقي العراقي (`250/500 IQD`) عن دقة الفاتورة في حساب `4490/5490` مستقل | `MONEY_PRECISION_POLICY.md` | `PROPOSED` | نعم (تفعيل أم لا) |
| **B1-P05** | اتفاقية الإشارات: مبالغ غير سالبة + اتجاه صريح (`DEBIT`/`CREDIT`)، منع الأسعار السالبة، وأرصدة مشتقة | `MONEY_PRECISION_POLICY.md` | `PROPOSED` | نعم |
| **B1-P06** | فصل `FEFO` (اختيار الدفعة) عن `Specific Batch Cost Pool` + صيغة `Remaining Pool-Proportional` + `Remainder Sweep` | `COSTING_POLICY.md` | `PROPOSED` | نعم |
| **B1-P07** | مكونات تكلفة الشراء (`Purchase Cost` + `Landed Cost` موزَّع بـ `Largest Remainder`) ومعالجة الضريبة المستردة مقابل غير المستردة | `COSTING_POLICY.md` | `PROPOSED` | نعم (قرار الضريبة!) |
| **B1-P08** | حدث `COST_REVALUATION` صريح وخيار توزيع `PPV`/`GRNI` (`B1-P08` خيار أ: نسبي على المتبقي والمباع، مقابل خيار ب: كامل الفرق في `PPV`) | `COSTING_POLICY.md` | `PROPOSED` | نعم (حرج لـ `CCF-04`) |
| **B1-P09** | معالجة بونص الصيدليات (`FOC`) بتوزيع التكلفة الفعلية على كامل الكمية المستلمة، ووسم العينات المجانية المنفصلة `FOC_SAMPLE` | `COSTING_POLICY.md` | `PROPOSED` | نعم |
| **B1-P10** | قواعد القيد المزدوج (`Dr == Cr`، سطرين على الأقل، `append-only`) + دليل الحسابات المبسَّط المقترح (`1110`–`5490`) | `ACCOUNTING_POSTING_SPEC.md` | `PROPOSED` | نعم |
| **B1-P11** | مقترح مستقل عن `D-ADD-02`: محرك ترحيل وحيد `AccountingPostingEngine` ومنع ترحيل `DRAFT`/`PREPARED` إلى الدفتر العام | `ACCOUNTING_POSTING_SPEC.md` | `PROPOSED` | نعم (ومطابقة `D-ADD-02`) |
| **B1-P12** | العكس المالي المماثل (`Dr ↔ Cr`) مع `UNIQUE(reversal_of_id)` لمنع العكس المزدوج | `ACCOUNTING_POSTING_SPEC.md` | `PROPOSED` | نعم |
| **B1-P13** | قرار نطاق ذمم العملاء (`1150 AR`): معطّلة (`Cash/Bank POS only`) أم مفعّلة للبيع الآجل في v1 | `ACCOUNTING_POSTING_SPEC.md` | `PROPOSED` | نعم (قرار نطاق!) |
| **B1-P14** | معادلة إغلاق `CashSession` ومعالجة العجز/الزيادة (`5410`) ومنع الإغلاق مع وجود عمليات `PREPARED` معلّقة | `ACCOUNTING_POSTING_SPEC.md` | `PROPOSED` | نعم |
| **B1-P15** | الفصل الإلزامي بين مستندات الشراء والمدفوعات الستة (`GRN`, `PurchaseInvoice`, `SupplierPayment`, `PaymentAllocation`, `PurchaseReturn`, `SupplierCreditNote`) | `SUPPLIER_PAYMENT_SPEC.md` | `PROPOSED` | نعم |
| **B1-P16** | إعادة بناء `D27 Model A` للدفعات المقدمة عبر حساب أصل منفصل `1310 Supplier Advances` والتخصيص عبر `PaymentAllocation` | `SUPPLIER_PAYMENT_SPEC.md` | `PROPOSED` | نعم (إعادة اعتماد `D27`) |
| **B1-P17** | قواعد `PaymentAllocation` (جزئي، مقسّم، متعدد الفواتير، فائض الدفع، إلغاء التخصيص بسطر عكسي، واسترداد الرصيد الدائن) | `SUPPLIER_PAYMENT_SPEC.md` | `PROPOSED` | نعم |
| **B1-P18** | حظر `PurchaseReturn` على `GRN` غير مفوتر (`D25`) + خيار الحجز `QUARANTINE` المؤقت + حساب وسيط `1290 Pending Supplier Return` لمرتجع `C-52` | `FINANCIAL_EDGE_CASES.md` | `PROPOSED` | نعم |
| **B1-P19** | مصفوفة الحماية الحدية (منع `Double Reversal`، إعادة تكلفة البيع الأصلية عند مرتجع العميل، حظر `Double/Float`، ومنع إغلاق وردية بعمليات معلّقة) | `FINANCIAL_EDGE_CASES.md` | `PROPOSED` | نعم |

---

## 3. المسائل الحرجة التي تتطلب قراراً صريحاً من المالك (Owner Sign-Off Queue)

1. **السياسة الضريبية في العراق (`B1-P07`):** هل توجد ضريبة قابلة للاسترداد (`1250 Input VAT` / `2150 Output Tax`) أم تُرسمل جميع الرسوم والضرائب ضمن تكلفة الشراء؟
2. **نطاق ذمم العملاء في v1 (`B1-P13`):** هل الإصدار الأول بيع نقدي/بنكي فقط أم يشمل البيع الآجل والدفعات المقدمة من العملاء؟
3. **التقريب النقدي الورقي (`B1-P04`):** هل نُفعّل تقريب النقد الفعلي لأقرب `250/500 IQD` في حساب مستقل أم يبقى مطابقاً بالـ فلس/دينار؟
4. **معالجة `PPV` / `CCF-04` (`B1-P08`):** الخيار (أ) توزيع تناسبي بين المتبقي (`Inventory`) والمباع (`COGS`)، أم الخيار (ب) كامل الفرق في `5120 PPV`؟
5. **القطع مقابل التقريب (`B1-P03` مقابل `C-47`):** اعتماد `Symmetric HALF_UP` للفواتير و`TRUNCATE + Sweep` للـ `COGS` أم انتظار نص `C-47` الأصلي؟
6. **فائض دفع المورد (`B1-P17`):** منع الفائض عند الإدخال أم تحويله تلقائياً لحساب الدفعات المقدمة `1310`؟
7. **سياسة `D25` المستقبلية (`B1-P18`):** الإبقاء الدائم على حظر إرجاع `GRN` غير المفوتر (مع خيار `QUARANTINE`) أم وضع استثناء بعد استعادة نص `D25`؟
8. **معالجة `FOC` (`B1-P09`):** دمج الكمية المجانية مع المجمع لخفض التكلفة الفعلية للعلبة أم فصلها؟
9. **تحديد مصير المعرّفات المفقودة:** استعادة أو إعادة بناء `CCF-01`, `CCF-08`, `CCF-10`, `D-ADD-02`, `C-53`, ونص `C-52`/`C-54-R` الكامل، وتعارضي `D09`/`D15`.

---

## 4. المخاطر المحاسبية التي لم تُحسم بعد
- **عالية — غياب نصوص `CCF-01`, `CCF-04`, `CCF-08`, `CCF-10`:** قد تحتوي قيوداً تقاطعـية تغيّر تصميم الحسابات الوسيطة (`2120 GRNI`، `1290 Pending Return`، `PPV`).
- **عالية — تعارضا `D09` و`D15` والمعلّقان `D10`/`D14`:** قد تؤثر مباشرة على نطاق المخطط وقيود القبول.
- **عالية — عدم تحديد `C-47`:** اختلاف `TRUNCATE` عن `HALF_UP` أو `FLOOR` في الفواتير والضريبة يغيّر المبالغ الناتجة بمقدار `1` فلس ويفسد تطابق الاختبارات المرجعية.
- **متوسطة/عالية — عدم اكتمال `C-52` و`C-54-R`:** خطر فقد حالات حدية لتوزيع فروق الضريبة في المرتجعات أو قبول إثبات الدفع البنكي.
- **متوسطة — عدم تحديد قواعد `canonical payload` لـ `D28`:** أي اختلاف في ترتيب الحقول أو ترميز الأرقام أو المنطقة الزمنية يُفشل `SHA-256 idempotency`.
- **متوسطة — التحقق المخبري على API 29 (`B-1`):** لم يُتحقق بعد من سلوك `INTEGER` overflow/`CHECK` و`PRAGMA foreign_keys` و`sqlite_version()` على جهاز Android 10 مع `Room 2.7.0`.
