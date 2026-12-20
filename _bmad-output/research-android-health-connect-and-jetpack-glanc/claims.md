---
topic: Android Health Connect and Jetpack Glance
type: technical
decision: Verify Health Connect API, permission, sideloading, and Jetpack Glance widget constraints before UX design and Architecture for a 100% local Android app.
preset: standard
created: 2026-12-19T05:35
---

- (decision) Approved plan: technical/explore, breadth-first (3 dimensions), standard preset (subagents=3, max_sources_per_round=8, max_depth=2, validation=normal, red_team=off).
- (source) Dim 1-3 Round 1+2 & Verification: Android Developers (Health Connect, Glance, Manifest, Developer Verification), MVN Repository, Android Developers Blog, Android Authority, ProAndroidDev, Composables, Google IssueTracker, Vico GitHub/Docs, GrapheneOS Forum, DontKillMyApp (21 cited sources).
- (claim) ref=[1] status=verified class=versions/compatibility pub=2025-10 — androidx.health.connect:connect-client latest stable is 1.1.0 (compileSdk 36, AGP 8.9.1+) with 1.2.0-alpha06 released 2026-08-26.
- (claim) ref=[6] status=verified class=versions/compatibility pub=2026-08 — androidx.glance:glance-appwidget and glance-material3 reached stable 1.2.0 on 2026-08-26, with 1.3.0-alpha02 in alpha.
- (claim) ref=[2] status=verified class=versions/compatibility pub=2026-12 — Health Connect is an OS module on Android 14+ and a Play Store APK on Android 9-13; client SDK supports minSdk 26.
- (claim) ref=[8] status=unverified class=permissions/policy pub=2026-12 — Background reads require READ_HEALTH_DATA_IN_BACKGROUND and runtime HealthConnectFeatures.getFeatureStatus check.
- (claim) ref=[9] status=verified class=permissions/policy pub=2026-12 — Without READ_HEALTH_DATA_HISTORY, Health Connect blocks reads >30 days before first grant and resets the baseline on uninstall.
- (claim) ref=[10] status=verified class=limits pub=2026-12 — Changes API tokens expire after 30 days, and DeletionChange returns only recordId without type.
- (claim) ref=[11] status=unverified class=limits pub=2026-12 — Health Connect enforces dynamic periodic and daily quotas with stricter limits for background reads than foreground reads.
- (claim) ref=[12] status=unverified class=permissions/policy pub=2026-12 — Health Connect requires <queries> for com.google.android.apps.healthdata plus exported ACTION_SHOW_PERMISSIONS_RATIONALE (<=13) and VIEW_PERMISSION_USAGE + HEALTH_PERMISSIONS (14+).
- (claim) ref=[13] status=unverified class=permissions/policy pub=2026-09 — Android Developer Verification (Sept 30 2026 pilot, 2027+ global) requires registering package+signing key for non-Play APKs (5 or free 20-50 device Limited Distribution tier), else users need Developer Options + 24h Advanced Flow.
- (claim) ref=[17] status=unverified class=patterns/architecture pub=2026-12 — Glance compiles to RemoteViews with no Compose Canvas/animations, 30m updatePeriodMillis floor (15m via WorkManager), and bitmap memory caps throwing IllegalArgumentException on modern Android.
- (claim) ref=[18] status=unverified class=patterns/architecture pub=2026-12 — provideGlance runs inside SessionWorker (~45s active window); use one-shot snapshot reads + explicit updateAll() rather than continuous Room Flow collection.
- (claim) ref=[20] status=verified class=ecosystem pub=2026-12 — Vico 3.4.0 ships compose-glance (CartesianChartImage & PieChartImage) rendering static bitmaps for Glance widgets.
- (claim) ref=[21] status=unverified class=patterns/architecture pub=2026-12 — Aggressive OEM battery savers (Samsung, Xiaomi, OnePlus, Huawei) terminate WorkManager and widget updates unless user exempts the app.
- (event) Synthesis complete: 6 verified, 7 unverified claims; report assembled and staleness computed.
- (event) Semantic citation audit fixes applied: split merged Appendix URLs into [1]-[29], fixed [13]/[17] pub_date to unknown, aligned confidence qualifiers in Recommendations, and clarified ECM caveat.
