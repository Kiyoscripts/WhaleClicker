# The `z` package in `com.lcs.tapper` (鲸鲸连点器) — what it is and whether it's safe to keep

**Analyzed:** `/home/node/whale/jadx/sources/z/*.java` (56 files, 3985 lines) + `/home/node/whale/apktool/smali/z/*.smali` (ground truth) + call sites in `/home/node/whale/jadx/sources/com/lcs/tapper/`.

---

## Verdict (short)

**It is the app's own code — its core UI-wiring, overlay-rendering and gesture-execution logic — renamed to single-letter identifiers by the build's shrinker (R8/ProGuard). It is NOT a bundled third-party library, and it is NOT merely a decompiler artefact.** Three narrow exceptions are genuine compiler/decompiler artefacts (`z/b`, `z/p`, and the broken tail of `z/h`) and are described below.

Practical consequence for the fork: **you cannot delete `z/` — the whole click engine and every on-screen control runs through it.** You can (and should) *rewrite/rename* it: move each class back to a meaningful name and into a real package. Nothing in `z/` is opaque or third-party; there is no hidden SDK, no network code, no WebView, no native lib.

---

## Evidence for the verdict

1. **Every class in `z/` depends on the app's own package.** All 56 files import `com.lcs.tapper.{RootFloatService,TapService,MainActivity,PointEditActivity,RenameProfileActivity,TicketWordActivity}` and/or call its methods; they hold `/* synthetic */` back-references to the enclosing `Service`/`Activity`. A third-party library physically cannot reference its host app's package.
   - e.g. `z/A` = `new A(RootFloatService, slop, 0)` at `RootFloatService.java:2559`; `z/a0` referenced 163× in `TapService.smali`.
2. **No third-party imports at all.** `grep '^import' z/*.java` yields only `android.*`, `java.*`, `com.lcs.tapper.*` — no okhttp/retrofit/gson/androidx/firebase/etc.
3. **`z/a` contains the app's own anti-tamper check.** `z/AbstractC0000a.java` reads `/proc/self/status` (TracerPid), `Debug.isDebuggerConnected()`, and compares the APK's signing-cert SHA-256 against the literal `"53474ad35f26f43fb845b3d6aa84e892cc604471a75bfe4dd03f8d51f1519617"`. I verified `base.apk`'s signer (CN=LittleCodeSauce, O=LCS) has exactly that fingerprint (`keytool -printcert -jarfile base.apk` → `SHA256: 53:47:4A:D3:…:51:96:17`). A library would not pin its host's developer certificate.
4. **The class shapes are exactly anonymous-inner-class/lambda shapes**, and each is instantiated at the app call site with the enclosing instance captured: `View.OnClickListener`, `View.OnTouchListener`, `ViewTreeObserver.OnGlobalLayoutListener`, `BroadcastReceiver`, `Runnable`, `DialogInterface.OnClickListener`, `AccessibilityService.GestureResultCallback`, plus small data holders (`H`, `a0`) and custom overlay `View`s (`I`, `J`, `b0`, `c0`, `d0`).
5. **jadx itself labels the rename:** classes `z/a…z/z` carry `/* JADX INFO: renamed from: z.a */` — jadx prefixes `AbstractC`/`RunnableC`/`ViewOnClickListenerC`/`DialogInterfaceOnClickListenerC` purely from the interface each class implements (hence the descriptive prefixes). `z/A…z/Z`, `z/a0…z/e0`, `z/r` were not renamed by jadx (already "valid" identifiers). The smali confirms the real dex names are `Lz/A;`, `Lz/a;`, `Lz/a0;`, etc.
6. **Only 2 classes are marked `synthetic` in smali** (`z/b`, `z/p`) — compiler-generated API shims (see below). Every other `z/*` class is `public final` plain app code.
7. **`.source "SourceFile"`** is uniform across the whole dex (also on `com.lcs.tapper.MainActivity`), so it is a build/tooling trait, not a sign of a separate module.

