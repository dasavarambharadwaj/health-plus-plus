# Dimension 1: Landscape & SDK Maturity (Android Health Connect & Jetpack Glance)

## 1. Concise Findings

### Q1: Latest Stable & Pre-release Versions (`connect-client` & `glance-*`)
* **`androidx.health.connect:connect-client`**
  * **Latest Stable:** `1.1.0` (supports 50+ data types, background reads, >30-day historical reads, Exercise Routes, Training Plans, Skin Temperature, and experimental Personal Health Records / FHIR). Requires `compileSdk = 36` and Android Gradle Plugin (AGP) `8.9.1+`.
  * **Latest Alpha / Pre-release:** `1.2.0-alpha06` (adds expanded source device metadata types and matchmaking APIs such as `checkIfMatchmakingIsPossible`; newer `1.2.0-alpha` builds target `compileSdk 37`). No `1.1.x` patch or `1.2.0-beta` release was surfaced.
  * **Testing artifact:** `androidx.health.connect:connect-testing:1.0.0-alpha04` (adds `FakePermissionControllerOverrides` and thread-safe in-memory storage).
* **`androidx.glance:glance-appwidget` & `androidx.glance:glance-material3`**
  * **Latest Stable:** `1.2.0` (released `2026-08-26`).
  * **Latest Alpha / Pre-release:** `1.3.0-alpha02`.
  * **Sibling Glance modules:** `androidx.glance.adaptive` (`1.0.0-alpha02` / `1.0.0-alpha06` in previews for template-first RemoteCompose widgets) and `androidx.glance.wear` (`1.0.0-alpha24` / `alpha25`).
  * **Widget architectural constraints:** Glance compiles a Compose-like DSL into `RemoteViews`, not native Compose UI (no inline mixing with Activity/Fragment Compose UI, no arbitrary custom `Canvas` or standard Compose animations). Android 17 (API 37) enforces a hard `IllegalArgumentException` if a widget update exceeds the system's `RemoteViews` bitmap memory cap (older APIs only logged a warning).

### Q2: Android OS Compatibility Matrix, SDK Requirements & Sideloading
* **OS Compatibility Matrix (Health Connect Provider):**
  * **Android 14 (API 34)+:** Built directly into the Android OS as a framework/system module (no separate app install required).
  * **Android 9 (API 28) – Android 13 (API 33):** Runs as a standalone APK distributed and updated via the Google Play Store (requires Google Play Services).
  * **Client App `minSdk`:** `connect-client` supports apps down to **Android 8.0 (API 26)**, though the standalone Health Connect provider itself requires **Android 9 (API 28)+** (or Android 14+ built-in). Apps must check availability at runtime via `HealthConnectClient.getSdkStatus(context, providerPackageName)`.
  * **Glance `minSdk`:** General AndroidX baseline moved to API 23, while official Glance widget state/memory-management guidance targets `minSdk >= 26` (using `WindowManager.currentWindowMetrics` on API 30+ with `DisplayMetrics` fallback on API 26–29).
* **`compileSdk` / `targetSdk`:**
  * `connect-client` `1.1.0+` requires `compileSdk = 36` and AGP `8.9.1+` (`1.2.0-alpha06` references `compileSdk 37`).
* **Sideloading & Local-Only Constraints:**
  * Sideloaded APKs can declare `android.permission.health.*` permissions in `AndroidManifest.xml` (plus `androidx.health.ACTION_SHOW_PERMISSION_RATIONALE` intent filters) and do not undergo Google Play Console's Health Connect restricted-API declaration form unless distributed via Google Play.
  * **Practical friction:** On sideloaded builds, custom ROMs (e.g., GrapheneOS), or secondary user profiles, `createRequestPermissionResultContract()` can fail silently if Health Connect isn't active in that profile or due to signature/controller quirks; a fallback deep-link to system Health Connect settings (`Settings > Security & privacy > Privacy controls > Health Connect`) allows manual permission toggling.

