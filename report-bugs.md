# com.lcs.tapper — Prioritised Bug List

Scope: decompiled sources `/home/node/whale/jadx/sources/com/lcs/tapper/*.java` + helper classes `/home/node/whale/jadx/sources/z/*.java`; manifest `/home/node/whale/apktool/AndroidManifest.xml`; a11y config `/home/node/whale/apktool/res/xml/tap_service.xml`.
Every item is evidenced with `file:line` and a short quote. Anything I could not confirm statically is marked **UNVERIFIED**. Ranked by real user impact: crash/ANR/data-loss/security > wrong behaviour > battery/leak > detection risk > style.

Legend: B = bug. `a0` = accessibility action class (`z/a0.java`), `H` = root action class (`z/H.java`).

---

## Ranked defects (top 10 first)

### B1 — Root injection mode in the accessibility service is dead code (`rootOk` never initialised) — HIGH (wrong behaviour)
- `TapService.java:154` `private Boolean rootOk = null;`
- `TapService.java:416-439` `checkRoot()` is the only writer of `rootOk`.
- The injection switch at `TapService.java:1013` (and `:1025,:1034,:1043`): `if (this.execMode == 1 && (bool = this.rootOk) != null && bool.booleanValue()) { rootTap(...) } else { tap(...) }`.
- **`TapService.checkRoot()` has no caller anywhere** in `com.lcs.tapper` or `z` (exhaustive grep: the only `checkRoot` calls are `z/RunnableC0016q.java:57` → `RootFloatService.checkRoot`, and `RunnableC0016q:40` → `rootUsable`). `z/RunnableC0016q` is only ever constructed with a `RootFloatService` receiver.
- Symptom: even with `execMode==1` (Root mode) selected, `rootOk` remains `null`, so every touch falls through to the accessibility `dispatchGesture` branch. The "Root 执行方式" is never actually used by `TapService`. (RootFloatService does initialise it, via `RunnableC0016q(this,3)` at `RootFloatService.java:2855`.)
- Fix: call `checkRoot()` from a background thread in `onServiceConnected()` (and/or in `load()`) and store the result, mirroring RootFloatService.

### B2 — Exported broadcast receiver lets any app drive the clicker (API < 33) — HIGH (security / detection / abuse)
- `TapService.java:3932-3940`:
  ```
  IntentFilter intentFilter = new IntentFilter("com.lcs.tapper.CMD");
  if (Build.VERSION.SDK_INT >= 33) { registerReceiver(this.cmdReceiver, intentFilter, 2); }
  else { registerReceiver(this.cmdReceiver, intentFilter); }
  ```
  Same pattern at `RootFloatService.java:2846-2854`.
- The receiver `z/F` accepts `cmd` = `start`, `stop`, `add`, `clear`, `offset`, `panel`, `close`, `rename` (`z/F.java:29-70,:78-124`), including mutating the action list and clearing it.
- On Android < 33 a receiver registered without `RECEIVER_NOT_EXPORTED` is reachable by any installed app that broadcasts `com.lcs.tapper.CMD` — so any app can start/stop/clear the auto-clicker, add points, or flip offsets, without the SYSTEM_ALERT_WINDOW/accessibility interaction the user expects. (On ≥33 the `2` = RECEIVER_NOT_EXPORTED flag is honoured, so it is only a pre-33 hole.)
- Fix: register with `Context.RECEIVER_NOT_EXPORTED` on all API levels (guarded), require a signature-level permission on the broadcast, and validate the sender.

### B3 — Tap loop busy-spins with `Thread.yield()` after sleeping (CPU/battery + deterministic timing) — HIGH (battery + detection)
- `z/RunnableC0014o.java:154-165` (accessibility worker):
  ```
  long jMax3 = Math.max(15L, jMax2) + jUptimeMillis;
  ...
  long j = jMax3 - jUptimeMillis2;
  if (j > 4) { tapService.sleepQuiet(j - 2); }
  while (tapService.running && SystemClock.uptimeMillis() < jMax3) { Thread.yield(); }
  ```
