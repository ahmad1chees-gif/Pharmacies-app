# G1 — خارطة الطريق التنفيذية (Implementation Roadmap)

> **المبدأ التنفيذي:** ترقية تدريجية محكمة (**مكوّن ← شاشة مرجعية ← تعميم ← تحقق حقيقي**) تمنع الانحدار الوظيفي، وتحافظ على استقرار محرك `SimulationStore` و`Room` وعدم المساس بأي بيانات أو صلاحيات.

---

## 1. المراحل المقترحة بعد اعتماد G1

| المرحلة | النطاق والأولوية | الملفات المتوقعة للتعديل (تقديري) | المخاطر | معيار التحقق والإغلاق |
|---|---|---|---|---|
| **G2 — الأساسيات البصرية والحركية (P0)** | إضافة توكنات العمق والتدرج الزمردي (`Hero`, `specularBorder`, `chartLiveTop`) في `Color.kt`/`Elevation.kt`، إضافة `LocalPharmaReducedMotion`، توسيع `PharmaMotion`، ترقية `KpiStripCell` (أيقونات + `press scale` + `emphasis = HERO/STANDARD`)، وترقية `PharmaTabStrip` (مؤشر منزلق ناعم). **اختياري:** مفتاح *"المؤثرات البصرية"* داخل `SimulationControlSheet` دون تعديل `Room` أو `SimulationStore`. | `Color.kt`, `Elevation.kt`, `Theme.kt`, `BusinessSurfaces.kt`, `PharmaControls.kt`, `WorkspaceOverlays.kt` | **منخفضة:** قد تتأثر بعض اختبارات UI إن تغيرت ارتفاعات أو `testTag` — الحل: الحفاظ على كل `testTag` و`>= 48.dp`. | نجاح كامل اختبارات JVM/Robolectric + `lintDebug` (0 أخطاء) + `assembleDebug` + فرق حجم APK `<= 100 KB`. |
| **G3 — تنفيذ الشاشة المرجعية Dashboard (P0)** | تطبيق `G1_DASHBOARD_EXPERIENCE_SPEC.md` على `WorkspaceDashboardScreen.kt` + ترقية `PharmaBarTrendChart` في `PharmaCharts.kt` (تدرج لوني + نمو `420ms` مرة واحدة + Tooltip تفاعلي عند اللمس/السحب + Sparkline حقيقي). إضافة `AnimatedVisibility` عند مراجعة التنبيه. | `WorkspaceDashboardScreen.kt`, `PharmaCharts.kt`, `AdminWorkspaceScreen.kt` (إصلاح شبكة KPI في `ShiftAndAlertsTab`). | **منخفضة–متوسطة:** التأكد من محاذاة Tooltip داخل عرض `360dp` وعدم قصّ الأرقام بـ `RTL`، ومن أن اختبار النقر لا يتعطل بالتحريك. | اختبارات Robolectric جديدة (Tooltip، Reduced Motion، غياب الوردية، مطابقة الأرقام مع Finance/Analytics) + بناء ناجح ومراجعة دقة البيانات. |
| **G4 — توحيد المكونات والرسوم وتوسعة POS & Analytics (P1)** | نقل `ProportionalBarRow` إلى `PharmaCharts.kt` مع حركة تعبئة لطيفة. تعميم `PharmaResponsiveKpiGrid` في `Medicines` و`Inventory`. إضافة **Stacked Bar** لأوعية المخزون (`Inventory`) و**Composition Bar** للمالية (`Finance`). تحسين `PosCartCheckoutPanel` (استبدال `LazyRow` في اللوحة الجانبية الضيقة بـ `FlowRow` مريح + نبضة عدّاد السلة). تعزيز `PharmaTabStrip` و`PharmaDataTable` (مؤشر تحديد `3.dp` على حافة Start). | `PharmaCharts.kt`, `PharmaDataTable.kt`, `MedicinesWorkspaceScreen.kt`, `InventoryWorkspaceScreen.kt`, `FinanceWorkspaceScreen.kt`, `PosCartCheckoutPanel.kt`, `AnalyticsWorkspaceScreen.kt`, `AnalyticsChartsAndSheets.kt` | **متوسطة:** الحفاظ على عدم تداخل أي `LazyRow` مع `verticalScroll`؛ ومراجعة التفاف أزرار التقرير في ترويسة Analytics على `360dp`. | نجاح اختبارات التكامل R3/R4/R5/V4.2 + اختبار تفاعل السلة وتبويبات Analytics. |
| **G5 — التعميم البصري لباقي الأقسام والهيكل العام (P2)** | ترقية انتقال الوحدات في `WorkspaceShell.kt` (`fade + slight RTL slide`). إضافة شريط مراحل بصري مصغر (PO -> GRN -> Invoice) في `Purchasing` ومؤشر حالة مصغر في `Prescriptions`. إبراز بصري لحالة الجرد الأعمى وشارات RBAC في `StaffShifts`. فصل شريط الملخص عن شرائح الفلترة في `DigitalOffice`. إضافة **2.5D Vector Empty States** خفيفة (`<= 40 KB`) + (اختياري) دمج أيقونات `Lucide` المختارة مع شاشة **تراخيص المصادر المفتوحة**. | `WorkspaceShell.kt`, `PurchasingWorkspaceScreen.kt`, `PrescriptionsWorkspaceScreen.kt`, `StaffShiftsWorkspaceScreen.kt`, `DigitalOfficeWorkspaceScreen.kt`, `res/drawable/ic_*` (اختياري) | **منخفضة–متوسطة:** الحفاظ الصارم على أن `BackHandler` يعمل مع انتقالات `WorkspaceShell` وأن كل رسم Vector `<= 5 KB`. | بناء كامل + اختبارات جميع الأقسام 01–10 + التحقق من الامتثال لتراخيص `ISC/MIT` إذا أُضيفت أي أيقونة `Lucide`. |
| **G6 — التحقق البصري الفعلي وضبط الأداء على API 29 (Gate)** | تشغيل APK النهائي على **جهاز فعلي Samsung Galaxy A7 (2018) / Android 10 (API 29)** + محاكي/لوحي بعروض `360dp / 412dp / 768dp / 1024dp` في الوضعين الفاتح والداكن ووضعي الحركة العادية والمخففة. قياس Frame Time (`dumpsys gfxinfo` / Macrobenchmark إن أمكن)، الذاكرة، والبطارية، وتوثيق لقطات شاشة حقيقية قبل الإقرار النهائي. | لا تغييرات معمارية — إصلاحات ضبط دقيقة فقط بناءً على نتائج القياس الحقيقي. | **تتطلب جهازاً فعلياً خارج بيئة البناء الحالية.** | تقرير G6 بصري وأدائى مدعوم بلقطات شاشة وقياسات Frame Time حقيقية من جهاز فعلي. |

