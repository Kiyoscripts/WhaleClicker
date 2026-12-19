package com.lcs.tapper;

import android.content.Context;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowMetrics;

/**
 * [WAVE6] Usable display bounds for the floating overlays.
 *
 * <p>The panel/ball/ticket windows are added with {@code TYPE_APPLICATION_OVERLAY} (or
 * {@code TYPE_ACCESSIBILITY_OVERLAY}) and {@code FLAG_LAYOUT_IN_SCREEN}, so their {@code x}/{@code y}
 * are measured against the FULL screen rectangle — which means an unclamped panel can grow under the
 * status/navigation bars or the display cutout and become partly unreachable, most visibly in
 * landscape where the height is small. This helper returns the rectangle that is actually safe to
 * place content in (full display minus the system-bar + cutout insets), so every call site can clamp
 * against real numbers instead of the raw {@code widthPixels}/{@code heightPixels} magic constants.
 *
 * <p>On API 30+ it uses {@link WindowManager#getCurrentWindowMetrics()} (works from a Service: no
 * window is required) and {@code getInsetsIgnoringVisibility} so the panel does not jump when the
 * bars auto-hide. On older APIs (or if the call throws on a given ROM) it falls back to the app's
 * {@link DisplayMetrics}, which for a non-fullscreen overlay already excludes the bars that matter.
 */
public final class OverlayBounds {
    public final int left;
    public final int top;
    public final int right;
    public final int bottom;
    public final int width;
    public final int height;

    private OverlayBounds(int left, int top, int right, int bottom) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.width = Math.max(1, right - left);
        this.height = Math.max(1, bottom - top);
    }

    /** True when the usable area is wider than it is tall (landscape / tablet freeform). */
    public boolean landscape() {
        return this.width > this.height;
    }

    /** Clamp a value into {@code [lo, hi]} (returns {@code lo} when the range is inverted/empty). */
    public static int clamp(int value, int lo, int hi) {
        if (hi < lo) {
            return lo;
        }
        return Math.max(lo, Math.min(hi, value));
    }

    /** Measure the current usable bounds for {@code ctx}. Never throws, never returns null. */
    public static OverlayBounds current(Context ctx) {
        try {
            WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
            if (wm != null && Build.VERSION.SDK_INT >= 30) {
                WindowMetrics metrics = wm.getCurrentWindowMetrics();
                Rect b = metrics.getBounds();
                Insets ins = metrics.getWindowInsets().getInsetsIgnoringVisibility(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                int l = b.left + ins.left;
                int t = b.top + ins.top;
                int r = b.right - ins.right;
                int bo = b.bottom - ins.bottom;
                if (r - l > 0 && bo - t > 0) {
                    return new OverlayBounds(l, t, r, bo);
                }
            }
        } catch (Throwable ignored) {
            // fall through to the DisplayMetrics estimate below
        }
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        return new OverlayBounds(0, 0, dm.widthPixels, dm.heightPixels);
    }
}
