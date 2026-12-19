# WAVE9 REPORT — "Stop clicker in panel doesn't work"

**Owner complaint this pass fixes:** *"Stop clicker in panel doesn't work"* — he presses the stop button
(■) in the new strip while a run is going and the clicking does not stop.

**Status:** `:app:assembleDebug` **BUILD SUCCESSFUL, GRADLE_EXIT=0** — log `/home/node/whale/build/build-wave9.log`
(tail: `BUILD SUCCESSFUL in 56s` / `GRADLE_EXIT=0`).

**APK:** `/home/node/whale/build/app/build/outputs/apk/debug/app-debug.apk`
- sha256 `6a985b2cad7fa12969b131ce65c2f5146baaa3fe606a9e6273d82666cabce642`
- mirror: `/home/node/whale/dist/whale-clicker-v1.0.4-stopfix.apk` (identical sha256)
- `com.lcs.tapper` vc5 / vn1.0.4, minSdk 24 / targetSdk 35, debug-debuggable (unchanged).
- New code confirmed inside the packaged dex: `"WhaleStop"` and `com/lcs/tapper/RunState` found in `classes5.dex`.

Build command (mandatory wrapper; limits unchanged `-Xmx2560m` / `workers=2` / `parallel=false`):
```
cd /home/node/whale/build && flock /home/node/whale/.build.lock bash -c \
  'JAVA_HOME=/home/node/jdk21 ./gradlew :app:assembleDebug --console=plain > build-wave9.log 2>&1; \
   echo "GRADLE_EXIT=$?" >> build-wave9.log'
```

**No device was touched.** No adb, no install, no launch, no screencap, no input, no logcat — code reasoning + build only.

---

## 1. Files changed (one line each)

| File | Change |
|---|---|
| `com/lcs/tapper/RunState.java` | **NEW.** Global authoritative run state: weak-ref host registry, `isAnyRunning()`, `runningHosts()`, monotonic `stopGeneration()`, `requestStopAll()` (stops every live host, returns who was running), `workerState(Thread)` for logs. Pure Java, no Android import. |
| `com/lcs/tapper/RootFloatService.java` | `implements RunState.Host`; `RunState.register/unregister`; strip button + sheet status derive from `RunState.isAnyRunning()` (new `refreshPlayButton()`); `stopTap(boolean)` now calls `RunState.requestStopAll()` and always toasts; new `doLocalStop()` / `dropCaptureLayers()`; `openPanel`/`startTap`/`refreshInfo` drop capture layers; `exec(H)` early-returns when stopped; `WhaleStop` logs on press/start/stop; ball long-press stop uses the global state; `onDestroy` leaves the registry + local stop. |
| `com/lcs/tapper/TapService.java` | Identical mirror for the accessibility host, **plus** the ticket draw/pick capture layer is now tracked (`ticketPickLayer`) and removed on every path. |
| `z/RunnableC0014o.java` | Both worker cases capture `RunState.stopGeneration()` at start, abort when it changes, and re-check the stop condition **immediately before each `exec(...)`**. |
| `z/RunnableC0016q.java` | root ball long-press (case 8) stop now driven by `RunState.isAnyRunning()`. |
| `z/S.java` | a11y ball long-press (case 9) stop now driven by `RunState.isAnyRunning()`. |
| `z/P.java`, `z/N.java` | clear the new `ticketPickLayer` field on the ticket-area success path. |
| `dist/whale-clicker-v1.0.4-stopfix.apk` | Built APK mirror (not source). |

**Not touched (per scope):** strip visual design/geometry (WAVE8, approved), `OverlayBounds`, `inject/*`,
`Humanizer`, `ProfileCodec`, service lifecycle/notification/watchdog bodies, the disabled cert gate,
`AndroidManifest.xml`, package id/signing, `res/*`. No `z/*` class renamed. All strings English.
The recording loop (`#0#` = infinite + `recLoopMigrated_v1`) is untouched.

---

## 2. What changed for each suspect

### S1 — "the press never reaches the handler" (leftover full-screen capture layer)
- **New `dropCaptureLayers()`** on both hosts. It unconditionally + idempotently removes the transient
  full-screen *touchable* capture layers — pick mode (`picker`), recording (`recLayer`) and, on the a11y
  host, the ticket draw/pick layer (`ticketPickLayer`) — clearing the matching state
  (`picking`, `pending`, `pendingType`, `recording`, `recBuf`, `recTip`).
- **Guard before opening the strip:** `openPanel()` calls `dropCaptureLayers()` first.
- **Guard before refreshing the strip:** `refreshInfo()` calls `dropCaptureLayers()` first (this is the
  500 ms-hot path too, but it is only two/three `null` checks when nothing is up).
