# WAVE10 REPORT — "Close the clicker" now actually closes the whole app

**Owner complaint this pass fixes:** *"closing the whole app not the clicker — the button in the
optional settings doesn't work"*. The `Close the clicker` item (⋯ More row **and** the ⚙ sheet's
Options row) only called `stopTap()` + `stopSelf()`, which the WAVE5 survival machinery (START_STICKY,
`onTaskRemoved`, and the Shizuku `ShellGuard` shell loop) instantly undid — so pressing Close looked
like a no-op / a flash-and-return.

**Status:** `:app:assembleDebug` **BUILD SUCCESSFUL, GRADLE_EXIT=0** — log
`/home/node/whale/build/build-wave10.log` (tail: `BUILD SUCCESSFUL in 49s` / `GRADLE_EXIT=0`).

**APK:** `/home/node/whale/build/app/build/outputs/apk/debug/app-debug.apk`
- sha256 `a64ea1f8ec669b31d85294ab180d8a80b9e05ffd01685641bb563e241e162828`
- `com.lcs.tapper` vc5 / vn1.0.4, minSdk 24 / targetSdk 35, debug-debuggable (unchanged).
- New code confirmed inside the packaged dex: `closeAppNow`, `hardTearDownOverlays`, `userClosed`,
  `"Closed · accessibility service disabled"` and all the `WhaleGuard` guard logs are present
  (`unzip -p app-debug.apk classes*.dex | strings | grep …`).

Build command (mandatory wrapper; limits unchanged `-Xmx2560m` / `workers=2` / `parallel=false`):
```
cd /home/node/whale/build && flock /home/node/whale/.build.lock bash -c \
  'JAVA_HOME=/home/node/jdk21 ./gradlew :app:assembleDebug --console=plain > build-wave10.log 2>&1; \
   echo "GRADLE_EXIT=$?" >> build-wave10.log'
```

**No device was touched.** No adb, no install, no launch, no screencap, no input, no logcat —
code reasoning + build only.

---

## 1. Files changed (one line each)

| File | Change |
|---|---|
| `com/lcs/tapper/inject/ShellGuard.java` | Added the shared `userClosed` flag (`KEY_USER_CLOSED` + `isUserClosed()/setUserClosed()`, stored in the existing `tap` prefs); `arm()` now **refuses to arm** while `userClosed` is set. |
| `com/lcs/tapper/RootFloatService.java` | **NEW `closeAppNow()`** (the single close path) + **NEW `hardTearDownOverlays()`**; `onCreate`/`onStartCommand`/`onTaskRemoved` now bail on `userClosed`; ⋯ More "Close the clicker" row re-wired to `closeAppNow()`. |
| `com/lcs/tapper/TapService.java` | **NEW `closeAppNow()`** (a11y twin, calls `disableSelf()`), **NEW `hardTearDownOverlays()`**, **NEW static `disableSelfIfConnected()`** (cross-host a11y disable); `onCreate`/`onServiceConnected`/`onStartCommand`/`onTaskRemoved` bail on `userClosed`; ⋯ More row re-wired. |
| `com/lcs/tapper/MainActivity.java` | Explicit launcher launch (onCreate + onNewIntent) **clears** `userClosed`; the watchdog launch (`--ez watchdog 1`) **does not** and **bails** when set; `reviveForWatchdog()` / `ensureFloatService()` / `reviveIfDead()` guarded. |
| `z/ViewOnClickListenerC0017s.java` | Case 14 (⚙ sheet Options "Close the clicker", Shizuku host) → `b.closeAppNow()`. |
| `z/RunnableC0005f.java` | Case 4 (the old delayed `stopSelf` of the same action) → `closeAppNow()` so it can never diverge. |
| `z/K.java` | Case 21 (⚙ sheet Options "Close the clicker", **a11y host**) → `b.closeAppNow()`. |

