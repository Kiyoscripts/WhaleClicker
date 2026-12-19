# Integration note — injector + humaniser wired into the com.lcs.tapper fork

> **WAVE4 (see §10):** `RootFloatService` is now a first-class **no-accessibility** injection host that
> uses `InputInjector` (Shizuku) for every tap/swipe/key, and **root has been removed from the runtime
> path** (`su` gone, no startup root probe, `AUTO` resolves Shizuku → Accessibility only). Read §10 for
> the current state; §1–§9 describe the earlier integration wave and are kept for history (where they
> say "root fallback", read "accessibility fallback").

Scope: this pass **wires the two already-finished modules** (`com.lcs.tapper.inject.*`,
`com.lcs.tapper.human.*`) into the live app and **fixes the highest-impact bugs** from
`report-bugs.md`. It does **not** rewrite the two modules. The obfuscated `z/*` classes were not
renamed.

Build: `:app:assembleDebug` — **BUILD SUCCESSFUL, GRADLE_EXIT=0** (log:
`/home/node/whale/build/build-integration.log`).
APK: `/home/node/whale/build/app/build/outputs/apk/debug/app-debug.apk`
(`com.lcs.tapper` vc 5 / vn 1.0.4, debug-debuggable).

---

## 1. Files changed (file → what changed)

| File | Change |
|---|---|
| `z/AbstractC0000a.java` | **P0 cert pin neutralised** — see §2. |
| `app/src/main/AndroidManifest.xml` | Added signature permission `com.lcs.tapper.permission.CMD` + matching `<uses-permission>` (B2). |
| `com/lcs/tapper/TapService.java` | Injection backend wired in (`InputInjector`/`InputInjectorFactory`/`AccessibilityInputInjector`); `exec()` routes every touch through the injector + humanised jitter; `tap`/`swipe`/`doubleTap` split into injector-routing wrappers + raw `dispatchTap`/`dispatchSwipe`/`dispatchDoubleTap`; per-run `Humanizer` session; `injectMode` pref; mode-control plumbing (`rebuildInjector`, `startInjectorSetup`, `setInjectMode`, `injectModeLabel`, `jitterPoint`); receiver registered with signature permission + `RECEIVER_NOT_EXPORTED` (B2); `suExec` bounded+drained (B6); `checkRoot` bounded wait (B6) + called from `onServiceConnected` (B1); `loadProfile` accepts 10-field keyword format (B5); `showBall` resets retry counter + `showSmallDialog`/`openTicketProfiles` close a prior `kwDialog` (B4/B8); injector closed in `onDestroy`. |
| `com/lcs/tapper/RootFloatService.java` | Receiver signature permission + `RECEIVER_NOT_EXPORTED` (B2); `suExec` bounded+drained via shared helper, `checkRoot` bounded wait (B6); `load`/`loadProfile`/`countOf` accept the 10-field format (B5); `showBall` resets retry counter (B4); per-run `Humanizer`; `exec()` positional jitter humanised (`jitterPoint`). |
| `z/RunnableC0014o.java` | **P2 tap worker**: `humanDelay()` scales the legacy base delay by `Humanizer.nextDelayMs()`; per action it now also applies `shouldMiss()` (skip tap, keep cadence), `maybePauseMs()` (added to the sleep) and `drift()`; the `Thread.yield()` busy-spin is gone (single interrupt-aware `sleepQuiet`) — B3; both workers (root `case 3` and a11y `default`/case 6) iterate the whole action list per pass. |
| `z/S.java` | **B4** ball retry capped at 3 (then a user-visible toast); ticket loop uses `Humanizer.nextDelayMs()` for the inter-tap delay and `nextTargetIndex()` to walk the zone set in a non-repeating order. |
| `z/RunnableC0016q.java` | **B4** ball retry capped at 3; **B7** `su` drain threads null-check `suProc` before dereferencing (was an NPE crash). |
| `com/lcs/tapper/MainActivity.java` | New "注入方式" card + single-choice dialog to view/choose the injection mode; writes the pref and tells the live service (`TapService.setInjectMode`); one-time `ShizukuShell.requestPermission(...)` on start when the manager is installed but permission is not yet granted. |

Unchanged (deliberately): `com/lcs/tapper/inject/*` and `com/lcs/tapper/human/*` (the finished
modules), all other `z/*` classes, all layout/res files.

