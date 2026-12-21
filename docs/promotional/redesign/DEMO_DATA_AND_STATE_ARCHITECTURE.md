# معمارية البيانات التجريبية وإدارة الحالة (`DEMO_DATA_AND_STATE_ARCHITECTURE.md`)

- **المشروع:** Pharmaceutical Ecosystem — Interactive Product Simulation App
- **المرحلة:** `Phase P2.5 — Product Simulation Redesign & Architecture`
- **الإصدار:** `v1.0-architecture` (`2026-12-21`)
- **النطاق:** `DOCUMENTATION-ONLY`
- **الهدف:** تصميم أبسط معمارية محلية تحقّق **ترابطاً حقيقياً وفورياً بين الأقسام العشرة** دون المبالغة ببناء محرك ERP إنتاجي أو تحويل قاعدة `Room` إلى قاعدة تشغيلية.

---

## 1. القرار المعماري للتخزين: هل نحتاج `Room` أم حالة في الذاكرة + `DataStore`؟

### تقييم الخيارات المتاحة

| الخيار | المزايا | العيوب / المخاطر | الحكم المعماري |
|---|---|---|---|
| **أ. تحويل `Room` (`PharmaDatabase`) لجداول تجارية** | تبقى التعديلات بعد إغلاق التطبيق | **تعقيد ومخاطر كبيرة بلا مبرر:** يتطلب `Schema Migrations` جديدة (تعديل `1.json`)، ويكسر مبدأ فصل التطبيق الترويجي عن قاعدة البيانات، ويزيد تكلفة الصيانة وخطر الأخطاء على `API 29`، كما أنه يناقض هدف «عدم تحويل `Room` لقاعدة تشغيلية» | **مرفوض** |
| **ب. حالة معزولة `rememberSaveable` داخل كل شاشة (الوضع الحالي في P2)** | بسيط جداً | **يفشل في الترابط:** لا يرى المخزون استلام المشتريات، ولا ترى المالية فواتير `POS`، ولا يتزامن جرس التنبيهات | **مرفوض** |
| **ج. `In-Memory SimulationStore` (`StateFlow`) + `DataStore` للتفضيلات فقط** | **فائق البساطة والسرعة والأمان:** مصدر حقيقة وحيد (`Single Source of Truth`) يحدّث كل الشاشات في أقل من ميللي ثانية، يسهل اختباره في JVM، **`Reset Demo`** بسطر واحد، **صفر تأثير على `Room` / `1.json` / `allowBackup=false`** | تعود بيانات الجلسة للحالة الابتدائية عند قتل العملية بالكامل (`Process Death`) — وهو سلوك **إيجابي ومقصود** في تطبيق محاكاة ترويجي يعطي كل عرض جديد أمام صيدلي بدايةً نظيفة! | **معتمد** |

### قرار التخزين النهائي المعتمد
1. **`SimulationStore` (في الذاكرة على مستوى التطبيق عبر `AppContainer`):** يحفظ الحالة التشغيلية الافتراضية للجلسة (`SimulationState`) بصورة غير قابلة للتعديل المباشر (`Immutable State Data Class`) ويُبثّ عبر `StateFlow<SimulationState>`.
2. **`DataStore Preferences` (`pharma_showcase_prefs` — الموجود حالياً):** يبقى **مقصوراً تماماً** على تفضيلات الواجهة الخفيفة (`themePreference`, `hasSeenWelcomeHint`, `exploredSectionIds`, `lastVisitedRoute`). لا يُخزَّن فيه أي فواتير أو مخزون أو بيانات مرضى!
3. **`Room` (`PharmaDatabase` + `1.json`):** يبقى **مجمّداً كما هو دون أي تعديل** (جدول `system_metadata` فقط) التزاماً بسلامة المشروع وسياسة الفصل التام عن الإنتاج.

*(ملاحظة `Backup Safety`: يستمر `android:allowBackup="false"` مع قواعد `backup_rules.xml` و`data_extraction_rules.xml` من **Phase P1.1** دون أي تغيير).*

---

## 2. مبدأ «مصدر الحقيقة الواحد»: الحالة المشتركة مقابل المحسوبة مقابل المحلية

لضمان **عدم وجود أي تناقض بين الأرقام عبر الشاشات العشرة**، تُقسّم البيانات إلى 3 طبقات صارمة:

