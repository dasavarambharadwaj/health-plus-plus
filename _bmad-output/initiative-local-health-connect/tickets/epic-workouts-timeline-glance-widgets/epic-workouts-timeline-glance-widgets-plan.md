---
title: 'Workouts, Timeline & Quick-Glance Widgets (E06)'
type: feature
epic: epic-workouts-timeline-glance-widgets
created: '2026-12-26'
status: built
baseline_revision: 'f61d7535ccad3091a7f61e83e3604c314ee8751f'
---

## Intent

Build responsive `WorkoutsTrackWidget` (`2×2`, `4×2`, `4×3`, locked `V1` M3E Focus Tiles) displaying latest workout, mini `Today's Track` lines, and upcoming planned session, deep-linking directly into `HealthDeepLinks.TODAY_TRACK_URI` or `workoutDetailUri(id)`.

## Code Map

- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/widgets/HealthGlanceWidgets.kt` — `WorkoutsTrackWidget` & `WorkoutsTrackWidgetReceiver`.
- `app/src/main/res/xml/workouts_track_widget_info.xml` & `app/src/main/AndroidManifest.xml`.

## Verification

- Verified `2026-12-26`: Widget label moved to `res/values/strings.xml`; `:app:testDebugUnitTest` (67/67), `:app:lintDebug`, `:app:assembleRelease` (R8), and `verify_release_manifest.sh` (`PASS`) succeeded. Pending HITL: One UI launcher & deep-link check.
