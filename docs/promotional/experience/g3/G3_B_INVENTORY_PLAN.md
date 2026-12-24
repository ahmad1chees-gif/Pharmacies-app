# Phase G3-B — Premium Inventory Experience Plan

**Project:** Pharmaceutical Ecosystem (Offline-First · Arabic RTL · IQD)  
**Identity:** *Clinical Depth. Calm Precision.*  
**Scope:** Module 03 — Inventory & Batches (`InventoryWorkspaceScreen.kt` modularized into `InventoryVisualComponents.kt`, `InventoryFefoAndMovements.kt`, and `InventoryWorkspaceScreen.kt`).  
**Out of Scope:** G3-C, G3-D, `SimulationStore`/engine/selectors/calculators/models, Room/schema/migrations, `AndroidManifest.xml`, and new external libraries.

---

## 1. Key UX & Visual Opportunities Identified

1. **4-Bucket Stock Overview (`InventoryWorkspaceScreen.kt`):**
   - Currently shows 4 plain KPI cards without Material Icons or a visual stacked distribution bar showing how pharmacy stock is split across **Available / Reserved / Isolated / Damaged**.
   - `PharmaTabStrip` does not show live counts for Batches and Movements tabs.
2. **Batches Table & Detail Panel (`BatchesSection` / `BatchDetailPanel`):**
   - Sort chips sit inside a horizontal `LazyRow` instead of `FlowRow`.
   - `PharmaDataTable` did not pass `selectedKey = selectedBatchId`, so active selection lacked row highlighting.
   - `BatchDetailPanel` placed 4 `KpiStripCell`s in one cramped horizontal `Row` — tight inside both `360dp` phones and the `40%` right pane on `1024dp` tablets. Switching to a spacious **2×2 `PharmaResponsiveKpiGrid`** + animated `PharmaStackedSegmentBar` makes all 4 buckets immediately legible.
   - Expiry urgency is shown as raw text (`(XXي)`) rather than a crisp semantic `BatchExpiryBadge`.
   - Quantity action dialog (`Quarantine` / `Damage` / `Release`) can add icon-coded headers and fast `نصف / الكل` helper chips while strictly preserving engine limits.
3. **FEFO Planner (`FefoPlannerSection`):**
   - Medicine selector used horizontal `LazyRow` hiding medicines off-screen — switching to `FlowRow` surfaces every medicine cleanly.
   - Adding a live **Fulfilled vs Unfulfilled** `PharmaStackedSegmentBar`, quick quantity presets (`5`, `15`, `30`, `50`), numbered `FefoStepCard` rows, and Start-edge `3.dp` striped excluded-batch cards makes FEFO visually unforgettable and effortless to understand.
4. **Stock Movements (`StockMovementsSection`):**
   - Previously had no search or movement-type filter. Adding pure UI `TableToolbar` search + `FlowRow` movement-type filter chips speeds up auditing GRN, Sale, Quarantine, Damage, Release, and Return entries.

---

## 2. Planned File Structure (Modular, < 500 lines each)

- **Add:** `app/src/main/java/com/example/ui/modules/inventory/InventoryVisualComponents.kt`
- **Add:** `app/src/main/java/com/example/ui/modules/inventory/InventoryFefoAndMovements.kt`
- **Modify:** `app/src/main/java/com/example/ui/modules/inventory/InventoryWorkspaceScreen.kt`
- **Add:** `app/src/test/java/com/example/ui/PhaseG3BInventoryRobolectricTest.kt`

---

## 3. Non-Negotiable Preservation Rules

- **100% of stock buckets, FEFO ordering, cost valuation, and quarantine/damage/release rules** stay exclusively in `SimulationSelectors` / `SimulationAction`.
- **100% of existing `testTag`s** remain unchanged (`workspace_module_sec_03`, `inv_tab_batches`, `inv_tab_fefo`, `inv_tab_movements`, `inv_feedback_banner`, `inv_search_input`, `inv_batch_row_*`, `inv_batch_detail_panel`, `inv_action_quarantine`, `inv_action_damage`, `inv_action_release`, `inv_dialog_qty_input`, `inv_dialog_confirm_button`).
- **Motion:** Honor `PharmaTheme.reducedMotion` (`AUTO` / `REDUCED`) everywhere.
- **Accessibility:** Minimum `48.dp` touch targets on all controls and clear Arabic `contentDescription`s.
- **Zero new external libraries, zero bitmaps/Lottie, zero engine/DB changes.**

---

## 4. Verification Matrix

- Expanded tablet `1024dp` Master-Detail layout (zero overlap or horizontal clipping).
- Medium tablet `768dp` portrait in dark theme.
- Compact phone `360dp` (`Android 10 / API 29`).
- 4-bucket overview & batch detail quarantine/damage/release workflow with live movement verification.
- FEFO planner presets, coverage bar, and excluded batches.
- Movements search & type filter chips.
- `AUTO` and `REDUCED` motion parity.
- Full `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and SHA-256 baseline integrity check.