- **Guard before a run:** `startTap()` calls `dropCaptureLayers()` first, so a run can never start
  underneath a full-screen touchable window.
- **Every exit path already had, or now has, an explicit removal:**
  `cancelPick`, `finishPick`, the `enterPicker`/`startRecording` add-view `catch`, `onDestroy`
  (now calls `dropCaptureLayers()`), plus the new guards above. `safeRemove` (`removeViewImmediate`
  in try/catch) makes repeated removal safe, so the guard is safe to run at any time.

### S2 — "the wrong host owns the run" (global authoritative stop)
- `RunState` holds a **live-host registry (weak refs)** for `RootFloatService` **and** `TapService`.
- `stopTap(...)` on **either** host calls `RunState.requestStopAll()`: it bumps the stop generation and
  asks **every registered live host** to clear its run (`hostStop()` → `doLocalStop()`). So one press
  stops whichever host is running.
- The strip's **button state and action derive from the global state**: `refreshPlayButton()` shows the
  red ■ (Stop) and "Stop" `contentDescription` whenever `RunState.isAnyRunning()` is true — including
  when the *other* host is the one running — and greens ▶ (Start) otherwise. The press handler calls
  `startTap()` only when `RunState.isAnyRunning()` is false, else `stopTap(true)`.
- `refreshPlayButton()` is also called from `updateCounter()`, so the button follows the global state on
  every 500 ms tick.
- The ball long-press stop (`RunnableC0016q` case 8 / `z/S` case 9) also uses `RunState.isAnyRunning()`.
- **Accessibility-only device unchanged in behaviour:** with a single host registered, `isAnyRunning()`
  is just that host's own flag and `requestStopAll()` stops only it — no behavioural change.

### S3 — the next press is self-diagnosing
- `Log.i("WhaleStop", …)` (15 sites, all English) on: strip **press** (own flag, global state, who is
  running, worker thread name/state), **start** (global state before start, generation, worker),
  **stopTap** (own flag, global state, who is running, worker) and **stopped** (hosts told to stop, own
  flag, resulting global state, worker), plus each capture-layer drop. **No per-tap logging** — only on
  press/start/stop.
- **Feedback on every press:** `stopTap(true)` toasts **"Stopped"** when a run was active anywhere and
  **"Nothing is running"** when it was not — never a silent no-op. (Internal stops pass `false` and keep
  their own messaging; the ball long-press toasts "Stopped" / "Nothing is running".)

### S4 — stop is immediate (no tap after Stop)
- In `z/RunnableC0014o` the run loops (`while (…)`, `for (…)`) now also abort when
  `RunState.stopGeneration() != <generation captured at run start>`.
- The stop condition is re-checked **immediately before each `exec(...)`**:
  `if (!rMiss && host.running && RunState.stopGeneration() == rootGen) host.exec(h);`.
- `RootFloatService.exec(H)` and `TapService.exec(a0)` **early-return** when `!this.running`.

---

## 3. Code proof

**(a) Capture layer removed on EVERY exit path** — `addView` exception, cancel, completion, start-a-run,
strip open/refresh, destroy:
```
// RootFloatService.dropCaptureLayers()  (TapService mirrors it, plus ticketPickLayer)
private void dropCaptureLayers() {
    FrameLayout p = this.picker;
    if (p != null) { this.picker = null; this.picking = false; this.pickTip = null;
        this.pending.clear(); this.pendingType = -1;
        this.ui.post(new r(this, p, 7)); }               // pick mode
    FrameLayout rl = this.recLayer;
    if (rl != null) { this.recLayer = null; this.recTip = null; this.recording = false;
        this.recBuf.clear(); this.ui.post(new r(this, rl, 5)); }  // recording
}
```
Call sites: `openPanel()` (top), `refreshInfo()` (top), `startTap()` (top), `onDestroy()`. Existing
`cancelPick()`→`closePicker()`, `finishPick()`→`closePicker()`, `finishRecording()` (removes `recLayer`),
and the `catch` blocks in `enterPicker`/`startRecording` are unchanged and still remove the layer.
`safeRemove` = `wm.removeViewImmediate(view)` in a try/catch → idempotent.

