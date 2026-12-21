# Engineering Decisions Register — Pharmaceutical Ecosystem

**Status:** Official Reference — Phase 0 (Documentation Baseline)
**Overall Design Closure Status:** `DESIGN NOT CLOSED`
**Last Audited:** 2026-12-20

> **Strict Integrity Notice (No Fabrication):**
> Prior design reviews (`Rev 2.0–2.10`, `Post Rev 2.10`, and `Phase 03 Master Documentation Package`) occurred in earlier chat turns whose full text was compacted and was **never saved as files in this repository**.
> Per project rules, **no missing decision text, rationale, or approval status has been guessed or invented**. Every item whose full wording is not present in verifiable context or on disk is explicitly marked `Pending — Needs Recovery`.

---

## 1. Status Legend
- **Accepted:** Explicitly approved by the owner with verifiable evidence (design approval does **not** imply code implementation).
- **Implemented:** Present and verified in actual repository code on disk (separate from design approval).
- **Proposed:** Suggested during design review; awaiting owner sign-off.
- **Conditional:** Approved subject to an explicit gate or restriction (e.g., `D06`, `D25`).
- **Pending:** Not closed, awaiting owner ruling, or missing original text requiring recovery.
- **Conflict:** Historical contradiction known to exist across prior revisions; must NOT be silently merged or guessed.

---

## 2. Verified Implementation-Level Decisions (Evidenced on Disk)

| ID / Ref | Decision | Design Status | Implementation Status | Evidence / Notes |
|---|---|---|---|---|
| IMPL-01 | Native Android app in Kotlin + Jetpack Compose + Material 3 | Accepted | Implemented | Active codebase on disk (`app/src/main/java/`) |
| IMPL-02 | Strict Offline-First local-only Room/SQLite architecture (no Firebase, no `INTERNET` permission) | Accepted | Implemented | Verified in `app/build.gradle.kts`, merged `AndroidManifest.xml`, `PharmaDatabase.kt` |
| IMPL-03 | Arabic RTL-first UI with bundled local fonts (`Cairo`, `IBM Plex Sans Arabic`) and brand palette (no dynamic colors) | Accepted | Implemented | `Theme.kt`, `Type.kt`, `AndroidManifest.xml` |
| IMPL-04 | Explicit WAL journal mode, `PRAGMA foreign_keys = ON`, and no destructive fallback migration | Accepted | Implemented | `DatabaseProvider.kt`, `DatabaseMigrations.kt` |
| IMPL-05 | Lightweight manual DI via `AppContainer` (`by lazy`) | Accepted | Implemented | `core/di/AppContainer.kt` |
| IMPL-06 | Lazy initialization of `AppDestination.topLevelDestinations` to avoid Kotlin `<clinit>` cycle NPE | Accepted | Implemented | `AppDestination.kt`, verified by `AppDestinationUnitTest` and API 29/36 Robolectric tests |
| IMPL-07 | Isolate Robolectric unit test classes per JVM (`forkEvery = 1L`) for SDK 29 vs SDK 36 compatibility | Accepted | Implemented | `app/build.gradle.kts`, `AppStartupApi29RobolectricTest.kt`, `AppStartupApi36RobolectricTest.kt` |
| IMPL-08 | Permanent repository policies: `AGENTS.md` and `COMMIT_GUIDELINES.md` (`Automatic Commit — Manual Push`) | Accepted | Implemented | Root files; note active container has no `.git` directory |
| IMPL-09 | CI debug APK workflow uses ephemeral runner-generated debug keystore and `setup-android@v4` (`platform-tools`) + `PIPESTATUS[1]` | Accepted | Implemented | `.github/workflows/android-debug-apk.yml` |

*(Reconciled in Phase A.1: every `IMPL-01`–`IMPL-09` row explicitly separates `Design Status` and `Implementation Status`. Commercial design approvals below are **NOT implemented**.)*

---

## 3. Core Architecture Decision Register: `D01`–`D28`

**Owner-Confirmed Historical Summary:** **24 of 28** decisions are historically approved (`D06` = **`APPROVED WITH EVIDENCE GATE`**, `D25` = **`APPROVED WITH RESTRICTION`**). Exactly **4** decisions remain **`Pending`**: **`D09`, `D10`, `D14`, `D15`** (`D09` and `D15` retain unresolved historical conflicts). `24 + 4 = 28`.

> **Recovery Warning:** Full verbatim texts of `D01–D28` are **not present on disk** and were truncated from compacted conversation history. Statuses below reflect owner-confirmed historical accounting only; **no missing decision text or rationale has been invented**, and **zero commercial implementations exist on disk**.

