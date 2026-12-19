# TWOM Auto-Clicker — Anti-Detection & Shizuku Injection Design

**Fork subject:** `com.lcs.tapper` ("鲸鲸连点器") — accessibility-service auto-clicker with overlay
(`TapService.java` 3977 lines, `RootFloatService.java` 2882 lines). Existing injection paths:
accessibility `dispatchGesture` and root `su -c "input tap x y"`.

**Target game:** *The World of Magic IMO* — `com.com2us.imo.normal.freefull.google.global.android.common`
("TWOM").

**Sources used:**
- Decompiled base app: `/home/node/whale/jadx/sources/com/lcs/tapper/`
- Base manifest: `/home/node/whale/apktool/AndroidManifest.xml`
- Game RE findings: `/home/node/imo-analysis/REPORT-findings.md`
- AOSP `InputShellCommand`, `InputManagerService`; Android SDK `AccessibilityManager`, `Window`,
  `Settings`; Shizuku-API (`rikka.shizuku.Shizuku`, `ShizukuRemoteProcess`, `ShizukuProvider`).

Labels: **[V]** = verified from a primary source I read; **[U]** = UNVERIFIED hypothesis.

---

## 0. Base-app facts that constrain the design

Read from the decompiled sources (these are the hooks we extend, not a blank slate):

| Fact | Where | Implication |
|---|---|---|
| Positional jitter is **uniform integer**: `rnd(i) = rng.nextInt(2i+1) - i` → uniform over `[-i,+i]` | `TapService.java:2981-2986` | Flat-topped, hard-bounded → statistically distinguishable from a human aim (see §2.4). |
| **Timing has zero randomisation.** `interval` (default **500 ms**, `:133`) is a fixed `int`; `speedScale` scales it. No per-tap dwell jitter. | `:133, :1333-1337` | A constant inter-tap interval ⇒ **CV = 0** — the single easiest tell (§2.4). |
| Root path: `suExec(String) = Runtime.exec(new String[]{"su","-c",str}).waitFor()`; `rootTap`/`rootSwipe` build `input tap/swipe`. | `:2988-3006, :3601-3606` | We reuse the exact command strings; only the **executor** changes (Shizuku instead of `su`). |
| Root detection: `Runtime.exec(new String[]{"su","-c","id"})` then check `line.contains("uid=0")`. | `:423, :431`; `MainActivity:187`; `RootFloatService:294` | `accessibility` (no root) and `Shizuku-adb` (no `su`) both avoid this — good. |
| Accessibility tap = `dispatchGesture` with a single-finger `Path` (one `StrokeDescription`). | `:3625-3655`; swipe `:3608`; double-tap builder `:766-778` | This is the path that lights up the accessibility tell (§1.1). |
| Overlay uses `SYSTEM_ALERT_WINDOW`, window type **2032** (`TYPE_APPLICATION_OVERLAY`), flags 264. | manifest `:4`; `TapService:208` | Type-2032 overlays are exactly what `setHideOverlayWindows` targets (§1.3). |
| `Random rng = new Random()` unseeded, **one instance** shared for all jitter. | `:163` | Predictable/seed-collidable sequence; must be reseeded per session *and* per run (§2.4). |

### TWOM protection facts carried over from the earlier RE session (`REPORT-findings.md`)

These drive the whole threat model — cite these line refs:
- LIAPP **v5.1.1.227**; `com.liapp.x` is the app's `Application` (`android:name`); one native
  string-decryption method; LIAPP payload decrypted at runtime into a **child ClassLoader**. (§2.1, §5)
- Alerts seen: `Tampered-aab-build` (2013), `Rebuild-classes` (2018), `API Hooking` (1087). (§3)
- **The alert re-fires on every touch** via `GamepadWindowCallback.dispatchTouchEvent` — i.e. the game
  already runs a per-input-event check. **(§3, last para)** This is a strong reason to assume the client
  actively inspects touch events, not just device state, and to feed it clean-looking events.
- Hercules (`com.com2us.security.Hercules`, resident in `libil2cpp.so`) exposes
  `IsRepackaged 0x4628C7C`, `IsUnofficialBuild 0x4628BDC`, `IsRootedDevice 0x4628C30`,
  `IsEmulator`, `GetCertHash 0x4628D4C`, `IsDebuggerAttached` and **reports device/repack flags to
  the game server**. (§2.4, §9)
- LIAPP's own string pool (recovered) contains **`adb_enabled`**, **`ACCESS_SUPERUSER`** and
  **`HIDE_OVERLAY_WINDOWS`**. (§6, §3)
- **Economy/state are server-authoritative**; "working gameplay cheat: not feasible client-side". (§9)
  → Assume behavioural/statistical detection on the **server**, and device/root/overlay detection
  **on the client**.

**Consequences for our design, before any detail:**
1. `su`/root is the *most* exposed path — LIAPP literally probes `ACCESS_SUPERUSER`. Prefer Shizuku
   over the **ADB/wireless-debugging backend** (uid **2000**, no `su`, `Shizuku.getUid()==2000`) and
   never Sui/Magisk on the test device. (§2.2)
2. Accessibility service is a **client-side tell that needs no attacker permission** to read — the
   single cheapest detection. Kill it. (§1.1)
