# Project Vision — Pharmaceutical Ecosystem

**Status:** Official Reference — Phase 0 (Documentation Baseline)
**Last Verified Against Disk:** 2026-12-20
**Design Closure Status:** `DESIGN NOT CLOSED` — `D01–D28`: 24/28 historically approved (`D06` Evidence Gate, `D25` restricted), 4 pending (`D09`, `D10`, `D14`, `D15`); **Wave 2: NOT CLOSED**; **Wave 3: NOT STARTED** (see `docs/ENGINEERING_DECISIONS.md`)

> **Important Distinction:** This document records the verified vision, boundaries, and current scope of the project. None of the ten commercial pharmacy domains described below are implemented in code yet. The repository currently contains only the Phase 1 engineering foundation.

---

## 1. Vision and Purpose
Pharmaceutical Ecosystem is a native Android application designed for local, standalone pharmacy operations in an Arabic RTL-first environment (current UI copy references operational suitability for the Iraqi market in `app/src/main/res/values/strings.xml`).

The project aims to provide a reliable, auditable, commercial-grade pharmacy management system that operates completely offline on a single device without depending on cloud services or constant internet connectivity.

---

## 2. Promotional Prototype vs. Production Scope

| Aspect | Current Promotional Prototype (On Disk) | Target Production System (Planned / Not Yet Built) |
|---|---|---|
| Primary goal | Demonstrate native architecture, Arabic RTL design system, local Room/SQLite WAL foundation, and adaptive layout | Execute full commercial pharmacy workflows with accounting-grade integrity |
| Deployment model | Single pharmacy, single Android device | Single pharmacy, single device (multi-device/cloud sync not approved in current scope) |
| Database tables | 1 technical table (`system_metadata`) | Approved canonical commercial schema (historically tracked as `#01–#55`, not closed or implemented) |
| Business modules | 0 implemented (10 non-interactive reserved domain slots on `HomeScreen`) | 10 operational pharmacy domains |
| Cloud / network | Zero network calls, no `INTERNET` permission | Offline-First core; any future external integration requires explicit owner approval |
| Auth / RBAC | None | Roles, permissions, employees, shifts, and audit accountability (planned) |
| Backup & recovery | `android:allowBackup="true"` with empty rules (**known gap**) | Controlled local backup/restore policy protecting financial and patient data |

> **Platform Metadata Note:** `metadata.json` retains `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` strictly as a Google AI Studio platform requirement. The Android application code itself has zero AI, Firebase, Retrofit, or cloud dependencies.

---

## 3. Core Architectural Principles

### 3.1 Strict Offline-First Operation
- All runtime state and persistence must live locally on the device using Room over SQLite.
- Zero runtime dependency on Firebase, Firestore, remote REST APIs, or payment gateways.
- The `AndroidManifest.xml` declares no `INTERNET` permission (verified in merged manifest).

### 3.2 Privacy and Data Safety
- Pharmacy operational data, supplier pricing, financial records, and future patient/prescription data must remain strictly on-device.
- Android automatic cloud backup (`allowBackup="true"` with empty `backup_rules.xml` and `data_extraction_rules.xml`) is an open Phase 0 hardening item and must be restricted before storing real commercial data.
- Secret keys, release keystores, and credentials must never be committed to public repositories. (Note: `debug.keystore.base64` currently exists at the repo root outside `.gitignore` and must be excluded from public pushes.)

### 3.3 Language and Accessibility
- Primary UI language: Arabic with enforced RTL layout (`LocalLayoutDirection.Rtl` in `Theme.kt` and `android:supportsRtl="true"` in `AndroidManifest.xml`).
- Bundled local TrueType fonts (`cairo.ttf` and `ibm_plex_sans_arabic.ttf`) with zero downloadable font requests.
- Adaptive layout supporting phones (`NavigationBar` below `600.dp`) and wide screens (`NavigationRail` at `>= 600.dp`).
- Target device baseline includes Android 10 (API 29) physical hardware (verified manually by owner on Samsung Galaxy A7 2018 for launch and navigation) alongside `minSdk = 24`.

---

## 4. Target Application Scope — The Ten Domains

All ten domains below are **NOT IMPLEMENTED** in code or database schema today. On the current `HomeScreen`, they appear solely as ten generic reserved architectural cards (`slot_01`–`slot_10` in `LocalFoundationDataSource.kt`).

| # | Domain (Arabic / English) | Implementation Status |
|---|---|---|
| 1 | إدارة الصيدلية / Pharmacy Management | Not implemented |
| 2 | إدارة الأدوية والمنتجات / Medicines & Products Catalog | Not implemented |
| 3 | إدارة المخزون والدفعات / Inventory & Batches | Not implemented |
| 4 | المبيعات ونقطة البيع / Sales & POS | Not implemented |
| 5 | المشتريات والموردون / Purchasing & Suppliers | Not implemented |
| 6 | الوصفات والخدمات الصيدلانية / Prescriptions & Pharmacy Services | Not implemented |
| 7 | الإدارة المالية / Financial Management | Not implemented |
| 8 | الموظفون والورديات / Employees & Shifts | Not implemented |
| 9 | المكتب الرقمي / Digital Office | Not implemented |
| 10 | التحليلات وجودة البيانات / Analytics & Data Quality | Not implemented |

---

## 5. Related Documents
- `docs/ARCHITECTURE.md` — Verified current implementation vs. architectural gaps
- `docs/ENGINEERING_DECISIONS.md` — Decision register and recovery status (`D01–D28`, `T38`, `OSF-01..10`, `D-ADD-*`, `C-52..54`)
- `docs/DOMAIN_MODEL.md` — Conceptual business domain model and preserved constraints
- `docs/DATABASE_STRATEGY.md` — Room/SQLite rules, schema versioning, transactions, precision, and audit strategy
- `docs/ROADMAP.md` — Phased execution plan (Phase 0 and Commercial Phases 1–7)