### Not a library, but is the package "deliberately" obfuscated?
The app's entry classes (`com.lcs.tapper.*`) are **readable**, while all their lambdas/helpers landed as single letters in package `z`. That is the signature of a shrinker run that kept `com.lcs.tapper.**` by name but renamed everything else (inner classes/lambdas materialised as their own classes) and flattened them into `z`. So the *core engine does live in obfuscated classes*, but that is a by-product of the obfuscation config, not a hand-written "obfuscated core module". Treat the wording as: **app's own core logic, obfuscated by R8** — not a deliberate architectural secret, and definitely not vendored code.

---

## Full class map

`Used by` = app call site proving the link (`file:line`). "—" = referenced only from inside `z/` (internal helper).

### A. Base / synthetic classes (the `AbstractC000*` family)

| File (dex name) | jadx name | Responsibility | Key members | Used by |
|---|---|---|---|---|
| `z/a` | `AbstractC0000a` | **App anti-tamper / integrity gate.** Rejects debugger (TracerPid + `Debug.isDebuggerConnected`) and verifies signing-cert SHA-256. **Certain: hardcoded hash == base.apk signer.** | `static boolean a(Context)` | `MainActivity:468`, `RootFloatService:2836`, `TapService:3924`, `TicketWordActivity:58` — all as `if(!AbstractC0000a.a(this)) …` on create |
| `z/b` | `AbstractC0001b` | **R8 synthetic API-26 shim** (`public abstract synthetic`). Wraps `new Notification.Builder(ctx,"float_svc")`, `new NotificationChannel("float_svc","连点器")`, `getNotificationChannel`/`createNotificationChannel` for `RootFloatService`'s foreground notification. | `static a(Context)`, `b()`, `bridge c(NotificationManager)`, `d()`, `bridge e(NotificationManager,…)` | `RootFloatService:2639-2644` |
| `z/p` | `AbstractC0015p` | **R8 synthetic no-op shim** (`public abstract synthetic`); `a()` is empty with dead `Notification.Builder` — desugaring residue. | `static void a()` | `RootFloatService:2643` |
| `z/k` | `InterfaceC0010k` | **Empty SAM interface** — numeric-result callback type for `MainActivity.askNumber(...)`. **Certain: declared only as param of `askNumber`; no methods; consumed by `z/h`.** | — | `MainActivity:77` (param), `z/h` |

> Note: `z/a` is `abstract` with `static` methods (R8 idiom); `z/b`/`z/p` are `abstract synthetic` without instance state. These three plus `z/k` are the only "base interface/shim" classes — there is no framework, no DI, no plugin surface.

### B. Data / state classes

| File | jadx name | Responsibility | Key members | Used by |
|---|---|---|---|---|
| `z/H` | `H` | **Action/step model for `RootFloatService`.** One recorded tap/long-press/drag/keyword step. | `int a..i` (type, x,y,x2,y2, interval, times, touch, dur); `int a()` (times, default 80) | `RootFloatService` only: `List<H> acts`/`recBuf` `:128,:141`; built `:153,:162,:997-1071` |
| `z/a0` | `a0` | **Action/step model for `TapService`** = `H` + keyword. `j` holds the OCR/zone keyword. | `int a..i`; `String j`; `int a()` | `TapService` (`List<a0> acts/recBuf` `:145,:158`, 163 refs), `PointEditActivity` (imports `a0`) |

> `H` and `a0` are the two duplicated action grammars (Root vs Accessibility-service variants). They are persisted as `,`-joined ints (see `RootFloatService:998-1032`, `TapService:1350-1391`).

### C. Custom overlay Views (draw the UI on top of other apps)

| File | jadx name | Responsibility | Key members | Used by |
|---|---|---|---|---|
| `z/I` | `I` | View drawing **one line** (live drag line) — RootFloatService theme. | `Paint a; float b,c,d,e; onDraw` | `RootFloatService:213` |
| `z/c0` | `c0` | View drawing **one line** (live drag line) — TapService copy. | same as `I` | `TapService:232` |
| `z/J` | `J` | View drawing **all recorded strokes** (every `type==1` action). | `ArrayList b; Paint c; onDraw` | `RootFloatService:928`, `TapService:1254` |
| `z/b0` | `b0` | **Floating-ball icon**: crosshair/target circle with optional label. | `String a; Paint b; onDraw` | `TapService:205` |
| `z/d0` | `d0` | **Ticket-zone rectangle preview** (fill + border + centre dot). | `Rect a; Paint b; onDraw` | `TapService:951` (paired with `z/P`) |

