# WAVE5 REPORT — background survival (sticky + onTaskRemoved + Shizuku watchdog) and the deferred bugs

**Goal:** make the Whale Clicker fork *survive in the background* on the user's aggressive-ROM phone
(it was killed and never came back, even with the battery exemption granted) and close the deferred
items from `report-bugs.md`. Deliverables: STICKY/restart-safe lifecycle in both services,
`onTaskRemoved` revival, a Shizuku-powered detached shell watchdog (with a user toggle + stop),
a proper battery-exemption request plus best-effort `deviceidle`/standby-bucket whitelisting,
and bugs B5/B4/B8/B10/B12/B14/B15.

**Status:** `:app:assembleDebug` **BUILD SUCCESSFUL, GRADLE_EXIT=0** — log
`/home/node/whale/build/build-reliability.log` (tail: `BUILD SUCCESSFUL in 6s` / `GRADLE_EXIT=0`).

**APK:** `/home/node/whale/build/app/build/outputs/apk/debug/app-debug.apk`
- sha256 `4dea6d78ead887371d243f08a2400d6c1e678f57cf987767eddbcc800cdbfc67`
- `com.lcs.tapper` vc5 / vn1.0.4, debug-debuggable, minSdk 24 / targetSdk 35.

Build command (mandatory wrapper, limits unchanged `-Xmx2560m`/`workers=2`/`parallel=false`):
```
cd /home/node/whale/build && flock /home/node/whale/.build.lock bash -c \
  'JAVA_HOME=/home/node/jdk21 ./gradlew :app:assembleDebug --console=plain > build-reliability.log 2>&1; \
   echo "GRADLE_EXIT=$?" >> build-reliability.log'
```

---

## 1. Files changed (file → what changed)

| File | Change |
|---|---|
| `com/lcs/tapper/ProfileCodec.java` | **NEW.** The single canonical (de)serialiser for action lists (`acts`, `prof_*`, recorded bodies). Always 10 comma fields + a version tag `@2;`; tolerant decode of the legacy untagged 10/9/7/5-field variants; skips malformed entries (never falls through). Backs B5 + B12. |
| `com/lcs/tapper/inject/ShellGuard.java` | **NEW.** Shizuku detached shell watchdog: installs/kills the revival loop, sentinel + pidfile, toggle persistence, readiness guard (silent no-op without Shizuku), best-effort `deviceidle whitelist` + `set-standby-bucket`. |
| `com/lcs/tapper/TapService.java` | `onStartCommand`→`START_STICKY` (re-ensures overlay, null-intent safe); `onTaskRemoved` + one-shot alarm self-revival; `save()/dumpActs()/load()/loadProfile()/loadRecordProfile()/countOf()/saveRecordProfile()/rec-detail count` routed through `ProfileCodec`; **`logBook()` deleted** and `logTicket()` size-capped (B10); `modeText()` returns the live backend (B13); `circleAvatar()` cached. |
| `com/lcs/tapper/RootFloatService.java` | `onStartCommand`→`START_STICKY` + re-applies `startForegroundSafe()`; `onTaskRemoved` = direct `startForegroundService` + one-shot alarm; all profile/acts readers+writers routed through `ProfileCodec`; `circleAvatar()` cached. |
| `com/lcs/tapper/MainActivity.java` | `watchdogCard()` UI + `toggleWatchdog()`/`updateWatchdogBtn()`; watchdog-intent handling in `onCreate`/`onNewIntent` (`reviveForWatchdog()` starts the host and `finish()`es with no UI); `openBatterySettings()` requests the exemption only when not held (falls back to the optimisation list); single cancellable `Handler ui` + `onPause`/`onDestroy` `removeCallbacksAndMessages(null)` and null-guarded `refresh()` (B14); re-arms the watchdog in `onResume`. |
| `app/src/main/AndroidManifest.xml` | `android:stopWithTask="false"` on both `RootFloatService` and `TapService`. |
| `tests-jvm/profilecodec/{ProfileCodecTest.java, android/util/Base64.java}` | **NEW** JVM harness + Base64 shim that compiles the *shipped* `ProfileCodec.java` and runs it against the real device profile strings. |

