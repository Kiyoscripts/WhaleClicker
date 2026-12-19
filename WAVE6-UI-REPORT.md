# WAVE6-UI REPORT — floating-panel redesign + landscape/rotation robustness

**Goal:** redesign the floating panel UI/UX to match the app's main screen, and make the panel/ball/popups
fully robust to landscape and rotation — size/placement computed and clamped from the *real* display metrics
(insets/cutouts removed), content in a scroll container so nothing is ever unreachable, an explicit landscape
two-column layout, live re-layout on configuration change, and every hardcoded magic-number geometry replaced
with a computed, clamped value. **Build-only verification — the device was not touched (no adb at all).**

**Status:** `:app:assembleDebug` **BUILD SUCCESSFUL, GRADLE_EXIT=0** — log
`/home/node/whale/build/build-wave6-ui.log` (tail: `BUILD SUCCESSFUL in 12s` / `GRADLE_EXIT=0`).

**APK:** `/home/node/whale/build/app/build/outputs/apk/debug/app-debug.apk`
- sha256 `fa675ead8b8adaf8802af2d074f18812de929ee8a830123b956de153cf4952b4`
- `com.lcs.tapper` vc5 / vn1.0.4, minSdk 24 / targetSdk 35, debug-debuggable (unchanged).

Build command (mandatory wrapper; limits unchanged `-Xmx2560m` / `workers=2` / `parallel=false`):
```
cd /home/node/whale/build && flock /home/node/whale/.build.lock bash -c \
  'JAVA_HOME=/home/node/jdk21 ./gradlew :app:assembleDebug --console=plain > build-wave6-ui.log 2>&1; \
   echo "GRADLE_EXIT=$?" >> build-wave6-ui.log'
```

**Review mock:** `/home/node/whale/dist/panel-mock.html` (self-contained, no external assets/CDNs).

---

## 1. Files changed (one line each)

| File | Change |
|---|---|
| `com/lcs/tapper/OverlayBounds.java` | **NEW.** Usable display bounds (full display minus system-bar + cutout insets) via `WindowManager.getCurrentWindowMetrics()` on API 30+, `DisplayMetrics` fallback; plus a static `clamp()`. |
| `com/lcs/tapper/RootFloatService.java` | Panel rebuilt from scratch (header/primary/status + 4 grouped sections in one `ScrollView`, two-column in landscape); added all panel helpers (`tv/pillChip/sectionTitle/stepper/optionRow/…`), the geometry code (`layoutPanel/reflowPanelBody/measureHeight/refreshBounds/cardScroll/reclampCards`), the config-change plumbing (`registerOverlayConfig/unregisterOverlayConfig/relayoutOverlays`), per-row edit+delete, clamped ball start, and `refreshInfo/refreshList` rewritten for the new UI. |
| `com/lcs/tapper/TapService.java` | Same redesign + geometry, adapting the header (green **Ticket** chip), the click-listener cases (`z.K`, `ViewOnClickListenerC0019u`) and the row type (`z.a0`); `refreshInfo/refreshList` rewritten; `cardScroll`; `relayoutOverlays` also re-clamps the ticket panel + keyword dialogs. |
| `z/W.java` | Panel-drag clamp now inside the usable bounds (was raw `widthPixels/heightPixels` + `dp(80)`). |
| `z/A.java` | Ball-drag clamp now inside the usable bounds for both hosts (was unclamped). |
| `dist/panel-mock.html` | **NEW.** Side-by-side portrait + landscape review mock. |

Nothing else was touched: service lifecycle, the foreground notification, inject/ShellGuard, `ProfileCodec`
and the prefs parsers are untouched; no obfuscated `z/*` class was renamed; package id/signing and the
cert-gate neutralisation are unchanged; all strings are **English**.

---

## 2. The landscape / responsiveness approach (the code)