3. `HIDE_OVERLAY_WINDOWS` is in LIAPP's string pool ⇒ the game can hide type-2032 overlays; it still
   cannot *enumerate* them. Make the overlay optional/cosmetic. (§1.3)

---

## 1. DETECTION VECTORS — ranked by likelihood a game like TWOM uses them

Ranking blends (a) cost to the attacker, (b) reliability, (c) evidence from the TWOM RE (the game
already has a per-touch hook and a root/repack reporter).

### V1 — Enabled-accessibility-service list  ·  **LIKELIHOOD: HIGH**  ·  RELIABILITY: HIGH

**What the game observes.** A regular app can read the *entire* set of enabled accessibility services,
including our package/service name, with **no permission and no special capability**:

```java
// return value seen by ANY app; no permission
AccessibilityManager am = (AccessibilityManager) ctx.getSystemService(Context.ACCESSIBILITY_SERVICE);
am.isEnabled();                                                   // any a11y service on at all
List<AccessibilityServiceInfo> lst =
    am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
for (AccessibilityServiceInfo i : lst)
    // i.getResolveInfo().serviceInfo.packageName  -> "com.lcs.tapper"
    // i.getResolveInfo().serviceInfo.name         -> "com.lcs.tapper.TapService"
    // i.getId()                                    -> flattened ComponentName
```
Or the equally-public raw setting (no permission): `Settings.Secure.getString(cr,
Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)` (a `:`-separated list of flattened
`ComponentName`s), plus `Settings.Secure.ACCESSIBILITY_ENABLED`. **[V]**

**Permission required:** none. Reading `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` is not a
protected read. **[V]**

**Regular app vs accessibility service — the part people get wrong:**
- A **regular app** sees `packageName` + `serviceName` + `id` of every enabled service (above). It does
  **not** get the service's live `AccessibilityNodeInfo`, its window list, or its event stream. **[V]**
- An **accessibility service** (i.e. *us*) additionally sees all `AccessibilityWindowInfo`,
  `AccessibilityNodeInfo`, and `AccessibilityEvent`s of other apps — but that is our capability, not
  the game's. **[V]**
- So the game does not need to be an accessibility service to fingerprint us: two public calls are
  enough. **This is the top reason to abandon the accessibility path.**

**Reliability: HIGH.** The list is authoritative, cheap, and the values are stable. The only evasion
is to be *absent* from the list (→ Shizuku) or to hide behind a service name that looks legitimate
(still an unexpected package — brittle). **[V]**

**Defeat:** don't register an `AccessibilityService` at all. With Shizuku we remove
`TapService` (accessibility) from the enabled set entirely. (§2.1)

---

### V2 — Injected-input fingerprinting  ·  **LIKELIHOOD: MEDIUM–HIGH**  ·  RELIABILITY: MEDIUM (version-dependent)

Both the accessibility path (`dispatchGesture`) and the shell path (`input …`) inject through the same
kernel/InputFlinger path. AOSP's shell `input` builds its events in `InputShellCommand` with
`MotionEvent.obtain(downTime, when, action, pointerCount, pointerProperties, pointerCoords,
DEFAULT_META_STATE, DEFAULT_BUTTON_STATE, DEFAULT_PRECISION_X, DEFAULT_PRECISION_Y,
getInputDeviceId(inputSource), DEFAULT_EDGE_FLAGS, inputSource, displayId, DEFAULT_FLAGS)` and injects
with `INJECT_INPUT_EVENT_MODE_WAIT_FOR_FINISH`; injection requires `android.permission.INJECT_EVENTS`,
held by **shell uid 2000** (and root) but **not** by normal apps. **[V]** (`InputManagerService.injectInputEvent`)

The game, receiving the resulting `MotionEvent`, can inspect — all public SDK, no permission:
`getDeviceId()`, `getSource()`, `getToolType(0)`, `getPressure(0)`, `getSize(0)`, `getDownTime()`,
`getEventTime()`, `getActionMasked()`, `getPointerCount()`, `getAxisValue(AXIS_*)`, and (API 31+)
`getClassification()`. **[V]**

Concrete tells and how reliable each is:

| Tell | What the game sees | Reliability |
|---|---|---|
| `input tap x y` → **no `ACTION_MOVE` samples** between DOWN and UP | A real finger always emits ≥1 MOVE; a 1-event tap is synthetic. | **MED–HIGH [V]** |
| `getPressure(0)` / `getSize(0)` **constant** across all events | `InputShellCommand` only sets `x,y`; pressure/size stay at default, unlike a digitizer. | **MED [V]** |
| `getDeviceId()` | `getInputDeviceId(SOURCE_TOUCHSCREEN)` resolves the **primary touchscreen id** if one exists, else `DEFAULT_DEVICE_ID`. On Android 10+ phones a touchscreen exists → id can look *real*; on older/other builds it was a virtual id. | **LOW–MED, version-dependent [V]** |
| `getDownTime()==getEventTime()` and **fixed** spacing | `input tap` DOWN/UP timestamps are machine-regular. | **MED [V]** |
| `getSource()==SOURCE_TOUCHSCREEN`, `getToolType()==TOOL_TYPE_FINGER` | **Matches** a real finger — not a tell by itself. | **n/a [V]** |
| `input swipe` MOVE cadence is **linear** (`lerp`) at near-fixed steps | A perfectly straight, evenly-sampled path is synthetic. | **MED for drags [V]** |
| `dispatchGesture` events | Accessibility-injected; same inject path, and the game *also* gets V1 for free. | **MED [V]** |

