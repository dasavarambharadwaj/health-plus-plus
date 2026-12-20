---
id: 1
type: story
title: "Install health ++ via Obtainium and grant Health Connect permissions"
parent: epic-health-connect-sync-and-obtainium
covers: [E01-REQ-01, E01-REQ-02, E01-REQ-03, E01-REQ-04, E01-REQ-06, E01-REQ-15, E01-REQ-16]
okrs: []
invariants: [INV-1, INV-2, INV-4]
context:
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
  - _bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md
  - _bmad-output/health-connect-data-catalog.md
after: []
refined: true
hitl: true
risk: high
---

# Install health ++ via Obtainium and grant Health Connect permissions

## Description

Scaffold the offline `health ++` (`io.github.dasavarambharadwaj.healthplusplus`) 4-module project, ship a signed GitHub Release APK, and deliver Health Connect rationale, permission, and Samsung battery onboarding with separate `health_cache.db` and `app_state.db` databases. The author installs the APK via Obtainium on their latest Android Samsung One UI phone and records Enhanced Confirmation Mode behavior.

## Requirements

- **E01-REQ-01 — Offline-only manifest guard:** The `health ++` manifest shall remove `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, and `android.hardware.wifi` via manifest merge rules.
- **E01-REQ-02 — Read-only Health Connect client:** The `:core:healthdata` module shall declare only `READ_*` Health Connect permissions and expose zero write APIs.
- **E01-REQ-03 — Obtainium signed release:** The GitHub Actions workflow shall build a signed `health ++` APK and publish it to GitHub Releases.
- **E01-REQ-04 — Rationale and permission onboarding:** The app shall declare Health Connect rationale intent handlers and request grouped read, background, and history permissions after feature probes.
- **E01-REQ-04b — Battery-unrestricted helper:** The onboarding flow shall offer an optional shortcut opening Android unrestricted battery settings for Samsung One UI background reliability.
- **E01-REQ-06 — Separate local databases:** The app shall disable cloud backup and keep `health_cache.db` (plus `-wal`, `-shm`, `-journal`) excluded from Android 12+ device transfer.
- **E01-REQ-06b — App-state separation:** The app shall initialize `app_state.db` separately from `health_cache.db` for user settings, pinned slots, and insight outputs.
- **E01-REQ-15 — Minimal build guardrails:** The build shall execute JVM layering tests, no-`runBlocking` checks, real-SQL Room migration tests, and post-R8 manifest verification.
- **E01-REQ-16 — Downstream module contract:** The scaffold shall pre-configure `:core:insights` JVM test setup and expose read-only repository and sync-trigger interfaces for `S2`, `E03`, and `E02`.
- **E01-REQ-04c — Permission denial handling:** IF the user denies background, history, or `ActivityIntensityRecord` grants, THEN onboarding shall record each state without blocking app entry.

## Invariants & Boundaries

- Binding invariants: `INV-1` (zero network privacy), `INV-2` (strict Health Connect read-only), `INV-4` (progressive permission resilience).
- Must not change: Leave Android Developer Verification unregistered (Decision 2026-12-19); omit `android:largeHeap`, write queues, and restricted-API reflection shims (`AD-6`).
- Scope handoff: `S2` implements delta sync and diagnostics; `E04` extends post-R8 checks to Glance `ActionCallback` constructors.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E01-REQ-01 | Merged release manifest | Zero `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, or `wifi` hardware entries | Automated manifest check in CI |
| E01-REQ-02 | Declared permissions and `:core:healthdata` API | Only `READ_*` Health Connect permissions; zero write methods exposed | Automated manifest and layering test |
| E01-REQ-03 | Release workflow run | Signed `health ++` APK installs cleanly from GitHub Releases via Obtainium | CI artifact + physical-phone install (`hitl`) |
| E01-REQ-04 / 04b / 04c | Onboarding on Samsung One UI with one grant denied | Rationale screen opens; grouped, background, history, and battery prompts run; app enters with partial grants | Physical-phone smoke test (`hitl`) |
| E01-REQ-06 / 06b | App manifest and `data_extraction_rules.xml` | `allowBackup="false"`; cloud backup blocked; `health_cache.db` files excluded from device transfer; two DB files created | Unit test + XML verification |
| E01-REQ-15 / 16 | CI build and test run | Layering, no-`runBlocking`, Room JVM SQL, `:core:insights` JVM test, and post-R8 manifest keep checks pass | CI test command |

Verify: On the author's latest Android Samsung One UI phone, Obtainium installs the signed `health ++` APK, rationale and grouped Health Connect prompts open, and the author notes whether background or history access requires allowing restricted settings.

## References

- parent — `_bmad-output/initiative-local-health-connect/tickets/epic-health-connect-sync-and-obtainium/epic-health-connect-sync-and-obtainium.md`, section Requirements
- architecture — `_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md`, `AD-1`–`AD-4`, `AD-6`, Stack, Structural seed
- research — `_bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md`, section 2–3
- companion — `_bmad-output/health-connect-data-catalog.md`, section 10

## Notes

- Decision (2026-12-19): App display name is `health ++`; `applicationId` and Kotlin namespace are `io.github.dasavarambharadwaj.healthplusplus`.
- Decision (2026-12-19): Try latest compatible Kotlin/AGP/KSP/AndroidX versions first, falling back to OpenVitals's verified versions (`Kotlin 2.4.20`, `AGP 9.4.1`, `KSP 2.3.12`) only if plugin incompatibilities or runtime bugs occur.
- High-risk extra check: Inspect the built release APK's merged manifest with `apkanalyzer` or `aapt2` before sharing the GitHub Release to confirm zero network permissions and zero `WRITE_*` Health Connect permissions survived dependency merging.
- Open question: Author records during Obtainium install whether Enhanced Confirmation Mode gates `READ_HEALTH_DATA_IN_BACKGROUND` or `READ_HEALTH_DATA_HISTORY` on latest Android Samsung One UI.
- HITL steps: (1) Configure GitHub Actions signing secrets; (2) install APK via Obtainium; (3) complete rationale, background/history, and Samsung battery prompts; (4) report ECM behavior.
