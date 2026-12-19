package com.lcs.tapper.human;

import java.security.SecureRandom;
import java.util.Random;

/**
 * Core humanisation engine (report-detection-design.md §2.4). Replaces the base
 * app's uniform integer jitter ({@code rnd(i)}) and its fixed 500 ms interval.
 *
 * <p>Pure JVM — no {@code android.*} imports — so it can be exercised on the
 * desktop JVM. Everything funnels through the small public API below:
 *
 * <pre>
 *   long  nextDelayMs()                       // (a) AR(1) log-normal inter-tap delay
 *   int   jitterX() / int jitterY()           // (b) single-axis Gaussian offset
 *   int[] jitter(int cx,int cy,int radius)    // (b) coherent 2-D Gaussian point, radius-capped
 *   boolean shouldMiss()                      // (c) p_miss
 *   long  maybePauseMs()                      // (d) semi-Markov pause (0 = none)
 *   int   nextTargetIndex(int n,int last)     // (e) non-repeating target ordering
 *   int   nextReach()                         // (e) taps per burst
 *   void  drift()                             // (f) advance slow per-session drift
 * </pre>
 *
 * <p>Use {@link #newSession(long)} to obtain a session whose RNG is seeded from
 * {@link SecureRandom} mixed with the session id + {@code nanoTime}, so no two
 * sessions (or runs) ever replay the same sequence.
 */
public final class Humanizer {

    public static final long DEFAULT_MEDIAN_MS = 500L;

    private final SessionParams params;
    private final Random rng;

    // AR(1) state: x = ln(interval). Initialised on the current median (log 500).
    private double xPrev;

    // Semi-Markov state.
    private double activeAccumMs = 0.0;
    private double activeTargetMs;
    private long lastIntervalMs = 0L;
    private long lastReturnedMs = Long.MIN_VALUE;

    public Humanizer(SessionParams params, Random rng) {
        this.params = params;
        this.rng = rng;
        this.xPrev = Math.log(params.nominalMedianMs);
        this.activeTargetMs = Distributions.exponential(rng, params.meanActiveMs);
    }

    public SessionParams params() {
        return params;
    }

    /**
     * Seed a fresh session from the platform CSPRNG + the session id + current
     * {@code nanoTime}. Guarantees distinct sequences across sessions and runs.
     */
    public static Humanizer newSession(long sessionId) {
        return newSession(sessionId, DEFAULT_MEDIAN_MS);
    }

    public static Humanizer newSession(long sessionId, long medianMs) {
        return newSession(sessionId, medianMs, null);
    }

    /** [V3] Seed a fresh session using a specific {@link HumanizerPreset}. */
    public static Humanizer newSession(long sessionId, long medianMs, HumanizerPreset preset) {
        SecureRandom sr = new SecureRandom();
        long mix = sr.nextLong()
                ^ (sessionId * 0x9E3779B97F4A7C15L)
                ^ System.nanoTime()
                ^ (((long) Thread.currentThread().hashCode()) << 32);
        Random rng = new Random(mix);
        SessionParams p = new SessionParams(rng, medianMs, 40L, 4000L, 20.0, preset);
        return new Humanizer(p, rng);
    }

    // ---- (a) inter-tap interval: log-normal marginal + AR(1) correlation -------
    /**
     * Next inter-tap delay, milliseconds. The log of the delay follows an AR(1)
     * process whose stationary marginal is log-normal with median
     * {@link SessionParams#nominalMedianMs} and sigma {@link SessionParams#sigmaLog}.
     */
    public long nextDelayMs() {
        long median = params.currentMedianMs();
        double mu = Math.log(median);
        xPrev = Distributions.ar1Step(rng, xPrev, mu, params.phi, params.sigmaLog);
        long ms = Math.round(Math.exp(xPrev));
        if (ms < params.minIntervalMs) {
            ms = params.minIntervalMs;
        }
        if (ms > params.maxIntervalMs) {
            ms = params.maxIntervalMs;
        }
        if (ms == lastReturnedMs && params.maxIntervalMs > params.minIntervalMs) {
            // Sub-millisecond tie-break: never emit two identical consecutive delays,
            // so the output can never be mistaken for the base app's constant interval.
            ms += rng.nextBoolean() ? 1L : -1L;
            if (ms < params.minIntervalMs) {
                ms = Math.min(params.maxIntervalMs, params.minIntervalMs + 1L);
            }
            if (ms > params.maxIntervalMs) {
                ms = Math.max(params.minIntervalMs, params.maxIntervalMs - 1L);
            }
        }
        lastReturnedMs = ms;
        lastIntervalMs = ms;
        return ms;
    }

