# com.lcs.tapper — Architecture Map

Decompiled sources: `/home/node/whale/jadx/sources/com/lcs/tapper/*.java` (+ helper classes in `/home/node/whale/jadx/sources/z/`).
Manifest: `/home/node/whale/apktool/AndroidManifest.xml`. Original: `/home/node/whale/base.apk`.

`com.lcs.tapper` = "鲸鲸连点器" (Whale auto-clicker): an accessibility-service auto-tapper with a floating overlay ball, plus a separate ROOT foreground service that reproduces the same UI and injects via a persistent `su` shell. All UI is built programmatically (no XML layouts except the accessibility config). Obfuscated helper classes live in package `z` and are referenced here only where a `com.lcs.tapper` class depends on them.

---

## 1. Data model

All state lives in a single private SharedPreferences file: `getSharedPreferences("tap", 0)` (MODE_PRIVATE). Confirmed at `MainActivity.java:473`, `TapService.java:3930`, `RootFloatService.java:2844`, `TicketWordActivity.java:69`, `MainActivity.java:276`.

### 1.1 Exact keys (union of every get/put in the app)

| Key | Type | Default | Meaning | Evidence |
|---|---|---|---|---|
| `interval` | int | 500 | global speed (ms) between actions | TapService.java:1333 |
| `showMarks` | bool | true | draw dots/lines overlay | TapService.java:1334 |
| `correctOffset` | bool | false | apply screen offset correction | TapService.java:1338 |
| `offsetX`, `offsetY` | int | 0 | offset correction amounts | TapService.java:1339-1340 |
| `execMode` | int | 0 | 0 = accessibility, 1 = root injection | TapService.java:1335 |
| `speedScale` | float | 1.0 | combo speed multiplier | TapService.java:1336 |
| `loopTotal` | int | 0 | combo loop count (0 = ∞) | TapService.java:1337 |
| `panelMode` | int | 0 | 0 = normal panel, 1 = ticket panel | TapService.java:3795 |
| `panelX`, `panelY` | int | width/2, 150dp | floating panel position (px) | TapService.java:1747, z/W.java:40 |
| `runMode` | int | 0 | MainActivity auto-start mode | MainActivity.java:475 |
| `defSpeed` | int | 50 | default speed for a new point | MainActivity.java:280 |
| `defTimes` | int | 0 | default loop count for a new point | MainActivity.java:280 |
| `defTouch` | int | 10 | default touch duration for a new point | MainActivity.java:280 |
| `defJitter` | int | 3 | default random offset (px) for a new point | MainActivity.java:280 |
| `ticketSpeed` | int | 18 | ticket mode speed (ms) | TapService.java:2394 |
| `ticketTouch` | int | 10 | ticket mode touch duration (ms) | TapService.java:2398 |
| `acts` | String | "" | the current action list (see 1.2) | TapService.java:1341, :3057 |
| `prof_names` | String | "" | `'|'`-joined saved-profile names | TapService.java:2598 |
| `prof_<name>` | String | "" | one saved profile (action list) | TapService.java:1379, :3085 |
| `rec_names` | String | "" | `'|'`-joined recording names | TapService.java:2698 |
| `rec_<name>` | String | "" | `scale#loop#<actions>` | TapService.java:1412, :3136 |
| `ticket_prof_names` | String | "" | `'|'`-joined ticket-profile names | TapService.java:3774 |
| `ticket_prof_<name>` | String | "" | `speed#touch#<zones>` | TapService.java:291, :302 |
| `ticket_zones` | String | "" | ticket recognition zones (see 1.4) | TapService.java:2902 |

### 1.2 Action format (`a0` for accessibility, `H` for root — same 9 ints)

Class `z/a0.java` (accessibility variant) and `z/H.java` (root variant) are field-identical; a0 has an extra `String j` (keyword).

Field order: `a, b, c, d, e, f, g, h, i, [j]`
- `a` = type: `0`点击 tap, `1`滑动 swipe, `2`双击 double-tap, `3`长按 long-press(800ms), `4`长按10秒 long-press(10s), `5`主页键 home, `6`返回键 back, `7`打开通知栏 notifications (`TapService.java:98`, `NAMES[]`).
- `b,c` = primary x,y (tap point / swipe start); `d,e` = secondary x,y (swipe end).
- `f` = per-action interval ms (0 → fall back to global `interval`).
- `g` = repetitions (worker treats `<=0` as "-1" = forever, `RunnableC0014o`).
- `h` = touch duration ms (`a0.a()` / `H.a()` returns 80 if ≤0, `z/a0.java:37-43`).
- `i` = positional jitter px.
- `j` = keyword text (accessibility only); a tap only fires if the keyword is found on screen near the point (`keywordOk`, `TapService.java:1269`).