| ID | Design Status | Implementation Status | Known Evidence & Recovery Note |
|---|---|---|---|
| D01 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D02 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D03 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D04 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D05 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D06 | Historically Approved + Conditional (**`APPROVED WITH EVIDENCE GATE`**) | Not Implemented | Included in 24/28 historical approval; separate unmet condition: exact evidence-gate criteria & verbatim text need recovery |
| D07 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D08 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D09 | **Pending / Conflict** | Not Implemented | Unresolved historical conflict; **do NOT merge or guess**; recover competing texts |
| D10 | **Pending** | Not Implemented | Confirmed pending (not in 24/28); verbatim text needs recovery |
| D11 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D12 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D13 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D14 | **Pending** | Not Implemented | Confirmed pending (not in 24/28); verbatim text needs recovery |
| D15 | **Pending / Conflict** | Not Implemented | Unresolved historical conflict; **do NOT merge or guess**; recover competing texts |
| D16 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D17 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D18 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D19 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D20 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D21 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D22 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D23 | Accepted (Historically Approved — 24/28) | Not Implemented | Available summary only (NOT recovered original text): **`concurrency layers`**; verbatim text & layer details need recovery |
| D24 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D25 | Historically Approved + Conditional (**`APPROVED WITH RESTRICTION`**) | Not Implemented | Included in 24/28 historical approval; separate unmet restriction: exact restriction wording & verbatim text need recovery |
| D26 | Accepted (Historically Approved — 24/28) | Not Implemented | Verbatim text needs recovery from original transcript |
| D27 | Accepted (Historically Approved — 24/28) | Not Implemented | Available summary only (NOT recovered original text): **`Model A` للدفعات المقدمة (advance payments)**; verbatim text & rules need recovery |
| D28 | Accepted (Historically Approved — 24/28) | Not Implemented | Available summary only (NOT recovered original text): **`SHA-256 canonical payload idempotency`**; verbatim text & canonicalization rules need recovery |

---

## 4. Design-Approved Execution Items, Waves, and `OSF-01`–`OSF-10` / `D-ADD-*`

| ID / Item | Design Status | Implementation Status | Known Evidence & Recovery Note |
|---|---|---|---|
| T38 | Accepted (Design Approved) | **Not Implemented** | Retry policy: **4 attempts with intervals `0 / 25 / 75 / 150 ms`**; additional details need recovery |
| Migration B | Accepted (Design Approved) | **Not Implemented** | Design approval only — **NOT a completed/executed migration** (`ALL_MIGRATIONS = emptyArray()` on disk) |
| 43 Planned Tests | **Proposed** | **UNEXECUTED** | Explicitly distinct from the 12 actual local unit/Robolectric foundation tests in `app/src/test/` |
| Wave 2 | **Not Closed** | Not Implemented | 4 historical table names candidate-only (`purchase_invoices`, `purchase_invoice_items`, `goods_receipts`, `goods_receipt_items`); slots unconfirmed |
| Wave 3 | **Not Started** | Not Implemented | Blocked pending prior closure and owner sign-off |
| OSF-01 | Pending — Needs Recovery | Not Implemented | Part of Phase 03 Owner Sign-Off package (26 total items in `PART A`) |
| OSF-02 | Pending — Needs Recovery | Not Implemented | Part of Phase 03 Owner Sign-Off package |
| OSF-03 | Pending — Needs Recovery | Not Implemented | Part of Phase 03 Owner Sign-Off package |
| OSF-04 | Pending — Needs Recovery | Not Implemented | Part of Phase 03 Owner Sign-Off package |
| OSF-05 | Pending — Needs Recovery | Not Implemented | Part of Phase 03 Owner Sign-Off package |
| OSF-06 | Pending — Needs Recovery | Not Implemented | Part of Phase 03 Owner Sign-Off package |
| OSF-07 | Pending — Needs Recovery | Not Implemented | Part of Phase 03 Owner Sign-Off package |
| OSF-08 | Pending — Needs Recovery | Not Implemented | Part of Phase 03 Owner Sign-Off package |
| OSF-09 | Pending — Needs Recovery | Not Implemented | Part of Phase 03 Owner Sign-Off package |
| OSF-10 | Pending — Needs Recovery | Not Implemented | Part of Phase 03 Owner Sign-Off package |
| D-ADD-02 | Pending — Needs Recovery | Not Implemented | Verbatim addendum text and status need recovery |
| D-ADD-05 | Pending — Needs Recovery | Not Implemented | Verbatim addendum text and status need recovery |

---

## 5. Closure Items: `C-52`–`C-54`

### `C-52` — Supplier Return Quantity Allocation (Rev 2.10)
- **Status:** Proposed / Pending Owner Sign-Off (`DESIGN NOT CLOSED`)
- **Implementation Status:** Not implemented (0% code, 0% DB tables).
- **Preserved Design Requirements (verbatim scope from Rev 2.10):**
  - Strictly separate quantities: `dispatched_qty`, `accepted_qty`, `rejected_qty`, `physically_returned_qty`, `pending_qty`.
  - Allocate every quantity directly to the original supplier return document line.
  - Never infer quantities from the financial value of a credit note.
  - Support differences in unit prices, taxes, and adjustments.
  - Prevent exceeding the actually dispatched quantity.
  - Prevent duplicate acceptance, rejection, or physical re-receipt of a quantity.
  - Preserve original batch cost and expiry *(remaining sub-clauses truncated in compaction — recover full Rev 2.10 text before implementation)*.