### Q3: Newer Health Connect Data Types & Platform Capabilities
* **Feature Availability API (`HealthConnectFeatures.getFeatureStatus()`):** Because capabilities depend on OS/APK updates and device support, apps should query `healthConnectClient.features.getFeatureStatus(...)` against `FEATURE_STATUS_AVAILABLE` / `FEATURE_STATUS_UNAVAILABLE` for:
  * `FEATURE_READ_HEALTH_DATA_IN_BACKGROUND` — Background reads require declaring and obtaining `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` (otherwise reads are restricted to foreground execution).
  * `>30-Day History Read` — Accessing records older than 30 days requires `android.permission.health.READ_HEALTH_DATA_HISTORY` (otherwise `readRecords`/`aggregate` queries spanning >30 days fail with a restricted data error).
  * `FEATURE_SKIN_TEMPERATURE` (`SkinTemperatureRecord`) — Peripheral skin temperature measurements (wrist/finger/toe) with baseline deltas and `TEMPERATURE_DELTA_AVG/MAX/MIN` aggregations.
  * `FEATURE_PLANNED_EXERCISE` (`PlannedExerciseSessionRecord`) — Structured training plans composed of `PlannedExerciseBlock` and `PlannedExerciseStep` objects (reps, durations, distances, heart rate zones), linkable from completed `ExerciseSessionRecord`s via `getPlannedExerciseSessionId()`.
  * `FEATURE_MINDFULNESS_SESSION` (`MindfulnessSessionRecord`) — Meditation, breathing, music, movement, unguided sessions with `MINDFULNESS_DURATION_TOTAL` aggregation.
  * `FEATURE_ACTIVITY_INTENSITY` — Activity intensity tracking flag exposed in `HealthConnectFeatures`.
  * `FEATURE_PERSONAL_HEALTH_RECORD` (Medical Records / PHR) — Experimental (`@ExperimentalPersonalHealthRecordApi`), supporting **FHIR R4 (v4.0.1)** and **R4B (v4.3.0)** resources (`AllergyIntolerance`, `Condition`, `Observation` labs, `Medication*`, `Patient`) with granular per-type permissions and a built-in Health Connect browsing UI.

---

## 2. Claims

| claim | source | publisher | pub_date | accessed | confidence | class |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `androidx.health.connect:connect-client` has reached stable version `1.1.0` and has `1.2.0-alpha06` in active alpha alongside `connect-testing:1.0.0-alpha04`. | https://developer.android.com/jetpack/androidx/releases/health-connect | Android Developers | unknown | 2026-12-19 | high | versions/compatibility |
| `androidx.glance:glance-appwidget` and `glance-material3` reached stable `1.2.0` on August 26, 2026, with `1.3.0-alpha02` in pre-release. | https://developer.android.com/jetpack/androidx/releases/glance | Android Developers | 2026-08-26 | 2026-12-19 | high | versions/compatibility |
| Health Connect is integrated as a framework module on Android 14 (API 34)+ and runs as a Google Play Store APK on Android 9 (API 28) through Android 13 (API 33). | https://developer.android.com/health-and-fitness/guides/health-connect/get-started | Android Developers | unknown | 2026-12-19 | high | versions/compatibility |
| The `connect-client` SDK supports client apps down to Android 8.0 (API 26) and requires checking provider availability via `HealthConnectClient.getSdkStatus()`. | https://developer.android.com/health-and-fitness/guides/health-connect/get-started | Android Developers | unknown | 2026-12-19 | high | versions/compatibility |
| `connect-client` `1.1.0` and later require `compileSdk = 36` and Android Gradle Plugin (AGP) `8.9.1` or higher. | https://developer.android.com/health-and-fitness/guides/health-connect/get-started | Android Developers | unknown | 2026-12-19 | high | versions/compatibility |
| Reading health data while an app is in the background requires `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND`, and reading data older than 30 days requires `android.permission.health.READ_HEALTH_DATA_HISTORY`. | https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQH1Svu78mKHePiXlet8NZRz5WS6R7S6uFJE-X9RJ_kZk2nF8YVFD7NM74kfpcHoAh7GJlS2gcO7sG7umoDMckIk-CBZwhXdxli6kdSp2IwCLxqpP5egz53vMkSdhgOV3g7gg7CiGoF6ZRH4F_98e-KVKRRYDdZNU1gt_oSMmwD9cg== | Android Developers | unknown | 2026-12-19 | high | capabilities |
| `HealthConnectFeatures.getFeatureStatus()` checks runtime support for `FEATURE_READ_HEALTH_DATA_IN_BACKGROUND`, `FEATURE_PERSONAL_HEALTH_RECORD`, `FEATURE_SKIN_TEMPERATURE`, `FEATURE_ACTIVITY_INTENSITY`, `FEATURE_PLANNED_EXERCISE`, and `FEATURE_MINDFULNESS_SESSION`. | https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGdJAH5h0ipOYyREkgMRQuZBLg_tKYEqzZtMtc43HVCSjKKqxdqyF8hVgKvg5u5aSAUL_XKcpFn7FUrEXNLhil4vJA0-ZYT3yYehqTlOvlA8l6xlaG-G287H2oRcqsRPl_f_rzQC66_l2lgBqXUtFO9_j9U6ZWNF521OZFNA8D558ujO2H0uA_XE-ja | Android Developers | unknown | 2026-12-19 | high | capabilities |
| Health Connect Medical Records (PHR) uses FHIR R4 (v4.0.1) and R4B (v4.3.0) for Allergies, Conditions, Laboratory Results, Medications, and Patient records. | https://developer.android.com/health-and-fitness/guides/medical-records/data-format | Android Developers | unknown | 2026-12-19 | high | capabilities |
| Jetpack Glance AppWidget memory and state-management guidelines target `minSdk >= 26` with `WindowManager.currentWindowMetrics` on API 30+ and `DisplayMetrics` fallback on API 26–29. | https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQHvgDozMvo46xMvzMmlO5CampxrcT7puCN-IQD4tHdXpqKlrU2z0lzZhuk0is4TKPpBSB35Szl4BIPrOfpkCbU9QlZ52C9FRiEzG2MQfgiOB88k38nyMdf510U3QunpqhuhBfQXH40eh25GneZnMH567oAEo2W34ihiGJjfTGuEYhZi_pKEZ6lKlC7UdZUjCcKujQ== | Android Developers | unknown | 2026-12-19 | high | versions/compatibility |
| Sideloaded apps must declare `android.permission.health.*` permissions in `AndroidManifest.xml`, and `createRequestPermissionResultContract()` can fail silently in custom/sandboxed or secondary-profile environments if Health Connect is inactive or signature/controller state mismatches. | https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFtWb9ZFpSAhWU9KjY7LcrgGi0oOnSNSQyfhbQTgnEBWVBvwLXU1sQFek8_TKs6YEkLaXeheW9rbAmn6Z8unUgDH97bpeil9zQqi1iMWRcrZO3DuqUkR9QV8xqnAXA9iQ-We_t9MNPU_Nt3OOoh1ffB0KZSdmVkIdnCVH8uL6L2IsJFtGFypJNC0LdtKOChJnlUqFm-iw== | GrapheneOS Discussion Forum | unknown | 2026-12-19 | medium | ecosystem |