### 2.1 Real usable bounds, insets removed — `OverlayBounds.current()`
```java
WindowMetrics metrics = wm.getCurrentWindowMetrics();
Rect b = metrics.getBounds();                       // full screen rect
Insets ins = metrics.getWindowInsets().getInsetsIgnoringVisibility(
        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
int l = b.left + ins.left, t = b.top + ins.top, r = b.right - ins.right, bo = b.bottom - ins.bottom;
return new OverlayBounds(l, t, r, bo);              // falls back to DisplayMetrics on <API30/throw
```
The overlays use `FLAG_LAYOUT_IN_SCREEN`, so `x/y` are screen-absolute. Everything below clamps against these
bounds instead of `widthPixels/heightPixels`, so the panel/ball never slide under the status bar, the nav bar
or a cutout — in either orientation.

### 2.2 Measure + clamp + place — `RootFloatService.layoutPanel(boolean add)` (lines 1743-1802)
```java
OverlayBounds b = refreshBounds();
boolean land = b.landscape();
int margin = dp(PANEL_MARGIN_DP);                   // 12dp
reflowPanelBody(land);                              // 1 column portrait / 2 columns landscape

int availW = Math.max(dp(200f), b.width - 2*margin);
int designW = land ? dp(PANEL_LAND_MAX_W_DP) : dp(PANEL_MAX_W_DP);   // 560 / 330
int maxW = Math.min(designW, availW);               // <-- width clamp
int maxH = Math.max(dp(160f), b.height - 2*margin);

svLp.height = -2;                                   // measure the natural content height
int totalNat  = measureHeight(this.panel, maxW);
int scrollNat = measureHeight(this.panelScroll, maxW - dp(32f));
int fixed     = Math.max(0, totalNat - scrollNat);  // header+primary+status+padding
int winH      = Math.min(totalNat, maxH);           // <-- height clamp
int scrollH   = Math.max(dp(48f), winH - fixed);    // the sections always scroll
svLp.height   = scrollH;

lp.width = maxW; lp.height = winH; lp.gravity = 8388659; // TOP|START
lp.x = b.left + Math.max(margin, (b.width - maxW)/2);
lp.y = land ? b.top + Math.max(margin, (b.height - winH)/2) : b.top + margin; // centred in landscape
lp.x = OverlayBounds.clamp(lp.x, b.left+margin, Math.max(b.left+margin, b.right - maxW - margin));
lp.y = OverlayBounds.clamp(lp.y, b.top+margin,  Math.max(b.top+margin,  b.bottom - winH - margin));
wm.addView(panel, lp);   // or updateViewLayout(panel, lp) on a config change
```

**Why a short landscape screen can no longer clip content — line by line:**
- `maxW = min(560, usableW-24)` → the window is never wider than the usable screen; on a narrow phone it shrinks.
- `totalNat` is the panel's *measured* height; `maxH = usableH-24`. `winH = min(totalNat, maxH)` → the window is
  **never taller than the usable screen**, so the top can't run under the status bar and the bottom can't run off.
- `fixed` = the non-scrolling part (header + primary button + status + padding). `scrollH = winH - fixed` is the
  height handed to the single `ScrollView`. So if the content is taller than the screen (always the case in
  landscape), the ScrollView is exactly the leftover space and **scrolls** — the sections stay reachable instead
  of being clipped off the bottom.
- The position is clamped a second time against `[b.left+margin, b.right-maxW-margin] × [b.top+margin, b.bottom-winH-margin]`,
  so even if the ball was near an edge the panel opens fully on-screen.

### 2.3 The scroll container
```java
ScrollView sv = new ScrollView(this);
sv.setFillViewport(true);
sv.setClipToPadding(false);
sv.addView(body, new FrameLayout.LayoutParams(-1, -2));   // body = panelBody (two columns in landscape)
```
`fillViewport` makes short content still fill the card; `clipToPadding=false` keeps the last row reachable under the
card padding. There is exactly **one** ScrollView per panel (the old nested fixed-150dp list ScrollView is gone).