### D. Callbacks / lambdas / runnables — UI event wiring

| File | jadx name | Responsibility | Used by (sample) |
|---|---|---|---|
| `z/A` | `A` | `View.OnTouchListener` — **drag & long-press the floating ball** (move via `wm.updateViewLayout`, 600 ms long-press → `longPressRunnable`); case0=Root, default=Tap. | `RootFloatService:2559`, `TapService:3255` |
| `z/B` | `B` | `ViewTreeObserver.OnGlobalLayoutListener` — shift a panel up when the IME shows (keyboard height → `translationY`). | `RootFloatService:1888`, `TapService:2259` |
| `z/C` | `C` | `View.OnClickListener` (Root) — rec-detail / rec-params buttons (`openRecParams`, `finishRecording`, `closeMenu`). | `RootFloatService:1180,1220,1652,1700,2681,2684` |
| `z/D` | `D` | `View.OnClickListener` (Root) — 连招速度 / 连招次数 increment (`nextScale`/`nextLoop` on `H`). | `RootFloatService:1670,1675` |
| `z/E` | `E` | `View.OnTouchListener` — **record a gesture**: builds an `H` (case0 Root) or `a0` (case1 Tap) step from tap vs long-press vs drag. | `RootFloatService:2690`, `TapService:3498` |
| `z/F` | `F` | `BroadcastReceiver` — handles `com.lcs.tapper.CMD` (`start`/`stop`/`clear`/`add`/`panel`/`close`/`rename`/`offset`/`ticket`). case0=Root, default=Tap. | `RootFloatService:144`, `TapService:164` |
| `z/G` | `G` | `View.OnTouchListener` — **drag an action marker** (`moveAct`, live line via `liveLine`, `openEdit`). | `RootFloatService:194`, `TapService:213` |
| `z/K` | `K` | `View.OnClickListener` — **TapService's master click router** (~30 cases: panels, ticketing, profiles, recording). | `TapService:1648…3422` (60 refs) |
| `z/s` | `ViewOnClickListenerC0017s` | `View.OnClickListener` — **RootFloatService's master click router** (~29 cases; the Root mirror of `K`). | `RootFloatService:1267…1837` (60 refs) |
| `z/t` | `ViewOnClickListenerC0018t` | `View.OnClickListener` (Root) — open a number-edit field on an `H` step. | `RootFloatService:1422,1427,1432,1437` |
| `z/u` | `ViewOnClickListenerC0019u` | `View.OnClickListener` — `commitField` (Root/Tap), set zone keyword / show zone input (Tap). | `RootFloatService:1470`; `TapService:2353,3431` |
| `z/v` | `ViewOnClickListenerC0020v` | `View.OnClickListener` (Root) — keypad digits, rename/load/delete profile, record-profile actions. | `RootFloatService:1476…1802` |
| `z/w` | `ViewOnClickListenerC0021w` | `View.OnClickListener` (Root) — delete step / select point / chooseType / finishPick. | `RootFloatService:692,1208,1499,2211` |
| `z/g` | `ViewOnClickListenerC0006g` | `View.OnClickListener` (MainActivity) — open accessibility/battery settings, launch ticket, param dialog, open QQ link `https://qm.qq.com/q/O0ksRWRRAs`. | `MainActivity:105,140` |
| `z/i` | `ViewOnClickListenerC0008i` | `View.OnClickListener` — collapse/expand section, commit rename, show IME (Root / RenameProfile). | `RootFloatService:1872,1892`; `RenameProfileActivity:92`; `MainActivity:142` |
| `z/l` | `ViewOnClickListenerC0011l` | `View.OnClickListener` (PointEditActivity) — save/delete/cancel a point. | `PointEditActivity:174,187,197` |
| `z/n` | `ViewOnClickListenerC0013n` | `View.OnClickListener` — `finish()` for RenameProfile / TicketWord. | `RenameProfileActivity:102`, `TicketWordActivity:116` |
| `z/Q` | `Q` | `View.OnClickListener` (TapService) — ticket/profile/record **list-item** actions (load/delete/rename/openRecDetail/loadRecordProfile). | `TapService:1848,1964,1969,1974,2063,2164,2515,2522` |
| `z/X` | `X` | `View.OnClickListener` (TapService) — rec/panel/ticket panel open/close routing (~16 cases). | `TapService:1564,1601,2020,2183,2383,3489,3492` |
| `z/U` | `U` | `View.OnClickListener` (TapService) — open number edit field from `a0`; "close dialog then run Runnable". | `TapService:1800,1805,1810,3317` |
| `z/V` | `V` | `View.OnClickListener` (TapService) — delete step / select / chooseType / finishPick / removeZone. | `TapService:927,1591,1871,2360,2866` |
| `z/Y` | `Y` | `View.OnClickListener` (TapService) — 连招速度 / 连招次数 increment on `a0`. | `TapService:2043,2048` |
| `z/O` | `O` | `View.OnClickListener` (TapService) — `+/-` ms spinner writing a pref int + updating TextView. | `TapService:3759,3767` |
| `z/N` | `N` | `View.OnTouchListener` (TapService) — ticket **pick-point** overlay: tap appends a zone to `ticket_zones`. | `TapService:988` |
| `z/P` | `P` | `View.OnTouchListener` (TapService) — ticket **draw-rect** overlay: build `Rect`, validate size, save zone. | `TapService:964` |
| `z/W` | `W` | `View.OnTouchListener` (TapService) — drag the whole overlay panel (`panelX`/`panelY`). | `TapService:1752` |
| `z/T` | `T` | `View.OnTouchListener` — **point picker**: keyword pick (`textAt`) and multi-point pick (`finishPick`), Root + Tap. | `TapService:896,932`; `RootFloatService:697` |
| `z/e0` | `e0` | `View.OnClickListener` (TicketWordActivity) — save keyword + finish. | `TicketWordActivity:121` |
| `z/h` | `DialogInterfaceOnClickListenerC0007h` | `DialogInterface.OnClickListener` — `askNumber` positive button: `parseInt(EditText)`, clamp to `[min,max]`. **jadx mis-decompiled the tail (emits `throw null`); smali confirms `parseInt` + clamp-to-min then a hard `throw null` (broken/optimised path).** | `MainActivity:83` |
| `z/j` | `DialogInterfaceOnClickListenerC0009j` | `DialogInterface.OnClickListener` (MainActivity) — param dialog: parse 4 `EditText`s, save `defSpeed/defTimes/defTouch/defJitter`. | `MainActivity:280` (`openParamDialog`) |
| `z/M` | `M` | `Runnable` (TapService) — show IME on an `EditText`; save ticket profile name. | `TapService:366,3332,3443` |
| `z/L` | `L` | `Runnable` (TapService) — `safeRemove(FrameLayout)`; case10 also resets `markDots` alpha. Posted to `ui`. | `TapService:496…1170` |