**(b) One press stops whichever host is running:**
```
public void stopTap(boolean z2) {
    boolean wasAny = RunState.isAnyRunning();
    Log.i("WhaleStop", "root stopTap: own=" + this.running + " any=" + wasAny
            + " running=" + RunState.runningHosts() + " worker=" + RunState.workerState(this.worker));
    String stopped = RunState.requestStopAll();   // <-- stops EVERY live host
    doLocalStop();
    Log.i("WhaleStop", "root stopped: told=" + stopped + …);
    if (z2) { toast(wasAny ? "Stopped" : "Nothing is running"); }
}
```
`requestStopAll()` (in `RunState`): bumps `stopGeneration`, collects live hosts, and calls
`hostStop()` on each; both hosts implement `hostStop() { doLocalStop(); }` (no recursion — `doLocalStop`
never calls back into `RunState`).

**(c) Button state/action come from the global state:**
```
private void refreshPlayButton() {
    if (this.panelStartBtn == null) return;
    boolean any = RunState.isAnyRunning();
    this.panelStartBtn.setText(any ? "■" : "▶");
    this.panelStartBtn.setBackground(round(any ? P_RED : P_GREEN, 12.0f));
    this.panelStartBtn.setContentDescription(any ? "Stop" : "Start");
}
play.setOnClickListener(v -> {
    Log.i("WhaleStop", "root strip press: own=" + running + " any=" + RunState.isAnyRunning()
            + " running=" + RunState.runningHosts() + " worker=" + RunState.workerState(worker));
    if (RunState.isAnyRunning()) stopTap(true); else startTap();
    refreshInfo();
});
```

**(d) No tap can fire after Stop:**
```
// z/RunnableC0014o  (case 3; the a11y case is identical with tapGen)
int rootGen = RunState.stopGeneration();
while (rootFloatService.running && RunState.stopGeneration() == rootGen) {
    for (int ri = 0; ri < rootList.size() && rootFloatService.running
            && RunState.stopGeneration() == rootGen; ri++) {
        …
        if (!rMiss && rootFloatService.running && RunState.stopGeneration() == rootGen) {
            rootFloatService.exec(h);           // pre-exec stop check
        }
        …
    }
}
```
```
public void exec(H h) { if (!this.running) { return; } … }   // exec guard (both hosts)
```

**(e) Log lines exist:** `grep -rn "WhaleStop" app/src/main/java` → **15** sites (press ×2, start ×2,
stopTap ×2, stopped ×2, dropCaptureLayers ×3, plus the Root/Tap pair comments), tag `"WhaleStop"`.

---

## 4. Full-screen overlay window audit (highest-value review)

Every window added with a match-parent size (`-1,-1`) in **both** hosts, the flags it carries, and where
it is removed. `overlayParams(w,h,g,x,y)` builds `LayoutParams(w,h, TYPE_APPLICATION_OVERLAY=2038, flags=264, -3)`
where **264 = FLAG_NOT_FOCUSABLE(8) | FLAG_LAYOUT_NO_LIMITS(256)** → **touchable** (no `FLAG_NOT_TOUCHABLE`).

### RootFloatService (Shizuku host)

| Window | Add site | Full-screen? | Touchable? | Removed by |
|---|---|---|---|---|
| `marksView` (marks canvas) | `initMarks()` `(-1,-1,2038,280,-3)` | yes | **no** (280 adds `NOT_TOUCHABLE=16`) | `RunnableC0016q(7)` on destroy |
| **`picker`** (pick mode) | `enterPicker()` L822 | **yes** | **yes** | `closePicker()` (cancel/finish/destroy) **+ `dropCaptureLayers()`** |
| `menu` (feature/More) | `openMenu()` L1388, `openMore()` L1865 | yes | yes (dim backdrop) | `closeMenu()`; `openPanel` closes it |
| `sheet` (⚙ settings) | `openSheet()` L1781 | yes | yes (dim) | `closeSheet()`; `openPanel` closes it |
| `pointPanel` | `openPointPanel()` L2720 | yes | yes (dim) | `closePointPanel()` |
| `profLayer` | `openProfiles()` L2827 | yes | yes (dim) | `closeProfiles()` |
| `recDetailLayer` | L2917 | yes | yes (dim) | `closeRecDetail()` |
| `recParamLayer` | L3023 | yes | yes (dim) | `closeRecParams()` |
| `renameLayer` | L3088 `(-1,-1,2038,288,-3)` | yes | yes (dim) | `closeRename()` |
| **`recLayer`** (recording) | `startRecording()` L3856 | **yes** | **yes** (transparent) | `finishRecording()` (Done/Cancel) **+ `dropCaptureLayers()`** |

`ball` (60dp), `tipView` (wrap), the mark dots and the swipe lines are **not** full-screen.

### TapService (accessibility host)

