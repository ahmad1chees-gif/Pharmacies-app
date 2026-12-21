# Implementation Roadmap — Pharmaceutical Ecosystem

**Status:** Official Reference — Phase 0 (Documentation Baseline)
**Current Position:** Phase 0 — Documentation baseline established; code hardening & design recovery still open.
**Commercial Implementation Progress:** ~0% (Phase 1 foundation shell only; ~10%–12% of total commercial vision).

> **Execution Rule:** Do not begin commercial table creation or migrations until Phase 0 Exit Criteria are met and the owner signs off on the recovered Canonical Decisions and Table Registry.

---

## Phase 0 — Reference Baseline, Design Recovery, and Foundation Hardening
- **Goal:** Store approved engineering docs inside `docs/`, recover missing verbatim texts (`D01–D28` [24/28 historically approved; `D06` Evidence Gate, `D25` restricted; 4 pending `D09`/`D10`/`D14`/`D15`], `T38` [`0/25/75/150ms`], `Migration B` [design-approved, not implemented], `OSF-01..10`, `D-ADD-02`, `D-ADD-05`, `CCF-01/04/08/10`, `C-39/C-46/C-47`, `COST_REVALUATION`, `B-1`, `C-53`, full `C-52`/`C-54-R`), close **Wave 2** (not closed; **Wave 3** not started), execute or schedule the **43 proposed/unexecuted tests**, keep `app/schemas/com.example.database.PharmaDatabase/1.json` (`version = 1`, `identityHash = b50b27e67c69bd3fb0beb28890cc0f09`, `system_metadata` only — verified on disk) tracked in Git, and fix verified foundation defects.
- **Prerequisites:** Owner access to prior design transcripts for missing decision texts.
- **Planned Files / Components:**
  - Docs (this step): `docs/PROJECT_VISION.md`, `docs/ARCHITECTURE.md`, `docs/ENGINEERING_DECISIONS.md`, `docs/DOMAIN_MODEL.md`, `docs/DATABASE_STRATEGY.md`, `docs/ROADMAP.md`
  - Subsequent code-hardening task (requires owner go-ahead): `SystemStatusRepositoryImpl.kt` (rethrow `CancellationException`, transaction wrapper, real DB inspection), `HomeViewModel.kt` (cancel prior `retry()` job + safe Factory check), `SystemInfoViewModel.kt` (safe Factory check), `SystemInfoScreen.kt` (extract hardcoded Arabic strings to `strings.xml`), split `HomeScreen.kt` (< 500 lines), `AndroidManifest.xml` (`allowBackup="false"` or explicit exclusion rules), keep `app/schemas/com.example.database.PharmaDatabase/1.json` tracked in Git (do not alter Schema v1), evaluate removing unused `material-icons-extended`.
- **Required Tests:** Coroutine cancellation propagation, repeated `retry()` idempotency, disk DB close/reopen persistence, tab click-through navigation (`Home` / `System` / `Identity`), `SystemInfoScreen` & `DesignIdentityScreen` Robolectric tests, API 29 SQLite version check on physical device.
- **Acceptance Criteria:** Docs reviewed and signed off (`DESIGN CLOSED`); `1.json` verified on disk and tracked in Git; 100% green unified test suite & lint; zero known foundation defects.
- **Key Risks:** Starting commercial DDL with unresolved `D09`/`D15` conflicts or untracked schema changes causes costly breaking migrations later.

---

## Phase 1 — Core Foundation Data, Security, and Audit (W1 Core)
- **Goal:** Implement pharmacy settings, document numbering sequences, roles/permissions/employees, shifts, append-only `audit_logs`, and exact money/quantity value types.
- **Prerequisites:** Phase 0 closed and Canonical DDL approved.
- **Expected Components:** New Room entities/DAOs/migrations (`v1 -> v2`), `androidx.room:room-testing` (if approved), `Money` / exact arithmetic helpers, `TransactionRunner` abstraction, RBAC core domain rules, pharmacy setup UI.
- **Required Tests:** `MigrationTestHelper` (`1 -> 2`), FK/UNIQUE/CHECK constraint tests, atomic rollback tests, audit-log immutability tests, API 29 device `sqlite_version()` log.
- **Acceptance Criteria:** Lossless migration verified; every sensitive action records an audit log inside the same transaction; zero floating-point money types.
- **Key Risks:** Choosing wrong currency/rounding scale or using `OnConflictStrategy.REPLACE` on relational parent rows.

---

## Phase 2 — Medicines and Products Catalog
- **Goal:** Implement categories, manufacturers, units of measure, unit conversions, products, and barcodes.
- **Prerequisites:** Phase 1 complete.
- **Expected Components:** Catalog entities/DAOs/repositories/use cases, search/filter UI, barcode entry/lookup UI, unit conversion engine.
- **Required Tests:** Lossless unit conversion tests, duplicate barcode rejection, offline Arabic/English search tests, migration test, Compose UI tests (compact + wide RTL).
- **Acceptance Criteria:** Full offline CRUD with audit trail and exact unit conversions.
- **Key Risks:** Ambiguous conversion ratios between pack/strip/unit or slow search without proper indexing.

