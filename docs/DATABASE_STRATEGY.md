# Database Strategy — Pharmaceutical Ecosystem

**Status:** Official Reference — Phase 0 (Documentation Baseline)
**Current On-Disk Database:** `pharmaceutical_ecosystem.db`, Version `1`, 1 table (`system_metadata`)

---

## 1. Room and SQLite Policy

### Currently Enforced on Disk
- **Engine:** AndroidX Room `2.7.0` (`room-runtime`, `room-ktx`, KSP `room-compiler`) over Android platform SQLite.
- **Journal Mode:** Explicit `RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING` (`DatabaseProvider.kt:35`).
- **Foreign Keys:** `PRAGMA foreign_keys = ON` executed inside `RoomDatabase.Callback.onOpen()` (`DatabaseProvider.kt:45`).
- **No Destructive Fallback:** `fallbackToDestructiveMigration` is intentionally forbidden. Commercial pharmacy data must never be wiped silently.
- **Schema Export:** `exportSchema = true` (`PharmaDatabase.kt:19`) and `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` (`app/build.gradle.kts:79`).

### Open Hardening & Verification Gaps (Phase 0 / Phase 1)
1. **Schema v1 artifact (`1.json`) verified on disk (reconciled in Phase A.1):** `app/schemas/com.example.database.PharmaDatabase/1.json` **exists on disk** (`version = 1`, `identityHash = b50b27e67c69bd3fb0beb28890cc0f09`, single table `system_metadata`). Keep it tracked permanently in Git so future migrations can be verified deterministically with `MigrationTestHelper`.
2. **SQLite version verification:** Actual `sqlite_version()` on Android 10 (API 29) hardware (e.g., Samsung Galaxy A7 2018) has not been logged or verified yet. (Required before relying on newer SQLite syntax such as `RETURNING`, strict tables, or specific `CHECK`/partial-index features.)
3. **Connection PRAGMAs:** `busy_timeout`, `synchronous` level, and WAL checkpoint behavior under process death/backup are not yet configured or tested.
4. **Backup protection:** `android:allowBackup="true"` with empty rules risks copying inconsistent SQLite/WAL snapshots; must be locked down before storing commercial data.
5. **Avoid `OnConflictStrategy.REPLACE` on relational tables:** Existing `SystemMetadataDao.upsertAll` uses `REPLACE`. For commercial/parent tables, `REPLACE` executes `DELETE` + `INSERT`, which can trigger `ON DELETE CASCADE` and corrupt historical links. Use explicit `INSERT` (`ABORT`) or targeted `UPDATE` / Room `@Upsert` where safe.

---

## 2. Schema Versioning and Migration Strategy
- **`Migration B` Status:** Design-approved only (**Accepted — Not Implemented**). No commercial migrations have been written or executed (`DatabaseMigrations.ALL_MIGRATIONS = emptyArray()` on disk).
- **Planned Tests (`43` tests):** **`PROPOSED / UNEXECUTED`** — separate from the 12 actual local unit/Robolectric foundation tests currently in `app/src/test/`.
- Every schema change increments `DatabaseMigrations.DATABASE_VERSION` and registers an explicit `Migration(from, to)` object in `DatabaseMigrations.ALL_MIGRATIONS`.
- Every released schema version's exported JSON (`schemas/<fqcn>/<version>.json`) must be stored permanently in version control.
- Commercial data migrations must be **lossless** and tested with `MigrationTestHelper` (dependency `androidx.room:room-testing` to be added only when Phase 1 migrations begin and approved).
- Destructive table drops or silent resets are prohibited in production builds.
- Before creating commercial migrations (`v1 -> v2+`), the Canonical Table Registry (`#01–#55`), `D06 Evidence Gate`, `D25` restriction, pending decisions (`D09`, `D10`, `D14`, `D15`), and Wave 2 closure must be completed.

---