On-disk string (`TapService.save`): entries joined by `';'`, fields by `','`; the keyword is stored Base64(NO_WRAP)-encoded in the last field. `TapService.save()` therefore writes **10** comma-fields (`TapService.java:3049-3053`); `RootFloatService.dumpActs()/save()` writes only **9** (no keyword, `RootFloatService.java:565-589`, `:2400-2424`). `load()` parsers accept 10/9/7/5 fields (accessibility, `TapService.java:1346-1370`) vs 9/7/5 (root, `RootFloatService.java:993-1011`), and the two `countOf()` helpers disagree (`TapService.java:695` counts 10/9/7; `RootFloatService.java:487` counts 9/7). This asymmetry is a real defect (see bug report B5).

### 1.3 Recording profiles

`rec_<name>` = `"<scale>#<loop>#<actions>"`, e.g. `"1.0#1#0,100,100,0,0,300,1,80,0;"` (`TapService.java:3136`, parsed at `:1416`; helpers `curScaleOf`/`curLoopOf` `:703-718`, edited by `setRecParam` `:3185`). Exactly 3 '#'-split fields because the action list itself contains no `#`.

### 1.4 Ticket zones (`ticket_zones`)

Zones joined by `';'`; fields by `','`: `"<l>,<t>,<r>,<b>,<b64 keyword>,<mode>"`.
- Drawn keyword rectangle: `"l,t,r,b,"` + keyword added later (`z/P.java:62`, then `setZoneKeyword` `TapService.java:3198-3225`, and `TicketWordActivity.save`).
- Direct-click zone (no keyword): `"x,y,x,y,,1"` (`z/N.java:28`), `mode=1`.
- Reader `zoneRects()` returns `int[]{l,t,r,b,mode}` (`TapService.java:3891-3915`); `zoneKeyword()` returns the Base64-decoded keyword (`:3869-3888`). Ticket blank-input dialog is `showZoneInput` (`:3375`).

### 1.5 Ticket profiles

`ticket_prof_<name>` = `"<speed>#<touch>#<zones>"` (`z/M.java:40-51`, applied by `applyTicketProfile` `TapService.java:290-308`). Separate name list `ticket_prof_names`.

### 1.6 Log file

`getExternalFilesDir(null)/ticket.log`, appended on every ticket hit (~1/s, throttled by `lastDbgAt`), never rotated (`TapService.java:1460-1471`, `dbgTicket` `:721-729`). `logBook` (`:1447`) is a byte-identical, never-called duplicate.

---

## 2. Runtime structure

Manifest (`AndroidManifest.xml`): permissions REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, SYSTEM_ALERT_WINDOW, FOREGROUND_SERVICE, FOREGROUND_SERVICE_SPECIAL_USE (:3-6). Components:
- `.MainActivity` — exported launcher (:11).
- `.TapService` — `AccessibilityService`, `exported="true"`, `permission=BIND_ACCESSIBILITY_SERVICE`, meta-data `@xml/tap_service` (:20-25).
- `.RootFloatService` — `exported="false"`, `foregroundServiceType="specialUse"`, property subtype "screen tap automation" (:8-10).
- `.RenameProfileActivity` / `.PointEditActivity` / `.TicketWordActivity` — non-exported, excluded from recents (:17-19).

### MainActivity
- License/signature gate first: `if (!AbstractC0000a.a(this)) finish();` (`:468`).
- Builds the entire UI in code (status card, "打开无障碍设置" button, battery button, 抢票 card, advanced-params card). `applyHighRefresh()` sets `preferredRefreshRate` to the highest supported mode (:59-75).
- Starts the accessibility-enable/settings flow with root: `isServiceOn()` reads `Settings.Secure "enabled_accessibility_services"` (:238-255); `RunnableC0002c` runs `su -c "settings put secure enabled_accessibility_services '...'"` (`z/RunnableC0002c.java:62-96`).
- `autoApplyOnLaunch()` (static `sAutoApplied` guard) and `reviveIfDead()` (throttled to once / 8 s) fire on `onResume` (:86-92, :367-377).
- Polls `TapService.isConnected()` (static INSTANCE) via `pollServiceAlive` (:301-310) to detect the service coming up.