---

## Phase 3 — Inventory, Batches, Movements, and FEFO
- **Goal:** Implement batch tracking (expiry, cost provenance), append-only inventory movement ledger, derived/guarded balances, FEFO allocation engine, and negative-stock prevention.
- **Prerequisites:** Phase 2 complete.
- **Expected Components:** Batch and movement entities/DAOs, FEFO selector domain service, idempotent stock-adjustment workflow, inventory overview & expiry-watch UI.
- **Required Tests:** FEFO ordering across expired/expiring/valid batches, atomic stock deduction + movement write, duplicate idempotency key test, negative-stock rejection, persistence across DB close/reopen.
- **Acceptance Criteria:** Balance always equals sum of committed movements; expired batches blocked from regular dispensing.
- **Key Risks:** Balance drift or double deduction on process crash/restart.

---

## Phase 4 — Purchasing, Suppliers, and Goods Receipt (GRN)
- **Goal:** Implement suppliers, purchase invoices, and decoupled goods receipts (`GRN`) creating batches with verified acquisition cost provenance.
- **Prerequisites:** Phase 3 complete.
- **Expected Components:** Supplier & W2 entities (`purchase_invoices`, `purchase_invoice_items`, `goods_receipts`, `goods_receipt_items`), receiving workflow UI, price/quantity variance tracking.
- **Required Tests:** Full and partial receipts, variance handling, atomic batch + movement posting, duplicate-posting idempotency, migration tests.
- **Acceptance Criteria:** No stock enters inventory without a confirmed GRN and linked movement row.
- **Key Risks:** Coupling financial invoice posting too tightly with physical receipt during partial deliveries.

---

## Phase 5 — Sales, POS Checkout, and Payments
- **Goal:** Implement fast RTL point-of-sale checkout, automatic FEFO batch allocation, sales invoices/payments, payment allocation ledger, shift linkage, and `C-54-R` payment state separation.
- **Prerequisites:** Phases 1 and 3 (Phase 4 strongly recommended for real batch costs).
- **Expected Components:** Sales invoice/line/payment/allocation entities & DAOs, POS screen optimized for mid-range devices (Galaxy A7 2018 / Exynos 7885), `remember`/`derivedStateOf` state isolation, payment channel proof model.
- **Required Tests:** Multi-batch FEFO sale, split/partial payment allocation, double-tap idempotency, crash-recovery state separation (`C-54-R`), performance smoke test on physical Android 10 device.
- **Acceptance Criteria:** Single atomic transaction posts invoice, batch deductions, movements, payment/allocation, and audit log; no duplicate charge on recovery.
- **Key Risks:** UI jank on older hardware; double payment on external cash/bank crash recovery.

---

## Phase 6 — Returns and Reversals
- **Goal:** Implement sales returns and supplier returns (`C-52`) with explicit quantity tracking (`dispatched_qty`, `accepted_qty`, `rejected_qty`, `physically_returned_qty`, `pending_qty`), cost/expiry preservation, and append-only reversals.
- **Prerequisites:** Phases 4 and 5 complete.
- **Expected Components:** Return/credit/reversal entities & DAOs, line-level allocation invariants, return workflows UI.
- **Required Tests:** Over-return prevention, duplicate accept/reject/re-receipt blocking, credit-note amount vs. quantity independence, exact cost/expiry preservation, balanced accounting reversal.
- **Acceptance Criteria:** Full traceability back to original invoice line and batch; zero destructive deletion of historical records.
- **Key Risks:** Re-receiving returned stock twice or corrupting historical batch cost.

---

## Phase 7 — Financials, Prescriptions, Digital Office, and Analytics
- **Goal:** Implement cash session/shift reconciliation, profit reports from snapshotted cost, prescription workflows with strict privacy, digital office tasks/expiry alerts, and data-integrity diagnostics.
- **Prerequisites:** Phases 5 and 6 complete.
- **Expected Components:** Reconciliation & reporting queries (indexed), profit & anomaly checks, prescription records, expiry/low-stock alerts, release hardening (APK size, backup/restore workflow, keystore safety).
- **Required Tests:** Report reconciliation against atomic ledgers, large-dataset query performance tests, privacy/backup verification, end-to-end physical device test matrix.
- **Acceptance Criteria:** Every reported figure reconciles to the append-only ledger; release readiness gates passed.
- **Key Risks:** Query latency on large ledgers without composite indexes; patient privacy exposure if backup/export is misconfigured.

---

## Related Documents
- `docs/PROJECT_VISION.md`
- `docs/ARCHITECTURE.md`
- `docs/ENGINEERING_DECISIONS.md`
- `docs/DOMAIN_MODEL.md`
- `docs/DATABASE_STRATEGY.md`
