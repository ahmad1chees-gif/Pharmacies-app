# تقرير تنفيذ المرحلة Phase G3-F1.2 — Supplier Invoice Payment Linking

**المشكلة المستهدفة:** `G3E-001` (ربط دفعات الموردين بالفاتورة المقصودة بدقة وإصلاح حالة سداد أوامر الشراء).  
**التصميم المعتمد:** `docs/promotional/experience/g3-fixes/G3_F1_1_SUPPLIER_PAYMENT_ALLOCATION_DESIGN.md` (الخيار A مع التعديلات الإلزامية المعتمدة).  
**التاريخ:** 2026-12-24  
**الحالة النهائية:** **`PASS`** — تم تنفيذ جميع المتطلبات المعتمدة والتحقق من الاختبارات الكاملة والـ Lint والبناء بنجاح.

---

## 1. ملخص التغييرات المنفَّذة

### أ) نماذج البيانات والأمر (دون إنشاء كيان فاتورة جديد)
- **`app/src/main/java/com/example/simulation/model/SimulationModels.kt`:**
  - إضافة `enum class SimSupplierInvoicePaymentStatus` (`UNPAID`, `PARTIALLY_PAID`, `PAID`) مع التسميات العربية (`غير مدفوعة`، `مدفوعة جزئياً`، `مدفوعة بالكامل`).
  - إضافة الحقل الاختياري `val linkedInvoiceEntryId: String? = null` إلى `SimFinancialEntry`.
- **`app/src/main/java/com/example/simulation/action/SimulationAction.kt`:**
  - إضافة المعامل الاختياري `val targetInvoiceEntryId: String? = null` إلى `SimulationAction.RecordSupplierPayment` مع بقاء التوافق الخلفي الكامل مع الاستدعاءات القديمة.

### ب) قواعد التحقق الذري في المحرك
- **`app/src/main/java/com/example/simulation/engine/SimulationTradeHandlers.kt` (`recordSupplierPayment`):**
  - إبقاء `referenceId = supplier.id` دون أي تغيير في جميع دفعات الموردين (المخصصة وغير المخصصة).
  - عند تمرير `targetInvoiceEntryId != null`:
    1. التحقق من وجود قيد الفاتورة (`ENTITY_NOT_FOUND`).
    2. التحقق من أن نوع القيد هو `SUPPLIER_INVOICE` (`INVALID_STATE_TRANSITION`).
    3. التحقق من مطابقة `supplierId` مع المورد المحدد (`INVALID_PAYMENT_ALLOCATION`).
    4. التحقق من أن `amountIqd > 0` (`INVALID_AMOUNT`).
    5. تحديد سقف التحقق `maxAllowed = minOf(invoiceSummary.remainingIqd, outstanding)` **دون استخدام `min()` لخفض المبلغ المدخل تلقائياً**؛ وعند التجاوز تُرفض العملية بالكامل (`NEGATIVE_RESULT_PREVENTED`) برسالة عربية واضحة دون تعديل حالة النظام.
    6. حفظ `linkedInvoiceEntryId = invoiceEntry.id`.
  - عند غياب `targetInvoiceEntryId` (`null`):
    - حفظ السلوك السابق نفسه (`linkedInvoiceEntryId = null`) كدفعة عامة غير مخصصة على حساب المورد، مع منع تجاوز `supplierOutstandingIqd`.
  - الحفاظ على `Atomicity` و`Idempotency` (عبر `processedEventIds`) وآلية نشر الحالة الحالية.

### ج) الـ Selectors النقية والـ Invariants
- **`app/src/main/java/com/example/simulation/engine/SimulationSelectors.kt`:**
  - إضافة `SimSupplierInvoicePaymentSummary(invoiceEntryId, poId, supplierId, invoiceAmountIqd, paidAmountIqd, remainingIqd, status)`.
  - إضافة `supplierInvoicePaymentSummary(state, invoiceEntryId)` — تحسب المدفوعات المرتبطة حصراً عبر `linkedInvoiceEntryId == invoice.id && supplierId == supId`.
  - إضافة `supplierInvoicePaymentSummaries(state, supplierId)`.
  - إضافة `unallocatedSupplierPaymentsIqd(state, supplierId)` — تجمع حصراً الدفعات حيث `linkedInvoiceEntryId == null` دون نسبتها لأي فاتورة.
  - عدم مضاعفة احتساب الدفعات في `supplierOutstandingIqd` أو `totalPayablesIqd` أو التقارير (`SimulationR4Selectors` / `SimulationR5Selectors`).
  - تحديث `verifyInvariants(state)` للتحقق من سلامة كل `linkedInvoiceEntryId` (نوع `SUPPLIER_PAYMENT_CASH`، وجود القيد الهدف من نوع `SUPPLIER_INVOICE`، مطابقة المورد، وعدم تجاوز مجموع الدفعات المخصصة لقيمة الفاتورة).

