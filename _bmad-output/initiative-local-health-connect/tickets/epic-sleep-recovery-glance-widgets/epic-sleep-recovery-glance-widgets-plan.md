---
title: 'Sleep & Recovery Glance Widgets (E05)'
type: feature
epic: epic-sleep-recovery-glance-widgets
created: '2026-12-26'
status: built
baseline_revision: 'f61d7535ccad3091a7f61e83e3604c314ee8751f'
---

## Intent

Build responsive `SleepRecoveryWidget` (`2×2`, `4×2`, `4×3`, locked `V1` M3E Focus Tiles) reusing `E04`'s `GlanceSnapshotCoordinator` and `RefreshWidgetsAction`. Surfaces sleep duration, efficiency, unweighted recovery signal count (`X/Y in range`), HRV, and RHR — zero Sleep Score or Readiness Score (`INV-3`, `INV-4`).

## Code Map

- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/widgets/HealthGlanceWidgets.kt` — `SleepRecoveryWidget` & `SleepRecoveryWidgetReceiver`.
- `app/src/main/res/xml/sleep_recovery_widget_info.xml` & `app/src/main/AndroidManifest.xml`.

## Verification

- Verified `2026-12-26`: Widget label moved to `res/values/strings.xml`; `:app:testDebugUnitTest` (67/67), `:app:lintDebug`, `:app:assembleRelease` (R8), and `verify_release_manifest.sh` (`PASS`) succeeded. Pending HITL: One UI launcher verification.