**Permission required to observe:** none. **Reliability: MEDIUM**, because the deviceId/source/toolType
are partly spoofed to look real; the durable tells are the **missing MOVE samples, constant
pressure/size, and machine-regular timestamps**. **[V]** These are version-dependent across the
`InputShellCommand` implementations, so treat DEVICE-ID as unreliable and the MOVE/pressure/timing
pattern as the real fingerprint. **[U]** for the exact per-device values on the vivo V2032.

**Defeat:** (a) emit strokes that contain MOVE samples and a jittered path with human-like timing
(use `input swipe` with a ~1–3 px displacement rather than `input tap`, or hand-rolled
`input motionevent` DOWN/MOVE…/UP); (b) jitter the geometry and duration (§2.4). Even so, `input`'s
injected events can never be *perfectly* identical to a digitizer — treat V2 as **mitigate, not
eliminate**. The Shizuku path's win is removing V1 outright and making us indistinguishable from the
adb-testing traffic the game already tolerates from developers.

*(Note: `MotionEvent` has no public "is-injected" flag; there is no `getFlags()` bit a normal app can
test for injection. The only public behavioural signal is the event shape itself.)* **[V]**

---

### V3 — Overlay-window detection  ·  **LIKELIHOOD: LOW–MEDIUM**  ·  RELIABILITY: LOW (for detection) / HIGH (for hiding)

**What the game can and cannot do.**
- **Cannot enumerate** another app's windows. There is **no public API** for a normal app to list
  other apps' `TYPE_APPLICATION_OVERLAY` windows; `WindowManager.getDefaultDisplay()`/`getCurrentWindowMetrics`
  expose metrics, not foreign windows. **[V]**
- `Settings.canDrawOverlays(ctx)` returns whether the **calling** app may draw overlays — **not**
  whether a foreign overlay exists. **[V]**
- **Android 12+ hiding:** `Window.setHideOverlayWindows(true)` requires `Manifest.permission.HIDE_OVERLAY_WINDOWS`
  (a *normal* permission, grantable at install) and sets `SYSTEM_FLAG_HIDE_NON_SYSTEM_OVERLAY_WINDOWS`,
  causing the system to hide non-system overlays while that window is visible. **[V]** It does not tell
  the game *whether* an overlay was present.
- `MotionEvent.FLAG_WINDOW_IS_OBSCURED` (API 9+) / `FLAG_WINDOW_IS_PARTIALLY_OBSCURED` (API 29+):
  set by the input dispatcher when a window above is obscuring the target and non-touchable overlays
  may or may not set it. Historically `FLAG_WINDOW_IS_OBSCURED` **stopped firing on API 31+** in favour
  of the partial flag. **[V]** Our markers are `FLAG_NOT_FOCUSABLE` overlays; if we also set
  `FLAG_NOT_TOUCHABLE` (flag `16`) they won't obscure touches.
- `View.getWindowVisibility()` / `getWindowToken()` report **attachment**, not "hidden by another app".
  An overlay app **cannot reliably detect** that Android 12 hid it. **[V]**

**TWOM-specific:** LIAPP's recovered string pool contains **`HIDE_OVERLAY_WINDOWS`** (§6) — a strong
signal the game (or packer) can call `setHideOverlayWindows(true)`, i.e. it may **hide** our
marker/float overlay. That is a UX problem, not an identity leak. **[U]** that TWOM actually calls it.

**Permission required (game side):** `HIDE_OVERLAY_WINDOWS` (normal). **Reliability as a *detector*:
LOW.** **[V]**

**Defeat / mitigation:** make the overlay **optional and non-essential** (a settings panel only, not
required for injection), set `FLAG_NOT_TOUCHABLE` so markers never trigger obscuring flags, and prefer
to keep the control UI in our own activity rather than an always-on overlay during play.

---

### V4 — Foreground-service / process visibility  ·  **LIKELIHOOD: LOW**  ·  RELIABILITY: LOW

- `ActivityManager.getRunningServices(int)` — **deprecated**, and since Android 8 (API 26) returns only
  the **caller's own** services. **[V]**
- `ActivityManager.getRunningAppProcesses()` — since Android 5.1 returns only the caller's app (and
  some system processes). **[V]**
- Listing installed packages (to spot "the clicker app") is blocked by **package visibility**
  (Android 11+): the game sees other packages only if it declares `<queries>` or holds
  `QUERY_ALL_PACKAGES`. The RE session noted a recovered LIAPP string **`QUERY_ALL_PACKAGE`**. (§6) **[V]**
  So this is not impossible for TWOM, but it identifies *our app being installed*, not *that it is
  clicking* — a much weaker signal, and it fires even when the clicker is idle.
- `UsageStatsManager` (to see our FGS) needs `PACKAGE_USAGE_STATS`, a **special** user-granted
  permission via Settings. **[V]**

**Permission required:** special/none (mostly blocked). **Reliability: LOW.** We can also run the
injection engine inside the **already-declared** `RootFloatService` (a `specialUse` FGS, manifest `:8-9`)
so there is no *new* FGS to notice. **[V]** for the existing FGS declaration.

---

