# G1 — المواصفة المرجعية لتجربة لوحة التحكم (Dashboard Experience Spec)

> **الشاشة المرجعية الأولى:** `WorkspaceDashboardScreen` (`app/src/main/java/com/example/ui/dashboard/WorkspaceDashboardScreen.kt` — القسم `01 / sec_01`)  
> **القاعدة الحاكمة:** **100% بيانات حقيقية حية** مشتقة حصراً من `SimulationSelectors` و`SimulationR4Selectors` و`SimulationState` — **صفر أرقام ترويجية أو وهمية أو مؤشرات نسبة نمو مخترعة.**

---

## 1. جرد البيانات الحقيقية المتاحة فعلياً (Verified Source Binding)

كل عنصر بصري في هذه المواصفة مربوط بمصدره الفعلي المقرأ في `WorkspaceDashboardScreen.kt`:

| العنصر البصري | المصدر البرمجي الفعلي |
|---|---|
| اسم الصيدلية والتاريخ | `"صيدلية النخيل النموذجية"` + `state.currentDateLabel` |
| حالة الوردية النشطة | `activeShift = state.shifts.firstOrNull { it.id == state.activeShiftId }` (`labelAr`, `shiftCode`, `pharmacistName`) |
| صافي مبيعات اليوم وعدد الفواتير | `analytics.liveTodayNetSalesIqd`, `analytics.invoiceCount` |
| صندوق الوردية المتوقع | `SimulationSelectors.shiftExpectedCashIqd(state, it.id)` |
| المخزون المتاح وقيمته | `buckets.available`, `buckets.reserved`, `buckets.damaged`, `buckets.isolated` + `analytics.sellableInventoryValueIqd` |
| تنبيهات قرب الانتهاء | `nearExpiry.size` (`SimulationSelectors.nearExpiryBatches(state)`) |
| طلبات الشراء المفتوحة | `openPos` (`ORDERED` / `PARTIALLY_RECEIVED`) + `state.suppliers.size` |
| ذمم الموردين والتنبيهات النشطة | `finance.supplierPayablesIqd`, `alerts.size` (`SimulationSelectors.activeAlerts(state)`) |
| سلسلة المبيعات (آخر 7 أيام) | `analytics.dailySeries` (`List<SimDailySalesPoint>`) + `isLiveToday` |
| الملخص المالي والوصفات | `finance.netSalesIqd`, `estimatedCogsIqd`, `estimatedGrossProfitIqd`, `cashSalesNetIqd`, `cardSalesNetIqd`, `customerReceivablesIqd`, `supplierPayablesIqd`, `demoExpensesTotal`, `rxStats.pendingActionCount`, `rxStats.dispensedCount` |
| أحدث الفواتير ومعاينتها | `state.invoices.take(6)` → `InvoicePreviewSheet` باستخدام `DocumentPreviewSurface` |
| التنبيهات القابلة للمراجعة | `alerts` (`SimAlertSeverity`) + إجراء `onReviewAlert(alert.id)` + فتح القسم `relatedSectionId` |

> **ملاحظة نزاهة بيانات:** لا يُعرض سهم نسبة مئوية (`+12%`) إلا إذا حُسب فعلياً من مقارنة `liveTodayNetSalesIqd` بمتوسط الأيام المرجعية في `analytics.dailySeries` (مع عبارة صريحة *"مقارنة بمتوسط الأيام المرجعية"*، وإن غابت أيام مرجعية كافية يُعرض *"لا توجد مقارنة مرجعية كافية"*).

---

## 2. الهيكل البصري الجديد وتجربة الطبقات (Visual Blueprint)

### أ) الخلفية والترويسة (`Ambient Canvas + Header`)
- **الخلفية:** تبقى `#F3F6F5` (فاتح) / `#0C1211` (داكن) مع **غسلة إضاءة زمردية علوية ناعمة** (`Brush.verticalGradient` تبدأ من `primary.copy(alpha = 0.06f)` في الفاتح و`0.09f` في الداكن وتتلاشى تماماً خلال ارتفاع ~`220.dp`).
- **الترويسة:** `PharmaPageHeader` بدون بطاقة ثقيلة، مع شارة حالة الوردية النشطة كنقطة نبض هادئة (`●` زمردية إن كانت مفتوحة أو كهرمانية إن كانت مغلقة — **نقطة ثابتة أو تنفس بطيء فقط عند إتاحتها وبدون إزعاج**).
- **الإجراءات السريعة (Quick Actions):** صف مريح (`>= 48.dp`) يحتفظ بالأزرار الحالية نفسها (`dash_quick_pos` الأساسي الممتلئ، و`dash_quick_inventory` و`dash_quick_purchasing` الثانوية المحددة) مع إضافة `graphicsLayer` لاستجابة ضغط `0.985f`.

