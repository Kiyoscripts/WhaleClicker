# Integration note — `com.lcs.tapper.human` (pure-JVM humanisation engine)

Files added (all pure JVM, no `android.*` imports, Java 8+ source, compiles clean
under `-Xlint:all` with JDK 17/21):

- `app/src/main/java/com/lcs/tapper/human/Distributions.java`
- `app/src/main/java/com/lcs/tapper/human/SessionParams.java`
- `app/src/main/java/com/lcs/tapper/human/Humanizer.java`
- `tests-jvm/HumanizerTest.java`  (run: `java -cp <out> HumanizerTest`)

## Which methods the integration agent should call

Create one `Humanizer` per session (RNG seeded from `SecureRandom` + session id +
`nanoTime`, so no two sessions/runs ever repeat):

```java
Humanizer h = Humanizer.newSession(sessionId);          // median defaults to 500 ms
// or: Humanizer.newSession(sessionId, userSliderMs);
```

Then, in the tap loop:

| Call | What it gives you | Where it goes |
|---|---|---|
| `long h.nextDelayMs()` | log-normal + AR(1) inter-tap delay (ms) | replace the fixed `interval` sleep |
| `int[] h.jitter(centerX, centerY, radius)` | absolute `{x,y}` to tap — 2-D Gaussian, always within `radius` px of centre | replace `rnd(i)` positional jitter |
| `int h.jitterX()` / `int h.jitterY()` | single-axis Gaussian offset (px), N(0, sigmaPx) | when you want the raw dx/dy separately |
| `boolean h.shouldMiss()` | true with `p_miss` → skip/miss this tap | per-tap |
| `long h.maybePauseMs()` | 0 normally; else a pause duration (semi-Markov) | add to the sleep after a tap |
| `int h.nextTargetIndex(n, last)` | next target index, guaranteed `!= last` | replaces the fixed `acts` order; pass `last < 0` first |
| `int h.nextReach()` | taps in this burst | randomise burst length |
| `void h.drift()` | advances slow centroid/median drift one step | call once per tap (or every few taps) |

Read-only parameters (for logging/UI): `h.params().sigmaLog / .phi / .sigmaPx / .pMiss`.
If the widget radius changes, set `h.params().driftBoundPx = radius / 2.0;` so the
aim dance stays inside the hitbox.

Timing pattern per tap:

```java
long d = h.nextDelayMs();
long pause = h.maybePauseMs();
sleep(d + pause);
if (h.shouldMiss()) { /* skip the tap; optionally tap beside the button */ }
else { int[] pt = h.jitter(cx, cy, radius); inject.tap(pt[0], pt[1]); }
h.drift();
```

## Measured statistics (10 000 interval + jitter samples; seed 12553)

- interval: mean 511.6 ms, sd 117.5, **CV 0.2297** (~0.22 target), **lag-1 autocorr 0.1532** (~0.15 target), min 211 / max 1366 ms, no two consecutive equal.
- jitter X: sd 6.5925 (≈ sigmaPx 6.561), **excess kurtosis 0.015** (uniform box would be ≈ −1.2), skew −0.014.
- 2-D jitter always `dx²+dy² ≤ radius²`.
- miss rate 0.0211 vs p_miss 0.0209; pause histogram bimodal (mode 450 ms, p99.9 ≈ 15 s, max ≈ 387 s).
- full PASS log: `/home/node/whale/human-test-output.txt` (27/27 assertions PASS).