### 2.4 Landscape = two columns — `reflowPanelBody(boolean landscape)` (1691-1741)
```java
panelBody.setOrientation(landscape ? HORIZONTAL : VERTICAL);
if (landscape) { la.width=0; la.weight=1f; la.rightMargin=dp(12f);   // Actions | (Speed+Profiles+Options)
                 lb.width=0; lb.weight=1f; }
else           { la.width=-1; la.weight=0f; lb.width=-1; lb.weight=0f; lb.topMargin=dp(10f); }
panel.setPadding(dp(16f), landscape ? dp(12f) : dp(14f), dp(16f), landscape ? dp(12f) : dp(16f)); // reduced vertical padding
```
So landscape spends the extra **width** on a side-by-side `Actions | Speed & timing + Profiles + Options`
arrangement instead of needing the missing height, and trims vertical padding. The panel is vertically centred
with equal top/bottom margins (§2.2).

### 2.5 Live re-layout on configuration change
`registerOverlayConfig()` (1872) is called from `onCreate`; `unregisterOverlayConfig()` from `onDestroy`:
```java
configCb = new ComponentCallbacks() {
    public void onConfigurationChanged(Configuration c) { relayoutOverlays(); }
    public void onLowMemory() {}
};
registerComponentCallbacks(configCb);
displayManager = (DisplayManager) getSystemService(DISPLAY_SERVICE);
displayListener = new DisplayManager.DisplayListener() { ... onDisplayChanged(id){ relayoutOverlays(); } };
displayManager.registerDisplayListener(displayListener, ui);
```
`relayoutOverlays()` (1936) runs on the main looper and:
```java
OverlayBounds b = refreshBounds();
if (ball != null && ballLp != null) {                 // clamp the ball back inside the new bounds
    int bs = dp(60f);
    ballLp.x = OverlayBounds.clamp(ballLp.x, b.left, Math.max(b.left, b.right - bs));
    ballLp.y = OverlayBounds.clamp(ballLp.y, b.top,  Math.max(b.top,  b.bottom - bs));
    wm.updateViewLayout(ball, ballLp);
}
if (panel != null) layoutPanel(false);                // re-measure + re-centre the open panel
reclampCards();                                       // re-clamp the ticket panel + keyword dialogs (TapService)
```

### 2.6 Ball start position clamped — `showBall`
```java
OverlayBounds ob = refreshBounds();
int bx = OverlayBounds.clamp(dp(6f),   ob.left, ob.right  - iDp);
int by = OverlayBounds.clamp(dp(620f), ob.top,  ob.bottom - iDp);
this.ballLp = overlayParams(iDp, iDp, 8388659, bx, by);
```
`dp(620)` was off-screen in landscape; now it is clamped into the usable area at ball creation.

### 2.7 Popups (card-centred layers) made height/width-safe — `cardScroll`
Every centred popup card (`FrameLayout.LayoutParams(dp(N), -2, 17)` — point editor, profiles, record params,
rename, record detail, ticket panel) is now added via:
```java
frameLayout.addView(cardScroll(linearLayout, Nf));

public View cardScroll(View card, float designWidthDp) {   // wraps the card in a bounded ScrollView
    int w = Math.min(dp(designWidthDp), Math.max(dp(180f), b.width - 2*dp(PANEL_MARGIN_DP)));
    ScrollView sv = new ScrollView(this);
    sv.setFillViewport(true); sv.setClipToPadding(false);
    sv.setTag(Float.valueOf(designWidthDp));                // remembered for re-clamp on rotation
    sv.addView(card, new FrameLayout.LayoutParams(-1, -2));
    sv.setLayoutParams(new FrameLayout.LayoutParams(w, -2, 17));
    return sv;
}
```
A WRAP-height `ScrollView` inside the full-screen frame is measured `AT_MOST(screenH)`, so a tall popup now scrolls
instead of clipping; the width is clamped to `min(design, usableW-24)` and re-clamped on rotation by
`reclampCards()`. The feature-picker menu (`openMenu`) is deliberately **excluded** (it already contains a
weighted inner ScrollView that an outer ScrollView would collapse); it is a fixed ~4-row list that fits any screen.

---

## 3. Design decisions + new section structure

