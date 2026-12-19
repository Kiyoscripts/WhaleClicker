package com.lcs.tapper;

import android.content.Context;
import android.view.HapticFeedbackConstants;
import android.view.View;

/**
 * [V2] Optional subtle haptic feedback helper (controlled via {@code hapticsEnabled} pref).
 */
public final class HapticHelper {

    public static final String PREF_ENABLED = "hapticsEnabled";
    public static final String PREF_KEEP_SCREEN_ON = "keepScreenOn";
    public static final String PREF_VOL_STOP = "volumeDownStop";

    private HapticHelper() {
    }

    public static boolean isEnabled(Context ctx) {
        try {
            return ctx.getSharedPreferences("tap", Context.MODE_PRIVATE)
                    .getBoolean(PREF_ENABLED, true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static void tick(View v) {
        if (v == null || !isEnabled(v.getContext())) {
            return;
        }
        try {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        } catch (Throwable ignored) {
        }
    }

    public static void confirm(View v) {
        if (v == null || !isEnabled(v.getContext())) {
            return;
        }
        try {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        } catch (Throwable ignored) {
        }
    }
}
