---
title: 'Explore — Sleep, Recovery, Cardio & Shared Evidence System (E07)'
type: feature
epic: epic-explore-sleep-recovery-cardio
created: '2026-12-26'
status: built
baseline_revision: 'f61d7535ccad3091a7f61e83e3604c314ee8751f'
---

## Intent

Establish the shared `Explore` shell (Vibrant `V1` Editorial Lens Stack), `InsightEvaluationCoordinator` connecting all `:core:insights` rules to `health_cache.db`, on-device `LocalUserProfile` (`app_state.db` `user_settings`), reusable `EvidenceComponents` (locked `V1` quiet `ⓘ` pill + `ModalBottomSheet` with DOIs, `BaselineRangeTrack`, `InsufficientBaselineBar`, `UrgentReferenceBanner`), and the locked `V4` `SleepRecoveryCardioScreen` (Stacked Hypnogram & Vitals Waterfall).

## Code Map

- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/insights/LocalUserProfile.kt`
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/insights/EvidenceComponents.kt`
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/insights/InsightEvaluationCoordinator.kt`
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreInsightsHeader.kt`
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/SleepRecoveryCardioScreen.kt`
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreScreen.kt`

## Verification

- Verified `2026-12-26`: `:core:insights:test` (37/37), `:core:healthdata:testDebugUnitTest` (35/35), `:app:testDebugUnitTest` (67/67), `:app:lintDebug`, `:app:assembleRelease` (R8), and `verify_release_manifest.sh` (`PASS`) succeeded. Pending: dedicated unit/Compose tests for `SleepRecoveryCardioScreen` & `InsightEvaluationCoordinator`, plus on-device visual QA.
