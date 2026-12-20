---
title: 'Install health ++ via Obtainium and grant Health Connect permissions'
type: feature
ticket: '1'
created: '2026-12-19'
status: built
baseline_revision: 'NO_VCS'
route: full
route_source: auto
risk: high
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context:
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
  - _bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md
  - _bmad-output/health-connect-data-catalog.md
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** E01-REQ-01, E01-REQ-02, E01-REQ-03, E01-REQ-04, E01-REQ-04b, E01-REQ-04c, E01-REQ-06, E01-REQ-06b, E01-REQ-15, E01-REQ-16, INV-1, INV-2, INV-4

**Problem:** The repository has planning documents only and no Android project, offline privacy guardrails, Health Connect permission onboarding, dual local databases, or signed Obtainium release pipeline.

**Approach:** Scaffold the greenfield 4-module `health ++` (`io.github.dasavarambharadwaj.healthplusplus`) Gradle project (`:app`, `:core:healthdata`, `:core:insights`, `:core:designsystem`), enforce offline/read-only manifest and API boundaries, initialize separate `health_cache.db` and `app_state.db` Room databases, implement rationale/grouped permission/battery-unrestricted onboarding, add JVM guardrail and post-R8 manifest checks, and publish signed APKs via GitHub Actions to GitHub Releases.

## Boundaries & Constraints

