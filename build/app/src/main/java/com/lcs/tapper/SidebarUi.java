package com.lcs.tapper;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import java.util.Collections;

/**
 * [V2] Edge-docked sidebar handle replacing the legacy 60dp circular floating bubble.
 *
 * <p>Visual footprint: a slim 14dp × 82dp flush rounded pill anchored to the left or right
 * {@link OverlayBounds} edge with a 3dp status bar (green when running, muted when idle).
 * Wrapped inside a wider 28dp × 96dp container so it stays easy to tap/drag while looking
 * razor-thin during gameplay.</p>
 */
public final class SidebarUi {

    public static final String PREF_Y_RATIO = "sidebarYRatio";
    public static final String PREF_DOCK_RIGHT = "ballDockRight";

    public static final float HIT_W_DP = 28f;
    public static final float HIT_H_DP = 96f;
    public static final float PILL_W_DP = 14f;
    public static final float PILL_H_DP = 82f;
    public static final float BAR_W_DP = 3f;
    public static final float BAR_H_DP = 36f;

    public static final String TAG_PILL = "sidebarPill";
    public static final String TAG_BAR = "sidebarBar";

    private SidebarUi() {
    }

    public static int dp(Context ctx, float dp) {
        return (int) (dp * ctx.getResources().getDisplayMetrics().density + 0.5f);
    }

    /** Flush rounded background: flat on the docked screen edge, rounded on the inner edge. */
    public static GradientDrawable pillBackground(Context ctx, boolean dockRight) {
        ThemePalette p = ThemePalette.of(ctx);
        int fill = ThemePalette.withOverlayAlpha(ctx, p.surface);
        float r = dp(ctx, 10f);
        float[] radii = dockRight
                ? new float[]{r, r, 0f, 0f, 0f, 0f, r, r}
                : new float[]{0f, 0f, r, r, r, r, 0f, 0f};
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadii(radii);
        d.setStroke(dp(ctx, 1f), p.border);
        return d;
    }

    /** 3dp vertical status bar color (green running / amber paused / muted idle). */
    public static GradientDrawable barBackground(Context ctx, boolean running) {
        return barBackground(ctx, running, false);
    }

    public static GradientDrawable barBackground(Context ctx, boolean running, boolean paused) {
        ThemePalette p = ThemePalette.of(ctx);
        GradientDrawable d = new GradientDrawable();
        d.setColor(paused ? p.amber : (running ? p.green : p.sub));
        d.setCornerRadius(dp(ctx, 2f));
        return d;
    }

    /** Build the full edge-docked handle container (replaces the old circular ball view). */
    public static FrameLayout buildHandle(Context ctx, boolean dockRight, boolean running) {
        int pillW = dp(ctx, PILL_W_DP);
        int pillH = dp(ctx, PILL_H_DP);
        int barW = dp(ctx, BAR_W_DP);
        int barH = dp(ctx, BAR_H_DP);

        FrameLayout root = new FrameLayout(ctx);
        root.setContentDescription(running
                ? "Whale Clicker sidebar handle, running. Tap to open, long press to stop."
                : "Whale Clicker sidebar handle, idle. Tap to open.");

        FrameLayout pill = new FrameLayout(ctx);
        pill.setTag(TAG_PILL);
        pill.setBackground(pillBackground(ctx, dockRight));
        FrameLayout.LayoutParams pillLp = new FrameLayout.LayoutParams(pillW, pillH);
        pillLp.gravity = Gravity.CENTER_VERTICAL | (dockRight ? Gravity.END : Gravity.START);
        root.addView(pill, pillLp);

        View bar = new View(ctx);
        bar.setTag(TAG_BAR);
        bar.setBackground(barBackground(ctx, running));
        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(barW, barH, Gravity.CENTER);
        pill.addView(bar, barLp);

        applyGestureExclusion(root, dp(ctx, HIT_W_DP), dp(ctx, HIT_H_DP));
        return root;
    }