Matches the app's main screen language: light background, white rounded card (**radius 20dp**), `#E8ECF2` hairline,
**blue accent `#1A62FF`**, 8dp grid, **≥48dp** touch targets. Type scale: title 17sp bold / section 13sp bold /
body 13sp / hint 11sp. Palette reused verbatim from the existing code (`-1 FFFFFF`, `-1512206 E8ECF2`,
`-15658216 111318`, `-9538432 6E7480`, `-6643544 9AA0A8`, `-15047937 1A62FF`, `-15550614 12B76A`, `-1031112 F04438`,
`-854793 F2F4F7`, `-526086 F7F8FA`, `-1774081 E4EDFF`, `-136984 FDE8E8`, `-8630785 7C4DFF`, ticket `-1574673 E7F8EF`)
— no dark theme invented.

**Panel layout (top → bottom):**
1. **Header** — `Whale Clicker` (17sp bold, single-line + ellipsize) · **mode chip** (`Shizuku` / `Accessibility` /
   `Auto`, from the live injector backend) · *(accessibility host only)* green **Ticket** chip · red **✕** (collapse to the ball).
2. **Primary Start/Stop** — full width, 52dp, 16dp radius: **Start = green `#12B76A`**, **Stop = red `#F04438`**.
3. **Status line** — `● Running · 3 actions · 500 ms`.
4. **One scroll body** with two columns that reflow:
   - **Actions** — hint, the scrollable action **rows** (`1. Swipe 300 ms ×2` + coords/swipe target; tap row = **edit**, red **✕** = delete that row), friendly empty state, then `+ Add action` · `Delete last` · `Clear`.
   - **Speed & timing** — selected-action summary, **Speed** stepper `-100 [value] +100`, **Count** stepper `-1 [value] +1` (value chips instead of long text buttons), `Edit action…` (touch/deviation live in the point panel).
   - **Profiles** — `Save` · `Profiles…` · `● Record combo` · `Record profile…`.
   - **Options** — **collapsed by default** (▸/▾): `Show marks ON/OFF`, `Offset fix ON/OFF`, `Watchdog: ON/OFF`,
     `Injection: <backend> · open settings`, `Close the clicker`.

**Where each existing control went (no feature loss):**

| Old control | New location |
|---|---|
| Header title + ✕ | Header title + red ✕ (collapses to ball) |
| Status/info line | Status line under Start/Stop |
| `+ Add action` (`openMenu`) | **Actions** → `+ Add action` |
| `Start`/`Stop` | Large primary button |
| `Delete last` · `Clear` | **Actions** → same names |
| `Speed -100/+100` · `Count -1/+1` | **Speed & timing** steppers (RootFloat); **added** to TapService too |
| Action rows (tap = select) | **Actions** rows: tap = **edit** (opens point panel), red ✕ = **delete** |
| `Offset fix ON/OFF` · `Show marks ON/OFF` | **Options** |
| `Profile` (`openProfiles`) | **Profiles** → `Profiles…` (load/rename/delete per profile stay in that layer) |
| `● Record combo` · `Record profile` | **Profiles** → same two buttons |
| `Close the clicker` | **Options** |
| `Ticket` chip (a11y host only) | Header green **Ticket** chip (same place) |
| — (new) | **Options** → `Watchdog:` toggle (ShellGuard) and `Injection: … · open settings` (opens the app to change the backend) |

The mode chip is **read-only** (shows the live backend); tapping it is not required to change mode — the
`Injection …open settings` row routes to the app's existing injection-mode dialog, so the service never risks
selecting an accessibility backend it cannot dispatch (RootFloat is a plain Service). Behaviour kept: ball stays
draggable and long-press = stop; the ✕ collapses back to the ball; toasts are unchanged in wording; the panel never
overlaps the ball (it is centred and the ball is hidden while the panel is open).

---

## 4. Static proof there is no remaining hardcoded panel geometry

Removed (the old magic numbers):
- `RootFloatService.openPanel`: `overlayParams(dp(310.0f), -2, 49, 0, dp(150.0f))` (fixed 310dp width, fixed 150dp y) → **gone**.
- `TapService.openPanel`: `overlayParams(dp(310.0f), -2, 8388659, panelX, panelY)` with `Math.min(...heightPixels - dp(140.0f)…)` → **gone**.
- `ballLp = overlayParams(iDp, iDp, 8388659, dp(6.0f), dp(620.0f))` → **clamped** at both hosts.
- `new LinearLayout.LayoutParams(-1, dp(150.0f))` (fixed inner list height) → **gone** (single outer ScrollView).
- `addCell(...)` height `dp(44f)` → `dp(48f)` (min touch target).

