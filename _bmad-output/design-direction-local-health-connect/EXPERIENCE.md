---
name: health ++ — Stage 2 Experience Contract (EXPERIENCE.md)
status: locked-with-v2-refinements
updated: "2026-12-26"
sources:
  - DESIGN.md
  - ../initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/metric-rule-catalog.md
  - health-pp-epic2-studio.html
  - health-pp-epic2-v2-refinements.html
---

# health ++ — Experience & Screen Contract (Stage 2)

> Grounded in **33 approved Epic 2 rules**, **`INV-1`** (zero network), **`INV-2`** (read-only Health Connect), **`INV-3`** (open citations, non-diagnostic framing, zero black-box scores), and **`INV-4`** (progressive permission resilience).

## 1. Locked Navigation & Global Shell

- **Root Tabs (`E03`):** `Today` · `Explore` · `You`
- **Refresh:** Pull-to-refresh on `Today` and `Explore` (no `Sync` pill).
- **Theme Hook (`E10` → `E03`):** Dynamic wallpaper default, static seeds (`M3E`, `Sage`, `Ocean`, `Terracotta`, `Lilac`), surface modes (`Dark`, `AMOLED #000000`, `Light`).
- **Evidence Disclosure (`E07` Shared → `E08`, `E09`):** Every derived value shows a quiet **`ⓘ [Institution Year]`** pill (V1). Tapping opens a `ModalBottomSheet` containing:
  1. Non-diagnostic summary sentence (exact `metric-rule-catalog.md` template)
  2. `BaselineWindow` & formula inputs
  3. Wearable/measurement caveats (e.g., ~62% PSG sleep staging, BIA hydration, `HRmax ±10–11 bpm`)
  4. `InstitutionalCitation` list (title, org, year, DOI URL — opens externally only on tap, zero app network calls).

## 2. Screen-by-Screen Locked Contracts

### Screen 1 — `Today` (`E03` Story `3.3` · **Locked V1**)
- **Layout:** Equal-width 7-day Date Ribbon (`S 19`..`F 25`) + fixed `4×6` M3E Focus Grid (`metric box large` `3×2` + `metric box small` `1×2`) + `Today's Track` vertical spine.
- **Fallback Rule (`E03-REQ-13`):** When a pinned metric has no record on the selected date, display the latest cached reading with a subtle date badge (e.g., `Dec 22 · 3d ago`) instead of `—`.
- **Historical Browse:** Tapping any prior day in the ribbon (or expanding calendar picker) switches `Today` and `Today's Track` to that date with a clear `Back to Today` affordance.
- **Catalog (`E03-REQ-12`):** `Edit focus` picker exposes all 42 Health Connect record types with human-readable titles.
- **Denied State (`INV-4`):** Denied tiles render isolated dashed `Grant access` slot without hiding granted tiles.

### Screen 2 — `Explore` Hub (`E07` · **V1 Vibrant Upgrade**)
- **Layout:** Editorial Lens Stack of vibrant category-tinted cards — **Sleep**, **Recovery & Cardio**, **Workouts & Load**, **Body & Clinical Vitals** — plus a muted **Opt-In Vault** card (Cycle, Nutrition, FHIR) collapsed by default.
- **Rich Visual Data Per Card (Upgraded per Author Note):**
  - *Sleep:* hero duration, efficiency pill, **live stage ribbon** (`Light/Deep/REM/Awake`), `SRI` badge.
  - *Recovery & Cardio:* `3/4 in range` unweighted count, **4 micro-signal pills** (`HRV`, `RHR`, `Temp`, `Resp`) + inline `VO2max` chip.
  - *Workouts & Load:* `172 eq. min` WHO MVPA ring/bar, **7d volume sparkline**, `2/2 strength` pips, next planned session chip.
  - *Body & Clinical:* **mini segmented BP bar**, `SpO2` gauge badge, **7d weight sparkline**, CGM/Glucose status chip.
- **Search:** Top search button opens full 42-type searchable catalog (never shows Kotlin `*Record` names).

### Screen 3 — `Sleep, Recovery & Cardio` (`E07` · **Locked V4**)
- **Layout:** Stacked shared-time-axis overnight **Hypnogram** + **HR curve** + **HRV samples** waterfall, followed by compact baseline band cards for `Skin Temp` (site-locked `WRIST` vs `FINGER`), `Resp Rate`, `Windred SRI` (`[-100, 100]` + midpoint/bed/wake SD), `Mindfulness 7d`, `VO2max` (`FRIEND 2022`), and `Tanaka HRmax`.
- **Zero Vendor Scores:** Never render a 0–100 Sleep Score, Readiness Score, or Fitness Age.

