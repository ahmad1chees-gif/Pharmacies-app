# Phase G2 — Dashboard Visual Transformation Report

**Project:** Pharmaceutical Ecosystem (Native Android · Kotlin + Jetpack Compose · Offline-First · Arabic RTL · IQD)  
**Identity:** *Clinical Depth. Calm Precision.*  
**Scope:** Dashboard (`WorkspaceDashboardScreen`) + supporting theme/chart/DataStore motion preference only. Zero changes to `SimulationStore`, Room, schema, migrations, manifest, local fonts, or external dependencies.  
**Status:** Complete — awaiting owner review and approval before starting Phase G3.

---

## 1. Summary of Implemented Changes

1. **Dashboard Visual Hierarchy (`DashboardHeroComponents.kt` + `WorkspaceDashboardScreen.kt`):**
   - Single focal emerald `DashboardHeroCard` (`dash_hero_card`) with layered gradient, radial glow, specular hairline border, and `3.dp` shadow (`PharmaElevation.hero`).
   - Live sales (`dash_kpi_sales`) with animated tabular numerals, invoice count, real baseline variance pill, `PharmaMiniSparkline` (`dash_hero_sparkline`), and live shift cashbox (`dash_kpi_shift_cash`).
   - Subtle ambient emerald top wash (`220.dp`) with zero bitmaps.
   - Press-scaled quick action buttons (`dash_quick_pos`, `dash_quick_inventory`, `dash_quick_purchasing`).
   - Four secondary `KpiStripCell`s with Material Icons Extended (`Inventory2`, `Schedule`, `LocalShipping`, `AccountBalanceWallet`) and live `PharmaStackedSegmentBar` for stock buckets inside `dash_kpi_stock`.
   - `FinancialSnapshotPanel` with real `COGS` vs `Gross Profit` `PharmaStackedSegmentBar` (`dash_finance_composition_bar`) while keeping demo expenses explicitly isolated.
   - Alerts section with `animateContentSize`, Start-edge `3.dp` severity stripe, and emerald empty state.
   - Existing POs/Invoices tables and `InvoicePreviewSheet` (`dashboard_invoice_preview_sheet`) preserved.

2. **Interactive Chart Upgrade (`PharmaCharts.kt`):**
   - Vertical `Brush` gradients, one-shot `420ms` reveal (instant when reduced motion is active).
   - Real baseline average dashed line (`computeBaselineAverageIqd`).
   - Tap and horizontal drag/scrub gesture support (`detectTapGestures` + `detectHorizontalDragGestures` + `resolveChartBarIndex`), selection halo column, gentle haptics (`TextHandleMove`), and floating `ChartTooltipCard` (`chart_tooltip_card`, `chart_tooltip_dismiss`).
   - Explicit LTR plot container wrapping the bar plot and X-axis rows so `Canvas` physical coordinates, hit slots (`chart_bar_select_$idx`, `heightIn(min = 48.dp)`), and day labels remain aligned 1:1 while Arabic text and Tooltip stay RTL.
   - Added `PharmaMiniSparkline` and `PharmaStackedSegmentBar` / `PharmaBarSegment`.

3. **Design Tokens & Local `MotionPreference` (DataStore only):**
   - Extended `PharmaExtendedColors` (Light & Dark), `PharmaElevation`, and `PharmaMotion` without modifying core emerald `#0B5D42` / `#5BC999`.
   - Added `LocalPharmaReducedMotion`, `PharmaTheme.reducedMotion`, and `rememberSystemReducedMotion()` reading `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` safely.
   - Reused existing `androidx.datastore:datastore-preferences:1.1.7` (`pharma_showcase_prefs`) — **0 new dependencies**.
   - Added `MotionPreference` (`AUTO` / `REDUCED`) persisted strictly in DataStore (NOT in `SimulationStore` or Room) and exposed in `SimulationControlSheet` (`motion_pref_AUTO`, `motion_pref_REDUCED`).

4. **Icon & Animation Decisions Honored:**
   - Primary icons: **Material Icons Extended** (no Lucide added).
   - **`lottie-compose` deferred** — pure Jetpack Compose Animation APIs, `Canvas`, and `GraphicsLayer`.

---

## 2. File Inventory

### Added Files (3 including this report)
- `app/src/main/java/com/example/ui/dashboard/DashboardHeroComponents.kt`
- `app/src/test/java/com/example/ui/PhaseG2DashboardRobolectricTest.kt`
- `docs/promotional/experience/g2/G2_IMPLEMENTATION_REPORT.md`

