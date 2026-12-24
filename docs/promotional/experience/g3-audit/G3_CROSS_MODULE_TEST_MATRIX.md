# مصفوفة الاختبار والتحقق الفعلية — Phase G3-E Cross-Module Test Matrix

تُوثّق هذه المصفوفة **ما تم اختباره فعلياً فقط** وفق تقارير `JUnit XML` والشفرة المصدرية للاختبارات داخل `app/src/test/java/com/example/ui/`، وتُظهر بوضوح كل خلية **غير مختبرة (`NOT TESTED`)**.

> **تحذير منهجي:** جميع اختبارات الواجهة المسجلة هي **اختبارات JVM محلية عبر `Robolectric`**. لم يتم إجراء أي اختبار على جهاز فعلي (`Samsung Galaxy A7 2018 / Android 10 / API 29`) أو محاكي Android (`adb`).

---

## 1. ملخص تشغيل التحقق الأخير (Phase G3-E)
| الأمر | النتيجة | التفاصيل الفعلية |
|---|---|---|
| `./gradlew :app:testDebugUnitTest` | `BUILD SUCCESSFUL` (`UP-TO-DATE`) | **`29` حزمة، `139` اختباراً، `0` فشل، `0` أخطاء، `0` متخطى** |
| `./gradlew :app:lintDebug` | `BUILD SUCCESSFUL` (`1 executed, 29 up-to-date`) | **`0` أخطاء، `52` تحذيراً** (`0` داخل `pos`/`inventory`/`medicines`/`purchasing`) |
| `./gradlew :app:assembleDebug` | `BUILD SUCCESSFUL` (`UP-TO-DATE`) | APK: **`23,169,461` بايت (`22.10 MiB`)**، SHA-256: `c2d719d56559c1f471d6e8ccf2e4d4a3e9af4060ae4c13a61140990ac8620ad5` |
| فحص الملفات المحمية | **ناجح** | **`19/19`** بصمة `SHA-256` مطابقة |

---

## 2. مصفوفة الأقسام الأربعة × المقاسات × السمة × الحركة (Robolectric)

| القسم | `360dp` (هاتف) | `768dp` (لوحي عمودي) | `1024dp` (لوحي أفقي) | `1440dp` (شاشة عريضة) | الوضع الفاتح | الوضع الداكن | `AUTO` | `REDUCED` | `API 29` |
|---|---|---|---|---|---|---|---|---|---|
| **`POS`** (`PhaseG3APosRobolectricTest`, 5 اختبارات) | مختبر (Light/AUTO, API 29) | مختبر (Dark/REDUCED, API 36) | مختبر (Light/AUTO & REDUCED) | **غير مختبر** | `360`/`1024` | `768` فقط | مختبر | مختبر | مختبر |
| **`Inventory`** (`PhaseG3BInventoryRobolectricTest`, 5 اختبارات) | مختبر (Light/AUTO, API 29) | مختبر (Dark/REDUCED, API 36) | مختبر (Light/AUTO & REDUCED) | **غير مختبر** | `360`/`1024` | `768` فقط | مختبر | مختبر | مختبر |
| **`Medicines`** (`PhaseG3CMedicinesRobolectricTest`, 7 اختبارات) | مختبر (Light/AUTO, API 29) | مختبر (Dark/REDUCED, API 36) | مختبر (Light/AUTO & REDUCED) | **غير مختبر** | `360`/`1024` | `768` فقط | مختبر | مختبر | مختبر |
| **`Purchasing`** (`PhaseG3DPurchasingRobolectricTest`, 5 اختبارات) | مختبر (Light/AUTO, API 29) | مختبر (Dark/REDUCED, API 36) | مختبر (Light/AUTO & REDUCED) | **غير مختبر** | `360`/`1024` | `768` فقط | مختبر | مختبر | مختبر |

> **فجوات صريحة في المصفوفة:**
> - **الوضع الداكن غير مختبر عند `360dp` أو `1024dp`** في أي من الأقسام الأربعة.
> - **العرض `1440dp` غير مختبر نهائياً** في جميع ملفات الاختبار (`13/13` ملف اختبار UI).
> - **الوضع `REDUCED` غير مختبر عند `360dp` أو `1024dp` في `PhaseR3/R4/R5`**.

---

## 3. مصفوفة السيناريوهات الخمسة العابرة للأقسام

