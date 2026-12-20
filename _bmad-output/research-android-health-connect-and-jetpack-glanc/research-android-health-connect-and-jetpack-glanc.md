---
title: 'Technical research: Android Health Connect and Jetpack Glance'
type: 'technical'
topic: 'Android Health Connect and Jetpack Glance'
decision: 'Verify Health Connect API, permission, sideloading, and Jetpack Glance widget constraints before UX design (Sally) and Architecture (Winston) for a 100% local Android app.'
source: 'native-run'
status: complete
preset: 'standard'
validation: 'normal'
verified: 6
unverified: 7
created: '2026-12-19'
updated: '2026-12-19'
---

# Technical research: Android Health Connect and Jetpack Glance

**Decision this research serves:** Verify Health Connect API, permission, sideloading, and Jetpack Glance widget constraints before UX design (Sally) and Architecture (Winston) for a 100% local Android app.

## 1. Executive Summary

**Verdict: Proceed with a 100% local native Kotlin Android app (`Jetpack Compose` + `Jetpack Glance` + `Room` + `WorkManager`), distributed via GitHub Releases + Obtainium—with three mandatory design guardrails.**

1. **The Health Connect local stack is mature and server-free:** `androidx.health.connect:connect-client` (`1.1.0` stable, `1.2.0-alpha06` in alpha) supports 50+ data types, background reads (`READ_HEALTH_DATA_IN_BACKGROUND`), >30-day history (`READ_HEALTH_DATA_HISTORY`), and incremental sync via the `Changes` API [1][2][8][9][11]. On Android 14+, Health Connect ships directly inside the OS (`minSdk 26` for the client SDK), and no official Google policy doc was found restricting non-Play local sideloaded builds at the API level [2].
2. **Sideloading via Obtainium has a major 2026–2027 platform catch:** Google's **Android Developer Verification** program (pilot enforcement started September 30, 2026; global rollout in 2027+) blocks unverified non-Play APKs by default unless you register your package name and signing key (standard $25 fee, or a free Limited Distribution tier for ~20–50 devices) or users complete Developer Options + a 24-hour "Advanced Flow" delay [17][18]. Additionally, omitting required rationale manifest intent filters silently breaks Health Connect permission prompts [15].
3. **Widgets must be snapshot-driven and bitmap-lean:** `androidx.glance:glance-appwidget` (`1.2.0` stable) compiles to `RemoteViews` with a ~45-second `SessionWorker` active window, no Compose `Canvas` or animations, and hard `IllegalArgumentException` bitmap memory limits on modern Android [6][20][25]. Use **one-shot Room snapshot reads** inside `provideGlance()`, **`WorkManager`** (15-min floor) calling `.updateAll()`, `SizeMode.Responsive`, and **Vico `v3.4.0` (`compose-glance`)** for static chart bitmaps alongside custom `android.graphics.Canvas` bitmaps for rings/gauges [20][21][24][28].

**Biggest caveat:** Android 15/16 Enhanced Confirmation Mode (Restricted Settings) gates sensitive system privileges for sideloaded APKs (though direct ECM gating of Health Connect permissions was not confirmed in retrieved sources) [16], while OEM battery killers (Samsung, Xiaomi, OnePlus, Huawei) frequently terminate `WorkManager` jobs and freeze widgets unless exempted [29]. Also verify the exact latest patch versions of `connect-client` and `glance` in Maven before project initialization, as the last confirmed release dates in retrieved notes were August 26, 2026 [1][6].

---

## 2. Dimension 1: Landscape & SDK Maturity

### SDK Versions & Compatibility
* **Health Connect SDK (`androidx.health.connect:connect-client`):** Latest confirmed stable is **`1.1.0`** (released October 8, 2025), with **`1.2.0-alpha06`** released August 26, 2026 and `connect-testing:1.0.0-alpha04` available for unit/integration testing [1][3]. Using `1.1.0+` requires `compileSdk = 36` and Android Gradle Plugin (AGP) `8.9.1+` [2].
* **Jetpack Glance (`androidx.glance:glance-appwidget` & `glance-material3`):** Latest confirmed stable is **`1.2.0`** (released August 26, 2026), with `1.3.0-alpha02` (July 1, 2026) in alpha [6][7].
* **Android OS Support Matrix:** On **Android 14 (API 34)+**, Health Connect is built into the OS as a framework module [2]. On **Android 9 (API 28) – Android 13 (API 33)**, Health Connect is a standalone Play Store APK requiring Google Play Services [2]. While `connect-client` declares `minSdk 26` [2], practical Glance widget memory APIs target `minSdk >= 26` and targeting Android 14+ gives the smoothest zero-setup experience.