### Modified Files (13)
- `app/src/main/java/com/example/domain/model/ShowcaseModels.kt`
- `app/src/main/java/com/example/domain/repository/ShowcasePreferencesRepository.kt`
- `app/src/main/java/com/example/data/showcase/DataStoreShowcasePreferencesRepository.kt`
- `app/src/main/java/com/example/MainActivity.kt`
- `app/src/main/java/com/example/ui/shell/WorkspaceOverlays.kt`
- `app/src/main/java/com/example/ui/shell/WorkspaceShell.kt`
- `app/src/main/java/com/example/designsystem/theme/Color.kt`
- `app/src/main/java/com/example/designsystem/theme/Elevation.kt`
- `app/src/main/java/com/example/designsystem/theme/Theme.kt`
- `app/src/main/java/com/example/ui/components/BusinessSurfaces.kt`
- `app/src/main/java/com/example/ui/components/PharmaCharts.kt`
- `app/src/main/java/com/example/ui/dashboard/WorkspaceDashboardScreen.kt`
- `app/src/test/java/com/example/ShowcaseRobolectricTest.kt`

---

## 3. Verification Results (Local JVM / Gradle)

### Unit & Robolectric Tests
- Full suite run (`25` test files, including `PhaseG2DashboardRobolectricTest`): **all suites passed** prior to a 1-line lint fix in `PhaseG2DashboardRobolectricTest.kt` line 257 (`StateFlowValueCalledInComposition`).
- Post-fix targeted run (`./gradlew :app:testDebugUnitTest --tests com.example.ui.PhaseG2DashboardRobolectricTest :app:lintDebug`): **`BUILD SUCCESSFUL in 38s`** (`9/9` passed, `0` failures, `0` errors). Current XML directory contains only that targeted suite XML because `--tests` overwrote prior XML files.
- `PhaseG2DashboardRobolectricTest` covers:
  1. `chart helpers resolve pointer offsets and baseline average accurately`
  2. `interactive bar chart opens tooltip on tap shows variance and dismisses cleanly`
  3. `motion preference persists strictly in datastore across repository instances`
  4. `theme respects explicit reduced motion and system animator duration scale`
  5. `control sheet displays motion preference toggle and triggers callback`
  6. `dashboard hero and kpis reflect live simulation sales accurately`
  7. `dashboard renders live closed shift state when no shift is open`
  8. `dashboard works cleanly on compact 360dp android 10 api 29`
  9. `dashboard works cleanly on medium 768dp tablet portrait in dark theme`

### Static Analysis (`lintDebug`)
- **0 Errors**, **52 Warnings** (verified directly from `app/build/reports/lint-results-debug.xml`).

### Debug APK Build
- Path: `app/build/outputs/apk/debug/app-debug.apk`
- Size: `23,153,923` bytes (`22.08 MiB`, `+332,555` bytes / `+1.46%` vs V4.2 debug APK of `22,821,368` bytes).
- SHA-256: `f735a0bb395b9bf3084f92a83a19997af3224121aa1346a0c497ad6fa8ea3374`
- External libraries added: **0** (`app/build.gradle.kts` and `gradle/libs.versions.toml` untouched).
- Bitmap / audio / 3D assets added: **0**.

### Protected & Engine File Integrity
- Protected files intact: **7/7** (`AndroidManifest.xml`, `DatabaseProvider.kt`, `PharmaDatabase.kt`, `DatabaseMigrations.kt`, `backup_rules.xml`, `data_extraction_rules.xml`, `1.json`).
- Simulation engine intact: **11/11**.
- Manifest flags confirmed: `INTERNET` absent, `android:allowBackup="false"`, `android:supportsRtl="true"`.
- Local fonts intact: `cairo.ttf` (`33,672` bytes), `ibm_plex_sans_arabic.ttf` (`54,780` bytes).

---

## 4. Limitations & Risks
- **No real device, emulator, or `adb` testing was performed** (cloud build environment only). All UI tests ran on local JVM via Robolectric (`360dp` API 29 and `768dp` tablet portrait dark theme). Note: `1024dp` expanded layout was not given its own dedicated test method in `PhaseG2DashboardRobolectricTest.kt`. Real frame pacing on `Samsung Galaxy A7 (2018) / Android 10 / API 29` and visual appearance should be verified on a physical device.
- **No Git repository initialized (`.git` absent):** No commit was created and no commit hash exists. No push was performed.
- **Suggested Conventional Commit message:**
  `feat(dashboard): transform dashboard visuals with hero card, interactive chart, and motion preference`
