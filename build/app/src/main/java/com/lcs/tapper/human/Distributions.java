package com.lcs.tapper.human;

import java.util.Random;

/**
 * Pure-JVM sampling helpers for the humanisation engine.
 *
 * <p>Deliberately free of any {@code android.*} import so the whole engine is
 * unit-testable off-device. Only {@link java.util.Random} / {@link java.lang.Math}
 * are used.
 *
 * <p>See report-detection-design.md §2.4 for the rationale.
 */
public final class Distributions {

    private Distributions() {
        // static helpers only
    }

    /** Gaussian sample (Box–Muller via {@link Random#nextGaussian()}). */
    public static double gaussian(Random rng, double mean, double sd) {
        return mean + sd * rng.nextGaussian();
    }

    /**
     * Log-normal sample parameterised by its <b>median</b> and the sigma of the
     * underlying normal (i.e. {@code exp(ln(median) + N(0, sigma^2))}).
     */
    public static double logNormalFromMedian(Random rng, double median, double sigmaLog) {
        if (median <= 0.0) {
            return 0.0;
        }
        double s = Math.max(0.0, sigmaLog);
        return Math.exp(Math.log(median) + s * rng.nextGaussian());
    }

    /** Uniform double in {@code [lo, hi)}. */
    public static double uniform(Random rng, double lo, double hi) {
        return lo + (hi - lo) * rng.nextDouble();
    }

    /** Exponential sample with the given mean (inverse-CDF method). */
    public static double exponential(Random rng, double mean) {
        if (mean <= 0.0) {
            return 0.0;
        }
        double u = 1.0 - rng.nextDouble(); // strictly in (0, 1]
        double val = -mean * Math.log(u);
        return val == -0.0 ? 0.0 : val;
    }

    /**
     * One AR(1) step of a stationary process whose marginal is
     * {@code N(mu, sigma^2)}:
     * <pre>  x_t = mu + phi*(x_{t-1} - mu) + N(0, sigma^2*(1-phi^2))</pre>
     * The innovation variance is scaled by {@code (1-phi^2)} so the stationary
     * marginal sd stays exactly {@code sigma} (so the CV is phi-independent).
     */
    public static double ar1Step(Random rng, double xPrev, double mu, double phi, double sigma) {
        double p = clamp(phi, -0.999999, 0.999999);
        double epsSd = Math.max(0.0, sigma) * Math.sqrt(1.0 - p * p);
        return mu + p * (xPrev - mu) + epsSd * rng.nextGaussian();
    }

    /** Clamp {@code v} into {@code [lo, hi]}. */
    public static double clamp(double v, double lo, double hi) {
        if (v < lo) {
            return lo;
        }
        if (v > hi) {
            return hi;
        }
        return v;
    }
}