### E. Runnables — threads / handlers

| File | jadx name | Thread / handler | Responsibility | Used by |
|---|---|---|---|---|
| `z/o` | `RunnableC0014o` | **`"tap-worker"` background thread** (plus `ui` posts) | **The click-execution loop.** case3 = Root `startTap` worker, default = Tap `startTap` worker; iterates `acts`, calls `exec()`, honours interval/`minGap`/`speedScale`/`loopTotal`, then posts `RunnableC0004e`. Also shows IME / removes a view. | `RootFloatService:2732`, `TapService:3540`; internal |
| `z/S` | `S` | **`"ticket-run"` thread** (case1) + `TapService.ui` posts | **Ticket auto-click loop** (`while(ticketRunning)` → `zoneHasKeyword`/`tap`), plus `longPressRunnable` (case9) and many UI callbacks (showBall/refreshMarks/clear overlays/openTicketPanel). | `TapService:146,307,484,1242,3266,3560,3941,3950,3975` |
| `z/q` | `RunnableC0016q` | `RootFloatService.ui` + `"root-check"` thread | Root-side tasks: clear overlay views, root-availability check, hide/show ball (alpha + `FLAG_NOT_TOUCHABLE`), `drain(suProc streams)`, `refreshMarks`. | `RootFloatService:129,355,379,663,664,916,989,2570,2842,2855,2856,2865` |
| `z/e` | `RunnableC0004e` | `ui` posts | Toggle state on completion: set `runMode`/`execMode`, re-enable dot touchability (toggles `FLAG_NOT_TOUCHABLE`), toast "全部动作已完成". | `RootFloatService:2511`, `TapService:3176`; internal |
| `z/c` | `RunnableC0002c` | `"auto-mode"` / plain `Thread` (`MainActivity`) | **Root/accessibility auto-enable**: `Runtime.exec("su","-c","settings put secure enabled_accessibility_services …")`; add/remove `TapService` from the a11y list. | `MainActivity:91,147…` |
| `z/d` | `RunnableC0003d` | main-looper `Handler` | `pollServiceAlive(i-1)` retry (`new Handler(getMainLooper()).postDelayed(…, 350L)`). | `MainActivity:309` |
| `z/m` | `RunnableC0012m` | `ui` posts | Show IME; animated marker removal (delegates to `RunnableC0024z`); `showTip`/`removeTip`; `rebuildMarks`. | `RootFloatService:1937,2225,2612,2801`; `TapService:2593,2880,3369,3784` |
| `z/r` | `r` | `RootFloatService.ui` posts | `safeRemove(FrameLayout)`; case0 resets `markDots` alpha. (Root twin of `L`.) | `RootFloatService:367,388,395,402,409,416,423,844` |
| `z/f` | `RunnableC0005f` | `ui` `postDelayed` | **Tiny forwarder** — calls a captured object's method after a delay (`pollServiceAlive`/`refresh`/`toast`/`stopSelf`/`openTicketPanel`/`openPanel`/`disableSelf`). Internal only. | — (used by `z/K,z/X,z/N,z/P,z/s,z/c`) |
| `z/y` | `RunnableC0023y` | `ui` posts | **Pop-in animation** start (sets pivot, scale 0.6/0.5, alpha 0) then posts `RunnableC0022x`. | `RootFloatService:1930`, `TapService:2586` |
| `z/x` | `RunnableC0022x` | `ui` `postDelayed(16ms)` | **Elastic bounce** step (cos/exp envelope → scale/alpha). Internal. | — |
| `z/z` | `RunnableC0024z` | `ui` `postDelayed(16ms)` | **Shrink/fade-out** step; finishes by `safeRemove`. Internal. | — |