---

## 2. ترتيب التنفيذ الموصى به (أعلى عائد مقابل أقل مخاطرة)

1. **G2 + G3 أولاً** — تعطيان قفزة بصرية ملموسة وفورية للمستخدم في شاشة الدخول الرئيسية (لوحة التحكم) بتكلفة `0` مكتبات جديدة وأقل سطح تعديل.
2. **لا تنتقل إلى G4** قبل مراجعة واعتماد نتيجة G3 (تجنّب التعميم قبل التحقق من الذوق البصري الفعلي).
3. **ابقِ G5 خفيفة ومهنية** — لا تضف 3D حقيقي ولا `Lottie` ولا مؤثرات متكررة في كل شاشة.

---

## 3. المخاطر الرئيسية وخطة التخفيف والتراجع

| الخطر | الاحتمال | الأثر | خطة التخفيف / التراجع (Rollback) |
|---|---|---|---|
| **تضخم التعديلات وفقدان البساطة الطبية** | متوسط | مرتفع | تطبيق قاعدة **بطاقة Hero واحدة فقط**، وإتاحة مقارنة واضحة قبل/بعد. كل مرحلة معزولة في ملفات محددة يسهل التراجع عنها. |
| **تقطيع إطارات (Jank) على Android 10** | منخفض (بسبب رفض Blur و3D) | متوسط | تجنّب `Modifier.blur` على API 29، قصر `Canvas` على رسوم خفيفة مع `remember`، ودعم `LocalPharmaReducedMotion` تلقائياً ويدوياً. |
| **تعارض حركات `AnimatedContent` مع اختبارات Robolectric أو `BackHandler`** | متوسط | متوسط | استخدام `mainClock` في الاختبارات، إبقاء `testTag` ثابتة خارج العناصر المختفية، وعدم حذف `BackHandler` من أي شاشة فرعية. |
| **عدم توفر جهاز فعلي في بيئة البناء** | مؤكد حالياً | متوسط | الفصل الصريح بين اختبارات JVM/Robolectric وبين التحقق البصري الحقيقي؛ تنفيذ G6 فور إتاحة الجهاز أو عبر المالك بعد تثبيت APK. |
| **تراخيص أيقونات خارجية** | منخفض | مرتفع (قانونياً) | الاعتماد الأساسي على Material Icons المدمجة. في حال استيراد أي أيقونة `Lucide` يُرفق نصا رخصتي `ISC/MIT` داخل التطبيق وسجل G1 في نفس التحديث. |

---

## 4. قرارات تحتاج اعتماد المالك قبل بدء G2

1. **موافقة المالك على التوجه الفني** (*Clinical Depth. Calm Precision* — الإبقاء على الهوية الزمردية مع بطاقة Hero واحدة ورفض محرك 3D الحقيقي والأصوات الافتراضية).
2. **قرار حول `Lucide Icons`:** الاكتفاء بأيقونات **Material Icons Extended** المدمجة حالياً (`0 KB` إضافي)، أم اختيار 12–16 أيقونة متخصصة من **Lucide** (`<= 25 KB` مع صفحة تراخيص `ISC/MIT`).
3. **قرار حول `lottie-compose`:** تأجيلها كلياً لصالح Compose `Canvas` (`0 KB`)، أم السماح بتقييم حركة واحدة فقط في مرحلة لاحقة.
4. **قرار حول مفتاح "المؤثرات البصرية":** إضافته كمفتاح هادئ داخل `SimulationControlSheet` فقط (مع احترام إعداد النظام `ANIMATOR_DURATION_SCALE` تلقائياً).
5. **قرار حول تخزين خيار المؤثرات:** استخدام `SharedPreferences` خفيف محلي (أو `DataStore` إن أُجيز) **دون المساس بـ Room أو `SimulationStore` أو `allowBackup="false"`**.