### ب) البطاقة الرئيسية الواحدة — نبض اليوم التشغيلـي (`Operational Hero Card`)
> **لماذا هذا هو أكبر فرق بصري؟** بدلاً من 6 مربعات متماثلة تماماً، تبرز **بطاقة Hero واحدة فقط** أعلى المؤشرات تجمع أهم رقمين لحظيين للصيدلي (مرتبطين 100% بالبيانات الحية):
- **التدرج والعمق:**
  - *فاتح:* `#0B5D42 → #084430` مع توهج `#1E7E5F` (`18%`) في الزاوية البدائية العليا وحد شفاف أبيض (`14%`).
  - *داكن:* `#0F3526 → #0B2219` مع حد `#5BC999` (`24%`).
  - ظل ناعم `elevation = 2.dp` (البطاقة الوحيدة ذات هذا التدرج الكثيف).
- **المحتوى (كله حي من `SimulationSelectors`):**
  1. **الرقم البؤري:** *صافي مبيعات اليوم الحي* (`analytics.liveTodayNetSalesIqd`) بخط `Cairo` كبير `tnum` وحركة تغيير رقمي سلسة عند صدور فاتورة جديدة.
  2. **البيان الثانوي المباشر:** *عدد الفواتير المسجلة* (`analytics.invoiceCount`) + شارة فرق حقيقية (إن توفرت أيام مرجعية في `dailySeries`).
  3. **الركيزة الثانية داخل الـ Hero (بفاصل شفاف رقيق):** *صندوق الوردية المتوقع* (`activeShiftExpectedCash`) + اسم الصيدلي أو تنبيه *"الوردية مغلقة"*.
  4. **مصغّر الاتجاه (`Mini Sparkline` اختياري في Expanded/Medium):** خط منحني هادئ يرسم `analytics.dailySeries` بالأبيض الشفاف (`65%`) خلف/بجانب الرقم دون منافسة القراءة.
  5. **زرّا وصول مباشر:** النقر على قسم المبيعات يفتح `POS`، والنقر على الصندوق يفتح `STAFF_SHIFTS`.
- **حفاظ كامل على الاختبارات:** الإبقاء على `testTag("dash_kpi_sales")` و`testTag("dash_kpi_shift_cash")` على المنطقتين التفاعليتين داخل الـ Hero.

### ج) شبكة المؤشرات التشغيلية الثانوية (4 بطاقات `KpiStripCell` مطوّرة)
تُعرض أسفل الـ Hero باستخدام `PharmaResponsiveKpiGrid` (`2` أعمدة على Compact 360dp، و`4` أعمدة على Expanded 1024dp، و`2×2` على Medium 768dp) مع **تفعيل الأيقونات المدمجة في `KpiStripCell`**:
1. **المخزون المتاح للبيع** (`dash_kpi_stock`) — أيقونة `Inventory2` + قيمة `buckets.available` + `sellableInventoryValueIqd` + شريط توزيع أوعية المخزون المصغر (`4px Stacked Bar`: متاح/محجوز/تالف/معزول).
2. **تنبيهات قرب الانتهاء** (`dash_kpi_expiry`) — أيقونة `Schedule` / `WarningAmber` + `nearExpiry.size` + تلميح `FEFO` + لون دلالي كهرماني عند وجود دفعات.
3. **طلبات شراء مفتوحة** (`dash_kpi_open_po`) — أيقونة `LocalShipping` + `openPos.size` + عدد الموردين.
4. **ذمم الموردين** (`dash_kpi_payables`) — أيقونة `AccountBalanceWallet` + `finance.supplierPayablesIqd` + `alerts.size` تنبيهات نشطة.

### د) لوحة اتجاه المبيعات التفاعلية (`SalesTrendPanel` + `PharmaBarTrendChart v2`)
- **ترقية الرسم البياني:**
  - تدرج عمودي ناعم لعمود اليوم الحي (`#1E7E5F → #0B5D42` فاتح / `#7CE0B4 → #5BC999` داكن).
  - حركة نمو واحدة عند الظهور (`0f → 1f`, `420ms`، معطل عند `reducedMotion`).
  - **تفاعل اللمس والمعاينة (`Tap / Scrub Tooltip`):** عند نقر الصيدلي على أي عمود، تضيء هالة خفيفة خلف العمود (`12%`) وتظهر بطاقة Tooltip طافية صغيرة فوقه تعرض: اسم اليوم + المبلغ الكامل بـ `IQD` + نوع اليوم (*مرجعي ثابت* vs *حي محسوب من الفواتير*) + الفرق عن المتوسط المرجعي.
  - إضافة اهتزاز لمسي خفيف (`TextHandleMove`) عند الانتقال بين عمود وآخر.

### هـ) لوحة الملخص المالي التقديري (`FinancialSnapshotPanel`)
- **إضافة شريط هيكل بصري علوي واحد (`Composition Bar` ارتفاع `8.dp`):** يعرض نسبة التكلفة التقديرية (`COGS`) مقابل مجمل الربح التقديري داخل `netSalesIqd`؛ مع إبقاء صف **"مصروفات تجريبية (معزولة)"** بفاصل واضح وشارة كهرمانية حتى لا يُخلط مع المبيعات أبداً!
- تبقى جميع الصفوف الحالية التسعة (صافي المبيعات، COGS، مجمل الربح، المصروفات المعزولة، النقد، البطاقة، ذمم العملاء، ذمم الموردين، الوصفات بانتظار/مصروفة) واضحة وبأرقام `tnum`.