> `ui` = `TapService.ui` / `RootFloatService.ui` (`Handler` instances). Background threads are created explicitly: `new Thread(new RunnableC0014o(…), "tap-worker")`, `new Thread(new S(…), "ticket-run")`, `new Thread(new RunnableC0016q(…), "root-check")`, `new Thread(new RunnableC0002c(…,2), "auto-mode")`.

### F. Remaining lettered classes (A..Z / R / a0..e0)

Covered above; the only ones not yet listed in a table are `z/r`(§E), `z/H`(§B), `z/a0`(§B). **There is no `z/R`** — the resource class is `com.lcs.tapper.R`, not in `z/`; the lettered run A→Z simply skips `R`/`a`…`z` overlaps as the shrinker assigned them. So the "`A..R` lettered classes" are `A..Q, S..Z` (uppercase) plus lowercase `a..z`, `a0..e0`, `r`.

---

## Category answers (as requested)

- **Touch Android UI / window APIs:** `A, B, G, I, J, W, T, N, P, b0, c0, d0` (Views, `WindowManager.LayoutParams`, touch/gesture listeners, `onDraw`) — plus `Y, O, X, K, s, Q, U, V, C, D, g, i, l, n, e0, h, j` (click/IME/dialog). `RunnableC0004e/RunnableC0016q` toggle `WindowManager` flags.
- **Data / state:** `H`, `a0` (action models). Prefs writers appear inside `N,P,O,M,DialogInterfaceOnClickListenerC0009j` but the models themselves are `H`/`a0`.
- **Callbacks/lambdas/runnables:** every class here is one of these shapes (see §D/§E). True `Runnable`s: `c,d,e,f,m,o,q,r,S,x,y,z` (`z/RunnableC0002c…RunnableC0024z`, `r`, `S`, and the two internal anim runnables).
- **Implements an interface used by the app?** Only standard Android listener interfaces (`View.On*Listener`, `BroadcastReceiver`, `Runnable`, `DialogInterface.OnClickListener`, `AccessibilityService.GestureResultCallback`). The only app-owned callback type is the empty `z/InterfaceC0010k` used by `MainActivity.askNumber`.
- **Does anything in `z/` implement the click/gesture engine?** **Yes — this is where it lives.**
  - `z/Z` (`GestureResultCallback`) is the completion callback for `AccessibilityService.dispatchGesture` inside `TapService.tap()` (`TapService.java:3627-3645`): it counts down a `CountDownLatch` so `tap()` blocks until the system finishes the injected gesture.
  - `z/RunnableC0014o` (case 3/default) is the **worker loop that drives `exec()` for each recorded action** on the `"tap-worker"` thread.
  - `z/S` (case 1) is the **ticket/zone loop that repeatedly calls `tap()`** on the `"ticket-run"` thread.
  - `z/E` records the gestures; `z/A`,`z/G`,`z/T`,`z/N`,`z/P`,`z/W` are the touch drivers.

