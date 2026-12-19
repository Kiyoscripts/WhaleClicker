package com.lcs.tapper;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.Drawable;

/**
 * Centralized WCAG AA-compliant color palette & VectorDrawable helper for Whale Clicker v2.
 * Supports automatic system Light/Dark mode (plus explicit override via {@code uiTheme} pref:
 * {@code 0 = auto}, {@code 1 = light}, {@code 2 = dark}) and configurable overlay opacity
 * ({@code overlayAlphaPct}, 40–100%).
 */
public final class ThemePalette {

    public static final String PREF_THEME = "uiTheme";
    public static final String PREF_OPACITY = "overlayAlphaPct";

    public final boolean dark;
    public final int bg;
    public final int surface;
    public final int surface2;
    public final int chip;
    public final int border;
    public final int txt;
    public final int sub;
    public final int accent;
    public final int accentSoft;
    public final int green;
    public final int greenSoft;
    public final int red;
    public final int redSoft;
    public final int amber;

    private ThemePalette(boolean dark) {
        this.dark = dark;
        if (dark) {
            this.bg = 0xFF0D1117;
            this.surface = 0xFF161B22;
            this.surface2 = 0xFF1F2630;
            this.chip = 0xFF27303D;
            this.border = 0xFF303947;
            this.txt = 0xFFF3F6FA;
            this.sub = 0xFF9AA6B5;
            this.accent = 0xFF4D8AFF;
            this.accentSoft = 0xFF1B2B4B;
            this.green = 0xFF16A34A;
            this.greenSoft = 0xFF132D1F;
            this.red = 0xFFEF4444;
            this.redSoft = 0xFF3B1B1B;
            this.amber = 0xFFD97706;
        } else {
            this.bg = 0xFFF2F4F7;
            this.surface = 0xFFFFFFFF;
            this.surface2 = 0xFFF7F8FA;
            this.chip = 0xFFECEFF4;
            this.border = 0xFFE2E7EF;
            this.txt = 0xFF111318;
            this.sub = 0xFF5F6672;
            this.accent = 0xFF1A62FF;
            this.accentSoft = 0xFFE7EFFF;
            this.green = 0xFF0A7D4A;
            this.greenSoft = 0xFFE4F5EC;
            this.red = 0xFFD92D20;
            this.redSoft = 0xFFFDECEB;
            this.amber = 0xFFB45309;
        }
    }

    /** Resolve active palette from SharedPreferences and system night-mode configuration. */
    public static ThemePalette of(Context ctx) {
        int pref = 0;
        try {
            SharedPreferences sp = ctx.getSharedPreferences("tap", Context.MODE_PRIVATE);
            pref = sp.getInt(PREF_THEME, 0);
        } catch (Throwable ignored) {
        }
        boolean dark;
        if (pref == 2) {
            dark = true;
        } else if (pref == 1) {
            dark = false;
        } else {
            int mask = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            dark = mask == Configuration.UI_MODE_NIGHT_YES;
        }
        return new ThemePalette(dark);
    }

    /** Apply user-configured overlay opacity percentage (40..100%) to any RGB color. */
    public static int withOverlayAlpha(Context ctx, int color) {
        int pct = 96;
        try {
            pct = ctx.getSharedPreferences("tap", Context.MODE_PRIVATE).getInt(PREF_OPACITY, 96);
        } catch (Throwable ignored) {
        }
        pct = Math.max(40, Math.min(100, pct));
        int alpha = Math.round((pct / 100f) * 255f);
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    /** Load a vector drawable icon and tint it cleanly to {@code tintColor}. */
    public static Drawable tintedIcon(Context ctx, int resId, int tintColor) {
        Drawable d = ctx.getDrawable(resId);
        if (d == null) {
            return null;
        }
        Drawable m = d.mutate();
        m.setTint(tintColor);
        return m;
    }
}
