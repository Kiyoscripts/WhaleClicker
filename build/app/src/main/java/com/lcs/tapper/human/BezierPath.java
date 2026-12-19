package com.lcs.tapper.human;

import java.util.Random;

/**
 * [V3] Pure-JVM cubic/quadratic Bezier swipe path generator with ease-in/ease-out velocity curve
 * and tap micro-slip dwell helpers. Zero Android imports so it is fully JVM unit-testable.
 */
public final class BezierPath {

    private BezierPath() {
    }

    public static final class Point {
        public final float x;
        public final float y;
        public final long tMs;

        public Point(float x, float y, long tMs) {
            this.x = x;
            this.y = y;
            this.tMs = tMs;
        }
    }

    /**
     * Generate a humanized quadratic Bezier swipe from {@code (x1, y1)} to {@code (x2, y2)}
     * over {@code durationMs}, with perpendicular curvature and smoothstep velocity easing.
     */
    public static Point[] swipe(float x1, float y1, float x2, float y2,
                                long durationMs, int steps, Random rng) {
        int n = Math.max(2, steps);
        long dur = Math.max(40L, durationMs);
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len = Math.hypot(dx, dy);

        // Perpendicular control point offset (~5% to ~14% of swipe length)
        double curveAmp = len * (0.05 + rng.nextDouble() * 0.09) * (rng.nextBoolean() ? 1.0 : -1.0);
        double nx = len > 1e-6 ? (-dy / len) : 0.0;
        double ny = len > 1e-6 ? (dx / len) : 0.0;
        double cx = (x1 + x2) * 0.5 + nx * curveAmp;
        double cy = (y1 + y2) * 0.5 + ny * curveAmp;

        Point[] pts = new Point[n];
        for (int i = 0; i < n; i++) {
            double u = (double) i / (double) (n - 1);
            // Smoothstep ease-in / ease-out velocity curve
            double t = u * u * (3.0 - 2.0 * u);
            double omt = 1.0 - t;
            float px = (float) (omt * omt * x1 + 2.0 * omt * t * cx + t * t * x2);
            float py = (float) (omt * omt * y1 + 2.0 * omt * t * cy + t * t * y2);
            long tMs = Math.round(u * dur);
            pts[i] = new Point(px, py, tMs);
        }
        return pts;
    }

    /** Realistic human finger-down dwell time (ms): clamped N(65, 18) in [35, 160]. */
    public static long tapDwellMs(Random rng) {
        long ms = Math.round(65.0 + 18.0 * rng.nextGaussian());
        return Math.max(35L, Math.min(160L, ms));
    }

    /** Tiny N(0, 0.8 px) micro-slip between DOWN and UP during a single tap. */
    public static float[] tapMicroSlip(float x, float y, Random rng) {
        float sx = x + (float) (rng.nextGaussian() * 0.8);
        float sy = y + (float) (rng.nextGaussian() * 0.8);
        return new float[]{sx, sy};
    }
}