### د) تحديث الواجهات
- **`PurchasingVisualComponents.kt`:**
  - ترقية `PoStageStepper` لاستبدال `supplierHasPayment: Boolean` بـ `invoicePaymentStatus: SimSupplierInvoicePaymentStatus? = null`، وإظهار الحالات الثلاث بوضوح في `po_stage_payment` (`غير مدفوعة` / `سداد جزئي` / `مدفوعة`).
  - تحديث `SupplierLedgerEntryRow` لعرض حالة كل فاتورة مستقلةً (`غير مدفوعة` / `مدفوعة جزئياً` / `مدفوعة بالكامل`)، وتوضيح الدفعات المخصصة (`مخصصة للفاتورة <id>`) مقابل غير المخصصة (`دفعة عامة غير مخصصة`).
- **`PurchasingDetailPanels.kt` و`PurchasingWorkspaceScreen.kt`:**
  - إزالة حساب `supplierHasPayment` العام واستبداله بـ `supplierInvoicePaymentSummary` للفاتورة المرتبطة بأمر الشراء الحالي.
  - عرض قيمة الفاتورة والمدفوع المخصص لها والمتبقي وحالتها المستقلة، مع زر **"سداد هذه الفاتورة"** (`po_action_pay_invoice`) الذي يفتح حوار السداد مربوطاً بمعرّف الفاتورة الدقيق (`lockTargetInvoice = true`).
  - عرض تنبيه شفاف (`sup_unallocated_payments_banner`) في `SupplierDetailPanel` عند وجود دفعات عامة غير مخصصة.
- **`PurchasingSheets.kt`:**
  - تحديث `SupplierPaymentDialog` لدعم الاختيار الاختياري أو المقفل للفاتورة المستهدفة، وتمرير المبلغ المدخل مباشرةً للمحرك ليرفض أي تجاوز برسالة واضحة (`sup_pay_error_banner`) دون خفض المبلغ تلقائياً.
- **`FinanceWorkspaceScreen.kt` و`FinanceSheetsAndSections.kt`:**
  - بقاء الدفع العام من الواجهة المالية **غير مخصص افتراضياً (`null`)** دون نسبته تلقائياً لأي فاتورة؛ مع إتاحة اختيار فاتورة اختيارياً فقط إن رغب المستخدم.
  - عرض إجمالي الدفعات غير المخصصة بجانب المورد في تبويب التقارير (`fin_sup_unallocated_<supId>`).
  - عرض حالة سداد الفاتورة أو تخصيص الدفعة داخل `FinancialEntryPreviewSheet`.

---

## 2. الاختبارات المضافة ونتائجها (`PASS`)

### أ) اختبارات المحرك (`app/src/test/java/com/example/simulation/PhaseG3F12SupplierPaymentUnitTest.kt` — `5/5 PASS`)
1. `two invoices for same supplier keep completely independent payment statuses` — **`PASS`** (فاتورتان لنفس المورد `sup_03`؛ سداد جزئي ثم كامل لإحداهما دون تغيير الأخرى، والتحقق من عدم مضاعفة الحساب في `supplierOutstandingIqd` و`totalPayablesIqd` و`R4/R5`).
2. `unallocated legacy payment reduces supplier balance without altering invoice status or double counting` — **`PASS`** (دفعة `null` تخفض ذمة المورد وتظهر في `unallocatedSupplierPaymentsIqd`، ولا تغير حالة `fin_4`، ويرفض دفع `135,000` دون خفضه تلقائياً).
3. `rejects overpayment exceeding invoice remaining even when total supplier outstanding is higher` — **`PASS`** (رفض ذري مع بقاء الحالة مطابقة تماماً).
4. `rejects wrong supplier, missing invoice id, non-invoice entry, and non-positive amounts atomically` — **`PASS`** (`ENTITY_NOT_FOUND`, `INVALID_STATE_TRANSITION`, `INVALID_PAYMENT_ALLOCATION`, `INVALID_AMOUNT` للصفر والسالب المخصص والعام).
5. `idempotency prevents duplicate allocated payment and verifyInvariants flags corrupted links` — **`PASS`** (`DUPLICATE_EVENT` واكتشاف الروابط المعطوبة/المتجاوزة في `verifyInvariants`).

