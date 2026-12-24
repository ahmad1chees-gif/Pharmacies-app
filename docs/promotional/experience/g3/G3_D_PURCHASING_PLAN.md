# خطة التنفيذ — Phase G3-D: Premium Purchasing Experience

> **المشروع:** Pharmaceutical Ecosystem (Android / Kotlin / Jetpack Compose / Offline-First / RTL)  
> **الهوية المعتمدة:** *Clinical Depth. Calm Precision.*  
> **النطاق الحصري:** قسم المشتريات والموردين (`app/src/main/java/com/example/ui/modules/purchasing/`) + إصلاح تحذيري `ModifierParameter` في `MedicinesVisualComponents.kt` + اختبارات وتوثيق G3-D فقط.  
> **الحالة:** قيد التنفيذ (بعد إغلاق G2 و G3-A و G3-B و G3-C).

---

## 1. الأهداف والأولويات

1. **واجهة الموردين وتفاصيل المورد:** ترقية جدول الموردين (`selectedKey`) مع مرشحات الحالة (`الكل` / `عليها ذمة` / `مسددة`)، ولوحة تفاصيل المورد بملخص الفواتير والمدفوعات والأرصدة، وسجل الحركات المالية الحية (`SUPPLIER_INVOICE` و`SUPPLIER_PAYMENT_CASH`)، وروابط سريعة لطلبات الشراء المرتبطة.
2. **إنشاء أوامر الشراء ومراجعتها:** تحويل اختيار المورد والأصناف في `CreatePoSheet` إلى `FlowRow` واضح مع معاينة التكلفة الفعالة بعد `FOC`، وبطاقة مراجعة إجمالية (العبوات المدفوعة، البونص `FOC`، القيمة التقديرية) قبل الاعتماد، مع الحفاظ على `DraftPoLinesSaver`.
3. **عرض دورة الشراء ومراحلها:** شريط مؤشرات `PurchasingOverviewCard` (`mediumColumns = 4`) مع شريط توزيع حالات الطلبات، ومخطط مراحل حي داخل `PoDetailPanel` (`PO → GRN + FOC → فاتورة المورد → السداد`) وشريط تقدم الاستلام لكل بند.
4. **نماذج الاستلام الجزئي والكامل (`ReceiveGrnSheet`):** تنظيم كل بند داخل بطاقة واضحة توضح المتبقي للاستلام، أزرار تعبئة سريعة (`كامل المتبقي` / `تصفير`)، شارة الصلاحية الحية (`BatchExpiryBadge`) وفق أيام الصلاحية المدخلة، ومعاينة التكلفة الفعالة بعد `FOC` مع الحفاظ على `DraftReceiveLinesSaver`.
5. **معاينة مستندات الشراء والفواتير:** ترقية بطاقات `GRN` (`DocumentPreviewSurface`) لإظهار رقم أمر الشراء المرتبط، ملخص الكميات المدفوعة و`FOC`، القيمة الاسمية للمستند، وشارة صلاحية كل دفعة؛ وإظهار بطاقة معاينة فاتورة المورد المرتبطة بأمر الشراء المفوتر.
6. **مدفوعات الموردين والأرصدة:** تطوير `SupplierPaymentDialog` بأزرار نسب سريعة (`25%`، `50%`، `كامل المستحق`) ومعاينة الرصيد المتبقي بعد السداد.
7. **الانتقالات و`AUTO / REDUCED` و`RTL`:** توهج زمردي علوي خفيف (`180.dp`)، شريط تنبيهات مثبت (`po_feedback_banner`)، انتقالات `AnimatedContent`، أيقونات `AutoMirrored`، إقران **الأيقونة + اللون + التسمية النصية**، وأهداف لمس `>= 48.dp`.

---

## 2. حدود الأمان الصارمة (ممنوع المساس بها)

- عدم تعديل `SimulationStore` أو Reducers أو Selectors أو Calculators أو Models أو Actions.
- عدم تعديل Room أو Schema أو Migrations أو `AndroidManifest.xml` أو `backup_rules.xml` أو `data_extraction_rules.xml`.
- عدم تعديل `app/build.gradle.kts` أو `gradle/libs.versions.toml` وعدم إضافة أي مكتبات خارجية جديدة.
- عدم حذف أي وظيفة قائمة أو أي `testTag` مستخدم في الاختبارات السابقة.
- عدم البدء في **Phase G4** قبل تسليم تقرير G3-D للمراجعة والاعتماد.

---

## 3. الملفات المستهدفة

| الملف | الدور |
|---|---|
| `app/src/main/java/com/example/ui/modules/medicines/MedicinesVisualComponents.kt` | إصلاح تحذيري `ModifierParameter` دون تغيير السلوك |
| `app/src/main/java/com/example/ui/modules/purchasing/PurchasingVisualComponents.kt` | شارات الحالة بأيقونة+لون+نص، `PurchasingOverviewCard`، مخطط دورة الشراء `PoStageStepper`، بطاقات البنود و`GRN` وقيود المورد |
| `app/src/main/java/com/example/ui/modules/purchasing/PurchasingDetailPanels.kt` | `PoDetailPanel`، `GrnSection`، `SuppliersSection`، `SupplierDetailPanel` |
| `app/src/main/java/com/example/ui/modules/purchasing/PurchasingSheets.kt` | ترقية `CreatePoSheet` و`ReceiveGrnSheet` و`SupplierPaymentDialog` |
| `app/src/main/java/com/example/ui/modules/purchasing/PurchasingWorkspaceScreen.kt` | الشاشة الرئيسية بتوهج زمردي علوي، شريط تنبيهات مثبت، مرشحات `FlowRow`، وانتقالات `AUTO / REDUCED` |
| `app/src/test/java/com/example/ui/PhaseG3DPurchasingRobolectricTest.kt` | اختبارات دورة الشراء الكاملة (إنشاء PO ← استلام جزئي/كامل GRN ← فاتورة ← سداد)، والهاتف `360dp` API 29 والتابلت `768dp`/`1024dp` |

---

## 4. معرّفات `testTag` المحفوظة

`workspace_module_sec_05`، `po_create_button`، `po_tab_orders`، `po_tab_grn`، `po_tab_suppliers`، `po_feedback_banner`، `po_row_${po.poNumber}`، `po_detail_panel`، `po_action_receive`، `po_action_invoice`، `po_create_sheet`، `po_pick_med_${med.id}`، `po_draft_paid`، `po_draft_foc`، `po_draft_cost`، `po_add_line_button`، `po_submit_create_button`، `grn_receive_sheet`، `grn_paid_input_${medId}`، `grn_batch_input_${medId}`، `grn_confirm_receive_button`، `sup_row_${id}`، `sup_pay_button`، `sup_pay_amount_input`، `sup_pay_confirm_button`.
