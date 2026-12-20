# Dimension 3: Local Sync & Jetpack Glance Widget Architecture

## 1. Concise Findings

### Q1. Jetpack Glance (`GlanceAppWidget`) Real-World Constraints
* **Underlying `RemoteViews` boundary & lack of Compose UI interop:** Glance uses the Jetpack Compose runtime, not Compose UI. Composables map to restricted `RemoteViews` layouts (`LinearLayout`, `RelativeLayout`), so standard Compose UI components, continuous animations, and the Compose `Canvas` composable are unavailable inside Glance.
* **Update cadence (`updatePeriodMillis` vs. `WorkManager`):**
  * `android:updatePeriodMillis` in `appwidget-provider` XML has an OS-enforced **30-minute minimum floor** (and is still subject to Doze delays).
  * When higher-frequency updates or pre-sync DB work are required, best practice is setting `android:updatePeriodMillis="0"` and scheduling a `WorkManager` `CoroutineWorker` (minimum periodic interval **15 minutes**) that writes state and calls `GlanceAppWidget.update()` / `updateAll()`.
* **`ActionCallback` responsiveness & timeouts:** User taps via `actionRunCallback<T>()` are routed through an internal `BroadcastReceiver` (`ActionCallbackBroadcastReceiver`) using `goAsync()`. Because broadcast receivers are subject to strict OS execution limits (~10s ANR window) and background process deprioritization, `onAction()` must stay lightweight (toggle local state + call `update()`) and offload Health Connect / heavy DB syncs to `WorkManager`.
* **Material You theming (`GlanceTheme`):** Wrapping `provideContent` in `GlanceTheme` provides Material 3 dynamic colors on Android 12+ (`GlanceTheme.colors`, including the `widgetBackground` role added in Glance 1.1) with automatic fallback on older versions.
* **Custom fonts, Canvas, and charts/rings/sparklines:**
  * Glance does not support arbitrary `.ttf`/`.otf` `FontFamily` files in `TextStyle` (only system `SansSerif`, `Serif`, `Monospace`, `Cursive`) and has no native `Canvas` composable.
  * **Standard workaround:** Render custom fonts (`ResourcesCompat.getFont`) and custom graphics (rings, sparklines, charts) off-screen onto an `android.graphics.Bitmap` via `android.graphics.Canvas` (or use Vico's `CartesianChartImage`), then pass it to `Image(provider = ImageProvider(bitmap))`.
  * **Strict `RemoteViews` bitmap memory caps:** Modern Android throws `IllegalArgumentException` if serialized `RemoteViews` bitmaps exceed memory limits. Downsample bitmaps (e.g., `Bitmap.Config.RGB_565` for opaque graphics) **outside** `provideContent` so multi-size rendering does not duplicate bitmaps in `RemoteViews.mBitmapCache`. Rendered bitmaps are static (no pinch/zoom/node-tap inside the widget).
* **Sizing (`SizeMode`) & recent Glance 1.1 / 1.2 status:**
  * `SizeMode.Single` does not recompose on resize. `SizeMode.Exact` recomposes on every size bucket/intermediate drag emission during home-screen resizing, which can cause layout thrash or brief stale dimensions if heavy logic depends on `LocalSize.current`.
  * **Recommended pattern:** Prefer `SizeMode.Responsive(setOf(DpSize(...)))` to snap to discrete breakpoints and avoid intermediate-size thrash, and call `GlanceAppWidget.update()` explicitly after mutating DataStore/widget state.
  * **Recent versions:** Glance `1.1.0`/`1.1.1` added `runGlanceAppWidgetUnitTest`, `Scaffold`/`TitleBar`, `widgetBackground`, `MultiProcessGlanceAppWidget`, and a `protobuf` CVE-2024-7254 fix; Glance `1.2.0` reached stable on `2026-08-26` with remote-surface stabilization and platform alignment.

---

### Q2. Room + `WorkManager` + Health Connect `Changes` API + Glance Sync Architecture
* **Differential sync with `Changes` API:**
  1. Obtain initial tokens per data type via `getChangesToken()` (separate tokens per type are recommended so one revoked permission does not break the whole batch).
  2. Poll `healthConnectClient.getChanges(token)` in a `CoroutineWorker`, handling `UpsertionChange` (upsert into Room, persisting Health Connect `metadata.id` and `lastModifiedTime`) and `DeletionChange` (returns **only** `recordId` without record type for privacy—so Room must index stored Health Connect IDs to delete locally).
  3. Persist `nextChangesToken` alongside Room updates.
  4. **30-day token expiration:** Changes tokens expire after ~30 days; workers must catch token-expiration and fall back to a full time-range re-sync + fresh `getChangesToken()`.
* **Background read permission & runtime capability check:**
  * Declare `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` and check runtime availability via `healthConnectClient.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND) == FEATURE_STATUS_AVAILABLE` before scheduling background syncs.
* **Doze, App Standby Buckets, and OEM background killers:**
  * Stock Android Doze mode and lower App Standby Buckets (*Rare*/*Restricted*) defer `WorkManager` periodic jobs to maintenance windows, meaning widgets can lag behind real-time step/workout changes when the device is idle or the app hasn't been opened recently.
  * Aggressive OEM skins (Samsung One UI, Xiaomi MIUI/HyperOS, OnePlus, Huawei) frequently kill `WorkManager` jobs, alarms, and widget receivers—freezing widgets (`dontkillmyapp.com`).
* **Resilient local architecture:**
  * `WorkManager` `CoroutineWorker` -> Health Connect `Changes` API -> atomic Room write + `nextChangesToken` save -> `MyWidget().updateAll(context)`.
  * Combine with **foreground sync on app open** and **click-to-refresh** (`ActionCallback` enqueuing `OneTimeWorkRequest`) so widgets recover immediately from Doze/OEM kills, plus optional OEM-aware onboarding pointing users to unrestricted battery settings.

---

### Q3. Strongest Actively Maintained Compose-Native Charting Libraries
1. **Vico (`patrykandpatrick/vico`, `v3.4.0`) — Strongest primary choice for this app:**
   * Deep Material 3 integration, Compose-native, and uniquely ships a dedicated `com.patrykandpatrick.vico:compose-glance` module (`CartesianChartImage`) that handles off-screen bitmap rendering for Jetpack Glance widgets.
   * **Tradeoff:** Focused on Cartesian charts (line, column/bar, area); non-Cartesian visuals (e.g., Apple-style activity rings / radial gauges) still need custom Compose `Canvas` in-app and `android.graphics.Canvas` -> `Bitmap` in Glance.
2. **KoalaPlot (`koalaplot/koalaplot-core`) & ComposeCharts (`ehsannarmani/ComposeCharts`, `1.0.0` released `2025-10-03`):**
   * Both are Compose Multiplatform (KMP) native. KoalaPlot treats chart components (legends, axes, bars, pie/donut slices) as composable functions with built-in pan/zoom and logarithmic axes; ComposeCharts targets streamlined KMP charts across Android/iOS/Desktop/Web.
3. **Custom Jetpack Compose `Canvas` (hybrid approach):**
   * Best paired with Vico for bespoke health visuals not covered by Cartesian charts (e.g., sleep stage hypnograms, heart-rate zone rings, recovery gauges).
4. **YCharts (`co.yml:ycharts`):**
   * Android-centric Compose library covering Cartesian + Pie/Donut charts (`1.0.0` released Oct 2022), but lacks KMP parity and Glance integration; current 2026 maintenance cadence could not be confirmed (see Section 4).

---

## 2. Claims

1. - `claim`: Jetpack Glance widgets render via Android `RemoteViews`, so standard Jetpack Compose UI composables, continuous animations, and native `Canvas` composables cannot be placed directly inside a Glance layout.
   - `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFlICcA_HVLnYpE4ZAcnwPYAYa4hCqcFMal38FmC_ssKHS7ficvzWJ8YfPqE3kBOmZTQ7J8t6QPr55WfVTd4Ikpg9Wp50UWrPK-xGaE0EOEmryej2cJT8f20aCAgV7oVJbDT5zbut5x0SRf51aV6Y8H2zSmvwplhPhb8jfFmeKi
   - `publisher`: Android Developers
   - `pub_date`: unknown
   - `accessed`: 2026-12-19
   - `confidence`: high
   - `class`: patterns/architecture

2. - `claim`: Exceeding `RemoteViews` bitmap memory limits throws an `IllegalArgumentException` on modern Android, so shared bitmaps should be decoded and downsampled (e.g., `RGB_565`) outside `provideContent` to avoid duplicate allocations across `SizeMode.Exact` or `SizeMode.Responsive` size buckets.
   - `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFlICcA_HVLnYpE4ZAcnwPYAYa4hCqcFMal38FmC_ssKHS7ficvzWJ8YfPqE3kBOmZTQ7J8t6QPr55WfVTd4Ikpg9Wp50UWrPK-xGaE0EOEmryej2cJT8f20aCAgV7oVJbDT5zbut5x0SRf51aV6Y8H2zSmvwplhPhb8jfFmeKi
   - `publisher`: Android Developers
   - `pub_date`: unknown
   - `accessed`: 2026-12-19
   - `confidence`: high
   - `class`: patterns/architecture

3. - `claim`: Using `SizeMode.Responsive` with discrete `DpSize` buckets avoids intermediate-size recomposition thrash that can occur with `SizeMode.Exact` during home-screen widget resizing, and mutating widget state requires an explicit `GlanceAppWidget.update()` call to push updated `RemoteViews`.
   - `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFlICcA_HVLnYpE4ZAcnwPYAYa4hCqcFMal38FmC_ssKHS7ficvzWJ8YfPqE3kBOmZTQ7J8t6QPr55WfVTd4Ikpg9Wp50UWrPK-xGaE0EOEmryej2cJT8f20aCAgV7oVJbDT5zbut5x0SRf51aV6Y8H2zSmvwplhPhb8jfFmeKi
   - `publisher`: Android Developers
   - `pub_date`: unknown
   - `accessed`: 2026-12-19
   - `confidence`: medium
   - `class`: patterns/architecture

4. - `claim`: Jetpack Glance `1.2.0` (`androidx.glance:glance-appwidget:1.2.0`) was released as stable on August 26, 2026, following the `1.1.x` series.
   - `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQF7wmgsKwxHlW9zOWqIPDiBkjVeoaB350yL4Ak6YROKinRGrV4RyYcG9392LRRxNR8wZScrTNsxZE5b2mf8QENd-0ZqXwCoeZ2_1K-gq1pXsDUO2s0wpcbp3Aavw8YJ5IROX4mAs5VVlDovKxdE6ZhpjPvMwQ==
   - `publisher`: Android Developers
   - `pub_date`: 2026-08-26
   - `accessed`: 2026-12-19
   - `confidence`: high
   - `class`: versions/compatibility

5. - `claim`: `GlanceTheme` automatically provides Material 3 dynamic colors on Android 12+ with fallback on older Android versions via `GlanceTheme.colors`.
   - `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQHz8J6OKIbUZ3hEkNwAr7E75lLPY-YgHtV-avZn6FTTarY0XfS8IH9dQ93iggg6sQ4bp8jr1rl8Xpx5jtOZKpc0lUackBHix1-LT3NVQBylXi9uAR_MLpyabajmyxGJqCPdiJUvyQg9-lB-DgsFrR_T9GVsoABpyGyCnnihWR4=
   - `publisher`: Android Developers
   - `pub_date`: unknown
   - `accessed`: 2026-12-19
   - `confidence`: high
   - `class`: patterns/architecture

6. - `claim`: AppWidget `updatePeriodMillis` enforces a minimum periodic interval of 30 minutes (subject to Doze delays), whereas `WorkManager` periodic requests allow intervals down to 15 minutes and trigger widget refreshes via `GlanceAppWidget.updateAll()`.
   - `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQHz8J6OKIbUZ3hEkNwAr7E75lLPY-YgHtV-avZn6FTTarY0XfS8IH9dQ93iggg6sQ4bp8jr1rl8Xpx5jtOZKpc0lUackBHix1-LT3NVQBylXi9uAR_MLpyabajmyxGJqCPdiJUvyQg9-lB-DgsFrR_T9GVsoABpyGyCnnihWR4=
   - `publisher`: Android Developers
   - `pub_date`: unknown
   - `accessed`: 2026-12-19
   - `confidence`: high
   - `class`: patterns/architecture

7. - `claim`: Glance `ActionCallback` interactions execute through an internal `BroadcastReceiver` (`ActionCallbackBroadcastReceiver`), so `onAction()` should remain brief and delegate heavy background syncs to `WorkManager` to avoid receiver timeouts and ANRs.
   - `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFkPYsBLhARXBxj7yuN9_50sGoSbhrIAIXU98P48n0mYxY8bMc0f1No1xIKhc0CWvN4uBRBETSieubKiV_id1TiX8sQRNnzKgcRTDMTSwHkTCqdBOn5UTtJ0xGLUhQtFRkb6TO8vws8JTNdAcpmMkZJ3bQo_nxzhuL7OOw8qPY=
   - `publisher`: Android Developers
   - `pub_date`: unknown
   - `accessed`: 2026-12-19
   - `confidence`: high
   - `class`: patterns/architecture

8. - `claim`: Health Connect `Changes` API tokens (`getChangesToken`) are valid for up to 30 days, and `DeletionChange` entries return only the Health Connect record `id` without the record type—requiring local databases to store Health Connect record IDs and implement a full re-sync fallback on token expiration.
   - `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQEXr0NUmMVNCjKvuoKuFtDCKvZc7T0eDfkiHDmt0BC-toH0fBZbOFCmGmquLXTkF8hwpp05IErG7itl8nM4rCnAH0IU2mgUGTHOcSlwSofFTzjBSxEOa8fE4hc1EshQ1XB0eh-Y18Sqcmm6yQ==
   - `publisher`: Android Developers
   - `pub_date`: unknown
   - `accessed`: 2026-12-19
   - `confidence`: high
   - `class`: patterns/architecture

9. - `claim`: Background reading from Health Connect requires `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` and a runtime check against `HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND` before scheduling background `WorkManager` reads.
   - `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQHYv0m7sQflPhTBSPKingtXRgIa0o9qmT4x2XsuwoQKpS4FCWbXiR2AcSLnfvYJWJrHrT3_shlvbtx9yqR144-zh7sSjRUY3stOGPZsN_mfeivTY1x3qcIPBetW3JDhfvMjnM4_t_L-J1Jwbpfu-Eo3u4bSV7ViiR9ONuFUfHK-pv0=
   - `publisher`: Android Developers
   - `pub_date`: unknown
   - `accessed`: 2026-12-19
   - `confidence`: high
   - `class`: versions/compatibility

10. - `claim`: Vico `v3.4.0` provides a dedicated `com.patrykandpatrick.vico:compose-glance` artifact exposing `CartesianChartImage`, which renders charts to off-screen bitmaps for Jetpack Glance widgets.
    - `source`: https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQHFQO-ZWiDyi4bMAFffOH-5GodONE-Px2E9gVzkdAgap71Af7B0LUrXSldSdWe6OvbO0QLTwkkAtwtSlp4SSX3VvS43j7Rph99i4PgOWXVgImlDwn14Vkb-1NTLQ2bDjBqrQoQqowbGDMaEnxHgT-QbSBMfe3RExgl-oSSzXFEwhqE=
    - `publisher`: Patryk & Patrick
    - `pub_date`: unknown
    - `accessed`: 2026-12-19
    - `confidence`: high
    - `class`: ecosystem

11. - `claim`: Aggressive OEM battery-management layers (including Samsung, Xiaomi, OnePlus, and Huawei) routinely terminate `WorkManager` jobs, alarms, and background widget updates unless users manually exempt the app from battery optimization or sleeping-app lists.
    - `source`: https://dontkillmyapp.com/
    - `publisher`: Don't Kill My App (Urbandroid)
    - `pub_date`: unknown
    - `accessed`: 2026-12-19
    - `confidence`: high
    - `class`: patterns/architecture

*(Distinct sources cited in Claims: 8 — Android Developers x6, Patryk & Patrick x1, Don't Kill My App x1.)*

---

## 3. Leads Worth Chasing
1. **Glance `SessionWorker` / 45-second composition idle timeout & cold-start `ActionCallback` latency:** Worth checking how `GlanceAppWidget` session lifetimes interact with Room `Flow` collection inside `provideGlance` vs. one-shot `provideGlance` reads driven by `WorkManager` `updateAll()` (to avoid keeping sessions open or dropping updates).
2. **Android 15/16/17 Widget Generated Previews (`requestPinGlanceAppWidget` / `setWidgetPreview`):** Glance 1.1+ added generated widget previews APIs—worth checking OEM launcher support vs. XML `previewLayout` fallback.
3. **Health Connect background read rate limits / Play Store policy vs. sideloading:** While `FEATURE_READ_HEALTH_DATA_IN_BACKGROUND` is an API check, check whether sideloaded APKs face any OS-level throttling or permission-grant UX friction compared to Play-distributed apps (cross-reference with Dimension 1/2).
4. **Vico `v3.4.0` bitmap sizing with `SizeMode.Responsive`:** Verify how `CartesianChartImage` receives `LocalSize.current` pixel dimensions so charts stay crisp without exceeding `RemoteViews` memory caps on high-DPI screens.

---

## 4. Searched but Not Found
* **Exact `androidx.glance` 1.2.0 / 1.3.x bug-fix changelog line items:** Confirmed Glance `1.2.0` release date (`2026-08-26`) and `1.1.0`/`1.1.1` additions, plus `SizeMode.Exact` vs `SizeMode.Responsive` resizing behavior, but could not verify specific issue tracker IDs or exact bug-fix notes inside `1.2.0` for recomposition/sizing within the search budget.
* **Exact 2026 active maintenance / last-commit status of `YCharts` (`co.yml:ycharts`):** Confirmed initial `1.0.0` release (`2022-10-26`) and feature set, and confirmed newer releases for Vico (`3.4.0`) and ComposeCharts (`1.0.0` on `2025-10-03`), but could not confirm whether `YCharts` received commits/releases in 2025–2026.
* **Exact Health Connect background read quota / rate-limit numbers:** Confirmed `READ_HEALTH_DATA_IN_BACKGROUND`, `FEATURE_READ_HEALTH_DATA_IN_BACKGROUND`, and 30-day `Changes` token expiration, but could not confirm documented numeric rate-limit thresholds for `getChanges()` / `readRecords()` in background workers.
