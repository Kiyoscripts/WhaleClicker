package com.lcs.tapper.inject;

import java.util.Arrays;

/**
 * [V2] Thread-safe rolling ring buffer tracking injection latency (p50 / p95 / p99 ms)
 * and success/failure counts for live diagnostics.
 */
public final class LatencyTracker {

    private static final int CAP = 128;
    private static final long[] SAMPLES = new long[CAP];
    private static int head = 0;
    private static int count = 0;
    private static long okCount = 0;
    private static long failCount = 0;

    private LatencyTracker() {
    }

    public static synchronized void record(long latencyMs, boolean ok) {
        SAMPLES[head] = Math.max(0L, latencyMs);
        head = (head + 1) % CAP;
        if (count < CAP) {
            count++;
        }
        if (ok) {
            okCount++;
        } else {
            failCount++;
        }
    }

    public static synchronized void reset() {
        head = 0;
        count = 0;
        okCount = 0;
        failCount = 0;
    }

    public static synchronized String summary() {
        if (count == 0) {
            return "No samples yet";
        }
        long[] copy = new long[count];
        System.arraycopy(SAMPLES, 0, copy, 0, count);
        Arrays.sort(copy);
        long p50 = copy[Math.min(count - 1, (int) (count * 0.50))];
        long p95 = copy[Math.min(count - 1, (int) (count * 0.95))];
        long p99 = copy[Math.min(count - 1, (int) (count * 0.99))];
        return "p50 " + p50 + "ms · p95 " + p95 + "ms · p99 " + p99 + "ms · ok " + okCount + " / fail " + failCount;
    }
}