    /** Update handle side styling (corner radii & alignment) after flipping left/right. */
    public static void updateSide(Context ctx, View root, boolean dockRight) {
        if (root == null) {
            return;
        }
        View pill = root.findViewWithTag(TAG_PILL);
        if (pill != null) {
            pill.setBackground(pillBackground(ctx, dockRight));
            if (pill.getLayoutParams() instanceof FrameLayout.LayoutParams) {
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) pill.getLayoutParams();
                lp.gravity = Gravity.CENTER_VERTICAL | (dockRight ? Gravity.END : Gravity.START);
                pill.setLayoutParams(lp);
            }
        }
    }

    /** Update status bar color & TalkBack description when run/pause state changes. */
    public static void updateState(Context ctx, View root, boolean running) {
        updateState(ctx, root, running, false);
    }

    public static void updateState(Context ctx, View root, boolean running, boolean paused) {
        if (root == null) {
            return;
        }
        View bar = root.findViewWithTag(TAG_BAR);
        if (bar != null) {
            bar.setBackground(barBackground(ctx, running, paused));
        }
        root.setContentDescription(paused
                ? "Whale Clicker sidebar handle, paused. Tap to open."
                : (running
                    ? "Whale Clicker sidebar handle, running. Tap to open, long press to stop."
                    : "Whale Clicker sidebar handle, idle. Tap to open."));
    }

    /** Softly fade the collapsed handle to stealth opacity after idle delay. */
    public static void scheduleAutoDim(android.os.Handler h, View root, long delayMs) {
        if (h == null || root == null) {
            return;
        }
        root.setAlpha(1.0f);
        h.postDelayed(() -> {
            try {
                root.animate().alpha(0.44f).setDuration(260L).start();
            } catch (Throwable ignored) {
            }
        }, delayMs);
    }

    /** Restore full handle opacity immediately on touch. */
    public static void brighten(View root) {
        if (root == null) {
            return;
        }
        try {
            root.animate().cancel();
            root.setAlpha(1.0f);
        } catch (Throwable ignored) {
        }
    }

    /** Compute clamped Y position from normalized {@code sidebarYRatio} (falls back to legacy {@code ballY}). */
    public static int resolveY(Context ctx, SharedPreferences sp, OverlayBounds ob, int handleH) {
        int maxY = Math.max(ob.top, ob.bottom - handleH);
        int range = Math.max(1, maxY - ob.top);
        if (sp.contains(PREF_Y_RATIO)) {
            float ratio = sp.getFloat(PREF_Y_RATIO, 0.5f);
            ratio = Math.max(0f, Math.min(1f, ratio));
            return OverlayBounds.clamp(ob.top + Math.round(ratio * range), ob.top, maxY);
        }
        int legacy = sp.getInt("ballY", ob.top + range / 2);
        return OverlayBounds.clamp(legacy, ob.top, maxY);
    }

    /** Persist dock side and normalized Y ratio (rotation-safe). */
    public static void savePosition(SharedPreferences sp, OverlayBounds ob, int handleH, boolean dockRight, int y) {
        int maxY = Math.max(ob.top, ob.bottom - handleH);
        float range = Math.max(1f, maxY - ob.top);
        float ratio = Math.max(0f, Math.min(1f, (y - ob.top) / range));
        sp.edit()
                .putBoolean(PREF_DOCK_RIGHT, dockRight)
                .putFloat(PREF_Y_RATIO, ratio)
                .putInt("ballY", y)
                .apply();
    }

    /** Exclude the handle rect from Android 10+ edge Back gesture so dragging/tapping works cleanly. */
    public static void applyGestureExclusion(View v, int w, int h) {
        if (Build.VERSION.SDK_INT >= 29 && v != null) {
            try {
                v.setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, w, h)));
            } catch (Throwable ignored) {
            }
        }
    }
}