No obfuscated `z/*` class was renamed. Panel/popup layout-building code was **not** touched. Package
id, signing and the cert-gate neutralisation are unchanged.

---

## 2. What the three survival mechanisms do

1. **STICKY lifecycle (both services).** `onStartCommand` returns `START_STICKY`, immediately
   re-applies the host (foreground notification for `RootFloatService`, overlay ball for both) and
   returns fast. On a sticky restart the framework delivers a **null Intent**; both services handle
   `intent == null` and still bring the overlay/notification up.
2. **`onTaskRemoved` (both services).** Swiping the task from recents re-ensures the overlay, then
   (a) directly (re)starts the service (`startForegroundService` on 26+) and (b) schedules a ~1 s
   one-shot `AlarmManager` `PendingIntent` back to the service (`setExactAndAllowWhileIdle` when
   exact alarms are permitted, `set` otherwise) — belt and braces.
3. **Shizuku watchdog (`ShellGuard`).** With Shizuku ready it launches a **detached** loop as the
   shell uid (uid 2000) that outlives our process:
   ```
   while [ -f "<app-external-files-dir>/watchdog.enabled" ]; do
     pidof com.lcs.tapper >/dev/null 2>&1 || \
       am start -n com.lcs.tapper/.MainActivity --ez watchdog 1 >/dev/null 2>&1
     sleep 5
   done
   ```
   launched with `nohup sh -c '<loop>' >/dev/null 2>&1 & echo $! > <pidfile>`. It is the one
   component the shell is allowed to start — `MainActivity` (exported) with the `watchdog` extra —
   which in `onCreate` starts the host and `finish()`es **before drawing any UI**. **Toggle:** app →
   "Background watchdog (Shizuku)" card → *"Watchdog: ON/OFF · tap to …"* (persisted as the boolean
   `shizukuWatchdog` in the `tap` prefs). **Stop:** removes the sentinel **and** kills the recorded
   pid, so no loop is left behind. **Guard:** if Shizuku is absent/unauthorised the whole path is a
   silent no-op.

---

## 3. Verification on the live device (vivo V2032, Android 12 / API 31)

Device reachable at `127.0.0.1:15038`; `Shizuku` server running as uid 2000 (adb backend).

**(a) Build green + install + clean launch, no FATAL**
```
$ adb install -r -d app-debug.apk            → Success
$ adb shell am start -n com.lcs.tapper/.MainActivity
$ adb logcat -d | grep Displayed             → I ActivityTaskManager: Displayed com.lcs.tapper/.MainActivity: +2s439ms
$ adb logcat -d | grep -icE "FATAL EXCEPTION|ANR in com.lcs.tapper"   → 0
$ adb shell dumpsys window windows | grep com.lcs.tapper  → two TYPE_APPLICATION_OVERLAY windows (the ball) up
```
`RootFloatService` auto-start on launch also confirms **Shizuku readiness end-to-end**
(`LOG: RootFloatService.onStartCommand sticky=intent … startId=1/2`), previously UNVERIFIED.

**(b) STICKY revive — kill the process, it comes back (null-intent restart)**
```
$ adb shell am crash com.lcs.tapper                 # kills the process (new pid appears)
$ adb logcat -d | grep WhaleGuard
  I WhaleGuard: RootFloatService.onStartCommand sticky=null-intent flags=0 startId=3
$ adb shell dumpsys activity services | grep -c RootFloatService   → 3
$ adb shell dumpsys activity processes | grep 16148 → Proc #11: prcp  F/S/FGS  … com.lcs.tapper (fg-service)
```
The `null-intent` + incrementing `startId` is exactly the framework's STICKY redelivery; the
foreground notification is re-applied and the host is a `fg-service` again.

