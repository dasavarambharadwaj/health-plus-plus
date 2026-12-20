# Round 2 Research Digest: Glance Session Lifecycle, Generated Previews, and Vico `compose-glance`

## 1. Answers to Leads 1–3

### Lead 1: `GlanceAppWidget.provideGlance()` with Room / DataStore State vs. `SessionWorker` Timeout
* **Recommended Pattern (Snapshot Read + Explicit `.update()` / `.updateAll()`):** Do **not** continuously collect a Room `Flow` inside `provideContent`. Glance widgets render into `RemoteViews` snapshots rather than continuously observing a `Flow` for live recomposition.
  * **For Room:** Perform a one-shot suspending snapshot read (e.g., a `suspend` DAO query or `.first()`) in `provideGlance()` **before** calling `provideContent { ... }`. When Room data changes (e.g., via a repository write or `WorkManager` background sync), explicitly trigger `MyWidget().update(context, glanceId)` or `MyWidget().updateAll(context)` to re-run `provideGlance()`.
  * **For DataStore:** Use `GlanceStateDefinition` (`PreferencesGlanceStateDefinition` or a custom Proto DataStore `GlanceStateDefinition`), read via `currentState()` inside `provideContent { ... }`, mutate via `updateAppWidgetState(context, glanceId) { ... }`, and call `MyWidget().update(context, glanceId)` to refresh.
* **Why `SessionWorker` Timeout & Cancellation Matter:** `provideGlance()` executes inside WorkManager's `CoroutineWorker` (`SessionWorker`) in two phases:
  1. **Before `provideContent` (data loading):** Bounded by WorkManager's **10-minute** execution limit.
  2. **After `provideContent` (active session):** The live session window stays alive for **~45 seconds** after an update before going idle.
  * If a new update supersedes an active `SessionWorker`, `SessionWorker` can be cancelled with `java.util.concurrent.CancellationException: Task was cancelled`, and Glance does not always automatically retry dropped/aborted updates. Keeping `provideGlance()` fast (snapshot reads before `provideContent`), handling cooperative cancellation (`ensureActive()`), and triggering explicit `.update()` / `.updateAll()` from repositories or `WorkManager` avoids idling past the ~45s window.

### Lead 2: Android 15+ / Glance Generated Widget Previews (`setWidgetPreviews`) Across Launchers & `android:previewLayout`
* **How It Works:** Starting on **Android 15 (API level 35)** (`compileSdk 35`+), apps can push dynamic, personalized widget previews to the system widget manager (`AppWidgetManager.setWidgetPreview` for `RemoteViews`, or overriding `GlanceAppWidget.providePreview(context, widgetCategory)` + calling `GlanceAppWidgetManager.setWidgetPreviews` for Glance).
  * It is a **push API** (no system pull callback); apps publish previews at launch, post-login, or via periodic `WorkManager` tasks.
  * `providePreview` runs a **single composition pass** with no ongoing recomposition or side effects.
  * Calls are **rate-limited by the OS** (typically ~2 calls per provider per hour; Glance returns `SET_WIDGET_PREVIEWS_RESULT_RATE_LIMITED` if exceeded).
* **Launcher Behavior:** The default system launcher or any third-party launcher implementing Android 15 widget host APIs queries these system-stored `RemoteViews` when rendering the widget picker. Because third-party/OEM launchers vary in Android 15 host adoption and users run older OS versions, launchers that do not support the Android 15 API fall back to XML metadata.
* **When `android:previewLayout` XML Is Still Required:** `android:previewLayout` (for Android 12–14 scaled previews) and `android:previewImage` (for Android 11 and lower) remain required in `appwidget-provider` XML as backward-compatible fallbacks for pre-API 35 devices and launchers lagging in Android 15 widget-host support.