## 3. Atomic Transactions
- **Current Gap:** Zero `@Transaction` or `db.withTransaction { ... }` calls exist anywhere in the codebase today. `SystemStatusRepositoryImpl.ensureFoundationInitialized()` performs `getByKey()` then `upsertAll()` outside a transaction.
- **Retry Policy (`T38`):** Design-approved only (**Accepted — Not Implemented**): **4 attempts with intervals `0 / 25 / 75 / 150 ms`**; no retry engine exists in code yet.
- **Required Rule for All Commercial Writes:**
  - Every multi-step state change (read-check-write, invoice posting, batch deduction, inventory movement insertion, payment + allocation, return/reversal, and audit log entry) must run inside a single `RoomDatabase.withTransaction` block.
  - Repositories must **never** swallow `CancellationException` inside generic `catch (Throwable)` blocks (existing bug at `SystemStatusRepositoryImpl.kt:88` to be fixed in Phase 0).
  - External side effects (cash drawer, bank transfer, printing) must **never** be assumed atomic with SQLite commit (see `C-54-R` in `docs/ENGINEERING_DECISIONS.md`).

---

## 4. Money and Quantity Precision
- **Current Status:** No monetary columns or calculation engine exist yet.
- **Mandatory Principle:** Never use IEEE-754 floating point (`Float` / `Double` / SQLite `REAL`) for money, taxes, discounts, allocations, or authoritative inventory quantities.
- **Storage Direction:** Store exact integer minor units (`INTEGER` / Kotlin `Long`) or exact scaled integers according to currency/unit precision rules.
- **Open Decision Gate:** Exact rounding mode (truncation vs. floor vs. half-up — referenced historically in `C-47`), multi-currency rules (if any), and exact quantity scale must be recovered and signed off before Phase 1 DDL.

---

## 5. Idempotency
- Every externally triggered or retryable commercial command (checkout/POS post, payment submission, goods receipt posting, return acceptance, settlement) must carry a durable unique `idempotency_key` (enforced via `UNIQUE` index in SQLite).
- Duplicate attempts with the same key inside or after a crash/restart must return the previously committed outcome rather than creating duplicate movements or payments.
- For `C-54-R` external payments, prepared-state keys must remain distinct from confirmed-execution proof records.

---

## 6. Foreign Keys, Constraints, and Indexes
- **Foreign Keys:**
  - Enforce `ON DELETE RESTRICT` by default on historical/commercial references (products, batches, invoices, lines, payments, employees) so referenced records cannot be deleted accidentally.
  - Verify `PRAGMA foreign_keys` remains `ON` across pooled WAL connections on API 29.
- **Constraints:**
  - Use SQLite `CHECK` constraints where supported (e.g., non-negative quantities/prices, valid state enums, `accepted_qty + rejected_qty <= dispatched_qty` invariants where single-row applicable).
  - Use `UNIQUE` constraints for document numbers, barcodes, idempotency keys, and composite business keys.
- **Indexes:**
  - Index every foreign key column (SQLite does not auto-index FK columns).
  - Index primary operational query paths: FEFO lookup `(product_id, expiry_date, remaining_qty)`, barcode lookup, movement ledger `(batch_id, created_at)`, invoice/payment status and shift/date ranges, and audit log entity lookups.

---

## 7. Audit Trail
- Planned append-only `audit_logs` table (listed in historical W1 candidates; not yet created).
- Every commercial write, void, reversal, price override, manual stock adjustment, permission change, and shift open/close must write an audit entry inside the **same transaction** as the mutation.
- Audit records must capture: unique ID, timestamp, acting employee/shift, action type, target entity and ID, structured before/after or delta summary, and mandatory reason for sensitive actions.
- Audit rows must never be updated or deleted by normal app workflows.

---

## 8. Related Documents
- `docs/PROJECT_VISION.md`
- `docs/ARCHITECTURE.md`
- `docs/ENGINEERING_DECISIONS.md`
- `docs/DOMAIN_MODEL.md`
- `docs/ROADMAP.md`