### Newer Health Connect Capabilities
Apps must probe device/OS capability at runtime via `healthConnectClient.features.getFeatureStatus(...)` (`FEATURE_STATUS_AVAILABLE`) [4]. Notable capabilities include [4][5]:
* `FEATURE_READ_HEALTH_DATA_IN_BACKGROUND` (background `WorkManager` sync) [4][8]
* `FEATURE_READ_HEALTH_DATA_HISTORY` (>30-day historical queries) [10]
* `FEATURE_SKIN_TEMPERATURE` (`SkinTemperatureRecord` baseline deltas) [4]
* `FEATURE_PLANNED_EXERCISE` (`PlannedExerciseSessionRecord` training plans) [4]
* `FEATURE_MINDFULNESS_SESSION` (`MindfulnessSessionRecord`) & `FEATURE_ACTIVITY_INTENSITY` [4]
* `FEATURE_PERSONAL_HEALTH_RECORD` (`@ExperimentalPersonalHealthRecordApi` for FHIR R4/R4B allergies, conditions, labs, medications) [4][5]

---

## 3. Dimension 2: Permissions, Limits & Sideloading Reality

### Background & Historical Permissions
* **Background reads (`READ_HEALTH_DATA_IN_BACKGROUND`):** Must be declared in `AndroidManifest.xml`, checked via `getFeatureStatus()`, and granted by the user; otherwise Health Connect blocks reads while the app is not in the foreground (`unverified` beyond primary docs) [8].
* **>30-Day History (`READ_HEALTH_DATA_HISTORY`):** Without this permission, Health Connect blocks reading records older than 30 days prior to when read permissions were first granted [9]. Uninstalling the app revokes permissions and resets that 30-day baseline on reinstall [9]. Users can also toggle past access manually in **Health Connect > App permissions > [App] > Additional access > Access past data** [10].

### `Changes` Token & Rate Limits
* **30-Day `Changes` Token Expiry:** Unused `Changes` tokens expire after **30 days**, returning `changesTokenExpired`; the app must fall back to a time-range `readRecords()` sync from the last locally stored timestamp and acquire a fresh token [11].
* **Pagination & Privacy-Scoped Deletions:** `getChanges(token)` paginates via `hasMore` and `nextChangesToken` (`1.2.0-alpha06` adds soft `pageSize`) [12]. `DeletionChange` returns **only `recordId`** without the record type—so your local Room database must index stored Health Connect IDs to delete locally [23].
* **Rate Limits & Quotas:** Health Connect enforces periodic (sliding window) and daily caps plus bulk and single-record byte limits, with **significantly stricter quotas in the background** than in the foreground (`unverified` exact numbers—Google does not publish static thresholds) [13].