- `sleepQuiet` sleeps `delay-2 ms`, then the loop **spins on `Thread.yield()` until the exact target timestamp**. With no jitter this both (a) burns a CPU core for the remainder of every interval, and (b) fires taps at a metronome-regular cadence.
- The inter-action delay `jMax2 = max(interval|action.f, minGap(type)) / speedScale` (`RunnableC0014o.java:150-153`) has **no randomisation**; the only `Random` usage is positional (`rnd()` `TapService.java:2981-2986`, `RootFloatService.java:2307-2312`). Symptom: perfectly periodic input — trivially fingerprintable by anti-cheat/anti-bot, and wasteful of battery.
- Fix: delete the spin-wait (just `Thread.sleep(delay)`), and add a randomised fraction to the delay (e.g. `delay * (0.85 + 0.3*rng.nextDouble())`).

### B4 — `showBall()` throws on window failure and is retried forever every 800 ms — HIGH (battery / runaway loop)
- `TapService.java:3256-3261`: `catch (Throwable th) { this.ball = null; throw new RuntimeException(th); }` and `RootFloatService.java:2560-2565` (identical).
- The caller retries indefinitely: `z/S.java:34-41` (`catch (Throwable unused) { tapService.ui.postDelayed(this, 800L); }`) and `z/RunnableC0016q.java:75-82` (same for RootFloatService).
- Symptom: if `addView` fails persistently — e.g. the user denied SYSTEM_ALERT_WINDOW for the root service, or the a11y overlay is disallowed — the service posts a retry every 800 ms forever, with no user-visible error and no attempt cap. Burn-rate leak + log spam; the ball never appears.
- Fix: cap the retries (e.g. 3) and surface a "grant overlay permission" prompt; don't throw through the retry loop.

### B5 — Cross-service profile format mismatch silently drops keyword actions — MEDIUM-HIGH (data loss)
- Accessibility `save()`/`dumpActs()` emit **10** comma-fields (9 ints + Base64 keyword): `TapService.java:3049-3053`, `:812`.
- RootFloatService `loadProfile()` accepts only 9/7/5-field entries and its `countOf()` only counts 9/7: `RootFloatService.java:1026-1034`, `:487-491`.
- Symptom: save a profile from the accessibility service, open it from the root service → every action that has a keyword (10-field entry) is skipped, so the loaded combo silently loses those points (and shows a lower "N 个动作"). The two services share the same `prof_*` keys, so this is reachable.
- Fix: unify on one serializer (always 10 fields, or omit the trailing field consistently and have both parsers accept both counts).

### B6 — `su` execution: blocking `waitFor()` with no timeout / no stream drain — MEDIUM-HIGH (hang / thread leak)
- `TapService.java:3601-3606` `Runtime.getRuntime().exec(new String[]{"su","-c",str}).waitFor();` — no timeout, stdout/stderr never read.
- `TapService.java:427-430` `processExec.waitFor();` inside `checkRoot()` — no timeout.
- `RootFloatService.java:2763-2768` `suExec()` same; used by the Home/Back/Notify actions on the worker thread (`RootFloatService.java:764-775`).
- Symptom: if `su` never returns (root manager prompt unanswered, daemon hang) the tap-worker thread blocks forever. `stopTap()` (`TapService.java:3574-3588`) only sets `running=false` and calls `Thread.interrupt()`, which does **not** reliably abort `Process.waitFor()`; the stuck thread stays alive, `worker` is nulled, and starting again spawns another stuck thread. After a few cycles threads accumulate and the clicker appears "frozen but running".
- Note: in `TapService` this path is currently unreachable because of B1; it is live in `RootFloatService` (global-action cases).
- Fix: `waitFor(timeout, unit)` + `process.destroy()` on timeout; drain stdout/stderr (or use the persistent-shell path `ensureSu/suExecFast`, which is already non-blocking).

