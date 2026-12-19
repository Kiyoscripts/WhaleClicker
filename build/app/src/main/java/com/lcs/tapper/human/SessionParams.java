package com.lcs.tapper.human;

import java.util.Random;

/**
 * Per-session humanisation parameters, sampled <b>once</b> at session start from
 * the ranges in report-detection-design.md §2.4(f), plus the mutable slow-drift
 * state (aim-centroid random walk and a slow wander of the nominal interval).
 *
 * <p>Pure JVM: no {@code android.*} imports.
 *
 * <p>The sampled ranges (and the reasons) are:
 * <ul>
 *   <li>{@code sigmaLog}  in [0.18, 0.30] — log-normal inter-tap interval shape.</li>
 *   <li>{@code phi}       in [0.05, 0.18] — AR(1) coefficient (small positive autocorrelation).</li>
 *   <li>{@code sigmaPx}   in [3, 8]       — 2-D Gaussian positional jitter (px).</li>
 *   <li>{@code pMiss}     in [0.01, 0.03] — per-tap miss probability.</li>
 *   <li>{@code meanActiveMs} in [60, 240] s — semi-Markov ACTIVE-phase mean.</li>
 *   <li>{@code pauseMeanMs}  in [3, 30] s   — semi-Markov PAUSE mean.</li>
 *   <li>{@code reach}     in [2, 6]        — taps per burst before retreat.</li>
 *   <li>{@code pLongBreak} in [0.002, 0.01] — rare long break per pause.</li>
 * </ul>
 */
public final class SessionParams {

    // ---- sampled once per session (immutable) ---------------------------------
    /** Nominal (median) inter-tap interval in ms — the user's slider value. */
    public final long nominalMedianMs;
    /** sigma of the underlying normal for the log-normal interval. */
    public final double sigmaLog;
    /** AR(1) coefficient of the log-interval process. */
    public final double phi;
    /** std-dev (px) of the 2-D Gaussian positional jitter. */
    public final double sigmaPx;
    /** per-tap miss probability. */
    public final double pMiss;
    /** mean duration of the ACTIVE semi-Markov phase (ms). */
    public final double meanActiveMs;
    /** mean duration of a PAUSE (ms). */
    public final double pauseMeanMs;
    /** minimum taps per burst. */
    public final int reachMin;
    /** maximum taps per burst. */
    public final int reachMax;
    /** probability that a pause is upgraded to a long break. */
    public final double pLongBreak;

    // ---- fixed model bounds ---------------------------------------------------
    public final long minIntervalMs;
    public final long maxIntervalMs;
    /** long-break duration band (2 min .. 10 min). */
    public final double longBreakMinMs = 120000.0;
    public final double longBreakMaxMs = 600000.0;
    /** per-step std-dev of the aim-centroid random walk. */
    public final double driftStdPx = 0.5;
    /** per-step fractional wander of the nominal median interval. */
    public final double medianDriftFrac = 0.002;
    public final double medianClampLo = 0.90;
    public final double medianClampHi = 1.10;

    // ---- mutable drift state --------------------------------------------------
    /** hard bound on |centroid drift| (set to radius/2 by the caller/integrator). */
    public double driftBoundPx;
    private double centroidDriftX = 0.0;
    private double centroidDriftY = 0.0;
    private double medianScale = 1.0;
    private long driftSteps = 0;

    public SessionParams(Random rng, long nominalMedianMs) {
        this(rng, nominalMedianMs, 40L, 4000L, 20.0);
    }

    public SessionParams(Random rng, long nominalMedianMs,
                         long minIntervalMs, long maxIntervalMs, double driftBoundPx) {
        this(rng, nominalMedianMs, minIntervalMs, maxIntervalMs, driftBoundPx, null);
    }

    /** [V3] Construct session params honoring an explicit {@link HumanizerPreset} when provided. */
    public SessionParams(Random rng, long nominalMedianMs,
                         long minIntervalMs, long maxIntervalMs, double driftBoundPx,
                         HumanizerPreset preset) {
        this.nominalMedianMs = Math.max(1L, nominalMedianMs);
        this.minIntervalMs = Math.min(minIntervalMs, maxIntervalMs);
        this.maxIntervalMs = Math.max(minIntervalMs, maxIntervalMs);
        this.driftBoundPx = Math.max(0.0, driftBoundPx);

        if (preset != null) {
            this.sigmaLog = preset.sigmaLog;
            this.phi = preset.phi;
            this.sigmaPx = preset.sigmaPx;
            this.pMiss = preset.pMiss;
            this.pLongBreak = preset.pLongBreak;
        } else {
            this.sigmaLog = Distributions.uniform(rng, 0.18, 0.30);
            this.phi = Distributions.uniform(rng, 0.05, 0.18);
            this.sigmaPx = Distributions.uniform(rng, 3.0, 8.0);
            this.pMiss = Distributions.uniform(rng, 0.01, 0.03);
            this.pLongBreak = Distributions.uniform(rng, 0.002, 0.01);
        }
        this.meanActiveMs = Distributions.uniform(rng, 60.0, 240.0) * 1000.0;
        this.pauseMeanMs = Distributions.uniform(rng, 3.0, 30.0) * 1000.0;

        int a = 2 + rng.nextInt(5); // [2,6]
        int b = 2 + rng.nextInt(5); // [2,6]
        this.reachMin = Math.min(a, b);
        this.reachMax = Math.max(a, b);
    }

    /** The interval median currently in effect (nominal × slow drift). */
    public long currentMedianMs() {
        return Math.round(nominalMedianMs * medianScale);
    }

    public double centroidDriftX() {
        return centroidDriftX;
    }

    public double centroidDriftY() {
        return centroidDriftY;
    }

    public double medianScale() {
        return medianScale;
    }

    public long driftSteps() {
        return driftSteps;
    }

    /**
     * Advance the slow per-session drift by one step: a bounded random walk of the
     * aim centroid (±{@link #driftBoundPx}) and a tiny (±0.2 %) wander of the
     * nominal interval, clamped to ±10 %.
     */
    public void driftStep(Random rng) {
        double nx = centroidDriftX + rng.nextGaussian() * driftStdPx;
        double ny = centroidDriftY + rng.nextGaussian() * driftStdPx;
        double maxR = Math.max(0.0, driftBoundPx);
        double d = Math.hypot(nx, ny);
        if (d > maxR && d > 1e-9) {
            double s = maxR / d;
            nx *= s;
            ny *= s;
        }
        centroidDriftX = nx;
        centroidDriftY = ny;

        double step = (rng.nextDouble() * 2.0 - 1.0) * medianDriftFrac;
        medianScale = Distributions.clamp(medianScale * (1.0 + step), medianClampLo, medianClampHi);
        driftSteps++;
    }
}