**Always:**
- `INV-1` (zero network privacy): Remove `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, and `android.hardware.wifi` via `tools:node="remove"`; zero outbound network requests or telemetry.
- `INV-2` (strict Health Connect read-only): Declare only `READ_*` Health Connect permissions in `:core:healthdata`, keep `HealthConnectClient` internal to `:core:healthdata`, and expose zero write, update, or delete Health Connect APIs.
- `INV-4` (progressive permission resilience): Probe capabilities via `getFeatureStatus()` before requesting permissions, represent denied/revoked states with typed errors (walking cause chains for `SecurityException`, no message matching), and allow app entry with partial grants.
- Use `minSdk = 28`, `compileSdk = 37`, `targetSdk = 36`, manual `AppContainer` DI, `DispatcherProvider` (zero `runBlocking` in `main`), public getters only (`AD-6`), `dependenciesInfo { includeInApk = false; includeInBundle = false }`, `allowBackup="false"`, and Room schemas committed under `schemas/` with explicit migrations (no `fallbackToDestructiveMigration`, no SQLite >3.22 syntax).
- Display name is `health ++`; `applicationId` and Kotlin namespace root are `io.github.dasavarambharadwaj.healthplusplus`.
- Try latest compatible versions first (`AGP 9.5.3` / Gradle `9.6.0` / `Kotlin 2.5.0` / `KSP 2.3.16`), falling back to OpenVitals's verified combo (`AGP 9.4.1`, `Kotlin 2.4.20`, `KSP 2.3.12`) only if plugin incompatibilities or runtime bugs occur.
- Exclude both `health_cache.db` and `app_state.db` (plus `-wal`, `-shm`, and `-journal` sidecars for each) from cloud backup and Android 12+ device-to-device transfer; keep `app_state.db` separate from `health_cache.db`.
- Build, Gradle wrapper jar generation, Room schema JSON export, unit tests, lint, R8 release builds, and post-R8 manifest verification execute in the author's Android Studio or GitHub Actions CI (no local JDK or Android SDK installed in this workspace).
- Omit health values, timestamps, names, and record IDs from logs (counts and record types only).

**Never:**
- Do not register for Android Developer Verification (Decision 2026-12-19).
- Do not add `android:largeHeap`, write queues, tombstones, restricted-API reflection shims (`AD-6`), or app-level PIN/Room encryption layers.
- Do not declare `READ_MEDICAL_DATA_*` / FHIR tables (deferred to `E09`).
- Do not implement delta sync, `Changes` cursor logic, rate-limit backoff/pacer, aggregate/HR rollups, or sync diagnostics UI (`S2` / ticket `1.2`).
- Do not implement `Today`/`Explore`/`You` feature screens (`E03`, `E07`–`E10`), Glance widgets, or Glance `ActionCallback` post-R8 checks (`E04`–`E06`).

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
| --- | --- | --- | --- | --- |
| E01-REQ-01, INV-1 | Merged release manifest guard | Release APK merged manifest after transitive dependency merge | Zero `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, or `android.hardware.wifi` entries | Fail CI manifest check |
| E01-REQ-02, INV-2 | Read-only Health Connect surface | Manifest permissions + `:core:healthdata` public API + `:app`/`:core:insights`/`:core:designsystem` sources | Only `READ_*` Health Connect permissions; zero write methods; zero `HealthConnectClient` imports outside `:core:healthdata` | Fail CI layering test |
| E01-REQ-03 | Signed release workflow | Tag push (`v*`) or `workflow_dispatch` with signing secrets vs PR CI without secrets | Release builds sign APK (`dependenciesInfo` disabled) and publish to GitHub Releases; PR builds run tests/checks without requiring signing secrets | Fail release job if signing secrets are missing on tag |
| E01-REQ-04 | Rationale & feature-probed groups | Android <=13 rationale intent, Android 14+ `VIEW_PERMISSION_USAGE` alias, device missing `FEATURE_ACTIVITY_INTENSITY` / background / history | Rationale screen opens; unavailable features are marked `UNAVAILABLE` and omitted from permission requests | Fall back cleanly if Health Connect is unavailable (`SDK_UNAVAILABLE` / update required) |
| E01-REQ-04b | Battery-unrestricted helper | User taps battery shortcut on Samsung One UI or device blocking direct intent | Launches `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` or app details/battery settings | Catch `ActivityNotFoundException`; fall back to `ACTION_APPLICATION_DETAILS_SETTINGS` |
| E01-REQ-04c, INV-4 | Partial permission denial | User denies background, history, or `ActivityIntensityRecord` grants | Onboarding records each permission state (`GRANTED`/`DENIED`/`UNAVAILABLE`) and proceeds into app shell | Typed `PermissionError` on `SecurityException`; zero crash |
| E01-REQ-06, E01-REQ-06b | Dual DBs & extraction rules | App initialization + `data_extraction_rules.xml` | Separate `health_cache.db` and `app_state.db` files initialized; `allowBackup="false"`; cloud backup blocked; both `health_cache.db` and `app_state.db` (plus `-wal`/`-shm`/`-journal`) excluded from device transfer | Schema validation fails CI if broken |
| E01-REQ-15 | Build & R8 guardrails | Production `main` sources + release APK | Layering, no-`runBlocking`, Room JVM SQLite schema tests, and post-R8 manifest verification pass | Non-zero exit blocks build |
| E01-REQ-16 | Downstream contracts | `:core:insights` JVM test task + `:core:healthdata` public interfaces | Pure Kotlin/JVM `:core:insights` builds/tests with zero Android deps; read-only repos, `PermissionState`, change-notification `Flow`, and `SyncTrigger` interfaces compile | Layering test rejects `:core:healthdata` <-> `:core:insights` coupling |

</frozen-after-approval>

## Code Map

