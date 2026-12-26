---
type: epic
title: "Google Health-Inspired Calm UI, Time-Series Charts & Interactive Scrubbing"
parent: initiative-local-health-connect
covers: [CAP-2, CAP-3, CAP-5, CAP-6]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
sources:
  - _bmad-output/initiative-local-health-connect/initiative-local-health-connect.md
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
after: [epic-health-connect-sync-and-obtainium, epic-evidence-based-insight-engine, epic-today-home-and-basic-metrics, epic-explore-sleep-recovery-cardio, epic-explore-workouts-routes-planned, epic-explore-body-vitals-health-vault, epic-you-hub-sources-routines-export]
refined: true
status: built
risk: medium
---

# Google Health-Inspired Calm UI, Time-Series Charts & Interactive Scrubbing

## Description

Redesign the entire `health ++` UI around the calm matte dark Google Health / Fitbit visual system provided by the user on `2026-12-26` (8 reference screenshots): `#0E1011` matte canvas, flat `#1A1D1F` rounded cards, zero heavy gradients, sky-blue active pill (`#80D4FF` fallback while keeping dynamic color hooks), connected `D | W | M | 3M | Y` pills, `< > ↺` period navigation, real cached time-series charts with personal-range bands, interactive touch-drag scrubbing, multi-lane connected Sleep hypnogram, and `Week / Month` Exercise stadium-pill overview.

## Invariants

- **INV-1 — Zero network privacy:** Zero `INTERNET` / Wi-Fi / network permissions or map tiles.
- **INV-2 — Strict Health Connect read-only:** Strict `READ_*` only; zero `WRITE_*`.
- **INV-3 — Open reputable-source derivations:** Zero black-box scores (`Cardio Load`, `Sleep Score`, `Readiness Score`, `Fitness Age`, coupled `ACWR`). Use `Learn more` → quiet DOI citation bottom sheet.
- **INV-4 — Progressive permission resilience:** Denied/missing metrics degrade gracefully (`No data` sparkline cards still show prior available days without crashing). Keep `READ_MEDICAL_DATA_*` absent from the release manifest.

## Stories

- **11.1** — Calm matte design tokens, `D/W/M/3M/Y` chart chrome, Room time-series loader, and reusable Canvas chart kit
- **11.2** — `Vitals` sparkline hub + `MetricTrendDetailScreen` for all scalar/trend metrics
- **11.3** — Interactive touch-scrubbable `HeartRateDetailScreen` with dotted zone lines & zone bars
- **11.4** — Multi-lane connected `SleepDetailScreen` hypnogram (`Timeline / Benchmarks / 30-day average`)
- **11.5** — `WorkoutsOverviewScreen` (`Week / Month` stadium day pills & filter chips) + matte adaptive `WorkoutDetailScreen`
- **11.6** — Matte `Explore` category hub, `BodyClinicalScreen` (BP paired range + CGM scrub curve), `Today` & `You` restyle, unit/Compose tests, and `v0.6.0` release verification

## Verification

- Verified `2026-12-26` (`versionCode = 6`, `versionName = "0.6.0"`):
  - `:core:insights:test`: 37/37 passed
  - `:core:healthdata:testDebugUnitTest`: 35/35 passed
  - `:app:testDebugUnitTest`: 73/73 passed (including 6 new `TimeSeriesLoaderTest` tests)
  - `:app:lintDebug` & `:app:lintVitalRelease`: passed (0 errors; fixed `NonObservableLocale` in `GoogleHealthComponents.kt` and `SleepDetailScreen.kt`)
  - `:app:assembleRelease` (R8 minified): `BUILD SUCCESSFUL` (`app-release-unsigned.apk`, 4.9 MB)
  - `./scripts/verify_release_manifest.sh`: `PASS: Release manifest verified (0 network/wifi, 42 READ_* HC permissions, rationale + alias present, allowBackup=false).`