### الطبقة (1): الحالة المشتركة داخل `SimulationStore` (Primary Mutable Snapshot)
تضم فقط الكيانات الأساسية التي يغيّرها المستخدم وتهم أكثر من قسم:
- `pharmacyProfile` & `branches` (اسم الصيدلية النشطة، الفرع المختار، ساعات العمل).
- `activeRolePreviewId` (الدور المختار لمعاينة تجربة الصلاحيات — عرض بصري فقط).
- `medicines: List<SimMedicine>` (الدليل الدوائي: 14–16 صنفاً نموذجياً غنياً متماسكاً).
- `batches: List<SimBatch>` (الدفعات الفعلية المرتبطة بالأصناف: 20–24 دفعة تغطي كل الحالات: `متاح`، `قريب الانتهاء`، `محجور`، `منتهي`، `تالف معزول`).
- `stockMovements: List<SimStockMovement>` (سجل حركات المخزون الناتج عن الجلسة + عينة ابتدائية).
- `suppliers: List<SimSupplier>` + `focOffers: List<SimFocOffer>`.
- `purchaseOrders: List<SimPurchaseOrder>` (مسودة / طلب `PO` / مستلم `GRN` / مفوتر).
- `activeCart: List<SimCartLine>` + `cartDiscountPercent` + `cartPaymentDraft` (حتى لا تضيع السلة عند التنقل بين `POS` و`المخزون`!).
- `invoices: List<SimSaleInvoice>` (تشمل الفاتورة المرجعية `INV-DEMO-2041` بقيمة `100,000 د.ع = 60,000 نقد + 40,000 بطاقة` + عدة فواتير سابقة متسقة + كل فاتورة يصدرها المستخدم).
- `saleReturns: List<SimSaleReturn>`.
- `prescriptions: List<SimPrescription>` + `pharmacyServices: List<SimPharmacyService>`.
- `financialEntries: List<SimFinancialEntry>` (افتتاحية + سدادات الموردين + تحصيلات العملاء + كل حركة بيع/مرتجع).
- `staffMembers: List<SimStaffMember>` + `shifts: List<SimShift>` (بما فيها الوردية النشطة الواحدة `activeShift`).
- `archivedDocuments: List<SimArchivedDocument>` + `officeTasks: List<SimOfficeTask>`.
- `reviewedAlertIds: Set<String>` + `customAlerts: List<SimAlert>` (مثل تنبيه تلقائي عند عزل دفعة أو فرق جرد!).
- `activityCounters` (أرقام تسلسلية نظيفة مثل `nextInvoiceSeq`, `nextPoSeq`, `nextBatchSeq`, `nextDocSeq`).

### الطبقة (2): القيم المشتقة والمحسوبة (`Derived Read Models — SimulationSelectors`)
**ممنوع تخزين هذه القيم كأرقام مكتوبة يدوياً في `DemoDataSource`!** بل تُحسب لحظياً بدوال نقية (`pure functions`) من `SimulationState`:
- `stockByMedicine(medicineId)` ← مجموع `availableQty` للدفعات الصالحة (`isDispenseEligible`) لهذا الصنف.
- `inventoryValuationIqd()` ← مجموع (`availableQty * effectiveUnitCostIqd`) لكل دفعة صالحة.
- `nearExpiryBatches()` / `quarantinedBatches()` / `expiredBatches()` ← ترشيح مباشر من `batches` (فإذا كان الرقم في لوحة التحكم `4 دفعات قريبة الانتهاء` فستجد في الجدول **4 صفوف بالضبط**!).
- `activeAlerts()` ← تجميع تنبيهات مولدة آلياً من الحالة الحية (`دفعات قريبة الانتهاء`، `دفعات محجورة`، `طلبات PO جاهزة للاستلام`، `فرق جرد وردية`) مع استبعاد `reviewedAlertIds`.
- `shiftExpectedCashIqd(shift)` ← `openingCash + cashSales - cashReturns + arCollections - cashSupplierPayments`.
- `supplierBalanceIqd(supplierId)` ← `invoicedPurchaseTotal - supplierPaymentsTotal`.
- `dailySalesSummary()` و`topMovingMedicines()` و`expiryRiskBuckets(30/60/90)` ← مشتقة مباشرةً من `invoices`, `saleReturns`, `batches` (+ سلسلة تاريخية مسمّاة صراحةً `historicalBaselineDays` للأيام الستة السابقة!).
- `globalSearch(query)` ← فهرسة فورية عبر الأدوية والدفعات والموردين والفواتير وأوامر الشراء والوصفات.