    // ---- (b) positional jitter: 2-D Gaussian, not a uniform box ---------------
    /** Single-axis Gaussian offset (px), N(0, sigmaPx). */
    public int jitterX() {
        return (int) Math.round(rng.nextGaussian() * params.sigmaPx);
    }

    /** Single-axis Gaussian offset (px), N(0, sigmaPx). */
    public int jitterY() {
        return (int) Math.round(rng.nextGaussian() * params.sigmaPx);
    }

    /**
     * Coherent 2-D Gaussian jitter around {@code (centerX, centerY)}, truncated so
     * the returned point is always within {@code radius} px of the centre.
     *
     * @return absolute {@code {x, y}} to tap.
     */
    public int[] jitter(int centerX, int centerY, int radius) {
        if (radius <= 0) {
            return new int[]{centerX, centerY};
        }
        double ox = params.centroidDriftX();
        double oy = params.centroidDriftY();
        // Keep the effective centroid inside half this target's radius so switching from a
        // large-radius action to a small-radius action does not cluster samples on the rim.
        double maxCentroid = radius * 0.5;
        double cd = Math.hypot(ox, oy);
        if (cd > maxCentroid && cd > 1e-9) {
            double s = maxCentroid / cd;
            ox *= s;
            oy *= s;
        }
        long rr = (long) radius * (long) radius;
        int dx = 0;
        int dy = 0;
        boolean ok = false;
        for (int i = 0; i < 256; i++) {
            dx = (int) Math.round(ox + rng.nextGaussian() * params.sigmaPx);
            dy = (int) Math.round(oy + rng.nextGaussian() * params.sigmaPx);
            if ((long) dx * dx + (long) dy * dy <= rr) {
                ok = true;
                break;
            }
        }
        if (!ok) {
            double d = Math.sqrt((double) dx * dx + (double) dy * dy);
            if (d > 1e-9) {
                double s = (radius * 0.99) / d;
                dx = (int) Math.round(dx * s);
                dy = (int) Math.round(dy * s);
            } else {
                dx = 0;
                dy = 0;
            }
            while ((long) dx * dx + (long) dy * dy > rr) {
                dx = (int) (dx * 0.9);
                dy = (int) (dy * 0.9);
            }
        }
        return new int[]{centerX + dx, centerY + dy};
    }

    // ---- (c) occasional misses ------------------------------------------------
    /** {@code true} with probability {@link SessionParams#pMiss} (the tap should be skipped/missed). */
    public boolean shouldMiss() {
        return rng.nextDouble() < params.pMiss;
    }

    // ---- (d) occasional pauses (two-state semi-Markov) ------------------------
    /**
     * Returns {@code 0} while the engine is in its ACTIVE phase; once the sampled
     * ACTIVE duration has elapsed it returns a PAUSE duration (exponentially
     * distributed, occasionally upgraded to a 2–10 min long break) and starts a
     * fresh ACTIVE phase.
     */
    public long maybePauseMs() {
        double step = lastIntervalMs > 0 ? lastIntervalMs : params.currentMedianMs();
        activeAccumMs += step;
        if (activeAccumMs < activeTargetMs) {
            return 0L;
        }
        activeAccumMs = 0.0;
        activeTargetMs = Distributions.exponential(rng, params.meanActiveMs);

        double pause = Distributions.exponential(rng, params.pauseMeanMs);
        if (rng.nextDouble() < params.pLongBreak) {
            pause += params.longBreakMinMs
                    + rng.nextDouble() * (params.longBreakMaxMs - params.longBreakMinMs);
        }
        return Math.round(pause);
    }

    // ---- (e) non-repeating target ordering ------------------------------------
    /**
     * Next target index in {@code [0, n)} guaranteed {@code != last}, sampled
     * uniformly over the {@code n-1} allowed values. Pass {@code last < 0} (or
     * {@code >= n}) for the first pick of a session.
     */
    public int nextTargetIndex(int n, int last) {
        if (n <= 1) {
            return 0;
        }
        if (last < 0 || last >= n) {
            return rng.nextInt(n);
        }
        int r = rng.nextInt(n - 1);
        return (r >= last) ? r + 1 : r;
    }

    /** Random number of taps for the next burst, uniform in {@code [reachMin, reachMax]}. */
    public int nextReach() {
        if (params.reachMax <= params.reachMin) {
            return params.reachMin;
        }
        return params.reachMin + rng.nextInt(params.reachMax - params.reachMin + 1);
    }

    // ---- (f) slow per-session drift -------------------------------------------
    /** Advance the slow aim-centroid / interval-median drift by one step. */
    public void drift() {
        params.driftStep(rng);
    }
}