### TapService (AccessibilityService)
- Static `volatile INSTANCE` (:97) is the connection flag (`isConnected()` `:1265`).
- `onCreate` (:3922): license gate → `stopSelf` if fail; sets INSTANCE; grabs WindowManager; `load()`; registers `cmdReceiver` for `"com.lcs.tapper.CMD"` (RECEIVER_NOT_EXPORTED on API≥33, `:3932-3940`); posts `new S(this,3)` = show the floating ball (`z/S.java:34-41`).
- `onServiceConnected` (:3964): ORs service flags `256|32` (= FLAG_REQUEST_ACCESSIBILITY_BUTTON | FLAG_RETRIEVE_INTERACTIVE_WINDOWS) and posts `S(this,7)` (ensure ball + `refreshMarks`).
- `onDestroy` (:3945): `stopTap()`, close picker/menu/panel, posts `S(this,8)` (removes ball + all overlay layers), unregisters receiver, clears INSTANCE.
- Accessibility XML (`apktool/res/xml/tap_service.xml`): `typeWindowStateChanged`, `canRetrieveWindowContent=true`, `canPerformGestures=true`, flags `flagDefault|flagRequestFilterKeyEvents|flagRetrieveInteractiveWindows`; **no `android:packageNames` restriction**.

### RootFloatService (foreground Service)
- Static INSTANCE; `onBind` returns null (no Binder).
- `onCreate` (:2834): license gate; `startForegroundSafe()` (channel `float_svc`, id 1001, `Root 模式运行中`, `:2633-2652`); spawns a `"root-check"` thread (`RunnableC0016q(this,1)`) that calls `rootUsable()` and, if root is missing, posts `RunnableC0005f(this,3)` = toast + `stopSelf` (`z/RunnableC0016q.java:39-42`, `z/RunnableC0005f.java:33-36`); another thread (`RunnableC0016q(this,3)`) calls `checkRoot()` and posts `RunnableC0004e(...,2)` to set `execMode` (`z/RunnableC0016q.java:56-58`, `z/RunnableC0004e.java:66-70`).
- Same overlay UI as TapService but rendered with TYPE_APPLICATION_OVERLAY windows; root injection through a persistent `su` shell.

### PointEditActivity / RenameProfileActivity / TicketWordActivity — LEGACY / DEAD
`startActivity` for these three is never called anywhere in `com.lcs.tapper` or `z` (grep: only class definitions + `EXTRA_*` constant references + their own finish handlers). The overlay re-implements their function (in-window point editor `openPointPanel`, in-window rename `openRename`, in-window keyword `showZoneInput`). They remain in the manifest but are unreachable. `TicketWordActivity` still base64-encodes/decodes the zone keyword field (`:25-52`, `:71-80`) both via NO_WRAP Base64, i.e. the "ticket word" is just the zone keyword, not an activation code.

---

## 3. Overlay / window management

- **Window types:** TapService uses `type = 2032` = `TYPE_ACCESSIBILITY_OVERLAY` (legal for an accessibility service); RootFloatService uses `type = 2038` = `TYPE_APPLICATION_OVERLAY` (requires SYSTEM_ALERT_WINDOW). (`TapService.java:208,2562`; `RootFloatService.java:189,1906`.)
- **Flags:** most overlays use `flags = 264` (`FLAG_LAYOUT_IN_SCREEN(0x100) | FLAG_NOT_FOCUSABLE(0x8)`); mark dots / lines / full-screen marks layers use `264|16 = 280`, i.e. add `FLAG_NOT_TOUCHABLE` so they are click-through (`TapService.java:1255,244`; `RootFloatService.java:929,225`); the rename layer uses `288` (adds `FLAG_NOT_TOUCH_MODAL`) plus `softInputMode` for the IME (`TapService.java:2250-2253`).
- **LayoutParams helper:** `overlayParams(w,h,gravity,x,y)` (`TapService.java:2561-2568`) and `applyRate()` which sets `preferredRefreshRate` to the max supported display mode (`TapService.java:267-287`).
- **DPI:** every coordinate is raw px from `MotionEvent.getRawX/getRawY()`; dp conversion is a single per-service `dp(float) = f*density + 0.5` (`TapService.java:781-784`, `RootFloatService.java:551-554`). No independent per-window density handling; `FLAG_LAYOUT_NO_LIMITS` is not used.
- **Overlay view set** (all fields on the service): floating `ball`; `marksView` (full-screen `z/J` custom View); `markDots` (`z/b0` in a11y / plain TextView in root) + parallel `dotLps`; `lineViews` (`z/c0` / `z/I` line View) + `lineMap`/`lineLpMap`; and a family of FrameLayout "layers": `panel, menu, picker, pointPanel, profLayer, recLayer, recParamLayer, recDetailLayer, renameLayer, kwDialog, kwLayer, ticketPanel, tipView`.
- **Lifecycle of overlays:** each `open*` adds a view to the WindowManager and stores it in a field; each `close*` nulls the field and posts the removal to the main handler (`TapService.java:492-582`); `onDestroy` sweeps everything via `S(this,8)` (`z/S.java:76-109`). There is **no view pool / recycling** — every panel open rebuilds its view tree.
- **Leak/race risks (detail in bug report):** layer fields are overwritten without always closing the previous layer (e.g. `kwDialog` is reused by `openTicketProfiles`/`showSmallDialog`/`showZoneInput`), and several `postDelayed` callbacks are never cancelled.

