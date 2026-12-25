# Phase G3-F3.1 — تقرير تنفيذ سلامة التشغيل وحفظ الحالة

**النوع:** IMPLEMENTATION (نطاق محدود للمشكلات الخمس المعتمدة من تدقيق `G3-F3.0`).
**الحالة:** مكتملة وجاهزة للمراجعة والاعتماد. **لم يبدأ تنفيذ `G3-F3.2` بانتظار المراجعة الصريحة.**

---

## 1. المشكلات الخمس وحالة كل واحدة

| Issue ID | المشكلة | الحالة | ملخص التنفيذ الفعلي |
|---|---|---|---|
| `G3E-007` | فقدان كمية المرتجع عند إعادة إنشاء الشاشة | `FIXED` | استُبدل `remember(invoice.id) { mutableStateMapOf(...) }` بحالة `rememberSaveable(selectedInvoiceId, stateSaver = ReturnQtyMapSaver)` مرفوعةً إلى `PosInvoicesReturnsSection` فوق `ModalBottomSheet` حتى تنجو من إعادة إنشاء نافذة `Dialog` وتدوير الشاشة. حُفظت حدود `coerceIn(0, line.returnableQuantity)` وسلوك الحساب دون أي تغيير على محرك المحاكاة. |
| `G3E-008` | غياب معالجة الرجوع في `SuppliersSection` | `FIXED` | أُضيف `BackHandler(enabled = selectedSupId != null && payingSupplierId == null) { selectedSupId = null }` داخل `SuppliersSection` في `PurchasingDetailPanels.kt` بما يطابق `OrdersSection`. الضغطة الأولى تغلق لوحة تفاصيل المورد مع البقاء داخل تبويب الموردين، والضغطة الثانية تعيد المستخدم إلى تبويب الطلبات دون التأثير على التنقل السياقي أو حالة الحفظ. |
| `G3E-005` | تسريب أسماء `enum` تقنية خام في رسالة فراغ عربية | `FIXED` | استُبدلت `ORDERED` و`PARTIALLY_RECEIVED` في رسالة حالة الفراغ داخل `GrnSection` (`PurchasingDetailPanels.kt:447`) بالتسميات العربية المعتمدة `SimPurchaseOrderStatus.ORDERED.labelAr` (`«طلب شراء PO»`) و`SimPurchaseOrderStatus.PARTIALLY_RECEIVED.labelAr` (`«استلام جزئي»`) مع الحفاظ على التمييز المنطقي بين الحالتين. |
| `G3E-006` | عرض المعرّف الداخلي بدلاً من رقم أمر الشراء التجاري لفاتورة المورد | `FIXED` | في `PoDetailPanel` (`PurchasingDetailPanels.kt:247`) أصبح `documentNumber = po.poNumber` مع `headerSubtitle = "$supplierName • مرجع القيد: ${linkedInvoice.id}"`. وفي `SupplierDetailPanel` + `SupplierLedgerEntryRow` (`PurchasingVisualComponents.kt`) يُعرض `po.poNumber` كعنوان فاتورة المورد وفي تسمية تخصيص الدفعات المرتبطة (`مخصصة للفاتورة PO-...`)، مع الإبقاء على `entry.linkedInvoiceEntryId` كقيمة احتياطية آمنة عند غياب `linkedPoNumber` ودون تغيير `testTag` أو أي علاقة محاسبية أو استخدام `takeLast`. |
| `G3E-014` | تجاهل صامت لصنف مفقود من سلة البيع | `FIXED` | في `PosCartCheckoutPanel.kt` يُكتشف أي صنف غير موجود في `state.medicines` (`missingMedicineIds`)، ويُعرض له صف تحذيري واضح (`pos_cart_missing_line_<id>`) مع زر حذف مستقل (`pos_cart_rm_missing_<id>`) يرسل `SimulationAction.RemoveFromCart` لإزالة ذلك الصنف وحده دون تعديل أو حذف بقية الأصناف. كما تم تعطيل `pos_complete_sale_button` وإظهار تلميح تحقق عربي (`pos_checkout_validation_hint`) لمنع إتمام البيع بصمت مع وجود صنف غير صالح. |