**(c) Recents-swipe path (`onTaskRemoved`)** — `am task remove` is not present on this ROM, so the
task was removed with `am stack remove <taskId>`:
```
$ adb shell am stack remove 7175
$ adb logcat -d | grep WhaleGuard
  I WhaleGuard: RootFloatService.onTaskRemoved -> direct restart + alarm
  I WhaleGuard: RootFloatService.onStartCommand sticky=intent flags=0 startId=6
  I WhaleGuard: RootFloatService.onStartCommand sticky=intent flags=0 startId=7   # ~1 s alarm fired
$ adb shell dumpsys activity activities | grep -c lcs.tapper/.MainActivity → 0    # task gone
$ adb shell dumpsys activity services   | grep -c RootFloatService        → 3     # clicker still up
$ adb shell pidof com.lcs.tapper                                          → unchanged (process survived)
```

**(d) Watchdog arm → kill → revive → disable (no zombies).**
Arming (via the app's own re-arm path, `onResume → ShellGuard.rearmIfEnabled → arm`):
```
I WhaleGuard: ShellGuard.arm: launched loop sentinel=/storage/emulated/0/Android/data/com.lcs.tapper/files/watchdog.enabled
              pidfile=…/watchdog.pid -> ShellResult{ok=true, exit=0, timedOut=false, …}
$ adb shell run-as … (files present)   → watchdog.enabled (0 B), watchdog.pid (6 B, pid=13371)
$ adb shell cat /proc/13371/cmdline
  sh -c while [ -f "…/watchdog.enabled" ]; do pidof com.lcs.tapper >/dev/null 2>&1 || \
        am start -n com.lcs.tapper/.MainActivity --ez watchdog 1 >/dev/null 2>&1; sleep 5; done
$ adb shell ps -A | grep 13371
  shell  13371  1  … S sh          # uid=shell, ppid=1 → detached, outlives the launcher
```
Revive after a hard kill:
```
$ adb shell am crash com.lcs.tapper
t=3s pid=''      # dead
t=6s pid='13515' # back
I WhaleGuard: MainActivity: watchdog launch -> revive host + finish (no UI)
I WhaleGuard: RootFloatService.onStartCommand sticky=null-intent flags=0 startId=3
```
Steady-state check (45 s window, app alive): exactly **1** revive event — no spam; `pidof` succeeds
and the loop sleeps quietly.
Disable via the **real UI toggle** ("Watchdog: ON · tap to disable"):
```
I WhaleGuard: ShellGuard.disarm: sentinel+pid removed -> ShellResult{ok=true, exit=0, …}
$ ls …/files/ | grep watch          → NO WATCHDOG FILES
$ adb shell ps -A | grep 'sh -c while' → NO LOOP PROC
$ prefs tap.xml | grep shizukuWatchdog  → <boolean name="shizukuWatchdog" value="false" />
```
No zombie loop, no leftover files. Cleanup of all scratch artifacts on the device was performed.

**(e) Battery / keep-alive state**
`refresh()` shows *"Background running: allowed (unrestricted)"* (`ignoringBattery()==true` — the
existing grant was not regressed) and the battery button now issues
`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (`package:…`) only when the exemption is **not** held,
falling back to `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`. The watchdog's best-effort shell
commands landed: `cmd deviceidle whitelist` now lists `user,com.lcs.tapper,11817`.

---

## 4. Bugs: fixed vs deferred

| Bug | Status | Evidence |
|---|---|---|
| **B5** profile-format mismatch (data loss) | **FIXED** | One `ProfileCodec` (10-field + `@2;` version tag) used by *both* services for acts/profiles/recordings; both readers tolerant of the old 9/7/5-field form. JVM harness against the **real device strings** → `ALL CHECKS PASSED` (rec_Combo1 = 9 actions, rec_Combo2/acts = 19, first entry fields exact, 10-field round-trip incl. keyword). Live proof: the app rewrote the legacy `acts` pref — `name="acts">@2;0,1466,608,0,0,1585,1,57,0,;…`. |
| **B4** `showBall` infinite 800 ms retry | **ALREADY FIXED / verified** | `z/S.java` case 3 and `z/RunnableC0016q.java` case 6 cap at 3 tries then toast; `showBall()` resets `ballRetries=0` on success. Not changed this wave. |
| **B8** `kwDialog` overwritten w/o closing → leaked window | **ALREADY FIXED / verified** | `openTicketProfiles`, `showSmallDialog`, `showZoneInput` all call `closeKwDialog()` first. Not changed this wave. |
| **B10** unbounded `ticket.log` + dead `logBook` | **FIXED** | `logBook()` deleted; `logTicket()` truncates (`TICKET_LOG_CAP = 256 KB`) before appending. |
| **B12** parser falls through to a stale object | **FIXED** | `ProfileCodec.decode()` skips any entry whose field count isn't 10/9/7/5; harness asserts a malformed middle entry is skipped, not duplicated. |
| **B13** dead/stale `modeText()` | **FIXED** | `TapService.modeText()` now returns the live `injectModeLabel()` (mirrors `RootFloatService`). |
| **B14** uncancelled MainActivity callbacks | **FIXED** | One `Handler ui`; `onPause`/`onDestroy` `removeCallbacksAndMessages(null)`; `pollServiceAlive` and the `onResume` refresh post on it; `refresh()` null-guards the status views. |
| **B15** empty `onAccessibilityEvent`/`onInterrupt` + a11y flag fingerprint | **DEFERRED (low/style)** | The no-op handlers are left as-is; the `flagRequestFilterKeyEvents` / `packageNames` hardening is the **B9** detection item and is out of scope here. |
| B9 (a11y-service fingerprint), B11 (cert gate) | **DEFERRED / already neutralised** | B9 out of scope (Shizuku mode runs with a11y off); B11 was neutralised in an earlier wave and is untouched. |
| Item 6 "keep the process cheap" | **DONE (audit + one fix)** | `circleAvatar()` now caches its bitmap (was decode+scale+2 allocs per toast/tip) in both services. Remaining per-tap allocations (the injector's `input …` command string, `Humanizer.jitter`'s tiny `int[]`) are inherent to the one-shot-Shizuku design documented in `INTEGRATION.md §8` and are not egregious at clicker cadence. **No wake lock added** (per instruction). |

---

## 5. Still unverified / caveats

- **`TapService` (accessibility host) lifecycle is code-complete but not runtime-exercised** — this
  device runs in Shizuku mode with the accessibility service **off**, so its `onStartCommand`/
  `onTaskRemoved` never fired here. `RootFloatService` (the active host) is fully exercised.
- **Watchdog revival of the a11y host**: the watchdog's `am start` can only reach the exported
  `MainActivity` (our services are `exported="false"`; `am start-foreground-service` from shell is
  refused: *"Requires permission not exported from uid 11817"*). In Shizuku mode this is fine; with
  a11y-only the accessibility service is restarted by the framework, not by the watchdog.
- **`am crash` / `am stack remove` were used to stimulate the kill and the recents-swipe** because
  this ROM's `am` has no `task remove` and shell (uid 2000) cannot `kill` our app process
  (`kill: Operation not permitted`). These are faithful simulations of a process kill and a task
  removal, not the ROM's own lmkd sweep.
- **B10's cap** is code-verified only (needs a sustained ticket run to grow the file past 256 KB).
- **Long-run stability** of the watchdog loop across a real Shizuku server restart / reboot is not
  measured (the loop is a child of the Shizuku shell; if the adb/Shizuku backend dies the loop can
  die with it). Boot-persistence is not implemented.
- `am`-level `deviceidle whitelist` succeeded; the standby-bucket command returned silently
  (accepted), not independently read back beyond the whitelist listing above.
