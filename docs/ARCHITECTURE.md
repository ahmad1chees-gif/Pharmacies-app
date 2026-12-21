# Architecture — Pharmaceutical Ecosystem

**Status:** Official Reference — Phase 0 (Documentation Baseline)
**Verified Against Disk:** 2026-12-20
**Current Phase Implemented:** Phase 1 Engineering Foundation only (zero commercial features)

---

## 1. Current System Overview
The codebase is a clean, layered single-module native Android application (`:app`) written exclusively in Kotlin with Jetpack Compose and Material Design 3.

Verified project identifiers and toolchain:
- `namespace`: `com.example`
- `applicationId`: `com.aistudio.pharmaeco.qxmvrt`
- `versionCode` / `versionName`: `1` / `1.0`
- `minSdk` / `targetSdk` / `compileSdk`: `24` / `37` / `37` (`minorApiLevel = 0`)
- Gradle `9.3.1`, AGP `9.1.1`, Kotlin `2.4.21`, KSP `2.3.14`
- Compose BOM `2026.06.01` (Compose UI `1.11.4`, Material 3 `1.4.0`)
- Navigation Compose `2.8.9`, Activity Compose `1.10.1`, Core KTX `1.18.0`
- Lifecycle declared `2.8.7` (resolved `2.9.4` in APK `META-INF`), SavedState resolved `1.3.2`
- Room `2.7.0` (`room-runtime`, `room-ktx`, `room-compiler` via KSP), Coroutines `1.10.2`
- Robolectric `4.16.1` with `forkEvery = 1L` in `app/build.gradle.kts`

Codebase footprint (verified via `wc -l`):
- Main Kotlin source: **35 files, 2,758 lines**
- Test Kotlin source: **6 files, 401 lines** (12 tests in `app/src/test/`)
- Instrumented test template: **1 file** (`ExampleInstrumentedTest.kt`)

---

## 2. Package Layers and Responsibilities

| Layer / Package | Current Contents | Responsibility |
|---|---|---|
| `com.example` | `PharmaApplication`, `MainActivity` | Application bootstrap (`AppContainer`) and single-activity Compose host with `enableEdgeToEdge()` |
| `com.example.core.di` | `AppContainer` | Lightweight manual constructor injection using `by lazy` |
| `com.example.core.dispatcher` | `DispatcherProvider`, `DefaultDispatcherProvider` | Coroutine dispatcher abstraction (`main`, `io`, `default`) |
| `com.example.core.result` | `AppResult` (`Success`, `Error`) | Typed result wrapper for local async operations |
| `com.example.core.components` | `PharmaCard`, `SectionHeader`, `StatusBadge`, `InfoKeyValueRow`, `ActionNavigationCard` | Reusable flat M3 UI primitives |
| `com.example.designsystem.theme` | `Color`, `Shape`, `Spacing`, `Type`, `Theme` | Centralized semantic colors, typography (`Cairo`, `IBM Plex Sans Arabic`), 8.dp spacing grid, enforced RTL |
| `com.example.navigation` | `AppDestination`, `PharmaNavHost` | Top-level routes (`home`, `system`, `identity`) with `by lazy` `topLevelDestinations` |
| `com.example.presentation` | `PharmaApp`, `home/*`, `system/*`, `identity/*` | Adaptive shell (`NavigationBar` / `NavigationRail`), 3 foundation screens, ViewModels, `StateFlow` UI states |
| `com.example.domain` | `FoundationModels`, `SystemStatusRepository`, `InitializeFoundationUseCase`, `ObserveFoundationStatusUseCase` | Framework-independent models, repository interface, and use cases |
| `com.example.data` | `LocalFoundationDataSource`, `SystemStatusRepositoryImpl` | Static architectural metadata and repository implementation over Room DAO |
| `com.example.database` | `PharmaDatabase`, `DatabaseProvider`, `DatabaseMigrations`, `SystemMetadataEntity`, `SystemMetadataDao` | Local SQLite database configured with WAL and `PRAGMA foreign_keys = ON` |

---

## 3. Startup and Runtime Flow
1. `PharmaApplication.onCreate()` instantiates `AppContainer(this)`. No database open or heavy I/O happens synchronously in `onCreate()`.
2. `MainActivity.onCreate()` calls `enableEdgeToEdge()`, retrieves `appContainer`, and mounts `PharmaceuticalEcosystemTheme { PharmaApp(appContainer) }`.
3. `PharmaApp` reads `AppDestination.topLevelDestinations` (lazily initialized to avoid the Kotlin sealed-class `<clinit>` cycle that previously caused an NPE on launch) and selects `NavigationBar` (`< 600.dp`) or `NavigationRail` (`>= 600.dp`).
4. `PharmaNavHost` starts on `home` (`HomeRoute`), which creates `HomeViewModel` via `HomeViewModel.Factory`.
5. `HomeViewModel.init` calls `InitializeFoundationUseCase()` on `Dispatchers.IO`, which triggers lazy `DatabaseProvider.getDatabase()` creation, writes 5 technical metadata keys into `system_metadata` (preserving `foundation.initialized_at_ms` if present), and collects `ObserveFoundationStatusUseCase()` as a `Flow`.

---

