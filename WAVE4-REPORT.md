# WAVE4 REPORT — RootFloatService rewired to InputInjector; root removed from the runtime path

**Goal:** make the fork fully functional with **Shizuku and NO root**, and with the Android
**accessibility service DISABLED**. `com.lcs.tapper.RootFloatService` (the `TYPE_APPLICATION_OVERLAY`
foreground service that needs no accessibility service) must inject through
`com.lcs.tapper.inject.InputInjector` instead of `su`; `InputInjectorFactory.AUTO` must resolve
**Shizuku → Accessibility only**; the app must start/operate in Shizuku mode with a11y off; the
accessibility backend stays as the zero-setup fallback.

**Status:** `:app:assembleDebug` **BUILD SUCCESSFUL, GRADLE_EXIT=0** — log
`/home/node/whale/build/build-wave4.log` (tail: `BUILD SUCCESSFUL in 15s` / `GRADLE_EXIT=0`).

**APK:** `/home/node/whale/build/app/build/outputs/apk/debug/app-debug.apk`
- sha256 `9f07d8fbfc576f411c5deda27eebe435908c686de8572b326730ccfd1d8d6d88`
- `aapt2 dump badging` → `package: name='com.lcs.tapper' versionCode='5' versionName='1.0.4' platformBuildVersionName='15' platformBuildVersionCode='35' compileSdkVersion='35'`

Build command (mandatory wrapper used):
```
cd /home/node/whale/build && flock /home/node/whale/.build.lock bash -c \
  'JAVA_HOME=/home/node/jdk21 ./gradlew :app:assembleDebug --console=plain > build-wave4.log 2>&1; \
   echo "GRADLE_EXIT=$?" >> build-wave4.log'
```
(gradle.properties limits unchanged: `-Xmx2560m`, `workers.max=2`, `parallel=false`.)

---

## 1. What changed (file → change)

| File | Change |
|---|---|
| `com/lcs/tapper/RootFloatService.java` | **P0.** Added `injector` + `injectMode` fields and the plumbing `setInjectMode()/startInjectorSetup()/rebuildInjector()/injectModeLabel()`. Rewrote `exec(H)` so every tap/swipe/double-tap/long-press calls `tap()/swipe()/doubleTap()`, which now route through the `InputInjector`; global actions go through `key(3)`/`key(4)`/`expandNotifications()` instead of `su`. **Deleted** `ensureSu()`, `suExec()`, `suExecFast()`, `rootTap()`, `rootSwipe()`, `rootUsable()`, `checkRoot()`, `drain()` and the `suProc`/`suIn` fields. `onCreate` no longer starts the two `"root-check"` threads; it calls `startInjectorSetup()`. `onDestroy` closes the injector. `load()` reads `injectMode`. `modeText()` reports the live backend. FGS notification text `Root 模式运行中` → `Shizuku 模式运行中`. |
| `com/lcs/tapper/inject/InputInjectorFactory.java` | **P1.** `AUTO` (and the legacy `ROOT`) resolve **Shizuku → Accessibility**; the `RootInputInjector` branch was removed, so no preference can select root. Javadoc updated. |
| `com/lcs/tapper/inject/RootInputInjector.java` | Kept for reference only; javadoc now states it is **unreachable by design** (never constructed). Its `su` code is not on any runtime path. |
| `com/lcs/tapper/MainActivity.java` | **P1/P2.** `hasRoot()` hard-disabled (`return false`, no `su`). `enableA11yWithRoot()`/`disableA11yWithRoot()`/`ensureAccessibilityWithRoot()` → no-ops (removed `su`). `autoApplyOnLaunch()` and `reviveIfDead()` now (re)start the Shizuku overlay host instead of root-enabling a11y. Added `shizukuReady()`, `ensureFloatService()` (starts `RootFloatService` when Shizuku is ready, migrates legacy `injectMode==2` → `1`), `onMainAction()` (Shizuku-aware main button + Shizuku permission request). `refresh()` shows Shizuku/RootFloatService states. Injection-mode dialog now offers **自动 / Shizuku / 无障碍** (no Root); `applyInjectMode` also calls `RootFloatService.setInjectMode`. |
| `com/lcs/tapper/TapService.java` | `checkRoot()` hard-disabled (`return false`, no `su`); `suExec()` → no-op; the `"root-check"` probe thread in `onServiceConnected` removed. `rebuildInjector()` maps legacy `injectMode==2` → SHIZUKU. (The a11y backend and humaniser wiring from the previous wave are untouched.) |
| `z/RunnableC0016q.java` | Cases 1/3 (root probe) and 9/10 (`su` stream drain) neutralised — they referenced the deleted `rootUsable()/checkRoot()/suProc/drain()`. |
| `z/RunnableC0002c.java` | Cases 0/1/2/3/4 (all the `su -c settings put secure enabled_accessibility_services …` root a11y toggling) neutralised. |
| `z/ViewOnClickListenerC0006g.java` | Case 0 (main button) now calls `mainActivity.onMainAction()` (Shizuku-aware) instead of always opening a11y settings; case 2 (ticket) gives a clear message when only the Shizuku host is running (ticket needs a11y window content). |