### الطبقة (3): الحالة المحلية المؤقتة للواجهة (`Screen-Local UI State`)
تبقى داخل الشاشة المعنية عبر `remember` / `rememberSaveable` ولا داعي لرفعها للمخزن المشترك:
- التبويب المختار حالياً داخل القسم، نص البحث الجاري في جدول، مرشحات العرض (`FilterChips`)، عمود الفرز، السطر المحدد لفتح `BottomSheet`، ومسودات الحقول قبل ضغط `حفظ`.

---

## 3. نموذج العلاقات الأساسية (`Conceptual Entity Relationships`)

```text
SimSupplier (1) ──── (N) SimPurchaseOrder (1) ──── (N) SimPurchaseLine
     │                          │                         │
     │ (مفوتر / سداد)           │ (اعتماد GRN)            │ (إضافة دفعة بتكلفة FOC)
     ▼                          ▼                         ▼
SimFinancialEntry        SimArchivedDocument        SimBatch (N) ──── (1) SimMedicine
     ▲                          ▲                         │                   ▲
     │ (مبيعات / مرتجعات)       │ (فاتورة / إيصال)        │ (FEFO صرف / عزل)  │
     │                          │                         ▼                   │
SimSaleInvoice (1) ── (N) SimSaleLine               SimStockMovement     SimPrescriptionLine
     │                                                    ▲                   │
     └── (0..N) SimSaleReturn ──(إعادة للمعزول)───────────┘                   │
                                                                    (تحويل للسلة POS)
SimShift (1) ──── (N) SimSaleInvoice / SimSaleReturn
```

---

## 4. التدفق الإلزامي المترابط (`End-to-End Connected Workflow`)

هذه هي الدورة الكاملة التي تجعل المحاكاة مقنعة فعلاً، مع **كل عملية كـ `Atomic State Transition`** داخل `SimulationStore`:

1. **`createPurchaseOrder(supplierId, lines)`** *(القسم 5)*  
   ← يُنشئ `SimPurchaseOrder` بحالة `ORDER_CREATED` ويولّد تنبيه متابعة في `Dashboard`.
2. **`receivePurchaseOrder(poId, receivedBatches)`** *(القسم 5 ← 3 ← 9 ← 1)*  
   ← ينتقل `PO` إلى `GOODS_RECEIVED`.  
   ← يحسب **التكلفة الفعلية للوحدة بعد البونص `FOC`** (`ShowcaseDemoCalculators.effectiveUnitCostAfterFoc`).  
   ← ينشئ دفعات `SimBatch` جديدة بالأرقام والتواريخ المدخلة ويضيفها لـ `state.batches`.  
   ← يضيف سجلات `SimStockMovement(type = GRN_IN)`.  
   ← يولّد مستند `GRN` داخل `archivedDocuments` *(القسم 9)*.  
   ← **انعكاس فوري:** يرتفع رصيد الدواء في `sec_02`، تظهر الدفعات في `sec_03` وتصبح مؤهلة لـ `FEFO`، وترتفع قيمة المخزون في `sec_01` و`sec_10`.
3. **`invoicePurchaseOrder(poId)`** *(القسم 5 ← 7)*  
   ← ينتقل `PO` إلى `INVOICED`، ويسجّل التزام مورد `SimFinancialEntry(type = SUPPLIER_INVOICE)` يزيد ذمة المورد في `sec_07`.
4. **`completeSaleFromCart(paymentMode, cashAmount, cardAmount, creditAmount)`** *(القسم 4 ← 3 ← 7 ← 8 ← 9 ← 1 ← 10)*  
   ← يتحقق أولاً من كفاية الرصيد الصالح للبيع لكل سطر (بمنع السحب من `QUARANTINED / EXPIRED / DAMAGED_ISOLATED`).  
   ← يختار الدفعات تلقائياً وفق **`FEFO`** (`ShowcaseDemoCalculators.simulateFefoPick`) ويخصم `availableQty` منها.  
   ← يسجل `SimStockMovement(type = SALE_OUT)` لكل دفعة مسحوبة.  
   ← ينشئ `SimSaleInvoice` بتفصيل السطور وتوزيع الدفع (`Split Tender`) وتكلفة البضاعة التقديرية (`COGS`).  
   ← يضيف `SimFinancialEntry` للمبيعات/الذمم ويحدّث رصيد الصندوق المتوقع في `activeShift` *(القسم 8)*.  
   ← يضيف مستند الفاتورة إلى `archivedDocuments` *(القسم 9)* ويفرّغ `activeCart`.  
   ← **انعكاس فوري:** تنخفض الكميات في `sec_02/sec_03`، يرتفع عدّاد اليوم في `sec_01`، وعمود اليوم في `sec_10`، والنقد المتوقع في `sec_08`!