| السيناريو | مختبر بالمحرك (Unit) | مختبر بالواجهة (Robolectric) | الفجوة / ما لم يُختبر |
|---|---|---|---|
| 1. `PO → GRN (FOC) → Inventory → Finance` | نعم (`PhaseR3EngineExtensionUnitTest`, 3) | جزئياً (`PhaseR3ModulesIntegrationRobolectricTest`: `412dp`/`1024dp` Light/AUTO؛ `PhaseG3DPurchasingRobolectricTest`: 5) | لم يُختبر التنقل المباشر من `GRN` إلى الدفعة المستلمة في `Inventory` (الرابط غير موجود أصلاً — `G3E-003`). |
| 2. `POS Sale → FEFO → Inventory / Medicines` | نعم (`SimulationEngineUnitTest`, 9) | جزئياً (`PhaseR3ModulesIntegrationRobolectricTest`؛ `PhaseG3APos`؛ `PhaseG3C`) | لم تُختبر حالة دفعة `daysToExpiry <= 0` وحالتها لا تزال `AVAILABLE` داخل `Medicines` (`G3E-002`). |
| 3. `POS Return → Proportional Refund → QUARANTINED` | نعم (`PhaseP2CalculatorsUnitTest`, 6؛ `SimulationEngineUnitTest`, 9) | جزئياً (`PhaseR3ModulesIntegrationRobolectricTest`؛ `PhaseV3PrecisionPolishRobolectricTest`, 10) | لم يُختبر الحفاظ على كميات المرتجع المختارة بعد إعادة الإنشاء/التدوير (`G3E-007`)، ولا النقر على المرتجع لفتح الدفعة المعزولة. |
| 4. `Medicines ↔ Inventory ↔ POS` | غير منطبق | جزئياً (`WorkspaceShellRobolectricTest`: بحث عالمي + تنقل؛ `PhaseV42RemediationRobolectricTest`: حفظ بحث الأدوية والسلة) | لم يُختبر وجود دوائين متشابهين بالاسم عند الانتقال `Medicines → Inventory` (`G3E-012`)، ولا الرجوع العكسي من `Inventory`/`POS` (`G3E-003`). |
| 5. `Back Navigation` & `Rotation / State Restoration` | غير منطبق | جزئياً (`PhaseV42RemediationRobolectricTest`: مسودة `GRN`) | لم يُختبر زر الرجوع عند فتح تفاصيل المورد على `360dp` (`G3E-008`) ولا `InvoiceReturnSheetContent` (`G3E-007`). |

---

## 4. تفصيل حزم الاختبارات الـ 29 (من تقارير XML الفعلية)
| حزمة الاختبار | الاختبارات | الفشل | الأخطاء | الزمن |
|---|---:|---:|---:|---:|
| `AppDestinationUnitTest` | 1 | 0 | 0 | 0.061s |
| `AppStartupApi29RobolectricTest` | 3 | 0 | 0 | 10.851s |
| `AppStartupApi36RobolectricTest` | 1 | 0 | 0 | 14.093s |
| `ExampleRobolectricTest` | 1 | 0 | 0 | 7.567s |
| `ExampleUnitTest` | 1 | 0 | 0 | 0.009s |
| `FoundationRobolectricTest` | 5 | 0 | 0 | 10.235s |
| `LocalBackupAndPersistenceRobolectricTest` | 3 | 0 | 0 | 7.909s |
| `PhaseP2CalculatorsUnitTest` | 6 | 0 | 0 | 0.055s |
| `PhaseP2ShowcaseRobolectricTest` | 5 | 0 | 0 | 15.418s |
| `ShowcaseRobolectricTest` | 3 | 0 | 0 | 11.777s |
| `PhaseR3EngineExtensionUnitTest` | 3 | 0 | 0 | 0.121s |
| `PhaseR4EngineUnitTest` | 5 | 0 | 0 | 0.118s |
| `PhaseR5EngineUnitTest` | 7 | 0 | 0 | 0.186s |
| `SimulationAppContainerRobolectricTest` | 1 | 0 | 0 | 6.683s |
| `SimulationEngineUnitTest` | 9 | 0 | 0 | 0.135s |
| `PhaseG2DashboardRobolectricTest` | 10 | 0 | 0 | 16.508s |
| `PhaseG3APosRobolectricTest` | 5 | 0 | 0 | 18.122s |
| `PhaseG3BInventoryRobolectricTest` | 5 | 0 | 0 | 17.771s |
| `PhaseG3CMedicinesRobolectricTest` | 7 | 0 | 0 | 18.772s |
| `PhaseG3DPurchasingRobolectricTest` | 5 | 0 | 0 | 18.334s |
| `PhaseR3ModulesIntegrationRobolectricTest` | 6 | 0 | 0 | 15.704s |
| `PhaseR4ModulesIntegrationRobolectricTest` | 4 | 0 | 0 | 14.700s |
| `PhaseR5ModulesIntegrationRobolectricTest` | 3 | 0 | 0 | 14.046s |
| `PhaseV1DesignSystemRobolectricTest` | 5 | 0 | 0 | 13.022s |
| `PhaseV2InformationArchitectureRobolectricTest` | 5 | 0 | 0 | 14.036s |
| `PhaseV3PrecisionPolishRobolectricTest` | 10 | 0 | 0 | 16.650s |
| `PhaseV42RemediationRobolectricTest` | 12 | 0 | 0 | 18.040s |
| `WorkspaceShellApi29RobolectricTest` | 1 | 0 | 0 | 6.050s |
| `WorkspaceShellRobolectricTest` | 7 | 0 | 0 | 15.397s |
| **الإجمالي** | **139** | **0** | **0** | — |

---

## 5. ما لا يمكن التحقق منه في هذه البيئة
1. جودة التصيير الفعلي للظلال والتدرجات والخطوط العربية على شاشة AMOLED/LCD حقيقية (`Galaxy A7 2018 / Android 10 / API 29`).
2. سلاسة الإطارات (`60fps`) وتأثير `AnimatedContent` والرسوم المكدسة على معالج وذاكرة الجهاز المستهدف.
3. لوحة المفاتيح الافتراضية الحقيقية (`IME Insets`) عند تعديل كميات `GRN` أو `POS` أو المرتجع أو الدواء على `360dp`.
4. سلوك `TalkBack` الفعلي وسلسلة التركيز الصوتي (`Focus Order`) في `RTL`.
5. تكبير خط النظام الفعلي (`fontScale = 1.3f..1.5f`) على جهاز حقيقي.
