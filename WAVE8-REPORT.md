# WAVE8 REPORT — compact auto-clicker toolbar in BOTH orientations (design-polish pass)

**Owner complaint this pass addresses:** *"the panel is still shitty big in the landscape, even in the portrait, it's not
like the UI of the typical autoclicker."* Two visual reviews of the WAVE7 mock then produced an 8-item punch list. This
pass fixes all eight, on top of WAVE7 (no rewrite).

**Status:** `:app:assembleDebug` **BUILD SUCCESSFUL, GRADLE_EXIT=0** — log `/home/node/whale/build/build-wave8.log`
(tail: `BUILD SUCCESSFUL in 7s` / `GRADLE_EXIT=0`).

**APK:** `/home/node/whale/build/app/build/outputs/apk/debug/app-debug.apk`
- sha256 `cb0b53afaa726e0cc532831220a08bf15056739eddac7476851144d017b62a8d`
- mirror: `/home/node/whale/dist/whale-clicker-v1.0.4-toolbar.apk`
- `com.lcs.tapper` vc5 / vn1.0.4, minSdk 24 / targetSdk 35, debug-debuggable (unchanged).

Build command (mandatory wrapper; limits unchanged `-Xmx2560m` / `workers=2` / `parallel=false`):
```
cd /home/node/whale/build && flock /home/node/whale/.build.lock bash -c \
  'JAVA_HOME=/home/node/jdk21 ./gradlew :app:assembleDebug --console=plain > build-wave8.log 2>&1; \
   echo "GRADLE_EXIT=$?" >> build-wave8.log'
```

**Review mock:** `/home/node/whale/dist/panel-mock.html` (self-contained, no CDN/assets).
**Mock screenshots:** `/home/node/whale/ui/wave8-iter1-full.png`, `/home/node/whale/ui/wave8-iter2-full.png`.

**No device was touched.** No adb, no install, no launch, no screencap, no input, no logcat — build + local-browser mock only.

---

## 1. Files changed (one line each)

| File | Change |
|---|---|
| `com/lcs/tapper/RootFloatService.java` | Portrait strip rebuilt as **TWO rows** (`buildStrip`); `addPlayRow` now always ends with the neutral collapse ✕; `addIntervalRow` gained the shared trailing-icon tail via new `addTrailingIcons` + `stripContentFits`; `addIconRow` **deleted**; `addStripLandscape` is now just the two shared groups; constants `PANEL_MAX_W_DP 248→280`, `PANEL_LAND_MAX_W_DP 600→500`; `stripMarksBtn` field + all refs removed; `openMore` is now the overflow surface (Add + Settings… + Record + markers + Close, no deletion); sheet header ✕ → neutral; `showBall`/`updateBallState`/`updateCounter` carry a **3dp state ring + glyph/count** (badge dot + glow gone) with new `ballLabelText`/`ballRing`. |
| `com/lcs/tapper/TapService.java` | Identical mirror of every change above (accessibility host). |
| `dist/panel-mock.html` | Rewritten for WAVE8: 5 frames + an overflow demo, consistent back/home/recents chrome, usable-area proof, parity table, new geometry. |
| `dist/whale-clicker-v1.0.4-toolbar.apk` | Built APK mirror (not source). |

**Not touched (per scope):** service lifecycle, notification, `InputInjector`/`Humanizer`, `ShellGuard`, `OverlayBounds`
clamping, the rotation re-layout (`relayoutOverlays`/`rebuildPanel`), pick mode (`enterPicker`/`cancelPick`/`finishPick`),
the recording loop (`"1.0#0#"` default + `recLoopMigrated_v1`), `AndroidManifest.xml`, package id/signing, `ProfileCodec`,
`res/*`, the intentionally-disabled cert gate. No `z/*` class renamed. All strings English.

---

## 2. Geometry — before → after, with the arithmetic

### 2.1 Portrait strip: a 3-row card → a 2-row toolbar

| | Before (WAVE7) | After (WAVE8) |
|---|---|---|
| Width | 248dp | **280dp** |
| Side padding | 4dp | **8dp** |
| Rows | 3 × 48dp + 6dp gaps | **2 × 48dp + 6dp gap** |
| **Total height** | **~172dp** | **118dp** |
| Row 3 | `⚙ ● ◉ ⌫ ⋯` (5×48 = 240dp in a 232dp box — **overflowed its own box**) | **removed** (controls moved to the ⚙ sheet / ⋯) |

**Arithmetic (content = 280 − 2×8 = 264dp):**
- Row 1 = `48 (▶/■) + 4 + counter(160, weight 1) + 4 + 48 (✕)` = **264 ✓** (`counter = 264 − 104`)
- Row 2 = `48 (−) + 4 + 56 (500 ms) + 4 + 48 (+) + 4 + 48 (＋) + 4 + 48 (⚙)` = **264 ✓** (`value = 264 − 208`)
- Height = `8 + 48 + 6 + 48 + 8` = **118dp ✓** (≤ 130; was ~172; row 3 is gone)