### ب) اختبارات التكامل بالواجهة (`app/src/test/java/com/example/ui/PhaseG3F12SupplierPaymentRobolectricTest.kt` — `3/3 PASS`)
1. `paying one PO invoice updates only that invoice stepper and rejects overpayment without mutating state` — **`PASS`** (دورة كاملة من `PurchasingWorkspaceScreen`: رفض تجاوز السقف داخل الحوار، دفع جزئي `PARTIALLY_PAID`، التأكد أن الفاتورة الأخرى لنفس المورد بقيت `UNPAID`، ثم سداد المتبقي `PAID` دون التأثير على الأخرى).
2. `finance general payment stays unallocated by default and appears in supplier notice` — **`PASS`** (تأكيد دفع من `FinanceWorkspaceScreen` دون اختيار فاتورة ← `linkedInvoiceEntryId == null`، وبقاء `fin_4` غير مدفوعة).
3. `purchasing suppliers tab displays unallocated legacy payment banner transparently` — **`PASS`** (ظهور `sup_unallocated_payments_banner` وبقاء `sup_ledger_row_fin_4` غير مدفوعة).

### ج) الحفاظ على توافق الاختبارات الأربعة القديمة (لم تُعدَّل)
- `PhaseR3EngineExtensionUnitTest`: **`3/3 PASS`**
- `PhaseR4EngineUnitTest`: **`5/5 PASS`**
- `PhaseR5EngineUnitTest`: **`7/7 PASS`**
- `SimulationEngineUnitTest`: **`9/9 PASS`**
- `PhaseG3DPurchasingRobolectricTest`: **`5/5 PASS`**
- `PhaseG3F1FefoRobolectricTest`: **`5/5 PASS`**

---

## 3. نتائج التحقق النهائي

| الفحص | الأمر | النتيجة الفعلية |
|---|---|---|
| حزمة الاختبارات الكاملة | `./gradlew :app:testDebugUnitTest` | **`BUILD SUCCESSFUL`** (`UP-TO-DATE` بعد اكتمال الدفعة الأخيرة) — **`32` حزمة، `152` اختباراً، `0` فشل، `0` أخطاء، `0` متخطى** (Robolectric JVM) |
| التحليل الثابت (Lint) | `./gradlew :app:lintDebug` | **`BUILD SUCCESSFUL` (`1m 47s`)** — **`0` أخطاء، `53` تحذيراً** (تحذير أسلوبي وحيد في الملفات المعدّلة: `ModifierParameter` في `PurchasingDetailPanels.kt:102` لأن `modifier` يجب أن يكون أول معامل اختياري) |
| بناء APK | `./gradlew :app:assembleDebug` | **`BUILD SUCCESSFUL` (`6s`)** |
| حجم APK | `app/build/outputs/apk/debug/app-debug.apk` | **`23,369,978` بايت (`22.29 MiB`)** |
| بصمة `SHA-256` للـ APK | `app-debug.apk` | `d24fe2b4e85441f931644d7493d0ea21f5387eb6e043bdff2281386cd444ccc7` |
| إعدادات الأمان وRTL | `app/src/main/AndroidManifest.xml` | `INTERNET = false`، `allowBackup = false`، `supportsRtl = true` |

*(ملاحظة ترجمة غير معطلة: تحذير Kotlin في `PurchasingDetailPanels.kt:311` حول `Unnecessary safe call` على `onPayInvoice?.invoke()`.)*

---

## 4. سجل بصمات SHA-256 المحدَّث للملفات المحمية (`19` ملفاً)

