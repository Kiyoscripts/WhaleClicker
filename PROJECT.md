# Whale Clicker — source, status and changelog

A fork of the Android auto-clicker **鲸鲸连点器 (`com.lcs.tapper`) v1.0.4**, reverse-engineered
from the APK into a buildable Gradle project and then rebuilt into a Shizuku-powered clicker
with a humanised input engine, a compact floating toolbar and background-survival handling.

This document is the honest record: what was done, what was measured, and what is still
unverified (nothing in this project has been run on hardware by the build environment).

---

## 1. What the original app was

| | |
|---|---|
| Package / version | `com.lcs.tapper` 1.0.4 (vc 5), one dex, **no native libraries** |
| Size | 340 KB APK · 7,963 lines of app code + 3,985 lines in an obfuscated `z/` package |
| What it does | AccessibilityService auto-clicker with a floating overlay, profiles of tap/swipe points, and a "record & replay" combo mode |
| Injection | Two paths: accessibility `dispatchGesture()`, and a **root** path `su -c "input tap x y"` (`su -c id` root probe) |
| Anti-tamper | `z/AbstractC0000a.a()` — SHA-256 pin of the release signing cert + a `TracerPid` debugger check; every entry point calls it and `finish()`/`stopSelf()`s when it returns false |
| Shizuku | **Not present** — no `shizuku`/`rikka` strings, no provider, no permission. Shizuku support was added by us. |
| `z/` package | Turned out to be the app's **own** code shrunk by R8 (every class references `com.lcs.tapper.*`), not a bundled library |

Original behaviour: `z/AbstractC0000a` pinned the developer's cert, so any self-signed rebuild
self-terminated at launch. That pin is intentionally disabled in this fork (see §5).

---

## 2. Project layout

```
build/                      Gradle project root (AGP 9.5.3, Gradle 9.9.3, JDK 21)
  gradle/wrapper/           wrapper (gradle 9.9.3)
  gradlew, gradlew.bat
  gradle.properties         resource caps — do not raise (host crashed twice under pressure)
  local.properties          sdk.dir
  app/build.gradle          single :app module, no third-party deps except Shizuku
  app/src/main/AndroidManifest.xml
  app/src/main/java/
    com/lcs/tapper/
      MainActivity.java           launcher UI, mode selection, watchdog toggle, battery exemption
      RootFloatService.java       ACTIVE host in Shizuku mode: TYPE_APPLICATION_OVERLAY overlay,
                                  strip + sheet + pick mode + run engine
      TapService.java             accessibility host (fallback): same UI, dispatchGesture backend
      PointEditActivity / RenameProfileActivity / TicketWordActivity
      OverlayBounds.java          usable display rect (insets/cutout aware) + clamp()
      RunState.java               global run registry: isAnyRunning(), stop generation,
                                  requestStopAll() — one Stop press stops whichever host runs
      ProfileCodec.java           versioned action-blob codec (@2), tolerant of legacy
                                  10/9/7/5-field variants (fixes silent profile data loss)
      human/                      Humanizer (pure JVM, unit-testable)
      inject/                     InputInjector + Shizuku / Root / Accessibility backends,
                                  ShizukuShell, InputInjectorFactory, ShellGuard (watchdog)
    z/                          the original obfuscated classes (kept, not renamed)
  tests-jvm/                  off-device JVM harnesses (run with javac/java, not Gradle)
```

Docs: `INTEGRATION.md`, `WAVE4..WAVE10-REPORT.md`, `report-architecture.md`,
`report-bugs.md`, `report-detection-design.md`, `report-z-package.md`.

---

## 3. Build

Requirements: JDK 21 (`JAVA_HOME=/home/node/jdk21`), Android SDK with platforms 35/37.2 and
build-tools 35–37 (`sdk.dir` in `local.properties`).