| Window | Add site | Full-screen? | Touchable? | Removed by |
|---|---|---|---|---|
| `kwLayer` (keyword pick) | `enterKeywordPick()` L1110 | yes | yes | `closeKeywordPick()` |
| **`picker`** (pick mode) | `enterPicker()` L1154 | **yes** | **yes** | `closePicker()` **+ `dropCaptureLayers()`** |
| **`ticketPickLayer`** (ticket draw) | `enterTicketDraw()` L1234 | **yes** | **yes** | **`dropCaptureLayers()`** + `z/P` success path (**was never tracked before — the S1 hole**) |
| **`ticketPickLayer`** (ticket pick-point) | `enterTicketPickPoint()` L1259 | **yes** | **yes** | **`dropCaptureLayers()`** + `z/N` success path (**was never tracked before**) |
| `marksView` | `initMarks()` `(-1,-1,2032,280,-3)` | yes | **no** | `S(8)` on destroy |
| `menu` | `openMenu()` L1879, `openMore()` L2352 | yes | yes | `closeMenu()` |
| `sheet` | `openSheet()` L2268 | yes | yes | `closeSheet()` |
| `pointPanel` | L3175 | yes | yes | `closePointPanel()` |
| `profLayer` | L3282 | yes | yes | `closeProfiles()` |
| `recDetailLayer` | L3373 | yes | yes | `closeRecDetail()` |
| `recParamLayer` | L3477 | yes | yes | `closeRecParams()` |
| `renameLayer` | L3542 `(-1,-1,2032,288,-3)` | yes | yes | `closeRename()` |
| **`recLayer`** (recording) | `startRecording()` L4765 | **yes** | **yes** | `finishRecording()` **+ `dropCaptureLayers()`** |

`ticketPanel` (360dp), `kwDialog` (310/330dp), `ball`, `tipView`, the dots/lines are **not** full-screen.

**Finding that mattered (S1):** the two TapService ticket capture layers (`enterTicketDraw` /
`enterTicketPickPoint`) were added with `addView(...)` but **never assigned to a field**, so nothing could
ever remove them except the user completing the gesture — a leaked full-screen *touchable* window would
sit above the strip and swallow its Stop. They are now tracked in `ticketPickLayer` and removed by
`dropCaptureLayers()` (and cleared on the success path). Every other full-screen window in both hosts was
already reachable by a field and removed on its close path.

**Conclusion:** after the change, when a run is active the strip is the topmost non-obscured touchable
window: the only other full-screen touchable windows are the *transient* pick/record/ticket capture
layers (now removed on every exit path and before the strip opens/refreshes/starts) and the modal
dim-backdrop dialogs (which the user opens deliberately and which close themselves). The full-screen
marks canvas and the dot windows are `FLAG_NOT_TOUCHABLE`.

---

## 5. Suspects neutralised vs still needing a device

- **S1 (press never reaches the handler):** *neutralised by construction.* All transient full-screen
  touchable capture layers are removed on every exit path and before the strip opens/refreshes/starts;
  the previously-untrackable ticket layers are now tracked. What a device would still confirm: that no
  *third-party* overlay (another app over the strip) is the thing eating the press — out of our control.
- **S2 (wrong host owns the run):** *neutralised by construction.* One shared `RunState`; the button acts
  on and reflects the global state; one press stops every live host. Device confirmation would only show
  the log proving which hosts were registered.
- **S3 (diagnostics):** the next press now always logs `WhaleStop` and always toasts — a device would let
  us read `logcat -s WhaleStop` to *prove* which host ran.
- **S4 (immediate stop):** *neutralised by construction.* Pre-exec generation check + `exec` guard.

---

## 6. What remains UNVERIFIED (no device)

- **Nothing was run on a device.** No adb, install, launch, screencap, input or logcat. All runtime
  behaviour above is reasoned from code.
- That a **real two-host device** (accessibility service enabled *and* the Shizuku host running) really
  ends up with two registry entries and that one press stops both — compiled and code-path verified,
  not observed. The `WhaleStop` log is the intended way to confirm it on the phone.
- That the **strip is visually on top** of the underlying app at the moment of the press on the owner's
  ROM (window z-order between two `TYPE_APPLICATION_OVERLAY` windows and the room's insets) — reasoned,
  not observed. (The capture-layer removal is the part we can guarantee; a foreign overlay is not.)
- The **toast wording** timing on press (Toast vs a queued stop) and that `updateCounter()`'s
  `refreshPlayButton()` keeps the button colour live within 500 ms — code-verified only.
- The **ticket draw/pick** fix (`ticketPickLayer`) is a11y-host only and is exercised through the
  ticket zone flow; the field-clearing on the `z/P`/`z/N` success path is compiled, not run.
- The recording loop (`#0#` = infinite + one-time migration) is untouched and remains as verified in
  WAVE7/WAVE8 (still not run on a device).
