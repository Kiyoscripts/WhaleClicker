package com.lcs.tapper;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

/**
 * [V2] Auto-stop timer & target tap-count cap controller.
 * Prefs: {@code autoStopMinutes} (0 = off, 5/15/30/60) and {@code autoStopTaps} (0 = off).
 */
public final class AutoStopController {

    public static final String PREF_MINUTES = "autoStopMinutes";
    public static final String PREF_TAPS = "autoStopTaps";
    public static final int[] MINUTE_PRESETS = {0, 5, 15, 30, 60};

    private static volatile long deadlineElapsedMs = 0L;
    private static volatile int tapLimit = 0;

    private AutoStopController() {
    }

    /** Arm timer/cap when a new run starts. */
    public static void arm(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("tap", Context.MODE_PRIVATE);
        int mins = Math.max(0, sp.getInt(PREF_MINUTES, 0));
        int taps = Math.max(0, sp.getInt(PREF_TAPS, 0));
        deadlineElapsedMs = mins > 0 ? SystemClock.elapsedRealtime() + mins * 60_000L : 0L;
        tapLimit = taps;
    }

    public static void clear() {
        deadlineElapsedMs = 0L;
        tapLimit = 0;
    }

    /** Returns true when either the time limit or tap cap has been reached. */
    public static boolean shouldStop(long currentTaps) {
        long dl = deadlineElapsedMs;
        if (dl > 0L && SystemClock.elapsedRealtime() >= dl) {
            return true;
        }
        int limit = tapLimit;
        return limit > 0 && currentTaps >= limit;
    }

    /** Remaining milliseconds, or {@code -1} when no timer is active. */
    public static long remainingMs() {
        long dl = deadlineElapsedMs;
        if (dl <= 0L) {
            return -1L;
        }
        return Math.max(0L, dl - SystemClock.elapsedRealtime());
    }
}