### B7 — `su` drain thread can NPE on a substituted `suProc` — MEDIUM (crash)
- `z/RunnableC0016q.java:121-126`:
  ```
  case 9:  rootFloatService.drain(rootFloatService.suProc.getInputStream()); break;
  case 10: rootFloatService.drain(rootFloatService.suProc.getErrorStream()); break;
  ```
- `suExecFast()` (`RootFloatService.java:2778-2781`) and `onDestroy()` (`:2870-2878`) set `suProc = null` when the shell dies. The drain threads reference `rootFloatService.suProc` at run time with no null check → `NullPointerException` on a non-main thread → uncaught → process crash.
- Fix: capture the `Process` locally before spawning the drift threads and null-check inside `run()`.

### B8 — Overlay layer fields overwritten without closing the previous layer → leaked windows — MEDIUM (leak)
- `this.kwDialog` is reused by three openers: `openTicketProfiles()` (`TapService.java:2550`), `showSmallDialog()` (`:3324`) and `showZoneInput()` (`:3435`).
- Only `showZoneInput` closes the previous one first (`:3376`). `askTicketProfileName()` → `showSmallDialog()` (`:366`) does not. Opening the "存档"/name dialog while a keyword dialog is showing overwrites `kwDialog`, so the first FrameLayout is never removed from the WindowManager → a stray, un-closable overlay window (and it is not in the `S(this,8)` cleanup list either).
- The same pattern applies to the other layer fields (`panel/picker/menu/pointPanel/...` — each `open*` overwrites its field).
- Fix: call `closeKwDialog()` (and the matching `close*`) at the top of every opener; keep one helper that removes a layer and nulls the field atomically.

### B9 — Library-layer fingerprint / privacy on the accessibility service — MEDIUM (detection risk)
- `/home/node/whale/apktool/res/xml/tap_service.xml`: `android:accessibilityFlags="flagDefault|flagRequestFilterKeyEvents|flagRetrieveInteractiveWindows"`, `canRetrieveWindowContent="true"`, **no `android:packageNames`** → the service observes window changes from every app and advertises key-event filtering.
- `TapService.java:3968-3972` adds flag `256` (`FLAG_REQUEST_ACCESSIBILITY_BUTTON`) on connect: `serviceInfo.flags = serviceInfo.flags | 256 | 32;`.
- `AndroidManifest.xml:20` marks the service `android:exported="true"`.
- `MainActivity.java:241` / `z/RunnableC0002c.java:29,65,85` read and (via `su`) rewrite `Settings.Secure "enabled_accessibility_services"`.
- Impact: a distinctive, easily-clustered signature (key-event filtering + interactive windows + accessibility button + self-enabling a11y + `su settings`). Relevant to the anti-detection work.
- Fix/mitigation: add a `packageNames` restriction where possible, drop `flagRequestFilterKeyEvents` if not needed, don't request `FLAG_REQUEST_ACCESSIBILITY_BUTTON`, and avoid writing the secure setting from the app.

### B10 — `ticket.log` grows without bound and stores on-screen text — MEDIUM (storage / privacy)
- `TapService.java:1460-1471` `logTicket()` opens `getExternalFilesDir(null)/ticket.log` in append mode on every call; `dbgTicket` (`:721-729`) writes ~1 line/second (throttled by `lastDbgAt`, `:723`) and embeds the recognised screen text via `this.dbgArea`. No rotation, no size cap, never cleared.
- `logBook()` (`:1447-1458`) is a byte-identical, never-called duplicate (dead code).
- Symptom: the log file grows indefinitely during ticket runs and records scraped screen text.
- Fix: cap/rotate the file; strip `dbgArea` in release; remove the dead `logBook`.

---

## Additional confirmed defects (ranked lower)

