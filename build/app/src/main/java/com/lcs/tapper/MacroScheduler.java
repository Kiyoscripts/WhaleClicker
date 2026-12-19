package com.lcs.tapper;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * [V3] One-shot scheduled start helper using {@link AlarmManager} to trigger the clicker
 * after a countdown delay (e.g. 10s, 1m, 5m, 15m) without needing a background thread.
 */
public final class MacroScheduler {

    private static final int REQ_CODE = 0x5A33;

    private MacroScheduler() {
    }

    public static void scheduleStartAfter(Context ctx, long delayMs) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null || delayMs <= 0L) {
            return;
        }
        long triggerAt = System.currentTimeMillis() + delayMs;
        PendingIntent pi = buildStartIntent(ctx);
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void cancel(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        try {
            am.cancel(buildStartIntent(ctx));
        } catch (Throwable ignored) {
        }
    }

    private static PendingIntent buildStartIntent(Context ctx) {
        Intent cmd = new Intent("com.lcs.tapper.CMD");
        cmd.setPackage(ctx.getPackageName());
        cmd.putExtra("cmd", "start");
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(ctx, REQ_CODE, cmd, flags);
    }
}