### Lead 3: `com.patrykandpatrick.vico:compose-glance` (`CartesianChartImage`) Verification
* **Latest Version:** Vico **`v3.4.0`** (`com.patrykandpatrick.vico:compose-glance:3.4.0`), matching the Vico library version on GitHub Releases (`https://github.com/patrykandpatrick/vico/releases`).
* **Package & Mechanism:** `com.patrykandpatrick.vico.compose.glance.cartesian.CartesianChartImage` renders a Vico `CartesianChart` off-screen to a **static bitmap** and displays it via Glance `Image` (because Glance does not support standard Jetpack Compose `Canvas`).
* **API Signature / Parameters:**
  * `chart`: `CartesianChart` (e.g., `rememberCartesianChart(rememberLineCartesianLayer())`)
  * `model`: `CartesianChartModel`
  * `contentDescription`: accessibility string
  * `modifier`: `GlanceModifier`
  * `size` (optional): `DpSize` (defaults to Glance's current widget dimensions)
  * `contentScale` (optional): Compose `ContentScale`
* **API Constraints:** Because output is a flat static off-screen bitmap snapshot, **all chart interactions are unavailable** (no scrolling, zooming, click handling, tooltips, or markers).

---

## 2. Claims

| # | Claim | Source | Publisher | pub_date | accessed | confidence | class |
|---|---|---|---|---|---|---|---|
| 1 | `provideGlance` is a snapshot-based `suspend` function off the main thread; Glance widgets cannot continuously observe/collect a Room `Flow` inside `provideContent` to auto-recompose, so callers should run a snapshot query in `provideGlance` and call `.update()` / `.updateAll()` on DB changes. | `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQHVENBclOcO7w4Z8Cw5ps6sEVvUSCbgOxafIIp4McIrxSl5qzizmC9u7x3ifvmIPnIzRD0NUC6IwUtnQkDXCtAfqzzLmfgMtfIb2OGTLHQDa31Asf2aWjBRVB6V16jhsbI6YMYz4LhwkiT5q8RTXC1cEQ8MmojqoWmaoEsPXQmvuQ==` (`proandroiddev.com`) | ProAndroidDev | unknown | 2026-12-19 | high | patterns/architecture |
| 2 | `provideGlance` runs inside WorkManager's `SessionWorker` with two phases: pre-`provideContent` data loading (10-minute WorkManager timeout) and post-`provideContent` active session (~45-second idle window). | `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFY2aK041IPNe6AqEh2luzTPbS20tLWPSC6ByyL7RKboUSi6We-ClUoQ-W7EmKWIk5cc8JdnB7wcohVXEixyLZZ0W_1kJKNo24XJ0vDtY6p_RRKL1_2XiAzMK0IQQ6bCvJ2qveJXnxNrp5IHjJPUBwz9QbdVhWzSxY8rxIT-8SLbf3p8X4wVv-CmNz5vn26RolM2o5DqHcAgqBR` (`composables.com`) | Composables | unknown | 2026-12-19 | medium | patterns/architecture |
| 3 | Superseded or aborted `SessionWorker` tasks can throw `CancellationException: Task was cancelled`, and Glance sometimes fails to automatically retry updates when a session worker is abruptly cancelled mid-execution. | `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQH2m4UfCd1-avEGv8-74ONcKtruX1J3NHc0-k9SXMpuqaYuRRaEEdQjTSHU4LZaiGRWTHU9GwElZUsR-bLtNGxlcZS-huuVYPyZQASVUZ_He-IqS9u189RPZs6n0R7OIWTJFJ0nmTc=` (`google.com`) | Google IssueTracker | unknown | 2026-12-19 | high | patterns/architecture |
| 4 | Glance's built-in state management uses `GlanceStateDefinition` backed by Preferences or Proto DataStore, read via `currentState()` inside `provideContent` and updated via `updateAppWidgetState()` followed by `.update()`. | `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQEMYVGOhoNAA4hFuWZWRCsLLB6uG-9AUjPoxnWx4XLIwXVXPiUilBshIEGAd7UOS0Dul9RufSNdamicVEio2H_8r-OvGj3lhGucewQ9lVn1bdPEk7iBGKnepsnnGVUgOEoULh94pWbKp9rtbr5NX8SA3AfVrm6VRiq8` (`android.com`) | Google / Android Developers | unknown | 2026-12-19 | high | patterns/architecture |
| 5 | Android 15 (API 35, `compileSdk 35`+) introduced push-based generated widget previews via `GlanceAppWidget.providePreview` (single composition pass, no ongoing recomposition/side-effects) and `GlanceAppWidgetManager.setWidgetPreviews`, rate-limited to ~2 calls per provider per hour. | `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQGXI7PkcKWYoydUD2A-dUXf8W4tuou3vrs1TUqSAJjbfhiq6YdulonaFjODsssUvTw1YJVsh6aIl3806LHRoV4E-WtDldbEJ1L7SeeaOCJFmi6HqgSWKaBAgmNvZx6_0OcSxUU6JZasjVjEeZfktj7IawntOQ5EtVWXWtabeyaBpw==` (`android.com`) | Google / Android Developers | unknown | 2026-12-19 | high | patterns/architecture |
| 6 | Generated previews are queried by the default system launcher or third-party launchers implementing Android 15 widget host APIs; `android:previewLayout` (Android 12–14) and `android:previewImage` (Android 11 and lower) remain required fallbacks for older Android versions and launchers lagging in Android 15 support. | `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQEDOMp6zkyV6btmunRaStzW3kFp5NEW8bb5QviD9gPzQTCldhG-sQdqySqogsJ-vkBOjcH4luHMi81gz8zFaA4WoA0p4lARtQjSzFKR_qkjiUue08xekM2141bOy0YBV4b83E6fEA3S-icVHQoUZ7pCHc7R5p92iZs=` (`android.com`) | Google / Android Developers | unknown | 2026-12-19 | high | patterns/architecture |
| 7 | Vico's `compose-glance` module provides `CartesianChartImage`, which renders charts off-screen to static bitmaps for Glance `Image` (supporting `chart`, `model`, `contentDescription`, `modifier`, optional `size: DpSize`, optional `contentScale`), with no interactive features (no scrolling, zooming, or markers). | `https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQEy1luMyOL8HFxqkyi1P9rvjWrgkKtQ0xhfDVQa8gwgP9pWKjJ2tcdSAQFajbNeEtFY5EG0oaulrmU5p90eWjGB-MlZfmAfLfhQW0p8zeapTJYT6lYDptW6nNBVY7i_2abWqv8v89iuaLTFgcWrZb5LFme1P2lqSgVT0DunFGDpZIk=` (`patrykandpatrick.com`) | Patryk & Patrick | unknown | 2026-12-19 | high | ecosystem |
| 8 | The latest Vico release is `v3.4.0`, and `com.patrykandpatrick.vico:compose-glance:3.4.0` shares this version number. | `https://github.com/patrykandpatrick/vico/releases` (`github.com`) | GitHub (`patrykandpatrick/vico`) | unknown | 2026-12-19 | high | versions/compatibility |

---

## 3. Searched but Not Found
* **Official `developer.android.com` documentation of the ~45s `SessionWorker` timeout & Room `Flow` comparison:** Official Android docs retrieved in this run cover `GlanceStateDefinition` (DataStore) and `provideGlance` off-main-thread execution, but did not contain an explicit side-by-side comparison of Room `Flow` collection inside `provideContent` vs. `WorkManager`-triggered `updateAll()` or state the ~45s session timeout figure directly (that timing detail was sourced from `composables.com`).
* **Per-launcher compatibility matrix for Android 15 generated previews:** No empirical breakdown by specific launcher (e.g., Pixel Launcher vs. Samsung One UI Home vs. third-party launchers like Nova/Lawnchair) was returned showing real-world adoption percentages or launcher-specific bugs with `setWidgetPreviews`.
* **Exact Vico `compose-glance` transitive/bitmap limits:** Search snippets from Vico docs and GitHub did not expose the exact `minSdk` / Jetpack Glance dependency version in `3.4.0`'s POM/Gradle configuration or explicit maximum bitmap dimensions / `RemoteViews` binder size thresholds enforced by `CartesianChartImage`.
* **Publication dates:** Exact `pub_date` timestamps were not returned in the search result summaries and are recorded as `unknown`.