No obfuscated `z/*` class was renamed. `com.lcs.tapper.inject.*` (except the factory's AUTO logic, per
P1) and `com.lcs.tapper.human.*` were not rewritten.

---

## 2. New mode-resolution logic

**Factory (`InputInjectorFactory.create`):**
```
ACCESSIBILITY            -> AccessibilityInputInjector
SHIZUKU | ROOT | AUTO    -> ShizukuInputInjector if ready, else AccessibilityInputInjector
```
`ROOT` is retained only as a legacy preference value and is treated as `SHIZUKU`; **`RootInputInjector`
is never constructed** (`grep -rn "new RootInputInjector"` → none). So AUTO can never resolve to root.

**Pref `injectMode` (values preserved):** `0` AUTO, `1` SHIZUKU, `2` ROOT (legacy), `3` ACCESSIBILITY.
`2` is mapped to `1`/AUTO everywhere (`TapService.rebuildInjector`, `RootFloatService.rebuildInjector`,
`MainActivity.ensureFloatService`, `MainActivity.openInjectModeDialog`, `MainActivity.injectModeName`),
so an existing pref never strands the user on the removed `su` backend.

**Host selection (MainActivity):** when Shizuku is ready and the mode is not ACCESSIBILITY,
`ensureFloatService()` starts `RootFloatService` (the no-accessibility `TYPE_APPLICATION_OVERLAY`
host). If the mode is ACCESSIBILITY, the a11y host (`TapService`) is used instead. When Shizuku is not
ready and a11y is not enabled, the status card says so and `onMainAction()` offers
`ShizukuShell.requestPermission(...)` (or opens a11y settings if Shizuku is absent).

---

## 3. Verification evidence

**(a) Build:** `build-wave4.log` tail = `BUILD SUCCESSFUL in 15s` … `GRADLE_EXIT=0`. ✅

**(b) APK:** path + sha256 + badging above. ✅

**(c) RootFloatService tap/swipe path uses the injector; no reachable `su`:**
```
$ grep -n "inj.tap\|inj.swipe\|inj.key\|InputInjector inj = this.injector" com/lcs/tapper/RootFloatService.java
2361:            return inj.key(code);
2778:            return inj.swipe(i, i2, i3, i4, Math.max(60L, j));
2788:            return inj.tap(i, i2, j);
(+ 372/2369/2775/2868 the local `InputInjector inj = this.injector;` reads)

$ grep -rn 'exec(new String[]{"su"|"su", "-c"|Runtime.getRuntime().exec("su")|rootUsable|ensureSu|suExecFast' --include=*.java .
./com/lcs/tapper/inject/RootInputInjector.java:79   (unreachable reference class)
./com/lcs/tapper/inject/RootInputInjector.java:108  (unreachable reference class)

$ grep -rn "Runtime.getRuntime().exec" --include=*.java .
./com/lcs/tapper/inject/RootInputInjector.java:79
./com/lcs/tapper/inject/RootInputInjector.java:108
```
i.e. the **only** remaining `su` exec in the whole app is inside the never-constructed
`RootInputInjector`. The Shizuku path and the accessibility path contain no `su`. ✅

