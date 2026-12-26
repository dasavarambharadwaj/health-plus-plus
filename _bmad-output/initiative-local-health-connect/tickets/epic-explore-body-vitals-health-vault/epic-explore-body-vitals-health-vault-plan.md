---
title: 'Explore — Body, Clinical Vitals (B1 Gauge Grid) & Opt-In Vault (E09)'
type: feature
epic: epic-explore-body-vitals-health-vault
created: '2026-12-26'
status: built
baseline_revision: 'f61d7535ccad3091a7f61e83e3604c314ee8751f'
---

## Intent

Deliver the locked ultra-visual, minimal-text **`B1` Vibrant Gauge Grid** (`BodyClinicalScreen`): hero BP 4-segment bar + marker, radial SpO2 arc, site-locked Temp pill gauge, Weight area sparkline, BMI/BF dual bars, Lean/Bone/Water pill strip, CGM vertical stacked bar, urgent safety notice banner when triggered, and opt-in local toggles for Cycle (7), Nutrition/Hydration (read-only), and FHIR Health Vault (12 categories — keeping `READ_MEDICAL_DATA_*` out of the release manifest to preserve `verify_release_manifest.sh`).

## Code Map

- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/body/BodyClinicalScreen.kt`

## Verification

- Verified `2026-12-26`: `:app:testDebugUnitTest` (67/67), `:app:lintDebug`, `:app:assembleRelease` (R8), and `verify_release_manifest.sh` (`PASS`) succeeded (`READ_MEDICAL_DATA_*` intentionally kept absent from manifest). Pending: actual FHIR `@ExperimentalPersonalHealthRecordApi` Room storage/sync, dedicated tests, and on-device visual QA.
