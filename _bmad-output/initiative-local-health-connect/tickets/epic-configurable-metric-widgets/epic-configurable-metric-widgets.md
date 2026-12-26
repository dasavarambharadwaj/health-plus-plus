---
id: 15
slug: epic-configurable-metric-widgets
title: Configurable Multi-Size Home Screen Widgets (1, 2, 3, 4, 6, 8, 10 Metrics)
status: done
created: "2026-12-26"
updated: "2026-12-26"
---

# Epic 15 — Configurable Multi-Size Home Screen Widgets

## Problem & Goal
Replace the 3 rigid widgets with **7 distinct, reconfigurable home-screen widgets** — one for each metric count (**1, 2, 3, 4, 6, 8, and 10 metrics**) — all matching the app's clean Material 3 Expressive rounded tile design.
- **Long-press → Configure (Settings):** Every widget declares `android:widgetFeatures="reconfigurable"` and `android:configure=".widgets.WidgetConfigActivity"`.
- **Full metric picker:** Users can pick any metric from the full catalog (`Steps`, `Distance`, `Active burn`, `Total burn`, `Intensity`, `Floors`, `Sleep`, `Sleep score`, `Readiness`, `Cardio load`, `Biological age`, `Heart Rate`, `Resting HR`, `HRV`, `SpO2`, `Skin Temp`, and all remaining Health Connect types).
- **Per-widget persistence:** Selected metric keys are stored per `appWidgetId` in `SharedPreferences` (`widget_metric_prefs`), zero Room schema migration.
- **Proper launcher rendering on OneUI/Android:** Replace `@android:layout/simple_list_item_1` with a real rounded `@layout/widget_loading` layout and proper Glance container styling with `GlanceTheme.colors` (Light / Dark / Material You).
- **Strict scope:** Do NOT modify Overview, Explore, You, or Navigation screens.

## Binding Invariants
- `INV-1`: Zero network permissions or outbound calls.
- `INV-2`: Read-only Health Connect access.
- `INV-3`: Transparent on-device scores (no hidden black-box claims).
- `INV-4`: Strict permission gating for every metric rendered on widgets.

## Implementation Notes / Gotchas
- **Glance `Row` width bug fixed:** Pairing `GlanceModifier.defaultWeight().fillMaxSize()` inside a horizontal `Row` caused `fillMaxSize()` to override `defaultWeight()` with `match_parent` width, pushing columns 2+ off-screen so only the first metric (`Steps`) showed up. Always use `GlanceModifier.defaultWeight().fillMaxHeight()` on equal-width `Row` children.
- `WidgetMetricPrefs.saveSelectedKeys` uses synchronous `.commit()` so immediate widget updates always read the newly saved selection.
- **Visual Upgrade (Bitmap Canvas Engine):** Replaced flat grey RemoteViews text boxes with `WidgetBitmapRenderer` (per `DESIGN.md` off-screen bitmap architecture): renders pixel-perfect, size-adaptive, category-colored tiles with custom vector icons, rounded goal progress bars (target vs achieved), radial score ring gauges (`Readiness`, `Sleep score`), segmented strain bars (`Cardio load`), sleep duration bar (`Sleep`), and pulse/spark bars (`HR`, `HRV`, `RHR`, `SpO2`), honoring Light / Dark / AMOLED mode.

## Widget Roster
| Widget | Metrics | Grid | Layout |
|--------|---------|------|--------|
| `MetricWidget1` | 1 | `2×1` | Single hero tile |
| `MetricWidget2` | 2 | `2×2` | 1 row × 2 cols |
| `MetricWidget3` | 3 | `4×1` | 1 row × 3 cols |
| `MetricWidget4` | 4 | `4×2` | 2 rows × 2 cols |
| `MetricWidget6` | 6 | `4×3` | 3 rows × 2 cols |
| `MetricWidget8` | 8 | `4×4` | 4 rows × 2 cols |
| `MetricWidget10` | 10 | `4×5` | 5 rows × 2 cols |