**Punch-list item 2 is resolved by construction:** the old row-3 defect was 5×48 = 240dp of buttons in a 232dp box. Row 3 no
longer exists; the two surviving rows provably fit (264 of 264) with every control a full 48dp touch target. The value chip
is content, not a target, so it may take the weighted remainder.

### 2.2 Landscape strip: one thin toolbar row (unchanged idea, now control-complete)

- Height = `8 + 48 + 8` = **64dp** (a toolbar, not a panel).
- Content = `48 (▶/■) + 4 + 112 (counter) + 4 + 48 (✕) + 4 + 48 (−) + 4 + 56 (500 ms) + 4 + 48 (+) + 4 + 48 (＋) + 4 + 48 (⚙)`
  = **484dp**; window = 484 + 16 padding = **500dp**, capped at `PANEL_LAND_MAX_W_DP = 500` and clamped to the usable width,
  centred under the status bar.
- Portraits/landscapes are clamped to `min(design, usableW − 24dp)` and to the usable height, exactly as before.

---

## 3. Control parity — identical set, identical order

Portrait is laid out as two rows; read row 1 left→right then row 2 left→right. Landscape is the **same sequence
flattened** onto one row. There is no landscape-only control and no portrait-only control.

| # | Control | Portrait slot | Landscape slot | Role / colour |
|---|---|---|---|---|
| 1 | `▶` / `■` | row 1 · 1 | row · 1 | start (green) / **stop (red, the only red on the strip)** |
| 2 | live counter | row 1 · 2 | row · 2 | `128× · 02:14 · ∞` |
| 3 | `✕` collapse | row 1 · 3 | row · 3 | **neutral grey** → back to the bubble |
| 4 | `−` interval | row 2 · 1 | row · 4 | −100 ms |
| 5 | interval value | row 2 · 2 | row · 5 | `500 ms` |
| 6 | `+` interval | row 2 · 3 | row · 6 | +100 ms |
| 7 | `＋` add target | row 2 · 4 | row · 7 | accent blue, opens the type picker |
| 8 | `⚙` settings | row 2 · 5 | row · 8 | opens the ⚙ sheet |
| 9 | `⋯` More *(overflow only)* | replaces 7+8 when content < 264dp | replaces 7+8 when content < 484dp | Add target / Settings… / Record / markers / Close |

Evidence from the code: both `buildStrip(false,…)` and `buildStrip(true,…)` call the **same** `addPlayRow` + `addIntervalRow`
(→ `addTrailingIcons`), in that order; `addIconRow` no longer exists. So the two orientations cannot drift apart.

**Nothing becomes unreachable:** the primary controls (1–6) are never overflowed; only slots 7–8 fold into a single `⋯`,
and `openMore()` re-exposes **Add target**, **Settings…**, **Record a combo**, **markers**, and **Close the clicker**
(deletion deliberately lives only in the ⚙ sheet). The overflow rule is the *same* in both orientations (`stripContentFits`),
so there is no "landscape loses a control" case any more.

---

## 4. Colour & glyph semantics (punch list items 3–5)

**One meaning per colour:**
- **Red = destructive / irreversible.** The solid **Stop** `■` is the only red on the strip. **Deletion is red and lives
  only inside the ⚙ sheet** (`Delete last` / `Clear` / the per-row `✕`), where it belongs.
- **Collapse `✕` is neutral** (`P_TXT` glyph on the neutral chip, no pink `#FDE8E8` fill) in **both** orientations. The
  ⚙-sheet header ✕ ("Close settings", also reversible) was changed from pink/red to the same neutral chip.
- **Accent `#1A62FF` = primary/add**; **green `#12B76A` = running/start**.
- The three competing reds from WAVE7 (solid Stop, pink ✕ collapse, red ⌫ delete glyph) are gone: the delete glyph left the
  strip entirely and the collapse ✕ is neutral.

**Glyphs — every one labelled, mystery dots dropped:** the strip is now `▶ ■ ✕ − + ＋ ⚙ ⋯` only. Each carries a matching
`contentDescription` (`Start`/`Stop`, `Collapse to the bubble`, `Decrease interval by 100 ms`, `Increase interval by 100 ms`,
`Add a target`, `Settings`, `More`). The ambiguous pair `•` (record, purple) and `◉`/`◌` (marks, accent) was **removed from
the strip** — they were unlabelled and are now reached, fully labelled, from the ⚙ sheet (Profiles → `● Record combo`,
Options → `Show marks ON/OFF`) and from `⋯`.

---

## 5. The bubble (punch list item 6)