### V5 — Statistical / behavioural detection (server-authoritative)  ·  **LIKELIHOOD: MEDIUM**  ·  RELIABILITY: MEDIUM–HIGH *if implemented*

TWOM's economy/state are server-authoritative (§9) and Hercules reports to the server (§2.4), so the
server is the natural place for behavioural statistics. What it can compute from the tap stream:

| Test | Rejects | Notes |
|---|---|---|
| **CV = σ/μ of inter-tap intervals** | constant interval (CV≈0). | The base app is a **guaranteed hit**: `interval` is fixed ⇒ CV=0. |
| **χ² / KS goodness-of-fit** on the interval histogram | uniform box (bounded support) vs. a real right-skewed cadence. | See §2.4 numbers. |
| **Lag-1 (and higher) autocorrelation** of intervals | perfectly i.i.d. samples (too clean) *and* periodic patterns. | Humans show a small positive short-lag autocorr. |
| **χ² / normality on tap coordinates** | uniform-box jitter (flat-topped, hard-bounded). | Base app's `rnd()` is uniform ⇒ detectable. |
| **Repeat-run detection** | identical interval sequence / identical coordinates across runs or sessions. | Base app shares one unseeded `Random` → reproducible. |
| **100%-hit rate** | no misses ever. | Humans miss; a clicker doesn't. |
| **Inter-event-time bimodality** | no pauses/breaks. | Humans pause; a metronome doesn't. |

**What we can reason about it:** these tests are cheap and don't even need to leave the client, but the
server sees the *authoritative* accepted-tap timestamps; the client can only be fooled up to the
network/jitter smoothing it applies. So the humaniser (§2.4) is defence in depth. **[U]** whether
TWOM runs them; the RE session did not capture server-side logic (server-authoritative, §9).

---

## 2. COUNTERMEASURES

### 2.1 Chosen injection strategy

**Primary path: Shizuku (ADB backend, uid 2000) → `input` command as shell.**
Reuse the app's existing shell command strings (`rootTap`/`rootSwipe`, `:2988-3006`) but replace
`Runtime.exec(new String[]{"su","-c",cmd})` with `Shizuku.newProcess(new String[]{"/system/bin/sh","-c",cmd}, null, null)`.

Why this beats both existing paths:

| Property | Accessibility (`dispatchGesture`) | Root (`su -c input`) | **Shizuku-ADB (`input`)** |
|---|---|---|---|
| Appears in `ENABLED_ACCESSIBILITY_SERVICES` (V1) | **YES — top tell** | no | **no** |
| Needs an app the game can detect as "root manager" | n/a | `su`/`ACCESS_SUPERUSER` (LIAPP probes it) | Shizuku manager app present ▸ only visible if game declares `<queries>` (V4) |
| Privilege | our process (accessibility) | uid 0 (huge footprint) | uid 2000, **no `su`** |
| `Shizuku.getUid()` | — | — | **2000** (verify to avoid Sui/root backend) |
| Injected-event tell (V2) | yes | yes | yes (same `input` path) |
| Per-tap cost | low (in-process) | fork `su` per tap (slow) | fork `/system/bin/sh` per tap (~tens of ms) |

**Trade-offs:** we still carry the V2 injected-event fingerprint (unavoidable for any synthetic
input) and we now depend on Shizuku being installed + started + authorised (§2.2). We *gain* the
elimination of V1 (the cheapest, most reliable detection) and we lose the root footprint that LIAPP
explicitly probes. Net: **strictly safer than the two existing paths**, at the cost of a heavier
setup and per-tap process overhead.

**Backend rule:** use Shizuku started via **wireless debugging / adb** (`Shizuku.getUid()==2000`).
Reject the **Sui/Magisk** backend (uid 0) — that reintroduces the root tell LIAPP probes. Check
`Shizuku.getUid()` at readiness time and refuse to inject if it returns `0` unless the user explicitly
opts into root mode (and then route to the existing `su` path instead).

**Drop the accessibility service from the shipped build (or leave it disabled).** Keep the class for
users who prefer it, but default `execMode` must be *Shizuku*, and the accessibility service must not
be enabled on the device during play (else V1 fires). Guard: `DetectionGuard` (§3) warns if the
accessibility service is enabled while the Shizuku mode is active.

### 2.2 Shizuku integration checklist

**Dependencies** (`app/build.gradle`):
```gradle
def shizuku_version = "13.1.5"           // any 13.x
implementation "dev.rikka.shizuku:api:$shizuku_version"
implementation "dev.rikka.shizuku:provider:$shizuku_version"
```
If we vendor source instead, `include ':aidl', ':shared', ':api', ':provider'`. **[V]**

**Manifest edits** — add inside `<application>` in `/home/node/whale/apktool/AndroidManifest.xml`
(current file has `<uses-permission>` ×5 and `<application>`):
```xml
<!-- (1) the permission the app requests at runtime -->
<uses-permission android:name="moe.shizuku.manager.permission.API_V23"/>
<!-- (2) optional but good hygiene: let us resolve the manager on Android 11+ -->
<queries>
    <package android:name="moe.shizuku.privileged.api"/>
</queries>
```
and *inside* `<application>`:
```xml
<provider
    android:name="rikka.shizuku.ShizukuProvider"
    android:authorities="${applicationId}.shizuku"
    android:multiprocess="false"
    android:enabled="true"
    android:exported="true"
    android:permission="android.permission.INTERACT_ACROSS_USERS_FULL"/>
```
**[V]** (the four provider attributes are load-bearing: `authorities` must be `<pkg>.shizuku`; `exported=true`
so the shell-uid server can reach it; `multiprocess=false` because the binder is delivered once per
app *process*; `permission=INTERACT_ACROSS_USERS_FULL` because only shell/root hold it, blocking spoofed
delivery.)

