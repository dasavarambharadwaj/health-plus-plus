---
title: 'Core Activity & Daily Goal Glance Widgets (E04)'
type: feature
epic: epic-core-activity-glance-widgets
created: '2026-12-26'
status: built
baseline_revision: 'f61d7535ccad3091a7f61e83e3604c314ee8751f'
context:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/design-direction-local-health-connect/EXPERIENCE.md
  - _bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/metric-rule-catalog.md
---

## Intent

Build the shared Jetpack Glance snapshot foundation (`GlanceSnapshotCoordinator`, `RefreshWidgetsAction` enqueuing `WorkManager` `SyncReason.MANUAL_REFRESH`, `updateAllHealthWidgets` hook in `HealthSyncWorker`) and the responsive `ActivityGoalWidget` (`2×2`, `4×2`, `4×3`, locked `V1` M3E Focus Tiles) displaying Steps, WHO MVPA, and Active Burn (`INV-1`–`INV-4`).

## Code Map

- `app/build.gradle.kts` — Added `libs.androidx.glance.appwidget`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/widgets/GlanceSnapshotCoordinator.kt` — One-shot Room + `:core:insights` snapshot reader (zero continuous `Flow` in `provideContent`).
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/widgets/HealthGlanceWidgets.kt` — `RefreshWidgetsAction`, `ActivityGoalWidget`, `ActivityGoalWidgetReceiver`, `updateAllHealthWidgets`.
- `app/src/main/res/xml/activity_widget_info.xml` & `app/src/main/AndroidManifest.xml` — Widget provider metadata & receiver registration.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/sync/HealthSyncWorker.kt` — Calls `updateAllHealthWidgets()` after `SyncRunResult.Completed`.

## Verification

- Verified `2026-12-26`: Widget labels moved to `res/values/strings.xml` so `apkanalyzer` parses the merged manifest cleanly; `:app:testDebugUnitTest` (67/67), `:app:lintDebug`, `:app:assembleRelease` (R8), and `verify_release_manifest.sh` (`PASS`) succeeded. Pending HITL: One UI launcher resize/tap-to-refresh check.