5. **`processSaleReturn(invoiceId, returnAmountOrItems, reason)`** *(القسم 4 ← 3 ← 7 ← 8 ← 9 ← 1)*  
   ← يحسب الرد النسبي الدقيق باستخدام **`allocateProportionalRefund`** (`BigInteger` Largest Remainder).  
   ← ينشئ `SimSaleReturn`، ويعيد الكمية المرتجعة كدفعة/وعاء **`معزول للمراجعة (Quarantine)`** *(لا يعود مباشرةً للبيع!)* مع `SimStockMovement(type = RETURN_TO_QUARANTINE)`.  
   ← يسجّل `SimFinancialEntry(type = SALE_REFUND)` ويخصم الجزء النقدي من صندوق `activeShift`.  
   ← يولّد إيصال مرتجع في `archivedDocuments` وتنبيه مراجعة جودة في `Dashboard`.
6. **`quarantineBatch / releaseBatch / adjustStock`** *(القسم 3 ← 2 ← 4 ← 1)*  
   ← ينقل الكميات بين الأوعية مع سجل حركة إلزامي؛ بمجرد العزل تنقص الكمية المتاحة للبيع في `POS` فوراً.
7. **`closeActiveShift(countedCashIqd, note)`** *(القسم 8 ← 7 ← 9 ← 1)*  
   ← يحسب الفرق (`counted - expected`) ويغلق الوردية، يولّد **محضر تسليم وردية** في `archivedDocuments`، وينشئ تنبيهاً إدارياً إذا كان الفرق `!= 0`، ويسمح بفتح وردية جديدة.
8. **`recordSupplierPayment / collectCustomerDebt`** *(القسم 7 ← 5 ← 8)*  
   ← يخفض الذمة، يضيف حركة مالية، ويعدّل الصندوق النقدي إذا كان الدفع نقداً.
9. **`convertPrescriptionToCart(rxId)`** *(القسم 6 ← 4)*  
   ← يتحقق من الرصيد الحي لكل صنف في الوصفة، يملأ `activeCart` بالبنود المتوفرة، وينقل المستخدم مباشرةً إلى `POS`.
10. **`resetSimulation()`** *(من `SimulationControlSheet`)*  
    ← يعيد `StateFlow` بالكامل إلى اللقطة الأولية الحتمية `SimulationSeedData.createInitialState()` ويفرغ التنقل الاختياري من الإشعارات العالقة — مع **الحفاظ** على تفضيل المظهر (`ThemePreference`) في `DataStore`.

---

## 5. ضمانات الاتساق ومنع التناقض (`Consistency Invariants`)

تُفرض هذه الثوابت داخل **`SimulationReducer` / `SimulationStore`** (وتُختبر بوحدات اختبار `Unit Tests` مباشرةً!):

1. **ممنوع الكميات السالبة:** `availableQty >= 0 && reservedQty >= 0 && damagedQty >= 0 && isolatedQty >= 0` لكل دفعة.
2. **صفر صرف غير مؤهل:** `POS` و`FEFO` لا يختاران أبداً دفعة حالتها `EXPIRED` أو `QUARANTINED` أو `DAMAGED_ISOLATED` أو `daysToExpiry <= 0`.
3. **حفظ القيمة النقدية للمجزأ والمرتجع:** `cashIqd + cardIqd + creditIqd == invoice.netTotalIqd` دائماً؛ وعند المرتجع النسبي `refundCash + refundCard + refundCredit == refundTotalIqd` دائماً (مع `Largest Remainder`).
4. **اتساق الأرقام الكلية:** **تُحظر تماماً** أرقام `KPI` الصلبة مثل `"1,420"` أو `"96 دفعة"` بجانب قائمة لا تضم إلا 10 أصناف أو 8 دفعات. كل مؤشر تشغيلي يعكس حجم المصفوفة الفعلية أو يُوسم بوضوح كـ `بيانات مقارنة تاريخية افتراضية` (مثل مبيعات الأيام الستة الماضية!).
5. **أثر وحيد لكل انتقال (`Single Source Transition`):** يُمنع استدعاء تحديثين يدويين منفصلين من الـ UI؛ الواجهة تستدعي أمراً دلالياً واحداً فقط (`store.receivePurchaseOrder(...)`)، والمخزن يحدّث كل القوائم المتأثرة ذرّياً داخل `_state.update { ... }`.
6. **عزل تام عن البيانات الحقيقية والإنتاج:** كل كلاس يحمل لاحقة/حزمة واضحة `simulation` (`com.example.simulation.*`)، وكل الأسماء المرجعية للأدوية والمرضى والأطباء والموردين والفروع افتراضية وتنتهي أو تُوسم بصراحة بـ `بيانات افتراضية / DEMO`.