### Screen 4 — `Workouts, Routes & Planned` (`E08` · **V1 Adaptive by Workout Type**)
- **Core Rule (Author Note):** **Never use one rigid template for all 61 exercise types.** Inspect recorded fields for each session and assemble only the modules that have real data:
  - **GPS Route Card (Offline Vector SVG, zero map tiles):** Render **only** when `ExerciseRoute` exists and `READ_EXERCISE_ROUTES` is granted.
  - **Pace / Speed / Distance Strip:** Render for outdoor/indoor locomotion (Run, Walk, Cycle, Hike, Swim).
  - **Power / Cadence Chart:** Render **only** when `PowerRecord` / `CyclingPedalingCadenceRecord` / `StepsCadenceRecord` samples exist.
  - **HR & `%HRR` Zone Bars:** Render when `HeartRateRecord` exists; automatically label `%HRR` (Karvonen) vs `%HRmax` fallback when `HRrest` is unavailable.
  - **Strength / Sets / Volume Block:** Render for resistance/strength sessions (duration, `sRPE`, sets/reps/exercise segments if recorded, WHO `2/2 strength days` pips).
  - **Mindfulness / Yoga / Mobility Card:** Calm duration, gentle HR curve (if recorded), `sRPE` (if present) — zero pace/speed clutter.
  - **Weekly Trend (Uncoupled):** `7d vs prior 4w avg` bars with dashed baseline line (zero coupled ACWR risk label).
  - **Planned Session (`PlannedExerciseSession`):** Dashed hollow block cards showing scheduled steps/target HR zone.

### Screen 5 — `Body & Clinical Vitals` (`E09` · **Visual Redesign — Minimal Text**)
- **Core Rule (Author Note):** Replace text-heavy cards with **clean, bold, low-text visuals**. Zero explanatory sentences inside metric cards — push caveats and formulas into the `ⓘ` Citation Sheet.
- **Required Visual Primitives (see `health-pp-epic2-v2-refinements.html`):**
  - *BP (`AHA/ACC 2025`):* Hero `118/76` + **colored 4-segment pill bar** with glowing marker dot + 1-word label (`Normal ref`). Urgent high-contrast banner appears **only** when `>180/120`.
  - *SpO2 (`WHO`):* Radial semicircular **arc gauge** (`97%`) + colored threshold notch (`95%`).
  - *Weight / Lean / Bone / Water:* Large crisp number + **smooth area sparkline** + delta pill (`-0.7 kg`).
  - *BMI (`WHO/CDC`) & Body Fat (`Gallagher 2000`):* Compact **dot-on-gradient-scale** track (`22.5` · `18.4%`) with icon.
  - *BMR (`Mifflin–St Jeor`):* Side-by-side tiny dual bar (`HC 1,685` vs `Est 1,704`).
  - *CGM Time-in-Range (`ADA 2026`):* Tall vertical **rounded stacked bar** (`>180` / `70–180` / `<70`) with clean nested `<54` / `>250` pill dots + `CV 31%`.
  - *Body Temp (`Geneva 2019`):* Site icon (`Oral`) + thermometer pill gauge (`36.6°C`).
  - *Opt-In Vault (Cycle 7, Nutrition, FHIR 12):* Collapsed sleek toggle strip at bottom; zero clutter until enabled.

### Screen 6 — `You` Hub (`E10` · **V2 Interactive Dashboard**)
- **Layout:** Zero-network & read-only shield card → **2-up Permission Coverage Ring (`28/42`) + Source Device Chips** → **Interactive Theme Swatches** (`M3E`, `Sage`, `Ocean`, `Terra`, `Lilac`) + `Dynamic` / `AMOLED #000` / `Light` switches → **Optional Profile (`age`, `sex`, `measuredHrMax`, `diabetesContext`)** updating a live **Rule Coverage Ring (`30/33` → `33/33`)** → **Local Routine Targets** (`Steps`, `Bedtime`, `Strength d/wk`) steppers wired to `Today's Track` → **Offline JSON / CSV Export** button opening preview/SAF picker.

### Screen 7 — `Glance Widgets` (`E04`–`E06` · **Locked V1**)
- **`2×2`:** Activity Steps tile (5k–7k bar) · Recovery unweighted tile (`3/4 in range`, zero score).
- **`4×2`:** 4-tile M3E Focus Strip (`MVPA 7d`, `Sleep`, `HRV`, isolated `Grant` tile when denied).
- **`4×3`:** Mini `Today's Track` spine (`Sleep`, `Run %HRR`, dashed `Planned Mobility`) with tap-to-refresh `WorkManager` trigger.

### Screen 8 — `Citations, Baselines & States` (`E07` Shared · **Locked V1**)
- **Default:** Quiet `ⓘ [Org Year]` pill.
- **On Tap:** Full bottom sheet (`Evidence & Reference`) with non-diagnostic copy, baseline window, formula, caveats, DOI links.
- **Edge States:**
  - `insufficient_baseline`: Raw value + progress bar (`9 / 14 nights`) until `minSamples` reached.
  - `DENIED`: Dashed card + `Grant access` + `HC Settings`.
  - `UNAVAILABLE`: Muted read-only note excluded from runtime permission launcher.
  - `Urgent Notice`: High-contrast banner **only** when triggered (`BP >180/120`, `SpO2 <90%`, `Glucose <54`, `Temp ≥38.0°C`).