---

## 3. Leads Worth Chasing
* **`glance-adaptive` vs `glance-appwidget` version discrepancy & RemoteCompose:** Search results showed `androidx.glance.adaptive` at both `1.0.0-alpha02` (dated `2026-09-09` in release notes) and `1.0.0-alpha06` (in another snippet). Worth verifying whether `RemoteCompose` / `glance-adaptive` is relevant for future-proofing widgets or still too early for production use.
* **Android 17 (API 37) `RemoteViews` bitmap exception & `compileSdk 37`:** `connect-client:1.2.0-alpha06` already references `compileSdk 37`, and Android 17 turns widget bitmap memory overflows into hard `IllegalArgumentException` crashes. Widget chart/bitmap rendering should enforce strict downsampling and size caps.
* **Sideloading + Android 9–13 devices without Google Play Services:** Because the standalone Health Connect APK on Android 9–13 is distributed via the Google Play Store and requires Play Services, a 100% local app on de-Googled Android 9–13 devices cannot rely on Health Connect unless upgraded to Android 14+.
* **PHR `@ExperimentalPersonalHealthRecordApi` stability:** Medical Records APIs are still marked experimental in `connect-client:1.1.0` and require checking `FEATURE_PERSONAL_HEALTH_RECORD` at runtime.

---

## 4. Searched But Not Found
* **Official Google/Android Developers policy doc specifically confirming sideloaded APK behavior:** Searches for Health Connect sideloading surfaced community/GrapheneOS troubleshooting threads and Google Play's restricted-API declaration requirement, rather than an explicit primary `developer.android.com` statement covering non-Play-Store personal sideloading guarantees.
* **Exact `targetSdk` mandate specific to Health Connect:** Confirmed `compileSdk = 36` (for `1.1.0+`) and `compileSdk 37` (for `1.2.0-alpha06`), but did not find a Health-Connect-specific `targetSdk` floor separate from Google Play's general target API level policy.
* **Exact POM `minSdk` of `androidx.glance:glance-appwidget:1.2.0`:** Found AndroidX's general API 23 baseline and Glance widget documentation targeting `minSdk >= 26`, but could not verify the exact manifest/POM `minSdkVersion` integer of `glance-appwidget:1.2.0`.
* **Exact `YYYY-MM-DD` release dates for `connect-client:1.1.0` and `1.2.0-alpha06`:** Snippets referenced "late 2025" and "later half of 2026" without exact calendar dates.