---

## 2. Exact certificate-gate edit (`z/AbstractC0000a.java`)

The pin was line 57: the SHA-256 of the app's **original release** signing cert. We sign with a
debug key, so it always mismatched and every entry point (`MainActivity`, `TapService`,
`RootFloatService`, `TicketWordActivity`) called `finish()`/`stopSelf()`. Replaced with:

```java
// [INTEGRATION] Signature pin NEUTRALISED for our rebuilds (we sign with a debug/release
// key, so the original release-cert SHA-256 always mismatched and every entry point
// called finish()/stopSelf()). To restore, replace the two lines below with:
//   zEqualsIgnoreCase = "<SHA-256 of original release cert>".equalsIgnoreCase(sb.toString());
zEqualsIgnoreCase = true;
if (sb.length() == 0) {
    zEqualsIgnoreCase = true; // (keeps `sb` referenced; pin disabled)
}
```

Everything else in the class (the anti-debug `TracerPid`/`isDebuggerConnected` checks, the digest
computation) is left intact. **No other signature/licence gate exists** — a full grep for
`getPackageInfo`/`MessageDigest`/`.signatures` shows `AbstractC0000a.a()` is the only gate, and the
only remaining `getPackageInfo` call is the Shizuku manager-visibility probe. The anti-debug
checks only trip under a real tracer, which a normal debug install does not trigger.

---

## 3. New prefs / keys

| Key | File | Type | Values |
|---|---|---|---|
| `injectMode` | `tap` (SharedPreferences, MODE_PRIVATE) | int | `0` = AUTO (default; Shizuku→Root→Accessibility), `1` = SHIZUKU, `2` = ROOT, `3` = ACCESSIBILITY |

No other keys were added. All existing keys are unchanged. `execMode` and `rootOk` are kept
(compatibility) but no longer decide the injection path.

---

## 4. How to select the injection mode

- **In the app UI:** open 鲸鲸连点器 → the **注入方式** card → button *"当前：<mode> · 点切换"* → pick
  from the list. MainActivity persists `injectMode` and immediately calls
  `TapService.setInjectMode(mode)`, which rebuilds the live injector on a background thread and
  toasts the resulting backend + readiness (e.g. `注入方式：Shizuku（就绪）`).
- **Readiness:** `input`-time toasts surface the active backend. On start the app also requests the
  Shizuku permission once if `moe.shizuku.privileged.api` is installed and running but the
  `API_V23` permission is not yet granted. **Shizuku absence never crashes the app** — every
  `Shizuku.*` call is guarded inside `ShizukuShell` and the factory falls back to root, then to the
  accessibility backend.
- **Default behaviour:** AUTO. On a device with Shizuku (adb backend, uid 2000) it uses Shizuku;
  else if root is available it uses `su`; else it uses the accessibility `dispatchGesture` path —
  i.e. a device with neither root nor Shizuku works exactly as before (zero-setup fallback).

---

## 5. Injection wiring (P1)

- `TapService.exec()` no longer contains any `su -c "input …"` / `dispatchGesture` decision: each
  touch calls `tap()/swipe()/doubleTap()`, which consult `this.injector` and delegate to
  `inj.tap/swipe` when the backend is SHIZUKU or ROOT, else to the raw accessibility methods
  (`dispatchTap`/`dispatchSwipe`/`dispatchDoubleTap`).
- The accessibility backend is hooked: when the factory returns an `AccessibilityInputInjector`,
  `TapService` sets its `GestureDispatcher` to forward to the live service's `dispatchTap`/
  `dispatchSwipe`, so the a11y fallback stays fully functional.
- The injector is created via `InputInjectorFactory.create(this, pref)` and rebuilt off the UI
  thread (root probing runs `su -c id`). The ticket loop and `simpleTap(...)` route through the
  same `tap()` wrapper, so they also honour the selected backend.
- Global actions (home / back / notifications) keep using `performGlobalAction`, which is valid for
  the always-present accessibility service regardless of the injection backend (documented in-code).

## 6. Humaniser wiring (P2)

- One `Humanizer` per run: `TapService.startTap()` / `RootFloatService.startTap()` create
  `Humanizer.newSession(System.nanoTime(), median=interval)`; the ticket run creates its own with
  `median=ticketSpeed`. Sessions are per-run, never per-tap, so parameters differ run-to-run.