**Not touched (per scope):** strip/sheet visual design (WAVE8, approved), `OverlayBounds`, the
InputInjector/Humanizer/ProfileCodec modules, the recording loop, the disabled cert gate in
`z/AbstractC0000a.java`, `AndroidManifest.xml`, package id/signing, `res/*`, the Shizuku provider.
No `z/*` class renamed. All strings English. WAVE9's global stop (`RunState.requestStopAll()`) is
**built on**, not regressed.

---

## 2. The close sequence as implemented

`closeAppNow()` is one method per host; each step is its own `try/catch` so one failure cannot abort
the rest. Order (identical in `RootFloatService` and `TapService`):

```
 1. RunState.requestStopAll();                       // stop any run in EITHER host (WAVE9)
    (a11y twin also: stopTicket();)
 2. com.lcs.tapper.inject.ShellGuard.disarm(this);   // DISARM the watchdog FIRST
 3. com.lcs.tapper.inject.ShellGuard.setUserClosed(this, true);   // persist the flag
 4. hardTearDownOverlays();                          // tear down EVERY window of this host
    + the twin host's hardTearDownOverlays() if it is alive in the same process
 5. stopForeground(true);  nm.cancel(1001);          // clear the ongoing foreground notification
 6. disableSelf()                                    // a11y host always; Shizuku host via
                                                     // TapService.disableSelfIfConnected()
 7. toast("Closed" [· accessibility service disabled]);
    stopSelf();
    ui.postDelayed( killProcess(myPid), 350 );       // then, after a short delay, kill the process
```

Why **step 2 before step 3**: the `ShellGuard` shell loop relaunches the app ~5-6 s after
`pidof` comes up empty, so the sentinel/loop must be gone *before* the process actually dies.
Why **step 4 before step 7**: the 350 ms kill delay lets the posted removals/toast settle, but the
windows are also removed **synchronously** so the user never sees a 350 ms flash.

**`hardTearDownOverlays()` (both hosts)** removes — synchronously and idempotently — every overlay
window the host owns:
- reuses WAVE9's `dropCaptureLayers()` (pick mode `picker`, recording `recLayer`, and on a11y the
  ticket draw/pick `ticketPickLayer`);
- the standard close paths: `closePicker/closeMenu/closeSheet/closePanel/closePointPanel/
  closeProfiles/closeRecDetail/closeRecParams/closeRename` (+ a11y `closeKeywordPick/closeKwDialog/
  closeTicketPanel`);
- the ball (`ball`), the transient tip (`tipView`), the marks canvas (`marksView`) and the
  marker dots + swipe lines held in the `markDots` / `lineViews` lists;
- every captured top-level layer is also passed to `safeRemove()` as a synchronous safety net, then
  every field is nulled — **no window survives**.
Steps 4 is run for the **calling host** and, when the twin service instance is alive (both services
run in the **same `com.lcs.tapper` process**), for the twin too — so a Close from either host clears
the other host's windows as well.

**Step 6 cross-host detail:** because both services are in the same process, the Shizuku host's Close
calls `TapService.disableSelfIfConnected()`, which invokes `disableSelf()` on the live accessibility
service. The a11y host's Close calls `disableSelf()` on itself. Either way an enabled accessibility
service is disabled — Android would otherwise restart it forever, and `disableSelf()` also flips the
system setting so the framework will not rebind it.

---

## 3. Revival-path → guard table (every automatic starter)

`userClosed` = boolean `"userClosed"` in the shared `tap` SharedPreferences, set in step 3,
cleared **only** by an explicit launcher launch.