**Readiness "triple"** (all three must hold before injecting):
1. **Installed + running** → `Shizuku.pingBinder() == true` (binder alive). **[V]** Register
   `Shizuku.addBinderReceivedListenerSticky(...)` on `Application.onCreate` and
   `addBinderDeadListener(...)` to tear down injection when the user stops Shizuku.
2. **Permission granted** → `Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED`;
   if not, call `Shizuku.requestPermission(REQ)` and read the result via
   `Shizuku.addRequestPermissionResultListener(...)`. **[V]**
3. **Not pre-v11** → `Shizuku.isPreV11() == false`. **[V]**
4. **(guard)** `Shizuku.getUid() == 2000` for the ADB backend — refuse/warn if `0` (Sui/root). **[V]**

Exact API used by the injector (verified against Shizuku-API master):
- `Shizuku.newProcess(String[] cmd, String[] env, String dir)` → `ShizukuRemoteProcess`. **[U]** on the
  exact 3-arg signature (name is right; confirm arity against the pinned `dev.rikka.shizuku:api` version —
  it is the historical signature). *Deprecated, slated for removal in Shizuku v14* — wrap it behind
  `InputInjector` so it can be swapped for a shell `UserService` later. **[V]**
- `rikka.shizuku.ShizukuBinderWrapper` — for the "remote binder call" pattern (forward Binder calls to
  the shell uid); **not needed** for the `input` path, only if we later call `IInputManager` directly. **[V]**
- `Shizuku.getBinder()`, `Shizuku.getUid()`, `Shizuku.pingBinder()`, `Shizuku.checkSelfPermission()`,
  `Shizuku.requestPermission(int)`, `Shizuku.shouldShowRequestPermissionRationale()`,
  `Shizuku.isPreV11()`, `add/removeBinderReceivedListener(Sticky)`, `add/removeBinderDeadListener`,
  `add/removeRequestPermissionResultListener`. **[V]**

**KNOWN PITFALL — no timed `waitFor`.** `ShizukuRemoteProcess extends java.lang.Process` but only
overrides the **no-arg** `waitFor()` and adds its own `waitForTimeout(long, TimeUnit)` and `alive()`.
It does **not** override the `Process.waitFor(long, TimeUnit)` overload, so calling
`proc.waitFor(timeout, unit)` runs the JDK default, which polls `exitValue()` and — because
`ShizukuRemoteProcess.exitValue()` delegates to the remote stub — does not behave as a reliable
timed wait. **[V]** (read from `ShizukuRemoteProcess.java`.)

**Therefore detect completion by output-stream EOF + latch + timed await**, never by the timed overload:

```kotlin
fun runAsShell(cmd: String, timeoutMs: Long = 1000): ShellResult {
    require(Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED)
    val proc = Shizuku.newProcess(arrayOf("/system/bin/sh", "-c", cmd), null, null)
    val done = CountDownLatch(1)
    val out = StringBuilder(); val err = StringBuilder()
    val tOut = Thread { proc.inputStream.use { it.copyTo(StringBuilderOutputStream(out)) }; done.countDown() }
    val tErr = Thread { proc.errorStream.use { it.copyTo(StringBuilderOutputStream(err)) } }
    tOut.start(); tErr.start()
    // EOF on stdout == process finished writing == effectively complete
    val finished = done.await(timeoutMs, TimeUnit.MILLISECONDS)
    if (!finished) { proc.destroy(); return ShellResult(false, out.toString(), err.toString(), timedOut = true) }
    return ShellResult(true, out.toString(), err.toString(), timedOut = false)
}
```
Rationale: for one-shot `input` commands the shell writes nothing and closes stdout on exit, so stdout
EOF is a reliable "done" edge; the latch converts it into an awaitable with a timeout. **[V]** for the
mechanism; the *choice of stdout* (rather than an explicit marker) is the standard pattern. **[U]**
that stdout is guaranteed to close on every device's `/system/bin/sh` — if a device misbehaves, fall
back to `ShizukuRemoteProcess.waitForTimeout(t, u)` / `alive()` polling (both public on that class). **[V]**

**Additional pitfalls:**
- All `Shizuku.*` static methods throw `IllegalStateException("binder haven't been received")` if called
  before the binder arrives — gate every call on `pingBinder()`. **[V]**
- The provider must be `multiprocess=false`; do not run the injector from a secondary process without
  `ShizukuProvider.enableMultiProcessSupport(true)`. **[V]**
- Shizuku on a non-rooted device must be re-started after every reboot (adb/wireless debugging); surface
  this in the readiness UI. **[V]**

### 2.3 Injection mechanics as shell

`input` syntax we use (from `InputShellCommand`):
- `input tap <x> <y>` — DOWN+UP, **no MOVE** (V2 tell).
- `input swipe <x1> <y1> <x2> <y2> <dur>` — DOWN + lerped MOVE(s) + UP. **Preferred for taps**: call with
  a ~1–3 px displacement and a human duration so the stream contains MOVE samples and a realistic dwell.