### ملاحظات نطاق موثقة
- **ملاحظة `G3E-006` خارج النطاق:** ملف `FinanceSheetsAndSections.kt:390` لا يحتوي أي استخدام لـ `takeLast`، ويعرض `entry.id.uppercase()` ضمن شاشة المالية العامة (خارج شاشات المشتريات ولا يملك خريطة `poNumberById` حالياً)، لذا تُرك دون تعديل التزاماً بأقل تغيير ممكن. كما بقي `PurchasingSheets.kt:393` (`GRN-${po.poNumber.takeLast(3)}-${idx + 1}`) دون تعديل لأنه اقتراح لرقم دفعة استلام وليس رقم فاتورة مورد.
- **ملاحظة تحذير سابق:** تحذير Kotlin السابق في `PurchasingDetailPanels.kt:385` (`Unnecessary safe call` على `onPayInvoice?.invoke()`) تُرك كما هو التزاماً بنطاق الإصلاحات الخمسة فقط.

---

## 2. الملفات المعدّلة والمضافة

### أ) الملفات الإنتاجية المعدّلة (4 ملفات)
1. `app/src/main/java/com/example/ui/modules/pos/PosInvoicesReturnsSection.kt` (`G3E-007`: رفع `returnDraftQtyMap` و`returnDraftReason` مع `ReturnQtyMapSaver` وإزالة استيراد `mutableStateMapOf` غير المستخدم وإضافة `testTag` لزر الإنقاص `ret_dec_<id>`).
2. `app/src/main/java/com/example/ui/modules/pos/PosCartCheckoutPanel.kt` (`G3E-014`: كشف الأصناف المفقودة، عرض الصف التحذيري القابل للإزالة بألوان دلالية للوضعين الفاتح والداكن، تعطيل زر إتمام البيع وإظهار رسالة التحقق).
3. `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt` (`G3E-005`, `G3E-006`, `G3E-008`: إضافة `BackHandler` في `SuppliersSection`، توطين رسالة الفراغ في `GrnSection`، عرض `po.poNumber` في معاينة فاتورة المورد وتمرير `linkedPoNumber` إلى صفوف كشف حساب المورد).
4. `app/src/main/java/com/example/ui/modules/purchasing/PurchasingVisualComponents.kt` (`G3E-006`: إضافة معامل اختياري `linkedPoNumber: String? = null` إلى `SupplierLedgerEntryRow` مع تفضيله في العنوان وتسمية التخصيص والرجوع إلى `entry.linkedInvoiceEntryId` عند غيابه).

### ب) ملفات الاختبار المضافة (1 ملف)
1. `app/src/test/java/com/example/ui/PhaseG3F31OperationalIntegrityRobolectricTest.kt` (5 اختبارات Robolectric مستهدفة تغطي الإصلاحات الخمسة).

### ج) التقارير المضافة (1 ملف)
1. `docs/promotional/experience/g3-fixes/G3_F3_1_IMPLEMENTATION_REPORT.md` (هذا التقرير).

---

## 3. الاختبارات ونتائجها

### أ) الاختبار المستهدف الجديد (`PhaseG3F31OperationalIntegrityRobolectricTest` — 5/5)
1. `return quantities persist across state restoration without changing simulation state G3E-007` — **نجح** (اكتشف هذا الاختبار في تشغيله الأول أن حفظ `qtyMap` داخل `ModalBottomSheet` يفقد القيمة عند `emulateSavedInstanceStateRestore()` بسبب طبيعة نافذة `Dialog`، وتم إصلاح ذلك برفع الحالة إلى `PosInvoicesReturnsSection` ثم أعيد الاختبار ونجح).
2. `suppliers back handler closes detail before leaving suppliers tab on compact width G3E-008` (`w360dp`) — **نجح**.
3. `grn empty state shows Arabic status labels instead of raw enum names G3E-005` — **نجح**.
4. `supplier invoice preview and ledger rows use po number as commercial reference G3E-006` — **نجح**.
5. `missing cart medicine shows warning row blocks sale and removes only itself G3E-014` — **نجح**.