---

## 4. Injection paths

**Accessibility (dispatchGesture)** — requires `canPerformGestures=true`:
- `tap(x,y,ms)` builds a `GestureDescription` stroke and waits for completion via a `CountDownLatch` callback (`TapService.java:3624-3655`).
- `swipe(...)` (`:3608-3622`) and `doubleTap(...)` (`:763-779`) build strokes; all wrapped in try/catch.
- Global actions via `performGlobalAction` for home/back/notify (`:1052-1062`).

**Root (`su -c input ...`)**:
- `suExec(cmd)` = `Runtime.getRuntime().exec(new String[]{"su","-c",cmd}).waitFor()` (`TapService.java:3601-3606`); `rootTap`/`rootSwipe` build `input tap`/`input swipe` (`:2988-3000`).
- RootFloatService ALSO supports a persistent shell: `ensureSu()` spawns `su`, keeps `suProc`/`suIn`, and `suExecFast()` writes commands to its stdin (`RootFloatService.java:654-671`, `:2770-2797`), with two drain threads for stdout/stderr (`z/RunnableC0016q.java:121-126`). Global actions (home/back/notify) there still call the blocking `suExec`.

**Which wins:** `exec()` picks root only if `execMode == 1 && rootOk != null && rootOk.booleanValue()`, else accessibility (`TapService.java:1013,1025,1034,1043`; `RootFloatService.java:726-755`).
- `execMode` default 0 = accessibility.
- In **RootFloatService**, a background check sets `execMode=1` when root is usable, so root injection is the active path there.
- In **TapService**, `rootOk` is only set inside `checkRoot()` (`TapService.java:416-439`), and **`checkRoot()` has no caller anywhere** → `rootOk` stays `null` → the accessibility service NEVER uses the root path even when `execMode==1` (see bug B1).
- Note also that the ticket loop always uses accessibility `tap()` (`z/S.java:156,168`), ignoring root mode.

---

## 5. Threading model

- **Main/UI handler:** `private final Handler ui = new Handler(Looper.getMainLooper())` on both services (`TapService.java:128`, `RootFloatService.java:111`). Every WindowManager add/remove/update and every view mutation is posted here; helper runnables check `Looper.myLooper()==Looper.getMainLooper()` before running directly (`clearMarkViews` `:483-490`, `hideBallIcon` `:1241-1248`).
- **Tap worker:** one `Thread("tap-worker")` per run; the loop is `z/RunnableC0014o` case 6 (accessibility, `:124-191`) / case 3 (root, `:54-109`). It iterates the action list, honours per-action `g` (remaining count, `-1` = ∞), computes `delay = max(interval | action.f, minGap(type)) / speedScale`, sleeps, and on completion posts `RunnableC0004e` back to the UI thread. The accessibility variant sleeps then **busy-spins with `Thread.yield()` until the target uptime** (`:154-165`).
- **Ticket thread:** `Thread("ticket-run")` running `z/S` case 1 (`z/S.java:143-179`) — loop over zones, `tap()` + `sleepQuiet()`.
- **Root helpers:** a `"root-check"` thread and the `su` drain threads in RootFloatService (`:2842,2855,663-664`).
- **MainActivity:** root/a11y settings work on ad-hoc `new Thread(...)` (`:91,147,156,163,376`); polling and animation on the main-looper Handler.
- **Delays:** everywhere via `Handler.postDelayed` (panel close 170 ms, ticket reopen 180/240 ms, ball retry 800 ms, tip 1800 ms, IME 220-350 ms, freespin 16 ms during pop animations). `sleepQuiet()` = `Thread.sleep` (interrupt-aware).