### أ) الملفات المحمية المعدَّلة بموافقة صريحة (`4/19`)
| الملف | البصمة السابقة | البصمة المعتمدة الجديدة |
|---|---|---|
| `app/src/main/java/com/example/simulation/model/SimulationModels.kt` | `34706cb69998e8b3b96821f152e36b7518bf24bb7c1d5e652e425c519ab48af4` | `8e0afd08e98f3c68bef56d94fe75622ba5edb51b6c2e849f51665dc8cfb8445d` |
| `app/src/main/java/com/example/simulation/action/SimulationAction.kt` | `6310e6b7f1788b8e8db6c103a3ccd763d6bcac94ec9a47745159a95a8fc08015` | `ed09d29e8da6fee8705562591adacd62ae4e7986f9ad75c03e64966e33146e47` |
| `app/src/main/java/com/example/simulation/engine/SimulationTradeHandlers.kt` | `0c96d02a384093c1116305054f3657d12c371f25d348d4fa9c224d8e414412c7` | `9659039a4d5c53aeaefc58eb55f0196101bdbfebe851b039cb077c7c78484892` |
| `app/src/main/java/com/example/simulation/engine/SimulationSelectors.kt` | `342a691123c3327b52b577deb6eec938da6448481159fb88dde365ba219704a7` | `1fce94933da51833c2a90eecb8eef7e3ede1c2a3384a3c1d0cf70fdc8584a5f7` |

### ب) الملفات المحمية غير المعدَّلة (`15/19`)
| الملف | بصمة `SHA-256` | الحالة |
|---|---|---|
| `app/src/main/AndroidManifest.xml` | `e802d495784d83e4d6686782bee10b06407781524bc486098549314a2a39b183` | `UNCHANGED` |
| `app/src/main/java/com/example/database/DatabaseProvider.kt` | `2cf73b9d841ca9c6985fb71782e98c46d73cb2c6142f5e8e9e26077b4a5e4a7b` | `UNCHANGED` |
| `app/src/main/java/com/example/database/PharmaDatabase.kt` | `e4955b8970449628dad2eebbfb4a90ac0b4c485f61423d4fc214c3d855a71aa8` | `UNCHANGED` |
| `app/src/main/java/com/example/database/migration/DatabaseMigrations.kt` | `e961f887e89184df12eee5ef811ba42d8905f233fba25a51688892abd909f3a7` | `UNCHANGED` |
| `app/src/main/res/xml/backup_rules.xml` | `cd0fb6d821ee11b5d124c4d04c8cc20a201d60a6fc1980825406e31f6c8b4e35` | `UNCHANGED` |
| `app/src/main/res/xml/data_extraction_rules.xml` | `367afee69b0f71a491c31ddaa51b9dd15bb54f79d0311c00b0d1e9f9728f8f82` | `UNCHANGED` |
| `app/schemas/com.example.database.PharmaDatabase/1.json` | `5af15cf0d282a12c9c9292af1a199d773c3ef5b4242209a1c276ea30b7fa4d443` | `UNCHANGED` *(mtime: `2026-12-24T09:25:30`، قبل بدء هذه المرحلة)* |
| `app/build.gradle.kts` | `2622999ccf19940f4a6fa1ac5526f95e6c20d3d91a967b8f6afa153d3e3aa1e4` | `UNCHANGED` |
| `gradle/libs.versions.toml` | `18b622cd99b207e60c1289b3884e906a0e038c700cde9fa089047cea72bf50b6` | `UNCHANGED` |
| `app/src/main/java/com/example/simulation/engine/SimulationClinicalFinanceHandlers.kt` | `e72828ce91b046046bdbb7ac98e7364a96d63ba610d62040b7f99ed740831565` | `UNCHANGED` |
| `app/src/main/java/com/example/simulation/engine/SimulationR4Selectors.kt` | `aeb149b070c71c9a22895d8efd17fe6521a1e7e77431f8eaf91dc2b5736670c3` | `UNCHANGED` |
| `app/src/main/java/com/example/simulation/engine/SimulationR5Selectors.kt` | `eae29ad5ef8ceddc3ee76cd656f6e61ff3e20012e1b41049bfa549ba1fac65b4` | `UNCHANGED` |
| `app/src/main/java/com/example/simulation/engine/SimulationReducer.kt` | `80bdd039cefd54f4386deed3b736030c9292ea37a484e8bfc403783e7cefb660` | `UNCHANGED` |
| `app/src/main/java/com/example/simulation/engine/SimulationStore.kt` | `39a62463aaed53e3635099028d9115053a3a108906ba0b648e68f7b618d539cb` | `UNCHANGED` |
| `app/src/main/java/com/example/simulation/calc/SimulationCalculators.kt` | `8a52c54bdd62913c946bc0b024e1b5b8cd2479f340e034f03ade6530a8b12bda` | `UNCHANGED` |

*(لم يُعدَّل `SimulationSeedData.kt` — البصمة الحالية: `663fec1c50ed7dda3179744edb51df0c2d715e7eb3ce631649715e3b930183b1`.)*