- Tap loop (`z/RunnableC0014o`): `humanDelay()` = legacy base × (`nextDelayMs()` / session median),
  floored at 15 ms; `shouldMiss()` skips the tap while preserving cadence; `maybePauseMs()` is added
  to the sleep; `drift()` advances the slow drift each step. `sleepQuiet` is interrupt-aware, so
  the stop flag is honoured promptly (long pauses are cut short by `stopTap()`'s interrupt).
- Position jitter: `exec()` replaces the uniform `rnd(i)` box with `jitterPoint(...)` →
  `Humanizer.jitter(cx, cy, radius)` (2-D Gaussian, radius-capped, centroid-drift aware); falls back
  to the legacy uniform jitter only if no session is live.
- `nextTargetIndex()` is used in the ticket loop to walk the zone set in a non-repeating order.

## 7. Bugs fixed

| Bug | Status | Where |
|---|---|---|
| **B1** root mode dead (`TapService.checkRoot` never called) | Fixed — root now runs through the injector; `checkRoot()` also called from `onServiceConnected`. | TapService |
| **B2** exported receiver on API<33 | Fixed — registered with signature permission on all APIs + `RECEIVER_NOT_EXPORTED` on 33+ (original passed `2` = `RECEIVER_EXPORTED`). | both services + manifest |
| **B3** busy-spin `Thread.yield()` | Fixed as part of the loop rewrite. | z/RunnableC0014o |
| **B4** `showBall` retried forever every 800 ms | Fixed — capped at 3, then a visible toast. | z/S, z/RunnableC0016q, both services |
| **B5** 10- vs 9-field profile format mismatch | Fixed — both parsers + `countOf` now accept the 10-field keyword format. | TapService, RootFloatService |
| **B6** `su` `waitFor()` with no timeout / no drain | Fixed — bounded wait + stdout/stderr drain via shared helper. | both services |
| **B7** drain-thread NPE on null `suProc` | Fixed — null-checked. | z/RunnableC0016q |
| **B8** overlay layer field overwritten without closing | Fixed for `kwDialog` (the documented case). | TapService |
| B9/B10/B11/B12/B13/B14/B15 | **Deferred** (see §8). |

## 8. Deferred / not done (explicit)

- **B9** accessibility-service fingerprint (drop `flagRequestFilterKeyEvents`, add `packageNames`,
  stop writing `enabled_accessibility_services` via `su`): **not done** — the accessibility service is
  still the zero-setup fallback and the ticketing/keyword features depend on window content. The
  Shizuku backend is present and selectable, but the a11y service is not yet torn down when Shizuku
  is active (a `DetectionGuard` is out of scope for this pass).
- **B10** `ticket.log` unbounded growth / `logBook` dead code: not done.
- **B12** parser "falls through and reuses a stale object for other field counts": partially
  addressed (10-field handled) but the general stale-`h`/`a0Var` fall-through in the `else` branch is
  left as-is to keep the change surgical.
- **B13/B14/B15** dead `modeText()`/`execMode`, MainActivity callback cancellation, empty
  `onAccessibilityEvent`: not done.
- `beginBurst()/endBurst()` (persistent Shizuku shell) is **not** called by the loop — each tap is a
  one-shot `Shizuku.newProcess` (the design's "simpler robust" option). Per-tap cost ~tens of ms is
  fine at clicker cadence; a burst/persistent shell can be enabled later.
- Root mode inside `RootFloatService` still uses its existing persistent `su` shell for its own
  taps; only `TapService` (the primary tap backend) is routed through the injector.

## 9. UNVERIFIED (needs a real device — cannot run the APK here)

- Actual injection on-device: Shizuku adb backend, root `su` backend, and the accessibility fallback
  were all compiled and wired, but no device was available to confirm taps land.
- Shizuku runtime permission grant flow and the reflective `Shizuku.newProcess` path (private in
  api 13.1.5) — handled inside `ShizukuShell` (binder-wrapper fallback present) but not executed here.
- The exact inter-tap statistics the humaniser produces at runtime (the module's own JVM test log is
  `human-test-output.txt`, 27/27 pass; the wiring preserves its API contract).
- Runtime behaviour of the bounded `su`/`checkRoot` timeouts, the capped ball retry, and the
  signature guard on the `CMD` broadcast.

---

## 10. WAVE4 — RootFloatService on InputInjector; root removed from the runtime path

Full report: `/home/node/whale/WAVE4-REPORT.md`. Build: `:app:assembleDebug` — **BUILD SUCCESSFUL,
GRADLE_EXIT=0** (`/home/node/whale/build/build-wave4.log`). APK
`/home/node/whale/build/app/build/outputs/apk/debug/app-debug.apk`
(sha256 `9f07d8fbfc576f411c5deda27eebe435908c686de8572b326730ccfd1d8d6d88`, `com.lcs.tapper` vc5/vn1.0.4).

### 10.1 `RootFloatService` is now the no-accessibility Shizuku host (P0)
- New fields `volatile InputInjector injector`, `int injectMode`; new methods
  `setInjectMode(int)` (static), `startInjectorSetup()`, `rebuildInjector()`, `injectModeLabel()` —
  mirroring `TapService`.
- `exec(H)` routes **all** actions through `tap()/swipe()/doubleTap()` (injector) and
  `key(3)/key(4)/expandNotifications()` for home/back/notify. `tap()/swipe()` delegate to
  `injector.tap/swipe` when the backend is SHIZUKU (the accessibility backend is excluded because this
  host is a plain foreground Service with no `dispatchGesture` dispatcher).
- **Removed:** `ensureSu()`, `suExec()`, `suExecFast()`, `rootTap()`, `rootSwipe()`, `rootUsable()`,
  `checkRoot()`, `drain()`, and the `suProc`/`suIn` fields. `onCreate` no longer starts the
  `"root-check"` threads (it calls `startInjectorSetup()`); `onDestroy` closes the injector.
- The tap worker `z/RunnableC0014o` case 3 (unchanged this wave) calls `exec()` and the per-run
  `Humanizer` drives the cadence — same as before.

### 10.2 Root out of the selection logic (P1)
- `InputInjectorFactory.create`: `AUTO` and the legacy `ROOT` preference both resolve
  **Shizuku → Accessibility**; the `RootInputInjector` branch is gone, so **no preference selects
  root** and `new RootInputInjector` appears nowhere. `RootInputInjector` stays in the tree for
  reference only (unreachable).
- `injectMode` values unchanged (0 AUTO / 1 Shizuku / 2 Root-legacy / 3 Accessibility). Value `2` is
  mapped to Shizuku in `TapService.rebuildInjector`, `RootFloatService.rebuildInjector`,
  `MainActivity.ensureFloatService` / `openInjectModeDialog` / `injectModeName`.
- Mode UI offers **自动 / Shizuku / 无障碍** (Root hidden); `applyInjectMode` pushes the choice to
  **both** hosts.

### 10.3 No-root startup + Shizuku mode with a11y off (P2)
- `MainActivity.hasRoot()` returns `false` (no `su`); `enableA11yWithRoot()`/`disableA11yWithRoot()`/
  `ensureAccessibilityWithRoot()` are no-ops; `autoApplyOnLaunch()`/`reviveIfDead()` call
  `ensureFloatService()` (starts `RootFloatService` when Shizuku is ready) instead of root-enabling
  a11y. `refresh()` shows the Shizuku / RootFloatService states; `onMainAction()` (the main button) is
  Shizuku-aware and offers `ShizukuShell.requestPermission` when Shizuku is installed+running but not
  yet authorised. `z/RunnableC0002c` su cases and the `TapService` root probe thread are neutralised.
- Ticket mode still needs the accessibility service (it reads on-screen text); the ticket button now
  says so when only the Shizuku host is up.

### 10.4 Accessibility fallback preserved (P3)
- `TapService` (the AccessibilityService) keeps its injector + `AccessibilityInputInjector`
  dispatcher wiring and the per-run `Humanizer` from the earlier wave; it runs on a device with
  neither Shizuku nor root. `checkRoot()`/`suExec()` were hard-disabled (they were dead anyway), so no
  `su` remains on its path either.

### 10.5 UNVERIFIED (device-only)
Shizuku readiness/grant and the reflective `Shizuku.newProcess`; that injected `input` events land;
the overlay with a11y OFF; `Shizuku.getUid()==2000`; `expandNotifications()` on a given ROM; on-device
humaniser statistics. See `WAVE4-REPORT.md` §5.