### Sideloading (Obtainium / GitHub Releases) & Required Manifest
* **API Access & Strict Manifest Rules:** Open-source apps distributed outside Google Play (e.g., F-Droid/Obtainium) can interface with local Health Connect APIs, and no official Google doc was found prohibiting personal sideloading (`unverified` end-to-end on stock Pixel Obtainium builds). However, every Health Connect app **must** declare `<queries>` for `com.google.android.apps.healthdata`, an exported `ACTION_SHOW_PERMISSIONS_RATIONALE` activity (Android ≤13), and an exported `VIEW_PERMISSION_USAGE` + `HEALTH_PERMISSIONS` `<activity-alias>` guarded by `START_VIEW_PERMISSION_USAGE` (Android 14+); omitting these silently breaks permission prompts [15].
* **Android 15+ Enhanced Confirmation Mode (ECM) & Profile/OS Quirks:** ECM restricts sensitive system privileges (e.g., Accessibility, Notification Listener, `REQUEST_INSTALL_PACKAGES`) for sideloaded APKs outside factory-allowlisted installers, requiring **Settings > Apps > [App] > ⋮ > Allow restricted settings** [16]. Retrieved sources did not confirm whether ECM directly gates `android.permission.health.*`, though custom ROMs/multi-user profiles can fail permission dialogs silently if Health Connect isn't active in that profile [14], and on Android ≤13 installing Health Connect *after* the target app can cause stale registration until force-stopped or restarted [19].
* **Android Developer Verification (2026–2027):** Regional enforcement began **September 30, 2026** (Brazil, Indonesia, Singapore, Thailand) with global rollout in **2027+** [17]. Non-Play apps distributed via GitHub/Obtainium must register their package name and signing key ($25 developer registration or free **Limited Distribution** tier for ~20–50 devices) [17], or users must unlock sideloading via Developer Options + a **24-hour cooling-off "Advanced Flow"** (ADB installs remain unaffected) [18].

---

## 4. Dimension 3: Local Sync & Jetpack Glance Widget Architecture

### Jetpack Glance Real-World Constraints
* **`RemoteViews` Boundary & Memory Caps:** Glance (`1.2.0` stable) compiles into `RemoteViews` rather than Compose UI—meaning no continuous animations, no custom `.ttf`/`.otf` fonts in `TextStyle`, and no Compose `Canvas` [6][20]. Modern Android throws `IllegalArgumentException` if serialized `RemoteViews` bitmaps exceed memory limits, so custom rings/charts must be rendered off-screen into downsampled bitmaps (e.g., `RGB_565` when opaque) **outside** `provideContent` [20].
* **Update Cadence & `ActionCallback`:** `android:updatePeriodMillis` has a 30-minute OS floor; set it to `0` and use **`WorkManager`** (15-minute minimum periodic interval) calling `GlanceAppWidget.updateAll()` [21]. `ActionCallback` taps run through a `BroadcastReceiver` (~10s ANR limit), so `onAction()` must enqueue `WorkManager` rather than querying Health Connect inline [22].
* **Sizing (`SizeMode`):** Prefer **`SizeMode.Responsive`** with discrete `DpSize` buckets over `SizeMode.Exact` to avoid intermediate-size recomposition thrash while resizing (`medium` confidence) [20].
* **`SessionWorker` Lifecycle & Room Integration:** `provideGlance()` runs inside `SessionWorker` (10-minute pre-content data load limit, **~45-second** active session window after `provideContent` — `medium` confidence, `unverified`) [25]. Do **not** continuously collect a Room `Flow` inside `provideContent`; instead, run one-shot suspending Room queries in `provideGlance()`, render `provideContent`, and call `.update()` / `.updateAll()` whenever Room sync writes new data [24]. Use `GlanceTheme` for automatic Material You dynamic colors on Android 12+ [21].
* **Generated Previews (Android 15+):** Implement `GlanceAppWidget.providePreview()` + `GlanceAppWidgetManager.setWidgetPreviews()` (~2 calls/hr OS rate limit) for live personalized picker previews on Android 15+ launchers [26], while keeping `android:previewLayout` (Android 12–14) and `android:previewImage` (≤11) XML fallbacks [27].

