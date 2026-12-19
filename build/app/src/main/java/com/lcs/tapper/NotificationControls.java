package com.lcs.tapper;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * [V3] Builds Pause/Resume and Stop action buttons for the foreground service notification
 * so users can control active runs straight from the notification shade.
 */
public final class NotificationControls {

    private static final int REQ_PAUSE = 0x5A41;
    private static final int REQ_STOP = 0x5A42;

    private NotificationControls() {
    }

    public static void attachActions(Context ctx, Notification.Builder builder, boolean paused) {
        if (builder == null || Build.VERSION.SDK_INT < 23) {
            return;
        }
        PendingIntent pausePi = cmdIntent(ctx, REQ_PAUSE, paused ? "resume" : "pause");
        PendingIntent stopPi = cmdIntent(ctx, REQ_STOP, "stop");
        builder.addAction(new Notification.Action.Builder(
                paused ? R.drawable.ic_play : R.drawable.ic_pause,
                paused ? "Resume" : "Pause",
                pausePi
        ).build());
        builder.addAction(new Notification.Action.Builder(
                R.drawable.ic_stop,
                "Stop",
                stopPi
        ).build());
    }

    private static PendingIntent cmdIntent(Context ctx, int reqCode, String cmd) {
        Intent i = new Intent("com.lcs.tapper.CMD");
        i.setPackage(ctx.getPackageName());
        i.putExtra("cmd", cmd);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(ctx, reqCode, i, flags);
    }
}