- `input motionevent <SOURCE> <DOWN|MOVE|UP|CANCEL> <x> <y>` — one event per call; source defaults to
  `touchscreen` (`InputDevice.SOURCE_TOUCHSCREEN`). **[V]** Use only for hand-rolled drags where we want
  a non-linear, jittered path (costs one process per event).

**Recommended command builders (replace `rootTap`/`rootSwipe` bodies):**
```
tap(x,y):   "input swipe %d %d %d %d %d" with
              start = jitter(x,y), end = start + N(0,0.8px)   (round to int)
              dur   = clamp(round(N(65,18)), 35, 160)  ms
swipe(x1,y1,x2,y2,dur): "input swipe %d %d %d %d %d" with dur = clamp(N(dur,0.15*dur),50,55000)
long-press(x,y):        "input swipe x y x y <dur>"      (as base app already does at :2994)
```
Every command is one `Shizuku.newProcess` + one EOF-latch wait (§2.2). Budget ≈ tens of ms per tap;
if that proves too slow, open **one** persistent `sh` (`newProcess(["/system/bin/sh"],null,null)`),
write commands to its stdin, and use an explicit sentinel (`cmd; echo __DONE$?`) read from stdout —
but note the task-prescribed per-command EOF-latch is simpler and robust; only optimise if profiling
demands it.

### 2.4 Humanisation engine (core anti-detection)

Replaces the base app's `rnd(i)` (uniform, `:2981-2986`) and the fixed `interval` (`:133`). All APIs are
**pure JVM** (no `android.*`) so they are unit-testable off-device (§3).

**(a) Inter-tap interval — log-normal + AR(1) drift.**
Model the *log* interval as an AR(1) process so the marginal is log-normal and short-lag
autocorrelation is positive (human-like), not i.i.d. and not periodic:

```
mu      = ln(median_ms)                       // median == the user's nominal interval
sigma   = sigma_session                       // per-session shape, sampled once (see (f))
phi     = phi_session                         // AR(1) coefficient, ~0..0.2
eps_sd  = sigma * sqrt(1 - phi^2)
x_t     = mu + phi*(x_{t-1} - mu) + N(0, eps_sd)
interval_t = exp(x_t)                          // ms; clip to [minMs, maxMs]
```
Concrete parameters (median 500 ms nominal; from a 10 000-sample simulation I ran):

| Model | mean | σ | CV | p5 | p95 | lag-1 autocorr |
|---|---|---|---|---|---|---|
| **current: constant 500** | 500 | **0** | **0.000** | 500 | 500 | n/a |
| current-style uniform ±100 | 500 | 58 | 0.116 | 409 | 590 | +0.005 |
| **log-normal σ=0.22** | 512 | 115 | **0.224** | 348 | 719 | +0.023 |
| **AR(1) φ=0.15, σ=0.22** | 513 | 115 | 0.225 | 348 | 721 | **+0.153** |

**Recommended:** `sigma_session ∈ [0.18, 0.30]` (sample per session), `phi_session ∈ [0.05, 0.18]`.
Justification against the tests a game runs:
- **CV** — constant gives CV=0 (instant flag); uniform gives CV≈0.12 with **hard bounds** (nothing
  outside p5..p95 → a KS/χ² test sees a truncated support); log-normal gives CV≈0.22, inside the human
  band (~0.15–0.35) **[U]** for the exact band, and has an unbounded upper tail.
- **χ² on interval buckets** — equal-width buckets: constant ⇒ χ² astronomically large; uniform ⇒ large
  (flat vs. any peaked expectation); log-normal ⇒ plausible goodness-of-fit once expected counts are
  taken from the *fitted* log-normal (do **not** test against a uniform expectation — see §2.4 note).
- **Lag-1 autocorrelation** — pure i.i.d. samples give ≈0 (a "too clean" tell for very long series);
  AR(1) φ=0.15 gives ≈+0.15, matching a human's drift without the near-1 value a periodic/scripted
  pattern would show.

**(b) Positional jitter — 2-D Gaussian, not a uniform box.**
```
dx = round(N(0, sigma_px));  dy = round(N(0, sigma_px))   // Box–Muller via Random.nextGaussian()
sigma_px_session ∈ [3, 8]      // steady-thumb spread; 8 px ≈ 2 mm on a ~400 dpi phone  [U]
truncate to hitRadius (reject |d|>hitRadius, or clamp)     // never land outside the widget
```
Simulation check: uniform `[-10,10]` has **excess kurtosis −1.19** (flat-topped) vs. Gaussian ≈ **0.0** —
a normality/kurtosis test separates them cleanly. So replacing `rnd()` with `nextGaussian()` removes the
V5 coordinate tell.

**(c) Occasional misses.** With probability `p_miss_session ∈ [0.01, 0.03]` per tap, either (i) offset the
tap by ~1.5–2.5×`hitRadius` (lands beside the button) or (ii) drop the tap entirely. Justification: a
χ² on hit-vs-miss over a session rejects the 100 %-hit clicker. Keep the rate low so gameplay still works.

