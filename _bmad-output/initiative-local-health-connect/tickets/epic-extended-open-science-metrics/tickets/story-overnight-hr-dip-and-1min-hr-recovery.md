---
id: 1
type: story
title: "Add Overnight HR Dip and 1-min post-workout HR Recovery trend"
parent: epic-extended-open-science-metrics
covers: [E12-REQ-01, E12-REQ-02]
okrs: []
invariants: [INV-1, INV-3, INV-4]
context:
  - _bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/metric-rule-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
after: []
refined: true
hitl: false
risk: medium
---

# Add Overnight HR Dip and 1-min post-workout HR Recovery trend

## Description

Add two autonomic heart-rate trend rules backed by existing cached `HeartRateRecord` / `heart_rate_minutes` and `SleepSessionRecord` / `ExerciseSessionRecord` rows:

1. **Overnight HR Dip (`recovery.nocturnal_hr_dip`)**: Compares mean sleeping HR against mean daytime awake HR for each day (`bpm` delta and `%` dip) plus a 7d/30d personal baseline. Wrist PPG accuracy during still sleep is very close to ECG.
2. **1-min Post-Workout HR Recovery Trend (`workouts.hr_recovery_1min_trend`)**: Computes `peakHR - hrAt1MinPostExercise` from continuous HR samples immediately after an exercise session ends (with a small tolerance window, e.g. `45–75s` after session end). Surfaces strictly as a **personal cool-down trend** — no diagnostic `≤12 bpm` pass/fail label — and notes wrist-PPG motion/sweat lag ("stand still for 1 min for cleaner readings").

## Requirements

- **E12-REQ-01:** Pure Kotlin rule `recovery.nocturnal_hr_dip` computes `sleepAvgBpm`, `dayAvgBpm`, `dipBpm`, `dipPct`, `baseline30dDipPct`, and `insufficient_data` when sleep or daytime HR coverage is sparse. Displays on `SleepRecoveryCardioScreen` / `SleepDetailScreen` with `Learn more` DOI sheet.
- **E12-REQ-02:** Pure Kotlin rule `workouts.hr_recovery_1min_trend` computes `peakBpm`, `post1MinBpm`, `dropBpm`, `sampleGapSeconds`, and `insufficient_data` when no HR sample exists in the post-workout window. Displays on `WorkoutDetailScreen` as a personal trend card with explicit wrist-PPG caveat and zero diagnostic pass/fail grading.
- Verify exact publication year/URL/DOI for `cole_hrr_1999` (Cole et al., *NEJM* 1999) and any nocturnal HR-dipping citation before adding them to `InstitutionalCitationCatalog.kt`.

## Invariants & Boundaries

- Binding invariants: `INV-1`, `INV-3`, `INV-4`.
- Must not change: `:core:insights` stays pure Kotlin/JVM with zero Android/network dependencies; do not emit clinical risk labels or diagnoses.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E12-REQ-01 | Synthetic sleep (52 bpm) vs awake (65 bpm) | `dipBpm = 13`, `dipPct = 20.0%`, 30d baseline computed cleanly | JVM unit test |
| E12-REQ-01 | Missing sleep session or `<60` min awake HR | Explicit `insufficient_data`, zero exception | JVM unit test |
| E12-REQ-02 | Exercise end with HR 162 -> 134 at +60s | `dropBpm = 28`, wrist-PPG caveat attached, no pass/fail flag | JVM unit test |
| E12-REQ-02 | Missing post-workout HR sample in `[45s, 75s]` | Explicit `insufficient_data`, zero exception | JVM unit test |
| UI wiring | `SleepRecoveryCardioScreen` & `WorkoutDetailScreen` | Cards render real data/empty state + `Learn more` sheet | Robolectric/Compose or unit test + `:app:lintDebug` |

Verify: Run `:core:insights:test :app:testDebugUnitTest :app:lintDebug` and confirm both new rules produce verified citations, handle missing samples cleanly, and carry non-diagnostic copy.