| # | Revival path | Where | Guard added |
|---|---|---|---|
| 1 | **START_STICKY restart** of the Shizuku host (null-intent redelivery) | `RootFloatService.onStartCommand` | if `userClosed` → log, **no `startForegroundSafe()`, no ball**, `stopSelf()` + `return START_NOT_STICKY` |
| 2 | **START_STICKY restart** of the a11y host | `TapService.onStartCommand` | same → `stopSelf()` + `START_NOT_STICKY` |
| 3 | **Process re-create** before `onStartCommand` (sticky restart re-runs `onCreate`, which calls `startForegroundSafe()` + re-posts the ball) | `RootFloatService.onCreate` | if `userClosed` → log, `stopSelf()`, return **before** `INSTANCE`/`startForegroundSafe()`/ball |
| 4 | Process re-create of the a11y host (would re-add the ball) | `TapService.onCreate` | same → `stopSelf()`, return before overlay |
| 5 | **`onTaskRemoved` direct restart + ~1 s alarm** (Shizuku host) | `RootFloatService.onTaskRemoved` | if `userClosed` → return immediately (no direct restart, no `AlarmManager` alarm) |
| 6 | **`onTaskRemoved` ~1 s self-revival alarm** (a11y host) | `TapService.onTaskRemoved` (`scheduleSelfRevival`) | if `userClosed` → return before scheduling |
| 7 | **Alarm already scheduled before Close** fires later | both `onStartCommand` | caught by guards #1/#2 (a stale alarm just dies with `stopSelf()`) |
| 8 | **`ShellGuard` shell watchdog loop** (`am start … --ez watchdog 1`) | `ShellGuard.arm` | refuses to arm while `userClosed` is set (+ `disarm()` in step 2 kills any already-armed loop and removes the sentinel) |
| 9 | **Watchdog launch of MainActivity** (`reviveForWatchdog`) | `MainActivity.reviveForWatchdog` + `onCreate` + `onNewIntent` | bails when `userClosed` **and does NOT clear the flag** |
| 10 | **`MainActivity.onResume` auto-start** (`autoApplyOnLaunch` → `ensureFloatService`) | `MainActivity.ensureFloatService` | skip when `userClosed` |
| 11 | **`MainActivity` dead-host revive** (`reviveIfDead`) | `MainActivity.reviveIfDead` | skip when `userClosed` |
| 12 | **Launcher re-arm of the watchdog** (`onResume → rearmIfEnabled`) | `ShellGuard.rearmIfEnabled` → `arm` | refuses (guard #8) |
| 13 | **Accessibility service reconnection** by the framework | `TapService.onServiceConnected` | if `userClosed` → `disableSelf()` and return (no overlay) |

Boot receiver / JobScheduler / WorkManager: **none exist** in the manifest or the source
(audited with `grep` over `app/src/main/java` and `AndroidManifest.xml`). The runtime
`cmdReceiver` (`z/F`, "com.lcs.tapper.CMD") can only act on an already-running service and is
guarded by our signature permission, so it is not a revival path.

**Injected-alarm / STOP_FOREGROUND note:** steps 1/3 in `onStartCommand` returning
`START_NOT_STICKY` also stop the framework from ever re-delivering that intent again.

---

## 4. Launcher-vs-watchdog intent distinction (the crux)

The **same** `MainActivity` is the launcher entry (`android.intent.action.MAIN`) **and** the one
component the shell watchdog is allowed to start (`am start -n com.lcs.tapper/.MainActivity
--ez watchdog 1`). The distinction is the `watchdog` boolean extra:

```java
// MainActivity.onCreate / onNewIntent
Intent launchIntent = getIntent();
boolean watchdogLaunch = launchIntent != null
        && launchIntent.getBooleanExtra("watchdog", false);   // <-- the whole distinction
if (watchdogLaunch) {
    if (ShellGuard.isUserClosed(this)) { finish(); return; }   // silent revive is BLOCKED
    reviveForWatchdog(); finish(); return;                     // normal silent revive (flag NOT cleared)
}
if (ShellGuard.isUserClosed(this)) {
    ShellGuard.setUserClosed(this, false);                     // explicit launch CLEARS the flag
}
```

- **Explicit launcher launch** (no `watchdog` extra): **clears** `userClosed` in both `onCreate`
  and `onNewIntent`, so `onResume → autoApplyOnLaunch → ensureFloatService()` then starts the
  overlay host normally and the app opens as before.
- **Watchdog launch** (`watchdog == true`): **never clears** `userClosed`; when the flag is set it
  logs `MainActivity: watchdog launch ignored - userClosed is set` and `finish()`es without drawing
  UI or starting any host. `reviveForWatchdog()` and `ensureFloatService()` additionally bail on the
  flag (defence in depth), so even a stray call cannot reopen a closed app.

This is exactly why the previous code was a no-op: the watchdog's `am start` re-created the overlay
host a few seconds after Close. Now the flag survives the process death that step 7 causes (it is on
disk), so the next watchdog relaunch is ignored — until the user genuinely taps the launcher icon.

---

## 5. What happens when the user presses Close

- **While a run is active:** step 1 (`RunState.requestStopAll()` + local stop) immediately clears the
  run in **either** host (WAVE9's global stop), so no tap fires after the press. Then the watchdog is
  disarmed, the flag set, every window removed, the notification cleared, and the process killed —
  the run cannot resume.
- **While the Shizuku watchdog is armed:** step 2 `ShellGuard.disarm(this)` deletes the sentinel and
  kills the loop pid via Shizuku **before** the process dies, so the loop cannot relaunch us; and even
  if a relaunch raced in, guard #8 (arm refuses) + guard #9 (watchdog launch bails) keep the app down.
- **While the accessibility service is enabled:** the Shizuku host's Close calls
  `TapService.disableSelfIfConnected()`; the a11y host's Close calls `disableSelf()` itself. Android
  stops restarting the service, and the toast reads
  `Closed · accessibility service disabled`. If a11y was not enabled the toast is just `Closed`.
- **Ordinary case (only the Shizuku host):** toast `Closed`, all windows gone, FGS notification
  cleared, `stopSelf()`, process killed ~350 ms later. Every revival path is then blocked by the flag.

---

## 6. UNVERIFIED without a device

**Nothing above was run on a device; every runtime behaviour is reasoned from code + compiled.** The
phone was not touched (no adb / install / launch / screencap / input / logcat).

Unverified:
- That the process actually ends and stays ended on the owner's ROM: `android.os.Process.killProcess`
  + `ShellGuard.disarm` are the intended mechanism, not observed. In particular, that the detached
  shell loop really disappears (`/data/local/tmp/…/watchdog.pid` killed) within the 350 ms window.
- That `disableSelf()` flips `enabled_accessibility_services` and the framework does not rebind
  `TapService` (a11y-only devices only — this host was never exercised on the earlier waves either).
- That both services truly share one process on-device so a single `killProcess` ends both, and that
  the cross-host `hardTearDownOverlays()` / `disableSelfIfConnected()` calls are safe at the actual
  moment of the tap (they are object calls on the same main thread; reasoned, not observed).
- The **exact** 350 ms window: whether the toast and all synchronous removals render before the kill
  (Toast is rendered by system_server so it should outlive the process — reasoned, not observed).
- That `START_NOT_STICKY` + the `onCreate` guard fully stop the framework's sticky restart on this
  specific ROM (WAVE5 showed it *did* reliably restart with `START_STICKY`).

**First things to check on-device** (when a device is available again):
1. Press Close → `logcat -s WhaleGuard` should show `closeAppNow: begin`,
   `hardTearDownOverlays: all overlay windows removed`, then `pidof com.lcs.tapper` empty and
   **staying empty** for ≥30 s with the watchdog ON.
2. `dumpsys window windows | grep com.lcs.tapper` → **no** overlay windows after Close.
3. `dumpsys notification` → the `float_svc` (id 1001) notification gone.
4. Re-open via the launcher → `MainActivity: explicit launch -> cleared userClosed` and the ball
   returns normally (no permanent lock-out).
5. a11y enabled + Close from the Shizuku sheet → toast mentions "accessibility service disabled" and
   `Settings.Secure enabled_accessibility_services` no longer lists `com.lcs.tapper`.