**(d) Occasional pauses.** Two-state semi-Markov "rhythm": state `ACTIVE` (draw intervals from (a)) with
mean `mean_active_session ∈ [60, 240] s`, then state `PAUSE` with duration
`exp(mean = pause_mean_session ∈ [3, 30] s)`; each pause ends back in `ACTIVE`. Additionally, a rare
"long break" (`p ∈ [0.002, 0.01]` per pause) of 2–10 min. Justification: makes the inter-event-time
histogram **bimodal** (dense active band + a far tail), matching human sessions and defeating a
single-mode fit.

**(e) Non-repeating tap *sequence*.** The base app repeats `acts` in a fixed order. Change to:
- pick the next target **uniformly at random** among the profile's points (or weighted), or
- **shuffle-without-immediate-repeat** (sample until `index != lastIndex`), or
- a first-order Markov chain over points (transition matrix jittered per session).
Also randomise the **reach count**: `reach_session ∈ [2, 6]` taps per burst before retreating to a
different point or pausing. This defeats "identical coordinate repeat counts" and "identical order"
linkage.

**(f) Per-session parameter drift.** At session start, sample once from the ranges above:
`sigma_session`, `phi_session`, `sigma_px_session`, `p_miss_session`, `mean_active_session`,
`pause_mean_session`, `reach_session`. Then let the aim centroid drift with a slow random walk
(`centroid += N(0, 0.5px)` per N taps, clamped to ±`hitRadius`/2) and let `median_ms` wander by a tiny
step (±0.2 %/interval, clamped ±10 %). **Reseed** the RNG per session *and* per run from
`System.nanoTime()`+`SecureRandom` — the base app's single unseeded `Random` (`:163`) is otherwise
reproducible. Justification: identical parameters across sessions let the server link runs; drift
defeats that.

**Server-side smoothing caveat [U]:** the server timestamps taps on arrival, so network jitter already
adds variance — but it also removes fine structure; the humaniser's job is chiefly to defeat *client*
and *statistical* checks and to avoid gross tells (CV≈0, uniform-box positions), not to fool a
sub-frame forensic test.

---

## 3. IMPLEMENTATION PLAN

### 3.1 New module (package `com.lcs.tapper.inject`)

| File | Responsibility | JVM-testable |
|---|---|---|
| `inject/InputInjector.kt` | Interface: `fun tap(x:Int,y:Int,durMs:Long)`, `swipe(...)`, `key(code:Int)`, `isReady():Boolean`, `backend(): Backend`. Pure Kotlin, no android imports in the interface. | ✅ (mock impls) |
| `inject/ShizukuShell.kt` | `runAsShell(cmd, timeoutMs)` via `Shizuku.newProcess` + EOF-latch (§2.2). Readiness triple (`pingBinder`/`checkSelfPermission`/`isPreV11`/`getUid`). | ❌ device-only |
| `inject/ShizukuInputInjector.kt` | `InputInjector` impl building `input swipe/motionevent` strings; uses `ShizukuShell`. | ❌ device-only |
| `inject/RootInputInjector.kt` | Existing `su -c input …` path refactored behind the interface (fallback). | ❌ device-only |
| `inject/AccessibilityInputInjector.kt` | Existing `dispatchGesture` path behind the interface (opt-in only). | ❌ device-only |
| `inject/InputInjectorFactory.kt` | Chooses backend: Shizuku → root → accessibility, by readiness + user preference. | ⚠️ logic testable with fakes |
| `human/Humanizer.kt` | **Core.** `fun nextIntervalMs():Long`, `fun jitter(x,y,radius):Point`, `fun shouldMiss():Boolean`, `fun nextPauseMs():Long`, `fun nextTargetIndex(n,last):Int`, `fun nextReach():Int`. Pure JVM (`java.util.Random`/Kotlin `Random`). | ✅ |
| `human/SessionParams.kt` | Per-session sampled parameters + drift state (pure data + step fn). | ✅ |
| `human/Distributions.kt` | Log-normal, AR(1), Gaussian sampling helpers (no android). | ✅ |
| `guard/DetectionGuard.kt` | `riskReport(ctx): RiskReport` — checks `AccessibilityManager.getEnabledAccessibilityServiceList` (is *our* service enabled?), `Settings.canDrawOverlays`, our overlay type (2032) visibility, `execMode`, `Shizuku.getUid()`; returns warnings. | ✅ decision logic / ❌ probes |
| `guard/RiskReport.kt` | Data class of booleans + severity + suggested action. | ✅ |
| `TouchProfile.kt` | Point list, hitbox radius, nominal interval, exec mode persistence. | ✅ |

Wire `TapService.exec(a0)` (`:997`) so cases 0–4 call `injector.tap(...)` /
`injector.swipe(...)` instead of `rootTap`/`tap`, and replace the `rnd(i3)` positional jitter
(`:1011-1012, :1021-1024, :1032-1033`) with `Humanizer.jitter(...)`; replace the fixed `interval`
sleep with `Humanizer.nextIntervalMs()`.

### 3.2 Manifest edits (exact)

Add to `/home/node/whale/apktool/AndroidManifest.xml`:
1. `<uses-permission android:name="moe.shizuku.manager.permission.API_V23"/>` (top, with the others).
2. `<queries><package android:name="moe.shizuku.privileged.api"/></queries>` (child of `<manifest>`).
3. The `<provider android:name="rikka.shizuku.ShizukuProvider" …/>` block from §2.2 inside `<application>`.