---

## What to keep / what to rewrite (for the fork)

**Keep (behaviourally load-bearing, don't delete):** all of `z/` except the two no-op shims. Specifically the engine set — `Z`, `RunnableC0014o`(`z/o`), `S`, `E`, `A`, `G`, `T`, `H`, `a0`, the overlay views `I`,`J`,`b0`,`c0`,`d0` — and the two click routers `K`(`z/K`)/`s`(`ViewOnClickListenerC0017s`).

**Rewrite / clean up (mechanical, no behaviour change):**
1. **Rename and repackage.** Give every class a real name and package, e.g. `z/H`→`model.RootAction`, `z/a0`→`model.TapAction`, `z/Z`→`gesture.GestureCallback`, `z/o`→`gesture.TapWorker`, `z/S`→`gesture.TicketWorker`, `z/K`/`z/s`→`ui.TapController`/`ui.RootController`, `z/A/G/T/N/P/W`→`ui.*TouchHandler`, `z/I/J/b0/c0/d0`→`ui.view.*`. This is the single biggest readability win and is safe.
2. **Merge the Root/Tap twins.** `H`↔`a0`, `L`↔`r`, `I`↔`c0`, `K`↔`s`, `z/C..z/D`↔`z/Y` etc. are near-duplicates differing only by `RootFloatService` vs `TapService`; collapse via a shared base/interface.
3. **Fix the two compiler/decompiler artefacts:** `z/b`(`AbstractC0001b`) and `z/p`(`AbstractC0015p`) are synthetic and can be inlined into `RootFloatService.showNotification` (`:2639-2644`); `z/h` should be re-decompiled from smali (its jadx output is broken — a real `throw null`).
4. **Replace the single-letter A..R / a..z naming** only after (1)-(2), since they must stay unique within the package.

**Delete:** nothing outright, except the dead code inside `z/p` and (optionally) `z/b`/`z/p` if you inline the notification build. `z/a`'s certificate check is the app's own anti-tamper — **keep it**, but note it hard-codes the *release* cert (`53:47:4A:D3:…:51:96:17`); if the fork re-signs with a different key, `AbstractC0000a.a()` will return `false` and every entry Activity/Service will bail (`if(!AbstractC0000a.a(this)) …`), so the check must be updated or neutralised when re-signing.

---

### Confidence
- "App's own code, not a library" — **certain** (app-package dependencies + own-cert pin + zero external imports).
- Class-by-class responsibilities — **high confidence**: each is evidenced by its own body plus a named call site (file:line above).
- "Deliberately obfuscated vs shrinker side-effect" — **inference**: build artifacts show `com.lcs.tapper.*` kept readable while its inner classes were renamed into `z`; the most parsimonious reading is an obfuscation keep-rule, not a hand-authored obfuscated module.
- Exact obfuscator/toolchain (R8 vs ProGuard vs a repacker) — **not proven**; smali `synthetic`/`bridge` flags on `z/b`/`z/p` and the `AbstractC`/`RunnableC`/`ViewOnClickListenerC` prefixes are consistent with R8+jadx, which is stated as likely, not certain.
