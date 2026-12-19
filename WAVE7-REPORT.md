# WAVE7 REPORT — compact auto-clicker strip + pick-mode that never blocks + looping combos

**Goal (owner's three complaints):**
1. *"the panel ui/ux is still shitty big in the landscape, even in the portrait, its not like the ui of the typical autoclicker"* →
   rebuild the panel as a **compact, edge-docked strip** (a bubble when collapsed; a slim 3-row card in portrait; a **single
   horizontal toolbar row** in landscape) with only the run-critical controls on it.
2. *"when adding an action the panel covers/block the screen, how am i supposed to see where to click"* → **pick mode /
   recording / running** must get the strip + bubble + markers out of the way and leave the app visible.
3. *"make the recording play loops bro not just one time"* → recorded combos **loop by default**, legacy recordings are
   **migrated once** so they loop too, and the loop is a visible control.

**Status:** `:app:assembleDebug` **BUILD SUCCESSFUL, GRADLE_EXIT=0** — log `/home/node/whale/build/build-wave7.log`
(tail: `BUILD SUCCESSFUL in 7s` / `GRADLE_EXIT=0`).

**APK:** `/home/node/whale/build/app/build/outputs/apk/debug/app-debug.apk`
- sha256 `922c8f7e6691a1d9febc20b43d9228714d85f95d0ff44be7f7b7c4c088406c8b`
- `com.lcs.tapper` vc5 / vn1.0.4, minSdk 24 / targetSdk 35, debug-debuggable (unchanged).
- mirror copy: `/home/node/whale/dist/whale-clicker-v1.0.4-panel.apk`

Build command (mandatory wrapper; limits unchanged `-Xmx2560m` / `workers=2` / `parallel=false`):
```
cd /home/node/whale/build && flock /home/node/whale/.build.lock bash -c \
  'JAVA_HOME=/home/node/jdk21 ./gradlew :app:assembleDebug --console=plain > build-wave7.log 2>&1; \
   echo "GRADLE_EXIT=$?" >> build-wave7.log'
```

**Review mock:** `/home/node/whale/dist/panel-mock.html` (self-contained, no CDN/assets).
**Mock screenshots:** `/home/node/whale/ui/wave7-iter1-full.png` … `wave7-iter4-full.png`.

**No device was touched.** No adb, no install, no launch, no screencap, no input, no logcat — build + local-browser mock only.

---

## 1. Files changed (one line each)

| File | Change |
|---|---|
| `com/lcs/tapper/RootFloatService.java` | Panel replaced by a compact **strip** (`openPanel`/`buildStrip`/`addPlayRow`/`addIntervalRow`/`addIconRow`/`addStripLandscape`/`iconBtn`); new **⚙ sheet** (`openSheet`/`closeSheet`/`closeSheetToStrip`) holding all heavy controls + the new **Loop** control; new **⋯ More** menu (`openMore`); live counter (`counterText`/`updateCounter`/`counterTick` + `tapCount`/`runStartMs`/`loopPass`); bubble state badge + edge-dock (`updateBallState`, `showBall` rewrite); **pick mode** rewired (`enterPicker`/`cancelPick`/`setMarksHidden`, `finishPick`, `updatePickTip`); recording hides the UI (`startRecording`/`finishRecording`); `layoutPanel` rewritten for the strip; orientation rebuild (`rebuildPanel`, `relayoutOverlays`); `refreshInfo`/`updateSelectedSummary` now drive the strip **and** the sheet. Mirror copy in `dist/`. |
| `com/lcs/tapper/TapService.java` | Identical strip / sheet / pick / recording / bubble / counter changes, adapting the accessibility host (Ticket chip moved into the sheet header; picker touch uses `z.T` case 1). |
| `z/A.java` | On bubble drop, **snap to the nearest left/right edge** and persist `ballDockRight` + `ballY` in the `tap` prefs (both hosts). |
| `z/RunnableC0014o.java` | Tap worker publishes `loopPass` each cycle so the counter can show `2/5` (both the root and a11y workers). Only 2 added lines. |
| `dist/panel-mock.html` | Rewritten: bubble, portrait strip, landscape strip, pick mode, ⚙ sheet, mapping table, measurements. |
| `dist/whale-clicker-v1.0.4-panel.apk` | Built APK mirror (not source). |

**Not touched (per scope):** service lifecycle, notification, inject/ShellGuard, `OverlayBounds`, InputInjector/Humanizer,
the cert-gate neutralisation, `AndroidManifest.xml`, package id/signing, `ProfileCodec`, res/*. No `z/*` class renamed.
All strings are **English**.

---

## 2. The strip design + exact measurements

### 2.1 Collapsed = the bubble only
`showBall()` now builds a **FrameLayout** (still 60dp) = the existing circular avatar/text **plus a 16dp run-state badge**
tagged `ballBadge` at the top-right: **green `#12B76A` while running, grey `#9AA0A8` while idle** (`updateBallState()`
re-colours it on every `refreshInfo` / start / stop). It stays draggable; on drop `z/A` snaps it to the **nearest left/right
edge** and writes `ballDockRight` (boolean) + `ballY` (int) to the `tap` SharedPreferences; `showBall`/`layoutPanel` restore
the docked side + vertical position.

### 2.2 Expanded portrait strip — ≈248dp wide, 3 tight rows
Window: **`PANEL_MAX_W_DP = 248dp`** (was 330), clamped to `min(248dp, usableW−24dp)`; padding 4dp sides / 8dp top-bottom;
16dp radius; hairline `#E8ECF2`; white surface. Three 48dp rows separated by 6dp → **≈172dp tall**. Docks to the same side
as the bubble (`ballDockRight`), pinned just under the status bar.

| Row | Contents (all ≥48dp touch targets) |
|---|---|
| 1 | `▶`/`■` 48×48 (green start / red stop) · **live counter** `128× · 02:14 · ∞` (weight 1, ≈136dp, single-line + ellipsize) · `✕` 48×48 (collapse) |
| 2 | `−` 48 (interval −100 ms) · `500 ms` value chip (weight 1, ≈84dp) · `+` 48 (+100 ms) · `＋` 48 (accent, add-target → the type picker) |
| 3 | `⚙` `●` `◉` `⌫` `⋯` — five equal 48×48 icon buttons (weight 1 each, 240dp inner) |

### 2.3 Expanded landscape strip — ONE horizontal toolbar row
Same controls, one row: **`▶/■ | 128× · 02:14 · ∞ | − 500 ms + | ＋ | ● | ◉ | ⚙ | ✕`**.
Height **64dp** (48dp controls + 8dp top/bottom padding). Width **≈584dp**, capped at `PANEL_LAND_MAX_W_DP = 600dp`
and clamped to the usable width; **centred horizontally, pinned under the status bar**. Individual widths: play 48,
counter 112, minus 40, value 56, plus 40, add 48, record 48, marks 48, gear 48, close 48 (+4dp gaps).
**Overflow rule:** if the usable width is `< 600dp` the `●` and `◉` buttons are dropped from the row (still reachable from
`⋯`) so the row **never grows tall** and never clips.

### 2.4 The ⚙ settings sheet (all heavy controls, opened on demand)
`openSheet()` builds a centred card (≈`min(340dp, usableW−24dp)`) on a dim layer, wrapped in **one outer `ScrollView`**
(reusing `cardScroll` + `reclampCards`, so it can never exceed the screen and re-clamps on rotation). It contains the four
original sections unchanged in wording/behaviour: **Actions** (rows with tap-to-edit + red ✕ delete; `+ Add action` /
`Delete last` / `Clear`), **Speed & timing** (Speed + Count steppers, **new Loop stepper**, `Edit action…`), **Profiles**
(`Save` / `Profiles…` / `● Record combo` / `Record profile…`) and **Options** (collapsed by default: Show marks / Offset fix /
Watchdog / Injection / Close the clicker). The **Ticket** chip (accessibility host) now lives in the sheet header.
Sheet `✕` (and the dim backdrop) close it and restore the strip.

### 2.5 Icons
Plain Unicode glyphs from the system font only — `▶ ■ ✕ ＋ − ⚙ ● ◉ ⌫ ⋯ ◌` — no new dependencies, no XML layouts. Every
icon button carries a `contentDescription` (`"Settings"`, `"Record a combo"`, `"Show or hide markers"`, `"Delete the last
action"`, `"More"`, `"Decrease interval by 100 ms"`, `"Add a target"`, `"Collapse to the bubble"`, …) and the interval
value keeps its text label (`500 ms`, not a bare `+`).

### 2.6 Kept from WAVE6
`OverlayBounds` + clamping, the rotation re-layout, `cardScroll`/`reclampCards` are all kept. `layoutPanel` now measures the
strip (`min(design, usable−24)` width; height `min(measured, usable−24)`) and re-applies on every display change; on an
**orientation change** `relayoutOverlays` detects portrait↔landscape and **rebuilds** the strip (`rebuildPanel`) because the
two layouts differ (vice versa it just re-clamps).

---

## 3. Pick mode / recording / running never block the screen

### 3.1 Pick mode (`pendingType ≥ 0`)
`enterPicker(type)` now:
1. remembers whether the strip was open (`pickerHadPanel`) and **closes it**;
2. **hides the bubble** (`hideBallIcon` → alpha 0 + `FLAG_NOT_TOUCHABLE`);
3. **fades + de-touches the markers** (`setMarksHidden(true)`: `marksView` and every dot/line → alpha 0, and the dot
   windows get `FLAG_NOT_TOUCHABLE` via `updateViewLayout`) so they cannot swallow the tap;
4. adds a **fully transparent** (`0x00000000`, was a 27% black dim `0x44000000`) full-screen capture layer with **ONE slim
   hint chip** pinned near the top — the only interactive overlay element: *"Tap the target position · tap here to cancel"*
   (swipe: *"Swipe: tap the start point/end point · tap here to cancel"*). Tapping it **cancels**; the layer still records
   the target tap on release.

On the target tap, `finishPick` records the point, clears `pendingType`, then **restores the strip / bubble / markers exactly
as they were** and toasts. `cancelPick` restores everything too, and both guard against a broken overlay state.

### 3.2 Recording
`startRecording` now also closes the strip/sheet, hides the bubble and calls `setMarksHidden(true)`, and the capture layer
background is **transparent** (was `0x1A000000`) so the user sees the app they are recording; only the slim "Recording ·
N actions captured" status chip + Done/Cancel remain. `finishRecording` restores marks/bubble and re-opens the strip.

### 3.3 Running
`startTap` already `clearMarkViews()` + `setDotsTouchable(false)` (markers gone/非-touchable while a run is active) — kept.
The strip stays minimal (play/stop + counter); its `✕` collapses it to the bubble and the bubble is draggable, so a strip
that would cover the spot being tapped can be moved or folded away by the user at that moment. Every touchable overlay
window was audited: the only always-touchable overlays are the strip and the bubble (both dismissible), the pick/record
capture layers (transparent, transient), and the on-demand sheets/popups; the full-screen marks layers already carry
`FLAG_NOT_TOUCHABLE`.

---

## 4. Recorded combos LOOP (and the one-time migration)

- **Storage:** `rec_<name>` = `scale#loop#acts`. **New recordings write `loop = 0`** (`saveRecordProfile` in both hosts,
  was `1.0#1#` → now `1.0#0#`).
- **Player honours it:** the tap worker stops only when `loopTotal > 0 && pass >= loopTotal` (both workers, `z/RunnableC0014o`),
  so **`0` = run forever** and `N` = N cycles — consistent with the app's existing "count 0 = forever" convention.
- **Migration (once):** `migrateRecordingsOnce()` runs from `load()` in both hosts, guarded by the prefs flag
  `recLoopMigrated_v1`. For every `rec_*` it re-splits `scale#loop#acts` (limit 3, so the body is preserved verbatim) and, if
  the loop field parses to `1` (the legacy implicit "play once"), rewrites it to `0`. The action body is **never touched**
  (only the loop field), the parts array is only rewritten when there are ≥3 `#`-fields, and an unparsable loop field is left
  as-is — so `rec_Combo1` / `rec_Combo2` (which the owner's device has at `loop = 1`) become infinite, and no saved data is
  lost or corrupted. `ProfileCodec` still decodes the action blob (legacy 10/9/7/5-field variants tolerated).
- **Visible control:** a **`Loop (run cycles)`** stepper (`− ∞ +`, stepping `{0,1,2,3,5,10,20,50}`, `0`→`∞`) was added to the
  ⚙ sheet's Speed & timing section and is what a recorded combo's load sets (`loopTotal`). The strip **counter** shows the
  loop and the live cycle: `128× · 02:14 · ∞` (or `· 2/5` while a finite loop runs).

---

## 5. Old → new control mapping (no feature loss)

| Old panel control | New location |
|---|---|
| Title "Whale Clicker" + mode chip | ⚙ sheet header "Settings" + mode chip |
| Ticket chip (a11y host) | ⚙ sheet header (green Ticket chip) |
| ✕ collapse-to-ball | strip row-1 `✕` (portrait) / last `✕` (landscape) |
| Big Start/Stop | strip `▶`/`■` |
| Status line "● Running · N actions · ms" | **live counter** in the strip + the sheet status line |
| — *(new)* | strip `− 500 ms +` quick interval stepper |
| `+ Add action` (type picker) | strip `＋` (and the sheet's `+ Add action`) |
| `+ Add action` / `Delete last` / `Clear` | ⚙ sheet → **Actions** |
| Action list rows (tap=edit, ✕=delete) | ⚙ sheet → **Actions** rows (identical) |
| Speed `-100/+100` · Count `-1/+1` | ⚙ sheet → **Speed & timing** |
| — *(new)* | ⚙ sheet → **Loop (run cycles)** |
| `Edit action…` | ⚙ sheet → **Speed & timing** |
| `Save` / `Profiles…` | ⚙ sheet → **Profiles** |
| `● Record combo` | strip `●` (quick) **and** ⚙ sheet → **Profiles** |
| `Record profile…` | ⚙ sheet → **Profiles** |
| `Show marks ON/OFF` | strip `◉` (quick) **and** ⚙ sheet → **Options** |
| `Offset fix ON/OFF` · Watchdog · Injection · `Close the clicker` | ⚙ sheet → **Options** + `⋯` → "Close the clicker" |
| — *(new)* | strip `⌫` delete-last; `⋯` More (record / marks / delete / clear-all / close) |

---

## 6. Verification

1. **`:app:assembleDebug` green** — `build-wave7.log` shows `BUILD SUCCESSFUL in 7s` and `GRADLE_EXIT=0`.
2. **Static proof (grep):**
   - strip width small + landscape single row: `PANEL_MAX_W_DP = 248f`, `PANEL_LAND_MAX_W_DP = 600f`; `strip.setOrientation(0)` +
     `addStripLandscape(strip, b)` in both hosts.
   - pick mode hides panel + markers + bubble: `pickerHadPanel = (this.panel != null)`, `hideBallIcon()`,
     `setMarksHidden(true)`, capture layer `setBackgroundColor(0)` — both hosts.
   - loop default = 0/infinite: `"1.0#0#"` in both `saveRecordProfile`s; worker guard `loopTotal > 0 && pass >= loopTotal`;
     migration `migrateRecordingsOnce()` + flag `recLoopMigrated_v1` in both hosts.
   - sheet still exposes every old control: `openSheet` calls `buildActionsSection/SpeedSection/ProfilesSection/OptionsSection(body)`;
     no `tv("Whale Clicker", 17.0f` remains (title moved to the sheet); `reflowPanelBody` has no call sites.
   - bubble: `setTag("ballBadge")` + `ballDockRight` writes in `z/A`.
3. **Mock self-contained + matches the Java:** the mock has no `http(s)://`, `src=`, `@import` or `url(` and every label is
   grep-identical to the code (`Loop (run cycles)`, `500 ms`, `128× · 02:14 · ∞`, `Tap the target position · tap here to
   cancel`, `+ Add action`, `Delete last`, `Clear`, `Edit action…`, `Profiles…`, `● Record combo`, `Record profile…`,
   `Show marks ON`, `Offset fix ON`, `Watchdog:`, `Injection:`, `Close the clicker`).
4. **Rendered headlessly** (Chromium via `:8093` serving `/home/node/whale/dist`) and reviewed with a vision pass; DOM
   inspection confirms: portrait strip `= 248px` wide with **3 rows**, row 3 = **5** icons (`⚙ ● ◉ ⌫ ⋯`); landscape strip
   **64px** tall with **10** items in order; counter 112px and on a single line.

### Visual iterations (and what was fixed)
| Iter | Screenshot | Fixes |
|---|---|---|
| 1 | `ui/wave7-iter1-full.png` | First render. Found: portrait row-1 play button was **green** while the mock was in the running state (should be red ■); the settings sheet was **clipped** at the bottom (Loop row cut off); the landscape counter was too narrow and **wrapped to two lines**. |
| 2 | `ui/wave7-iter2-full.png` | Portrait running button → red stop; sheet `max-height` removed (full content, Loop + Options visible, nothing clipped); pick-mode app background forced **bright white** so it reads as undimmed; removed a stray wrapper div in the landscape row. Verified: pick frame undimmed with ONE hint chip and no markers; sheet complete. |
| 3 | `ui/wave7-iter3-full.png` | Measured the landscape row at ≈598–634px — wider than my 568 estimate — so the **600dp cap** and the overflow threshold were re-set to **600dp** (drop `●`/`◉` into `⋯` below that); mock spacing model corrected (removed a stray flex `gap`). |
| 4 | `ui/wave7-iter4-full.png` | Final: landscape strip **64px** tall, **598px** wide (fits the 600 cap), counter `128× · 02:14 · ∞` on **one line**, all 10 items visible, nothing clipped. Portrait and sheet unchanged and correct. |

---

## 7. What remains UNVERIFIED (no device — build + mock only)

- **Nothing was run on a device.** No adb, install, launch, screencap, input or logcat. All runtime behaviour below is
  reasoned from code and a browser mock only.
- Whether the strip's touches land where intended and **pass through** correctly (that the transparent pick/record capture
  layer records the target coordinate and that the faded, `FLAG_NOT_TOUCHABLE` markers truly let the tap through) — compiled
  and reasoned, not observed.
- That `measureHeight()` returns the exact runtime strip height (so the landscape strip is really 64dp and the portrait strip
  ~172dp) — standard measurement maths, not measured on a device.
- The live counter ticking and its format at runtime (`tapCount` increments in `exec`, `counterTick` every 500ms) —
  code-verified only.
- The one-time recording migration against the owner's **real** prefs (`rec_Combo1`/`rec_Combo2`) — the tolerant split/parse
  logic is unit-reasoned, not executed against the device file.
- Bubble edge-snap + dock persistence across app restarts, and the portrait↔landscape **strip rebuild** on a real rotation
  (`onConfigurationChanged` / `DisplayListener` firing for our Service and `updateViewLayout`/`addView` behaving without a
  race) — compiled, not observed.
- The `⋯` More menu and the ⚙ sheet interactions on a real overlay window (touch arbitration between the strip, the sheet and
  the underlying app).
- The `OverlayBounds`-derived usable width on a given ROM (used for the landscape overflow decision at `600dp`).