### Local Sync Resilience & Charting
* **Incremental Sync Pipeline:** Maintain separate `Changes` tokens per Health Connect data type in Room (so revoking one permission doesn't break the rest), store `metadata.id` for `DeletionChange` cleanup, and fall back to time-range `readRecords()` on 30-day token expiry [11][23][24].
* **Doze & OEM Battery Killers:** Samsung, Xiaomi, OnePlus, and Huawei aggressively terminate `WorkManager` jobs and freeze widgets (`unverified` OEM list completeness; well-documented across Urbandroid's corpus) [29]. Pair background `WorkManager` with **sync-on-app-open**, **tap-to-refresh** widget buttons, and an optional battery-unrestricted onboarding prompt [22][29].
* **Charting Stack:** **Vico `v3.4.0`** is the top Compose-native choice because `com.patrykandpatrick.vico:compose-glance` provides `CartesianChartImage` and `PieChartImage` for static Glance widget bitmaps alongside rich interactive Compose charts in-app [28]. Pair Vico with custom Compose `Canvas` (in-app) and `android.graphics.Canvas` -> `Bitmap` (in Glance) for radial activity rings and sleep-stage hypnograms [20][28].

---

## 5. Cross-Dimension Insights

1. **Zero-Server Feasibility Meets Distribution Reality:** Moving off Google's cloud API eliminates CASA audits, yet **Android Developer Verification** (2026–2027) re-introduces a lightweight registration step for Obtainium/GitHub APKs if you want friction-free installs for yourself or friends without a 24-hour Developer Options bypass [17][18].
2. **Widget Craft Determines Sync & Storage Architecture:** Because Glance runs inside a ~45s `SessionWorker` and enforces strict `RemoteViews` bitmap limits, you cannot query Health Connect directly from widgets—**a local Room cache fed by `WorkManager` + Health Connect `Changes` tokens is mandatory**, not optional [11][20][24][25].
3. **Separate Tokens Per Permission Prevent Cascading Failures:** Because users grant granular Health Connect permissions (and may skip Sleep or HRV), storing one `Changes` token per record type lets widgets adapt gracefully to partial permissions without invalidating Steps or Workouts [11][23].

---

## 6. Recommendations (Bound to Next BMad Steps)

1. **UX Design (`Sally` — `bmad-agent-ux-designer`, `DESIGN.md` & `EXPERIENCE.md`):**
   * Design all widgets around **`SizeMode.Responsive`** breakpoints (2x1, 2x2, 4x2, 4x3) using **`GlanceTheme`** Material You tokens and **static** chart/ring visuals (no interactive scrubbing/tooltips inside widgets) *(high confidence on `GlanceTheme`/Vico [21][28]; medium on `SizeMode.Responsive` [20])*
   * Design a **staged permission & resilience onboarding flow**: grouped Health Connect rationales, required rationale screen (`ACTION_SHOW_PERMISSIONS_RATIONALE` / `VIEW_PERMISSION_USAGE`), graceful empty states for ungranted metrics, and a non-blocking **Unrestricted Battery** helper for OEM devices *(high primary-doc confidence on manifest [15], `unverified` on stock Obtainium; high on OEM killers [29], `unverified`; medium on ECM edge cases [16])*
2. **Architecture Spine (`Winston` — `bmad-agent-architect`):**
   * Lock **Kotlin + Jetpack Compose + Material 3 + Glance `1.2.0` + `connect-client:1.1.0` (`compileSdk = 36`, `minSdk = 28` or `26`) + Room + `WorkManager` + Vico `3.4.0` (`compose-glance`)** *(high confidence, verified: [1][2][6][28])*
   * Architect **snapshot-based `provideGlance()`** reading Room + explicit `.updateAll()` on `WorkManager` sync completion, with per-type `Changes` tokens and 30-day fallback *(high confidence on `Changes`/ProAndroidDev [11][24]; medium on `SessionWorker` ~45s timing [25], `unverified`)*
   * Include **Android Developer Verification** signing-key registration (free Limited Distribution tier) in the GitHub Actions + Obtainium release checklist *(high primary-doc confidence [17], `unverified`)*
3. **PRD & Slicing (`John` — `bmad-agent-pm` / `Sofia` — `bmad-agent-po`):**
   * Scope Epic 1 around Health Connect permissions, Room delta sync, and the Obtainium CI/CD release pipeline before building widgets so widget refresh limits and permissions are verified early on your real phone.

---

## 7. Open Questions

1. **Stock Android 15/16/17 Obtainium Smoke Test:** Confirm on your physical device whether an APK installed via Obtainium triggers any Enhanced Confirmation Mode / Restricted Settings block specifically on `READ_HEALTH_DATA_IN_BACKGROUND` or `READ_HEALTH_DATA_HISTORY`.
2. **Exact Health Connect Background Quotas:** Google does not publish exact numeric foreground/background read caps; verify empirically during Epic 1 testing so 15-minute `WorkManager` + `Changes` polling never trips rate limits.
3. **Android 15 `setWidgetPreviews` Launcher Support:** Verify how your target launcher (Pixel Launcher / One UI / Nova / Niagara) renders `providePreview` vs. XML `previewLayout`.
4. **Post-August 2026 Patch Versions:** Confirm latest `connect-client` and `glance` versions on Maven Central (`1.1.0` / `1.2.0`+ patches) when scaffolding Gradle.

---

## 8. Source Appendix

| Ref | Claim / Finding Supported | Publisher | Pub Date | Accessed | Confidence |
| --- | --- | --- | --- | --- | --- |
| [1] | `connect-client` `1.1.0` stable, `1.2.0-alpha06`, `connect-testing:1.0.0-alpha04` | [Android Developers](https://developer.android.com/jetpack/androidx/releases/health-connect) | 2026-08-26 | 2026-12-19 | high |
| [2] | Health Connect OS matrix (Android 14+ built-in vs 9–13 APK), `minSdk 26`, `compileSdk 36`, AGP `8.9.1+` | [Android Developers](https://developer.android.com/health-and-fitness/guides/health-connect/get-started) | unknown | 2026-12-19 | high |
| [3] | Independent `1.1.0` (`2025-10-08`) & `1.2.0-alpha06` (`2026-08-26`) release confirmation | [MVN Repository / Android Blog](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQECQRNFsCENGdsUvk6HZTkVwZ0CHj7JXeUa6XPes-cZXCD7COZ7WW31P8_11LHynkZAt1OwZAdK1xxDjSP_rxTx99bOPGmYiB10va4iaIM6iqR4kCaemE21VgxmImwh1yZpUIx9XHyt6-ONDVwcYQe1I2YWDusg967v1r4-_Eg=) | 2025-10-08 | 2026-12-19 | high |
| [4] | `HealthConnectFeatures.getFeatureStatus()` capability flags | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGdJAH5h0ipOYyREkgMRQuZBLg_tKYEqzZtMtc43HVCSjKKqxdqyF8hVgKvg5u5aSAUL_XKcpFn7FUrEXNLhil4vJA0-ZYT3yYehqTlOvlA8l6xlaG-G287H2oRcqsRPl_f_rzQC66_l2lgBqXUtFO9_j9U6ZWNF521OZFNA8D558ujO2H0uA_XE-ja) | unknown | 2026-12-19 | high |
| [5] | Experimental Personal Health Records (FHIR R4/R4B) | [Android Developers](https://developer.android.com/health-and-fitness/guides/medical-records/data-format) | unknown | 2026-12-19 | high |
| [6] | Jetpack Glance `1.2.0` stable (`2026-08-26`) & `1.3.0-alpha02` | [Android Developers](https://developer.android.com/jetpack/androidx/releases/glance) | 2026-08-26 | 2026-12-19 | high |
| [7] | Independent Glance `1.2.0` & `1.3.0-alpha02` (`2026-07-01`) confirmation | [MVN Repository](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFAz30NQg0dKdzLMYN1PRYtj9EG9z8dCSCjfmvw5f5VLIM8GyrN7hCerK2G1iOC8ZHEWpsWh8gwP2XmTHJ24eqEs6mRhwfFDxQXZmMjoMfqBKwbYaT0n15TK6OKlnulXwDi0ZtQjFAdIWoly-dYWZNgpjSuEHrh3Hv5JUPNgWbtdScp) | 2026-08-26 | 2026-12-19 | high |
| [8] | `READ_HEALTH_DATA_IN_BACKGROUND` manifest & runtime feature check | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQEKpdZHQ6D2FZRM4aPA0lohtM_a3toxjoALv8XTvhAaDXiO4K_FgijRB94L01T5Iv5MjNnF2-GXvGUf1PcPOHGNOTq3CVPCmKxpLQkX3DHIVMIpuaii9xgHMxoD6yYc6MQYAHmR0ZJaOi9W4A==) | unknown | 2026-12-19 | high |
| [9] | 30-day default read restriction, uninstall reset, `READ_HEALTH_DATA_HISTORY` | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQG0Wxu3ynNL6-USQoicVy3XcHtdRQpfcR36ihcIH6OSH7nKW0-8tQiLbUJo_iK6ppOBr3Pxp4biRqjCbdLEoBvl8xYj6v3IddBTlmjAaosBriTSAXkonBXos0GIKY4OIsBxm1knM0ra8CPAbtyr6a0DoOhrHW5Mw0OTGKJ5cMyl) | unknown | 2026-12-19 | high |
| [10] | `Additional access > Access past data` settings & `FEATURE_READ_HEALTH_DATA_HISTORY` check | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGmOdtqISdg3HTyxrEUxZeZ78qjcqix0d_hExZWGd2_AwikAi-d9f9YPWqD4_qXtKDAyAIoBcmkkvQ6XlYYvZbaFcr-33qsIYkJjos8QeeKYgWAW3fKG1COKSJPcwhdYhE3SKUZpsE3GlKfpA==) | unknown | 2026-12-19 | high |
| [11] | `Changes` token 30-day expiry & fallback time-range `readRecords` | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFbMISLdxuJYsvr9VBQtBgFLCy-0ZKXiY0MvglJRkOB7ZhKWog34InOoqxNmI6U7aXVXdM97xUEqSFfGRRhBwXIW5Cw98KoTyVfEEa-uj4oKte8rILiJen-B2HKrS27bIVagQgD_Nd7yQOLqxJ7mO4tsOfD3zrN1uCd3I24f4C8) | unknown | 2026-12-19 | high |
| [12] | `getChanges` pagination (`hasMore`, `nextChangesToken`) & `1.2.0-alpha06` soft `pageSize` | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFW1OwFld27yR-_WZMfhZN_smxT4gB1MkM51QaYCPpoebfSfLMEQFPs-6z69QbFH4L0f9dDfCmni3ymeSVLZiBWowj3FKqRETo6Sxzs_HkO2yAowbxJKKbaDpV_TeJdlgEovucQci10DB7gbVvibuHgGGc2tALsDmrJVDE-) | unknown | 2026-12-19 | high |
| [13] | Dynamic periodic/daily quotas, stricter background rate limits | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFcdXka1O8j68d1BI9yGlCDCX4mjQSu0fVFD2updZfMCSTNU8ARR8MhB19yHgg4dByibQa1hLCpeG65ekJs-81ME9GcAQTXTWSj3qiaXK_ARCZrat0zcuycaboO3kynfHnzyF7vPuCXXcMrFrw08We_maN9lywhDi8LmOpGtN25w1qFjg==) | unknown | 2026-12-19 | high |
| [14] | Custom ROM / secondary profile silent consent failure | [GrapheneOS Forum](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQF6zaSYRxMwnhHPWarOjne4IJjI48JNjkjLlfY0NY8GXwB0UKjz1Tn50L2k4sXe-taGggNuu6mOEMZvPmhME66TQ8jm8AYMZEK7hMUFeg0TKUOuTCWpumEHKSL1yxV2MNcWlJQx4QplZ3hx0XAhICRAPhBK-0uAEfVzpsAiMHvmvsUiiFrbNQU8QzxVA635S17lp4b8iQ==) | unknown | 2026-12-19 | medium |
| [15] | Required `<queries>`, `ACTION_SHOW_PERMISSIONS_RATIONALE`, `VIEW_PERMISSION_USAGE` | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGti6v4aio_eZ-LjcloYt6_rOWoa5KO71HdmiWNa_zZgTwiaQ91kA52X7Dlkl8UvspNzVDoPirk5_dLbOV36ziFlyRNTk4wb8KakE730zreiJgRwhFiuswzRfWvSnIvGof7paCSCy51RdZQvYVzEp5JVtVUuBZffaYPbyP3-aPoGjQ=) | unknown | 2026-12-19 | high |
| [16] | Android 15 Enhanced Confirmation Mode (Restricted Settings) & recovery flow | [Android Authority](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGle2-7Y1cr_SmExub7AxMhnkVmWaFc3ak3XoLP-AgHz_Xo8ny6oiuHAJbLwAVVAYh-pA8egQkwWn6gOk6pVyz3I5iWYxOatzVtw43XkfChWIP9E2kDXcI8ywin0TmiouUSCXF8tIYajzJDvrsNB0w5jpOnRrtXyKjbHjpW7A6L99a1RYQ=) | unknown | 2026-12-19 | medium |
| [17] | Android Developer Verification ($25 / free Limited Distribution tier, Sept 30 2026 pilot rollout) | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGt8bWhiSyaFxkX5dqGy9lJ1Ac85oqzs5igUMcmCrLP2vaYEJxXOFuhdIvtqKCjBOGaQ7uIVtztdKkt0v1GviRUTQH4Z4pudFDkdUYDbm_SDDfpeAvmcU_IHGN2P3n9PoW2L14WKa0ptHBk) | unknown | 2026-12-19 | high |
| [18] | Unverified APK "Advanced Flow" (Developer Options + 24h delay; ADB unaffected) | [Android Developers Blog](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFNTgjTfPz9c3OeTywW14ob2MHQ5MQPczLWnqOaZyM46HSglOj5wxQ04jF9sM1PoHeo_y1cDByPpumqKx9wgsXA0k8vXDnMJbaQ5TeXN95jcau987hQXCnDB9-FrptSiLpT9dZyJSXsO-YnyCzKm8K7YGcELeJr-247YwIfSad-z3IXnvXGmk45Iks=) | unknown | 2026-12-19 | high |
| [19] | Android 13 post-install stale package-manager registration quirk | [GitHub](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQE1D9tkwLxHzK29JyD6mKang5Rax8UAlKITzCy4AkHC1eniCukyDddgmJvX-wUq9lmQ48s9FHFv0mYcfZtZKEbbJnSAAKmMXS1Rs9OTXmzqWUfo3Hxel-FfeXtLOFCB5hGAd_C2LaJi) | unknown | 2026-12-19 | medium |
| [20] | Glance `RemoteViews` limits, bitmap `IllegalArgumentException`, `SizeMode.Responsive` vs `Exact` | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFlICcA_HVLnYpE4ZAcnwPYAYa4hCqcFMal38FmC_ssKHS7ficvzWJ8YfPqE3kBOmZTQ7J8t6QPr55WfVTd4Ikpg9Wp50UWrPK-xGaE0EOEmryej2cJT8f20aCAgV7oVJbDT5zbut5x0SRf51aV6Y8H2zSmvwplhPhb8jfFmeKi) | unknown | 2026-12-19 | medium |
| [21] | `GlanceTheme` dynamic colors, `updatePeriodMillis` 30m vs `WorkManager` 15m + `updateAll()` | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQHz8J6OKIbUZ3hEkNwAr7E75lLPY-YgHtV-avZn6FTTarY0XfS8IH9dQ93iggg6sQ4bp8jr1rl8Xpx5jtOZKpc0lUackBHix1-LT3NVQBylXi9uAR_MLpyabajmyxGJqCPdiJUvyQg9-lB-DgsFrR_T9GVsoABpyGyCnnihWR4=) | unknown | 2026-12-19 | high |
| [22] | `ActionCallback` `BroadcastReceiver` execution and ~10s timeout guidance | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFkPYsBLhARXBxj7yuN9_50sGoSbhrIAIXU98P48n0mYxY8bMc0f1No1xIKhc0CWvN4uBRBETSieubKiV_id1TiX8sQRNnzKgcRTDMTSwHkTCqdBOn5UTtJ0xGLUhQtFRkb6TO8vws8JTNdAcpmMkZJ3bQo_nxzhuL7OOw8qPY=) | unknown | 2026-12-19 | high |
| [23] | `DeletionChange` returns only `recordId` without record type | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQEXr0NUmMVNCjKvuoKuFtDCKvZc7T0eDfkiHDmt0BC-toH0fBZbOFCmGmquLXTkF8hwpp05IErG7itl8nM4rCnAH0IU2mgUGTHOcSlwSofFTzjBSxEOa8fE4hc1EshQ1XB0eh-Y18Sqcmm6yQ==) | unknown | 2026-12-19 | high |
| [24] | `provideGlance` snapshot reads + `.updateAll()` vs Room `Flow` | [ProAndroidDev](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQHVENBclOcO7w4Z8Cw5ps6sEVvUSCbgOxafIIp4McIrxSl5qzizmC9u7x3ifvmIPnIzRD0NUC6IwUtnQkDXCtAfqzzLmfgMtfIb2OGTLHQDa31Asf2aWjBRVB6V16jhsbI6YMYz4LhwkiT5q8RTXC1cEQ8MmojqoWmaoEsPXQmvuQ==) | unknown | 2026-12-19 | high |
| [25] | `SessionWorker` 10-min pre-content & ~45s active session window | [Composables](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFY2aK041IPNe6AqEh2luzTPbS20tLWPSC6ByyL7RKboUSi6We-ClUoQ-W7EmKWIk5cc8JdnB7wcohVXEixyLZZ0W_1kJKNo24XJ0vDtY6p_RRKL1_2XiAzMK0IQQ6bCvJ2qveJXnxNrp5IHjJPUBwz9QbdVhWzSxY8rxIT-8SLbf3p8X4wVv-CmNz5vn26RolM2o5DqHcAgqBR) | unknown | 2026-12-19 | medium |
| [26] | Android 15 `providePreview` / `setWidgetPreviews` (~2/hr OS rate limit) | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGXI7PkcKWYoydUD2A-dUXf8W4tuou3vrs1TUqSAJjbfhiq6YdulonaFjODsssUvTw1YJVsh6aIl3806LHRoV4E-WtDldbEJ1L7SeeaOCJFmi6HqgSWKaBAgmNvZx6_0OcSxUU6JZasjVjEeZfktj7IawntOQ5EtVWXWtabeyaBpw==) | unknown | 2026-12-19 | high |
| [27] | `android:previewLayout` (Android 12–14) & `android:previewImage` (≤11) fallbacks | [Android Developers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQEDOMp6zkyV6btmunRaStzW3kFp5NEW8bb5QviD9gPzQTCldhG-sQdqySqogsJ-vkBOjcH4luHMi81gz8zFaA4WoA0p4lARtQjSzFKR_qkjiUue08xekM2141bOy0YBV4b83E6fEA3S-icVHQoUZ7pCHc7R5p92iZs=) | unknown | 2026-12-19 | high |
| [28] | Vico `v3.4.0` `compose-glance` (`CartesianChartImage`, `PieChartImage`) | [GitHub (patrykandpatrick/vico)](https://github.com/patrykandpatrick/vico/releases) | unknown | 2026-12-19 | high |
| [29] | OEM battery savers (Samsung, Xiaomi, OnePlus, Huawei) killing `WorkManager` widgets | [Don't Kill My App](https://dontkillmyapp.com/) | unknown | 2026-12-19 | high |

---

## 9. Staleness Map

Generated via `recon_kit.py staleness` against `types/technical.md` freshness windows (`versions/compatibility`: 1 mo, `ecosystem`: 6 mo, `permissions/policy` & `limits`: 12 mo, `patterns/architecture`: 24 mo; reference date `2026-12-19`):

* **Earliest re-check date:** **`2026-09-26`** (`stale: true` — re-check immediately before locking `build.gradle.kts` versions):
  * `connect-client` `1.1.0` / `1.2.0-alpha06` (last confirmed release `2026-08-26`, 1-month window)
  * `glance-appwidget` `1.2.0` / `1.3.0-alpha02` (last confirmed release `2026-08-26`, 1-month window)
* **Next upcoming re-checks:**
  * `2027-01-19`: Health Connect OS compatibility matrix & `minSdk 26`
  * `2027-06-19`: Vico `3.4.0` `compose-glance` ecosystem status
  * `2027-09-30`: Android Developer Verification rollout & Limited Distribution rules
  * `2027-12-19`: `READ_HEALTH_DATA_IN_BACKGROUND`, `READ_HEALTH_DATA_HISTORY`, `Changes` token rules, rate limits, manifest requirements
  * `2028-12-19`: Glance `RemoteViews` / `SessionWorker` / OEM background-killer patterns
