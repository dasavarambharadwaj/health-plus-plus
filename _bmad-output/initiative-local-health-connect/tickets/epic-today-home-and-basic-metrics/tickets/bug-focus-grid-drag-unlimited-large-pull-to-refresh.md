---
id: bug-focus-grid-drag-unlimited-large-pull-to-refresh
type: bug
title: "Allow drag-and-drop 4x6 grid editing, unlimited large metric boxes, 3+ pages, and pull-to-refresh sync"
parent: epic-today-home-and-basic-metrics
status: done
priority: high
invariants: [INV-1, INV-2, INV-3, INV-4]
created: "2026-12-25"
---

# Bug: Focus grid edit mode, box limits, page overflow, and sync UX

## Summary

On the Google Health M3E `Today` screen, four issues prevent users from freely organizing their Health Connect dashboard:

1. **No drag-and-drop in Edit mode:** Users cannot drag and rearrange boxes inside the **4×6 grid** (`4` cols × `6` rows = `24` cells per page).
2. **Arbitrary limit on `metric box large`:** Only 2 large boxes (`3×2`) were allowed and locked to the top row of Page 1. Users must be able to add **any number** of **`metric box large` (`3×2`)** and **`metric box small` (`1×2`)** boxes and place them freely on any page.
3. **No 3rd+ page overflow:** Adding more metric boxes than fit in 2 pages must automatically overflow onto Page 3, Page 4, etc.
4. **Redundant `Sync` pill button:** Remove the `Sync` button from the quick strip and replace it with **pull-to-refresh** (drag from top to bottom on the `Today` screen to trigger sync).

## Locked Terminology

- **`metric box small`:** `1×2` tile (`1` row tall × `2` grid cols wide, `62dp` tall).
- **`metric box large`:** `3×2` card (`3` rows tall × `2` grid cols wide, `204dp` tall).
- **Grid:** Fixed **`4×6`** (`4` cols × `6` rows) per page (`417dp` locked height across all pages).

## Acceptance Criteria

- [x] In Edit mode, any `metric box small` or `metric box large` can be dragged and moved/swapped anywhere inside the active **4×6** grid, removed via `×`, or moved between pages (`← Page` / `Page →` / `+ Page`).
- [x] Zero cap on the number of `metric box large` boxes selectable; all 6 large cards and all 12 small tiles can be added simultaneously.
- [x] Overflow beyond 2 pages automatically creates Page 3+ with matching pager dots and locked `417dp` height.
- [x] Layout persists across app restarts in `app_state.db` (`pinned_slots`) without breaking legacy rows or requiring a destructive migration.
- [x] `Sync` button is removed from the quick row (leaving `Explore` and `Sources`); dragging top-to-bottom (`PullToRefreshBox`) triggers a real Health Connect sync and local reload.
- [x] All Compose/unit tests pass and the updated debug APK is installed and launched on the connected device.