---

## 6. استراتيجية البيانات الأولية (`SimulationSeedData`)

لبناء تجربة غنية دون ازدحام، تبدأ المحاكاة باللقطة التالية:
- **`1`** صيدلية رئيسية (`صيدلية النخيل النموذجية`) + **`1`** فرع تخطيطي مستقبلي (`فرع الكرادة`).
- **`14`** دواءً ومنتجاً متنوعاً (مسكنات، مضادات، مزمنة، فيتامينات، عناية) ببدائل علمية وأشكال عبوات مختلفة.
- **`22`** دفعة موزّعة بواقعية بين: `متاح` (`14`)، `قريب الانتهاء` (`4`)، `محجور` (`2` منها `B-2409-Q`)، `منتهي` (`1` مثل `B-2401-X`)، `تالف معزول` (`1`).
- **`4`** موردين افتراضيين + **`4`** عروض `FOC` + **`3`** أوامر شراء (`1` مسودة/طلب `PO-2026-105` جاهز لتجربة الاستلام، `1` مستلم `PO-2026-104` جاهز للفوترة، `1` مكتمل `PO-2026-099`).
- **`1`** فاتورة مرجعية للمرتجع المجزأ (`INV-DEMO-2041`: `100,000 = 60,000 نقد + 40,000 بطاقة`) + **`4`** فواتير يومية افتراضية تشكل نشاط اليوم الابتدائي.
- **`6`** أيام تاريخية سابقة ثابتة للمقارنة في الرسم البياني، **بينما عمود «اليوم» يُحسب 100% من `invoices - saleReturns` الحية!**
- **`3`** وصفات طبية افتراضية (بأسماء رمزية مثل `مريض افتراضي #104`) + **`4`** خدمات صيدلانية نموذجية.
- **`4`** موظفين + **`1`** وردية صباحية مفتوحة + **`2`** ورديتين مجدولتين.
- **`5`** مستندات مؤرشفة ابتدائية + **`4`** قوالب جاهزة + **`4`** مهام إدارية.
- **حجم الذاكرة المتوقع:** أقل من `200 KB` في الذاكرة — أداء لحظي حتى على الأجهزة الاقتصادية (`Samsung Galaxy A7 2018` / `API 29`).

---

## 7. هيكل الحزم المقترح (عند بدء التنفيذ — لا يُنفذ الآن)

```text
app/src/main/java/com/example/
├── simulation/
│   ├── model/         (SimulationState + كيانات المحاكاة العشرة)
│   ├── engine/        (SimulationStore + SimulationReducer + SimulationSelectors)
│   ├── seed/          (SimulationSeedData — اللقطة الابتدائية المتسقة)
│   └── calc/          (إعادة استخدام/توسيع ShowcaseDemoCalculators النقية)
├── ui/
│   ├── shell/         (WorkspaceShell, TopUtilityBar, AdaptiveSidebar, GlobalSearch, Notifications, DemoControlSheet)
│   ├── components/    (PharmaDataTable, DocumentPreviewSurface, MasterDetailSplit, KpiStrip, InteractiveCharts)
│   └── modules/       (admin, medicines, inventory, pos, purchasing, prescriptions, finance, shifts, office, analytics, guide)
├── designsystem/      (مُحتفظ به مع إضافة tabular numerals + workspace widths)
├── data/showcase/     (يُحتفظ فقط بـ DataStoreShowcasePreferencesRepository!)
└── database/          (مجمّد تماماً دون أي تعديل — system_metadata فقط)
```