### ب) مجموعة الاختبارات الكاملة الحالية (`:app:testDebugUnitTest` — 4 دفعات متتالية منفصلة لتجنب مهلة HTTP)

| الدفعة | الأصناف | الاختبارات | فشل | أخطاء | متخطاة | الحالة |
|---|---:|---:|---:|---:|---:|---|
| الدفعة 1 (Unit + non-UI Robolectric) | 16 | 59 | 0 | 0 | 0 | `PASSED` |
| الدفعة 2 (`PhaseG2`, `G3A–G3D`) | 5 | 32 | 0 | 0 | 0 | `PASSED` |
| الدفعة 3 (`G3-F1/F2/F3.1`, `R3–R5`) | 7 | 33 | 0 | 0 | 0 | `PASSED` |
| الدفعة 4 (`V1–V4.2`, `WorkspaceShell`) | 6 | 40 | 0 | 0 | 0 | `PASSED` |
| **الإجمالي الكلي** | **34** | **164** | **0** | **0** | **0** | **`PASSED`** |

*(الزيادة عن `G3-F2.1` هي exactly `+1` صنف اختبار و`+5` اختبارات: `159 + 5 = 164`.)*

*ملاحظة تشغيلية:* التشغيل الواحد الشامل لـ `:app:testDebugUnitTest` استغرق أكثر من مهلة الاتصال السحابي (`URL_TIMEOUT` بعد ~6 دقائق)، لذا شُغّلت جميع الأصناف الـ 34 كاملةً في 4 دفعات متصلة تغطي 100% من اختبارات المشروع دون استثناء.

---

## 4. نتائج `lintDebug` و`assembleDebug`

### أ) `:app:lintDebug`
- النتيجة: **`BUILD SUCCESSFUL`** (2m 2s).
- الأخطاء: **`0 errors`**.
- التحذيرات: **`52 warnings`** (دون أي زيادة مقارنةً بـ `G3-F2.1`).
- نتائج Lint على الملفات المعدّلة/المضافة الخمسة: **`0` (`TOUCHED_FILE_LINT_HITS: []`)**.

### ب) `:app:assembleDebug`
- النتيجة: **`BUILD SUCCESSFUL`**.
- مسار الحزمة: `app/build/outputs/apk/debug/app-debug.apk`.
- الحجم: **`23,272,141` بايت (`22.19 MiB`)**.
- بصمة **SHA-256**: `93eb40cedce4811ac81c1c94d45bda44ae1416cd103a9b46d1dca77498308cda`.

---

## 5. إثبات عدم تعديل الملفات المحمية (SHA-256)

تم التحقق من تطابق بصمات SHA-256 لجميع الملفات المحمية الـ **20/20** قبل التعديل وبعده:

| الملف | SHA-256 | الحالة |
|---|---|---|
| `app/src/main/AndroidManifest.xml` | `e802d495784d83e4d6686782bee10b06407781524bc486098549314a2a39b183` | لم يتغير |
| `app/build.gradle.kts` | `2622999ccf19940f4a6fa1ac5526f95e6c20d3d91a967b8f6afa153d3e3aa1e4` | لم يتغير |
| `gradle/libs.versions.toml` | `18b622cd99b207e60c1289b3884e906a0e038c700cde9fa089047cea72bf50b6` | لم يتغير |
| `app/schemas/com.example.database.PharmaDatabase/1.json` | `5af15cf0d282a12c9c292af1a199d773c3ef5b4242209a1c276ea30b7fa4d443` | لم يتغير |
| `app/src/main/java/com/example/simulation/model/SimulationModels.kt` | `8e0afd08e98f3c68bef56d94fe75622ba5edb51b6c2e849f51665dc8cfb8445d` | لم يتغير |
| `app/src/main/java/com/example/simulation/action/SimulationAction.kt` | `ed09d29e8da6fee8705562591adacd62ae4e7986f9ad75c03e64966e33146e47` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationStore.kt` | `39a62463aaed53e3635099028d9115053a3a108906ba0b648e68f7b618d539cb` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationReducer.kt` | `80bdd039cefd54f4386deed3b736030c9292ea37a484e8bfc403783e7cefb660` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationTradeHandlers.kt` | `9659039a4d5c53aeaefc58eb55f0196101bdbfebe851b039cb077c7c78484892` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationClinicalFinanceHandlers.kt` | `e72828ce91b046046bdbb7ac98e7364a96d63ba610d62040b7f99ed740831565` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationSelectors.kt` | `1fce94933da51833c2a90eecb8eef7e3ede1c2a3384a3c1d0cf70fdc8584a5f7` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationR4Selectors.kt` | `aeb149b070c71c9a22895d8efd17fe6521a1e7e77431f8eaf91dc2b5736670c3` | لم يتغير |
| `app/src/main/java/com/example/simulation/engine/SimulationR5Selectors.kt` | `eae29ad5ef8ceddc3ee76cd656f6e61ff3e20012e1b41049bfa549ba1fac65b4` | لم يتغير |
| `app/src/main/java/com/example/simulation/calc/SimulationCalculators.kt` | `8a52c54bdd62913c946bc0b024e1b5b8cd2479f340e034f03ade6530a8b12bda` | لم يتغير |
| `app/src/main/java/com/example/simulation/seed/SimulationSeedData.kt` | `663fec1c50ed7dda3179744edb51df0c2d715e7eb3ce631649715e3b930183b1` | لم يتغير |
| `app/src/main/java/com/example/database/DatabaseProvider.kt` | `2cf73b9d841ca9c6985fb71782e98c46d73cb2c6142f5e8e9e26077b4a5e4a7b` | لم يتغير |
| `app/src/main/java/com/example/database/PharmaDatabase.kt` | `e4955b8970449628dad2eebbfb4a90ac0b4c485f61423d4fc214c3d855a71aa8` | لم يتغير |
| `app/src/main/java/com/example/database/migration/DatabaseMigrations.kt` | `e961f887e89184df12eee5ef811ba42d8905f233fba25a51688892abd909f3a7` | لم يتغير |
| `app/src/main/res/xml/backup_rules.xml` | `cd0fb6d821ee11b5d124c4d04c8cc20a201d60a6fc1980825406e31f6c8b4e35` | لم يتغير |
| `app/src/main/res/xml/data_extraction_rules.xml` | `367afee69b0f71a491c31ddaa51b9dd15bb54f79d0311c00b0d1e9f9728f8f82` | لم يتغير |

---

## 6. قيود البيئة وحالة Git

- **الجهاز الفعلي / المحاكي:** لا يتوفر جهاز Android فعلي أو محاكي أو `adb` في بيئة التنفيذ السحابية؛ جميع التحققات الوظيفية والواجهة تمت عبر اختبارات JVM / Robolectric المحلية فقط ولم يُنفَّذ اختبار بصري على جهاز فعلي.
- **حالة Git:** مجلد `.git` غير موجود في بيئة العمل الحالية، لذا لم يُنشأ Commit محلي ولم يُستخرج Hash ولم يُنفَّذ أي Push.
- **رسالة Commit المقترحة:** `fix(ui): resolve G3-F3.1 operational integrity and state preservation issues`

---

## 7. الخطوة التالية

التنفيذ مكتمل وموثّق. **لم تبدأ المرحلة `G3-F3.2` بانتظار مراجعتك واعتمادك لهذا التقرير.**