Verification grep on the two host files (both lines return nothing):
```
grep -n "overlayParams(dp(310.0f), -2, 49" RootFloatService.java     # -> none
grep -n "overlayParams(iDp, -2, 8388659"    TapService.java          # -> none
grep -n "getDisplayMetrics().widthPixels|heightPixels" RootFloatService.java TapService.java  # -> none
```
Remaining hardcoded centred-card `LayoutParams` (deliberate): only the feature-picker `openMenu`
(`RootFloatService.java:1187`, `TapService.java:1683`), which is a fixed ~4-row list that fits any screen.
`cardScroll(...)` call sites: **5** in `RootFloatService`, **7** in `TapService` (all other centred popups).

**LayoutParams call sites touched:** the panel window LP (both hosts — now computed by `layoutPanel`), the ball LP
(both hosts — clamped at creation and on config change), the per-card `FrameLayout.LayoutParams` (→ `cardScroll`),
and the drag `updateViewLayout` clamps in `z/W` (panel) and `z/A` (ball).

---

## 5. Verification

1. **`:app:assembleDebug` green** — `build-wave6-ui.log` shows `BUILD SUCCESSFUL in 12s` and `GRADLE_EXIT=0`
   (the only edit after the first green build was the header chip sizing; the final APK sha is above).
2. **Static reasoning** for the landscape fix is §2.2 (size = `min(design, usable-2·margin)`, window height capped,
   sections scroll, position double-clamped, live re-layout).
3. **No remaining hardcoded panel geometry** — see §4 grep output.
4. **Mock self-contained + matches the Java:** the mock has **no** `http(s)://`, `src=`, `@import` or `url(` references
   (`grep` returns none), and every section/button label it shows is grep-identical to the Java, e.g.
   `Speed & timing`, `Tap a row to edit · ✕ removes it`, `+ Add action`, `Delete last`, `Profiles…`,
   `● Record combo`, `Record profile…`, `Edit action…`, `Close the clicker`, `No actions yet — tap “+ Add action”.`,
   `No action selected — tap a row below`, `Show marks ON`, `Offset fix ON`, `Watchdog:`, `Injection:`.
   Rendered and visually inspected at 1280px: the portrait frame is single-column, the landscape frame is
   two-column, the header stays on one line with title + mode chip + Ticket chip + ✕, and the body scrolls.

---

## 6. What remains UNVERIFIED (no device — build-only)

- **Nothing was run on a device.** No adb, no launch, no screenshot, no input. All runtime behaviour below is
  reasoned from code only.
- `WindowManager.getCurrentWindowMetrics()` / `getInsetsIgnoringVisibility()` returning correct values on a real
  Service context on a given ROM (fallback path exists but was not exercised on-device).
- The actual on-device rotation: that `onConfigurationChanged` / `DisplayListener` fire for our Service and that
  `updateViewLayout` re-centres the open panel without a fl-dimension race — compiled, not observed.
- `measureHeight()`'s first-pass measurement of an unattached view tree producing the exact runtime height
  (padding/font metrics) — the maths is standard but unmeasured on a device.
- The **scroll-then-reach** behaviour (that every section is reachable by swiping in a short landscape panel) —
  logically guaranteed by the single ScrollView, not demonstrated on-device.
- The mode chip / `injectModeLabel` reflecting the live backend at panel-open time is code-verified only.
- `ShellGuard` watchdog toggle and the "open settings" `MainActivity` launch from inside a Service (needs
  `FLAG_ACTIVITY_NEW_TASK`; compiled and guarded) — unexercised.
- `cardScroll` nested-ScrollView behaviour for the profiles layer (which has its own fixed-height inner ScrollView)
  — compiles, geometry reasoned, not rendered on-device.
- The feature-picker `openMenu` card was intentionally left as-is (pre-existing structure); its behaviour in
  landscape is unchanged from before this wave.
- `aapt2 dump badging` confirms the package/versions; the APK was not installed.
