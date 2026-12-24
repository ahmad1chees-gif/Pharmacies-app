# Phase G3-A — Premium POS Experience Plan

**Project:** Pharmaceutical Ecosystem (Offline-First · Arabic RTL · IQD)  
**Identity:** *Clinical Depth. Calm Precision.*  
**Scope:** Module 04 (`PosWorkspaceScreen`, `PosCartCheckoutPanel`, `PosInvoicesReturnsSection`) + new focused helper `PosVisualComponents.kt`.  
**Out of Scope:** G3-B, G3-C, G3-D, `SimulationStore`/engine/calculators/models, Room/schema/migrations, `AndroidManifest.xml`, and new external libraries.

---

## 1. Key UX & Visual Opportunities Identified in Current POS

1. **Workspace & Split Hierarchy (`PosWorkspaceScreen.kt`):**
   - No subtle ambient emerald depth wash or compact live shift status strip below the tabs (cashier cannot instantly confirm open shift code & live cart count inside the Sell tab).
   - Product rows already added to the cart look identical to unadded products — adding an in-cart quantity indicator pill (`×N`) and soft emerald highlight speeds up rapid repeat scanning.
   - Mobile persistent bottom cart bar (`pos_mobile_cart_bar`) is flat and lacks subtle floating elevation, emerald top hairline when non-empty, and animated net total feedback.

2. **Cart, Discounts & Payment Ergonomics (`PosCartCheckoutPanel.kt`):**
   - Discount chips (`0%`–`20%`) and Payment mode chips (`CASH`, `CARD`, `SPLIT`, `CREDIT`) currently sit inside horizontal `LazyRow`s inside a narrow checkout column (`~44%` width on tablets!), hiding options off-screen and forcing extra sideways scrolling. Replacing both with `FlowRow` makes **all options immediately visible in one glance**.
   - Payment mode chips lack semantic icons (`Payments`, `CreditCard`, `CallSplit`, `AccountBalanceWallet`).
   - Split payment mode lacks a live visual proportion bar (`PharmaStackedSegmentBar` reused from `PharmaCharts.kt`) showing Cash / Card / Credit share instantly.
   - Cart lines can be elevated with a `3.dp` Start-edge emerald indicator bar, crisp tactile stepper frame (`>= 48.dp` unsized `IconButton` targets preserved), and animated quantity/total transitions that honor `PharmaTheme.reducedMotion`.

3. **Receipt & Invoices/Returns (`PosWorkspaceScreen.kt`, `PosInvoicesReturnsSection.kt`):**
   - Issued receipt bottom sheet can open with a calm animated emerald check seal (`PosReceiptHeaderSuccess`) and a clear primary/secondary action (`إصدار فاتورة جديدة`).
   - `INVOICES` tab lacks a compact summary KPI strip (`PharmaResponsiveKpiGrid`) and quick status filter chips (`ALL`, `COMPLETED`, `PARTIALLY_RETURNED`, `FULLY_RETURNED`).
   - Return sheet (`pos_return_sheet`) can present clearer payment allocation pills and tactile return steppers without duplicating engine pro-rata refund math.

---

## 2. Planned File Changes

- **Add:** `app/src/main/java/com/example/ui/modules/pos/PosVisualComponents.kt` — cohesive, reusable POS visual atoms (`PosShiftStatusStrip`, `PosAddButton`, `PosCartSummaryTotalBox`, `PosSplitAllocationBar`, `PosReceiptHeaderSuccess`, `PosInvoicesSummaryHeader`).
- **Modify:** `app/src/main/java/com/example/ui/modules/pos/PosWorkspaceScreen.kt`
- **Modify:** `app/src/main/java/com/example/ui/modules/pos/PosCartCheckoutPanel.kt`
- **Modify:** `app/src/main/java/com/example/ui/modules/pos/PosInvoicesReturnsSection.kt`
- **Add:** `app/src/test/java/com/example/ui/PhaseG3APosRobolectricTest.kt`

---

## 3. Non-Negotiable Preservation Rules

- **100% of business calculations & payment rules** remain routed strictly through `SimulationSelectors`, `SimulationCalculators`, and `SimulationAction`.
- **100% of existing `testTag`s** remain unchanged for zero test regression (`PhaseR3`, `PhaseV42`).
- **Motion discipline:** Every animation (`animateFloatAsState`, `AnimatedContent`, `AnimatedVisibility`) checks `PharmaTheme.reducedMotion` (`AUTO` / `REDUCED`).
- **Accessibility:** All interactive targets retain `>= 48.dp` minimum touch targets and clear Arabic `contentDescription`s.
- **No new libraries, no bitmaps/Lottie, no changes to Room or engine.**

---

## 4. Verification Matrix

- Phone `360dp` (API 29 / Android 10) light theme + bottom cart bar + modal cart sheet.
- Medium tablet `768dp` portrait dark theme.
- Expanded tablet `1024dp` landscape split workspace (zero overlap / clipping).
- Search & category filter, cart add/inc/dec/remove, discount `0%`–`20%`, Cash/Card/Split/Credit flows (including split allocation bar & credit customer reference), receipt completion sheet, invoice status filter & return sheet.
- `AUTO` and `REDUCED` motion behavior.
- Full `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and SHA-256 verification of protected & engine files.