```bash
cd build
flock /home/node/whale/.build.lock bash -c \
  'JAVA_HOME=/home/node/jdk21 ./gradlew :app:assembleDebug --console=plain > build.log 2>&1; \
   echo "GRADLE_EXIT=$?" >> build.log'
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Always run Gradle under `flock`, one build at a time, with the existing `gradle.properties`
limits (`-Xmx2560m`, `workers.max=2`, `parallel=false`). The build host has died twice from
concurrent/memory-heavy Gradle runs.

Off-device tests (no Gradle, no device):

```bash
cd build && /home/node/jdk21/bin/javac -d /tmp/t tests-jvm/HumanizerTest.java \
  app/src/main/java/com/lcs/tapper/human/*.java && /home/node/jdk21/bin/java -cp /tmp/t HumanizerTest
```

---

## 4. Changelog — everything done, in order

### W1 · Decompiled → buildable Gradle project
- `jadx` on the APK; rebuilt as a single-module Gradle project (77 Java files).
- Fixed **~690 decompiler error lines** in 7 categories: inlined synthetic accessors left
  `private` (widened ~640 lines), uninitialised locals, missing returns, unreachable `break`s
  from `switch` reconstruction, `while(true)` loops whose exit `break` jadx dropped, jadx's
  `R.java` stubs (deleted — AAPT generates `R`).
- Result: `assembleDebug` green, APK `db569a58…`.

### W2 · Two new engines (standalone, unit-tested)
- **`com.lcs.tapper.human.Humanizer`** — pure JVM, no Android imports. Log-normal inter-tap
  intervals (median configurable, `sigma_log` 0.18–0.30), AR(1) correlation (`phi` 0.05–0.18),
  **2-D Gaussian** positional jitter (`sigma_px` 3–8, not a uniform box), miss probability
  0.01–0.03, semi-Markov pauses, per-session parameter sampling + drift, non-repeating target
  ordering.
  Measured over 10k samples: **mean 511.6 ms, CV 0.2297, lag-1 autocorr 0.153, jitter sd 6.59,
  excess kurtosis 0.015** (a uniform box gives −1.2 — statistically detectable), miss rate
  0.021. **27/27 assertions pass.**
  The original app used a **fixed** delay (CV = 0), which is a guaranteed tell.
- **`com.lcs.tapper.inject`** — `InputInjector` interface with Shizuku, root and accessibility
  backends and an `InputInjectorFactory` (AUTO → Shizuku → accessibility). `ShizukuShell` runs
  `input tap/swipe/keyevent` as the shell uid.
  Pitfalls found and handled: `Shizuku.newProcess()` is **private** in api 13.1.5 (reached
  reflectively with a `ShizukuBinderWrapper` fallback), `ShizukuRemoteProcess` has **no timed
  `waitFor`** (completion = stdout EOF + latch + timed await), and the provider needs the
  `${applicationId}.shizuku` authority plus `moe.shizuku.manager.permission.API_V23`
  (verified in the packaged manifest).

### W3 · Integration into the app
- `exec()`/`tap()`/`swipe()` routed through the injector; the humaniser drives the real tap
  loop; busy-spin `Thread.yield()` loop replaced; mode selector added to the main UI.
- Bugs fixed: B1 (root mode was dead code — `checkRoot()` had no caller), B2 (broadcast
  receiver registered without `RECEIVER_NOT_EXPORTED`, now behind a signature permission),
  B4 (infinite `showBall()` retry), B5 (profile format mismatch that silently dropped
  actions), B6/B7 (`su` `waitFor()` hang, drain-thread NPE), B8 (leaked overlay window).

### W4 · Shizuku-only, no root
- `RootFloatService` (the `TYPE_APPLICATION_OVERLAY` host that needs **no accessibility
  service**) rewired to inject through `InputInjector`. All `su` usage removed.
- `AUTO` resolves **Shizuku → accessibility**, never root; legacy `injectMode==2` maps to
  Shizuku so old prefs can't strand the user. `RootInputInjector` remains but is never
  constructed (grep: 0).
- Verified in the packaged dex: **zero** `su -c` / `/system/bin/su` strings.

### W-l10n · Full Chinese → English UI
- 270 distinct strings across ~30 files. One glossary, applied **longest-match-first** so
  concatenated sentences survive, plus a **full-width punctuation pass** (`（）、「」：，。＋`)
  which an ideograph-only regex misses.
- Sources **and** resources translated; the launcher label → "Whale Clicker"; the floating
  ball's artwork had a baked-in Chinese speech bubble (`不给token 就捣蛋`) — redrawn in English
  (original kept in `l10n/ball-backup/`).
- Verified: 0 CJK codepoints in the source tree **and 0 CJK strings in the shipped dex**.

### W-crash · "App closes the instant you open it"
- Root cause was ours: the rebuilt anti-tamper read `TracerPid:` with `substring(9)`, which
  starts on the colon → `NumberFormatException` → `catch (Throwable) { return false; }` → the
  gate was **always false** → every activity/service called `finish()` on launch.
- Fixed by replacing the method body (fail-open for our own builds), call sites untouched.
- Diagnosis note: this was *not* a crash. The process stayed alive while the activity
  finished — `dumpsys activity activities` showed the previous app still resumed and logcat
  showed no `Displayed <pkg>` line. `am start` "ok" is not proof the UI came up.

### W5 · Background survival (it was being killed and never returning)
- `START_STICKY` in both services + `startForegroundSafe()` re-applied on restart;
  `onTaskRemoved` restarts the service directly and schedules a 1 s alarm;
  `android:stopWithTask="false"`.
- **`inject.ShellGuard`** — a Shizuku-launched detached shell loop that revives the process if
  `pidof com.lcs.tapper` is empty (`am start … --ez watchdog 1`, which revives silently and
  `finish()`es without UI). User-toggleable; disarm removes the sentinel and kills the loop.
- Best-effort `cmd deviceidle whitelist +com.lcs.tapper` and `set-standby-bucket active`;
  the battery-exemption request now actually requests the exemption.
- `ProfileCodec` (`@2`) unified the 10/9/7/5-field profile variants — this is what was
  silently eating saved actions.
- Also fixed: B4 retry cap with backoff, B8 window close, B10 unbounded `ticket.log`,
  B12 fragile pref parsers, B13 dead `modeText()`, B14 uncancelled MainActivity callbacks.

### W6 · Landscape safety
- Causes found: hardcoded panel geometry (`dp(310)` width, `dp(150)` list height,
  `heightPixels - dp(140)`), no insets (windows use `FLAG_LAYOUT_IN_SCREEN`), no reaction to
  rotation, and a ball start position at `dp(620)` — literally off-screen in landscape.
- `OverlayBounds` (API 30+ `getCurrentWindowMetrics()` minus `systemBars|displayCutout`,
  `DisplayMetrics` fallback) + clamping everywhere; panel height = `min(content, usable −
  margins)` inside a `ScrollView`; `ComponentCallbacks` + `DisplayListener` re-layout the
  panel and re-clamp the ball/popups on rotation.

### W7 · Compact strip + non-blocking pick mode + looping recordings
- Panel rebuilt as an edge-docked strip with a collapsed bubble; heavy controls moved into a
  ⚙ sheet. **Pick mode**: while arming a target or recording, the strip/bubble/markers get out
  of the way and the capture layer is **fully transparent** (`0x00000000`, was a 27% dim) with
  one hint chip that also cancels.
- Recordings now store `loop = 0` (**∞**), the player honours `0 = infinite` / `N = cycles`,
  and a one-time migration (`recLoopMigrated_v1`) rewrites existing `loop==1` recordings so
  they loop too, preserving the action body verbatim.

### W8 · Toolbar polish (design review pass)
- Portrait strip: **280dp × 118dp, 2 rows** (was 330 × ~172, 3 rows). Landscape: a **single
  64dp row**. Both orientations are built by the *same* `addPlayRow`/`addIntervalRow`/
  `addTrailingIcons` methods, so the control set cannot drift; `＋ ⚙` fold into `⋯` when space
  is short.
- Colour semantics fixed: only **Stop** is red; collapse is neutral grey; deletion is red and
  lives only inside the sheet. Unlabelled mystery glyphs removed; every glyph has a
  `contentDescription`. Bubble: no glow, run state carried by a 3dp ring plus the counter.
- `dist/panel-mock.html` — self-contained review mock of all five states.

### W9 · Stop didn't stop
- Handler and worker loop were logically correct; two real causes were addressed:
  (a) `TapService` added its ticket draw/pick layers with **no field reference**, leaving an
  unremovable full-screen *touchable* window that swallowed taps — now tracked and removed;
  (b) a cross-host mismatch was possible (two hosts, two `running` flags, two balls) — now one
  `RunState` decides the button's state and one press stops whichever host runs.
- No tap can fire after a stop (check immediately before each `exec()`, plus an early-return
  guard), and every press now always reports: `Stopped` vs `Nothing is running`, with
  `Log.i("WhaleStop", …)` breadcrumbs.

### W10 · "Close the clicker" didn't close the app
- Root cause: Close only called `stopTap(); stopSelf()`, and three revival paths undid it —
  the sticky restart re-posted the ball, `onTaskRemoved` force-restarted + alarmed, and the
  watchdog relaunched the process in ~6 s.
- One `closeAppNow()` teardown now runs: stop any run → **disarm the watchdog first** →
  persist `userClosed` → tear down every overlay window → `stopForeground(true)` +
  cancel notification 1001 → `disableSelf()` in the a11y host → `stopSelf()` →
  `Process.killProcess()`.
- Every revival path is guarded by the flag: `onCreate`, `onStartCommand` (returns
  `START_NOT_STICKY`, no FGS/ball), `onTaskRemoved`, `ShellGuard.arm`, the watchdog launch,
  `ensureFloatService`, `reviveIfDead`, `TapService.onServiceConnected`.
  An explicit **launcher** launch clears the flag; the watchdog's `--ez watchdog 1` intent
  does not — so Close really closes and relaunching really relaunches.

---

## 5. Deliberate deviations from the original

- **Signature pin disabled** (`z/AbstractC0000a`): the fork is signed with a debug key, so the
  original release-cert SHA-256 can never match. The method is replaced wholesale and
  **fails open**; the restore snippet is in its comment.
- **`debuggable=true`** (debug build type). Fine for sideloading; not for distribution.
- Package id kept as `com.lcs.tapper` so it can be installed over the original build.

If you ever distribute this: change the application id, sign with your own release key, strip
`android:debuggable`, and re-enable a gate *you* control.

---

## 6. Unverified — nothing here has run on hardware

Everything was verified by building and by reading code; the build environment has no device.
Not yet observed on hardware:

- Shizuku permission grant, the reflective `newProcess`, `getUid()==2000`, and taps actually landing
- measured strip/sheet heights and the rotation re-layout
- pick mode: that the transparent layer captures the coordinate and markers pass taps through
- the recording-loop migration against real prefs; the live counter/cycle display
- watchdog arm/revive timing; `deviceidle` whitelist; background survival across a real
  ROM kill sweep
- `closeAppNow()` actually leaving the process dead (and that both services share one process)
- the live tap cadence of the humaniser on-device

First on-device checks worth running: `logcat -s WhaleGuard WhaleStop`,
`dumpsys window windows | grep com.lcs.tapper`, `pidof com.lcs.tapper`.

---

## 7. Third-party notes

- **Shizuku** (`dev.rikka.shizuku:api` / `:provider` 13.1.5) — Apache-2.0, resolved from the
  offline Gradle cache.
- The original app's code is the developer's; this fork exists for one user's private
  modification. The upstream certificate pin has been disabled, which means this build is
  **not** the original author's software and should not be represented as such.