- **Impact:** Directly governs Phase 6 (Returns and Reversals) schema constraints and transaction invariants.

### `C-53`
- **Status:** Pending — Needs Recovery
- **Implementation Status:** Not implemented.
- **Note:** Only the identifier `C-53` is preserved in the current context. Exact title and requirements must be recovered from Rev 2.10 transcript before coding.

### `C-54` / `C-54-R` — External Cash/Bank Side-Effect Safety (Post Rev 2.10)
- **Status:** Proposed / Pending Owner Sign-Off (`DESIGN NOT CLOSED`)
- **Implementation Status:** Not implemented (0% code, 0% DB tables).
- **Preserved Design Requirements (verbatim scope from Post Rev 2.10):**
  - Explicitly distinguish between a local SQLite transaction and a physical cash/bank execution outside the app (R1 guarantees).
  - Handle the crash-recovery scenario: employee physically handed over cash or bank transfer executed -> app crashed before committing R1 completion -> app restarts and runs recovery.
  - Prevent re-paying an amount already physically delivered.
  - Define accepted proof of payment execution per channel.
  - Separate the prepared operation state from the actual payment state *(remaining sub-clauses truncated in compaction — recover full Post Rev 2.10 text before implementation)*.
- **Impact:** Directly governs Phase 5 (POS/Sales Payments) and Phase 6/7 (Supplier/Cash Settlements and Recovery UX).

---

## 6. Cross-Cutting Findings & Review References (`CCF-*`, `C-39`/`C-46`/`C-47`, `COST_REVALUATION`, `B-1`)

> **No Fabrication:** Full definitions of the items below are **not available** in current context or on disk. Only verified identifiers and preserved brief topic tags are listed.

| ID / Ref | Design Status | Implementation Status | Known Evidence / Recovery Note |
|---|---|---|---|
| CCF-01 | Pending — Needs Recovery | Not Implemented | Identifier only in current context; recover verbatim definition and ruling |
| CCF-04 | Pending — Needs Recovery | Not Implemented | Identifier only in current context; recover verbatim definition and ruling |
| CCF-08 | Pending — Needs Recovery | Not Implemented | Identifier only in current context; recover verbatim definition and ruling |
| CCF-10 | Pending — Needs Recovery | Not Implemented | Identifier only in current context; recover verbatim definition and ruling |
| C-39 | Pending — Needs Recovery | Not Implemented | Referenced historically alongside cardinality review; exact text needs recovery |
| C-46 | Pending — Needs Recovery | Not Implemented | Referenced historically alongside cardinality review; exact text needs recovery |
| C-47 | Pending — Needs Recovery | Not Implemented | Referenced historically regarding truncation vs. floor rounding; exact ruling needs recovery |
| COST_REVALUATION | Pending — Needs Recovery | Not Implemented | Referenced historically as mirror/cost-revaluation review item; exact text needs recovery |
| B-1 | Pending / Conditional Lab Gate | Not Executed | Referenced as lab verification check alongside `Room 2.7.0` and `sqlite_version()` on API 29 |

Additional preserved historical registry context:
- Canonical Table Registry `#01–#55` reconciliation status (`0` ID+identity verified on disk; `1` `system_metadata` identity verified on disk with **Canonical Table ID `#01` unconfirmed**; `8` partially verified slots `#17, #18, #23, #29, #30, #32, #34, #55` — note `#32` referenced as `cash_sessions`; `19` historically named slots unconfirmed [15 W1 + 4 W2]; `24` documentation gaps; `3` deferred `#52–#54`).
- Prior review topic reference: `AUTOINCREMENT` rollback behavior.

---

## 7. Known Contradictions and Open Items Requiring Owner Input
1. **`D09` and `D15` historical conflicts (plus `D10` and `D14` pending):** All four remain **`Pending`** outside the 24/28 approved count; conflicts must NOT be resolved by guessing.
2. **Design-approved vs. implemented separation:** `Migration B` and `T38` (4 attempts: `0/25/75/150ms`) are **design-approved only** and **not implemented**; the 43 planned tests are **`PROPOSED / UNEXECUTED`**; **Wave 2 is not closed**; **Wave 3 has not started**.
3. **`#01 system_metadata` slot assignment:** Table identity is **verified on disk** (`SystemMetadataEntity`), while historical slot `#01` remains **proposed / unconfirmed** (`1+15+1=17` validates count consistency only).
4. **`AGENTS.md` auto-commit rule vs. container limitation:** `AGENTS.md` mandates `Automatic Commit — Manual Push`, while the active AI Studio container has no `.git` directory; agents must report this limitation clearly instead of fabricating commits/hashes.
5. **Repository missing original design corpus:** Full original texts of `D01–D28`, `T38`, `Migration B`, `OSF-01..OSF-10`, `D-ADD-02`, `D-ADD-05`, `C-53`, `CCF-01/04/08/10`, `C-39/C-46/C-47`, `COST_REVALUATION`, `B-1`, and the truncated endings of `C-52`/`C-54-R` must be restored verbatim before Schema Freeze.
