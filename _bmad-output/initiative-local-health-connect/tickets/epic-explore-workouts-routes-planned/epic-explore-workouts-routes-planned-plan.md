---
title: 'Explore — Adaptive Workouts, Offline Routes & Planned Training (E08)'
type: feature
epic: epic-explore-workouts-routes-planned
created: '2026-12-26'
status: built
baseline_revision: 'f61d7535ccad3091a7f61e83e3604c314ee8751f'
---

## Intent

Upgrade `WorkoutDetailViewModel` / `WorkoutDetailScreen` into an **adaptive** workout detail view rendering strictly recorded sensors per session (offline vector GPS `ExerciseRoute` polyline with zero map tiles per `INV-1`, `%HRmax` / HR zone ribbon, power, cadence, strength segments, laps, `sRPE`), and deliver `WorkoutsOverviewScreen` with uncoupled `7d vs prior 4w avg` volume bars (no ACWR risk label), WHO `≥2` strength days/wk, and planned Health Connect sessions.

## Code Map

- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/workouts/WorkoutsOverviewScreen.kt`
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/WorkoutDetailViewModel.kt`
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/WorkoutDetailScreen.kt`

## Verification

- Verified `2026-12-26`: `:app:testDebugUnitTest` (67/67), `:app:lintDebug`, `:app:assembleRelease` (R8), and `verify_release_manifest.sh` (`PASS`) succeeded. Pending: dedicated unit/Compose tests for `WorkoutsOverviewScreen` & adaptive route/sensor cards, plus on-device visual QA.