No other manifest change is required; keep the existing `FOREGROUND_SERVICE`/`SYSTEM_ALERT_WINDOW`
declarations (the FGS is reused for the injection thread). Note: **do not remove** the accessibility
`<service>` from the manifest if you keep the class — but default `execMode` to Shizuku.

### 3.3 Humanizer API (pure JVM contract)

```kotlin
class Humanizer(private val p: SessionParams, private val rng: Random) {
    fun nextIntervalMs(): Long          // AR(1) log-normal, §2.4(a)
    fun jitter(centerX:Int, centerY:Int, radius:Int): IntArray  // 2-D Gaussian, §2.4(b)
    fun shouldMiss(): Boolean           // p_miss, §2.4(c)
    fun nextPauseMs(): Long             // semi-Markov pause, §2.4(d)
    fun nextTargetIndex(n:Int, last:Int): Int   // non-repeating, §2.4(e)
    fun nextReach(): Int
    fun drift(): Unit                   // advances centroid/median random walk, §2.4(f)
}
```

### 3.4 Unit tests (pure JVM, `src/test/`, JUnit + a plain RNG)

All assertions use **10 000 samples** and a **seeded** `Random` (deterministic). Tolerances are the
values measured in §2.4.

1. `HumanizerTest.nextInterval_distribution`
   - iterate `nextIntervalMs()` 10 000×; assert
     `mean ∈ [0.85·median, 1.20·median]`, `CV ∈ [0.15, 0.35]`, `p5 < 0.8·median`, `p95 > 1.25·median`,
     and **no two consecutive values equal** (kills the constant-interval tell).
2. `HumanizerTest.nextInterval_autocorrelation`
   - assert lag-1 autocorr ∈ `[0.02, 0.35]` (i.e. **> 0** so it is not i.i.d.-clean, **< 0.5** so it is
     not periodic).
3. `HumanizerTest.nextInterval_goodness_of_fit`
   - fit a log-normal to the samples (MLE on `ln`), bin into quantiles of the fitted CDF, run χ² with
     df = buckets−1−2; assert **p > 0.05** (fails-to-reject = human-plausible).
4. `HumanizerTest.jitter_normality`
   - 10 000 `jitter()` samples on one axis; assert excess kurtosis ∈ `[-0.4, 0.4]` and
     Shapiro-style skewness ∈ `[-0.3,0.3]` (uniform box would give kurtosis ≈ −1.2 and fail).
5. `HumanizerTest.jitter_within_radius`
   - every sample satisfies `dx*dx+dy*dy <= radius*radius`.
6. `HumanizerTest.miss_rate` — observed `shouldMiss()` fraction ∈ `[p/2, 2p]`.
7. `HumanizerTest.pause_bimodality` — concatenated active+pause durations have a gap: assert the mode is
   in the active band and a fat tail exists (e.g. p99 > 5× the active mode).
8. `HumanizerTest.sequence_nonrepeating` — over 10 000 `nextTargetIndex` calls, assert
   `idx[i] != idx[i-1]` **always**, and the per-index frequency is χ²-uniform at p>0.05.
9. `SessionParamsTest.drift_bounded` — after 10 000 `drift()` steps, centroid stays within
   ±`radius/2` and `median` within ±10 %.
10. `DetectionGuardTest.decision` — with a fake observation provider, assert the risk report flags
    "our accessibility service is enabled" and "execMode==shizuku but uid==0" as HIGH.

### 3.5 What is testable off-device on the JVM

- **Yes (pure JVM):** `Humanizer`, `Distributions`, `SessionParams`, `TouchProfile` geometry,
  `RiskReport`/`DetectionGuard` decision logic (inject fake facts), `InputInjector` logic via mock/fake
  implementations, and the command **string builders** if factored out of the Shizuku calls.
- **No (needs a device/emulator):** `ShizukuShell` (binder + shell uid), `ShizukuInputInjector`,
  `RootInputInjector`, `AccessibilityInputInjector`, and the live probes inside `DetectionGuard`
  (`AccessibilityManager`, `Settings.canDrawOverlays`, overlay window visibility).
  → Structure `DetectionGuard` as *probe → plain data → decision* so only the probe layer is device-bound.

---

## 4. Open items / assumptions to confirm before shipping

1. **[U]** `Shizuku.newProcess(String[],String[],String)` exact arity in the pinned Shizuku version
   (it is deprecated for removal in v14). Confirm at build time; if removed, migrate to a shell
   `UserService` calling `IInputManager.injectInputEvent`.
2. **[U]** Whether TWOM declares `<queries>` for `moe.shizuku.privileged.api` (package-visibility tell,
   V4). The RE session found `QUERY_ALL_PACKAGE` in LIAPP's pool (§6), so assume it *can* enumerate —
   motivation to keep the Shizuku manager the only privileged app present.
3. **[U]** Exact `MotionEvent` deviceId/pressure/size values produced by `input` on the vivo V2032 —
   verify with a tiny receiver app before trusting V2 mitigation.
4. **[U]** Whether the server runs the statistical tests in V5 (server logic was not captured; §9).
5. **[V]** If a rooted device must be used, `Shizuku.getUid()==0` reintroduces the root tell LIAPP
   probes (`ACCESS_SUPERUSER`, §6) — the injector’s factory should refuse that backend unless the user
   explicitly opts in.