### و) الجداول الحية أسفل اللوحة (`Alerts`, `Open POs`, `Recent Invoices`)
- **التنبيهات الحية (`alerts`):** تظل واضحة بأزرار `مراجعة` / `فتح` (`>= 48.dp`). عند الضغط على *مراجعة*، يتلاشى الصف بحركة `shrinkVertically + fadeOut (180ms)` ويهتز العدّاد برقم جديد.
- **طلبات الشراء المفتوحة وأحدث الفواتير:** الإبقاء على `PharmaDataTable` الموحد؛ صفوفها تكتسب مؤشر تحديد `Start` (`3.dp`) عند التفاعل/Hover، وتفتح الفاتورة `InvoicePreviewSheet` (`DocumentPreviewSurface`) بحافته الزمردية العلوية وختم `DEMO` وارتفاع ظل طبقي هادئ (`2.dp`).

---

## 3. السلوك المتجاوب عبر المقاسات الثلاثة

| المقاس | العرض المرجعي | توزيع Hero + KPIs | توزيع الرسم + الملخص المالي | توزيع الجداول السفلية |
|---|---|---|---|---|
| **Compact (هاتف)** | `360dp – 412dp` | `Hero` بعرض كامل (المبيعات أعلى + الصندوق أسفلها أو بعمودين متوازنين) + شبكة KPIs بعمودين (`2×2`) | عمودي متراص: الرسم البياني ثم الملخص المالي | عمودي متراص (صفوف `compactRowContent` واضحة `>= 50.dp`) |
| **Medium (لوحي عمودي / قابل للطي)** | `600dp – 839dp` | `Hero` بعرض كامل (المبيعات والصندوق جنباً إلى جنب مع Sparkline صغير) + شبكة KPIs بعمودين أو 4 أعمدة حسب العرض المتاح | عمودي أو `50/50` فوق `840.dp` (كما هو مطبق الآن) | عمودي متراص حتى `899.dp` |
| **Expanded (لوحي أفقي)** | `1024dp – 1440dp` | `Hero` أفقي فخم (مع Sparkline) + شبكة KPIs في صف واحد (`4` أعمدة) | جنباً إلى جنب (`0.58f` رسم بياني / `0.42f` ملخص مالي) | جنباً إلى جنب (`0.5f` طلبات الشراء / `0.5f` أحدث الفواتير) |

---

## 4. الحالات البصرية والتفاعلية الكاملة (States Matrix)

| الحالة | السلوك التصميمي المطلوب |
|---|---|
| **حالة البيانات الأولية (`Seeded`)** | عرض الـ Hero، نمو أعمدة الرسم `420ms` مرة واحدة، شارة الوردية النشطة، وتنبيهات حية جاهزة للمراجعة. |
| **حالة بعد بيع جديد (تحديث حي)** | انتقال رقمي عمودي (`6.dp + fade`) لمبيعات اليوم وصندوق الوردية، نمو عمود اليوم الحي بسلاسة، وظهور الفاتورة الجديدة أعلى جدول الفواتير. |
| **حالة عدم وجود وردية مفتوحة** | يتحول لون شارة الوردية وركيزة الصندوق في الـ Hero إلى لهجة كهرمانية واضحة مع اختصار مباشر لـ `STAFF_SHIFTS` لفتح وردية جديدة. |
| **حالة عدم وجود تنبيهات (`alerts.isEmpty()`)** | عرض `EmptyState` زمردي هادئ (*"كل المؤشرات مستقرة حالياً"*) — بدون فراغ مكسور أو أخطاء. |
| **حالة `Reduced Motion`** | إلغاء نمو الأعمدة والانزلاق وتحديث الأرقام لحظياً مع الإبقاء التام على التدرجات والـ Tooltip عند النقر. |
| **الوضع الداكن (`Dark Theme`)** | تباين نص أبيض ناعم `#E8F0ED` داخل Hero عميق `#0F3526→#0B2219` وحدود `#2B3E38` واضحة حول الجداول بدل الاعتماد على الظلال. |

---

## 5. معايير القبول عند تنفيذ المواصفة مستقبلاً (G3 Acceptance Criteria)

- عدم حذف أو تغيير أي `testTag` قائم في `WorkspaceDashboardScreen` (`workspace_dashboard`, `dash_quick_*`, `dash_kpi_*`, `dashboard_sales_trend_chart`, `dashboard_invoice_preview_sheet`).
- مطابقة 100% لجميع الأرقام مع `FinanceWorkspaceScreen` و`AnalyticsWorkspaceScreen` (مصدر حقيقة واحد عبر `SimulationSelectors`).
- نجاح جميع اختبارات `Robolectric` القائمة + اختبارات جديدة لـ: Tooltip الرسم البياني، نمط `Reduced Motion`، وحالة غياب الوردية.
- **عدم وجود أي زيادة تتجاوز `100 KB` في APK** وعدم إضافة أي مكتبة خارجية في G3.
