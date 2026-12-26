---
title: 'You Hub — Sources, Profile, Routines, Themes & Local Export (E10)'
type: feature
epic: epic-you-hub-sources-routines-export
created: '2026-12-26'
status: built
baseline_revision: 'f61d7535ccad3091a7f61e83e3604c314ee8751f'
---

## Intent

Replace `YouPlaceholderScreen` with the locked interactive **`V2` My Device & Data Dashboard** (`YouScreen` + `YouViewModel`): zero-network shield, live 2-up rings (`Permissions X/42` + `E02 Rules X/33`), live theme swatches (`Sage`, `Ocean`, `Terracotta`, `Lilac`) + `Dynamic` / `AMOLED #000000` / `Light` toggles, optional on-device profile (`age`, `sex`, `diabetesContext`), local routine target steppers (`Steps`, `Bedtime`) wired to `Today's Track`, connected source chips, and offline Storage Access Framework JSON/CSV export (`INV-1`). Preserves Diagnostics, Onboarding, and Rationale entry points.

## Code Map

- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/you/YouViewModel.kt`
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/you/YouScreen.kt`
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/navigation/HealthNavHost.kt`

## Verification

- Verified `2026-12-26`: `:app:testDebugUnitTest` (67/67, including `TodayShellComposeTest` scrolling to `you_reopen_onboarding`, `you_open_rationale`, `you_open_diagnostics`), `:app:lintDebug`, `:app:assembleRelease` (R8), and `verify_release_manifest.sh` (`PASS`) succeeded. Pending: dedicated unit/Compose tests for `YouViewModel`/`YouScreen`, on-device SAF JSON/CSV export verification, and optional removal of unused `YouPlaceholderScreen.kt`.