## 4. Database and Local Storage (Current Reality)
- Engine: Room `2.7.0` over Android platform SQLite (`pharmaceutical_ecosystem.db`, version `1`).
- Journal mode: Explicit `WRITE_AHEAD_LOGGING` (`DatabaseProvider.kt:35`).
- Foreign keys: `PRAGMA foreign_keys = ON` in `RoomDatabase.Callback.onOpen()` (`DatabaseProvider.kt:45`).
- Migrations: `DatabaseMigrations.ALL_MIGRATIONS = emptyArray()`. No destructive fallback is enabled.
- Schema export: `exportSchema = true` with `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`. Verified on disk: `app/schemas/com.example.database.PharmaDatabase/1.json` (`formatVersion: 1`, `version: 1`, `identityHash: b50b27e67c69bd3fb0beb28890cc0f09`, single table `system_metadata`; must be kept tracked in Git).
- Tables present: **1 technical table only (`system_metadata`)**. Zero commercial tables exist.

---

## 5. Navigation, DI, and State Management
- **Navigation:** Navigation Compose `2.8.9` with string-based routes (`ROUTE_HOME`, `ROUTE_SYSTEM`, `ROUTE_IDENTITY`). State saving/restoration enabled via `saveState`/`restoreState`/`launchSingleTop`. **Gap:** Not yet migrated to `@Serializable` type-safe routes (needed once arguments like invoice/batch IDs exist).
- **Dependency Injection:** Manual constructor injection via `AppContainer`. Simple and appropriate for Phase 1; will require domain-scoped feature containers as commercial modules grow.
- **State Management:** Sealed UI states (`Loading`, `Ready`, `Error`) exposed via `StateFlow` and consumed using `collectAsStateWithLifecycle()`.
- **Theming:** Brand palette enforced (no wallpaper dynamic colors), dark and light color schemes defined, RTL layout forced at theme root.

---

## 6. Verified Current Defects and Architectural Gaps
1. **Schema v1 artifact tracking (reconciled in Phase A.1):** `app/schemas/com.example.database.PharmaDatabase/1.json` **exists on disk** (`version: 1`, `identityHash: b50b27e67c69bd3fb0beb28890cc0f09`, table `system_metadata` only); ensure it stays tracked in Git and validated with `MigrationTestHelper` once migrations exist.
2. **Swallowed coroutine cancellation:** `SystemStatusRepositoryImpl.kt:88` uses `catch (throwable: Throwable)` without rethrowing `CancellationException`.
3. **Non-atomic read-then-write:** `SystemStatusRepositoryImpl.kt:42-94` executes `getByKey()` then `upsertAll()` outside a Room transaction (`withTransaction` / `@Transaction` unused across entire repo).
4. **Un-cancelled retry coroutine:** `HomeViewModel.kt:29-55` launches a new collection job on `retry()` without cancelling the prior job.
5. **Hardcoded snapshot flags:** `SystemStatusRepositoryImpl.kt:36-37` hardcodes `isOfflineFirstOnly = true` and `commercialTablesCreated = false` instead of inspecting actual database state.
6. **Unchecked ViewModel factory casts:** `HomeViewModel.kt:62` and `SystemInfoViewModel.kt:73` cast without verifying `modelClass.isAssignableFrom(...)`.
7. **Hardcoded UI strings & file size:** `SystemInfoScreen.kt:185,324-325` contains inline Arabic strings instead of `strings.xml`; `HomeScreen.kt` is 542 lines (over the 500-line guideline).
8. **DEX / APK bloat:** `material-icons-extended` (`1.7.8`) expands `classes.dex` to ~44 MB uncompressed (~19.8 MB debug APK) while only ~18 icons are used.
9. **Backup and keystore hygiene:** `android:allowBackup="true"` with empty rules in `AndroidManifest.xml`; `debug.keystore.base64` exists at root outside `.gitignore`.
10. **Dependency alignment watch item:** `navigation-compose:2.8.9` runs alongside resolved `lifecycle:2.9.4`, `savedstate:1.3.2`, and `compose:1.11.4` (no current crash observed after the `AppDestination` fix, but worth tracking).
11. **Missing docs on disk:** Prior design reviews (`Rev 2.7–2.10`, `Phase 03`) were not stored in the repository; recovery status is documented in `docs/ENGINEERING_DECISIONS.md`.
12. **CI/Git gap:** No `.git` repository exists inside this container; GitHub Actions workflow `.github/workflows/android-debug-apk.yml` handles CI builds externally.

---

## 7. Verification Baseline
- Previously executed unified test suite (`./gradlew :app:testDebugUnitTest --no-daemon`): **12/12 PASSED** across isolated JVMs (`forkEvery = 1L`), including API 29 and API 36 `MainActivity` launch tests and `PharmaApp` `NavigationBar`/`NavigationRail` tests.
- Lint (`./gradlew :app:lintDebug --no-daemon`): **0 Fatal / Error / `NewApi` / `InlinedApi`**, 51 warnings.
- Real device check: Owner confirmed APK installation, launch, and navigation on Samsung Galaxy A7 2018 (Android 10 / API 29).
- **Not yet tested / implemented:** Secondary screens (`SystemInfoScreen`, `DesignIdentityScreen`) in automated tests, tab click-through navigation, disk DB close/reopen persistence tests, `MigrationTestHelper`, and SQLite engine version (`sqlite_version()`) on API 29 hardware. Additionally, **`Migration B`** and **`T38`** (4 attempts: `0/25/75/150 ms`) are design-approved only (**not implemented**), and the **43 planned tests** are **`PROPOSED / UNEXECUTED`** (distinct from the 12 actual foundation tests above).

---

## 8. Related Documents
- `docs/PROJECT_VISION.md`
- `docs/ENGINEERING_DECISIONS.md`
- `docs/DOMAIN_MODEL.md`
- `docs/DATABASE_STRATEGY.md`
- `docs/ROADMAP.md`