**(d) AUTO cannot resolve to root:** factory snippet above shows AUTO/SHIZUKU/ROOT all build a
`ShizukuInputInjector` or an `AccessibilityInputInjector`; `new RootInputInjector` appears nowhere. ✅

---

## 4. Bugs fixed this wave

| Bug | Status |
|---|---|
| B1 (root mode dead in a11y service) | Superseded — root removed; the injector (Shizuku/a11y) is the only path. |
| B6 (`su waitFor()` with no timeout/drain) | Moot for the runtime path — `suExec`/`suExecFast`/`ensureSu` deleted; the only `su` left is the unreachable reference class. |
| B7 (drain-thread NPE on null `suProc`) | Removed with the `su` shell; z case 9/10 neutralised. |
| B9 (a11y-service fingerprint) | **Partially addressed** — with Shizuku the a11y service need not be enabled at all; the app now runs (overlay + injection) with it OFF. The a11y class/flag cleanup itself is still deferred. |
| B13 (`execMode` implies a persisted mode the UI can't show; `modeText()` dead) | `modeText()` now reports the live injector backend; root is no longer a selectable mode. |
| Startup root probe (B11-adjacent) | Removed from `RootFloatService`, `TapService` and `MainActivity` — no `su -c id` runs on start. |

Deferred (unchanged): B3 (spin-wait already fixed last wave), B4, B5, B8, B10, B12, B14, B15.

---

## 5. What is UNVERIFIED (needs a real device — the APK cannot be run here)

- **Shizuku end-to-end.** That `ShizukuShell.check()` reports ready, that the permission grant flow
  (`ShizukuShell.requestPermission`) returns GRANTED, and that the reflective
  `Shizuku.newProcess(["/system/bin/sh","-c","input …"], null, null)` actually spawns and the injected
  `input swipe/tap` events land on screen — none of this was executed; it is device-only.
- **`Shizuku.getUid()==2000`** (adb backend, not Sui/root) is asserted at readiness time but not
  observed here.
- **The overlay with a11y OFF.** That `RootFloatService` adds its `TYPE_APPLICATION_OVERLAY` windows,
  shows the ball, loads/saves profiles and runs a tap sequence through Shizuku with the accessibility
  service disabled — compiled and wired, but not run.
- **`expandNotifications()`** (notification action) relies on `cmd statusbar expand-notifications` via
  the Shizuku shell; whether the shell uid is permitted to run it on a given ROM is unverified.
- **Humaniser cadence at runtime** — the module's JVM suite is 27/27 (`tests-jvm/`), and the wiring
  preserves its API contract, but the on-device inter-tap statistics are not measured here.
- **MainActivity host-selection UX** (auto-start of `RootFloatService` on resume, the
  Shizuku-permission prompt, the "未就绪" guidance) is logic-verified only.
- **The a11y fallback** (mode 3 / Shizuku-absent) still compiles and keeps its dispatcher wiring from
  the previous wave, but is likewise not executed here.

## 6. How to select the mode
App → **注入方式** card → *"当前：<mode> · 点切换"* → **自动 / Shizuku / 无障碍**. The choice is
persisted (`injectMode`) and pushed to both live hosts (`TapService.setInjectMode`,
`RootFloatService.setInjectMode`). With Shizuku ready, the main button starts the no-accessibility
overlay host; with neither Shizuku nor a11y, the card says so and the button requests the Shizuku
permission (or opens a11y settings).