- **State is the ring, not a badge dot.** `showBall` builds the 60dp circle and overlays a transparent `View` tagged
  `ballRing` whose background is `ballRing()` — an **OVAL with a 3dp stroke**, **green `#12B76A` while running / grey `#9AA0A8`
  when idle**. The old 16dp `ballBadge` dot is gone.
- **No glow.** The flat blue circle only; nothing sets elevation/shadow. In the mock the old `box-shadow` halo is removed.
- **Legible inner glyph:** the centre is a bold white TextView tagged `ballLabel` showing the run glyph **plus the live tap
  count** — `▶ 0` idle / `■ 128` running — at 15sp (was a 18sp "Tap" that read as a speck under the badge). `updateCounter()`
  and `updateBallState()` both refresh it, so the count ticks live.

---

## 6. The mock (punch list items 7–8)

`dist/panel-mock.html` was rewritten so the mock proves the design instead of contradicting it:

- **All five frames render their content.** No blank rectangles: the earlier blank/clipped second-row frames were replaced
  by explicitly-sized device frames, and the hairline is drawn with `outline` (not `border`) so the strip's measured box is
  exactly 280×118 (portrait) / 500×64 (landscape) — matching the Java, not 2px larger.
- **Consistent chrome.** Every phone frame (2–5) uses the identical status bar (time left, dots right) and the identical
  Android nav bar in standard order **back, home, recents** (◁ ○ □). Nothing clipped — the `PLAY` label in pick mode sits
  fully inside its frame.
- **Portrait reads as a 2-row toolbar**, **landscape as one thin row.**
- **Item 8 (prove the landscape claim):** the landscape frame draws the **usable area** as a dashed rectangle inside the
  status + nav bars, with a caption "usable area — status bar + nav bar excluded; strip = 64dp of ~306dp", so it is obvious
  the strip is a thin bar inside the usable area, not a panel filling the screen.
- **Overflow demonstrated:** a `3b` strip under the landscape frame shows the `< 484dp` state ending in a single `⋯`, same
  64dp height.
- Footer carries the **control-parity table**, the **geometry arithmetic**, and the **palette / colour-semantics** key.

### Visual iterations

| Iter | Screenshot | What I changed / found |
|---|---|---|
| 1 | `ui/wave8-iter1-full.png` | First WAVE8 render. Measured in-browser: portrait strip **280×118**, landscape **500×64**; counter text exactly `128× · 02:14 · ∞`. Fix made before capture: the strip hairline switched from `border` to `outline` so the box measured 118 (not 120) and 64 (not squeezing the 48dp buttons). Vision pass #1: no blank frame, nothing clipped, portrait = 2 rows, landscape = single thin row inside the usable area, nav bars consistent (back/home/recents), `PLAY` not clipped. Zoom crops confirmed: row 1 = solid-red stop · counter · neutral ✕; row 2 = `−` · `500 ms` · `+` · accent `＋` · `⚙`; left bubble `▶ 0` grey ring, right bubble `■ 128` green ring, flat with no glow. |
| 2 | `ui/wave8-iter2-full.png` | Added the `3b` overflow strip (the `⋯` state, measured 448×64 = same height) and a caption, so the mock also proves the item-3 overflow rule. Vision pass #2: no frame blank, nothing clipped, portrait still a 2-row toolbar, landscape still one thin row inside the dashed usable area with status+nav visible, overflow strip's last button is `⋯` at the same thin height, nav bars consistent, ⚙ sheet fully visible (Settings / Actions / Speed & timing / Profiles / Options) with no clipping. |

---

## 7. What remains UNVERIFIED (no device — build + mock only)

- **Nothing was run on a device.** No adb, install, launch, screencap, input or logcat. Everything below is reasoned from
  code + a browser mock.
- **The real measured strip heights.** `layoutPanel` calls `measureHeight()`; the 118dp / 64dp figures are the layout
  arithmetic, not a device measurement.
- **That the shared `addPlayRow`/`addIntervalRow` produce pixel-identical sets on a real rotation** — compiled and
  code-verified (same call sites), not observed. The portrait↔landscape rebuild path (`rebuildPanel`) is unchanged from
  WAVE7.
- **The bubble ring + glyph.** `ballRing()`/`ballLabelText()` compile and update on `refreshStart/stop`; whether the 3dp
  transparent-fill OVAL stroke reads crisply at 60dp on the owner's density is not observed.
- **Overflow triggering.** `stripContentFits` is arithmetic over `OverlayBounds.width`; the actual usable width on the
  owner's ROM (which decides whether `＋`/`⚙` stay inline) is not measured on-device.
- **Live counting / the `⋯` menu / the ⚙ sheet interactions** on a real overlay window (touch arbitration between the strip,
  the sheet and the underlying app) — reasoned, not observed.
- **The pick-mode pass-through and the recorded-loop migration** — carried over from WAVE7 unchanged and still unverified
  on a device.