### B11 — Hardcoded signing-certificate gate blocks any repackage — MEDIUM (blocker for patching; low for end users)
- `z/AbstractC0000a.java:52`: `zEqualsIgnoreCase = "53474ad35f26f43fb845b3d6aa84e892cc604471a75bfe4dd03f8d51f1519617".equalsIgnoreCase(sb.toString());` (SHA-256 of the signing cert).
- Invoked from every entry point: `MainActivity.java:468`, `TapService.java:3924`, `RootFloatService.java:2836`, `TicketWordActivity.java:58` — a failure means `finish()`/`stopSelf()`.
- As decompiled the surrounding logic is broken (`AbstractC0000a.java:40` `if (signatureArr != null || signatureArr.length == 0)` — an inverted null check that would NPE, and `:66` `if (signatureArr != null) { zEqualsIgnoreCase = false; }`), so the exact runtime result is **UNVERIFIED** from the decompiler output alone. What is certain: the app pins its own signature.
- Impact: repackaging/repatching the APK (changing the signer) trips this gate; it must be located and neutralised as part of the Shizuku/anti-detection work. `MainActivity.hasRoot()` (`:183-227`) is a second copy of `su -c id` root detection with the same duplicated-block decompiler artefact.

### B12 — Parser accepts malformed entries inconsistently and can reuse a stale object — MEDIUM (robustness)
- `TapService.java:1346-1370`: the `else { if (length==9) {...} else if (length==7) {...} else if (length==5) {...} list.add(a0Var); }` chain adds `list.add(a0Var)` **outside** the inner ifs, so a line whose field count is not 10/9/7/5 uses `list`/`a0Var` left over from the previous iteration (or unassigned). Same shape at `RootFloatService.java:993-1011`.
- Symptom: a single malformed `acts`/`prof_*` entry (e.g. truncated by a partial write) can inject a duplicated/wrong action instead of being skipped. Marked **UNVERIFIED** as to whether jadx mis-rendered a `switch` — but the count checks are demonstrably inconsistent with the writer (B5).
- Fix: parse each entry into a local, skip on any count outside the accepted set, never fall through.

### B13 — `execMode` implies a persisted mode the UI no longer exposes; `modeText()` is dead — LOW (dead code / confusion)
- `modeText()` exists in both services (`TapService.java:1495`, `RootFloatService.java:1110`) and is never called. The Root/无障碍 toggle UI is gone, yet `execMode` is still read (`TapService.java:1335`), persisted (`:3057`) and gated on (`:1013`). Combined with B1 this means the "root mode" flag can be 1 with no way for the user to see or control it.
- Fix: remove the dead path or wire a real toggle; ensure B1 is fixed so the flag has an effect.

### B14 — `MainActivity` polling/animation callbacks never cancelled — LOW (leak)
- `MainActivity.java:309` `new Handler(getMainLooper()).postDelayed(new RunnableC0003d(this, i), 350L);` recurses up to 18× (≈6.3 s) with no cancellation; `:565` posts `RunnableC0002c(this,5)` with no removal.
- `refresh()` dereferences `this.statusIcon/statusTitle/statusSub/openBtn` unconditionally (only `batteryBtn` is null-guarded, `:319`) and `pollServiceAlive` calls it (`:305`), so a callback firing after the activity is gone operates on a stale activity.
- Fix: cancel the handler callbacks in `onPause`/`onDestroy`; null-guard the status views in `refresh()`.

### B15 — Two no-op `onInterrupt`/empty `onAccessibilityEvent` + `NotificationChannel` helper — LOW (style)
- `TapService.java:3917-3919` `onAccessibilityEvent` is empty and `:3960-3961` `onInterrupt` is empty, while the config subscribes to `typeWindowStateChanged` for all packages — the app receives events it never uses (privacy/noise). Not a functional bug.

---

## Pointers for the fix set most relevant to the parent's plan
- Start with **B1** (root mode never engages) and **B2** (exported receiver): both are one-line-ish and high impact; B1 also determines whether the root injection seam is exercised at all.
- **B3** and **B9** are the anti-detection items (timing + service fingerprint).
- **B11** is the blocker for any repackaging/Shizuku patch: the sig gate must be found and neutralised first.
- **B5/B12** are the data-integrity items (profile round-trip).
