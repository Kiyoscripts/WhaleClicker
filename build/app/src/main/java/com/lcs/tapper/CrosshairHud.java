package com.lcs.tapper;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.TextView;

/**
 * [V3] Compact floating coordinate readout ({@code x: 540 · y: 1218}) shown offset above
 * the user's thumb during marker dragging or target picking so precision is never obscured.
 */
public final class CrosshairHud {

    private CrosshairHud() {
    }

    public static TextView createBadge(Context ctx) {
        TextView tv = new TextView(ctx);
        float d = ctx.getResources().getDisplayMetrics().density;
        tv.setText("x: 0 · y: 0");
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(0xFFFFFFFF);
        tv.setGravity(Gravity.CENTER);
        int px = (int) (10f * d + 0.5f);
        int py = (int) (5f * d + 0.5f);
        tv.setPadding(px, py, px, py);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xDD111318);
        bg.setCornerRadius(999f);
        tv.setBackground(bg);
        return tv;
    }

    public static void update(TextView badge, int x, int y) {
        if (badge == null) {
            return;
        }
        badge.setText("x: " + x + " · y: " + y);
    }
}
