# Domain Model — Pharmaceutical Ecosystem

**Status:** Official Reference — Phase 0 (Conceptual / Target Design)
**Implementation Status on Disk:** **0% commercial implementation.** Only `FoundationModels.kt` (technical metadata descriptors) exists in `com.example.domain`.

> **Design Gate Notice:** None of the tables below exist on disk (only `system_metadata` exists in Room v1). **Wave 2 is NOT CLOSED** and **Wave 3 has NOT STARTED**. Do not generate Room entities or DDL directly from this document until `docs/ENGINEERING_DECISIONS.md` gates/conflicts (`D06 Evidence Gate`, `D25` restriction, pending `D09`/`D10`/`D14`/`D15`, `C-52–C-54`, `CCF-*`, canonical `#01–#55` registry) are restored and signed off by the owner.

---

## 1. Historical Named Table Candidates (Context Only — Canonical Slots Unconfirmed)
Prior Phase 03 reconciliation preserved the following table names from historical waves **W1** and **W2**. Their canonical `#01–#55` slot assignments are **UNCONFIRMED** and must not be guessed:

- **W1 (15 names — configuration, security, catalog foundation; NOT implemented on disk):**
  `pharmacy_settings`, `system_settings`, `document_sequences`, `roles`, `permissions`, `role_permissions`, `employees`, `employee_shifts`, `audit_logs`, `categories`, `manufacturers`, `units_of_measure`, `products`, `product_unit_conversions`, `product_barcodes`
- **W2 (4 names — purchasing and receiving; Wave 2 NOT CLOSED; NOT implemented on disk):**
  `purchase_invoices`, `purchase_invoice_items`, `goods_receipts`, `goods_receipt_items`
- **Wave 3:** **NOT STARTED** (zero finalized tables on disk).
- **Verified on Disk (1 technical table — historical slot `#01` unconfirmed):**
  `system_metadata`
- **Mentioned in Historical Review Log (slot confirmation required):**
  `cash_sessions` (referenced with `#32`)

---

## 2. Core Business Concepts and Responsibilities

### 2.1 Product, Batch, and Inventory Movement
- **Product (`products` — planned):**
  - Represents a pharmaceutical or retail SKU with category, manufacturer, base/dispensing units, unit conversion factors (`product_unit_conversions`), and barcodes (`product_barcodes`).
  - Must never store mutable stock quantity as an unaudited scalar overwriting history.
- **Batch (planned — table name pending Canonical DDL):**
  - Represents a specific physical lot of a product with expiry date, acquisition cost (preserving original cost), and receiving provenance.
  - Supports **FEFO** (First-Expired, First-Out) dispensing order, blocking expired/quarantined batches from normal sale.
- **Inventory Movement (planned — table name pending Canonical DDL):**
  - Append-only ledger recording every quantity delta (receipt, sale, adjustment, customer return, supplier return, reversal) referencing the exact product, batch, source document line, actor/shift, and idempotency key.
  - Invariant: Stock balance must always reconcile to the sum of committed movements; negative stock must be prevented by atomic database checks.

### 2.2 Sales Invoice and Payment
- **Sales Invoice (planned — table name pending Canonical DDL):**
  - Header and line items capturing the sold product, dispensed unit, conversion to base unit, batch allocation(s), unit price, discount, tax, and snapshot of cost basis at sale time (for true historical profit calculation).
  - Linked to the acting employee and active shift/cash session.
- **Payment (planned — table name pending Canonical DDL):**
  - Records financial settlement by channel (e.g., cash, bank/electronic channel, credit/receivable).
  - Under `C-54-R` (proposed, not closed), external cash/bank execution must be separated from the prepared local DB state so crash recovery never double-pays or falsely records unexecuted transfers.

### 2.3 Purchase Invoice, Goods Receipt, and Supplier Payment
- **Purchase Invoice (`purchase_invoices`, `purchase_invoice_items` — W2 candidate):**
  - Financial/commercial obligation document from a supplier capturing billed quantities, unit prices, discounts, and taxes.
- **Goods Receipt (`goods_receipts`, `goods_receipt_items` — W2 candidate):**
  - Physical warehouse intake document decoupled from financial billing to support partial receipts and price/quantity variance reconciliation.
  - Only confirmed goods receipts generate positive `Inventory Movement` rows and batch creation/cost provenance.
- **Supplier Payment (planned — table name pending Canonical DDL):**
  - Records outgoing payments to suppliers with channel proof and crash-safe execution state (`C-54-R`).

### 2.4 Payment Allocation
- **Payment Allocation (planned — table name pending Canonical DDL):**
  - Explicit join/allocation ledger linking a `Payment` (customer or supplier) to one or more invoices/obligations with allocated amounts.
  - Supports partial payments, split payments across channels, multi-invoice settlements, and reversals without mutating historical payment rows.
  - Invariant: Sum of active allocations for a payment must not exceed the payment amount; sum allocated to an invoice must not exceed its payable balance (unless explicit credit/advance handling is approved).

### 2.5 Returns and Reversals
- **Sales Returns & Reversals (planned):**
  - Must reference the original sales invoice line and original batch(es) so quantities and cost basis reverse accurately without deleting or overwriting the original sale.
- **Supplier Returns (`C-52` — Rev 2.10 proposed, full text needs recovery):**
  - Must explicitly track and separate:
    - `dispatched_qty`
    - `accepted_qty`
    - `rejected_qty`
    - `physically_returned_qty`
    - `pending_qty`
  - Every quantity must be allocated to the original supplier return document line.
  - Quantities must **never** be inferred from a credit note's financial value.
  - Must support unit price, tax, and adjustment differences.
  - Must prevent exceeding `dispatched_qty` and prevent duplicate acceptance, rejection, or physical re-receipt.
  - Must preserve original batch cost and expiry date.
- **Accounting Rule:** Posted commercial records use append-only compensating/reversal entries rather than destructive deletion.

---

## 3. Cross-Cutting Domain Invariants
1. **Atomic Posting:** Every multi-table commercial event (invoice + batch deduction + inventory movement + payment/allocation + audit log) executes inside a single SQLite transaction.
2. **Idempotency:** Retrying a command (double-tap, crash recovery, process restart) must produce at most one business effect using durable unique idempotency keys.
3. **Auditability:** Critical mutations record actor, shift, timestamp, operation type, reference entity/id, and reason in an append-only `audit_logs` table.
4. **External Side-Effect Safety (`C-54-R`):** Prepared local operation state is separate from confirmed external cash/bank execution state, with explicit per-channel proof of execution to prevent double payment after crashes.
5. **No Silent Floating-Point Math:** Monetary values, taxes, discounts, and unit conversions require an approved exact numeric policy before implementing commercial tables (exact precision/rounding decision `C-47` text requires recovery).

---

## 4. Related Documents
- `docs/PROJECT_VISION.md`
- `docs/ARCHITECTURE.md`
- `docs/ENGINEERING_DECISIONS.md`
- `docs/DATABASE_STRATEGY.md`
- `docs/ROADMAP.md`