- `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml` -- Greenfield Gradle 9.6 / AGP 9.5.3 (built-in Kotlin, no `kotlin-android` plugin) version catalog and 4-module includes (`:app`, `:core:healthdata`, `:core:insights`, `:core:designsystem`); reuse OpenVitals fallback pins only if incompatibility occurs.
- `gradle/wrapper/gradle-wrapper.properties` -- Pins Gradle `9.6.0` (or fallback); `gradlew`, `gradlew.bat`, and `gradle-wrapper.jar` are generated cleanly by Android Studio / `gradle wrapper` (never fabricated binaries).
- `.gitignore` -- Exclude build outputs, `local.properties`, keystores, and Gradle caches while keeping `schemas/` tracked.
- `core/insights/build.gradle.kts`, `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/`, `core/insights/src/test/...` -- Pure Kotlin/JVM module with placeholder contracts package (`rules`, `baselines`, `citations`) and JVM smoke test (`E01-REQ-16`).
- `core/designsystem/build.gradle.kts`, `core/designsystem/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/designsystem/` -- Material 3 tokens from `DESIGN.md` (monochrome wallpaper dynamic color scheme on Android 12+, Sage/Ocean/Terracotta/Lilac fallback seeds, Light/Dark/AMOLED `#000000`, tabular numerals typography).
- `core/healthdata/build.gradle.kts`, `core/healthdata/src/main/AndroidManifest.xml` -- Declares `<queries>` for `com.google.android.apps.healthdata` and only the 42 non-FHIR `READ_*` record permissions plus `READ_HEALTH_DATA_IN_BACKGROUND`, `READ_HEALTH_DATA_HISTORY`, `READ_EXERCISE_ROUTES` (`E01-REQ-02`).
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/` --
  - `common/`: `DispatcherProvider`, `RecordTypeCode` (permanent non-reused integer codes for 42 record types), `HealthDataError` (typed cause-chain `SecurityException` classifier).
  - `client/`: `HealthPermissionCatalog` (grouped permissions + feature flags), `HealthConnectAvailability`, `HealthPermissionGateway` (internal `HealthConnectClient` wrapper exposing read-only availability, feature probes, granted permissions, and rationale-only contract helper — zero write APIs).
  - `cache/`: `HealthCacheDatabase` (`health_cache.db`, exported schema v1: `record_entries`, `type_state`, `change_tokens`, `aggregate_buckets`, `heart_rate_minutes`) + minimal DAOs (`E01-REQ-06`).
  - `state/`: `AppStateDatabase` (`app_state.db`, exported schema v1: `user_settings`, `pinned_slots`, `routine_targets`, `insight_outputs`, `permission_snapshot`) + minimal DAOs (`E01-REQ-06b`).
  - `repository/`: Read-only `HealthCacheRepository`, `AppStateRepository`, `PermissionStateRepository`, `SyncTrigger` interface, and `SyncChangeNotifier` `Flow` contract (`E01-REQ-16`).
- `core/healthdata/schemas/` -- Room schema export directory (`1.json` for both databases generated by KSP on first Android Studio/CI build and committed; never hand-forged).
- `core/healthdata/src/test/...` -- JVM tests: Room real-SQL tests via `sqlite-bundled-jvm` + `BundledSQLiteDriver`, permission catalog/group/feature-probe tests, denial-state & `SecurityException` cause-chain tests, manifest read-only permission checks.
- `app/build.gradle.kts`, `app/proguard-rules.pro`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/data_extraction_rules.xml`, `app/src/main/res/values/strings.xml` -- `health ++` app shell, `tools:node="remove"` offline guards, `allowBackup="false"`, extraction rules, `PermissionsRationaleActivity` (Android <=13 intent filter) + `.ViewPermissionUsageActivity` `<activity-alias>` (Android 14+ with `START_VIEW_PERMISSION_USAGE`), `dependenciesInfo` disabled, R8 release minify.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/` -- `HealthPlusPlusApp`, `AppContainer` (manual DI creating both Room DBs, gateway, repositories, stub `NoOpSyncTrigger` until `S2`), `MainActivity`, `PermissionsRationaleActivity`, `onboarding/` (`OnboardingViewModel`, `OnboardingScreen`, `BatteryOptimizationHelper`).
- `app/src/test/...` -- JVM guardrail tests (layering: zero `HealthConnectClient` outside `:core:healthdata`, zero `:core:healthdata` <-> `:core:insights` dependency, zero write permissions/methods; no-`runBlocking` in `main` sources; `data_extraction_rules.xml` verification; battery intent fallback test; onboarding state transitions).
- `scripts/verify_release_manifest.sh` -- Post-R8 APK manifest verification using `apkanalyzer` / `aapt2` checking zero network/wifi/`WRITE_*` HC permissions and presence of `PermissionsRationaleActivity`, `ViewPermissionUsageActivity` alias, and `START_VIEW_PERMISSION_USAGE` (`E01-REQ-15`, high-risk extra check).
- `.github/workflows/ci-release.yml` -- Runs unit tests, lint, architecture/no-`runBlocking`/Room JVM tests, release build, post-R8 manifest verification, and (on `v*` tags / release dispatch) signs APK from secrets and publishes GitHub Release for Obtainium (`E01-REQ-03`).

## Tasks & Acceptance

**Execution:**
- [x] `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `.gitignore` -- Scaffold 4-module build with AGP 9.5.3 built-in Kotlin, Kotlin 2.5.0, KSP 2.3.16, Compose BOM `2026.12.00`, `connect-client:1.2.0-alpha06`, `room:2.8.5`, `sqlite-bundled-jvm:2.7.1`, `glance-appwidget:1.2.0`, `work-runtime-ktx:2.12.0`, `navigation-compose:2.10.2`, `kotlinx-serialization-json:1.13.0`, `kotlinx-coroutines:1.11.0` -- Locks shared build config and versions with OpenVitals fallback documented (Android Studio/CI generates wrapper jar).
- [x] `core/insights/*` -- Create pure Kotlin/JVM module with placeholder `rules/`, `baselines/`, `citations/` packages and JVM unit test -- Satisfies `E01-REQ-16` and proves zero Android deps.
- [x] `core/designsystem/*` -- Implement `DESIGN.md` monochrome Material 3 Expressive theme (dynamic wallpaper on API 31+, Sage/Ocean/Terracotta/Lilac seeds, Light/Dark/AMOLED `#000000`, `tnum` typography) -- Supports calm onboarding UI and downstream `E03`/`E04` theming.
- [x] `core/healthdata/src/main/AndroidManifest.xml` & `core/healthdata/src/main/kotlin/.../common/` & `client/` -- Declare `<queries>` and read-only `READ_*` Health Connect permissions (42 non-FHIR records + background, history, exercise routes), `DispatcherProvider`, permanent `RecordTypeCode` table, typed `HealthDataError`, `HealthPermissionCatalog`, and read-only `HealthPermissionGateway` with feature probes -- Satisfies `E01-REQ-02`, `E01-REQ-04`, `E01-REQ-04c`.
- [x] `core/healthdata/src/main/kotlin/.../cache/`, `state/`, `repository/` -- Define `HealthCacheDatabase` (`health_cache.db`) and `AppStateDatabase` (`app_state.db`) with exported Room v1 schemas (SQLite <=3.22 safe, no destructive fallback), minimal DAOs, read-only repositories, `PermissionStateRepository`, `SyncTrigger`, and `SyncChangeNotifier` -- Satisfies `E01-REQ-06`, `E01-REQ-06b`, `E01-REQ-16`.
- [x] `app/build.gradle.kts`, `app/proguard-rules.pro`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/data_extraction_rules.xml`, `app/src/main/res/values/strings.xml` -- Configure `health ++` (`io.github.dasavarambharadwaj.healthplusplus`), `tools:node="remove"` offline guards, `allowBackup="false"`, extraction rules blocking cloud backup and excluding both `health_cache.db` and `app_state.db` (plus `-wal`/`-shm`/`-journal`) from device transfer, rationale activity + Android 14+ `<activity-alias>`, R8 minify, `dependenciesInfo` disabled, and optional release signing from env vars -- Satisfies `E01-REQ-01`, `E01-REQ-03`, `E01-REQ-04`, `E01-REQ-06`.
- [x] `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/*` -- Wire `HealthPlusPlusApp`, manual `AppContainer`, `PermissionsRationaleActivity`, `BatteryOptimizationHelper`, `OnboardingViewModel`, `OnboardingScreen` (availability status, rationale link, grouped read/background/history prompts, partial-denial state display, optional battery-unrestricted button, enter-app button), and minimal post-onboarding placeholder shell -- Satisfies `E01-REQ-04`, `E01-REQ-04b`, `E01-REQ-04c`, `E01-REQ-06b`.
- [x] `core/healthdata/src/test/*` & `app/src/test/*` -- Add JVM tests covering every I/O Matrix edge case: layering/read-only API checks, no-`runBlocking` scan on `main` sources, Room real-SQL schema creation & SQLite 3.22 compliance via `sqlite-bundled-jvm`, permission catalog/feature probes/denial transitions, `SecurityException` cause-chain walking, `data_extraction_rules.xml` assertions, and battery-helper fallback -- Satisfies `E01-REQ-15` and unit-tests the matrix.
- [x] `scripts/verify_release_manifest.sh` & `.github/workflows/ci-release.yml` -- Add post-R8 manifest verification script (`apkanalyzer`/`aapt2`) and GitHub Actions CI + signed Obtainium GitHub Releases workflow -- Satisfies `E01-REQ-03`, `E01-REQ-15`.

**Acceptance Criteria:**
- E01-REQ-01: WHEN the release APK merged manifest is inspected, the system shall contain zero `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, or `android.hardware.wifi` declarations.
- E01-REQ-02: WHEN `:core:healthdata` manifest and public Kotlin API are checked, the system shall declare only `READ_*` Health Connect permissions and expose zero write APIs.
- E01-REQ-03: WHEN a release tag (`v*`) or manual release dispatch runs in GitHub Actions with signing secrets configured, the system shall build a signed `health ++` APK with `dependenciesInfo` disabled and publish it to GitHub Releases for Obtainium install.
- E01-REQ-04: WHEN onboarding launches on a device with Health Connect available, the system shall expose Android <=13 and Android 14+ rationale handlers, probe runtime features, and present grouped read, background, and history permission requests.
- E01-REQ-04b: WHEN the user invokes the battery-unrestricted helper during onboarding, the system shall open Android battery-unrestricted settings (falling back cleanly to app details settings if unsupported).
- E01-REQ-04c: IF the user denies background, history, or `ActivityIntensityRecord` permissions, THEN onboarding shall persist and display each state (`DENIED` / `UNAVAILABLE`) and allow entering the app shell without error.
- E01-REQ-06: WHEN `AndroidManifest.xml` and `data_extraction_rules.xml` are inspected, the system shall set `allowBackup="false"`, block cloud backup, and exclude both `health_cache.db` and `app_state.db` (plus `-wal`, `-shm`, and `-journal` sidecars) from Android 12+ device-to-device transfer.
- E01-REQ-06b: WHEN the app initializes, the system shall create and open `app_state.db` separately from `health_cache.db` for user settings, pinned slots, and insight outputs.
- E01-REQ-15: WHEN CI guardrail checks execute, the system shall pass JVM layering checks, no-`runBlocking` source checks, Room JVM real-SQL schema tests, `:core:insights` JVM tests, and post-R8 manifest verification.
- E01-REQ-16: WHEN downstream epics reference `:core:insights` and `:core:healthdata`, the system shall provide pure JVM test execution in `:core:insights` and compile-ready read-only repository, permission-state, change-notification, and `SyncTrigger` interfaces in `:core:healthdata`.

## Implementation Notes

- Implemented 64 greenfield files across `:app`, `:core:healthdata`, `:core:insights`, `:core:designsystem`, `gradle/`, `scripts/verify_release_manifest.sh`, and `.github/workflows/ci-release.yml`.
- Verified Android Health Connect permission sharing: 39 unique record permissions cover all 42 non-FHIR `*Record` classes (`StepsCadenceRecord` shares `READ_STEPS`, `CyclingPedalingCadenceRecord` shares `READ_EXERCISE`, `MenstruationFlowRecord` shares `READ_MENSTRUATION`), plus 3 special access permissions (`READ_HEALTH_DATA_IN_BACKGROUND`, `READ_HEALTH_DATA_HISTORY`, `READ_EXERCISE_ROUTES`) = 42 `READ_*` permissions total.
- No local JDK, Gradle, or Android SDK is installed in this workspace per approved plan; `gradle/wrapper/gradle-wrapper.jar` and Room `schemas/**/1.json` are intentionally not fabricated and will be generated by Android Studio / CI on first build.
- Pass 1 `quick` review patched 8 findings (2 high, 5 medium, 1 low): JVM-safe `BatteryOptimizationHelper.launchWithFallback` returning `Boolean`, `Mutex`-serialized `OnboardingViewModel` with authoritative `refreshed.value` and `PARTIAL` group pill label, transactional delete+insert `replaceAll` in `StateDaos.kt`, `featureAvailability[flag] != true` alignment in `HealthPermissionCatalog.kt`, temp-file + Python structured XML/`aapt2` checks in `scripts/verify_release_manifest.sh` (zero `SIGPIPE`), and upgraded `runBlocking<T>`, FQN, write-API, and string-aware `stripComments()` guardrails.
- Final local checks passed: `bash -n scripts/verify_release_manifest.sh`, `xmllint --noout` on XML manifests/rules/resources, 14 mock `verify_release_manifest.sh` cases (including >140 KB manifests), and string/comment-aware Kotlin delimiter checks. Gradle sync, compilation, Room `1.json` export, JUnit/lint, R8 build, real APK manifest verification, and Samsung One UI Obtainium HITL remain pending in Android Studio / GitHub Actions CI.

## Plan Change Log

## Review Triage Log

Pass 1 (`quick`, 2026-12-20): high=2, medium=5, low=1, false=0, maybe-false=0.

| Finding | Verdict | Route | Evidence |
| --- | --- | --- | --- |
| `BatteryOptimizationHelperTest.kt:28,48,59` & `app/build.gradle.kts:85` — JVM test instantiates stub `ActivityNotFoundException` with `isReturnDefaultValues = false` | high | patch | `app/build.gradle.kts` sets `unitTests.isReturnDefaultValues = false`; constructing `android.content.ActivityNotFoundException` throws `RuntimeException("Stub!")`, bypassing `catch (_: ActivityNotFoundException)` and failing 3 tests in `:app:testDebugUnitTest`. |
| `OnboardingViewModel.kt:83,96-143,214-233` — `refreshState()` captures `hasCompletedOnboarding` before suspending and overwrites concurrent `enterApp()`/`reopenOnboarding()` | medium | patch | `completed` is read before `checkAvailability`/`probeFeatures`/`getGrantedPermissions` and written back into `_uiState`, letting an in-flight refresh revert `hasCompletedOnboarding` to `false` after tapping Continue. |
| `OnboardingViewModel.kt:73-179` & `MainActivity.kt:45-49,100-108` — unsynchronized `onPermissionResult`/`onResume` + unioning `grantedFromLauncher` over `refreshed.value` | medium | patch | `onPermissionResult()` and `onResume()` launch concurrent unsynchronized coroutines on `dispatchers.io`, allowing stale snapshots to win; `refreshed.value + grantedFromLauncher` keeps permissions revoked between launcher completion and the refresh query marked `GRANTED`. |
| `StateDaos.kt:26-32,53-62` & `AppStateRepository.kt:118-130` — `PinnedSlotDao.replaceAll` and `PermissionSnapshotDao.replaceAll` omit deletes | medium | patch | Both use `@Insert(onConflict = REPLACE)` without deleting omitted rows inside a transaction, leaving dropped pinned slots or retired permissions in `app_state.db`. |
| `HealthPermissionCatalog.kt:144,156,165-167` — absent feature flag key treated differently by `requestablePermissionsFor` vs `resolvePermissionState` | medium | patch | Lines checking requestability require `== true` (absent = unavailable/omitted) while `resolvePermissionState` checks `== false` (absent = falls through to `DENIED`), producing contradictory states for partial feature maps. |
| `OnboardingViewModel.kt:34-41` & `OnboardingScreen.kt:221` — `PermissionGroupUiState.summaryState` displays `DENIED` pill for partial grants | low | patch | Multi-permission groups with e.g. `1 granted · 10 denied · 1 unavailable` display `DENIED` in `StatusPill`; common user state with a trivial display-label fix (`PARTIAL`) and zero API break. |
| `scripts/verify_release_manifest.sh:2,76,102-112,118-128` — `printf \| grep -q` SIGPIPE under `set -euo pipefail` and bare substring component checks | high | patch | On merged manifests >64 KB, early `grep -q` exit triggers `printf` SIGPIPE (141) under `pipefail`, making positive forbidden-permission checks silently miss matches and negated checks falsely fail; rationale checks also skip `exported`, `targetActivity`, `permission`, and `<intent-filter>` parent scoping. |
| `ArchitectureGuardrailsTest.kt:28-31,45,54,67-89` & `RoomSchemaSqliteTest.kt:215-218` — guardrail regex/token gaps and non-string-aware `stripComments()` | medium | patch | `runBlockingPattern` misses `runBlocking<Unit> {`, `healthConnectClientStaysInternalToCoreHealthData` checks `import androidx.health.connect` (misses FQN), write-API check omits `PERMISSION_WRITE_`/FHIR write calls, and `stripComments` truncates `"https://"`/`"/*"` inside strings. |

## Design Notes

- **AGP 9 built-in Kotlin:** Do not apply `org.jetbrains.kotlin.android` in Android modules; apply `org.jetbrains.kotlin.plugin.compose` and `com.google.devtools.ksp` directly. Pure JVM `:core:insights` applies `org.jetbrains.kotlin.jvm`.
- **Room 2.8.5 over Room 3.0.3:** Arch-spine names `androidx.room:room-runtime` / `room-ktx` `2.8.5` (compatible with `sqlite-bundled-jvm:2.7.1`); avoiding `room3` keeps the package namespace aligned with OpenVitals fallback and downstream specs.
- **No `fallbackToDestructiveMigration` & SQLite <=3.22:** Both `HealthCacheDatabase` and `AppStateDatabase` run at `version = 1` with `exportSchema = true` and `BundledSQLiteDriver` JVM schema tests; no synthetic `v2` migration is invented in S1. Real `1.json` schemas are emitted by KSP during the first Android Studio/CI build and committed afterward.
- **CI wrapper fallback:** `.github/workflows/ci-release.yml` uses `gradle/actions/setup-gradle` and invokes `./gradlew` when `gradle/wrapper/gradle-wrapper.jar` is present, or `gradle` `9.6.0` until the wrapper is generated and committed from Android Studio.
- **Single-source manifest permission audit:** `verify_release_manifest.sh` parses `apkanalyzer manifest print <apk>` (falling back to `aapt2 dump xmltree`/`permissions`), asserting forbidden permissions are absent, all `android.permission.health.*` entries start with `READ_`, and required rationale components + `START_VIEW_PERMISSION_USAGE` survived R8.
- **Health Connect read-only contract:**
  ```kotlin
  interface SyncTrigger {
      suspend fun requestSync(reason: SyncReason)
  }
  interface SyncChangeNotifier {
      val changes: Flow<SyncChangeEvent>
  }
  ```
  `AppContainer` wires a no-op `SyncTrigger` in S1 so `S2` swaps in the `WorkManager` delta sync engine without changing `:app` boundaries.

## Verification

**Commands:**
- `./gradlew :core:insights:test :core:healthdata:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug` -- expected: all JVM tests (layering, no-`runBlocking`, Room SQLite, `:core:insights`, onboarding/extraction XML) and lint pass.
- `./gradlew :app:assembleRelease` -- expected: R8-minified release APK builds cleanly (unsigned when signing env vars absent, signed when provided).
- `./scripts/verify_release_manifest.sh app/build/outputs/apk/release/app-release.apk` (or `app-release-unsigned.apk`) -- expected: exit 0; zero network/wifi/`WRITE_*` HC permissions; rationale activity & `ViewPermissionUsageActivity` alias present.

**Manual checks (Android Studio & HITL on Samsung One UI):**
- Open the project in Android Studio, let Gradle sync/generate `gradlew` + `gradle-wrapper.jar`, run the commands above, and commit the generated Room `schemas/**/1.json` files (falling back to OpenVitals `AGP 9.4.1` / `Kotlin 2.4.20` / `KSP 2.3.12` pins if any plugin incompatibility surfaces).
- Configure GitHub Actions secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) and push a `v0.1.0` tag to publish the signed APK.
- Install the signed `health ++` APK via Obtainium on the latest Android Samsung One UI phone.
- Open the rationale screen, complete grouped, background, history, and Samsung battery-unrestricted prompts with at least one grant denied, confirm app entry succeeds, and record whether Enhanced Confirmation Mode gates `READ_HEALTH_DATA_IN_BACKGROUND` or `READ_HEALTH_DATA_HISTORY`.
