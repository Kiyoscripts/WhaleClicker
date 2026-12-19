package com.lcs.tapper.inject;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * [V3] Pixel / Color trigger matcher backed by Shizuku shell {@code screencap}.
 * Compares the sampled RGB pixel at {@code (x, y)} against a target color within a Euclidean
 * tolerance band (0..441). Faster and more resilient than OCR/keyword matching for games.
 */
public final class ColorTrigger {

    private ColorTrigger() {
    }

    public static final class Rule {
        public final int x;
        public final int y;
        public final int targetRgb;
        public final int tolerance;

        public Rule(int x, int y, int targetRgb, int tolerance) {
            this.x = x;
            this.y = y;
            this.targetRgb = targetRgb;
            this.tolerance = Math.max(0, Math.min(441, tolerance));
        }

        public boolean matches(int sampledRgb) {
            return colorDistance(sampledRgb, targetRgb) <= tolerance;
        }
    }

    /** Euclidean RGB distance in [0, ~441.67]. */
    public static double colorDistance(int c1, int c2) {
        int dr = Color.red(c1) - Color.red(c2);
        int dg = Color.green(c1) - Color.green(c2);
        int db = Color.blue(c1) - Color.blue(c2);
        return Math.sqrt(dr * dr + dg * dg + db * db);
    }

    /** Pure-int RGB distance overload (usable in pure JVM tests without android.graphics.Color). */
    public static double rgbDistance(int r1, int g1, int b1, int r2, int g2, int b2) {
        int dr = r1 - r2;
        int dg = g1 - g2;
        int db = b1 - b2;
        return Math.sqrt(dr * dr + dg * dg + db * db);
    }

    /** Sample a single pixel on-screen via Shizuku {@code screencap -p}. Returns {@code null} on error. */
    public static Integer sampleScreenPixel(int x, int y) {
        try {
            Process p = ShizukuShell.start(new String[]{"/system/bin/sh", "-c", "screencap -p"}, null, null);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            try (InputStream is = p.getInputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) != -1) {
                    bos.write(buf, 0, n);
                }
            }
            p.destroy();
            byte[] png = bos.toByteArray();
            if (png.length == 0) {
                return null;
            }
            Bitmap bmp = BitmapFactory.decodeByteArray(png, 0, png.length);
            if (bmp == null) {
                return null;
            }
            try {
                if (x < 0 || y < 0 || x >= bmp.getWidth() || y >= bmp.getHeight()) {
                    return null;
                }
                return bmp.getPixel(x, y);
            } finally {
                bmp.recycle();
            }
        } catch (Throwable ignored) {
            return null;
        }
    }
}