---

## 5. قائمة الملفات المعدّلة والمضافة
- **ملفات المحرك المعتمدة (4):**
  - `app/src/main/java/com/example/simulation/model/SimulationModels.kt`
  - `app/src/main/java/com/example/simulation/action/SimulationAction.kt`
  - `app/src/main/java/com/example/simulation/engine/SimulationTradeHandlers.kt`
  - `app/src/main/java/com/example/simulation/engine/SimulationSelectors.kt`
- **ملفات الواجهات (6):**
  - `app/src/main/java/com/example/ui/modules/purchasing/PurchasingVisualComponents.kt`
  - `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt`
  - `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt`
  - `app/src/main/java/com/example/ui/modules/purchasing/PurchasingSheets.kt`
  - `app/src/main/java/com/example/ui/modules/finance/FinanceWorkspaceScreen.kt`
  - `app/src/main/java/com/example/ui/modules/finance/FinanceSheetsAndSections.kt`
- **اختبارات جديدة (2):**
  - `app/src/test/java/com/example/simulation/PhaseG3F12SupplierPaymentUnitTest.kt`
  - `app/src/test/java/com/example/ui/PhaseG3F12SupplierPaymentRobolectricTest.kt`
- **تقرير التنفيذ (1):**
  - `docs/promotional/experience/g3-fixes/G3_F1_2_IMPLEMENTATION_REPORT.md`

---

## 6. القيود البيئية والمحظورات
- **التحقق تم عبر JVM Robolectric فقط** (لا يتوفر محاكي Android أو جهاز فعلي `Galaxy A7 2018 / API 29`).
- **لا يوجد مستودع Git مهيأ (`.git` غير موجود)** — لم يُنفَّذ أي commit أو push.
- **المحظورات المحترمة بالكامل:** لم يُعدَّل Room أو SQLite أو Schema أو Migrations، ولم تُضف أي Dependencies، ولم تُعدَّل بيانات Seed أو قواعد FEFO أو POS أو المرتجعات أو الورديات، ولم تبدأ المرحلة `G3-F2` أو أي مرحلة لاحقة.
- **تحذير Lint واحد متبقٍ في `PurchasingDetailPanels.kt:102` (`ModifierParameter`):** سببه وجود معاملات اختيارية قبل `modifier`؛ لا يؤثر على السلوك أو الصحة (`0` أخطاء Lint)، ويمكن ترتيبه في أي مراجعة تجميلية لاحقة.

---

## 7. ملحق Phase G3-F1.2.1 — Final Lint Cleanup (`ModifierParameter`)

- **التغيير الوحيد:** إعادة ترتيب معاملات `PoDetailPanel` في `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt` بحيث يظهر `modifier: Modifier = Modifier` **كأول معامل اختياري** بعد جميع المعاملات الإلزامية وقبل `invoicePaymentSummary` و`supplierOutstandingIqd` و`onPayInvoice`، وفق اصطلاح Jetpack Compose.
- **مواضع الاستدعاء:** استدعاء وحيد في `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt:487` يستخدم named arguments؛ بقي متوافقاً 100% دون أي تعديل.
- **نطاق الأمان:** لم يُغيَّر أي منطق أو سلوك أو تصميم أو محرك أو اختبارات أو Room/Schema.
- **النتائج الفعلية بعد التنظيف:**
  - **`:app:lintDebug`:** `BUILD SUCCESSFUL` (`2m 24s`) — **`0` أخطاء، `52` تحذيراً** (انخفض من `53` بعد اختفاء `ModifierParameter` بالكامل؛ **`0` تحذيرات في `PurchasingDetailPanels.kt`**).
  - **`:app:testDebugUnitTest`:** `BUILD SUCCESSFUL` — **`32` حزمة، `152` اختباراً، `0` فشل، `0` أخطاء، `0` متخطى** (Robolectric JVM).
  - **`:app:assembleDebug`:** `BUILD SUCCESSFUL` (`5s`) — `app-debug.apk` بحجم **`23,369,967` بايت (`22.29 MiB`)** وبصمة `SHA-256`: `d5a25dbff08948ec0f747b7981e7076692c571a011cea752feee0ff33096c375`.
  - *(ملاحظة بيئية: لا يوجد مستودع Git مهيأ `.git`، لذا لم يُنشأ أي commit أو push. رسالة commit المقترحة: `style(purchasing): place modifier as first optional param in PoDetailPanel`.)*