---

## 6. Inter-component communication

- **Broadcast:** action `"com.lcs.tapper.CMD"`, extra `"cmd"` ∈ {`start, stop, clear, add, panel, close, rename, offset, ticket`} handled by the receiver `z/F` (the field named `cmdReceiver` on both services, `TapService.java:164` / `RootFloatService.java:144`; logic `z/F.java`). Sent from the MainActivity ticket button with `setPackage(getPackageName())` (`z/ViewOnClickListenerC0006g.java:42-45`). `add` carries extras `type,x,y,x2,y2,iv,times`; `offset` carries `on,dx,dy`.
- **Static accessors** (no Binder — `RootFloatService.onBind` returns null): `TapService.INSTANCE` + `getAct/putAt/removeAt/renameProfile/globalInterval/simpleTap` (`:1218-1239, 2609-2626, 2883-2898, 2946-2952, 3446-3452`); identical set on `RootFloatService`. Activities/other components use these to read and mutate the live action list.
- **Intents to Activities:** none (the three Activities are never started).

---

## 7. Persisted-state / restore behaviour

- Every mutation (`addAct`, `editSelected`, `editAt`, `moveAct`, `commitField`, `saveProfile`, `load*`, offset/marks toggles) calls `save()` which writes the full action list + runtime params to the `tap` prefs (`TapService.java:3026-3058`, `RootFloatService.java:2399-2425`). `load()` (called from `onCreate`) rebuilds the in-memory list from prefs.
- **Survives service restart:** the action list, profiles, recordings, ticket zones/profiles, and all scalar params. A process/service restart therefore reloads action state from disk.
- **Not persisted (lost on restart):** `rootOk` (root detection cache), the floating ball position (only `panelX/panelY` are saved; ball always reopens at 6dp/620dp, `TapService.java:3254`), and which UI layer was open. `execMode` is persisted (`save()` writes it) but is set at runtime only by the root service.
- **Auto-recovery:** MainActivity `reviveIfDead()` (throttled 8 s) re-enables the accessibility service via `su` if `isServiceOn()` goes false (`:367-377`); `pollServiceAlive` waits up to ~6 s for the service to connect after enabling (`:301-310`).
- **Neither service overrides `onStartCommand`**, so no `START_STICKY` — after a low-memory kill the service is not automatically recreated; the overlay is gone until the user (or MainActivity) restarts it.

---

## 8. Key facts for the planned Shizuku / anti-detection work

- The app performs input by two means: `AccessibilityService.dispatchGesture` and (root only) `su`-shell `input tap/swipe`. To target **Shizuku**, the injection seam is exactly `tap/swipe/doubleTap/rootTap/rootSwipe` plus `exec()`'s mode switch, and the root shell in `RootFloatService.ensureSu/suExecFast`.
- The **accessibility service instance is `TapService.INSTANCE`** and the enable/disable is done by writing `Settings.Secure "enabled_accessibility_services"` through `su` (`z/RunnableC0002c.java`); `MainActivity.isServiceOn()` reads it back (`:238`).
- There is a **hardcoded signature/license gate** `z/AbstractC0000a.a()` pinning SHA-256 `53474ad35f26f43fb845b3d6aa84e892cc604471a75bfe4dd03f8d51f1519617` (`z/AbstractC0000a.java:52`), invoked from MainActivity, both services and TicketWordActivity. Any repackaging/repatching changes the signing cert and trips this gate (see bug B11).
- Detection surface: the accessibility config declares `flagRequestFilterKeyEvents` (keylogging-capable), `canRetrieveWindowContent`, and **no `packageNames` restriction**; `onServiceConnected` adds `FLAG_REQUEST_ACCESSIBILITY_BUTTON` (256); the service is `exported=true`; it reads/writes `enabled_accessibility_services` via `su settings`. Input timing is deterministic (see bug B7). `RootFloatService` runs a `specialUse` foreground service with an ongoing notification.
